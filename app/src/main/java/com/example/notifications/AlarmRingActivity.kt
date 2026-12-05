package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.YawmiApplication
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ArabicStrings
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.prefs.UserPrefsState
import com.example.domain.model.AlertDurationOption
import com.example.domain.model.CompanionMoodState
import com.example.ui.components.CompanionOrb3D
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalYawmiColors
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.YawmiTheme
import kotlinx.coroutines.delay

class AlarmRingActivity : ComponentActivity() {

    private var finishReceiver: BroadcastReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenWindow()

        val taskId = intent?.getLongExtra(AlertVoiceAlarmService.EXTRA_TASK_ID, -1L) ?: -1L
        val title = intent?.getStringExtra(AlertVoiceAlarmService.EXTRA_TITLE) ?: getString(com.example.R.string.app_name)
        val body = intent?.getStringExtra(AlertVoiceAlarmService.EXTRA_BODY) ?: ""
        val durationSec = intent?.getIntExtra(AlertVoiceAlarmService.EXTRA_ALERT_DURATION_SEC, 60) ?: 60

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == AlertVoiceAlarmService.ACTION_ALARM_RING_FINISHED) {
                    finishAndRemoveTaskSafely()
                }
            }
        }
        finishReceiver = receiver
        ContextCompat.registerReceiver(
            this,
            receiver,
            IntentFilter(AlertVoiceAlarmService.ACTION_ALARM_RING_FINISHED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        val prefsFlow = (application as? YawmiApplication)?.container?.prefsRepository?.prefsFlow

        setContent {
            val prefs by (prefsFlow?.collectAsStateWithLifecycle(initialValue = UserPrefsState())
                ?: remember { androidx.compose.runtime.mutableStateOf(UserPrefsState()) })
            val isArabic = prefs.language == AppLanguage.AR
            val strings = if (isArabic) ArabicStrings else EnglishStrings

            CompositionLocalProvider(LocalAppStrings provides strings) {
                YawmiTheme(
                    themeMode = ThemeMode.DARK,
                    palette = prefs.themeNightPalette,
                    isArabic = isArabic,
                ) {
                    AlarmRingScreen(
                        taskId = taskId,
                        title = title,
                        body = body,
                        durationSeconds = durationSec,
                        prefs = prefs,
                        onDismiss = {
                            stopServiceAndCancelNotif(taskId)
                            finishAndRemoveTaskSafely()
                        },
                        onSnooze = { minutes ->
                            snoozeAndClose(taskId, minutes)
                        },
                    )
                }
            }
        }
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
    }

    private fun stopServiceAndCancelNotif(taskId: Long) {
        runCatching {
            startService(
                Intent(this, AlertVoiceAlarmService::class.java).apply {
                    action = AlertVoiceAlarmService.ACTION_STOP_ALERT
                }
            )
        }
        if (taskId > 0L) {
            runCatching { NotificationManagerCompat.from(this).cancel(taskId.toInt()) }
        }
    }

    private fun snoozeAndClose(taskId: Long, minutes: Int) {
        stopServiceAndCancelNotif(taskId)
        if (taskId > 0L) {
            runCatching {
                sendBroadcast(
                    Intent(this, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_SNOOZE_TASK
                        putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
                        putExtra(NotificationActionReceiver.EXTRA_SNOOZE_MINUTES, minutes)
                    }
                )
            }
        }
        finishAndRemoveTaskSafely()
    }

    private fun finishAndRemoveTaskSafely() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            runCatching { finishAndRemoveTask() }.onFailure { finish() }
        } else {
            finish()
        }
    }

    override fun onDestroy() {
        finishReceiver?.let { runCatching { unregisterReceiver(it) } }
        finishReceiver = null
        super.onDestroy()
    }
}

@Composable
fun AlarmRingScreen(
    taskId: Long,
    title: String,
    body: String,
    durationSeconds: Int,
    prefs: UserPrefsState,
    onDismiss: () -> Unit,
    onSnooze: (Int) -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current

    // Prevent accidental back press from hiding the full-screen alarm without stopping/snoozing
    BackHandler(enabled = true) {}

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var remainingSec by remember(durationSeconds) { mutableIntStateOf(durationSeconds) }

    LaunchedEffect(durationSeconds) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
            if (remainingSec > 0) {
                remainingSec -= 1
            }
        }
    }

    val use24Hour = DateUtils.is24HourEffective(context, prefs.timeFormatPref)
    val infinite = rememberInfiniteTransition(label = "alarm_ring_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(MidnightNavy, DeepIndigo, Color(0xFF1A1230), MidnightNavy)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("alarm_ring_screen"),
    ) {
        val compact = maxHeight < 640.dp
        val orbBoxSize = if (compact) 140.dp else 196.dp
        val orbSize = if (compact) 92.dp else 128.dp
        val clockSize = if (compact) 42.sp else 54.sp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(min = maxHeight)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = if (compact) 12.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top live badge + Big Digital Clock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ChampagneGold.copy(alpha = 0.16f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.alarmRingLiveBadge,
                            style = MaterialTheme.typography.labelLarge,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compact) 10.dp else 18.dp))

                Text(
                    text = DateUtils.formatDigitalClock(nowMillis, use24Hour),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = clockSize,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.testTag("alarm_ring_clock"),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = DateUtils.formatDate(nowMillis, prefs.language),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SoftLavender,
                )
            }

            // Center Pulsing 3D Orb + Task Title
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier.size(orbBoxSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r1 = (size.minDimension * 0.34f) + (size.minDimension * 0.16f) * pulse
                        val r2 = (size.minDimension * 0.34f) + (size.minDimension * 0.16f) * ((pulse + 0.5f) % 1f)
                        drawCircle(
                            color = RoseCoral.copy(alpha = (1f - pulse) * 0.55f),
                            radius = r1,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                        drawCircle(
                            color = ChampagneGold.copy(alpha = (1f - ((pulse + 0.5f) % 1f)) * 0.45f),
                            radius = r2,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                    CompanionOrb3D(
                        mood = CompanionMoodState.URGENT_ALERT,
                        size = orbSize,
                    )
                }

                Spacer(modifier = Modifier.height(if (compact) 8.dp else 14.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("alarm_ring_title"),
                )

                if (body.isNotBlank() && body != title) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SoftLavender.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val durationLabel = if (durationSeconds < 0) {
                    strings.alarmRingContinuousHint
                } else {
                    val base = AlertDurationOption.fromSeconds(durationSeconds).label(prefs.language)
                    if (prefs.language == AppLanguage.AR) "$base • متبقي ${remainingSec.coerceAtLeast(0)} ث"
                    else "$base • ${remainingSec.coerceAtLeast(0)}s left"
                }
                Text(
                    text = durationLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ChampagneGold,
                    textAlign = TextAlign.Center,
                )
            }

            // Bottom Phone-Style Controls: Snooze Row + Prominent Stop/Dismiss Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(
                        5 to strings.alarmRingSnooze5,
                        10 to strings.alarmRingSnooze10,
                        15 to strings.alarmRingSnooze15,
                    ).forEach { (min, label) ->
                        OutlinedButton(
                            onClick = { onSnooze(min) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("alarm_ring_snooze_$min"),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(16.dp), tint = SoftLavender)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(label, maxLines = 1, color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("alarm_ring_dismiss_btn"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        Icons.Filled.AlarmOff,
                        contentDescription = strings.alarmRingDismissBtn,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.alarmRingDismissBtn,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
