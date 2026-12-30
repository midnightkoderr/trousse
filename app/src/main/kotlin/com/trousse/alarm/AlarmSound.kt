package com.trousse.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import android.provider.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val STEP_MILLIS = 500L
private const val START_VOLUME = 0.05f

/** Android may need this long to start a sound. */
private const val START_STEPS = 4

private val ATTRIBUTES = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_ALARM)
    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
    .build()

/** Plays the sound of [alarm] until this is cancelled. It gets louder at first, if the alarm wants that. */
suspend fun playSound(context: Context, alarm: Alarm) = withContext(Dispatchers.IO) {
    val manager = context.getSystemService(AudioManager::class.java)
    // Pauses music. The alarm rings on even if another app doesn't let go
    val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(ATTRIBUTES).build()
    manager.requestAudioFocus(focus)
    val ringtone = openRingtone(context, alarm.sound?.let(Uri::parse) ?: Settings.System.DEFAULT_ALARM_ALERT_URI)
    try {
        if (ringtone != null) playRingtone(ringtone, alarm.rampSeconds)
        playTone()
    } finally {
        ringtone?.stop()
        manager.abandonAudioFocusRequest(focus)
    }
}

private fun openRingtone(context: Context, uri: Uri): Ringtone? = try {
    RingtoneManager.getRingtone(context, uri)?.apply {
        audioAttributes = ATTRIBUTES
        isLooping = true
    }
} catch (_: RuntimeException) {
    // The app that has the sound can fail in any way, but the alarm still has to ring
    null
}

/** Only returns if the sound does not play, for example because its file was deleted. */
private suspend fun playRingtone(ringtone: Ringtone, rampSeconds: Int) {
    try {
        ringtone.volume = if (rampSeconds > 0) START_VOLUME else 1f
        ringtone.play()
        var step = 0
        while (step < START_STEPS || ringtone.isPlaying) {
            delay(STEP_MILLIS)
            step++
            if (rampSeconds > 0) {
                val progress = (step * STEP_MILLIS / (rampSeconds * 1000f)).coerceAtMost(1f)
                ringtone.volume = START_VOLUME + (1 - START_VOLUME) * progress
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: RuntimeException) {
        return
    }
}

/** Rings without any file. */
private suspend fun playTone() {
    val generator = try {
        ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME)
    } catch (_: RuntimeException) {
        // The audio system is out of resources, which leaves the vibration and the screen
        return
    }
    try {
        generator.startTone(ToneGenerator.TONE_SUP_RINGTONE)
        awaitCancellation()
    } finally {
        generator.release()
    }
}

/** Vibrates until this is cancelled. */
suspend fun vibrate(context: Context) {
    val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator
    try {
        vibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 600, 600), 0),
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
        )
        awaitCancellation()
    } finally {
        vibrator.cancel()
    }
}
