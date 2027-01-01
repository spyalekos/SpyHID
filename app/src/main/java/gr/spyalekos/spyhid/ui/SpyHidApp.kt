package gr.spyalekos.spyhid.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gr.spyalekos.spyhid.hid.BluetoothHidController
import gr.spyalekos.spyhid.hid.HidConnectionState
import gr.spyalekos.spyhid.hid.HidDescriptors

@Composable
fun SpyHidApp(
    onRequestPermissions: () -> Unit,
    onRequestEnableBluetooth: () -> Unit,
    onRequestDiscoverable: () -> Unit
) {
    val state by BluetoothHidController.state.collectAsState()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("spyhid_prefs", Context.MODE_PRIVATE) }
    var appLang by remember { mutableStateOf(AppLang.fromCode(prefs.getString("app_lang", AppLang.EL.code))) }
    val s = stringsFor(appLang)

    var showKeyboard by remember { mutableStateOf(false) }
    var showDevices by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var isNightMode by remember { mutableStateOf(false) }

    if (isNightMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .systemBarsPadding()
        ) {
            TouchpadArea(
                sensitivity = state.sensitivity,
                scrollSpeed = state.scrollSpeed,
                invertScroll = state.invertScroll,
                pinchZoomEnabled = state.pinchZoomEnabled,
                touchTrailEnabled = false,
                isConnected = state.connectionState == HidConnectionState.CONNECTED,
                hintText = "",
                nightMode = true,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = { isNightMode = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LightMode,
                    contentDescription = s.nightMode,
                    tint = Color(0xFF475569)
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpyColors.Background)
            .systemBarsPadding()
            .imePadding()
            .padding(if (showKeyboard) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (showKeyboard) 5.dp else 10.dp)
    ) {
        // Top status bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SpyColors.Surface)
                .border(
                    width = 1.dp,
                    color = SpyColors.SurfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp, vertical = if (showKeyboard) 3.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        BluetoothHidController.refreshPairedDevices(context)
                        showDevices = true
                    }
            ) {
                val dotColor = when (state.connectionState) {
                    HidConnectionState.CONNECTED -> SpyColors.Connected
                    HidConnectionState.CONNECTING -> SpyColors.Warning
                    HidConnectionState.DISCONNECTED -> SpyColors.Error
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(dotColor.copy(alpha = 0.22f))
                    )
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
                Column {
                    Text(
                        text = "SpyHID",
                        color = SpyColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = localizeStatusMessage(state.statusMessage, appLang),
                        color = SpyColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val iconBtnMod = Modifier.size(36.dp)
                val iconMod = Modifier.size(20.dp)
                IconButton(
                    onClick = {
                        BluetoothHidController.refreshPairedDevices(context)
                        showDevices = true
                    },
                    modifier = iconBtnMod
                ) {
                    Icon(
                        imageVector = Icons.Default.Bluetooth,
                        contentDescription = s.devicesCd,
                        tint = SpyColors.Primary,
                        modifier = iconMod
                    )
                }
                IconButton(
                    onClick = { showKeyboard = !showKeyboard },
                    modifier = iconBtnMod
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = s.keyboardCd,
                        tint = if (showKeyboard) SpyColors.Primary else SpyColors.TextSecondary,
                        modifier = iconMod
                    )
                }
                IconButton(
                    onClick = {
                        val next = appLang.toggle()
                        appLang = next
                        prefs.edit().putString("app_lang", next.code).apply()
                    },
                    modifier = iconBtnMod
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = s.languageCd,
                        tint = SpyColors.TextSecondary,
                        modifier = iconMod
                    )
                }
                IconButton(
                    onClick = { isNightMode = true },
                    modifier = iconBtnMod
                ) {
                    Icon(
                        imageVector = Icons.Default.DarkMode,
                        contentDescription = s.nightMode,
                        tint = SpyColors.TextSecondary,
                        modifier = iconMod
                    )
                }
                IconButton(
                    onClick = { showSettings = true },
                    modifier = iconBtnMod
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = s.settingsCd,
                        tint = SpyColors.TextSecondary,
                        modifier = iconMod
                    )
                }
                IconButton(
                    onClick = { showHelp = true },
                    modifier = iconBtnMod
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = s.helpCd,
                        tint = SpyColors.TextSecondary,
                        modifier = iconMod
                    )
                }
            }
        }

        // Permission or Bluetooth warning banner
        if (!state.hasPermissions || !state.isBluetoothEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SpyColors.Warning.copy(alpha = 0.15f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (!state.hasPermissions) {
                        s.permRequiredBanner
                    } else {
                        s.btDisabledBanner
                    },
                    color = SpyColors.Warning,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (!state.hasPermissions) onRequestPermissions() else onRequestEnableBluetooth()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpyColors.Warning)
                ) {
                    Text(
                        text = if (!state.hasPermissions) s.grantPermBtn else s.enableBtBtn,
                        color = SpyColors.Background,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Main Touchpad
        TouchpadArea(
            sensitivity = state.sensitivity,
            scrollSpeed = state.scrollSpeed,
            invertScroll = state.invertScroll,
            pinchZoomEnabled = state.pinchZoomEnabled,
            touchTrailEnabled = state.touchTrailEnabled,
            isConnected = state.connectionState == HidConnectionState.CONNECTED,
            hintText = s.touchpadHint,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Left / Middle / Right Mouse Buttons
        val mouseBtnHeight = if (showKeyboard) 27.dp else 54.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MouseButton(
                label = s.leftBtn,
                buttonMask = HidDescriptors.MOUSE_LEFT,
                modifier = Modifier.weight(1f).height(mouseBtnHeight)
            )
            MouseButton(
                label = s.middleBtn,
                buttonMask = HidDescriptors.MOUSE_MIDDLE,
                modifier = Modifier.weight(0.55f).height(mouseBtnHeight)
            )
            MouseButton(
                label = s.rightBtn,
                buttonMask = HidDescriptors.MOUSE_RIGHT,
                modifier = Modifier.weight(1f).height(mouseBtnHeight)
            )
        }

        // Collapsible Keyboard & Shortcuts Panel
        AnimatedVisibility(visible = showKeyboard) {
            KeyboardPanel(
                activeModifiers = state.activeModifiers,
                pcLanguage = state.pcLanguage,
                inputHint = s.keyboardHint
            )
        }
    }

    if (showDevices) {
        DevicePickerSheet(
            devices = state.pairedDevices,
            isHidRegistered = state.isHidRegistered,
            s = s,
            onDismiss = { showDevices = false },
            onRefresh = { BluetoothHidController.refreshPairedDevices(context) },
            onMakeDiscoverable = onRequestDiscoverable
        )
    }

    if (showSettings) {
        SettingsDialog(
            sensitivity = state.sensitivity,
            scrollSpeed = state.scrollSpeed,
            invertScroll = state.invertScroll,
            pinchZoomEnabled = state.pinchZoomEnabled,
            touchTrailEnabled = state.touchTrailEnabled,
            keyDelayMs = state.keyDelayMs,
            autoSwitchLanguage = state.autoSwitchLanguage,
            pcLanguageShortcut = state.pcLanguageShortcut,
            s = s,
            onDismiss = { showSettings = false }
        )
    }

    if (showHelp) {
        HelpDialog(s = s, onDismiss = { showHelp = false })
    }
}

@Composable
private fun MouseButton(
    label: String,
    buttonMask: Int,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }

    val btnShape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(btnShape)
            .background(if (pressed) SpyColors.Primary.copy(alpha = 0.28f) else SpyColors.Surface)
            .border(
                width = 1.dp,
                color = if (pressed) SpyColors.Primary.copy(alpha = 0.65f) else SpyColors.SurfaceVariant.copy(alpha = 0.7f),
                shape = btnShape
            )
            .pointerInput(buttonMask) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        BluetoothHidController.setMouseButton(buttonMask, true)
                        tryAwaitRelease()
                        pressed = false
                        BluetoothHidController.setMouseButton(buttonMask, false)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (pressed) SpyColors.Primary else SpyColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
