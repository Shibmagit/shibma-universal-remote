package com.shibma.remote.ui.pages

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shibma.remote.BuildConfig
import com.shibma.remote.R
import com.shibma.remote.core.model.AccentPresets
import com.shibma.remote.core.model.AppearanceMode
import com.shibma.remote.core.model.ButtonShapeStyle
import com.shibma.remote.core.model.HapticStrength
import com.shibma.remote.core.model.ScrollMode
import com.shibma.remote.core.model.ThemeStyle
import com.shibma.remote.ui.RemoteUiState
import com.shibma.remote.ui.RemoteViewModel
import com.shibma.remote.ui.components.ThemedPanel
import com.shibma.remote.ui.theme.LocalRemoteVisualTokens
import kotlin.math.roundToInt

enum class SettingsSection(val title: String) {
    APPEARANCE("Appearance & Glass"),
    HAPTICS("Haptics & Button Feel"),
    POINTER("Touchpad, Air Mouse & Voice"),
    DISPLAY("Display & Navigation Bar"),
    ABOUT("Updates, Feedback & About")
}

@Composable
fun SettingsHomeTab(
    state: RemoteUiState,
    contentPadding: PaddingValues,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenDevices: () -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    val settings = state.settings
    val tv = state.activeProfile

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Settings",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = tokens.fontFamily,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )

        SettingsMenuCard(
            icon = Icons.Default.Tv,
            title = "Saved TVs & Connections",
            subtitle = "${tv.name} • ${tv.transport.label}",
            accent = tokens.accent,
            onClick = onOpenDevices
        )
        SettingsMenuCard(
            icon = Icons.Default.Palette,
            title = "Appearance & Liquid Glass",
            subtitle = "${settings.themeStyle.displayName} • ${settings.appearanceMode.displayName} • ${settings.buttonShapeStyle.displayName}",
            accent = tokens.accent,
            onClick = { onOpenSection(SettingsSection.APPEARANCE) }
        )
        SettingsMenuCard(
            icon = Icons.Default.Vibration,
            title = "Haptics & Button Feel",
            subtitle = "${if (settings.hapticsEnabled) settings.hapticStrength.displayName else "Off"} • Repeat ${settings.repeatDelayMs} ms",
            accent = tokens.accent,
            onClick = { onOpenSection(SettingsSection.HAPTICS) }
        )
        SettingsMenuCard(
            icon = Icons.Default.TouchApp,
            title = "Touchpad, Air Mouse & Voice",
            subtitle = "Pad ${"%.1f".format(settings.touchpadSensitivity)}x • ${settings.scrollMode.displayName}",
            accent = tokens.accent,
            onClick = { onOpenSection(SettingsSection.POINTER) }
        )
        SettingsMenuCard(
            icon = Icons.Default.Smartphone,
            title = "Display & Navigation Bar",
            subtitle = "Nav bar: ${if (settings.hideSystemNavBar) "Hidden (Immersive)" else "Visible"} • ${if (settings.highRefreshRate120Fps) "Max Hz" else "Auto Hz"}",
            accent = tokens.accent,
            onClick = { onOpenSection(SettingsSection.DISPLAY) }
        )
        SettingsMenuCard(
            icon = Icons.Default.Info,
            title = "Updates, Feedback & About",
            subtitle = "v${BuildConfig.VERSION_NAME} • Initiated by Shivam",
            accent = tokens.accent,
            onClick = { onOpenSection(SettingsSection.ABOUT) }
        )
    }
}

@Composable
private fun SettingsMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    ThemedPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = tokens.fontFamily,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SettingsDetailPage(
    section: SettingsSection,
    state: RemoteUiState,
    viewModel: RemoteViewModel,
    contentPadding: PaddingValues
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (section) {
            SettingsSection.APPEARANCE -> AppearanceContent(state, viewModel)
            SettingsSection.HAPTICS -> HapticsContent(state, viewModel)
            SettingsSection.POINTER -> PointerSettingsContent(state, viewModel)
            SettingsSection.DISPLAY -> DisplayContent(state, viewModel)
            SettingsSection.ABOUT -> AboutContent(state, viewModel)
        }
    }
}

@Composable
private fun AppearanceContent(state: RemoteUiState, viewModel: RemoteViewModel) {
    val tokens = LocalRemoteVisualTokens.current
    val settings = state.settings
    var showCustomRgb by remember { mutableStateOf(false) }

    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Theme Style", fontWeight = FontWeight.Bold, fontFamily = tokens.fontFamily, fontSize = 15.sp)
            ThemeStyle.entries.forEach { style ->
                val selected = settings.themeStyle == style
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) tokens.accent.copy(alpha = 0.18f) else Color.Transparent)
                        .border(BorderStroke(1.dp, if (selected) tokens.accent else tokens.rimDark.copy(alpha = 0.4f)), RoundedCornerShape(14.dp))
                        .clickable { viewModel.updateSettings { it.copy(themeStyle = style) } }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(style.displayName, fontWeight = FontWeight.SemiBold, fontFamily = if (style == ThemeStyle.NOTHING) FontFamily.Monospace else tokens.fontFamily)
                        Text(style.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = tokens.accent)
                }
            }
        }
    }

    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Appearance & Glass", fontWeight = FontWeight.Bold, fontFamily = tokens.fontFamily, fontSize = 15.sp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(if (tokens.isDark) Color(0x1FFFFFFF) else Color(0x14000000))
                    .padding(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppearanceMode.entries.forEach { mode ->
                        val selected = settings.appearanceMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) { if (tokens.isDark) Color(0x3DFFFFFF) else Color.White } else Color.Transparent)
                                .clickable { viewModel.updateSettings { it.copy(appearanceMode = mode) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(mode.displayName, fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                        }
                    }
                }
            }
            SettingToggleRow("AMOLED Pure Black", "Pure black canvas in Dark mode", settings.amoledBlack, { v -> viewModel.updateSettings { it.copy(amoledBlack = v) } }, Icons.Default.Contrast)
            if (settings.themeStyle == ThemeStyle.LIQUID_GLASS) {
                SettingToggleRow("Reduce animation", "Freezes the drifting ambient backdrop", settings.reduceAnimation, { v -> viewModel.updateSettings { it.copy(reduceAnimation = v) } }, Icons.Default.Animation)
                SettingToggleRow("Reduce dynamic blur", "Uses clean solid fills instead of blur", settings.reduceDynamicBlur, { v -> viewModel.updateSettings { it.copy(reduceDynamicBlur = v) } }, Icons.Default.WaterDrop)
                SettingToggleRow("Liquid Glass Lens", "Real edge refraction & chromatic rim on dock (Android 12/13+)", settings.realTimeLiquidGlass, { v -> viewModel.updateSettings { it.copy(realTimeLiquidGlass = v) } }, Icons.Default.AutoAwesome)
                SettingToggleRow("Better Performance for Glass", "Lighter blur without multi-sample lens pass", settings.glassBetterPerformance, { v -> viewModel.updateSettings { it.copy(glassBetterPerformance = v) } }, Icons.Default.Speed)
                SettingToggleRow("Progressive Blur", "Soft fade blur behind top bar & bottom dock", settings.progressiveBlur, { v -> viewModel.updateSettings { it.copy(progressiveBlur = v) } }, Icons.Default.BlurOn)
                Text("Glass Opacity: ${(settings.glassIntensity * 100).roundToInt()}%", fontSize = 12.sp)
                Slider(value = settings.glassIntensity, onValueChange = { v -> viewModel.updateSettings { it.copy(glassIntensity = v) } }, valueRange = 0.4f..1.6f)
                if (!settings.reduceDynamicBlur) {
                    Text("Blur Strength: ${settings.glassBlurRadiusDp.roundToInt()} dp", fontSize = 12.sp)
                    Slider(value = settings.glassBlurRadiusDp, onValueChange = { v -> viewModel.updateSettings { it.copy(glassBlurRadiusDp = v) } }, valueRange = 2f..20f)
                }
                if (settings.realTimeLiquidGlass && !settings.reduceDynamicBlur && !settings.glassBetterPerformance) {
                    Text("Refraction Strength: ${"%.2f".format(settings.glassRefractionStrength)}x", fontSize = 12.sp)
                    Slider(value = settings.glassRefractionStrength, onValueChange = { v -> viewModel.updateSettings { it.copy(glassRefractionStrength = v) } }, valueRange = 0.35f..1.9f)
                }
            }
            Text("Button Shape", fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ButtonShapeStyle.entries.forEach { shapeStyle ->
                    FilterChip(
                        selected = settings.buttonShapeStyle == shapeStyle,
                        onClick = { viewModel.updateSettings { it.copy(buttonShapeStyle = shapeStyle) } },
                        label = { Text(shapeStyle.displayName, fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Accent Color", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text("#%06X".format(settings.accentColorArgb and 0xFFFFFF), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = tokens.accent)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(AccentPresets.ALL) { preset ->
                    val selected = (settings.accentColorArgb and 0xFFFFFF) == (preset.argb and 0xFFFFFF)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(preset.argb))
                                .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else tokens.rimLight, CircleShape)
                                .clickable { viewModel.updateSettings { it.copy(accentColorArgb = preset.argb) } },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(preset.name, fontSize = 10.sp)
                    }
                }
            }
            OutlinedButton(onClick = { showCustomRgb = !showCustomRgb }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showCustomRgb) "Hide Custom RGB Sliders" else "Custom RGB Color Picker")
            }
            if (showCustomRgb) {
                val r = ((settings.accentColorArgb shr 16) and 0xFF).toFloat()
                val g = ((settings.accentColorArgb shr 8) and 0xFF).toFloat()
                val b = (settings.accentColorArgb and 0xFF).toFloat()
                RgbSlider("Red", r, Color(0xFFEF4444)) { v ->
                    viewModel.updateSettings { it.copy(accentColorArgb = (0xFFL shl 24) or (v.roundToInt().toLong() shl 16) or (g.roundToInt().toLong() shl 8) or b.roundToInt().toLong()) }
                }
                RgbSlider("Green", g, Color(0xFF22C55E)) { v ->
                    viewModel.updateSettings { it.copy(accentColorArgb = (0xFFL shl 24) or (r.roundToInt().toLong() shl 16) or (v.roundToInt().toLong() shl 8) or b.roundToInt().toLong()) }
                }
                RgbSlider("Blue", b, Color(0xFF3B82F6)) { v ->
                    viewModel.updateSettings { it.copy(accentColorArgb = (0xFFL shl 24) or (r.roundToInt().toLong() shl 16) or (g.roundToInt().toLong() shl 8) or v.roundToInt().toLong()) }
                }
            }
        }
    }
}

@Composable
private fun HapticsContent(state: RemoteUiState, viewModel: RemoteViewModel) {
    val tokens = LocalRemoteVisualTokens.current
    val settings = state.settings
    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Vibration & Tactile Clicks", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            SettingToggleRow("Button Haptics", "Crisp click on button presses (never while scrolling)", settings.hapticsEnabled, { v ->
                viewModel.updateSettings { it.copy(hapticsEnabled = v) }
                if (v) viewModel.performButtonHaptic()
            })
            SettingToggleRow("Touchpad Tap Haptics", "Vibrate only on tap, never while dragging or scrolling", settings.touchpadHapticsEnabled, { v ->
                viewModel.updateSettings { it.copy(touchpadHapticsEnabled = v) }
                if (v) viewModel.performTouchpadTapHaptic()
            })
            Text("Haptic Feel", fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HapticStrength.entries.forEach { st ->
                    FilterChip(selected = settings.hapticStrength == st, onClick = {
                        viewModel.updateSettings { it.copy(hapticStrength = st) }
                        viewModel.testHapticNow()
                    }, label = { Text(st.displayName, fontSize = 12.sp) }, modifier = Modifier.weight(1f))
                }
            }
            SettingToggleRow("LRA Predefined Effect Mode", "Best for Pixel / Nothing linear motors", settings.usePredefinedLraHaptics, { v ->
                viewModel.updateSettings { it.copy(usePredefinedLraHaptics = v) }
                viewModel.testHapticNow()
            })
            OutlinedButton(onClick = { viewModel.testHapticNow() }, modifier = Modifier.fillMaxWidth(), shape = tokens.buttonShape) {
                Text(if (viewModel.hasHardwareVibrator()) "Test Vibration Now" else "No Hardware Vibrator Reported", fontSize = 12.sp)
            }
        }
    }
    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hold Repeat Speed", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("Hold Delay: ${settings.repeatDelayMs} ms", fontSize = 12.sp)
            Slider(value = settings.repeatDelayMs.toFloat(), onValueChange = { v -> viewModel.updateSettings { it.copy(repeatDelayMs = v.roundToInt().toLong()) } }, valueRange = 80f..400f)
            Text("Repeat Interval: ${settings.repeatPeriodMs} ms", fontSize = 12.sp)
            Slider(value = settings.repeatPeriodMs.toFloat(), onValueChange = { v -> viewModel.updateSettings { it.copy(repeatPeriodMs = v.roundToInt().toLong()) } }, valueRange = 50f..300f)
        }
    }
}

@Composable
private fun PointerSettingsContent(state: RemoteUiState, viewModel: RemoteViewModel) {
    val settings = state.settings
    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Touchpad & Scrolling", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScrollMode.entries.forEach { sm ->
                    FilterChip(selected = settings.scrollMode == sm, onClick = { viewModel.updateSettings { it.copy(scrollMode = sm) } }, label = { Text(sm.displayName, fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                }
            }
            Text("Touchpad Sensitivity: %.1fx".format(settings.touchpadSensitivity), fontSize = 12.sp)
            Slider(value = settings.touchpadSensitivity, onValueChange = { v -> viewModel.updateSettings { it.copy(touchpadSensitivity = v) } }, valueRange = 0.8f..4.0f)
            Text("Scroll Speed: %.1fx".format(settings.scrollSpeed), fontSize = 12.sp)
            Slider(value = settings.scrollSpeed, onValueChange = { v -> viewModel.updateSettings { it.copy(scrollSpeed = v) } }, valueRange = 0.5f..3.0f)
            SettingToggleRow("Natural Scrolling", "Content follows your finger direction", settings.naturalScrolling, { v -> viewModel.updateSettings { it.copy(naturalScrolling = v) } })
        }
    }
    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Air Mouse", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("Sensitivity: %.1fx".format(settings.airMouseSensitivity), fontSize = 12.sp)
            Slider(value = settings.airMouseSensitivity, onValueChange = { v -> viewModel.updateSettings { it.copy(airMouseSensitivity = v) } }, valueRange = 0.5f..4.0f)
            Text("Smoothing: ${(settings.airMouseSmoothing * 100f).roundToInt()}%", fontSize = 12.sp)
            Slider(value = settings.airMouseSmoothing, onValueChange = { v -> viewModel.updateSettings { it.copy(airMouseSmoothing = v) } }, valueRange = 0.0f..0.75f)
            SettingToggleRow("Invert Vertical Axis", "Reverse up/down wrist direction", settings.airMouseInvertY, { v -> viewModel.updateSettings { it.copy(airMouseInvertY = v) } })
        }
    }
    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Voice Typing", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            SettingToggleRow("Auto-Send Voice Typing", "Send dictated text straight to TV", settings.autoSendVoiceText, { v -> viewModel.updateSettings { it.copy(autoSendVoiceText = v) } })
            SettingToggleRow("Press Enter After Voice", "Submit search right after speaking", settings.voiceAutoSubmitEnter, { v -> viewModel.updateSettings { it.copy(voiceAutoSubmitEnter = v) } })
        }
    }
}

@Composable
private fun DisplayContent(state: RemoteUiState, viewModel: RemoteViewModel) {
    val settings = state.settings
    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Screen & Navigation Bar", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            SettingToggleRow("Hide System Navigation Bar", "Full-screen immersive view so the dock sits flush (swipe up anytime to peek)", settings.hideSystemNavBar, { v -> viewModel.updateSettings { it.copy(hideSystemNavBar = v) } })
            SettingToggleRow("Maximize 120 FPS Animations", "Requests highest display refresh rate (90/120 Hz)", settings.highRefreshRate120Fps, { v -> viewModel.updateSettings { it.copy(highRefreshRate120Fps = v) } })
            SettingToggleRow("Keep Screen Awake", "Prevent phone sleep while remote is open", settings.keepScreenOn, { v -> viewModel.updateSettings { it.copy(keepScreenOn = v) } })
        }
    }
    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Reset Preferences", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("Restores themes, glass, pointer, and haptic settings while keeping all saved TVs.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = { viewModel.resetSettings() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Text("Reset Settings to Default", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun AboutContent(state: RemoteUiState, viewModel: RemoteViewModel) {
    val context = LocalContext.current
    val tokens = LocalRemoteVisualTokens.current

    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Updates & Feedback (v${BuildConfig.VERSION_NAME})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            state.updateMessage?.let { Text(it, fontSize = 12.sp, color = tokens.accent) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.checkForUpdates() }, enabled = !state.checkingUpdate, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.checkingUpdate) "Checking..." else "Check Updates", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Shibmagit/shibma-universal-remote/issues"))) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Feedback", fontSize = 12.sp)
                }
            }
            state.availableRelease?.takeIf { it.isNewer }?.let { rel ->
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rel.apkDownloadUrl ?: rel.releaseUrl))) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Download ${rel.latestTag} APK")
                }
            }
        }
    }

    ThemedPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.shibma_remote_logo),
                    contentDescription = "Shibma Universal Remote Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(14.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Shibma Universal Remote", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Initiated by Shivam", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = tokens.accent)
                }
            }
            Text("Version ${BuildConfig.VERSION_NAME} • Works with Google TV, Android TV, Fire TV, Samsung, LG, Sony, TCL, Hisense, Xiaomi, Philips, Panasonic, Roku & CARO TV boxes.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(
                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Shibmagit/shibma-universal-remote"))) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("View Project on GitHub", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null
) {
    val tokens = LocalRemoteVisualTokens.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium, fontFamily = tokens.fontFamily, fontSize = 13.sp)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RgbSlider(label: String, value: Float, color: Color, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$label ${value.roundToInt()}", color = color, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(64.dp))
        Slider(value = value, onValueChange = onChange, valueRange = 0f..255f, modifier = Modifier.weight(1f))
    }
}
