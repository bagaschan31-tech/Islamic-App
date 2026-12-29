package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {

    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs ORDER BY number ASC")
    suspend fun getAllSurahsOnce(): List<SurahEntity>

    @Query("SELECT * FROM surahs WHERE number = :surahNumber LIMIT 1")
    suspend fun getSurahByNumber(surahNumber: Int): SurahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun observeAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAyahsBySurahOnce(surahNumber: Int): List<AyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Transaction
    suspend fun replaceSurahAyahsTransaction(surahNumber: Int, ayahs: List<AyahEntity>) {
        deleteAyahsForSurah(surahNumber)
        insertAyahs(ayahs)
    }

    @Query("SELECT surahNumber, COUNT(*) AS cachedCount FROM ayahs GROUP BY surahNumber")
    fun observeCachedSurahCounts(): Flow<List<SurahCachedCountRow>>

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun getTotalCachedAyahCountOnce(): Int

    @Query("SELECT COUNT(DISTINCT surahNumber) FROM ayahs")
    suspend fun getCachedSurahCountOnce(): Int

    @Query("DELETE FROM ayahs WHERE surahNumber = :surahNumber")
    suspend fun deleteAyahsForSurah(surahNumber: Int)

    @Query("DELETE FROM ayahs")
    suspend fun deleteAllCachedAyahs()

    @Query(
        "SELECT a.surahNumber, a.ayahNumber, a.translationId, " +
            "s.nameLatin AS surahNameLatin, s.nameArabic AS surahNameArabic " +
            "FROM ayahs a INNER JOIN surahs s ON a.surahNumber = s.number " +
            "WHERE a.translationId LIKE '%' || :query || '%' " +
            "OR a.arabicText LIKE '%' || :query || '%' " +
            "OR a.transliteration LIKE '%' || :query || '%' " +
            "ORDER BY a.surahNumber ASC, a.ayahNumber ASC LIMIT 60"
    )
    suspend fun searchCachedAyahs(query: String): List<CachedAyahSearchRow>

    @Query("SELECT * FROM quran_bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT COUNT(*) FROM quran_bookmarks")
    suspend fun getBookmarkCountOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<BookmarkEntity>)

    @Query("DELETE FROM quran_bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: String)

    @Query("DELETE FROM quran_bookmarks")
    suspend fun deleteAllBookmarks()

    @Query("SELECT * FROM reading_history ORDER BY updatedAt DESC LIMIT 1")
    fun observeLatestReadingHistory(): Flow<ReadingHistoryEntity?>

    @Query("SELECT * FROM reading_history ORDER BY updatedAt DESC")
    fun observeAllReadingHistory(): Flow<List<ReadingHistoryEntity>>

    @Query("SELECT * FROM reading_history ORDER BY updatedAt DESC")
    suspend fun getAllReadingHistoryOnce(): List<ReadingHistoryEntity>

    @Query("SELECT COUNT(*) FROM reading_history")
    suspend fun getHistoryCountOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingHistory(history: ReadingHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingHistories(items: List<ReadingHistoryEntity>)

    @Query("DELETE FROM reading_history")
    suspend fun deleteAllReadingHistory()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncLog(log: OfflineSyncLogEntity)

    @Query("SELECT * FROM offline_sync_logs ORDER BY syncedAtMillis DESC LIMIT 1")
    fun observeLatestSyncLog(): Flow<OfflineSyncLogEntity?>

    // --- Phase 10: Tafsir ---
    @Query("SELECT * FROM ayah_tafsirs WHERE surahNumber = :surahNumber AND sourceKey = :sourceKey ORDER BY ayahNumber ASC")
    suspend fun getTafsirsForSurahOnce(surahNumber: Int, sourceKey: String): List<AyahTafsirEntity>

    @Query("SELECT * FROM ayah_tafsirs WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber AND sourceKey = :sourceKey LIMIT 1")
    suspend fun getTafsirForAyahOnce(surahNumber: Int, ayahNumber: Int, sourceKey: String): AyahTafsirEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTafsirs(items: List<AyahTafsirEntity>)

    @Query("SELECT COUNT(DISTINCT surahNumber) FROM ayah_tafsirs")
    suspend fun getCachedTafsirSurahCountOnce(): Int

    @Query("DELETE FROM ayah_tafsirs")
    suspend fun deleteAllCachedTafsirs()

    // --- Phase 10: Tajwid ---
    @Query("SELECT * FROM ayah_tajweed WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun observeTajweedBySurah(surahNumber: Int): Flow<List<AyahTajweedEntity>>

    @Query("SELECT * FROM ayah_tajweed WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getTajweedBySurahOnce(surahNumber: Int): List<AyahTajweedEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTajweedItems(items: List<AyahTajweedEntity>)

    @Query("SELECT COUNT(DISTINCT surahNumber) FROM ayah_tajweed")
    suspend fun getCachedTajweedSurahCountOnce(): Int

    @Query("DELETE FROM ayah_tajweed")
    suspend fun deleteAllCachedTajweed()

    // --- Phase 10: Memorization (Hafalan) ---
    @Query("SELECT * FROM memorization_progress ORDER BY updatedAt DESC")
    fun observeMemorizationProgress(): Flow<List<MemorizationProgressEntity>>

    @Query("SELECT * FROM memorization_progress ORDER BY updatedAt DESC")
    suspend fun getAllMemorizationProgressOnce(): List<MemorizationProgressEntity>

    @Query("SELECT * FROM memorization_progress WHERE surahNumber = :surahNumber ORDER BY startAyah ASC")
    fun observeMemorizationForSurah(surahNumber: Int): Flow<List<MemorizationProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemorizationProgress(item: MemorizationProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemorizationProgressList(items: List<MemorizationProgressEntity>)

    @Query("DELETE FROM memorization_progress WHERE id = :id")
    suspend fun deleteMemorizationProgress(id: String)

    @Query("DELETE FROM memorization_progress")
    suspend fun deleteAllMemorizationProgress()

    // --- Phase 10: Khatam Plan ---
    @Query("SELECT * FROM khatam_plans WHERE id = 1 LIMIT 1")
    fun observeActiveKhatamPlan(): Flow<KhatamPlanEntity?>

    @Query("SELECT * FROM khatam_plans WHERE id = 1 LIMIT 1")
    suspend fun getActiveKhatamPlanOnce(): KhatamPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKhatamPlan(plan: KhatamPlanEntity)

    @Query("DELETE FROM khatam_plans WHERE id = 1")
    suspend fun deleteKhatamPlan()

    @Query("SELECT * FROM khatam_daily_logs ORDER BY dateKey DESC")
    fun observeKhatamDailyLogs(): Flow<List<KhatamDailyLogEntity>>

    @Query("SELECT * FROM khatam_daily_logs ORDER BY dateKey DESC")
    suspend fun getAllKhatamDailyLogsOnce(): List<KhatamDailyLogEntity>

    @Query("SELECT * FROM khatam_daily_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getKhatamDailyLogOnce(dateKey: String): KhatamDailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKhatamDailyLog(log: KhatamDailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKhatamDailyLogs(logs: List<KhatamDailyLogEntity>)

    @Query("DELETE FROM khatam_daily_logs")
    suspend fun deleteAllKhatamDailyLogs()

    @Query("SELECT * FROM quran_bookmarks ORDER BY createdAt DESC")
    suspend fun getAllBookmarksOnce(): List<BookmarkEntity>

    @Transaction
    suspend fun replaceUserDataTransaction(
        bookmarks: List<BookmarkEntity>,
        histories: List<ReadingHistoryEntity>,
        memorizations: List<MemorizationProgressEntity>,
        khatamPlan: KhatamPlanEntity?,
        khatamDailyLogs: List<KhatamDailyLogEntity>
    ) {
        deleteAllBookmarks()
        if (bookmarks.isNotEmpty()) insertBookmarks(bookmarks)
        deleteAllReadingHistory()
        if (histories.isNotEmpty()) insertReadingHistories(histories)
        deleteAllMemorizationProgress()
        if (memorizations.isNotEmpty()) insertMemorizationProgressList(memorizations)
        deleteKhatamPlan()
        if (khatamPlan != null) upsertKhatamPlan(khatamPlan)
        deleteAllKhatamDailyLogs()
        if (khatamDailyLogs.isNotEmpty()) insertKhatamDailyLogs(khatamDailyLogs)
    }
}

data class SurahCachedCountRow(
    val surahNumber: Int,
    val cachedCount: Int
)

data class CachedAyahSearchRow(
    val surahNumber: Int,
    val ayahNumber: Int,
    val translationId: String,
    val surahNameLatin: String,
    val surahNameArabic: String
)
