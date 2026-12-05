package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.core.security.PasswordHasher
import com.example.domain.model.AlertSoundPreset
import com.example.domain.model.AppThemePalette
import com.example.domain.model.SpeechStyle
import com.example.domain.model.SplashMusicPreset
import com.example.domain.model.ThemeSwitchSchedule
import com.example.domain.model.TimeFormatPref
import com.example.domain.model.TimePeriod
import com.example.domain.model.TimezoneRule
import com.example.domain.model.VoiceProfilePreset
import com.example.ui.theme.ThemeMode
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.yawmiDataStore: DataStore<Preferences> by preferencesDataStore(name = "yawmi_preferences")

data class UserPrefsState(
    val hasAccount: Boolean = false,
    val username: String = "",
    val recoveryQuestion: String = "",
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val themePalette: AppThemePalette = AppThemePalette.MIDNIGHT_NAVY,
    val themeDayPalette: AppThemePalette = AppThemePalette.PEARL_WHITE,
    val themeNightPalette: AppThemePalette = AppThemePalette.MIDNIGHT_NAVY,
    val themeSwitchSchedule: ThemeSwitchSchedule = ThemeSwitchSchedule.MANUAL,
    val themeDayStartHour: Int = 6,
    val themeNightStartHour: Int = 18,
    val lastLat: Double = 24.7136,
    val lastLon: Double = 46.6753,
    val hasLocationCoords: Boolean = false,
    val showHijriDate: Boolean = true,
    val timeFormatPref: TimeFormatPref = TimeFormatPref.SYSTEM,
    val timezoneRule: TimezoneRule = TimezoneRule.KEEP_LOCAL_WALL_TIME,
    val lastKnownZoneId: String = TimeZone.getDefault().id,
    val morningStartHour: Int = 4,
    val noonStartHour: Int = 12,
    val afternoonStartHour: Int = 15,
    val eveningStartHour: Int = 18,
    val nightStartHour: Int = 21,
    val autoLockMinutes: Int = 5,
    val lastActiveMillis: Long = 0L,
    val notificationPrivacyMode: Boolean = false,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 23,
    val quietStartMinute: Int = 0,
    val quietEndHour: Int = 6,
    val quietEndMinute: Int = 0,
    val allowWakeupInQuietHours: Boolean = true,
    val defaultVibrateEnabled: Boolean = true,
    val activeAiModelId: String = "builtin_hybrid",
    val activeAiModelPath: String = "",
    val huggingFaceToken: String = "",
    // Sound Studio & Voice settings
    val splashMusicEnabled: Boolean = true,
    val splashMusicPreset: SplashMusicPreset = SplashMusicPreset.LUXURY_WELCOME,
    val splashCustomUri: String = "",
    val dailyWelcomeMusicEnabled: Boolean = false,
    val periodSoundMap: Map<String, String> = emptyMap(), // TimePeriod.name -> preset/uri
    val defaultAlertSoundPreset: AlertSoundPreset = AlertSoundPreset.CALM_CHIME,
    val categorySoundMap: Map<String, String> = emptyMap(), // TaskCategory.name -> preset/uri
    val splashVolume: Float = 0.80f,
    val welcomeVolume: Float = 0.78f,
    val alertVolume: Float = 1.0f,
    val aiVoiceVolume: Float = 1.0f,
    val defaultAlertDurationSeconds: Int = 60,
    val speechStyle: SpeechStyle = SpeechStyle.ARABIC_FRIENDLY,
    val voiceProfilePreset: VoiceProfilePreset = VoiceProfilePreset.CALM_MALE,
    val selectedTtsVoiceName: String = "",
    val voiceRate: Float = 0.96f,
    val voicePitch: Float = 1.0f,
)

class UserPreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val HAS_ACCOUNT = booleanPreferencesKey("has_account")
        val USERNAME = stringPreferencesKey("username")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val PASSWORD_SALT = stringPreferencesKey("password_salt")
        val RECOVERY_QUESTION = stringPreferencesKey("recovery_question")
        val RECOVERY_ANSWER_HASH = stringPreferencesKey("recovery_answer_hash")
        val RECOVERY_SALT = stringPreferencesKey("recovery_salt")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val THEME_DAY_PALETTE = stringPreferencesKey("theme_day_palette")
        val THEME_NIGHT_PALETTE = stringPreferencesKey("theme_night_palette")
        val THEME_SCHEDULE = stringPreferencesKey("theme_schedule")
        val THEME_DAY_HOUR = intPreferencesKey("theme_day_hour")
        val THEME_NIGHT_HOUR = intPreferencesKey("theme_night_hour")
        val LAST_LAT = doublePreferencesKey("last_lat")
        val LAST_LON = doublePreferencesKey("last_lon")
        val HAS_COORDS = booleanPreferencesKey("has_coords")
        val SHOW_HIJRI = booleanPreferencesKey("show_hijri")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val TIMEZONE_RULE = stringPreferencesKey("timezone_rule")
        val LAST_ZONE_ID = stringPreferencesKey("last_zone_id")
        val MORNING_START = intPreferencesKey("morning_start")
        val NOON_START = intPreferencesKey("noon_start")
        val AFTERNOON_START = intPreferencesKey("afternoon_start")
        val EVENING_START = intPreferencesKey("evening_start")
        val NIGHT_START = intPreferencesKey("night_start")
        val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        val LAST_ACTIVE_MILLIS = longPreferencesKey("last_active_millis")
        val NOTIF_PRIVACY = booleanPreferencesKey("notif_privacy")
        val QUIET_ENABLED = booleanPreferencesKey("quiet_enabled")
        val QUIET_START_H = intPreferencesKey("quiet_start_h")
        val QUIET_START_M = intPreferencesKey("quiet_start_m")
        val QUIET_END_H = intPreferencesKey("quiet_end_h")
        val QUIET_END_M = intPreferencesKey("quiet_end_m")
        val QUIET_WAKEUP_OVERRIDE = booleanPreferencesKey("quiet_wakeup_override")
        val DEFAULT_VIBRATE = booleanPreferencesKey("default_vibrate")
        val ACTIVE_AI_MODEL_ID = stringPreferencesKey("active_ai_model_id")
        val ACTIVE_AI_MODEL_PATH = stringPreferencesKey("active_ai_model_path")
        val HF_TOKEN = stringPreferencesKey("hugging_face_token")

        val SPLASH_MUSIC_ENABLED = booleanPreferencesKey("splash_music_enabled")
        val SPLASH_MUSIC_PRESET = stringPreferencesKey("splash_music_preset")
        val SPLASH_CUSTOM_URI = stringPreferencesKey("splash_custom_uri")
        val DAILY_WELCOME_ENABLED = booleanPreferencesKey("daily_welcome_enabled")
        val PERIOD_SOUND_MAP = stringPreferencesKey("period_sound_map")
        val DEFAULT_ALERT_PRESET = stringPreferencesKey("default_alert_preset")
        val CATEGORY_SOUND_MAP = stringPreferencesKey("category_sound_map")
        val SPLASH_VOL = floatPreferencesKey("splash_vol")
        val WELCOME_VOL = floatPreferencesKey("welcome_vol")
        val ALERT_VOL = floatPreferencesKey("alert_vol")
        val AI_VOICE_VOL = floatPreferencesKey("ai_voice_vol")
        val DEFAULT_ALERT_DURATION_SEC = intPreferencesKey("default_alert_duration_sec")
        val SPEECH_STYLE = stringPreferencesKey("speech_style")
        val VOICE_PRESET = stringPreferencesKey("voice_preset")
        val TTS_VOICE_NAME = stringPreferencesKey("tts_voice_name")
        val VOICE_RATE = floatPreferencesKey("voice_rate")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
    }

    val prefsFlow: Flow<UserPrefsState> = context.yawmiDataStore.data.map { prefs ->
        val periodMap = prefs[Keys.PERIOD_SOUND_MAP]?.let {
            runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull()
        } ?: emptyMap()
        val catMap = prefs[Keys.CATEGORY_SOUND_MAP]?.let {
            runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull()
        } ?: emptyMap()

        UserPrefsState(
            hasAccount = prefs[Keys.HAS_ACCOUNT] ?: false,
            username = prefs[Keys.USERNAME] ?: "",
            recoveryQuestion = prefs[Keys.RECOVERY_QUESTION] ?: "",
            language = enumOrDefault(prefs[Keys.LANGUAGE], AppLanguage.AR),
            themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.DARK),
            themePalette = enumOrDefault(prefs[Keys.THEME_PALETTE], AppThemePalette.MIDNIGHT_NAVY),
            themeDayPalette = enumOrDefault(prefs[Keys.THEME_DAY_PALETTE], AppThemePalette.PEARL_WHITE),
            themeNightPalette = enumOrDefault(prefs[Keys.THEME_NIGHT_PALETTE], AppThemePalette.MIDNIGHT_NAVY),
            themeSwitchSchedule = enumOrDefault(prefs[Keys.THEME_SCHEDULE], ThemeSwitchSchedule.MANUAL),
            themeDayStartHour = prefs[Keys.THEME_DAY_HOUR] ?: 6,
            themeNightStartHour = prefs[Keys.THEME_NIGHT_HOUR] ?: 18,
            lastLat = prefs[Keys.LAST_LAT] ?: 24.7136,
            lastLon = prefs[Keys.LAST_LON] ?: 46.6753,
            hasLocationCoords = prefs[Keys.HAS_COORDS] ?: false,
            showHijriDate = prefs[Keys.SHOW_HIJRI] ?: true,
            timeFormatPref = enumOrDefault(prefs[Keys.TIME_FORMAT], TimeFormatPref.SYSTEM),
            timezoneRule = enumOrDefault(prefs[Keys.TIMEZONE_RULE], TimezoneRule.KEEP_LOCAL_WALL_TIME),
            lastKnownZoneId = prefs[Keys.LAST_ZONE_ID] ?: TimeZone.getDefault().id,
            morningStartHour = prefs[Keys.MORNING_START] ?: 4,
            noonStartHour = prefs[Keys.NOON_START] ?: 12,
            afternoonStartHour = prefs[Keys.AFTERNOON_START] ?: 15,
            eveningStartHour = prefs[Keys.EVENING_START] ?: 18,
            nightStartHour = prefs[Keys.NIGHT_START] ?: 21,
            autoLockMinutes = prefs[Keys.AUTO_LOCK_MINUTES] ?: 5,
            lastActiveMillis = prefs[Keys.LAST_ACTIVE_MILLIS] ?: 0L,
            notificationPrivacyMode = prefs[Keys.NOTIF_PRIVACY] ?: false,
            quietHoursEnabled = prefs[Keys.QUIET_ENABLED] ?: false,
            quietStartHour = prefs[Keys.QUIET_START_H] ?: 23,
            quietStartMinute = prefs[Keys.QUIET_START_M] ?: 0,
            quietEndHour = prefs[Keys.QUIET_END_H] ?: 6,
            quietEndMinute = prefs[Keys.QUIET_END_M] ?: 0,
            allowWakeupInQuietHours = prefs[Keys.QUIET_WAKEUP_OVERRIDE] ?: true,
            defaultVibrateEnabled = prefs[Keys.DEFAULT_VIBRATE] ?: true,
            activeAiModelId = prefs[Keys.ACTIVE_AI_MODEL_ID] ?: "builtin_hybrid",
            activeAiModelPath = prefs[Keys.ACTIVE_AI_MODEL_PATH] ?: "",
            huggingFaceToken = prefs[Keys.HF_TOKEN] ?: "",
            splashMusicEnabled = prefs[Keys.SPLASH_MUSIC_ENABLED] ?: true,
            splashMusicPreset = enumOrDefault(prefs[Keys.SPLASH_MUSIC_PRESET], SplashMusicPreset.LUXURY_WELCOME),
            splashCustomUri = prefs[Keys.SPLASH_CUSTOM_URI] ?: "",
            dailyWelcomeMusicEnabled = prefs[Keys.DAILY_WELCOME_ENABLED] ?: false,
            periodSoundMap = periodMap,
            defaultAlertSoundPreset = enumOrDefault(prefs[Keys.DEFAULT_ALERT_PRESET], AlertSoundPreset.CALM_CHIME),
            categorySoundMap = catMap,
            splashVolume = prefs[Keys.SPLASH_VOL] ?: 0.80f,
            welcomeVolume = prefs[Keys.WELCOME_VOL] ?: 0.78f,
            alertVolume = prefs[Keys.ALERT_VOL] ?: 1.0f,
            aiVoiceVolume = prefs[Keys.AI_VOICE_VOL] ?: 1.0f,
            defaultAlertDurationSeconds = prefs[Keys.DEFAULT_ALERT_DURATION_SEC] ?: 60,
            speechStyle = enumOrDefault(prefs[Keys.SPEECH_STYLE], SpeechStyle.ARABIC_FRIENDLY),
            voiceProfilePreset = enumOrDefault(prefs[Keys.VOICE_PRESET], VoiceProfilePreset.CALM_MALE),
            selectedTtsVoiceName = prefs[Keys.TTS_VOICE_NAME] ?: "",
            voiceRate = prefs[Keys.VOICE_RATE] ?: 0.96f,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.0f,
        )
    }

    suspend fun currentPrefs(): UserPrefsState = prefsFlow.first()

    suspend fun createAccount(
        username: String,
        password: String,
        recoveryQuestion: String,
        recoveryAnswer: String,
    ) {
        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashSecret(password, salt)
        val recSalt = PasswordHasher.generateSaltBase64()
        val recHash = PasswordHasher.hashSecret(recoveryAnswer.trim().lowercase(), recSalt)
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.HAS_ACCOUNT] = true
            prefs[Keys.USERNAME] = username.trim()
            prefs[Keys.PASSWORD_SALT] = salt
            prefs[Keys.PASSWORD_HASH] = hash
            prefs[Keys.RECOVERY_QUESTION] = recoveryQuestion.trim()
            prefs[Keys.RECOVERY_SALT] = recSalt
            prefs[Keys.RECOVERY_ANSWER_HASH] = recHash
            prefs[Keys.LAST_ACTIVE_MILLIS] = System.currentTimeMillis()
            prefs[Keys.LAST_ZONE_ID] = TimeZone.getDefault().id
        }
    }

    suspend fun verifyCredentials(username: String, password: String): Boolean {
        val prefs = context.yawmiDataStore.data.first()
        val storedUser = prefs[Keys.USERNAME] ?: return false
        val salt = prefs[Keys.PASSWORD_SALT] ?: return false
        val hash = prefs[Keys.PASSWORD_HASH] ?: return false
        if (!storedUser.equals(username.trim(), ignoreCase = true)) return false
        return PasswordHasher.verifySecret(password, salt, hash)
    }

    suspend fun verifyRecoveryAnswer(answer: String): Boolean {
        val prefs = context.yawmiDataStore.data.first()
        val salt = prefs[Keys.RECOVERY_SALT] ?: return false
        val hash = prefs[Keys.RECOVERY_ANSWER_HASH] ?: return false
        return PasswordHasher.verifySecret(answer.trim().lowercase(), salt, hash)
    }

    suspend fun updatePassword(newPassword: String) {
        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashSecret(newPassword, salt)
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.PASSWORD_SALT] = salt
            prefs[Keys.PASSWORD_HASH] = hash
        }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.yawmiDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
            if (themeMode == ThemeMode.DARK) {
                prefs[Keys.THEME_PALETTE] = AppThemePalette.MIDNIGHT_NAVY.name
                prefs[Keys.THEME_SCHEDULE] = ThemeSwitchSchedule.MANUAL.name
            } else if (themeMode == ThemeMode.LIGHT) {
                prefs[Keys.THEME_PALETTE] = AppThemePalette.PEARL_WHITE.name
                prefs[Keys.THEME_SCHEDULE] = ThemeSwitchSchedule.MANUAL.name
            } else {
                prefs[Keys.THEME_SCHEDULE] = ThemeSwitchSchedule.FOLLOW_SYSTEM.name
            }
        }
    }

    suspend fun updateThemePalette(palette: AppThemePalette) {
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.THEME_PALETTE] = palette.name
            prefs[Keys.THEME_MODE] = if (palette.isDarkPalette) ThemeMode.DARK.name else ThemeMode.LIGHT.name
            prefs[Keys.THEME_SCHEDULE] = ThemeSwitchSchedule.MANUAL.name
        }
    }

    suspend fun updateThemeSchedule(
        schedule: ThemeSwitchSchedule,
        dayPalette: AppThemePalette,
        nightPalette: AppThemePalette,
        dayStartHour: Int,
        nightStartHour: Int,
    ) {
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.THEME_SCHEDULE] = schedule.name
            prefs[Keys.THEME_DAY_PALETTE] = dayPalette.name
            prefs[Keys.THEME_NIGHT_PALETTE] = nightPalette.name
            prefs[Keys.THEME_DAY_HOUR] = dayStartHour
            prefs[Keys.THEME_NIGHT_HOUR] = nightStartHour
        }
    }

    suspend fun updateLocationCoords(lat: Double, lon: Double) {
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.LAST_LAT] = lat
            prefs[Keys.LAST_LON] = lon
            prefs[Keys.HAS_COORDS] = true
        }
    }

    suspend fun updateShowHijri(show: Boolean) {
        context.yawmiDataStore.edit { it[Keys.SHOW_HIJRI] = show }
    }

    suspend fun updateTimeFormatPref(pref: TimeFormatPref) {
        context.yawmiDataStore.edit { it[Keys.TIME_FORMAT] = pref.name }
    }

    suspend fun updateTimezoneRule(rule: TimezoneRule) {
        context.yawmiDataStore.edit { it[Keys.TIMEZONE_RULE] = rule.name }
    }

    suspend fun updateLastKnownZoneId(zoneId: String) {
        context.yawmiDataStore.edit { it[Keys.LAST_ZONE_ID] = zoneId }
    }

    suspend fun updatePeriodHours(morning: Int, noon: Int, afternoon: Int, evening: Int, night: Int) {
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.MORNING_START] = morning
            prefs[Keys.NOON_START] = noon
            prefs[Keys.AFTERNOON_START] = afternoon
            prefs[Keys.EVENING_START] = evening
            prefs[Keys.NIGHT_START] = night
        }
    }

    suspend fun updateAutoLockMinutes(minutes: Int) {
        context.yawmiDataStore.edit { it[Keys.AUTO_LOCK_MINUTES] = minutes }
    }

    suspend fun touchLastActive(timestamp: Long = System.currentTimeMillis()) {
        context.yawmiDataStore.edit { it[Keys.LAST_ACTIVE_MILLIS] = timestamp }
    }

    suspend fun updateNotificationPrivacy(enabled: Boolean) {
        context.yawmiDataStore.edit { it[Keys.NOTIF_PRIVACY] = enabled }
    }

    suspend fun updateQuietHours(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        allowWakeup: Boolean,
    ) {
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.QUIET_ENABLED] = enabled
            prefs[Keys.QUIET_START_H] = startHour
            prefs[Keys.QUIET_START_M] = startMinute
            prefs[Keys.QUIET_END_H] = endHour
            prefs[Keys.QUIET_END_M] = endMinute
            prefs[Keys.QUIET_WAKEUP_OVERRIDE] = allowWakeup
        }
    }

    suspend fun updateDefaultVibrate(enabled: Boolean) {
        context.yawmiDataStore.edit { it[Keys.DEFAULT_VIBRATE] = enabled }
    }

    suspend fun updateActiveAiModel(modelId: String, filePath: String) {
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_AI_MODEL_ID] = modelId
            prefs[Keys.ACTIVE_AI_MODEL_PATH] = filePath
        }
    }

    suspend fun updateHuggingFaceToken(token: String) {
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.HF_TOKEN] = token.trim()
        }
    }

    // Sound Studio & Voice updates
    suspend fun updateSplashMusic(enabled: Boolean, preset: SplashMusicPreset, customUri: String = "") {
        context.yawmiDataStore.edit { prefs ->
            prefs[Keys.SPLASH_MUSIC_ENABLED] = enabled
            prefs[Keys.SPLASH_MUSIC_PRESET] = preset.name
            if (customUri.isNotBlank() || preset != SplashMusicPreset.NONE) {
                prefs[Keys.SPLASH_CUSTOM_URI] = customUri
            }
        }
    }

    suspend fun updateDailyWelcomeMusic(enabled: Boolean) {
        context.yawmiDataStore.edit { it[Keys.DAILY_WELCOME_ENABLED] = enabled }
    }

    suspend fun updatePeriodSound(period: TimePeriod, soundRef: String) {
        context.yawmiDataStore.edit { prefs ->
            val existing = prefs[Keys.PERIOD_SOUND_MAP]?.let {
                runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()
            existing[period.name] = soundRef
            prefs[Keys.PERIOD_SOUND_MAP] = json.encodeToString(existing)
        }
    }

    suspend fun updateDefaultAlertPreset(preset: AlertSoundPreset) {
        context.yawmiDataStore.edit { it[Keys.DEFAULT_ALERT_PRESET] = preset.name }
    }

    suspend fun updateCategorySound(categoryName: String, soundRef: String) {
        context.yawmiDataStore.edit { prefs ->
            val existing = prefs[Keys.CATEGORY_SOUND_MAP]?.let {
                runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()
            existing[categoryName] = soundRef
            prefs[Keys.CATEGORY_SOUND_MAP] = json.encodeToString(existing)
        }
    }

    suspend fun updateVolumes(
        splash: Float? = null,
        welcome: Float? = null,
        alert: Float? = null,
        aiVoice: Float? = null,
    ) {
        context.yawmiDataStore.edit { prefs ->
            splash?.let { prefs[Keys.SPLASH_VOL] = it.coerceIn(0f, 1f) }
            welcome?.let { prefs[Keys.WELCOME_VOL] = it.coerceIn(0f, 1f) }
            alert?.let { prefs[Keys.ALERT_VOL] = it.coerceIn(0f, 1f) }
            aiVoice?.let { prefs[Keys.AI_VOICE_VOL] = it.coerceIn(0f, 1f) }
        }
    }

    suspend fun updateDefaultAlertDurationSeconds(seconds: Int) {
        context.yawmiDataStore.edit { it[Keys.DEFAULT_ALERT_DURATION_SEC] = seconds }
    }

    suspend fun updateVoiceSettings(
        speechStyle: SpeechStyle? = null,
        preset: VoiceProfilePreset? = null,
        voiceName: String? = null,
        rate: Float? = null,
        pitch: Float? = null,
    ) {
        context.yawmiDataStore.edit { prefs ->
            speechStyle?.let { prefs[Keys.SPEECH_STYLE] = it.name }
            preset?.let { prefs[Keys.VOICE_PRESET] = it.name }
            voiceName?.let { prefs[Keys.TTS_VOICE_NAME] = it }
            rate?.let { prefs[Keys.VOICE_RATE] = it.coerceIn(0.65f, 1.5f) }
            pitch?.let { prefs[Keys.VOICE_PITCH] = it.coerceIn(0.75f, 1.35f) }
        }
    }

    suspend fun clearAll() {
        context.yawmiDataStore.edit { it.clear() }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
