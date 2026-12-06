package com.example.hardware

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.HapticPattern

class HapticsController(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    val hasVibrator: Boolean
        get() = vibrator?.hasVibrator() == true

    val hasAmplitudeControl: Boolean
        get() = vibrator?.hasAmplitudeControl() == true

    fun trigger(pattern: HapticPattern) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        v.cancel()

        val effect: VibrationEffect = when (pattern) {
            HapticPattern.TICK -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                } else {
                    VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE)
                }
            }

            HapticPattern.HEAVY_CLICK -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                } else {
                    val amplitude = if (v.hasAmplitudeControl()) 255 else VibrationEffect.DEFAULT_AMPLITUDE
                    VibrationEffect.createOneShot(45L, amplitude)
                }
            }

            HapticPattern.DOUBLE_CLICK -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
                } else {
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 35L, 70L, 35L),
                        -1
                    )
                }
            }

            HapticPattern.ONE_SECOND_PULSE -> {
                VibrationEffect.createOneShot(1000L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
        }

        runCatching { v.vibrate(effect) }
    }

    fun cancel() {
        runCatching { vibrator?.cancel() }
    }
}
