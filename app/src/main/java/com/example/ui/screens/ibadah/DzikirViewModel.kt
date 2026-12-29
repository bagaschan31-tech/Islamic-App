package com.example.ui.screens.ibadah

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.DzikirFavoriteItem
import com.example.core.model.DzikirItem
import com.example.core.model.DzikirItemProgress
import com.example.core.model.DzikirMode
import com.example.data.ibadah.IbadahContentCatalog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DzikirViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val repository = container.ibadahRepository

    private val _mode = MutableStateFlow(DzikirMode.PAGI)
    val mode: StateFlow<DzikirMode> = _mode.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _items = MutableStateFlow<List<DzikirItem>>(IbadahContentCatalog.morningDzikir)
    val items: StateFlow<List<DzikirItem>> = _items.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val progressMap: StateFlow<Map<String, DzikirItemProgress>> = _mode
        .flatMapLatest { activeMode ->
            repository.observeDzikirProgress(activeMode)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    val favoriteKeys: StateFlow<Set<String>> = repository.dzikirFavoritesFlow
        .map { list: List<DzikirFavoriteItem> -> list.map { it.itemKey }.toSet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    private var hasInitializedResumeIndex = false

    fun setMode(mode: DzikirMode) {
        if (_mode.value != mode) {
            _mode.value = mode
            _items.value = IbadahContentCatalog.dzikirByMode(mode)
            _currentIndex.value = 0
            hasInitializedResumeIndex = false
        }
    }

    fun resumeFirstIncompleteIfNeeded(progress: Map<String, DzikirItemProgress>) {
        if (hasInitializedResumeIndex || progress.isEmpty()) return
        hasInitializedResumeIndex = true
        val idx = _items.value.indexOfFirst { item ->
            progress[item.id]?.isCompleted != true
        }
        if (idx >= 0) {
            _currentIndex.value = idx
        }
    }

    fun selectIndex(index: Int) {
        val maxIdx = (_items.value.size - 1).coerceAtLeast(0)
        _currentIndex.value = index.coerceIn(0, maxIdx)
    }

    fun goNext() {
        selectIndex(_currentIndex.value + 1)
    }

    fun goPrevious() {
        selectIndex(_currentIndex.value - 1)
    }

    fun incrementItem(item: DzikirItem) {
        viewModelScope.launch {
            repository.incrementDzikirItem(item)
        }
    }

    fun toggleItemCompleted(item: DzikirItem, currentlyCompleted: Boolean) {
        viewModelScope.launch {
            repository.markDzikirItemCompleted(item, completed = !currentlyCompleted)
        }
    }

    fun toggleFavorite(item: DzikirItem) {
        viewModelScope.launch {
            repository.toggleDzikirFavorite(item)
        }
    }

    fun resetSession() {
        viewModelScope.launch {
            repository.resetDzikirSession(_mode.value)
            _currentIndex.value = 0
            hasInitializedResumeIndex = true
        }
    }
}
