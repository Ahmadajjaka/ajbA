package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ai.HumanizedReminderEngine
import com.example.audio.YawmiSoundEngine
import com.example.core.i18n.AppLanguage
import com.example.data.local.db.YawmiDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.prefs.UserPrefsState
import com.example.domain.model.AlertMode
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationChannels.ensureCreated(context)
                val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L)
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
                if (taskId <= 0L) return@launch

                val db = YawmiDatabase.getInstance(context)
                val task = db.taskDao().getTaskById(taskId) ?: return@launch
                if (task.isCompleted) return@launch

                val alarmEntity = if (alarmId > 0L) db.alarmDao().getAlarmById(alarmId) else null
                val priorCount = db.alarmDao().getAlarmsForTask(taskId).count { it.isAcknowledged }
                if (alarmId > 0L) {
                    db.alarmDao().acknowledgeAlarm(alarmId)
                }

                val prefs = UserPreferencesRepository(context).currentPrefs()
                val reminderEngine = HumanizedReminderEngine()
                val offsetMin = alarmEntity?.offsetMinutes ?: 0
                val humanized = reminderEngine.buildReminderMessage(
                    task = task,
                    offsetMinutes = offsetMin,
                    priorReminderCount = priorCount,
                    language = prefs.language,
                    speechStyle = prefs.speechStyle,
                    nowMillis = System.currentTimeMillis(),
                )

                val inQuietHours = isInsideQuietHours(prefs)
                if (inQuietHours && !(task.isWakeUpAlarm && prefs.allowWakeupInQuietHours)) {
                    postTaskNotification(
                        context = context,
                        taskId = task.id,
                        humanizedTitle = humanized.title,
                        humanizedBody = humanized.notificationBody,
                        taskDescription = task.description,
                        prefs = prefs,
                        silent = true,
                    )
                    return@launch
                }

                postTaskNotification(
                    context = context,
                    taskId = task.id,
                    humanizedTitle = humanized.title,
                    humanizedBody = humanized.notificationBody,
                    taskDescription = task.description,
                    prefs = prefs,
                    silent = false,
                )

                val soundEngine = YawmiSoundEngine(context, db.customSoundDao())
                val categoryRef = prefs.categorySoundMap[task.category]
                val resolvedRingtoneUri = if (!task.ringtoneUri.isNullOrBlank()) {
                    task.ringtoneUri
                } else {
                    soundEngine.resolveAlertUri(categoryRef, prefs.defaultAlertSoundPreset).toString()
                }

                val spokenText = if (prefs.notificationPrivacyMode) {
                    if (prefs.language == AppLanguage.AR) "لديك تذكير مهم في تطبيق يومي" else "You have an important reminder in YAWMI"
                } else {
                    humanized.spokenScript
                }

                val notifTitle = if (prefs.notificationPrivacyMode) {
                    context.getString(R.string.notif_private_title)
                } else {
                    humanized.title
                }
                val notifBody = if (prefs.notificationPrivacyMode) {
                    context.getString(R.string.notif_private_body)
                } else {
                    humanized.notificationBody
                }

                val effectiveDurationSec = when {
                    task.alertDurationSeconds != 0 -> task.alertDurationSeconds
                    task.repeatUntilAck -> -1
                    else -> prefs.defaultAlertDurationSeconds
                }

                // Trigger foreground phone-style alarm / voice / music service for all active reminders
                val svcIntent = Intent(context, AlertVoiceAlarmService::class.java).apply {
                    putExtra(AlertVoiceAlarmService.EXTRA_TASK_ID, task.id)
                    putExtra(AlertVoiceAlarmService.EXTRA_TITLE, notifTitle)
                    putExtra(AlertVoiceAlarmService.EXTRA_BODY, notifBody)
                    putExtra(AlertVoiceAlarmService.EXTRA_SPOKEN_TEXT, spokenText)
                    putExtra(AlertVoiceAlarmService.EXTRA_ALERT_MODE, task.alertMode)
                    putExtra(AlertVoiceAlarmService.EXTRA_RINGTONE_URI, resolvedRingtoneUri)
                    putExtra(AlertVoiceAlarmService.EXTRA_VIBRATE, task.vibrateEnabled && prefs.defaultVibrateEnabled)
                    putExtra(AlertVoiceAlarmService.EXTRA_REPEAT_UNTIL_ACK, task.repeatUntilAck)
                    putExtra(AlertVoiceAlarmService.EXTRA_IS_WAKE_UP, task.isWakeUpAlarm)
                    putExtra(AlertVoiceAlarmService.EXTRA_ALERT_DURATION_SEC, effectiveDurationSec)
                    putExtra(AlertVoiceAlarmService.EXTRA_ALERT_VOLUME, prefs.alertVolume)
                    putExtra(AlertVoiceAlarmService.EXTRA_VOICE_VOLUME, prefs.aiVoiceVolume)
                    putExtra(AlertVoiceAlarmService.EXTRA_VOICE_RATE, prefs.voiceRate)
                    putExtra(AlertVoiceAlarmService.EXTRA_VOICE_PITCH, prefs.voicePitch)
                    putExtra(AlertVoiceAlarmService.EXTRA_VOICE_PRESET, prefs.voiceProfilePreset.name)
                    putExtra(AlertVoiceAlarmService.EXTRA_VOICE_NAME, prefs.selectedTtsVoiceName)
                }
                runCatching { ContextCompat.startForegroundService(context, svcIntent) }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private fun postTaskNotification(
        context: Context,
        taskId: Long,
        humanizedTitle: String,
        humanizedBody: String,
        taskDescription: String,
        prefs: UserPrefsState,
        silent: Boolean,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val title = if (prefs.notificationPrivacyMode) {
            context.getString(R.string.notif_private_title)
        } else {
            humanizedTitle
        }

        val body = if (prefs.notificationPrivacyMode) {
            context.getString(R.string.notif_private_body)
        } else if (taskDescription.isNotBlank()) {
            "$humanizedBody — $taskDescription"
        } else {
            humanizedBody
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
        }
        val openPi = PendingIntent.getActivity(
            context,
            taskId.toInt() + 1000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val completeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_COMPLETE_TASK
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
        }
        val completePi = PendingIntent.getBroadcast(
            context,
            taskId.toInt() + 2000,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SNOOZE_TASK
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
            putExtra(NotificationActionReceiver.EXTRA_SNOOZE_MINUTES, 10)
        }
        val snoozePi = PendingIntent.getBroadcast(
            context,
            taskId.toInt() + 3000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val channel = if (silent) NotificationChannels.CHANNEL_DAILY else NotificationChannels.CHANNEL_TASKS
        val notif = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (silent) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setSilent(silent)
            .setContentIntent(openPi)
            .addAction(0, context.getString(R.string.notif_action_complete), completePi)
            .addAction(0, context.getString(R.string.notif_action_snooze), snoozePi)
            .addAction(0, context.getString(R.string.notif_action_open), openPi)
            .build()

        NotificationManagerCompat.from(context).notify(taskId.toInt(), notif)
    }

    companion object {
        fun isInsideQuietHours(prefs: UserPrefsState, nowCalendar: Calendar = Calendar.getInstance()): Boolean {
            if (!prefs.quietHoursEnabled) return false
            val nowMinutes = nowCalendar.get(Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(Calendar.MINUTE)
            val start = prefs.quietStartHour * 60 + prefs.quietStartMinute
            val end = prefs.quietEndHour * 60 + prefs.quietEndMinute
            return if (start <= end) {
                nowMinutes in start until end
            } else {
                nowMinutes >= start || nowMinutes < end
            }
        }
    }
}
