package com.independentapps.qrscanner.core.common

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FeedbackController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun triggerScanFeedback(vibrate: Boolean, beep: Boolean) {
        if (vibrate) {
            vibrateShort()
        }
        if (beep) {
            playBeep()
        }
    }

    private fun vibrateShort() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(65L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(65L)
            }
        }
    }

    private fun playBeep() {
        runCatching {
            val toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 110)
            // Release safely after brief tone completes on a lightweight background thread
            Thread {
                runCatching {
                    Thread.sleep(160L)
                    toneGenerator.release()
                }
            }.start()
        }
    }
}
