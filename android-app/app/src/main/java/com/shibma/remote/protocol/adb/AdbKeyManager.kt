package com.shibma.remote.protocol.adb

import android.content.Context
import android.util.Base64
import java.io.File
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher

/**
 * Pure-Kotlin RSA-2048 ADB key manager enabling standard "Allow USB debugging?" pairing
 * on Android 8-15 Smart TVs and boxes without external crypto dependencies.
 */
object AdbCrypto {
    private val SHA1_DIGEST_INFO_PREFIX = byteArrayOf(
        0x30, 0x21, 0x30, 0x09, 0x06, 0x05,
        0x2B, 0x0E, 0x03, 0x02, 0x1A, 0x05,
        0x00, 0x04, 0x14
    )

    fun generateKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048, SecureRandom())
        return kpg.generateKeyPair()
    }

    /** Encodes an RSAPublicKey into Android adbd's 524-byte little-endian RSAPublicKey struct. */
    fun encodeAndroidRsaPublicKey(pub: RSAPublicKey): ByteArray {
        val r32 = BigInteger.ONE.shiftLeft(32)
        val n = pub.modulus
        val n0inv = r32.subtract(n.mod(r32).modInverse(r32)).toLong()
        val r = BigInteger.ONE.shiftLeft(2048)
        val rr = r.multiply(r).mod(n)

        val buf = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(64)
        buf.putInt(n0inv.toInt())
        writeWordsLe(buf, n, 64)
        writeWordsLe(buf, rr, 64)
        buf.putInt(pub.publicExponent.toInt())
        return buf.array()
    }

    /** Signs a raw 20-byte ADB AUTH_TOKEN challenge using PKCS#1 v1.5 SHA-1 padding. */
    fun signAdbToken(privateKey: RSAPrivateKey, token20: ByteArray): ByteArray {
        val block = ByteArray(256)
        block[0] = 0x00
        block[1] = 0x01
        val digestStart = 256 - SHA1_DIGEST_INFO_PREFIX.size - token20.size
        for (i in 2 until digestStart - 1) {
            block[i] = 0xFF.toByte()
        }
        block[digestStart - 1] = 0x00
        SHA1_DIGEST_INFO_PREFIX.copyInto(block, digestStart)
        token20.copyInto(block, digestStart + SHA1_DIGEST_INFO_PREFIX.size)

        val cipher = Cipher.getInstance("RSA/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, privateKey)
        return cipher.doFinal(block)
    }

    private fun writeWordsLe(buf: ByteBuffer, value: BigInteger, words: Int) {
        var v = value
        val mask = BigInteger.valueOf(0xFFFFFFFFL)
        repeat(words) {
            buf.putInt(v.and(mask).toInt())
            v = v.shiftRight(32)
        }
    }
}

class AdbKeyStore(context: Context) {
    private val dir = File(context.applicationContext.filesDir, "adb_identity").apply { mkdirs() }
    private val privFile = File(dir, "adb.pk8")
    private val pubFile = File(dir, "adb.x509")

    val keyPair: KeyPair by lazy { loadOrCreate() }

    private fun loadOrCreate(): KeyPair {
        if (privFile.exists() && pubFile.exists()) {
            val loaded = runCatching {
                val kf = KeyFactory.getInstance("RSA")
                val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privFile.readBytes()))
                val pub = kf.generatePublic(X509EncodedKeySpec(pubFile.readBytes()))
                KeyPair(pub, priv)
            }.getOrNull()
            if (loaded != null) return loaded
        }
        val kp = AdbCrypto.generateKeyPair()
        runCatching {
            privFile.writeBytes(kp.private.encoded)
            pubFile.writeBytes(kp.public.encoded)
        }
        return kp
    }

    fun publicKeyPayload(): ByteArray {
        val rawStruct = AdbCrypto.encodeAndroidRsaPublicKey(keyPair.public as RSAPublicKey)
        val b64 = Base64.encodeToString(rawStruct, Base64.NO_WRAP)
        return "$b64 shibma@remote\u0000".toByteArray(Charsets.UTF_8)
    }

    fun signToken(token: ByteArray): ByteArray =
        AdbCrypto.signAdbToken(keyPair.private as RSAPrivateKey, token)
}
