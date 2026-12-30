package com.trousse.audio

import kotlin.math.roundToInt

/**
 * Finds the pitch of blocks of [size] samples with the McLeod method: it looks for the shift by which the sound matches
 * itself best. Unlike the strongest frequency, that is the pitch even if an overtone is louder than the fundamental.
 */
class PitchDetector(private val sampleRate: Int, private val size: Int) {
    // Twice the size, so that the shifted sound does not wrap around
    private val fft = Fft(size * 2)
    private val maxLag = size / 2

    /** The pitch in Hz, or null if the sound has none. */
    fun detect(samples: FloatArray): Double? {
        val match = similarity(samples) ?: return null
        val period = findPeriod(match) ?: return null
        return sampleRate / refine(match, period)
    }

    /** How well the sound matches itself for every shift, from -1 to 1. Null for silence. */
    private fun similarity(samples: FloatArray): DoubleArray? {
        val mean = samples.average()
        val real = DoubleArray(size * 2) { if (it < size) samples[it] - mean else 0.0 }
        val squares = DoubleArray(size) { real[it] * real[it] }
        var energy = 2 * squares.sum()
        if (energy == 0.0) return null

        // The transform of the power spectrum is the autocorrelation, times the number of values
        val imaginary = DoubleArray(size * 2)
        fft.transform(real, imaginary)
        for (index in real.indices) {
            real[index] = real[index] * real[index] + imaginary[index] * imaginary[index]
            imaginary[index] = 0.0
        }
        fft.transform(real, imaginary)

        return DoubleArray(maxLag + 1) { lag ->
            // Only the samples that overlap after the shift count
            if (lag > 0) energy -= squares[lag - 1] + squares[size - lag]
            if (energy > 0) 2 * real[lag] / (size * 2) / energy else 0.0
        }
    }

    /** The first shift that matches almost as well as the best one. Later ones are multiples of the period. */
    private fun findPeriod(match: DoubleArray): Double? {
        val peaks = mutableListOf<Int>()
        // Every sound matches itself without a shift, so skip to where that stops
        var lag = match.indexOfFirst { it < 0 }
        if (lag < 0) return null
        while (lag < maxLag) {
            if (match[lag] <= 0) {
                lag++
                continue
            }
            var best = lag
            while (lag < maxLag && match[lag] > 0) {
                if (match[lag] > match[best]) best = lag
                lag++
            }
            // At the end the match may still be rising
            if (best < maxLag - 1) peaks += best
        }
        val highest = peaks.maxOfOrNull { match[it] } ?: return null
        if (highest < CLEAR_MATCH) return null
        return interpolate(match, peaks.first { match[it] >= highest * NEARLY_BEST })
    }

    /** Measures over as many periods as possible, because one short period only has a few samples. */
    private fun refine(match: DoubleArray, period: Double): Double {
        var refined = period
        var multiple = 2
        while (refined * multiple < maxLag - 2) {
            val expected = (refined * multiple).roundToInt()
            val peak = (expected - 1..expected + 1).maxBy { match[it] }
            if (match[peak] < CLEAR_MATCH) break
            refined = interpolate(match, peak) / multiple
            multiple *= 2
        }
        return refined
    }

    /** The top of the parabola through the values around [peak]. */
    private fun interpolate(match: DoubleArray, peak: Int): Double {
        val before = match[peak - 1]
        val after = match[peak + 1]
        val curve = before - 2 * match[peak] + after
        if (curve >= 0) return peak.toDouble()
        return peak + ((before - after) / (2 * curve)).coerceIn(-1.0, 1.0)
    }

    private companion object {
        const val CLEAR_MATCH = 0.85
        const val NEARLY_BEST = 0.93
    }
}

/** Steadies the pitch, so that a single wrong or missing one never shows. */
class PitchTracker {
    private val latest = ArrayDeque<Double?>()

    fun add(pitch: Double?): Double? {
        latest.addLast(pitch)
        if (latest.size > COUNT) latest.removeFirst()
        val known = latest.filterNotNull().sorted()
        return if (known.size > COUNT / 2) known[known.size / 2] else null
    }

    private companion object {
        const val COUNT = 5
    }
}
