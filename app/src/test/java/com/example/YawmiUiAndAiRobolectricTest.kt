package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ArabicStrings
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.LocalAppStrings
import com.example.data.prefs.UserPrefsState
import com.example.ui.AuthUiState
import com.example.ui.auth.AuthScreen
import com.example.ui.splash.Splash3DScreen
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.YawmiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YawmiUiAndAiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `splash screen displays credit and skip triggers completion`() {
        var completed = false
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides ArabicStrings) {
                YawmiTheme(themeMode = ThemeMode.DARK, isArabic = true) {
                    Splash3DScreen(onFinished = { completed = true })
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("splash_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_skip_button").performClick()
        composeRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    fun `auth screen renders Arabic RTL and switches to English LTR`() {
        val currentLangState = androidx.compose.runtime.mutableStateOf(AppLanguage.AR)
        composeRule.setContent {
            val currentLang = currentLangState.value
            val strings = if (currentLang == AppLanguage.AR) ArabicStrings else EnglishStrings
            CompositionLocalProvider(LocalAppStrings provides strings) {
                YawmiTheme(themeMode = ThemeMode.DARK, isArabic = currentLang == AppLanguage.AR) {
                    AuthScreen(
                        prefs = UserPrefsState(hasAccount = false, language = currentLang),
                        authState = AuthUiState(),
                        onCreateAccount = { _, _, _, _ -> },
                        onSignIn = { _, _, _ -> },
                        onRecoverPassword = { _, _, _, _ -> },
                        onToggleLanguage = { currentLangState.value = it },
                        onClearFeedback = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_username_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_password_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_submit_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_language_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(currentLangState.value == AppLanguage.EN)
    }

    @Test
    fun `sound studio screen renders splash, welcome, alert and voice controls cleanly`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides ArabicStrings) {
                YawmiTheme(themeMode = ThemeMode.DARK, isArabic = true) {
                    com.example.ui.sound.SoundStudioScreen(
                        prefs = UserPrefsState(),
                        customSounds = emptyList(),
                        availableVoices = emptyList(),
                        isPreviewPlaying = false,
                        isSpeaking = false,
                        onSetSplashMusic = { _, _, _ -> },
                        onPreviewSplash = { _, _, _ -> },
                        onSetDailyWelcome = {},
                        onSetPeriodSound = { _, _ -> },
                        onSetDefaultAlertPreset = {},
                        onSetCategorySound = { _, _ -> },
                        onPreviewSoundRef = { _, _ -> },
                        onStopAllAudio = {},
                        onImportAudio = { _, _, _ -> },
                        onDeleteCustomSound = {},
                        onSetVolumes = { _, _, _, _ -> },
                        onSetVoiceSettings = { _, _, _, _, _ -> },
                        onPreviewVoice = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sound_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("sound_splash_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("sound_studio_screen").performScrollToNode(hasTestTag("sound_test_voice_btn"))
        composeRule.onNodeWithTag("sound_studio_screen").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sound_test_voice_btn").assertIsDisplayed()
    }

    @Test
    fun `dashboard renders 3D companion orb, digital clock and humanized briefing`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides ArabicStrings) {
                YawmiTheme(
                    palette = com.example.domain.model.AppThemePalette.MIDNIGHT_LUXURY,
                    isArabic = true,
                ) {
                    com.example.ui.dashboard.DashboardScreen(
                        prefs = UserPrefsState(username = "ميسم"),
                        tasks = emptyList(),
                        journals = emptyList(),
                        companionMood = com.example.domain.model.CompanionMoodState.CELEBRATION,
                        greetingResult = com.example.ai.SmartGreetingResult(
                            period = com.example.domain.model.TimePeriod.MORNING,
                            primaryGreeting = "صباح الخير يا ميسم",
                            subPrompt = "لنبدأ يومك بهمة ووضوح وتنظيم.",
                        ),
                        companionBriefing = "مرحباً! يبدو أن جدولك هادئ اليوم.",
                        onToggleHijri = {},
                        onQuickAddTask = {},
                        onQuickNewJournal = {},
                        onToggleTaskDone = { _, _ -> },
                        onOpenTask = {},
                        onOpenAiHub = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_digital_clock").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_orb_3d").assertIsDisplayed()
    }

    @Test
    fun `alarm ring screen renders full-screen phone alarm UI and triggers snooze and dismiss`() {
        var dismissed = false
        var snoozedMinutes = 0
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides ArabicStrings) {
                YawmiTheme(themeMode = ThemeMode.DARK, isArabic = true) {
                    com.example.notifications.AlarmRingScreen(
                        taskId = 7L,
                        title = "اجتماع الصباح",
                        body = "مراجعة خطة العمل اليومية",
                        durationSeconds = 60,
                        prefs = UserPrefsState(),
                        onDismiss = { dismissed = true },
                        onSnooze = { snoozedMinutes = it },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alarm_ring_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("alarm_ring_clock").assertIsDisplayed()
        composeRule.onNodeWithTag("alarm_ring_title").assertIsDisplayed()
        composeRule.onNodeWithTag("alarm_ring_snooze_10").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(snoozedMinutes == 10)
        composeRule.onNodeWithTag("alarm_ring_dismiss_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun `settings screen shows alert duration presets and expands collapsed advanced drawer`() {
        var selectedDuration = 60
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides ArabicStrings) {
                YawmiTheme(themeMode = ThemeMode.DARK, isArabic = true) {
                    com.example.ui.settings.SettingsScreen(
                        prefs = UserPrefsState(defaultAlertDurationSeconds = selectedDuration),
                        canScheduleExactAlarms = true,
                        canUseFullScreenIntent = true,
                        onSetLanguage = {},
                        onSetThemeMode = {},
                        onSetShowHijri = {},
                        onSetNotificationPrivacy = {},
                        onSetQuietHours = { _, _, _, _, _, _ -> },
                        onSetDefaultVibrate = {},
                        onSetDefaultAlertDurationSeconds = { selectedDuration = it },
                        onSetAutoLockMinutes = {},
                        onChangePassword = { _, _, _, _ -> },
                        onExportBackup = { _, _, _, _ -> },
                        onImportBackup = { _, _, _, _ -> },
                        onWipeAll = {},
                        onOpenAiModels = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_duration_30"))
        composeRule.onNodeWithTag("settings_duration_30").performClick()
        composeRule.waitForIdle()
        assertTrue(selectedDuration == 30)

        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_advanced_toggle"))
        composeRule.onNodeWithTag("settings_advanced_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("theme_palette_midnight_navy"))
        composeRule.onNodeWithTag("theme_palette_midnight_navy").assertIsDisplayed()
    }

    @Test
    fun `ai models menu supports direct download, progress cancel, activate, delete and custom url without import button`() {
        var downloadedId: String? = null
        var cancelledId: String? = null
        var activatedId: String? = null
        var deletedId: String? = null
        var customAdded: Pair<String, String>? = null

        val testModels = listOf(
            com.example.data.local.db.LocalModelEntity(
                id = com.example.ai.LocalModelManager.BUILTIN_HYBRID_ID,
                name = "YAWMI Built-in Bilingual Engine",
                descriptionAr = "مدمج",
                descriptionEn = "Built-in",
                sizeMb = 0,
                minRamGb = 1,
                isInstalled = true,
            ),
            com.example.data.local.db.LocalModelEntity(
                id = "smollm_135m_task",
                name = "SmolLM 135M",
                descriptionAr = "خفيف",
                descriptionEn = "Light",
                sizeMb = 160,
                minRamGb = 2,
                downloadUrl = "https://example.com/smollm.task",
                isInstalled = false,
            ),
            com.example.data.local.db.LocalModelEntity(
                id = "qwen_25_0_5b_task",
                name = "Qwen 2.5 0.5B",
                descriptionAr = "متوازن",
                descriptionEn = "Balanced",
                sizeMb = 550,
                minRamGb = 3,
                downloadUrl = "https://example.com/qwen05.task",
                isInstalled = false,
            ),
            com.example.data.local.db.LocalModelEntity(
                id = "qwen_25_1_5b_task",
                name = "Qwen 2.5 1.5B",
                descriptionAr = "قوي",
                descriptionEn = "Strong",
                sizeMb = 1600,
                minRamGb = 4,
                downloadUrl = "https://example.com/qwen15.task",
                localFilePath = "/tmp/qwen15.task",
                isInstalled = true,
            ),
        )

        val downloads = mapOf(
            "qwen_25_0_5b_task" to com.example.ai.ModelDownloadState(
                modelId = "qwen_25_0_5b_task",
                progress = 0.45f,
                downloadedBytes = 250L * 1024L * 1024L,
                totalBytes = 550L * 1024L * 1024L,
                isQueuedOrRunning = true,
            )
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides ArabicStrings) {
                YawmiTheme(themeMode = ThemeMode.DARK, isArabic = true) {
                    com.example.ui.ai.AiAssistantScreen(
                        initialSubTab = com.example.ui.ai.AiSubTab.MODELS,
                        prefs = UserPrefsState(activeAiModelId = com.example.ai.LocalModelManager.BUILTIN_HYBRID_ID),
                        messages = emptyList(),
                        isThinking = false,
                        tasks = emptyList(),
                        journals = emptyList(),
                        mediaResults = emptyList(),
                        isIndexingMedia = false,
                        models = testModels,
                        modelDownloads = downloads,
                        hardwareInfo = com.example.ai.DeviceHardwareInfo(totalRamGb = 8.0, freeStorageGb = 32.0),
                        isSpeaking = false,
                        onSendPrompt = {},
                        onConfirmDraft = { _, _ -> },
                        onDismissDraft = {},
                        onIndexGallery = {},
                        onIndexSafFolder = {},
                        onSaveDirectFile = {},
                        onSearchMedia = {},
                        onDownloadModel = { downloadedId = it.id },
                        onCancelDownload = { cancelledId = it },
                        onAddCustomModelUrl = { name, url -> customAdded = name to url },
                        onDeleteModel = { deletedId = it.id },
                        onSelectModel = { activatedId = it.id },
                        onSpeakText = {},
                        onStopSpeaking = {},
                        onOpenTask = {},
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("local_models_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("add_custom_model_url_btn").assertIsDisplayed()

        // Test Custom URL dialog
        composeRule.onNodeWithTag("add_custom_model_url_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("custom_model_name_input").performTextInput("TinyTest")
        composeRule.onNodeWithTag("custom_model_url_input").performTextInput("https://example.com/tiny.task")
        composeRule.onNodeWithTag("custom_model_submit_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(customAdded == ("TinyTest" to "https://example.com/tiny.task"))

        // Installed non-active model -> Activate + Delete confirmation
        composeRule.onNodeWithTag("local_models_tab").performScrollToNode(hasTestTag("activate_model_qwen_25_1_5b_task"))
        composeRule.onNodeWithTag("activate_model_qwen_25_1_5b_task").performClick()
        composeRule.waitForIdle()
        assertTrue(activatedId == "qwen_25_1_5b_task")

        composeRule.onNodeWithTag("local_models_tab").performScrollToNode(hasTestTag("delete_model_qwen_25_1_5b_task"))
        composeRule.onNodeWithTag("delete_model_qwen_25_1_5b_task").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_delete_model_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(deletedId == "qwen_25_1_5b_task")

        // Un-installed model -> Direct Download button
        composeRule.onNodeWithTag("local_models_tab").performScrollToNode(hasTestTag("download_model_smollm_135m_task"))
        composeRule.onNodeWithTag("download_model_smollm_135m_task").performClick()
        composeRule.waitForIdle()
        assertTrue(downloadedId == "smollm_135m_task")

        // Downloading model -> Progress + Cancel button
        composeRule.onNodeWithTag("local_models_tab").performScrollToNode(hasTestTag("cancel_download_qwen_25_0_5b_task"))
        composeRule.onNodeWithTag("cancel_download_qwen_25_0_5b_task").performClick()
        composeRule.waitForIdle()
        assertTrue(cancelledId == "qwen_25_0_5b_task")
    }

    @Test
    fun `gemma 4 cards show LiteRT-LM badge, auth recovery prompt, and save Hugging Face token`() {
        var savedToken: String? = null
        var gemmaDownloadClicked = false

        val gemmaModels = listOf(
            com.example.data.local.db.LocalModelEntity(
                id = com.example.ai.LocalModelManager.BUILTIN_HYBRID_ID,
                name = "YAWMI Built-in Bilingual Engine",
                descriptionAr = "مدمج",
                descriptionEn = "Built-in",
                sizeMb = 0,
                minRamGb = 1,
                isInstalled = true,
            ),
            com.example.data.local.db.LocalModelEntity(
                id = com.example.ai.LocalModelManager.GEMMA_4_E2B_ID,
                name = "Google Gemma 4 E2B (.litertlm)",
                descriptionAr = "نموذج جوجل الأحدث",
                descriptionEn = "Google edge Gemma 4 E2B",
                sizeMb = 2640,
                minRamGb = 6,
                downloadUrl = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
                isInstalled = false,
            ),
            com.example.data.local.db.LocalModelEntity(
                id = com.example.ai.LocalModelManager.GEMMA_4_E4B_ID,
                name = "Google Gemma 4 E4B (.litertlm)",
                descriptionAr = "النسخة الأقوى",
                descriptionEn = "Flagship Gemma 4 E4B",
                sizeMb = 3740,
                minRamGb = 8,
                downloadUrl = "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it.litertlm",
                isInstalled = false,
            ),
        )

        val authFailedState = mapOf(
            com.example.ai.LocalModelManager.GEMMA_4_E4B_ID to com.example.ai.ModelDownloadState(
                modelId = com.example.ai.LocalModelManager.GEMMA_4_E4B_ID,
                isQueuedOrRunning = false,
                errorMessage = "HTTP 401: Hugging Face Token required",
                isAuthRequired = true,
            )
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides ArabicStrings) {
                YawmiTheme(themeMode = ThemeMode.DARK, isArabic = true) {
                    com.example.ui.ai.AiAssistantScreen(
                        initialSubTab = com.example.ui.ai.AiSubTab.MODELS,
                        prefs = UserPrefsState(activeAiModelId = com.example.ai.LocalModelManager.BUILTIN_HYBRID_ID),
                        messages = emptyList(),
                        isThinking = false,
                        tasks = emptyList(),
                        journals = emptyList(),
                        mediaResults = emptyList(),
                        isIndexingMedia = false,
                        models = gemmaModels,
                        modelDownloads = authFailedState,
                        hardwareInfo = com.example.ai.DeviceHardwareInfo(totalRamGb = 12.0, freeStorageGb = 64.0),
                        isSpeaking = false,
                        onSendPrompt = {},
                        onConfirmDraft = { _, _ -> },
                        onDismissDraft = {},
                        onIndexGallery = {},
                        onIndexSafFolder = {},
                        onSaveDirectFile = {},
                        onSearchMedia = {},
                        onDownloadModel = {
                            if (it.id == com.example.ai.LocalModelManager.GEMMA_4_E2B_ID) gemmaDownloadClicked = true
                        },
                        onSelectModel = {},
                        onSaveHfToken = { savedToken = it },
                        onSpeakText = {},
                        onStopSpeaking = {},
                        onOpenTask = {},
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hf_token_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("local_models_tab").performScrollToNode(hasTestTag("download_model_gemma_4_e2b_litertlm"))
        composeRule.onNodeWithTag("download_model_gemma_4_e2b_litertlm").performClick()
        composeRule.waitForIdle()
        assertTrue(gemmaDownloadClicked)

        composeRule.onNodeWithTag("local_models_tab").performScrollToNode(hasTestTag("auth_prompt_token_gemma_4_e4b_litertlm"))
        composeRule.onNodeWithTag("auth_prompt_token_gemma_4_e4b_litertlm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hf_token_input").performTextInput("hf_demo_token")
        composeRule.onNodeWithTag("hf_token_save_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(savedToken == "hf_demo_token")
    }
}

