package com.example.data.repository

import android.content.Context
import com.example.core.model.StorageUsageBreakdown
import com.example.core.util.AppErrorFormatter
import com.example.data.ibadah.IbadahContentCatalog
import com.example.data.local.HadithDao
import com.example.data.local.HadithSettingsRepository
import com.example.data.local.IbadahDao
import com.example.data.local.IbadahSettingsRepository
import com.example.data.local.PrayerDao
import com.example.data.local.PrayerSettingsRepository
import com.example.data.local.QuranDao
import com.example.data.local.QuranSettingsRepository
import com.example.data.preferences.UserPreferencesRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StorageManagerRepository(
    private val context: Context,
    private val quranDao: QuranDao,
    private val hadithDao: HadithDao,
    private val ibadahDao: IbadahDao,
    private val prayerDao: PrayerDao,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val quranSettingsRepository: QuranSettingsRepository,
    private val hadithSettingsRepository: HadithSettingsRepository,
    private val ibadahSettingsRepository: IbadahSettingsRepository,
    private val prayerSettingsRepository: PrayerSettingsRepository
) {

    suspend fun inspectStorageUsage(): StorageUsageBreakdown = withContext(Dispatchers.IO) {
        val quranDbSize = dbFilesSize("islamic_app_quran.db")
        val hadithDbSize = dbFilesSize("islamic_app_hadith.db")
        val ibadahDbSize = dbFilesSize("islamic_app_ibadah.db")
        val prayerDbSize = dbFilesSize("islamic_app_prayer.db")
        val audioCacheBytes = dirSize(File(context.filesDir, "quran_audio"))
        val tempCacheSize = dirSize(context.cacheDir) + audioCacheBytes

        val cachedSurahCount = quranDao.getCachedSurahCountOnce()
        val cachedAyahCount = quranDao.getTotalCachedAyahCountOnce()
        val cachedTafsirSurahs = quranDao.getCachedTafsirSurahCountOnce()
        val cachedTajweedSurahs = quranDao.getCachedTajweedSurahCountOnce()
        val cachedHadithCount = hadithDao.getTotalCachedHadithCountOnce()
        val quranBookmarkCount = quranDao.getBookmarkCountOnce()
        val hadithBookmarkCount = hadithDao.getBookmarkCountOnce()
        val doaBookmarkCount = ibadahDao.getDoaBookmarkCountOnce()
        val readingHistoryCount = quranDao.getHistoryCountOnce()
        val tasbihSessionsCount = ibadahDao.getTasbihSessionCountOnce()
        val prayerCacheCount = prayerDao.getCachedCountOnce()

        val estimatedQuranCache = maxOf(
            cachedAyahCount * OfflineDownloadManager.ESTIMATED_BYTES_PER_AYAH,
            if (cachedAyahCount > 0) quranDbSize else 0L
        )
        val estimatedHadithCache = maxOf(
            cachedHadithCount * OfflineDownloadManager.ESTIMATED_BYTES_PER_HADITH,
            if (cachedHadithCount > 0) hadithDbSize else 0L
        )
        val total = quranDbSize + hadithDbSize + ibadahDbSize + prayerDbSize + tempCacheSize

        val dzikirTotalCount = IbadahContentCatalog.morningDzikir.size +
            IbadahContentCatalog.eveningDzikir.size +
            IbadahContentCatalog.afterPrayerDzikir.size

        StorageUsageBreakdown(
            totalBytes = total,
            quranCacheBytes = estimatedQuranCache,
            cachedSurahCount = cachedSurahCount,
            cachedAyahCount = cachedAyahCount,
            hadithCacheBytes = estimatedHadithCache,
            cachedHadithCount = cachedHadithCount,
            doaCount = IbadahContentCatalog.dailyDoas.size,
            dzikirCount = dzikirTotalCount,
            ibadahDbBytes = ibadahDbSize,
            prayerCacheBytes = prayerDbSize,
            appImageAndTempCacheBytes = tempCacheSize,
            quranBookmarkCount = quranBookmarkCount,
            hadithBookmarkCount = hadithBookmarkCount,
            doaBookmarkCount = doaBookmarkCount,
            readingHistoryCount = readingHistoryCount,
            tasbihSessionsCount = tasbihSessionsCount,
            cachedPrayerSchedulesCount = prayerCacheCount,
            quranAudioCacheBytes = audioCacheBytes,
            cachedTafsirSurahCount = cachedTafsirSurahs,
            cachedTajweedSurahCount = cachedTajweedSurahs
        )
    }

    /**
     * Clears downloadable/network content caches only (Quran ayahs, tafsir/tajwid caches,
     * Hadith items & daily hadith, Prayer schedule cache, and audio/temporary cacheDir).
     * NEVER deletes bookmarks, reading history, memorization progress, khatam plan, tasbih/dzikir logs, or preferences.
     */
    suspend fun clearContentCachePreservingUserData(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            quranDao.deleteAllCachedAyahs()
            quranDao.deleteAllCachedTafsirs()
            quranDao.deleteAllCachedTajweed()
            hadithDao.clearAllHadithContentCachePreservingBookmarks()
            prayerDao.clearAll()
            prayerDao.clearHijriMonthCache()
            clearDirectoryChildren(context.cacheDir)
            clearDirectoryChildren(File(context.filesDir, "quran_audio"))
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { err ->
                Result.failure(
                    IllegalStateException(
                        AppErrorFormatter.toUserFriendlyMessage(err, "Gagal membersihkan cache konten."),
                        err
                    )
                )
            }
        )
    }

    /**
     * Resets app/reader/calculation preferences back to defaults WITHOUT deleting bookmarks,
     * reading history, or downloaded offline content.
     */
    suspend fun resetPreferencesOnlyPreservingContentAndBookmarks(
        preserveLocation: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            userPreferencesRepository.resetToDefaults()
            quranSettingsRepository.resetToDefaults()
            hadithSettingsRepository.resetToDefaults()
            ibadahSettingsRepository.resetToDefaults()
            prayerSettingsRepository.resetToDefaults(preserveLocation = preserveLocation)
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { err ->
                Result.failure(
                    IllegalStateException(
                        AppErrorFormatter.toUserFriendlyMessage(err, "Gagal mereset pengaturan."),
                        err
                    )
                )
            }
        )
    }

    /**
     * Explicit separate action for clearing user bookmarks, reading history, and worship logs.
     */
    suspend fun clearBookmarksAndHistoryOnly(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            quranDao.deleteAllBookmarks()
            quranDao.deleteAllReadingHistory()
            hadithDao.deleteAllBookmarks()
            hadithDao.deleteAllHistory()
            ibadahDao.clearAllUserWorshipDataTransaction()
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { err ->
                Result.failure(
                    IllegalStateException(
                        AppErrorFormatter.toUserFriendlyMessage(err, "Gagal menghapus bookmark dan riwayat."),
                        err
                    )
                )
            }
        )
    }

    private fun dbFilesSize(dbName: String): Long {
        val dbFile = context.getDatabasePath(dbName)
        val walFile = File("${dbFile.absolutePath}-wal")
        val shmFile = File("${dbFile.absolutePath}-shm")
        return (if (dbFile.exists()) dbFile.length() else 0L) +
            (if (walFile.exists()) walFile.length() else 0L) +
            (if (shmFile.exists()) shmFile.length() else 0L)
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var total = 0L
        val files = dir.listFiles() ?: return 0L
        for (file in files) {
            total += if (file.isDirectory) dirSize(file) else file.length()
        }
        return total
    }

    private fun clearDirectoryChildren(dir: File?) {
        if (dir == null || !dir.exists()) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            child.deleteRecursively()
        }
    }
}
