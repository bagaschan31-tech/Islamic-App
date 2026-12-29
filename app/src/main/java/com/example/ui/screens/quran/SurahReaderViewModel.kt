package com.example.ui.screens.quran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.ArabicFontChoice
import com.example.core.model.AudioPlayerState
import com.example.core.model.AyahItem
import com.example.core.model.AyahTafsirItem
import com.example.core.model.AyahTajweedData
import com.example.core.model.QuranBookmark
import com.example.core.model.QuranReaderSettings
import com.example.core.model.ReaderThemeOverride
import com.example.core.model.ReciterOption
import com.example.core.model.SurahAudioDownloadStatus
import com.example.core.model.SurahInfo
import com.example.core.model.TafsirSourceOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TafsirSheetState(
    val isVisible: Boolean = false,
    val ayah: AyahItem? = null,
    val selectedSource: TafsirSourceOption = TafsirSourceOption.MUNTAKHAB_ID,
    val isLoading: Boolean = false,
    val tafsirItem: AyahTafsirItem? = null,
    val errorMessage: String? = null
)

data class SurahReaderUiState(
    val surahNumber: Int = 1,
    val surahInfo: SurahInfo? = null,
    val ayahs: List<AyahItem> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isTajweedLoading: Boolean = false,
    val tajweedError: String? = null,
    val surahAudioStatus: SurahAudioDownloadStatus? = null,
    val isDownloadingAudio: Boolean = false,
    val audioDownloadCompleted: Int = 0,
    val audioDownloadTotal: Int = 0,
    val surahAudioMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class SurahReaderViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val repository = container.quranRepository
    private val worshipTrackerRepository = container.worshipTrackerRepository
    private val settingsRepository = container.quranSettingsRepository
    private val audioManager = container.audioPlayerManager

    private val _uiState = MutableStateFlow(SurahReaderUiState())
    val uiState: StateFlow<SurahReaderUiState> = _uiState.asStateFlow()

    private val _tafsirSheetState = MutableStateFlow(TafsirSheetState())
    val tafsirSheetState: StateFlow<TafsirSheetState> = _tafsirSheetState.asStateFlow()

    private val activeSurahFlow = MutableStateFlow(1)

    val settings: StateFlow<QuranReaderSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuranReaderSettings())

    val audioState: StateFlow<AudioPlayerState> = audioManager.state

    val tajweedByAyah: StateFlow<Map<Int, AyahTajweedData>> = activeSurahFlow
        .flatMapLatest { surahNum ->
            repository.observeTajweed(surahNum).map { list ->
                list.associateBy { it.ayahNumber }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val bookmarksForCurrentSurah: StateFlow<Map<Int, QuranBookmark>> =
        repository.bookmarksFlow
            .map { all ->
                val surahNum = _uiState.value.surahNumber
                all.filter { it.surahNumber == surahNum }.associateBy { it.ayahNumber }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private var loadedSurahNumber: Int = -1
    private val sessionRecordedAyahKeys = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { latest ->
                audioManager.setAutoAdvance(latest.autoAdvanceAudio)
            }
        }
    }

    fun loadSurah(surahNumber: Int, initialAyah: Int = 1, forceRefresh: Boolean = false) {
        activeSurahFlow.value = surahNumber
        if (surahNumber == loadedSurahNumber && !forceRefresh && _uiState.value.ayahs.isNotEmpty()) {
            refreshCurrentSurahAudioStatus()
            if (settings.value.showTajweed) {
                loadTajweedForCurrentSurah()
            }
            return
        }
        loadedSurahNumber = surahNumber

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    surahNumber = surahNumber,
                    isLoading = true,
                    errorMessage = null,
                    tajweedError = null,
                    surahAudioMessage = null
                )
            }

            if (repository.getSurahInfo(surahNumber) == null) {
                repository.ensureSurahsLoaded(forceRefresh = false)
            }
            val surahInfo = repository.getSurahInfo(surahNumber)

            val ayahsResult = repository.ensureSurahAyahsLoaded(
                surahNumber = surahNumber,
                forceRefresh = forceRefresh
            )

            ayahsResult.fold(
                onSuccess = { ayahs ->
                    val audioStatus = withContext(Dispatchers.IO) {
                        audioManager.inspectSurahAudioStatus(
                            surahNumber = surahNumber,
                            ayahs = ayahs,
                            reciter = settings.value.reciter
                        )
                    }
                    _uiState.update {
                        it.copy(
                            surahNumber = surahNumber,
                            surahInfo = surahInfo,
                            ayahs = ayahs,
                            isLoading = false,
                            errorMessage = null,
                            surahAudioStatus = audioStatus
                        )
                    }
                    if (surahInfo != null && ayahs.isNotEmpty()) {
                        repository.recordReadingPosition(surahInfo, initialAyah)
                    }
                    if (settings.value.showTajweed) {
                        loadTajweedForCurrentSurah(forceRefresh = forceRefresh)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            surahNumber = surahNumber,
                            surahInfo = surahInfo,
                            ayahs = emptyList(),
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Gagal memuat ayat surah"
                        )
                    }
                }
            )
        }
    }

    fun loadTajweedForCurrentSurah(forceRefresh: Boolean = false) {
        val surahNumber = _uiState.value.surahNumber
        viewModelScope.launch {
            _uiState.update { it.copy(isTajweedLoading = true, tajweedError = null) }
            val result = repository.ensureSurahTajweedLoaded(surahNumber, forceRefresh = forceRefresh)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isTajweedLoading = false, tajweedError = null) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isTajweedLoading = false,
                            tajweedError = err.localizedMessage
                                ?: "Markup tajwid belum tersedia offline. Menampilkan teks Arab Uthmani standar."
                        )
                    }
                }
            )
        }
    }

    fun openTafsirForAyah(ayah: AyahItem, sourceOverride: TafsirSourceOption? = null) {
        val targetSource = sourceOverride ?: TafsirSourceOption.fromKey(settings.value.preferredTafsirSourceKey)
        viewModelScope.launch {
            _tafsirSheetState.value = TafsirSheetState(
                isVisible = true,
                ayah = ayah,
                selectedSource = targetSource,
                isLoading = true,
                tafsirItem = null,
                errorMessage = null
            )

            // Check cache immediately first
            val cached = repository.getCachedTafsirForAyah(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                sourceKey = targetSource.key
            )
            if (cached != null && cached.tafsirText.isNotBlank()) {
                _tafsirSheetState.update {
                    it.copy(isLoading = false, tafsirItem = cached, errorMessage = null)
                }
                return@launch
            }

            val result = repository.ensureSurahTafsirLoaded(
                surahNumber = ayah.surahNumber,
                source = targetSource
            )
            result.fold(
                onSuccess = { items ->
                    val match = items.firstOrNull { it.ayahNumber == ayah.ayahNumber }
                    if (match != null && match.tafsirText.isNotBlank()) {
                        _tafsirSheetState.update {
                            it.copy(isLoading = false, tafsirItem = match, errorMessage = null)
                        }
                    } else {
                        _tafsirSheetState.update {
                            it.copy(
                                isLoading = false,
                                tafsirItem = null,
                                errorMessage = "Tafsir untuk QS. ${ayah.surahNumber}:${ayah.ayahNumber} pada sumber ${targetSource.displayName} belum tersedia."
                            )
                        }
                    }
                },
                onFailure = { error ->
                    _tafsirSheetState.update {
                        it.copy(
                            isLoading = false,
                            tafsirItem = null,
                            errorMessage = error.localizedMessage
                                ?: "Sumber tafsir belum diunduh atau perangkat sedang offline."
                        )
                    }
                }
            )
        }
    }

    fun selectTafsirSource(source: TafsirSourceOption) {
        val currentAyah = _tafsirSheetState.value.ayah ?: return
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(preferredTafsirSourceKey = source.key) }
        }
        openTafsirForAyah(currentAyah, sourceOverride = source)
    }

    fun closeTafsirSheet() {
        _tafsirSheetState.update { it.copy(isVisible = false) }
    }

    fun recordAyahViewed(ayahNumber: Int) {
        val state = _uiState.value
        val surah = state.surahInfo ?: return
        val matchingAyah = state.ayahs.firstOrNull { it.ayahNumber == ayahNumber }
        viewModelScope.launch {
            repository.recordReadingPosition(surah, ayahNumber)
            if (matchingAyah != null) {
                recordVisibleAyahs(listOf(matchingAyah))
            }
        }
    }

    fun recordVisibleAyahs(visibleAyahs: List<AyahItem>) {
        val surah = _uiState.value.surahInfo ?: return
        val newOnes = visibleAyahs.filter { ayah ->
            sessionRecordedAyahKeys.add("${ayah.surahNumber}:${ayah.ayahNumber}")
        }
        if (newOnes.isEmpty()) return
        viewModelScope.launch {
            worshipTrackerRepository.recordQuranAyahsRead(surah, newOnes)
            newOnes.lastOrNull()?.let { latest ->
                repository.recordReadingPosition(surah, latest.ayahNumber)
            }
        }
    }

    fun toggleBookmark(ayah: AyahItem) {
        val surah = _uiState.value.surahInfo ?: return
        val existing = bookmarksForCurrentSurah.value[ayah.ayahNumber]
        viewModelScope.launch {
            if (existing != null) {
                repository.removeBookmark(surah.number, ayah.ayahNumber)
            } else {
                repository.toggleBookmark(surah = surah, ayah = ayah)
            }
        }
    }

    fun saveBookmarkWithNote(ayah: AyahItem, note: String) {
        val existing = bookmarksForCurrentSurah.value[ayah.ayahNumber]
        saveBookmarkDetails(
            ayah = ayah,
            note = note,
            collectionName = existing?.collectionName ?: QuranBookmark.DEFAULT_BOOKMARK_COLLECTION,
            label = existing?.label.orEmpty()
        )
    }

    fun saveBookmarkDetails(
        ayah: AyahItem,
        note: String,
        collectionName: String,
        label: String
    ) {
        val surah = _uiState.value.surahInfo ?: return
        viewModelScope.launch {
            repository.toggleBookmark(
                surah = surah,
                ayah = ayah,
                note = note,
                collectionName = collectionName,
                label = label
            )
        }
    }

    fun playAyah(ayahNumber: Int) {
        val state = _uiState.value
        val surah = state.surahInfo ?: return
        if (state.ayahs.isEmpty()) return
        val currentSettings = settings.value
        audioManager.playAyah(
            surah = surah,
            ayahs = state.ayahs,
            ayahNumber = ayahNumber,
            reciter = currentSettings.reciter,
            speed = currentSettings.playbackSpeed
        )
        recordAyahViewed(ayahNumber)
    }

    fun playSurahFromStart() {
        val firstAyah = _uiState.value.ayahs.firstOrNull()?.ayahNumber ?: return
        playAyah(firstAyah)
    }

    fun playAyahRange(startAyah: Int, endAyah: Int) {
        val state = _uiState.value
        val surah = state.surahInfo ?: return
        if (state.ayahs.isEmpty()) return
        val currentSettings = settings.value
        audioManager.playAyahRange(
            surah = surah,
            ayahs = state.ayahs,
            startAyah = startAyah,
            endAyah = endAyah,
            reciter = currentSettings.reciter,
            speed = currentSettings.playbackSpeed
        )
    }

    fun setAudioRepeatRange(startAyah: Int, endAyah: Int) {
        val state = _uiState.value
        if (audioState.value.isActive && audioState.value.surahNumber == state.surahNumber) {
            audioManager.setRepeatRange(startAyah, endAyah)
        } else {
            playAyahRange(startAyah, endAyah)
        }
    }

    fun clearAudioRepeatRange() = audioManager.clearRepeatRange()

    fun refreshCurrentSurahAudioStatus() {
        val state = _uiState.value
        if (state.ayahs.isEmpty()) return
        viewModelScope.launch {
            val status = withContext(Dispatchers.IO) {
                audioManager.inspectSurahAudioStatus(
                    surahNumber = state.surahNumber,
                    ayahs = state.ayahs,
                    reciter = settings.value.reciter
                )
            }
            _uiState.update { it.copy(surahAudioStatus = status) }
        }
    }

    fun downloadCurrentSurahAudio() {
        val state = _uiState.value
        if (state.ayahs.isEmpty() || state.isDownloadingAudio) return
        val reciter = settings.value.reciter
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingAudio = true,
                    audioDownloadCompleted = 0,
                    audioDownloadTotal = state.ayahs.size,
                    surahAudioMessage = null
                )
            }
            val result = audioManager.downloadSurahAudio(
                ayahs = state.ayahs,
                reciter = reciter,
                onProgress = { completed, total ->
                    _uiState.update {
                        it.copy(
                            audioDownloadCompleted = completed,
                            audioDownloadTotal = total
                        )
                    }
                }
            )
            val updatedStatus = withContext(Dispatchers.IO) {
                audioManager.inspectSurahAudioStatus(
                    surahNumber = state.surahNumber,
                    ayahs = state.ayahs,
                    reciter = reciter
                )
            }
            _uiState.update {
                it.copy(
                    isDownloadingAudio = false,
                    surahAudioStatus = updatedStatus,
                    surahAudioMessage = result.fold(
                        onSuccess = { count -> "$count file audio ayat tersimpan offline (${reciter.displayName})." },
                        onFailure = { err -> err.localizedMessage ?: "Gagal mengunduh audio surah." }
                    )
                )
            }
        }
    }

    fun deleteCurrentSurahAudio() {
        val state = _uiState.value
        if (state.ayahs.isEmpty()) return
        val reciter = settings.value.reciter
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) {
                audioManager.deleteSurahAudio(state.ayahs, reciter)
            }
            val updatedStatus = withContext(Dispatchers.IO) {
                audioManager.inspectSurahAudioStatus(state.surahNumber, state.ayahs, reciter)
            }
            val freedKb = (freed / 1024L).coerceAtLeast(0L)
            _uiState.update {
                it.copy(
                    surahAudioStatus = updatedStatus,
                    surahAudioMessage = "Cache audio surah dihapus ($freedKb KB dibebaskan)."
                )
            }
        }
    }

    fun clearSurahAudioMessage() {
        _uiState.update { it.copy(surahAudioMessage = null) }
    }

    fun toggleAudioPlayPause() = audioManager.togglePlayPause()
    fun nextAyah() = audioManager.nextAyah()
    fun previousAyah() = audioManager.previousAyah()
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
            refreshCurrentSurahAudioStatus()
        }
    }

    fun updateArabicFontSize(sizeSp: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(arabicFontSizeSp = sizeSp.coerceIn(20f, 44f)) }
        }
    }

    fun updateTranslationFontSize(sizeSp: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(translationFontSizeSp = sizeSp.coerceIn(12f, 22f)) }
        }
    }

    fun updateArabicFont(font: ArabicFontChoice) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(arabicFont = font) }
        }
    }

    fun updateVerseSpacing(spacingDp: Float) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(verseSpacingDp = spacingDp.coerceIn(8f, 28f)) }
        }
    }

    fun setShowTranslation(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    showTranslation = show,
                    translationOnlyMode = if (!show) false else it.translationOnlyMode
                )
            }
        }
    }

    fun setShowTransliteration(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(showTransliteration = show) }
        }
    }

    fun setTranslationOnlyMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(
                    translationOnlyMode = enabled,
                    showTranslation = if (enabled) true else it.showTranslation
                )
            }
        }
    }

    fun setReaderTheme(theme: ReaderThemeOverride) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(readerTheme = theme) }
        }
    }

    fun setFocusMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(focusMode = enabled) }
        }
    }

    fun setFullScreenMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(fullScreenMode = enabled) }
        }
    }

    fun setShowTajweed(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(showTajweed = enabled) }
        }
        if (enabled) {
            loadTajweedForCurrentSurah()
        }
    }

    fun setAutoAdvanceAudio(enabled: Boolean) {
        audioManager.setAutoAdvance(enabled)
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(autoAdvanceAudio = enabled) }
        }
    }

    fun setPreferredTafsirSource(source: TafsirSourceOption) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(preferredTafsirSourceKey = source.key) }
        }
    }
}
