package com.example

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticManager(context: Context) {

    private val vibrator: Vibrator? = resolveVibrator(context.applicationContext)

    private fun resolveVibrator(appContext: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun hasUsableVibrator(): Boolean {
        val vib = vibrator ?: return false
        return try {
            vib.hasVibrator()
        } catch (_: Throwable) {
            false
        }
    }

    fun performKeyTap(strength: HapticStrength) {
        if (strength == HapticStrength.OFF || !hasUsableVibrator()) return
        val vib = vibrator ?: return
        val effect = createOneShotSafe(
            vib = vib,
            durationMs = strength.durationMs,
            requestedAmplitude = strength.amplitude,
        )
        safeVibrate(vib, effect)
    }

    fun performModifierTap(strength: HapticStrength) {
        if (strength == HapticStrength.OFF || !hasUsableVibrator()) return
        val vib = vibrator ?: return
        val duration = (strength.durationMs - 3L).coerceAtLeast(6L)
        val amplitude = (strength.amplitude * 0.78f).toInt().coerceIn(30, 220)
        safeVibrate(vib, createOneShotSafe(vib, duration, amplitude))
    }

    fun performCarriageReturn(strength: HapticStrength) {
        if (strength == HapticStrength.OFF || !hasUsableVibrator()) return
        val vib = vibrator ?: return
        val effect = when (strength) {
            HapticStrength.OFF -> return
            HapticStrength.LIGHT -> createOneShotSafe(vib, 11L, 85)
            HapticStrength.MEDIUM -> {
                if (vib.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 14L, 26L, 20L),
                        intArrayOf(0, 125, 0, 175),
                        -1,
                    )
                } else {
                    VibrationEffect.createWaveform(longArrayOf(0L, 14L, 26L, 20L), -1)
                }
            }
            HapticStrength.HEAVY -> {
                if (vib.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 20L, 30L, 28L),
                        intArrayOf(0, 205, 0, 255),
                        -1,
                    )
                } else {
                    VibrationEffect.createWaveform(longArrayOf(0L, 20L, 30L, 28L), -1)
                }
            }
        }
        safeVibrate(vib, effect)
    }

    private fun createOneShotSafe(
        vib: Vibrator,
        durationMs: Long,
        requestedAmplitude: Int,
    ): VibrationEffect {
        val amplitude = if (vib.hasAmplitudeControl()) {
            requestedAmplitude.coerceIn(1, 255)
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        return VibrationEffect.createOneShot(durationMs, amplitude)
    }

    private fun safeVibrate(vib: Vibrator, effect: VibrationEffect) {
        try {
            vib.vibrate(effect)
        } catch (_: Throwable) {
            // Gracefully ignore devices restricting vibration in battery saver or emulator builds.
        }
    }
}
