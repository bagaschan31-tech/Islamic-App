package com.example.ui.screens.prayer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.IslamicCalendarDay
import com.example.core.model.IslamicCalendarMonthSummary
import com.example.core.model.WorshipItemType
import com.example.data.repository.WorshipTrackerRepository
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class IslamicCalendarUiState(
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val selectedDateKey: String = WorshipTrackerRepository.localDateKey(),
    val monthSummary: IslamicCalendarMonthSummary? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val selectedDay: IslamicCalendarDay?
        get() = monthSummary?.days?.firstOrNull { it.dateKey == selectedDateKey }
            ?: monthSummary?.days?.firstOrNull { it.isToday }
            ?: monthSummary?.days?.firstOrNull()
}

class IslamicCalendarViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val calendarRepo = container.islamicCalendarRepository
    private val prayerSettingsRepo = container.prayerSettingsRepository
    private val worshipRepo = container.worshipTrackerRepository

    private val initialCal = Calendar.getInstance()
    private val monthYearFlow = MutableStateFlow(
        initialCal.get(Calendar.YEAR) to (initialCal.get(Calendar.MONTH) + 1)
    )
    private val selectedDateKeyFlow = MutableStateFlow(WorshipTrackerRepository.localDateKey())
    private val refreshTriggerFlow = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthDataFlow = combine(
        monthYearFlow,
        prayerSettingsRepo.settingsFlow,
        refreshTriggerFlow
    ) { (year, month), settings, _ ->
        Triple(year, month, settings.hijriAdjustmentDays)
    }.flatMapLatest { (year, month, adj) ->
        flow {
            emit(LoadingMonthState(year = year, month = month, isLoading = true, summary = null, error = null))
            val result = runCatching {
                calendarRepo.loadMonthCalendar(
                    year = year,
                    monthOneBased = month,
                    hijriAdjustmentDays = adj,
                    todayDate = Date()
                )
            }
            result.fold(
                onSuccess = { summary ->
                    emit(LoadingMonthState(year = year, month = month, isLoading = false, summary = summary, error = null))
                },
                onFailure = { err ->
                    emit(
                        LoadingMonthState(
                            year = year,
                            month = month,
                            isLoading = false,
                            summary = null,
                            error = err.message ?: "Gagal memuat kalender Hijriah."
                        )
                    )
                }
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val worshipMonthFlow = monthYearFlow.flatMapLatest { (year, month) ->
        worshipRepo.observeMonthCalendar(year, month)
    }

    val uiState: StateFlow<IslamicCalendarUiState> = combine(
        monthDataFlow,
        worshipMonthFlow,
        selectedDateKeyFlow
    ) { loaded, worshipDays, selectedKey ->
        val worshipMap = worshipDays.associateBy { it.dateKey }
        val enrichedSummary = loaded.summary?.let { summary ->
            summary.copy(
                days = summary.days.map { day ->
                    val w = worshipMap[day.dateKey]
                    day.copy(
                        isFastingLogged = w?.fastingDone ?: false,
                        worshipCompletedCount = w?.completedCount ?: 0
                    )
                }
            )
        }
        IslamicCalendarUiState(
            selectedYear = loaded.year,
            selectedMonth = loaded.month,
            selectedDateKey = selectedKey,
            monthSummary = enrichedSummary,
            isLoading = loaded.isLoading,
            errorMessage = loaded.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = IslamicCalendarUiState()
    )

    fun shiftMonth(deltaMonths: Int) {
        val (curYear, curMonth) = monthYearFlow.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, curYear)
            set(Calendar.MONTH, curMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        val nextYear = cal.get(Calendar.YEAR)
        val nextMonth = cal.get(Calendar.MONTH) + 1
        monthYearFlow.value = nextYear to nextMonth
        selectedDateKeyFlow.value = String.format(java.util.Locale.US, "%04d-%02d-01", nextYear, nextMonth)
    }

    fun jumpToToday() {
        val nowCal = Calendar.getInstance()
        val year = nowCal.get(Calendar.YEAR)
        val month = nowCal.get(Calendar.MONTH) + 1
        monthYearFlow.value = year to month
        selectedDateKeyFlow.value = WorshipTrackerRepository.localDateKey(nowCal.time)
    }

    fun selectDay(dateKey: String) {
        selectedDateKeyFlow.value = dateKey
    }

    fun toggleSunnahFastingForDay(day: IslamicCalendarDay) {
        if (day.isFastingProhibitedDay || day.isRamadanDay) return
        viewModelScope.launch {
            val nextDone = !day.isFastingLogged
            val fastingNote = if (nextDone) {
                day.sunnahFastingOptions.joinToString(", ") { it.label }.ifBlank { "Puasa Sunah" }
            } else {
                ""
            }
            worshipRepo.setChecklistCompleted(
                dateKey = day.dateKey,
                itemType = WorshipItemType.PUASA_SUNAH,
                completed = nextDone,
                note = fastingNote
            )
        }
    }

    fun refresh() {
        refreshTriggerFlow.value += 1
    }

    private data class LoadingMonthState(
        val year: Int,
        val month: Int,
        val isLoading: Boolean,
        val summary: IslamicCalendarMonthSummary?,
        val error: String?
    )
}
