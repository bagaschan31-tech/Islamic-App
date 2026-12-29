package com.example.ui.screens.quran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.ArabicHideLevel
import com.example.core.model.AudioPlayerState
import com.example.core.model.AyahItem
import com.example.core.model.MemorizationProgressItem
import com.example.core.model.MemorizationStatus
import com.example.core.model.ReciterOption
import com.example.core.model.SurahInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MemorizationUiState(
    val selectedSurahNumber: Int = 1,
    val selectedSurah: SurahInfo? = null,
    val allAyahsInSurah: List<AyahItem> = emptyList(),
    val startAyah: Int = 1,
    val endAyah: Int = 7,
    val hideLevel: ArabicHideLevel = ArabicHideLevel.SHOW_ALL,
    val hideTranslation: Boolean = true,
    val revealedAyahNumbers: Set<Int> = emptySet(),
    val selectedStatus: MemorizationStatus = MemorizationStatus.SEDANG_DIHAFAL,
    val notesInput: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
) {
    val activeRangeAyahs: List<AyahItem>
        get() = allAyahsInSurah.filter { it.ayahNumber in startAyah..endAyah }
}

class MemorizationViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val quranRepository = container.quranRepository
    private val quranProRepository = container.quranProRepository
    private val settingsRepository = container.quranSettingsRepository
    private val audioManager = container.audioPlayerManager

    private val _uiState = MutableStateFlow(MemorizationUiState())
    val uiState: StateFlow<MemorizationUiState> = _uiState.asStateFlow()

    val allSurahs: StateFlow<List<SurahInfo>> = quranRepository.surahsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedMemorizationItems: StateFlow<List<MemorizationProgressItem>> =
        quranProRepository.observeAllMemorizationProgress()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.example.core.model.QuranReaderSettings())

    val audioState: StateFlow<AudioPlayerState> = audioManager.state

    init {
        viewModelScope.launch {
            quranRepository.ensureSurahsLoaded(forceRefresh = false)
            selectSurah(1)
        }
    }

    fun selectSurah(
        surahNumber: Int,
        initialStartAyah: Int = 1,
        initialEndAyah: Int? = null
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedSurahNumber = surahNumber,
                    isLoading = true,
                    errorMessage = null,
                    revealedAyahNumbers = emptySet()
                )
            }
            if (quranRepository.getSurahInfo(surahNumber) == null) {
                quranRepository.ensureSurahsLoaded(forceRefresh = false)
            }
            val surahInfo = quranRepository.getSurahInfo(surahNumber)
            val result = quranRepository.ensureSurahAyahsLoaded(surahNumber)
            result.fold(
                onSuccess = { ayahs ->
                    val maxAyah = ayahs.size.coerceAtLeast(1)
                    val safeStart = initialStartAyah.coerceIn(1, maxAyah)
                    val defaultEnd = initialEndAyah ?: (safeStart + 6).coerceAtMost(maxAyah)
                    val safeEnd = defaultEnd.coerceIn(safeStart, maxAyah)
                    val existing = savedMemorizationItems.value.firstOrNull {
                        it.surahNumber == surahNumber && it.startAyah == safeStart && it.endAyah == safeEnd
                    }
                    _uiState.update {
                        it.copy(
                            selectedSurahNumber = surahNumber,
                            selectedSurah = surahInfo,
                            allAyahsInSurah = ayahs,
                            startAyah = safeStart,
                            endAyah = safeEnd,
                            selectedStatus = existing?.status ?: it.selectedStatus,
                            notesInput = existing?.notes ?: "",
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            selectedSurahNumber = surahNumber,
                            selectedSurah = surahInfo,
                            allAyahsInSurah = emptyList(),
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Gagal memuat ayat surah."
                        )
                    }
                }
            )
        }
    }

    fun updateAyahRange(startAyah: Int, endAyah: Int) {
        val maxAyah = _uiState.value.allAyahsInSurah.size.coerceAtLeast(1)
        val safeStart = startAyah.coerceIn(1, maxAyah)
        val safeEnd = endAyah.coerceIn(safeStart, maxAyah)
        _uiState.update {
            it.copy(
                startAyah = safeStart,
                endAyah = safeEnd,
                revealedAyahNumbers = emptySet()
            )
        }
    }

    fun setHideLevel(level: ArabicHideLevel) {
        _uiState.update { it.copy(hideLevel = level, revealedAyahNumbers = emptySet()) }
    }

    fun setHideTranslation(hide: Boolean) {
        _uiState.update { it.copy(hideTranslation = hide) }
    }

    fun toggleRevealAyah(ayahNumber: Int) {
        _uiState.update { state ->
            val updated = if (ayahNumber in state.revealedAyahNumbers) {
                state.revealedAyahNumbers - ayahNumber
            } else {
                state.revealedAyahNumbers + ayahNumber
            }
            state.copy(revealedAyahNumbers = updated)
        }
    }

    fun setSelectedStatus(status: MemorizationStatus) {
        _uiState.update { it.copy(selectedStatus = status) }
    }

    fun updateNotesInput(notes: String) {
        _uiState.update { it.copy(notesInput = notes) }
    }

    fun saveCurrentProgress() {
        val state = _uiState.value
        val surah = state.selectedSurah ?: return
        viewModelScope.launch {
            val result = quranProRepository.saveMemorizationProgress(
                surah = surah,
                startAyah = state.startAyah,
                endAyah = state.endAyah,
                status = state.selectedStatus,
                notes = state.notesInput
            )
            _uiState.update {
                it.copy(
                    feedbackMessage = result.fold(
                        onSuccess = { saved ->
                            "Progres hafalan ${saved.surahNameLatin} (${saved.startAyah}–${saved.endAyah}) disimpan: ${saved.status.displayLabel}."
                        },
                        onFailure = { err -> err.localizedMessage ?: "Gagal menyimpan progres hafalan." }
                    )
                )
            }
        }
    }

    fun loadSavedRange(item: MemorizationProgressItem) {
        _uiState.update {
            it.copy(
                selectedStatus = item.status,
                notesInput = item.notes
            )
        }
        selectSurah(
            surahNumber = item.surahNumber,
            initialStartAyah = item.startAyah,
            initialEndAyah = item.endAyah
        )
    }

    fun cycleSavedItemStatus(item: MemorizationProgressItem) {
        val next = when (item.status) {
            MemorizationStatus.BELUM_DIPELAJARI -> MemorizationStatus.SEDANG_DIHAFAL
            MemorizationStatus.SEDANG_DIHAFAL -> MemorizationStatus.SUDAH_LANCAR
            MemorizationStatus.SUDAH_LANCAR -> MemorizationStatus.BELUM_DIPELAJARI
        }
        viewModelScope.launch {
            quranProRepository.updateMemorizationStatus(item, next)
        }
    }

    fun deleteSavedItem(id: String) {
        viewModelScope.launch {
            quranProRepository.deleteMemorizationProgress(id)
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun playRangeLoop() {
        val state = _uiState.value
        val surah = state.selectedSurah ?: return
        if (state.allAyahsInSurah.isEmpty()) return
        audioManager.playAyahRange(
            surah = surah,
            ayahs = state.allAyahsInSurah,
            startAyah = state.startAyah,
            endAyah = state.endAyah,
            reciter = settings.value.reciter,
            speed = settings.value.playbackSpeed
        )
    }

    fun loopSingleAyah(ayahNumber: Int) {
        val state = _uiState.value
        val surah = state.selectedSurah ?: return
        if (state.allAyahsInSurah.isEmpty()) return
        audioManager.playAyahRange(
            surah = surah,
            ayahs = state.allAyahsInSurah,
            startAyah = ayahNumber,
            endAyah = ayahNumber,
            reciter = settings.value.reciter,
            speed = settings.value.playbackSpeed
        )
    }

    fun toggleAudioPlayPause() = audioManager.togglePlayPause()
    fun previousAyah() = audioManager.previousAyah()
    fun nextAyah() = audioManager.nextAyah()
    fun nextSurahAudio() = audioManager.nextSurah()
    fun cycleRepeatMode() = audioManager.cycleRepeatMode()
    fun seekAudioTo(posMs: Int) = audioManager.seekTo(posMs)
    fun stopAudio() = audioManager.stop()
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
}

fun maskArabicTextForMemorization(arabicText: String, hideLevel: ArabicHideLevel): String {
    val trimmed = arabicText.trim()
    if (trimmed.isEmpty()) return trimmed
    return when (hideLevel) {
        ArabicHideLevel.SHOW_ALL -> trimmed
        ArabicHideLevel.HIDE_ALL -> "••••••••••••"
        ArabicHideLevel.FIRST_WORD_ONLY -> {
            val words = trimmed.split(Regex("\\s+"))
            if (words.size <= 1) trimmed
            else words.first() + " " + words.drop(1).joinToString(" ") { "••••" }
        }
        ArabicHideLevel.HIDE_ENDING -> {
            val words = trimmed.split(Regex("\\s+"))
            if (words.size <= 2) words.first() + " ••••"
            else {
                val visibleCount = ((words.size + 1) / 2).coerceAtLeast(1)
                val head = words.take(visibleCount).joinToString(" ")
                val tail = words.drop(visibleCount).joinToString(" ") { "••••" }
                "$head $tail"
            }
        }
    }
}
