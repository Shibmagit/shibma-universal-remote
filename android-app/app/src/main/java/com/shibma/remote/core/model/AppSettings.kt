package com.shibma.remote.core.model

enum class ThemeStyle(val displayName: String, val subtitle: String) {
    LIQUID_GLASS("Liquid Glass", "Translucent optical glass & ambient depth"),
    NOTHING("Nothing OS", "Monochrome dot-matrix grid & crisp borders"),
    COMPACT("Compact", "Dense one-hand layout with minimal scrolling"),
    CLASSIC("Classic", "Clean Material 3 elevated remote")
}

enum class AppearanceMode(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class HapticStrength(val displayName: String) {
    LIGHT_TICK("Tick"),
    CRISP_CLICK("Crisp"),
    STRONG("Strong")
}

enum class ButtonShapeStyle(val displayName: String, val cornerDp: Int) {
    SHARP("Sharp", 10),
    ROUNDED("Rounded", 18),
    PILL("Pill", 50)
}

enum class ScrollMode(val displayName: String) {
    MOUSE_WHEEL("Mouse Wheel"),
    DPAD_STEP("Universal D-Pad")
}

data class AccentPreset(
    val name: String,
    val argb: Long
)

object AccentPresets {
    val ALL = listOf(
        AccentPreset("Shibma Sky", 0xFF38BDF8),
        AccentPreset("Apple Blue", 0xFF0A84FF),
        AccentPreset("Prism Violet", 0xFF8B5CF6),
        AccentPreset("Emerald", 0xFF10B981),
        AccentPreset("Nothing Red", 0xFFD71921),
        AccentPreset("Amber", 0xFFF59E0B),
        AccentPreset("Rose", 0xFFF43F5E),
        AccentPreset("Pure Mono", 0xFFE5E7EB)
    )
}

data class AppSettings(
    val themeStyle: ThemeStyle = ThemeStyle.LIQUID_GLASS,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val accentColorArgb: Long = 0xFF38BDF8,
    val amoledBlack: Boolean = false,
    val glassIntensity: Float = 1.0f,
    val reduceAnimation: Boolean = false,
    val reduceDynamicBlur: Boolean = false,
    val realTimeLiquidGlass: Boolean = true,
    val glassBetterPerformance: Boolean = false,
    val progressiveBlur: Boolean = true,
    val glassBlurRadiusDp: Float = 8.0f,
    val glassRefractionStrength: Float = 1.15f,
    val buttonShapeStyle: ButtonShapeStyle = ButtonShapeStyle.ROUNDED,
    val highRefreshRate120Fps: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val touchpadHapticsEnabled: Boolean = false,
    val hapticStrength: HapticStrength = HapticStrength.CRISP_CLICK,
    val usePredefinedLraHaptics: Boolean = false,
    val keepScreenOn: Boolean = true,
    val hideSystemNavBar: Boolean = true,
    val repeatDelayMs: Long = 130L,
    val repeatPeriodMs: Long = 120L,
    val touchpadSensitivity: Float = 2.0f,
    val scrollSpeed: Float = 1.4f,
    val scrollMode: ScrollMode = ScrollMode.MOUSE_WHEEL,
    val naturalScrolling: Boolean = true,
    val airMouseSensitivity: Float = 1.6f,
    val airMouseSmoothing: Float = 0.28f,
    val airMouseDeadzone: Float = 0.03f,
    val airMouseInvertY: Boolean = false,
    val autoSendVoiceText: Boolean = true,
    val voiceAutoSubmitEnter: Boolean = true
)
