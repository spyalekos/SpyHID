package gr.spyalekos.spyhid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gr.spyalekos.spyhid.hid.BluetoothHidController
import gr.spyalekos.spyhid.hid.HidDescriptors
import gr.spyalekos.spyhid.hid.HidKeyMap
import gr.spyalekos.spyhid.hid.PcLanguage

private const val SENTINEL = "  "

@Composable
fun KeyboardPanel(
    activeModifiers: Int,
    pcLanguage: PcLanguage,
    inputHint: String,
    modifier: Modifier = Modifier
) {
    var inputValue by remember {
        mutableStateOf(TextFieldValue(SENTINEL, TextRange(SENTINEL.length)))
    }
    var sentUpToIndex by remember { mutableIntStateOf(SENTINEL.length) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SpyColors.Surface)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Live IME text box (Greek & English)
        OutlinedTextField(
            value = inputValue,
            onValueChange = { newValue ->
                val newText = newValue.text
                val comp = newValue.composition

                if (comp != null) {
                    // Voice typing / composing session: Gboard keeps the entire dictated phrase inside `composition`.
                    // Stream each completed word as soon as a space/punctuation appears, without resetting `inputValue`.
                    if (newText.length < sentUpToIndex) {
                        sentUpToIndex = newText.length.coerceAtLeast(SENTINEL.length)
                    }
                    val lastBoundary = newText.indexOfLast {
                        it == ' ' || it == '\n' || it == ',' || it == '.' || it == '!' || it == '?' || it == ';'
                    }
                    if (lastBoundary >= sentUpToIndex) {
                        val endIdx = lastBoundary + 1
                        val finalized = newText.substring(sentUpToIndex, endIdx)
                        if (finalized.isNotEmpty()) {
                            BluetoothHidController.sendText(finalized)
                            sentUpToIndex = endIdx
                        }
                    }
                    inputValue = newValue
                } else if (sentUpToIndex > SENTINEL.length) {
                    // Composing/voice session just ended (e.g., pause or Spacebar tap):
                    // Only flush characters strictly after `sentUpToIndex` if `newText` still holds the buffer.
                    if (newText.startsWith(SENTINEL) && sentUpToIndex < newText.length) {
                        val remaining = newText.substring(sentUpToIndex)
                        if (remaining.isNotEmpty() && remaining != " ") {
                            BluetoothHidController.sendText(remaining)
                        } else if (remaining == " ") {
                            BluetoothHidController.sendKeyTap(HidKeyMap.KEY_SPACE)
                        }
                    }
                    sentUpToIndex = SENTINEL.length
                    inputValue = TextFieldValue(SENTINEL, TextRange(SENTINEL.length))
                } else {
                    // Normal character-by-character typing & Backspace (unchanged)
                    when {
                        newText.length < SENTINEL.length -> {
                            val deletions = SENTINEL.length - newText.length
                            repeat(deletions) {
                                BluetoothHidController.sendKeyTap(HidKeyMap.KEY_BACKSPACE)
                            }
                        }
                        newText.length > SENTINEL.length -> {
                            val added = if (newText.startsWith(SENTINEL)) {
                                newText.substring(SENTINEL.length)
                            } else {
                                newText.trimStart(' ')
                            }
                            if (added.isNotEmpty()) {
                                BluetoothHidController.sendText(added)
                            }
                        }
                    }
                    sentUpToIndex = SENTINEL.length
                    inputValue = TextFieldValue(SENTINEL, TextRange(SENTINEL.length))
                }
            },
            placeholder = {
                Text(
                    inputHint,
                    color = SpyColors.TextSecondary,
                    fontSize = 13.sp
                )
            },
            singleLine = false,
            minLines = 2,
            maxLines = 2,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Send
            ),
            keyboardActions = KeyboardActions(
                onSend = { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_ENTER) }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SpyColors.Primary,
                unfocusedBorderColor = SpyColors.SurfaceVariant,
                focusedTextColor = SpyColors.TextPrimary,
                unfocusedTextColor = SpyColors.TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace) {
                        BluetoothHidController.sendKeyTap(HidKeyMap.KEY_BACKSPACE)
                        true
                    } else {
                        false
                    }
                }
        )

        // Modifiers row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModifierChip("Ctrl", activeModifiers and HidKeyMap.MOD_LEFT_CTRL != 0) {
                BluetoothHidController.toggleModifier(HidKeyMap.MOD_LEFT_CTRL)
            }
            ModifierChip("Shift", activeModifiers and HidKeyMap.MOD_LEFT_SHIFT != 0) {
                BluetoothHidController.toggleModifier(HidKeyMap.MOD_LEFT_SHIFT)
            }
            ModifierChip("Alt", activeModifiers and HidKeyMap.MOD_LEFT_ALT != 0) {
                BluetoothHidController.toggleModifier(HidKeyMap.MOD_LEFT_ALT)
            }
            ModifierChip("Win", activeModifiers and HidKeyMap.MOD_LEFT_GUI != 0) {
                BluetoothHidController.toggleModifier(HidKeyMap.MOD_LEFT_GUI)
            }
            KeyChip("Esc") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_ESC) }
            KeyChip("Tab") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_TAB) }
            KeyChip("⌫") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_BACKSPACE) }
            KeyChip("Del") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_DELETE) }
            KeyChip("Enter") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_ENTER) }
            KeyChip("🌐 ${pcLanguage.name}") { BluetoothHidController.switchPcLanguage() }
        }

        // Navigation & Media row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KeyChip("◀") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_LEFT) }
            KeyChip("▲") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_UP) }
            KeyChip("▼") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_DOWN) }
            KeyChip("▶") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_RIGHT) }
            KeyChip("Home") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_HOME) }
            KeyChip("End") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_END) }
            KeyChip("Vol-") { BluetoothHidController.sendMediaKey(HidDescriptors.MEDIA_VOL_DOWN) }
            KeyChip("Mute") { BluetoothHidController.sendMediaKey(HidDescriptors.MEDIA_MUTE) }
            KeyChip("Vol+") { BluetoothHidController.sendMediaKey(HidDescriptors.MEDIA_VOL_UP) }
            KeyChip("⏯") { BluetoothHidController.sendMediaKey(HidDescriptors.MEDIA_PLAY_PAUSE) }
        }

        // Quick PC shortcuts row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KeyChip("Ctrl+C") {
                BluetoothHidController.sendKeyTap(HidKeyMap.KEY_C, HidKeyMap.MOD_LEFT_CTRL.toByte())
            }
            KeyChip("Ctrl+V") {
                BluetoothHidController.sendKeyTap(HidKeyMap.KEY_V, HidKeyMap.MOD_LEFT_CTRL.toByte())
            }
            KeyChip("Ctrl+Z") {
                BluetoothHidController.sendKeyTap(HidKeyMap.KEY_Z, HidKeyMap.MOD_LEFT_CTRL.toByte())
            }
            KeyChip("Alt+Tab") {
                BluetoothHidController.sendKeyTap(HidKeyMap.KEY_TAB, HidKeyMap.MOD_LEFT_ALT.toByte())
            }
            KeyChip("Win+D") {
                BluetoothHidController.sendKeyTap(HidKeyMap.KEY_D, HidKeyMap.MOD_LEFT_GUI.toByte())
            }
            KeyChip("F5") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_F5) }
            KeyChip("F11") { BluetoothHidController.sendKeyTap(HidKeyMap.KEY_F11) }
        }
    }
}

@Composable
private fun ModifierChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) SpyColors.Primary else SpyColors.SurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) SpyColors.Background else SpyColors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun KeyChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SpyColors.SurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = SpyColors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
