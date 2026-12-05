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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.ai.AiTaskDraft
import com.example.ai.DeviceHardwareInfo
import com.example.ai.HumanizedReminderEngine
import com.example.ai.LocalModelManager
import com.example.ai.ModelDownloadState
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
    modelDownloads: Map<String, ModelDownloadState> = emptyMap(),
    hardwareInfo: DeviceHardwareInfo,
    isSpeaking: Boolean,
    onSendPrompt: (String) -> Unit,
    onConfirmDraft: (String, AiTaskDraft) -> Unit,
    onDismissDraft: (String) -> Unit,
    onIndexGallery: () -> Unit,
    onIndexSafFolder: (Uri) -> Unit,
    onSaveDirectFile: (Uri) -> Unit,
    onSearchMedia: (String) -> Unit,
    onDownloadModel: (LocalModelEntity) -> Unit = {},
    onCancelDownload: (String) -> Unit = {},
    onAddCustomModelUrl: (name: String, url: String) -> Unit = { _, _ -> },
    onDeleteModel: (LocalModelEntity) -> Unit = {},
    onSelectModel: (LocalModelEntity) -> Unit,
    onSaveHfToken: (String) -> Unit = {},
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
                modelDownloads = modelDownloads,
                hardwareInfo = hardwareInfo,
                onDownloadModel = onDownloadModel,
                onCancelDownload = onCancelDownload,
                onAddCustomModelUrl = onAddCustomModelUrl,
                onDeleteModel = onDeleteModel,
                onSelectModel = onSelectModel,
                onSaveHfToken = onSaveHfToken,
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
    modelDownloads: Map<String, ModelDownloadState>,
    hardwareInfo: DeviceHardwareInfo,
    onDownloadModel: (LocalModelEntity) -> Unit,
    onCancelDownload: (String) -> Unit,
    onAddCustomModelUrl: (name: String, url: String) -> Unit,
    onDeleteModel: (LocalModelEntity) -> Unit,
    onSelectModel: (LocalModelEntity) -> Unit,
    onSaveHfToken: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    var showAddUrlDialog by remember { mutableStateOf(false) }
    var showHfTokenDialog by remember { mutableStateOf(false) }
    var pendingDeleteModel by remember { mutableStateOf<LocalModelEntity?>(null) }

    val orderedModels = remember(models, prefs.activeAiModelId) {
        models.sortedWith(
            compareByDescending<LocalModelEntity> { it.id == prefs.activeAiModelId }
                .thenByDescending { it.id == LocalModelManager.BUILTIN_HYBRID_ID }
                .thenByDescending { it.isInstalled }
                .thenByDescending { it.id.startsWith("gemma_4_") }
                .thenBy { it.sizeMb }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("local_models_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.modelManagerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = colors.goldAccent.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "${strings.deviceRamLabel}: ${String.format("%.1f", hardwareInfo.totalRamGb)} GB",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.goldAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = colors.lavenderAccent.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "${strings.freeStorageLabel}: ${String.format("%.1f", hardwareInfo.freeStorageGb)} GB",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.lavenderAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showAddUrlDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_custom_model_url_btn"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.addCustomModelUrlBtn)
                    }

                    OutlinedButton(
                        onClick = { showHfTokenDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hf_token_btn"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = if (prefs.huggingFaceToken.isNotBlank()) colors.success else colors.goldAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (prefs.huggingFaceToken.isNotBlank()) {
                                "${strings.hfTokenBtn} ✓"
                            } else {
                                strings.hfTokenBtn
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        items(orderedModels, key = { it.id }) { model ->
            val isBuiltin = model.id == LocalModelManager.BUILTIN_HYBRID_ID
            val isActive = prefs.activeAiModelId == model.id
            val isLiteRt = LocalModelManager.isLiteRtModel(model)
            val dlState = modelDownloads[model.id]
            val isDownloading = dlState?.isQueuedOrRunning == true
            val lowRam = !isBuiltin && (hardwareInfo.totalRamGb + 0.35 < model.minRamGb)

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("model_card_${model.id}"),
                borderColor = when {
                    isActive -> colors.goldAccent
                    isDownloading -> colors.lavenderAccent
                    model.id.startsWith("gemma_4_") -> colors.goldAccent.copy(alpha = 0.45f)
                    else -> colors.glassBorder
                },
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.Memory,
                                contentDescription = null,
                                tint = if (isActive) colors.goldAccent else colors.lavenderAccent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = model.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.success.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = strings.activeModelLabel,
                                    color = colors.success,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = if (prefs.language == AppLanguage.AR) model.descriptionAr else model.descriptionEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.mutedText,
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val sizeText = when {
                            isBuiltin -> strings.builtinAlwaysReadyLabel
                            model.sizeMb >= 1024 -> "${String.format("%.2f", model.sizeMb / 1024.0)} GB"
                            model.sizeMb > 0 -> "${model.sizeMb} MB"
                            else -> "Custom URL"
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.lavenderAccent.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = sizeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.lavenderAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (lowRam) colors.warning.copy(alpha = 0.18f) else colors.goldAccent.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = "RAM >= ${model.minRamGb} GB",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (lowRam) colors.warning else colors.goldAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        if (isLiteRt) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.success.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "LiteRT-LM GPU/CPU",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.success,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    if (lowRam) {
                        Text(
                            text = strings.lowRamWarningLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.warning,
                        )
                    }

                    if (!isDownloading && !model.isInstalled && !dlState?.errorMessage.isNullOrBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (dlState?.isAuthRequired == true) {
                                    strings.hfTokenAuthErrorHint
                                } else {
                                    dlState?.errorMessage ?: ""
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.danger,
                            )
                            if (dlState?.isAuthRequired == true) {
                                OutlinedButton(
                                    onClick = { showHfTokenDialog = true },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("auth_prompt_token_${model.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.hfTokenBtn)
                                }
                            }
                        }
                    }

                    val actionKey = when {
                        isDownloading -> "downloading"
                        !model.isInstalled -> "not_installed"
                        isActive -> "active"
                        else -> "installed"
                    }

                    AnimatedContent(
                        targetState = actionKey,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "model_card_action_${model.id}",
                    ) { stateKey ->
                        when (stateKey) {
                            "downloading" -> {
                                val pct = dlState?.progress ?: -1f
                                val downloadedMb = ((dlState?.downloadedBytes ?: 0L) / (1024L * 1024L))
                                val totalMb = ((dlState?.totalBytes ?: -1L) / (1024L * 1024L))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (pct >= 0f) "${strings.downloadingLabel} ${(pct * 100).toInt()}%" else strings.downloadingLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.goldAccent,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (totalMb > 0L) {
                                            Text(
                                                text = "$downloadedMb / $totalMb MB",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.mutedText,
                                            )
                                        }
                                    }
                                    if (pct >= 0f) {
                                        LinearProgressIndicator(
                                            progress = { pct.coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                            color = colors.goldAccent,
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                            color = colors.goldAccent,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onCancelDownload(model.id) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("cancel_download_${model.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.cancelDownloadBtn, color = colors.danger)
                                    }
                                }
                            }

                            "not_installed" -> {
                                Button(
                                    onClick = { onDownloadModel(model) },
                                    enabled = LocalModelManager.isValidDirectUrl(model.downloadUrl),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("download_model_${model.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.downloadModelBtn, fontWeight = FontWeight.Bold)
                                }
                            }

                            else -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (!isActive) {
                                        Button(
                                            onClick = { onSelectModel(model) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("activate_model_${model.id}"),
                                            shape = RoundedCornerShape(14.dp),
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.activateModelBtn, fontWeight = FontWeight.SemiBold)
                                        }
                                    } else {
                                        Surface(
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.success.copy(alpha = 0.14f),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = strings.activeModelLabel,
                                                    color = colors.success,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                    if (!isBuiltin) {
                                        OutlinedButton(
                                            onClick = { pendingDeleteModel = model },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("delete_model_${model.id}"),
                                            shape = RoundedCornerShape(14.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = strings.deleteModelBtn,
                                                tint = colors.danger,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.deleteModelBtn, color = colors.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(68.dp)) }
    }

    if (showAddUrlDialog) {
        var customName by remember { mutableStateOf("") }
        var customUrl by remember { mutableStateOf("") }
        var showUrlError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddUrlDialog = false },
            title = { Text(strings.customModelUrlTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text(strings.customModelNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_model_name_input"),
                    )
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it; showUrlError = false },
                        label = { Text(strings.customModelUrlLabel) },
                        singleLine = true,
                        isError = showUrlError,
                        modifier = Modifier.fillMaxWidth().testTag("custom_model_url_input"),
                    )
                    if (showUrlError) {
                        Text(
                            text = strings.customModelInvalidUrlErr,
                            color = colors.danger,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customName.isBlank() || !LocalModelManager.isValidDirectUrl(customUrl)) {
                            showUrlError = true
                        } else {
                            showAddUrlDialog = false
                            onAddCustomModelUrl(customName.trim(), customUrl.trim())
                        }
                    },
                    modifier = Modifier.testTag("custom_model_submit_btn"),
                ) {
                    Text(strings.downloadModelBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddUrlDialog = false }) {
                    Text(strings.cancelBtn)
                }
            },
        )
    }

    if (showHfTokenDialog) {
        var tokenInput by remember(prefs.huggingFaceToken) { mutableStateOf(prefs.huggingFaceToken) }

        AlertDialog(
            onDismissRequest = { showHfTokenDialog = false },
            title = { Text(strings.hfTokenDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.hfTokenHelperDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText,
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text(strings.hfTokenFieldLabel) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("hf_token_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHfTokenDialog = false
                        onSaveHfToken(tokenInput.trim())
                    },
                    modifier = Modifier.testTag("hf_token_save_btn"),
                ) {
                    Text(strings.hfTokenSaveBtn)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (prefs.huggingFaceToken.isNotBlank()) {
                        TextButton(
                            onClick = {
                                showHfTokenDialog = false
                                onSaveHfToken("")
                            },
                            modifier = Modifier.testTag("hf_token_clear_btn"),
                        ) {
                            Text(strings.hfTokenClearBtn, color = colors.danger)
                        }
                    }
                    TextButton(onClick = { showHfTokenDialog = false }) {
                        Text(strings.cancelBtn)
                    }
                }
            },
        )
    }

    pendingDeleteModel?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteModel = null },
            title = { Text(strings.deleteModelConfirmTitle) },
            text = { Text("${target.name}\n\n${strings.deleteModelConfirmDesc}") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger),
                    onClick = {
                        pendingDeleteModel = null
                        onDeleteModel(target)
                    },
                    modifier = Modifier.testTag("confirm_delete_model_btn"),
                ) {
                    Text(strings.deleteModelBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteModel = null }) {
                    Text(strings.cancelBtn)
                }
            },
        )
    }
}
