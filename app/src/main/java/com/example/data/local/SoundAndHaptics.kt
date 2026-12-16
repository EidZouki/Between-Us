package com.example.data.local

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundAndHaptics(private val context: Context) {

    fun playSparkFeedback(soundEnabled: Boolean, silentMode: Boolean) {
        vibrateLight()
        if (!soundEnabled || silentMode) return
        playTone(ToneGenerator.TONE_PROP_ACK, 90)
    }

    fun playRevealFeedback(soundEnabled: Boolean, silentMode: Boolean) {
        vibrateGentle()
        if (!soundEnabled || silentMode) return
        playTone(ToneGenerator.TONE_PROP_BEEP2, 110)
    }

    private fun playTone(tone: Int, durationMs: Int) {
        runCatching {
            val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 40)
            generator.startTone(tone, durationMs)
            generator.release()
        }
    }

    private fun vibrateLight() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(25L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(25L)
            }
        }
    }

    private fun vibrateGentle() {
        runCatching {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 25L, 45L, 35L), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(40L)
            }
        }
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
