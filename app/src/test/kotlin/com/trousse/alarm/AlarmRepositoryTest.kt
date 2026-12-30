package com.trousse.alarm

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AlarmRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val repository by lazy {
        AlarmRepository(PreferenceDataStoreFactory.create { folder.root.resolve("test.preferences_pb") })
    }

    @Test
    fun `stores every property`() = runBlocking {
        val alarm = Alarm(
            time = LocalTime.of(6, 45),
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY),
            label = "Work \"early\"",
            sound = "content://sound/1",
            vibrate = false,
            rampSeconds = 60,
            snoozeLimit = 3,
            timeoutMinutes = 20,
            code = CodeHash.of("code"),
            codeTested = true,
            enabled = true,
            snoozedUntil = 1_800_000_000_000,
            snoozesUsed = 1,
        )
        val saved = repository.save(alarm)
        assertEquals(alarm.copy(id = 1), saved)
        assertEquals(listOf(saved), repository.alarms.first())
    }

    @Test
    fun `sorts, changes and deletes alarms`() = runBlocking {
        val late = repository.save(Alarm(time = LocalTime.of(9, 0)))!!
        val early = repository.save(Alarm(time = LocalTime.of(5, 0)))!!
        assertEquals(listOf(early, late), repository.alarms.first())

        val changed = repository.update(late.id) { it.copy(label = "Late") }
        assertEquals(listOf(early, late.copy(label = "Late")), repository.alarms.first())
        assertEquals("Late", changed?.label)
        assertNull(repository.update(42) { it })

        repository.delete(early.id)
        assertEquals(listOf(changed), repository.alarms.first())
    }
}
