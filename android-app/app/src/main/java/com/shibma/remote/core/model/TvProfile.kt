package com.shibma.remote.core.model

import java.util.UUID

enum class TransportType(val label: String, val shortLabel: String, val description: String) {
    ATV_V2(
        "Google / Android TV",
        "TV PIN",
        "Pair with the 6-digit PIN on screen — no Developer Mode needed"
    ),
    WIFI_ADB(
        "Wi-Fi ADB",
        "ADB",
        "Universal Android TV / Box debugging with Allow popup & fast cursor"
    ),
    BLUETOOTH_HID(
        "Bluetooth",
        "BT",
        "Wireless keyboard, media & mouse for any Android / Google / Fire TV"
    ),
    IR_BLASTER(
        "IR Blaster",
        "IR",
        "Works offline across Samsung, LG, Sony, TCL, Hisense, Xiaomi, CARO & more"
    )
}

enum class DeviceIconType(val label: String) {
    TV("Smart TV"),
    BOX("TV Box"),
    PROJECTOR("Projector"),
    SOUNDBAR("Soundbar")
}

data class TvProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "My TV",
    val brandId: String = "generic",
    val iconType: DeviceIconType = DeviceIconType.TV,
    val transport: TransportType = TransportType.ATV_V2,
    val host: String = "",
    val atvPairingPort: Int = 6467,
    val atvRemotePort: Int = 6466,
    val atvPaired: Boolean = false,
    val atvServerCertSha256: String = "",
    val adbPort: Int = 5555,
    val btMac: String = "",
    val btName: String = "",
    val irBrandId: String = "samsung",
    val irCodeSetId: String = "samsung_necx2_1",
    val irPowerFallback: Boolean = false,
    val shibmaBridgeEnabled: Boolean = false,
    val shibmaBridgePort: Int = 5566,
    val customProntoCodes: Map<String, String> = emptyMap()
)

data class DiscoveredTv(
    val name: String,
    val host: String,
    val port: Int,
    val type: TransportType,
    val detail: String = ""
)
