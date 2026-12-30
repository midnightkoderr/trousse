package com.trousse.audio

import kotlin.math.exp
import kotlin.math.log10

/** The mean square of the samples, which is 0 for silence and 0.5 for the loudest possible sine wave. */
fun meanSquare(samples: FloatArray): Double = samples.sumOf { it.toDouble() * it } / samples.size

/** The level of a [meanSquare] in dBFS. */
fun decibels(meanSquare: Double): Float = (10 * log10(meanSquare)).toFloat()

/** Levels in dBFS since the measurement started. [history] has the latest levels, the newest one last. */
data class Loudness(
    val current: Float,
    val min: Float,
    val average: Float,
    val max: Float,
    val history: List<Float>,
)

/** Measures how loud blocks of sound are, with the "fast" time weighting of sound level meters. */
class LoudnessMeter(sampleRate: Int, blockSize: Int, private val historySize: Int) {
    private val weight = 1 - exp(-blockSize / (sampleRate * FAST_SECONDS))
    private var smoothed = 0.0
    private var sum = 0.0
    private var count = 0L
    private var latest: Loudness? = null

    /** Adds a block of sound. Digital silence, which only a blocked microphone records, changes nothing. */
    fun add(samples: FloatArray): Loudness? {
        val power = meanSquare(samples)
        if (power == 0.0) return latest
        smoothed = if (count == 0L) power else smoothed + weight * (power - smoothed)
        sum += power
        count++

        val level = decibels(smoothed)
        val before = latest
        return Loudness(
            current = level,
            min = minOf(level, before?.min ?: level),
            // Of the power, because the average of decibels would hide short loud sounds
            average = decibels(sum / count),
            max = maxOf(level, before?.max ?: level),
            history = (before?.history.orEmpty() + decibels(power)).takeLast(historySize),
        ).also { latest = it }
    }

    fun reset() {
        smoothed = 0.0
        sum = 0.0
        count = 0
        latest = null
    }

    private companion object {
        const val FAST_SECONDS = 0.125
    }
}
