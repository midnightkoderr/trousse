package com.trousse.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/** Records sound into memory, with as little processing by the device as possible. */
class Microphone(context: Context) {
    private val unprocessed = context.getSystemService(AudioManager::class.java)
        .getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true"

    /**
     * The sound pressure in dB SPL of a tone that is recorded at 0 dBFS. Android asks devices to record 94 dB with an
     * RMS of 520 from the unprocessed source, and 90 dB with an RMS of 2500 from the voice recognition source.
     */
    val fullScaleSpl: Float = if (unprocessed) 130f else 112.4f

    /**
     * Blocks of [size] samples from -1 to 1. The microphone only runs while this is collected, which needs the
     * permission to record. Throws an [IOException] if the microphone is not available.
     */
    fun samples(size: Int): Flow<FloatArray> = flow {
        val recorder = open(size)
        try {
            val buffer = ShortArray(size)
            while (true) {
                val count = recorder.read(buffer, 0, size)
                if (count < 0) throw IOException("The recording failed with $count")
                if (count == size) emit(FloatArray(size) { buffer[it] / 32768f })
            }
        } finally {
            recorder.release()
        }
    }.flowOn(Dispatchers.IO)

    @SuppressLint("MissingPermission")
    private fun open(size: Int): AudioRecord {
        val minimum = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, ENCODING)
        if (minimum <= 0) throw IOException("The microphone does not support this format")
        val recorder = try {
            AudioRecord.Builder()
                .setAudioSource(
                    if (unprocessed) {
                        MediaRecorder.AudioSource.UNPROCESSED
                    } else {
                        MediaRecorder.AudioSource.VOICE_RECOGNITION
                    },
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .setEncoding(ENCODING)
                        .build(),
                )
                .setBufferSizeInBytes(maxOf(minimum, size * Short.SIZE_BYTES * 4))
                .build()
        } catch (e: UnsupportedOperationException) {
            throw IOException(e)
        }
        try {
            recorder.startRecording()
        } catch (e: IllegalStateException) {
            recorder.release()
            throw IOException(e)
        }
        if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
            recorder.release()
            throw IOException("Another app uses the microphone")
        }
        return recorder
    }

    companion object {
        const val SAMPLE_RATE = 44_100
        private const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
    }
}
