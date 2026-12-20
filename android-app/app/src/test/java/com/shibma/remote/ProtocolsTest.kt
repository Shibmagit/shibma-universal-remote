package com.shibma.remote

import com.shibma.remote.protocol.adb.AdbCrypto
import com.shibma.remote.protocol.atv.ProtoReader
import com.shibma.remote.protocol.atv.ProtoWriter
import com.shibma.remote.protocol.atv.SelfSignedCertGenerator
import com.shibma.remote.protocol.bridge.BridgeUdpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey

class ProtocolsTest {
    @Test
    fun protoWireRoundTripWorks() {
        val bytes = ProtoWriter.encodePacket {
            writeVarintField(1, 2)
            writeVarintField(2, 200)
            writeMessageField(10) {
                writeStringField(1, "atvremote")
                writeStringField(2, "Shibma")
            }
        }
        val fields = ProtoReader.readFields(bytes)
        assertEquals(2L, fields.first { it.number == 1 }.varint)
        assertEquals(200L, fields.first { it.number == 2 }.varint)
        val inner = ProtoReader.readFields(fields.first { it.number == 10 }.bytes)
        assertEquals("atvremote", inner.first { it.number == 1 }.asString())
        assertEquals("Shibma", inner.first { it.number == 2 }.asString())
    }

    @Test
    fun selfSignedX509CertIsValid() {
        val (kp, cert) = SelfSignedCertGenerator.generate("CN=Shibma Universal Remote")
        cert.verify(kp.public)
        assertTrue(cert.subjectX500Principal.name.contains("Shibma"))
    }

    @Test
    fun adbRsaKeyStructAndSignatureAreValid() {
        val kp = AdbCrypto.generateKeyPair()
        val pubStruct = AdbCrypto.encodeAndroidRsaPublicKey(kp.public as RSAPublicKey)
        assertEquals(524, pubStruct.size)
        val sig = AdbCrypto.signAdbToken(kp.private as RSAPrivateKey, ByteArray(20) { it.toByte() })
        assertEquals(256, sig.size)
    }

    @Test
    fun bridgePacketJsonFormatsCleanly() {
        val json = BridgeUdpClient.buildPacketJson(dx = 12.5f, drag = true, gesture = "home")
        assertTrue(json.contains("\"dx\":12.5"))
        assertTrue(json.contains("\"drag\":true"))
        assertTrue(json.contains("\"gesture\":\"home\""))
    }
}
