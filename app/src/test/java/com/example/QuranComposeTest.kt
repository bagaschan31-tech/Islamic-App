package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.model.AudioPlayerState
import com.example.core.model.AudioRepeatMode
import com.example.core.model.ReciterOption
import com.example.core.model.ThemeMode
import com.example.ui.screens.quran.QuranAudioPlayerBar
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `audio player bar displays surah progress and triggers play pause and next`() {
        var playPauseClicked = false
        var nextClicked = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                QuranAudioPlayerBar(
                    state = AudioPlayerState(
                        isActive = true,
                        isPlaying = true,
                        isBuffering = false,
                        surahNumber = 1,
                        surahNameLatin = "Al-Fatihah",
                        currentAyahNumber = 3,
                        totalAyahsInSurah = 7,
                        currentPositionMs = 2000,
                        durationMs = 8000,
                        reciter = ReciterOption.ALAFASY,
                        repeatMode = AudioRepeatMode.NONE,
                        playbackSpeed = 1.0f
                    ),
                    onTogglePlayPause = { playPauseClicked = true },
                    onPreviousAyah = {},
                    onNextAyah = { nextClicked = true },
                    onNextSurah = {},
                    onCycleRepeat = {},
                    onCycleSpeed = {},
                    onSelectReciter = {},
                    onSeekTo = {},
                    onClose = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quran_audio_player_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Al-Fatihah • Ayat 3/7").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mishary Rashid Alafasy").assertIsDisplayed()

        composeTestRule.onNodeWithTag("audio_play_pause_button").performClick()
        composeTestRule.onNodeWithTag("audio_next_button").performClick()

        assertTrue(playPauseClicked)
        assertTrue(nextClicked)
    }
}
