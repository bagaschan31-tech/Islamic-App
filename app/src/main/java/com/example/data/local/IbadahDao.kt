package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface IbadahDao {

    // --- Tasbih active state & sessions ---
    @Query("SELECT * FROM tasbih_active_state WHERE id = 1 LIMIT 1")
    fun observeTasbihActiveState(): Flow<TasbihActiveStateEntity?>

    @Query("SELECT * FROM tasbih_active_state WHERE id = 1 LIMIT 1")
    suspend fun getTasbihActiveStateOnce(): TasbihActiveStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasbihActiveState(state: TasbihActiveStateEntity)

    @Query("SELECT * FROM tasbih_sessions ORDER BY createdAt DESC LIMIT 50")
    fun observeTasbihSessions(): Flow<List<TasbihSessionEntity>>

    @Query("SELECT COUNT(*) FROM tasbih_sessions")
    suspend fun getTasbihSessionCountOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasbihSession(session: TasbihSessionEntity)

    // --- Daily Worship Logs ---
    @Query("SELECT * FROM daily_worship_logs WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyWorshipLog(dateKey: String): Flow<DailyWorshipLogEntity?>

    @Query("SELECT * FROM daily_worship_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyWorshipLogOnce(dateKey: String): DailyWorshipLogEntity?

    @Query("SELECT * FROM daily_worship_logs ORDER BY dateKey DESC LIMIT 14")
    fun observeRecentDailyWorshipLogs(): Flow<List<DailyWorshipLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyWorshipLog(log: DailyWorshipLogEntity)

    // --- Dzikir progress & favorites ---
    @Query("SELECT * FROM dzikir_progress WHERE mode = :mode AND dateKey = :dateKey")
    fun observeDzikirProgressForMode(mode: String, dateKey: String): Flow<List<DzikirProgressEntity>>

    @Query("SELECT * FROM dzikir_progress WHERE mode = :mode AND dateKey = :dateKey")
    suspend fun getDzikirProgressForModeOnce(mode: String, dateKey: String): List<DzikirProgressEntity>

    @Query("SELECT * FROM dzikir_progress WHERE id = :id LIMIT 1")
    suspend fun getDzikirProgressByIdOnce(id: String): DzikirProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDzikirProgress(progress: DzikirProgressEntity)

    @Query("DELETE FROM dzikir_progress WHERE mode = :mode")
    suspend fun clearDzikirProgressForMode(mode: String)

    @Query("SELECT * FROM dzikir_favorites ORDER BY createdAt DESC")
    fun observeDzikirFavorites(): Flow<List<DzikirFavoriteEntity>>

    @Query("SELECT * FROM dzikir_favorites WHERE itemKey = :itemKey LIMIT 1")
    suspend fun getDzikirFavoriteOnce(itemKey: String): DzikirFavoriteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDzikirFavorite(favorite: DzikirFavoriteEntity)

    @Query("DELETE FROM dzikir_favorites WHERE itemKey = :itemKey")
    suspend fun deleteDzikirFavorite(itemKey: String)

    // --- Doa bookmarks & history ---
    @Query("SELECT * FROM doa_bookmarks ORDER BY createdAt DESC")
    fun observeDoaBookmarks(): Flow<List<DoaBookmarkEntity>>

    @Query("SELECT COUNT(*) FROM doa_bookmarks")
    suspend fun getDoaBookmarkCountOnce(): Int

    @Query("SELECT * FROM doa_bookmarks WHERE doaId = :doaId LIMIT 1")
    suspend fun getDoaBookmarkOnce(doaId: String): DoaBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoaBookmark(bookmark: DoaBookmarkEntity)

    @Query("DELETE FROM doa_bookmarks WHERE doaId = :doaId")
    suspend fun deleteDoaBookmark(doaId: String)

    @Query("SELECT * FROM doa_history ORDER BY openedAt DESC LIMIT 30")
    fun observeDoaHistory(): Flow<List<DoaHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDoaHistory(history: DoaHistoryEntity)

    @Query("DELETE FROM doa_bookmarks")
    suspend fun deleteAllDoaBookmarks()

    @Query("DELETE FROM dzikir_favorites")
    suspend fun deleteAllDzikirFavorites()

    @Query("DELETE FROM doa_history")
    suspend fun deleteAllDoaHistory()

    @Query("DELETE FROM tasbih_sessions")
    suspend fun deleteAllTasbihSessions()

    @Query("DELETE FROM daily_worship_logs")
    suspend fun deleteAllDailyWorshipLogs()

    @Query("DELETE FROM dzikir_progress")
    suspend fun deleteAllDzikirProgress()

    @Query("DELETE FROM tasbih_active_state")
    suspend fun deleteTasbihActiveState()

    // --- Phase 9: Worship Tracker Checklist ---
    @Query("SELECT * FROM worship_checklist_entries WHERE dateKey = :dateKey")
    fun observeChecklistForDate(dateKey: String): Flow<List<WorshipChecklistEntryEntity>>

    @Query("SELECT * FROM worship_checklist_entries WHERE dateKey BETWEEN :startDateKey AND :endDateKey")
    fun observeChecklistInRange(startDateKey: String, endDateKey: String): Flow<List<WorshipChecklistEntryEntity>>

    @Query("SELECT * FROM worship_checklist_entries")
    fun observeAllChecklistEntries(): Flow<List<WorshipChecklistEntryEntity>>

    @Query("SELECT * FROM worship_checklist_entries WHERE id = :id LIMIT 1")
    suspend fun getChecklistEntryByIdOnce(id: String): WorshipChecklistEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklistEntry(entry: WorshipChecklistEntryEntity)

    // --- Phase 9: Personal Worship Targets & Period Logs ---
    @Query("SELECT * FROM worship_personal_targets ORDER BY createdAt ASC")
    fun observePersonalTargets(): Flow<List<PersonalWorshipTargetEntity>>

    @Query("SELECT * FROM worship_personal_targets ORDER BY createdAt ASC")
    suspend fun getPersonalTargetsOnce(): List<PersonalWorshipTargetEntity>

    @Query("SELECT * FROM worship_personal_targets WHERE id = :id LIMIT 1")
    suspend fun getPersonalTargetByIdOnce(id: Long): PersonalWorshipTargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonalTarget(target: PersonalWorshipTargetEntity): Long

    @Query("DELETE FROM worship_personal_targets WHERE id = :id")
    suspend fun deletePersonalTarget(id: Long)

    @Query("SELECT * FROM worship_target_logs WHERE periodKey IN (:periodKeys)")
    fun observeTargetLogsForPeriods(periodKeys: List<String>): Flow<List<WorshipTargetLogEntity>>

    @Query("SELECT * FROM worship_target_logs")
    fun observeAllTargetLogs(): Flow<List<WorshipTargetLogEntity>>

    @Query("SELECT * FROM worship_target_logs WHERE id = :id LIMIT 1")
    suspend fun getTargetLogByIdOnce(id: String): WorshipTargetLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTargetLog(log: WorshipTargetLogEntity)

    @Query("DELETE FROM worship_target_logs WHERE targetId = :targetId")
    suspend fun deleteTargetLogsByTargetId(targetId: Long)

    // --- Phase 9: Deduplicated Quran Daily Read Ayahs ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuranReadAyahsIgnore(items: List<WorshipQuranReadAyahEntity>)

    @Query("SELECT * FROM worship_quran_daily_ayahs WHERE dateKey = :dateKey ORDER BY recordedAt DESC")
    fun observeQuranReadAyahsForDate(dateKey: String): Flow<List<WorshipQuranReadAyahEntity>>

    @Query("SELECT * FROM worship_quran_daily_ayahs WHERE dateKey BETWEEN :startDateKey AND :endDateKey")
    fun observeQuranReadAyahsInRange(startDateKey: String, endDateKey: String): Flow<List<WorshipQuranReadAyahEntity>>

    @Query("SELECT * FROM worship_quran_daily_ayahs")
    fun observeAllQuranReadAyahs(): Flow<List<WorshipQuranReadAyahEntity>>

    @Query("SELECT * FROM worship_quran_daily_ayahs WHERE dateKey BETWEEN :startDateKey AND :endDateKey")
    suspend fun getQuranReadAyahsInRangeOnce(startDateKey: String, endDateKey: String): List<WorshipQuranReadAyahEntity>

    @Query("SELECT * FROM daily_worship_logs")
    fun observeAllDailyWorshipLogs(): Flow<List<DailyWorshipLogEntity>>

    @Query("SELECT * FROM tasbih_sessions ORDER BY createdAt DESC")
    suspend fun getAllTasbihSessionsOnce(): List<TasbihSessionEntity>

    @Query("SELECT * FROM daily_worship_logs")
    suspend fun getAllDailyWorshipLogsOnce(): List<DailyWorshipLogEntity>

    @Query("SELECT * FROM dzikir_progress")
    suspend fun getAllDzikirProgressOnce(): List<DzikirProgressEntity>

    @Query("SELECT * FROM dzikir_favorites ORDER BY createdAt DESC")
    suspend fun getAllDzikirFavoritesOnce(): List<DzikirFavoriteEntity>

    @Query("SELECT * FROM doa_bookmarks ORDER BY createdAt DESC")
    suspend fun getAllDoaBookmarksOnce(): List<DoaBookmarkEntity>

    @Query("SELECT * FROM doa_history ORDER BY openedAt DESC")
    suspend fun getAllDoaHistoryOnce(): List<DoaHistoryEntity>

    @Query("SELECT * FROM worship_checklist_entries")
    suspend fun getAllChecklistEntriesOnce(): List<WorshipChecklistEntryEntity>

    @Query("SELECT * FROM worship_target_logs")
    suspend fun getAllTargetLogsOnce(): List<WorshipTargetLogEntity>

    @Query("SELECT * FROM worship_quran_daily_ayahs")
    suspend fun getAllQuranReadAyahsOnce(): List<WorshipQuranReadAyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasbihSessions(items: List<TasbihSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyWorshipLogs(items: List<DailyWorshipLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDzikirProgressList(items: List<DzikirProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDzikirFavorites(items: List<DzikirFavoriteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoaBookmarks(items: List<DoaBookmarkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoaHistories(items: List<DoaHistoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistEntries(items: List<WorshipChecklistEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTargetLogs(items: List<WorshipTargetLogEntity>)

    @Query("DELETE FROM worship_checklist_entries")
    suspend fun deleteAllWorshipChecklistEntries()

    @Query("DELETE FROM worship_personal_targets")
    suspend fun deleteAllPersonalTargets()

    @Query("DELETE FROM worship_target_logs")
    suspend fun deleteAllWorshipTargetLogs()

    @Query("DELETE FROM worship_quran_daily_ayahs")
    suspend fun deleteAllWorshipQuranReadAyahs()

    @Transaction
    suspend fun clearAllUserWorshipDataTransaction() {
        deleteAllDoaBookmarks()
        deleteAllDzikirFavorites()
        deleteAllDoaHistory()
        deleteAllTasbihSessions()
        deleteAllDailyWorshipLogs()
        deleteAllDzikirProgress()
        deleteTasbihActiveState()
        deleteAllWorshipChecklistEntries()
        deleteAllPersonalTargets()
        deleteAllWorshipTargetLogs()
        deleteAllWorshipQuranReadAyahs()
    }

    @Transaction
    suspend fun replaceAllUserWorshipDataTransaction(
        tasbihActiveState: TasbihActiveStateEntity?,
        tasbihSessions: List<TasbihSessionEntity>,
        dailyWorshipLogs: List<DailyWorshipLogEntity>,
        dzikirProgress: List<DzikirProgressEntity>,
        dzikirFavorites: List<DzikirFavoriteEntity>,
        doaBookmarks: List<DoaBookmarkEntity>,
        doaHistories: List<DoaHistoryEntity>,
        checklistEntries: List<WorshipChecklistEntryEntity>,
        personalTargetsWithOriginalIds: List<Pair<Long, PersonalWorshipTargetEntity>>,
        targetLogs: List<WorshipTargetLogEntity>,
        quranReadAyahs: List<WorshipQuranReadAyahEntity>
    ) {
        clearAllUserWorshipDataTransaction()
        if (tasbihActiveState != null) upsertTasbihActiveState(tasbihActiveState)
        if (tasbihSessions.isNotEmpty()) insertTasbihSessions(tasbihSessions.map { it.copy(id = 0L) })
        if (dailyWorshipLogs.isNotEmpty()) insertDailyWorshipLogs(dailyWorshipLogs)
        if (dzikirProgress.isNotEmpty()) insertDzikirProgressList(dzikirProgress)
        if (dzikirFavorites.isNotEmpty()) insertDzikirFavorites(dzikirFavorites)
        if (doaBookmarks.isNotEmpty()) insertDoaBookmarks(doaBookmarks)
        if (doaHistories.isNotEmpty()) insertDoaHistories(doaHistories)
        if (checklistEntries.isNotEmpty()) insertChecklistEntries(checklistEntries)
        val idRemap = mutableMapOf<Long, Long>()
        personalTargetsWithOriginalIds.forEach { (oldId, entity) ->
            val newId = insertPersonalTarget(entity.copy(id = 0L))
            idRemap[oldId] = newId
        }
        val remappedLogs = targetLogs.mapNotNull { log ->
            val mappedId = idRemap[log.targetId] ?: return@mapNotNull null
            log.copy(
                id = "${mappedId}_${log.periodKey}",
                targetId = mappedId
            )
        }
        if (remappedLogs.isNotEmpty()) insertTargetLogs(remappedLogs)
        if (quranReadAyahs.isNotEmpty()) insertQuranReadAyahsIgnore(quranReadAyahs)
    }
}
