package com.example.ui.theme

import com.example.data.prefs.UserPrefsState
import com.example.domain.model.AppThemePalette
import com.example.domain.model.ThemeSwitchSchedule
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

data class SolarTimes(
    val sunriseHourFloat: Double,
    val sunsetHourFloat: Double,
)

object SunriseSunsetCalculator {

    fun calculateSolarTimes(
        latitude: Double,
        longitude: Double,
        timeMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): SolarTimes {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timeMillis }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val tzOffsetHours = timeZone.getOffset(timeMillis) / 3_600_000.0

        val latRad = Math.toRadians(latitude.coerceIn(-66.0, 66.0))
        // Solar declination approximation (radians)
        val declRad = Math.toRadians(23.44) * sin(2.0 * Math.PI * (dayOfYear - 81) / 365.0)

        // Zenith = 90.833 deg (civil sunrise/sunset)
        val cosH0 = (cos(Math.toRadians(90.833)) / (cos(latRad) * cos(declRad))) -
            (tan(latRad) * tan(declRad))
        val clampedCos = cosH0.coerceIn(-0.99, 0.99)
        val hourAngleDeg = Math.toDegrees(acos(clampedCos))

        // Equation of time (minutes)
        val b = 2.0 * Math.PI * (dayOfYear - 81) / 364.0
        val eotMinutes = 9.87 * sin(2 * b) - 7.53 * cos(b) - 1.5 * sin(b)

        val lstm = 15.0 * tzOffsetHours
        val tcMinutes = 4.0 * (longitude - lstm) + eotMinutes
        val solarNoonHours = 12.0 - (tcMinutes / 60.0)
        val deltaHours = hourAngleDeg / 15.0

        val sunrise = (solarNoonHours - deltaHours).coerceIn(3.5, 9.5)
        val sunset = (solarNoonHours + deltaHours).coerceIn(15.5, 22.0)
        return SolarTimes(sunriseHourFloat = sunrise, sunsetHourFloat = sunset)
    }

    fun isDaytimeBySun(
        latitude: Double,
        longitude: Double,
        timeMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        val solar = calculateSolarTimes(latitude, longitude, timeMillis, timeZone)
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timeMillis }
        val nowHourFloat = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0
        return nowHourFloat >= solar.sunriseHourFloat && nowHourFloat < solar.sunsetHourFloat
    }

    fun resolveEffectivePalette(
        prefs: UserPrefsState,
        isSystemDark: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ): AppThemePalette {
        return when (prefs.themeSwitchSchedule) {
            ThemeSwitchSchedule.MANUAL -> prefs.themePalette
            ThemeSwitchSchedule.FOLLOW_SYSTEM -> {
                if (isSystemDark) prefs.themeNightPalette else prefs.themeDayPalette
            }
            ThemeSwitchSchedule.CUSTOM_HOURS -> {
                val hour = Calendar.getInstance(TimeZone.getDefault()).apply {
                    timeInMillis = nowMillis
                }.get(Calendar.HOUR_OF_DAY)
                val isDay = if (prefs.themeDayStartHour <= prefs.themeNightStartHour) {
                    hour in prefs.themeDayStartHour until prefs.themeNightStartHour
                } else {
                    hour >= prefs.themeDayStartHour || hour < prefs.themeNightStartHour
                }
                if (isDay) prefs.themeDayPalette else prefs.themeNightPalette
            }
            ThemeSwitchSchedule.SUNRISE_SUNSET -> {
                val isDay = isDaytimeBySun(prefs.lastLat, prefs.lastLon, nowMillis)
                if (isDay) prefs.themeDayPalette else prefs.themeNightPalette
            }
        }
    }
}
