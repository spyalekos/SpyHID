package com.spyalekos.spyhid.hid

/**
 * Standard USB/Bluetooth HID Composite Descriptor:
 * - Report ID 1: 3-button Mouse + relative X/Y + vertical Wheel
 * - Report ID 2: 6-Key Rollover Keyboard + LED Output
 * - Report ID 3: Consumer Control (Media & Volume keys)
 */
object HidDescriptors {
    const val REPORT_ID_MOUSE: Byte = 1
    const val REPORT_ID_KEYBOARD: Byte = 2
    const val REPORT_ID_CONSUMER: Byte = 3

    const val MOUSE_LEFT: Int = 0x01
    const val MOUSE_RIGHT: Int = 0x02
    const val MOUSE_MIDDLE: Int = 0x04

    const val MEDIA_PLAY_PAUSE: Int = 0x01
    const val MEDIA_NEXT: Int = 0x02
    const val MEDIA_PREV: Int = 0x04
    const val MEDIA_STOP: Int = 0x08
    const val MEDIA_VOL_UP: Int = 0x10
    const val MEDIA_VOL_DOWN: Int = 0x20
    const val MEDIA_MUTE: Int = 0x40

    val COMPOSITE_HID_DESCRIPTOR: ByteArray = byteArrayOf(
        // === MOUSE (Report ID 1) ===
        0x05, 0x01,       // Usage Page (Generic Desktop)
        0x09, 0x02,       // Usage (Mouse)
        0xA1.toByte(), 0x01, // Collection (Application)
        0x85.toByte(), REPORT_ID_MOUSE, // Report ID (1)
        0x09, 0x01,       //   Usage (Pointer)
        0xA1.toByte(), 0x00, //   Collection (Physical)
        0x05, 0x09,       //     Usage Page (Buttons)
        0x19, 0x01,       //     Usage Minimum (1)
        0x29, 0x03,       //     Usage Maximum (3)
        0x15, 0x00,       //     Logical Minimum (0)
        0x25, 0x01,       //     Logical Maximum (1)
        0x95.toByte(), 0x03, //     Report Count (3)
        0x75, 0x01,       //     Report Size (1)
        0x81.toByte(), 0x02, //     Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01, //     Report Count (1)
        0x75, 0x05,       //     Report Size (5) - padding
        0x81.toByte(), 0x01, //     Input (Constant)
        0x05, 0x01,       //     Usage Page (Generic Desktop)
        0x09, 0x30,       //     Usage (X)
        0x09, 0x31,       //     Usage (Y)
        0x09, 0x38,       //     Usage (Wheel)
        0x15, 0x81.toByte(), //     Logical Minimum (-127)
        0x25, 0x7F,       //     Logical Maximum (127)
        0x75, 0x08,       //     Report Size (8)
        0x95.toByte(), 0x03, //     Report Count (3)
        0x81.toByte(), 0x06, //     Input (Data, Variable, Relative)
        0xC0.toByte(),    //   End Collection
        0xC0.toByte(),    // End Collection

        // === KEYBOARD (Report ID 2) ===
        0x05, 0x01,       // Usage Page (Generic Desktop)
        0x09, 0x06,       // Usage (Keyboard)
        0xA1.toByte(), 0x01, // Collection (Application)
        0x85.toByte(), REPORT_ID_KEYBOARD, // Report ID (2)
        0x05, 0x07,       //   Usage Page (Key Codes)
        0x19, 0xE0.toByte(), //   Usage Minimum (224 - Left Control)
        0x29, 0xE7.toByte(), //   Usage Maximum (231 - Right GUI)
        0x15, 0x00,       //   Logical Minimum (0)
        0x25, 0x01,       //   Logical Maximum (1)
        0x75, 0x01,       //   Report Size (1)
        0x95.toByte(), 0x08, //   Report Count (8)
        0x81.toByte(), 0x02, //   Input (Data, Variable, Absolute) - Modifier byte
        0x95.toByte(), 0x01, //   Report Count (1)
        0x75, 0x08,       //   Report Size (8)
        0x81.toByte(), 0x01, //   Input (Constant) - Reserved byte
        0x95.toByte(), 0x05, //   Report Count (5)
        0x75, 0x01,       //   Report Size (1)
        0x05, 0x08,       //   Usage Page (LEDs)
        0x19, 0x01,       //   Usage Minimum (Num Lock)
        0x29, 0x05,       //   Usage Maximum (Kana)
        0x91.toByte(), 0x02, //   Output (Data, Variable, Absolute)
        0x95.toByte(), 0x01, //   Report Count (1)
        0x75, 0x03,       //   Report Size (3)
        0x91.toByte(), 0x01, //   Output (Constant)
        0x95.toByte(), 0x06, //   Report Count (6)
        0x75, 0x08,       //   Report Size (8)
        0x15, 0x00,       //   Logical Minimum (0)
        0x25, 0x65,       //   Logical Maximum (101)
        0x05, 0x07,       //   Usage Page (Key Codes)
        0x19, 0x00,       //   Usage Minimum (0)
        0x29, 0x65,       //   Usage Maximum (101)
        0x81.toByte(), 0x00, //   Input (Data, Array) - 6 keycodes
        0xC0.toByte(),    // End Collection

        // === CONSUMER CONTROL / MEDIA (Report ID 3) ===
        0x05, 0x0C,       // Usage Page (Consumer)
        0x09, 0x01,       // Usage (Consumer Control)
        0xA1.toByte(), 0x01, // Collection (Application)
        0x85.toByte(), REPORT_ID_CONSUMER, // Report ID (3)
        0x15, 0x00,       //   Logical Minimum (0)
        0x25, 0x01,       //   Logical Maximum (1)
        0x75, 0x01,       //   Report Size (1)
        0x95.toByte(), 0x07, //   Report Count (7)
        0x09, 0xCD.toByte(), //   Usage (Play/Pause)        - bit 0
        0x09, 0xB5.toByte(), //   Usage (Scan Next Track)   - bit 1
        0x09, 0xB6.toByte(), //   Usage (Scan Prev Track)   - bit 2
        0x09, 0xB7.toByte(), //   Usage (Stop)              - bit 3
        0x09, 0xE9.toByte(), //   Usage (Volume Increment)  - bit 4
        0x09, 0xEA.toByte(), //   Usage (Volume Decrement)  - bit 5
        0x09, 0xE2.toByte(), //   Usage (Mute)              - bit 6
        0x81.toByte(), 0x02, //   Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01, //   Report Count (1)
        0x75, 0x01,       //   Report Size (1) - padding
        0x81.toByte(), 0x01, //   Input (Constant)
        0xC0.toByte()     // End Collection
    )
}
