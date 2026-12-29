package com.example.ui.screens.ibadah

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.ArabicFontChoice
import com.example.core.model.DoaBookmarkItem
import com.example.core.model.DoaCategory
import com.example.core.model.DoaHistoryItem
import com.example.core.model.DoaItem
import com.example.core.model.DzikirFavoriteItem
import com.example.data.ibadah.IbadahContentCatalog
import com.example.data.local.IbadahSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DoaLibraryTab {
    ALL,
    FEATURED,
    FAVORITES,
    HISTORY
}

data class DoaLibraryUiState(
    val activeTab: DoaLibraryTab = DoaLibraryTab.ALL,
    val selectedCategory: DoaCategory? = null,
    val searchQuery: String = ""
)

class DoaViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val repository = container.ibadahRepository
    private val settingsRepository = container.ibadahSettingsRepository

    private val _uiState = MutableStateFlow(DoaLibraryUiState())
    val uiState: StateFlow<DoaLibraryUiState> = _uiState.asStateFlow()

    val bookmarks: StateFlow<List<DoaBookmarkItem>> = repository.doaBookmarksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val history: StateFlow<List<DoaHistoryItem>> = repository.doaHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dzikirFavorites: StateFlow<List<DzikirFavoriteItem>> = repository.dzikirFavoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<IbadahSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IbadahSettings())

    val filteredDoas: StateFlow<List<DoaItem>> = combine(
        _uiState,
        repository.doaBookmarksFlow
    ) { state, _ ->
        val q = state.searchQuery.trim().lowercase()
        IbadahContentCatalog.dailyDoas.filter { doa ->
            val matchesTab = when (state.activeTab) {
                DoaLibraryTab.FEATURED -> doa.isFeatured
                else -> true
            }
            val matchesCategory = state.selectedCategory == null || doa.category == state.selectedCategory
            val matchesQuery = q.isEmpty() ||
                doa.title.lowercase().contains(q) ||
                doa.category.displayName.lowercase().contains(q) ||
                doa.translation.lowercase().contains(q) ||
                doa.transliteration.lowercase().contains(q) ||
                doa.arabicText.contains(q) ||
                doa.reference.lowercase().contains(q)
            matchesTab && matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IbadahContentCatalog.dailyDoas)

    fun initFeaturedMode(featuredOnly: Boolean) {
        if (featuredOnly) {
            _uiState.update { it.copy(activeTab = DoaLibraryTab.FEATURED, selectedCategory = null) }
        }
    }

    fun selectTab(tab: DoaLibraryTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectCategory(category: DoaCategory?) {
        _uiState.update {
            it.copy(
                selectedCategory = if (it.selectedCategory == category) null else category
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleDoaBookmark(doa: DoaItem) {
        viewModelScope.launch {
            repository.toggleDoaBookmark(doa)
        }
    }

    fun removeDoaBookmark(doaId: String) {
        viewModelScope.launch {
            repository.removeDoaBookmark(doaId)
        }
    }

    fun recordDoaOpened(doa: DoaItem) {
        viewModelScope.launch {
            repository.recordDoaOpened(doa)
        }
    }

    fun updateDoaArabicSize(sizeSp: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(doaArabicFontSizeSp = sizeSp) }
        }
    }

    fun updateDoaTranslationSize(sizeSp: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(doaTranslationFontSizeSp = sizeSp) }
        }
    }

    fun updateDoaArabicFont(font: ArabicFontChoice) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(doaArabicFont = font) }
        }
    }
}
