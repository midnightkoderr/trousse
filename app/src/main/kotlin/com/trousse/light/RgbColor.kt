package com.trousse.light

import java.nio.ByteBuffer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Hue in degrees from 0 to 359, saturation and lightness in percent. */
data class HslColor(val hue: Int, val saturation: Int, val lightness: Int)

/** Each part is from 0 to 255. */
data class RgbColor(val red: Int, val green: Int, val blue: Int) {
    val hex: String get() = String.format(Locale.ROOT, "#%02X%02X%02X", red, green, blue)

    fun toHsl(): HslColor {
        val max = maxOf(red, green, blue) / 255f
        val min = minOf(red, green, blue) / 255f
        val range = max - min
        val lightness = (max + min) / 2
        if (range == 0f) return HslColor(0, 0, (lightness * 100).roundToInt())

        val r = red / 255f
        val g = green / 255f
        val b = blue / 255f
        val hue = 60 * when (max) {
            r -> ((g - b) / range).mod(6f)
            g -> (b - r) / range + 2
            else -> (r - g) / range + 4
        }
        val saturation = range / (1 - abs(2 * lightness - 1))
        return HslColor(hue.roundToInt() % 360, (saturation * 100).roundToInt(), (lightness * 100).roundToInt())
    }
}

/** One of the three planes of a YUV_420_888 picture. */
class YuvPlane(private val buffer: ByteBuffer, private val rowStride: Int, private val pixelStride: Int) {
    operator fun get(x: Int, y: Int): Int = buffer.get(y * rowStride + x * pixelStride).toInt() and 0xFF
}

/**
 * The average color of the pixels up to [radius] away from [centerX] and [centerY], which is steadier than a single
 * one. [u] and [v] have half the resolution of [y].
 */
fun averageColor(y: YuvPlane, u: YuvPlane, v: YuvPlane, centerX: Int, centerY: Int, radius: Int): RgbColor {
    var sumY = 0
    var sumU = 0
    var sumV = 0
    for (row in centerY - radius..centerY + radius) {
        for (column in centerX - radius..centerX + radius) {
            sumY += y[column, row]
            sumU += u[column / 2, row / 2]
            sumV += v[column / 2, row / 2]
        }
    }
    val count = ((2 * radius + 1) * (2 * radius + 1)).toFloat()
    return yuvToRgb(sumY / count, sumU / count, sumV / count)
}

/** Converts from the full range BT.601 colors that Android cameras deliver. */
fun yuvToRgb(y: Float, u: Float, v: Float): RgbColor {
    val blueDifference = u - 128
    val redDifference = v - 128
    fun part(value: Float) = value.roundToInt().coerceIn(0, 255)
    return RgbColor(
        red = part(y + 1.402f * redDifference),
        green = part(y - 0.344136f * blueDifference - 0.714136f * redDifference),
        blue = part(y + 1.772f * blueDifference),
    )
}
