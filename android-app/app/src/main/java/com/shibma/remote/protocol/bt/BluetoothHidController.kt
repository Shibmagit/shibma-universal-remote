package com.shibma.remote.protocol.bt

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppQosSettings
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.shibma.remote.core.model.RemoteAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class BtConnectionStatus(
    val supportedOnPhone: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
    val bluetoothEnabled: Boolean = false,
    val hasPermission: Boolean = false,
    val appRegistered: Boolean = false,
    val connectedDeviceName: String? = null,
    val connectedDeviceMac: String? = null,
    val bondedDevices: List<Pair<String, String>> = emptyList(),
    val message: String = ""
)

object HidKeyMapper {
    private const val MOD_SHIFT = 0x02

    fun mapChar(ch: Char): Pair<Int, Int>? = when (ch) {
        in 'a'..'z' -> 0 to (0x04 + (ch - 'a'))
        in 'A'..'Z' -> MOD_SHIFT to (0x04 + (ch - 'A'))
        in '1'..'9' -> 0 to (0x1E + (ch - '1'))
        '0' -> 0 to 0x27
        '\n' -> 0 to 0x28
        '\t' -> 0 to 0x2B
        ' ' -> 0 to 0x2C
        '-' -> 0 to 0x2D
        '_' -> MOD_SHIFT to 0x2D
        '=' -> 0 to 0x2E
        '+' -> MOD_SHIFT to 0x2E
        '[' -> 0 to 0x2F
        '{' -> MOD_SHIFT to 0x2F
        ']' -> 0 to 0x30
        '}' -> MOD_SHIFT to 0x30
        '\\' -> 0 to 0x31
        '|' -> MOD_SHIFT to 0x31
        ';' -> 0 to 0x33
        ':' -> MOD_SHIFT to 0x33
        '\'' -> 0 to 0x34
        '"' -> MOD_SHIFT to 0x34
        '`' -> 0 to 0x35
        '~' -> MOD_SHIFT to 0x35
        ',' -> 0 to 0x36
        '<' -> MOD_SHIFT to 0x36
        '.' -> 0 to 0x37
        '>' -> MOD_SHIFT to 0x37
        '/' -> 0 to 0x38
        '?' -> MOD_SHIFT to 0x38
        '!' -> MOD_SHIFT to 0x1E
        '@' -> MOD_SHIFT to 0x1F
        '#' -> MOD_SHIFT to 0x20
        '$' -> MOD_SHIFT to 0x21
        '%' -> MOD_SHIFT to 0x22
        '^' -> MOD_SHIFT to 0x23
        '&' -> MOD_SHIFT to 0x24
        '*' -> MOD_SHIFT to 0x25
        '(' -> MOD_SHIFT to 0x26
        ')' -> MOD_SHIFT to 0x27
        else -> null
    }
}

class BluetoothHidController(private val context: Context) {
    private val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val btAdapter: BluetoothAdapter? = btManager?.adapter

    private val _status = MutableStateFlow(
        BtConnectionStatus(
            supportedOnPhone = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
            bluetoothEnabled = btAdapter?.isEnabled == true,
            hasPermission = hasRequiredPermissions(),
            message = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                "Bluetooth HID requires Android 9+ on this phone"
            } else {
                "Bluetooth HID ready"
            }
        )
    )
    val status: StateFlow<BtConnectionStatus> = _status.asStateFlow()

    private var hidDevice: BluetoothHidDevice? = null
    private var connectedHost: BluetoothDevice? = null

    fun hasRequiredPermissions(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    @SuppressLint("MissingPermission")
    fun refreshStatus() {
        val enabled = btAdapter?.isEnabled == true
        val perm = hasRequiredPermissions()
        val bonded = if (perm && enabled) {
            runCatching {
                btAdapter?.bondedDevices
                    ?.map { (it.name ?: "Unknown Device") to it.address }
                    ?.sortedWith(
                        compareByDescending<Pair<String, String>> { (name, _) ->
                            name.contains("TV", ignoreCase = true) ||
                                name.contains("Shield", ignoreCase = true) ||
                                name.contains("Fire", ignoreCase = true) ||
                                name.contains("Box", ignoreCase = true) ||
                                name.contains("UiSTB", ignoreCase = true)
                        }.thenBy { it.first.lowercase() }
                    )
                    ?: emptyList()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        _status.value = _status.value.copy(
            bluetoothEnabled = enabled,
            hasPermission = perm,
            bondedDevices = bonded,
            connectedDeviceName = if (perm) runCatching { connectedHost?.name }.getOrNull() else null,
            connectedDeviceMac = if (perm) runCatching { connectedHost?.address }.getOrNull() else null
        )
    }

    fun initialize(): Result<Unit> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Result.failure(UnsupportedOperationException("Bluetooth HID requires Android 9+"))
        }
        if (!hasRequiredPermissions()) {
            refreshStatus()
            return Result.failure(SecurityException("Bluetooth permission not granted"))
        }
        val adapter = btAdapter ?: return Result.failure(IllegalStateException("No Bluetooth hardware"))
        if (!adapter.isEnabled) {
            refreshStatus()
            return Result.failure(IllegalStateException("Turn on Bluetooth on your phone first"))
        }
        return initHidProfile(adapter)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private fun initHidProfile(adapter: BluetoothAdapter): Result<Unit> {
        if (hidDevice != null && _status.value.appRegistered) {
            refreshStatus()
            return Result.success(Unit)
        }
        val ok = adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile != BluetoothProfile.HID_DEVICE) return
                val hid = proxy as BluetoothHidDevice
                hidDevice = hid
                val sdp = BluetoothHidDeviceAppSdpSettings(
                    "Shibma Remote",
                    "Universal Keyboard, Media & Mouse Remote",
                    "Shibma",
                    BluetoothHidDevice.SUBCLASS1_COMBO,
                    COMPOSITE_HID_DESCRIPTOR
                )
                val qos = BluetoothHidDeviceAppQosSettings(
                    BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
                    800, 9, 0, 11250, BluetoothHidDeviceAppQosSettings.MAX
                )
                hid.registerApp(sdp, null, qos, { it.run() }, hidCallback)
            }

            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hidDevice = null
                    connectedHost = null
                    _status.value = _status.value.copy(
                        appRegistered = false,
                        connectedDeviceName = null,
                        connectedDeviceMac = null,
                        message = "Bluetooth HID service disconnected"
                    )
                }
            }
        }, BluetoothProfile.HID_DEVICE)

        return if (ok) {
            refreshStatus()
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Phone ROM does not support Bluetooth HID Device profile"))
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            _status.value = _status.value.copy(
                appRegistered = registered,
                message = if (registered) "Bluetooth HID active — select your paired TV" else "Bluetooth HID unregistered"
            )
            refreshStatus()
        }

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    connectedHost = device
                    val name = device?.name ?: device?.address ?: "TV"
                    _status.value = _status.value.copy(
                        connectedDeviceName = name,
                        connectedDeviceMac = device?.address,
                        message = "Bluetooth connected: $name"
                    )
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    _status.value = _status.value.copy(message = "Connecting Bluetooth...")
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    connectedHost = null
                    _status.value = _status.value.copy(
                        connectedDeviceName = null,
                        connectedDeviceMac = null,
                        message = "Bluetooth disconnected"
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToAddress(address: String): Result<Unit> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Result.failure(UnsupportedOperationException("Requires Android 9+"))
        }
        val hid = hidDevice ?: return Result.failure(IllegalStateException("Bluetooth HID not initialized"))
        val device = btAdapter?.getRemoteDevice(address)
            ?: return Result.failure(IllegalArgumentException("Device not found: $address"))
        return if (hid.connect(device)) Result.success(Unit)
        else Result.failure(IllegalStateException("Failed to start Bluetooth connection"))
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            connectedHost?.let { hidDevice?.disconnect(it) }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun sendAction(action: RemoteAction): Result<Unit> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return@withContext Result.failure(UnsupportedOperationException("Requires Android 9+"))
        }
        val hid = hidDevice ?: return@withContext Result.failure(IllegalStateException("Bluetooth HID not ready"))
        val host = connectedHost ?: return@withContext Result.failure(IllegalStateException("Pair and connect your TV first"))

        when {
            action.hidKeyboardUsage != null -> {
                sendKeyboardUsage(hid, host, action.hidModifier, action.hidKeyboardUsage)
                Result.success(Unit)
            }
            action.hidConsumerUsage != null -> {
                val lo = (action.hidConsumerUsage and 0xFF).toByte()
                val hi = ((action.hidConsumerUsage ushr 8) and 0xFF).toByte()
                hid.sendReport(host, REPORT_ID_CONSUMER, byteArrayOf(lo, hi))
                delay(24)
                hid.sendReport(host, REPORT_ID_CONSUMER, byteArrayOf(0, 0))
                Result.success(Unit)
            }
            else -> Result.failure(
                UnsupportedOperationException("${action.label} isn't supported over Bluetooth HID (use Wi-Fi TV PIN or ADB)")
            )
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun sendText(text: String, pressEnter: Boolean = false): Result<Unit> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Result.failure(UnsupportedOperationException("Requires Android 9+"))
        }
        val hid = hidDevice ?: return Result.failure(IllegalStateException("Bluetooth HID not ready"))
        val host = connectedHost ?: return Result.failure(IllegalStateException("Connect Bluetooth first"))
        for (ch in text) {
            val mapped = HidKeyMapper.mapChar(ch) ?: continue
            sendKeyboardUsage(hid, host, mapped.first, mapped.second)
            delay(18)
        }
        if (pressEnter) sendKeyboardUsage(hid, host, 0, 0x28)
        return Result.success(Unit)
    }

    @SuppressLint("MissingPermission")
    suspend fun sendBackspace(): Result<Unit> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Result.failure(UnsupportedOperationException("Requires Android 9+"))
        }
        val hid = hidDevice ?: return Result.failure(IllegalStateException("Bluetooth HID not ready"))
        val host = connectedHost ?: return Result.failure(IllegalStateException("Connect Bluetooth first"))
        sendKeyboardUsage(hid, host, 0, 0x2A)
        return Result.success(Unit)
    }

    @Volatile
    var mouseButtonsMask: Int = 0
        private set

    @SuppressLint("MissingPermission")
    suspend fun setMouseLeftButtonHeld(held: Boolean): Result<Unit> {
        mouseButtonsMask = if (held) 1 else 0
        return sendMouseReport(mouseButtonsMask, 0, 0, 0, 0)
    }

    @SuppressLint("MissingPermission")
    suspend fun sendMouseReport(
        buttons: Int,
        dx: Int,
        dy: Int,
        wheel: Int = 0,
        pan: Int = 0
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return@withContext Result.failure(UnsupportedOperationException("Requires Android 9+"))
        }
        val hid = hidDevice ?: return@withContext Result.failure(IllegalStateException("Bluetooth HID not ready"))
        val host = connectedHost ?: return@withContext Result.failure(IllegalStateException("Connect Bluetooth first"))
        val report = byteArrayOf(
            (buttons and 0x07).toByte(),
            dx.coerceIn(-127, 127).toByte(),
            dy.coerceIn(-127, 127).toByte(),
            wheel.coerceIn(-127, 127).toByte(),
            pan.coerceIn(-127, 127).toByte()
        )
        if (hid.sendReport(host, REPORT_ID_MOUSE, report)) Result.success(Unit)
        else Result.failure(IllegalStateException("Bluetooth HID report dropped"))
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private suspend fun sendKeyboardUsage(
        hid: BluetoothHidDevice,
        host: BluetoothDevice,
        modifier: Int,
        usage: Int
    ) {
        hid.sendReport(host, REPORT_ID_KEYBOARD, byteArrayOf(modifier.toByte(), 0, usage.toByte(), 0, 0, 0, 0, 0))
        delay(20)
        hid.sendReport(host, REPORT_ID_KEYBOARD, byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0))
    }

    @SuppressLint("MissingPermission")
    fun release() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                hidDevice?.unregisterApp()
                btAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hidDevice)
            }
            hidDevice = null
            connectedHost = null
        }
    }

    companion object {
        private const val REPORT_ID_KEYBOARD = 1
        private const val REPORT_ID_CONSUMER = 2
        private const val REPORT_ID_MOUSE = 3

        private val COMPOSITE_HID_DESCRIPTOR = byteArrayOf(
            0x05, 0x01, 0x09, 0x06, 0xA1.toByte(), 0x01,
            0x85.toByte(), 0x01,
            0x05, 0x07, 0x19, 0xE0.toByte(), 0x29, 0xE7.toByte(),
            0x15, 0x00, 0x25, 0x01, 0x75, 0x01, 0x95.toByte(), 0x08, 0x81.toByte(), 0x02,
            0x95.toByte(), 0x01, 0x75, 0x08, 0x81.toByte(), 0x01,
            0x95.toByte(), 0x06, 0x75, 0x08, 0x15, 0x00, 0x26, 0xFF.toByte(), 0x00,
            0x05, 0x07, 0x19, 0x00, 0x29, 0xFF.toByte(), 0x81.toByte(), 0x00,
            0xC0.toByte(),

            0x05, 0x0C, 0x09, 0x01, 0xA1.toByte(), 0x01,
            0x85.toByte(), 0x02,
            0x15, 0x00, 0x26, 0xFF.toByte(), 0x03,
            0x19, 0x00, 0x2A, 0xFF.toByte(), 0x03,
            0x75, 0x10, 0x95.toByte(), 0x01, 0x81.toByte(), 0x00,
            0xC0.toByte(),

            0x05, 0x01, 0x09, 0x02, 0xA1.toByte(), 0x01,
            0x85.toByte(), 0x03,
            0x09, 0x01, 0xA1.toByte(), 0x00,
            0x05, 0x09, 0x19, 0x01, 0x29, 0x03,
            0x15, 0x00, 0x25, 0x01, 0x95.toByte(), 0x03, 0x75, 0x01, 0x81.toByte(), 0x02,
            0x95.toByte(), 0x01, 0x75, 0x05, 0x81.toByte(), 0x01,
            0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38,
            0x15, 0x81.toByte(), 0x25, 0x7F, 0x75, 0x08, 0x95.toByte(), 0x03, 0x81.toByte(), 0x06,
            0x05, 0x0C, 0x0A, 0x38, 0x02,
            0x15, 0x81.toByte(), 0x25, 0x7F, 0x75, 0x08, 0x95.toByte(), 0x01, 0x81.toByte(), 0x06,
            0xC0.toByte(),
            0xC0.toByte()
        )
    }
}
