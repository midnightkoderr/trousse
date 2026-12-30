package com.trousse.light

import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingFilterTest {
    /** Applies the matrix like Android does. */
    private fun ReadingFilter.apply(red: Int, green: Int, blue: Int): List<Int> {
        val input = floatArrayOf(red.toFloat(), green.toFloat(), blue.toFloat(), 255f, 1f)
        return matrix!!.toList().chunked(5).map { row ->
            row.indices.sumOf { (row[it] * input[it]).toDouble() }.coerceIn(0.0, 255.0).toInt()
        }
    }

    @Test
    fun `inverts every color`() {
        assertEquals(listOf(255, 155, 0, 255), ReadingFilter.INVERTED.apply(0, 100, 255))
    }

    @Test
    fun `turns gray print into black on white`() {
        assertEquals(listOf(0, 0, 0, 255), ReadingFilter.BLACK_ON_WHITE.apply(70, 70, 70))
        assertEquals(listOf(255, 255, 255, 255), ReadingFilter.BLACK_ON_WHITE.apply(190, 190, 190))
    }

    @Test
    fun `turns dark print into yellow on black`() {
        assertEquals(listOf(255, 255, 0, 255), ReadingFilter.YELLOW_ON_BLACK.apply(70, 70, 70))
        assertEquals(listOf(0, 0, 0, 255), ReadingFilter.YELLOW_ON_BLACK.apply(190, 190, 190))
    }
}
