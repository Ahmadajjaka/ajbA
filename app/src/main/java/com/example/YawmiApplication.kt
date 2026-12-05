package com.example

import android.app.Application
import com.example.ai.HumanizedReminderEngine
import com.example.ai.LocalAiNlpEngine
import com.example.ai.LocalMediaIndexer
import com.example.ai.LocalModelManager
import com.example.ai.SmartGreetingEngine
import com.example.audio.YawmiSoundEngine
import com.example.audio.YawmiVoiceEngine
import com.example.core.security.KeystoreCryptoManager
import com.example.data.local.db.YawmiDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.BackupRepository
import com.example.data.repository.JournalRepository
import com.example.data.repository.TaskRepository
import com.example.data.repository.VaultFileRepository
import com.example.notifications.AlarmScheduler
import com.example.notifications.NotificationChannels
import com.example.notifications.ReminderIntegrityWorker

class AppContainer(application: Application) {
    val database: YawmiDatabase by lazy { YawmiDatabase.getInstance(application) }
    val cryptoManager: KeystoreCryptoManager by lazy { KeystoreCryptoManager() }
    val prefsRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(application) }
    val alarmScheduler: AlarmScheduler by lazy {
        AlarmScheduler(application, database.taskDao(), database.alarmDao())
    }
    val taskRepository: TaskRepository by lazy {
        TaskRepository(database.taskDao(), database.attachmentDao(), alarmScheduler)
    }
    val journalRepository: JournalRepository by lazy {
        JournalRepository(database.journalDao(), database.attachmentDao(), cryptoManager)
    }
    val vaultFileRepository: VaultFileRepository by lazy {
        VaultFileRepository(application, database.attachmentDao(), database.indexedMediaDao())
    }
    val mediaIndexer: LocalMediaIndexer by lazy {
        LocalMediaIndexer(application, database.indexedMediaDao())
    }
    val modelManager: LocalModelManager by lazy {
        LocalModelManager(application, database.localModelDao())
    }
    val aiNlpEngine: LocalAiNlpEngine by lazy { LocalAiNlpEngine() }
    val greetingEngine: SmartGreetingEngine by lazy { SmartGreetingEngine() }
    val humanizedReminderEngine: HumanizedReminderEngine by lazy { HumanizedReminderEngine() }
    val soundEngine: YawmiSoundEngine by lazy {
        YawmiSoundEngine(application, database.customSoundDao())
    }
    val voiceEngine: YawmiVoiceEngine by lazy { YawmiVoiceEngine(application) }
    val backupRepository: BackupRepository by lazy {
        BackupRepository(database, taskRepository, journalRepository)
    }
}

class YawmiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.ensureCreated(this)
        ReminderIntegrityWorker.enqueuePeriodic(this)
    }
}
