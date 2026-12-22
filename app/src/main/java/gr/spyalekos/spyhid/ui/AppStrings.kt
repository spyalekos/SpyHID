package gr.spyalekos.spyhid.ui

enum class AppLang(val code: String) {
    EL("el"),
    EN("en");

    fun toggle(): AppLang = if (this == EL) EN else EL

    companion object {
        fun fromCode(code: String?): AppLang =
            if (code == EN.code) EN else EL
    }
}

data class AppStrings(
    val devicesCd: String,
    val keyboardCd: String,
    val settingsCd: String,
    val helpCd: String,
    val languageCd: String,
    val permRequiredBanner: String,
    val btDisabledBanner: String,
    val grantPermBtn: String,
    val enableBtBtn: String,
    val leftBtn: String,
    val middleBtn: String,
    val rightBtn: String,
    val touchpadHint: String,
    val keyboardHint: String,
    // Devices dialog
    val btDevicesTitle: String,
    val refreshCd: String,
    val hidActive: String,
    val hidInitializing: String,
    val makeDiscoverable: String,
    val pairTip: String,
    val noPairedDevices: String,
    val disconnect: String,
    val connect: String,
    // Settings dialog
    val settingsTitle: String,
    val pointerSensitivity: (Float) -> String,
    val scrollSpeed: (Float) -> String,
    val invertScroll: String,
    val pinchZoom: String,
    val touchTrail: String,
    val keyDelay: String,
    val autoSwitchPcLang: String,
    val pcLangShortcut: String,
    val nightMode: String,
    val close: String,
    // Help dialog
    val helpTitle: String,
    val helpConnectTitle: String,
    val helpConnectBody: String,
    val helpGesturesTitle: String,
    val helpGesturesBody: String,
    val helpKeyboardTitle: String,
    val helpKeyboardBody: String,
    val creatorLabel: String
)

fun stringsFor(lang: AppLang): AppStrings = when (lang) {
    AppLang.EL -> AppStrings(
        devicesCd = "Συσκευές",
        keyboardCd = "Πληκτρολόγιο",
        settingsCd = "Ρυθμίσεις",
        helpCd = "Βοήθεια",
        languageCd = "Αλλαγή γλώσσας (EL/EN)",
        permRequiredBanner = "Απαιτούνται δικαιώματα Bluetooth.",
        btDisabledBanner = "Το Bluetooth είναι απενεργοποιημένο.",
        grantPermBtn = "Άδεια",
        enableBtBtn = "Ενεργοποίηση",
        leftBtn = "Αριστερό",
        middleBtn = "Μεσαίο",
        rightBtn = "Δεξί",
        touchpadHint = "Αφή: Αριστερό κλικ  •  Διπλή αφή & κράτημα: Σύρσιμο\n2 δάχτυλα: Δεξί κλικ & Κύλιση",
        keyboardHint = "Πληκτρολογήστε εδώ (Ελληνικά / English)...",
        btDevicesTitle = "Συσκευές Bluetooth",
        refreshCd = "Ανανέωση",
        hidActive = "Προφίλ HID: Ενεργό (Ποντίκι & Πληκτρολόγιο)",
        hidInitializing = "Προφίλ HID: Αρχικοποίηση...",
        makeDiscoverable = "Κάνε το κινητό ορατό (5 λεπτά) για νέο PC",
        pairTip = "Συμβουλή: Αν το κινητό ήταν ήδη συζευγμένο στο PC πριν εγκατασταθεί το SpyHID, καταργήστε το από τα Windows/Linux και κάντε νέα σύζευξη όσο το SpyHID είναι ανοιχτό.",
        noPairedDevices = "Δεν βρέθηκαν συζευγμένες συσκευές.",
        disconnect = "Αποσύνδεση",
        connect = "Σύνδεση",
        settingsTitle = "Ρυθμίσεις Touchpad",
        pointerSensitivity = { v -> "Ευαισθησία δείκτη: ${String.format("%.1f", v)}x" },
        scrollSpeed = { v -> "Ταχύτητα κύλισης: ${String.format("%.1f", v)}x" },
        invertScroll = "Αντίστροφη κύλιση",
        pinchZoom = "Ζουμ με 2 δάχτυλα (Pinch)",
        touchTrail = "Ίχνος δαχτύλου (1 δευτ.)",
        keyDelay = "Καθυστέρηση πλήκτρων",
        autoSwitchPcLang = "Αυτόματη εναλλαγή γλώσσας PC",
        pcLangShortcut = "Συντόμευση αλλαγής γλώσσας στο PC:",
        nightMode = "Λειτουργία νύχτας",
        close = "Κλείσιμο",
        helpTitle = "Βοήθεια SpyHID",
        helpConnectTitle = "Σύνδεση με Windows / Linux",
        helpConnectBody = "1. Πατήστε το εικονίδιο Bluetooth επάνω δεξιά και επιλέξτε «Κάνε το κινητό ορατό».\n" +
            "2. Κάντε σύζευξη (Pair) από τις ρυθμίσεις Bluetooth του υπολογιστή.\n" +
            "3. Επιλέξτε τον υπολογιστή σας στη λίστα και πατήστε Σύνδεση.",
        helpGesturesTitle = "Χειρονομίες Touchpad",
        helpGesturesBody = "• Απλή αφή: Αριστερό κλικ\n" +
            "• Διπλή αφή & κράτημα: Σύρσιμο (Drag & Drop)\n" +
            "• Αφή με 2 δάχτυλα: Δεξί κλικ\n" +
            "• Κίνηση με 2 δάχτυλα: Κύλιση (Scroll)",
        helpKeyboardTitle = "Πληκτρολόγιο & Ελληνικά",
        helpKeyboardBody = "Υποστηρίζει Ελληνικά (με τόνους & διαλυτικά), Αγγλικά και Backspace (⌫). " +
            "Η εναλλαγή γλώσσας στον υπολογιστή γίνεται αυτόματα (Alt+Shift ή Win+Space από τις Ρυθμίσεις) ή χειροκίνητα με το κουμπί 🌐.",
        creatorLabel = "Δημιουργός: Spyalekos"
    )

    AppLang.EN -> AppStrings(
        devicesCd = "Devices",
        keyboardCd = "Keyboard",
        settingsCd = "Settings",
        helpCd = "Help",
        languageCd = "Switch language (EL/EN)",
        permRequiredBanner = "Bluetooth permissions are required.",
        btDisabledBanner = "Bluetooth is turned off.",
        grantPermBtn = "Grant",
        enableBtBtn = "Enable",
        leftBtn = "Left",
        middleBtn = "Middle",
        rightBtn = "Right",
        touchpadHint = "Tap: Left click  •  Double-tap & hold: Drag\n2 fingers: Right click & Scroll",
        keyboardHint = "Type here (English / Ελληνικά)...",
        btDevicesTitle = "Bluetooth Devices",
        refreshCd = "Refresh",
        hidActive = "HID Profile: Active (Mouse & Keyboard)",
        hidInitializing = "HID Profile: Initializing...",
        makeDiscoverable = "Make phone discoverable (5 min) for new PC",
        pairTip = "Tip: If your phone was already paired with the PC before installing SpyHID, remove it from Windows/Linux and pair again while SpyHID is open.",
        noPairedDevices = "No paired devices found.",
        disconnect = "Disconnect",
        connect = "Connect",
        settingsTitle = "Touchpad Settings",
        pointerSensitivity = { v -> "Pointer sensitivity: ${String.format("%.1f", v)}x" },
        scrollSpeed = { v -> "Scroll speed: ${String.format("%.1f", v)}x" },
        invertScroll = "Invert scroll",
        pinchZoom = "Pinch-to-zoom (2 fingers)",
        touchTrail = "Touch trail (1 sec)",
        keyDelay = "Key delay",
        autoSwitchPcLang = "Auto-switch PC language",
        pcLangShortcut = "PC language switch shortcut:",
        nightMode = "Night mode",
        close = "Close",
        helpTitle = "SpyHID Help",
        helpConnectTitle = "Connect to Windows / Linux",
        helpConnectBody = "1. Tap the Bluetooth icon at the top right and select \"Make phone discoverable\".\n" +
            "2. Pair from your computer's Bluetooth settings.\n" +
            "3. Select your computer from the list and tap Connect.",
        helpGesturesTitle = "Touchpad Gestures",
        helpGesturesBody = "• Single tap: Left click\n" +
            "• Double-tap & hold: Drag & Drop\n" +
            "• 2-finger tap: Right click\n" +
            "• 2-finger drag: Scroll",
        helpKeyboardTitle = "Keyboard & Greek Support",
        helpKeyboardBody = "Supports Greek (with accents & diaeresis), English, and Backspace (⌫). " +
            "PC language switching happens automatically (Alt+Shift or Win+Space in Settings) or manually with the 🌐 button.",
        creatorLabel = "Creator: Spyalekos"
    )
}

fun localizeStatusMessage(raw: String, lang: AppLang): String {
    if (lang == AppLang.EL) return raw
    return when {
        raw.startsWith("Συνδεδεμένο: ") -> "Connected: ${raw.removePrefix("Συνδεδεμένο: ")}"
        raw.startsWith("Σύνδεση με ") -> "Connecting to ${raw.removePrefix("Σύνδεση με ")}"
        raw == "Αποσυνδεδεμένο" -> "Disconnected"
        raw == "Αρχικοποίηση..." -> "Initializing..."
        raw == "Έτοιμο για σύνδεση Bluetooth" -> "Ready for Bluetooth connection"
        raw == "Το προφίλ HID απενεργοποιήθηκε" -> "HID profile disabled"
        raw == "Η υπηρεσία HID αποσυνδέθηκε" -> "HID service disconnected"
        raw == "Η συσκευή δεν υποστηρίζει Bluetooth" -> "Device does not support Bluetooth"
        raw == "Απαιτούνται δικαιώματα Bluetooth" -> "Bluetooth permissions required"
        raw == "Ενεργοποιήστε το Bluetooth" -> "Enable Bluetooth"
        raw == "Το προφίλ HID δεν είναι έτοιμο ακόμη" -> "HID profile not ready yet"
        raw.startsWith("Χρονικό όριο") -> "Timeout — remove phone from PC & pair again"
        raw.startsWith("Αποτυχία σύνδεσης") -> "Connection failed — pair again on PC"
        else -> raw
    }
}
