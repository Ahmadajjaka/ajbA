package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.core.i18n.AppLanguage

enum class TaskCategory(
    val arLabel: String,
    val enLabel: String,
    val defaultColorHex: Long,
) {
    PERSONAL("شخصي", "Personal", 0xFFB8A9F5L),
    WORK("عمل", "Work", 0xFF72B5F5L),
    FAMILY("عائلة", "Family", 0xFFF07B8BL),
    STUDY("دراسة", "Study", 0xFFA98DF5L),
    HEALTH("صحة", "Health", 0xFF4FD1A5L),
    APPOINTMENTS("مواعيد", "Appointments", 0xFFE5C17BL),
    WORSHIP("عبادات", "Worship", 0xFF7AD9D1L),
    OTHER("أخرى", "Other", 0xFFF2B866L);

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
    fun color(): Color = Color(defaultColorHex)
}

enum class TaskPriority(
    val arLabel: String,
    val enLabel: String,
    val weight: Int,
    val badgeColorHex: Long,
) {
    URGENT("عاجلة", "Urgent", 4, 0xFFF07B8BL),
    IMPORTANT("مهمة", "Important", 3, 0xFFE5C17BL),
    NORMAL("عادية", "Normal", 2, 0xFF72B5F5L),
    LOW("منخفضة", "Low", 1, 0xFF9EA6C0L);

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
    fun badgeColor(): Color = Color(badgeColorHex)
}

enum class RecurrenceType(val arLabel: String, val enLabel: String) {
    NONE("مرة واحدة", "Once"),
    DAILY("يومياً", "Daily"),
    WEEKLY("أسبوعياً", "Weekly"),
    MONTHLY("شهرياً", "Monthly"),
    YEARLY("سنوياً", "Yearly"),
    SPECIFIC_WEEKDAYS("أيام محددة", "Specific Days"),
    CUSTOM_DAYS("تكرار مخصص", "Custom Interval");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class AlertMode(val arLabel: String, val enLabel: String) {
    STANDARD_SOUND("إشعار بصوت", "Standard Sound"),
    CUSTOM_RINGTONE("نغمة مخصصة من الهاتف", "Phone Ringtone"),
    MUSICAL_ALARM("منبه موسيقي متواصل", "Musical Alarm"),
    SPOKEN_TTS("نطق التذكير بصوت الذكاء الاصطناعي", "Spoken AI Voice");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class JournalMood(val arLabel: String, val enLabel: String, val emoji: String) {
    GRATEFUL("ممتن", "Grateful", "✨"),
    CALM("هادئ", "Calm", "🌙"),
    HAPPY("سعيد", "Happy", "☀️"),
    FOCUSED("مركّز", "Focused", "🎯"),
    REFLECTIVE("متأمل", "Reflective", "🪷"),
    TIRED("متعب", "Tired", "☁️"),
    ANXIOUS("قلق", "Anxious", "🌊");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class TimePeriod(val arLabel: String, val enLabel: String) {
    MORNING("الصباح", "Morning"),
    NOON("منتصف النهار", "Midday"),
    AFTERNOON("العصر", "Afternoon"),
    EVENING("المساء", "Evening"),
    NIGHT("الليل", "Night");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class TimeFormatPref(val arLabel: String, val enLabel: String) {
    SYSTEM("حسب إعدادات الهاتف", "System Default"),
    H12("نظام 12 ساعة", "12-Hour"),
    H24("نظام 24 ساعة", "24-Hour");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class TimezoneRule(val arLabel: String, val enLabel: String) {
    KEEP_LOCAL_WALL_TIME("الحفاظ على ساعة الموعد المحلية عند السفر", "Keep local clock hour when traveling"),
    KEEP_INSTANT("تثبيت اللحظة الزمنية العالمية (UTC)", "Keep exact global instant (UTC)");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class SpeechStyle(val arLabel: String, val enLabel: String) {
    ARABIC_FUSHA("العربية الفصحى الدافئة", "Warm Standard Arabic"),
    ARABIC_FRIENDLY("العربية الودودة البسيطة", "Friendly Everyday Arabic"),
    ENGLISH("الإنجليزية الودودة", "Warm English");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class VoiceProfilePreset(val arLabel: String, val enLabel: String, val isFemale: Boolean, val pitch: Float, val rate: Float) {
    CALM_MALE("صوت رجالي هادئ وودود", "Calm Friendly Male", false, 0.94f, 0.94f),
    ENERGETIC_MALE("صوت رجالي واضح وحيوي", "Clear Energetic Male", false, 1.02f, 1.03f),
    PRO_FEMALE("صوت نسائي هادئ واحترافي", "Calm Professional Female", true, 1.03f, 0.95f),
    NATURAL_FEMALE("صوت نسائي طبيعي وودود", "Warm Natural Female", true, 1.08f, 0.98f),
    DEVICE_DEFAULT("صوت النظام الافتراضي", "Device Default Voice", false, 1.0f, 0.96f);

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class AppThemePalette(val arLabel: String, val enLabel: String, val isDarkPalette: Boolean) {
    MIDNIGHT_NAVY("كحلي منتصف الليل (ليلي)", "Midnight Navy (Dark)", true),
    PEARL_WHITE("الأبيض اللؤلؤي (نهاري)", "Pearl White (Day)", false),
    OCEAN_BLUE("أزرق المحيط العميق", "Ocean Blue", true),
    SOFT_LAVENDER("الخزامى الهادئ (نهاري)", "Soft Lavender (Day)", false),
    FOREST_GREEN("أخضر الغابة الملكي", "Forest Green", true),
    WARM_SAND("الرمال الدافئة (نهاري)", "Warm Sand (Day)", false),
    MIDNIGHT_LUXURY("الفخامة الليلية الذهبية", "Midnight Luxury", true);

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class ThemeSwitchSchedule(val arLabel: String, val enLabel: String) {
    MANUAL("اختيار يدوي", "Manual"),
    FOLLOW_SYSTEM("اتباع وضع الهاتف", "Follow System"),
    CUSTOM_HOURS("حسب ساعات محددة", "Custom Hours"),
    SUNRISE_SUNSET("حسب شروق وغروب الشمس", "Sunrise & Sunset");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class SplashMusicPreset(val arLabel: String, val enLabel: String) {
    LUXURY_WELCOME("موسيقى ترحيبية افتراضية فاخرة", "Luxury Welcome Ambient"),
    SERENE_CHORDS("مقاطع هادئة وراقية", "Serene Refined Chords"),
    CINEMATIC_SOFT("أصوات سينمائية خفيفة", "Light Cinematic Swell"),
    FUTURISTIC_TECH("موسيقى تقنية مستقبلية", "Futuristic Tech Shimmer"),
    NONE("بدون موسيقى", "No Music");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class AlertSoundPreset(val arLabel: String, val enLabel: String) {
    CALM_CHIME("تنبيه هادئ", "Calm Chime"),
    MORNING_BREEZE("تنبيه صباحي", "Morning Breeze"),
    GENTLE_DROP("تنبيه لطيف", "Gentle Drop"),
    PRO_TONE("تنبيه احترافي", "Professional Tone"),
    URGENT_PULSE("تنبيه عاجل", "Urgent Pulse"),
    CLASSIC_BELL("صوت جرس كلاسيكي", "Classic Bell"),
    NATURE_CHIME("أصوات طبيعية", "Nature Chime"),
    SHORT_MELODY("موسيقى قصيرة للتذكير", "Short Reminder Melody");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class CompanionMoodState(val arLabel: String, val enLabel: String) {
    GREETING("ترحيب", "Greeting"),
    REMINDER("تذكير", "Reminder"),
    CELEBRATION("إنجاز", "Celebration"),
    RESTING("راحة", "Resting"),
    URGENT_ALERT("تنبيه مهم", "Urgent Alert");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel
}

enum class AlertDurationOption(
    val seconds: Int,
    val arLabel: String,
    val enLabel: String,
) {
    SEC_15(15, "15 ثانية", "15 sec"),
    SEC_30(30, "30 ثانية", "30 sec"),
    MIN_1(60, "دقيقة واحدة", "1 min"),
    MIN_2(120, "دقيقتان", "2 min"),
    MIN_5(300, "5 دقائق", "5 min"),
    CONTINUOUS(-1, "مستمر حتى الإيقاف", "Until stopped");

    fun label(language: AppLanguage): String = if (language == AppLanguage.AR) arLabel else enLabel

    companion object {
        fun fromSeconds(seconds: Int): AlertDurationOption =
            entries.firstOrNull { it.seconds == seconds } ?: MIN_1

        fun formatTaskDuration(seconds: Int, globalDefaultSeconds: Int, language: AppLanguage): String {
            return if (seconds == 0) {
                val base = fromSeconds(globalDefaultSeconds).label(language)
                if (language == AppLanguage.AR) "الافتراضي ($base)" else "Default ($base)"
            } else {
                fromSeconds(seconds).label(language)
            }
        }
    }
}

