package com.example.core.util

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.IslamicCalendar
import com.example.core.model.DateBannerInfo
import com.example.core.model.GreetingPeriod
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeHelper {

    private val hijriMonthsIndonesian = listOf(
        "Muharram",
        "Safar",
        "Rabiul Awal",
        "Rabiul Akhir",
        "Jumadil Awal",
        "Jumadil Akhir",
        "Rajab",
        "Syaban",
        "Ramadan",
        "Syawal",
        "Zulqaidah",
        "Zulhijjah"
    )

    fun currentDateBannerInfo(
        now: Date = Date(),
        hijriAdjustmentDays: Int = 0
    ): DateBannerInfo {
        val calendar = Calendar.getInstance().apply { time = now }
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val period = when (hour) {
            in 4..10 -> GreetingPeriod.MORNING
            in 11..14 -> GreetingPeriod.AFTERNOON
            in 15..17 -> GreetingPeriod.EVENING
            else -> GreetingPeriod.NIGHT
        }

        val localeId = Locale.forLanguageTag("id-ID")
        val gregorianFormat = SimpleDateFormat("EEEE, d MMMM yyyy", localeId)
        val gregorianFormatted = gregorianFormat.format(now)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(localeId) else it.toString() }

        val adjustedMillis = now.time + hijriAdjustmentDays.coerceIn(-3, 3) * 86_400_000L
        val islamicCalendar = IslamicCalendar().apply {
            calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            time = Date(adjustedMillis)
        }
        val hijriDayInt = islamicCalendar.get(IcuCalendar.DAY_OF_MONTH)
        val hijriMonthIndex = islamicCalendar.get(IcuCalendar.MONTH).coerceIn(0, 11)
        val hijriYearInt = islamicCalendar.get(IcuCalendar.YEAR)
        val hijriMonth = hijriMonthsIndonesian[hijriMonthIndex]
        val hijriFormatted = "$hijriDayInt $hijriMonth $hijriYearInt H"

        return DateBannerInfo(
            greetingPeriod = period,
            gregorianDate = gregorianFormatted,
            hijriDate = hijriFormatted,
            hijriDay = hijriDayInt.toString(),
            hijriMonthName = hijriMonth,
            hijriYear = hijriYearInt.toString()
        )
    }

    fun hijriMonthNameByNumber(monthNumber: Int, fallback: String = ""): String {
        return hijriMonthsIndonesian.getOrNull(monthNumber - 1) ?: fallback
    }

    fun hijriMonthNumberByName(name: String): Int {
        val normalized = name.trim()
        val exactIdx = hijriMonthsIndonesian.indexOfFirst { it.equals(normalized, ignoreCase = true) }
        if (exactIdx >= 0) return exactIdx + 1
        return when {
            normalized.contains("Muharram", true) -> 1
            normalized.contains("Safar", true) -> 2
            normalized.contains("Awwal", true) || normalized.contains("Awal", true) -> 3
            normalized.contains("Thani", true) || normalized.contains("Akhir", true) -> 4
            normalized.contains("Ula", true) || normalized.contains("Jumadil Awal", true) -> 5
            normalized.contains("Akhirah", true) || normalized.contains("Jumadil Akhir", true) -> 6
            normalized.contains("Rajab", true) -> 7
            normalized.contains("Sha", true) || normalized.contains("Syaban", true) -> 8
            normalized.contains("Ramad", true) -> 9
            normalized.contains("Shawwal", true) || normalized.contains("Syawal", true) -> 10
            normalized.contains("Qi", true) || normalized.contains("Qaidah", true) -> 11
            normalized.contains("Hij", true) -> 12
            else -> 1
        }
    }

    data class HijriDateParts(
        val day: Int,
        val monthNumber: Int,
        val monthName: String,
        val year: Int
    ) {
        val formatted: String get() = "$day $monthName $year H"
    }

    fun hijriForGregorianDate(
        year: Int,
        monthOneBased: Int,
        dayOfMonth: Int,
        hijriAdjustmentDays: Int = 0
    ): HijriDateParts {
        val gregCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (monthOneBased - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val adjustedMillis = gregCal.timeInMillis + hijriAdjustmentDays.coerceIn(-3, 3) * 86_400_000L
        val islamicCalendar = IslamicCalendar().apply {
            calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            time = Date(adjustedMillis)
        }
        val hDay = islamicCalendar.get(IcuCalendar.DAY_OF_MONTH)
        val hMonthIdx = islamicCalendar.get(IcuCalendar.MONTH).coerceIn(0, 11)
        val hYear = islamicCalendar.get(IcuCalendar.YEAR)
        return HijriDateParts(
            day = hDay,
            monthNumber = hMonthIdx + 1,
            monthName = hijriMonthsIndonesian[hMonthIdx],
            year = hYear
        )
    }
}
