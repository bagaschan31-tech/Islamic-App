package com.example.ui.screens.offline

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.BulkDownloadProgress
import com.example.core.model.HadithBookDownloadStatus
import com.example.core.model.SurahDownloadStatus
import com.example.core.model.SyncState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class OfflineContentCategory(val label: String) {
    QURAN("Al-Qur'an"),
    HADIS("Hadis"),
    DOA_DZIKIR("Doa & Dzikir")
}

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineDownloadsViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val downloadManager = container.offlineDownloadManager
    private val quranRepository = container.quranRepository
    private val quranSettingsRepository = container.quranSettingsRepository
    private val hadithRepository = container.hadithRepository
    private val syncCoordinator = container.syncCoordinator

    private val _selectedCategory = MutableStateFlow(OfflineContentCategory.QURAN)
    val selectedCategory: StateFlow<OfflineContentCategory> = _selectedCategory.asStateFlow()

    private val _surahSearchQuery = MutableStateFlow("")
    val surahSearchQuery: StateFlow<String> = _surahSearchQuery.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _busyItemKeys = MutableStateFlow<Set<String>>(emptySet())
    val busyItemKeys: StateFlow<Set<String>> = _busyItemKeys.asStateFlow()

    val bulkProgress: StateFlow<BulkDownloadProgress> = downloadManager.bulkProgress
    val syncState: StateFlow<SyncState> = syncCoordinator.syncState

    private val selectedReciterFlow = quranSettingsRepository.settingsFlow
        .map { it.reciter }
        .distinctUntilChanged()

    val allSurahStatuses: StateFlow<List<SurahDownloadStatus>> =
        selectedReciterFlow
            .flatMapLatest { reciter ->
                downloadManager.observeSurahStatuses(reciter)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val filteredSurahStatuses: StateFlow<List<SurahDownloadStatus>> = combine(
        allSurahStatuses,
        _surahSearchQuery
    ) { list, query ->
        val q = query.trim()
        if (q.isEmpty()) list
        else list.filter {
            it.surah.nameLatin.contains(q, ignoreCase = true) ||
                it.surah.nameMeaning.contains(q, ignoreCase = true) ||
                it.surah.number.toString() == q
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val hadithBookStatuses: StateFlow<List<HadithBookDownloadStatus>> =
        downloadManager.observeHadithBookStatuses()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    private var currentReciter = com.example.core.model.ReciterOption.ALAFASY

    init {
        viewModelScope.launch {
            quranRepository.ensureSurahsLoaded(forceRefresh = false)
            hadithRepository.ensureCollectionsLoaded(forceRefresh = false)
        }
        viewModelScope.launch {
            selectedReciterFlow.collect { currentReciter = it }
        }
    }

    fun selectCategory(category: OfflineContentCategory) {
        _selectedCategory.value = category
    }

    fun onSurahSearchQueryChange(query: String) {
        _surahSearchQuery.value = query
    }

    fun downloadSurah(surahNumber: Int) {
        val key = "surah_$surahNumber"
        if (key in _busyItemKeys.value) return
        viewModelScope.launch {
            _busyItemKeys.value = _busyItemKeys.value + key
            val result = downloadManager.downloadSurah(surahNumber)
            _busyItemKeys.value = _busyItemKeys.value - key
            _actionMessage.value = result.fold(
                onSuccess = { "Surah $surahNumber berhasil disimpan untuk bacaan offline." },
                onFailure = { it.message ?: "Gagal mengunduh Surah $surahNumber." }
            )
        }
    }

    fun deleteSurahCache(surahNumber: Int) {
        val key = "surah_$surahNumber"
        viewModelScope.launch {
            _busyItemKeys.value = _busyItemKeys.value + key
            val result = downloadManager.deleteSurahCache(surahNumber)
            _busyItemKeys.value = _busyItemKeys.value - key
            _actionMessage.value = result.fold(
                onSuccess = { "Cache ayat surah dihapus. Bookmark dan riwayat tetap aman." },
                onFailure = { it.message ?: "Gagal menghapus cache surah." }
            )
        }
    }

    fun downloadSurahAudio(surahNumber: Int) {
        val key = "audio_$surahNumber"
        if (key in _busyItemKeys.value) return
        val reciter = currentReciter
        viewModelScope.launch {
            _busyItemKeys.value = _busyItemKeys.value + key
            val result = downloadManager.downloadSurahAudio(surahNumber, reciter)
            _busyItemKeys.value = _busyItemKeys.value - key
            _actionMessage.value = result.fold(
                onSuccess = { count ->
                    "$count audio ayat Surah $surahNumber tersimpan offline (${reciter.displayName})."
                },
                onFailure = { it.message ?: "Gagal mengunduh audio Surah $surahNumber." }
            )
        }
    }

    fun deleteSurahAudio(surahNumber: Int) {
        val key = "audio_$surahNumber"
        if (key in _busyItemKeys.value) return
        val reciter = currentReciter
        viewModelScope.launch {
            _busyItemKeys.value = _busyItemKeys.value + key
            val result = downloadManager.deleteSurahAudio(surahNumber, reciter)
            _busyItemKeys.value = _busyItemKeys.value - key
            _actionMessage.value = result.fold(
                onSuccess = { freed ->
                    "Cache audio Surah $surahNumber dihapus (${formatStorageBytes(freed)} dibebaskan)."
                },
                onFailure = { it.message ?: "Gagal menghapus cache audio." }
            )
        }
    }

    fun startDownloadAllSurahs() {
        downloadManager.startDownloadAllSurahs(viewModelScope)
    }

    fun startDownloadHadithBook(bookKey: String, isSectioned: Boolean) {
        val maxSections = if (isSectioned) 5 else 1
        downloadManager.startDownloadHadithBookStarter(
            scope = viewModelScope,
            bookKey = bookKey,
            maxSections = maxSections
        )
    }

    fun deleteHadithBookCache(bookKey: String) {
        val key = "hadith_$bookKey"
        viewModelScope.launch {
            _busyItemKeys.value = _busyItemKeys.value + key
            val result = downloadManager.deleteHadithBookCache(bookKey)
            _busyItemKeys.value = _busyItemKeys.value - key
            _actionMessage.value = result.fold(
                onSuccess = { "Cache kitab hadis dihapus. Bookmark hadis Anda tetap tersimpan." },
                onFailure = { it.message ?: "Gagal menghapus cache kitab hadis." }
            )
        }
    }

    fun cancelBulkDownload() {
        downloadManager.cancelBulkDownload()
    }

    fun dismissBulkBanner() {
        downloadManager.clearBulkProgressBanner()
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}
