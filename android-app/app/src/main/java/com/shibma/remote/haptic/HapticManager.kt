package com.shibma.remote.haptic

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.shibma.remote.core.model.HapticStrength

/**
 * Hardware vibrator controller using USAGE_MEDIA / USAGE_GAME attributes so button
 * haptics work reliably across both LRA and ERM motors even when system touch-feedback is off.
 */
class HapticManager(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun hasHardwareVibrator(): Boolean = vibrator?.hasVibrator() == true

    fun performTap(strength: HapticStrength, usePredefinedLra: Boolean = false) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        runCatching {
            val effect = buildEffect(vib, strength, usePredefinedLra)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_MEDIA)
                    .build()
                vib.vibrate(effect, attrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val audioAttrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .build()
                @Suppress("DEPRECATION")
                vib.vibrate(effect, audioAttrs)
            } else {
                val ms = when (strength) {
                    HapticStrength.LIGHT_TICK -> 14L
                    HapticStrength.CRISP_CLICK -> 22L
                    HapticStrength.STRONG -> 36L
                }
                @Suppress("DEPRECATION")
                vib.vibrate(ms)
            }
        }
    }

    private fun buildEffect(
        vib: Vibrator,
        strength: HapticStrength,
        usePredefinedLra: Boolean
    ): VibrationEffect {
        if (usePredefinedLra && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val id = when (strength) {
                HapticStrength.LIGHT_TICK -> VibrationEffect.EFFECT_TICK
                HapticStrength.CRISP_CLICK -> VibrationEffect.EFFECT_CLICK
                HapticStrength.STRONG -> VibrationEffect.EFFECT_HEAVY_CLICK
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
                vib.areAllEffectsSupported(id) == Vibrator.VIBRATION_EFFECT_SUPPORT_YES
            ) {
                return VibrationEffect.createPredefined(id)
            }
        }

        val (ms, amp) = when (strength) {
            HapticStrength.LIGHT_TICK -> 14L to 145
            HapticStrength.CRISP_CLICK -> 22L to 210
            HapticStrength.STRONG -> 36L to 255
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val resolvedAmp = if (vib.hasAmplitudeControl()) amp else VibrationEffect.DEFAULT_AMPLITUDE
            VibrationEffect.createOneShot(ms, resolvedAmp)
        } else {
            @Suppress("DEPRECATION")
            VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)
        }
    }
}
