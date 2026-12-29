package com.example.ui.screens.quran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.KhatamDailyLog
import com.example.core.model.KhatamPlan
import com.example.core.model.KhatamPlanStatus
import com.example.core.model.KhatamPlanType
import com.example.core.model.SurahInfo
import com.example.core.model.DailyWorshipDetail
import com.example.data.repository.TodayKhatamRecommendation
import com.example.data.repository.WorshipTrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KhatamPlanUiState(
    val activePlan: KhatamPlan? = null,
    val recommendation: TodayKhatamRecommendation? = null,
    val dailyLogs: List<KhatamDailyLog> = emptyList(),
    val todayTilawahSummary: DailyWorshipDetail? = null,
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null
)

class KhatamPlanViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val quranRepository = container.quranRepository
    private val quranProRepository = container.quranProRepository
    private val worshipTrackerRepository = container.worshipTrackerRepository

    private val todayKey = WorshipTrackerRepository.localDateKey()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)

    val uiState: StateFlow<KhatamPlanUiState> = combine(
        quranProRepository.observeActiveKhatamPlan(),
        quranProRepository.observeKhatamDailyLogs(),
        quranRepository.surahsFlow,
        worshipTrackerRepository.observeDailyDetail(todayKey),
        _isBusy
    ) { plan, logs, surahs, worshipDetail, busy ->
        val recommendation = plan?.let {
            quranProRepository.buildTodayRecommendation(
                plan = it,
                logs = logs,
                surahs = surahs,
                dateKey = todayKey
            )
        }
        KhatamPlanUiState(
            activePlan = plan,
            recommendation = recommendation,
            dailyLogs = logs,
            todayTilawahSummary = worshipDetail,
            isBusy = busy,
            feedbackMessage = _feedbackMessage.value
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KhatamPlanUiState())

    private val surahsSnapshot = MutableStateFlow<List<SurahInfo>>(emptyList())

    init {
        viewModelScope.launch {
            quranRepository.ensureSurahsLoaded(forceRefresh = false)
            quranRepository.surahsFlow.collect { list ->
                surahsSnapshot.value = list
            }
        }
    }

    fun createOrUpdatePlan(
        planType: KhatamPlanType,
        customDays: Int = planType.defaultDays,
        resetProgress: Boolean = false
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = quranProRepository.createOrUpdateKhatamPlan(
                planType = planType,
                customDays = customDays,
                startDateKey = todayKey,
                title = planType.title,
                resetCompletedPages = resetProgress
            )
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "${it.title} aktif (${it.pagesPerDayTarget} halaman/hari)." },
                onFailure = { it.localizedMessage ?: "Gagal menyimpan rencana khatam." }
            )
        }
    }

    fun markTodayCompleted() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = quranProRepository.markTodayKhatamCompleted(
                surahs = surahsSnapshot.value,
                dateKey = todayKey
            )
            _isBusy.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { plan ->
                    "Target bacaan hari ini tercatat (${plan.completedPages}/${plan.totalPages} halaman) & disinkronkan ke Worship Tracker."
                },
                onFailure = { it.localizedMessage ?: "Gagal menandai target hari ini." }
            )
        }
    }

    fun togglePauseResume() {
        val current = uiState.value.activePlan ?: return
        val nextStatus = when (current.status) {
            KhatamPlanStatus.ACTIVE -> KhatamPlanStatus.PAUSED
            KhatamPlanStatus.PAUSED, KhatamPlanStatus.STOPPED -> KhatamPlanStatus.ACTIVE
            KhatamPlanStatus.COMPLETED -> return
        }
        viewModelScope.launch {
            val res = quranProRepository.setKhatamPlanStatus(nextStatus)
            _feedbackMessage.value = res.fold(
                onSuccess = { "Status rencana diperbarui: ${nextStatus.displayLabel}." },
                onFailure = { it.localizedMessage ?: "Gagal memperbarui status." }
            )
        }
    }

    fun updateCompletedPagesManual(pages: Int) {
        viewModelScope.launch {
            val res = quranProRepository.setCompletedPagesDirect(pages)
            _feedbackMessage.value = res.fold(
                onSuccess = { "Progres halaman diperbarui menjadi ${it.completedPages}/${it.totalPages} halaman." },
                onFailure = { it.localizedMessage ?: "Gagal memperbarui halaman." }
            )
        }
    }

    fun deletePlan() {
        viewModelScope.launch {
            val res = quranProRepository.deleteKhatamPlan()
            _feedbackMessage.value = res.fold(
                onSuccess = { "Rencana khatam dihapus." },
                onFailure = { it.localizedMessage ?: "Gagal menghapus rencana khatam." }
            )
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}
