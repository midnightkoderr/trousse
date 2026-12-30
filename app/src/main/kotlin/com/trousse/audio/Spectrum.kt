package com.trousse.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt

/** Splits blocks of [size] samples into [bars] bands from [LOWEST] to [HIGHEST] Hz that all sound equally wide. */
class SpectrumAnalyzer(sampleRate: Int, private val size: Int, private val bars: Int) {
    private val fft = Fft(size)

    // The Hann window keeps a loud tone from leaking into all other bands
    private val window = DoubleArray(size) { 0.5 - 0.5 * cos(2 * PI * it / size) }

    /** The first and last bin of each band. Low bands are narrower than a bin, so they can share one. */
    private val bands = List(bars) { bar ->
        fun bin(edge: Int) = (LOWEST * (HIGHEST / LOWEST).pow(edge.toDouble() / bars) * size / sampleRate).roundToInt()
        val first = bin(bar).coerceIn(1, size / 2 - 1)
        first..(bin(bar + 1) - 1).coerceIn(first, size / 2 - 1)
    }

    /** The level of the strongest frequency in every band, in dB below a sine wave at full scale. */
    fun analyze(samples: FloatArray): List<Float> {
        val real = DoubleArray(size) { samples[it] * window[it] }
        val imaginary = DoubleArray(size)
        fft.transform(real, imaginary)
        // A full-scale sine wave has a magnitude of a quarter of the size: half from its negative frequency, and half
        // from the window
        val fullScale = (size / 4.0).pow(2)
        return bands.map { bins ->
            val power = bins.maxOf { real[it] * real[it] + imaginary[it] * imaginary[it] } / fullScale
            decibels(power.coerceAtLeast(SILENCE))
        }
    }

    companion object {
        const val LOWEST = 40.0
        const val HIGHEST = 16_000.0
        private const val SILENCE = 1e-14
    }
}
