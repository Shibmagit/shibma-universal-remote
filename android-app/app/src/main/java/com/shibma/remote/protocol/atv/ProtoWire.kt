package com.shibma.remote.protocol.atv

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream

/**
 * Minimal pure-Kotlin Protocol Buffers wire encoder/decoder (zero protoc dependency).
 * Used for Android TV Remote Protocol v2 pairing (:6467) and remote control (:6466).
 */
class ProtoWriter {
    private val out = ByteArrayOutputStream()

    fun writeVarintField(fieldNumber: Int, value: Long) {
        writeVarint((fieldNumber.toLong() shl 3) or 0L)
        writeVarint(value)
    }

    fun writeVarintField(fieldNumber: Int, value: Int) = writeVarintField(fieldNumber, value.toLong())

    fun writeBytesField(fieldNumber: Int, bytes: ByteArray) {
        writeVarint((fieldNumber.toLong() shl 3) or 2L)
        writeVarint(bytes.size.toLong())
        out.write(bytes)
    }

    fun writeStringField(fieldNumber: Int, value: String) =
        writeBytesField(fieldNumber, value.toByteArray(Charsets.UTF_8))

    fun writeMessageField(fieldNumber: Int, build: ProtoWriter.() -> Unit) {
        val nested = ProtoWriter()
        nested.build()
        writeBytesField(fieldNumber, nested.toByteArray())
    }

    fun toByteArray(): ByteArray = out.toByteArray()

    private fun writeVarint(raw: Long) {
        var v = raw
        while (true) {
            if ((v and 0x7FL.inv()) == 0L) {
                out.write(v.toInt())
                return
            } else {
                out.write(((v.toInt() and 0x7F) or 0x80))
                v = v ushr 7
            }
        }
    }

    companion object {
        fun encodePacket(build: ProtoWriter.() -> Unit): ByteArray {
            val w = ProtoWriter()
            w.build()
            return w.toByteArray()
        }

        fun writeVarintTo(stream: OutputStream, value: Int) {
            var v = value
            while (true) {
                if ((v and 0x7F.inv()) == 0) {
                    stream.write(v)
                    return
                } else {
                    stream.write((v and 0x7F) or 0x80)
                    v = v ushr 7
                }
            }
        }

        fun writeLengthPrefixed(stream: OutputStream, payload: ByteArray) {
            writeVarintTo(stream, payload.size)
            stream.write(payload)
            stream.flush()
        }
    }
}

data class ProtoField(
    val number: Int,
    val wireType: Int,
    val varint: Long = 0L,
    val bytes: ByteArray = ByteArray(0)
) {
    fun asString(): String = bytes.toString(Charsets.UTF_8)
}

object ProtoReader {
    fun readFields(data: ByteArray): List<ProtoField> {
        val fields = mutableListOf<ProtoField>()
        var pos = 0
        while (pos < data.size) {
            val (tag, nextPos) = readVarint(data, pos)
            pos = nextPos
            val number = (tag ushr 3).toInt()
            val wireType = (tag and 0x07L).toInt()
            when (wireType) {
                0 -> {
                    val (v, p) = readVarint(data, pos)
                    pos = p
                    fields += ProtoField(number, wireType, varint = v)
                }
                1 -> {
                    if (pos + 8 > data.size) break
                    pos += 8
                }
                2 -> {
                    val (lenLong, p) = readVarint(data, pos)
                    pos = p
                    val len = lenLong.toInt()
                    if (len < 0 || pos + len > data.size) break
                    val slice = data.copyOfRange(pos, pos + len)
                    pos += len
                    fields += ProtoField(number, wireType, bytes = slice)
                }
                5 -> {
                    if (pos + 4 > data.size) break
                    pos += 4
                }
                else -> break
            }
        }
        return fields
    }

    fun readLengthPrefixed(stream: InputStream): ByteArray {
        var shift = 0
        var length = 0
        while (true) {
            val b = stream.read()
            if (b < 0) throw EOFException("Stream closed while reading frame length")
            length = length or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) break
            shift += 7
            if (shift > 28) throw IllegalStateException("Malformed protobuf frame length")
        }
        if (length < 0 || length > 2 * 1024 * 1024) {
            throw IllegalStateException("Invalid frame length: $length")
        }
        val buf = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val n = stream.read(buf, offset, length - offset)
            if (n <= 0) throw EOFException("Stream closed mid-frame")
            offset += n
        }
        return buf
    }

    private fun readVarint(data: ByteArray, start: Int): Pair<Long, Int> {
        var pos = start
        var shift = 0
        var result = 0L
        while (pos < data.size && shift <= 63) {
            val b = data[pos++].toInt() and 0xFF
            result = result or ((b.toLong() and 0x7FL) shl shift)
            if ((b and 0x80) == 0) return result to pos
            shift += 7
        }
        throw IllegalStateException("Truncated varint")
    }
}
