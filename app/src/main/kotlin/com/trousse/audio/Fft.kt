package com.trousse.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The Cooley-Tukey fast Fourier transform of [size] values, which has to be a power of two. */
class Fft(val size: Int) {
    init {
        require(size >= 2 && size.countOneBits() == 1) { "$size is not a power of two" }
    }

    private val cosines = DoubleArray(size / 2) { cos(2 * PI * it / size) }
    private val sines = DoubleArray(size / 2) { sin(2 * PI * it / size) }

    /** Replaces the complex values with their transform. */
    fun transform(real: DoubleArray, imaginary: DoubleArray) {
        require(real.size == size && imaginary.size == size)
        reorder(real, imaginary)
        var half = 1
        while (half < size) {
            val step = size / (2 * half)
            for (start in 0 until size step 2 * half) {
                for (offset in 0 until half) {
                    val even = start + offset
                    val odd = even + half
                    val cosine = cosines[offset * step]
                    val sine = sines[offset * step]
                    val re = real[odd] * cosine + imaginary[odd] * sine
                    val im = imaginary[odd] * cosine - real[odd] * sine
                    real[odd] = real[even] - re
                    imaginary[odd] = imaginary[even] - im
                    real[even] += re
                    imaginary[even] += im
                }
            }
            half *= 2
        }
    }

    /** Moves every value to the index with the reversed bits, which is the order that the butterflies need. */
    private fun reorder(real: DoubleArray, imaginary: DoubleArray) {
        val unusedBits = Int.SIZE_BITS - size.countTrailingZeroBits()
        for (index in 0 until size) {
            val other = Integer.reverse(index) ushr unusedBits
            if (other > index) {
                real[index] = real[other].also { real[other] = real[index] }
                imaginary[index] = imaginary[other].also { imaginary[other] = imaginary[index] }
            }
        }
    }
}
