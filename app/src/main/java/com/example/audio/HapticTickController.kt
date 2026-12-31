package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * A3: Subtle, non-startling haptic dot ticks for breath shifts and 3-2-1 transitions.
 */
class HapticTickController(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    var enabled: Boolean = true

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun softDotTick() {
        if (!enabled) return
        pulse(durationMs = 20L, amplitude = 60)
    }

    fun phaseShiftTick() {
        if (!enabled) return
        pulse(durationMs = 36L, amplitude = 95)
    }

    fun stopConfirmTick() {
        if (!enabled) return
        pulse(durationMs = 55L, amplitude = 130)
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }
}
