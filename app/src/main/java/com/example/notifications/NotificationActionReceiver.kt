package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.db.YawmiDatabase
import com.example.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L)
                if (taskId <= 0L) return@launch

                // Stop any active voice/alarm playback immediately
                runCatching {
                    context.startService(
                        Intent(context, AlertVoiceAlarmService::class.java).apply {
                            action = AlertVoiceAlarmService.ACTION_STOP_ALERT
                        }
                    )
                }

                NotificationManagerCompat.from(context).cancel(taskId.toInt())

                val db = YawmiDatabase.getInstance(context)
                val scheduler = AlarmScheduler(context, db.taskDao(), db.alarmDao())
                val repo = TaskRepository(db.taskDao(), db.attachmentDao(), scheduler)
                val task = repo.getTaskById(taskId) ?: return@launch

                when (intent.action) {
                    ACTION_COMPLETE_TASK -> {
                        repo.toggleTaskCompleted(task, true)
                    }
                    ACTION_SNOOZE_TASK -> {
                        val minutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 10)
                        scheduler.scheduleSnooze(task, minutes)
                    }
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE_TASK = "com.aistudio.yawmi.ACTION_COMPLETE_TASK"
        const val ACTION_SNOOZE_TASK = "com.aistudio.yawmi.ACTION_SNOOZE_TASK"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    }
}
