package com.example.ui.tasks

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.local.db.AttachmentEntity
import com.example.data.local.db.TaskEntity
import com.example.domain.model.AlertDurationOption
import com.example.domain.model.AlertMode
import com.example.domain.model.CompanionMoodState
import com.example.domain.model.RecurrenceType
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.ui.components.CompanionOrb3D
import com.example.ui.theme.CollapsibleAdvancedCard
import com.example.ui.theme.LocalYawmiColors
import com.example.ui.theme.TaskColorPalette
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorBottomSheet(
    initialTask: TaskEntity?,
    initialDateMillis: Long,
    existingAttachments: List<AttachmentEntity>,
    language: AppLanguage,
    use24Hour: Boolean = false,
    defaultAlertDurationSeconds: Int = 60,
    onDismiss: () -> Unit,
    onSave: (TaskEntity, List<Uri>) -> Unit,
    onDelete: (Long) -> Unit,
    onDeleteAttachment: (AttachmentEntity) -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var description by remember { mutableStateOf(initialTask?.description ?: "") }
    var dueAtMillis by remember { mutableLongStateOf(initialTask?.dueAtMillis ?: initialDateMillis) }
    var endAtMillis by remember { mutableStateOf(initialTask?.endAtMillis) }
    var priority by remember { mutableStateOf(initialTask?.priorityEnum() ?: TaskPriority.NORMAL) }
    var category by remember { mutableStateOf(initialTask?.categoryEnum() ?: TaskCategory.PERSONAL) }
    var colorHex by remember { mutableLongStateOf(initialTask?.colorHex ?: TaskCategory.PERSONAL.defaultColorHex) }
    var recurrence by remember { mutableStateOf(initialTask?.recurrenceEnum() ?: RecurrenceType.NONE) }
    var weekdaysMask by remember { mutableIntStateOf(initialTask?.recurrenceWeekdaysMask ?: 0) }
    var customIntervalDays by remember { mutableStateOf((initialTask?.recurrenceIntervalDays ?: 2).toString()) }
    var alertMode by remember { mutableStateOf(initialTask?.alertModeEnum() ?: AlertMode.STANDARD_SOUND) }
    var alertDurationSeconds by remember { mutableIntStateOf(initialTask?.alertDurationSeconds ?: 0) }
    var ringtoneUri by remember { mutableStateOf(initialTask?.ringtoneUri) }
    var vibrateEnabled by remember { mutableStateOf(initialTask?.vibrateEnabled ?: true) }
    var repeatUntilAck by remember { mutableStateOf(initialTask?.repeatUntilAck ?: false) }
    var isWakeUpAlarm by remember { mutableStateOf(initialTask?.isWakeUpAlarm ?: false) }
    var notes by remember { mutableStateOf(initialTask?.notes ?: "") }
    var showTitleError by remember { mutableStateOf(false) }

    val selectedOffsets = remember {
        mutableStateListOf<Int>().apply {
            addAll(initialTask?.offsetMinutesList() ?: listOf(0))
        }
    }
    val pendingUris = remember { mutableStateListOf<Uri>() }

    var moreOptionsExpanded by remember {
        mutableStateOf(
            initialTask != null && (
                initialTask.description.isNotBlank() ||
                    initialTask.endAtMillis != null ||
                    initialTask.recurrenceEnum() != RecurrenceType.NONE ||
                    initialTask.offsetMinutesList() != listOf(0) ||
                    !initialTask.ringtoneUri.isNullOrBlank() ||
                    initialTask.repeatUntilAck ||
                    initialTask.notes.isNotBlank() ||
                    existingAttachments.isNotEmpty() ||
                    !initialTask.vibrateEnabled
                )
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { pendingUris += it } }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { pendingUris += it } }

    val ringtonePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            ringtoneUri = picked?.toString()
        }
    }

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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompanionOrb3D(
                        mood = if (isWakeUpAlarm || priority == TaskPriority.URGENT) CompanionMoodState.URGENT_ALERT else CompanionMoodState.REMINDER,
                        size = 40.dp,
                    )
                    Text(
                        text = if (initialTask == null) strings.newTaskTitle else strings.editTaskTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (initialTask != null) {
                    IconButton(
                        onClick = { onDelete(initialTask.id) },
                        modifier = Modifier.testTag("task_delete_button"),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = strings.deleteTaskBtn, tint = colors.danger)
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; showTitleError = false },
                label = { Text(strings.taskTitleLabel) },
                isError = showTitleError,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input"),
            )

            // Date & Start Time Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = dueAtMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val updated = Calendar.getInstance().apply {
                                    timeInMillis = dueAtMillis
                                    set(Calendar.YEAR, y)
                                    set(Calendar.MONTH, m)
                                    set(Calendar.DAY_OF_MONTH, d)
                                }
                                dueAtMillis = updated.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH),
                        ).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("task_date_picker_btn"),
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(DateUtils.formatShortDate(dueAtMillis, language))
                }

                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = dueAtMillis }
                        TimePickerDialog(
                            context,
                            { _, h, min ->
                                dueAtMillis = DateUtils.combineDateAndTime(dueAtMillis, h, min)
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            use24Hour,
                        ).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("task_time_picker_btn"),
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(DateUtils.formatTime(dueAtMillis, language, use24Hour))
                }
            }

            // Priority
            Text(strings.taskPriorityLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label(language)) },
                    )
                }
            }

            // Category
            Text(strings.taskCategoryLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = {
                            category = cat
                            colorHex = cat.defaultColorHex
                        },
                        label = { Text(cat.label(language)) },
                    )
                }
            }

            // Alert & Spoken AI Voice Mode
            Text(strings.taskAlertModeLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlertMode.entries.forEach { mode ->
                    FilterChip(
                        selected = alertMode == mode,
                        onClick = { alertMode = mode },
                        label = { Text(mode.label(language)) },
                    )
                }
            }

            // Alert & Music Duration (15s, 30s, 1m, 2m, 5m, Until stopped, or Global Default)
            Text(strings.alertDurationLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val defaultLabel = AlertDurationOption.formatTaskDuration(0, defaultAlertDurationSeconds, language)
                FilterChip(
                    selected = alertDurationSeconds == 0,
                    onClick = { alertDurationSeconds = 0 },
                    label = { Text(defaultLabel) },
                    modifier = Modifier.testTag("task_duration_default"),
                )
                AlertDurationOption.entries.forEach { opt ->
                    FilterChip(
                        selected = alertDurationSeconds == opt.seconds,
                        onClick = { alertDurationSeconds = opt.seconds },
                        label = { Text(opt.label(language)) },
                        modifier = Modifier.testTag("task_duration_${opt.seconds}"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.taskWakeUpAlarmLabel, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = isWakeUpAlarm, onCheckedChange = { isWakeUpAlarm = it })
            }

            // Collapsed-by-default More Options (Description, End Time, Color, Recurrence, Ringtone, Offsets, Vibration, Notes, Attachments)
            CollapsibleAdvancedCard(
                title = strings.moreOptionsTitle,
                expanded = moreOptionsExpanded,
                onToggle = { moreOptionsExpanded = !moreOptionsExpanded },
                headerModifier = Modifier.testTag("task_more_options_toggle"),
                icon = Icons.Filled.Tune,
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.taskDescLabel) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_description_input"),
                )

                // Optional End Time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OutlinedButton(
                        onClick = {
                            val base = endAtMillis ?: (dueAtMillis + 60 * 60_000L)
                            val cal = Calendar.getInstance().apply { timeInMillis = base }
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    endAtMillis = DateUtils.combineDateAndTime(dueAtMillis, h, min)
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                use24Hour,
                            ).show()
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(
                            text = endAtMillis?.let { "${strings.taskEndTimeLabel}: ${DateUtils.formatTime(it, language, use24Hour)}" }
                                ?: strings.taskEndTimeLabel,
                        )
                    }
                    if (endAtMillis != null) {
                        TextButton(onClick = { endAtMillis = null }) {
                            Text(strings.taskEndTimeOptional, color = colors.mutedText)
                        }
                    }
                }

                // Color Palette
                Text(strings.taskColorLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TaskColorPalette.forEach { swatch ->
                        val selected = colorHex == swatch
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { colorHex = swatch },
                        )
                    }
                }

                // Recurrence
                Text(strings.taskRecurrenceLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecurrenceType.entries.forEach { rec ->
                        FilterChip(
                            selected = recurrence == rec,
                            onClick = { recurrence = rec },
                            label = { Text(rec.label(language)) },
                        )
                    }
                }

                if (recurrence == RecurrenceType.SPECIFIC_WEEKDAYS) {
                    val dayLabels = if (language == AppLanguage.AR) {
                        listOf("إثنين" to 1, "ثلاثاء" to 2, "أربعاء" to 4, "خميس" to 8, "جمعة" to 16, "سبت" to 32, "أحد" to 64)
                    } else {
                        listOf("Mon" to 1, "Tue" to 2, "Wed" to 4, "Thu" to 8, "Fri" to 16, "Sat" to 32, "Sun" to 64)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dayLabels.forEach { (label, bit) ->
                            val active = (weekdaysMask and bit) != 0
                            FilterChip(
                                selected = active,
                                onClick = { weekdaysMask = if (active) weekdaysMask and bit.inv() else weekdaysMask or bit },
                                label = { Text(label) },
                            )
                        }
                    }
                } else if (recurrence == RecurrenceType.CUSTOM_DAYS) {
                    OutlinedTextField(
                        value = customIntervalDays,
                        onValueChange = { customIntervalDays = it.filter(Char::isDigit).take(3) },
                        label = { Text(if (language == AppLanguage.AR) "كل كم يوم؟" else "Every N days") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (alertMode == AlertMode.CUSTOM_RINGTONE || alertMode == AlertMode.MUSICAL_ALARM) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_NOTIFICATION)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            }
                            ringtonePicker.launch(intent)
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (ringtoneUri.isNullOrBlank()) strings.pickRingtoneBtn else "${strings.pickRingtoneBtn} ✓")
                    }
                }

                // Multiple Reminder Offsets
                Text(strings.taskOffsetsLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                val offsetChoices = listOf(0, 5, 10, 15, 30, 60)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    offsetChoices.forEach { min ->
                        val label = if (min == 0) {
                            if (language == AppLanguage.AR) "عند الموعد" else "At time"
                        } else {
                            if (language == AppLanguage.AR) "قبل $min د" else "-${min}m"
                        }
                        val selected = min in selectedOffsets
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected && selectedOffsets.size > 1) selectedOffsets.remove(min)
                                else if (!selected) selectedOffsets.add(min)
                            },
                            label = { Text(label) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.taskVibrateLabel, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = vibrateEnabled, onCheckedChange = { vibrateEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.taskRepeatUntilAckLabel, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = repeatUntilAck, onCheckedChange = { repeatUntilAck = it })
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.taskNotesLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(strings.taskAttachmentsLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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
                        Text(att.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteAttachment(att) }) {
                            Icon(Icons.Filled.Delete, contentDescription = strings.deleteTaskBtn, tint = colors.danger)
                        }
                    }
                }
                if (pendingUris.isNotEmpty()) {
                    Text(
                        text = "+ ${pendingUris.size} ${strings.taskAttachmentsLabel}",
                        color = colors.goldAccent,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (title.isBlank()) {
                        showTitleError = true
                    } else {
                        val entity = (initialTask ?: TaskEntity(title = "", dueAtMillis = dueAtMillis)).copy(
                            title = title.trim(),
                            description = description.trim(),
                            dueAtMillis = dueAtMillis,
                            endAtMillis = endAtMillis,
                            priority = priority.name,
                            category = category.name,
                            colorHex = colorHex,
                            recurrenceType = recurrence.name,
                            recurrenceWeekdaysMask = weekdaysMask,
                            recurrenceIntervalDays = customIntervalDays.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            reminderOffsetsCsv = selectedOffsets.joinToString(","),
                            alertMode = alertMode.name,
                            alertDurationSeconds = alertDurationSeconds,
                            ringtoneUri = ringtoneUri,
                            vibrateEnabled = vibrateEnabled,
                            repeatUntilAck = repeatUntilAck,
                            isWakeUpAlarm = isWakeUpAlarm,
                            notes = notes.trim(),
                        )
                        onSave(entity, pendingUris.toList())
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("task_save_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(strings.saveTaskBtn, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
