package de.leoliebig.babysleepjournal

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import de.leoliebig.babysleepjournal.shared.VibrationPattern
import kotlin.math.roundToInt

object Haptics {
    fun play(context: Context, pattern: VibrationPattern?) {
        if (pattern == null) return
        val vibrator = vibrator(context) ?: return
        if (!vibrator.hasVibrator()) return

        // Pattern starts with a pause of 0 ms, then alternates on and off.
        val timings = (listOf(0L) + pattern.timingsMillis).toLongArray()
        val effect = if (vibrator.hasAmplitudeControl()) {
            val amplitude = (pattern.strength * 255).roundToInt().coerceIn(1, 255)
            val amplitudes = IntArray(timings.size) { i -> if (i % 2 == 1) amplitude else 0 }
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            // No amplitude control: make weak settings shorter instead of softer.
            val scaled = timings.mapIndexed { i, t -> if (i % 2 == 1) (t * (0.5 + pattern.strength / 2)).toLong() else t }
            VibrationEffect.createWaveform(scaled.toLongArray(), -1)
        }
        vibrator.vibrate(effect)
    }

    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
}
