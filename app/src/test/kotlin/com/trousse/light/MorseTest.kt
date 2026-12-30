package com.trousse.light

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseTest {
    @Test
    fun `sends SOS with the standard timing`() {
        val code = morse("SOS", dotMillis = 100)
        assertEquals(
            listOf<Long>(100, 100, 100, 300, 300, 300, 100, 100, 100),
            code.filter { it.on }.map { it.millis },
        )
        assertEquals(
            listOf<Long>(100, 100, 300, 100, 100, 300, 100, 100, 700),
            code.filterNot { it.on }.map { it.millis },
        )
        // Light and darkness take turns
        code.forEachIndexed { index, flash -> assertEquals(index % 2 == 0, flash.on) }
    }

    @Test
    fun `flashes as often as the frequency says`() {
        assertEquals(1000L, strobe(1f).sumOf { it.millis })
        assertEquals(100L, strobe(10f).sumOf { it.millis })
    }
}
