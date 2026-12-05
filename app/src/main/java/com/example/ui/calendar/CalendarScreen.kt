package com.example.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.local.db.TaskEntity
import com.example.data.prefs.UserPrefsState
import com.example.data.repository.DecryptedJournal
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalYawmiColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CalendarViewMode { MONTH, WEEK, DAY, YEAR }

@Composable
fun CalendarScreen(
    prefs: UserPrefsState,
    tasks: List<TaskEntity>,
    journals: List<DecryptedJournal>,
    onAddTaskAtMillis: (Long) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onRescheduleTask: (TaskEntity, Long) -> Unit,
    onOpenJournal: (DecryptedJournal) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val use24Hour = DateUtils.is24HourEffective(context, prefs.timeFormatPref)
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    val todayMillis = remember { System.currentTimeMillis() }

    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var selectedDateMillis by remember { mutableLongStateOf(DateUtils.startOfDayMillis(todayMillis)) }

    val tasksByDate = remember(tasks) {
        tasks.groupBy { DateUtils.dateKey(it.dueAtMillis) }
    }
    val journalsByDate = remember(journals) {
        journals.groupBy { it.dateKey }
    }

    val selectedKey = DateUtils.dateKey(selectedDateMillis)
    val dayTasks = tasksByDate[selectedKey].orEmpty().sortedBy { it.dueAtMillis }
    val dayJournals = journalsByDate[selectedKey].orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Mode Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    CalendarViewMode.MONTH to strings.calMonth,
                    CalendarViewMode.WEEK to strings.calWeek,
                    CalendarViewMode.DAY to strings.calDay,
                    CalendarViewMode.YEAR to strings.calYear,
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = viewMode == mode,
                        onClick = { viewMode = mode },
                        label = { Text(label) },
                        modifier = Modifier.testTag("cal_mode_${mode.name.lowercase()}"),
                    )
                }
            }
        }

        // View Content
        item {
            when (viewMode) {
                CalendarViewMode.MONTH -> MonthlyCalendarCard(
                    selectedDateMillis = selectedDateMillis,
                    todayMillis = todayMillis,
                    language = prefs.language,
                    showHijri = prefs.showHijriDate,
                    tasksByDate = tasksByDate,
                    onSelectDate = { selectedDateMillis = it },
                )
                CalendarViewMode.WEEK -> WeeklyCalendarCard(
                    selectedDateMillis = selectedDateMillis,
                    language = prefs.language,
                    use24Hour = use24Hour,
                    tasksByDate = tasksByDate,
                    onSelectDate = { selectedDateMillis = it },
                    onShiftTaskHour = { task, deltaHours ->
                        onRescheduleTask(task, task.dueAtMillis + deltaHours * 3_600_000L)
                    },
                    onOpenTask = onOpenTask,
                )
                CalendarViewMode.DAY -> DailyTimelineCard(
                    selectedDateMillis = selectedDateMillis,
                    language = prefs.language,
                    dayTasks = dayTasks,
                    onTapHour = { hour ->
                        onAddTaskAtMillis(DateUtils.combineDateAndTime(selectedDateMillis, hour, 0))
                    },
                    onOpenTask = onOpenTask,
                )
                CalendarViewMode.YEAR -> YearlyOverviewCard(
                    selectedDateMillis = selectedDateMillis,
                    language = prefs.language,
                    tasks = tasks,
                    onSelectMonth = { year, month ->
                        val cal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, year)
                            set(Calendar.MONTH, month)
                            set(Calendar.DAY_OF_MONTH, 1)
                        }
                        selectedDateMillis = DateUtils.startOfDayMillis(cal.timeInMillis)
                        viewMode = CalendarViewMode.MONTH
                    },
                )
            }
        }

        // Selected Day Detail Panel
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = DateUtils.formatDate(selectedDateMillis, prefs.language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.goldAccent,
                    )
                    if (prefs.showHijriDate) {
                        Text(
                            text = DateUtils.formatHijriDate(selectedDateMillis, prefs.language),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.lavenderAccent,
                        )
                    }
                    Button(
                        onClick = {
                            onAddTaskAtMillis(DateUtils.combineDateAndTime(selectedDateMillis, 9, 0))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("calendar_add_task_day_btn"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addTaskForDay)
                    }
                }
            }
        }

        if (dayTasks.isNotEmpty()) {
            item {
                Text(
                    text = "${strings.tasksOnDateTitle} (${dayTasks.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(dayTasks, key = { "cal_t_${it.id}" }) { t ->
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenTask(t) }) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(t.colorHex)),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${DateUtils.formatTime(t.dueAtMillis, prefs.language, use24Hour)} • ${t.categoryEnum().label(prefs.language)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                            )
                        }
                    }
                }
            }
        }

        if (dayJournals.isNotEmpty()) {
            item {
                Text(
                    text = "${strings.journalsOnDateTitle} (${dayJournals.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(dayJournals, key = { "cal_j_${it.id}" }) { j ->
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenJournal(j) }) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("${j.mood.emoji} ${j.title}", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            j.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun MonthlyCalendarCard(
    selectedDateMillis: Long,
    todayMillis: Long,
    language: AppLanguage,
    showHijri: Boolean,
    tasksByDate: Map<String, List<TaskEntity>>,
    onSelectDate: (Long) -> Unit,
) {
    val colors = LocalYawmiColors.current
    val cal = remember(selectedDateMillis) {
        Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
    }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.ENGLISH
    val monthTitle = remember(year, month, language) {
        SimpleDateFormat("MMMM yyyy", locale).format(Date(selectedDateMillis))
    }

    val firstOfMonth = Calendar.getInstance().apply {
        set(year, month, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    val startDow = DateUtils.firstDayOfWeekForLocale(language)
    val firstDow = firstOfMonth.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = (firstDow - startDow + 7) % 7
    val dayHeaders = remember(language, startDow) {
        val base = if (language == AppLanguage.AR) {
            mapOf(
                Calendar.SUNDAY to "أحد",
                Calendar.MONDAY to "إثن",
                Calendar.TUESDAY to "ثلا",
                Calendar.WEDNESDAY to "أرب",
                Calendar.THURSDAY to "خمي",
                Calendar.FRIDAY to "جمع",
                Calendar.SATURDAY to "سبت",
            )
        } else {
            mapOf(
                Calendar.SUNDAY to "Sun",
                Calendar.MONDAY to "Mon",
                Calendar.TUESDAY to "Tue",
                Calendar.WEDNESDAY to "Wed",
                Calendar.THURSDAY to "Thu",
                Calendar.FRIDAY to "Fri",
                Calendar.SATURDAY to "Sat",
            )
        }
        List(7) { idx ->
            val dow = ((startDow - Calendar.SUNDAY + idx) % 7) + Calendar.SUNDAY
            base[dow].orEmpty()
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        val prev = Calendar.getInstance().apply {
                            timeInMillis = selectedDateMillis
                            add(Calendar.MONTH, -1)
                        }
                        onSelectDate(DateUtils.startOfDayMillis(prev.timeInMillis))
                    },
                    modifier = Modifier.testTag("cal_prev_month"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(monthTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (showHijri) {
                        Text(
                            DateUtils.formatHijriDate(selectedDateMillis, language),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.goldAccent,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        val next = Calendar.getInstance().apply {
                            timeInMillis = selectedDateMillis
                            add(Calendar.MONTH, 1)
                        }
                        onSelectDate(DateUtils.startOfDayMillis(next.timeInMillis))
                    },
                    modifier = Modifier.testTag("cal_next_month"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            val totalCells = leadingBlanks + daysInMonth
            val rows = (totalCells + 6) / 7
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - leadingBlanks + 1
                        if (dayNum in 1..daysInMonth) {
                            val cellMillis = Calendar.getInstance().apply {
                                set(year, month, dayNum, 0, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                            val key = DateUtils.dateKey(cellMillis)
                            val dayTasks = tasksByDate[key].orEmpty()
                            val isSelected = DateUtils.isSameDay(cellMillis, selectedDateMillis)
                            val isToday = DateUtils.isSameDay(cellMillis, todayMillis)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> colors.goldAccent.copy(alpha = 0.24f)
                                            isToday -> colors.lavenderAccent.copy(alpha = 0.16f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = if (isSelected || isToday) 1.dp else 0.dp,
                                        color = if (isSelected) colors.goldAccent else if (isToday) colors.lavenderAccent else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { onSelectDate(cellMillis) }
                                    .testTag("cal_day_$dayNum"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                    )
                                    if (dayTasks.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            dayTasks.take(3).forEach { dt ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(dt.colorHex)),
                                                )
                                            }
                                            if (dayTasks.size > 3) {
                                                Text(
                                                    text = "+${dayTasks.size - 3}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.goldAccent,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(50.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyCalendarCard(
    selectedDateMillis: Long,
    language: AppLanguage,
    use24Hour: Boolean,
    tasksByDate: Map<String, List<TaskEntity>>,
    onSelectDate: (Long) -> Unit,
    onShiftTaskHour: (TaskEntity, Int) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
) {
    val colors = LocalYawmiColors.current
    val firstDow = DateUtils.firstDayOfWeekForLocale(language)
    val startOfWeek = remember(selectedDateMillis, firstDow) {
        Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            set(Calendar.DAY_OF_WEEK, firstDow)
        }.let { DateUtils.startOfDayMillis(it.timeInMillis) }
    }
    val days = remember(startOfWeek) { List(7) { idx -> DateUtils.addDays(startOfWeek, idx) } }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                days.forEach { d ->
                    val selected = DateUtils.isSameDay(d, selectedDateMillis)
                    val count = tasksByDate[DateUtils.dateKey(d)]?.size ?: 0
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.goldAccent.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable { onSelectDate(d) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val dayShort = SimpleDateFormat("EEE", if (language == AppLanguage.AR) Locale("ar") else Locale.ENGLISH)
                            .format(Date(d))
                        val dayNum = SimpleDateFormat("d", Locale.US).format(Date(d))
                        Text(dayShort, style = MaterialTheme.typography.labelSmall, color = colors.mutedText, maxLines = 1)
                        Text(dayNum, fontWeight = FontWeight.Bold)
                        if (count > 0) {
                            Text("$count", style = MaterialTheme.typography.labelSmall, color = colors.goldAccent)
                        }
                    }
                }
            }

            days.forEach { d ->
                val list = tasksByDate[DateUtils.dateKey(d)].orEmpty().sortedBy { it.dueAtMillis }
                if (list.isNotEmpty()) {
                    Text(
                        DateUtils.formatShortDate(d, language),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.lavenderAccent,
                    )
                    list.forEach { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(t.colorHex).copy(alpha = 0.14f))
                                .clickable { onOpenTask(t) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                DateUtils.formatTime(t.dueAtMillis, language, use24Hour),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.goldAccent,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(t.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { onShiftTaskHour(t, 1) }) {
                                Text("+1h", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTimelineCard(
    selectedDateMillis: Long,
    language: AppLanguage,
    dayTasks: List<TaskEntity>,
    onTapHour: (Int) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val isToday = DateUtils.isSameDay(selectedDateMillis, System.currentTimeMillis())

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(strings.tapHourHint, style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
            for (hour in 0..23) {
                val hourTasks = dayTasks.filter {
                    Calendar.getInstance().apply { timeInMillis = it.dueAtMillis }.get(Calendar.HOUR_OF_DAY) == hour
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isToday && hour == currentHour) colors.goldAccent.copy(alpha = 0.14f)
                            else Color.Transparent
                        )
                        .clickable { onTapHour(hour) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = String.format("%02d:00", hour),
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isToday && hour == currentHour) colors.goldAccent else colors.mutedText,
                        modifier = Modifier.width(54.dp),
                    )
                    if (hourTasks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        )
                    } else {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            hourTasks.forEach { t ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(t.colorHex).copy(alpha = 0.22f))
                                        .clickable { onOpenTask(t) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(t.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearlyOverviewCard(
    selectedDateMillis: Long,
    language: AppLanguage,
    tasks: List<TaskEntity>,
    onSelectMonth: (Int, Int) -> Unit,
) {
    val colors = LocalYawmiColors.current
    val year = remember(selectedDateMillis) {
        Calendar.getInstance().apply { timeInMillis = selectedDateMillis }.get(Calendar.YEAR)
    }
    val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.ENGLISH

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "$year",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.goldAccent,
            )
            for (row in 0 until 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (col in 0 until 3) {
                        val m = row * 3 + col
                        val mCal = Calendar.getInstance().apply { set(year, m, 1) }
                        val mName = SimpleDateFormat("MMM", locale).format(mCal.time)
                        val ymKey = DateUtils.yearMonthKey(mCal.timeInMillis)
                        val count = tasks.count { DateUtils.yearMonthKey(it.dueAtMillis) == ymKey }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { onSelectMonth(year, m) }
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(mName, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (count > 0) colors.goldAccent else colors.mutedText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
