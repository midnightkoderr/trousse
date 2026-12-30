package com.trousse.audio

import kotlin.math.PI
import kotlin.math.log2
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchTest {
    private val rate = 44_100
    private val size = 4096
    private val detector = PitchDetector(rate, size)

    /** A tone whose overtones have the strengths [overtones], starting with the fundamental. */
    private fun tone(frequency: Double, vararg overtones: Double = doubleArrayOf(0.5)) = FloatArray(size) { index ->
        overtones.withIndex().sumOf { (number, strength) ->
            strength * sin(2 * PI * frequency * (number + 1) * index / rate + number)
        }.toFloat()
    }

    private fun assertPitch(expected: Double, samples: FloatArray) {
        val pitch = detector.detect(samples)
        assertNotNull("No pitch at $expected Hz", pitch)
        assertEquals("Cents off at $expected Hz", 0.0, 1200 * log2(pitch!! / expected), 2.0)
    }

    @Test
    fun `finds the pitch of plain tones to within two cents`() {
        listOf(41.2, 82.41, 110.0, 196.0, 261.63, 440.0, 987.77, 2093.0, 4186.0).forEach { assertPitch(it, tone(it)) }
    }

    @Test
    fun `finds the fundamental below louder overtones`() {
        listOf(82.41, 146.83, 329.63).forEach { assertPitch(it, tone(it, 0.1, 0.4, 0.2, 0.1)) }
    }

    @Test
    fun `finds no pitch in silence and noise`() {
        val random = Random(1)
        assertNull(detector.detect(FloatArray(size)))
        assertNull(detector.detect(FloatArray(size) { random.nextFloat() - 0.5f }))
    }

    @Test
    fun `steadies the pitch`() {
        val tracker = PitchTracker()
        assertNull(tracker.add(440.0))
        assertNull(tracker.add(441.0))
        assertEquals(441.0, tracker.add(880.0)!!, 0.0)
        assertEquals(441.0, tracker.add(440.0)!!, 0.0)
        assertNotNull(tracker.add(null))
    }

    @Test
    fun `names the closest note`() {
        assertEquals(Note("A", 4, 0f), Note.of(440.0))
        val low = Note.of(82.0)
        assertEquals("E", low.name)
        assertEquals(2, low.octave)
        assertEquals(-8.6f, low.cents, 0.1f)
        assertEquals("C", Note.of(261.63).name)
        assertEquals(4, Note.of(261.63).octave)
    }

    @Test
    fun `shows a tone in its band of the spectrum`() {
        val bars = 32
        val levels = SpectrumAnalyzer(rate, size, bars).analyze(tone(1000.0, 1.0))
        val expected = (bars * log2(1000 / SpectrumAnalyzer.LOWEST) /
            log2(SpectrumAnalyzer.HIGHEST / SpectrumAnalyzer.LOWEST)).toInt()
        val strongest = levels.indices.maxBy { levels[it] }
        assertEquals(expected, strongest)
        // Between two bins the window loses up to 1.4 dB
        assertEquals(-0.7f, levels[strongest], 0.8f)
        assertTrue(levels.last() < -60)
    }
}
