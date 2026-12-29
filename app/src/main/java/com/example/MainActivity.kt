package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.IslamicAppTheme
import com.example.ui.navigation.IslamicAppRoot
import com.example.ui.navigation.MainAppViewModel

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainAppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val themeConfig by mainViewModel.themeConfig.collectAsStateWithLifecycle()
            val userProfile by mainViewModel.userProfile.collectAsStateWithLifecycle()
            val syncState by mainViewModel.syncState.collectAsStateWithLifecycle()
            val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()
            val latestHistory by mainViewModel.latestReadingHistory.collectAsStateWithLifecycle()
            val latestHadithHistory by mainViewModel.latestHadithHistory.collectAsStateWithLifecycle()
            val worshipStats by mainViewModel.worshipStats.collectAsStateWithLifecycle()
            val audioState by mainViewModel.audioState.collectAsStateWithLifecycle()

            IslamicAppTheme(
                themeMode = themeMode,
                themeConfig = themeConfig
            ) {
                IslamicAppRoot(
                    themeMode = themeMode,
                    themeConfig = themeConfig,
                    userProfile = userProfile,
                    syncState = syncState,
                    isOnline = isOnline,
                    latestHistory = latestHistory,
                    latestHadithHistory = latestHadithHistory,
                    worshipStats = worshipStats,
                    audioState = audioState,
                    onThemeModeChange = mainViewModel::setThemeMode,
                    onApplyThemeConfig = mainViewModel::applyThemeConfig,
                    onSaveCustomThemeSlot = mainViewModel::saveCustomThemeSlot,
                    onResetThemeStudio = mainViewModel::resetThemeStudio,
                    onSetReduceMotion = mainViewModel::setReduceMotion,
                    onUserNameChange = mainViewModel::setUserName,
                    onLanguageChange = mainViewModel::setLanguage,
                    onSyncNow = mainViewModel::syncNow,
                    onToggleAudioPlayPause = mainViewModel::toggleAudioPlayPause,
                    onPreviousAyah = mainViewModel::previousAyah,
                    onNextAyah = mainViewModel::nextAyah,
                    onNextSurahAudio = mainViewModel::nextSurahAudio,
                    onCycleRepeatMode = mainViewModel::cycleRepeatMode,
                    onCyclePlaybackSpeed = mainViewModel::cyclePlaybackSpeed,
                    onSelectReciter = mainViewModel::setReciter,
                    onSeekAudioTo = mainViewModel::seekAudioTo,
                    onStopAudio = mainViewModel::stopAudio
                )
            }
        }
    }
}
