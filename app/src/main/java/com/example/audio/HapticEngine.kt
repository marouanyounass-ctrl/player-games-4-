package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Safe API 24-37+ vibration helper for celebratory win and softer lose feedback.
 * Uses only the normal install-time android.permission.VIBRATE permission.
 */
class HapticEngine(context: Context, @Volatile var enabled: Boolean = true) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.applicationContext.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    /** Celebratory multi-pulse burst for winning a round or tournament. */
    fun vibrateWin() {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            val timings = longArrayOf(0, 75, 55, 115, 65, 190)
            val amplitudes = intArrayOf(0, 175, 0, 220, 0, 255)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        }
    }

    /** Lighter gentle double-tap feedback for losing a round. */
    fun vibrateLose() {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            val timings = longArrayOf(0, 55, 90, 85)
            val amplitudes = intArrayOf(0, 85, 0, 55)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        }
    }

    /** Subtle crisp tick for placing a mark or draw notice. */
    fun vibrateTap() {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(24, 95))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(24)
            }
        }
    }
}
