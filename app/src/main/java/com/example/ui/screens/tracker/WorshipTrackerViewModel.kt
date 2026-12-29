package com.example.ui.screens.tracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.CalendarDaySummary
import com.example.core.model.DailyWorshipDetail
import com.example.core.model.PersonalTargetProgressRecord
import com.example.core.model.PersonalWorshipTarget
import com.example.core.model.QuranDailyReadSummary
import com.example.core.model.TargetLinkedSource
import com.example.core.model.TargetPeriod
import com.example.core.model.TargetUnit
import com.example.core.model.WorshipAnalyticsSummary
import com.example.core.model.WorshipChecklistEntry
import com.example.core.model.WorshipItemType
import com.example.core.util.DateTimeHelper
import com.example.data.repository.WorshipTrackerRepository
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class WorshipTrackerViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val trackerRepository = container.worshipTrackerRepository
    private val prayerSettingsRepository = container.prayerSettingsRepository

    private val _todayDateKey = MutableStateFlow(WorshipTrackerRepository.localDateKey())
    val todayDateKey: StateFlow<String> = _todayDateKey.asStateFlow()

    private val _selectedCalendarDateKey = MutableStateFlow(WorshipTrackerRepository.localDateKey())
    val selectedCalendarDateKey: StateFlow<String> = _selectedCalendarDateKey.asStateFlow()

    private val initialCal = Calendar.getInstance()
    private val _calendarMonthYear = MutableStateFlow(
        initialCal.get(Calendar.YEAR) to (initialCal.get(Calendar.MONTH) + 1)
    )
    val calendarMonthYear: StateFlow<Pair<Int, Int>> = _calendarMonthYear.asStateFlow()

    val todayDetail: StateFlow<DailyWorshipDetail> = combine(
        _todayDateKey,
        prayerSettingsRepository.settingsFlow
    ) { dateKey, prayerSettings ->
        dateKey to prayerSettings.hijriAdjustmentDays
    }.flatMapLatest { (dateKey, hijriAdj) ->
        trackerRepository.observeDailyDetail(dateKey, hijriAdj)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyDailyDetail(_todayDateKey.value)
    )

    val selectedCalendarDetail: StateFlow<DailyWorshipDetail> = combine(
        _selectedCalendarDateKey,
        prayerSettingsRepository.settingsFlow
    ) { dateKey, prayerSettings ->
        dateKey to prayerSettings.hijriAdjustmentDays
    }.flatMapLatest { (dateKey, hijriAdj) ->
        trackerRepository.observeDailyDetail(dateKey, hijriAdj)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyDailyDetail(_selectedCalendarDateKey.value)
    )

    val personalTargets: StateFlow<List<PersonalTargetProgressRecord>> =
        _todayDateKey.flatMapLatest { dateKey ->
            trackerRepository.observeTargetProgressForDate(
                WorshipTrackerRepository.parseDateKeyOrNow(dateKey)
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val calendarDays: StateFlow<List<CalendarDaySummary>> =
        _calendarMonthYear.flatMapLatest { (year, month) ->
            trackerRepository.observeMonthCalendar(year, month)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val analyticsSummary: StateFlow<WorshipAnalyticsSummary> =
        _todayDateKey.flatMapLatest { dateKey ->
            trackerRepository.observeAnalyticsSummary(
                WorshipTrackerRepository.parseDateKeyOrNow(dateKey)
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WorshipAnalyticsSummary()
        )

    fun refreshTodayIfNeeded() {
        val currentKey = WorshipTrackerRepository.localDateKey()
        if (_todayDateKey.value != currentKey) {
            _todayDateKey.value = currentKey
            _selectedCalendarDateKey.value = currentKey
        }
    }

    fun toggleChecklistItem(
        dateKey: String,
        itemType: WorshipItemType,
        completed: Boolean,
        note: String = ""
    ) {
        viewModelScope.launch {
            trackerRepository.setChecklistCompleted(
                dateKey = dateKey,
                itemType = itemType,
                completed = completed,
                note = note
            )
        }
    }

    fun createPersonalTarget(
        title: String,
        description: String,
        period: TargetPeriod,
        unit: TargetUnit,
        targetValue: Int,
        linkedSource: TargetLinkedSource
    ) {
        viewModelScope.launch {
            trackerRepository.createPersonalTarget(
                title = title,
                description = description,
                period = period,
                unit = unit,
                targetValue = targetValue,
                linkedSource = linkedSource
            )
        }
    }

    fun updatePersonalTarget(target: PersonalWorshipTarget) {
        viewModelScope.launch {
            trackerRepository.updatePersonalTarget(target)
        }
    }

    fun deletePersonalTarget(targetId: Long) {
        viewModelScope.launch {
            trackerRepository.deletePersonalTarget(targetId)
        }
    }

    fun adjustTargetProgress(target: PersonalWorshipTarget, delta: Int) {
        viewModelScope.launch {
            val refDate = WorshipTrackerRepository.parseDateKeyOrNow(_todayDateKey.value)
            trackerRepository.adjustTargetProgress(
                target = target,
                delta = delta,
                referenceDate = refDate
            )
        }
    }

    fun selectCalendarDate(dateKey: String) {
        _selectedCalendarDateKey.value = dateKey
    }

    fun shiftCalendarMonth(deltaMonths: Int) {
        val (year, month) = _calendarMonthYear.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        val newYear = cal.get(Calendar.YEAR)
        val newMonth = cal.get(Calendar.MONTH) + 1
        _calendarMonthYear.value = newYear to newMonth
    }

    private fun emptyDailyDetail(dateKey: String): DailyWorshipDetail {
        val banner = DateTimeHelper.currentDateBannerInfo(Date())
        return DailyWorshipDetail(
            dateKey = dateKey,
            gregorianDate = banner.gregorianDate,
            hijriDate = banner.hijriDate,
            checklist = WorshipItemType.entries.map {
                WorshipChecklistEntry(dateKey = dateKey, itemType = it)
            },
            quranSummary = QuranDailyReadSummary(dateKey = dateKey)
        )
    }
}
