package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.R

object NotificationChannels {
    const val CHANNEL_TASKS = "yawmi_tasks_channel"
    const val CHANNEL_ALARMS = "yawmi_alarms_channel"
    const val CHANNEL_DAILY = "yawmi_daily_channel"
    const val CHANNEL_DOWNLOADS = "yawmi_downloads_channel"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val tasksChannel = NotificationChannel(
            CHANNEL_TASKS,
            context.getString(R.string.notif_channel_tasks_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_tasks_desc)
            enableVibration(true)
            enableLights(true)
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmsChannel = NotificationChannel(
            CHANNEL_ALARMS,
            context.getString(R.string.notif_channel_alarms_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_alarms_desc)
            enableVibration(true)
            enableLights(true)
            setBypassDnd(true)
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
        }

        val dailyChannel = NotificationChannel(
            CHANNEL_DAILY,
            context.getString(R.string.notif_channel_daily_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notif_channel_daily_desc)
        }

        val downloadsChannel = NotificationChannel(
            CHANNEL_DOWNLOADS,
            context.getString(R.string.notif_channel_downloads_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notif_channel_downloads_desc)
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannels(listOf(tasksChannel, alarmsChannel, dailyChannel, downloadsChannel))
    }
}
