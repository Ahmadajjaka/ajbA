package com.example.ui.journals

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.BilingualLabelDictionary
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.local.db.AttachmentEntity
import com.example.data.repository.DecryptedJournal
import com.example.domain.model.JournalMood
import com.example.domain.model.TaskCategory
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalYawmiColors
import java.io.File

@Composable
fun JournalsScreen(
    journals: List<DecryptedJournal>,
    attachments: List<AttachmentEntity>,
    language: AppLanguage,
    onAddJournal: () -> Unit,
    onEditJournal: (DecryptedJournal) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedYearMonth by remember { mutableStateOf<String?>(null) }

    val archiveKeys = remember(journals) {
        journals.map { it.yearMonthKey }.distinct().sortedDescending()
    }

    val filtered = remember(journals, searchQuery, selectedYearMonth) {
        val normQ = BilingualLabelDictionary.normalizeArabic(searchQuery)
        journals.filter { j ->
            val matchesMonth = selectedYearMonth == null || j.yearMonthKey == selectedYearMonth
            val matchesText = normQ.isBlank() ||
                BilingualLabelDictionary.normalizeArabic(j.title).contains(normQ) ||
                BilingualLabelDictionary.normalizeArabic(j.body).contains(normQ) ||
                BilingualLabelDictionary.normalizeArabic(j.notes).contains(normQ)
            matchesMonth && matchesText
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddJournal,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("journals_fab_add"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.newJournalTitle)
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("journals_screen"),
        ) {
            // Search & Privacy Badge
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchJournalsHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journals_search_input"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = selectedYearMonth == null,
                        onClick = { selectedYearMonth = null },
                        label = { Text(strings.filterAll) },
                    )
                    archiveKeys.forEach { ym ->
                        FilterChip(
                            selected = selectedYearMonth == ym,
                            onClick = { selectedYearMonth = if (selectedYearMonth == ym) null else ym },
                            label = { Text(ym) },
                        )
                    }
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
                        text = strings.emptyJournalsHint,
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
                    items(filtered, key = { it.id }) { entry ->
                        val entryAtts = attachments.filter { it.ownerType == "JOURNAL" && it.ownerId == entry.id }
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journal_card_${entry.id}"),
                            onClick = { onEditJournal(entry) },
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${entry.mood.emoji} ${entry.title}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = strings.privacyProtectedLabel,
                                        tint = colors.goldAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${DateUtils.formatShortDate(entry.createdAtMillis, language)} • ${DateUtils.formatTime(entry.createdAtMillis, language)} • ${entry.category.label(language)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.lavenderAccent,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = entry.body,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val firstImage = entryAtts.firstOrNull { it.mimeType.startsWith("image/") }
                                if (firstImage != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    AsyncImage(
                                        model = File(firstImage.localPath),
                                        contentDescription = firstImage.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(130.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(76.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JournalEditorBottomSheet(
    initialJournal: DecryptedJournal?,
    existingAttachments: List<AttachmentEntity>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (DecryptedJournal, List<Uri>) -> Unit,
    onDelete: (Long) -> Unit,
    onDeleteAttachment: (AttachmentEntity) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(initialJournal?.title ?: "") }
    var body by remember { mutableStateOf(initialJournal?.body ?: "") }
    var notes by remember { mutableStateOf(initialJournal?.notes ?: "") }
    var mood by remember { mutableStateOf(initialJournal?.mood ?: JournalMood.CALM) }
    var category by remember { mutableStateOf(initialJournal?.category ?: TaskCategory.PERSONAL) }
    var showError by remember { mutableStateOf(false) }
    val pendingUris = remember { mutableStateListOf<Uri>() }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { pendingUris += it } }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { pendingUris += it } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (initialJournal == null) strings.newJournalTitle else strings.editJournalTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (initialJournal != null) {
                    IconButton(onClick = { onDelete(initialJournal.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = strings.deleteJournalBtn, tint = colors.danger)
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; showError = false },
                label = { Text(strings.journalTitleLabel) },
                isError = showError,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_title_input"),
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it; showError = false },
                label = { Text(strings.journalBodyLabel) },
                minLines = 5,
                maxLines = 12,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_body_input"),
            )

            Text(strings.journalMoodLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JournalMood.entries.forEach { m ->
                    FilterChip(
                        selected = mood == m,
                        onClick = { mood = m },
                        label = { Text("${m.emoji} ${m.label(language)}") },
                    )
                }
            }

            Text(strings.taskCategoryLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label(language)) },
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.journalNotesLabel) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.attachPhotoBtn)
                }
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.attachFileBtn)
                }
            }

            existingAttachments.forEach { att ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(att.displayName, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onDeleteAttachment(att) }) {
                        Icon(Icons.Filled.Delete, contentDescription = strings.deleteJournalBtn, tint = colors.danger)
                    }
                }
            }
            if (pendingUris.isNotEmpty()) {
                Text("+ ${pendingUris.size} ${strings.taskAttachmentsLabel}", color = colors.goldAccent)
            }

            Button(
                onClick = {
                    if (title.isBlank() && body.isBlank()) {
                        showError = true
                    } else {
                        val finalTitle = title.ifBlank { body.take(32) }
                        val entry = (initialJournal ?: DecryptedJournal(title = finalTitle, body = body)).copy(
                            title = finalTitle.trim(),
                            body = body.trim(),
                            notes = notes.trim(),
                            mood = mood,
                            category = category,
                        )
                        onSave(entry, pendingUris.toList())
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("journal_save_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(strings.saveJournalBtn, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
