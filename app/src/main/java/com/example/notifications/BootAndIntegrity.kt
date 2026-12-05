package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.util.DateUtils
import com.example.data.local.db.YawmiDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.domain.model.TimezoneRule
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAndTimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationChannels.ensureCreated(context)
                val db = YawmiDatabase.getInstance(context)
                val prefsRepo = UserPreferencesRepository(context)
                val prefs = prefsRepo.currentPrefs()
                val currentZoneId = TimeZone.getDefault().id

                if (prefs.lastKnownZoneId.isNotBlank() && prefs.lastKnownZoneId != currentZoneId) {
                    if (prefs.timezoneRule == TimezoneRule.KEEP_LOCAL_WALL_TIME) {
                        val activeTasks = db.taskDao().getAllTasksSync().filter { !it.isCompleted }
                        activeTasks.forEach { task ->
                            val shiftedDue = DateUtils.shiftMillisForTimezoneDelta(
                                originalMillis = task.dueAtMillis,
                                previousZoneId = prefs.lastKnownZoneId,
                                newZoneId = currentZoneId,
                            )
                            val shiftedEnd = task.endAtMillis?.let { end ->
                                DateUtils.shiftMillisForTimezoneDelta(
                                    originalMillis = end,
                                    previousZoneId = prefs.lastKnownZoneId,
                                    newZoneId = currentZoneId,
                                )
                            }
                            if (shiftedDue != task.dueAtMillis || shiftedEnd != task.endAtMillis) {
                                db.taskDao().updateTask(
                                    task.copy(
                                        dueAtMillis = shiftedDue,
                                        endAtMillis = shiftedEnd,
                                        updatedAtMillis = System.currentTimeMillis(),
                                    )
                                )
                            }
                        }
                    }
                    prefsRepo.updateLastKnownZoneId(currentZoneId)
                }

                val scheduler = AlarmScheduler(context, db.taskDao(), db.alarmDao())
                scheduler.rescheduleAllPending()
                ReminderIntegrityWorker.enqueuePeriodic(context)
            } finally {
                pendingResult?.finish()
            }
        }
    }
}

class ReminderIntegrityWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            NotificationChannels.ensureCreated(applicationContext)
            val db = YawmiDatabase.getInstance(applicationContext)
            val scheduler = AlarmScheduler(applicationContext, db.taskDao(), db.alarmDao())
            scheduler.rescheduleAllPending()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "yawmi_reminder_integrity_work"

        fun enqueuePeriodic(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<ReminderIntegrityWorker>(
                    12,
                    TimeUnit.HOURS,
                ).build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request,
                )
            }
        }
    }
}
