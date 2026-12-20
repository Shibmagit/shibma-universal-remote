package com.shibma.remote.protocol.atv

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

/**
 * Generates RFC 5280 self-signed X.509 v3 RSA-2048 certificates in pure Kotlin/Java
 * (zero BouncyCastle dependency, works on Android 7-15 and plain JVM unit tests).
 */
object SelfSignedCertGenerator {

    fun generate(commonName: String = "Shibma Universal Remote"): Pair<KeyPair, X509Certificate> {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048, SecureRandom())
        val keyPair = kpg.generateKeyPair()

        val serialBytes = ByteArray(8)
        SecureRandom().nextBytes(serialBytes)
        serialBytes[0] = (serialBytes[0].toInt() and 0x7F).toByte()
        if (serialBytes.all { it.toInt() == 0 }) serialBytes[7] = 1
        val serial = BigInteger(1, serialBytes)

        val sha256WithRsaAlgId = derSeq(
            byteArrayOf(
                0x06, 0x09,
                0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x0B,
                0x05, 0x00
            )
        )
        val cnBytes = commonName.toByteArray(Charsets.UTF_8)
        val cnAttr = derSeq(
            concat(
                byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x03),
                derTlv(0x0C, cnBytes)
            )
        )
        val name = derSeq(derTlv(0x31, cnAttr))
        val validity = derSeq(
            concat(
                derTlv(0x17, "250101000000Z".toByteArray(Charsets.US_ASCII)),
                derTlv(0x17, "491231235959Z".toByteArray(Charsets.US_ASCII))
            )
        )
        val version = derTlv(0xA0, byteArrayOf(0x02, 0x01, 0x02)) // v3
        val serialDer = derTlv(0x02, serial.toByteArray())
        val spki = keyPair.public.encoded

        val tbs = derSeq(concat(version, serialDer, sha256WithRsaAlgId, name, validity, name, spki))
        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(keyPair.private)
        signer.update(tbs)
        val sigBytes = signer.sign()
        val sigBitString = derTlv(0x03, concat(byteArrayOf(0x00), sigBytes))

        val certDer = derSeq(concat(tbs, sha256WithRsaAlgId, sigBitString))
        val factory = CertificateFactory.getInstance("X.509")
        val cert = factory.generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate
        return keyPair to cert
    }

    private fun derSeq(content: ByteArray): ByteArray = derTlv(0x30, content)

    private fun derTlv(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(content.size + 6)
        out.write(tag)
        writeDerLength(out, content.size)
        out.write(content)
        return out.toByteArray()
    }

    private fun writeDerLength(out: ByteArrayOutputStream, len: Int) {
        when {
            len < 0x80 -> out.write(len)
            len <= 0xFF -> {
                out.write(0x81)
                out.write(len)
            }
            len <= 0xFFFF -> {
                out.write(0x82)
                out.write((len ushr 8) and 0xFF)
                out.write(len and 0xFF)
            }
            else -> {
                out.write(0x83)
                out.write((len ushr 16) and 0xFF)
                out.write((len ushr 8) and 0xFF)
                out.write(len and 0xFF)
            }
        }
    }

    private fun concat(vararg chunks: ByteArray): ByteArray {
        val total = chunks.sumOf { it.size }
        val out = ByteArray(total)
        var pos = 0
        for (c in chunks) {
            c.copyInto(out, pos)
            pos += c.size
        }
        return out
    }
}
