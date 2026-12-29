package com.example.core.model

enum class AppLanguagePreference(val code: String, val label: String) {
    INDONESIAN("id", "Bahasa Indonesia (Utama)"),
    ENGLISH("en", "English (Label Antarmuka Parsial)")
}

data class UserProfilePreferences(
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguagePreference = AppLanguagePreference.INDONESIAN,
    val schemaVersion: Int = 1
)

enum class SyncStatus {
    OFFLINE,
    IDLE,
    SYNCING,
    SYNCED,
    FAILED
}

data class SyncState(
    val status: SyncStatus = SyncStatus.IDLE,
    val isOnline: Boolean = true,
    val lastSyncedAtMillis: Long? = null,
    val statusMessage: String = "Siap menyinkronkan saat online",
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val isAccountConnected: Boolean = false,
    val cloudSyncNotice: String = "Penyimpanan lokal aktif. Sinkronisasi antarperangkat belum tersedia karena belum ada akun/backend cloud."
)

/**
 * Clean abstraction for future multi-device cloud sync (Phase 7+ / Backend).
 * Currently implemented strictly by LocalOnlySyncBackend without fake cloud calls.
 */
interface CloudSyncBackend {
    val isConfigured: Boolean
    val providerDescription: String
    suspend fun pushLocalSnapshotIfConfigured(timestampMillis: Long): Result<Unit>
}

class LocalOnlySyncBackend : CloudSyncBackend {
    override val isConfigured: Boolean = false
    override val providerDescription: String =
        "Penyimpanan lokal perangkat (belum ada backend akun cloud)."

    override suspend fun pushLocalSnapshotIfConfigured(timestampMillis: Long): Result<Unit> {
        return Result.success(Unit)
    }
}

data class SurahDownloadStatus(
    val surah: SurahInfo,
    val cachedAyahCount: Int,
    val isFullyCached: Boolean,
    val estimatedSizeBytes: Long,
    val cachedAudioAyahCount: Int = 0,
    val audioSizeBytes: Long = 0L
)

data class HadithBookDownloadStatus(
    val collection: HadithCollectionInfo,
    val cachedHadithCount: Int,
    val estimatedSizeBytes: Long
)

data class BulkDownloadProgress(
    val isRunning: Boolean = false,
    val title: String = "",
    val completedItems: Int = 0,
    val totalItems: Int = 0,
    val currentItemLabel: String = "",
    val errorMessage: String? = null,
    val isCompleted: Boolean = false
) {
    val fraction: Float
        get() = if (totalItems <= 0) 0f else (completedItems.toFloat() / totalItems).coerceIn(0f, 1f)
}

data class StorageUsageBreakdown(
    val totalBytes: Long = 0L,
    val quranCacheBytes: Long = 0L,
    val cachedSurahCount: Int = 0,
    val cachedAyahCount: Int = 0,
    val hadithCacheBytes: Long = 0L,
    val cachedHadithCount: Int = 0,
    val doaCount: Int = 19,
    val dzikirCount: Int = 26,
    val ibadahDbBytes: Long = 0L,
    val prayerCacheBytes: Long = 0L,
    val appImageAndTempCacheBytes: Long = 0L,
    val quranBookmarkCount: Int = 0,
    val hadithBookmarkCount: Int = 0,
    val doaBookmarkCount: Int = 0,
    val readingHistoryCount: Int = 0,
    val tasbihSessionsCount: Int = 0,
    val cachedPrayerSchedulesCount: Int = 0,
    val quranAudioCacheBytes: Long = 0L,
    val cachedTafsirSurahCount: Int = 0,
    val cachedTajweedSurahCount: Int = 0
)

data class UnifiedWorshipProgress(
    val userName: String = "",
    val latestQuranHistory: ReadingHistoryItem? = null,
    val latestHadithHistory: HadithHistoryItem? = null,
    val quranBookmarkCount: Int = 0,
    val hadithBookmarkCount: Int = 0,
    val doaBookmarkCount: Int = 0,
    val worshipStats: WorshipStatsSummary = WorshipStatsSummary()
)
