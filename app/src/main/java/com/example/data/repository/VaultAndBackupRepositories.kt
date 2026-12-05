package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.security.KeystoreCryptoManager
import com.example.data.local.db.AttachmentDao
import com.example.data.local.db.AttachmentEntity
import com.example.data.local.db.IndexedMediaDao
import com.example.data.local.db.IndexedMediaEntity
import com.example.data.local.db.TaskEntity
import com.example.data.local.db.YawmiDatabase
import com.example.domain.model.JournalMood
import com.example.domain.model.TaskCategory
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class VaultFileRepository(
    private val context: Context,
    private val attachmentDao: AttachmentDao,
    private val indexedMediaDao: IndexedMediaDao,
) {
    private val vaultDir: File by lazy {
        File(context.filesDir, "vault").apply { if (!exists()) mkdirs() }
    }

    val allAttachments: Flow<List<AttachmentEntity>> = attachmentDao.observeAllAttachments()

    suspend fun saveUriToVaultAndIndex(
        uri: Uri,
        ownerType: String,
        ownerId: Long,
        onIndexImage: (suspend (File, String, String) -> IndexedMediaEntity)? = null,
    ): AttachmentEntity? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val displayName = resolveDisplayName(uri) ?: "file_${System.currentTimeMillis()}"
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"
        val ext = displayName.substringAfterLast('.', "")
        val targetName = if (ext.isNotBlank()) "${UUID.randomUUID()}.$ext" else UUID.randomUUID().toString()
        val destFile = File(vaultDir, targetName)

        val copied = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false
        }.getOrDefault(false)

        if (!copied || !destFile.exists()) return@withContext null

        val entity = AttachmentEntity(
            ownerType = ownerType,
            ownerId = ownerId,
            displayName = displayName,
            mimeType = mimeType,
            localPath = destFile.absolutePath,
            sizeBytes = destFile.length(),
        )
        val id = attachmentDao.insertAttachment(entity)

        if (onIndexImage != null) {
            val indexed = onIndexImage(destFile, displayName, mimeType)
            indexedMediaDao.upsertMedia(indexed)
        } else {
            indexedMediaDao.upsertMedia(
                IndexedMediaEntity(
                    sourceType = "VAULT",
                    uriOrPath = destFile.absolutePath,
                    displayName = displayName,
                    mimeType = mimeType,
                    labelsEn = displayName.lowercase(),
                    labelsAr = displayName,
                    sizeBytes = destFile.length(),
                )
            )
        }
        entity.copy(id = id)
    }

    suspend fun deleteAttachment(id: Long, localPath: String) = withContext(Dispatchers.IO) {
        runCatching { File(localPath).delete() }
        attachmentDao.deleteById(id)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
    }
}

@Serializable
data class BackupJournalPayload(
    val title: String,
    val body: String,
    val notes: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val mood: String,
    val category: String,
)

@Serializable
data class YawmiBackupBundle(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val tasks: List<TaskEntity>,
    val journals: List<BackupJournalPayload>,
)

class BackupRepository(
    private val db: YawmiDatabase,
    private val taskRepository: TaskRepository,
    private val journalRepository: JournalRepository,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun createEncryptedBackup(passphrase: String): String = withContext(Dispatchers.IO) {
        val tasks = taskRepository.getAllTasksSync()
        val journals = journalRepository.getAllJournalsSync().map {
            BackupJournalPayload(
                title = it.title,
                body = it.body,
                notes = it.notes,
                createdAtMillis = it.createdAtMillis,
                updatedAtMillis = it.updatedAtMillis,
                mood = it.mood.name,
                category = it.category.name,
            )
        }
        val bundle = YawmiBackupBundle(tasks = tasks, journals = journals)
        val rawJson = json.encodeToString(bundle)
        KeystoreCryptoManager.encryptWithPassphrase(rawJson, passphrase)
    }

    suspend fun restoreEncryptedBackup(
        encryptedPayload: String,
        passphrase: String,
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val decryptedJson = KeystoreCryptoManager.decryptWithPassphrase(encryptedPayload, passphrase)
        val bundle = json.decodeFromString<YawmiBackupBundle>(decryptedJson)

        var importedTasks = 0
        bundle.tasks.forEach { t ->
            taskRepository.saveTask(t.copy(id = 0))
            importedTasks++
        }
        var importedJournals = 0
        bundle.journals.forEach { j ->
            journalRepository.saveJournal(
                DecryptedJournal(
                    id = 0,
                    title = j.title,
                    body = j.body,
                    notes = j.notes,
                    createdAtMillis = j.createdAtMillis,
                    updatedAtMillis = j.updatedAtMillis,
                    mood = runCatching { JournalMood.valueOf(j.mood) }.getOrDefault(JournalMood.CALM),
                    category = runCatching { TaskCategory.valueOf(j.category) }.getOrDefault(TaskCategory.PERSONAL),
                )
            )
            importedJournals++
        }
        importedTasks to importedJournals
    }

    suspend fun wipeAllDatabaseTables(context: Context) = withContext(Dispatchers.IO) {
        db.alarmDao().deleteAll()
        db.attachmentDao().deleteAll()
        db.indexedMediaDao().deleteAll()
        db.journalDao().deleteAll()
        db.taskDao().deleteAll()
        File(context.filesDir, "vault").deleteRecursively()
    }
}
