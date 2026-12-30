package com.trousse.alarm

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmTest {
    private val zone = ZoneId.of("Europe/Berlin")

    // A Wednesday
    private val now = at("2026-12-30T08:00")
    private val alarm = Alarm(id = 1, time = LocalTime.of(7, 0), snoozeLimit = 2, enabled = true)

    private fun at(time: String) = ZonedDateTime.of(LocalDateTime.parse(time), zone)

    private fun assertRings(expected: String, alarm: Alarm, now: ZonedDateTime = this.now) {
        assertEquals(at(expected).toInstant(), alarm.nextRing(now))
    }

    @Test
    fun `rings at the next time of the day`() {
        assertRings("2026-12-31T07:00", alarm)
        assertRings("2026-12-30T08:01", alarm.copy(time = LocalTime.of(8, 1)))
        // Not again in the minute in which it rings
        assertRings("2026-12-31T08:00", alarm.copy(time = LocalTime.of(8, 0)))
        assertNull(alarm.copy(enabled = false).nextRing(now))
    }

    @Test
    fun `rings on its days`() {
        assertRings("2027-01-04T07:00", alarm.copy(days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)))
        assertRings("2027-01-06T07:00", alarm.copy(days = setOf(DayOfWeek.WEDNESDAY)))
    }

    @Test
    fun `keeps its time when the clocks change`() {
        assertRings("2026-03-29T07:00", alarm, at("2026-03-28T08:00"))
        // 02:30 does not exist on this day
        assertRings("2026-03-29T03:30", alarm.copy(time = LocalTime.of(2, 30)), at("2026-03-28T08:00"))
    }

    @Test
    fun `turns off after ringing once unless it has days`() {
        assertFalse(alarm.rung(now.toInstant()).enabled)
        assertTrue(alarm.copy(days = setOf(DayOfWeek.MONDAY)).rung(now.toInstant()).enabled)
    }

    @Test
    fun `counts the snoozes of one ringing`() {
        val time = now.toInstant()
        val snoozed = alarm.rung(time).snoozed(time)
        assertTrue(snoozed.isSnoozed(time))
        assertEquals(time.plusSeconds(300), snoozed.nextRing(now))

        val again = snoozed.rung(time.plusSeconds(300))
        assertNull(again.snoozedUntil)
        assertEquals(1, again.snoozesLeft)
        assertEquals(0, again.snoozed(time).snoozesLeft)
        assertEquals(2, again.rung(time.plusSeconds(86_400)).snoozesLeft)
    }

    @Test
    fun `forgets a snooze that is out of reach`() {
        val time = now.toInstant()
        val snoozed = alarm.rung(time).snoozed(time)
        assertTrue(snoozed.isSnoozed(time.plusSeconds(1_800)))
        assertFalse(snoozed.isSnoozed(time.plusSeconds(7_200)))
        assertFalse(snoozed.isSnoozed(time.minusSeconds(60)))
        assertFalse(alarm.isSnoozed(Instant.EPOCH))
    }

    @Test
    fun `recognizes only its own code`() {
        val code = CodeHash.of("4006381333931")
        assertTrue(code.matches("4006381333931"))
        assertFalse(code.matches("4006381333932"))
        assertNotEquals(code, CodeHash.of("4006381333931"))
        assertNotEquals(CodeHash.randomContent(), CodeHash.randomContent())
    }

    @Test
    fun `accepts the emergency phrase in any spelling of its words`() {
        val phrase = "I am awake, and I can't scan."
        assertTrue(isEmergencyPhrase(" i am AWAKE and I can’t  scan", phrase))
        assertFalse(isEmergencyPhrase("I am awake", phrase))
        assertFalse(isEmergencyPhrase("", phrase))
    }
}
