package com.example.data.repository

import com.example.core.model.CalendarDataOrigin
import com.example.core.model.IslamicCalendarDay
import com.example.core.model.IslamicCalendarMonthSummary
import com.example.core.model.IslamicEvent
import com.example.core.model.IslamicEventCategory
import com.example.core.model.SunnahFastingType
import com.example.core.util.DateTimeHelper
import com.example.data.local.HijriCalendarMonthCacheEntity
import com.example.data.local.PrayerDao
import com.example.data.remote.AlAdhanApiService
import com.example.data.remote.AlAdhanDateDto
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class CachedHijriDayEntry(
    val gregorianDay: Int,
    val hijriDay: Int,
    val hijriMonthNumber: Int,
    val hijriMonthName: String,
    val hijriYear: Int
)

class IslamicCalendarRepository(
    private val prayerDao: PrayerDao,
    private val alAdhanApi: AlAdhanApiService
) {
    private val moshi = Moshi.Builder().build()
    private val listAdapter: JsonAdapter<List<CachedHijriDayEntry>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, CachedHijriDayEntry::class.java)
    )

    suspend fun loadMonthCalendar(
        year: Int,
        monthOneBased: Int,
        hijriAdjustmentDays: Int = 0,
        todayDate: Date = Date()
    ): IslamicCalendarMonthSummary = withContext(Dispatchers.IO) {
        val safeMonth = monthOneBased.coerceIn(1, 12)
        val safeAdj = hijriAdjustmentDays.coerceIn(-2, 2)
        val monthKey = String.format(Locale.US, "%04d-%02d|%d", year, safeMonth, safeAdj)

        var origin = CalendarDataOrigin.ICU_OFFLINE
        var hijriMap: Map<Int, CachedHijriDayEntry>? = null

        // 1. Try AlAdhan API when online
        val remoteEntries = runCatching {
            val response = alAdhanApi.getGregorianToHijriCalendar(
                month = safeMonth,
                year = year,
                hijriAdjustment = safeAdj
            )
            mapRemoteEntries(response.data)
        }.getOrNull()

        if (!remoteEntries.isNullOrEmpty()) {
            hijriMap = remoteEntries.associateBy { it.gregorianDay }
            origin = CalendarDataOrigin.ALADHAN_LIVE
            runCatching {
                prayerDao.upsertHijriMonthCache(
                    HijriCalendarMonthCacheEntity(
                        monthKey = monthKey,
                        gregorianYear = year,
                        gregorianMonth = safeMonth,
                        hijriAdjustmentDays = safeAdj,
                        daysPayloadJson = listAdapter.toJson(remoteEntries),
                        fetchedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        } else {
            // 2. Fallback to cached AlAdhan month if stored locally
            val cached = prayerDao.getHijriMonthCache(monthKey)
            val parsed = cached?.let { entity ->
                runCatching { listAdapter.fromJson(entity.daysPayloadJson) }.getOrNull()
            }
            if (!parsed.isNullOrEmpty()) {
                hijriMap = parsed.associateBy { it.gregorianDay }
                origin = CalendarDataOrigin.ALADHAN_CACHE
            }
        }

        val localeId = Locale.forLanguageTag("id-ID")
        val firstDayCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, safeMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = firstDayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDow = firstDayCal.get(Calendar.DAY_OF_WEEK)
        val offsetMondayZero = when (firstDow) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }

        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(todayDate)
        val weekdayFormat = SimpleDateFormat("EEEE", localeId)
        val monthTitle = SimpleDateFormat("MMMM yyyy", localeId)
            .format(firstDayCal.time)
            .replaceFirstChar { it.titlecase(localeId) }

        val days = (1..daysInMonth).map { day ->
            val dayCal = (firstDayCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, day)
            }
            val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, safeMonth, day)
            val weekdayName = weekdayFormat.format(dayCal.time)
                .replaceFirstChar { it.titlecase(localeId) }
            val dayOfWeek = dayCal.get(Calendar.DAY_OF_WEEK)

            val hijriEntry = hijriMap?.get(day) ?: run {
                val icu = DateTimeHelper.hijriForGregorianDate(year, safeMonth, day, safeAdj)
                CachedHijriDayEntry(
                    gregorianDay = day,
                    hijriDay = icu.day,
                    hijriMonthNumber = icu.monthNumber,
                    hijriMonthName = icu.monthName,
                    hijriYear = icu.year
                )
            }

            val events = eventsForHijriDate(hijriEntry.hijriDay, hijriEntry.hijriMonthNumber)
            val prohibitedFasting = isProhibitedFastingDay(hijriEntry.hijriDay, hijriEntry.hijriMonthNumber)
            val isRamadan = hijriEntry.hijriMonthNumber == 9
            val fastingOptions = sunnahFastingForDay(
                dayOfWeek = dayOfWeek,
                hijriDay = hijriEntry.hijriDay,
                hijriMonth = hijriEntry.hijriMonthNumber,
                isProhibited = prohibitedFasting
            )

            IslamicCalendarDay(
                dateKey = dateKey,
                gregorianYear = year,
                gregorianMonth = safeMonth,
                gregorianDay = day,
                dayOfWeek = dayOfWeek,
                weekdayName = weekdayName,
                hijriDay = hijriEntry.hijriDay,
                hijriMonthNumber = hijriEntry.hijriMonthNumber,
                hijriMonthName = hijriEntry.hijriMonthName,
                hijriYear = hijriEntry.hijriYear,
                hijriDateLabel = "${hijriEntry.hijriDay} ${hijriEntry.hijriMonthName} ${hijriEntry.hijriYear} H",
                events = events,
                sunnahFastingOptions = fastingOptions,
                isFastingProhibitedDay = prohibitedFasting,
                isRamadanDay = isRamadan,
                isFastingLogged = false,
                isToday = dateKey == todayKey,
                worshipCompletedCount = 0,
                dataOrigin = origin
            )
        }

        val spanLabel = buildHijriSpanLabel(days)
        IslamicCalendarMonthSummary(
            year = year,
            month = safeMonth,
            monthTitleGregorian = monthTitle,
            hijriSpanLabel = spanLabel,
            firstDayOffsetMondayZero = offsetMondayZero,
            days = days,
            dataOrigin = origin
        )
    }

    private fun mapRemoteEntries(items: List<AlAdhanDateDto>): List<CachedHijriDayEntry> {
        return items.mapNotNull { dto ->
            val gDay = dto.gregorian?.day?.trim()?.toIntOrNull() ?: return@mapNotNull null
            val h = dto.hijri ?: return@mapNotNull null
            val hDay = h.day.trim().toIntOrNull() ?: return@mapNotNull null
            val hMonthNum = h.month?.number ?: return@mapNotNull null
            val hMonthName = DateTimeHelper.hijriMonthNameByNumber(
                hMonthNum,
                h.month.en.ifBlank { "Muharram" }
            )
            val hYear = h.year.trim().toIntOrNull() ?: return@mapNotNull null
            CachedHijriDayEntry(
                gregorianDay = gDay,
                hijriDay = hDay,
                hijriMonthNumber = hMonthNum,
                hijriMonthName = hMonthName,
                hijriYear = hYear
            )
        }
    }

    private fun buildHijriSpanLabel(days: List<IslamicCalendarDay>): String {
        if (days.isEmpty()) return ""
        val first = days.first()
        val last = days.last()
        return if (first.hijriMonthNumber == last.hijriMonthNumber && first.hijriYear == last.hijriYear) {
            "${first.hijriMonthName} ${first.hijriYear} H"
        } else if (first.hijriYear == last.hijriYear) {
            "${first.hijriMonthName} – ${last.hijriMonthName} ${last.hijriYear} H"
        } else {
            "${first.hijriMonthName} ${first.hijriYear} H – ${last.hijriMonthName} ${last.hijriYear} H"
        }
    }

    companion object {
        fun isProhibitedFastingDay(hijriDay: Int, hijriMonth: Int): Boolean {
            val isEidAlFitr = hijriMonth == 10 && hijriDay == 1
            val isEidAlAdhaAndTasyrik = hijriMonth == 12 && hijriDay in 10..13
            return isEidAlFitr || isEidAlAdhaAndTasyrik
        }

        fun sunnahFastingForDay(
            dayOfWeek: Int,
            hijriDay: Int,
            hijriMonth: Int,
            isProhibited: Boolean = isProhibitedFastingDay(hijriDay, hijriMonth)
        ): List<SunnahFastingType> {
            if (isProhibited || hijriMonth == 9) return emptyList()
            val result = mutableListOf<SunnahFastingType>()
            if (hijriMonth == 1 && hijriDay == 9) result.add(SunnahFastingType.TASUA)
            if (hijriMonth == 1 && hijriDay == 10) result.add(SunnahFastingType.ASYURA)
            if (hijriMonth == 12 && hijriDay == 9) result.add(SunnahFastingType.ARAFAH)
            if (hijriDay in 13..15) result.add(SunnahFastingType.AYYAMUL_BIDH)
            if (hijriMonth == 10 && hijriDay in 2..7) result.add(SunnahFastingType.SYAWAL)
            if (dayOfWeek == Calendar.MONDAY) result.add(SunnahFastingType.SENIN)
            if (dayOfWeek == Calendar.THURSDAY) result.add(SunnahFastingType.KAMIS)
            return result
        }

        fun eventsForHijriDate(hijriDay: Int, hijriMonth: Int): List<IslamicEvent> {
            val events = mutableListOf<IslamicEvent>()
            when {
                hijriMonth == 1 && hijriDay == 1 -> events.add(
                    IslamicEvent(
                        id = "muharram_1",
                        title = "Tahun Baru Islam 1 Muharram",
                        description = "Awal tahun baru penanggalan Hijriah.",
                        category = IslamicEventCategory.KEAGAMAAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 1 && hijriDay == 9 -> events.add(
                    IslamicEvent(
                        id = "muharram_9",
                        title = "Hari Tasu'a",
                        description = "Disunahkan berpuasa Tasu'a sebelum Asyura.",
                        category = IslamicEventCategory.KEAGAMAAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 1 && hijriDay == 10 -> events.add(
                    IslamicEvent(
                        id = "muharram_10",
                        title = "Hari Asyura (10 Muharram)",
                        description = "Hari mulia dengan sunah puasa Asyura.",
                        category = IslamicEventCategory.KEAGAMAAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 3 && hijriDay == 12 -> events.add(
                    IslamicEvent(
                        id = "rabiulawal_12",
                        title = "Maulid Nabi Muhammad SAW",
                        description = "Memperbanyak shalawat dan meneladani akhlak Rasulullah SAW.",
                        category = IslamicEventCategory.KEAGAMAAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 7 && hijriDay == 27 -> events.add(
                    IslamicEvent(
                        id = "rajab_27",
                        title = "Isra Mi'raj Nabi Muhammad SAW",
                        description = "Peristiwa turunnya perintah salat wajib lima waktu.",
                        category = IslamicEventCategory.KEAGAMAAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 8 && hijriDay == 15 -> events.add(
                    IslamicEvent(
                        id = "syaban_15",
                        title = "Nisfu Syaban",
                        description = "Pertengahan bulan Syaban menjelang hadirnya Ramadan.",
                        category = IslamicEventCategory.KEAGAMAAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 9 && hijriDay == 1 -> events.add(
                    IslamicEvent(
                        id = "ramadan_1",
                        title = "1 Ramadan — Awal Puasa Wajib",
                        description = "Memasuki bulan suci Ramadan, bulan penuh ampunan dan tilawah Al-Qur'an.",
                        category = IslamicEventCategory.RAMADAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 9 && hijriDay == 17 -> events.add(
                    IslamicEvent(
                        id = "ramadan_17",
                        title = "Nuzulul Qur'an (17 Ramadan)",
                        description = "Peringatan turunnya wahyu pertama Al-Qur'an.",
                        category = IslamicEventCategory.RAMADAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 9 && hijriDay in listOf(21, 23, 25, 27, 29) -> events.add(
                    IslamicEvent(
                        id = "ramadan_qadr_$hijriDay",
                        title = "Malam Ganjil 10 Terakhir Ramadan",
                        description = "Mencari keutamaan Lailatul Qadar di sepuluh malam terakhir.",
                        category = IslamicEventCategory.RAMADAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 10 && hijriDay == 1 -> events.add(
                    IslamicEvent(
                        id = "syawal_1",
                        title = "Hari Raya Idulfitri (1 Syawal)",
                        description = "Hari kemenangan umat Islam setelah menunaikan ibadah Ramadan.",
                        category = IslamicEventCategory.HARI_RAYA,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 12 && hijriDay == 9 -> events.add(
                    IslamicEvent(
                        id = "zulhijjah_9",
                        title = "Hari Arafah (9 Zulhijjah)",
                        description = "Puncak ibadah haji dan sunah Puasa Arafah.",
                        category = IslamicEventCategory.KEAGAMAAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 12 && hijriDay == 10 -> events.add(
                    IslamicEvent(
                        id = "zulhijjah_10",
                        title = "Hari Raya Iduladha (10 Zulhijjah)",
                        description = "Hari Raya Kurban, haram berpuasa.",
                        category = IslamicEventCategory.HARI_RAYA,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
                hijriMonth == 12 && hijriDay in 11..13 -> events.add(
                    IslamicEvent(
                        id = "tasyrik_$hijriDay",
                        title = "Hari Tasyrik ($hijriDay Zulhijjah)",
                        description = "Hari makan dan berdzikir, tidak disyariatkan berpuasa.",
                        category = IslamicEventCategory.KEAGAMAAN,
                        hijriDay = hijriDay,
                        hijriMonth = hijriMonth
                    )
                )
            }
            return events
        }
    }
}
