package com.trousse.measure

import org.junit.Assert.assertEquals
import org.junit.Test

class RulerScaleTest {
    @Test
    fun `uses the reported density with the calibration`() {
        assertEquals(10f, pixelsPerMillimeter(dpi = 254f, nominalDpi = 280, scale = 1f), 0.001f)
        assertEquals(11f, pixelsPerMillimeter(dpi = 254f, nominalDpi = 280, scale = 1.1f), 0.001f)
    }

    @Test
    fun `ignores a density that can't be right`() {
        assertEquals(10f, pixelsPerMillimeter(dpi = 96f, nominalDpi = 254, scale = 1f), 0.001f)
        assertEquals(10f, pixelsPerMillimeter(dpi = 0f, nominalDpi = 254, scale = 1f), 0.001f)
    }

    @Test
    fun `numbers the centimeters`() {
        val ticks = millimeterTicks(length = 205f, pixelsPerMm = 10f)
        assertEquals(21, ticks.size)
        assertEquals(Tick(0f, TickSize.LARGE, 0), ticks[0])
        assertEquals(Tick(10f, TickSize.SMALL, null), ticks[1])
        assertEquals(Tick(50f, TickSize.MEDIUM, null), ticks[5])
        assertEquals(Tick(200f, TickSize.LARGE, 2), ticks[20])
    }

    @Test
    fun `numbers the inches`() {
        val ticks = inchTicks(length = 300f, pixelsPerMm = 10f)
        assertEquals(listOf(0, 1), ticks.mapNotNull { it.label })
        assertEquals(254f, ticks[16].position, 0.001f)
        assertEquals(TickSize.MEDIUM, ticks[4].size)
        assertEquals(TickSize.SMALL, ticks[1].size)
    }
}
