package com.example.core.util

import android.content.Context
import android.icu.util.IslamicCalendar
import android.text.format.DateFormat
import com.example.core.i18n.AppLanguage
import com.example.domain.model.TimeFormatPref
import com.example.domain.model.TimePeriod
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {

    fun currentTimeZone(): TimeZone = TimeZone.getDefault()

    fun currentZoneDisplayName(language: AppLanguage): String {
        val tz = TimeZone.getDefault()
        val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.ENGLISH
        val dst = tz.inDaylightTime(Date())
        return "${tz.getDisplayName(dst, TimeZone.SHORT, locale)} (${tz.id})"
    }

    fun is24HourEffective(context: Context?, pref: TimeFormatPref): Boolean {
        return when (pref) {
            TimeFormatPref.H12 -> false
            TimeFormatPref.H24 -> true
            TimeFormatPref.SYSTEM -> context?.let { DateFormat.is24HourFormat(it) } ?: false
        }
    }

    fun firstDayOfWeekForLocale(language: AppLanguage): Int {
        val deviceLocale = Locale.getDefault()
        // Respect region/language week start: Arabic/Middle East -> Saturday; device locale otherwise
        return if (language == AppLanguage.AR) {
            Calendar.SATURDAY
        } else {
            Calendar.getInstance(deviceLocale).firstDayOfWeek
        }
    }

    fun classifyTimePeriod(
        hour: Int,
        morningStart: Int = 4,
        noonStart: Int = 12,
        afternoonStart: Int = 15,
        eveningStart: Int = 18,
        nightStart: Int = 21,
    ): TimePeriod {
        return when {
            hour in morningStart until noonStart -> TimePeriod.MORNING
            hour in noonStart until afternoonStart -> TimePeriod.NOON
            hour in afternoonStart until eveningStart -> TimePeriod.AFTERNOON
            hour in eveningStart until nightStart -> TimePeriod.EVENING
            else -> TimePeriod.NIGHT
        }
    }

    fun shiftMillisForTimezoneDelta(
        originalMillis: Long,
        previousZoneId: String,
        newZoneId: String = TimeZone.getDefault().id,
    ): Long {
        if (previousZoneId.isBlank() || previousZoneId == newZoneId) return originalMillis
        val oldTz = TimeZone.getTimeZone(previousZoneId)
        val newTz = TimeZone.getTimeZone(newZoneId)
        val oldOffset = oldTz.getOffset(originalMillis)
        val newOffset = newTz.getOffset(originalMillis)
        return originalMillis + (oldOffset - newOffset)
    }

    fun startOfDayMillis(timeMillis: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDayMillis(timeMillis: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun isSameDay(aMillis: Long, bMillis: Long): Boolean {
        val tz = TimeZone.getDefault()
        val ca = Calendar.getInstance(tz).apply { timeInMillis = aMillis }
        val cb = Calendar.getInstance(tz).apply { timeInMillis = bMillis }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    fun dateKey(timeMillis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        return fmt.format(Date(timeMillis))
    }

    fun yearMonthKey(timeMillis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        return fmt.format(Date(timeMillis))
    }

    fun formatDate(timeMillis: Long, language: AppLanguage): String {
        val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.ENGLISH
        val pattern = if (language == AppLanguage.AR) "EEEE، d MMMM yyyy" else "EEE, MMM d, yyyy"
        return SimpleDateFormat(pattern, locale).apply {
            timeZone = TimeZone.getDefault()
        }.format(Date(timeMillis))
    }

    fun formatShortDate(timeMillis: Long, language: AppLanguage): String {
        val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.ENGLISH
        return SimpleDateFormat("d MMM", locale).apply {
            timeZone = TimeZone.getDefault()
        }.format(Date(timeMillis))
    }

    fun formatTime(
        timeMillis: Long,
        language: AppLanguage,
        use24Hour: Boolean = false,
    ): String {
        val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.ENGLISH
        val pattern = if (use24Hour) "HH:mm" else "hh:mm a"
        return SimpleDateFormat(pattern, locale).apply {
            timeZone = TimeZone.getDefault()
        }.format(Date(timeMillis))
    }

    fun formatDigitalClock(timeMillis: Long, use24Hour: Boolean = true): String {
        val pattern = if (use24Hour) "HH:mm:ss" else "hh:mm:ss a"
        return SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }.format(Date(timeMillis))
    }

    fun formatHijriDate(timeMillis: Long, language: AppLanguage): String {
        return try {
            val hijri = IslamicCalendar().apply {
                calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                timeZone = android.icu.util.TimeZone.getDefault()
                this.timeInMillis = timeMillis
            }
            val day = hijri.get(IslamicCalendar.DAY_OF_MONTH)
            val monthIndex = hijri.get(IslamicCalendar.MONTH).coerceIn(0, 11)
            val year = hijri.get(IslamicCalendar.YEAR)
            val monthNamesAr = listOf(
                "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
                "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
                "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
            )
            val monthNamesEn = listOf(
                "Muharram", "Safar", "Rabi I", "Rabi II",
                "Jumada I", "Jumada II", "Rajab", "Sha'ban",
                "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah",
            )
            if (language == AppLanguage.AR) {
                "$day ${monthNamesAr[monthIndex]} $year هـ"
            } else {
                "$day ${monthNamesEn[monthIndex]} $year AH"
            }
        } catch (_: Throwable) {
            ""
        }
    }

    fun combineDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun addDays(timeMillis: Long, days: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            timeInMillis = timeMillis
            add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }
}
