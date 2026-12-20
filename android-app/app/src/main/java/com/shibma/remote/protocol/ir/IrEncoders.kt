package com.shibma.remote.protocol.ir

import kotlin.math.roundToInt

enum class IrProtocol(val displayName: String, val defaultCarrierHz: Int) {
    NEC("NEC (38 kHz)", 38_000),
    NECX2("Samsung NECx2 (38 kHz)", 38_000),
    SONY_SIRC_12("Sony SIRC 12-bit (40 kHz)", 40_000),
    SONY_SIRC_15("Sony SIRC 15-bit (40 kHz)", 40_000),
    PHILIPS_RC5("Philips RC5 (36 kHz)", 36_000),
    PANASONIC_KASEIKYO("Panasonic Kaseikyo (37 kHz)", 37_000)
}

data class IrWaveform(
    val carrierHz: Int,
    val patternUs: IntArray
)

/**
 * Pure-Kotlin infrared pulse waveform builders covering NEC, Samsung NECx2,
 * Sony SIRC (12/15-bit), Philips RC5 (Manchester), Panasonic Kaseikyo, and Pronto Hex.
 */
object IrEncoders {

    fun encode(
        protocol: IrProtocol,
        address: Int,
        command: Int,
        rc5Toggle: Int = 0
    ): IrWaveform = when (protocol) {
        IrProtocol.NEC -> IrWaveform(38_000, buildNecFrame(address, command))
        IrProtocol.NECX2 -> IrWaveform(38_000, buildNecX2Frame(address, command))
        IrProtocol.SONY_SIRC_12 -> IrWaveform(40_000, buildSonySircFrame(address, command, 12))
        IrProtocol.SONY_SIRC_15 -> IrWaveform(40_000, buildSonySircFrame(address, command, 15))
        IrProtocol.PHILIPS_RC5 -> IrWaveform(36_000, buildRc5Frame(address, command, rc5Toggle))
        IrProtocol.PANASONIC_KASEIKYO -> IrWaveform(37_000, buildPanasonicFrame(address, command))
    }

    /**
     * NEC frame: if address <= 0xFF uses classic [addr, ~addr]; otherwise uses 16-bit [lo, hi]
     * (matching extended NEC remotes such as CARO TV 0x4040 or LG 0x04FB).
     */
    fun buildNecFrame(address: Int, command: Int): IntArray {
        val addrLo = address and 0xFF
        val addrHi = if (address > 0xFF) (address ushr 8) and 0xFF else addrLo xor 0xFF
        val cmd = command and 0xFF
        val cmdInv = cmd xor 0xFF
        val bytes = intArrayOf(addrLo, addrHi, cmd, cmdInv)

        val pulses = ArrayList<Int>(68)
        pulses += 9000
        pulses += 4500
        for (b in bytes) {
            for (bit in 0..7) {
                pulses += 562
                pulses += if (((b ushr bit) and 1) == 1) 1687 else 562
            }
        }
        pulses += 562
        pulses += 39_500
        return pulses.toIntArray()
    }

    /** Samsung NECx2 (4.5 ms leader + 4.5 ms space + 8-bit addr repeated + cmd + ~cmd). */
    fun buildNecX2Frame(address: Int, command: Int): IntArray {
        val addrLo = address and 0xFF
        val addrHi = if (address > 0xFF) (address ushr 8) and 0xFF else addrLo
        val cmd = command and 0xFF
        val cmdInv = cmd xor 0xFF
        val bytes = intArrayOf(addrLo, addrHi, cmd, cmdInv)

        val pulses = ArrayList<Int>(68)
        pulses += 4500
        pulses += 4500
        for (b in bytes) {
            for (bit in 0..7) {
                pulses += 560
                pulses += if (((b ushr bit) and 1) == 1) 1690 else 560
            }
        }
        pulses += 560
        pulses += 45_000
        return pulses.toIntArray()
    }

    /** Sony SIRC 12-bit (7 cmd + 5 addr) or 15-bit (7 cmd + 8 addr), repeated 3x for TV reliability. */
    fun buildSonySircFrame(address: Int, command: Int, bits: Int): IntArray {
        val addrBits = if (bits >= 15) 8 else 5
        val data = ((command and 0x7F) or ((address and ((1 shl addrBits) - 1)) shl 7))
        val pulses = ArrayList<Int>(100)
        repeat(3) { rep ->
            var elapsed = 0
            pulses += 2400; elapsed += 2400
            pulses += 600; elapsed += 600
            for (bit in 0 until bits) {
                val mark = if (((data ushr bit) and 1) == 1) 1200 else 600
                pulses += mark; elapsed += mark
                if (bit < bits - 1) {
                    pulses += 600; elapsed += 600
                }
            }
            if (rep < 2) {
                pulses += (45_000 - elapsed).coerceAtLeast(10_000)
            }
        }
        return pulses.toIntArray()
    }

    /** Philips RC5 (14 bits: S1=1, S2=1, T, 5-bit addr, 6-bit cmd) using Manchester encoding. */
    fun buildRc5Frame(address: Int, command: Int, toggle: Int): IntArray {
        val unit = 889
        val s1 = 1
        val s2 = if ((command and 0x40) != 0) 0 else 1
        val frame = (s1 shl 13) or (s2 shl 12) or ((toggle and 1) shl 11) or
            ((address and 0x1F) shl 6) or (command and 0x3F)

        // Expand into half-bits (true = mark, false = space).
        // RC5: bit '1' = space -> mark; bit '0' = mark -> space.
        val halfBits = BooleanArray(28)
        for (i in 0 until 14) {
            val bit = (frame ushr (13 - i)) and 1
            if (bit == 1) {
                halfBits[i * 2] = false
                halfBits[i * 2 + 1] = true
            } else {
                halfBits[i * 2] = true
                halfBits[i * 2 + 1] = false
            }
        }

        // Skip leading space half-bit so ConsumerIrManager always starts with a MARK.
        val start = if (!halfBits[0]) 1 else 0
        val pulses = ArrayList<Int>(28)
        var currentLevel = halfBits[start]
        var count = 1
        for (i in start + 1 until halfBits.size) {
            if (halfBits[i] == currentLevel) {
                count++
            } else {
                pulses += count * unit
                currentLevel = halfBits[i]
                count = 1
            }
        }
        pulses += count * unit
        if (currentLevel) {
            pulses += 80_000
        }
        return pulses.toIntArray()
    }

    /** Panasonic / Kaseikyo 48-bit frame (manufacturer 0x02, 0x20, device/sub, command, XOR). */
    fun buildPanasonicFrame(address: Int, command: Int): IntArray {
        val dev = (address ushr 8) and 0xFF
        val sub = address and 0xFF
        val cmd = command and 0xFF
        val parity = dev xor sub xor cmd
        val bytes = intArrayOf(0x02, 0x20, dev, sub, cmd, parity)

        val pulses = ArrayList<Int>(100)
        pulses += 3502
        pulses += 1750
        for (b in bytes) {
            for (bit in 0..7) {
                pulses += 435
                pulses += if (((b ushr bit) and 1) == 1) 1305 else 435
            }
        }
        pulses += 435
        pulses += 40_000
        return pulses.toIntArray()
    }

    /** Parses raw Pronto Hex ("0000 FREQ ONCE_PAIRS REPEAT_PAIRS ...") into carrier Hz & microsecond array. */
    fun parseProntoHex(raw: String): Result<IrWaveform> = runCatching {
        val tokens = raw.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        require(tokens.size >= 6) { "Pronto hex is too short" }
        val words = tokens.map { it.toInt(16) }
        require(words[0] == 0x0000) { "Only raw Pronto hex (starting with 0000) is supported" }
        val freqWord = words[1]
        require(freqWord > 0) { "Invalid Pronto carrier frequency word" }
        val carrierHz = (1_000_000.0 / (freqWord * 0.241246)).roundToInt().coerceIn(20_000, 60_000)
        val oncePairs = words[2]
        val repeatPairs = words[3]
        val pairCount = oncePairs + repeatPairs
        val totalPulses = pairCount * 2
        require(totalPulses > 0 && words.size >= 4 + totalPulses) {
            "Pronto hex length does not match declared burst pairs"
        }
        val usPerCycle = 1_000_000.0 / carrierHz
        val pattern = IntArray(totalPulses) { idx ->
            (words[4 + idx] * usPerCycle).roundToInt().coerceAtLeast(1)
        }
        IrWaveform(carrierHz, pattern)
    }
}
