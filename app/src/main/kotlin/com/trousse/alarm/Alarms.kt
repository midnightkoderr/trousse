package com.trousse.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.trousse.tools.Tool
import com.trousse.tools.ToolShortcuts
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Changes alarms and keeps Android's schedule in step with them. */
class Alarms(private val context: Context, private val repository: AlarmRepository) {
    private val manager = context.getSystemService(AlarmManager::class.java)

    val all: Flow<List<Alarm>> = repository.alarms

    suspend fun find(id: Int): Alarm? = all.first().find { it.id == id }

    /** Returns whether it worked. */
    suspend fun save(alarm: Alarm): Boolean = repository.save(alarm)?.also(::schedule) != null

    suspend fun setEnabled(id: Int, enabled: Boolean) = change(id) { it.copy(enabled = enabled && it.canBeEnabled) }

    suspend fun delete(id: Int) {
        if (repository.delete(id)) manager.cancel(ringIntent(id))
    }

    /** Has to be called as soon as an alarm rings, which also schedules the next time. */
    suspend fun onRing(id: Int, now: Instant) = change(id) { it.rung(now) }

    suspend fun snooze(id: Int) = change(id) { it.snoozed(Instant.now()) }

    /** Android forgets the schedule when it restarts, and does not adapt it to a new time zone. */
    suspend fun scheduleAll() = all.first().forEach(::schedule)

    private suspend fun change(id: Int, change: (Alarm) -> Alarm) {
        repository.update(id, change)?.let(::schedule)
    }

    private fun schedule(alarm: Alarm) {
        val intent = ringIntent(alarm.id)
        val time = alarm.nextRing(ZonedDateTime.now())
        if (time == null) {
            manager.cancel(intent)
            return
        }
        val show = PendingIntent.getActivity(
            context,
            0,
            ToolShortcuts.openIntent(context, Tool.QR_ALARM),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(time.toEpochMilli(), show), intent)
    }

    /** The same for every call with the same [id], so that a new time replaces the old one. */
    private fun ringIntent(id: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        id,
        Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
