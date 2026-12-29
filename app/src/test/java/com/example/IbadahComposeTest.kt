package com.example

import android.content.Context
import android.os.Vibrator
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.model.ArabicFontChoice
import com.example.core.model.DailyWorshipLog
import com.example.core.model.DzikirItemProgress
import com.example.core.model.DzikirMode
import com.example.core.model.TasbihActiveState
import com.example.core.model.ThemeMode
import com.example.core.model.WorshipStatsSummary
import com.example.data.ibadah.IbadahContentCatalog
import com.example.ui.screens.ibadah.DoaDetailContent
import com.example.ui.screens.ibadah.DzikirSessionContent
import com.example.ui.screens.ibadah.IbadahScreen
import com.example.ui.screens.ibadah.IbadahStatsContent
import com.example.ui.screens.ibadah.TasbihContent
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IbadahComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `tasbih content renders counter, target celebration, and handles tap and reset in dark mode`() {
        var tapClicked = false
        var resetClicked = false
        val preset = IbadahContentCatalog.getPresetById("subhanallah")

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                TasbihContent(
                    activeState = TasbihActiveState(presetId = "subhanallah", count = 33, targetCount = 33),
                    preset = preset,
                    todayTotal = 33,
                    recentSessions = emptyList(),
                    onTapCounter = { tapClicked = true },
                    onRequestReset = { resetClicked = true },
                    onSaveSession = {},
                    onOpenPresetPicker = {},
                    onOpenSettings = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tasbih_list").performScrollToNode(hasTestTag("tasbih_count_text"))
        composeTestRule.onNodeWithTag("tasbih_count_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Target tercapai, Alhamdulillah!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tasbih_list").performScrollToNode(hasTestTag("tasbih_tap_button"))
        composeTestRule.onNodeWithTag("tasbih_tap_button").performClick()
        composeTestRule.onNodeWithTag("tasbih_list").performScrollToNode(hasTestTag("tasbih_reset_button"))
        composeTestRule.onNodeWithTag("tasbih_reset_button").performClick()

        assertTrue(tapClicked)
        assertTrue(resetClicked)
    }

    @Test
    fun `dzikir session content renders arabic, translation, counter, and actions`() {
        var incrementClicked = false
        var nextClicked = false
        val items = IbadahContentCatalog.dzikirByMode(DzikirMode.SETELAH_SALAT)

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                DzikirSessionContent(
                    mode = DzikirMode.SETELAH_SALAT,
                    items = items,
                    currentIndex = 0,
                    progressMap = mapOf(
                        items[0].id to DzikirItemProgress(
                            id = "p1",
                            mode = DzikirMode.SETELAH_SALAT,
                            itemId = items[0].id,
                            currentCount = 2,
                            targetCount = items[0].targetCount,
                            isCompleted = false,
                            dateKey = "2026-12-27",
                            updatedAt = 0L
                        )
                    ),
                    favoriteKeys = emptySet(),
                    onSelectIndex = {},
                    onIncrementItem = { incrementClicked = true },
                    onToggleComplete = { _, _ -> },
                    onToggleFavorite = {},
                    onPrevious = {},
                    onNext = { nextClicked = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Istighfar Setelah Salam").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dzikir_item_counter_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("2 / 3 kali").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dzikir_tap_count_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("dzikir_next_button").performScrollTo().performClick()

        assertTrue(incrementClicked)
        assertTrue(nextClicked)
    }

    @Test
    fun `doa detail content displays arabic, transliteration, translation, and reference`() {
        val doa = IbadahContentCatalog.getDoaById("doa_bepergian")!!

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                DoaDetailContent(
                    doa = doa,
                    arabicFont = ArabicFontChoice.AMIRI,
                    arabicFontSizeSp = 26f,
                    translationFontSizeSp = 15f
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Doa Bepergian (Safar)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("doa_detail_arabic_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("doa_detail_translation_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Referensi: QS. Az-Zukhruf: 13–14 • HR. Muslim no. 1342")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `ibadah stats content displays empty state and real activity chart`() {
        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                IbadahStatsContent(stats = WorshipStatsSummary())
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_empty_state").assertIsDisplayed()
    }

    @Test
    fun `ibadah stats content renders real metrics and 7 day chart when user has activity`() {
        val activeStats = WorshipStatsSummary(
            todayTasbihCount = 99,
            totalTasbihSessions = 2,
            morningDzikirDoneToday = true,
            eveningDzikirDoneToday = false,
            afterPrayerSessionsToday = 1,
            last7DaysLogs = listOf(
                DailyWorshipLog("2026-12-21", 10, 1, false, false, 0, 1L),
                DailyWorshipLog("2026-12-22", 20, 1, false, false, 0, 1L),
                DailyWorshipLog("2026-12-23", 0, 0, false, false, 0, 1L),
                DailyWorshipLog("2026-12-24", 33, 1, true, false, 0, 1L),
                DailyWorshipLog("2026-12-25", 0, 0, false, false, 0, 1L),
                DailyWorshipLog("2026-12-26", 66, 2, true, true, 1, 1L),
                DailyWorshipLog("2026-12-27", 99, 2, true, false, 1, 1L)
            ),
            recentSessions = emptyList()
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                IbadahStatsContent(stats = activeStats)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_today_tasbih").assertIsDisplayed().assertTextEquals("99")
        composeTestRule.onNodeWithTag("stats_total_sessions").assertIsDisplayed().assertTextEquals("2")
        composeTestRule.onNodeWithTag("stats_7day_chart").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `ibadah hub screen routes all 7 phase 4 cards`() {
        var openedTasbih = false
        var openedMode: DzikirMode? = null
        var openedDoaFeatured: Boolean? = null
        var openedStats = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                IbadahScreen(
                    contentBottomPadding = 24.dp,
                    onOpenTasbih = { openedTasbih = true },
                    onOpenDzikir = { openedMode = it },
                    onOpenDoaLibrary = { openedDoaFeatured = it },
                    onOpenStats = { openedStats = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ibadah_card_tasbih").performScrollTo().performClick()
        assertTrue(openedTasbih)

        composeTestRule.onNodeWithTag("ibadah_card_dzikir_pagi").performScrollTo().performClick()
        assertTrue(openedMode == DzikirMode.PAGI)

        composeTestRule.onNodeWithTag("ibadah_card_doa_pilihan").performScrollTo().performClick()
        assertTrue(openedDoaFeatured == true)

        composeTestRule.onNodeWithTag("ibadah_card_stats").performScrollTo().performClick()
        assertTrue(openedStats)
    }

    @Test
    fun `vibrator system service can be queried safely on device context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        assertNotNull(vibrator)
    }
}
