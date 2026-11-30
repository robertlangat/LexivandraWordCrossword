package com.mobitech.lexivandrawordcrossword.feedback

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Short, subtle vibrations. Silently does nothing on devices without a vibrator. */
class Haptics(context: Context) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }.getOrNull()

    fun tick() = oneShot(10, 60)
    fun success() = waveform(longArrayOf(0, 18, 60, 28), intArrayOf(0, 120, 0, 180))
    fun error() = waveform(longArrayOf(0, 30, 50, 30), intArrayOf(0, 90, 0, 90))

    private fun oneShot(ms: Long, amplitude: Int) {
        val v = vibrator ?: return
        runCatching { if (v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(ms, amplitude)) }
    }

    private fun waveform(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator ?: return
        runCatching { if (v.hasVibrator()) v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1)) }
    }
}
