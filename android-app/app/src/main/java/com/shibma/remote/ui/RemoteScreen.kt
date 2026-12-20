package com.shibma.remote.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.shibma.remote.core.model.RemoteAction
import com.shibma.remote.core.model.TransportType
import com.shibma.remote.sensor.AirMouseStatus
import com.shibma.remote.ui.components.AirMouseCard
import com.shibma.remote.ui.components.AmbientBackdrop
import com.shibma.remote.ui.components.FullScreenPointerOverlay
import com.shibma.remote.ui.components.KeyboardInputDialog
import com.shibma.remote.ui.components.LocalAmbientBackdropLayer
import com.shibma.remote.ui.components.LocalAmbientRootCoords
import com.shibma.remote.ui.components.LocalPageBackdropLayer
import com.shibma.remote.ui.components.LocalPageRootCoords
import com.shibma.remote.ui.components.SpringHoldButton
import com.shibma.remote.ui.components.ThemedPanel
import com.shibma.remote.ui.components.TouchpadCard
import com.shibma.remote.ui.components.VoiceListeningDialog
import com.shibma.remote.ui.components.captureGlassBackdrop
import com.shibma.remote.ui.components.liveLiquidGlass
import com.shibma.remote.ui.components.progressiveBlurStrip
import com.shibma.remote.ui.pages.AtvPinDialog
import com.shibma.remote.ui.pages.BluetoothDevicesDialog
import com.shibma.remote.ui.pages.DevicesPage
import com.shibma.remote.ui.pages.IrLabPage
import com.shibma.remote.ui.pages.SettingsDetailPage
import com.shibma.remote.ui.pages.SettingsHomeTab
import com.shibma.remote.ui.pages.SettingsSection
import com.shibma.remote.ui.theme.LocalRemoteVisualTokens
import kotlin.math.roundToInt

private enum class AppPage(val isRootTab: Boolean, val dockIndex: Int) {
    REMOTE(true, 0),
    POINTER(true, 1),
    TOOLS(true, 2),
    SETTINGS(true, 3),
    MEDIA(false, -1),
    NUMPAD(false, -1),
    APPS(false, -1),
    DEVICES(false, -1),
    IR_LAB(false, -1),
    SETTINGS_DETAIL(false, -1)
}

private enum class PointerMode {
    TOUCHPAD,
    AIR_MOUSE
}

@Composable
fun RemoteScreen(viewModel: RemoteViewModel) {
    val state by viewModel.uiState.collectAsState()
    val btStatus by viewModel.btStatus.collectAsState()
    val airStatus by viewModel.airMouseStatus.collectAsState()
    val tokens = LocalRemoteVisualTokens.current
    val activeTv = state.activeProfile
    val context = LocalContext.current

    var currentPage by remember { mutableStateOf(AppPage.REMOTE) }
    var parentPage by remember { mutableStateOf(AppPage.REMOTE) }
    var activeSettingsSection by remember { mutableStateOf(SettingsSection.APPEARANCE) }
    var pointerMode by remember { mutableStateOf(PointerMode.TOUCHPAD) }
    var showFullScreenPointer by remember { mutableStateOf(false) }
    var showBluetoothDialog by remember { mutableStateOf(false) }
    var showKeyboardDialog by remember { mutableStateOf(false) }

    fun navigateToSubPage(page: AppPage, from: AppPage = currentPage) {
        viewModel.performButtonHaptic()
        if (from.isRootTab) parentPage = from
        currentPage = page
    }

    fun navigateBack() {
        viewModel.performButtonHaptic()
        currentPage = when {
            currentPage == AppPage.SETTINGS_DETAIL -> AppPage.SETTINGS
            currentPage == AppPage.IR_LAB && parentPage == AppPage.DEVICES -> AppPage.DEVICES
            !currentPage.isRootTab -> parentPage
            else -> AppPage.REMOTE
        }
    }

    BackHandler(enabled = showFullScreenPointer || !currentPage.isRootTab) {
        if (showFullScreenPointer) showFullScreenPointer = false else navigateBack()
    }

    DisposableEffect(currentPage, pointerMode, activeTv.transport, activeTv.shibmaBridgeEnabled, context) {
        val wantAir = currentPage == AppPage.POINTER && pointerMode == PointerMode.AIR_MOUSE
        if (wantAir) {
            if (!viewModel.startAirMouse()) viewModel.stopAirMouse()
        } else {
            viewModel.stopAirMouse()
            if (currentPage != AppPage.POINTER && state.isDragHeld) viewModel.setDragHeld(false)
        }
        val owner = context as? LifecycleOwner
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.stopAirMouse()
                Lifecycle.Event.ON_RESUME -> if (currentPage == AppPage.POINTER && pointerMode == PointerMode.AIR_MOUSE) viewModel.startAirMouse()
                else -> Unit
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            viewModel.stopAirMouse()
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.initAndRefreshBluetooth()
        showBluetoothDialog = true
    }

    val fallbackSpeechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) viewModel.handleRecognizedSpeech(spoken)
        }
    }

    fun launchSystemSpeechPrompt() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to type on TV")
        }
        runCatching { fallbackSpeechLauncher.launch(intent) }.onFailure {
            viewModel.showNotice("Voice Unavailable", "No speech service found on this phone. Use Keyboard instead.", isError = false)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.startLiveVoiceInput { launchSystemSpeechPrompt() } else launchSystemSpeechPrompt()
    }

    fun triggerVoiceTyping() {
        viewModel.performButtonHaptic()
        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (ok) viewModel.startLiveVoiceInput { launchSystemSpeechPrompt() }
        else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun requestBtDialog() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !btStatus.hasPermission) {
            btPermissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE))
        } else {
            viewModel.initAndRefreshBluetooth()
            showBluetoothDialog = true
        }
    }

    val ambientLayer = rememberGraphicsLayer()
    val pageLayer = rememberGraphicsLayer()
    var ambientCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var pageCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val captureGlass = tokens.isGlass && !tokens.reduceDynamicBlur

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockBottomPadding = if (navBarBottom > 0.dp) navBarBottom + 4.dp else 12.dp
    val showDock = currentPage.isRootTab
    val contentPadding = PaddingValues(
        start = 14.dp,
        end = 14.dp,
        top = statusTop + 74.dp,
        bottom = if (showDock) dockBottomPadding + 80.dp else navBarBottom + 24.dp
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = if (captureGlass) Modifier.fillMaxSize().captureGlassBackdrop(ambientLayer) { ambientCoords = it } else Modifier.fillMaxSize()) {
            AmbientBackdrop()
        }

        CompositionLocalProvider(
            LocalAmbientBackdropLayer provides if (captureGlass) ambientLayer else null,
            LocalAmbientRootCoords provides if (captureGlass) ambientCoords else null
        ) {
            Box(modifier = if (captureGlass) Modifier.fillMaxSize().captureGlassBackdrop(pageLayer) { pageCoords = it } else Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = Pair(currentPage, activeSettingsSection),
                    transitionSpec = { fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith fadeOut(spring(stiffness = Spring.StiffnessMedium)) },
                    label = "page_switch",
                    modifier = Modifier.fillMaxSize()
                ) { (page, section) ->
                    when (page) {
                        AppPage.REMOTE -> MainRemoteTab(
                            state = state,
                            viewModel = viewModel,
                            contentPadding = contentPadding,
                            onOpenMedia = { navigateToSubPage(AppPage.MEDIA, AppPage.REMOTE) },
                            onOpenNumpad = { navigateToSubPage(AppPage.NUMPAD, AppPage.REMOTE) }
                        )
                        AppPage.POINTER -> PointerTab(
                            state = state,
                            viewModel = viewModel,
                            pointerMode = pointerMode,
                            airStatus = airStatus,
                            contentPadding = contentPadding,
                            onPointerModeChange = { next ->
                                viewModel.performButtonHaptic()
                                pointerMode = next
                                if (next == PointerMode.TOUCHPAD) viewModel.onTouchpadSelected()
                            },
                            onExpandFullScreen = {
                                viewModel.performButtonHaptic()
                                showFullScreenPointer = true
                            },
                            onVoiceType = { triggerVoiceTyping() },
                            onOpenKeyboard = { showKeyboardDialog = true }
                        )
                        AppPage.TOOLS -> ToolsHomeTab(
                            state = state,
                            contentPadding = contentPadding,
                            onOpenMedia = { navigateToSubPage(AppPage.MEDIA, AppPage.TOOLS) },
                            onOpenNumpad = { navigateToSubPage(AppPage.NUMPAD, AppPage.TOOLS) },
                            onOpenApps = { navigateToSubPage(AppPage.APPS, AppPage.TOOLS) },
                            onOpenIrLab = { navigateToSubPage(AppPage.IR_LAB, AppPage.TOOLS) },
                            onOpenDevices = { navigateToSubPage(AppPage.DEVICES, AppPage.TOOLS) }
                        )
                        AppPage.SETTINGS -> SettingsHomeTab(
                            state = state,
                            contentPadding = contentPadding,
                            onOpenSection = { sec ->
                                activeSettingsSection = sec
                                navigateToSubPage(AppPage.SETTINGS_DETAIL, AppPage.SETTINGS)
                            },
                            onOpenDevices = { navigateToSubPage(AppPage.DEVICES, AppPage.SETTINGS) }
                        )
                        AppPage.MEDIA -> MediaPage(state, viewModel, contentPadding)
                        AppPage.NUMPAD -> NumpadPage(state, viewModel, contentPadding)
                        AppPage.APPS -> AppsPage(state, viewModel, contentPadding)
                        AppPage.DEVICES -> DevicesPage(
                            state = state,
                            viewModel = viewModel,
                            contentPadding = contentPadding,
                            onOpenBluetoothDialog = { requestBtDialog() },
                            onOpenIrLab = { navigateToSubPage(AppPage.IR_LAB, AppPage.TOOLS) }
                        )
                        AppPage.IR_LAB -> IrLabPage(state, viewModel, contentPadding)
                        AppPage.SETTINGS_DETAIL -> SettingsDetailPage(section, state, viewModel, contentPadding)
                    }
                }
            }
        }

        CompositionLocalProvider(
            LocalAmbientBackdropLayer provides if (captureGlass) ambientLayer else null,
            LocalAmbientRootCoords provides if (captureGlass) ambientCoords else null,
            LocalPageBackdropLayer provides if (captureGlass) pageLayer else null,
            LocalPageRootCoords provides if (captureGlass) pageCoords else null
        ) {
            if (captureGlass && tokens.progressiveBlur) {
                Box(modifier = Modifier.fillMaxWidth().height(statusTop + 82.dp).align(Alignment.TopCenter).progressiveBlurStrip(true, (tokens.glassBlurRadiusDp * 1.4f + 4f).dp, true))
                if (showDock) {
                    Box(modifier = Modifier.fillMaxWidth().height(dockBottomPadding + 78.dp).align(Alignment.BottomCenter).progressiveBlurStrip(false, (tokens.glassBlurRadiusDp * 1.4f + 4f).dp, true))
                }
            }

            ThemedPanel(
                shape = RoundedCornerShape(24.dp),
                elevated = true,
                usePageBackdrop = true,
                cornerRadiusHint = 24.dp,
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                if (currentPage.isRootTab) {
                    RootTopBar(
                        state = state,
                        onOpenDevices = { navigateToSubPage(AppPage.DEVICES, currentPage) },
                        onVoiceType = { triggerVoiceTyping() },
                        onOpenKeyboard = { showKeyboardDialog = true }
                    )
                } else {
                    val title = when (currentPage) {
                        AppPage.MEDIA -> "Media & Colors"
                        AppPage.NUMPAD -> "Number Pad"
                        AppPage.APPS -> "Apps & Inputs"
                        AppPage.DEVICES -> "Saved TVs"
                        AppPage.IR_LAB -> "IR Brand Setup"
                        AppPage.SETTINGS_DETAIL -> activeSettingsSection.title
                        else -> "Shibma Remote"
                    }
                    SubPageTopBar(
                        title = title,
                        showInputActions = currentPage != AppPage.SETTINGS_DETAIL && currentPage != AppPage.DEVICES && currentPage != AppPage.IR_LAB,
                        onBack = { navigateBack() },
                        onVoiceType = { triggerVoiceTyping() },
                        onOpenKeyboard = { showKeyboardDialog = true }
                    )
                }
            }

            if (showDock) {
                FloatingBottomDock(
                    selectedTab = currentPage.dockIndex,
                    onSelectTab = { idx ->
                        val next = when (idx) {
                            0 -> AppPage.REMOTE
                            1 -> AppPage.POINTER
                            2 -> AppPage.TOOLS
                            else -> AppPage.SETTINGS
                        }
                        viewModel.performButtonHaptic()
                        currentPage = next
                    },
                    onTickHaptic = { viewModel.performButtonHaptic() },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = dockBottomPadding)
                )
            }
        }
    }

    if (showFullScreenPointer && currentPage == AppPage.POINTER) {
        FullScreenPointerOverlay(
            isAirMouse = pointerMode == PointerMode.AIR_MOUSE,
            mode = activeTv.transport,
            bridgeEnabled = activeTv.shibmaBridgeEnabled,
            bridgePort = activeTv.shibmaBridgePort,
            airStatus = airStatus,
            touchpadSensitivity = state.settings.touchpadSensitivity,
            airSensitivity = state.settings.airMouseSensitivity,
            scrollSpeed = state.settings.scrollSpeed,
            hapticsEnabled = state.settings.touchpadHapticsEnabled,
            isDragHeld = state.isDragHeld,
            onSwitchPointerMode = { toAir ->
                viewModel.performButtonHaptic()
                pointerMode = if (toAir) PointerMode.AIR_MOUSE else PointerMode.TOUCHPAD
                if (!toAir) viewModel.onTouchpadSelected()
            },
            onExitFullScreen = { showFullScreenPointer = false },
            onTogglePause = { viewModel.toggleAirMousePause() },
            onRecenter = { viewModel.recenterAirMouse() },
            onToggleDragHeld = { viewModel.toggleDragHeld() },
            onDoubleTapDragChange = { viewModel.setDragHeld(it) },
            onMove = { dx, dy -> viewModel.sendMouseMove(dx, dy) },
            onDragEnd = { viewModel.resetMouseQueue() },
            onClick = { if (pointerMode == PointerMode.AIR_MOUSE) viewModel.sendAirMouseClick() else viewModel.sendMouseClick() },
            onRightClick = { viewModel.sendAirMouseBackClick() },
            onHomeGesture = { viewModel.sendGestureAction("home") },
            onScroll = { viewModel.sendMouseScroll(it) },
            onHorizontalScroll = { viewModel.sendHorizontalScroll(it) },
            onScrollHoldStart = { viewModel.startScrollHold(it) },
            onScrollHoldEnd = { viewModel.stopScrollHold() },
            onVoiceType = { triggerVoiceTyping() },
            onOpenKeyboard = { showKeyboardDialog = true }
        )
    }

    if (state.awaitingAtvPin) {
        AtvPinDialog(
            tvName = state.pairingTvName.ifBlank { activeTv.name },
            busy = state.pairingBusy,
            onSubmit = { viewModel.submitAtvPairingPin(it) },
            onCancel = { viewModel.cancelAtvPairing() }
        )
    }

    if (showKeyboardDialog) {
        KeyboardInputDialog(
            mode = activeTv.transport,
            voiceTextDraft = state.voiceTextDraft,
            onVoiceDraftConsumed = { viewModel.consumeVoiceDraft() },
            onOpenVoiceTyping = { triggerVoiceTyping() },
            onDismiss = { showKeyboardDialog = false },
            onSendText = { txt, enter -> viewModel.sendText(txt, enter) },
            onBackspace = { viewModel.sendBackspace() }
        )
    }

    if (state.isVoiceListening) {
        VoiceListeningDialog(
            partialText = state.voicePartialText,
            mode = activeTv.transport,
            onStop = { viewModel.stopLiveVoiceInput() },
            onCancel = { viewModel.cancelLiveVoiceInput() }
        )
    }

    if (showBluetoothDialog) {
        BluetoothDevicesDialog(
            btStatus = btStatus,
            onDismiss = { showBluetoothDialog = false },
            onRefresh = { viewModel.initAndRefreshBluetooth() },
            onDisconnect = { viewModel.disconnectBluetooth() },
            onConnectDevice = { mac ->
                viewModel.connectBluetoothDevice(mac)
                showBluetoothDialog = false
            }
        )
    }

    state.activeNotice?.let { notice ->
        AppNoticeDialog(
            notice = notice,
            onDismiss = { viewModel.dismissNotice() },
            onPrimaryAction = { act ->
                viewModel.dismissNotice()
                when (act) {
                    NoticeAction.OPEN_DEVICES -> navigateToSubPage(AppPage.DEVICES, currentPage)
                    NoticeAction.START_ATV_PAIRING -> viewModel.beginAtvPairing()
                    NoticeAction.OPEN_BT_DIALOG -> requestBtDialog()
                    NoticeAction.CONNECT_ACTIVE -> viewModel.connectActiveProfile()
                }
            }
        )
    }
}

@Composable
private fun RootTopBar(
    state: RemoteUiState,
    onOpenDevices: () -> Unit,
    onVoiceType: () -> Unit,
    onOpenKeyboard: () -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    val tv = state.activeProfile
    val dot = when {
        state.isConnected -> Color(0xFF4ADE80)
        tv.transport == TransportType.IR_BLASTER && state.irAvailable -> tokens.accent
        else -> Color(0xFFF59E0B)
    }
    val modeIcon = when (tv.transport) {
        TransportType.ATV_V2 -> Icons.Default.Tv
        TransportType.WIFI_ADB -> Icons.Default.Wifi
        TransportType.BLUETOOTH_HID -> Icons.Default.Bluetooth
        TransportType.IR_BLASTER -> Icons.Default.SettingsInputAntenna
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenDevices)) {
            Text(tv.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = tokens.fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                state.lastActionText.ifBlank { state.statusText },
                fontSize = 10.5.sp,
                color = if (state.lastActionText.isNotBlank()) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(6.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(dot.copy(alpha = 0.16f))
                .border(0.8.dp, dot.copy(alpha = 0.45f), RoundedCornerShape(50))
                .clickable(onClick = onOpenDevices)
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(modeIcon, contentDescription = null, tint = dot, modifier = Modifier.size(13.dp))
            Text(tv.transport.shortLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = dot, maxLines = 1)
        }
        IconButton(onClick = onVoiceType, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Mic, contentDescription = "Voice Type", tint = tokens.accent, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onOpenKeyboard, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Keyboard, contentDescription = "Keyboard", modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SubPageTopBar(
    title: String,
    showInputActions: Boolean,
    onBack: () -> Unit,
    onVoiceType: () -> Unit,
    onOpenKeyboard: () -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Spacer(Modifier.width(4.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = tokens.fontFamily, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (showInputActions) {
            IconButton(onClick = onVoiceType, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Mic, contentDescription = "Voice Type", tint = tokens.accent, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onOpenKeyboard, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Keyboard, contentDescription = "Keyboard", modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun MainRemoteTab(
    state: RemoteUiState,
    viewModel: RemoteViewModel,
    contentPadding: PaddingValues,
    onOpenMedia: () -> Unit,
    onOpenNumpad: () -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    val haptics = state.settings.hapticsEnabled
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (tokens.isCompact) 12.dp else 16.dp)
    ) {
        Spacer(Modifier.height(2.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            RemoteIconButton(RemoteAction.POWER, Icons.Default.PowerSettingsNew, Color(0x88EF4444), haptics, viewModel)
            RemoteIconButton(RemoteAction.TV_INPUT, Icons.Default.Tv, null, haptics, viewModel)
            RemoteIconButton(RemoteAction.MUTE, Icons.AutoMirrored.Filled.VolumeOff, null, haptics, viewModel)
            RemoteIconButton(RemoteAction.SETTINGS, Icons.Default.Settings, null, haptics, viewModel)
        }
        ThemedPanel(shape = tokens.dpadShape, elevated = true, modifier = Modifier.size(if (tokens.isCompact) 216.dp else 242.dp)) {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                DPadButton(RemoteAction.UP, Icons.Default.KeyboardArrowUp, haptics, viewModel, Modifier.align(Alignment.TopCenter))
                DPadButton(RemoteAction.DOWN, Icons.Default.KeyboardArrowDown, haptics, viewModel, Modifier.align(Alignment.BottomCenter))
                DPadButton(RemoteAction.LEFT, Icons.AutoMirrored.Filled.KeyboardArrowLeft, haptics, viewModel, Modifier.align(Alignment.CenterStart))
                DPadButton(RemoteAction.RIGHT, Icons.AutoMirrored.Filled.KeyboardArrowRight, haptics, viewModel, Modifier.align(Alignment.CenterEnd))
                SpringHoldButton(
                    shape = tokens.buttonShape,
                    containerColor = tokens.accent,
                    hapticsEnabled = haptics,
                    onPressStart = { viewModel.startHold(RemoteAction.OK) },
                    onPressEnd = { viewModel.stopHold() },
                    modifier = Modifier.size(if (tokens.isCompact) 62.dp else 76.dp).align(Alignment.Center)
                ) {
                    Text("OK", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = tokens.onAccent)
                }
            }
        }
        ThemedPanel(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                RemoteIconButton(RemoteAction.BACK, Icons.AutoMirrored.Filled.ArrowBack, null, haptics, viewModel)
                RemoteIconButton(RemoteAction.HOME, Icons.Default.Home, tokens.accent.copy(alpha = 0.28f), haptics, viewModel)
                RemoteIconButton(RemoteAction.MENU, Icons.Default.Menu, null, haptics, viewModel)
                RemoteIconButton(RemoteAction.ALL_APPS, Icons.Default.Apps, null, haptics, viewModel)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RockerCard("VOL", RemoteAction.VOL_UP, RemoteAction.VOL_DOWN, haptics, viewModel, Modifier.weight(1f))
            RockerCard("CH", RemoteAction.CH_UP, RemoteAction.CH_DOWN, haptics, viewModel, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile(Icons.Default.PlayArrow, "Media", "Playback & Colors", onOpenMedia, Modifier.weight(1f))
            QuickTile(Icons.Default.Dialpad, "Numpad", "0–9 & Channels", onOpenNumpad, Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickTile(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalRemoteVisualTokens.current
    ThemedPanel(modifier = modifier.clickable(onClick = onClick)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(tokens.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1)
                Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun PointerTab(
    state: RemoteUiState,
    viewModel: RemoteViewModel,
    pointerMode: PointerMode,
    airStatus: AirMouseStatus,
    contentPadding: PaddingValues,
    onPointerModeChange: (PointerMode) -> Unit,
    onExpandFullScreen: () -> Unit,
    onVoiceType: () -> Unit,
    onOpenKeyboard: () -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    val tv = state.activeProfile
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ThemedPanel(shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().widthIn(max = 280.dp)) {
            val idx = if (pointerMode == PointerMode.TOUCHPAD) 0 else 1
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                val seg = maxWidth / 2f
                val off by animateDpAsState(seg * idx, spring(dampingRatio = 0.80f, stiffness = 420f), label = "ptr_seg")
                Box(modifier = Modifier.offset(x = off).width(seg).height(32.dp).clip(RoundedCornerShape(50)).background(tokens.accent))
                Row(modifier = Modifier.fillMaxWidth().height(32.dp)) {
                    SegmentItem("Touchpad", idx == 0, { onPointerModeChange(PointerMode.TOUCHPAD) }, Modifier.weight(1f))
                    SegmentItem("Air Mouse", idx == 1, { onPointerModeChange(PointerMode.AIR_MOUSE) }, Modifier.weight(1f))
                }
            }
        }
        val padSize = if (tokens.isCompact) 280.dp else 330.dp
        AnimatedContent(targetState = pointerMode, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "ptr_card") { active ->
            when (active) {
                PointerMode.AIR_MOUSE -> AirMouseCard(
                    mode = tv.transport,
                    bridgeEnabled = tv.shibmaBridgeEnabled,
                    bridgePort = tv.shibmaBridgePort,
                    airStatus = airStatus,
                    size = padSize,
                    sensitivity = state.settings.airMouseSensitivity,
                    scrollSpeed = state.settings.scrollSpeed,
                    hapticsEnabled = state.settings.touchpadHapticsEnabled,
                    isDragHeld = state.isDragHeld,
                    onTogglePause = { viewModel.toggleAirMousePause() },
                    onRecenter = { viewModel.recenterAirMouse() },
                    onToggleDragHeld = { viewModel.toggleDragHeld() },
                    onDoubleTapDragChange = { viewModel.setDragHeld(it) },
                    onExpandFullScreen = onExpandFullScreen,
                    onFineMove = { dx, dy -> viewModel.sendMouseMove(dx, dy) },
                    onDragEnd = { viewModel.resetMouseQueue() },
                    onClick = { viewModel.sendAirMouseClick() },
                    onRightClick = { viewModel.sendAirMouseBackClick() },
                    onHomeGesture = { viewModel.sendGestureAction("home") },
                    onScroll = { viewModel.sendMouseScroll(it) },
                    onHorizontalScroll = { viewModel.sendHorizontalScroll(it) },
                    onScrollHoldStart = { viewModel.startScrollHold(it) },
                    onScrollHoldEnd = { viewModel.stopScrollHold() },
                    onIrMouseToggle = { viewModel.press(RemoteAction.MOUSE_TOGGLE) }
                )
                PointerMode.TOUCHPAD -> TouchpadCard(
                    mode = tv.transport,
                    size = padSize,
                    sensitivity = state.settings.touchpadSensitivity,
                    scrollSpeed = state.settings.scrollSpeed,
                    hapticsEnabled = state.settings.touchpadHapticsEnabled,
                    isDragHeld = state.isDragHeld,
                    onToggleDragHeld = { viewModel.toggleDragHeld() },
                    onDoubleTapDragChange = { viewModel.setDragHeld(it) },
                    onExpandFullScreen = onExpandFullScreen,
                    onMove = { dx, dy -> viewModel.sendMouseMove(dx, dy) },
                    onDragEnd = { viewModel.resetMouseQueue() },
                    onClick = { viewModel.sendMouseClick() },
                    onRightClick = { viewModel.sendAirMouseBackClick() },
                    onHomeGesture = { viewModel.sendGestureAction("home") },
                    onScroll = { viewModel.sendMouseScroll(it) },
                    onHorizontalScroll = { viewModel.sendHorizontalScroll(it) },
                    onScrollHoldStart = { viewModel.startScrollHold(it) },
                    onScrollHoldEnd = { viewModel.stopScrollHold() },
                    onIrMouseToggle = { viewModel.press(RemoteAction.MOUSE_TOGGLE) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onExpandFullScreen, shape = tokens.buttonShape, modifier = Modifier.weight(1.3f).height(44.dp)) {
                Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Full Screen", fontSize = 12.5.sp)
            }
            OutlinedButton(onClick = onVoiceType, shape = tokens.buttonShape, modifier = Modifier.weight(0.9f).height(44.dp)) {
                Icon(Icons.Default.Mic, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Voice", fontSize = 12.sp)
            }
            OutlinedButton(onClick = onOpenKeyboard, shape = tokens.buttonShape, modifier = Modifier.weight(0.9f).height(44.dp)) {
                Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Type", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ToolsHomeTab(
    state: RemoteUiState,
    contentPadding: PaddingValues,
    onOpenMedia: () -> Unit,
    onOpenNumpad: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenIrLab: () -> Unit,
    onOpenDevices: () -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Tools & Sections", fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = tokens.fontFamily, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
        ToolCard(Icons.Default.Tv, "Saved TVs & Add TV", "${state.profiles.size} saved • Auto-scan Wi-Fi & 6-digit PIN pairing", onOpenDevices)
        ToolCard(Icons.Default.PlayArrow, "Media & Color Keys", "Play, pause, seek, info, search & color keys", onOpenMedia)
        ToolCard(Icons.Default.Dialpad, "Number Pad", "0–9 channel keypad, period, delete & Enter", onOpenNumpad)
        ToolCard(Icons.Default.Apps, "Streaming Apps & Inputs", "YouTube, Netflix, Prime, Disney+, HDMI 1–3 & Live TV", onOpenApps)
        ToolCard(Icons.Default.SettingsInputAntenna, "IR Brand Setup & Custom Codes", "Samsung, LG, Sony, TCL, Hisense, Xiaomi, CARO & Pronto hex", onOpenIrLab)
    }
}

@Composable
private fun ToolCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val tokens = LocalRemoteVisualTokens.current
    ThemedPanel(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(tokens.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MediaPage(state: RemoteUiState, viewModel: RemoteViewModel, contentPadding: PaddingValues) {
    val tokens = LocalRemoteVisualTokens.current
    val haptics = state.settings.hapticsEnabled
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ThemedPanel(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Playback", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    RemoteIconButton(RemoteAction.PREVIOUS, Icons.Default.SkipPrevious, null, haptics, viewModel)
                    RemoteIconButton(RemoteAction.REWIND, Icons.Default.FastRewind, null, haptics, viewModel)
                    SpringHoldButton(shape = CircleShape, containerColor = tokens.accent, hapticsEnabled = haptics, onPressStart = { viewModel.press(RemoteAction.PLAY_PAUSE) }, onPressEnd = {}, modifier = Modifier.size(66.dp)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = tokens.onAccent, modifier = Modifier.size(32.dp))
                    }
                    RemoteIconButton(RemoteAction.FAST_FORWARD, Icons.Default.FastForward, null, haptics, viewModel)
                    RemoteIconButton(RemoteAction.NEXT, Icons.Default.SkipNext, null, haptics, viewModel)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { viewModel.press(RemoteAction.PAUSE) }, shape = tokens.buttonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                        Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Pause")
                    }
                    OutlinedButton(onClick = { viewModel.press(RemoteAction.STOP) }, shape = tokens.buttonShape, modifier = Modifier.weight(1f).height(46.dp)) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Stop")
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RockerCard("VOL", RemoteAction.VOL_UP, RemoteAction.VOL_DOWN, haptics, viewModel, Modifier.weight(1f))
            SpringHoldButton(shape = tokens.buttonShape, hapticsEnabled = haptics, onPressStart = { viewModel.press(RemoteAction.MUTE) }, onPressEnd = {}, modifier = Modifier.size(56.dp)) {
                Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Mute")
            }
        }
        ThemedPanel(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                RemoteIconButton(RemoteAction.INFO, Icons.Default.Info, null, haptics, viewModel)
                RemoteIconButton(RemoteAction.SEARCH, Icons.Default.Search, null, haptics, viewModel)
                RemoteIconButton(RemoteAction.RECORD, Icons.Default.Tv, null, haptics, viewModel)
            }
        }
        ThemedPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Color Keys", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorKeyBtn(RemoteAction.COLOR_RED, "Red", Color(0xFFDC2626), viewModel, Modifier.weight(1f))
                    ColorKeyBtn(RemoteAction.COLOR_GREEN, "Green", Color(0xFF16A34A), viewModel, Modifier.weight(1f))
                    ColorKeyBtn(RemoteAction.COLOR_YELLOW, "Yellow", Color(0xFFCA8A04), viewModel, Modifier.weight(1f))
                    ColorKeyBtn(RemoteAction.COLOR_BLUE, "Blue", Color(0xFF2563EB), viewModel, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun NumpadPage(state: RemoteUiState, viewModel: RemoteViewModel, contentPadding: PaddingValues) {
    val tokens = LocalRemoteVisualTokens.current
    val haptics = state.settings.hapticsEnabled
    val rows = listOf(
        listOf(RemoteAction.NUM_1, RemoteAction.NUM_2, RemoteAction.NUM_3),
        listOf(RemoteAction.NUM_4, RemoteAction.NUM_5, RemoteAction.NUM_6),
        listOf(RemoteAction.NUM_7, RemoteAction.NUM_8, RemoteAction.NUM_9),
        listOf(RemoteAction.PERIOD, RemoteAction.NUM_0, RemoteAction.DEL)
    )
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { act ->
                    SpringHoldButton(hapticsEnabled = haptics, onPressStart = { viewModel.press(act) }, onPressEnd = {}, modifier = Modifier.weight(1f).height(64.dp)) {
                        if (act == RemoteAction.DEL) Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete")
                        else Text(act.label, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        SpringHoldButton(containerColor = tokens.accent, hapticsEnabled = haptics, onPressStart = { viewModel.press(RemoteAction.ENTER) }, onPressEnd = {}, modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Text("Enter / OK", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = tokens.onAccent)
        }
        RockerCard("CHANNEL", RemoteAction.CH_UP, RemoteAction.CH_DOWN, haptics, viewModel, Modifier.fillMaxWidth())
    }
}

@Composable
private fun AppsPage(state: RemoteUiState, viewModel: RemoteViewModel, contentPadding: PaddingValues) {
    val haptics = state.settings.hapticsEnabled
    val items = listOf(
        RemoteAction.YOUTUBE, RemoteAction.NETFLIX,
        RemoteAction.PRIME_VIDEO, RemoteAction.DISNEY_PLUS,
        RemoteAction.SPOTIFY, RemoteAction.PLAY_STORE,
        RemoteAction.KODI, RemoteAction.LIVE_TV,
        RemoteAction.HDMI_1, RemoteAction.HDMI_2,
        RemoteAction.HDMI_3, RemoteAction.SETTINGS
    )
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Tap to launch apps or switch TV inputs (app links require Google/Android TV PIN or Wi-Fi ADB).", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
        items.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { act ->
                    SpringHoldButton(hapticsEnabled = haptics, onPressStart = { viewModel.press(act) }, onPressEnd = {}, modifier = Modifier.weight(1f).height(58.dp)) {
                        Text(act.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RemoteIconButton(action: RemoteAction, icon: ImageVector, containerColor: Color?, hapticsEnabled: Boolean, viewModel: RemoteViewModel) {
    val tokens = LocalRemoteVisualTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        SpringHoldButton(shape = tokens.buttonShape, containerColor = containerColor, hapticsEnabled = hapticsEnabled, onPressStart = { viewModel.startHold(action) }, onPressEnd = { viewModel.stopHold() }, modifier = Modifier.size(if (tokens.isCompact) 48.dp else 54.dp)) {
            Icon(icon, contentDescription = action.label)
        }
        if (!tokens.isCompact) {
            Spacer(Modifier.height(3.dp))
            Text(action.label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DPadButton(action: RemoteAction, icon: ImageVector, hapticsEnabled: Boolean, viewModel: RemoteViewModel, modifier: Modifier = Modifier) {
    val tokens = LocalRemoteVisualTokens.current
    SpringHoldButton(shape = tokens.buttonShape, containerColor = Color.Transparent, hapticsEnabled = hapticsEnabled, onPressStart = { viewModel.startHold(action) }, onPressEnd = { viewModel.stopHold() }, modifier = modifier.size(if (tokens.isCompact) 50.dp else 62.dp)) {
        Icon(icon, contentDescription = action.label, modifier = Modifier.size(if (tokens.isCompact) 28.dp else 36.dp))
    }
}

@Composable
private fun RockerCard(title: String, up: RemoteAction, down: RemoteAction, hapticsEnabled: Boolean, viewModel: RemoteViewModel, modifier: Modifier = Modifier) {
    val tokens = LocalRemoteVisualTokens.current
    ThemedPanel(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SpringHoldButton(shape = tokens.buttonShape, hapticsEnabled = hapticsEnabled, onPressStart = { viewModel.startHold(down) }, onPressEnd = { viewModel.stopHold() }, modifier = Modifier.size(if (tokens.isCompact) 40.dp else 44.dp)) { Text("-", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            SpringHoldButton(shape = tokens.buttonShape, hapticsEnabled = hapticsEnabled, onPressStart = { viewModel.startHold(up) }, onPressEnd = { viewModel.stopHold() }, modifier = Modifier.size(if (tokens.isCompact) 40.dp else 44.dp)) { Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun ColorKeyBtn(action: RemoteAction, label: String, color: Color, viewModel: RemoteViewModel, modifier: Modifier = Modifier) {
    val tokens = LocalRemoteVisualTokens.current
    Button(onClick = { viewModel.press(action) }, colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White), shape = tokens.buttonShape, modifier = modifier.height(44.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SegmentItem(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalRemoteVisualTokens.current
    Box(modifier = modifier.fillMaxHeight().clip(RoundedCornerShape(50)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) tokens.onAccent else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun AppNoticeDialog(notice: AppNotice, onDismiss: () -> Unit, onPrimaryAction: (NoticeAction) -> Unit) {
    val tokens = LocalRemoteVisualTokens.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, if (notice.isError) Color(0x88EF4444) else tokens.accent.copy(alpha = 0.7f)), modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (notice.isError) Icons.Default.ErrorOutline else Icons.Default.Info, contentDescription = null, tint = if (notice.isError) Color(0xFFEF4444) else tokens.accent, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(notice.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Text(notice.message, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("OK") }
                    if (notice.actionLabel != null && notice.action != null) {
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { onPrimaryAction(notice.action) }, shape = RoundedCornerShape(14.dp)) { Text(notice.actionLabel, fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomDock(selectedTab: Int, onSelectTab: (Int) -> Unit, onTickHaptic: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalRemoteVisualTokens.current
    val items = listOf(
        Triple(0, "Remote", Icons.Default.SettingsRemote),
        Triple(1, "Pointer", Icons.Default.TouchApp),
        Triple(2, "Tools", Icons.Default.GridView),
        Triple(3, "Settings", Icons.Default.Tune)
    )
    val useOpticalDroplet = tokens.isGlass && !tokens.reduceDynamicBlur && tokens.realTimeLiquidGlass && !tokens.glassBetterPerformance && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val dockUnderlayLayer = rememberGraphicsLayer()
    var dockRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var isInteracting by remember { mutableStateOf(false) }
    var dragFloatIndex by remember { mutableFloatStateOf(selectedTab.toFloat()) }

    val animatedProgress by animateFloatAsState(
        targetValue = if (isInteracting) dragFloatIndex else selectedTab.toFloat(),
        animationSpec = spring(dampingRatio = if (isInteracting) 0.86f else 0.78f, stiffness = if (isInteracting) 950f else 380f),
        label = "dock_progress"
    )
    val lensExpand by animateFloatAsState(
        targetValue = if (isInteracting) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 440f),
        label = "dock_lens"
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        val slotWidth = (maxWidth - 12.dp).coerceAtLeast(1.dp) / items.size
        val captureMod = if (useOpticalDroplet) Modifier.captureGlassBackdrop(dockUnderlayLayer) { dockRootCoords = it } else Modifier

        ThemedPanel(
            shape = RoundedCornerShape(50),
            elevated = true,
            usePageBackdrop = true,
            cornerRadiusHint = 30.dp,
            modifier = captureMod.fillMaxWidth().pointerInput(items.size) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val slotPx = size.width.toFloat().coerceAtLeast(1f) / items.size
                    fun xToIdx(x: Float) = ((x - slotPx * 0.5f) / slotPx).coerceIn(0f, (items.size - 1).toFloat())
                    var cur = (down.position.x / slotPx).toInt().coerceIn(0, items.size - 1)
                    var lastTick = cur
                    isInteracting = true
                    dragFloatIndex = cur.toFloat()
                    var pid = down.id
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == pid } ?: ev.changes.firstOrNull()
                        if (ch == null || !ch.pressed) {
                            if (ch != null) cur = xToIdx(ch.position.x).roundToInt().coerceIn(0, items.size - 1)
                            break
                        }
                        pid = ch.id
                        if (ch.positionChange() != Offset.Zero) {
                            val next = xToIdx(ch.position.x)
                            dragFloatIndex = next
                            val hovered = next.roundToInt().coerceIn(0, items.size - 1)
                            if (hovered != cur) {
                                cur = hovered
                                if (hovered != lastTick) { lastTick = hovered; onTickHaptic() }
                            }
                            ch.consume()
                        }
                    }
                    isInteracting = false
                    onSelectTab(cur)
                }
            }
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)) {
                val pillAlpha = if (useOpticalDroplet) (1f - lensExpand * 0.85f).coerceIn(0f, 1f) else 1f
                if (pillAlpha > 0.02f) {
                    Box(
                        modifier = Modifier
                            .offset(x = slotWidth * animatedProgress)
                            .width(slotWidth)
                            .height(46.dp)
                            .padding(horizontal = 2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.verticalGradient(if (tokens.isGlass) listOf(Color.White.copy(alpha = (if (tokens.isDark) 0.16f else 0.55f) * pillAlpha), tokens.accent.copy(alpha = 0.14f * pillAlpha)) else listOf(tokens.accent.copy(alpha = 0.24f), tokens.accent.copy(alpha = 0.18f))))
                            .border(0.85.dp, Brush.linearGradient(listOf(tokens.glassSheenTop.copy(alpha = (if (tokens.isGlass) 0.75f else 0.35f) * pillAlpha), tokens.accent.copy(alpha = 0.38f * pillAlpha))), RoundedCornerShape(50))
                    )
                }
                Row(modifier = Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
                    items.forEach { (idx, title, icon) ->
                        val selected = animatedProgress.roundToInt() == idx
                        val fg = when {
                            selected && tokens.isGlass && tokens.isDark -> Color.White
                            selected -> tokens.accent
                            tokens.isDark -> Color(0xC8FFFFFF)
                            else -> Color(0xFF334155)
                        }
                        Column(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(icon, contentDescription = title, tint = fg, modifier = Modifier.size(19.dp))
                            Text(title, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = fg, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (useOpticalDroplet && lensExpand > 0.03f) {
            val lensW = slotWidth * (1f + 0.24f * lensExpand)
            val lensH = 48.dp + 16.dp * lensExpand
            val lensX = 6.dp + slotWidth * (animatedProgress + 0.5f) - lensW * 0.5f
            Box(
                modifier = Modifier
                    .offset(x = lensX)
                    .width(lensW)
                    .height(lensH)
                    .shadow((14f * lensExpand).dp, RoundedCornerShape(50), clip = false, ambientColor = Color.Black.copy(alpha = 0.65f), spotColor = Color.Black.copy(alpha = 0.65f))
                    .liveLiquidGlass(
                        shape = RoundedCornerShape(50),
                        cornerRadius = lensH * 0.5f,
                        tintColor = Color.White.copy(alpha = if (tokens.isDark) 0.05f else 0.12f),
                        explicitBackdropLayer = dockUnderlayLayer,
                        explicitRootCoords = dockRootCoords,
                        blurRadius = (1.4f * (1f + 0.35f * lensExpand)).dp,
                        refractDp = (26f * tokens.glassRefractionStrength * lensExpand).dp,
                        dispersionDp = (5.2f * tokens.glassRefractionStrength * lensExpand).dp,
                        zoomScale = 1f + 0.18f * lensExpand,
                        saturation = 1.65f,
                        enableOpticalLens = true,
                        enabled = true
                    )
                    .border((1.1f * lensExpand).dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.92f * lensExpand), Color.White.copy(alpha = 0.14f * lensExpand), Color.White.copy(alpha = 0.58f * lensExpand))), RoundedCornerShape(50))
            )
        }
    }
}
