package com.spyalekos.spyhid.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Keyboard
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spyalekos.spyhid.hid.BluetoothHidController
import com.spyalekos.spyhid.hid.HidConnectionState
import com.spyalekos.spyhid.hid.HidDescriptors

@Composable
fun SpyHidApp(
    onRequestPermissions: () -> Unit,
    onRequestEnableBluetooth: () -> Unit,
    onRequestDiscoverable: () -> Unit
) {
    val state by BluetoothHidController.state.collectAsState()
    val context = LocalContext.current

    var showKeyboard by remember { mutableStateOf(false) }
    var showDevices by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpyColors.Background)
            .systemBarsPadding()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top status bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SpyColors.Surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Column {
                    Text(
                        text = "SpyHID",
                        color = SpyColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = state.statusMessage,
                        color = SpyColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    BluetoothHidController.refreshPairedDevices(context)
                    showDevices = true
                }) {
                    Icon(
                        imageVector = Icons.Default.Bluetooth,
                        contentDescription = "Συσκευές",
                        tint = SpyColors.Primary
                    )
                }
                IconButton(onClick = { showKeyboard = !showKeyboard }) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "Πληκτρολόγιο",
                        tint = if (showKeyboard) SpyColors.Primary else SpyColors.TextSecondary
                    )
                }
                IconButton(onClick = { showSettings = true }) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Ρυθμίσεις",
                        tint = SpyColors.TextSecondary
                    )
                }
                IconButton(onClick = { showHelp = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "Βοήθεια",
                        tint = SpyColors.TextSecondary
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
                        "Απαιτούνται δικαιώματα Bluetooth."
                    } else {
                        "Το Bluetooth είναι απενεργοποιημένο."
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
                        text = if (!state.hasPermissions) "Άδεια" else "Ενεργοποίηση",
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
            isConnected = state.connectionState == HidConnectionState.CONNECTED,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Left / Middle / Right Mouse Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MouseButton(
                label = "Αριστερό",
                buttonMask = HidDescriptors.MOUSE_LEFT,
                modifier = Modifier.weight(1f)
            )
            MouseButton(
                label = "Μεσαίο",
                buttonMask = HidDescriptors.MOUSE_MIDDLE,
                modifier = Modifier.weight(0.55f)
            )
            MouseButton(
                label = "Δεξί",
                buttonMask = HidDescriptors.MOUSE_RIGHT,
                modifier = Modifier.weight(1f)
            )
        }

        // Collapsible Keyboard & Shortcuts Panel
        AnimatedVisibility(visible = showKeyboard) {
            KeyboardPanel(
                activeModifiers = state.activeModifiers,
                pcLanguage = state.pcLanguage
            )
        }
    }

    if (showDevices) {
        DevicePickerSheet(
            devices = state.pairedDevices,
            isHidRegistered = state.isHidRegistered,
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
            autoSwitchLanguage = state.autoSwitchLanguage,
            pcLanguageShortcut = state.pcLanguageShortcut,
            onDismiss = { showSettings = false }
        )
    }

    if (showHelp) {
        HelpDialog(onDismiss = { showHelp = false })
    }
}

@Composable
private fun MouseButton(
    label: String,
    buttonMask: Int,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) SpyColors.Primary.copy(alpha = 0.3f) else SpyColors.Surface)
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
