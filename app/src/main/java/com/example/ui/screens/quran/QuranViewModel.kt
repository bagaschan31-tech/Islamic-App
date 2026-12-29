package com.example.ui.screens.quran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.AudioPlayerState
import com.example.core.model.AyahSearchResult
import com.example.core.model.KhatamPlan
import com.example.core.model.MemorizationStatus
import com.example.core.model.QuranBookmark
import com.example.core.model.ReadingHistoryItem
import com.example.core.model.ReciterOption
import com.example.core.model.RevelationType
import com.example.core.model.SurahFilter
import com.example.core.model.SurahInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuranSubTab {
    SURAHS,
    SEARCH_AYAH,
    BOOKMARKS
}

data class QuranUiState(
    val activeSubTab: QuranSubTab = QuranSubTab.SURAHS,
    val surahQuery: String = "",
    val surahFilter: SurahFilter = SurahFilter.ALL,
    val isLoadingSurahs: Boolean = true,
    val surahLoadError: String? = null,
    val verseQuery: String = "",
    val isSearchingVerses: Boolean = false,
    val verseSearchResults: List<AyahSearchResult> = emptyList(),
    val verseSearchError: String? = null,
    val hasSearchedVerses: Boolean = false,
    val bookmarkQuery: String = "",
    val selectedBookmarkCollection: String = "Semua"
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val repository = container.quranRepository
    private val quranProRepository = container.quranProRepository
    private val audioManager = container.audioPlayerManager
    private val settingsRepository = container.quranSettingsRepository

    private val _uiState = MutableStateFlow(QuranUiState())
    val uiState: StateFlow<QuranUiState> = _uiState

    val allSurahs: StateFlow<List<SurahInfo>> = repository.surahsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredSurahs: StateFlow<List<SurahInfo>> = combine(
        allSurahs,
        _uiState
    ) { surahs, state ->
        val q = state.surahQuery.trim().lowercase()
        surahs.filter { surah ->
            val matchesFilter = when (state.surahFilter) {
                SurahFilter.ALL -> true
                SurahFilter.MAKKIYAH -> surah.revelationType == RevelationType.MAKKIYAH
                SurahFilter.MADANIYAH -> surah.revelationType == RevelationType.MADANIYAH
            }
            val matchesQuery = q.isEmpty() ||
                surah.number.toString() == q ||
                surah.nameLatin.lowercase().contains(q) ||
                surah.nameMeaning.lowercase().contains(q) ||
                surah.nameArabic.contains(q)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarks: StateFlow<List<QuranBookmark>> = repository.bookmarksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarkCollections: StateFlow<List<String>> = bookmarks
        .map { list ->
            listOf("Semua") + list.map { it.collectionName.ifBlank { QuranBookmark.DEFAULT_BOOKMARK_COLLECTION } }
                .distinct()
                .sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf("Semua"))

    val filteredBookmarks: StateFlow<List<QuranBookmark>> = combine(
        bookmarks,
        _uiState
    ) { list, state ->
        val q = state.bookmarkQuery.trim().lowercase()
        val selectedColl = state.selectedBookmarkCollection
        list.filter { item ->
            val matchesColl = selectedColl == "Semua" ||
                item.collectionName.equals(selectedColl, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                item.surahNameLatin.lowercase().contains(q) ||
                item.translationId.lowercase().contains(q) ||
                item.note.lowercase().contains(q) ||
                item.label.lowercase().contains(q) ||
                item.collectionName.lowercase().contains(q) ||
                "${item.surahNumber}:${item.ayahNumber}" == q
            matchesColl && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeKhatamPlan: StateFlow<KhatamPlan?> = quranProRepository.observeActiveKhatamPlan()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val memorizationActiveCount: StateFlow<Int> = quranProRepository.observeAllMemorizationProgress()
        .map { items ->
            items.count {
                it.status == MemorizationStatus.SEDANG_DIHAFAL ||
                    it.status == MemorizationStatus.SUDAH_LANCAR
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val latestHistory: StateFlow<ReadingHistoryItem?> = repository.latestHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val audioState: StateFlow<AudioPlayerState> = audioManager.state

    private var searchJob: Job? = null

    init {
        loadSurahs(forceRefresh = false)
    }

    fun loadSurahs(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSurahs = true, surahLoadError = null) }
            val result = repository.ensureSurahsLoaded(forceRefresh = forceRefresh)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoadingSurahs = false, surahLoadError = null) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingSurahs = false,
                            surahLoadError = error.localizedMessage ?: "Gagal memuat daftar surah"
                        )
                    }
                }
            )
        }
    }

    fun setActiveSubTab(tab: QuranSubTab) {
        _uiState.update { it.copy(activeSubTab = tab) }
    }

    fun onSurahQueryChange(query: String) {
        _uiState.update { it.copy(surahQuery = query) }
    }

    fun onSurahFilterChange(filter: SurahFilter) {
        _uiState.update { it.copy(surahFilter = filter) }
    }

    fun onBookmarkQueryChange(query: String) {
        _uiState.update { it.copy(bookmarkQuery = query) }
    }

    fun onBookmarkCollectionChange(collection: String) {
        _uiState.update { it.copy(selectedBookmarkCollection = collection) }
    }

    fun onVerseQueryChange(query: String) {
        _uiState.update { it.copy(verseQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(
                    isSearchingVerses = false,
                    verseSearchResults = emptyList(),
                    verseSearchError = null,
                    hasSearchedVerses = false
                )
            }
            return
        }
        val isReference = Regex("^\\d{1,3}\\s*[:\\s]\\s*\\d{1,3}$").matches(trimmed)
        if (!isReference && trimmed.length < 3) return

        searchJob = viewModelScope.launch {
            delay(450L)
            executeVerseSearch(trimmed)
        }
    }

    fun submitVerseSearch() {
        searchJob?.cancel()
        val trimmed = _uiState.value.verseQuery.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            executeVerseSearch(trimmed)
        }
    }

    private suspend fun executeVerseSearch(query: String) {
        _uiState.update {
            it.copy(
                isSearchingVerses = true,
                verseSearchError = null,
                hasSearchedVerses = true
            )
        }
        val result = repository.searchVerses(query)
        result.fold(
            onSuccess = { matches ->
                _uiState.update {
                    it.copy(
                        isSearchingVerses = false,
                        verseSearchResults = matches,
                        verseSearchError = null
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        isSearchingVerses = false,
                        verseSearchResults = emptyList(),
                        verseSearchError = error.localizedMessage ?: "Pencarian ayat gagal"
                    )
                }
            }
        )
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch {
            repository.deleteBookmarkById(id)
        }
    }

    fun updateBookmarkNote(bookmark: QuranBookmark, note: String) {
        viewModelScope.launch {
            repository.updateBookmarkNote(bookmark, note)
        }
    }

    fun updateBookmarkDetails(
        bookmark: QuranBookmark,
        note: String,
        collectionName: String,
        label: String
    ) {
        viewModelScope.launch {
            repository.updateBookmarkDetails(bookmark, note, collectionName, label)
        }
    }

    fun toggleAudioPlayPause() = audioManager.togglePlayPause()
    fun nextAyah() = audioManager.nextAyah()
    fun previousAyah() = audioManager.previousAyah()
    fun nextSurahAudio() = audioManager.nextSurah()
    fun cycleRepeatMode() = audioManager.cycleRepeatMode()
    fun cyclePlaybackSpeed() {
        audioManager.cyclePlaybackSpeed()
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(playbackSpeed = audioManager.state.value.playbackSpeed) }
        }
    }
    fun setReciter(reciter: ReciterOption) {
        audioManager.setReciter(reciter)
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(reciter = reciter) }
        }
    }
    fun seekAudioTo(posMs: Int) = audioManager.seekTo(posMs)
    fun stopAudio() = audioManager.stop()
}
