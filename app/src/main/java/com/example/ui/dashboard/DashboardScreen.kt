package com.example.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.SmartGreetingResult
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.local.db.TaskEntity
import com.example.data.prefs.UserPrefsState
import com.example.data.repository.DecryptedJournal
import com.example.domain.model.CompanionMoodState
import com.example.domain.model.TimePeriod
import com.example.ui.components.CompanionOrb3D
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalYawmiColors
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    prefs: UserPrefsState,
    tasks: List<TaskEntity>,
    journals: List<DecryptedJournal>,
    companionMood: CompanionMoodState = CompanionMoodState.GREETING,
    greetingResult: SmartGreetingResult? = null,
    companionBriefing: String = "",
    isSpeaking: Boolean = false,
    onSpeakBriefing: (String) -> Unit = {},
    onStopSpeaking: () -> Unit = {},
    onRotateGreeting: () -> Unit = {},
    onToggleHijri: (Boolean) -> Unit,
    onQuickAddTask: () -> Unit,
    onQuickNewJournal: () -> Unit,
    onToggleTaskDone: (TaskEntity, Boolean) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onOpenAiHub: () -> Unit,
    onOpenSoundStudio: () -> Unit = {},
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val use24Hour = DateUtils.is24HourEffective(context, prefs.timeFormatPref)
    val greetingPrimary = greetingResult?.primaryGreeting ?: run {
        val hr = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }.get(java.util.Calendar.HOUR_OF_DAY)
        when (DateUtils.classifyTimePeriod(hr, prefs.morningStartHour, prefs.noonStartHour, prefs.afternoonStartHour, prefs.eveningStartHour, prefs.nightStartHour)) {
            TimePeriod.MORNING -> strings.greetingMorning
            TimePeriod.NOON, TimePeriod.AFTERNOON -> strings.greetingAfternoon
            TimePeriod.EVENING, TimePeriod.NIGHT -> strings.greetingEvening
        } + if (prefs.username.isNotBlank()) "، ${prefs.username}" else ""
    }
    val greetingSub = greetingResult?.subPrompt ?: ""

    val todayStart = DateUtils.startOfDayMillis(nowMillis)
    val todayEnd = DateUtils.endOfDayMillis(nowMillis)
    val todayTasks = remember(tasks, todayStart) {
        tasks.filter { it.dueAtMillis in todayStart..todayEnd }
            .sortedWith(
                compareBy<TaskEntity> { it.isCompleted }
                    .thenBy { it.dueAtMillis }
                    .thenByDescending { it.priorityEnum().weight }
            )
    }
    val completedToday = todayTasks.count { it.isCompleted }
    val remainingToday = todayTasks.count { !it.isCompleted }
    val progressTarget = if (todayTasks.isEmpty()) 0f else completedToday.toFloat() / todayTasks.size.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(dampingRatio = 0.78f),
        label = "daily_progress",
    )

    val closestUpcoming = remember(tasks, nowMillis) {
        tasks.filter { !it.isCompleted && it.dueAtMillis >= nowMillis - 5 * 60_000L }
            .minByOrNull { it.dueAtMillis }
    }
    val todayJournals = remember(journals, todayStart) {
        journals.filter { it.createdAtMillis in todayStart..todayEnd }
    }
    val upcomingTodayList = remember(todayTasks) {
        todayTasks.filter { !it.isCompleted }
            .sortedWith(compareBy<TaskEntity> { it.dueAtMillis }.thenByDescending { it.priorityEnum().weight })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Smart Time Greeting + Live Phone Clock + Companion 3D Orb + Local Timezone
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greetingPrimary,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (greetingSub.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = greetingSub,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.lavenderAccent,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = DateUtils.formatDate(nowMillis, prefs.language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                            )
                            if (prefs.showHijriDate) {
                                Text(
                                    text = DateUtils.formatHijriDate(nowMillis, prefs.language),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.goldAccent,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            CompanionOrb3D(
                                mood = companionMood,
                                size = 60.dp,
                                onClick = onRotateGreeting,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = DateUtils.formatDigitalClock(nowMillis, use24Hour),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.goldAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("dashboard_digital_clock"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onQuickAddTask,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_quick_add_task"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.quickAddTask, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onQuickNewJournal,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_quick_new_journal"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.quickNewJournal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(
                            onClick = onOpenSoundStudio,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.lavenderAccent.copy(alpha = 0.14f))
                                .testTag("dashboard_sound_studio_btn"),
                        ) {
                            Icon(Icons.Filled.MusicNote, contentDescription = strings.soundStudioTitle, tint = colors.goldAccent)
                        }
                    }
                }
            }
        }

        // YAWMI Companion Briefing Bubble
        if (companionBriefing.isNotBlank()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = colors.goldAccent.copy(alpha = 0.35f),
                    onClick = onOpenAiHub,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CompanionOrb3D(mood = companionMood, size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.companionBriefingTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.goldAccent,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = companionBriefing,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isSpeaking) onStopSpeaking() else onSpeakBriefing(companionBriefing)
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                contentDescription = strings.speakBriefingBtn,
                                tint = colors.lavenderAccent,
                            )
                        }
                    }
                }
            }
        }

        // Daily Progress Ring & Bar + Completed / Remaining Counts
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(modifier = Modifier.size(74.dp), contentAlignment = Alignment.Center) {
                        val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        val progressColor = colors.goldAccent
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = progressColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.goldAccent,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.dailyProgressTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = colors.goldAccent,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${strings.completedLabel}: $completedToday",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.success,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "${strings.remainingLabel}: $remainingToday",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.lavenderAccent,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        // Closest Appointment + Journal & Reminders Snapshot
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = { closestUpcoming?.let(onOpenTask) },
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.closestAppointment,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.goldAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (closestUpcoming != null) {
                            Text(
                                text = closestUpcoming.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${DateUtils.formatShortDate(closestUpcoming.dueAtMillis, prefs.language)} • ${DateUtils.formatTime(closestUpcoming.dueAtMillis, prefs.language, use24Hour)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                            )
                        } else {
                            Text(
                                text = strings.noUpcomingAppointment,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                            )
                        }
                    }
                }

                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAiHub,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Book,
                                contentDescription = null,
                                tint = colors.lavenderAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.journalsSummaryTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.lavenderAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (todayJournals.isNotEmpty()) {
                                "${todayJournals.first().mood.emoji} ${todayJournals.first().title}"
                            } else {
                                "${journals.size} ${strings.totalJournalsLabel}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = colors.info,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${strings.todayRemindersTitle}: $remainingToday",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                            )
                        }
                    }
                }
            }
        }

        // Featured Card Header: "ماذا لديك اليوم؟"
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.whatOnTodayTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.goldAccent,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.lavenderAccent.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "${upcomingTodayList.size}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = colors.lavenderAccent,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (todayTasks.isEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.noTasksToday,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText,
                        )
                    }
                }
            }
        }

        items(todayTasks, key = { it.id }) { task ->
            DashboardTaskRow(
                task = task,
                prefs = prefs,
                use24Hour = use24Hour,
                onToggleDone = { onToggleTaskDone(task, !task.isCompleted) },
                onClick = { onOpenTask(task) },
            )
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun DashboardTaskRow(
    task: TaskEntity,
    prefs: UserPrefsState,
    use24Hour: Boolean,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = LocalYawmiColors.current
    val priority = task.priorityEnum()
    val category = task.categoryEnum()
    val accent = Color(task.colorHex)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_task_${task.id}"),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
            Spacer(modifier = Modifier.width(12.dp))
            IconButton(
                onClick = onToggleDone,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = task.title,
                    tint = if (task.isCompleted) colors.success else accent,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isCompleted) colors.mutedText else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${DateUtils.formatTime(task.dueAtMillis, prefs.language, use24Hour)} • ${category.label(prefs.language)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText,
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(priority.badgeColor().copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = priority.label(prefs.language),
                    color = priority.badgeColor(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
