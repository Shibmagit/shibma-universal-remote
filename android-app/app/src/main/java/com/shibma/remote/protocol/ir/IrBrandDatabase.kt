package com.shibma.remote.protocol.ir

import com.shibma.remote.core.model.RemoteAction

data class IrCodeSet(
    val id: String,
    val brandId: String,
    val label: String,
    val protocol: IrProtocol,
    val address: Int,
    val commands: Map<RemoteAction, Int>
)

data class IrBrand(
    val id: String,
    val name: String,
    val codeSets: List<IrCodeSet>
)

/**
 * Curated multi-brand IR code database covering major Smart TV brands, streaming boxes,
 * generic Android boxes, and CARO TV / UiSTB-20F (0x4040).
 */
object IrBrandDatabase {

    private val SAMSUNG_SET_1 = IrCodeSet(
        id = "samsung_necx2_1",
        brandId = "samsung",
        label = "Samsung Set 1 (Standard Smart TV)",
        protocol = IrProtocol.NECX2,
        address = 0x0707,
        commands = mapOf(
            RemoteAction.POWER to 0x02,
            RemoteAction.TV_INPUT to 0x01,
            RemoteAction.MUTE to 0x0F,
            RemoteAction.VOL_UP to 0x07,
            RemoteAction.VOL_DOWN to 0x0B,
            RemoteAction.CH_UP to 0x12,
            RemoteAction.CH_DOWN to 0x10,
            RemoteAction.UP to 0x60,
            RemoteAction.DOWN to 0x61,
            RemoteAction.LEFT to 0x65,
            RemoteAction.RIGHT to 0x62,
            RemoteAction.OK to 0x68,
            RemoteAction.ENTER to 0x68,
            RemoteAction.BACK to 0x58,
            RemoteAction.HOME to 0x79,
            RemoteAction.MENU to 0x1A,
            RemoteAction.SETTINGS to 0x1A,
            RemoteAction.INFO to 0x1F,
            RemoteAction.PLAY_PAUSE to 0x47,
            RemoteAction.PAUSE to 0x4A,
            RemoteAction.STOP to 0x46,
            RemoteAction.REWIND to 0x45,
            RemoteAction.FAST_FORWARD to 0x48,
            RemoteAction.COLOR_RED to 0x6C,
            RemoteAction.COLOR_GREEN to 0x14,
            RemoteAction.COLOR_YELLOW to 0x15,
            RemoteAction.COLOR_BLUE to 0x16,
            RemoteAction.NUM_1 to 0x04,
            RemoteAction.NUM_2 to 0x05,
            RemoteAction.NUM_3 to 0x06,
            RemoteAction.NUM_4 to 0x08,
            RemoteAction.NUM_5 to 0x09,
            RemoteAction.NUM_6 to 0x0A,
            RemoteAction.NUM_7 to 0x0C,
            RemoteAction.NUM_8 to 0x0D,
            RemoteAction.NUM_9 to 0x0E,
            RemoteAction.NUM_0 to 0x11
        )
    )

    private val LG_SET_1 = IrCodeSet(
        id = "lg_nec_1",
        brandId = "lg",
        label = "LG Set 1 (Standard TV)",
        protocol = IrProtocol.NEC,
        address = 0xFB04, // Low byte 0x04, High byte 0xFB -> classic LG 0x04FB
        commands = mapOf(
            RemoteAction.POWER to 0x08,
            RemoteAction.TV_INPUT to 0x0B,
            RemoteAction.MUTE to 0x09,
            RemoteAction.VOL_UP to 0x02,
            RemoteAction.VOL_DOWN to 0x03,
            RemoteAction.CH_UP to 0x00,
            RemoteAction.CH_DOWN to 0x01,
            RemoteAction.UP to 0x40,
            RemoteAction.DOWN to 0x41,
            RemoteAction.LEFT to 0x07,
            RemoteAction.RIGHT to 0x06,
            RemoteAction.OK to 0x44,
            RemoteAction.ENTER to 0x44,
            RemoteAction.BACK to 0x28,
            RemoteAction.HOME to 0x7C,
            RemoteAction.MENU to 0x43,
            RemoteAction.SETTINGS to 0x43,
            RemoteAction.INFO to 0xAA,
            RemoteAction.PLAY_PAUSE to 0xB0,
            RemoteAction.PAUSE to 0xBA,
            RemoteAction.STOP to 0xB1,
            RemoteAction.REWIND to 0x8F,
            RemoteAction.FAST_FORWARD to 0x8E,
            RemoteAction.COLOR_RED to 0x72,
            RemoteAction.COLOR_GREEN to 0x71,
            RemoteAction.COLOR_YELLOW to 0x63,
            RemoteAction.COLOR_BLUE to 0x61,
            RemoteAction.NUM_0 to 0x10,
            RemoteAction.NUM_1 to 0x11,
            RemoteAction.NUM_2 to 0x12,
            RemoteAction.NUM_3 to 0x13,
            RemoteAction.NUM_4 to 0x14,
            RemoteAction.NUM_5 to 0x15,
            RemoteAction.NUM_6 to 0x16,
            RemoteAction.NUM_7 to 0x17,
            RemoteAction.NUM_8 to 0x18,
            RemoteAction.NUM_9 to 0x19
        )
    )

    private val SONY_SET_1 = IrCodeSet(
        id = "sony_sirc12_1",
        brandId = "sony",
        label = "Sony Set 1 (SIRC 12-bit)",
        protocol = IrProtocol.SONY_SIRC_12,
        address = 0x01,
        commands = mapOf(
            RemoteAction.POWER to 0x15,
            RemoteAction.TV_INPUT to 0x25,
            RemoteAction.MUTE to 0x14,
            RemoteAction.VOL_UP to 0x12,
            RemoteAction.VOL_DOWN to 0x13,
            RemoteAction.CH_UP to 0x10,
            RemoteAction.CH_DOWN to 0x11,
            RemoteAction.UP to 0x74,
            RemoteAction.DOWN to 0x75,
            RemoteAction.LEFT to 0x34,
            RemoteAction.RIGHT to 0x33,
            RemoteAction.OK to 0x65,
            RemoteAction.ENTER to 0x65,
            RemoteAction.BACK to 0x23,
            RemoteAction.HOME to 0x60,
            RemoteAction.MENU to 0x60,
            RemoteAction.INFO to 0x3A,
            RemoteAction.NUM_1 to 0x00,
            RemoteAction.NUM_2 to 0x01,
            RemoteAction.NUM_3 to 0x02,
            RemoteAction.NUM_4 to 0x03,
            RemoteAction.NUM_5 to 0x04,
            RemoteAction.NUM_6 to 0x05,
            RemoteAction.NUM_7 to 0x06,
            RemoteAction.NUM_8 to 0x07,
            RemoteAction.NUM_9 to 0x08,
            RemoteAction.NUM_0 to 0x09
        )
    )

    private val TCL_SET_1 = IrCodeSet(
        id = "tcl_nec_1",
        brandId = "tcl",
        label = "TCL Set 1 (Android / Google TV)",
        protocol = IrProtocol.NEC,
        address = 0x04,
        commands = mapOf(
            RemoteAction.POWER to 0x08,
            RemoteAction.TV_INPUT to 0x0B,
            RemoteAction.MUTE to 0x09,
            RemoteAction.VOL_UP to 0x02,
            RemoteAction.VOL_DOWN to 0x03,
            RemoteAction.CH_UP to 0x00,
            RemoteAction.CH_DOWN to 0x01,
            RemoteAction.UP to 0x40,
            RemoteAction.DOWN to 0x41,
            RemoteAction.LEFT to 0x07,
            RemoteAction.RIGHT to 0x06,
            RemoteAction.OK to 0x44,
            RemoteAction.BACK to 0x28,
            RemoteAction.HOME to 0x7C,
            RemoteAction.MENU to 0x43,
            RemoteAction.SETTINGS to 0x43
        )
    )

    private val ROKU_SET_1 = IrCodeSet(
        id = "roku_nec_1",
        brandId = "roku",
        label = "Roku / TCL Roku TV",
        protocol = IrProtocol.NEC,
        address = 0xC7EA,
        commands = mapOf(
            RemoteAction.POWER to 0x17,
            RemoteAction.MUTE to 0x20,
            RemoteAction.VOL_UP to 0x0F,
            RemoteAction.VOL_DOWN to 0x10,
            RemoteAction.UP to 0x19,
            RemoteAction.DOWN to 0x33,
            RemoteAction.LEFT to 0x1E,
            RemoteAction.RIGHT to 0x2D,
            RemoteAction.OK to 0x2A,
            RemoteAction.BACK to 0x66,
            RemoteAction.HOME to 0x03,
            RemoteAction.PLAY_PAUSE to 0x4C,
            RemoteAction.REWIND to 0x2C,
            RemoteAction.FAST_FORWARD to 0xAA,
            RemoteAction.INFO to 0x61
        )
    )

    private val HISENSE_SET_1 = IrCodeSet(
        id = "hisense_nec_1",
        brandId = "hisense",
        label = "Hisense Set 1 (Standard TV)",
        protocol = IrProtocol.NEC,
        address = 0xBF00,
        commands = mapOf(
            RemoteAction.POWER to 0x0D,
            RemoteAction.TV_INPUT to 0x12,
            RemoteAction.MUTE to 0x0E,
            RemoteAction.VOL_UP to 0x44,
            RemoteAction.VOL_DOWN to 0x43,
            RemoteAction.CH_UP to 0x4A,
            RemoteAction.CH_DOWN to 0x4B,
            RemoteAction.UP to 0x16,
            RemoteAction.DOWN to 0x17,
            RemoteAction.LEFT to 0x19,
            RemoteAction.RIGHT to 0x18,
            RemoteAction.OK to 0x15,
            RemoteAction.BACK to 0x48,
            RemoteAction.HOME to 0x49,
            RemoteAction.MENU to 0x14,
            RemoteAction.SETTINGS to 0x14,
            RemoteAction.NUM_0 to 0x00,
            RemoteAction.NUM_1 to 0x01,
            RemoteAction.NUM_2 to 0x02,
            RemoteAction.NUM_3 to 0x03,
            RemoteAction.NUM_4 to 0x04,
            RemoteAction.NUM_5 to 0x05,
            RemoteAction.NUM_6 to 0x06,
            RemoteAction.NUM_7 to 0x07,
            RemoteAction.NUM_8 to 0x08,
            RemoteAction.NUM_9 to 0x09
        )
    )

    private val XIAOMI_SET_1 = IrCodeSet(
        id = "xiaomi_nec_1",
        brandId = "xiaomi",
        label = "Xiaomi / Mi TV Set 1",
        protocol = IrProtocol.NEC,
        address = 0x01,
        commands = mapOf(
            RemoteAction.POWER to 0x0A,
            RemoteAction.MUTE to 0x0B,
            RemoteAction.VOL_UP to 0x10,
            RemoteAction.VOL_DOWN to 0x11,
            RemoteAction.UP to 0x02,
            RemoteAction.DOWN to 0x03,
            RemoteAction.LEFT to 0x04,
            RemoteAction.RIGHT to 0x05,
            RemoteAction.OK to 0x06,
            RemoteAction.BACK to 0x08,
            RemoteAction.HOME to 0x07,
            RemoteAction.MENU to 0x09
        )
    )

    private val PHILIPS_SET_1 = IrCodeSet(
        id = "philips_rc5_1",
        brandId = "philips",
        label = "Philips Set 1 (RC5)",
        protocol = IrProtocol.PHILIPS_RC5,
        address = 0x00,
        commands = mapOf(
            RemoteAction.POWER to 0x0C,
            RemoteAction.MUTE to 0x0D,
            RemoteAction.VOL_UP to 0x10,
            RemoteAction.VOL_DOWN to 0x11,
            RemoteAction.CH_UP to 0x20,
            RemoteAction.CH_DOWN to 0x21,
            RemoteAction.TV_INPUT to 0x38,
            RemoteAction.MENU to 0x3B,
            RemoteAction.INFO to 0x0F,
            RemoteAction.NUM_0 to 0x00,
            RemoteAction.NUM_1 to 0x01,
            RemoteAction.NUM_2 to 0x02,
            RemoteAction.NUM_3 to 0x03,
            RemoteAction.NUM_4 to 0x04,
            RemoteAction.NUM_5 to 0x05,
            RemoteAction.NUM_6 to 0x06,
            RemoteAction.NUM_7 to 0x07,
            RemoteAction.NUM_8 to 0x08,
            RemoteAction.NUM_9 to 0x09
        )
    )

    private val PANASONIC_SET_1 = IrCodeSet(
        id = "panasonic_kaseikyo_1",
        brandId = "panasonic",
        label = "Panasonic Set 1 (Kaseikyo)",
        protocol = IrProtocol.PANASONIC_KASEIKYO,
        address = 0x0800,
        commands = mapOf(
            RemoteAction.POWER to 0x3D,
            RemoteAction.MUTE to 0x32,
            RemoteAction.VOL_UP to 0x20,
            RemoteAction.VOL_DOWN to 0x21,
            RemoteAction.CH_UP to 0x34,
            RemoteAction.CH_DOWN to 0x35,
            RemoteAction.TV_INPUT to 0x05,
            RemoteAction.UP to 0x4A,
            RemoteAction.DOWN to 0x4B,
            RemoteAction.LEFT to 0x4E,
            RemoteAction.RIGHT to 0x4F,
            RemoteAction.OK to 0x49,
            RemoteAction.BACK to 0xD4,
            RemoteAction.MENU to 0x52,
            RemoteAction.INFO to 0x39
        )
    )

    private val CARO_TV_SET = IrCodeSet(
        id = "caro_nec_4040",
        brandId = "caro",
        label = "CARO TV / UiSTB-20F (0x4040)",
        protocol = IrProtocol.NEC,
        address = 0x4040,
        commands = mapOf(
            RemoteAction.POWER to 0x4D,
            RemoteAction.TV_INPUT to 0x1A,
            RemoteAction.MUTE to 0x18,
            RemoteAction.SETTINGS to 0x07,
            RemoteAction.UP to 0x0B,
            RemoteAction.DOWN to 0x0E,
            RemoteAction.LEFT to 0x10,
            RemoteAction.RIGHT to 0x11,
            RemoteAction.OK to 0x0D,
            RemoteAction.ENTER to 0x0D,
            RemoteAction.BACK to 0x42,
            RemoteAction.HOME to 0x1E,
            RemoteAction.MENU to 0x45,
            RemoteAction.MOUSE_TOGGLE to 0x47,
            RemoteAction.VOL_UP to 0x1C,
            RemoteAction.VOL_DOWN to 0x15,
            RemoteAction.CH_UP to 0x1B,
            RemoteAction.CH_DOWN to 0x14,
            RemoteAction.PREVIOUS to 0x57,
            RemoteAction.REWIND to 0x55,
            RemoteAction.PLAY_PAUSE to 0x56,
            RemoteAction.FAST_FORWARD to 0x54,
            RemoteAction.NEXT to 0x58,
            RemoteAction.PAUSE to 0x52,
            RemoteAction.STOP to 0x51,
            RemoteAction.INFO to 0x46,
            RemoteAction.SEARCH to 0x4E,
            RemoteAction.ALL_APPS to 0x44,
            RemoteAction.COLOR_RED to 0x5B,
            RemoteAction.COLOR_GREEN to 0x5C,
            RemoteAction.COLOR_YELLOW to 0x5D,
            RemoteAction.COLOR_BLUE to 0x5E,
            RemoteAction.NUM_0 to 0x00,
            RemoteAction.NUM_1 to 0x01,
            RemoteAction.NUM_2 to 0x02,
            RemoteAction.NUM_3 to 0x03,
            RemoteAction.NUM_4 to 0x04,
            RemoteAction.NUM_5 to 0x05,
            RemoteAction.NUM_6 to 0x06,
            RemoteAction.NUM_7 to 0x07,
            RemoteAction.NUM_8 to 0x08,
            RemoteAction.NUM_9 to 0x09,
            RemoteAction.PERIOD to 0x0C,
            RemoteAction.DEL to 0x0F,
            RemoteAction.TAB to 0x4C,
            RemoteAction.AT to 0x4B
        )
    )

    private val GENERIC_BOX_SET_1 = IrCodeSet(
        id = "generic_box_00ff",
        brandId = "generic",
        label = "Generic Android Box (0x00FF)",
        protocol = IrProtocol.NEC,
        address = 0x00,
        commands = mapOf(
            RemoteAction.POWER to 0x45,
            RemoteAction.MUTE to 0x47,
            RemoteAction.VOL_UP to 0x15,
            RemoteAction.VOL_DOWN to 0x07,
            RemoteAction.UP to 0x18,
            RemoteAction.DOWN to 0x52,
            RemoteAction.LEFT to 0x08,
            RemoteAction.RIGHT to 0x5A,
            RemoteAction.OK to 0x1C,
            RemoteAction.HOME to 0x46,
            RemoteAction.BACK to 0x44,
            RemoteAction.MENU to 0x43,
            RemoteAction.PLAY_PAUSE to 0x40,
            RemoteAction.NUM_1 to 0x0C,
            RemoteAction.NUM_2 to 0x18,
            RemoteAction.NUM_3 to 0x5E
        )
    )

    val BRANDS: List<IrBrand> = listOf(
        IrBrand("samsung", "Samsung", listOf(SAMSUNG_SET_1)),
        IrBrand("lg", "LG", listOf(LG_SET_1)),
        IrBrand("sony", "Sony Bravia", listOf(SONY_SET_1)),
        IrBrand("tcl", "TCL", listOf(TCL_SET_1, ROKU_SET_1)),
        IrBrand("hisense", "Hisense", listOf(HISENSE_SET_1)),
        IrBrand("xiaomi", "Xiaomi / Mi TV", listOf(XIAOMI_SET_1, CARO_TV_SET)),
        IrBrand("philips", "Philips", listOf(PHILIPS_SET_1)),
        IrBrand("panasonic", "Panasonic", listOf(PANASONIC_SET_1)),
        IrBrand("roku", "Roku", listOf(ROKU_SET_1)),
        IrBrand("caro", "CARO TV (UiSTB-20F)", listOf(CARO_TV_SET)),
        IrBrand("generic", "Generic TV Box", listOf(GENERIC_BOX_SET_1, CARO_TV_SET))
    )

    fun findCodeSet(codeSetId: String): IrCodeSet? =
        BRANDS.asSequence().flatMap { it.codeSets.asSequence() }.firstOrNull { it.id == codeSetId }

    fun findBrand(brandId: String): IrBrand =
        BRANDS.firstOrNull { it.id == brandId } ?: BRANDS.first()
}
