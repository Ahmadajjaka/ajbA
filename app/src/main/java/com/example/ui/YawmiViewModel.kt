package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.YawmiApplication
import com.example.ai.AiAssistantResponse
import com.example.ai.AiTaskDraft
import com.example.ai.DeviceHardwareInfo
import com.example.ai.DownloadStartResult
import com.example.ai.LocalModelManager
import com.example.ai.ModelDownloadState
import com.example.ai.SmartGreetingResult
import com.example.audio.YawmiVoiceEngine
import com.example.audio.YawmiVoiceOption
import com.example.core.i18n.AppLanguage
import com.example.core.util.DateUtils
import com.example.data.local.db.AttachmentEntity
import com.example.data.local.db.CustomSoundEntity
import com.example.data.local.db.IndexedMediaEntity
import com.example.data.local.db.LocalModelEntity
import com.example.data.local.db.TaskEntity
import com.example.data.prefs.UserPrefsState
import com.example.data.repository.DecryptedJournal
import com.example.domain.model.AlertSoundPreset
import com.example.domain.model.AppThemePalette
import com.example.domain.model.CompanionMoodState
import com.example.domain.model.SpeechStyle
import com.example.domain.model.SplashMusicPreset
import com.example.domain.model.TaskPriority
import com.example.domain.model.ThemeSwitchSchedule
import com.example.domain.model.TimeFormatPref
import com.example.domain.model.TimePeriod
import com.example.domain.model.TimezoneRule
import com.example.domain.model.VoiceProfilePreset
import com.example.notifications.AlarmReceiver
import com.example.ui.theme.ThemeMode
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val draftTask: AiTaskDraft? = null,
    val draftHandled: Boolean = false,
    val matchedMedia: List<IndexedMediaEntity> = emptyList(),
    val referencedTasks: List<TaskEntity> = emptyList(),
    val referencedJournals: List<DecryptedJournal> = emptyList(),
    val speakableSummary: String? = null,
)

data class AuthUiState(
    val isUnlocked: Boolean = false,
    val authError: String? = null,
    val infoMessage: String? = null,
)

class YawmiViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as YawmiApplication).container
    private val prefsRepo = container.prefsRepository
    private val taskRepo = container.taskRepository
    private val journalRepo = container.journalRepository
    private val vaultRepo = container.vaultFileRepository
    private val mediaIndexer = container.mediaIndexer
    private val modelManager = container.modelManager
    private val aiEngine = container.aiNlpEngine
    val greetingEngine = container.greetingEngine
    val humanizedEngine = container.humanizedReminderEngine
    val soundEngine = container.soundEngine
    val voiceEngine = container.voiceEngine
    private val backupRepo = container.backupRepository
    val alarmScheduler = container.alarmScheduler

    val prefs: StateFlow<UserPrefsState> = prefsRepo.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPrefsState(),
    )

    val allTasks: StateFlow<List<TaskEntity>> = taskRepo.allTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val allJournals: StateFlow<List<DecryptedJournal>> = journalRepo.allJournals.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val allAttachments: StateFlow<List<AttachmentEntity>> = vaultRepo.allAttachments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val indexedMedia: StateFlow<List<IndexedMediaEntity>> = mediaIndexer.allIndexedMedia.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val localModels: StateFlow<List<LocalModelEntity>> = modelManager.modelsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val modelDownloads: StateFlow<Map<String, ModelDownloadState>> = modelManager.observeDownloadStates().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyMap(),
    )

    val customSounds: StateFlow<List<CustomSoundEntity>> = soundEngine.customSoundsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _isIndexingMedia = MutableStateFlow(false)
    val isIndexingMedia: StateFlow<Boolean> = _isIndexingMedia.asStateFlow()

    private val _mediaSearchResults = MutableStateFlow<List<IndexedMediaEntity>>(emptyList())
    val mediaSearchResults: StateFlow<List<IndexedMediaEntity>> = _mediaSearchResults.asStateFlow()

    private val _hardwareInfo = MutableStateFlow(modelManager.inspectHardware())
    val hardwareInfo: StateFlow<DeviceHardwareInfo> = _hardwareInfo.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isPreviewPlaying = MutableStateFlow(false)
    val isPreviewPlaying: StateFlow<Boolean> = _isPreviewPlaying.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<YawmiVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<YawmiVoiceOption>> = _availableVoices.asStateFlow()

    private val _celebrationActive = MutableStateFlow(false)
    val companionMood: StateFlow<CompanionMoodState> = combine(
        _celebrationActive,
        allTasks,
        prefs,
    ) { celebrating, tasks, p ->
        val now = System.currentTimeMillis()
        when {
            celebrating -> CompanionMoodState.CELEBRATION
            tasks.any { !it.isCompleted && it.dueAtMillis < now - 60_000L && it.priorityEnum() == TaskPriority.URGENT } ->
                CompanionMoodState.URGENT_ALERT
            tasks.any { !it.isCompleted && (it.dueAtMillis - now) in 0..(15 * 60_000L) } ->
                CompanionMoodState.REMINDER
            AlarmReceiver.isInsideQuietHours(p) -> CompanionMoodState.RESTING
            else -> CompanionMoodState.GREETING
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CompanionMoodState.GREETING)

    private val _greetingTick = MutableStateFlow(0)
    val greetingTick: StateFlow<Int> = _greetingTick.asStateFlow()

    private val _timeSyncPulse = MutableStateFlow(System.currentTimeMillis())
    val timeSyncPulse: StateFlow<Long> = _timeSyncPulse.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var lastBackgroundedAt: Long = 0L

    init {
        viewModelScope.launch {
            modelManager.ensureSeededCatalog()
            syncTimezoneIfChanged()
        }
        viewModelScope.launch {
            combine(indexedMedia, MutableStateFlow(Unit)) { list, _ -> list }.collect { list ->
                if (_mediaSearchResults.value.isEmpty() && list.isNotEmpty()) {
                    _mediaSearchResults.value = list
                }
            }
        }
        refreshDeviceVoices()
    }

    // --- Time & Timezone Sync ---

    fun pulseSystemClock() {
        _timeSyncPulse.value = System.currentTimeMillis()
        viewModelScope.launch { syncTimezoneIfChanged() }
    }

    fun syncTimezoneIfChanged() {
        viewModelScope.launch {
            val currentPrefs = prefsRepo.currentPrefs()
            val currentZoneId = TimeZone.getDefault().id
            if (currentPrefs.lastKnownZoneId.isNotBlank() && currentPrefs.lastKnownZoneId != currentZoneId) {
                if (currentPrefs.timezoneRule == TimezoneRule.KEEP_LOCAL_WALL_TIME) {
                    val activeTasks = taskRepo.getAllTasksSync().filter { !it.isCompleted }
                    activeTasks.forEach { task ->
                        val shiftedDue = DateUtils.shiftMillisForTimezoneDelta(
                            originalMillis = task.dueAtMillis,
                            previousZoneId = currentPrefs.lastKnownZoneId,
                            newZoneId = currentZoneId,
                        )
                        val shiftedEnd = task.endAtMillis?.let {
                            DateUtils.shiftMillisForTimezoneDelta(it, currentPrefs.lastKnownZoneId, currentZoneId)
                        }
                        if (shiftedDue != task.dueAtMillis || shiftedEnd != task.endAtMillis) {
                            taskRepo.saveTask(task.copy(dueAtMillis = shiftedDue, endAtMillis = shiftedEnd))
                        }
                    }
                }
                prefsRepo.updateLastKnownZoneId(currentZoneId)
                alarmScheduler.rescheduleAllPending()
            } else if (currentPrefs.lastKnownZoneId.isBlank()) {
                prefsRepo.updateLastKnownZoneId(currentZoneId)
            }
        }
    }

    fun currentSmartGreeting(nowMillis: Long): SmartGreetingResult {
        val p = prefs.value
        return greetingEngine.nextGreeting(
            nowMillis = nowMillis,
            language = p.language,
            speechStyle = p.speechStyle,
            username = p.username,
            morningStart = p.morningStartHour,
            noonStart = p.noonStartHour,
            afternoonStart = p.afternoonStartHour,
            eveningStart = p.eveningStartHour,
            nightStart = p.nightStartHour,
            rotationSeed = _greetingTick.value,
        )
    }

    fun rotateGreeting() {
        _greetingTick.update { it + 1 }
    }

    fun currentCompanionBriefing(nowMillis: Long): String {
        val p = prefs.value
        val use24h = DateUtils.is24HourEffective(getApplication(), p.timeFormatPref)
        return humanizedEngine.buildCompanionBriefing(
            nowMillis = nowMillis,
            tasks = allTasks.value,
            language = p.language,
            speechStyle = p.speechStyle,
            use24Hour = use24h,
            username = p.username,
            quietHoursActive = AlarmReceiver.isInsideQuietHours(p),
        )
    }

    // --- Auth & Auto-lock ---

    fun clearAuthFeedback() {
        _authState.update { it.copy(authError = null, infoMessage = null) }
    }

    fun registerAccount(
        username: String,
        password: String,
        recoveryQuestion: String,
        recoveryAnswer: String,
    ) {
        viewModelScope.launch {
            prefsRepo.createAccount(username, password, recoveryQuestion, recoveryAnswer)
            _authState.value = AuthUiState(isUnlocked = true)
            _greetingTick.update { it + 1 }
        }
    }

    fun signIn(username: String, password: String, invalidMessage: String) {
        viewModelScope.launch {
            val ok = prefsRepo.verifyCredentials(username, password)
            if (ok) {
                prefsRepo.touchLastActive()
                _authState.value = AuthUiState(isUnlocked = true)
                _greetingTick.update { it + 1 }
            } else {
                _authState.update { it.copy(authError = invalidMessage) }
            }
        }
    }

    fun recoverPassword(answer: String, newPassword: String, invalidMessage: String, successMessage: String) {
        viewModelScope.launch {
            if (prefsRepo.verifyRecoveryAnswer(answer)) {
                prefsRepo.updatePassword(newPassword)
                _authState.update { it.copy(authError = null, infoMessage = successMessage) }
            } else {
                _authState.update { it.copy(authError = invalidMessage) }
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        invalidMessage: String,
        successMessage: String,
    ) {
        viewModelScope.launch {
            val user = prefs.value.username
            if (prefsRepo.verifyCredentials(user, currentPassword)) {
                prefsRepo.updatePassword(newPassword)
                _statusBanner.value = successMessage
            } else {
                _statusBanner.value = invalidMessage
            }
        }
    }

    fun lockNow() {
        stopAllAudio()
        _authState.update { it.copy(isUnlocked = false, authError = null) }
    }

    fun onAppBackgrounded() {
        lastBackgroundedAt = System.currentTimeMillis()
        viewModelScope.launch { prefsRepo.touchLastActive(lastBackgroundedAt) }
    }

    fun onAppForegrounded() {
        pulseSystemClock()
        val lockMinutes = prefs.value.autoLockMinutes
        if (_authState.value.isUnlocked && lockMinutes > 0 && lastBackgroundedAt > 0L) {
            val elapsedMs = System.currentTimeMillis() - lastBackgroundedAt
            if (elapsedMs >= lockMinutes * 60_000L) {
                lockNow()
            }
        }
    }

    // --- Sound Studio & Audio ---

    fun playSplashMusicIfEnabled() {
        viewModelScope.launch {
            val p = prefsRepo.currentPrefs()
            if (p.splashMusicEnabled && p.splashMusicPreset != SplashMusicPreset.NONE) {
                soundEngine.playSplashMusic(p.splashMusicPreset, p.splashCustomUri, p.splashVolume)
            }
        }
    }

    fun playDailyWelcomeIfEnabled() {
        viewModelScope.launch {
            val p = prefsRepo.currentPrefs()
            if (!p.dailyWelcomeMusicEnabled) return@launch
            val period = DateUtils.classifyTimePeriod(
                hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),
                morningStart = p.morningStartHour,
                noonStart = p.noonStartHour,
                afternoonStart = p.afternoonStartHour,
                eveningStart = p.eveningStartHour,
                nightStart = p.nightStartHour,
            )
            val assigned = p.periodSoundMap[period.name]
            if (!assigned.isNullOrBlank()) {
                soundEngine.playSoundRef(assigned, p.welcomeVolume, isAlarmUsage = false)
            } else {
                soundEngine.playSplashMusic(SplashMusicPreset.SERENE_CHORDS, "", p.welcomeVolume)
            }
        }
    }

    fun previewSplashAudio(preset: SplashMusicPreset, customUri: String, volume: Float) {
        viewModelScope.launch {
            if (preset == SplashMusicPreset.NONE && customUri.isBlank()) {
                stopAllAudio()
                return@launch
            }
            _isPreviewPlaying.value = true
            soundEngine.playSplashMusic(preset, customUri, volume)
        }
    }

    fun previewSoundRef(soundRef: String, volume: Float) {
        viewModelScope.launch {
            _isPreviewPlaying.value = true
            soundEngine.playSoundRef(soundRef, volume, isAlarmUsage = false) {
                _isPreviewPlaying.value = false
            }
        }
    }

    fun stopAllAudio() {
        soundEngine.stopPlayback()
        _isPreviewPlaying.value = false
        stopSpeaking()
    }

    fun importCustomAudio(uri: Uri, scope: String = "GENERAL", applyAsSplash: Boolean = false) {
        viewModelScope.launch {
            val imported = soundEngine.importAudioViaSaf(uri, scope)
            if (imported != null) {
                if (applyAsSplash) {
                    val current = prefs.value
                    prefsRepo.updateSplashMusic(true, current.splashMusicPreset, imported.uriOrPath)
                }
                _statusBanner.value = if (prefs.value.language == AppLanguage.AR) {
                    "تم استيراد المقطع الصوتي: ${imported.title}"
                } else {
                    "Imported audio: ${imported.title}"
                }
            }
        }
    }

    fun deleteCustomSound(sound: CustomSoundEntity) {
        viewModelScope.launch { soundEngine.deleteCustomSound(sound) }
    }

    fun setSplashMusic(enabled: Boolean, preset: SplashMusicPreset, customUri: String = prefs.value.splashCustomUri) {
        viewModelScope.launch { prefsRepo.updateSplashMusic(enabled, preset, customUri) }
    }

    fun setDailyWelcomeMusic(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.updateDailyWelcomeMusic(enabled) }
    }

    fun setPeriodSound(period: TimePeriod, soundRef: String) {
        viewModelScope.launch { prefsRepo.updatePeriodSound(period, soundRef) }
    }

    fun setDefaultAlertPreset(preset: AlertSoundPreset) {
        viewModelScope.launch { prefsRepo.updateDefaultAlertPreset(preset) }
    }

    fun setCategorySound(categoryName: String, soundRef: String) {
        viewModelScope.launch { prefsRepo.updateCategorySound(categoryName, soundRef) }
    }

    fun setVolumes(splash: Float? = null, welcome: Float? = null, alert: Float? = null, aiVoice: Float? = null) {
        viewModelScope.launch { prefsRepo.updateVolumes(splash, welcome, alert, aiVoice) }
    }

    fun setDefaultAlertDurationSeconds(seconds: Int) {
        viewModelScope.launch { prefsRepo.updateDefaultAlertDurationSeconds(seconds) }
    }

    // --- YAWMI AI Voice ---

    fun refreshDeviceVoices() {
        voiceEngine.fetchDeviceVoices { list ->
            _availableVoices.value = list
        }
    }

    fun setVoiceSettings(
        speechStyle: SpeechStyle? = null,
        preset: VoiceProfilePreset? = null,
        voiceName: String? = null,
        rate: Float? = null,
        pitch: Float? = null,
    ) {
        viewModelScope.launch {
            prefsRepo.updateVoiceSettings(speechStyle, preset, voiceName, rate, pitch)
        }
    }

    fun previewVoice(preset: VoiceProfilePreset = prefs.value.voiceProfilePreset) {
        val sample = YawmiVoiceEngine.buildPreviewSample(prefs.value.language, preset)
        speakText(sample, overridePreset = preset)
    }

    fun speakText(text: String, overridePreset: VoiceProfilePreset? = null) {
        val p = prefs.value
        _isSpeaking.value = true
        voiceEngine.speak(
            text = text,
            volume = p.aiVoiceVolume,
            rate = p.voiceRate,
            pitch = p.voicePitch,
            preset = overridePreset ?: p.voiceProfilePreset,
            voiceName = p.selectedTtsVoiceName,
            useAlarmStream = false,
            onStart = { _isSpeaking.value = true },
            onDone = { _isSpeaking.value = false },
        )
    }

    fun stopSpeaking() {
        voiceEngine.stop()
        _isSpeaking.value = false
    }

    // --- Tasks ---

    fun saveTask(
        task: TaskEntity,
        pendingAttachmentUris: List<Uri> = emptyList(),
        onSaved: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            val id = taskRepo.saveTask(task)
            pendingAttachmentUris.forEach { uri ->
                vaultRepo.saveUriToVaultAndIndex(uri, "TASK", id) { file, name, mime ->
                    mediaIndexer.indexSingleFileOrPhoto(file, name, mime)
                }
            }
            onSaved(id)
        }
    }

    fun toggleTaskCompleted(task: TaskEntity, completed: Boolean) {
        viewModelScope.launch {
            taskRepo.toggleTaskCompleted(task, completed)
            if (completed) {
                _celebrationActive.value = true
                delay(3_200L)
                _celebrationActive.value = false
            }
        }
    }

    fun rescheduleTask(task: TaskEntity, newDueMillis: Long) {
        viewModelScope.launch { taskRepo.rescheduleTask(task, newDueMillis) }
    }

    fun snoozeTask(task: TaskEntity, minutes: Int) {
        viewModelScope.launch {
            alarmScheduler.scheduleSnooze(task, minutes)
            _statusBanner.value = if (prefs.value.language == AppLanguage.AR) {
                "تم تأجيل \"${task.title}\" لمدة $minutes دقيقة"
            } else {
                "Snoozed \"${task.title}\" for $minutes min"
            }
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch { taskRepo.deleteTask(taskId) }
    }

    // --- Journals ---

    fun saveJournal(
        journal: DecryptedJournal,
        pendingAttachmentUris: List<Uri> = emptyList(),
        onSaved: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            val id = journalRepo.saveJournal(journal)
            pendingAttachmentUris.forEach { uri ->
                vaultRepo.saveUriToVaultAndIndex(uri, "JOURNAL", id) { file, name, mime ->
                    mediaIndexer.indexSingleFileOrPhoto(file, name, mime)
                }
            }
            onSaved(id)
        }
    }

    fun deleteJournal(id: Long) {
        viewModelScope.launch { journalRepo.deleteJournal(id) }
    }

    fun attachFileToOwner(uri: Uri, ownerType: String, ownerId: Long) {
        viewModelScope.launch {
            vaultRepo.saveUriToVaultAndIndex(uri, ownerType, ownerId) { file, name, mime ->
                mediaIndexer.indexSingleFileOrPhoto(file, name, mime)
            }
        }
    }

    fun deleteAttachment(attachment: AttachmentEntity) {
        viewModelScope.launch {
            vaultRepo.deleteAttachment(attachment.id, attachment.localPath)
        }
    }

    // --- Local AI, Media Indexer & Models ---

    fun sendAiPrompt(prompt: String) {
        if (prompt.isBlank()) return
        val userMsg = AiChatMessage(isUser = true, text = prompt.trim())
        _aiMessages.update { it + userMsg }
        _isAiThinking.value = true

        viewModelScope.launch {
            val currentPrefs = prefs.value
            val response: AiAssistantResponse = aiEngine.handlePrompt(
                rawInput = prompt,
                language = currentPrefs.language,
                tasks = allTasks.value,
                journals = allJournals.value,
                searchMedia = { q -> mediaIndexer.searchMedia(q) },
                llmGenerator = { sysPrompt ->
                    if (currentPrefs.activeAiModelId != com.example.ai.LocalModelManager.BUILTIN_HYBRID_ID) {
                        modelManager.generateWithActiveModelIfReady(currentPrefs.activeAiModelPath, sysPrompt)
                    } else null
                },
            )
            val botMsg = AiChatMessage(
                isUser = false,
                text = response.text,
                draftTask = response.draftTask,
                matchedMedia = response.matchedMedia,
                referencedTasks = response.referencedTasks,
                referencedJournals = response.referencedJournals,
                speakableSummary = response.speakableSummary,
            )
            _aiMessages.update { it + botMsg }
            _isAiThinking.value = false
        }
    }

    fun confirmAiDraft(messageId: String, draft: AiTaskDraft) {
        viewModelScope.launch {
            val task = TaskEntity(
                title = draft.title,
                dueAtMillis = draft.dueAtMillis,
                endAtMillis = draft.endAtMillis,
                priority = draft.priority.name,
                category = draft.category.name,
                colorHex = draft.category.defaultColorHex,
                recurrenceType = draft.recurrenceType.name,
                alertMode = draft.alertMode.name,
                isWakeUpAlarm = draft.isWakeUpAlarm,
            )
            taskRepo.saveTask(task)
            _aiMessages.update { msgs ->
                msgs.map { m -> if (m.id == messageId) m.copy(draftHandled = true) else m }
            }
            _statusBanner.value = if (prefs.value.language == AppLanguage.AR) {
                "تم حفظ المهمة وتفعيل التذكير: ${draft.title}"
            } else {
                "Task saved & reminder scheduled: ${draft.title}"
            }
        }
    }

    fun dismissAiDraft(messageId: String) {
        _aiMessages.update { msgs ->
            msgs.map { m -> if (m.id == messageId) m.copy(draftHandled = true) else m }
        }
    }

    fun indexGalleryPhotos() {
        if (_isIndexingMedia.value) return
        _isIndexingMedia.value = true
        viewModelScope.launch {
            val count = mediaIndexer.indexDeviceGallery()
            _mediaSearchResults.value = mediaIndexer.searchMedia("")
            _isIndexingMedia.value = false
            _statusBanner.value = if (prefs.value.language == AppLanguage.AR) {
                "تمت فهرسة $count صورة جديدة محلياً"
            } else {
                "Indexed $count new photos locally"
            }
        }
    }

    fun indexSafFolder(treeUri: Uri) {
        if (_isIndexingMedia.value) return
        _isIndexingMedia.value = true
        viewModelScope.launch {
            val count = mediaIndexer.indexSafFolder(treeUri)
            _mediaSearchResults.value = mediaIndexer.searchMedia("")
            _isIndexingMedia.value = false
            _statusBanner.value = if (prefs.value.language == AppLanguage.AR) {
                "تمت فهرسة $count ملف من المجلد"
            } else {
                "Indexed $count files from folder"
            }
        }
    }

    fun saveDirectFileToVault(uri: Uri) {
        viewModelScope.launch {
            val saved = vaultRepo.saveUriToVaultAndIndex(uri, "VAULT_DIRECT", 0L) { file, name, mime ->
                mediaIndexer.indexSingleFileOrPhoto(file, name, mime)
            }
            _mediaSearchResults.value = mediaIndexer.searchMedia("")
            _statusBanner.value = if (saved != null) {
                if (prefs.value.language == AppLanguage.AR) {
                    "تم حفظ \"${saved.displayName}\" في قاعدة البيانات المحلية"
                } else {
                    "Saved \"${saved.displayName}\" into local vault database"
                }
            } else {
                if (prefs.value.language == AppLanguage.AR) "تعذر حفظ الملف" else "Could not import file"
            }
        }
    }

    fun searchLocalMedia(query: String) {
        viewModelScope.launch {
            _mediaSearchResults.value = mediaIndexer.searchMedia(query)
        }
    }

    fun downloadModel(model: LocalModelEntity) {
        _hardwareInfo.value = modelManager.inspectHardware()
        val result = modelManager.enqueueModelDownload(model)
        val isAr = prefs.value.language == AppLanguage.AR
        _statusBanner.value = when (result) {
            DownloadStartResult.STARTED -> if (isAr) {
                "بدأ تحميل ${model.name} في الخلفية"
            } else {
                "Downloading ${model.name} in background"
            }
            DownloadStartResult.INSUFFICIENT_STORAGE -> if (isAr) {
                "مساحة التخزين غير كافية لتحميل ${model.name}"
            } else {
                "Not enough free storage to download ${model.name}"
            }
            DownloadStartResult.INVALID_URL -> if (isAr) {
                "رابط التحميل المباشر غير صالح"
            } else {
                "Invalid direct download URL"
            }
        }
    }

    fun cancelModelDownload(modelId: String) {
        modelManager.cancelModelDownload(modelId)
        val isAr = prefs.value.language == AppLanguage.AR
        _statusBanner.value = if (isAr) "تم إلغاء التحميل" else "Download cancelled"
    }

    fun addAndDownloadCustomModel(name: String, url: String) {
        viewModelScope.launch {
            val created = modelManager.addCustomUrlModel(name, url)
            if (created != null) {
                downloadModel(created)
            } else {
                val isAr = prefs.value.language == AppLanguage.AR
                _statusBanner.value = if (isAr) {
                    "تأكد من صحة اسم النموذج ورابط https://"
                } else {
                    "Enter a valid model name and https:// URL"
                }
            }
        }
    }

    fun deleteDownloadedModel(model: LocalModelEntity) {
        viewModelScope.launch {
            val deleted = modelManager.deleteDownloadedModel(model)
            if (deleted) {
                if (prefs.value.activeAiModelId == model.id) {
                    prefsRepo.updateActiveAiModel(LocalModelManager.BUILTIN_HYBRID_ID, "")
                }
                _hardwareInfo.value = modelManager.inspectHardware()
                val isAr = prefs.value.language == AppLanguage.AR
                _statusBanner.value = if (isAr) {
                    "تم حذف ${model.name} وتوفير المساحة"
                } else {
                    "Deleted ${model.name} and freed storage"
                }
            }
        }
    }

    fun selectActiveModel(model: LocalModelEntity) {
        if (!model.isInstalled) return
        viewModelScope.launch {
            prefsRepo.updateActiveAiModel(model.id, model.localFilePath)
            val isAr = prefs.value.language == AppLanguage.AR
            _statusBanner.value = if (isAr) {
                "تم تفعيل النموذج: ${model.name}"
            } else {
                "Activated model: ${model.name}"
            }
        }
    }

    fun saveHuggingFaceToken(token: String) {
        viewModelScope.launch {
            prefsRepo.updateHuggingFaceToken(token)
            val isAr = prefs.value.language == AppLanguage.AR
            _statusBanner.value = if (token.isBlank()) {
                if (isAr) "تم مسح رمز Hugging Face" else "Hugging Face token cleared"
            } else {
                if (isAr) "تم حفظ رمز Hugging Face محلياً" else "Hugging Face token saved locally"
            }
        }
    }

    // --- Settings, Themes, Time Preferences & Backup ---

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.updateLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.updateThemeMode(mode) }
    }

    fun setThemePalette(palette: AppThemePalette) {
        viewModelScope.launch { prefsRepo.updateThemePalette(palette) }
    }

    fun setThemeSchedule(
        schedule: ThemeSwitchSchedule,
        dayPalette: AppThemePalette,
        nightPalette: AppThemePalette,
        dayStartHour: Int,
        nightStartHour: Int,
    ) {
        viewModelScope.launch {
            prefsRepo.updateThemeSchedule(schedule, dayPalette, nightPalette, dayStartHour, nightStartHour)
        }
    }

    fun updateLocationCoords(lat: Double, lon: Double) {
        viewModelScope.launch { prefsRepo.updateLocationCoords(lat, lon) }
    }

    fun setTimeFormatPref(pref: TimeFormatPref) {
        viewModelScope.launch { prefsRepo.updateTimeFormatPref(pref) }
    }

    fun setTimezoneRule(rule: TimezoneRule) {
        viewModelScope.launch { prefsRepo.updateTimezoneRule(rule) }
    }

    fun setPeriodHours(morning: Int, noon: Int, afternoon: Int, evening: Int, night: Int) {
        viewModelScope.launch { prefsRepo.updatePeriodHours(morning, noon, afternoon, evening, night) }
    }

    fun setShowHijri(show: Boolean) {
        viewModelScope.launch { prefsRepo.updateShowHijri(show) }
    }

    fun setNotificationPrivacy(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.updateNotificationPrivacy(enabled) }
    }

    fun setQuietHours(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        allowWakeup: Boolean,
    ) {
        viewModelScope.launch {
            prefsRepo.updateQuietHours(enabled, startHour, startMinute, endHour, endMinute, allowWakeup)
        }
    }

    fun setDefaultVibrate(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.updateDefaultVibrate(enabled) }
    }

    fun setAutoLockMinutes(minutes: Int) {
        viewModelScope.launch { prefsRepo.updateAutoLockMinutes(minutes) }
    }

    fun exportEncryptedBackup(
        targetUri: Uri,
        passphrase: String,
        successMsg: String,
        failMsg: String,
    ) {
        viewModelScope.launch {
            val ok = runCatching {
                val payload = backupRepo.createEncryptedBackup(passphrase)
                getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open stream")
                true
            }.getOrDefault(false)
            _statusBanner.value = if (ok) successMsg else failMsg
        }
    }

    fun importEncryptedBackup(
        sourceUri: Uri,
        passphrase: String,
        successMsg: String,
        failMsg: String,
    ) {
        viewModelScope.launch {
            val ok = runCatching {
                val payload = getApplication<Application>().contentResolver.openInputStream(sourceUri)?.use { input ->
                    input.bufferedReader().readText()
                } ?: error("Cannot read backup")
                backupRepo.restoreEncryptedBackup(payload, passphrase)
                true
            }.getOrDefault(false)
            _statusBanner.value = if (ok) successMsg else failMsg
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            val tasks = allTasks.value
            tasks.forEach { alarmScheduler.cancelForTask(it.id) }
            backupRepo.wipeAllDatabaseTables(getApplication())
            prefsRepo.clearAll()
            _aiMessages.value = emptyList()
            _mediaSearchResults.value = emptyList()
            _authState.value = AuthUiState(isUnlocked = false)
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        stopAllAudio()
        modelManager.releaseActiveInference()
        super.onCleared()
    }
}
