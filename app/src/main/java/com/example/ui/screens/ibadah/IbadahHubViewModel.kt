package com.example.ui.screens.ibadah

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.DailyWorshipDetail
import com.example.core.model.QuranDailyReadSummary
import com.example.core.model.WorshipChecklistEntry
import com.example.core.model.WorshipItemType
import com.example.core.model.WorshipStatsSummary
import com.example.core.util.DateTimeHelper
import com.example.data.repository.WorshipTrackerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class IbadahHubViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val repository = container.ibadahRepository
    private val trackerRepository = container.worshipTrackerRepository
    private val todayKey = WorshipTrackerRepository.localDateKey()

    val stats: StateFlow<WorshipStatsSummary> = repository.observeWorshipStats()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WorshipStatsSummary()
        )

    val todayTrackerDetail: StateFlow<DailyWorshipDetail> = trackerRepository.observeDailyDetail(todayKey)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DateTimeHelper.currentDateBannerInfo().let { banner ->
                DailyWorshipDetail(
                    dateKey = todayKey,
                    gregorianDate = banner.gregorianDate,
                    hijriDate = banner.hijriDate,
                    checklist = WorshipItemType.entries.map {
                        WorshipChecklistEntry(dateKey = todayKey, itemType = it)
                    },
                    quranSummary = QuranDailyReadSummary(dateKey = todayKey)
                )
            }
        )
}
