package com.trousse.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.trousse.TrousseApplication
import kotlinx.coroutines.launch

/** Starts the ringing at the time of an alarm. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // The device may fall asleep again as soon as this returns, so stay awake until the service has started
        context.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "trousse:alarm-start")
            .acquire(START_MILLIS)
        context.startForegroundService(AlarmService.ringIntent(context, intent.getIntExtra(EXTRA_ID, 0)))
    }

    companion object {
        const val EXTRA_ID = "id"
        private const val START_MILLIS = 10_000L
    }
}

/** Schedules all alarms again after a restart, an update, or a change of the clock. */
class ScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val application = context.applicationContext as TrousseApplication
        val result = goAsync()
        application.scope.launch {
            try {
                application.alarms.scheduleAll()
            } finally {
                result.finish()
            }
        }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
