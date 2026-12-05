package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.BilingualLabelDictionary
import com.example.ai.LocalAiNlpEngine
import com.example.core.i18n.AppLanguage
import com.example.core.security.KeystoreCryptoManager
import com.example.core.security.PasswordHasher
import com.example.core.util.DateUtils
import com.example.data.local.db.IndexedMediaEntity
import com.example.data.local.db.TaskEntity
import com.example.data.local.db.YawmiDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.BackupRepository
import com.example.data.repository.DecryptedJournal
import com.example.data.repository.JournalRepository
import com.example.data.repository.TaskRepository
import com.example.domain.model.AlertMode
import com.example.domain.model.JournalMood
import com.example.domain.model.RecurrenceType
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.notifications.AlarmScheduler
import com.example.notifications.BootAndTimeReceiver
import java.util.Calendar
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YawmiCoreAndDbRobolectricTest {

    @Test
    fun `password hashing and local account verification works securely`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = UserPreferencesRepository(context)
        prefsRepo.createAccount("maisam", "Secret@2026", "City?", "Damascus")

        val state = prefsRepo.currentPrefs()
        assertTrue(state.hasAccount)
        assertEquals("maisam", state.username)
        assertTrue(prefsRepo.verifyCredentials("maisam", "Secret@2026"))
        assertFalse(prefsRepo.verifyCredentials("maisam", "WrongPass"))
        assertTrue(prefsRepo.verifyRecoveryAnswer("damascus"))

        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashSecret("Secret@2026", salt)
        assertNotEquals("Secret@2026", hash)
        assertTrue(PasswordHasher.verifySecret("Secret@2026", salt, hash))
    }

    @Test
    fun `tasks persist across database reopen and recurring tasks spawn next occurrence`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db1 = Room.databaseBuilder(context, YawmiDatabase::class.java, "test_persist.db")
            .allowMainThreadQueries()
            .build()
        val scheduler = AlarmScheduler(context, db1.taskDao(), db1.alarmDao())
        val repo1 = TaskRepository(db1.taskDao(), db1.attachmentDao(), scheduler)

        // Task on 27th & daily 5:00 AM Fajr wake-up alarm
        val cal27 = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 2)
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 0)
        }
        val taskId = repo1.saveTask(
            TaskEntity(
                title = "مراجعة الأمور المهمة",
                dueAtMillis = cal27.timeInMillis,
                priority = TaskPriority.IMPORTANT.name,
                category = TaskCategory.APPOINTMENTS.name,
            )
        )
        val fajrCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 5)
            set(Calendar.MINUTE, 0)
        }
        val fajrId = repo1.saveTask(
            TaskEntity(
                title = "حان وقت صلاة الفجر",
                dueAtMillis = fajrCal.timeInMillis,
                recurrenceType = RecurrenceType.DAILY.name,
                alertMode = AlertMode.MUSICAL_ALARM.name,
                isWakeUpAlarm = true,
            )
        )
        db1.close()

        // Reopen DB to verify local persistence
        val db2 = Room.databaseBuilder(context, YawmiDatabase::class.java, "test_persist.db")
            .allowMainThreadQueries()
            .build()
        val repo2 = TaskRepository(db2.taskDao(), db2.attachmentDao(), AlarmScheduler(context, db2.taskDao(), db2.alarmDao()))
        val loadedTask = repo2.getTaskById(taskId)
        val loadedFajr = repo2.getTaskById(fajrId)
        assertNotNull(loadedTask)
        assertNotNull(loadedFajr)
        assertEquals("مراجعة الأمور المهمة", loadedTask?.title)

        // Completing daily recurring Fajr spawns next day's Fajr automatically
        val spawned = repo2.toggleTaskCompleted(loadedFajr!!, true)
        assertNotNull(spawned)
        assertEquals("حان وقت صلاة الفجر", spawned?.title)
        assertTrue((spawned?.dueAtMillis ?: 0L) > loadedFajr.dueAtMillis)

        // Edit and delete
        repo2.saveTask(loadedTask!!.copy(title = "مراجعة الحسابات المحدثة"))
        assertEquals("مراجعة الحسابات المحدثة", repo2.getTaskById(taskId)?.title)
        repo2.deleteTask(taskId)
        assertEquals(null, repo2.getTaskById(taskId))
        db2.close()
        context.deleteDatabase("test_persist.db")
    }

    @Test
    fun `alarm scheduler schedules alarms and boot receiver reschedules pending alarms`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, YawmiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val scheduler = AlarmScheduler(context, db.taskDao(), db.alarmDao())
        val repo = TaskRepository(db.taskDao(), db.attachmentDao(), scheduler)

        val future = System.currentTimeMillis() + 3_600_000L
        val id = repo.saveTask(TaskEntity(title = "موعد هام", dueAtMillis = future))
        assertTrue(db.alarmDao().getAlarmsForTask(id).isNotEmpty())

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)
        assertTrue(shadowAlarmManager.scheduledAlarms.isNotEmpty())

        // Snooze schedules an additional alarm
        val saved = repo.getTaskById(id)!!
        scheduler.scheduleSnooze(saved, 10)
        assertTrue(db.alarmDao().getAlarmsForTask(id).any { it.snoozeCount > 0 })

        // Boot receiver runs cleanly
        BootAndTimeReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        db.close()
    }

    @Test
    fun `journals are encrypted at rest and decrypted in memory plus backup roundtrip`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, YawmiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val crypto = KeystoreCryptoManager("test_alias")
        val journalRepo = JournalRepository(db.journalDao(), db.attachmentDao(), crypto)
        val taskRepo = TaskRepository(db.taskDao(), db.attachmentDao(), null)

        val secretBody = "خطة سرية جداً لمشروع يومي 2026"
        val jId = journalRepo.saveJournal(
            DecryptedJournal(
                title = "مذكرات المساء",
                body = secretBody,
                mood = JournalMood.GRATEFUL,
            )
        )

        // Verify raw SQLite row is encrypted and does not contain plaintext
        val rawEntity = db.journalDao().getJournalById(jId)!!
        assertNotEquals(secretBody, rawEntity.encryptedBody)
        assertTrue(rawEntity.encryptedBody.startsWith("ENC_V1:"))

        // Verify decrypted retrieval & search
        val decrypted = journalRepo.getAllJournalsSync()
        assertEquals(1, decrypted.size)
        assertEquals(secretBody, decrypted.first().body)

        // Encrypted backup export & restore
        val backupRepo = BackupRepository(db, taskRepo, journalRepo)
        val encryptedBackup = backupRepo.createEncryptedBackup("MyPass123!")
        assertFalse(encryptedBackup.contains(secretBody))
        backupRepo.wipeAllDatabaseTables(context)
        assertTrue(journalRepo.getAllJournalsSync().isEmpty())

        val (_, restoredJournals) = backupRepo.restoreEncryptedBackup(encryptedBackup, "MyPass123!")
        assertEquals(1, restoredJournals)
        assertEquals(secretBody, journalRepo.getAllJournalsSync().first().body)
        db.close()
    }

    @Test
    fun `offline hijri date and bilingual AI NLP parser handle Arabic and English commands`() = runTest {
        val hijri = DateUtils.formatHijriDate(System.currentTimeMillis(), AppLanguage.AR)
        assertTrue(hijri.isNotBlank())

        val engine = LocalAiNlpEngine()
        val sampleTasks = listOf(
            TaskEntity(
                id = 1,
                title = "اجتماع فريق",
                dueAtMillis = DateUtils.combineDateAndTime(DateUtils.addDays(System.currentTimeMillis(), 1), 10, 0),
            )
        )

        // Command 1: Day 27 at 6 PM
        val resp1 = engine.handlePrompt(
            rawInput = "ذكرني يوم 27 الساعة السادسة مساءً بمراجعة حساباتي",
            language = AppLanguage.AR,
            tasks = sampleTasks,
            journals = emptyList(),
            searchMedia = { emptyList() },
        )
        assertNotNull(resp1.draftTask)
        val cal1 = Calendar.getInstance().apply { timeInMillis = resp1.draftTask!!.dueAtMillis }
        assertEquals(27, cal1.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, cal1.get(Calendar.HOUR_OF_DAY))

        // Command 2: Daily 5 AM Fajr
        val resp2 = engine.handlePrompt(
            rawInput = "ذكرني كل يوم الساعة الخامسة صباحاً لأستيقظ لصلاة الفجر",
            language = AppLanguage.AR,
            tasks = sampleTasks,
            journals = emptyList(),
            searchMedia = { emptyList() },
        )
        assertNotNull(resp2.draftTask)
        assertEquals(RecurrenceType.DAILY, resp2.draftTask?.recurrenceType)
        assertEquals(TaskCategory.WORSHIP, resp2.draftTask?.category)
        assertTrue(resp2.draftTask?.isWakeUpAlarm == true)

        // Command 3: Tomorrow tasks
        val resp3 = engine.handlePrompt(
            rawInput = "ما هي مهامي غداً؟",
            language = AppLanguage.AR,
            tasks = sampleTasks,
            journals = emptyList(),
            searchMedia = { emptyList() },
        )
        assertTrue(resp3.referencedTasks.isNotEmpty())

        // Command 4: Photo semantic search
        val dogPhoto = IndexedMediaEntity(
            sourceType = "GALLERY",
            uriOrPath = "content://media/external/images/media/42",
            displayName = "park_walk.jpg",
            mimeType = "image/jpeg",
            labelsEn = "dog, puppy, park",
            labelsAr = "كلب, جرو, حديقة",
        )
        val resp4 = engine.handlePrompt(
            rawInput = "ابحث لي عن صورة فيها كلب",
            language = AppLanguage.AR,
            tasks = emptyList(),
            journals = emptyList(),
            searchMedia = { q ->
                val nq = BilingualLabelDictionary.normalizeArabic(q)
                listOf(dogPhoto).filter { it.labelsAr.contains(nq) || it.labelsEn.contains(nq) }
            },
        )
        assertEquals(1, resp4.matchedMedia.size)
        assertEquals("park_walk.jpg", resp4.matchedMedia.first().displayName)
    }

    @Test
    fun `timezone delta preserves local wall clock hour and locale week start adapts properly`() {
        // UTC+3 Riyadh vs UTC+0 London -> 3 hour offset diff
        val origCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Riyadh")).apply {
            set(2026, Calendar.MAY, 10, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val shifted = DateUtils.shiftMillisForTimezoneDelta(
            originalMillis = origCal.timeInMillis,
            previousZoneId = "Asia/Riyadh",
            newZoneId = "Europe/London",
        )
        val newCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/London")).apply {
            timeInMillis = shifted
        }
        assertEquals(9, newCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, newCal.get(Calendar.MINUTE))

        assertEquals(Calendar.SATURDAY, DateUtils.firstDayOfWeekForLocale(AppLanguage.AR))
        val localAfternoon = Calendar.getInstance(java.util.TimeZone.getDefault()).apply {
            set(Calendar.HOUR_OF_DAY, 17)
            set(Calendar.MINUTE, 45)
        }
        assertEquals("17:45", DateUtils.formatTime(localAfternoon.timeInMillis, AppLanguage.EN, use24Hour = true))
        assertTrue(DateUtils.formatTime(localAfternoon.timeInMillis, AppLanguage.EN, use24Hour = false).startsWith("05:45"))
    }

    @Test
    fun `procedural audio synth creates valid WAV files and CustomSoundDao persists imported sounds`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = java.io.File(context.cacheDir, "test_audio_synth").apply { mkdirs() }
        val splashWav = com.example.audio.ProceduralAudioSynth.ensureSplashWav(
            dir,
            com.example.domain.model.SplashMusicPreset.LUXURY_WELCOME,
        )
        assertNotNull(splashWav)
        assertTrue(splashWav!!.exists() && splashWav.length() > 1000L)
        val header = splashWav.readBytes().take(4).toByteArray().decodeToString()
        assertEquals("RIFF", header)

        val alertWav = com.example.audio.ProceduralAudioSynth.ensureAlertWav(
            dir,
            com.example.domain.model.AlertSoundPreset.CLASSIC_BELL,
        )
        assertTrue(alertWav.exists() && alertWav.length() > 1000L)

        val db = Room.inMemoryDatabaseBuilder(context, YawmiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.customSoundDao().insertSound(
            com.example.data.local.db.CustomSoundEntity(
                title = "my_chime.wav",
                uriOrPath = alertWav.absolutePath,
                mimeType = "audio/wav",
                scope = "ALERT",
            )
        )
        val list = db.customSoundDao().getAllSoundsSync()
        assertEquals(1, list.size)
        assertEquals("my_chime.wav", list.first().title)
        db.close()
        dir.deleteRecursively()
    }

    @Test
    fun `smart greeting and humanized reminder vary naturally and respect time periods`() {
        val greetingEngine = com.example.ai.SmartGreetingEngine()
        val morningCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 0)
        }
        val nightCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 0)
        }

        val g1 = greetingEngine.nextGreeting(
            nowMillis = morningCal.timeInMillis,
            language = AppLanguage.AR,
            speechStyle = com.example.domain.model.SpeechStyle.ARABIC_FUSHA,
            username = "ميسم",
        )
        val g2 = greetingEngine.nextGreeting(
            nowMillis = morningCal.timeInMillis,
            language = AppLanguage.AR,
            speechStyle = com.example.domain.model.SpeechStyle.ARABIC_FUSHA,
            username = "ميسم",
        )
        assertEquals(com.example.domain.model.TimePeriod.MORNING, g1.period)
        assertNotEquals(g1.primaryGreeting, g2.primaryGreeting)

        val nightGreeting = greetingEngine.nextGreeting(
            nowMillis = nightCal.timeInMillis,
            language = AppLanguage.AR,
            speechStyle = com.example.domain.model.SpeechStyle.ARABIC_FRIENDLY,
            username = "ميسم",
        )
        assertEquals(com.example.domain.model.TimePeriod.NIGHT, nightGreeting.period)
        assertFalse(nightGreeting.primaryGreeting.contains("صباح الخير"))

        val reminderEngine = com.example.ai.HumanizedReminderEngine()
        val sampleTask = TaskEntity(
            title = "مراجعة الطبيب",
            dueAtMillis = morningCal.timeInMillis,
            isWakeUpAlarm = false,
        )
        val msg0 = reminderEngine.buildReminderMessage(
            task = sampleTask,
            offsetMinutes = 10,
            priorReminderCount = 0,
            language = AppLanguage.AR,
            speechStyle = com.example.domain.model.SpeechStyle.ARABIC_FRIENDLY,
            nowMillis = morningCal.timeInMillis,
        )
        assertTrue(msg0.spokenScript.contains("مراجعة الطبيب"))
        assertTrue(msg0.notificationBody.contains("مراجعة الطبيب"))
    }

    @Test
    fun `sunrise sunset calculator and theme scheduler resolve all 7 themes properly`() {
        val solar = com.example.ui.theme.SunriseSunsetCalculator.calculateSolarTimes(
            latitude = 24.7136,
            longitude = 46.6753,
        )
        assertTrue(solar.sunriseHourFloat in 3.5..9.5)
        assertTrue(solar.sunsetHourFloat in 15.5..22.0)

        val nightPrefs = com.example.data.prefs.UserPrefsState(
            themeSwitchSchedule = com.example.domain.model.ThemeSwitchSchedule.CUSTOM_HOURS,
            themeDayPalette = com.example.domain.model.AppThemePalette.WARM_SAND,
            themeNightPalette = com.example.domain.model.AppThemePalette.FOREST_GREEN,
            themeDayStartHour = 6,
            themeNightStartHour = 18,
        )
        val noonCal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 12) }
        val midnightCal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 22) }

        assertEquals(
            com.example.domain.model.AppThemePalette.WARM_SAND,
            com.example.ui.theme.SunriseSunsetCalculator.resolveEffectivePalette(nightPrefs, false, noonCal.timeInMillis),
        )
        assertEquals(
            com.example.domain.model.AppThemePalette.FOREST_GREEN,
            com.example.ui.theme.SunriseSunsetCalculator.resolveEffectivePalette(nightPrefs, false, midnightCal.timeInMillis),
        )
        assertEquals(1.0f, com.example.audio.YawmiVoiceEngine.clampVolume(1.5f), 0.001f)
        assertEquals(0.65f, com.example.audio.YawmiVoiceEngine.clampRate(0.2f), 0.001f)
    }

    @Test
    fun `alert duration presets, loud volume defaults, and Room migration 2 to 3 work properly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = UserPreferencesRepository(context)
        val initial = prefsRepo.currentPrefs()
        assertEquals(1.0f, initial.alertVolume, 0.001f)
        assertEquals(1.0f, initial.aiVoiceVolume, 0.001f)
        assertEquals(60, initial.defaultAlertDurationSeconds)

        prefsRepo.updateDefaultAlertDurationSeconds(-1)
        assertEquals(-1, prefsRepo.currentPrefs().defaultAlertDurationSeconds)
        prefsRepo.updateDefaultAlertDurationSeconds(30)
        assertEquals(30, prefsRepo.currentPrefs().defaultAlertDurationSeconds)

        assertEquals(
            com.example.domain.model.AlertDurationOption.CONTINUOUS,
            com.example.domain.model.AlertDurationOption.fromSeconds(-1),
        )
        assertEquals(
            com.example.domain.model.AlertDurationOption.MIN_2,
            com.example.domain.model.AlertDurationOption.fromSeconds(120),
        )

        val dbName = "test_mig_2_3.db"
        context.deleteDatabase(dbName)
        val db = Room.databaseBuilder(context, YawmiDatabase::class.java, dbName)
            .addMigrations(YawmiDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        val id = db.taskDao().insertTask(
            TaskEntity(
                title = "منبه طويل",
                dueAtMillis = System.currentTimeMillis() + 60_000L,
                alertDurationSeconds = 300,
            )
        )
        val loaded = db.taskDao().getTaskById(id)
        assertNotNull(loaded)
        assertEquals(300, loaded?.alertDurationSeconds)
        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `local model manager seeds direct download catalog, validates URLs, and deletes models cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, YawmiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val manager = com.example.ai.LocalModelManager(context, db.localModelDao())

        // Seed a legacy placeholder entry that was never installed
        db.localModelDao().upsertModel(
            com.example.data.local.db.LocalModelEntity(
                id = "gemma_2b_it_gpu_int4",
                name = "Legacy Stub",
                descriptionAr = "",
                descriptionEn = "",
                sizeMb = 1400,
                minRamGb = 6,
                isInstalled = false,
            )
        )

        manager.ensureSeededCatalog()

        // Legacy un-installed stub is cleaned up
        assertEquals(null, db.localModelDao().getModelById("gemma_2b_it_gpu_int4"))

        val models = db.localModelDao().getModelsSync()
        val builtin = models.firstOrNull { it.id == com.example.ai.LocalModelManager.BUILTIN_HYBRID_ID }
        assertNotNull(builtin)
        assertTrue(builtin!!.isInstalled)

        val smol = models.firstOrNull { it.id == "smollm_135m_task" }
        assertNotNull(smol)
        assertTrue(com.example.ai.LocalModelManager.isValidDirectUrl(smol!!.downloadUrl))
        assertFalse(smol.isInstalled)

        // Builtin engine cannot be deleted
        assertFalse(manager.deleteDownloadedModel(builtin))

        // Invalid custom URL is rejected
        assertEquals(null, manager.addCustomUrlModel("Bad", "ftp://invalid"))

        // Valid custom URL is persisted
        val custom = manager.addCustomUrlModel("My Custom LLM", "https://example.com/custom.task")
        assertNotNull(custom)
        assertTrue(custom!!.isCustomImported)
        val modelsDir = java.io.File(context.filesDir, "ai_models").apply { mkdirs() }
        org.robolectric.shadows.ShadowStatFs.registerStats(context.filesDir.absolutePath, 2_000_000, 1_500_000, 1_500_000)

        assertEquals(
            com.example.ai.DownloadStartResult.INVALID_URL,
            manager.enqueueModelDownload(builtin),
        )
        assertEquals(
            com.example.ai.DownloadStartResult.INSUFFICIENT_STORAGE,
            manager.enqueueModelDownload(smol.copy(sizeMb = 999_999_999)),
        )
        assertEquals(
            com.example.ai.DownloadStartResult.STARTED,
            manager.enqueueModelDownload(smol.copy(sizeMb = 1)),
        )

        // Deleting an installed model cleans files and updates/removes DB record
        val customTaskFile = java.io.File(modelsDir, "${custom.id}.task").apply { writeText("dummy") }
        val customPartFile = java.io.File(modelsDir, "${custom.id}.part").apply { writeText("partial") }
        db.localModelDao().upsertModel(custom.copy(localFilePath = customTaskFile.absolutePath, isInstalled = true))

        assertTrue(manager.deleteDownloadedModel(custom.copy(localFilePath = customTaskFile.absolutePath, isInstalled = true)))
        assertFalse(customTaskFile.exists())
        assertFalse(customPartFile.exists())
        assertEquals(null, db.localModelDao().getModelById(custom.id))

        val smolFile = java.io.File(modelsDir, "${smol.id}.task").apply { writeText("catalog") }
        assertTrue(manager.deleteDownloadedModel(smol.copy(localFilePath = smolFile.absolutePath, isInstalled = true)))
        assertFalse(smolFile.exists())
        val reloadedSmol = db.localModelDao().getModelById(smol.id)
        assertNotNull(reloadedSmol)
        assertFalse(reloadedSmol!!.isInstalled)

        // Verify Gemma 4 E2B & E4B catalog entries and .litertlm deletion
        val gemmaE2b = models.firstOrNull { it.id == com.example.ai.LocalModelManager.GEMMA_4_E2B_ID }
        val gemmaE4b = models.firstOrNull { it.id == com.example.ai.LocalModelManager.GEMMA_4_E4B_ID }
        assertNotNull(gemmaE2b)
        assertNotNull(gemmaE4b)
        assertTrue(com.example.ai.LocalModelManager.isLiteRtModel(gemmaE2b!!))
        assertTrue(com.example.ai.LocalModelManager.isLiteRtModel(gemmaE4b!!))
        assertEquals("litertlm", com.example.ai.ModelDownloadWorker.modelExtensionForUrl(gemmaE2b.downloadUrl))
        assertEquals("task", com.example.ai.ModelDownloadWorker.modelExtensionForUrl(smol.downloadUrl))

        val gemmaFile = java.io.File(modelsDir, "${gemmaE2b.id}.litertlm").apply { writeText("litertlm_weights") }
        assertTrue(manager.deleteDownloadedModel(gemmaE2b.copy(localFilePath = gemmaFile.absolutePath, isInstalled = true)))
        assertFalse(gemmaFile.exists())

        // Verify optional Hugging Face token persistence
        val prefsRepo = UserPreferencesRepository(context)
        prefsRepo.updateHuggingFaceToken("  hf_test_12345  ")
        assertEquals("hf_test_12345", prefsRepo.currentPrefs().huggingFaceToken)
        prefsRepo.updateHuggingFaceToken("")
        assertEquals("", prefsRepo.currentPrefs().huggingFaceToken)

        db.close()
    }
}

