package gr.spyalekos.spyhid

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import gr.spyalekos.spyhid.hid.BluetoothHidController
import gr.spyalekos.spyhid.hid.HidForegroundService
import gr.spyalekos.spyhid.ui.SpyHidApp
import gr.spyalekos.spyhid.ui.SpyHidTheme

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        startHidServiceIfReady()
    }

    private val enableBtLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        startHidServiceIfReady()
    }

    private val discoverableLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestRequiredPermissions()

        setContent {
            SpyHidTheme {
                SpyHidApp(
                    onRequestPermissions = { requestRequiredPermissions() },
                    onRequestEnableBluetooth = {
                        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                        enableBtLauncher.launch(intent)
                    },
                    onRequestDiscoverable = {
                        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                        }
                        discoverableLauncher.launch(intent)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        BluetoothHidController.initialize(applicationContext)
        BluetoothHidController.onAppResumed()
    }

    private fun requestRequiredPermissions() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms += Manifest.permission.BLUETOOTH_CONNECT
            perms += Manifest.permission.BLUETOOTH_ADVERTISE
            perms += Manifest.permission.BLUETOOTH_SCAN
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms += Manifest.permission.POST_NOTIFICATIONS
        }

        if (perms.isEmpty()) {
            startHidServiceIfReady()
        } else {
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    private fun startHidServiceIfReady() {
        BluetoothHidController.initialize(applicationContext)
        if (BluetoothHidController.hasRequiredPermissions(this)) {
            val serviceIntent = Intent(this, HidForegroundService::class.java)
            ContextCompat.startForegroundService(this, serviceIntent)
        }
    }
}
