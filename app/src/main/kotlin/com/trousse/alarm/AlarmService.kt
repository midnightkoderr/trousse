package com.trousse.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.trousse.TrousseApplication
import java.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/** Rings until the alarm is stopped, snoozed or times out, no matter which screen is open. */
class AlarmService : Service() {
    private val app get() = application as TrousseApplication
    private val notifications by lazy { AlarmNotifications(this) }
    private val scope = MainScope()
    private var job: Job? = null

    /** Alarms whose time came while another one was ringing. Each one needs its own code. */
    private val waiting = ArrayDeque<Int>()
    private lateinit var wakeLock: PowerManager.WakeLock

    override fun onCreate() {
        super.onCreate()
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "trousse:alarm")
            .apply { setReferenceCounted(false) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val current = currentAlarm.value
        val id = intent?.getIntExtra(EXTRA_ID, 0) ?: 0
        when (intent?.action) {
            ACTION_RING -> {
                if (current == null) {
                    ring(id)
                } else {
                    if (id != current.id && id !in waiting) waiting += id
                    // Android demands this for every start
                    showNotification(current.id, current)
                }
            }
            // A late second tap must not reach the next alarm
            ACTION_STOP -> if (current == null || current.id == id) finish()
            ACTION_SNOOZE -> {
                if (current != null && current.id == id && current.snoozesLeft > 0) {
                    app.scope.launch { app.alarms.snooze(id) }
                    finish()
                }
            }
        }
        // If Android has to stop the app, the alarm rings again after that
        return START_REDELIVER_INTENT
    }

    private fun ring(id: Int) {
        val now = Instant.now()
        // Only takes a moment, and the scanner needs to know the alarm as soon as the notification opens it
        val alarm = runBlocking { app.alarms.find(id) }?.rung(now)
        currentAlarm.value = alarm
        showNotification(id, alarm)
        if (alarm == null) {
            finish()
            return
        }
        app.scope.launch { app.alarms.onRing(id, now) }

        val timeout = alarm.timeoutMinutes * 60_000L
        wakeLock.acquire(timeout + 10_000)
        job = scope.launch {
            launch { playSound(this@AlarmService, alarm) }
            if (alarm.vibrate) launch { vibrate(this@AlarmService) }
            delay(timeout)
            notifications.showMissed(alarm)
            finish()
        }
    }

    private fun showNotification(id: Int, alarm: Alarm?) {
        ServiceCompat.startForeground(
            this,
            notifications.ringingId(id),
            notifications.ringing(alarm),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED,
        )
    }

    /** Silences the current alarm, and goes on with the next one if there is any. */
    private fun finish() {
        job?.cancel()
        job = null
        val next = waiting.removeFirstOrNull()
        if (next != null) {
            ring(next)
            return
        }
        currentAlarm.value = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        currentAlarm.value = null
        wakeLock.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val ACTION_RING = "com.trousse.action.RING"
        private const val ACTION_STOP = "com.trousse.action.STOP"
        private const val ACTION_SNOOZE = "com.trousse.action.SNOOZE"
        private const val EXTRA_ID = "id"

        private val currentAlarm = MutableStateFlow<Alarm?>(null)

        /** The alarm that rings right now, or null. */
        val ringing: StateFlow<Alarm?> = currentAlarm.asStateFlow()

        fun ringIntent(context: Context, id: Int): Intent = intent(context, ACTION_RING, id)

        /** Only call this after the user scanned the code or typed the emergency phrase. */
        fun stop(context: Context, id: Int) {
            context.startService(intent(context, ACTION_STOP, id))
        }

        fun snooze(context: Context, id: Int) {
            context.startService(intent(context, ACTION_SNOOZE, id))
        }

        private fun intent(context: Context, action: String, id: Int) =
            Intent(context, AlarmService::class.java).setAction(action).putExtra(EXTRA_ID, id)
    }
}
