package com.trousse.audio

import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LoudnessTest {
    private val blockSize = 4410
    private val meter = LoudnessMeter(sampleRate = 44_100, blockSize = blockSize, historySize = 3)

    private fun sine(amplitude: Float) =
        FloatArray(blockSize) { (amplitude * sin(2 * PI * 1000 * it / 44_100)).toFloat() }

    @Test
    fun `measures a sine wave 3 dB below its peak`() {
        assertEquals(-3.01f, decibels(meanSquare(sine(1f))), 0.01f)
        assertEquals(-23.01f, decibels(meanSquare(sine(0.1f))), 0.01f)
    }

    @Test
    fun `follows the level and keeps the extremes`() {
        meter.add(sine(0.1f))
        repeat(30) { meter.add(sine(1f)) }
        val loudness = meter.add(sine(1f))!!
        assertEquals(-3.01f, loudness.current, 0.05f)
        assertEquals(-3.01f, loudness.max, 0.05f)
        assertEquals(-23.01f, loudness.min, 0.01f)
        assertEquals(3, loudness.history.size)
    }

    @Test
    fun `averages the power`() {
        meter.add(sine(1f))
        assertEquals(-5.98f, meter.add(sine(0.1f))!!.average, 0.01f)
    }

    @Test
    fun `ignores digital silence and starts over after a reset`() {
        assertNull(meter.add(FloatArray(blockSize)))
        val loudness = meter.add(sine(1f))
        assertEquals(loudness, meter.add(FloatArray(blockSize)))
        meter.reset()
        assertEquals(-23.01f, meter.add(sine(0.1f))!!.max, 0.01f)
    }
}
