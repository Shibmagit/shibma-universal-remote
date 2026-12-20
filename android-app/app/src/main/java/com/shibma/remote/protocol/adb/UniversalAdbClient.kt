package com.shibma.remote.protocol.adb

import android.content.Context
import com.shibma.remote.core.model.RemoteAction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

internal data class AdbPacket(
    val command: Int,
    val arg0: Int,
    val arg1: Int,
    val payload: ByteArray = ByteArray(0)
) {
    fun encode(): ByteArray {
        val sum = payload.fold(0) { acc, b -> acc + (b.toInt() and 0xFF) }
        val buffer = ByteBuffer.allocate(24 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putInt(command)
        buffer.putInt(arg0)
        buffer.putInt(arg1)
        buffer.putInt(payload.size)
        buffer.putInt(sum)
        buffer.putInt(command xor -1)
        buffer.put(payload)
        return buffer.array()
    }

    companion object {
        const val CMD_CNXN = 0x4e584e43
        const val CMD_AUTH = 0x48545541
        const val CMD_OPEN = 0x4e45504f
        const val CMD_OKAY = 0x59414b4f
        const val CMD_CLSE = 0x45534c43
        const val CMD_WRTE = 0x45545257

        const val AUTH_TOKEN = 1
        const val AUTH_SIGNATURE = 2
        const val AUTH_RSAPUBLICKEY = 3

        fun readFrom(input: InputStream): AdbPacket {
            val header = readExact(input, 24)
            val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val cmd = bb.int
            val arg0 = bb.int
            val arg1 = bb.int
            val length = bb.int
            bb.int
            val magic = bb.int
            if (magic != (cmd xor -1)) {
                throw IllegalStateException("Invalid ADB packet magic")
            }
            if (length < 0 || length > 1024 * 1024) {
                throw IllegalStateException("Invalid ADB payload size: $length")
            }
            val payload = if (length > 0) readExact(input, length) else ByteArray(0)
            return AdbPacket(cmd, arg0, arg1, payload)
        }

        private fun readExact(input: InputStream, count: Int): ByteArray {
            val buf = ByteArray(count)
            var offset = 0
            while (offset < count) {
                val read = input.read(buf, offset, count - offset)
                if (read <= 0) throw EOFException("ADB socket closed")
                offset += read
            }
            return buf
        }
    }
}

/**
 * Universal Wi-Fi ADB TCP client with RSA-2048 AUTH approval ("Allow debugging?"),
 * automatic binary /dev/input/event0 fast-path probing, and universal `input keyevent` fallback.
 */
class UniversalAdbClient(context: Context) {
    private val keyStore = AdbKeyStore(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectMutex = Mutex()
    private val writeMutex = Mutex()
    private val shellWriteMutex = Mutex()
    private val eventWriteMutex = Mutex()
    private val nextStreamId = AtomicInteger(1)

    private var socket: Socket? = null
    private var output: OutputStream? = null
    private var readerJob: Job? = null

    private var shellLocalId = 0
    private var shellRemoteId = 0
    private var eventLocalId = 0
    private var eventRemoteId = 0
    private var use24ByteInputEvent = false
    private var hasWritableEventNode = false

    private val openWaiters = ConcurrentHashMap<Int, CompletableDeferred<Int>>()
    private val okayWaiters = ConcurrentHashMap<Int, CompletableDeferred<Unit>>()

    @Volatile
    private var disconnectedUnexpectedly = false

    val isConnected: Boolean
        get() = !disconnectedUnexpectedly && socket?.isConnected == true && socket?.isClosed == false && shellRemoteId != 0

    suspend fun connect(
        host: String,
        port: Int = 5555,
        timeoutMs: Int = 4500,
        onAwaitingApproval: (() -> Unit)? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        connectMutex.withLock {
            disconnectInternal()
            runCatching {
                val sock = Socket()
                sock.tcpNoDelay = true
                sock.connect(InetSocketAddress(host, port), timeoutMs)
                val inp = sock.getInputStream()
                val out = sock.getOutputStream()

                val cnxn = AdbPacket(
                    command = AdbPacket.CMD_CNXN,
                    arg0 = 0x01000000,
                    arg1 = 4096,
                    payload = "host::shibma-universal-remote\u0000".toByteArray(Charsets.UTF_8)
                )
                out.write(cnxn.encode())
                out.flush()

                sock.soTimeout = timeoutMs
                var resp = AdbPacket.readFrom(inp)
                var sentSignature = false
                var sentPubKey = false

                while (resp.command == AdbPacket.CMD_AUTH && resp.arg0 == AdbPacket.AUTH_TOKEN) {
                    if (!sentSignature) {
                        sentSignature = true
                        val sig = keyStore.signToken(resp.payload)
                        out.write(AdbPacket(AdbPacket.CMD_AUTH, AdbPacket.AUTH_SIGNATURE, 0, sig).encode())
                        out.flush()
                        sock.soTimeout = timeoutMs
                        resp = AdbPacket.readFrom(inp)
                    } else if (!sentPubKey) {
                        sentPubKey = true
                        onAwaitingApproval?.invoke()
                        val pub = keyStore.publicKeyPayload()
                        out.write(AdbPacket(AdbPacket.CMD_AUTH, AdbPacket.AUTH_RSAPUBLICKEY, 0, pub).encode())
                        out.flush()
                        // Allow generous time for user to press "Allow" on TV screen
                        sock.soTimeout = 45_000
                        resp = AdbPacket.readFrom(inp)
                    } else {
                        break
                    }
                }

                sock.soTimeout = 0
                if (resp.command != AdbPacket.CMD_CNXN) {
                    sock.close()
                    throw IllegalStateException("TV did not authorize ADB connection (tap Allow on TV and retry)")
                }

                socket = sock
                output = out
                disconnectedUnexpectedly = false
                val banner = resp.payload.toString(Charsets.UTF_8).trimEnd('\u0000')
                use24ByteInputEvent = banner.contains("arm64", ignoreCase = true)
                startReader(inp)
                openShellStream()
                runCatching {
                    openEventStream()
                    hasWritableEventNode = eventRemoteId != 0
                }.onFailure {
                    hasWritableEventNode = false
                }
                banner.ifBlank { "ADB connected to $host:$port" }
            }
        }
    }

    private suspend fun openStream(destination: String): Pair<Int, Int> {
        val localId = nextStreamId.getAndIncrement()
        val deferred = CompletableDeferred<Int>()
        openWaiters[localId] = deferred
        sendRawPacket(
            AdbPacket(
                command = AdbPacket.CMD_OPEN,
                arg0 = localId,
                arg1 = 0,
                payload = "$destination\u0000".toByteArray(Charsets.UTF_8)
            )
        )
        val remoteId = withTimeout(3000) { deferred.await() }
        return localId to remoteId
    }

    private suspend fun openShellStream() {
        val (local, remote) = openStream("shell:")
        shellLocalId = local
        shellRemoteId = remote
    }

    private suspend fun openEventStream() {
        val (local, remote) = openStream("shell:cat > /dev/input/event0")
        eventLocalId = local
        eventRemoteId = remote
    }

    private fun startReader(inp: InputStream) {
        readerJob = scope.launch {
            try {
                while (true) {
                    val pkt = AdbPacket.readFrom(inp)
                    when (pkt.command) {
                        AdbPacket.CMD_OKAY -> {
                            val localId = pkt.arg1
                            openWaiters.remove(localId)?.complete(pkt.arg0)
                            okayWaiters.remove(localId)?.complete(Unit)
                        }
                        AdbPacket.CMD_WRTE -> {
                            sendRawPacket(AdbPacket(AdbPacket.CMD_OKAY, pkt.arg1, pkt.arg0))
                        }
                        AdbPacket.CMD_CLSE -> {
                            val localId = pkt.arg1
                            openWaiters.remove(localId)?.completeExceptionally(EOFException("Stream closed"))
                            okayWaiters.remove(localId)?.completeExceptionally(EOFException("Stream closed"))
                            if (localId == eventLocalId) {
                                eventLocalId = 0
                                eventRemoteId = 0
                                hasWritableEventNode = false
                            }
                            if (localId == shellLocalId) {
                                sendRawPacket(AdbPacket(AdbPacket.CMD_CLSE, localId, pkt.arg0))
                                break
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                // Socket closed
            } finally {
                disconnectedUnexpectedly = true
                openWaiters.values.forEach { it.completeExceptionally(EOFException("ADB closed")) }
                openWaiters.clear()
                okayWaiters.values.forEach { it.completeExceptionally(EOFException("ADB closed")) }
                okayWaiters.clear()
            }
        }
    }

    private suspend fun sendRawPacket(packet: AdbPacket) {
        writeMutex.withLock {
            val out = output ?: throw IllegalStateException("Not connected")
            out.write(packet.encode())
            out.flush()
        }
    }

    private suspend fun writeStreamWithAck(
        localId: Int,
        remoteId: Int,
        payload: ByteArray,
        streamMutex: Mutex
    ): Result<Unit> = withContext(Dispatchers.IO) {
        streamMutex.withLock {
            runCatching {
                if (!isConnected || localId == 0 || remoteId == 0) {
                    throw IllegalStateException("Not connected")
                }
                val ack = CompletableDeferred<Unit>()
                okayWaiters[localId] = ack
                sendRawPacket(AdbPacket(AdbPacket.CMD_WRTE, localId, remoteId, payload))
                withTimeout(2500) { ack.await() }
            }.onFailure { err ->
                okayWaiters.remove(localId)
                if (err is EOFException || err is java.io.IOException) {
                    disconnectInternal()
                }
            }
        }
    }

    private suspend fun writeShellLine(cmd: String): Result<Unit> {
        val line = if (cmd.endsWith("\n")) cmd else "$cmd\n"
        return writeStreamWithAck(
            shellLocalId,
            shellRemoteId,
            line.toByteArray(Charsets.UTF_8),
            shellWriteMutex
        )
    }

    private fun buildInputEvents(vararg events: Triple<Int, Int, Int>): ByteArray {
        val structSize = if (use24ByteInputEvent) 24 else 16
        val buf = ByteBuffer.allocate(structSize * events.size).order(ByteOrder.LITTLE_ENDIAN)
        for ((type, code, value) in events) {
            if (use24ByteInputEvent) {
                buf.putLong(0L)
                buf.putLong(0L)
            } else {
                buf.putInt(0)
                buf.putInt(0)
            }
            buf.putShort(type.toShort())
            buf.putShort(code.toShort())
            buf.putInt(value)
        }
        return buf.array()
    }

    private suspend fun writeEvents(vararg events: Triple<Int, Int, Int>): Result<Unit> {
        if (hasWritableEventNode && eventLocalId != 0 && eventRemoteId != 0) {
            val res = writeStreamWithAck(eventLocalId, eventRemoteId, buildInputEvents(*events), eventWriteMutex)
            if (res.isSuccess) return res
        }
        val fallback = events.joinToString(";") { (t, c, v) -> "sendevent /dev/input/event0 $t $c $v" }
        return writeShellLine(fallback)
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        connectMutex.withLock { disconnectInternal() }
    }

    suspend fun sendAction(action: RemoteAction): Result<Unit> {
        val link = action.appLinkUrl
        if (!link.isNullOrBlank()) {
            return writeShellLine("am start -a android.intent.action.VIEW -d \"$link\"")
        }
        if (action.androidKeyCode > 0 && !hasWritableEventNode) {
            return writeShellLine("input keyevent ${action.androidKeyCode}")
        }
        val scan = action.linuxScancode
        return when {
            scan != null && hasWritableEventNode -> writeEvents(
                Triple(1, scan, 1),
                Triple(0, 0, 0),
                Triple(1, scan, 0),
                Triple(0, 0, 0)
            )
            action.androidKeyCode > 0 -> writeShellLine("input keyevent ${action.androidKeyCode}")
            else -> Result.failure(UnsupportedOperationException("${action.label} isn't mapped for ADB"))
        }
    }

    suspend fun sendMouseMove(dx: Int, dy: Int): Result<Unit> {
        if (dx == 0 && dy == 0) return Result.success(Unit)
        val events = mutableListOf<Triple<Int, Int, Int>>()
        if (dx != 0) events += Triple(2, 0, dx)
        if (dy != 0) events += Triple(2, 1, dy)
        events += Triple(0, 0, 0)
        return writeEvents(*events.toTypedArray())
    }

    suspend fun sendMouseClick(): Result<Unit> =
        if (hasWritableEventNode) {
            writeEvents(
                Triple(1, 272, 1), Triple(0, 0, 0),
                Triple(1, 272, 0), Triple(0, 0, 0)
            )
        } else {
            writeShellLine("input keyevent 23")
        }

    suspend fun sendMouseButtonState(pressed: Boolean): Result<Unit> =
        writeEvents(Triple(1, 272, if (pressed) 1 else 0), Triple(0, 0, 0))

    suspend fun sendMouseScroll(wheelDelta: Int): Result<Unit> {
        if (wheelDelta == 0) return Result.success(Unit)
        return if (hasWritableEventNode) {
            writeEvents(Triple(2, 8, wheelDelta), Triple(0, 0, 0))
        } else {
            val key = if (wheelDelta > 0) 19 else 20
            writeShellLine("input keyevent $key")
        }
    }

    suspend fun sendText(rawText: String, pressEnter: Boolean = false): Result<Unit> {
        if (rawText.isEmpty() && !pressEnter) return Result.success(Unit)
        val parts = mutableListOf<String>()
        if (rawText.isNotEmpty()) {
            val escaped = rawText
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("$", "\\$")
                .replace("`", "\\`")
                .replace(" ", "%s")
            parts += "input text \"$escaped\""
        }
        if (pressEnter) {
            parts += "input keyevent 66"
        }
        return writeShellLine(parts.joinToString(";"))
    }

    suspend fun sendBackspace(): Result<Unit> = writeShellLine("input keyevent 67")

    private fun disconnectInternal() {
        disconnectedUnexpectedly = true
        shellLocalId = 0
        shellRemoteId = 0
        eventLocalId = 0
        eventRemoteId = 0
        hasWritableEventNode = false
        readerJob?.cancel()
        readerJob = null
        runCatching { socket?.close() }
        socket = null
        output = null
    }
}
