package com.example.data.repository

import com.example.core.model.AnalyticsChartPoint
import com.example.core.model.AyahItem
import com.example.core.model.CalendarDaySummary
import com.example.core.model.DailyWorshipDetail
import com.example.core.model.PeriodComparisonSummary
import com.example.core.model.PersonalTargetProgressRecord
import com.example.core.model.PersonalWorshipTarget
import com.example.core.model.QuranDailyReadSummary
import com.example.core.model.ReadingHistoryItem
import com.example.core.model.SurahInfo
import com.example.core.model.TargetLinkedSource
import com.example.core.model.TargetPeriod
import com.example.core.model.TargetUnit
import com.example.core.model.WorshipActivityFeedItem
import com.example.core.model.WorshipAnalyticsSummary
import com.example.core.model.WorshipCategory
import com.example.core.model.WorshipChecklistEntry
import com.example.core.model.WorshipItemType
import com.example.core.util.DateTimeHelper
import com.example.data.local.DailyWorshipLogEntity
import com.example.data.local.IbadahDao
import com.example.data.local.PersonalWorshipTargetEntity
import com.example.data.local.QuranDao
import com.example.data.local.WorshipChecklistEntryEntity
import com.example.data.local.WorshipQuranReadAyahEntity
import com.example.data.local.WorshipTargetLogEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class WorshipTrackerRepository(
    private val ibadahDao: IbadahDao,
    private val quranDao: QuranDao
) {
    private val checklistMutex = Mutex()
    private val targetMutex = Mutex()
    private val quranSyncMutex = Mutex()

    fun observeDailyDetail(
        dateKey: String,
        hijriAdjustmentDays: Int = 0
    ): Flow<DailyWorshipDetail> {
        val parsedDate = parseDateKeyOrNow(dateKey)
        val dateBanner = DateTimeHelper.currentDateBannerInfo(
            now = parsedDate,
            hijriAdjustmentDays = hijriAdjustmentDays
        )
        val periodKeys = listOf(
            dateKey,
            weeklyKey(parsedDate),
            monthlyKey(parsedDate)
        )

        val coreFlow = combine(
            ibadahDao.observeChecklistForDate(dateKey),
            ibadahDao.observeQuranReadAyahsForDate(dateKey),
            ibadahDao.observeDailyWorshipLog(dateKey),
            quranDao.observeLatestReadingHistory()
        ) { checklistEntities, quranAyahs, dailyLog, latestHistory ->
            QuadData(checklistEntities, quranAyahs, dailyLog, latestHistory?.toDomain())
        }

        return combine(
            coreFlow,
            observeTargetProgressForDate(parsedDate)
        ) { quad, targetProgressList ->
            val savedByItemId = quad.checklistEntities
                .mapNotNull { it.toDomain() }
                .associateBy { it.itemType.id }

            // Strictly default every item to NOT completed unless explicitly saved by the user.
            val fullChecklist = WorshipItemType.entries.map { type ->
                savedByItemId[type.id] ?: WorshipChecklistEntry(
                    dateKey = dateKey,
                    itemType = type,
                    isCompleted = false,
                    completedAt = 0L,
                    note = ""
                )
            }

            val quranSummary = buildQuranDailySummary(
                dateKey = dateKey,
                ayahRows = quad.quranAyahs,
                fallbackHistory = quad.latestHistory
            )

            val recentFeed = buildActivityFeed(
                checklist = fullChecklist,
                quranSummary = quranSummary,
                dailyLog = quad.dailyLog,
                targetProgressList = targetProgressList
            )

            DailyWorshipDetail(
                dateKey = dateKey,
                gregorianDate = dateBanner.gregorianDate,
                hijriDate = dateBanner.hijriDate,
                checklist = fullChecklist,
                quranSummary = quranSummary,
                tasbihCount = quad.dailyLog?.tasbihTotalCount ?: 0,
                morningDzikirDone = quad.dailyLog?.morningDzikirDone ?: false,
                eveningDzikirDone = quad.dailyLog?.eveningDzikirDone ?: false,
                activeTargetsCompleted = targetProgressList.count { it.isCompleted },
                activeTargetsTotal = targetProgressList.size,
                recentActivities = recentFeed
            )
        }
    }

    fun observeTargetProgressForDate(referenceDate: Date = Date()): Flow<List<PersonalTargetProgressRecord>> {
        val dKey = localDateKey(referenceDate)
        val wKey = weeklyKey(referenceDate)
        val mKey = monthlyKey(referenceDate)
        val (weekStart, weekEnd) = weekRangeKeys(referenceDate)
        val (monthStart, monthEnd) = monthRangeKeys(referenceDate)

        val logsAndQuranFlow = combine(
            ibadahDao.observePersonalTargets(),
            ibadahDao.observeTargetLogsForPeriods(listOf(dKey, wKey, mKey)),
            ibadahDao.observeQuranReadAyahsInRange(
                minOf(dKey, weekStart, monthStart),
                maxOf(dKey, weekEnd, monthEnd)
            ),
            ibadahDao.observeAllDailyWorshipLogs()
        ) { targets, targetLogs, quranRows, dailyLogs ->
            val logMap = targetLogs.associateBy { it.id }
            val dailyLogMap = dailyLogs.associateBy { it.dateKey }

            targets.map { entity ->
                val target = entity.toDomain()
                val periodKey = when (target.period) {
                    TargetPeriod.DAILY -> dKey
                    TargetPeriod.WEEKLY -> wKey
                    TargetPeriod.MONTHLY -> mKey
                }
                val (rangeStart, rangeEnd) = when (target.period) {
                    TargetPeriod.DAILY -> dKey to dKey
                    TargetPeriod.WEEKLY -> weekStart to weekEnd
                    TargetPeriod.MONTHLY -> monthStart to monthEnd
                }

                val savedLog = logMap[targetLogId(target.id, periodKey)]
                val resolvedValue = when (target.linkedSource) {
                    TargetLinkedSource.MANUAL -> savedLog?.currentValue ?: 0
                    TargetLinkedSource.QURAN_PAGES -> quranRows
                        .asSequence()
                        .filter { it.dateKey in rangeStart..rangeEnd && it.mushafPage > 0 }
                        .map { it.mushafPage }
                        .distinct()
                        .count()
                    TargetLinkedSource.QURAN_AYAHS -> quranRows
                        .count { it.dateKey in rangeStart..rangeEnd }
                    TargetLinkedSource.QURAN_JUZ -> {
                        val distinctPages = quranRows
                            .asSequence()
                            .filter { it.dateKey in rangeStart..rangeEnd && it.mushafPage > 0 }
                            .map { it.mushafPage }
                            .distinct()
                            .count()
                        // 1 Juz ~ 20 Mushaf pages; only counts whole juz reached (0 if <20 pages)
                        distinctPages / 20
                    }
                    TargetLinkedSource.DZIKIR_COUNT -> dailyLogMap.values
                        .asSequence()
                        .filter { it.dateKey in rangeStart..rangeEnd }
                        .sumOf { it.tasbihTotalCount }
                }

                PersonalTargetProgressRecord(
                    target = target,
                    periodKey = periodKey,
                    currentValue = resolvedValue.coerceAtLeast(0),
                    isCompleted = resolvedValue >= target.targetValue,
                    updatedAt = savedLog?.updatedAt ?: target.updatedAt
                )
            }
        }

        return logsAndQuranFlow
    }

    fun observeMonthCalendar(year: Int, monthOneBased: Int): Flow<List<CalendarDaySummary>> {
        val safeMonth = monthOneBased.coerceIn(1, 12)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, safeMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val startKey = String.format(Locale.US, "%04d-%02d-01", year, safeMonth)
        val endKey = String.format(Locale.US, "%04d-%02d-%02d", year, safeMonth, daysInMonth)

        return combine(
            ibadahDao.observeChecklistInRange(startKey, endKey),
            ibadahDao.observeQuranReadAyahsInRange(startKey, endKey),
            ibadahDao.observeAllDailyWorshipLogs()
        ) { checklistRows, quranRows, dailyLogs ->
            val checklistByDate = checklistRows.groupBy { it.dateKey }
            val quranByDate = quranRows.groupBy { it.dateKey }
            val dzikirByDate = dailyLogs.associateBy { it.dateKey }

            (1..daysInMonth).map { day ->
                val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, safeMonth, day)
                val entries = checklistByDate[dateKey].orEmpty().filter { it.isCompleted }
                val wajibDone = entries.count { it.category == WorshipCategory.WAJIB.name }
                val fastingDone = entries.any { it.itemId == WorshipItemType.PUASA_SUNAH.id }
                val quranCount = quranByDate[dateKey]?.size ?: 0
                val tasbihCount = dzikirByDate[dateKey]?.tasbihTotalCount ?: 0

                CalendarDaySummary(
                    dateKey = dateKey,
                    dayOfMonth = day,
                    completedCount = entries.size,
                    wajibDoneCount = wajibDone,
                    quranAyahsRead = quranCount,
                    tasbihCount = tasbihCount,
                    fastingDone = fastingDone
                )
            }
        }
    }

    fun observeAnalyticsSummary(todayDate: Date = Date()): Flow<WorshipAnalyticsSummary> {
        val last7Keys = lastNDaysKeys(7, todayDate)
        val prev7Keys = lastNDaysKeys(7, shiftDays(todayDate, -7))

        val (curMonthStart, curMonthEnd) = monthRangeKeys(todayDate)
        val prevMonthDate = Calendar.getInstance().apply {
            time = todayDate
            add(Calendar.MONTH, -1)
        }.time
        val (prevMonthStart, prevMonthEnd) = monthRangeKeys(prevMonthDate)

        return combine(
            ibadahDao.observeAllChecklistEntries(),
            ibadahDao.observeAllQuranReadAyahs(),
            ibadahDao.observeAllDailyWorshipLogs(),
            observeTargetProgressForDate(todayDate)
        ) { allChecklist, allQuranAyahs, allDailyLogs, currentTargets ->
            val completedByDate = allChecklist
                .filter { it.isCompleted }
                .groupBy { it.dateKey }
            val quranByDate = allQuranAyahs.groupBy { it.dateKey }
            val dailyLogByDate = allDailyLogs.associateBy { it.dateKey }

            val totalItemsPerDay = WorshipItemType.entries.size.coerceAtLeast(1)

            val weeklyPoints = last7Keys.map { key ->
                val doneCount = completedByDate[key]?.size ?: 0
                val quranCount = quranByDate[key]?.size ?: 0
                val dzikirCount = dailyLogByDate[key]?.tasbihTotalCount ?: 0
                AnalyticsChartPoint(
                    key = key,
                    label = shortDayLabel(key),
                    completedItems = doneCount,
                    completionPercent = ((doneCount.toFloat() / totalItemsPerDay) * 100f).toInt().coerceIn(0, 100),
                    quranAyahs = quranCount,
                    dzikirCount = dzikirCount
                )
            }

            // Monthly 4-week buckets for current month
            val monthlyCal = Calendar.getInstance().apply { time = todayDate }
            val year = monthlyCal.get(Calendar.YEAR)
            val month = monthlyCal.get(Calendar.MONTH) + 1
            val daysInMonth = monthlyCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val bucketRanges = listOf(1..7, 8..14, 15..21, 22..daysInMonth)
            val monthlyBucketPoints = bucketRanges.mapIndexed { idx, dayRange ->
                val keysInBucket = dayRange.map { d ->
                    String.format(Locale.US, "%04d-%02d-%02d", year, month, d)
                }
                val doneSum = keysInBucket.sumOf { completedByDate[it]?.size ?: 0 }
                val possibleSum = (keysInBucket.size * totalItemsPerDay).coerceAtLeast(1)
                val quranSum = keysInBucket.sumOf { quranByDate[it]?.size ?: 0 }
                val dzikirSum = keysInBucket.sumOf { dailyLogByDate[it]?.tasbihTotalCount ?: 0 }
                AnalyticsChartPoint(
                    key = "W${idx + 1}",
                    label = "Mgg ${idx + 1}",
                    completedItems = doneSum,
                    completionPercent = ((doneSum.toFloat() / possibleSum) * 100f).toInt().coerceIn(0, 100),
                    quranAyahs = quranSum,
                    dzikirCount = dzikirSum
                )
            }

            val curWeekDone = last7Keys.sumOf { completedByDate[it]?.size ?: 0 }
            val prevWeekDone = prev7Keys.sumOf { completedByDate[it]?.size ?: 0 }
            val weekDenom = (7 * totalItemsPerDay).toFloat()

            val curMonthKeys = datesBetween(curMonthStart, curMonthEnd)
            val prevMonthKeys = datesBetween(prevMonthStart, prevMonthEnd)
            val curMonthDone = curMonthKeys.sumOf { completedByDate[it]?.size ?: 0 }
            val prevMonthDone = prevMonthKeys.sumOf { completedByDate[it]?.size ?: 0 }

            val allCompletedChecklist = allChecklist.filter { it.isCompleted }
            val totalWajib = allCompletedChecklist.count { it.category == WorshipCategory.WAJIB.name }
            val totalFasting = allCompletedChecklist.count { it.itemId == WorshipItemType.PUASA_SUNAH.id }
            val distinctQuranPagesTotal = allQuranAyahs
                .filter { it.mushafPage > 0 }
                .map { "${it.dateKey}:${it.mushafPage}" }
                .distinct()
                .size
            val totalDzikir = allDailyLogs.sumOf { it.tasbihTotalCount }

            WorshipAnalyticsSummary(
                weeklyPoints = weeklyPoints,
                monthlyBucketPoints = monthlyBucketPoints,
                weeklyComparison = PeriodComparisonSummary(
                    currentLabel = "7 Hari Terakhir",
                    previousLabel = "7 Hari Sebelumnya",
                    currentCompletionPercent = ((curWeekDone / weekDenom) * 100f).toInt().coerceIn(0, 100),
                    previousCompletionPercent = ((prevWeekDone / weekDenom) * 100f).toInt().coerceIn(0, 100),
                    currentActivitiesCount = curWeekDone,
                    previousActivitiesCount = prevWeekDone
                ),
                monthlyComparison = PeriodComparisonSummary(
                    currentLabel = "Bulan Ini",
                    previousLabel = "Bulan Lalu",
                    currentCompletionPercent = ((curMonthDone.toFloat() / (curMonthKeys.size * totalItemsPerDay).coerceAtLeast(1)) * 100f)
                        .toInt().coerceIn(0, 100),
                    previousCompletionPercent = ((prevMonthDone.toFloat() / (prevMonthKeys.size * totalItemsPerDay).coerceAtLeast(1)) * 100f)
                        .toInt().coerceIn(0, 100),
                    currentActivitiesCount = curMonthDone,
                    previousActivitiesCount = prevMonthDone
                ),
                totalRecordedActivities = allCompletedChecklist.size + allQuranAyahs.size + allDailyLogs.count { it.tasbihTotalCount > 0 },
                totalWajibCompleted = totalWajib,
                totalTilawahAyahs = allQuranAyahs.size,
                totalTilawahPages = distinctQuranPagesTotal,
                totalDzikirCount = totalDzikir,
                totalFastingDays = totalFasting,
                targetsAchievedCount = currentTargets.count { it.isCompleted },
                activeTargetsCount = currentTargets.size
            )
        }
    }

    suspend fun setChecklistCompleted(
        dateKey: String,
        itemType: WorshipItemType,
        completed: Boolean,
        note: String = "",
        now: Date = Date()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        checklistMutex.withLock {
            runCatching {
                val id = checklistEntryId(dateKey, itemType)
                val existing = ibadahDao.getChecklistEntryByIdOnce(id)
                val finalNote = if (note.isNotBlank()) note.trim() else existing?.note.orEmpty()
                ibadahDao.upsertChecklistEntry(
                    WorshipChecklistEntryEntity(
                        id = id,
                        dateKey = dateKey,
                        itemId = itemType.id,
                        category = itemType.category.name,
                        isCompleted = completed,
                        completedAt = if (completed) now.time else 0L,
                        note = if (completed) finalNote else ""
                    )
                )

                // Keep legacy daily_worship_logs in sync when user toggles Zikir Pagi/Petang
                if (itemType == WorshipItemType.ZIKIR_PAGI || itemType == WorshipItemType.ZIKIR_PETANG) {
                    val daily = ibadahDao.getDailyWorshipLogOnce(dateKey)
                    ibadahDao.upsertDailyWorshipLog(
                        DailyWorshipLogEntity(
                            dateKey = dateKey,
                            tasbihTotalCount = daily?.tasbihTotalCount ?: 0,
                            tasbihSessionCount = daily?.tasbihSessionCount ?: 0,
                            morningDzikirDone = if (itemType == WorshipItemType.ZIKIR_PAGI) completed else (daily?.morningDzikirDone ?: false),
                            eveningDzikirDone = if (itemType == WorshipItemType.ZIKIR_PETANG) completed else (daily?.eveningDzikirDone ?: false),
                            afterPrayerDzikirCount = daily?.afterPrayerDzikirCount ?: 0,
                            updatedAt = now.time
                        )
                    )
                }
            }
        }
    }

    suspend fun createPersonalTarget(
        title: String,
        description: String,
        period: TargetPeriod,
        unit: TargetUnit,
        targetValue: Int,
        linkedSource: TargetLinkedSource,
        now: Date = Date()
    ): Result<Long> = withContext(Dispatchers.IO) {
        targetMutex.withLock {
            runCatching {
                val cleanTitle = title.trim()
                require(cleanTitle.isNotEmpty()) { "Judul target tidak boleh kosong" }
                val safeTarget = targetValue.coerceIn(1, 100_000)
                val id = ibadahDao.insertPersonalTarget(
                    PersonalWorshipTargetEntity(
                        title = cleanTitle,
                        description = description.trim(),
                        period = period.storageValue,
                        unit = unit.storageValue,
                        targetValue = safeTarget,
                        linkedSource = linkedSource.storageValue,
                        createdAt = now.time,
                        updatedAt = now.time
                    )
                )
                id
            }
        }
    }

    suspend fun updatePersonalTarget(
        target: PersonalWorshipTarget,
        now: Date = Date()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        targetMutex.withLock {
            runCatching {
                val cleanTitle = target.title.trim()
                require(cleanTitle.isNotEmpty()) { "Judul target tidak boleh kosong" }
                val safeTarget = target.targetValue.coerceIn(1, 100_000)
                ibadahDao.insertPersonalTarget(
                    PersonalWorshipTargetEntity(
                        id = target.id,
                        title = cleanTitle,
                        description = target.description.trim(),
                        period = target.period.storageValue,
                        unit = target.unit.storageValue,
                        targetValue = safeTarget,
                        linkedSource = target.linkedSource.storageValue,
                        createdAt = if (target.createdAt > 0L) target.createdAt else now.time,
                        updatedAt = now.time
                    )
                )
                Unit
            }
        }
    }

    suspend fun deletePersonalTarget(targetId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        targetMutex.withLock {
            runCatching {
                ibadahDao.deleteTargetLogsByTargetId(targetId)
                ibadahDao.deletePersonalTarget(targetId)
            }
        }
    }

    suspend fun adjustTargetProgress(
        target: PersonalWorshipTarget,
        delta: Int,
        referenceDate: Date = Date(),
        now: Date = Date()
    ): Result<Int> = withContext(Dispatchers.IO) {
        targetMutex.withLock {
            runCatching {
                val pKey = periodKeyFor(target.period, referenceDate)
                val logId = targetLogId(target.id, pKey)
                val existing = ibadahDao.getTargetLogByIdOnce(logId)
                val nextValue = ((existing?.currentValue ?: 0) + delta).coerceIn(0, 1_000_000)
                ibadahDao.upsertTargetLog(
                    WorshipTargetLogEntity(
                        id = logId,
                        targetId = target.id,
                        periodKey = pKey,
                        currentValue = nextValue,
                        targetValueSnapshot = target.targetValue,
                        isCompleted = nextValue >= target.targetValue,
                        updatedAt = now.time
                    )
                )
                nextValue
            }
        }
    }

    suspend fun setTargetProgress(
        target: PersonalWorshipTarget,
        newValue: Int,
        referenceDate: Date = Date(),
        now: Date = Date()
    ): Result<Int> = withContext(Dispatchers.IO) {
        targetMutex.withLock {
            runCatching {
                val pKey = periodKeyFor(target.period, referenceDate)
                val logId = targetLogId(target.id, pKey)
                val safeValue = newValue.coerceIn(0, 1_000_000)
                ibadahDao.upsertTargetLog(
                    WorshipTargetLogEntity(
                        id = logId,
                        targetId = target.id,
                        periodKey = pKey,
                        currentValue = safeValue,
                        targetValueSnapshot = target.targetValue,
                        isCompleted = safeValue >= target.targetValue,
                        updatedAt = now.time
                    )
                )
                safeValue
            }
        }
    }

    /**
     * Records distinct ayahs viewed/read in Al-Qur'an, deduplicated per local date + surah + ayah
     * via OnConflictStrategy.IGNORE, and syncs Tilawah targets with real page/ayah counts.
     */
    suspend fun recordQuranAyahsRead(
        surah: SurahInfo,
        ayahs: List<AyahItem>,
        now: Date = Date()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (ayahs.isEmpty()) return@withContext Result.success(Unit)
        quranSyncMutex.withLock {
            runCatching {
                val dateKey = localDateKey(now)
                val timestamp = now.time
                val entities = ayahs.map { ayah ->
                    WorshipQuranReadAyahEntity(
                        id = quranReadId(dateKey, surah.number, ayah.ayahNumber),
                        dateKey = dateKey,
                        surahNumber = surah.number,
                        surahNameLatin = surah.nameLatin,
                        ayahNumber = ayah.ayahNumber,
                        mushafPage = ayah.page,
                        recordedAt = timestamp
                    )
                }
                ibadahDao.insertQuranReadAyahsIgnore(entities)

                // Sync persisted period log snapshots for Quran-linked Personal Targets
                syncQuranLinkedTargetsLocked(now)
            }
        }
    }

    private suspend fun syncQuranLinkedTargetsLocked(referenceDate: Date) {
        val targets = ibadahDao.getPersonalTargetsOnce().map { it.toDomain() }
            .filter {
                it.linkedSource == TargetLinkedSource.QURAN_PAGES ||
                    it.linkedSource == TargetLinkedSource.QURAN_AYAHS ||
                    it.linkedSource == TargetLinkedSource.QURAN_JUZ
            }
        if (targets.isEmpty()) return

        val (monthStart, monthEnd) = monthRangeKeys(referenceDate)
        val (weekStart, weekEnd) = weekRangeKeys(referenceDate)
        val dKey = localDateKey(referenceDate)
        val allRows = ibadahDao.getQuranReadAyahsInRangeOnce(
            minOf(dKey, weekStart, monthStart),
            maxOf(dKey, weekEnd, monthEnd)
        )

        targets.forEach { target ->
            val periodKey = periodKeyFor(target.period, referenceDate)
            val (rangeStart, rangeEnd) = when (target.period) {
                TargetPeriod.DAILY -> dKey to dKey
                TargetPeriod.WEEKLY -> weekStart to weekEnd
                TargetPeriod.MONTHLY -> monthStart to monthEnd
            }
            val value = when (target.linkedSource) {
                TargetLinkedSource.QURAN_PAGES -> allRows
                    .asSequence()
                    .filter { it.dateKey in rangeStart..rangeEnd && it.mushafPage > 0 }
                    .map { it.mushafPage }
                    .distinct()
                    .count()
                TargetLinkedSource.QURAN_AYAHS -> allRows
                    .count { it.dateKey in rangeStart..rangeEnd }
                TargetLinkedSource.QURAN_JUZ -> {
                    val pages = allRows
                        .asSequence()
                        .filter { it.dateKey in rangeStart..rangeEnd && it.mushafPage > 0 }
                        .map { it.mushafPage }
                        .distinct()
                        .count()
                    pages / 20
                }
                else -> 0
            }

            ibadahDao.upsertTargetLog(
                WorshipTargetLogEntity(
                    id = targetLogId(target.id, periodKey),
                    targetId = target.id,
                    periodKey = periodKey,
                    currentValue = value,
                    targetValueSnapshot = target.targetValue,
                    isCompleted = value >= target.targetValue,
                    updatedAt = referenceDate.time
                )
            )
        }
    }

    private fun buildQuranDailySummary(
        dateKey: String,
        ayahRows: List<WorshipQuranReadAyahEntity>,
        fallbackHistory: ReadingHistoryItem?
    ): QuranDailyReadSummary {
        val latestForDay = ayahRows.maxByOrNull { it.recordedAt }
        val distinctPages = ayahRows
            .asSequence()
            .filter { it.mushafPage > 0 }
            .map { it.mushafPage }
            .distinct()
            .count()

        val lastSurahNum = latestForDay?.surahNumber ?: fallbackHistory?.surahNumber
        val lastSurahName = latestForDay?.surahNameLatin ?: fallbackHistory?.surahNameLatin
        val lastAyahNum = latestForDay?.ayahNumber ?: fallbackHistory?.ayahNumber

        return QuranDailyReadSummary(
            dateKey = dateKey,
            distinctAyahsRead = ayahRows.size,
            distinctPagesRead = distinctPages,
            estimatedJuzCompleted = distinctPages / 20,
            lastSurahNumber = lastSurahNum,
            lastSurahName = lastSurahName,
            lastAyahNumber = lastAyahNum,
            updatedAt = latestForDay?.recordedAt ?: 0L
        )
    }

    private fun buildActivityFeed(
        checklist: List<WorshipChecklistEntry>,
        quranSummary: QuranDailyReadSummary,
        dailyLog: DailyWorshipLogEntity?,
        targetProgressList: List<PersonalTargetProgressRecord>
    ): List<WorshipActivityFeedItem> {
        val feed = mutableListOf<WorshipActivityFeedItem>()

        checklist.filter { it.isCompleted }.forEach { entry ->
            val notePart = if (entry.note.isNotBlank()) " (${entry.note})" else ""
            feed.add(
                WorshipActivityFeedItem(
                    id = "chk_${entry.dateKey}_${entry.itemType.id}",
                    title = "${entry.itemType.title}$notePart",
                    subtitle = if (entry.itemType.category == WorshipCategory.WAJIB) {
                        "Ibadah wajib tercatat selesai"
                    } else {
                        "Amalan sunah tercatat selesai"
                    },
                    categoryLabel = entry.itemType.category.displayName,
                    timestamp = entry.completedAt
                )
            )
        }

        if (quranSummary.distinctAyahsRead > 0) {
            val surahLabel = quranSummary.lastSurahName ?: "Al-Qur'an"
            val ayahLabel = quranSummary.lastAyahNumber ?: 1
            val pageText = if (quranSummary.distinctPagesRead > 0) {
                " • ${quranSummary.distinctPagesRead} halaman"
            } else {
                ""
            }
            feed.add(
                WorshipActivityFeedItem(
                    id = "quran_${quranSummary.dateKey}",
                    title = "Tilawah $surahLabel : Ayat $ayahLabel",
                    subtitle = "${quranSummary.distinctAyahsRead} ayat dibaca hari ini$pageText",
                    categoryLabel = "Al-Qur'an",
                    timestamp = quranSummary.updatedAt
                )
            )
        }

        if ((dailyLog?.tasbihTotalCount ?: 0) > 0) {
            feed.add(
                WorshipActivityFeedItem(
                    id = "tasbih_${quranSummary.dateKey}",
                    title = "Tasbih & Dzikir (${dailyLog?.tasbihTotalCount ?: 0}x)",
                    subtitle = "Tercatat otomatis dari sesi Tasbih Digital",
                    categoryLabel = "Dzikir",
                    timestamp = dailyLog?.updatedAt ?: 0L
                )
            )
        }

        targetProgressList.filter { it.currentValue > 0 }.forEach { record ->
            feed.add(
                WorshipActivityFeedItem(
                    id = "target_${record.target.id}_${record.periodKey}",
                    title = record.target.title,
                    subtitle = "${record.currentValue}/${record.target.targetValue} ${record.target.unit.displayLabel} (${record.target.period.displayName})",
                    categoryLabel = if (record.isCompleted) "Target Tercapai" else "Progres Target",
                    timestamp = record.updatedAt
                )
            )
        }

        return feed.sortedByDescending { it.timestamp }
    }

    private data class QuadData(
        val checklistEntities: List<WorshipChecklistEntryEntity>,
        val quranAyahs: List<WorshipQuranReadAyahEntity>,
        val dailyLog: DailyWorshipLogEntity?,
        val latestHistory: ReadingHistoryItem?
    )

    companion object {
        fun checklistEntryId(dateKey: String, itemType: WorshipItemType): String =
            "$dateKey:${itemType.id}"

        fun targetLogId(targetId: Long, periodKey: String): String =
            "$targetId:$periodKey"

        fun quranReadId(dateKey: String, surahNumber: Int, ayahNumber: Int): String =
            "$dateKey:$surahNumber:$ayahNumber"

        fun localDateKey(date: Date = Date()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
                Calendar.getInstance().apply { time = date }.time
            )

        fun monthlyKey(date: Date = Date()): String =
            SimpleDateFormat("yyyy-MM", Locale.US).format(
                Calendar.getInstance().apply { time = date }.time
            )

        fun weeklyKey(date: Date = Date()): String {
            val (mondayKey, _) = weekRangeKeys(date)
            return "W:$mondayKey"
        }

        fun periodKeyFor(period: TargetPeriod, date: Date = Date()): String = when (period) {
            TargetPeriod.DAILY -> localDateKey(date)
            TargetPeriod.WEEKLY -> weeklyKey(date)
            TargetPeriod.MONTHLY -> monthlyKey(date)
        }

        fun weekRangeKeys(date: Date = Date()): Pair<String, String> {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance().apply {
                time = date
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val daysFromMonday = when (dow) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday)
            val mondayKey = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 6)
            val sundayKey = fmt.format(cal.time)
            return mondayKey to sundayKey
        }

        fun monthRangeKeys(date: Date = Date()): Pair<String, String> {
            val cal = Calendar.getInstance().apply { time = date }
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH) + 1
            val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val start = String.format(Locale.US, "%04d-%02d-01", year, month)
            val end = String.format(Locale.US, "%04d-%02d-%02d", year, month, days)
            return start to end
        }

        fun parseDateKeyOrNow(dateKey: String): Date {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = runCatching { fmt.parse(dateKey) }.getOrNull() ?: return Date()
            return Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.time
        }

        fun lastNDaysKeys(days: Int, endDate: Date = Date()): List<String> {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val result = mutableListOf<String>()
            val cal = Calendar.getInstance().apply {
                time = endDate
                add(Calendar.DAY_OF_YEAR, -(days - 1))
            }
            repeat(days) {
                result.add(fmt.format(cal.time))
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return result
        }

        fun shiftDays(date: Date, deltaDays: Int): Date =
            Calendar.getInstance().apply {
                time = date
                add(Calendar.DAY_OF_YEAR, deltaDays)
            }.time

        private fun datesBetween(startKey: String, endKey: String): List<String> {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val start = parseDateKeyOrNow(startKey)
            val end = parseDateKeyOrNow(endKey)
            if (start.after(end)) return listOf(startKey)
            val result = mutableListOf<String>()
            val cal = Calendar.getInstance().apply { time = start }
            while (!cal.time.after(end) && result.size <= 31) {
                result.add(fmt.format(cal.time))
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return result
        }

        private fun shortDayLabel(dateKey: String): String {
            val date = parseDateKeyOrNow(dateKey)
            return SimpleDateFormat("EEE", Locale.forLanguageTag("id-ID"))
                .format(date)
                .replaceFirstChar { it.uppercaseChar() }
                .take(3)
        }
    }
}
