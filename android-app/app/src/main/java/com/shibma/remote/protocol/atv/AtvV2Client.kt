package com.shibma.remote.protocol.atv

import android.content.Context
import com.shibma.remote.core.model.RemoteAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.math.BigInteger
import java.net.InetSocketAddress
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Pure-Kotlin implementation of Android TV Remote Protocol v2:
 * - TLS 6-hex-digit PIN pairing on port 6467 (no Developer Mode required!)
 * - TLS remote control, IME text editing, and app deep-links on port 6466
 */
class AtvV2Client(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    private var pairingSocket: SSLSocket? = null
    private var pairingServerCert: X509Certificate? = null

    private var controlSocket: SSLSocket? = null
    private var controlOut: OutputStream? = null
    private var readerJob: Job? = null

    @Volatile
    private var imeCounter: Int = 0
    @Volatile
    private var fieldCounter: Int = 0
    @Volatile
    private var connectedHost: String = ""

    val isConnected: Boolean
        get() = controlSocket?.isConnected == true && controlSocket?.isClosed == false

    private val clientIdentity: Pair<KeyPair, X509Certificate> by lazy { loadOrCreateIdentity() }

    private fun loadOrCreateIdentity(): Pair<KeyPair, X509Certificate> {
        val dir = File(appContext.filesDir, "atv_identity").apply { mkdirs() }
        val keyFile = File(dir, "client.pk8")
        val certFile = File(dir, "client.der")
        if (keyFile.exists() && certFile.exists()) {
            val loaded = runCatching {
                val cf = CertificateFactory.getInstance("X.509")
                val cert = cf.generateCertificate(ByteArrayInputStream(certFile.readBytes())) as X509Certificate
                val kf = KeyFactory.getInstance("RSA")
                val priv = kf.generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
                KeyPair(cert.publicKey, priv) to cert
            }.getOrNull()
            if (loaded != null) return loaded
        }
        val generated = SelfSignedCertGenerator.generate("CN=Shibma Universal Remote")
        runCatching {
            keyFile.writeBytes(generated.first.private.encoded)
            certFile.writeBytes(generated.second.encoded)
        }
        return generated
    }

    private fun buildSslContext(onServerCert: (X509Certificate) -> Unit): SSLContext {
        val (keyPair, cert) = clientIdentity
        val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setKeyEntry("shibma", keyPair.private, charArrayOf(), arrayOf(cert))
        }
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(ks, charArrayOf())
        }
        val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                chain?.firstOrNull()?.let(onServerCert)
            }
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        })
        return SSLContext.getInstance("TLS").apply {
            init(kmf.keyManagers, trustAll, SecureRandom())
        }
    }

    /** Step 1 of PIN pairing: connects to port 6467 and triggers the 6-digit code on the TV screen. */
    suspend fun beginPairing(host: String, pairingPort: Int = 6467): Result<String> = withContext(Dispatchers.IO) {
        cancelPairing()
        runCatching {
            var capturedCert: X509Certificate? = null
            val ctx = buildSslContext { capturedCert = it }
            val sock = (ctx.socketFactory.createSocket() as SSLSocket).apply {
                soTimeout = 10_000
                connect(InetSocketAddress(host, pairingPort), 6000)
                startHandshake()
            }
            pairingSocket = sock
            pairingServerCert = capturedCert
                ?: (sock.session.peerCertificates.firstOrNull() as? X509Certificate)
                ?: throw IllegalStateException("TV did not present a certificate")

            val inp = sock.getInputStream()
            val out = sock.getOutputStream()

            // 1. PairingRequest
            ProtoWriter.writeLengthPrefixed(
                out,
                ProtoWriter.encodePacket {
                    writeVarintField(1, 2) // protocol_version = 2
                    writeVarintField(2, 200) // STATUS_OK
                    writeMessageField(10) {
                        writeStringField(1, "atvremote")
                        writeStringField(2, "Shibma Universal Remote")
                    }
                }
            )
            val ack1 = ProtoReader.readFields(ProtoReader.readLengthPrefixed(inp))
            ensureStatusOk(ack1, "Pairing request rejected")
            val serverName = ack1.firstOrNull { it.number == 11 }
                ?.let { ProtoReader.readFields(it.bytes).firstOrNull { f -> f.number == 1 }?.asString() }
                ?: host

            // 2. PairingOption
            ProtoWriter.writeLengthPrefixed(
                out,
                ProtoWriter.encodePacket {
                    writeVarintField(1, 2)
                    writeVarintField(2, 200)
                    writeMessageField(20) {
                        writeMessageField(1) {
                            writeVarintField(1, 3) // ENCODING_TYPE_HEXADECIMAL
                            writeVarintField(2, 6) // 6 hex chars
                        }
                        writeVarintField(3, 1) // ROLE_TYPE_INPUT
                    }
                }
            )
            val optResp = ProtoReader.readFields(ProtoReader.readLengthPrefixed(inp))
            ensureStatusOk(optResp, "Pairing options rejected")

            // 3. PairingConfiguration
            ProtoWriter.writeLengthPrefixed(
                out,
                ProtoWriter.encodePacket {
                    writeVarintField(1, 2)
                    writeVarintField(2, 200)
                    writeMessageField(30) {
                        writeMessageField(1) {
                            writeVarintField(1, 3) // HEX
                            writeVarintField(2, 6)
                        }
                        writeVarintField(2, 1) // ROLE_TYPE_INPUT
                    }
                }
            )
            val cfgResp = ProtoReader.readFields(ProtoReader.readLengthPrefixed(inp))
            ensureStatusOk(cfgResp, "Pairing configuration rejected")
            serverName
        }.onFailure {
            cancelPairing()
        }
    }

    /** Step 2 of PIN pairing: verifies the 6-hex code displayed on the TV and returns the TV cert SHA-256. */
    suspend fun finishPairing(pinHex: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sock = pairingSocket ?: throw IllegalStateException("Pairing session expired — tap Pair again")
            val serverCert = pairingServerCert ?: throw IllegalStateException("Missing TV certificate")
            val clientCert = clientIdentity.second

            val cleanPin = pinHex.trim().uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
            require(cleanPin.length == 6) { "Enter the exact 6-character code shown on your TV screen" }

            val secret = computePairingSecret(clientCert.publicKey as RSAPublicKey, serverCert.publicKey as RSAPublicKey, cleanPin)
            val out = sock.getOutputStream()
            val inp = sock.getInputStream()

            ProtoWriter.writeLengthPrefixed(
                out,
                ProtoWriter.encodePacket {
                    writeVarintField(1, 2)
                    writeVarintField(2, 200)
                    writeMessageField(40) {
                        writeBytesField(1, secret)
                    }
                }
            )
            val resp = ProtoReader.readFields(ProtoReader.readLengthPrefixed(inp))
            ensureStatusOk(resp, "Wrong pairing code — please check the TV screen and try again")
            val fingerprint = sha256Hex(serverCert.encoded)
            fingerprint
        }.also {
            cancelPairing()
        }
    }

    fun cancelPairing() {
        runCatching { pairingSocket?.close() }
        pairingSocket = null
        pairingServerCert = null
    }

    /** Connects to the paired TV's control channel (port 6466). */
    suspend fun connect(host: String, remotePort: Int = 6466, expectedFingerprint: String = ""): Result<String> =
        withContext(Dispatchers.IO) {
            disconnect()
            runCatching {
                var seenCert: X509Certificate? = null
                val ctx = buildSslContext { seenCert = it }
                val sock = (ctx.socketFactory.createSocket() as SSLSocket).apply {
                    soTimeout = 0
                    tcpNoDelay = true
                    connect(InetSocketAddress(host, remotePort), 6000)
                    startHandshake()
                }
                val cert = seenCert ?: (sock.session.peerCertificates.firstOrNull() as? X509Certificate)
                if (expectedFingerprint.isNotBlank() && cert != null) {
                    val actual = sha256Hex(cert.encoded)
                    if (!actual.equals(expectedFingerprint, ignoreCase = true)) {
                        sock.close()
                        throw IllegalStateException("TV certificate changed — re-pair with the 6-digit PIN")
                    }
                }
                controlSocket = sock
                controlOut = sock.getOutputStream()
                connectedHost = host
                startControlReader(sock.getInputStream())
                "Connected to $host:$remotePort"
            }.onFailure {
                disconnect()
            }
        }

    private fun startControlReader(inp: InputStream) {
        readerJob = scope.launch {
            try {
                while (true) {
                    val raw = ProtoReader.readLengthPrefixed(inp)
                    val fields = ProtoReader.readFields(raw)
                    for (f in fields) {
                        when (f.number) {
                            1 -> sendConfigureReply() // RemoteConfigure
                            2 -> sendSetActiveReply() // RemoteSetActive
                            8 -> { // RemotePingRequest
                                val v = ProtoReader.readFields(f.bytes).firstOrNull { it.number == 1 }?.varint ?: 0L
                                sendFrame {
                                    writeMessageField(9) { writeVarintField(1, v) }
                                }
                            }
                            20 -> { // RemoteImeKeyInject
                                val imeFields = ProtoReader.readFields(f.bytes)
                                imeFields.firstOrNull { it.number == 2 }?.let { status ->
                                    val st = ProtoReader.readFields(status.bytes)
                                    st.firstOrNull { it.number == 1 }?.let { imeCounter = it.varint.toInt() }
                                    st.firstOrNull { it.number == 2 }?.let { fieldCounter = it.varint.toInt() }
                                }
                            }
                            3 -> { // RemoteError
                                // Keep alive unless socket drops
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                // Socket disconnected
            } finally {
                disconnect()
            }
        }
    }

    private suspend fun sendConfigureReply() = sendFrame {
        writeMessageField(1) {
            writeVarintField(1, 622)
            writeMessageField(2) {
                writeStringField(1, "Shibma")
                writeStringField(2, "Universal")
                writeVarintField(3, 1)
                writeStringField(4, "1.0.0")
                writeStringField(5, "com.shibma.remote")
                writeStringField(6, "1.0.0")
            }
        }
    }

    private suspend fun sendSetActiveReply() = sendFrame {
        writeMessageField(2) {
            writeVarintField(1, 622)
        }
    }

    suspend fun sendAction(action: RemoteAction): Result<Unit> {
        if (!isConnected) {
            return Result.failure(IllegalStateException("TV is not connected — tap Connect or Pair"))
        }
        val appLink = action.appLinkUrl
        if (!appLink.isNullOrBlank()) {
            return sendFrame {
                writeMessageField(90) {
                    writeStringField(1, appLink)
                }
            }
        }
        if (action.androidKeyCode <= 0) {
            return Result.failure(UnsupportedOperationException("${action.label} is not supported via TV PIN mode"))
        }
        return sendKeyCode(action.androidKeyCode)
    }

    suspend fun sendKeyCode(keyCode: Int, direction: Int = 3): Result<Unit> = sendFrame {
        writeMessageField(10) {
            writeVarintField(1, keyCode)
            writeVarintField(2, direction) // 1=START_LONG, 2=END_LONG, 3=SHORT
        }
    }

    suspend fun sendText(text: String, pressEnter: Boolean = false): Result<Unit> {
        if (!isConnected) {
            return Result.failure(IllegalStateException("TV is not connected"))
        }
        val res = if (text.isNotEmpty()) {
            sendFrame {
                writeMessageField(21) { // RemoteImeBatchEdit
                    writeVarintField(1, imeCounter)
                    writeVarintField(2, fieldCounter)
                    writeMessageField(3) { // RemoteEditInfo
                        writeVarintField(1, 1) // insert
                        writeMessageField(2) { // RemoteImeObject
                            writeVarintField(1, text.length)
                            writeVarintField(2, text.length)
                            writeStringField(3, text)
                        }
                    }
                }
            }
        } else {
            Result.success(Unit)
        }
        if (pressEnter && res.isSuccess) {
            return sendKeyCode(66)
        }
        return res
    }

    private suspend fun sendFrame(build: ProtoWriter.() -> Unit): Result<Unit> =
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                runCatching {
                    val out = controlOut ?: throw IllegalStateException("TV control channel closed")
                    ProtoWriter.writeLengthPrefixed(out, ProtoWriter.encodePacket(build))
                }
            }
        }

    fun disconnect() {
        readerJob?.cancel()
        readerJob = null
        runCatching { controlSocket?.close() }
        controlSocket = null
        controlOut = null
    }

    private fun ensureStatusOk(fields: List<ProtoField>, message: String) {
        val status = fields.firstOrNull { it.number == 2 }?.varint?.toInt() ?: 0
        if (status != 200) {
            throw IllegalStateException("$message (status $status)")
        }
    }

    companion object {
        fun computePairingSecret(
            clientPub: RSAPublicKey,
            serverPub: RSAPublicKey,
            hexPin6: String
        ): ByteArray {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(stripLeadingZero(clientPub.modulus))
            md.update(stripLeadingZero(clientPub.publicExponent))
            md.update(stripLeadingZero(serverPub.modulus))
            md.update(stripLeadingZero(serverPub.publicExponent))
            val alpha = hexPin6.substring(2, 6).chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            md.update(alpha)
            val digest = md.digest()
            val expectedFirst = hexPin6.substring(0, 2).toInt(16).toByte()
            if (digest[0] != expectedFirst) {
                throw IllegalArgumentException("PIN mismatch — check the 6-character code on your TV screen")
            }
            return digest
        }

        private fun stripLeadingZero(v: BigInteger): ByteArray {
            val bytes = v.toByteArray()
            return if (bytes.size > 1 && bytes[0] == 0.toByte()) bytes.copyOfRange(1, bytes.size) else bytes
        }

        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
