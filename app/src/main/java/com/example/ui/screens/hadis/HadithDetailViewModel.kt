package com.example.ui.screens.hadis

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.ArabicFontChoice
import com.example.core.model.HadithItem
import com.example.data.local.HadithReaderSettings
import com.example.data.repository.HadithRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HadithDetailUiState(
    val bookKey: String = "",
    val hadithNumber: String = "",
    val hadith: HadithItem? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class HadithDetailViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val repository = container.hadithRepository
    private val settingsRepository = container.hadithSettingsRepository

    private val _uiState = MutableStateFlow(HadithDetailUiState())
    val uiState: StateFlow<HadithDetailUiState> = _uiState.asStateFlow()

    val settings: StateFlow<HadithReaderSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HadithReaderSettings())

    val isBookmarked: StateFlow<Boolean> = combine(
        repository.bookmarksFlow,
        _uiState
    ) { list, state ->
        val targetId = HadithRepository.bookmarkId(state.bookKey, state.hadithNumber)
        list.any { it.id == targetId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private var loadedKey: String = ""

    fun loadHadith(bookKey: String, hadithNumber: String, forceRefresh: Boolean = false) {
        val key = "$bookKey:$hadithNumber"
        if (key == loadedKey && !forceRefresh && _uiState.value.hadith != null) {
            return
        }
        loadedKey = key

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    bookKey = bookKey,
                    hadithNumber = hadithNumber,
                    isLoading = true,
                    errorMessage = null
                )
            }

            val result = repository.getOrFetchHadith(bookKey, hadithNumber)
            result.fold(
                onSuccess = { item ->
                    _uiState.update {
                        it.copy(
                            bookKey = bookKey,
                            hadithNumber = hadithNumber,
                            hadith = item,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    repository.recordReadingHistory(item)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            bookKey = bookKey,
                            hadithNumber = hadithNumber,
                            hadith = null,
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Gagal memuat detail hadis"
                        )
                    }
                }
            )
        }
    }

    fun toggleBookmark() {
        val item = _uiState.value.hadith ?: return
        viewModelScope.launch {
            if (isBookmarked.value) {
                repository.removeBookmark(item.bookKey, item.hadithNumber)
            } else {
                repository.toggleBookmark(item)
            }
        }
    }

    fun updateArabicSize(sizeSp: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(arabicFontSizeSp = sizeSp) }
        }
    }

    fun updateTranslationSize(sizeSp: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(translationFontSizeSp = sizeSp) }
        }
    }

    fun updateArabicFont(font: ArabicFontChoice) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(arabicFont = font) }
        }
    }
}
