package com.trousse.measure

import org.junit.Assert.assertEquals
import org.junit.Test

class AnglesTest {
    @Test
    fun `rounds without a negative zero`() {
        assertEquals("0.0", roundToTenth(-0.04f).toString())
        assertEquals("0.0", roundToTenth(0.04f).toString())
        assertEquals("-1.3", roundToTenth(-1.26f).toString())
    }

    @Test
    fun `measures from the closest side`() {
        assertEquals(2f, offsetFromQuarter(2f), 0.001f)
        assertEquals(-3f, offsetFromQuarter(87f), 0.001f)
        assertEquals(1f, offsetFromQuarter(-89f), 0.001f)
        assertEquals(-1f, offsetFromQuarter(179f), 0.001f)
    }

    @Test
    fun `measures between lines in any direction`() {
        assertEquals(30f, angleBetweenLines(10f, 40f), 0.001f)
        assertEquals(30f, angleBetweenLines(190f, 40f), 0.001f)
        assertEquals(20f, angleBetweenLines(-170f, 170f), 0.001f)
        assertEquals(90f, angleBetweenLines(0f, 90f), 0.001f)
        assertEquals(80f, angleBetweenLines(0f, 100f), 0.001f)
    }
}
