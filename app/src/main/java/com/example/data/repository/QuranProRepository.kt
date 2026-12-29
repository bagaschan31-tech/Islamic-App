package com.example.data.repository

import com.example.core.model.KhatamDailyLog
import com.example.core.model.KhatamPlan
import com.example.core.model.KhatamPlanStatus
import com.example.core.model.KhatamPlanType
import com.example.core.model.MemorizationProgressItem
import com.example.core.model.MemorizationStatus
import com.example.core.model.QuranMushafStructure
import com.example.core.model.SurahInfo
import com.example.core.model.WorshipItemType
import com.example.data.local.KhatamDailyLogEntity
import com.example.data.local.KhatamPlanEntity
import com.example.data.local.MemorizationProgressEntity
import com.example.data.local.QuranDao
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class TodayKhatamRecommendation(
    val dateKey: String,
    val targetStartPage: Int,
    val targetEndPage: Int,
    val rangeLabel: String,
    val recommendedSurahNumber: Int,
    val pagesTargetToday: Int,
    val alreadyCompletedToday: Boolean
)

class QuranProRepository(
    private val quranDao: QuranDao,
    private val worshipTrackerRepository: WorshipTrackerRepository
) {
    private val memorizationMutex = Mutex()
    private val khatamMutex = Mutex()

    // --- Mode Hafalan (Memorization) ---

    fun observeAllMemorizationProgress(): Flow<List<MemorizationProgressItem>> =
        quranDao.observeMemorizationProgress().map { list -> list.map { it.toDomain() } }

    fun observeSurahMemorization(surahNumber: Int): Flow<List<MemorizationProgressItem>> =
        quranDao.observeMemorizationForSurah(surahNumber).map { list -> list.map { it.toDomain() } }

    suspend fun saveMemorizationProgress(
        surah: SurahInfo,
        startAyah: Int,
        endAyah: Int,
        status: MemorizationStatus,
        notes: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Result<MemorizationProgressItem> = withContext(Dispatchers.IO) {
        memorizationMutex.withLock {
            runCatching {
                val maxAyah = surah.versesCount.coerceAtLeast(1)
                val safeStart = startAyah.coerceIn(1, maxAyah)
                val safeEnd = endAyah.coerceIn(safeStart, maxAyah)
                val id = memorizationId(surah.number, safeStart, safeEnd)
                val entity = MemorizationProgressEntity(
                    id = id,
                    surahNumber = surah.number,
                    surahNameLatin = surah.nameLatin,
                    startAyah = safeStart,
                    endAyah = safeEnd,
                    status = status.key,
                    notes = notes.trim(),
                    updatedAt = nowMillis
                )
                quranDao.upsertMemorizationProgress(entity)
                entity.toDomain()
            }
        }
    }

    suspend fun updateMemorizationStatus(
        item: MemorizationProgressItem,
        newStatus: MemorizationStatus,
        notes: String = item.notes,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        memorizationMutex.withLock {
            runCatching {
                quranDao.upsertMemorizationProgress(
                    MemorizationProgressEntity(
                        id = item.id,
                        surahNumber = item.surahNumber,
                        surahNameLatin = item.surahNameLatin,
                        startAyah = item.startAyah,
                        endAyah = item.endAyah,
                        status = newStatus.key,
                        notes = notes.trim(),
                        updatedAt = nowMillis
                    )
                )
                Unit
            }
        }
    }

    suspend fun deleteMemorizationProgress(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        memorizationMutex.withLock {
            runCatching {
                quranDao.deleteMemorizationProgress(id)
            }
        }
    }

    // --- Rencana Khatam Al-Qur'an ---

    fun observeActiveKhatamPlan(): Flow<KhatamPlan?> =
        quranDao.observeActiveKhatamPlan().map { it?.toDomain() }

    fun observeKhatamDailyLogs(): Flow<List<KhatamDailyLog>> =
        quranDao.observeKhatamDailyLogs().map { list -> list.map { it.toDomain() } }

    suspend fun createOrUpdateKhatamPlan(
        planType: KhatamPlanType,
        customDays: Int = planType.defaultDays,
        startDateKey: String = WorshipTrackerRepository.localDateKey(),
        title: String = planType.title,
        resetCompletedPages: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<KhatamPlan> = withContext(Dispatchers.IO) {
        khatamMutex.withLock {
            runCatching {
                val safeDays = when (planType) {
                    KhatamPlanType.KHATAM_30 -> 30
                    KhatamPlanType.KHATAM_60 -> 60
                    KhatamPlanType.KHATAM_90 -> 90
                    KhatamPlanType.CUSTOM -> customDays.coerceIn(7, 365)
                }
                val existing = quranDao.getActiveKhatamPlanOnce()
                val preservedPages = if (resetCompletedPages) 0 else (existing?.completedPages ?: 0)
                    .coerceIn(0, QuranMushafStructure.TOTAL_MADANI_PAGES)
                val finalStatus = if (preservedPages >= QuranMushafStructure.TOTAL_MADANI_PAGES) {
                    KhatamPlanStatus.COMPLETED
                } else {
                    KhatamPlanStatus.ACTIVE
                }
                val entity = KhatamPlanEntity(
                    id = 1L,
                    title = title.trim().ifBlank { planType.title },
                    planType = planType.key,
                    totalDays = safeDays,
                    startDateKey = startDateKey.ifBlank { WorshipTrackerRepository.localDateKey() },
                    totalPages = QuranMushafStructure.TOTAL_MADANI_PAGES,
                    totalAyahs = QuranMushafStructure.TOTAL_AYAHS,
                    completedPages = preservedPages,
                    status = finalStatus.key,
                    updatedAt = nowMillis
                )
                if (resetCompletedPages) {
                    quranDao.deleteAllKhatamDailyLogs()
                }
                quranDao.upsertKhatamPlan(entity)
                entity.toDomain()
            }
        }
    }

    suspend fun setKhatamPlanStatus(
        status: KhatamPlanStatus,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        khatamMutex.withLock {
            runCatching {
                val existing = quranDao.getActiveKhatamPlanOnce()
                    ?: error("Belum ada rencana khatam aktif")
                quranDao.upsertKhatamPlan(
                    existing.copy(status = status.key, updatedAt = nowMillis)
                )
                Unit
            }
        }
    }

    suspend fun deleteKhatamPlan(): Result<Unit> = withContext(Dispatchers.IO) {
        khatamMutex.withLock {
            runCatching {
                quranDao.deleteAllKhatamDailyLogs()
                quranDao.deleteKhatamPlan()
            }
        }
    }

    fun buildTodayRecommendation(
        plan: KhatamPlan,
        logs: List<KhatamDailyLog>,
        surahs: List<SurahInfo>,
        dateKey: String = WorshipTrackerRepository.localDateKey()
    ): TodayKhatamRecommendation {
        val todayLog = logs.firstOrNull { it.dateKey == dateKey }
        if (todayLog != null) {
            return TodayKhatamRecommendation(
                dateKey = dateKey,
                targetStartPage = todayLog.targetStartPage,
                targetEndPage = todayLog.targetEndPage,
                rangeLabel = todayLog.recommendedRangeLabel,
                recommendedSurahNumber = QuranMushafStructure.surahAtPage(todayLog.targetStartPage),
                pagesTargetToday = (todayLog.targetEndPage - todayLog.targetStartPage + 1).coerceAtLeast(1),
                alreadyCompletedToday = todayLog.isCompleted
            )
        }

        val startPage = (plan.completedPages + 1).coerceIn(1, plan.totalPages)
        val dailyTarget = plan.pagesPerDayTarget.coerceAtLeast(1)
        val endPage = (startPage + dailyTarget - 1).coerceIn(startPage, plan.totalPages)
        val label = QuranMushafStructure.describePageRange(startPage, endPage, surahs)

        return TodayKhatamRecommendation(
            dateKey = dateKey,
            targetStartPage = startPage,
            targetEndPage = endPage,
            rangeLabel = label,
            recommendedSurahNumber = QuranMushafStructure.surahAtPage(startPage),
            pagesTargetToday = (endPage - startPage + 1).coerceAtLeast(1),
            alreadyCompletedToday = false
        )
    }

    /**
     * Marks today's Khatam reading target completed and updates total completed pages without
     * double-counting if already marked completed for `dateKey`. Also syncs Worship Tracker's
     * Tilawah Al-Qur'an checklist status cleanly.
     */
    suspend fun markTodayKhatamCompleted(
        surahs: List<SurahInfo>,
        dateKey: String = WorshipTrackerRepository.localDateKey(),
        now: Date = Date()
    ): Result<KhatamPlan> = withContext(Dispatchers.IO) {
        khatamMutex.withLock {
            runCatching {
                val planEntity = quranDao.getActiveKhatamPlanOnce()
                    ?: error("Belum ada rencana khatam aktif")
                val existingLog = quranDao.getKhatamDailyLogOnce(dateKey)
                if (existingLog?.isCompleted == true) {
                    return@runCatching planEntity.toDomain()
                }

                val plan = planEntity.toDomain()
                val startPage = existingLog?.targetStartPage
                    ?: (plan.completedPages + 1).coerceIn(1, plan.totalPages)
                val endPage = existingLog?.targetEndPage
                    ?: (startPage + plan.pagesPerDayTarget - 1).coerceIn(startPage, plan.totalPages)
                val pagesToday = (endPage - startPage + 1).coerceAtLeast(1)
                val rangeLabel = existingLog?.recommendedRangeLabel
                    ?: QuranMushafStructure.describePageRange(startPage, endPage, surahs)

                val newCompletedPages = (plan.completedPages + pagesToday)
                    .coerceIn(0, plan.totalPages)
                val newStatus = if (newCompletedPages >= plan.totalPages) {
                    KhatamPlanStatus.COMPLETED
                } else {
                    KhatamPlanStatus.ACTIVE
                }

                val updatedPlan = planEntity.copy(
                    completedPages = newCompletedPages,
                    status = newStatus.key,
                    updatedAt = now.time
                )
                quranDao.upsertKhatamPlan(updatedPlan)
                quranDao.upsertKhatamDailyLog(
                    KhatamDailyLogEntity(
                        dateKey = dateKey,
                        planId = plan.id,
                        targetStartPage = startPage,
                        targetEndPage = endPage,
                        recommendedRangeLabel = rangeLabel,
                        isCompleted = true,
                        pagesCompletedToday = pagesToday,
                        completedAt = now.time
                    )
                )

                // Sync Tilawah checklist status in Phase 9 Daily Worship Tracker
                worshipTrackerRepository.setChecklistCompleted(
                    dateKey = dateKey,
                    itemType = WorshipItemType.TILAWAH_QURAN,
                    completed = true,
                    note = rangeLabel,
                    now = now
                )

                updatedPlan.toDomain()
            }
        }
    }

    suspend fun setCompletedPagesDirect(
        completedPages: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<KhatamPlan> = withContext(Dispatchers.IO) {
        khatamMutex.withLock {
            runCatching {
                val planEntity = quranDao.getActiveKhatamPlanOnce()
                    ?: error("Belum ada rencana khatam aktif")
                val safePages = completedPages.coerceIn(0, planEntity.totalPages)
                val nextStatus = if (safePages >= planEntity.totalPages) {
                    KhatamPlanStatus.COMPLETED
                } else if (KhatamPlanStatus.fromKey(planEntity.status) == KhatamPlanStatus.COMPLETED) {
                    KhatamPlanStatus.ACTIVE
                } else {
                    KhatamPlanStatus.fromKey(planEntity.status)
                }
                val updated = planEntity.copy(
                    completedPages = safePages,
                    status = nextStatus.key,
                    updatedAt = nowMillis
                )
                quranDao.upsertKhatamPlan(updated)
                updated.toDomain()
            }
        }
    }

    companion object {
        fun memorizationId(surahNumber: Int, startAyah: Int, endAyah: Int): String =
            "$surahNumber:$startAyah-$endAyah"
    }
}
