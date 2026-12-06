package gr.spyalekos.spyhid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
                    text = "Συσκευές Bluetooth",
                    color = SpyColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Ανανέωση",
                        tint = SpyColors.Primary
                    )
                }
            }

            Text(
                text = if (isHidRegistered) {
                    "Προφίλ HID: Ενεργό (Ποντίκι & Πληκτρολόγιο)"
                } else {
                    "Προφίλ HID: Αρχικοποίηση..."
                },
                color = if (isHidRegistered) SpyColors.Connected else SpyColors.Warning,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedButton(
                onClick = onMakeDiscoverable,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Κάνε το κινητό ορατό (5 λεπτά) για νέο PC")
            }

            Text(
                text = "Συμβουλή: Αν το κινητό ήταν ήδη συζευγμένο στο PC πριν εγκατασταθεί το SpyHID, καταργήστε το από τα Windows/Linux και κάντε νέα σύζευξη όσο το SpyHID είναι ανοιχτό.",
                color = SpyColors.TextSecondary,
                fontSize = 12.sp
            )

            if (devices.isEmpty()) {
                Text(
                    text = "Δεν βρέθηκαν συζευγμένες συσκευές.",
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
                                    text = if (dev.isConnected) "Αποσύνδεση" else "Σύνδεση",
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
    autoSwitchLanguage: Boolean,
    pcLanguageShortcut: PcLanguageShortcut,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpyColors.Surface,
        title = {
            Text("Ρυθμίσεις Touchpad", color = SpyColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Ευαισθησία δείκτη: ${String.format("%.1f", sensitivity)}x",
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
                    text = "Ταχύτητα κύλισης: ${String.format("%.1f", scrollSpeed)}x",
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Αντίστροφη κύλιση", color = SpyColors.TextPrimary, fontSize = 14.sp)
                    Switch(
                        checked = invertScroll,
                        onCheckedChange = { BluetoothHidController.setInvertScroll(it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Αυτόματη εναλλαγή γλώσσας PC",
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
                    text = "Συντόμευση αλλαγής γλώσσας στο PC:",
                    color = SpyColors.TextSecondary,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { BluetoothHidController.setPcLanguageShortcut(PcLanguageShortcut.ALT_SHIFT) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pcLanguageShortcut == PcLanguageShortcut.ALT_SHIFT) {
                                SpyColors.Primary
                            } else {
                                SpyColors.SurfaceVariant
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "Alt + Shift",
                            color = if (pcLanguageShortcut == PcLanguageShortcut.ALT_SHIFT) {
                                SpyColors.Background
                            } else {
                                SpyColors.TextPrimary
                            },
                            fontSize = 12.sp
                        )
                    }
                    Button(
                        onClick = { BluetoothHidController.setPcLanguageShortcut(PcLanguageShortcut.WIN_SPACE) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pcLanguageShortcut == PcLanguageShortcut.WIN_SPACE) {
                                SpyColors.Primary
                            } else {
                                SpyColors.SurfaceVariant
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "Win + Space",
                            color = if (pcLanguageShortcut == PcLanguageShortcut.WIN_SPACE) {
                                SpyColors.Background
                            } else {
                                SpyColors.TextPrimary
                            },
                            fontSize = 12.sp
                        )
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
                Text("Κλείσιμο", color = SpyColors.Primary)
            }
        }
    )
}

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpyColors.Surface,
        title = {
            Text("Βοήθεια SpyHID", color = SpyColors.TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Σύνδεση με Windows / Linux",
                    color = SpyColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "1. Πατήστε το εικονίδιο Bluetooth επάνω δεξιά και επιλέξτε «Κάνε το κινητό ορατό».\n" +
                        "2. Κάντε σύζευξη (Pair) από τις ρυθμίσεις Bluetooth του υπολογιστή.\n" +
                        "3. Επιλέξτε τον υπολογιστή σας στη λίστα και πατήστε Σύνδεση.",
                    color = SpyColors.TextPrimary,
                    fontSize = 13.sp
                )

                Text(
                    text = "Χειρονομίες Touchpad",
                    color = SpyColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "• Απλή αφή: Αριστερό κλικ\n" +
                        "• Διπλή αφή & κράτημα: Σύρσιμο (Drag & Drop)\n" +
                        "• Αφή με 2 δάχτυλα: Δεξί κλικ\n" +
                        "• Κίνηση με 2 δάχτυλα: Κύλιση (Scroll)",
                    color = SpyColors.TextPrimary,
                    fontSize = 13.sp
                )

                Text(
                    text = "Πληκτρολόγιο & Ελληνικά",
                    color = SpyColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "Υποστηρίζει Ελληνικά (με τόνους & διαλυτικά), Αγγλικά και Backspace (⌫). " +
                        "Η εναλλαγή γλώσσας στον υπολογιστή γίνεται αυτόματα (Alt+Shift ή Win+Space από τις Ρυθμίσεις) ή χειροκίνητα με το κουμπί 🌐.",
                    color = SpyColors.TextPrimary,
                    fontSize = 13.sp
                )

                OutlinedButton(
                    onClick = { uriHandler.openUri("https://github.com/spyalekos") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Δημιουργός: Spyalekos",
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
                Text("Κλείσιμο", color = SpyColors.Primary)
            }
        }
    )
}
