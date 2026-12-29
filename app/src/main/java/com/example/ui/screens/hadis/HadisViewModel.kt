package com.example.ui.screens.hadis

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.DailyHadithItem
import com.example.core.model.HadithBookmark
import com.example.core.model.HadithCollectionInfo
import com.example.core.model.HadithHistoryItem
import com.example.core.model.HadithSearchResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HadisSubTab {
    BOOKS,
    SEARCH,
    BOOKMARKS
}

data class HadisLibraryUiState(
    val activeSubTab: HadisSubTab = HadisSubTab.BOOKS,
    val bookFilterQuery: String = "",
    val selectedLanguageFilter: String = "Semua",
    val isLoadingCollections: Boolean = true,
    val collectionsError: String? = null,
    val isLoadingDaily: Boolean = true,
    val dailyHadith: DailyHadithItem? = null,
    val dailyError: String? = null,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val searchResults: List<HadithSearchResult> = emptyList()
)

class HadisViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val repository = container.hadithRepository

    private val _uiState = MutableStateFlow(HadisLibraryUiState())
    val uiState: StateFlow<HadisLibraryUiState> = _uiState.asStateFlow()

    val allCollections: StateFlow<List<HadithCollectionInfo>> = repository.collectionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredCollections: StateFlow<List<HadithCollectionInfo>> = combine(
        allCollections,
        _uiState
    ) { collections, state ->
        val q = state.bookFilterQuery.trim().lowercase()
        val lang = state.selectedLanguageFilter
        collections.filter { col ->
            val matchesQuery = q.isEmpty() ||
                col.name.lowercase().contains(q) ||
                col.bookKey.lowercase().contains(q)
            val matchesLang = when (lang) {
                "Indonesia" -> col.indonesianEdition != null
                "Arab" -> col.arabicEdition != null
                "Inggris" -> col.englishEdition != null
                else -> true
            }
            matchesQuery && matchesLang
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarks: StateFlow<List<HadithBookmark>> = repository.bookmarksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val latestHistory: StateFlow<HadithHistoryItem?> = repository.latestHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var searchJob: Job? = null

    init {
        loadCollections(forceRefresh = false)
        loadDailyHadith(forceRefresh = false)
    }

    fun loadCollections(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCollections = true, collectionsError = null) }
            val result = repository.ensureCollectionsLoaded(forceRefresh = forceRefresh)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoadingCollections = false, collectionsError = null) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingCollections = false,
                            collectionsError = err.localizedMessage ?: "Gagal memuat daftar kitab hadis"
                        )
                    }
                }
            )
        }
    }

    fun loadDailyHadith(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDaily = true, dailyError = null) }
            val result = repository.ensureDailyHadithLoaded(forceRefresh = forceRefresh)
            result.fold(
                onSuccess = { daily ->
                    _uiState.update {
                        it.copy(
                            isLoadingDaily = false,
                            dailyHadith = daily,
                            dailyError = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingDaily = false,
                            dailyError = err.localizedMessage ?: "Gagal memuat hadis harian"
                        )
                    }
                }
            )
        }
    }

    fun setActiveSubTab(tab: HadisSubTab) {
        _uiState.update { it.copy(activeSubTab = tab) }
    }

    fun onBookFilterQueryChange(query: String) {
        _uiState.update { it.copy(bookFilterQuery = query) }
    }

    fun onLanguageFilterChange(language: String) {
        _uiState.update { it.copy(selectedLanguageFilter = language) }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(
                    isSearching = false,
                    hasSearched = false,
                    searchResults = emptyList()
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(320L)
            executeSearch(trimmed)
        }
    }

    fun submitSearch() {
        searchJob?.cancel()
        val trimmed = _uiState.value.searchQuery.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            executeSearch(trimmed)
        }
    }

    private suspend fun executeSearch(query: String) {
        _uiState.update { it.copy(isSearching = true, hasSearched = true) }

        // Support direct "bookKey number" lookup (e.g., "bukhari 1" or "muslim:12")
        val directRef = Regex("^([a-zA-Z]+)\\s*[:\\s]\\s*(\\d+)$").matchEntire(query)
        if (directRef != null) {
            val bookKey = directRef.groupValues[1].lowercase()
            val num = directRef.groupValues[2]
            val fetched = repository.getOrFetchHadith(bookKey, num).getOrNull()
            if (fetched != null) {
                val snippet = fetched.bestTranslationText.ifBlank { fetched.arabicText }.take(150)
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchResults = listOf(
                            HadithSearchResult(
                                hadith = fetched,
                                matchedSnippet = snippet,
                                isFromLocalCache = false
                            )
                        )
                    )
                }
                return
            }
        }

        val localResults = repository.searchLocalCache(query)
        _uiState.update {
            it.copy(
                isSearching = false,
                searchResults = localResults
            )
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch {
            repository.deleteBookmarkById(id)
        }
    }
}
