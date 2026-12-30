package com.trousse.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import com.trousse.R
import com.trousse.tools.Tool
import com.trousse.tools.ToolShortcuts
import com.trousse.ui.alarm.AlarmActivity
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** The notifications of ringing and missed alarms. */
class AlarmNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    val areEnabled: Boolean get() = manager.areNotificationsEnabled()

    /** Whether a ringing alarm may open its scanner over the lock screen. */
    val canFillScreen: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || manager.canUseFullScreenIntent()

    /** Each alarm needs its own id, because Android only opens the scanner for new notifications. */
    fun ringingId(alarmId: Int): Int = 2 * alarmId + 1

    /** Opens the scanner. [alarm] is null in the rare case that it was deleted just before it rings. */
    fun ringing(alarm: Alarm?): Notification {
        val scanner = PendingIntent.getActivity(
            context,
            0,
            Intent(context, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        // The service plays the sound, so the channel is silent
        return builder(RINGING_CHANNEL, R.string.alarm_channel_ringing, NotificationManager.IMPORTANCE_HIGH, alarm)
            .setContentText(context.getString(R.string.alarm_ringing_text))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(scanner)
            .setFullScreenIntent(scanner, true)
            .build()
    }

    /** Says that nobody stopped [alarm]. */
    fun showMissed(alarm: Alarm) {
        val open = PendingIntent.getActivity(
            context,
            0,
            ToolShortcuts.openIntent(context, Tool.QR_ALARM),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification =
            builder(MISSED_CHANNEL, R.string.alarm_channel_missed, NotificationManager.IMPORTANCE_DEFAULT, alarm)
                .setContentText(context.getString(R.string.alarm_missed_text, alarm.timeoutMinutes))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        // Without the permission, Android drops this silently
        manager.notify(2 * alarm.id, notification)
    }

    private fun builder(channel: String, channelName: Int, importance: Int, alarm: Alarm?): NotificationCompat.Builder {
        manager.createNotificationChannel(
            NotificationChannel(channel, context.getString(channelName), importance).apply {
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        val name = alarm?.label?.ifBlank { null } ?: context.getString(R.string.alarm)
        val title = if (alarm == null) name else "${formatTime(context, alarm.time)} $name"
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_qr_alarm)
            .setContentTitle(title)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
    }

    private companion object {
        const val RINGING_CHANNEL = "alarm_ringing"
        const val MISSED_CHANNEL = "alarm_missed"
    }
}

/** Follows the 12 or 24 hour setting of the device. */
fun formatTime(context: Context, time: LocalTime): String =
    time.format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"))
