package com.example.core.util

import com.example.core.model.AsrSchool
import com.example.core.model.DailyPrayerSchedule
import com.example.core.model.PrayerCalculationMethod
import com.example.core.model.PrayerDataSource
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure Kotlin astronomical prayer time calculator based on Jean Meeus solar coordinates.
 * Used transparently ONLY as an offline fallback when no cached AlAdhan schedule is available
 * for the current date and location.
 */
object AstronomicalPrayerCalculator {

    fun calculate(
        date: Date,
        latitude: Double,
        longitude: Double,
        locationLabel: String,
        method: PrayerCalculationMethod,
        school: AsrSchool,
        hijriAdjustmentDays: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyPrayerSchedule {
        val cal = Calendar.getInstance(timeZone).apply { time = date }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tzHours = timeZone.getOffset(date.time) / 3_600_000.0

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        var fajr = 5.0
        var sunrise = 6.0
        var dhuhr = 12.0
        var asr = 15.0
        var maghrib = 18.0
        var isha = 19.0

        // Single refinement pass using approximate local solar hour for each prayer
        repeat(2) {
            val sunFajr = sunPosition(jd + fajr / 24.0)
            val sunSunrise = sunPosition(jd + sunrise / 24.0)
            val sunDhuhr = sunPosition(jd + dhuhr / 24.0)
            val sunAsr = sunPosition(jd + asr / 24.0)
            val sunMaghrib = sunPosition(jd + maghrib / 24.0)
            val sunIsha = sunPosition(jd + isha / 24.0)

            dhuhr = fixHour(12.0 + tzHours - longitude / 15.0 - sunDhuhr.equationOfTime)
            sunrise = dhuhr - hourAngleForSunAltitude(latitude, sunSunrise.declination, -0.833) / 15.0
            maghrib = dhuhr + hourAngleForSunAltitude(latitude, sunMaghrib.declination, -0.833) / 15.0
            fajr = dhuhr - hourAngleForSunAltitude(latitude, sunFajr.declination, -method.fajrAngle) / 15.0

            val asrFactor = if (school == AsrSchool.HANAFI) 2.0 else 1.0
            val asrAngleDeg = Math.toDegrees(
                atan(1.0 / (asrFactor + tan(Math.toRadians(kotlin.math.abs(latitude - sunAsr.declination)))))
            )
            asr = dhuhr + hourAngleForSunAltitude(latitude, sunAsr.declination, asrAngleDeg) / 15.0

            isha = if (method.ishaAngle != null) {
                dhuhr + hourAngleForSunAltitude(latitude, sunIsha.declination, -method.ishaAngle) / 15.0
            } else {
                maghrib + (method.ishaMinutesAfterMaghrib ?: 90) / 60.0
            }
        }

        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            this.timeZone = timeZone
        }.format(date)

        val dateBanner = DateTimeHelper.currentDateBannerInfo(
            now = date,
            hijriAdjustmentDays = hijriAdjustmentDays
        )
        val weekday = SimpleDateFormat("EEEE", Locale.forLanguageTag("id-ID")).apply {
            this.timeZone = timeZone
        }.format(date).replaceFirstChar { it.titlecase(Locale.forLanguageTag("id-ID")) }

        val imsakHours = fajr - (10.0 / 60.0)
        return DailyPrayerSchedule(
            dateKey = dateKey,
            gregorianDateLabel = dateBanner.gregorianDate,
            weekdayName = weekday,
            hijriDay = dateBanner.hijriDay,
            hijriMonthName = dateBanner.hijriMonthName,
            hijriYear = dateBanner.hijriYear,
            hijriDateLabel = dateBanner.hijriDate,
            locationLabel = locationLabel,
            latitude = latitude,
            longitude = longitude,
            methodId = method.alAdhanId,
            methodName = "${method.shortLabel} (Astronomis Lokal)",
            schoolId = school.alAdhanId,
            timezone = timeZone.id,
            imsakBase = formatHours(imsakHours),
            fajrBase = formatHours(fajr),
            sunriseBase = formatHours(sunrise),
            dhuhrBase = formatHours(dhuhr),
            asrBase = formatHours(asr),
            maghribBase = formatHours(maghrib),
            ishaBase = formatHours(isha),
            source = PrayerDataSource.LOCAL_ASTRONOMICAL,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    private data class SunPosition(
        val declination: Double,
        val equationOfTime: Double
    )

    private fun sunPosition(jd: Double): SunPosition {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2.0 * g)))
        val e = 23.439 - 0.00000036 * d

        val raRad = atan2(
            cos(Math.toRadians(e)) * sin(Math.toRadians(l)),
            cos(Math.toRadians(l))
        )
        val raHours = fixHour(Math.toDegrees(raRad) / 15.0)
        val declDeg = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))
        val eqTime = q / 15.0 - raHours
        return SunPosition(declination = declDeg, equationOfTime = eqTime)
    }

    private fun hourAngleForSunAltitude(latDeg: Double, declDeg: Double, altitudeDeg: Double): Double {
        val latRad = Math.toRadians(latDeg)
        val declRad = Math.toRadians(declDeg)
        val altRad = Math.toRadians(altitudeDeg)
        val cosH = (sin(altRad) - sin(latRad) * sin(declRad)) / (cos(latRad) * cos(declRad))
        val clamped = cosH.coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(clamped))
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun fixAngle(angle: Double): Double {
        val a = angle - 360.0 * floor(angle / 360.0)
        return if (a < 0) a + 360.0 else a
    }

    private fun fixHour(hour: Double): Double {
        val h = hour - 24.0 * floor(hour / 24.0)
        return if (h < 0) h + 24.0 else h
    }

    private fun formatHours(hoursValue: Double): String {
        val normalized = fixHour(hoursValue)
        val totalMinutes = kotlin.math.round(normalized * 60.0).toInt() % (24 * 60)
        val hh = totalMinutes / 60
        val mm = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", hh, mm)
    }
}
