package com.example.data.repository

import com.example.core.security.CryptoCipher
import com.example.core.util.DateUtils
import com.example.data.local.db.AttachmentDao
import com.example.data.local.db.AttachmentEntity
import com.example.data.local.db.JournalDao
import com.example.data.local.db.JournalEntity
import com.example.data.local.db.TaskDao
import com.example.data.local.db.TaskEntity
import com.example.domain.model.JournalMood
import com.example.domain.model.RecurrenceType
import com.example.domain.model.TaskCategory
import java.util.Calendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class DecryptedJournal(
    val id: Long = 0,
    val title: String,
    val body: String,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val mood: JournalMood = JournalMood.CALM,
    val category: TaskCategory = TaskCategory.PERSONAL,
    val yearMonthKey: String = DateUtils.yearMonthKey(System.currentTimeMillis()),
    val dateKey: String = DateUtils.dateKey(System.currentTimeMillis()),
)

interface ReminderSchedulingGateway {
    suspend fun scheduleForTask(task: TaskEntity)
    suspend fun cancelForTask(taskId: Long)
}

class TaskRepository(
    private val taskDao: TaskDao,
    private val attachmentDao: AttachmentDao,
    private val schedulerGateway: ReminderSchedulingGateway? = null,
) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    suspend fun getAllTasksSync(): List<TaskEntity> = taskDao.getAllTasksSync()

    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun saveTask(task: TaskEntity): Long {
        val normalized = task.copy(updatedAtMillis = System.currentTimeMillis())
        val id = if (normalized.id == 0L) {
            taskDao.insertTask(normalized)
        } else {
            taskDao.updateTask(normalized)
            normalized.id
        }
        val persisted = normalized.copy(id = id)
        if (persisted.isCompleted) {
            schedulerGateway?.cancelForTask(id)
        } else {
            schedulerGateway?.scheduleForTask(persisted)
        }
        return id
    }

    suspend fun toggleTaskCompleted(task: TaskEntity, completed: Boolean): TaskEntity? {
        val now = System.currentTimeMillis()
        val updated = task.copy(
            isCompleted = completed,
            completedAtMillis = if (completed) now else null,
            updatedAtMillis = now,
        )
        taskDao.updateTask(updated)
        if (completed) {
            schedulerGateway?.cancelForTask(task.id)
            // Automatically spawn next occurrence if recurring
            val recurrence = task.recurrenceEnum()
            if (recurrence != RecurrenceType.NONE) {
                val nextDue = computeNextOccurrenceMillis(task)
                if (nextDue > task.dueAtMillis) {
                    val duration = task.endAtMillis?.let { (it - task.dueAtMillis).coerceAtLeast(0L) }
                    val nextTask = task.copy(
                        id = 0,
                        dueAtMillis = nextDue,
                        endAtMillis = duration?.let { nextDue + it },
                        isCompleted = false,
                        completedAtMillis = null,
                        createdAtMillis = now,
                        updatedAtMillis = now,
                    )
                    val nextId = taskDao.insertTask(nextTask)
                    val savedNext = nextTask.copy(id = nextId)
                    schedulerGateway?.scheduleForTask(savedNext)
                    return savedNext
                }
            }
        } else {
            schedulerGateway?.scheduleForTask(updated)
        }
        return null
    }

    suspend fun rescheduleTask(task: TaskEntity, newDueMillis: Long) {
        val duration = task.endAtMillis?.let { (it - task.dueAtMillis).coerceAtLeast(0L) }
        val updated = task.copy(
            dueAtMillis = newDueMillis,
            endAtMillis = duration?.let { newDueMillis + it },
            isCompleted = false,
            completedAtMillis = null,
            updatedAtMillis = System.currentTimeMillis(),
        )
        taskDao.updateTask(updated)
        schedulerGateway?.scheduleForTask(updated)
    }

    suspend fun deleteTask(taskId: Long) {
        schedulerGateway?.cancelForTask(taskId)
        attachmentDao.deleteForOwner("TASK", taskId)
        taskDao.deleteTaskById(taskId)
    }

    fun observeAttachments(taskId: Long): Flow<List<AttachmentEntity>> =
        attachmentDao.observeAttachmentsForOwner("TASK", taskId)

    companion object {
        fun computeNextOccurrenceMillis(task: TaskEntity): Long {
            val cal = Calendar.getInstance().apply { timeInMillis = task.dueAtMillis }
            val recurrence = task.recurrenceEnum()
            when (recurrence) {
                RecurrenceType.NONE -> return task.dueAtMillis
                RecurrenceType.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
                RecurrenceType.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                RecurrenceType.MONTHLY -> cal.add(Calendar.MONTH, 1)
                RecurrenceType.YEARLY -> cal.add(Calendar.YEAR, 1)
                RecurrenceType.CUSTOM_DAYS -> cal.add(
                    Calendar.DAY_OF_YEAR,
                    task.recurrenceIntervalDays.coerceAtLeast(1),
                )
                RecurrenceType.SPECIFIC_WEEKDAYS -> {
                    val mask = task.recurrenceWeekdaysMask
                    if (mask == 0) {
                        cal.add(Calendar.DAY_OF_YEAR, 1)
                    } else {
                        for (offset in 1..7) {
                            cal.add(Calendar.DAY_OF_YEAR, 1)
                            val bit = calendarDayToBit(cal.get(Calendar.DAY_OF_WEEK))
                            if ((mask and bit) != 0) break
                        }
                    }
                }
            }
            return cal.timeInMillis
        }

        private fun calendarDayToBit(dayOfWeek: Int): Int = when (dayOfWeek) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 8
            Calendar.FRIDAY -> 16
            Calendar.SATURDAY -> 32
            Calendar.SUNDAY -> 64
            else -> 1
        }
    }
}

class JournalRepository(
    private val journalDao: JournalDao,
    private val attachmentDao: AttachmentDao,
    private val crypto: CryptoCipher,
) {
    val allJournals: Flow<List<DecryptedJournal>> = journalDao.observeAllJournals().map { list ->
        list.map { decryptEntity(it) }
    }

    suspend fun getAllJournalsSync(): List<DecryptedJournal> =
        journalDao.getAllJournalsSync().map { decryptEntity(it) }

    suspend fun saveJournal(journal: DecryptedJournal): Long {
        val now = System.currentTimeMillis()
        val created = if (journal.id == 0L) now else journal.createdAtMillis
        val entity = JournalEntity(
            id = journal.id,
            encryptedTitle = crypto.encrypt(journal.title),
            encryptedBody = crypto.encrypt(journal.body),
            encryptedNotes = crypto.encrypt(journal.notes),
            createdAtMillis = created,
            updatedAtMillis = now,
            mood = journal.mood.name,
            category = journal.category.name,
            yearMonthKey = DateUtils.yearMonthKey(created),
            dateKey = DateUtils.dateKey(created),
        )
        return if (entity.id == 0L) {
            journalDao.insertJournal(entity)
        } else {
            journalDao.updateJournal(entity)
            entity.id
        }
    }

    suspend fun deleteJournal(id: Long) {
        attachmentDao.deleteForOwner("JOURNAL", id)
        journalDao.deleteJournalById(id)
    }

    private fun decryptEntity(entity: JournalEntity): DecryptedJournal = DecryptedJournal(
        id = entity.id,
        title = crypto.decrypt(entity.encryptedTitle),
        body = crypto.decrypt(entity.encryptedBody),
        notes = crypto.decrypt(entity.encryptedNotes),
        createdAtMillis = entity.createdAtMillis,
        updatedAtMillis = entity.updatedAtMillis,
        mood = runCatching { JournalMood.valueOf(entity.mood) }.getOrDefault(JournalMood.CALM),
        category = runCatching { TaskCategory.valueOf(entity.category) }.getOrDefault(TaskCategory.PERSONAL),
        yearMonthKey = entity.yearMonthKey,
        dateKey = entity.dateKey,
    )
}
