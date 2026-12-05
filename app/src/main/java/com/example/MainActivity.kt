package com.example

import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ArabicStrings
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.local.db.TaskEntity
import com.example.data.repository.DecryptedJournal
import com.example.ui.YawmiViewModel
import com.example.ui.ai.AiAssistantScreen
import com.example.ui.ai.AiSubTab
import com.example.ui.auth.AuthScreen
import com.example.ui.calendar.CalendarScreen
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.insights.AnalyticsScreen
import com.example.ui.insights.SearchArchiveScreen
import com.example.ui.journals.JournalEditorBottomSheet
import com.example.ui.journals.JournalsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.sound.SoundStudioScreen
import com.example.ui.splash.Splash3DScreen
import com.example.ui.tasks.TaskEditorBottomSheet
import com.example.ui.tasks.TasksScreen
import com.example.ui.theme.LuxuryAtmosphereBackground
import com.example.ui.theme.SunriseSunsetCalculator
import com.example.ui.theme.YawmiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YawmiAppRoot()
        }
    }
}

enum class PrimaryTab { DASHBOARD, CALENDAR, TASKS, JOURNALS, AI }
enum class SecondaryPage { NONE, SEARCH, ANALYTICS, SOUND_STUDIO, SETTINGS }
private enum class AppShellStage { SPLASH, AUTH, HOME }

private data class NavRouteKey(
    val secondaryPage: SecondaryPage,
    val activeTab: PrimaryTab,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YawmiAppRoot(
    viewModel: YawmiViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val tasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val journals by viewModel.allJournals.collectAsStateWithLifecycle()
    val attachments by viewModel.allAttachments.collectAsStateWithLifecycle()
    val mediaResults by viewModel.mediaSearchResults.collectAsStateWithLifecycle()
    val models by viewModel.localModels.collectAsStateWithLifecycle()
    val modelDownloads by viewModel.modelDownloads.collectAsStateWithLifecycle()
    val customSounds by viewModel.customSounds.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val isAiThinking by viewModel.isAiThinking.collectAsStateWithLifecycle()
    val isIndexingMedia by viewModel.isIndexingMedia.collectAsStateWithLifecycle()
    val hardwareInfo by viewModel.hardwareInfo.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isPreviewPlaying by viewModel.isPreviewPlaying.collectAsStateWithLifecycle()
    val companionMood by viewModel.companionMood.collectAsStateWithLifecycle()
    val greetingTick by viewModel.greetingTick.collectAsStateWithLifecycle()
    val timeSyncPulse by viewModel.timeSyncPulse.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(PrimaryTab.DASHBOARD) }
    var aiInitialSubTab by remember { mutableStateOf(AiSubTab.CHAT) }
    var secondaryPage by remember { mutableStateOf(SecondaryPage.NONE) }
    var topMenuExpanded by remember { mutableStateOf(false) }

    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showTaskSheet by remember { mutableStateOf(false) }
    var taskInitialMillis by remember { mutableStateOf(System.currentTimeMillis() + 3_600_000L) }

    var editingJournal by remember { mutableStateOf<DecryptedJournal?>(null) }
    var showJournalSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Auto-lock & time sync lifecycle observer
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Live system clock/timezone/date/locale change listener
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                viewModel.pulseSystemClock()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    // Request POST_NOTIFICATIONS + trigger optional daily welcome audio once unlocked
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {}
    LaunchedEffect(authState.isUnlocked) {
        if (authState.isUnlocked) {
            viewModel.playDailyWelcomeIfEnabled()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val isArabic = prefs.language == AppLanguage.AR
    val appStrings = if (isArabic) ArabicStrings else EnglishStrings
    val isSystemDark = isSystemInDarkTheme()
    val effectivePalette = remember(prefs, isSystemDark, timeSyncPulse) {
        SunriseSunsetCalculator.resolveEffectivePalette(prefs, isSystemDark, timeSyncPulse)
    }
    val use24Hour = DateUtils.is24HourEffective(context, prefs.timeFormatPref)
    val canUseFullScreenIntent = remember(timeSyncPulse, secondaryPage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.canUseFullScreenIntent() ?: true
        } else true
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        YawmiTheme(
            themeMode = prefs.themeMode,
            palette = effectivePalette,
            isArabic = isArabic,
        ) {
            val shellStage = when {
                showSplash -> AppShellStage.SPLASH
                !authState.isUnlocked -> AppShellStage.AUTH
                else -> AppShellStage.HOME
            }

            AnimatedContent(
                targetState = shellStage,
                transitionSpec = {
                    (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(340, easing = FastOutSlowInEasing)))
                        .togetherWith(fadeOut(tween(220)))
                },
                label = "app_shell_transition",
            ) { stage ->
                when (stage) {
                    AppShellStage.SPLASH -> {
                        Splash3DScreen(
                            onStartSplashMusic = viewModel::playSplashMusicIfEnabled,
                            onStopSplashMusic = viewModel::stopAllAudio,
                            onFinished = { showSplash = false },
                        )
                    }

                    AppShellStage.AUTH -> {
                        AuthScreen(
                            prefs = prefs,
                            authState = authState,
                            onCreateAccount = viewModel::registerAccount,
                            onSignIn = viewModel::signIn,
                            onRecoverPassword = viewModel::recoverPassword,
                            onToggleLanguage = viewModel::setLanguage,
                            onClearFeedback = viewModel::clearAuthFeedback,
                        )
                    }

                    AppShellStage.HOME -> {
                        if (secondaryPage != SecondaryPage.NONE) {
                            BackHandler { secondaryPage = SecondaryPage.NONE }
                        }

                        LuxuryAtmosphereBackground {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val useNavRail = maxWidth >= 600.dp

                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (useNavRail && secondaryPage == SecondaryPage.NONE) {
                                        NavigationRail(
                                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        ) {
                                            PrimaryTab.entries.forEach { tab ->
                                                NavigationRailItem(
                                                    selected = activeTab == tab,
                                                    onClick = { activeTab = tab },
                                                    icon = { Icon(tabIcon(tab), contentDescription = tabLabel(tab, appStrings)) },
                                                    label = { Text(tabLabel(tab, appStrings)) },
                                                )
                                            }
                                        }
                                    }

                                    Scaffold(
                                        containerColor = Color.Transparent,
                                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                        snackbarHost = { SnackbarHost(snackbarHostState) },
                                        topBar = {
                                            TopAppBar(
                                                colors = TopAppBarDefaults.topAppBarColors(
                                                    containerColor = Color.Transparent,
                                                ),
                                                navigationIcon = {
                                                    if (secondaryPage != SecondaryPage.NONE) {
                                                        IconButton(onClick = { secondaryPage = SecondaryPage.NONE }) {
                                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                                        }
                                                    }
                                                },
                                                title = {
                                                    val titleText = when (secondaryPage) {
                                                        SecondaryPage.SEARCH -> appStrings.searchAllTitle
                                                        SecondaryPage.ANALYTICS -> appStrings.analyticsTitle
                                                        SecondaryPage.SOUND_STUDIO -> appStrings.soundStudioTitle
                                                        SecondaryPage.SETTINGS -> appStrings.settingsTitle
                                                        SecondaryPage.NONE -> when (activeTab) {
                                                            PrimaryTab.DASHBOARD -> appStrings.appName
                                                            PrimaryTab.CALENDAR -> appStrings.calendarTitle
                                                            PrimaryTab.TASKS -> appStrings.tasksScreenTitle
                                                            PrimaryTab.JOURNALS -> appStrings.journalsTitle
                                                            PrimaryTab.AI -> appStrings.aiTitle
                                                        }
                                                    }
                                                    Text(titleText, fontWeight = FontWeight.Bold)
                                                },
                                                actions = {
                                                    IconButton(
                                                        onClick = { secondaryPage = SecondaryPage.SEARCH },
                                                        modifier = Modifier.testTag("topbar_search_btn"),
                                                    ) {
                                                        Icon(Icons.Filled.Search, contentDescription = appStrings.navSearch)
                                                    }
                                                    IconButton(
                                                        onClick = { secondaryPage = SecondaryPage.SETTINGS },
                                                        modifier = Modifier.testTag("topbar_settings_btn"),
                                                    ) {
                                                        Icon(Icons.Filled.Settings, contentDescription = appStrings.navSettings)
                                                    }
                                                    Box {
                                                        IconButton(
                                                            onClick = { topMenuExpanded = true },
                                                            modifier = Modifier.testTag("topbar_more_btn"),
                                                        ) {
                                                            Icon(Icons.Filled.MoreVert, contentDescription = appStrings.moreToolsTitle)
                                                        }
                                                        DropdownMenu(
                                                            expanded = topMenuExpanded,
                                                            onDismissRequest = { topMenuExpanded = false },
                                                        ) {
                                                            DropdownMenuItem(
                                                                text = { Text(appStrings.navSoundStudio) },
                                                                leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null) },
                                                                onClick = {
                                                                    topMenuExpanded = false
                                                                    secondaryPage = SecondaryPage.SOUND_STUDIO
                                                                },
                                                                modifier = Modifier.testTag("topbar_sound_studio_btn"),
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text(appStrings.navAssistantHub) },
                                                                leadingIcon = { Icon(Icons.Filled.Psychology, contentDescription = null) },
                                                                onClick = {
                                                                    topMenuExpanded = false
                                                                    secondaryPage = SecondaryPage.NONE
                                                                    aiInitialSubTab = AiSubTab.ASSISTANT_HUB
                                                                    activeTab = PrimaryTab.AI
                                                                },
                                                                modifier = Modifier.testTag("topbar_assistant_hub_btn"),
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text(appStrings.navAnalytics) },
                                                                leadingIcon = { Icon(Icons.Filled.Analytics, contentDescription = null) },
                                                                onClick = {
                                                                    topMenuExpanded = false
                                                                    secondaryPage = SecondaryPage.ANALYTICS
                                                                },
                                                                modifier = Modifier.testTag("topbar_analytics_btn"),
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text(appStrings.lockAppNow) },
                                                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                                                onClick = {
                                                                    topMenuExpanded = false
                                                                    viewModel.lockNow()
                                                                },
                                                                modifier = Modifier.testTag("topbar_lock_btn"),
                                                            )
                                                        }
                                                    }
                                                },
                                            )
                                        },
                                        bottomBar = {
                                            if (!useNavRail && secondaryPage == SecondaryPage.NONE) {
                                                NavigationBar(
                                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                                ) {
                                                    PrimaryTab.entries.forEach { tab ->
                                                        NavigationBarItem(
                                                            selected = activeTab == tab,
                                                            onClick = {
                                                                if (tab == PrimaryTab.AI) aiInitialSubTab = AiSubTab.CHAT
                                                                activeTab = tab
                                                            },
                                                            icon = { Icon(tabIcon(tab), contentDescription = tabLabel(tab, appStrings)) },
                                                            label = { Text(tabLabel(tab, appStrings), maxLines = 1) },
                                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                    ) { innerPadding ->
                                        val layoutDir = LocalLayoutDirection.current
                                        val currentRoute = NavRouteKey(secondaryPage, activeTab)

                                        AnimatedContent(
                                            targetState = currentRoute,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(innerPadding),
                                            transitionSpec = {
                                                val isRtl = layoutDir == LayoutDirection.Rtl
                                                val rtlMultiplier = if (isRtl) -1 else 1
                                                val enteringSecondary = targetState.secondaryPage != SecondaryPage.NONE &&
                                                    initialState.secondaryPage == SecondaryPage.NONE
                                                val leavingSecondary = targetState.secondaryPage == SecondaryPage.NONE &&
                                                    initialState.secondaryPage != SecondaryPage.NONE

                                                val dir = when {
                                                    enteringSecondary -> 1
                                                    leavingSecondary -> -1
                                                    targetState.activeTab.ordinal > initialState.activeTab.ordinal -> 1
                                                    targetState.activeTab.ordinal < initialState.activeTab.ordinal -> -1
                                                    else -> 1
                                                } * rtlMultiplier

                                                val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
                                                    durationMillis = 260,
                                                    easing = FastOutSlowInEasing,
                                                )
                                                val fadeSpec = tween<Float>(durationMillis = 240)

                                                (slideInHorizontally(slideSpec) { fullWidth -> (fullWidth * 0.22f * dir).toInt() } +
                                                    fadeIn(fadeSpec) +
                                                    scaleIn(initialScale = 0.985f, animationSpec = fadeSpec))
                                                    .togetherWith(
                                                        slideOutHorizontally(slideSpec) { fullWidth -> (-fullWidth * 0.14f * dir).toInt() } +
                                                            fadeOut(tween(180))
                                                    )
                                                    .using(SizeTransform(clip = false))
                                            },
                                            label = "main_nav_transition",
                                        ) { route ->
                                            when (route.secondaryPage) {
                                                SecondaryPage.SEARCH -> SearchArchiveScreen(
                                                    tasks = tasks,
                                                    journals = journals,
                                                    media = mediaResults,
                                                    language = prefs.language,
                                                    onOpenTask = {
                                                        editingTask = it
                                                        showTaskSheet = true
                                                    },
                                                    onOpenJournal = {
                                                        editingJournal = it
                                                        showJournalSheet = true
                                                    },
                                                )
                                                SecondaryPage.ANALYTICS -> AnalyticsScreen(
                                                    tasks = tasks,
                                                    journals = journals,
                                                    language = prefs.language,
                                                )
                                                SecondaryPage.SOUND_STUDIO -> SoundStudioScreen(
                                                    prefs = prefs,
                                                    customSounds = customSounds,
                                                    availableVoices = availableVoices,
                                                    isPreviewPlaying = isPreviewPlaying,
                                                    isSpeaking = isSpeaking,
                                                    onSetSplashMusic = viewModel::setSplashMusic,
                                                    onPreviewSplash = viewModel::previewSplashAudio,
                                                    onSetDailyWelcome = viewModel::setDailyWelcomeMusic,
                                                    onSetPeriodSound = viewModel::setPeriodSound,
                                                    onSetDefaultAlertPreset = viewModel::setDefaultAlertPreset,
                                                    onSetCategorySound = viewModel::setCategorySound,
                                                    onPreviewSoundRef = viewModel::previewSoundRef,
                                                    onStopAllAudio = viewModel::stopAllAudio,
                                                    onImportAudio = viewModel::importCustomAudio,
                                                    onDeleteCustomSound = viewModel::deleteCustomSound,
                                                    onSetVolumes = viewModel::setVolumes,
                                                    onSetDefaultAlertDurationSeconds = viewModel::setDefaultAlertDurationSeconds,
                                                    onSetVoiceSettings = viewModel::setVoiceSettings,
                                                    onPreviewVoice = viewModel::previewVoice,
                                                )
                                                SecondaryPage.SETTINGS -> SettingsScreen(
                                                    prefs = prefs,
                                                    canScheduleExactAlarms = viewModel.alarmScheduler.canScheduleExactAlarms(),
                                                    canUseFullScreenIntent = canUseFullScreenIntent,
                                                    onSetLanguage = viewModel::setLanguage,
                                                    onSetThemeMode = viewModel::setThemeMode,
                                                    onSetThemePalette = viewModel::setThemePalette,
                                                    onSetThemeSchedule = viewModel::setThemeSchedule,
                                                    onUpdateLocationCoords = viewModel::updateLocationCoords,
                                                    onSetTimeFormatPref = viewModel::setTimeFormatPref,
                                                    onSetTimezoneRule = viewModel::setTimezoneRule,
                                                    onSetPeriodHours = viewModel::setPeriodHours,
                                                    onSetShowHijri = viewModel::setShowHijri,
                                                    onSetNotificationPrivacy = viewModel::setNotificationPrivacy,
                                                    onSetQuietHours = viewModel::setQuietHours,
                                                    onSetDefaultVibrate = viewModel::setDefaultVibrate,
                                                    onSetDefaultAlertDurationSeconds = viewModel::setDefaultAlertDurationSeconds,
                                                    onSetAutoLockMinutes = viewModel::setAutoLockMinutes,
                                                    onChangePassword = viewModel::changePassword,
                                                    onExportBackup = viewModel::exportEncryptedBackup,
                                                    onImportBackup = viewModel::importEncryptedBackup,
                                                    onWipeAll = viewModel::wipeAllData,
                                                    onOpenAiModels = {
                                                        secondaryPage = SecondaryPage.NONE
                                                        aiInitialSubTab = AiSubTab.MODELS
                                                        activeTab = PrimaryTab.AI
                                                    },
                                                    onOpenSoundStudio = { secondaryPage = SecondaryPage.SOUND_STUDIO },
                                                )
                                                SecondaryPage.NONE -> when (route.activeTab) {
                                                    PrimaryTab.DASHBOARD -> {
                                                        val greetingResult = remember(prefs, greetingTick, timeSyncPulse) {
                                                            viewModel.currentSmartGreeting(System.currentTimeMillis())
                                                        }
                                                        val briefing = remember(prefs, tasks, timeSyncPulse) {
                                                            viewModel.currentCompanionBriefing(System.currentTimeMillis())
                                                        }
                                                        DashboardScreen(
                                                            prefs = prefs,
                                                            tasks = tasks,
                                                            journals = journals,
                                                            companionMood = companionMood,
                                                            greetingResult = greetingResult,
                                                            companionBriefing = briefing,
                                                            isSpeaking = isSpeaking,
                                                            onSpeakBriefing = { txt -> viewModel.speakText(txt) },
                                                            onStopSpeaking = viewModel::stopSpeaking,
                                                            onRotateGreeting = viewModel::rotateGreeting,
                                                            onToggleHijri = viewModel::setShowHijri,
                                                            onQuickAddTask = {
                                                                editingTask = null
                                                                taskInitialMillis = System.currentTimeMillis() + 3_600_000L
                                                                showTaskSheet = true
                                                            },
                                                            onQuickNewJournal = {
                                                                editingJournal = null
                                                                showJournalSheet = true
                                                            },
                                                            onToggleTaskDone = viewModel::toggleTaskCompleted,
                                                            onOpenTask = {
                                                                editingTask = it
                                                                showTaskSheet = true
                                                            },
                                                            onOpenAiHub = {
                                                                aiInitialSubTab = AiSubTab.ASSISTANT_HUB
                                                                activeTab = PrimaryTab.AI
                                                            },
                                                            onOpenSoundStudio = { secondaryPage = SecondaryPage.SOUND_STUDIO },
                                                        )
                                                    }
                                                    PrimaryTab.CALENDAR -> CalendarScreen(
                                                        prefs = prefs,
                                                        tasks = tasks,
                                                        journals = journals,
                                                        onAddTaskAtMillis = { millis ->
                                                            editingTask = null
                                                            taskInitialMillis = millis
                                                            showTaskSheet = true
                                                        },
                                                        onOpenTask = {
                                                            editingTask = it
                                                            showTaskSheet = true
                                                        },
                                                        onRescheduleTask = viewModel::rescheduleTask,
                                                        onOpenJournal = {
                                                            editingJournal = it
                                                            showJournalSheet = true
                                                        },
                                                    )
                                                    PrimaryTab.TASKS -> TasksScreen(
                                                        tasks = tasks,
                                                        language = prefs.language,
                                                        use24Hour = use24Hour,
                                                        onAddTask = {
                                                            editingTask = null
                                                            taskInitialMillis = System.currentTimeMillis() + 3_600_000L
                                                            showTaskSheet = true
                                                        },
                                                        onEditTask = {
                                                            editingTask = it
                                                            showTaskSheet = true
                                                        },
                                                        onToggleCompleted = viewModel::toggleTaskCompleted,
                                                        onSnoozeTask = viewModel::snoozeTask,
                                                        onRescheduleToday = { t ->
                                                            viewModel.rescheduleTask(t, System.currentTimeMillis() + 3_600_000L)
                                                        },
                                                    )
                                                    PrimaryTab.JOURNALS -> JournalsScreen(
                                                        journals = journals,
                                                        attachments = attachments,
                                                        language = prefs.language,
                                                        onAddJournal = {
                                                            editingJournal = null
                                                            showJournalSheet = true
                                                        },
                                                        onEditJournal = {
                                                            editingJournal = it
                                                            showJournalSheet = true
                                                        },
                                                    )
                                                    PrimaryTab.AI -> AiAssistantScreen(
                                                        initialSubTab = aiInitialSubTab,
                                                        prefs = prefs,
                                                        messages = aiMessages,
                                                        isThinking = isAiThinking,
                                                        tasks = tasks,
                                                        journals = journals,
                                                        mediaResults = mediaResults,
                                                        isIndexingMedia = isIndexingMedia,
                                                        models = models,
                                                        modelDownloads = modelDownloads,
                                                        hardwareInfo = hardwareInfo,
                                                        isSpeaking = isSpeaking,
                                                        onSendPrompt = viewModel::sendAiPrompt,
                                                        onConfirmDraft = viewModel::confirmAiDraft,
                                                        onDismissDraft = viewModel::dismissAiDraft,
                                                        onIndexGallery = viewModel::indexGalleryPhotos,
                                                        onIndexSafFolder = viewModel::indexSafFolder,
                                                        onSaveDirectFile = viewModel::saveDirectFileToVault,
                                                        onSearchMedia = viewModel::searchLocalMedia,
                                                        onDownloadModel = viewModel::downloadModel,
                                                        onCancelDownload = viewModel::cancelModelDownload,
                                                        onAddCustomModelUrl = viewModel::addAndDownloadCustomModel,
                                                        onDeleteModel = viewModel::deleteDownloadedModel,
                                                        onSelectModel = viewModel::selectActiveModel,
                                                        onSaveHfToken = viewModel::saveHuggingFaceToken,
                                                        onSpeakText = { txt -> viewModel.speakText(txt) },
                                                        onStopSpeaking = viewModel::stopSpeaking,
                                                        onOpenTask = {
                                                            editingTask = it
                                                            showTaskSheet = true
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showTaskSheet) {
                            val existingAtts = editingTask?.let { t ->
                                attachments.filter { it.ownerType == "TASK" && it.ownerId == t.id }
                            }.orEmpty()
                            TaskEditorBottomSheet(
                                initialTask = editingTask,
                                initialDateMillis = taskInitialMillis,
                                existingAttachments = existingAtts,
                                language = prefs.language,
                                use24Hour = use24Hour,
                                defaultAlertDurationSeconds = prefs.defaultAlertDurationSeconds,
                                onDismiss = { showTaskSheet = false },
                                onSave = { task, uris ->
                                    viewModel.saveTask(task, uris) { showTaskSheet = false }
                                },
                                onDelete = { id ->
                                    viewModel.deleteTask(id)
                                    showTaskSheet = false
                                },
                                onDeleteAttachment = viewModel::deleteAttachment,
                            )
                        }

                        if (showJournalSheet) {
                            val existingAtts = editingJournal?.let { j ->
                                attachments.filter { it.ownerType == "JOURNAL" && it.ownerId == j.id }
                            }.orEmpty()
                            JournalEditorBottomSheet(
                                initialJournal = editingJournal,
                                existingAttachments = existingAtts,
                                language = prefs.language,
                                onDismiss = { showJournalSheet = false },
                                onSave = { journal, uris ->
                                    viewModel.saveJournal(journal, uris) { showJournalSheet = false }
                                },
                                onDelete = { id ->
                                    viewModel.deleteJournal(id)
                                    showJournalSheet = false
                                },
                                onDeleteAttachment = viewModel::deleteAttachment,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: PrimaryTab) = when (tab) {
    PrimaryTab.DASHBOARD -> Icons.Filled.Home
    PrimaryTab.CALENDAR -> Icons.Filled.CalendarMonth
    PrimaryTab.TASKS -> Icons.Filled.CheckCircle
    PrimaryTab.JOURNALS -> Icons.Filled.Book
    PrimaryTab.AI -> Icons.Filled.AutoAwesome
}

private fun tabLabel(tab: PrimaryTab, strings: com.example.core.i18n.YawmiStrings) = when (tab) {
    PrimaryTab.DASHBOARD -> strings.navDashboard
    PrimaryTab.CALENDAR -> strings.navCalendar
    PrimaryTab.TASKS -> strings.navTasks
    PrimaryTab.JOURNALS -> strings.navJournals
    PrimaryTab.AI -> strings.navAi
}
