package com.trousse.measure

const val MM_PER_INCH = 25.4f

enum class TickSize { SMALL, MEDIUM, LARGE }

/** A line of the ruler at [position] pixels from its start. [label] is null for lines without a number. */
data class Tick(val position: Float, val size: TickSize, val label: Int?)

/**
 * Pixels per millimeter for a screen that reports [dpi]. Some devices report nonsense, which shows by a large distance
 * to their [nominalDpi], the rounded density that the user interface is scaled by. [scale] is the user's calibration.
 */
fun pixelsPerMillimeter(dpi: Float, nominalDpi: Int, scale: Float): Float {
    val plausible = if (dpi / nominalDpi in 0.6f..1.6f) dpi else nominalDpi.toFloat()
    return plausible / MM_PER_INCH * scale
}

/** A line for every millimeter, with a number at every centimeter. */
fun millimeterTicks(length: Float, pixelsPerMm: Float): List<Tick> = ticks(length, pixelsPerMm) { index ->
    when {
        index % 10 == 0 -> TickSize.LARGE
        index % 5 == 0 -> TickSize.MEDIUM
        else -> TickSize.SMALL
    } to (index / 10).takeIf { index % 10 == 0 }
}

/** A line for every sixteenth of an inch, with a number at every inch. */
fun inchTicks(length: Float, pixelsPerMm: Float): List<Tick> = ticks(length, pixelsPerMm * MM_PER_INCH / 16) { index ->
    when {
        index % 16 == 0 -> TickSize.LARGE
        index % 4 == 0 -> TickSize.MEDIUM
        else -> TickSize.SMALL
    } to (index / 16).takeIf { index % 16 == 0 }
}

private fun ticks(length: Float, spacing: Float, describe: (Int) -> Pair<TickSize, Int?>): List<Tick> {
    if (spacing <= 0f) return emptyList()
    return (0..(length / spacing).toInt()).map { index ->
        val (size, label) = describe(index)
        Tick(index * spacing, size, label)
    }
}
