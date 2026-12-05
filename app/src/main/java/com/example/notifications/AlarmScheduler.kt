package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.db.AlarmDao
import com.example.data.local.db.AlarmInstanceEntity
import com.example.data.local.db.TaskDao
import com.example.data.local.db.TaskEntity
import com.example.data.repository.ReminderSchedulingGateway

class AlarmScheduler(
    private val context: Context,
    private val taskDao: TaskDao,
    private val alarmDao: AlarmDao,
) : ReminderSchedulingGateway {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override suspend fun scheduleForTask(task: TaskEntity) {
        cancelForTask(task.id)
        if (task.isCompleted) return

        val now = System.currentTimeMillis()
        val offsets = task.offsetMinutesList()
        offsets.forEachIndexed { idx, offsetMin ->
            val triggerAt = task.dueAtMillis - (offsetMin * 60_000L)
            if (triggerAt > now - 15_000L) {
                val safeTrigger = triggerAt.coerceAtLeast(now + 1_500L)
                val reqCode = computeRequestCode(task.id, offsetMin, idx)
                val instance = AlarmInstanceEntity(
                    taskId = task.id,
                    requestCode = reqCode,
                    triggerAtMillis = safeTrigger,
                    offsetMinutes = offsetMin,
                    snoozeCount = 0,
                    isAcknowledged = false,
                    alertMode = task.alertMode,
                    isWakeUpAlarm = task.isWakeUpAlarm,
                )
                val alarmId = alarmDao.insertAlarm(instance)
                scheduleExactOrInexact(
                    alarmId = alarmId,
                    taskId = task.id,
                    requestCode = reqCode,
                    triggerAtMillis = safeTrigger,
                    isWakeUpAlarm = task.isWakeUpAlarm,
                )
            }
        }
    }

    suspend fun scheduleSnooze(task: TaskEntity, snoozeMinutes: Int) {
        val now = System.currentTimeMillis()
        val triggerAt = now + snoozeMinutes * 60_000L
        val reqCode = computeRequestCode(task.id, snoozeMinutes, 99)
        val instance = AlarmInstanceEntity(
            taskId = task.id,
            requestCode = reqCode,
            triggerAtMillis = triggerAt,
            offsetMinutes = 0,
            snoozeCount = 1,
            isAcknowledged = false,
            alertMode = task.alertMode,
            isWakeUpAlarm = task.isWakeUpAlarm,
        )
        val alarmId = alarmDao.insertAlarm(instance)
        scheduleExactOrInexact(
            alarmId = alarmId,
            taskId = task.id,
            requestCode = reqCode,
            triggerAtMillis = triggerAt,
            isWakeUpAlarm = task.isWakeUpAlarm,
        )
    }

    override suspend fun cancelForTask(taskId: Long) {
        val existing = alarmDao.getAlarmsForTask(taskId)
        existing.forEach { alarm ->
            val intent = buildAlarmIntent(alarm.id, alarm.taskId)
            val pi = PendingIntent.getBroadcast(
                context,
                alarm.requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
        alarmDao.deleteAlarmsForTask(taskId)
    }

    suspend fun rescheduleAllPending() {
        val tasks = taskDao.getAllTasksSync().filter { !it.isCompleted }
        val now = System.currentTimeMillis()
        tasks.forEach { task ->
            val hasFutureOffset = task.offsetMinutesList().any { offset ->
                (task.dueAtMillis - offset * 60_000L) > now - 15_000L
            }
            if (hasFutureOffset) {
                scheduleForTask(task)
            }
        }
        // Also restore explicit snooze alarms that are still pending
        val pendingAlarms = alarmDao.getPendingAlarmsSync()
        pendingAlarms.filter { it.snoozeCount > 0 && it.triggerAtMillis > now }.forEach { alarm ->
            scheduleExactOrInexact(
                alarmId = alarm.id,
                taskId = alarm.taskId,
                requestCode = alarm.requestCode,
                triggerAtMillis = alarm.triggerAtMillis,
                isWakeUpAlarm = alarm.isWakeUpAlarm,
            )
        }
    }

    private fun scheduleExactOrInexact(
        alarmId: Long,
        taskId: Long,
        requestCode: Int,
        triggerAtMillis: Long,
        isWakeUpAlarm: Boolean,
    ) {
        val intent = buildAlarmIntent(alarmId, taskId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (canScheduleExactAlarms()) {
            if (isWakeUpAlarm) {
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, pendingIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    private fun buildAlarmIntent(alarmId: Long, taskId: Long): Intent {
        return Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_FIRE_TASK_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_TASK_ID, taskId)
        }
    }

    companion object {
        const val ACTION_FIRE_TASK_ALARM = "com.aistudio.yawmi.ACTION_FIRE_TASK_ALARM"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_TASK_ID = "extra_task_id"

        fun computeRequestCode(taskId: Long, offsetMin: Int, saltIdx: Int): Int {
            return ((taskId * 1009L + offsetMin * 37L + saltIdx) and 0x7FFFFFFFL).toInt()
        }
    }
}
