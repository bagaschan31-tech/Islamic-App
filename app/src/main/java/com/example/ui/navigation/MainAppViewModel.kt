package com.example.ui.navigation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.AppLanguagePreference
import com.example.core.model.AudioPlayerState
import com.example.core.model.HadithHistoryItem
import com.example.core.model.ReadingHistoryItem
import com.example.core.model.ReciterOption
import com.example.core.model.SavedCustomThemeSlot
import com.example.core.model.SyncState
import com.example.core.model.ThemeMode
import com.example.core.model.ThemeStudioConfig
import com.example.core.model.UserProfilePreferences
import com.example.core.model.WorshipStatsSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainAppViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val preferencesRepository = container.userPreferencesRepository
    private val quranRepository = container.quranRepository
    private val hadithRepository = container.hadithRepository
    private val ibadahRepository = container.ibadahRepository
    private val quranSettingsRepository = container.quranSettingsRepository
    private val audioManager = container.audioPlayerManager
    private val syncCoordinator = container.syncCoordinator

    val userProfile: StateFlow<UserProfilePreferences> = preferencesRepository.profileFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserProfilePreferences()
        )

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.SYSTEM
        )

    val themeConfig: StateFlow<ThemeStudioConfig> = preferencesRepository.themeConfigFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeStudioConfig()
        )

    val syncState: StateFlow<SyncState> = syncCoordinator.syncState

    val isOnline: StateFlow<Boolean> = syncCoordinator.syncState
        .map { it.isOnline }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = true
        )

    val latestReadingHistory: StateFlow<ReadingHistoryItem?> = quranRepository.latestHistoryFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val latestHadithHistory: StateFlow<HadithHistoryItem?> = hadithRepository.latestHistoryFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val worshipStats: StateFlow<WorshipStatsSummary> = ibadahRepository.observeWorshipStats()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WorshipStatsSummary()
        )

    val audioState: StateFlow<AudioPlayerState> = audioManager.state

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun applyThemeConfig(config: ThemeStudioConfig) {
        viewModelScope.launch {
            preferencesRepository.applyThemeConfig(config)
        }
    }

    fun saveCustomThemeSlot(slot: SavedCustomThemeSlot) {
        viewModelScope.launch {
            preferencesRepository.saveCustomThemeSlot(slot)
        }
    }

    fun resetThemeStudio() {
        viewModelScope.launch {
            preferencesRepository.resetThemeStudioToDefaults()
        }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setReduceMotion(enabled)
        }
    }

    fun setUserName(name: String) {
        viewModelScope.launch {
            preferencesRepository.setUserName(name)
        }
    }

    fun setLanguage(language: AppLanguagePreference) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            syncCoordinator.syncNow(force = true, isAuto = false)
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
            quranSettingsRepository.updateSettings {
                it.copy(playbackSpeed = audioManager.state.value.playbackSpeed)
            }
        }
    }
    fun setReciter(reciter: ReciterOption) {
        audioManager.setReciter(reciter)
        viewModelScope.launch {
            quranSettingsRepository.updateSettings { it.copy(reciter = reciter) }
        }
    }
    fun seekAudioTo(posMs: Int) = audioManager.seekTo(posMs)
    fun stopAudio() = audioManager.stop()
}
