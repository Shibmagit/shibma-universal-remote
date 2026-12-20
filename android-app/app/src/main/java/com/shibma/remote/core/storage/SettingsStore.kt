package com.shibma.remote.core.storage

import android.content.Context
import com.shibma.remote.core.model.AppearanceMode
import com.shibma.remote.core.model.AppSettings
import com.shibma.remote.core.model.ButtonShapeStyle
import com.shibma.remote.core.model.HapticStrength
import com.shibma.remote.core.model.ScrollMode
import com.shibma.remote.core.model.ThemeStyle

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("shibma_remote_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        themeStyle = runCatching {
            ThemeStyle.valueOf(prefs.getString("theme_style", ThemeStyle.LIQUID_GLASS.name)!!)
        }.getOrDefault(ThemeStyle.LIQUID_GLASS),
        appearanceMode = runCatching {
            AppearanceMode.valueOf(prefs.getString("appearance_mode", AppearanceMode.DARK.name)!!)
        }.getOrDefault(AppearanceMode.DARK),
        accentColorArgb = prefs.getLong("accent_argb", 0xFF38BDF8),
        amoledBlack = prefs.getBoolean("amoled_black", false),
        glassIntensity = prefs.getFloat("glass_intensity", 1.0f),
        reduceAnimation = prefs.getBoolean("reduce_animation", false),
        reduceDynamicBlur = prefs.getBoolean("reduce_dynamic_blur", false),
        realTimeLiquidGlass = prefs.getBoolean("real_time_liquid_glass", true),
        glassBetterPerformance = prefs.getBoolean("glass_better_perf", false),
        progressiveBlur = prefs.getBoolean("progressive_blur", true),
        glassBlurRadiusDp = prefs.getFloat("glass_blur_dp", 8.0f),
        glassRefractionStrength = prefs.getFloat("glass_refract_strength", 1.15f),
        buttonShapeStyle = runCatching {
            ButtonShapeStyle.valueOf(prefs.getString("button_shape", ButtonShapeStyle.ROUNDED.name)!!)
        }.getOrDefault(ButtonShapeStyle.ROUNDED),
        highRefreshRate120Fps = prefs.getBoolean("high_refresh_120fps", true),
        hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
        touchpadHapticsEnabled = prefs.getBoolean("touchpad_haptics_enabled", false),
        hapticStrength = runCatching {
            HapticStrength.valueOf(prefs.getString("haptic_strength", HapticStrength.CRISP_CLICK.name)!!)
        }.getOrDefault(HapticStrength.CRISP_CLICK),
        usePredefinedLraHaptics = prefs.getBoolean("use_predefined_lra", false),
        keepScreenOn = prefs.getBoolean("keep_screen_on", true),
        hideSystemNavBar = prefs.getBoolean("hide_system_nav_bar", true),
        repeatDelayMs = prefs.getLong("repeat_delay_ms", 130L),
        repeatPeriodMs = prefs.getLong("repeat_period_ms", 120L),
        touchpadSensitivity = prefs.getFloat("touchpad_sensitivity", 2.0f),
        scrollSpeed = prefs.getFloat("scroll_speed", 1.4f),
        scrollMode = runCatching {
            ScrollMode.valueOf(prefs.getString("scroll_mode", ScrollMode.MOUSE_WHEEL.name)!!)
        }.getOrDefault(ScrollMode.MOUSE_WHEEL),
        naturalScrolling = prefs.getBoolean("natural_scrolling", true),
        airMouseSensitivity = prefs.getFloat("air_mouse_sensitivity", 1.6f),
        airMouseSmoothing = prefs.getFloat("air_mouse_smoothing", 0.28f),
        airMouseDeadzone = prefs.getFloat("air_mouse_deadzone", 0.03f),
        airMouseInvertY = prefs.getBoolean("air_mouse_invert_y", false),
        autoSendVoiceText = prefs.getBoolean("auto_send_voice", true),
        voiceAutoSubmitEnter = prefs.getBoolean("voice_auto_enter", true)
    )

    fun save(updated: AppSettings) {
        prefs.edit()
            .putString("theme_style", updated.themeStyle.name)
            .putString("appearance_mode", updated.appearanceMode.name)
            .putLong("accent_argb", updated.accentColorArgb)
            .putBoolean("amoled_black", updated.amoledBlack)
            .putFloat("glass_intensity", updated.glassIntensity)
            .putBoolean("reduce_animation", updated.reduceAnimation)
            .putBoolean("reduce_dynamic_blur", updated.reduceDynamicBlur)
            .putBoolean("real_time_liquid_glass", updated.realTimeLiquidGlass)
            .putBoolean("glass_better_perf", updated.glassBetterPerformance)
            .putBoolean("progressive_blur", updated.progressiveBlur)
            .putFloat("glass_blur_dp", updated.glassBlurRadiusDp)
            .putFloat("glass_refract_strength", updated.glassRefractionStrength)
            .putString("button_shape", updated.buttonShapeStyle.name)
            .putBoolean("high_refresh_120fps", updated.highRefreshRate120Fps)
            .putBoolean("haptics_enabled", updated.hapticsEnabled)
            .putBoolean("touchpad_haptics_enabled", updated.touchpadHapticsEnabled)
            .putString("haptic_strength", updated.hapticStrength.name)
            .putBoolean("use_predefined_lra", updated.usePredefinedLraHaptics)
            .putBoolean("keep_screen_on", updated.keepScreenOn)
            .putBoolean("hide_system_nav_bar", updated.hideSystemNavBar)
            .putLong("repeat_delay_ms", updated.repeatDelayMs)
            .putLong("repeat_period_ms", updated.repeatPeriodMs)
            .putFloat("touchpad_sensitivity", updated.touchpadSensitivity)
            .putFloat("scroll_speed", updated.scrollSpeed)
            .putString("scroll_mode", updated.scrollMode.name)
            .putBoolean("natural_scrolling", updated.naturalScrolling)
            .putFloat("air_mouse_sensitivity", updated.airMouseSensitivity)
            .putFloat("air_mouse_smoothing", updated.airMouseSmoothing)
            .putFloat("air_mouse_deadzone", updated.airMouseDeadzone)
            .putBoolean("air_mouse_invert_y", updated.airMouseInvertY)
            .putBoolean("auto_send_voice", updated.autoSendVoiceText)
            .putBoolean("voice_auto_enter", updated.voiceAutoSubmitEnter)
            .apply()
    }
}
