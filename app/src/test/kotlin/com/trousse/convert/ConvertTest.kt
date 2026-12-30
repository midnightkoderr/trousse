package com.trousse.convert

import java.util.Locale
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConvertTest {
    private fun assertConverts(from: Double, unit: MeasureUnit, to: Double, target: MeasureUnit) {
        assertEquals("$unit to $target", to, unit.convert(from, target)!!, abs(to) * 1e-6 + 1e-9)
    }

    @Test
    fun `converts known values`() {
        assertConverts(1.0, MeasureUnit.MILE, 63_360.0, MeasureUnit.INCH)
        assertConverts(1.0, MeasureUnit.STONE, 14.0, MeasureUnit.POUND)
        assertConverts(1.0, MeasureUnit.SQUARE_MILE, 640.0, MeasureUnit.ACRE)
        assertConverts(1.0, MeasureUnit.US_GALLON, 128.0, MeasureUnit.FLUID_OUNCE)
        assertConverts(1.0, MeasureUnit.CUP, 48.0, MeasureUnit.TEASPOON)
        assertConverts(100.0, MeasureUnit.KILOMETER_PER_HOUR, 62.1371192, MeasureUnit.MILE_PER_HOUR)
        assertConverts(1.0, MeasureUnit.ATMOSPHERE, 14.6959488, MeasureUnit.PSI)
        assertConverts(1.0, MeasureUnit.ATMOSPHERE, 760.0, MeasureUnit.MILLIMETER_OF_MERCURY)
        assertConverts(1.0, MeasureUnit.GIBIBYTE, 1_073.741824, MeasureUnit.MEGABYTE)
    }

    @Test
    fun `converts temperatures with their zero`() {
        assertConverts(-40.0, MeasureUnit.CELSIUS, -40.0, MeasureUnit.FAHRENHEIT)
        assertConverts(212.0, MeasureUnit.FAHRENHEIT, 373.15, MeasureUnit.KELVIN)
    }

    @Test
    fun `converts fuel economy in both directions`() {
        assertConverts(5.0, MeasureUnit.LITER_PER_100_KILOMETERS, 47.0429167, MeasureUnit.US_MILE_PER_GALLON)
        assertConverts(20.0, MeasureUnit.KILOMETER_PER_LITER, 5.0, MeasureUnit.LITER_PER_100_KILOMETERS)
        assertNull(MeasureUnit.KILOMETER_PER_LITER.convert(0.0, MeasureUnit.LITER_PER_100_KILOMETERS))
    }

    @Test
    fun `converts every unit back to itself`() {
        MeasureUnit.entries.forEach { unit ->
            unit.category.units.forEach { other ->
                val there = unit.convert(12.5, other)!!
                assertEquals("$unit to $other", 12.5, other.convert(there, unit)!!, 1e-9)
            }
        }
    }

    @Test
    fun `reads numbers with a point or a comma`() {
        assertEquals(1.5, parseNumber("1.5")!!, 0.0)
        assertEquals(-1.5, parseNumber("-1,5")!!, 0.0)
        assertEquals(0.5, parseNumber(".5")!!, 0.0)
        listOf("", "-", ".", "1e5", "NaN", "1,000.5").forEach { assertNull(it, parseNumber(it)) }
        assertTrue(isNumberInput("-"))
    }

    @Test
    fun `formats numbers for reading`() {
        assertEquals("0", formatNumber(0.0, Locale.US))
        assertEquals("0.3", formatNumber(0.1 + 0.2, Locale.US))
        assertEquals("1,234.5", formatNumber(1234.5, Locale.US))
        assertEquals("1.234,5", formatNumber(1234.5, Locale.GERMANY))
        assertEquals("0.000012345679", formatNumber(0.0000123456789, Locale.US))
        assertEquals("1.5E-9", formatNumber(1.5e-9, Locale.US))
        assertEquals("8E12", formatNumber(8e12, Locale.US))
    }
}
