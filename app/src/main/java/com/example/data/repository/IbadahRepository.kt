package com.example.data.repository

import com.example.core.model.DailyWorshipLog
import com.example.core.model.DoaBookmarkItem
import com.example.core.model.DoaHistoryItem
import com.example.core.model.DoaItem
import com.example.core.model.DzikirFavoriteItem
import com.example.core.model.DzikirItem
import com.example.core.model.DzikirItemProgress
import com.example.core.model.DzikirMode
import com.example.core.model.TasbihActiveState
import com.example.core.model.TasbihPreset
import com.example.core.model.TasbihSessionRecord
import com.example.core.model.WorshipStatsSummary
import com.example.data.ibadah.IbadahContentCatalog
import com.example.data.local.DailyWorshipLogEntity
import com.example.data.local.DoaBookmarkEntity
import com.example.data.local.DoaHistoryEntity
import com.example.data.local.DzikirFavoriteEntity
import com.example.data.local.DzikirProgressEntity
import com.example.data.local.IbadahDao
import com.example.data.local.TasbihActiveStateEntity
import com.example.data.local.TasbihSessionEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class IbadahRepository(
    private val ibadahDao: IbadahDao
) {
    private val tasbihMutex = Mutex()
    private val dzikirMutex = Mutex()

    val tasbihActiveStateFlow: Flow<TasbihActiveState> =
        ibadahDao.observeTasbihActiveState().map { entity ->
            entity?.toDomain() ?: TasbihActiveState()
        }

    val tasbihSessionsFlow: Flow<List<TasbihSessionRecord>> =
        ibadahDao.observeTasbihSessions().map { list -> list.map { it.toDomain() } }

    val doaBookmarksFlow: Flow<List<DoaBookmarkItem>> =
        ibadahDao.observeDoaBookmarks().map { list -> list.map { it.toDomain() } }

    val doaHistoryFlow: Flow<List<DoaHistoryItem>> =
        ibadahDao.observeDoaHistory().map { list -> list.map { it.toDomain() } }

    val dzikirFavoritesFlow: Flow<List<DzikirFavoriteItem>> =
        ibadahDao.observeDzikirFavorites().map { list -> list.map { it.toDomain() } }

    fun observeDzikirProgress(
        mode: DzikirMode,
        dateKey: String = currentLocalDateKey()
    ): Flow<Map<String, DzikirItemProgress>> =
        ibadahDao.observeDzikirProgressForMode(mode.name, dateKey).map { entities ->
            entities.associate { it.itemId to it.toDomain() }
        }

    fun observeWorshipStats(todayDate: Date = Date()): Flow<WorshipStatsSummary> {
        val todayKey = currentLocalDateKey(todayDate)
        val last7Keys = lastNDaysKeys(7, todayDate)
        return combine(
            ibadahDao.observeDailyWorshipLog(todayKey),
            ibadahDao.observeRecentDailyWorshipLogs(),
            ibadahDao.observeTasbihSessions()
        ) { todayEntity, recentLogs, sessions ->
            val logMap = recentLogs.associateBy { it.dateKey }
            val sevenDays = last7Keys.map { key ->
                logMap[key]?.toDomain() ?: DailyWorshipLog(
                    dateKey = key,
                    tasbihTotalCount = 0,
                    tasbihSessionCount = 0,
                    morningDzikirDone = false,
                    eveningDzikirDone = false,
                    afterPrayerDzikirCount = 0,
                    updatedAt = 0L
                )
            }
            WorshipStatsSummary(
                todayTasbihCount = todayEntity?.tasbihTotalCount ?: 0,
                totalTasbihSessions = sessions.size,
                morningDzikirDoneToday = todayEntity?.morningDzikirDone ?: false,
                eveningDzikirDoneToday = todayEntity?.eveningDzikirDone ?: false,
                afterPrayerSessionsToday = todayEntity?.afterPrayerDzikirCount ?: 0,
                last7DaysLogs = sevenDays,
                recentSessions = sessions.map { it.toDomain() }
            )
        }
    }

    suspend fun incrementTasbihCount(now: Date = Date()): Result<TasbihActiveState> =
        withContext(Dispatchers.IO) {
            tasbihMutex.withLock {
                runCatching {
                    val current = ibadahDao.getTasbihActiveStateOnce()?.toDomain() ?: TasbihActiveState()
                    val newCount = (current.count + 1).coerceAtLeast(0)
                    val timestamp = now.time
                    val updatedEntity = TasbihActiveStateEntity(
                        id = 1,
                        presetId = current.presetId,
                        count = newCount,
                        targetCount = current.targetCount.coerceAtLeast(1),
                        updatedAt = timestamp
                    )
                    ibadahDao.upsertTasbihActiveState(updatedEntity)

                    val dateKey = currentLocalDateKey(now)
                    val existingLog = ibadahDao.getDailyWorshipLogOnce(dateKey)
                    ibadahDao.upsertDailyWorshipLog(
                        DailyWorshipLogEntity(
                            dateKey = dateKey,
                            tasbihTotalCount = (existingLog?.tasbihTotalCount ?: 0) + 1,
                            tasbihSessionCount = existingLog?.tasbihSessionCount ?: 0,
                            morningDzikirDone = existingLog?.morningDzikirDone ?: false,
                            eveningDzikirDone = existingLog?.eveningDzikirDone ?: false,
                            afterPrayerDzikirCount = existingLog?.afterPrayerDzikirCount ?: 0,
                            updatedAt = timestamp
                        )
                    )
                    updatedEntity.toDomain()
                }
            }
        }

    suspend fun selectTasbihPreset(
        preset: TasbihPreset,
        applyDefaultTarget: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        tasbihMutex.withLock {
            runCatching {
                val current = ibadahDao.getTasbihActiveStateOnce()?.toDomain() ?: TasbihActiveState()
                val nextTarget = if (applyDefaultTarget) preset.defaultTarget else current.targetCount
                ibadahDao.upsertTasbihActiveState(
                    TasbihActiveStateEntity(
                        id = 1,
                        presetId = preset.id,
                        count = current.count.coerceAtLeast(0),
                        targetCount = nextTarget.coerceAtLeast(1),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun updateTasbihTarget(targetCount: Int): Result<Unit> = withContext(Dispatchers.IO) {
        tasbihMutex.withLock {
            runCatching {
                val safeTarget = targetCount.coerceIn(1, 100_000)
                val current = ibadahDao.getTasbihActiveStateOnce()?.toDomain() ?: TasbihActiveState()
                ibadahDao.upsertTasbihActiveState(
                    TasbihActiveStateEntity(
                        id = 1,
                        presetId = current.presetId,
                        count = current.count.coerceAtLeast(0),
                        targetCount = safeTarget,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun saveCurrentTasbihSession(
        resetAfterSave: Boolean = false,
        now: Date = Date()
    ): Result<TasbihSessionRecord?> = withContext(Dispatchers.IO) {
        tasbihMutex.withLock {
            runCatching {
                val current = ibadahDao.getTasbihActiveStateOnce()?.toDomain() ?: TasbihActiveState()
                if (current.count <= 0) {
                    return@runCatching null
                }
                val preset = IbadahContentCatalog.getPresetById(current.presetId)
                val dateKey = currentLocalDateKey(now)
                val timestamp = now.time

                val sessionEntity = TasbihSessionEntity(
                    presetId = preset.id,
                    presetTitle = preset.title,
                    arabicText = preset.arabicText,
                    count = current.count,
                    targetCount = current.targetCount,
                    completedTarget = current.count >= current.targetCount,
                    dateKey = dateKey,
                    createdAt = timestamp
                )
                ibadahDao.insertTasbihSession(sessionEntity)

                val existingLog = ibadahDao.getDailyWorshipLogOnce(dateKey)
                ibadahDao.upsertDailyWorshipLog(
                    DailyWorshipLogEntity(
                        dateKey = dateKey,
                        tasbihTotalCount = existingLog?.tasbihTotalCount ?: current.count,
                        tasbihSessionCount = (existingLog?.tasbihSessionCount ?: 0) + 1,
                        morningDzikirDone = existingLog?.morningDzikirDone ?: false,
                        eveningDzikirDone = existingLog?.eveningDzikirDone ?: false,
                        afterPrayerDzikirCount = existingLog?.afterPrayerDzikirCount ?: 0,
                        updatedAt = timestamp
                    )
                )

                if (resetAfterSave) {
                    ibadahDao.upsertTasbihActiveState(
                        TasbihActiveStateEntity(
                            id = 1,
                            presetId = current.presetId,
                            count = 0,
                            targetCount = current.targetCount,
                            updatedAt = timestamp
                        )
                    )
                }

                sessionEntity.toDomain()
            }
        }
    }

    suspend fun resetTasbihCount(
        saveSessionFirst: Boolean = false,
        now: Date = Date()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (saveSessionFirst) {
            saveCurrentTasbihSession(resetAfterSave = true, now = now).map { Unit }
        } else {
            tasbihMutex.withLock {
                runCatching {
                    val current = ibadahDao.getTasbihActiveStateOnce()?.toDomain() ?: TasbihActiveState()
                    ibadahDao.upsertTasbihActiveState(
                        TasbihActiveStateEntity(
                            id = 1,
                            presetId = current.presetId,
                            count = 0,
                            targetCount = current.targetCount.coerceAtLeast(1),
                            updatedAt = now.time
                        )
                    )
                }
            }
        }
    }

    suspend fun incrementDzikirItem(
        item: DzikirItem,
        now: Date = Date()
    ): Result<DzikirItemProgress> = withContext(Dispatchers.IO) {
        dzikirMutex.withLock {
            runCatching {
                val dateKey = currentLocalDateKey(now)
                val progressId = dzikirProgressId(item.mode, item.id, dateKey)
                val existing = ibadahDao.getDzikirProgressByIdOnce(progressId)
                val prevCount = existing?.currentCount ?: 0
                val nextCount = (prevCount + 1).coerceAtMost(item.targetCount)
                val completed = nextCount >= item.targetCount
                val entity = DzikirProgressEntity(
                    id = progressId,
                    mode = item.mode.name,
                    itemId = item.id,
                    currentCount = nextCount,
                    targetCount = item.targetCount,
                    isCompleted = completed,
                    dateKey = dateKey,
                    updatedAt = now.time
                )
                ibadahDao.upsertDzikirProgress(entity)
                syncDailyDzikirCompletionLocked(item.mode, dateKey, now.time)
                entity.toDomain()
            }
        }
    }

    suspend fun markDzikirItemCompleted(
        item: DzikirItem,
        completed: Boolean = true,
        now: Date = Date()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        dzikirMutex.withLock {
            runCatching {
                val dateKey = currentLocalDateKey(now)
                val progressId = dzikirProgressId(item.mode, item.id, dateKey)
                val entity = DzikirProgressEntity(
                    id = progressId,
                    mode = item.mode.name,
                    itemId = item.id,
                    currentCount = if (completed) item.targetCount else 0,
                    targetCount = item.targetCount,
                    isCompleted = completed,
                    dateKey = dateKey,
                    updatedAt = now.time
                )
                ibadahDao.upsertDzikirProgress(entity)
                syncDailyDzikirCompletionLocked(item.mode, dateKey, now.time)
            }
        }
    }

    suspend fun resetDzikirSession(mode: DzikirMode): Result<Unit> = withContext(Dispatchers.IO) {
        dzikirMutex.withLock {
            runCatching {
                ibadahDao.clearDzikirProgressForMode(mode.name)
            }
        }
    }

    suspend fun toggleDzikirFavorite(item: DzikirItem): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val key = dzikirFavoriteKey(item.mode, item.id)
            val existing = ibadahDao.getDzikirFavoriteOnce(key)
            if (existing != null) {
                ibadahDao.deleteDzikirFavorite(key)
                false
            } else {
                ibadahDao.upsertDzikirFavorite(
                    DzikirFavoriteEntity(
                        itemKey = key,
                        mode = item.mode.name,
                        itemId = item.id,
                        title = item.title,
                        arabicText = item.arabicText,
                        reference = item.reference,
                        createdAt = System.currentTimeMillis()
                    )
                )
                true
            }
        }
    }

    suspend fun toggleDoaBookmark(doa: DoaItem): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = ibadahDao.getDoaBookmarkOnce(doa.id)
            if (existing != null) {
                ibadahDao.deleteDoaBookmark(doa.id)
                false
            } else {
                ibadahDao.upsertDoaBookmark(
                    DoaBookmarkEntity(
                        doaId = doa.id,
                        title = doa.title,
                        categoryName = doa.category.displayName,
                        arabicText = doa.arabicText,
                        transliteration = doa.transliteration,
                        translation = doa.translation,
                        reference = doa.reference,
                        createdAt = System.currentTimeMillis()
                    )
                )
                true
            }
        }
    }

    suspend fun removeDoaBookmark(doaId: String) = withContext(Dispatchers.IO) {
        runCatching { ibadahDao.deleteDoaBookmark(doaId) }
    }

    suspend fun recordDoaOpened(doa: DoaItem) = withContext(Dispatchers.IO) {
        runCatching {
            ibadahDao.upsertDoaHistory(
                DoaHistoryEntity(
                    doaId = doa.id,
                    title = doa.title,
                    categoryName = doa.category.displayName,
                    openedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun syncDailyDzikirCompletionLocked(
        mode: DzikirMode,
        dateKey: String,
        timestamp: Long
    ) {
        val catalogItems = IbadahContentCatalog.dzikirByMode(mode)
        val progressList = ibadahDao.getDzikirProgressForModeOnce(mode.name, dateKey)
        val completedIds = progressList.filter { it.isCompleted }.map { it.itemId }.toSet()
        val allCompleted = catalogItems.isNotEmpty() && catalogItems.all { it.id in completedIds }
        if (!allCompleted) return

        val existingLog = ibadahDao.getDailyWorshipLogOnce(dateKey)
        val updatedLog = when (mode) {
            DzikirMode.PAGI -> DailyWorshipLogEntity(
                dateKey = dateKey,
                tasbihTotalCount = existingLog?.tasbihTotalCount ?: 0,
                tasbihSessionCount = existingLog?.tasbihSessionCount ?: 0,
                morningDzikirDone = true,
                eveningDzikirDone = existingLog?.eveningDzikirDone ?: false,
                afterPrayerDzikirCount = existingLog?.afterPrayerDzikirCount ?: 0,
                updatedAt = timestamp
            )
            DzikirMode.PETANG -> DailyWorshipLogEntity(
                dateKey = dateKey,
                tasbihTotalCount = existingLog?.tasbihTotalCount ?: 0,
                tasbihSessionCount = existingLog?.tasbihSessionCount ?: 0,
                morningDzikirDone = existingLog?.morningDzikirDone ?: false,
                eveningDzikirDone = true,
                afterPrayerDzikirCount = existingLog?.afterPrayerDzikirCount ?: 0,
                updatedAt = timestamp
            )
            DzikirMode.SETELAH_SALAT -> DailyWorshipLogEntity(
                dateKey = dateKey,
                tasbihTotalCount = existingLog?.tasbihTotalCount ?: 0,
                tasbihSessionCount = existingLog?.tasbihSessionCount ?: 0,
                morningDzikirDone = existingLog?.morningDzikirDone ?: false,
                eveningDzikirDone = existingLog?.eveningDzikirDone ?: false,
                afterPrayerDzikirCount = (existingLog?.afterPrayerDzikirCount ?: 0) + 1,
                updatedAt = timestamp
            )
        }
        ibadahDao.upsertDailyWorshipLog(updatedLog)
    }

    companion object {
        fun dzikirProgressId(mode: DzikirMode, itemId: String, dateKey: String): String =
            "${mode.name}:$itemId:$dateKey"

        fun dzikirFavoriteKey(mode: DzikirMode, itemId: String): String =
            "${mode.name}:$itemId"

        fun currentLocalDateKey(date: Date = Date()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
                Calendar.getInstance().apply { time = date }.time
            )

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
    }
}
