package com.example.ui.tasks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.local.db.TaskEntity
import com.example.domain.model.AlertMode
import com.example.domain.model.RecurrenceType
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalYawmiColors

enum class TaskTab { ACTIVE, MISSED, RECURRING, HISTORY }

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    language: AppLanguage,
    use24Hour: Boolean = false,
    onAddTask: () -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onToggleCompleted: (TaskEntity, Boolean) -> Unit,
    onSnoozeTask: (TaskEntity, Int) -> Unit,
    onRescheduleToday: (TaskEntity) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    var selectedTab by remember { mutableStateOf(TaskTab.ACTIVE) }
    val now = System.currentTimeMillis()

    val filtered = remember(tasks, selectedTab, now) {
        when (selectedTab) {
            TaskTab.ACTIVE -> tasks.filter { !it.isCompleted && it.dueAtMillis >= now - 60_000L }
                .sortedBy { it.dueAtMillis }
            TaskTab.MISSED -> tasks.filter { !it.isCompleted && it.dueAtMillis < now - 60_000L }
                .sortedByDescending { it.dueAtMillis }
            TaskTab.RECURRING -> tasks.filter { !it.isCompleted && it.recurrenceEnum() != RecurrenceType.NONE }
                .sortedBy { it.dueAtMillis }
            TaskTab.HISTORY -> tasks.filter { it.isCompleted }
                .sortedByDescending { it.completedAtMillis ?: it.updatedAtMillis }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTask,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("tasks_fab_add"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.newTaskTitle)
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("tasks_screen"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val tabs = listOf(
                    TaskTab.ACTIVE to strings.tabActive,
                    TaskTab.MISSED to strings.tabMissed,
                    TaskTab.RECURRING to strings.tabRecurring,
                    TaskTab.HISTORY to strings.tabHistory,
                )
                tabs.forEach { (tab, label) ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("tasks_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (selectedTab == TaskTab.MISSED) strings.emptyMissedHint else strings.emptyTasksHint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.mutedText,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filtered, key = { it.id }) { task ->
                        TaskItemCard(
                            task = task,
                            isMissed = selectedTab == TaskTab.MISSED,
                            language = language,
                            use24Hour = use24Hour,
                            onToggleCompleted = { onToggleCompleted(task, !task.isCompleted) },
                            onEdit = { onEditTask(task) },
                            onSnooze = { min -> onSnoozeTask(task, min) },
                            onReschedule = { onRescheduleToday(task) },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(76.dp)) }
                }
            }
        }
    }
}

@Composable
private fun TaskItemCard(
    task: TaskEntity,
    isMissed: Boolean,
    language: AppLanguage,
    use24Hour: Boolean,
    onToggleCompleted: () -> Unit,
    onEdit: () -> Unit,
    onSnooze: (Int) -> Unit,
    onReschedule: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    val accent = Color(task.colorHex)
    val checkScale by animateFloatAsState(
        targetValue = if (task.isCompleted) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f),
        label = "check_pop",
    )
    val cardBorder by animateColorAsState(
        targetValue = if (isMissed) colors.danger.copy(alpha = 0.55f) else colors.glassBorder,
        label = "missed_border",
    )
    var showSnoozeMenu by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}"),
        borderColor = cardBorder,
        onClick = onEdit,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent),
                )
                Spacer(modifier = Modifier.width(10.dp))
                IconButton(
                    onClick = onToggleCompleted,
                    modifier = Modifier
                        .size(48.dp)
                        .scale(checkScale)
                        .testTag("task_complete_toggle_${task.id}"),
                ) {
                    Icon(
                        imageVector = if (task.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = strings.markDoneBtn,
                        tint = if (task.isCompleted) colors.success else accent,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (task.description.isNotBlank()) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${DateUtils.formatShortDate(task.dueAtMillis, language)} • ${DateUtils.formatTime(task.dueAtMillis, language, use24Hour)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isMissed) colors.danger else colors.goldAccent,
                        )
                        if (task.recurrenceEnum() != RecurrenceType.NONE) {
                            Icon(
                                Icons.Filled.EventRepeat,
                                contentDescription = null,
                                tint = colors.lavenderAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        if (task.alertModeEnum() == AlertMode.SPOKEN_TTS) {
                            Icon(
                                Icons.Filled.RecordVoiceOver,
                                contentDescription = null,
                                tint = colors.info,
                                modifier = Modifier.size(16.dp),
                            )
                        } else if (task.isWakeUpAlarm || task.alertModeEnum() == AlertMode.MUSICAL_ALARM) {
                            Icon(
                                Icons.Filled.Alarm,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            if (!task.isCompleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Box {
                        TextButton(onClick = { showSnoozeMenu = true }) {
                            Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.snoozeBtn)
                        }
                        DropdownMenu(
                            expanded = showSnoozeMenu,
                            onDismissRequest = { showSnoozeMenu = false },
                        ) {
                            listOf(5, 10, 15, 30).forEach { min ->
                                DropdownMenuItem(
                                    text = {
                                        Text(if (language == AppLanguage.AR) "تأجيل $min دقيقة" else "Snooze $min min")
                                    },
                                    onClick = {
                                        showSnoozeMenu = false
                                        onSnooze(min)
                                    },
                                )
                            }
                        }
                    }
                    if (isMissed) {
                        TextButton(onClick = onReschedule) {
                            Icon(Icons.Filled.Update, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.rescheduleBtn)
                        }
                    }
                }
            }
        }
    }
}
