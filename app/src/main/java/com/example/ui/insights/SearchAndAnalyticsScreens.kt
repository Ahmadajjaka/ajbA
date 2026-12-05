package com.example.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.BilingualLabelDictionary
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.local.db.IndexedMediaEntity
import com.example.data.local.db.TaskEntity
import com.example.data.repository.DecryptedJournal
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalYawmiColors

enum class SearchCompletionFilter { ALL, COMPLETED, PENDING }

@Composable
fun SearchArchiveScreen(
    tasks: List<TaskEntity>,
    journals: List<DecryptedJournal>,
    media: List<IndexedMediaEntity>,
    language: AppLanguage,
    onOpenTask: (TaskEntity) -> Unit,
    onOpenJournal: (DecryptedJournal) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current

    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(SearchCompletionFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<TaskCategory?>(null) }
    var selectedPriority by remember { mutableStateOf<TaskPriority?>(null) }
    var selectedMonth by remember { mutableStateOf<String?>(null) }

    val availableMonths = remember(tasks, journals) {
        (tasks.map { DateUtils.yearMonthKey(it.dueAtMillis) } + journals.map { it.yearMonthKey })
            .distinct()
            .sortedDescending()
    }

    val normQ = remember(query) { BilingualLabelDictionary.normalizeArabic(query) }

    val matchedTasks = remember(tasks, normQ, statusFilter, selectedCategory, selectedPriority, selectedMonth) {
        tasks.filter { t ->
            val textOk = normQ.isBlank() ||
                BilingualLabelDictionary.normalizeArabic(t.title).contains(normQ) ||
                BilingualLabelDictionary.normalizeArabic(t.description).contains(normQ) ||
                BilingualLabelDictionary.normalizeArabic(t.notes).contains(normQ)
            val statusOk = when (statusFilter) {
                SearchCompletionFilter.ALL -> true
                SearchCompletionFilter.COMPLETED -> t.isCompleted
                SearchCompletionFilter.PENDING -> !t.isCompleted
            }
            val catOk = selectedCategory == null || t.categoryEnum() == selectedCategory
            val prioOk = selectedPriority == null || t.priorityEnum() == selectedPriority
            val monthOk = selectedMonth == null || DateUtils.yearMonthKey(t.dueAtMillis) == selectedMonth
            textOk && statusOk && catOk && prioOk && monthOk
        }
    }

    val matchedJournals = remember(journals, normQ, selectedCategory, selectedMonth, statusFilter) {
        if (statusFilter == SearchCompletionFilter.COMPLETED) emptyList()
        else journals.filter { j ->
            val textOk = normQ.isBlank() ||
                BilingualLabelDictionary.normalizeArabic(j.title).contains(normQ) ||
                BilingualLabelDictionary.normalizeArabic(j.body).contains(normQ) ||
                BilingualLabelDictionary.normalizeArabic(j.notes).contains(normQ)
            val catOk = selectedCategory == null || j.category == selectedCategory
            val monthOk = selectedMonth == null || j.yearMonthKey == selectedMonth
            textOk && catOk && monthOk
        }
    }

    val matchedFiles = remember(media, normQ) {
        if (normQ.isBlank()) emptyList()
        else media.filter {
            BilingualLabelDictionary.normalizeArabic("${it.displayName} ${it.labelsAr} ${it.labelsEn} ${it.ocrText}")
                .contains(normQ)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("search_archive_screen"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("global_search_input"),
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    SearchCompletionFilter.ALL to strings.filterAll,
                    SearchCompletionFilter.PENDING to strings.filterPending,
                    SearchCompletionFilter.COMPLETED to strings.filterCompleted,
                ).forEach { (f, label) ->
                    FilterChip(
                        selected = statusFilter == f,
                        onClick = { statusFilter = f },
                        label = { Text(label) },
                    )
                }
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = selectedPriority == p,
                        onClick = { selectedPriority = if (selectedPriority == p) null else p },
                        label = { Text(p.label(language)) },
                    )
                }
                TaskCategory.entries.forEach { c ->
                    FilterChip(
                        selected = selectedCategory == c,
                        onClick = { selectedCategory = if (selectedCategory == c) null else c },
                        label = { Text(c.label(language)) },
                    )
                }
                availableMonths.forEach { ym ->
                    FilterChip(
                        selected = selectedMonth == ym,
                        onClick = { selectedMonth = if (selectedMonth == ym) null else ym },
                        label = { Text(ym) },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (matchedTasks.isNotEmpty()) {
                item {
                    Text("${strings.navTasks} (${matchedTasks.size})", fontWeight = FontWeight.Bold, color = colors.goldAccent)
                }
                items(matchedTasks, key = { "sr_t_${it.id}" }) { t ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenTask(t) }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(t.title, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${DateUtils.formatShortDate(t.dueAtMillis, language)} • ${t.categoryEnum().label(language)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.mutedText,
                            )
                        }
                    }
                }
            }

            if (matchedJournals.isNotEmpty()) {
                item {
                    Text("${strings.navJournals} (${matchedJournals.size})", fontWeight = FontWeight.Bold, color = colors.lavenderAccent)
                }
                items(matchedJournals, key = { "sr_j_${it.id}" }) { j ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenJournal(j) }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("${j.mood.emoji} ${j.title}", fontWeight = FontWeight.SemiBold)
                            Text(j.body, maxLines = 2, style = MaterialTheme.typography.bodyMedium, color = colors.mutedText)
                        }
                    }
                }
            }

            if (matchedFiles.isNotEmpty()) {
                item {
                    Text("${strings.aiTabMediaSearch} (${matchedFiles.size})", fontWeight = FontWeight.Bold, color = colors.info)
                }
                items(matchedFiles, key = { "sr_m_${it.id}" }) { m ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(m.displayName, fontWeight = FontWeight.SemiBold)
                            Text(m.labelsAr.ifBlank { m.labelsEn }, style = MaterialTheme.typography.bodyMedium, color = colors.mutedText)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(68.dp)) }
        }
    }
}

@Composable
fun AnalyticsScreen(
    tasks: List<TaskEntity>,
    journals: List<DecryptedJournal>,
    language: AppLanguage,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    val now = System.currentTimeMillis()

    val completedTotal = tasks.count { it.isCompleted }
    val pendingTotal = tasks.count { !it.isCompleted }

    val todayStart = DateUtils.startOfDayMillis(now)
    val weekStart = DateUtils.addDays(todayStart, -6)
    val prevWeekStart = DateUtils.addDays(todayStart, -13)
    val monthStart = DateUtils.addDays(todayStart, -29)

    fun rateInWindow(start: Long, end: Long): Int {
        val subset = tasks.filter { it.dueAtMillis in start..end }
        if (subset.isEmpty()) return 0
        return (subset.count { it.isCompleted } * 100) / subset.size
    }

    val dailyRate = rateInWindow(todayStart, DateUtils.endOfDayMillis(now))
    val weeklyRate = rateInWindow(weekStart, DateUtils.endOfDayMillis(now))
    val prevWeekRate = rateInWindow(prevWeekStart, weekStart - 1L)
    val monthlyRate = rateInWindow(monthStart, DateUtils.endOfDayMillis(now))

    val categoryCounts = remember(tasks) {
        tasks.groupingBy { it.categoryEnum() }.eachCount().entries.sortedByDescending { it.value }
    }
    val topCategory = categoryCounts.firstOrNull()?.key

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatMetricCard(strings.completedLabel, "$completedTotal", colors.success, Modifier.weight(1f))
                StatMetricCard(strings.remainingLabel, "$pendingTotal", colors.warning, Modifier.weight(1f))
                StatMetricCard(strings.totalJournalsLabel, "${journals.size}", colors.lavenderAccent, Modifier.weight(1f))
            }
        }

        // Daily / Weekly / Monthly completion bar chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.analyticsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val bars = listOf(
                        strings.dailyRateLabel to dailyRate,
                        strings.weeklyRateLabel to weeklyRate,
                        strings.monthlyRateLabel to monthlyRate,
                    )
                    val gold = colors.goldAccent
                    val lav = colors.lavenderAccent
                    val suc = colors.success
                    val barColors = listOf(gold, lav, suc)

                    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        val barWidth = (size.width / 5f).coerceAtLeast(24.dp.toPx())
                        val gap = (size.width - barWidth * 3f) / 4f
                        bars.forEachIndexed { idx, (_, pct) ->
                            val left = gap + idx * (barWidth + gap)
                            // Track
                            drawRoundRect(
                                color = barColors[idx].copy(alpha = 0.16f),
                                topLeft = Offset(left, 8.dp.toPx()),
                                size = Size(barWidth, size.height - 16.dp.toPx()),
                                cornerRadius = CornerRadius(10.dp.toPx()),
                            )
                            val fillH = ((size.height - 16.dp.toPx()) * (pct / 100f)).coerceAtLeast(4.dp.toPx())
                            drawRoundRect(
                                color = barColors[idx],
                                topLeft = Offset(left, size.height - 8.dp.toPx() - fillH),
                                size = Size(barWidth, fillH),
                                cornerRadius = CornerRadius(10.dp.toPx()),
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        bars.forEach { (label, pct) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$pct%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                Text(label, style = MaterialTheme.typography.labelMedium, color = colors.mutedText)
                            }
                        }
                    }
                }
            }
        }

        // Period Comparison
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.periodComparisonLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val diff = weeklyRate - prevWeekRate
                    val sign = if (diff >= 0) "+" else ""
                    Text(
                        text = "$weeklyRate% vs $prevWeekRate% ($sign$diff%)",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (diff >= 0) colors.success else colors.danger,
                    )
                    if (topCategory != null) {
                        Text(
                            text = "${strings.topCategoryLabel}: ${topCategory.label(language)}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.goldAccent,
                        )
                    }
                }
            }
        }

        // Category Distribution
        if (categoryCounts.isNotEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.taskCategoryLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val maxCount = categoryCounts.maxOf { it.value }.coerceAtLeast(1)
                        categoryCounts.forEach { (cat, count) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(cat.label(language), modifier = Modifier.width(100.dp), style = MaterialTheme.typography.bodyMedium)
                                LinearProgressIndicator(
                                    progress = { count.toFloat() / maxCount.toFloat() },
                                    modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = cat.color(),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("$count", fontFamily = JetBrainsMonoFontFamily)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(68.dp)) }
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = accent)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
