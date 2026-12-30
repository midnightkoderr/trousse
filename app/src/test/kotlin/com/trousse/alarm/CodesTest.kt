package com.trousse.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CodesTest {
    private val scale = 6

    @Test
    fun `reads the codes that it creates`() {
        val content = CodeHash.randomContent()
        val code = QrCode(content)
        val size = code.size * scale
        // Cameras often add bytes at the end of each row
        val stride = size + 16
        val picture = ByteArray(stride * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                picture[y * stride + x] = if (code.isDark(x / scale, y / scale)) 20 else 230.toByte()
            }
        }
        assertEquals(content, CodeReader().read(picture, stride, size, size))
    }

    @Test
    fun `finds nothing in an empty picture`() {
        assertNull(CodeReader().read(ByteArray(200 * 200) { 127 }, 200, 200, 200))
    }
}
