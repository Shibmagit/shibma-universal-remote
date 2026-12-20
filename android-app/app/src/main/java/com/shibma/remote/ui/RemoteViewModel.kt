package com.shibma.remote.ui

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shibma.remote.BuildConfig
import com.shibma.remote.core.model.AppSettings
import com.shibma.remote.core.model.DiscoveredTv
import com.shibma.remote.core.model.RemoteAction
import com.shibma.remote.core.model.ScrollMode
import com.shibma.remote.core.model.TransportType
import com.shibma.remote.core.model.TvProfile
import com.shibma.remote.core.storage.ProfileRepository
import com.shibma.remote.core.storage.SettingsStore
import com.shibma.remote.discovery.TvDiscoveryManager
import com.shibma.remote.haptic.HapticManager
import com.shibma.remote.protocol.adb.UniversalAdbClient
import com.shibma.remote.protocol.atv.AtvV2Client
import com.shibma.remote.protocol.bridge.BridgeUdpClient
import com.shibma.remote.protocol.bt.BluetoothHidController
import com.shibma.remote.protocol.bt.BtConnectionStatus
import com.shibma.remote.protocol.ir.IrBlasterController
import com.shibma.remote.protocol.ir.IrBrandDatabase
import com.shibma.remote.protocol.ir.IrEncoders
import com.shibma.remote.sensor.AirMouseController
import com.shibma.remote.sensor.AirMouseStatus
import com.shibma.remote.update.ReleaseInfo
import com.shibma.remote.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

enum class NoticeAction {
    OPEN_DEVICES,
    START_ATV_PAIRING,
    OPEN_BT_DIALOG,
    CONNECT_ACTIVE
}

data class AppNotice(
    val title: String,
    val message: String,
    val isError: Boolean = true,
    val actionLabel: String? = null,
    val action: NoticeAction? = null
)

data class RemoteUiState(
    val profiles: List<TvProfile> = emptyList(),
    val activeProfileId: String = "",
    val irAvailable: Boolean = false,
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val awaitingAtvPin: Boolean = false,
    val pairingTvName: String = "",
    val pairingBusy: Boolean = false,
    val statusText: String = "Tap TV pill to add or connect",
    val lastActionText: String = "",
    val settings: AppSettings = AppSettings(),
    val isDiscovering: Boolean = false,
    val discoveredTvs: List<DiscoveredTv> = emptyList(),
    val discoveryMessage: String? = null,
    val checkingUpdate: Boolean = false,
    val updateMessage: String? = null,
    val availableRelease: ReleaseInfo? = null,
    val activeNotice: AppNotice? = null,
    val isVoiceListening: Boolean = false,
    val voicePartialText: String = "",
    val voiceTextDraft: String = "",
    val isDragHeld: Boolean = false
) {
    val activeProfile: TvProfile
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull() ?: TvProfile()
}

class RemoteViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val profileRepo = ProfileRepository(application)
    private val discoveryManager = TvDiscoveryManager(application)
    private val irController = IrBlasterController(application)
    private val atvClient = AtvV2Client(application)
    private val adbClient = UniversalAdbClient(application)
    private val bridgeUdpClient = BridgeUdpClient()
    private val hapticManager = HapticManager(application)
    val bluetoothController = BluetoothHidController(application)
    private val airMouseController = AirMouseController(application)

    val btStatus: StateFlow<BtConnectionStatus> = bluetoothController.status
    val airMouseStatus: StateFlow<AirMouseStatus> = airMouseController.status

    private val initialProfiles = profileRepo.loadProfiles()
    private val initialActiveId = profileRepo.loadActiveId(initialProfiles.first().id)
        .takeIf { id -> initialProfiles.any { it.id == id } } ?: initialProfiles.first().id
    private val initialSettings = settingsStore.load()

    private val _uiState = MutableStateFlow(
        RemoteUiState(
            profiles = initialProfiles,
            activeProfileId = initialActiveId,
            irAvailable = irController.isAvailable,
            settings = initialSettings,
            statusText = buildIdleStatus(initialProfiles.first { it.id == initialActiveId })
        )
    )
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    private var holdJob: Job? = null
    private var mouseFlushJob: Job? = null
    private var bridgeFlushJob: Job? = null
    private var scrollFlushJob: Job? = null
    private var horizontalScrollFlushJob: Job? = null
    private var scrollHoldJob: Job? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private val pendingMouseDx = AtomicInteger(0)
    private val pendingMouseDy = AtomicInteger(0)
    private val pendingScroll = AtomicInteger(0)
    private val pendingHorizontalScroll = AtomicInteger(0)
    private val pendingBridgeLock = Any()
    private var pendingBridgeDx = 0f
    private var pendingBridgeDy = 0f

    init {
        airMouseController.updateTuning(
            sensitivity = initialSettings.airMouseSensitivity,
            smoothing = initialSettings.airMouseSmoothing,
            deadzone = initialSettings.airMouseDeadzone,
            invertY = initialSettings.airMouseInvertY
        )
        viewModelScope.launch {
            bluetoothController.status.collect { bt ->
                if (_uiState.value.activeProfile.transport == TransportType.BLUETOOTH_HID) {
                    _uiState.update {
                        it.copy(
                            isConnected = bt.connectedDeviceName != null,
                            statusText = bt.connectedDeviceName?.let { name -> "Bluetooth • $name" } ?: bt.message
                        )
                    }
                }
            }
        }
    }

    private fun buildIdleStatus(profile: TvProfile): String = when (profile.transport) {
        TransportType.ATV_V2 -> when {
            profile.host.isBlank() -> "Tap here to scan or add a TV"
            !profile.atvPaired -> "Ready to pair with ${profile.host}"
            else -> "TV PIN • Tap Connect (${profile.host})"
        }
        TransportType.WIFI_ADB -> if (profile.host.isBlank()) "ADB • Set TV IP" else "ADB • ${profile.host}:${profile.adbPort}"
        TransportType.BLUETOOTH_HID -> profile.btName.ifBlank { "Bluetooth • Pick paired TV" }
        TransportType.IR_BLASTER -> {
            val cs = IrBrandDatabase.findCodeSet(profile.irCodeSetId)
            if (irController.isAvailable) "IR • ${cs?.label ?: profile.irBrandId}" else "No IR blaster on phone"
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_uiState.value.settings)
        settingsStore.save(updated)
        airMouseController.updateTuning(
            sensitivity = updated.airMouseSensitivity,
            smoothing = updated.airMouseSmoothing,
            deadzone = updated.airMouseDeadzone,
            invertY = updated.airMouseInvertY
        )
        _uiState.update { it.copy(settings = updated) }
    }

    fun resetSettings() {
        updateSettings { AppSettings() }
        showNotice("Settings Reset", "Themes, glass, pointer, and haptic settings were restored to defaults (saved TVs kept).", isError = false)
    }

    fun selectProfile(profileId: String) {
        val target = _uiState.value.profiles.firstOrNull { it.id == profileId } ?: return
        disconnectCurrent()
        profileRepo.saveProfiles(_uiState.value.profiles, target.id)
        val btConnected = target.transport == TransportType.BLUETOOTH_HID &&
            btStatus.value.connectedDeviceName != null
        _uiState.update {
            it.copy(
                activeProfileId = target.id,
                isConnected = btConnected || (target.transport == TransportType.IR_BLASTER && irController.isAvailable),
                lastActionText = "",
                statusText = buildIdleStatus(target)
            )
        }
        if (target.transport == TransportType.ATV_V2 && target.host.isNotBlank() && target.atvPaired) {
            connectActiveProfile()
        } else if (target.transport == TransportType.WIFI_ADB && target.host.isNotBlank()) {
            connectActiveProfile()
        }
    }

    fun upsertProfile(profile: TvProfile, makeActive: Boolean = true) {
        val current = _uiState.value.profiles.toMutableList()
        val idx = current.indexOfFirst { it.id == profile.id }
        if (idx >= 0) current[idx] = profile else current += profile
        val nextActive = if (makeActive) profile.id else _uiState.value.activeProfileId
        profileRepo.saveProfiles(current, nextActive)
        _uiState.update {
            it.copy(
                profiles = current,
                activeProfileId = nextActive,
                statusText = if (makeActive) buildIdleStatus(profile) else it.statusText
            )
        }
    }

    fun deleteProfile(profileId: String) {
        val current = _uiState.value.profiles.filterNot { it.id == profileId }
        if (current.isEmpty()) return
        val nextActive = if (_uiState.value.activeProfileId == profileId) current.first().id else _uiState.value.activeProfileId
        profileRepo.saveProfiles(current, nextActive)
        if (_uiState.value.activeProfileId == profileId) disconnectCurrent()
        val active = current.first { it.id == nextActive }
        _uiState.update {
            it.copy(
                profiles = current,
                activeProfileId = nextActive,
                statusText = buildIdleStatus(active)
            )
        }
    }

    fun setActiveTransport(transport: TransportType) {
        val p = _uiState.value.activeProfile.copy(transport = transport)
        disconnectCurrent()
        upsertProfile(p, makeActive = true)
        if (transport == TransportType.BLUETOOTH_HID) {
            initAndRefreshBluetooth()
        } else if (transport == TransportType.IR_BLASTER) {
            _uiState.update { it.copy(isConnected = irController.isAvailable) }
        }
    }

    fun disconnectCurrent() {
        stopHold()
        stopScrollHold()
        atvClient.disconnect()
        viewModelScope.launch { adbClient.disconnect() }
        _uiState.update { it.copy(isConnected = false, isConnecting = false) }
    }

    fun connectActiveProfile() {
        val profile = _uiState.value.activeProfile
        when (profile.transport) {
            TransportType.ATV_V2 -> {
                if (profile.host.isBlank()) {
                    showNotice("No TV Selected", "Scan your Wi-Fi or enter your TV IP address first.", isError = false, actionLabel = "Devices", action = NoticeAction.OPEN_DEVICES)
                    return
                }
                if (!profile.atvPaired) {
                    beginAtvPairing(profile)
                    return
                }
                _uiState.update { it.copy(isConnecting = true, statusText = "Connecting to ${profile.name}...") }
                viewModelScope.launch {
                    val res = atvClient.connect(profile.host, profile.atvRemotePort, profile.atvServerCertSha256)
                    res.fold(
                        onSuccess = {
                            _uiState.update { it.copy(isConnecting = false, isConnected = true, statusText = "Connected • ${profile.name}") }
                        },
                        onFailure = { err ->
                            _uiState.update { it.copy(isConnecting = false, isConnected = false, statusText = err.message ?: "Connection failed") }
                            showNotice("Could Not Connect", err.message ?: "Make sure the TV is on the same Wi-Fi and awake.", isError = true, actionLabel = "Re-Pair PIN", action = NoticeAction.START_ATV_PAIRING)
                        }
                    )
                }
            }
            TransportType.WIFI_ADB -> {
                if (profile.host.isBlank()) {
                    showNotice("No IP Set", "Enter your Android TV box IP or scan Wi-Fi first.", isError = false, actionLabel = "Devices", action = NoticeAction.OPEN_DEVICES)
                    return
                }
                _uiState.update { it.copy(isConnecting = true, statusText = "Connecting ADB ${profile.host}...") }
                viewModelScope.launch {
                    val res = adbClient.connect(profile.host, profile.adbPort) {
                        _uiState.update { it.copy(statusText = "Accept 'Allow debugging' on your TV!") }
                    }
                    res.fold(
                        onSuccess = { banner ->
                            _uiState.update { it.copy(isConnecting = false, isConnected = true, statusText = "ADB Live • ${profile.name} ($banner)") }
                        },
                        onFailure = { err ->
                            _uiState.update { it.copy(isConnecting = false, isConnected = false, statusText = err.message ?: "ADB failed") }
                            showNotice("ADB Connection Failed", err.message ?: "Check Developer Options and Network Debugging on your TV.", isError = true)
                        }
                    )
                }
            }
            TransportType.BLUETOOTH_HID -> {
                initAndRefreshBluetooth()
                if (profile.btMac.isNotBlank()) {
                    connectBluetoothDevice(profile.btMac)
                } else {
                    showNotice("Choose Paired TV", "Tap Manage Bluetooth to pick your paired TV.", isError = false, actionLabel = "Bluetooth", action = NoticeAction.OPEN_BT_DIALOG)
                }
            }
            TransportType.IR_BLASTER -> {
                _uiState.update {
                    it.copy(
                        isConnected = irController.isAvailable,
                        statusText = buildIdleStatus(profile)
                    )
                }
            }
        }
    }

    fun beginAtvPairing(profile: TvProfile = _uiState.value.activeProfile) {
        if (profile.host.isBlank()) {
            showNotice("Enter TV IP", "Scan your Wi-Fi or type your TV's IP address to start PIN pairing.", isError = false, actionLabel = "Devices", action = NoticeAction.OPEN_DEVICES)
            return
        }
        upsertProfile(profile, makeActive = true)
        _uiState.update { it.copy(pairingBusy = true, statusText = "Requesting pairing PIN on ${profile.host}...") }
        viewModelScope.launch {
            val res = atvClient.beginPairing(profile.host, profile.atvPairingPort)
            res.fold(
                onSuccess = { tvName ->
                    _uiState.update {
                        it.copy(
                            pairingBusy = false,
                            awaitingAtvPin = true,
                            pairingTvName = tvName,
                            statusText = "Enter the 6-character code shown on $tvName"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(pairingBusy = false, awaitingAtvPin = false, statusText = "Pairing failed") }
                    showNotice(
                        "PIN Pairing Failed",
                        err.message ?: "Could not reach port ${profile.atvPairingPort}. Ensure your phone and TV are on the same Wi-Fi.",
                        isError = true
                    )
                }
            )
        }
    }

    fun submitAtvPairingPin(pin: String) {
        _uiState.update { it.copy(pairingBusy = true) }
        viewModelScope.launch {
            val res = atvClient.finishPairing(pin)
            res.fold(
                onSuccess = { fingerprint ->
                    val updated = _uiState.value.activeProfile.copy(
                        atvPaired = true,
                        atvServerCertSha256 = fingerprint,
                        transport = TransportType.ATV_V2
                    )
                    upsertProfile(updated, makeActive = true)
                    _uiState.update { it.copy(pairingBusy = false, awaitingAtvPin = false, statusText = "Paired! Connecting...") }
                    connectActiveProfile()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(pairingBusy = false, awaitingAtvPin = false, statusText = err.message ?: "Wrong PIN") }
                    showNotice("Pairing Failed", err.message ?: "Double-check the 6-character code shown on your TV and retry.", isError = true, actionLabel = "Retry Pair", action = NoticeAction.START_ATV_PAIRING)
                }
            )
        }
    }

    fun cancelAtvPairing() {
        atvClient.cancelPairing()
        _uiState.update { it.copy(awaitingAtvPin = false, pairingBusy = false) }
    }

    fun discoverTvs() {
        if (_uiState.value.isDiscovering) return
        _uiState.update { it.copy(isDiscovering = true, discoveryMessage = "Scanning Wi-Fi for Android TVs & boxes...") }
        viewModelScope.launch {
            val found = discoveryManager.discoverAll()
            _uiState.update {
                it.copy(
                    isDiscovering = false,
                    discoveredTvs = found,
                    discoveryMessage = if (found.isEmpty()) {
                        "No TVs answered on Wi-Fi yet. Ensure TV is awake and on the same network."
                    } else {
                        "Found ${found.size} device(s) — tap one to connect or pair"
                    }
                )
            }
        }
    }

    fun connectDiscoveredTv(tv: DiscoveredTv) {
        val existing = _uiState.value.profiles.firstOrNull { it.host == tv.host && it.transport == tv.type }
        val profile = existing ?: TvProfile(
            name = tv.name,
            host = tv.host,
            transport = tv.type,
            atvRemotePort = if (tv.type == TransportType.ATV_V2) tv.port else 6466,
            adbPort = if (tv.type == TransportType.WIFI_ADB) tv.port else 5555
        )
        upsertProfile(profile, makeActive = true)
        if (tv.type == TransportType.ATV_V2 && !profile.atvPaired) {
            beginAtvPairing(profile)
        } else {
            connectActiveProfile()
        }
    }

    fun initAndRefreshBluetooth() {
        bluetoothController.initialize()
        bluetoothController.refreshStatus()
    }

    fun connectBluetoothDevice(mac: String) {
        val name = btStatus.value.bondedDevices.firstOrNull { it.second == mac }?.first ?: "Bluetooth TV"
        val res = bluetoothController.connectToAddress(mac)
        res.onSuccess {
            val p = _uiState.value.activeProfile.copy(
                transport = TransportType.BLUETOOTH_HID,
                btMac = mac,
                btName = name
            )
            upsertProfile(p, makeActive = true)
        }.onFailure { err ->
            showNotice("Bluetooth Error", err.message ?: "Could not connect to $name", isError = true)
        }
    }

    fun disconnectBluetooth() {
        bluetoothController.disconnect()
    }

    fun testIrCodeSet(codeSetId: String, action: RemoteAction) {
        performButtonHaptic()
        val res = irController.sendAction(action, codeSetId, emptyMap())
        res.fold(
            onSuccess = { msg -> _uiState.update { it.copy(lastActionText = "Test: $msg") } },
            onFailure = { err -> showNotice("IR Test Failed", err.message ?: "No IR emitter available.", isError = true) }
        )
    }

    fun applyIrCodeSet(brandId: String, codeSetId: String) {
        val p = _uiState.value.activeProfile.copy(
            irBrandId = brandId,
            irCodeSetId = codeSetId,
            brandId = brandId,
            transport = TransportType.IR_BLASTER
        )
        upsertProfile(p, makeActive = true)
        val cs = IrBrandDatabase.findCodeSet(codeSetId)
        showNotice("IR Profile Saved", "Saved ${cs?.label ?: codeSetId} to ${p.name}.", isError = false)
    }

    fun saveCustomProntoCode(action: RemoteAction, rawPronto: String): Result<Unit> {
        val parsed = IrEncoders.parseProntoHex(rawPronto)
        return parsed.map {
            val current = _uiState.value.activeProfile
            val updated = current.copy(customProntoCodes = current.customProntoCodes + (action.name to rawPronto.trim()))
            upsertProfile(updated, makeActive = true)
        }
    }

    fun removeCustomProntoCode(action: RemoteAction) {
        val current = _uiState.value.activeProfile
        upsertProfile(current.copy(customProntoCodes = current.customProntoCodes - action.name), makeActive = true)
    }

    // === Action Dispatch ===

    fun press(action: RemoteAction) {
        performButtonHaptic()
        viewModelScope.launch { sendActionOnce(action, showErrors = true) }
    }

    fun startHold(action: RemoteAction) {
        stopHold()
        performButtonHaptic()
        holdJob = viewModelScope.launch {
            sendActionOnce(action, showErrors = true)
            delay(_uiState.value.settings.repeatDelayMs)
            while (isActive) {
                sendActionOnce(action, showErrors = false)
                delay(_uiState.value.settings.repeatPeriodMs)
            }
        }
    }

    fun stopHold() {
        holdJob?.cancel()
        holdJob = null
    }

    private suspend fun sendActionOnce(action: RemoteAction, showErrors: Boolean) {
        val profile = _uiState.value.activeProfile
        val result: Result<String> = when {
            action == RemoteAction.POWER && profile.irPowerFallback && !isTransportReady(profile) && irController.isAvailable ->
                irController.sendAction(action, profile.irCodeSetId, profile.customProntoCodes)
            profile.transport == TransportType.ATV_V2 ->
                atvClient.sendAction(action).map { "${profile.name} • ${action.label}" }
            profile.transport == TransportType.WIFI_ADB ->
                adbClient.sendAction(action).map { "ADB • ${action.label}" }
            profile.transport == TransportType.BLUETOOTH_HID ->
                bluetoothController.sendAction(action).map { "BT • ${action.label}" }
            else ->
                irController.sendAction(action, profile.irCodeSetId, profile.customProntoCodes)
        }

        result.fold(
            onSuccess = { msg -> _uiState.update { it.copy(lastActionText = msg) } },
            onFailure = { err ->
                if (showErrors) {
                    val actionHint = when (profile.transport) {
                        TransportType.ATV_V2 -> NoticeAction.CONNECT_ACTIVE
                        TransportType.WIFI_ADB -> NoticeAction.CONNECT_ACTIVE
                        TransportType.BLUETOOTH_HID -> NoticeAction.OPEN_BT_DIALOG
                        TransportType.IR_BLASTER -> null
                    }
                    showNotice(
                        title = action.label,
                        message = err.message ?: "Command failed",
                        isError = true,
                        actionLabel = if (actionHint != null) "Connect" else null,
                        action = actionHint
                    )
                }
            }
        )
    }

    private fun isTransportReady(profile: TvProfile): Boolean = when (profile.transport) {
        TransportType.ATV_V2 -> atvClient.isConnected
        TransportType.WIFI_ADB -> adbClient.isConnected
        TransportType.BLUETOOTH_HID -> btStatus.value.connectedDeviceName != null
        TransportType.IR_BLASTER -> irController.isAvailable
    }

    // === Pointer, Touchpad, Air Mouse & Shibma UDP Bridge ===

    private fun useBridge(): Boolean {
        val p = _uiState.value.activeProfile
        return p.shibmaBridgeEnabled && p.host.isNotBlank()
    }

    fun onTouchpadSelected() {
        val p = _uiState.value.activeProfile
        if (!useBridge() && p.transport == TransportType.IR_BLASTER) {
            showNotice(
                title = "Touchpad Needs Wi-Fi or BT",
                message = "IR blasters can't move a smooth cursor. Switch to Google/Android TV with Shibma Bridge, Wi-Fi ADB, or Bluetooth.",
                isError = false,
                actionLabel = "Devices",
                action = NoticeAction.OPEN_DEVICES
            )
        }
    }

    fun startAirMouse(): Boolean =
        airMouseController.start { dx, dy, rawDx, rawDy ->
            if (useBridge()) {
                enqueueBridgeDelta(rawDx, rawDy)
            } else {
                sendMouseMove(dx, dy)
            }
        }

    fun stopAirMouse() {
        airMouseController.stop()
    }

    fun toggleAirMousePause() {
        performButtonHaptic()
        airMouseController.togglePaused()
    }

    fun recenterAirMouse() {
        performButtonHaptic()
        airMouseController.recenter()
    }

    fun toggleDragHeld() = setDragHeld(!_uiState.value.isDragHeld)

    fun setDragHeld(held: Boolean) {
        if (_uiState.value.isDragHeld == held) return
        performTouchpadTapHaptic()
        _uiState.update { it.copy(isDragHeld = held) }
        val p = _uiState.value.activeProfile
        viewModelScope.launch {
            when {
                useBridge() -> bridgeUdpClient.sendPacket(p.host, p.shibmaBridgePort, drag = held)
                p.transport == TransportType.WIFI_ADB -> adbClient.sendMouseButtonState(held)
                p.transport == TransportType.BLUETOOTH_HID -> bluetoothController.setMouseLeftButtonHeld(held)
            }
        }
    }

    fun resetMouseQueue() {
        pendingMouseDx.set(0)
        pendingMouseDy.set(0)
        pendingScroll.set(0)
        pendingHorizontalScroll.set(0)
        synchronized(pendingBridgeLock) { pendingBridgeDx = 0f; pendingBridgeDy = 0f }
    }

    private fun enqueueBridgeDelta(dx: Float, dy: Float) {
        synchronized(pendingBridgeLock) {
            pendingBridgeDx += dx
            pendingBridgeDy += dy
        }
        if (bridgeFlushJob?.isActive == true) return
        bridgeFlushJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val (sx, sy) = synchronized(pendingBridgeLock) {
                    val pair = pendingBridgeDx to pendingBridgeDy
                    pendingBridgeDx = 0f
                    pendingBridgeDy = 0f
                    pair
                }
                if (sx == 0f && sy == 0f) break
                val p = _uiState.value.activeProfile
                bridgeUdpClient.sendPacket(p.host, p.shibmaBridgePort, dx = sx, dy = sy)
                delay(16)
            }
        }
    }

    fun sendMouseMove(dx: Int, dy: Int) {
        if (dx == 0 && dy == 0) return
        val p = _uiState.value.activeProfile
        if (useBridge()) {
            enqueueBridgeDelta(dx.toFloat(), dy.toFloat())
            return
        }
        if (p.transport == TransportType.IR_BLASTER || p.transport == TransportType.ATV_V2) return
        pendingMouseDx.addAndGet(dx)
        pendingMouseDy.addAndGet(dy)
        if (mouseFlushJob?.isActive == true) return
        mouseFlushJob = viewModelScope.launch {
            while (isActive) {
                val sx = pendingMouseDx.getAndSet(0)
                val sy = pendingMouseDy.getAndSet(0)
                if (sx == 0 && sy == 0) break
                if (p.transport == TransportType.WIFI_ADB) {
                    adbClient.sendMouseMove(sx.coerceIn(-120, 120), sy.coerceIn(-120, 120))
                } else if (p.transport == TransportType.BLUETOOTH_HID) {
                    bluetoothController.sendMouseReport(
                        buttons = bluetoothController.mouseButtonsMask,
                        dx = sx.coerceIn(-127, 127),
                        dy = sy.coerceIn(-127, 127)
                    )
                }
                delay(16)
            }
        }
    }

    fun sendMouseClick() {
        performTouchpadTapHaptic()
        if (_uiState.value.isDragHeld) {
            setDragHeld(false)
            return
        }
        val p = _uiState.value.activeProfile
        viewModelScope.launch {
            when {
                useBridge() -> bridgeUdpClient.sendPacket(p.host, p.shibmaBridgePort, click = true)
                p.transport == TransportType.WIFI_ADB -> adbClient.sendMouseClick()
                p.transport == TransportType.BLUETOOTH_HID -> {
                    bluetoothController.sendMouseReport(1, 0, 0)
                    delay(24)
                    bluetoothController.sendMouseReport(0, 0, 0)
                }
                else -> sendActionOnce(RemoteAction.OK, showErrors = true)
            }
        }
    }

    fun sendAirMouseClick() {
        airMouseController.stabilizeForClick()
        sendMouseClick()
    }

    fun sendAirMouseBackClick() {
        performTouchpadTapHaptic()
        val p = _uiState.value.activeProfile
        viewModelScope.launch {
            if (useBridge()) bridgeUdpClient.sendPacket(p.host, p.shibmaBridgePort, rightClick = true)
            else sendActionOnce(RemoteAction.BACK, showErrors = true)
        }
    }

    fun sendGestureAction(name: String) {
        performTouchpadTapHaptic()
        val p = _uiState.value.activeProfile
        viewModelScope.launch {
            if (useBridge()) {
                bridgeUdpClient.sendPacket(p.host, p.shibmaBridgePort, gesture = name)
            } else if (name == "home") {
                sendActionOnce(RemoteAction.HOME, showErrors = true)
            } else {
                sendActionOnce(RemoteAction.BACK, showErrors = true)
            }
        }
    }

    fun sendMouseScroll(rawDelta: Int) {
        if (rawDelta == 0) return
        val s = _uiState.value.settings
        val delta = if (s.naturalScrolling) rawDelta else -rawDelta
        pendingScroll.addAndGet(delta)
        if (scrollFlushJob?.isActive == true) return
        scrollFlushJob = viewModelScope.launch {
            while (isActive) {
                val ticks = pendingScroll.getAndSet(0)
                if (ticks == 0) break
                val p = _uiState.value.activeProfile
                val step = ticks.coerceIn(-4, 4)
                when {
                    useBridge() -> bridgeUdpClient.sendPacket(p.host, p.shibmaBridgePort, scrollV = step.toFloat())
                    s.scrollMode == ScrollMode.DPAD_STEP || p.transport == TransportType.ATV_V2 || p.transport == TransportType.IR_BLASTER -> {
                        sendActionOnce(if (step > 0) RemoteAction.UP else RemoteAction.DOWN, showErrors = false)
                    }
                    p.transport == TransportType.WIFI_ADB -> adbClient.sendMouseScroll(step)
                    p.transport == TransportType.BLUETOOTH_HID -> bluetoothController.sendMouseReport(bluetoothController.mouseButtonsMask, 0, 0, wheel = step)
                }
                delay(48)
            }
        }
    }

    fun sendHorizontalScroll(rawDelta: Int) {
        if (rawDelta == 0) return
        val s = _uiState.value.settings
        val delta = if (s.naturalScrolling) rawDelta else -rawDelta
        pendingHorizontalScroll.addAndGet(delta)
        if (horizontalScrollFlushJob?.isActive == true) return
        horizontalScrollFlushJob = viewModelScope.launch {
            while (isActive) {
                val ticks = pendingHorizontalScroll.getAndSet(0)
                if (ticks == 0) break
                val p = _uiState.value.activeProfile
                val step = ticks.coerceIn(-4, 4)
                when {
                    useBridge() -> bridgeUdpClient.sendPacket(p.host, p.shibmaBridgePort, scrollH = step.toFloat())
                    s.scrollMode == ScrollMode.DPAD_STEP || p.transport == TransportType.ATV_V2 || p.transport == TransportType.IR_BLASTER -> {
                        sendActionOnce(if (step > 0) RemoteAction.RIGHT else RemoteAction.LEFT, showErrors = false)
                    }
                    p.transport == TransportType.BLUETOOTH_HID -> bluetoothController.sendMouseReport(bluetoothController.mouseButtonsMask, 0, 0, pan = step)
                    else -> sendActionOnce(if (step > 0) RemoteAction.RIGHT else RemoteAction.LEFT, showErrors = false)
                }
                delay(54)
            }
        }
    }

    fun startScrollHold(direction: Int) {
        stopScrollHold()
        performButtonHaptic()
        scrollHoldJob = viewModelScope.launch {
            sendMouseScroll(direction)
            delay(200)
            while (isActive) {
                sendMouseScroll(direction)
                delay(110)
            }
        }
    }

    fun stopScrollHold() {
        scrollHoldJob?.cancel()
        scrollHoldJob = null
    }

    // === Text & Voice Typing ===

    fun sendText(text: String, pressEnter: Boolean) {
        val p = _uiState.value.activeProfile
        viewModelScope.launch {
            val res = when (p.transport) {
                TransportType.ATV_V2 -> atvClient.sendText(text, pressEnter)
                TransportType.WIFI_ADB -> adbClient.sendText(text, pressEnter)
                TransportType.BLUETOOTH_HID -> bluetoothController.sendText(text, pressEnter)
                TransportType.IR_BLASTER -> {
                    var ok = true
                    for (ch in text) {
                        val action = when (ch) {
                            '0' -> RemoteAction.NUM_0; '1' -> RemoteAction.NUM_1; '2' -> RemoteAction.NUM_2
                            '3' -> RemoteAction.NUM_3; '4' -> RemoteAction.NUM_4; '5' -> RemoteAction.NUM_5
                            '6' -> RemoteAction.NUM_6; '7' -> RemoteAction.NUM_7; '8' -> RemoteAction.NUM_8
                            '9' -> RemoteAction.NUM_9; '.' -> RemoteAction.PERIOD; '@' -> RemoteAction.AT
                            '\t' -> RemoteAction.TAB; else -> null
                        }
                        if (action != null) {
                            if (irController.sendAction(action, p.irCodeSetId, p.customProntoCodes).isFailure) ok = false
                            delay(80)
                        }
                    }
                    if (pressEnter) irController.sendAction(RemoteAction.ENTER, p.irCodeSetId, p.customProntoCodes)
                    if (ok) Result.success(Unit) else Result.failure(IllegalStateException("IR only types digits & basic symbols"))
                }
            }
            res.fold(
                onSuccess = { _uiState.update { it.copy(lastActionText = "Typed: ${text.take(24)}") } },
                onFailure = { err -> showNotice("Text Input", err.message ?: "Could not send text", isError = true) }
            )
        }
    }

    fun sendBackspace() {
        val p = _uiState.value.activeProfile
        viewModelScope.launch {
            when (p.transport) {
                TransportType.ATV_V2 -> atvClient.sendAction(RemoteAction.DEL)
                TransportType.WIFI_ADB -> adbClient.sendBackspace()
                TransportType.BLUETOOTH_HID -> bluetoothController.sendBackspace()
                TransportType.IR_BLASTER -> irController.sendAction(RemoteAction.DEL, p.irCodeSetId, p.customProntoCodes)
            }
        }
    }

    fun startLiveVoiceInput(onFallbackRequired: () -> Unit) {
        val app = getApplication<Application>()
        if (!SpeechRecognizer.isRecognitionAvailable(app)) {
            onFallbackRequired()
            return
        }
        cancelLiveVoiceInput()
        runCatching {
            val sr = SpeechRecognizer.createSpeechRecognizer(app)
            speechRecognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _uiState.update { it.copy(isVoiceListening = true, voicePartialText = "") }
                }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onError(error: Int) {
                    _uiState.update { it.copy(isVoiceListening = false, voicePartialText = "") }
                    if (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                        onFallbackRequired()
                    }
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    _uiState.update { it.copy(isVoiceListening = false, voicePartialText = "") }
                    if (spoken.isNotBlank()) handleRecognizedSpeech(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val part = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    _uiState.update { it.copy(voicePartialText = part) }
                }
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            sr.startListening(intent)
        }.onFailure {
            _uiState.update { it.copy(isVoiceListening = false) }
            onFallbackRequired()
        }
    }

    fun stopLiveVoiceInput() {
        runCatching { speechRecognizer?.stopListening() }
        val partial = _uiState.value.voicePartialText
        _uiState.update { it.copy(isVoiceListening = false, voicePartialText = "") }
        if (partial.isNotBlank()) handleRecognizedSpeech(partial)
    }

    fun cancelLiveVoiceInput() {
        runCatching { speechRecognizer?.cancel(); speechRecognizer?.destroy() }
        speechRecognizer = null
        _uiState.update { it.copy(isVoiceListening = false, voicePartialText = "") }
    }

    fun handleRecognizedSpeech(spoken: String) {
        val s = _uiState.value.settings
        if (s.autoSendVoiceText) {
            sendText(spoken, s.voiceAutoSubmitEnter)
        } else {
            _uiState.update { it.copy(voiceTextDraft = spoken) }
        }
    }

    fun consumeVoiceDraft() {
        _uiState.update { it.copy(voiceTextDraft = "") }
    }

    // === Haptics, Updates & Notices ===

    fun hasHardwareVibrator(): Boolean = hapticManager.hasHardwareVibrator()

    fun testHapticNow() {
        val s = _uiState.value.settings
        hapticManager.performTap(s.hapticStrength, s.usePredefinedLraHaptics)
    }

    fun performButtonHaptic() {
        val s = _uiState.value.settings
        if (s.hapticsEnabled) hapticManager.performTap(s.hapticStrength, s.usePredefinedLraHaptics)
    }

    fun performTouchpadTapHaptic() {
        val s = _uiState.value.settings
        if (s.touchpadHapticsEnabled) hapticManager.performTap(s.hapticStrength, s.usePredefinedLraHaptics)
    }

    fun checkForUpdates() {
        _uiState.update { it.copy(checkingUpdate = true, updateMessage = null) }
        viewModelScope.launch {
            UpdateChecker.checkLatest(BuildConfig.VERSION_NAME).fold(
                onSuccess = { info ->
                    _uiState.update {
                        it.copy(
                            checkingUpdate = false,
                            availableRelease = info,
                            updateMessage = if (info.isNewer) "Update available: ${info.latestTag}"
                            else "You are on the latest version (v${BuildConfig.VERSION_NAME})"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(checkingUpdate = false, updateMessage = err.message ?: "Update check failed") }
                }
            )
        }
    }

    fun showNotice(title: String, message: String, isError: Boolean = true, actionLabel: String? = null, action: NoticeAction? = null) {
        _uiState.update { it.copy(activeNotice = AppNotice(title, message, isError, actionLabel, action)) }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(activeNotice = null) }
    }

    override fun onCleared() {
        stopHold()
        stopScrollHold()
        stopAirMouse()
        cancelLiveVoiceInput()
        atvClient.disconnect()
        bridgeUdpClient.close()
        bluetoothController.release()
        super.onCleared()
    }
}
