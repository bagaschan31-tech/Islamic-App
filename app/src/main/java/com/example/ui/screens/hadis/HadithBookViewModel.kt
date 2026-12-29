package com.example.ui.screens.hadis

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.HadithCollectionInfo
import com.example.core.model.HadithItem
import com.example.core.model.HadithSectionInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HadithBookUiState(
    val bookKey: String = "",
    val collection: HadithCollectionInfo? = null,
    val sections: List<HadithSectionInfo> = emptyList(),
    val selectedSectionNumber: Int = 1,
    val allHadithsInSection: List<HadithItem> = emptyList(),
    val visibleLimit: Int = 25,
    val filterQuery: String = "",
    val jumpNumberInput: String = "",
    val isLoadingSections: Boolean = true,
    val isLoadingHadiths: Boolean = false,
    val errorMessage: String? = null
) {
    val visibleHadiths: List<HadithItem>
        get() {
            val q = filterQuery.trim().lowercase()
            val filtered = if (q.isEmpty()) {
                allHadithsInSection
            } else {
                allHadithsInSection.filter {
                    it.hadithNumber == q ||
                        it.indonesianText.lowercase().contains(q) ||
                        it.englishText.lowercase().contains(q) ||
                        it.arabicText.contains(q)
                }
            }
            return filtered.take(visibleLimit)
        }

    val hasMoreToShow: Boolean
        get() {
            val q = filterQuery.trim().lowercase()
            val totalFiltered = if (q.isEmpty()) {
                allHadithsInSection.size
            } else {
                allHadithsInSection.count {
                    it.hadithNumber == q ||
                        it.indonesianText.lowercase().contains(q) ||
                        it.englishText.lowercase().contains(q) ||
                        it.arabicText.contains(q)
                }
            }
            return visibleLimit < totalFiltered
        }
}

class HadithBookViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val repository = container.hadithRepository

    private val _uiState = MutableStateFlow(HadithBookUiState())
    val uiState: StateFlow<HadithBookUiState> = _uiState.asStateFlow()

    private var loadedBookKey: String = ""

    fun loadBook(bookKey: String, forceRefresh: Boolean = false) {
        if (bookKey == loadedBookKey && !forceRefresh && _uiState.value.sections.isNotEmpty()) {
            return
        }
        loadedBookKey = bookKey

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    bookKey = bookKey,
                    isLoadingSections = true,
                    errorMessage = null
                )
            }

            if (repository.getCollectionInfo(bookKey) == null) {
                repository.ensureCollectionsLoaded(forceRefresh = false)
            }
            val collection = repository.getCollectionInfo(bookKey)
            val sectionsResult = repository.ensureBookSectionsLoaded(bookKey)

            sectionsResult.fold(
                onSuccess = { sections ->
                    val nonEmptySections = sections.filter { it.title.isNotBlank() || collection?.hasSections == false }
                        .ifEmpty { sections }
                    val defaultSection = nonEmptySections.firstOrNull { it.sectionNumber > 0 }?.sectionNumber
                        ?: nonEmptySections.firstOrNull()?.sectionNumber
                        ?: 1

                    _uiState.update {
                        it.copy(
                            bookKey = bookKey,
                            collection = collection,
                            sections = nonEmptySections,
                            selectedSectionNumber = defaultSection,
                            isLoadingSections = false,
                            errorMessage = null
                        )
                    }
                    loadSection(bookKey, defaultSection, forceRefresh = forceRefresh)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            bookKey = bookKey,
                            collection = collection,
                            isLoadingSections = false,
                            errorMessage = err.localizedMessage ?: "Gagal memuat bab kitab"
                        )
                    }
                }
            )
        }
    }

    fun selectSection(sectionNumber: Int) {
        val key = _uiState.value.bookKey
        if (key.isBlank()) return
        _uiState.update {
            it.copy(
                selectedSectionNumber = sectionNumber,
                visibleLimit = 25,
                filterQuery = ""
            )
        }
        loadSection(key, sectionNumber, forceRefresh = false)
    }

    fun loadSection(bookKey: String, sectionNumber: Int, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHadiths = true, errorMessage = null) }
            val result = repository.ensureSectionHadithsLoaded(
                bookKey = bookKey,
                sectionNumber = sectionNumber,
                forceRefresh = forceRefresh
            )
            result.fold(
                onSuccess = { hadiths ->
                    _uiState.update {
                        it.copy(
                            allHadithsInSection = hadiths,
                            isLoadingHadiths = false,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            allHadithsInSection = emptyList(),
                            isLoadingHadiths = false,
                            errorMessage = err.localizedMessage ?: "Gagal memuat hadis pada bab ini"
                        )
                    }
                }
            )
        }
    }

    fun loadMoreInSection() {
        _uiState.update { it.copy(visibleLimit = it.visibleLimit + 25) }
    }

    fun onFilterQueryChange(query: String) {
        _uiState.update { it.copy(filterQuery = query, visibleLimit = 25) }
    }

    fun onJumpNumberInputChange(input: String) {
        _uiState.update { it.copy(jumpNumberInput = input.filter { ch -> ch.isDigit() || ch == '.' }) }
    }
}
