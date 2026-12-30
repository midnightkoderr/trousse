package com.trousse.convert

import java.math.BigDecimal
import java.math.MathContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val NUMBER = Regex("""-?\d*[.,]?\d*""")

/** More digits than anyone measures, but few enough to hide rounding errors. */
private const val DIGITS = 8

/** Whether [text] is a number, or can become one with more typing. */
fun isNumberInput(text: String): Boolean = NUMBER.matches(text)

/** Both a point and a comma work, because keyboards don't always offer the one of the language. */
fun parseNumber(text: String): Double? =
    if (isNumberInput(text)) text.replace(',', '.').toDoubleOrNull() else null

/** Formats [value] with up to eight digits, and very large and small values as a power of ten. */
fun formatNumber(value: Double, locale: Locale): String {
    if (value == 0.0) return "0"
    val rounded = BigDecimal(value).round(MathContext(DIGITS))
    if (abs(value) !in 1e-6..<1e12) {
        return DecimalFormat("0.#######E0", DecimalFormatSymbols.getInstance(locale)).format(rounded)
    }
    return NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 14 }.format(rounded)
}
