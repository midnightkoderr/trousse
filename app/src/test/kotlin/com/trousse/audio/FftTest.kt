package com.trousse.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FftTest {
    @Test
    fun `matches the definition of the transform`() {
        val size = 32
        val random = Random(1)
        val real = DoubleArray(size) { random.nextDouble(-1.0, 1.0) }
        val imaginary = DoubleArray(size) { random.nextDouble(-1.0, 1.0) }
        val expectedReal = DoubleArray(size)
        val expectedImaginary = DoubleArray(size)
        for (bin in 0 until size) {
            for (index in 0 until size) {
                val angle = -2 * PI * bin * index / size
                expectedReal[bin] += real[index] * cos(angle) - imaginary[index] * sin(angle)
                expectedImaginary[bin] += real[index] * sin(angle) + imaginary[index] * cos(angle)
            }
        }

        Fft(size).transform(real, imaginary)

        assertArrayEquals(expectedReal, real, 1e-9)
        assertArrayEquals(expectedImaginary, imaginary, 1e-9)
    }

    @Test
    fun `only accepts powers of two`() {
        assertThrows(IllegalArgumentException::class.java) { Fft(12) }
    }
}
