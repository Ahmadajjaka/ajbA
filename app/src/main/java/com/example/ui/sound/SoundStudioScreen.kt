package com.example.ui.sound

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.YawmiVoiceOption
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.db.CustomSoundEntity
import com.example.data.prefs.UserPrefsState
import com.example.domain.model.AlertDurationOption
import com.example.domain.model.AlertSoundPreset
import com.example.domain.model.SpeechStyle
import com.example.domain.model.SplashMusicPreset
import com.example.domain.model.TaskCategory
import com.example.domain.model.TimePeriod
import com.example.domain.model.VoiceProfilePreset
import com.example.ui.theme.CollapsibleAdvancedCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalYawmiColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundStudioScreen(
    prefs: UserPrefsState,
    customSounds: List<CustomSoundEntity>,
    availableVoices: List<YawmiVoiceOption>,
    isPreviewPlaying: Boolean,
    isSpeaking: Boolean,
    onSetSplashMusic: (Boolean, SplashMusicPreset, String) -> Unit,
    onPreviewSplash: (SplashMusicPreset, String, Float) -> Unit,
    onSetDailyWelcome: (Boolean) -> Unit,
    onSetPeriodSound: (TimePeriod, String) -> Unit,
    onSetDefaultAlertPreset: (AlertSoundPreset) -> Unit,
    onSetCategorySound: (String, String) -> Unit,
    onPreviewSoundRef: (String, Float) -> Unit,
    onStopAllAudio: () -> Unit,
    onImportAudio: (Uri, scope: String, applyAsSplash: Boolean) -> Unit,
    onDeleteCustomSound: (CustomSoundEntity) -> Unit,
    onSetVolumes: (splash: Float?, welcome: Float?, alert: Float?, aiVoice: Float?) -> Unit,
    onSetDefaultAlertDurationSeconds: (Int) -> Unit = {},
    onSetVoiceSettings: (SpeechStyle?, VoiceProfilePreset?, String?, Float?, Float?) -> Unit,
    onPreviewVoice: (VoiceProfilePreset) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    var advancedAudioExpanded by remember { mutableStateOf(false) }

    val splashAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { onImportAudio(it, "SPLASH", true) } }

    val generalAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { onImportAudio(it, "ALERT", false) } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sound_studio_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Splash Screen Welcome Music
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.goldAccent)
                        Text(strings.soundSplashSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.enableSplashMusicLabel, modifier = Modifier.weight(1f))
                        Switch(
                            checked = prefs.splashMusicEnabled,
                            onCheckedChange = { enabled ->
                                onSetSplashMusic(enabled, prefs.splashMusicPreset, prefs.splashCustomUri)
                            },
                            modifier = Modifier.testTag("sound_splash_toggle"),
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SplashMusicPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = prefs.splashMusicPreset == preset && prefs.splashCustomUri.isBlank(),
                                onClick = {
                                    onSetSplashMusic(
                                        preset != SplashMusicPreset.NONE,
                                        preset,
                                        "",
                                    )
                                },
                                label = { Text(preset.label(prefs.language)) },
                                modifier = Modifier.testTag("splash_preset_${preset.name.lowercase()}"),
                            )
                        }
                    }

                    if (prefs.splashCustomUri.isNotBlank()) {
                        Text(
                            text = if (prefs.language == AppLanguage.AR) "تم اختيار مقطع مخصص من الهاتف ✓" else "Custom phone audio selected ✓",
                            color = colors.success,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    Text("${strings.splashVolumeLabel}: ${(prefs.splashVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = prefs.splashVolume,
                        onValueChange = { onSetVolumes(it, null, null, null) },
                        valueRange = 0f..1f,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (isPreviewPlaying) onStopAllAudio()
                                else onPreviewSplash(prefs.splashMusicPreset, prefs.splashCustomUri, prefs.splashVolume)
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("sound_preview_splash_btn"),
                        ) {
                            Icon(if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isPreviewPlaying) strings.previewStopBtn else strings.previewPlayBtn)
                        }
                        OutlinedButton(
                            onClick = { splashAudioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.importAudioBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 2. Alert & Reminder Chimes + Loudness + Default Duration
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = colors.goldAccent)
                        Text(strings.soundAlertSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlertSoundPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = prefs.defaultAlertSoundPreset == preset,
                                onClick = {
                                    onSetDefaultAlertPreset(preset)
                                    onPreviewSoundRef(preset.name, prefs.alertVolume)
                                },
                                label = { Text(preset.label(prefs.language)) },
                                modifier = Modifier.testTag("alert_preset_${preset.name.lowercase()}"),
                            )
                        }
                    }

                    Text(strings.defaultAlertDurationLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlertDurationOption.entries.forEach { opt ->
                            FilterChip(
                                selected = prefs.defaultAlertDurationSeconds == opt.seconds,
                                onClick = { onSetDefaultAlertDurationSeconds(opt.seconds) },
                                label = { Text(opt.label(prefs.language)) },
                                modifier = Modifier.testTag("sound_duration_${opt.seconds}"),
                            )
                        }
                    }

                    Text("${strings.alertVolumeLabel}: ${(prefs.alertVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = prefs.alertVolume,
                        onValueChange = { onSetVolumes(null, null, it, null) },
                        valueRange = 0f..1f,
                    )

                    Text("${strings.aiVoiceVolumeLabel}: ${(prefs.aiVoiceVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = prefs.aiVoiceVolume,
                        onValueChange = { onSetVolumes(null, null, null, it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.testTag("ai_voice_volume_slider"),
                    )

                    OutlinedButton(
                        onClick = { generalAudioPicker.launch(arrayOf("audio/*")) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sound_import_alert_btn"),
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.importAudioBtn)
                    }
                }
            }
        }

        // 3. YAWMI AI Voice Quick Card (with directly visible Test Voice button)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = colors.goldAccent)
                        Text(strings.soundVoiceSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Text(strings.voiceLibraryLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceProfilePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = prefs.voiceProfilePreset == preset && prefs.selectedTtsVoiceName.isBlank(),
                                onClick = {
                                    onSetVoiceSettings(null, preset, "", preset.rate, preset.pitch)
                                },
                                label = { Text(preset.label(prefs.language)) },
                                modifier = Modifier.testTag("voice_preset_${preset.name.lowercase()}"),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isSpeaking) onStopAllAudio() else onPreviewVoice(prefs.voiceProfilePreset)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sound_test_voice_btn"),
                    ) {
                        Icon(if (isSpeaking) Icons.Filled.Stop else Icons.Filled.RecordVoiceOver, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSpeaking) strings.previewStopBtn else strings.testVoiceBtn)
                    }
                }
            }
        }

        // 4. Collapsible Advanced Sound Customization (Daily Welcome, Category Sounds, Library, Speech Rate/Pitch)
        item {
            CollapsibleAdvancedCard(
                title = strings.moreOptionsTitle,
                subtitle = "${strings.soundWelcomeSection} • ${strings.categoryAlertsTitle}",
                expanded = advancedAudioExpanded,
                onToggle = { advancedAudioExpanded = !advancedAudioExpanded },
                headerModifier = Modifier.testTag("sound_advanced_toggle"),
                icon = Icons.Filled.Tune,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.lavenderAccent)
                    Text(strings.soundWelcomeSection, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.enableDailyWelcomeLabel, modifier = Modifier.weight(1f))
                    Switch(checked = prefs.dailyWelcomeMusicEnabled, onCheckedChange = onSetDailyWelcome)
                }

                Text("${strings.welcomeVolumeLabel}: ${(prefs.welcomeVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = prefs.welcomeVolume,
                    onValueChange = { onSetVolumes(null, it, null, null) },
                    valueRange = 0f..1f,
                )

                Text(strings.periodWelcomeTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                TimePeriod.entries.forEach { period ->
                    var menuExpanded by remember { mutableStateOf(false) }
                    val assigned = prefs.periodSoundMap[period.name]
                    val assignedLabel = resolveSoundLabel(assigned, prefs.language, customSounds)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(period.label(prefs.language), modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { menuExpanded = true }) {
                                Text(assignedLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                AlertSoundPreset.entries.forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(preset.label(prefs.language)) },
                                        onClick = {
                                            menuExpanded = false
                                            onSetPeriodSound(period, preset.name)
                                        },
                                    )
                                }
                                customSounds.forEach { cs ->
                                    DropdownMenuItem(
                                        text = { Text("♫ ${cs.title}") },
                                        onClick = {
                                            menuExpanded = false
                                            onSetPeriodSound(period, cs.uriOrPath)
                                        },
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    onPreviewSoundRef(assigned ?: AlertSoundPreset.MORNING_BREEZE.name, prefs.welcomeVolume)
                                },
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = strings.previewPlayBtn, tint = colors.goldAccent)
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.glassBorder)

                Text(strings.categoryAlertsTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                TaskCategory.entries.forEach { cat ->
                    var menuExpanded by remember { mutableStateOf(false) }
                    val assigned = prefs.categorySoundMap[cat.name]
                    val assignedLabel = resolveSoundLabel(assigned, prefs.language, customSounds)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(cat.label(prefs.language), modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { menuExpanded = true }) {
                                Text(assignedLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                AlertSoundPreset.entries.forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(preset.label(prefs.language)) },
                                        onClick = {
                                            menuExpanded = false
                                            onSetCategorySound(cat.name, preset.name)
                                        },
                                    )
                                }
                                customSounds.forEach { cs ->
                                    DropdownMenuItem(
                                        text = { Text("♫ ${cs.title}") },
                                        onClick = {
                                            menuExpanded = false
                                            onSetCategorySound(cat.name, cs.uriOrPath)
                                        },
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    onPreviewSoundRef(assigned ?: prefs.defaultAlertSoundPreset.name, prefs.alertVolume)
                                },
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = strings.previewPlayBtn, tint = colors.goldAccent)
                            }
                        }
                    }
                }

                if (customSounds.isNotEmpty()) {
                    HorizontalDivider(color = colors.glassBorder)
                    customSounds.forEach { sound ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, tint = colors.lavenderAccent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sound.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(sound.scope, style = MaterialTheme.typography.labelSmall, color = colors.mutedText)
                            }
                            IconButton(onClick = { onPreviewSoundRef(sound.uriOrPath, prefs.alertVolume) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = strings.previewPlayBtn, tint = colors.goldAccent)
                            }
                            IconButton(onClick = { onDeleteCustomSound(sound) }) {
                                Icon(Icons.Filled.Delete, contentDescription = strings.deleteTaskBtn, tint = colors.danger)
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.glassBorder)

                Text(strings.speechStyleLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpeechStyle.entries.forEach { style ->
                        FilterChip(
                            selected = prefs.speechStyle == style,
                            onClick = { onSetVoiceSettings(style, null, null, null, null) },
                            label = { Text(style.label(prefs.language)) },
                        )
                    }
                }

                if (availableVoices.isNotEmpty()) {
                    var voiceMenuOpen by remember { mutableStateOf(false) }
                    Text(strings.deviceVoicesLabel, style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(
                        onClick = { voiceMenuOpen = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(
                            text = availableVoices.firstOrNull { it.name == prefs.selectedTtsVoiceName }?.displayLabel
                                ?: prefs.voiceProfilePreset.label(prefs.language),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DropdownMenu(expanded = voiceMenuOpen, onDismissRequest = { voiceMenuOpen = false }) {
                        availableVoices.forEach { v ->
                            DropdownMenuItem(
                                text = { Text(v.displayLabel) },
                                onClick = {
                                    voiceMenuOpen = false
                                    onSetVoiceSettings(null, null, v.name, null, null)
                                },
                            )
                        }
                    }
                }

                Text("${strings.voiceRateLabel}: ${String.format("%.2fx", prefs.voiceRate)}", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = prefs.voiceRate,
                    onValueChange = { onSetVoiceSettings(null, null, null, it, null) },
                    valueRange = 0.65f..1.45f,
                )

                Text("${strings.voicePitchLabel}: ${String.format("%.2f", prefs.voicePitch)}", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = prefs.voicePitch,
                    onValueChange = { onSetVoiceSettings(null, null, null, null, it) },
                    valueRange = 0.75f..1.35f,
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

private fun resolveSoundLabel(
    ref: String?,
    language: AppLanguage,
    customSounds: List<CustomSoundEntity>,
): String {
    if (ref.isNullOrBlank()) return AlertSoundPreset.CALM_CHIME.label(language)
    val preset = runCatching { AlertSoundPreset.valueOf(ref) }.getOrNull()
    if (preset != null) return preset.label(language)
    return customSounds.firstOrNull { it.uriOrPath == ref }?.title
        ?: if (language == AppLanguage.AR) "مقطع مخصص" else "Custom Audio"
}
