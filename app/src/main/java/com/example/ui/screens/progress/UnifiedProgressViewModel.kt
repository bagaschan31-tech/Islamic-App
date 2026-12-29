package com.example.ui.screens.progress

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.UnifiedWorshipProgress
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class UnifiedProgressViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container

    private val baseFlow = combine(
        container.userPreferencesRepository.profileFlow,
        container.quranRepository.latestHistoryFlow,
        container.hadithRepository.latestHistoryFlow,
        container.quranRepository.bookmarksFlow
    ) { profile, quranHistory, hadithHistory, quranBookmarks ->
        BaseProgressHolder(
            userName = profile.userName,
            quranHistory = quranHistory,
            hadithHistory = hadithHistory,
            quranBookmarkCount = quranBookmarks.size
        )
    }

    val progress: StateFlow<UnifiedWorshipProgress> = combine(
        baseFlow,
        container.hadithRepository.bookmarksFlow,
        container.ibadahRepository.doaBookmarksFlow,
        container.ibadahRepository.observeWorshipStats()
    ) { base, hadithBookmarks, doaBookmarks, worshipStats ->
        UnifiedWorshipProgress(
            userName = base.userName,
            latestQuranHistory = base.quranHistory,
            latestHadithHistory = base.hadithHistory,
            quranBookmarkCount = base.quranBookmarkCount,
            hadithBookmarkCount = hadithBookmarks.size,
            doaBookmarkCount = doaBookmarks.size,
            worshipStats = worshipStats
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UnifiedWorshipProgress()
    )

    private data class BaseProgressHolder(
        val userName: String,
        val quranHistory: com.example.core.model.ReadingHistoryItem?,
        val hadithHistory: com.example.core.model.HadithHistoryItem?,
        val quranBookmarkCount: Int
    )
}
