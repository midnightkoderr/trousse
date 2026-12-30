package com.trousse.light

/** A part of a light signal: the light is [on] or off for [millis]. */
data class Flash(val on: Boolean, val millis: Long)

private val MORSE = mapOf('S' to "...", 'O' to "---")

/**
 * [text] in Morse code. A dash is as long as three dots, and so is the gap between letters. The code ends with the
 * seven dots of darkness between words, so that it can be repeated. Only knows the letters of SOS.
 */
fun morse(text: String, dotMillis: Long): List<Flash> = buildList {
    text.forEachIndexed { index, letter ->
        val signs = MORSE.getValue(letter)
        signs.forEachIndexed { sign, length ->
            add(Flash(on = true, millis = if (length == '-') dotMillis * 3 else dotMillis))
            if (sign < signs.lastIndex) add(Flash(on = false, millis = dotMillis))
        }
        add(Flash(on = false, millis = dotMillis * if (index < text.lastIndex) 3 else 7))
    }
}

/** One flash of a strobe light with [frequency] flashes per second. */
fun strobe(frequency: Float): List<Flash> {
    val half = (500 / frequency).toLong().coerceAtLeast(1)
    return listOf(Flash(on = true, half), Flash(on = false, half))
}
