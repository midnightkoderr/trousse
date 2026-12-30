package com.trousse.measure

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.round

/** Rounds to what the screen shows, without the sign that a tiny negative value would leave on a zero. */
fun roundToTenth(degrees: Float): Float = round(degrees * 10) / 10 + 0f

/** Degrees from the closest multiple of 90 to [degrees], so that every side of the device can be the lower one. */
fun offsetFromQuarter(degrees: Float): Float = degrees - 90 * round(degrees / 90)

/** The smaller angle between two lines, from 0 to 90. */
fun angleBetweenLines(first: Float, second: Float): Float {
    val turn = abs(first - second).mod(180f)
    return min(turn, 180 - turn)
}
