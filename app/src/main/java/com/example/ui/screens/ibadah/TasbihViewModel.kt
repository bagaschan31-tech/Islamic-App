package com.example.ui.screens.ibadah

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.TasbihActiveState
import com.example.core.model.TasbihPreset
import com.example.core.model.TasbihSessionRecord
import com.example.core.model.WorshipStatsSummary
import com.example.data.ibadah.IbadahContentCatalog
import com.example.data.local.IbadahSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TasbihFeedbackEvent(
    val id: Long,
    val reachedTarget: Boolean
)

class TasbihViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val repository = container.ibadahRepository
    private val settingsRepository = container.ibadahSettingsRepository

    val activeState: StateFlow<TasbihActiveState> = repository.tasbihActiveStateFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TasbihActiveState()
        )

    val sessions: StateFlow<List<TasbihSessionRecord>> = repository.tasbihSessionsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val worshipStats: StateFlow<WorshipStatsSummary> = repository.observeWorshipStats()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WorshipStatsSummary()
        )

    val settings: StateFlow<IbadahSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = IbadahSettings()
        )

    private val _feedbackEvent = MutableStateFlow<TasbihFeedbackEvent?>(null)
    val feedbackEvent: StateFlow<TasbihFeedbackEvent?> = _feedbackEvent.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var lastTapElapsedMs: Long = 0L

    fun onCounterTap() {
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        if (nowElapsed - lastTapElapsedMs < 80L) {
            return
        }
        lastTapElapsedMs = nowElapsed

        viewModelScope.launch {
            val result = repository.incrementTasbihCount()
            result.onSuccess { updated ->
                _feedbackEvent.value = TasbihFeedbackEvent(
                    id = System.nanoTime(),
                    reachedTarget = updated.count == updated.targetCount
                )
            }.onFailure { err ->
                _statusMessage.update { err.localizedMessage ?: "Gagal menyimpan hitungan" }
            }
        }
    }

    fun selectPreset(preset: TasbihPreset, applyDefaultTarget: Boolean = true) {
        viewModelScope.launch {
            repository.selectTasbihPreset(preset, applyDefaultTarget)
                .onFailure { err ->
                    _statusMessage.update { err.localizedMessage ?: "Gagal mengganti dzikir" }
                }
        }
    }

    fun setTarget(target: Int) {
        viewModelScope.launch {
            repository.updateTasbihTarget(target)
                .onFailure { err ->
                    _statusMessage.update { err.localizedMessage ?: "Gagal mengubah target" }
                }
        }
    }

    fun saveSession(resetAfterSave: Boolean = false) {
        viewModelScope.launch {
            repository.saveCurrentTasbihSession(resetAfterSave = resetAfterSave)
                .onSuccess { saved ->
                    if (saved != null) {
                        _statusMessage.value = "Sesi ${saved.presetTitle} (${saved.count}x) tersimpan."
                    } else {
                        _statusMessage.value = "Belum ada hitungan untuk disimpan."
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Gagal menyimpan sesi tasbih"
                }
        }
    }

    fun resetCounter(saveSessionFirst: Boolean) {
        viewModelScope.launch {
            repository.resetTasbihCount(saveSessionFirst = saveSessionFirst)
                .onSuccess {
                    _statusMessage.value = if (saveSessionFirst) {
                        "Sesi disimpan dan hitungan direset ke 0."
                    } else {
                        "Hitungan direset ke 0 (riwayat sebelumnya tetap tersimpan)."
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Gagal mereset hitungan"
                }
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(tasbihVibrationEnabled = enabled) }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(tasbihSoundEnabled = enabled) }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
