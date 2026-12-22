package gr.spyalekos.spyhid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gr.spyalekos.spyhid.BuildConfig
import gr.spyalekos.spyhid.hid.BluetoothHidController
import gr.spyalekos.spyhid.hid.PairedDeviceUi
import gr.spyalekos.spyhid.hid.PcLanguageShortcut

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicePickerSheet(
    devices: List<PairedDeviceUi>,
    isHidRegistered: Boolean,
    s: AppStrings,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onMakeDiscoverable: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SpyColors.Surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.btDevicesTitle,
                    color = SpyColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = s.refreshCd,
                        tint = SpyColors.Primary
                    )
                }
            }

            Text(
                text = if (isHidRegistered) {
                    s.hidActive
                } else {
                    s.hidInitializing
                },
                color = if (isHidRegistered) SpyColors.Connected else SpyColors.Warning,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedButton(
                onClick = onMakeDiscoverable,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(s.makeDiscoverable)
            }

            Text(
                text = s.pairTip,
                color = SpyColors.TextSecondary,
                fontSize = 12.sp
            )

            if (devices.isEmpty()) {
                Text(
                    text = s.noPairedDevices,
                    color = SpyColors.TextSecondary,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(devices, key = { it.address }) { dev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SpyColors.Background)
                                .clickable {
                                    if (dev.isConnected) {
                                        BluetoothHidController.disconnect()
                                    } else {
                                        BluetoothHidController.connect(dev.address)
                                    }
                                    onDismiss()
                                }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dev.name,
                                    color = SpyColors.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = dev.address,
                                    color = SpyColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Button(
                                onClick = {
                                    if (dev.isConnected) {
                                        BluetoothHidController.disconnect()
                                    } else {
                                        BluetoothHidController.connect(dev.address)
                                    }
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (dev.isConnected) SpyColors.Error else SpyColors.Primary
                                )
                            ) {
                                Text(
                                    text = if (dev.isConnected) s.disconnect else s.connect,
                                    color = if (dev.isConnected) SpyColors.TextPrimary else SpyColors.Background,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun SettingsDialog(
    sensitivity: Float,
    scrollSpeed: Float,
    invertScroll: Boolean,
    pinchZoomEnabled: Boolean,
    touchTrailEnabled: Boolean,
    keyDelayMs: Int,
    autoSwitchLanguage: Boolean,
    pcLanguageShortcut: PcLanguageShortcut,
    s: AppStrings,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpyColors.Surface,
        title = {
            Text(s.settingsTitle, color = SpyColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = s.pointerSensitivity(sensitivity),
                    color = SpyColors.TextPrimary,
                    fontSize = 14.sp
                )
                Slider(
                    value = sensitivity,
                    onValueChange = { BluetoothHidController.setSensitivity(it) },
                    valueRange = 0.5f..3.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = SpyColors.Primary,
                        activeTrackColor = SpyColors.Primary
                    )
                )

                Text(
                    text = s.scrollSpeed(scrollSpeed),
                    color = SpyColors.TextPrimary,
                    fontSize = 14.sp
                )
                Slider(
                    value = scrollSpeed,
                    onValueChange = { BluetoothHidController.setScrollSpeed(it) },
                    valueRange = 0.5f..3.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = SpyColors.Primary,
                        activeTrackColor = SpyColors.Primary
                    )
                )

                Text(
                    text = "${s.keyDelay}: ${keyDelayMs} ms",
                    color = SpyColors.TextPrimary,
                    fontSize = 14.sp
                )
                Slider(
                    value = keyDelayMs.toFloat(),
                    onValueChange = { BluetoothHidController.setKeyDelayMs(it.toInt()) },
                    valueRange = 4f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = SpyColors.Primary,
                        activeTrackColor = SpyColors.Primary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.invertScroll, color = SpyColors.TextPrimary, fontSize = 14.sp)
                    Switch(
                        checked = invertScroll,
                        onCheckedChange = { BluetoothHidController.setInvertScroll(it) }
                    )
                }

                Text(
                    text = "${s.keyDelay}: ${keyDelayMs} ms",
                    color = SpyColors.TextPrimary,
                    fontSize = 14.sp
                )
                Slider(
                    value = keyDelayMs.toFloat(),
                    onValueChange = { BluetoothHidController.setKeyDelayMs(it.toInt()) },
                    valueRange = 4f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = SpyColors.Primary,
                        activeTrackColor = SpyColors.Primary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        s.pinchZoom,
                        color = SpyColors.TextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = pinchZoomEnabled,
                        onCheckedChange = { BluetoothHidController.setPinchZoomEnabled(it) }
                    )
                }

                Text(
                    text = "${s.keyDelay}: ${keyDelayMs} ms",
                    color = SpyColors.TextPrimary,
                    fontSize = 14.sp
                )
                Slider(
                    value = keyDelayMs.toFloat(),
                    onValueChange = { BluetoothHidController.setKeyDelayMs(it.toInt()) },
                    valueRange = 4f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = SpyColors.Primary,
                        activeTrackColor = SpyColors.Primary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        s.touchTrail,
                        color = SpyColors.TextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = touchTrailEnabled,
                        onCheckedChange = { BluetoothHidController.setTouchTrailEnabled(it) }
                    )
                }

                Text(
                    text = "${s.keyDelay}: ${keyDelayMs} ms",
                    color = SpyColors.TextPrimary,
                    fontSize = 14.sp
                )
                Slider(
                    value = keyDelayMs.toFloat(),
                    onValueChange = { BluetoothHidController.setKeyDelayMs(it.toInt()) },
                    valueRange = 4f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = SpyColors.Primary,
                        activeTrackColor = SpyColors.Primary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        s.autoSwitchPcLang,
                        color = SpyColors.TextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoSwitchLanguage,
                        onCheckedChange = { BluetoothHidController.setAutoSwitchLanguage(it) }
                    )
                }

                Text(
                    text = s.pcLangShortcut,
                    color = SpyColors.TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "${s.keyDelay}: ${keyDelayMs} ms",
                    color = SpyColors.TextPrimary,
                    fontSize = 14.sp
                )
                Slider(
                    value = keyDelayMs.toFloat(),
                    onValueChange = { BluetoothHidController.setKeyDelayMs(it.toInt()) },
                    valueRange = 4f..50f,
                    colors = SliderDefaults.colors(
                        thumbColor = SpyColors.Primary,
                        activeTrackColor = SpyColors.Primary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val shortcuts = listOf(
                        PcLanguageShortcut.ALT_SHIFT to "Alt+Shift",
                        PcLanguageShortcut.WIN_SPACE to "Win+Space",
                        PcLanguageShortcut.CTRL_SPACE to "Ctrl+Space"
                    )
                    shortcuts.forEach { (shortcut, label) ->
                        val selected = pcLanguageShortcut == shortcut
                        Button(
                            onClick = { BluetoothHidController.setPcLanguageShortcut(shortcut) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) SpyColors.Primary else SpyColors.SurfaceVariant
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) SpyColors.Background else SpyColors.TextPrimary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = "SpyHID v${BuildConfig.VERSION_NAME} • Copyright (C) 2026 SpyAlekos",
                    color = SpyColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = SpyColors.Primary)
            }
        }
    )
}

@Composable
fun HelpDialog(s: AppStrings, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpyColors.Surface,
        title = {
            Text(s.helpTitle, color = SpyColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = s.helpConnectTitle,
                    color = SpyColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = s.helpConnectBody,
                    color = SpyColors.TextPrimary,
                    fontSize = 13.sp
                )

                Text(
                    text = s.helpGesturesTitle,
                    color = SpyColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = s.helpGesturesBody,
                    color = SpyColors.TextPrimary,
                    fontSize = 13.sp
                )

                Text(
                    text = s.helpKeyboardTitle,
                    color = SpyColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = s.helpKeyboardBody,
                    color = SpyColors.TextPrimary,
                    fontSize = 13.sp
                )

                OutlinedButton(
                    onClick = { uriHandler.openUri("https://github.com/spyalekos") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.creatorLabel,
                        color = SpyColors.Primary,
                        fontSize = 12.sp
                    )
                }

                Text(
                    text = "SpyHID v${BuildConfig.VERSION_NAME} • Copyright (C) 2026 SpyAlekos",
                    color = SpyColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = SpyColors.Primary)
            }
        }
    )
}
