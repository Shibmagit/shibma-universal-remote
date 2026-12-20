package com.shibma.remote.core.model

/**
 * Universal hardware-independent remote command emitted by every button in the UI.
 * Transports (Android TV v2, Wi-Fi ADB, Bluetooth HID, Multi-Brand IR, Shibma UDP Bridge)
 * translate each action into their native wire representation.
 */
enum class RemoteAction(
    val label: String,
    val androidKeyCode: Int,
    val linuxScancode: Int? = null,
    val hidKeyboardUsage: Int? = null,
    val hidModifier: Int = 0,
    val hidConsumerUsage: Int? = null,
    val appLinkUrl: String? = null
) {
    // Power & Source
    POWER("Power", 26, linuxScancode = 116, hidConsumerUsage = 0x0030),
    TV_INPUT("Input", 178, linuxScancode = 138, hidConsumerUsage = 0x01BB),
    HDMI_1("HDMI 1", 243),
    HDMI_2("HDMI 2", 244),
    HDMI_3("HDMI 3", 245),

    // Navigation
    UP("Up", 19, linuxScancode = 103, hidKeyboardUsage = 0x52),
    DOWN("Down", 20, linuxScancode = 108, hidKeyboardUsage = 0x51),
    LEFT("Left", 21, linuxScancode = 105, hidKeyboardUsage = 0x50),
    RIGHT("Right", 22, linuxScancode = 106, hidKeyboardUsage = 0x4F),
    OK("OK", 23, linuxScancode = 28, hidKeyboardUsage = 0x28),
    BACK("Back", 4, linuxScancode = 158, hidConsumerUsage = 0x0224),
    HOME("Home", 3, linuxScancode = 102, hidConsumerUsage = 0x0223),
    MENU("Menu", 82, linuxScancode = 139, hidConsumerUsage = 0x0040),
    INFO("Info", 165, linuxScancode = 358, hidConsumerUsage = 0x0044),
    SEARCH("Search", 84, linuxScancode = 217, hidConsumerUsage = 0x0221),
    SETTINGS("Settings", 176, linuxScancode = 141),
    ALL_APPS("All Apps", 284, linuxScancode = 172),
    MOUSE_TOGGLE("Mouse", 0, linuxScancode = 272),

    // Volume & Channel
    VOL_UP("Vol +", 24, linuxScancode = 115, hidConsumerUsage = 0x00E9),
    VOL_DOWN("Vol -", 25, linuxScancode = 114, hidConsumerUsage = 0x00EA),
    MUTE("Mute", 164, linuxScancode = 113, hidConsumerUsage = 0x00E2),
    CH_UP("CH +", 166, linuxScancode = 402, hidConsumerUsage = 0x009C),
    CH_DOWN("CH -", 167, linuxScancode = 403, hidConsumerUsage = 0x009D),

    // Media Playback
    PLAY_PAUSE("Play/Pause", 85, linuxScancode = 164, hidConsumerUsage = 0x00CD),
    PAUSE("Pause", 127, linuxScancode = 119, hidConsumerUsage = 0x00B1),
    STOP("Stop", 86, linuxScancode = 128, hidConsumerUsage = 0x00B7),
    REWIND("Rewind", 89, linuxScancode = 168, hidConsumerUsage = 0x00B4),
    FAST_FORWARD("Forward", 90, linuxScancode = 208, hidConsumerUsage = 0x00B3),
    PREVIOUS("Previous", 88, linuxScancode = 165, hidConsumerUsage = 0x00B6),
    NEXT("Next", 87, linuxScancode = 163, hidConsumerUsage = 0x00B5),
    RECORD("Record", 130, linuxScancode = 167, hidConsumerUsage = 0x00B2),

    // Color Keys
    COLOR_RED("Red", 183, linuxScancode = 398),
    COLOR_GREEN("Green", 184, linuxScancode = 399),
    COLOR_YELLOW("Yellow", 185, linuxScancode = 400),
    COLOR_BLUE("Blue", 186, linuxScancode = 401),

    // Numpad & Text Keys
    NUM_0("0", 7, linuxScancode = 11, hidKeyboardUsage = 0x27),
    NUM_1("1", 8, linuxScancode = 2, hidKeyboardUsage = 0x1E),
    NUM_2("2", 9, linuxScancode = 3, hidKeyboardUsage = 0x1F),
    NUM_3("3", 10, linuxScancode = 4, hidKeyboardUsage = 0x20),
    NUM_4("4", 11, linuxScancode = 5, hidKeyboardUsage = 0x21),
    NUM_5("5", 12, linuxScancode = 6, hidKeyboardUsage = 0x22),
    NUM_6("6", 13, linuxScancode = 7, hidKeyboardUsage = 0x23),
    NUM_7("7", 14, linuxScancode = 8, hidKeyboardUsage = 0x24),
    NUM_8("8", 15, linuxScancode = 9, hidKeyboardUsage = 0x25),
    NUM_9("9", 16, linuxScancode = 10, hidKeyboardUsage = 0x26),
    PERIOD(".", 56, linuxScancode = 52, hidKeyboardUsage = 0x37),
    DEL("Del", 67, linuxScancode = 14, hidKeyboardUsage = 0x2A),
    ENTER("Enter", 66, linuxScancode = 28, hidKeyboardUsage = 0x28),
    TAB("Tab", 61, linuxScancode = 15, hidKeyboardUsage = 0x2B),
    AT("@", 77, hidKeyboardUsage = 0x1F, hidModifier = 0x02),

    // Streaming & App Shortcuts
    YOUTUBE("YouTube", 0, appLinkUrl = "https://www.youtube.com"),
    NETFLIX("Netflix", 0, appLinkUrl = "https://www.netflix.com/title"),
    PRIME_VIDEO("Prime Video", 0, appLinkUrl = "https://app.primevideo.com"),
    DISNEY_PLUS("Disney+", 0, appLinkUrl = "https://www.disneyplus.com"),
    SPOTIFY("Spotify", 0, appLinkUrl = "https://open.spotify.com"),
    PLAY_STORE("Play Store", 0, appLinkUrl = "market://launch?id=com.android.vending"),
    KODI("Kodi", 0, appLinkUrl = "kodi://"),
    LIVE_TV("Live TV", 170)
}
