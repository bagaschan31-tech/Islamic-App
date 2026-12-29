package com.example.data.repository

import com.example.audio.QuranAudioPlayerManager
import com.example.core.model.BulkDownloadProgress
import com.example.core.model.HadithBookDownloadStatus
import com.example.core.model.ReciterOption
import com.example.core.model.SurahDownloadStatus
import com.example.core.model.TafsirSourceOption
import com.example.core.util.AppErrorFormatter
import com.example.data.local.HadithDao
import com.example.data.local.QuranDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OfflineDownloadManager(
    private val quranDao: QuranDao,
    private val quranRepository: QuranRepository,
    private val hadithDao: HadithDao,
    private val hadithRepository: HadithRepository,
    private val audioPlayerManager: QuranAudioPlayerManager? = null
) {

    private val _bulkProgress = MutableStateFlow(BulkDownloadProgress())
    val bulkProgress: StateFlow<BulkDownloadProgress> = _bulkProgress.asStateFlow()

    private val _audioVersionTick = MutableStateFlow(0)
    private var activeBulkJob: Job? = null

    fun observeSurahStatuses(
        reciter: ReciterOption = ReciterOption.ALAFASY
    ): Flow<List<SurahDownloadStatus>> {
        return combine(
            quranRepository.surahsFlow,
            quranDao.observeCachedSurahCounts(),
            _audioVersionTick
        ) { surahs, countRows, _ ->
            val countMap = countRows.associate { it.surahNumber to it.cachedCount }
            surahs.map { surah ->
                val cached = countMap[surah.number] ?: 0
                val full = surah.versesCount > 0 && cached >= surah.versesCount
                val audioStatus = if (cached > 0 && audioPlayerManager != null) {
                    val ayahs = quranDao.getAyahsBySurahOnce(surah.number).map { it.toDomain() }
                    audioPlayerManager.inspectSurahAudioStatus(surah.number, ayahs, reciter)
                } else {
                    null
                }
                SurahDownloadStatus(
                    surah = surah,
                    cachedAyahCount = cached,
                    isFullyCached = full,
                    estimatedSizeBytes = cached * ESTIMATED_BYTES_PER_AYAH,
                    cachedAudioAyahCount = audioStatus?.cachedAyahAudioCount ?: 0,
                    audioSizeBytes = audioStatus?.actualSizeBytes ?: 0L
                )
            }
        }
    }

    fun observeHadithBookStatuses(): Flow<List<HadithBookDownloadStatus>> {
        return combine(
            hadithRepository.collectionsFlow,
            hadithDao.observeCachedBookCounts()
        ) { collections, countRows ->
            val countMap = countRows.associate { it.bookKey to it.cachedCount }
            collections.map { collection ->
                val cached = countMap[collection.bookKey] ?: 0
                HadithBookDownloadStatus(
                    collection = collection,
                    cachedHadithCount = cached,
                    estimatedSizeBytes = cached * ESTIMATED_BYTES_PER_HADITH
                )
            }
        }
    }

    suspend fun downloadSurah(surahNumber: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val result = runCatching {
            if (quranDao.getSurahByNumber(surahNumber) == null) {
                quranRepository.ensureSurahsLoaded(forceRefresh = false).getOrThrow()
            }
            quranRepository.ensureSurahAyahsLoaded(surahNumber, forceRefresh = false).getOrThrow()
            // Best-effort offline enrichments (Tafsir & Tajwid) without failing core surah download
            runCatching {
                quranRepository.ensureSurahTafsirLoaded(surahNumber, TafsirSourceOption.MUNTAKHAB_ID)
            }
            runCatching {
                quranRepository.ensureSurahTajweedLoaded(surahNumber)
            }
            Unit
        }
        result.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { err ->
                Result.failure(
                    IllegalStateException(
                        AppErrorFormatter.toUserFriendlyMessage(
                            err,
                            "Gagal mengunduh Surah $surahNumber."
                        ),
                        err
                    )
                )
            }
        )
    }

    suspend fun downloadSurahAudio(
        surahNumber: Int,
        reciter: ReciterOption = ReciterOption.ALAFASY
    ): Result<Int> = withContext(Dispatchers.IO) {
        val player = audioPlayerManager
            ?: return@withContext Result.failure(IllegalStateException("Pengelola audio tidak tersedia."))
        val ayahsResult = quranRepository.ensureSurahAyahsLoaded(surahNumber, forceRefresh = false)
        val ayahs = ayahsResult.getOrElse { err ->
            return@withContext Result.failure(
                IllegalStateException(
                    AppErrorFormatter.toUserFriendlyMessage(err, "Gagal memuat data surah untuk audio."),
                    err
                )
            )
        }
        val res = player.downloadSurahAudio(ayahs = ayahs, reciter = reciter)
        _audioVersionTick.update { it + 1 }
        res
    }

    suspend fun deleteSurahAudio(
        surahNumber: Int,
        reciter: ReciterOption = ReciterOption.ALAFASY
    ): Result<Long> = withContext(Dispatchers.IO) {
        val player = audioPlayerManager
            ?: return@withContext Result.failure(IllegalStateException("Pengelola audio tidak tersedia."))
        val ayahs = quranDao.getAyahsBySurahOnce(surahNumber).map { it.toDomain() }
        val freed = player.deleteSurahAudio(ayahs = ayahs, reciter = reciter)
        _audioVersionTick.update { it + 1 }
        Result.success(freed)
    }

    suspend fun deleteSurahCache(surahNumber: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val ayahs = quranDao.getAyahsBySurahOnce(surahNumber).map { it.toDomain() }
            quranDao.deleteAyahsForSurah(surahNumber)
            ReciterOption.entries.forEach { reciter ->
                audioPlayerManager?.deleteSurahAudio(ayahs, reciter)
            }
            _audioVersionTick.update { it + 1 }
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { err ->
                Result.failure(
                    IllegalStateException(
                        AppErrorFormatter.toUserFriendlyMessage(err, "Gagal menghapus cache surah."),
                        err
                    )
                )
            }
        )
    }

    fun startDownloadAllSurahs(scope: CoroutineScope) {
        if (_bulkProgress.value.isRunning) return
        activeBulkJob = scope.launch(Dispatchers.IO) {
            downloadRemainingSurahs()
        }
    }

    suspend fun downloadRemainingSurahs(): Result<Int> = withContext(Dispatchers.IO) {
        val surahsResult = quranRepository.ensureSurahsLoaded(forceRefresh = false)
        val surahs = surahsResult.getOrElse { err ->
            val friendly = AppErrorFormatter.toUserFriendlyMessage(
                err,
                "Tidak dapat memuat daftar 114 surah. Periksa koneksi internet Anda."
            )
            _bulkProgress.value = BulkDownloadProgress(
                isRunning = false,
                title = "Mengunduh Al-Qur'an Offline",
                errorMessage = friendly
            )
            return@withContext Result.failure(IllegalStateException(friendly, err))
        }

        val totalSurahs = surahs.size
        val alreadyCached = surahs.count { s ->
            val cached = quranDao.getAyahsBySurahOnce(s.number).size
            s.versesCount > 0 && cached >= s.versesCount
        }

        if (alreadyCached >= totalSurahs) {
            _bulkProgress.value = BulkDownloadProgress(
                isRunning = false,
                title = "Al-Qur'an Siap Offline",
                completedItems = totalSurahs,
                totalItems = totalSurahs,
                currentItemLabel = "Seluruh $totalSurahs surah sudah tersimpan offline.",
                isCompleted = true
            )
            return@withContext Result.success(0)
        }

        var completedCount = alreadyCached
        var downloadedInThisRun = 0
        _bulkProgress.value = BulkDownloadProgress(
            isRunning = true,
            title = "Mengunduh Seluruh Al-Qur'an",
            completedItems = completedCount,
            totalItems = totalSurahs,
            currentItemLabel = "Mempersiapkan unduhan surah..."
        )

        try {
            for (surah in surahs) {
                val cachedCount = quranDao.getAyahsBySurahOnce(surah.number).size
                if (surah.versesCount > 0 && cachedCount >= surah.versesCount) {
                    continue
                }
                _bulkProgress.update {
                    it.copy(
                        isRunning = true,
                        currentItemLabel = "Surah ${surah.number}. ${surah.nameLatin}...",
                        errorMessage = null
                    )
                }
                quranRepository.ensureSurahAyahsLoaded(surah.number, forceRefresh = false)
                    .getOrThrow()
                completedCount++
                downloadedInThisRun++
                _bulkProgress.update {
                    it.copy(
                        completedItems = completedCount,
                        totalItems = totalSurahs,
                        currentItemLabel = "Tersimpan: ${surah.nameLatin}"
                    )
                }
            }
            _bulkProgress.value = BulkDownloadProgress(
                isRunning = false,
                title = "Unduhan Al-Qur'an Selesai",
                completedItems = totalSurahs,
                totalItems = totalSurahs,
                currentItemLabel = "$totalSurahs surah siap dibaca offline.",
                isCompleted = true
            )
            Result.success(downloadedInThisRun)
        } catch (cancel: CancellationException) {
            _bulkProgress.update {
                it.copy(
                    isRunning = false,
                    currentItemLabel = "Unduhan dihentikan ($completedCount/$totalSurahs surah tersimpan).",
                    errorMessage = null
                )
            }
            throw cancel
        } catch (err: Throwable) {
            val friendly = AppErrorFormatter.toUserFriendlyMessage(
                err,
                "Unduhan terhenti. Surah yang sudah selesai tetap tersimpan aman."
            )
            _bulkProgress.update {
                it.copy(
                    isRunning = false,
                    completedItems = completedCount,
                    totalItems = totalSurahs,
                    currentItemLabel = "$completedCount/$totalSurahs surah sudah tersimpan offline.",
                    errorMessage = friendly,
                    isCompleted = false
                )
            }
            Result.failure(IllegalStateException(friendly, err))
        }
    }

    fun startDownloadHadithBookStarter(
        scope: CoroutineScope,
        bookKey: String,
        maxSections: Int = DEFAULT_HADITH_STARTER_SECTIONS
    ) {
        if (_bulkProgress.value.isRunning) return
        activeBulkJob = scope.launch(Dispatchers.IO) {
            downloadHadithBookStarter(bookKey, maxSections)
        }
    }

    suspend fun downloadHadithBookStarter(
        bookKey: String,
        maxSections: Int = DEFAULT_HADITH_STARTER_SECTIONS
    ): Result<Int> = withContext(Dispatchers.IO) {
        val sectionsResult = hadithRepository.ensureBookSectionsLoaded(bookKey)
        val sections = sectionsResult.getOrElse { err ->
            val friendly = AppErrorFormatter.toUserFriendlyMessage(
                err,
                "Gagal memuat daftar bab hadis untuk diunduh."
            )
            _bulkProgress.value = BulkDownloadProgress(
                isRunning = false,
                title = "Mengunduh Kitab Hadis",
                errorMessage = friendly
            )
            return@withContext Result.failure(IllegalStateException(friendly, err))
        }

        val collection = hadithRepository.getCollectionInfo(bookKey)
        val bookTitle = collection?.name ?: bookKey
        val targetSections = if (sections.isEmpty()) {
            listOf(0)
        } else {
            sections.take(maxSections.coerceAtLeast(1)).map { it.sectionNumber }
        }

        _bulkProgress.value = BulkDownloadProgress(
            isRunning = true,
            title = "Mengunduh $bookTitle",
            completedItems = 0,
            totalItems = targetSections.size,
            currentItemLabel = "Menyiapkan ${targetSections.size} bab..."
        )

        var done = 0
        try {
            for (secNum in targetSections) {
                val secLabel = sections.firstOrNull { it.sectionNumber == secNum }?.title
                    ?: if (secNum == 0) bookTitle else "Bab $secNum"
                _bulkProgress.update {
                    it.copy(currentItemLabel = secLabel)
                }
                hadithRepository.ensureSectionHadithsLoaded(bookKey, secNum, forceRefresh = false)
                    .getOrThrow()
                done++
                _bulkProgress.update {
                    it.copy(completedItems = done)
                }
            }
            _bulkProgress.value = BulkDownloadProgress(
                isRunning = false,
                title = "$bookTitle Tersimpan",
                completedItems = targetSections.size,
                totalItems = targetSections.size,
                currentItemLabel = "$done bab hadis siap dibaca offline.",
                isCompleted = true
            )
            Result.success(done)
        } catch (cancel: CancellationException) {
            _bulkProgress.update {
                it.copy(
                    isRunning = false,
                    currentItemLabel = "Unduhan dibatalkan ($done/${targetSections.size} bab tersimpan)."
                )
            }
            throw cancel
        } catch (err: Throwable) {
            val friendly = AppErrorFormatter.toUserFriendlyMessage(
                err,
                "Unduhan hadis terhenti. Bab yang sudah dimuat tetap tersimpan."
            )
            _bulkProgress.update {
                it.copy(
                    isRunning = false,
                    completedItems = done,
                    totalItems = targetSections.size,
                    errorMessage = friendly
                )
            }
            Result.failure(IllegalStateException(friendly, err))
        }
    }

    suspend fun deleteHadithBookCache(bookKey: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            hadithDao.deleteCachedHadithsForBook(bookKey)
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { err ->
                Result.failure(
                    IllegalStateException(
                        AppErrorFormatter.toUserFriendlyMessage(err, "Gagal menghapus cache kitab hadis."),
                        err
                    )
                )
            }
        )
    }

    fun cancelBulkDownload() {
        activeBulkJob?.cancel()
        activeBulkJob = null
        _bulkProgress.update {
            it.copy(
                isRunning = false,
                currentItemLabel = "Unduhan dihentikan oleh pengguna."
            )
        }
    }

    fun clearBulkProgressBanner() {
        if (!_bulkProgress.value.isRunning) {
            _bulkProgress.value = BulkDownloadProgress()
        }
    }

    companion object {
        const val ESTIMATED_BYTES_PER_AYAH = 420L
        const val ESTIMATED_BYTES_PER_HADITH = 680L
        const val DEFAULT_HADITH_STARTER_SECTIONS = 5
    }
}
