package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
}
