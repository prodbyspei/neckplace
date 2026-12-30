package com.neckplace.app.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.neckplace.core.model.PulseType
import com.neckplace.core.network.PulseDocumentMapper

/**
 * Plays custom tactile rhythms via Android `VibrationEffect` (API 26+).
 * Gracefully degrades on devices without amplitude control or vibrator hardware.
 */
class PulseHapticPlayer(context: Context) {
    private val appContext = context.applicationContext

    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun play(type: PulseType, enabled: Boolean = true) {
        if (!enabled) return
        val target = vibrator ?: return
        if (!target.hasVibrator()) return
        val pattern = PulseDocumentMapper.patternFor(type)
        runCatching {
            val effect = if (target.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(pattern.timings, pattern.amplitudes, pattern.repeatIndex)
            } else {
                VibrationEffect.createWaveform(pattern.timings, pattern.repeatIndex)
            }
            target.vibrate(effect)
        }
    }

    fun playUiTick(enabled: Boolean = true) {
        if (!enabled) return
        val target = vibrator ?: return
        if (!target.hasVibrator()) return
        runCatching {
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            } else {
                VibrationEffect.createOneShot(14L, 90)
            }
            target.vibrate(effect)
        }
    }

    fun playThemeShift(enabled: Boolean = true) {
        if (!enabled) return
        val target = vibrator ?: return
        if (!target.hasVibrator()) return
        runCatching {
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            } else {
                VibrationEffect.createOneShot(10L, 65)
            }
            target.vibrate(effect)
        }
    }
}
