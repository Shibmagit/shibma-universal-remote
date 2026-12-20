package com.shibma.remote

import com.shibma.remote.core.model.RemoteAction
import com.shibma.remote.protocol.ir.IrBrandDatabase
import com.shibma.remote.protocol.ir.IrEncoders
import com.shibma.remote.protocol.ir.IrProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IrEncodersTest {
    @Test
    fun necExtendedCaroFrameHasValidLeaderAndPositivePulses() {
        val w = IrEncoders.encode(IrProtocol.NEC, 0x4040, 0x4D)
        assertEquals(38_000, w.carrierHz)
        assertEquals(68, w.patternUs.size)
        assertEquals(9000, w.patternUs[0])
        assertEquals(4500, w.patternUs[1])
        assertTrue(w.patternUs.all { it > 0 })
    }

    @Test
    fun samsungNecX2Has4500Leader() {
        val w = IrEncoders.encode(IrProtocol.NECX2, 0x0707, 0x02)
        assertEquals(38_000, w.carrierHz)
        assertEquals(4500, w.patternUs[0])
        assertEquals(4500, w.patternUs[1])
        assertEquals(68, w.patternUs.size)
    }

    @Test
    fun sonySirc12RepeatsThreeTimes() {
        val w = IrEncoders.encode(IrProtocol.SONY_SIRC_12, 0x01, 0x15)
        assertEquals(40_000, w.carrierHz)
        assertEquals(2400, w.patternUs[0])
        assertTrue(w.patternUs.size >= 70)
        assertTrue(w.patternUs.all { it > 0 })
    }

    @Test
    fun philipsRc5ProducesPositiveAlternatingArray() {
        val w = IrEncoders.encode(IrProtocol.PHILIPS_RC5, 0x00, 0x0C, rc5Toggle = 1)
        assertEquals(36_000, w.carrierHz)
        assertTrue(w.patternUs.isNotEmpty())
        assertTrue(w.patternUs.all { it > 0 })
    }

    @Test
    fun panasonicKaseikyoHas48DataBits() {
        val w = IrEncoders.encode(IrProtocol.PANASONIC_KASEIKYO, 0x0800, 0x3D)
        assertEquals(37_000, w.carrierHz)
        assertEquals(100, w.patternUs.size)
        assertTrue(w.patternUs.all { it > 0 })
    }

    @Test
    fun prontoHexParsesCarrierAndBursts() {
        val sample = "0000 006D 0002 0000 0156 00AB 0016 0016"
        val res = IrEncoders.parseProntoHex(sample)
        assertTrue(res.isSuccess)
        val w = res.getOrThrow()
        assertTrue(w.carrierHz in 37_500..38_500)
        assertEquals(4, w.patternUs.size)
        assertTrue(w.patternUs.all { it > 0 })
    }

    @Test
    fun brandDatabaseIncludesMajorBrandsAndCaroTv() {
        assertTrue(IrBrandDatabase.BRANDS.size >= 10)
        val samsung = IrBrandDatabase.findCodeSet("samsung_necx2_1")
        assertNotNull(samsung)
        assertNotNull(samsung!!.commands[RemoteAction.POWER])
        val caro = IrBrandDatabase.findCodeSet("caro_nec_4040")
        assertNotNull(caro)
        assertEquals(0x4D, caro!!.commands[RemoteAction.POWER])
    }
}
