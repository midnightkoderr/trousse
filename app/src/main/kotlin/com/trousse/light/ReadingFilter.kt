package com.trousse.light

/** How much stronger the contrast of the high contrast filters is than that of the picture. */
private const val CONTRAST = 2.5f

/** What the high contrast filters add, so that middle gray stays middle gray. */
private const val CONTRAST_OFFSET = 127.5f * (1 - CONTRAST)

/** The share of red, green and blue in the brightness that people see. */
private val BRIGHTNESS = listOf(0.299f, 0.587f, 0.114f)

/**
 * Ways to make small print easier to read. [matrix] has the 4 rows of 5 values of an Android color matrix, or is null
 * if the picture stays as it is.
 */
enum class ReadingFilter(val matrix: FloatArray?) {
    NONE(null),
    INVERTED(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
    BLACK_ON_WHITE(
        brightness(CONTRAST, CONTRAST_OFFSET).let { gray -> gray + gray + gray + OPAQUE },
    ),
    YELLOW_ON_BLACK(
        brightness(-CONTRAST, 255 - CONTRAST_OFFSET).let { inverted -> inverted + inverted + BLACK + OPAQUE },
    ),
}

private fun brightness(factor: Float, offset: Float): FloatArray =
    floatArrayOf(BRIGHTNESS[0] * factor, BRIGHTNESS[1] * factor, BRIGHTNESS[2] * factor, 0f, offset)

private val BLACK get() = floatArrayOf(0f, 0f, 0f, 0f, 0f)
private val OPAQUE get() = floatArrayOf(0f, 0f, 0f, 1f, 0f)
