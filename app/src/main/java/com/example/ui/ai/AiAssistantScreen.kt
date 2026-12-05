package com.example.ui.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.ai.AiTaskDraft
import com.example.ai.DeviceHardwareInfo
import com.example.ai.HumanizedReminderEngine
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.local.db.IndexedMediaEntity
import com.example.data.local.db.LocalModelEntity
import com.example.data.local.db.TaskEntity
import com.example.data.prefs.UserPrefsState
import com.example.data.repository.DecryptedJournal
import com.example.domain.model.CompanionMoodState
import com.example.ui.AiChatMessage
import com.example.ui.components.CompanionOrb3D
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalYawmiColors
import java.io.File

enum class AiSubTab { CHAT, ASSISTANT_HUB, MEDIA_SEARCH, MODELS }

@Composable
fun AiAssistantScreen(
    initialSubTab: AiSubTab = AiSubTab.CHAT,
    prefs: UserPrefsState,
    messages: List<AiChatMessage>,
    isThinking: Boolean,
    tasks: List<TaskEntity>,
    journals: List<DecryptedJournal>,
    mediaResults: List<IndexedMediaEntity>,
    isIndexingMedia: Boolean,
    models: List<LocalModelEntity>,
    hardwareInfo: DeviceHardwareInfo,
    isSpeaking: Boolean,
    onSendPrompt: (String) -> Unit,
    onConfirmDraft: (String, AiTaskDraft) -> Unit,
    onDismissDraft: (String) -> Unit,
    onIndexGallery: () -> Unit,
    onIndexSafFolder: (Uri) -> Unit,
    onSaveDirectFile: (Uri) -> Unit,
    onSearchMedia: (String) -> Unit,
    onImportModel: (Uri) -> Unit,
    onSelectModel: (LocalModelEntity) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    var activeTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_screen"),
    ) {
        // Offline badge, Companion 3D Orb & sub-tab bar
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompanionOrb3D(
                    mood = if (isThinking) CompanionMoodState.REMINDER else CompanionMoodState.GREETING,
                    size = 34.dp,
                )
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(18.dp))
                Text(strings.aiSubtitle, style = MaterialTheme.typography.labelMedium, color = colors.goldAccent)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    AiSubTab.CHAT to strings.aiTabChat,
                    AiSubTab.ASSISTANT_HUB to strings.aiTabMyAssistant,
                    AiSubTab.MEDIA_SEARCH to strings.aiTabMediaSearch,
                    AiSubTab.MODELS to strings.aiTabModels,
                ).forEach { (tab, label) ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(label) },
                        modifier = Modifier.testTag("ai_subtab_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        when (activeTab) {
            AiSubTab.CHAT -> AiChatTab(
                prefs = prefs,
                messages = messages,
                isThinking = isThinking,
                isSpeaking = isSpeaking,
                onSendPrompt = onSendPrompt,
                onConfirmDraft = onConfirmDraft,
                onDismissDraft = onDismissDraft,
                onSpeakText = onSpeakText,
                onStopSpeaking = onStopSpeaking,
            )
            AiSubTab.ASSISTANT_HUB -> MyAssistantHubTab(
                prefs = prefs,
                tasks = tasks,
                journals = journals,
                isSpeaking = isSpeaking,
                onSpeakText = onSpeakText,
                onStopSpeaking = onStopSpeaking,
                onOpenTask = onOpenTask,
            )
            AiSubTab.MEDIA_SEARCH -> MediaSearchTab(
                mediaResults = mediaResults,
                isIndexing = isIndexingMedia,
                onIndexGallery = onIndexGallery,
                onIndexSafFolder = onIndexSafFolder,
                onSaveDirectFile = onSaveDirectFile,
                onSearchMedia = onSearchMedia,
            )
            AiSubTab.MODELS -> LocalModelsTab(
                prefs = prefs,
                models = models,
                hardwareInfo = hardwareInfo,
                onImportModel = onImportModel,
                onSelectModel = onSelectModel,
            )
        }
    }
}

@Composable
private fun AiChatTab(
    prefs: UserPrefsState,
    messages: List<AiChatMessage>,
    isThinking: Boolean,
    isSpeaking: Boolean,
    onSendPrompt: (String) -> Unit,
    onConfirmDraft: (String, AiTaskDraft) -> Unit,
    onDismissDraft: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    var input by remember { mutableStateOf("") }

    val quickPrompts = if (prefs.language == AppLanguage.AR) {
        listOf(
            "ذكرني يوم 27 الساعة 6 مساءً بمراجعة حساباتي",
            "ذكرني كل يوم الساعة 5 صباحاً بصلاة الفجر",
            "ما هي مهامي غداً؟",
            "رتب جدول الغد",
            "لخص يومياتي",
            "أعطني تقريراً أسبوعياً",
            "ابحث لي عن صورة فيها كلب",
        )
    } else {
        listOf(
            "Remind me on day 27 at 6 PM to review my accounts",
            "Remind me every day at 5 AM for Fajr prayer",
            "What are my tasks tomorrow?",
            "Organize tomorrow",
            "Summarize my journals",
            "Weekly report",
            "Find a photo with a dog",
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickPrompts.forEach { sample ->
                AssistChip(
                    onClick = { onSendPrompt(sample) },
                    label = { Text(sample, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(strings.aiTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.goldAccent)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(strings.aiInputHint, style = MaterialTheme.typography.bodyMedium, color = colors.mutedText)
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start,
                ) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(if (msg.isUser) 0.85f else 0.96f),
                        containerColor = if (msg.isUser) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        } else {
                            colors.glassSurface
                        },
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            // Confirmation card before creating any task
                            val draft = msg.draftTask
                            if (draft != null && !msg.draftHandled) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(strings.aiConfirmCreateTitle, fontWeight = FontWeight.Bold, color = colors.goldAccent)
                                    Text("${strings.taskTitleLabel}: ${draft.title}", fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${DateUtils.formatDate(draft.dueAtMillis, prefs.language)} • ${DateUtils.formatTime(draft.dueAtMillis, prefs.language)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        "${draft.category.label(prefs.language)} • ${draft.priority.label(prefs.language)} • ${draft.recurrenceType.label(prefs.language)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.lavenderAccent,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { onConfirmDraft(msg.id, draft) },
                                            modifier = Modifier.weight(1f).testTag("ai_confirm_task_btn"),
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.aiConfirmSaveBtn)
                                        }
                                        OutlinedButton(
                                            onClick = { onDismissDraft(msg.id) },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.aiDiscardBtn)
                                        }
                                    }
                                }
                            }

                            if (msg.matchedMedia.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    msg.matchedMedia.forEach { media ->
                                        MediaResultThumbnail(media = media, modifier = Modifier.width(130.dp))
                                    }
                                }
                            }

                            if (!msg.isUser && !msg.speakableSummary.isNullOrBlank()) {
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(
                                        onClick = {
                                            if (isSpeaking) onStopSpeaking() else onSpeakText(msg.speakableSummary)
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isSpeaking) strings.stopSpeakingBtn else strings.speakBriefingBtn)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isThinking) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("YAWMI AI...", color = colors.mutedText)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(strings.aiInputHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input"),
                shape = RoundedCornerShape(18.dp),
                maxLines = 3,
            )
            IconButton(
                onClick = {
                    val toSend = input.trim()
                    if (toSend.isNotEmpty()) {
                        input = ""
                        onSendPrompt(toSend)
                    }
                },
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .testTag("ai_send_button"),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = strings.aiSendBtn,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun MyAssistantHubTab(
    prefs: UserPrefsState,
    tasks: List<TaskEntity>,
    journals: List<DecryptedJournal>,
    isSpeaking: Boolean,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    val now = System.currentTimeMillis()
    val todayStart = DateUtils.startOfDayMillis(now)
    val todayEnd = DateUtils.endOfDayMillis(now)
    val tomorrowStart = DateUtils.startOfDayMillis(DateUtils.addDays(now, 1))
    val tomorrowEnd = DateUtils.endOfDayMillis(tomorrowStart)

    val context = LocalContext.current
    val use24Hour = DateUtils.is24HourEffective(context, prefs.timeFormatPref)
    val overdue = tasks.filter { !it.isCompleted && it.dueAtMillis < now - 60_000L }.sortedBy { it.dueAtMillis }
    val remainingToday = tasks.filter { !it.isCompleted && it.dueAtMillis in now..todayEnd }.sortedBy { it.dueAtMillis }
    val nextTask = remainingToday.firstOrNull() ?: overdue.firstOrNull()
    val tomorrowTasks = tasks.filter { !it.isCompleted && it.dueAtMillis in tomorrowStart..tomorrowEnd }.sortedBy { it.dueAtMillis }

    val briefingText = remember(tasks, prefs, now) {
        HumanizedReminderEngine().buildCompanionBriefing(
            nowMillis = now,
            tasks = tasks,
            language = prefs.language,
            speechStyle = prefs.speechStyle,
            use24Hour = use24Hour,
            username = prefs.username,
            quietHoursActive = com.example.notifications.AlarmReceiver.isInsideQuietHours(prefs),
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("assistant_hub_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.assistantSmartSummaryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.goldAccent)
                    Text(briefingText, style = MaterialTheme.typography.bodyLarge)
                    Button(
                        onClick = { if (isSpeaking) onStopSpeaking() else onSpeakText(briefingText) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isSpeaking) strings.stopSpeakingBtn else strings.speakBriefingBtn)
                    }
                }
            }
        }

        item {
            AssistantSectionCard(
                title = strings.assistantNowTitle,
                subtitle = nextTask?.let { "${it.title} • ${DateUtils.formatTime(it.dueAtMillis, prefs.language)}" }
                    ?: strings.noUpcomingAppointment,
                onClick = { nextTask?.let(onOpenTask) },
            )
        }

        item {
            AssistantSectionCard(
                title = "${strings.assistantOverdueTitle} (${overdue.size})",
                subtitle = overdue.take(3).joinToString("\n") { "• ${it.title}" }.ifBlank { strings.emptyMissedHint },
                isWarning = overdue.isNotEmpty(),
                onClick = { overdue.firstOrNull()?.let(onOpenTask) },
            )
        }

        item {
            AssistantSectionCard(
                title = "${strings.assistantRemainingTitle} (${remainingToday.size})",
                subtitle = remainingToday.take(4).joinToString("\n") {
                    "• ${DateUtils.formatTime(it.dueAtMillis, prefs.language)} — ${it.title}"
                }.ifBlank { strings.noTasksToday },
                onClick = { remainingToday.firstOrNull()?.let(onOpenTask) },
            )
        }

        item {
            AssistantSectionCard(
                title = "${strings.assistantTomorrowTitle} (${tomorrowTasks.size})",
                subtitle = tomorrowTasks.take(4).joinToString("\n") {
                    "• ${DateUtils.formatTime(it.dueAtMillis, prefs.language)} — ${it.title}"
                }.ifBlank {
                    if (prefs.language == AppLanguage.AR) "غداً مفتوح لترتيب أولوياتك (${journals.size} يومية محفوظة)"
                    else "Tomorrow is open to plan (${journals.size} saved journals)"
                },
                onClick = { tomorrowTasks.firstOrNull()?.let(onOpenTask) },
            )
        }

        item { Spacer(modifier = Modifier.height(68.dp)) }
    }
}

@Composable
private fun AssistantSectionCard(
    title: String,
    subtitle: String,
    isWarning: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = LocalYawmiColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isWarning) colors.danger.copy(alpha = 0.55f) else colors.glassBorder,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isWarning) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.mutedText)
        }
    }
}

@Composable
private fun MediaSearchTab(
    mediaResults: List<IndexedMediaEntity>,
    isIndexing: Boolean,
    onIndexGallery: () -> Unit,
    onIndexSafFolder: (Uri) -> Unit,
    onSaveDirectFile: (Uri) -> Unit,
    onSearchMedia: (String) -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    var query by remember { mutableStateOf("") }

    val galleryPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onIndexGallery()
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> uri?.let(onIndexSafFolder) }

    val directFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onSaveDirectFile) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("media_search_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.mediaIndexTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            onSearchMedia(it)
                        },
                        placeholder = { Text(strings.mediaSearchHint) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("media_search_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, galleryPermission) == PackageManager.PERMISSION_GRANTED
                                if (granted) onIndexGallery() else permLauncher.launch(galleryPermission)
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.mediaScanGalleryBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { folderPicker.launch(null) },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.mediaImportFolderBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = { directFilePicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.mediaImportFileBtn)
                    }
                    if (isIndexing) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(strings.mediaIndexingProgress, style = MaterialTheme.typography.bodyMedium, color = colors.goldAccent)
                    }
                }
            }
        }

        items(mediaResults, key = { it.id }) { item ->
            MediaResultThumbnail(media = item, modifier = Modifier.fillMaxWidth())
        }
        item { Spacer(modifier = Modifier.height(68.dp)) }
    }
}

@Composable
private fun MediaResultThumbnail(
    media: IndexedMediaEntity,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalYawmiColors.current
    val isImage = media.mimeType.startsWith("image/")
    val modelAny: Any = if (media.uriOrPath.startsWith("content://") || media.uriOrPath.startsWith("file://")) {
        Uri.parse(media.uriOrPath)
    } else {
        File(media.uriOrPath)
    }

    GlassCard(
        modifier = modifier.clickable {
            runCatching {
                val targetUri = if (media.uriOrPath.startsWith("content://")) {
                    Uri.parse(media.uriOrPath)
                } else {
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        File(media.uriOrPath),
                    )
                }
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(targetUri, media.mimeType)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(viewIntent)
            }
        },
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isImage) {
                AsyncImage(
                    model = modelAny,
                    contentDescription = media.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.lavenderAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Description, contentDescription = media.displayName, tint = colors.lavenderAccent)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(media.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val tags = media.labelsAr.ifBlank { media.labelsEn }
                if (tags.isNotBlank()) {
                    Text(tags, style = MaterialTheme.typography.bodyMedium, color = colors.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun LocalModelsTab(
    prefs: UserPrefsState,
    models: List<LocalModelEntity>,
    hardwareInfo: DeviceHardwareInfo,
    onImportModel: (Uri) -> Unit,
    onSelectModel: (LocalModelEntity) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    val modelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onImportModel) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("local_models_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.modelManagerTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings.deviceRamLabel}: ${String.format("%.1f", hardwareInfo.totalRamGb)} GB", color = colors.goldAccent)
                        Text("${strings.freeStorageLabel}: ${String.format("%.1f", hardwareInfo.freeStorageGb)} GB", color = colors.lavenderAccent)
                    }
                    Button(
                        onClick = { modelPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.importLocalModelBtn)
                    }
                }
            }
        }

        items(models, key = { it.id }) { model ->
            val isActive = prefs.activeAiModelId == model.id
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (isActive) colors.goldAccent else colors.glassBorder,
                onClick = { if (model.isInstalled) onSelectModel(model) },
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Memory, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(model.name, fontWeight = FontWeight.Bold)
                        }
                        if (isActive) {
                            Text(strings.activeModelLabel, color = colors.success, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(
                        text = if (prefs.language == AppLanguage.AR) model.descriptionAr else model.descriptionEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText,
                    )
                    Text(
                        text = "${model.sizeMb} MB • RAM >= ${model.minRamGb} GB",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.lavenderAccent,
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(68.dp)) }
    }
}
