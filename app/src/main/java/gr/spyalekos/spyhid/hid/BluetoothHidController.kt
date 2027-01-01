package gr.spyalekos.spyhid.hid

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppQosSettings
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

enum class HidConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

enum class PcLanguageShortcut {
    ALT_SHIFT,
    WIN_SPACE,
    CTRL_SPACE
}

enum class PcLanguage {
    EN,
    EL
}

data class PairedDeviceUi(
    val name: String,
    val address: String,
    val isConnected: Boolean
)

data class HidUiState(
    val isBluetoothSupported: Boolean = true,
    val isBluetoothEnabled: Boolean = false,
    val hasPermissions: Boolean = false,
    val isHidRegistered: Boolean = false,
    val connectionState: HidConnectionState = HidConnectionState.DISCONNECTED,
    val connectedDeviceName: String? = null,
    val connectedDeviceAddress: String? = null,
    val pairedDevices: List<PairedDeviceUi> = emptyList(),
    val activeModifiers: Int = 0,
    val sensitivity: Float = 1.4f,
    val scrollSpeed: Float = 1.0f,
    val invertScroll: Boolean = false,
    val autoSwitchLanguage: Boolean = true,
    val pcLanguageShortcut: PcLanguageShortcut = PcLanguageShortcut.ALT_SHIFT,
    val pcLanguage: PcLanguage = PcLanguage.EN,
    val pinchZoomEnabled: Boolean = true,
    val touchTrailEnabled: Boolean = true,
    val keyDelayMs: Int = 14,
    val statusMessage: String = "Αρχικοποίηση..."
)

@SuppressLint("MissingPermission")
object BluetoothHidController {

    private const val TAG = "SpyHID"
    private const val CONNECT_TIMEOUT_MS = 10_000L
    private const val MAX_AUTO_RESTART_RETRIES = 2
    private const val PREFS_NAME = "spyhid_prefs"
    private const val KEY_LAST_DEVICE = "last_device_address"

    private val _state = MutableStateFlow(HidUiState())
    val state: StateFlow<HidUiState> = _state.asStateFlow()

    private val callbackExecutor = Executors.newSingleThreadExecutor()
    private val mouseExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mouseLock = Any()
    private var pendingMouseDx: Int = 0
    private var pendingMouseDy: Int = 0
    private var pendingMouseWheel: Int = 0
    private var mouseInFlight: Boolean = false
    private var appContext: Context? = null
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var hidDevice: BluetoothHidDevice? = null
    private var connectedDevice: BluetoothDevice? = null
    private var mouseButtonsMask: Int = 0
    @Volatile
    private var isBindingProfile: Boolean = false
    @Volatile
    private var lockedDeviceAddress: String? = null
    @Volatile
    private var autoRestartRetries: Int = 0
    @Volatile
    private var pendingReconnectAddress: String? = null

    private val connectTimeoutRunnable = Runnable {
        if (_state.value.connectionState == HidConnectionState.CONNECTING) {
            val active = hidDevice?.connectedDevices?.firstOrNull()
            if (active != null) {
                Log.i(TAG, "Timeout check found active HID device ${active.address}")
                autoRestartRetries = 0
                connectedDevice = active
                updateConnection(HidConnectionState.CONNECTED, active)
                return@Runnable
            }
            val targetAddr = lockedDeviceAddress ?: _state.value.connectedDeviceAddress
            if (targetAddr != null && autoRestartRetries < MAX_AUTO_RESTART_RETRIES) {
                autoRestartRetries++
                Log.w(TAG, "Connection timed out; restarting HID stack (attempt $autoRestartRetries/$MAX_AUTO_RESTART_RETRIES)")
                restartHidAndReconnect(targetAddr)
                return@Runnable
            }
            Log.w(TAG, "Connection attempt timed out after ${CONNECT_TIMEOUT_MS}ms")
            autoRestartRetries = 0
            _state.update {
                it.copy(
                    connectionState = HidConnectionState.DISCONNECTED,
                    connectedDeviceName = null,
                    connectedDeviceAddress = null,
                    statusMessage = "Χρονικό όριο — καταργήστε το κινητό στο PC & κάντε νέα σύζευξη"
                )
            }
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            Log.i(TAG, "onAppStatusChanged: registered=$registered, pluggedDevice=${pluggedDevice?.address}")
            _state.update { current ->
                current.copy(
                    isHidRegistered = registered,
                    statusMessage = if (registered) {
                        "Έτοιμο για σύνδεση Bluetooth"
                    } else {
                        "Το προφίλ HID απενεργοποιήθηκε"
                    }
                )
            }
            if (registered && pluggedDevice != null) {
                val locked = lockedDeviceAddress
                if (locked != null && pluggedDevice.address != locked) {
                    Log.w(TAG, "Rejecting unsolicited pluggedDevice ${pluggedDevice.address} (locked to $locked)")
                    hidDevice?.disconnect(pluggedDevice)
                    return
                }
                mainHandler.removeCallbacks(connectTimeoutRunnable)
                connectedDevice = pluggedDevice
                updateConnection(HidConnectionState.CONNECTED, pluggedDevice)
            } else if (registered && pluggedDevice == null) {
                val targetAddr = pendingReconnectAddress ?: getLastDevice()
                pendingReconnectAddress = null
                if (targetAddr != null && bluetoothAdapter?.bondedDevices?.any { it.address == targetAddr } == true) {
                    mainHandler.postDelayed({
                        if (_state.value.connectionState == HidConnectionState.DISCONNECTED && _state.value.isHidRegistered) {
                            Log.i(TAG, "Auto-reconnecting to target device $targetAddr")
                            connect(targetAddr)
                        }
                    }, 400L)
                }
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            Log.i(TAG, "onConnectionStateChanged: device=${device.address}, state=$state")
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    val locked = lockedDeviceAddress
                    if (locked != null && device.address != locked) {
                        Log.w(TAG, "Rejecting unsolicited HID connection from ${device.address} (locked to $locked)")
                        hidDevice?.disconnect(device)
                        return
                    }
                    mainHandler.removeCallbacks(connectTimeoutRunnable)
                    autoRestartRetries = 0
                    pendingReconnectAddress = null
                    connectedDevice = device
                    saveLastDevice(device.address)
                    updateConnection(HidConnectionState.CONNECTED, device)
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    updateConnection(HidConnectionState.CONNECTING, device)
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    mainHandler.removeCallbacks(connectTimeoutRunnable)
                    val wasCurrent = connectedDevice == null || connectedDevice?.address == device.address
                    if (connectedDevice?.address == device.address) {
                        connectedDevice = null
                        mouseButtonsMask = 0
                    }
                    if (wasCurrent) {
                        updateConnection(HidConnectionState.DISCONNECTED, null)
                    }
                }
            }
            appContext?.let { refreshPairedDevices(it) }
        }

        override fun onGetReport(device: BluetoothDevice, type: Byte, id: Byte, bufferSize: Int) {
            Log.d(TAG, "onGetReport: device=${device.address}, type=$type, id=$id, size=$bufferSize")
            val size = when (id) {
                HidDescriptors.REPORT_ID_MOUSE -> 4
                HidDescriptors.REPORT_ID_KEYBOARD -> 8
                HidDescriptors.REPORT_ID_CONSUMER -> 1
                else -> bufferSize.coerceIn(1, 8)
            }
            hidDevice?.replyReport(device, type, id, ByteArray(size))
        }

        override fun onSetProtocol(device: BluetoothDevice, protocol: Byte) {
            Log.d(TAG, "onSetProtocol: device=${device.address}, protocol=$protocol")
            hidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
        }

        override fun onSetReport(device: BluetoothDevice, type: Byte, id: Byte, data: ByteArray?) {
            Log.d(TAG, "onSetReport: device=${device.address}, type=$type, id=$id")
            hidDevice?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            isBindingProfile = false
            val deviceProxy = proxy as BluetoothHidDevice
            hidDevice = deviceProxy

            val sdp = BluetoothHidDeviceAppSdpSettings(
                "SpyHID",
                "SpyHID Bluetooth Mouse & Keyboard",
                "SpyAlekos",
                BluetoothHidDevice.SUBCLASS1_COMBO,
                HidDescriptors.COMPOSITE_HID_DESCRIPTOR
            )
            val outQos = BluetoothHidDeviceAppQosSettings(
                BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
                800,
                9,
                0,
                11250,
                BluetoothHidDeviceAppQosSettings.MAX
            )
            val regOk = deviceProxy.registerApp(sdp, null, outQos, callbackExecutor, hidCallback)
            Log.i(TAG, "onServiceConnected: registerApp returned $regOk")
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                Log.w(TAG, "onServiceDisconnected: HID_DEVICE")
                isBindingProfile = false
                mainHandler.removeCallbacks(connectTimeoutRunnable)
                hidDevice = null
                connectedDevice = null
                _state.update {
                    it.copy(
                        isHidRegistered = false,
                        connectionState = HidConnectionState.DISCONNECTED,
                        connectedDeviceName = null,
                        connectedDeviceAddress = null,
                        statusMessage = "Η υπηρεσία HID αποσυνδέθηκε"
                    )
                }
            }
        }
    }

    fun hasRequiredPermissions(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val connectOk = ContextCompat.checkSelfPermission(
                context, Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            val advertiseOk = ContextCompat.checkSelfPermission(
                context, Manifest.permission.BLUETOOTH_ADVERTISE
            ) == PackageManager.PERMISSION_GRANTED
            return connectOk && advertiseOk
        }
        return true
    }

    fun initialize(context: Context) {
        appContext = context.applicationContext
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter
        bluetoothAdapter = adapter

        if (adapter == null) {
            _state.update {
                it.copy(
                    isBluetoothSupported = false,
                    statusMessage = "Η συσκευή δεν υποστηρίζει Bluetooth"
                )
            }
            return
        }

        val permsOk = hasRequiredPermissions(context)
        val btEnabled = adapter.isEnabled
        _state.update {
            it.copy(
                isBluetoothSupported = true,
                hasPermissions = permsOk,
                isBluetoothEnabled = btEnabled
            )
        }

        if (!permsOk) {
            _state.update { it.copy(statusMessage = "Απαιτούνται δικαιώματα Bluetooth") }
            return
        }

        if (!btEnabled) {
            _state.update { it.copy(statusMessage = "Ενεργοποιήστε το Bluetooth") }
            return
        }

        refreshPairedDevices(context)

        synchronized(this) {
            if (hidDevice == null && !isBindingProfile) {
                isBindingProfile = true
                val proxyOk = adapter.getProfileProxy(
                    context.applicationContext,
                    profileListener,
                    BluetoothProfile.HID_DEVICE
                )
                Log.i(TAG, "initialize: getProfileProxy(HID_DEVICE) returned $proxyOk")
                if (!proxyOk) {
                    isBindingProfile = false
                }
            } else {
                val active = hidDevice?.connectedDevices?.firstOrNull()
                if (active != null && _state.value.connectionState != HidConnectionState.CONNECTED) {
                    connectedDevice = active
                    updateConnection(HidConnectionState.CONNECTED, active)
                }
            }
        }
    }

    fun refreshPairedDevices(context: Context) {
        val adapter = bluetoothAdapter ?: return
        if (!hasRequiredPermissions(context) || !adapter.isEnabled) return

        val connectedAddr = connectedDevice?.address
        val bonded = adapter.bondedDevices
            ?.filter { dev ->
                if (dev.address == connectedAddr) return@filter true
                if (dev.type == BluetoothDevice.DEVICE_TYPE_LE) return@filter false
                val major = dev.bluetoothClass?.majorDeviceClass
                val majorOk = major == BluetoothClass.Device.Major.COMPUTER ||
                    major == BluetoothClass.Device.Major.UNCATEGORIZED ||
                    major == BluetoothClass.Device.Major.MISC ||
                    major == null
                if (!majorOk) return@filter false
                val nameLower = (dev.name ?: "").lowercase()
                val excludedKeywords = listOf(
                    "watch", "band", "buds", "pods", "airpods",
                    "headphone", "earbud", "speaker", "amazfit", "garmin", "fitbit"
                )
                !excludedKeywords.any { nameLower.contains(it) }
            }
            ?.map { dev ->
                PairedDeviceUi(
                    name = dev.name ?: dev.address,
                    address = dev.address,
                    isConnected = dev.address == connectedAddr
                )
            }
            ?.sortedWith(compareByDescending<PairedDeviceUi> { it.isConnected }.thenBy { it.name.lowercase() })
            ?: emptyList()

        _state.update { it.copy(pairedDevices = bonded) }
    }

    fun connect(address: String) {
        val adapter = bluetoothAdapter ?: return
        val proxy = hidDevice
        if (proxy == null || !_state.value.isHidRegistered) {
            Log.w(TAG, "connect($address) aborted: HID not registered yet")
            _state.update { it.copy(statusMessage = "Το προφίλ HID δεν είναι έτοιμο ακόμη") }
            return
        }
        val device = adapter.bondedDevices?.firstOrNull { it.address == address } ?: return

        mainHandler.removeCallbacks(connectTimeoutRunnable)
        lockedDeviceAddress = address
        saveLastDevice(address)

        val currentConnected = connectedDevice
        if (currentConnected != null && currentConnected.address != address) {
            proxy.disconnect(currentConnected)
            connectedDevice = null
        }

        if (proxy.getConnectionState(device) == BluetoothProfile.STATE_CONNECTED) {
            Log.i(TAG, "connect(${device.address}): already CONNECTED")
            connectedDevice = device
            updateConnection(HidConnectionState.CONNECTED, device)
            appContext?.let { refreshPairedDevices(it) }
            return
        }

        _state.update {
            it.copy(
                connectionState = HidConnectionState.CONNECTING,
                connectedDeviceName = device.name ?: device.address,
                connectedDeviceAddress = device.address,
                statusMessage = "Σύνδεση με ${device.name ?: device.address}..."
            )
        }
        val ok = proxy.connect(device)
        Log.i(TAG, "connect(${device.address}) returned $ok")
        if (!ok) {
            if (autoRestartRetries < MAX_AUTO_RESTART_RETRIES) {
                autoRestartRetries++
                restartHidAndReconnect(device.address)
            } else {
                autoRestartRetries = 0
                _state.update {
                    it.copy(
                        connectionState = HidConnectionState.DISCONNECTED,
                        connectedDeviceName = null,
                        connectedDeviceAddress = null,
                        statusMessage = "Αποτυχία σύνδεσης — κάντε νέα σύζευξη στο PC"
                    )
                }
            }
        } else {
            mainHandler.postDelayed(connectTimeoutRunnable, CONNECT_TIMEOUT_MS)
        }
    }

    fun restartHidAndReconnect(targetAddress: String? = null) {
        val ctx = appContext ?: return
        val addr = targetAddress ?: lockedDeviceAddress ?: getLastDevice()
        pendingReconnectAddress = addr
        _state.update {
            it.copy(
                connectionState = HidConnectionState.DISCONNECTED,
                isHidRegistered = false,
                statusMessage = "Επανεκκίνηση Bluetooth HID (${autoRestartRetries}/${MAX_AUTO_RESTART_RETRIES})..."
            )
        }
        shutdown()
        mainHandler.postDelayed({
            initialize(ctx)
        }, 650L)
    }

    fun disconnect() {
        lockedDeviceAddress = null
        saveLastDevice(null)
        val proxy = hidDevice ?: return
        val dev = connectedDevice ?: return
        mouseButtonsMask = 0
        proxy.disconnect(dev)
    }

    private fun saveLastDevice(address: String?) {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        if (address == null) {
            prefs.edit().remove(KEY_LAST_DEVICE).apply()
        } else {
            prefs.edit().putString(KEY_LAST_DEVICE, address).apply()
        }
    }

    private fun getLastDevice(): String? {
        return appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.getString(KEY_LAST_DEVICE, null)
    }

    private fun updateConnection(newState: HidConnectionState, device: BluetoothDevice?) {
        val name = device?.name ?: device?.address
        val msg = when (newState) {
            HidConnectionState.CONNECTED -> "Συνδεδεμένο: ${name ?: "PC"}"
            HidConnectionState.CONNECTING -> "Σύνδεση με ${name ?: "PC"}..."
            HidConnectionState.DISCONNECTED -> "Αποσυνδεδεμένο"
        }
        _state.update {
            it.copy(
                connectionState = newState,
                connectedDeviceName = name,
                connectedDeviceAddress = device?.address,
                statusMessage = msg
            )
        }
    }

    fun sendMouseDelta(dx: Int, dy: Int, wheel: Int = 0) {
        if (hidDevice == null || connectedDevice == null) return
        if (dx == 0 && dy == 0 && wheel == 0) return

        val shouldLaunch: Boolean
        synchronized(mouseLock) {
            pendingMouseDx = (pendingMouseDx + dx).coerceIn(-1200, 1200)
            pendingMouseDy = (pendingMouseDy + dy).coerceIn(-1200, 1200)
            pendingMouseWheel = (pendingMouseWheel + wheel).coerceIn(-120, 120)
            if (!mouseInFlight) {
                mouseInFlight = true
                shouldLaunch = true
            } else {
                shouldLaunch = false
            }
        }
        if (shouldLaunch) {
            mouseExecutor.execute(::flushPendingMouseLoop)
        }
    }

    private fun flushPendingMouseLoop() {
        while (true) {
            val dx: Int
            val dy: Int
            val wheel: Int
            synchronized(mouseLock) {
                dx = pendingMouseDx
                dy = pendingMouseDy
                wheel = pendingMouseWheel
                pendingMouseDx = 0
                pendingMouseDy = 0
                pendingMouseWheel = 0
                if (dx == 0 && dy == 0 && wheel == 0) {
                    mouseInFlight = false
                    return
                }
            }

            val proxy = hidDevice
            val dev = connectedDevice
            if (proxy == null || dev == null) {
                synchronized(mouseLock) { mouseInFlight = false }
                return
            }

            var remX = dx
            var remY = dy
            var remW = wheel
            while (remX != 0 || remY != 0 || remW != 0) {
                val stepX = remX.coerceIn(-127, 127)
                val stepY = remY.coerceIn(-127, 127)
                val stepW = remW.coerceIn(-127, 127)

                val sent = proxy.sendReport(
                    dev,
                    HidDescriptors.REPORT_ID_MOUSE.toInt(),
                    byteArrayOf(
                        mouseButtonsMask.toByte(),
                        stepX.toByte(),
                        stepY.toByte(),
                        stepW.toByte()
                    )
                )
                if (!sent) break
                remX -= stepX
                remY -= stepY
                remW -= stepW
            }
        }
    }

    fun onAppResumed() {
        synchronized(mouseLock) {
            pendingMouseDx = 0
            pendingMouseDy = 0
            pendingMouseWheel = 0
        }
        val proxy = hidDevice ?: return
        val dev = connectedDevice ?: return
        // Nudge Bluetooth ACL link out of Sniff/low-power mode immediately on wake
        mouseExecutor.execute {
            proxy.sendReport(
                dev,
                HidDescriptors.REPORT_ID_MOUSE.toInt(),
                byteArrayOf(mouseButtonsMask.toByte(), 0, 0, 0)
            )
        }
    }

    fun setMouseButton(buttonMask: Int, pressed: Boolean) {
        if (hidDevice == null || connectedDevice == null) return
        mouseButtonsMask = if (pressed) {
            mouseButtonsMask or buttonMask
        } else {
            mouseButtonsMask and buttonMask.inv()
        }
        val maskSnapshot = mouseButtonsMask
        mouseExecutor.execute {
            val proxy = hidDevice ?: return@execute
            val dev = connectedDevice ?: return@execute
            proxy.sendReport(
                dev,
                HidDescriptors.REPORT_ID_MOUSE.toInt(),
                byteArrayOf(maskSnapshot.toByte(), 0, 0, 0)
            )
        }
    }

    fun clickMouse(buttonMask: Int) {
        setMouseButton(buttonMask, true)
        setMouseButton(buttonMask, false)
    }

    fun toggleModifier(modMask: Int) {
        _state.update { current ->
            current.copy(activeModifiers = current.activeModifiers xor modMask)
        }
    }

    fun clearModifiers() {
        _state.update { it.copy(activeModifiers = 0) }
    }

    fun sendKeyTap(usageId: Byte, extraModifier: Byte = 0) {
        val proxy = hidDevice ?: return
        val dev = connectedDevice ?: return
        val combinedMod = (_state.value.activeModifiers or extraModifier.toInt()).toByte()
        if (_state.value.activeModifiers != 0) {
            clearModifiers()
        }

        callbackExecutor.execute {
            proxy.sendReport(
                dev,
                HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
                byteArrayOf(combinedMod, 0, usageId, 0, 0, 0, 0, 0)
            )
            Thread.sleep(8)
            proxy.sendReport(
                dev,
                HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
                byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
            )
        }
    }

    private fun sendLanguageSwitchSync(proxy: BluetoothHidDevice, dev: BluetoothDevice) {
        when (_state.value.pcLanguageShortcut) {
            PcLanguageShortcut.ALT_SHIFT -> {
                val mod = (HidKeyMap.MOD_LEFT_ALT or HidKeyMap.MOD_LEFT_SHIFT).toByte()
                proxy.sendReport(
                    dev,
                    HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
                    byteArrayOf(mod, 0, 0, 0, 0, 0, 0, 0)
                )
            }
            PcLanguageShortcut.WIN_SPACE -> {
                proxy.sendReport(
                    dev,
                    HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
                    byteArrayOf(HidKeyMap.MOD_LEFT_GUI.toByte(), 0, HidKeyMap.KEY_SPACE, 0, 0, 0, 0, 0)
                )
            }
            PcLanguageShortcut.CTRL_SPACE -> {
                proxy.sendReport(
                    dev,
                    HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
                    byteArrayOf(HidKeyMap.MOD_LEFT_CTRL.toByte(), 0, HidKeyMap.KEY_SPACE, 0, 0, 0, 0, 0)
                )
            }
        }
        Thread.sleep(35)
        proxy.sendReport(
            dev,
            HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
            byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
        )
        Thread.sleep(60)
    }

    fun switchPcLanguage() {
        val proxy = hidDevice ?: return
        val dev = connectedDevice ?: return
        val nextLang = if (_state.value.pcLanguage == PcLanguage.EN) PcLanguage.EL else PcLanguage.EN
        _state.update { it.copy(pcLanguage = nextLang) }
        callbackExecutor.execute {
            sendLanguageSwitchSync(proxy, dev)
        }
    }

    fun sendText(text: String) {
        val proxy = hidDevice ?: return
        val dev = connectedDevice ?: return
        callbackExecutor.execute {
            for (ch in text) {
                if (_state.value.autoSwitchLanguage) {
                    val script = HidKeyMap.detectScript(ch)
                    val curLang = _state.value.pcLanguage
                    if (script == HidKeyMap.CharScript.GREEK && curLang != PcLanguage.EL) {
                        sendLanguageSwitchSync(proxy, dev)
                        _state.update { it.copy(pcLanguage = PcLanguage.EL) }
                    } else if (script == HidKeyMap.CharScript.LATIN && curLang != PcLanguage.EN) {
                        sendLanguageSwitchSync(proxy, dev)
                        _state.update { it.copy(pcLanguage = PcLanguage.EN) }
                    }
                }

                val strokes = HidKeyMap.mapCharToKeyStrokes(ch)
                val delayMs = _state.value.keyDelayMs.toLong()
                for ((idx, stroke) in strokes.withIndex()) {
                    proxy.sendReport(
                        dev,
                        HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
                        byteArrayOf(stroke.modifier, 0, stroke.usageId, 0, 0, 0, 0, 0)
                    )
                    Thread.sleep(delayMs)
                    proxy.sendReport(
                        dev,
                        HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
                        byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
                    )
                    // Extra settle after dead-key (tonos/diaeresis) so Windows composes the accent reliably
                    Thread.sleep(if (strokes.size > 1 && idx == 0) maxOf(delayMs * 2, 24L) else delayMs)
                }
            }
        }
    }

    fun sendMediaKey(bitMask: Int) {
        val proxy = hidDevice ?: return
        val dev = connectedDevice ?: return
        proxy.sendReport(
            dev,
            HidDescriptors.REPORT_ID_CONSUMER.toInt(),
            byteArrayOf(bitMask.toByte())
        )
        proxy.sendReport(
            dev,
            HidDescriptors.REPORT_ID_CONSUMER.toInt(),
            byteArrayOf(0)
        )
    }

    fun setSensitivity(value: Float) {
        _state.update { it.copy(sensitivity = value.coerceIn(0.5f, 3.0f)) }
    }

    fun setScrollSpeed(value: Float) {
        _state.update { it.copy(scrollSpeed = value.coerceIn(0.5f, 3.0f)) }
    }

    fun setInvertScroll(invert: Boolean) {
        _state.update { it.copy(invertScroll = invert) }
    }

    fun setPinchZoomEnabled(enabled: Boolean) {
        _state.update { it.copy(pinchZoomEnabled = enabled) }
    }

    fun setTouchTrailEnabled(enabled: Boolean) {
        _state.update { it.copy(touchTrailEnabled = enabled) }
    }

    fun setKeyDelayMs(ms: Int) {
        _state.update { it.copy(keyDelayMs = ms.coerceIn(4, 50)) }
    }

    fun sendZoomDelta(wheel: Int) {
        val proxy = hidDevice ?: return
        val dev = connectedDevice ?: return
        if (wheel == 0) return
        callbackExecutor.execute {
            proxy.sendReport(
                dev,
                HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
                byteArrayOf(HidKeyMap.MOD_LEFT_CTRL.toByte(), 0, 0, 0, 0, 0, 0, 0)
            )
            Thread.sleep(6)
            proxy.sendReport(
                dev,
                HidDescriptors.REPORT_ID_MOUSE.toInt(),
                byteArrayOf(mouseButtonsMask.toByte(), 0, 0, wheel.coerceIn(-127, 127).toByte())
            )
            Thread.sleep(6)
            proxy.sendReport(
                dev,
                HidDescriptors.REPORT_ID_KEYBOARD.toInt(),
                byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0)
            )
        }
    }

    fun setAutoSwitchLanguage(enabled: Boolean) {
        _state.update { it.copy(autoSwitchLanguage = enabled) }
    }

    fun setPcLanguageShortcut(shortcut: PcLanguageShortcut) {
        _state.update { it.copy(pcLanguageShortcut = shortcut) }
    }

    fun syncPcLanguageLocal(lang: PcLanguage) {
        _state.update { it.copy(pcLanguage = lang) }
    }

    fun shutdown() {
        mainHandler.removeCallbacks(connectTimeoutRunnable)
        isBindingProfile = false
        try {
            hidDevice?.unregisterApp()
            hidDevice?.let { bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, it) }
        } catch (_: Exception) {
        }
        hidDevice = null
        connectedDevice = null
    }
}
