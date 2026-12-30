package com.trousse.alarm

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime

/** An alarm that rings until its code is scanned. An [id] of 0 means that it is not stored yet. */
data class Alarm(
    val id: Int = 0,
    val time: LocalTime = LocalTime.of(7, 0),
    /** Rings once if this is empty. */
    val days: Set<DayOfWeek> = emptySet(),
    val label: String = "",
    /** The address of the sound, or null for the default alarm sound. */
    val sound: String? = null,
    val vibrate: Boolean = true,
    /** How long the sound takes to reach its full volume. */
    val rampSeconds: Int = 30,
    val snoozeLimit: Int = 0,
    /** After this the alarm goes silent by itself. */
    val timeoutMinutes: Int = 10,
    val code: CodeHash? = null,
    /** Whether the code was scanned successfully after choosing it. */
    val codeTested: Boolean = false,
    val enabled: Boolean = false,
    /** Epoch milliseconds, or null if the alarm is not snoozed. */
    val snoozedUntil: Long? = null,
    val snoozesUsed: Int = 0,
) {
    /** Without a code that is known to scan, the alarm could not be stopped the normal way. */
    val canBeEnabled: Boolean get() = code != null && codeTested

    val snoozesLeft: Int get() = (snoozeLimit - snoozesUsed).coerceAtLeast(0)

    /** Ignores a snooze that the device slept through, or that a change of the clock moved out of reach. */
    fun isSnoozed(now: Instant): Boolean {
        val remaining = (snoozedUntil ?: return false) - now.toEpochMilli()
        return remaining in -SNOOZE_GRACE_MILLIS..SNOOZE_MILLIS
    }

    /** When this rings next, or null if it does not. */
    fun nextRing(now: ZonedDateTime): Instant? {
        val snooze = snoozedUntil?.takeIf { isSnoozed(now.toInstant()) }?.let(Instant::ofEpochMilli)
        val regular = if (enabled) nextRegularRing(now).toInstant() else null
        return listOfNotNull(snooze, regular).minOrNull()
    }

    private fun nextRegularRing(now: ZonedDateTime): ZonedDateTime = (0L..7L)
        .map { now.toLocalDate().plusDays(it) }
        .filter { days.isEmpty() || it.dayOfWeek in days }
        // A time that the clocks skip moves to right after the change
        .map { it.atTime(time).atZone(now.zone) }
        .first { it > now }

    /** The state once this rings. An alarm without days turns off, because it does not ring again. */
    fun rung(now: Instant): Alarm = copy(
        enabled = enabled && days.isNotEmpty(),
        snoozedUntil = null,
        snoozesUsed = if (isSnoozed(now)) snoozesUsed else 0,
    )

    fun snoozed(now: Instant): Alarm =
        copy(snoozedUntil = now.toEpochMilli() + SNOOZE_MILLIS, snoozesUsed = snoozesUsed + 1)

    companion object {
        const val SNOOZE_MINUTES = 5
        private const val SNOOZE_MILLIS = SNOOZE_MINUTES * 60_000L
        private const val SNOOZE_GRACE_MILLIS = 60 * 60_000L
    }
}

/** Whether [typed] is the [phrase] that stops an alarm without its code. Only the words count. */
fun isEmergencyPhrase(typed: String, phrase: String): Boolean {
    fun words(text: String) = text.lowercase().split(Regex("""[^\p{L}\p{N}]+""")).filter { it.isNotEmpty() }
    return words(typed) == words(phrase)
}
