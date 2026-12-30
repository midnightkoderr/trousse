package com.trousse.light

import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Test

class RgbColorTest {
    @Test
    fun `writes hex colors`() {
        assertEquals("#FF0A00", RgbColor(255, 10, 0).hex)
    }

    @Test
    fun `converts to HSL`() {
        assertEquals(HslColor(0, 0, 0), RgbColor(0, 0, 0).toHsl())
        assertEquals(HslColor(0, 0, 100), RgbColor(255, 255, 255).toHsl())
        assertEquals(HslColor(0, 100, 50), RgbColor(255, 0, 0).toHsl())
        assertEquals(HslColor(120, 100, 25), RgbColor(0, 128, 0).toHsl())
        assertEquals(HslColor(240, 100, 50), RgbColor(0, 0, 255).toHsl())
        assertEquals(HslColor(300, 100, 50), RgbColor(255, 0, 255).toHsl())
        assertEquals(HslColor(210, 50, 40), RgbColor(51, 102, 153).toHsl())
    }

    @Test
    fun `converts from YUV`() {
        assertEquals(RgbColor(0, 0, 0), yuvToRgb(0f, 128f, 128f))
        assertEquals(RgbColor(255, 255, 255), yuvToRgb(255f, 128f, 128f))
        assertEquals(RgbColor(254, 0, 0), yuvToRgb(76f, 85f, 255f))
    }

    @Test
    fun `averages around the center only`() {
        // 8 x 8 pixels in rows of 10 bytes: 100 around the center, 255 elsewhere
        val y = ByteBuffer.allocate(80)
        for (row in 0 until 8) for (column in 0 until 10) {
            y.put(row * 10 + column, (if (row in 3..5 && column in 3..5) 100 else 255).toByte())
        }
        // U and V take turns in one buffer, as on most devices
        val chroma = ByteBuffer.allocate(32)
        for (index in 0 until 32) chroma.put(index, 128.toByte())

        val luma = YuvPlane(y, rowStride = 10, pixelStride = 1)
        val gray = YuvPlane(chroma, rowStride = 8, pixelStride = 2)
        assertEquals(
            RgbColor(100, 100, 100),
            averageColor(luma, gray, gray, centerX = 4, centerY = 4, radius = 1),
        )
    }
}
