package com.example.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AlertMode
import com.example.domain.model.JournalMood
import com.example.domain.model.RecurrenceType
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["dueAtMillis"]),
        Index(value = ["isCompleted"]),
    ],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dueAtMillis: Long,
    val endAtMillis: Long? = null,
    val priority: String = TaskPriority.NORMAL.name,
    val category: String = TaskCategory.PERSONAL.name,
    val colorHex: Long = TaskCategory.PERSONAL.defaultColorHex,
    val recurrenceType: String = RecurrenceType.NONE.name,
    val recurrenceWeekdaysMask: Int = 0, // Bitmask: Mon=1, Tue=2, Wed=4, Thu=8, Fri=16, Sat=32, Sun=64
    val recurrenceIntervalDays: Int = 1,
    val reminderOffsetsCsv: String = "0", // Minutes before due time e.g. "0,10,30"
    val alertMode: String = AlertMode.STANDARD_SOUND.name,
    val ringtoneUri: String? = null,
    val vibrateEnabled: Boolean = true,
    val vibratePattern: String = "GENTLE", // GENTLE, STRONG, HEARTBEAT
    val repeatUntilAck: Boolean = false,
    val isWakeUpAlarm: Boolean = false,
    val alertDurationSeconds: Int = 0, // 0 = global default, >0 = seconds, -1 = continuous until stopped
    val notes: String = "",
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun priorityEnum(): TaskPriority = runCatching { TaskPriority.valueOf(priority) }.getOrDefault(TaskPriority.NORMAL)
    fun categoryEnum(): TaskCategory = runCatching { TaskCategory.valueOf(category) }.getOrDefault(TaskCategory.PERSONAL)
    fun recurrenceEnum(): RecurrenceType = runCatching { RecurrenceType.valueOf(recurrenceType) }.getOrDefault(RecurrenceType.NONE)
    fun alertModeEnum(): AlertMode = runCatching { AlertMode.valueOf(alertMode) }.getOrDefault(AlertMode.STANDARD_SOUND)
    fun offsetMinutesList(): List<Int> = reminderOffsetsCsv
        .split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .distinct()
        .ifEmpty { listOf(0) }
}

@Serializable
@Entity(
    tableName = "alarm_instances",
    indices = [Index(value = ["taskId"]), Index(value = ["triggerAtMillis"])],
)
data class AlarmInstanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val requestCode: Int,
    val triggerAtMillis: Long,
    val offsetMinutes: Int = 0,
    val snoozeCount: Int = 0,
    val isAcknowledged: Boolean = false,
    val alertMode: String = AlertMode.STANDARD_SOUND.name,
    val isWakeUpAlarm: Boolean = false,
)

@Serializable
@Entity(
    tableName = "journals",
    indices = [Index(value = ["createdAtMillis"]), Index(value = ["yearMonthKey"]), Index(value = ["dateKey"])],
)
data class JournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val encryptedTitle: String,
    val encryptedBody: String,
    val encryptedNotes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val mood: String = JournalMood.CALM.name,
    val category: String = TaskCategory.PERSONAL.name,
    val yearMonthKey: String, // YYYY-MM
    val dateKey: String, // YYYY-MM-DD
)

@Serializable
@Entity(
    tableName = "attachments",
    indices = [Index(value = ["ownerType", "ownerId"])],
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: String, // "TASK" or "JOURNAL"
    val ownerId: Long,
    val displayName: String,
    val mimeType: String,
    val localPath: String,
    val sizeBytes: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "indexed_media",
    indices = [Index(value = ["uriOrPath"], unique = true)],
)
data class IndexedMediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceType: String, // "GALLERY", "VAULT", "SAF"
    val uriOrPath: String,
    val displayName: String,
    val mimeType: String,
    val labelsEn: String = "",
    val labelsAr: String = "",
    val ocrText: String = "",
    val dateAddedMillis: Long = System.currentTimeMillis(),
    val sizeBytes: Long = 0L,
)

@Serializable
@Entity(tableName = "local_models")
data class LocalModelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val sizeMb: Int,
    val minRamGb: Int,
    val localFilePath: String = "",
    val downloadUrl: String = "",
    val isInstalled: Boolean = false,
    val isCustomImported: Boolean = false,
    val installedAtMillis: Long? = null,
)

@Serializable
@Entity(tableName = "custom_sounds")
data class CustomSoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val uriOrPath: String,
    val mimeType: String,
    val scope: String = "GENERAL", // GENERAL, SPLASH, WELCOME, ALERT
    val durationMs: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
)
