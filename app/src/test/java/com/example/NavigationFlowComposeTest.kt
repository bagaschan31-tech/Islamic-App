package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.model.AudioPlayerState
import com.example.core.model.SyncState
import com.example.core.model.SyncStatus
import com.example.core.model.ThemeMode
import com.example.core.model.ThemeStudioConfig
import com.example.core.model.UserProfilePreferences
import com.example.core.model.WorshipStatsSummary
import com.example.ui.navigation.IslamicAppRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavigationFlowComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `root navhost transitions from splash through all 5 tabs and detail screens cleanly`() {
        val themeConfig = ThemeStudioConfig(
            themeMode = ThemeMode.LIGHT,
            reduceMotion = true
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeConfig = themeConfig) {
                IslamicAppRoot(
                    themeMode = ThemeMode.LIGHT,
                    themeConfig = themeConfig,
                    isOnline = false,
                    latestHistory = null,
                    latestHadithHistory = null,
                    worshipStats = WorshipStatsSummary(),
                    userProfile = UserProfilePreferences(userName = "Fauzan", themeMode = ThemeMode.LIGHT),
                    syncState = SyncState(status = SyncStatus.OFFLINE, isOnline = false),
                    audioState = AudioPlayerState(),
                    onThemeModeChange = {},
                    onToggleAudioPlayPause = {},
                    onPreviousAyah = {},
                    onNextAyah = {},
                    onNextSurahAudio = {},
                    onCycleRepeatMode = {},
                    onCyclePlaybackSpeed = {},
                    onSelectReciter = {},
                    onSeekAudioTo = {},
                    onStopAudio = {}
                )
            }
        }

        // Splash appears initially, then finishes after ~1600ms
        composeTestRule.onNodeWithTag("splash_screen").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(2_200L)
        composeTestRule.waitForIdle()

        // Main screen Beranda is displayed
        composeTestRule.onNodeWithTag("screen_beranda").assertIsDisplayed()

        // Open Theme Studio from Beranda header, then navigate back
        composeTestRule.onNodeWithTag("beranda_theme_studio_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_theme_studio").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_studio_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_beranda").assertIsDisplayed()

        // Open Pengaturan from Beranda header, then navigate back
        composeTestRule.onNodeWithTag("beranda_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_pengaturan").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pengaturan_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_beranda").assertIsDisplayed()

        // Switch through all primary bottom-bar tabs
        composeTestRule.onNodeWithTag("nav_quran").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_quran").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_hadis").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_hadis").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_ibadah").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_ibadah").assertIsDisplayed()

        // Open Worship Tracker detail route from Ibadah tab and return
        composeTestRule.onNodeWithTag("ibadah_hero_worship_tracker").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_worship_tracker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tracker_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_ibadah").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_profil").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_profil").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_beranda").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_beranda").assertIsDisplayed()
    }
}
