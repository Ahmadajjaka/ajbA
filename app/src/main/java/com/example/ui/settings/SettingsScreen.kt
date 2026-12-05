package com.example.ui.settings

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.util.DateUtils
import com.example.data.prefs.UserPrefsState
import com.example.domain.model.AlertDurationOption
import com.example.domain.model.AppThemePalette
import com.example.domain.model.ThemeSwitchSchedule
import com.example.domain.model.TimeFormatPref
import com.example.domain.model.TimePeriod
import com.example.domain.model.TimezoneRule
import com.example.ui.theme.CollapsibleAdvancedCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalYawmiColors
import com.example.ui.theme.SunriseSunsetCalculator
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPrefsState,
    canScheduleExactAlarms: Boolean,
    canUseFullScreenIntent: Boolean = true,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetThemePalette: (AppThemePalette) -> Unit = {},
    onSetThemeSchedule: (ThemeSwitchSchedule, AppThemePalette, AppThemePalette, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onUpdateLocationCoords: (Double, Double) -> Unit = { _, _ -> },
    onSetTimeFormatPref: (TimeFormatPref) -> Unit = {},
    onSetTimezoneRule: (TimezoneRule) -> Unit = {},
    onSetPeriodHours: (Int, Int, Int, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onSetShowHijri: (Boolean) -> Unit,
    onSetNotificationPrivacy: (Boolean) -> Unit,
    onSetQuietHours: (Boolean, Int, Int, Int, Int, Boolean) -> Unit,
    onSetDefaultVibrate: (Boolean) -> Unit,
    onSetDefaultAlertDurationSeconds: (Int) -> Unit = {},
    onSetAutoLockMinutes: (Int) -> Unit,
    onChangePassword: (current: String, newPass: String, invalidMsg: String, successMsg: String) -> Unit,
    onExportBackup: (Uri, passphrase: String, successMsg: String, failMsg: String) -> Unit,
    onImportBackup: (Uri, passphrase: String, successMsg: String, failMsg: String) -> Unit,
    onWipeAll: () -> Unit,
    onOpenAiModels: () -> Unit,
    onOpenSoundStudio: () -> Unit = {},
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showBackupPassDialog by remember { mutableStateOf<Boolean?>(null) }
    var pendingBackupPassphrase by remember { mutableStateOf("") }
    var showWipeDialog by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }

    val notifPermGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {}

    val coarseLocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            fetchApproximateCoords(context)?.let { (lat, lon) ->
                onUpdateLocationCoords(lat, lon)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        uri?.let {
            onExportBackup(it, pendingBackupPassphrase, strings.backupSuccessMsg, strings.backupFailedMsg)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let {
            onImportBackup(it, pendingBackupPassphrase, strings.restoreSuccessMsg, strings.backupFailedMsg)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Language, Quick Theme Mode & Hijri Calendar
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = colors.goldAccent)
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.language == AppLanguage.AR,
                            onClick = { onSetLanguage(AppLanguage.AR) },
                            label = { Text("العربية (RTL)") },
                            modifier = Modifier.testTag("settings_lang_ar"),
                        )
                        FilterChip(
                            selected = prefs.language == AppLanguage.EN,
                            onClick = { onSetLanguage(AppLanguage.EN) },
                            label = { Text("English (LTR)") },
                            modifier = Modifier.testTag("settings_lang_en"),
                        )
                    }

                    Text(strings.themeModeLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.DARK to strings.themeDark,
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.SYSTEM to strings.themeSystem,
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.hijriDisplaySetting)
                        Switch(checked = prefs.showHijriDate, onCheckedChange = onSetShowHijri)
                    }
                }
            }
        }

        // 2. Phone-Style Alarms, Duration Presets & Sound Studio Shortcut
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = colors.goldAccent)
                        Text(strings.defaultAlertDurationLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AlertDurationOption.entries.forEach { opt ->
                            FilterChip(
                                selected = prefs.defaultAlertDurationSeconds == opt.seconds,
                                onClick = { onSetDefaultAlertDurationSeconds(opt.seconds) },
                                label = { Text(opt.label(prefs.language)) },
                                modifier = Modifier.testTag("settings_duration_${opt.seconds}"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.defaultVibrateLabel)
                        Switch(checked = prefs.defaultVibrateEnabled, onCheckedChange = onSetDefaultVibrate)
                    }

                    OutlinedButton(
                        onClick = onOpenSoundStudio,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_open_sound_studio_btn"),
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.goldAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.soundStudioTitle)
                    }

                    if (!notifPermGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(strings.grantNotifPermBtn)
                        }
                    }

                    if (!canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(strings.grantExactAlarmBtn)
                        }
                    }

                    if (!canUseFullScreenIntent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_fullscreen_alarm_perm_btn"),
                        ) {
                            Text(strings.fullScreenAlarmPermBtn)
                        }
                    }
                }
            }
        }

        // 3. Quick Privacy & Security
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = colors.lavenderAccent)
                        Text(strings.privacyProtectedLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.notificationsPrivacyLabel, fontWeight = FontWeight.SemiBold)
                            Text(strings.notificationsPrivacyDesc, style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
                        }
                        Switch(checked = prefs.notificationPrivacyMode, onCheckedChange = onSetNotificationPrivacy)
                    }

                    Text(strings.autoLockLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 5, 15, 30, 0).forEach { min ->
                            val label = if (min == 0) {
                                if (prefs.language == AppLanguage.AR) "معطل" else "Off"
                            } else {
                                if (prefs.language == AppLanguage.AR) "$min د" else "${min}m"
                            }
                            FilterChip(
                                selected = prefs.autoLockMinutes == min,
                                onClick = { onSetAutoLockMinutes(min) },
                                label = { Text(label) },
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showChangePasswordDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_change_password_btn"),
                    ) {
                        Text(strings.changePasswordTitle)
                    }
                }
            }
        }

        // 4. Collapsible Advanced Settings (Themes, Timezone/Periods, Quiet Hours, AI Models, Backup, Wipe)
        item {
            CollapsibleAdvancedCard(
                title = strings.advancedSettingsTitle,
                subtitle = strings.advancedSettingsDesc,
                expanded = advancedExpanded,
                onToggle = { advancedExpanded = !advancedExpanded },
                headerModifier = Modifier.testTag("settings_advanced_toggle"),
                icon = Icons.Filled.Tune,
            ) {
                // Luxury Palettes & Auto-Switch Schedule
                Text(strings.themesSectionTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.goldAccent)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemePalette.entries.forEach { palette ->
                        FilterChip(
                            selected = prefs.themePalette == palette && prefs.themeSwitchSchedule == ThemeSwitchSchedule.MANUAL,
                            onClick = { onSetThemePalette(palette) },
                            label = { Text(palette.label(prefs.language)) },
                            modifier = Modifier.testTag("theme_palette_${palette.name.lowercase()}"),
                        )
                    }
                }

                Text(strings.themeScheduleLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeSwitchSchedule.entries.forEach { sched ->
                        FilterChip(
                            selected = prefs.themeSwitchSchedule == sched,
                            onClick = {
                                onSetThemeSchedule(
                                    sched,
                                    prefs.themeDayPalette,
                                    prefs.themeNightPalette,
                                    prefs.themeDayStartHour,
                                    prefs.themeNightStartHour,
                                )
                            },
                            label = { Text(sched.label(prefs.language)) },
                        )
                    }
                }

                if (prefs.themeSwitchSchedule != ThemeSwitchSchedule.MANUAL) {
                    Text(strings.dayThemeLabel, style = MaterialTheme.typography.labelMedium, color = colors.goldAccent)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppThemePalette.entries.filter { !it.isDarkPalette }.forEach { dp ->
                            FilterChip(
                                selected = prefs.themeDayPalette == dp,
                                onClick = {
                                    onSetThemeSchedule(prefs.themeSwitchSchedule, dp, prefs.themeNightPalette, prefs.themeDayStartHour, prefs.themeNightStartHour)
                                },
                                label = { Text(dp.label(prefs.language)) },
                            )
                        }
                    }
                    Text(strings.nightThemeLabel, style = MaterialTheme.typography.labelMedium, color = colors.lavenderAccent)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppThemePalette.entries.filter { it.isDarkPalette }.forEach { np ->
                            FilterChip(
                                selected = prefs.themeNightPalette == np,
                                onClick = {
                                    onSetThemeSchedule(prefs.themeSwitchSchedule, prefs.themeDayPalette, np, prefs.themeDayStartHour, prefs.themeNightStartHour)
                                },
                                label = { Text(np.label(prefs.language)) },
                            )
                        }
                    }
                }

                if (prefs.themeSwitchSchedule == ThemeSwitchSchedule.CUSTOM_HOURS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${strings.dayStartHourLabel}: ${String.format("%02d:00", prefs.themeDayStartHour)}")
                        Row {
                            TextButton(onClick = {
                                val next = (prefs.themeDayStartHour + 23) % 24
                                onSetThemeSchedule(prefs.themeSwitchSchedule, prefs.themeDayPalette, prefs.themeNightPalette, next, prefs.themeNightStartHour)
                            }) { Text("-") }
                            TextButton(onClick = {
                                val next = (prefs.themeDayStartHour + 1) % 24
                                onSetThemeSchedule(prefs.themeSwitchSchedule, prefs.themeDayPalette, prefs.themeNightPalette, next, prefs.themeNightStartHour)
                            }) { Text("+") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${strings.nightStartHourLabel}: ${String.format("%02d:00", prefs.themeNightStartHour)}")
                        Row {
                            TextButton(onClick = {
                                val next = (prefs.themeNightStartHour + 23) % 24
                                onSetThemeSchedule(prefs.themeSwitchSchedule, prefs.themeDayPalette, prefs.themeNightPalette, prefs.themeDayStartHour, next)
                            }) { Text("-") }
                            TextButton(onClick = {
                                val next = (prefs.themeNightStartHour + 1) % 24
                                onSetThemeSchedule(prefs.themeSwitchSchedule, prefs.themeDayPalette, prefs.themeNightPalette, prefs.themeDayStartHour, next)
                            }) { Text("+") }
                        }
                    }
                }

                if (prefs.themeSwitchSchedule == ThemeSwitchSchedule.SUNRISE_SUNSET) {
                    val solar = SunriseSunsetCalculator.calculateSolarTimes(prefs.lastLat, prefs.lastLon)
                    val srH = solar.sunriseHourFloat.toInt()
                    val srM = ((solar.sunriseHourFloat - srH) * 60).toInt()
                    val ssH = solar.sunsetHourFloat.toInt()
                    val ssM = ((solar.sunsetHourFloat - ssH) * 60).toInt()
                    Text(
                        text = String.format("☀️ %02d:%02d   •   🌙 %02d:%02d", srH, srM, ssH, ssM),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.goldAccent,
                    )
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                fetchApproximateCoords(context)?.let { (lat, lon) -> onUpdateLocationCoords(lat, lon) }
                            } else {
                                coarseLocLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.useSunLocationBtn)
                    }
                }

                HorizontalDivider(color = colors.glassBorder)

                // Time format, timezone rule, and period start hours
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = colors.lavenderAccent)
                    Text(strings.timeFormatLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "${strings.timezoneBadgePrefix} ${DateUtils.currentZoneDisplayName(prefs.language)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.goldAccent,
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeFormatPref.entries.forEach { tf ->
                        FilterChip(
                            selected = prefs.timeFormatPref == tf,
                            onClick = { onSetTimeFormatPref(tf) },
                            label = { Text(tf.label(prefs.language)) },
                        )
                    }
                }

                Text(strings.timezoneRuleLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimezoneRule.entries.forEach { rule ->
                        FilterChip(
                            selected = prefs.timezoneRule == rule,
                            onClick = { onSetTimezoneRule(rule) },
                            label = { Text(rule.label(prefs.language)) },
                        )
                    }
                }

                Text(strings.periodHoursTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                val periods = listOf(
                    Triple(TimePeriod.MORNING, prefs.morningStartHour) { h: Int ->
                        onSetPeriodHours(h, prefs.noonStartHour, prefs.afternoonStartHour, prefs.eveningStartHour, prefs.nightStartHour)
                    },
                    Triple(TimePeriod.NOON, prefs.noonStartHour) { h: Int ->
                        onSetPeriodHours(prefs.morningStartHour, h, prefs.afternoonStartHour, prefs.eveningStartHour, prefs.nightStartHour)
                    },
                    Triple(TimePeriod.AFTERNOON, prefs.afternoonStartHour) { h: Int ->
                        onSetPeriodHours(prefs.morningStartHour, prefs.noonStartHour, h, prefs.eveningStartHour, prefs.nightStartHour)
                    },
                    Triple(TimePeriod.EVENING, prefs.eveningStartHour) { h: Int ->
                        onSetPeriodHours(prefs.morningStartHour, prefs.noonStartHour, prefs.afternoonStartHour, h, prefs.nightStartHour)
                    },
                    Triple(TimePeriod.NIGHT, prefs.nightStartHour) { h: Int ->
                        onSetPeriodHours(prefs.morningStartHour, prefs.noonStartHour, prefs.afternoonStartHour, prefs.eveningStartHour, h)
                    },
                )
                periods.forEach { (period, startH, updateFn) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${period.label(prefs.language)}: ${String.format("%02d:00", startH)}")
                        Row {
                            TextButton(onClick = { updateFn((startH + 23) % 24) }) { Text("-") }
                            TextButton(onClick = { updateFn((startH + 1) % 24) }) { Text("+") }
                        }
                    }
                }

                HorizontalDivider(color = colors.glassBorder)

                // Quiet Hours
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${strings.quietHoursLabel} (${String.format("%02d:00", prefs.quietStartHour)} - ${String.format("%02d:00", prefs.quietEndHour)})", modifier = Modifier.weight(1f))
                    Switch(
                        checked = prefs.quietHoursEnabled,
                        onCheckedChange = { enabled ->
                            onSetQuietHours(
                                enabled,
                                prefs.quietStartHour,
                                prefs.quietStartMinute,
                                prefs.quietEndHour,
                                prefs.quietEndMinute,
                                prefs.allowWakeupInQuietHours,
                            )
                        },
                    )
                }

                if (prefs.quietHoursEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.quietHoursWakeupOverride, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = prefs.allowWakeupInQuietHours,
                            onCheckedChange = { allow ->
                                onSetQuietHours(
                                    prefs.quietHoursEnabled,
                                    prefs.quietStartHour,
                                    prefs.quietStartMinute,
                                    prefs.quietEndHour,
                                    prefs.quietEndMinute,
                                    allow,
                                )
                            },
                        )
                    }
                }

                HorizontalDivider(color = colors.glassBorder)

                // AI Models, Encrypted Backup & Wipe
                OutlinedButton(
                    onClick = onOpenAiModels,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(strings.modelManagerTitle)
                }

                Button(
                    onClick = { showBackupPassDialog = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(strings.exportBackupBtn)
                }
                OutlinedButton(
                    onClick = { showBackupPassDialog = false },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(strings.importBackupBtn)
                }
                Button(
                    onClick = { showWipeDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(strings.wipeAllDataBtn)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(68.dp)) }
    }

    if (showChangePasswordDialog) {
        var curPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text(strings.changePasswordTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = curPass,
                        onValueChange = { curPass = it; err = null },
                        label = { Text(strings.currentPasswordLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it; err = null },
                        label = { Text(strings.newPasswordLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    if (err != null) Text(err!!, color = colors.danger)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPass.length < 6) err = strings.errShortPassword
                        else {
                            onChangePassword(curPass, newPass, strings.errInvalidCredentials, strings.passwordUpdatedMsg)
                            showChangePasswordDialog = false
                        }
                    },
                ) { Text(strings.confirmBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text(strings.cancelBtn) }
            },
        )
    }

    if (showBackupPassDialog != null) {
        val isExport = showBackupPassDialog == true
        var passphrase by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupPassDialog = null },
            title = { Text(if (isExport) strings.exportBackupBtn else strings.importBackupBtn) },
            text = {
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text(strings.backupPassphraseLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    enabled = passphrase.length >= 4,
                    onClick = {
                        pendingBackupPassphrase = passphrase
                        showBackupPassDialog = null
                        if (isExport) exportLauncher.launch("yawmi_backup_${System.currentTimeMillis()}.yawmi")
                        else importLauncher.launch(arrayOf("*/*"))
                    },
                ) { Text(strings.confirmBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showBackupPassDialog = null }) { Text(strings.cancelBtn) }
            },
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text(strings.wipeConfirmTitle) },
            text = { Text(strings.wipeConfirmDesc) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger),
                    onClick = {
                        showWipeDialog = false
                        onWipeAll()
                    },
                ) { Text(strings.confirmBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text(strings.cancelBtn) }
            },
        )
    }
}

@SuppressLint("MissingPermission")
private fun fetchApproximateCoords(context: Context): Pair<Double, Double>? {
    return runCatching {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        loc?.let { it.latitude to it.longitude }
    }.getOrNull()
}
