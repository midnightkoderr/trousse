package com.trousse.audio

import kotlin.math.log2
import kotlin.math.roundToInt

/** The note closest to a pitch. [cents] says how far off the pitch is, from -50 (flat) to 50 (sharp). */
data class Note(val name: String, val octave: Int, val cents: Float) {
    companion object {
        private val NAMES = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
        private const val CONCERT_PITCH = 440.0

        /** The MIDI number of the A above middle C, which has the [CONCERT_PITCH]. */
        private const val CONCERT_NUMBER = 69

        fun of(frequency: Double): Note {
            val exact = CONCERT_NUMBER + 12 * log2(frequency / CONCERT_PITCH)
            val number = exact.roundToInt()
            return Note(
                name = NAMES[number.mod(12)],
                octave = number.floorDiv(12) - 1,
                cents = ((exact - number) * 100).toFloat(),
            )
        }
    }
}
