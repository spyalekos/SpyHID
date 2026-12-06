package com.spyalekos.spyhid.hid

/**
 * USB HID Keyboard Usage IDs and character-to-keystroke mapping
 * supporting English (US QWERTY) and Greek (standard Windows/Linux layout).
 */
object HidKeyMap {
    const val MOD_NONE: Byte = 0x00
    const val MOD_LEFT_CTRL: Int = 0x01
    const val MOD_LEFT_SHIFT: Int = 0x02
    const val MOD_LEFT_ALT: Int = 0x04
    const val MOD_LEFT_GUI: Int = 0x08

    // Special & Navigation keys
    const val KEY_ENTER: Byte = 0x28
    const val KEY_ESC: Byte = 0x29
    const val KEY_BACKSPACE: Byte = 0x2A
    const val KEY_TAB: Byte = 0x2B
    const val KEY_SPACE: Byte = 0x2C
    const val KEY_DELETE: Byte = 0x4C
    const val KEY_RIGHT: Byte = 0x4F
    const val KEY_LEFT: Byte = 0x50
    const val KEY_DOWN: Byte = 0x51
    const val KEY_UP: Byte = 0x52
    const val KEY_HOME: Byte = 0x4A
    const val KEY_PAGE_UP: Byte = 0x4B
    const val KEY_END: Byte = 0x4D
    const val KEY_PAGE_DOWN: Byte = 0x4E

    // Function keys
    const val KEY_F1: Byte = 0x3A
    const val KEY_F2: Byte = 0x3B
    const val KEY_F3: Byte = 0x3C
    const val KEY_F4: Byte = 0x3D
    const val KEY_F5: Byte = 0x3E
    const val KEY_F6: Byte = 0x3F
    const val KEY_F7: Byte = 0x40
    const val KEY_F8: Byte = 0x41
    const val KEY_F9: Byte = 0x42
    const val KEY_F10: Byte = 0x43
    const val KEY_F11: Byte = 0x44
    const val KEY_F12: Byte = 0x45

    // Common letter keys for shortcuts
    const val KEY_A: Byte = 0x04
    const val KEY_C: Byte = 0x06
    const val KEY_D: Byte = 0x07
    const val KEY_V: Byte = 0x19
    const val KEY_W: Byte = 0x1A
    const val KEY_X: Byte = 0x1B
    const val KEY_Z: Byte = 0x1D

    private const val KEY_SEMICOLON: Byte = 0x33 // Dead-key for Greek tonos (;)

    enum class CharScript { LATIN, GREEK, NEUTRAL }

    data class KeyStroke(val usageId: Byte, val modifier: Byte = 0)

    fun detectScript(ch: Char): CharScript = when {
        ch in 'a'..'z' || ch in 'A'..'Z' -> CharScript.LATIN
        ch in '\u0370'..'\u03FF' || ch in '\u1F00'..'\u1FFF' -> CharScript.GREEK
        else -> CharScript.NEUTRAL
    }

    private val asciiMap: Map<Char, KeyStroke> = mapOf(
        'a' to KeyStroke(0x04), 'b' to KeyStroke(0x05), 'c' to KeyStroke(0x06),
        'd' to KeyStroke(0x07), 'e' to KeyStroke(0x08), 'f' to KeyStroke(0x09),
        'g' to KeyStroke(0x0A), 'h' to KeyStroke(0x0B), 'i' to KeyStroke(0x0C),
        'j' to KeyStroke(0x0D), 'k' to KeyStroke(0x0E), 'l' to KeyStroke(0x0F),
        'm' to KeyStroke(0x10), 'n' to KeyStroke(0x11), 'o' to KeyStroke(0x12),
        'p' to KeyStroke(0x13), 'q' to KeyStroke(0x14), 'r' to KeyStroke(0x15),
        's' to KeyStroke(0x16), 't' to KeyStroke(0x17), 'u' to KeyStroke(0x18),
        'v' to KeyStroke(0x19), 'w' to KeyStroke(0x1A), 'x' to KeyStroke(0x1B),
        'y' to KeyStroke(0x1C), 'z' to KeyStroke(0x1D),

        '1' to KeyStroke(0x1E), '2' to KeyStroke(0x1F), '3' to KeyStroke(0x20),
        '4' to KeyStroke(0x21), '5' to KeyStroke(0x22), '6' to KeyStroke(0x23),
        '7' to KeyStroke(0x24), '8' to KeyStroke(0x25), '9' to KeyStroke(0x26),
        '0' to KeyStroke(0x27),

        '\n' to KeyStroke(KEY_ENTER),
        '\t' to KeyStroke(KEY_TAB),
        ' ' to KeyStroke(KEY_SPACE),

        '-' to KeyStroke(0x2D), '=' to KeyStroke(0x2E), '[' to KeyStroke(0x2F),
        ']' to KeyStroke(0x30), '\\' to KeyStroke(0x31), ';' to KeyStroke(0x33),
        '\'' to KeyStroke(0x34), '`' to KeyStroke(0x35), ',' to KeyStroke(0x36),
        '.' to KeyStroke(0x37), '/' to KeyStroke(0x38),

        '!' to KeyStroke(0x1E, MOD_LEFT_SHIFT.toByte()),
        '@' to KeyStroke(0x1F, MOD_LEFT_SHIFT.toByte()),
        '#' to KeyStroke(0x20, MOD_LEFT_SHIFT.toByte()),
        '$' to KeyStroke(0x21, MOD_LEFT_SHIFT.toByte()),
        '%' to KeyStroke(0x22, MOD_LEFT_SHIFT.toByte()),
        '^' to KeyStroke(0x23, MOD_LEFT_SHIFT.toByte()),
        '&' to KeyStroke(0x24, MOD_LEFT_SHIFT.toByte()),
        '*' to KeyStroke(0x25, MOD_LEFT_SHIFT.toByte()),
        '(' to KeyStroke(0x26, MOD_LEFT_SHIFT.toByte()),
        ')' to KeyStroke(0x27, MOD_LEFT_SHIFT.toByte()),
        '_' to KeyStroke(0x2D, MOD_LEFT_SHIFT.toByte()),
        '+' to KeyStroke(0x2E, MOD_LEFT_SHIFT.toByte()),
        '{' to KeyStroke(0x2F, MOD_LEFT_SHIFT.toByte()),
        '}' to KeyStroke(0x30, MOD_LEFT_SHIFT.toByte()),
        '|' to KeyStroke(0x31, MOD_LEFT_SHIFT.toByte()),
        ':' to KeyStroke(0x33, MOD_LEFT_SHIFT.toByte()),
        '"' to KeyStroke(0x34, MOD_LEFT_SHIFT.toByte()),
        '~' to KeyStroke(0x35, MOD_LEFT_SHIFT.toByte()),
        '<' to KeyStroke(0x36, MOD_LEFT_SHIFT.toByte()),
        '>' to KeyStroke(0x37, MOD_LEFT_SHIFT.toByte()),
        '?' to KeyStroke(0x38, MOD_LEFT_SHIFT.toByte())
    )

    // Standard Greek QWERTY mapping (Windows/Linux Greek layout)
    private val greekBaseMap: Map<Char, Byte> = mapOf(
        'α' to 0x04, 'β' to 0x05, 'ψ' to 0x06, 'δ' to 0x07, 'ε' to 0x08,
        'φ' to 0x09, 'γ' to 0x0A, 'η' to 0x0B, 'ι' to 0x0C, 'ξ' to 0x0D,
        'κ' to 0x0E, 'λ' to 0x0F, 'μ' to 0x10, 'ν' to 0x11, 'ο' to 0x12,
        'π' to 0x13, 'ρ' to 0x15, 'σ' to 0x16, 'τ' to 0x17, 'θ' to 0x18,
        'ω' to 0x19, 'ς' to 0x1A, 'χ' to 0x1B, 'υ' to 0x1C, 'ζ' to 0x1D
    )

    private val greekAccentedMap: Map<Char, Pair<Byte, Boolean>> = mapOf(
        'ά' to (0x04.toByte() to false),
        'έ' to (0x08.toByte() to false),
        'ή' to (0x0B.toByte() to false),
        'ί' to (0x0C.toByte() to false),
        'ό' to (0x12.toByte() to false),
        'ύ' to (0x1C.toByte() to false),
        'ώ' to (0x19.toByte() to false),
        'Ά' to (0x04.toByte() to true),
        'Έ' to (0x08.toByte() to true),
        'Ή' to (0x0B.toByte() to true),
        'Ί' to (0x0C.toByte() to true),
        'Ό' to (0x12.toByte() to true),
        'Ύ' to (0x1C.toByte() to true),
        'Ώ' to (0x19.toByte() to true)
    )

    private val greekDiaeresisMap: Map<Char, Pair<Byte, Boolean>> = mapOf(
        'ϊ' to (0x0C.toByte() to false),
        'ϋ' to (0x1C.toByte() to false),
        'Ϊ' to (0x0C.toByte() to true),
        'Ϋ' to (0x1C.toByte() to true)
    )

    fun mapCharToKeyStrokes(ch: Char): List<KeyStroke> {
        if (ch in 'A'..'Z') {
            val lower = asciiMap[ch.lowercaseChar()] ?: return emptyList()
            return listOf(KeyStroke(lower.usageId, MOD_LEFT_SHIFT.toByte()))
        }
        asciiMap[ch]?.let { return listOf(it) }

        greekAccentedMap[ch]?.let { (vowelUsage, isUpper) ->
            val mod = if (isUpper) MOD_LEFT_SHIFT.toByte() else MOD_NONE
            return listOf(KeyStroke(KEY_SEMICOLON), KeyStroke(vowelUsage, mod))
        }

        greekDiaeresisMap[ch]?.let { (vowelUsage, isUpper) ->
            val mod = if (isUpper) MOD_LEFT_SHIFT.toByte() else MOD_NONE
            return listOf(KeyStroke(KEY_SEMICOLON, MOD_LEFT_SHIFT.toByte()), KeyStroke(vowelUsage, mod))
        }

        val lowerGreek = ch.lowercaseChar()
        greekBaseMap[lowerGreek]?.let { usage ->
            val mod = if (ch != lowerGreek) MOD_LEFT_SHIFT.toByte() else MOD_NONE
            return listOf(KeyStroke(usage, mod))
        }

        return emptyList()
    }
}
