package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, dueAtMillis ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY dueAtMillis ASC")
    suspend fun getAllTasksSync(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarm_instances WHERE isAcknowledged = 0 ORDER BY triggerAtMillis ASC")
    fun observePendingAlarms(): Flow<List<AlarmInstanceEntity>>

    @Query("SELECT * FROM alarm_instances WHERE isAcknowledged = 0 ORDER BY triggerAtMillis ASC")
    suspend fun getPendingAlarmsSync(): List<AlarmInstanceEntity>

    @Query("SELECT * FROM alarm_instances WHERE taskId = :taskId")
    suspend fun getAlarmsForTask(taskId: Long): List<AlarmInstanceEntity>

    @Query("SELECT * FROM alarm_instances WHERE id = :alarmId LIMIT 1")
    suspend fun getAlarmById(alarmId: Long): AlarmInstanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmInstanceEntity): Long

    @Query("UPDATE alarm_instances SET isAcknowledged = 1 WHERE taskId = :taskId")
    suspend fun acknowledgeTaskAlarms(taskId: Long)

    @Query("UPDATE alarm_instances SET isAcknowledged = 1 WHERE id = :alarmId")
    suspend fun acknowledgeAlarm(alarmId: Long)

    @Query("DELETE FROM alarm_instances WHERE taskId = :taskId")
    suspend fun deleteAlarmsForTask(taskId: Long)

    @Query("DELETE FROM alarm_instances")
    suspend fun deleteAll()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journals ORDER BY createdAtMillis DESC")
    fun observeAllJournals(): Flow<List<JournalEntity>>

    @Query("SELECT * FROM journals ORDER BY createdAtMillis DESC")
    suspend fun getAllJournalsSync(): List<JournalEntity>

    @Query("SELECT * FROM journals WHERE id = :id LIMIT 1")
    suspend fun getJournalById(id: Long): JournalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournal(journal: JournalEntity): Long

    @Update
    suspend fun updateJournal(journal: JournalEntity)

    @Query("DELETE FROM journals WHERE id = :id")
    suspend fun deleteJournalById(id: Long)

    @Query("DELETE FROM journals")
    suspend fun deleteAll()
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments ORDER BY createdAtMillis DESC")
    fun observeAllAttachments(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId ORDER BY createdAtMillis DESC")
    fun observeAttachmentsForOwner(ownerType: String, ownerId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun getAttachmentsForOwnerSync(ownerType: String, ownerId: Long): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun deleteForOwner(ownerType: String, ownerId: Long)

    @Query("DELETE FROM attachments")
    suspend fun deleteAll()
}

@Dao
interface IndexedMediaDao {
    @Query("SELECT * FROM indexed_media ORDER BY dateAddedMillis DESC")
    fun observeAllMedia(): Flow<List<IndexedMediaEntity>>

    @Query("SELECT * FROM indexed_media ORDER BY dateAddedMillis DESC")
    suspend fun getAllMediaSync(): List<IndexedMediaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedia(item: IndexedMediaEntity): Long

    @Query("SELECT COUNT(*) FROM indexed_media")
    suspend fun countMedia(): Int

    @Query("DELETE FROM indexed_media")
    suspend fun deleteAll()
}

@Dao
interface LocalModelDao {
    @Query("SELECT * FROM local_models ORDER BY sizeMb ASC")
    fun observeModels(): Flow<List<LocalModelEntity>>

    @Query("SELECT * FROM local_models")
    suspend fun getModelsSync(): List<LocalModelEntity>

    @Query("SELECT * FROM local_models WHERE id = :id LIMIT 1")
    suspend fun getModelById(id: String): LocalModelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModels(models: List<LocalModelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModel(model: LocalModelEntity)

    @Query("DELETE FROM local_models WHERE id = :id")
    suspend fun deleteModelById(id: String)

    @Query("DELETE FROM local_models WHERE id = :id AND isCustomImported = 1")
    suspend fun deleteCustomModel(id: String)
}

@Dao
interface CustomSoundDao {
    @Query("SELECT * FROM custom_sounds ORDER BY createdAtMillis DESC")
    fun observeAllSounds(): Flow<List<CustomSoundEntity>>

    @Query("SELECT * FROM custom_sounds ORDER BY createdAtMillis DESC")
    suspend fun getAllSoundsSync(): List<CustomSoundEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSound(sound: CustomSoundEntity): Long

    @Query("DELETE FROM custom_sounds WHERE id = :id")
    suspend fun deleteSoundById(id: Long)

    @Query("DELETE FROM custom_sounds")
    suspend fun deleteAll()
}
