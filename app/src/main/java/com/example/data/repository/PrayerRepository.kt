package com.example.data.repository

import com.example.core.model.AsrSchool
import com.example.core.model.DailyPrayerSchedule
import com.example.core.model.PrayerCalculationMethod
import com.example.core.model.PrayerDataSource
import com.example.core.model.PrayerMinuteOffsets
import com.example.core.model.PrayerSlotStatus
import com.example.core.model.PrayerTimeSlot
import com.example.core.model.PrayerType
import com.example.core.model.SavedLocation
import com.example.core.util.AstronomicalPrayerCalculator
import com.example.core.util.DateTimeHelper
import com.example.data.local.PrayerDao
import com.example.data.local.PrayerScheduleCacheEntity
import com.example.data.remote.AlAdhanApiService
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class NextPrayerInfo(
    val nextPrayer: PrayerType,
    val nextTimeHour: Int,
    val nextTimeMinute: Int,
    val isTomorrow: Boolean,
    val countdownMillis: Long,
    val activeOrCurrentPrayer: PrayerType?
)

data class RamadanCountdownInfo(
    val isRamadanActive: Boolean,
    val targetLabel: String,
    val targetTimeHour: Int,
    val targetTimeMinute: Int,
    val countdownMillis: Long,
    val imsakHour: Int,
    val imsakMinute: Int,
    val maghribHour: Int,
    val maghribMinute: Int
)

class PrayerRepository(
    private val prayerDao: PrayerDao,
    private val alAdhanApi: AlAdhanApiService
) {

    suspend fun loadSchedule(
        location: SavedLocation,
        method: PrayerCalculationMethod,
        school: AsrSchool,
        hijriAdjustmentDays: Int,
        now: Date = Date()
    ): Result<DailyPrayerSchedule> = withContext(Dispatchers.IO) {
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
        val dateParam = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(now)
        val cacheKey = buildCacheKey(
            dateKey = dateKey,
            latitude = location.latitude,
            longitude = location.longitude,
            methodId = method.alAdhanId,
            schoolId = school.alAdhanId,
            hijriAdjustmentDays = hijriAdjustmentDays
        )

        val apiResult = runCatching {
            val response = alAdhanApi.getTimings(
                dateDdMmYyyy = dateParam,
                latitude = location.latitude,
                longitude = location.longitude,
                method = method.alAdhanId,
                school = school.alAdhanId,
                hijriAdjustment = hijriAdjustmentDays
            )
            val data = response.data ?: error("Respons AlAdhan kosong")
            val timings = data.timings ?: error("Jadwal salat tidak tersedia")

            val localeId = Locale.forLanguageTag("id-ID")
            val gregorianLabel = SimpleDateFormat("EEEE, d MMMM yyyy", localeId)
                .format(now)
                .replaceFirstChar { it.titlecase(localeId) }
            val weekday = SimpleDateFormat("EEEE", localeId)
                .format(now)
                .replaceFirstChar { it.titlecase(localeId) }

            val hijriDto = data.date?.hijri
            val fallbackBanner = DateTimeHelper.currentDateBannerInfo(now, hijriAdjustmentDays)
            val hijriDay = hijriDto?.day?.takeIf { it.isNotBlank() } ?: fallbackBanner.hijriDay
            val hijriMonth = hijriDto?.month?.let { m ->
                DateTimeHelper.hijriMonthNameByNumber(m.number, m.en)
            } ?: fallbackBanner.hijriMonthName
            val hijriYear = hijriDto?.year?.takeIf { it.isNotBlank() } ?: fallbackBanner.hijriYear
            val hijriLabel = "$hijriDay $hijriMonth $hijriYear H"

            val cleanFajr = cleanTimeString(timings.fajr)
            val cleanImsak = if (timings.imsak.isNotBlank()) {
                cleanTimeString(timings.imsak)
            } else {
                subtractMinutesFromTimeString(cleanFajr, 10)
            }

            val schedule = DailyPrayerSchedule(
                dateKey = dateKey,
                gregorianDateLabel = gregorianLabel,
                weekdayName = weekday,
                hijriDay = hijriDay,
                hijriMonthName = hijriMonth,
                hijriYear = hijriYear,
                hijriDateLabel = hijriLabel,
                locationLabel = location.displayLabel,
                latitude = location.latitude,
                longitude = location.longitude,
                methodId = method.alAdhanId,
                methodName = data.meta?.method?.name?.takeIf { it.isNotBlank() } ?: method.label,
                schoolId = school.alAdhanId,
                timezone = data.meta?.timezone?.takeIf { it.isNotBlank() } ?: TimeZone.getDefault().id,
                imsakBase = cleanImsak,
                fajrBase = cleanFajr,
                sunriseBase = cleanTimeString(timings.sunrise),
                dhuhrBase = cleanTimeString(timings.dhuhr),
                asrBase = cleanTimeString(timings.asr),
                maghribBase = cleanTimeString(timings.maghrib),
                ishaBase = cleanTimeString(timings.isha),
                source = PrayerDataSource.ALADHAN_LIVE,
                fetchedAtMillis = System.currentTimeMillis(),
                isFromPreviousDateCache = false
            )
            prayerDao.upsert(schedule.toEntity(cacheKey, hijriAdjustmentDays))
            schedule
        }

        if (apiResult.isSuccess) {
            return@withContext apiResult
        }

        // Fallback 1: exact matching cache for today & same settings
        val exactCached = prayerDao.getByKey(cacheKey)
        if (exactCached != null) {
            return@withContext Result.success(
                exactCached.toDomain(
                    sourceOverride = PrayerDataSource.ALADHAN_CACHE,
                    isFromPreviousDate = false
                )
            )
        }

        // Fallback 2: check if there is a previous-date cache for honesty notice, OR compute locally
        // We compute today's astronomical prayer times cleanly AND note if any old cache exists
        val mostRecent = prayerDao.getMostRecent()
        if (mostRecent != null &&
            mostRecent.dateKey != dateKey &&
            isSameLocationAndMethod(mostRecent, location, method, school)
        ) {
            // Compute local astronomical schedule for today so today's countdown works offline
            // while clearly flagging LOCAL_ASTRONOMICAL rather than disguising yesterday's schedule as today's
            val localToday = AstronomicalPrayerCalculator.calculate(
                date = now,
                latitude = location.latitude,
                longitude = location.longitude,
                locationLabel = location.displayLabel,
                method = method,
                school = school,
                hijriAdjustmentDays = hijriAdjustmentDays
            )
            return@withContext Result.success(localToday)
        }

        val localCalculated = AstronomicalPrayerCalculator.calculate(
            date = now,
            latitude = location.latitude,
            longitude = location.longitude,
            locationLabel = location.displayLabel,
            method = method,
            school = school,
            hijriAdjustmentDays = hijriAdjustmentDays
        )
        Result.success(localCalculated)
    }

    suspend fun getMostRecentCachedSchedule(): DailyPrayerSchedule? = withContext(Dispatchers.IO) {
        val entity = prayerDao.getMostRecent() ?: return@withContext null
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        entity.toDomain(
            sourceOverride = PrayerDataSource.ALADHAN_CACHE,
            isFromPreviousDate = entity.dateKey != todayKey
        )
    }

    fun buildSlots(
        schedule: DailyPrayerSchedule,
        offsets: PrayerMinuteOffsets,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PrayerTimeSlot> {
        val rawPairs = listOf(
            PrayerType.FAJR to schedule.fajrBase,
            PrayerType.DHUHR to schedule.dhuhrBase,
            PrayerType.ASR to schedule.asrBase,
            PrayerType.MAGHRIB to schedule.maghribBase,
            PrayerType.ISHA to schedule.ishaBase
        )

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val parsed = rawPairs.map { (type, baseTime) ->
            val (h, m) = parseHourMinute(baseTime)
            val shifted = ((h * 60 + m + offsets.offsetFor(type)) % (24 * 60) + (24 * 60)) % (24 * 60)
            Triple(type, shifted / 60, shifted % 60)
        }

        val nextIdx = parsed.indexOfFirst { (_, h, m) -> (h * 60 + m) > currentMinutes }
        val currentIdx = when {
            nextIdx == 0 -> null
            nextIdx > 0 -> nextIdx - 1
            else -> parsed.lastIndex
        }

        return parsed.mapIndexed { idx, (type, h, m) ->
            val status = when {
                idx == nextIdx -> PrayerSlotStatus.NEXT
                idx == currentIdx -> PrayerSlotStatus.CURRENT_OR_ACTIVE
                nextIdx == -1 || idx < nextIdx -> PrayerSlotStatus.PASSED
                else -> PrayerSlotStatus.UPCOMING
            }
            PrayerTimeSlot(
                type = type,
                hour = h,
                minute = m,
                status = status
            )
        }
    }

    fun computeNextPrayerInfo(
        slots: List<PrayerTimeSlot>,
        nowMillis: Long = System.currentTimeMillis()
    ): NextPrayerInfo? {
        if (slots.isEmpty()) return null
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val currentSecondsOfDay = cal.get(Calendar.HOUR_OF_DAY) * 3600L +
            cal.get(Calendar.MINUTE) * 60L +
            cal.get(Calendar.SECOND)

        val nextSlot = slots.firstOrNull { (it.totalMinutes * 60L) > currentSecondsOfDay }
        val activeSlot = slots.lastOrNull { (it.totalMinutes * 60L) <= currentSecondsOfDay }

        return if (nextSlot != null) {
            val targetSec = nextSlot.totalMinutes * 60L
            val diffMillis = ((targetSec - currentSecondsOfDay) * 1000L).coerceAtLeast(0L)
            NextPrayerInfo(
                nextPrayer = nextSlot.type,
                nextTimeHour = nextSlot.hour,
                nextTimeMinute = nextSlot.minute,
                isTomorrow = false,
                countdownMillis = diffMillis,
                activeOrCurrentPrayer = activeSlot?.type
            )
        } else {
            val tomorrowFajr = slots.first()
            val remainingTodaySec = (24 * 3600L) - currentSecondsOfDay
            val fajrSec = tomorrowFajr.totalMinutes * 60L
            NextPrayerInfo(
                nextPrayer = tomorrowFajr.type,
                nextTimeHour = tomorrowFajr.hour,
                nextTimeMinute = tomorrowFajr.minute,
                isTomorrow = true,
                countdownMillis = ((remainingTodaySec + fajrSec) * 1000L).coerceAtLeast(0L),
                activeOrCurrentPrayer = slots.last().type
            )
        }
    }

    fun computeImsakHourMinute(
        schedule: DailyPrayerSchedule,
        offsets: PrayerMinuteOffsets
    ): Pair<Int, Int> {
        val base = schedule.imsakBase.ifBlank {
            subtractMinutesFromTimeString(schedule.fajrBase, 10)
        }
        val (h, m) = parseHourMinute(base)
        val shifted = ((h * 60 + m + offsets.fajr) % (24 * 60) + (24 * 60)) % (24 * 60)
        return (shifted / 60) to (shifted % 60)
    }

    fun computeRamadanCountdown(
        schedule: DailyPrayerSchedule,
        offsets: PrayerMinuteOffsets,
        preference: com.example.core.model.RamadanModePreference,
        nowMillis: Long = System.currentTimeMillis()
    ): RamadanCountdownInfo? {
        val active = when (preference) {
            com.example.core.model.RamadanModePreference.OFF -> false
            com.example.core.model.RamadanModePreference.ALWAYS_ON -> true
            com.example.core.model.RamadanModePreference.AUTO -> schedule.isRamadanMonth
        }
        if (!active) return null

        val (imsakH, imsakM) = computeImsakHourMinute(schedule, offsets)
        val (maghribBaseH, maghribBaseM) = parseHourMinute(schedule.maghribBase)
        val maghribShifted = ((maghribBaseH * 60 + maghribBaseM + offsets.maghrib) % (24 * 60) + (24 * 60)) % (24 * 60)
        val maghribH = maghribShifted / 60
        val maghribM = maghribShifted % 60

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600L +
            cal.get(Calendar.MINUTE) * 60L +
            cal.get(Calendar.SECOND)
        val imsakSec = (imsakH * 60L + imsakM) * 60L
        val maghribSec = (maghribH * 60L + maghribM) * 60L

        return when {
            nowSec < imsakSec -> RamadanCountdownInfo(
                isRamadanActive = true,
                targetLabel = "Menuju Imsak",
                targetTimeHour = imsakH,
                targetTimeMinute = imsakM,
                countdownMillis = ((imsakSec - nowSec) * 1000L).coerceAtLeast(0L),
                imsakHour = imsakH,
                imsakMinute = imsakM,
                maghribHour = maghribH,
                maghribMinute = maghribM
            )
            nowSec < maghribSec -> RamadanCountdownInfo(
                isRamadanActive = true,
                targetLabel = "Menuju Berbuka (Magrib)",
                targetTimeHour = maghribH,
                targetTimeMinute = maghribM,
                countdownMillis = ((maghribSec - nowSec) * 1000L).coerceAtLeast(0L),
                imsakHour = imsakH,
                imsakMinute = imsakM,
                maghribHour = maghribH,
                maghribMinute = maghribM
            )
            else -> {
                val remaining = (24 * 3600L) - nowSec + imsakSec
                RamadanCountdownInfo(
                    isRamadanActive = true,
                    targetLabel = "Imsak Besok",
                    targetTimeHour = imsakH,
                    targetTimeMinute = imsakM,
                    countdownMillis = (remaining * 1000L).coerceAtLeast(0L),
                    imsakHour = imsakH,
                    imsakMinute = imsakM,
                    maghribHour = maghribH,
                    maghribMinute = maghribM
                )
            }
        }
    }

    private fun isSameLocationAndMethod(
        entity: PrayerScheduleCacheEntity,
        location: SavedLocation,
        method: PrayerCalculationMethod,
        school: AsrSchool
    ): Boolean {
        return entity.methodId == method.alAdhanId &&
            entity.schoolId == school.alAdhanId &&
            kotlin.math.abs(entity.latitude - location.latitude) < 0.05 &&
            kotlin.math.abs(entity.longitude - location.longitude) < 0.05
    }

    private fun buildCacheKey(
        dateKey: String,
        latitude: Double,
        longitude: Double,
        methodId: Int,
        schoolId: Int,
        hijriAdjustmentDays: Int
    ): String {
        val latRounded = (latitude * 100.0).roundToInt() / 100.0
        val lonRounded = (longitude * 100.0).roundToInt() / 100.0
        return "$dateKey|$latRounded|$lonRounded|$methodId|$schoolId|$hijriAdjustmentDays"
    }

    private fun cleanTimeString(raw: String): String {
        val trimmed = raw.trim().substringBefore(" ")
        val parts = trimmed.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun parseHourMinute(hhMm: String): Pair<Int, Int> {
        val parts = hhMm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return h to m
    }

    private fun subtractMinutesFromTimeString(hhMm: String, deltaMinutes: Int): String {
        val (h, m) = parseHourMinute(hhMm)
        val total = ((h * 60 + m - deltaMinutes) % (24 * 60) + (24 * 60)) % (24 * 60)
        return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
    }

    private fun DailyPrayerSchedule.toEntity(
        cacheKey: String,
        hijriAdjustmentDays: Int
    ) = PrayerScheduleCacheEntity(
        cacheKey = cacheKey,
        dateKey = dateKey,
        gregorianDateLabel = gregorianDateLabel,
        weekdayName = weekdayName,
        hijriDay = hijriDay,
        hijriMonthName = hijriMonthName,
        hijriYear = hijriYear,
        hijriDateLabel = hijriDateLabel,
        locationLabel = locationLabel,
        latitude = latitude,
        longitude = longitude,
        methodId = methodId,
        methodName = methodName,
        schoolId = schoolId,
        hijriAdjustmentDays = hijriAdjustmentDays,
        timezone = timezone,
        fajrBase = fajrBase,
        sunriseBase = sunriseBase,
        dhuhrBase = dhuhrBase,
        asrBase = asrBase,
        maghribBase = maghribBase,
        ishaBase = ishaBase,
        sourceName = source.name,
        fetchedAtMillis = fetchedAtMillis,
        schemaVersion = 2,
        imsakBase = imsakBase.ifBlank { subtractMinutesFromTimeString(fajrBase, 10) }
    )

    private fun PrayerScheduleCacheEntity.toDomain(
        sourceOverride: PrayerDataSource,
        isFromPreviousDate: Boolean
    ) = DailyPrayerSchedule(
        dateKey = dateKey,
        gregorianDateLabel = gregorianDateLabel,
        weekdayName = weekdayName,
        hijriDay = hijriDay,
        hijriMonthName = hijriMonthName,
        hijriYear = hijriYear,
        hijriDateLabel = hijriDateLabel,
        locationLabel = locationLabel,
        latitude = latitude,
        longitude = longitude,
        methodId = methodId,
        methodName = methodName,
        schoolId = schoolId,
        timezone = timezone,
        imsakBase = imsakBase.ifBlank { subtractMinutesFromTimeString(fajrBase, 10) },
        fajrBase = fajrBase,
        sunriseBase = sunriseBase,
        dhuhrBase = dhuhrBase,
        asrBase = asrBase,
        maghribBase = maghribBase,
        ishaBase = ishaBase,
        source = sourceOverride,
        fetchedAtMillis = fetchedAtMillis,
        isFromPreviousDateCache = isFromPreviousDate
    )
}
