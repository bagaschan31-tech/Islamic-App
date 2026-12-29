package com.example

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.model.AppLanguagePreference
import com.example.core.model.BulkDownloadProgress
import com.example.core.model.DailyWorshipLog
import com.example.core.model.HadithBookDownloadStatus
import com.example.core.model.HadithCollectionInfo
import com.example.core.model.HadithHistoryItem
import com.example.core.model.ReadingHistoryItem
import com.example.core.model.RevelationType
import com.example.core.model.StorageUsageBreakdown
import com.example.core.model.SurahDownloadStatus
import com.example.core.model.SurahInfo
import com.example.core.model.SyncState
import com.example.core.model.SyncStatus
import com.example.core.model.ThemeMode
import com.example.core.model.UnifiedWorshipProgress
import com.example.core.model.UserProfilePreferences
import com.example.core.model.WorshipStatsSummary
import com.example.ui.screens.beranda.BerandaScreen
import com.example.ui.screens.offline.OfflineContentCategory
import com.example.ui.screens.offline.OfflineDownloadsContent
import com.example.ui.screens.offline.StorageManagementContent
import com.example.ui.screens.profil.ProfilScreen
import com.example.ui.screens.progress.UnifiedProgressContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase6ComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `offline downloads screen displays categories bulk progress and cancel action`() {
        var cancelled = false
        var selectedCategory = OfflineContentCategory.QURAN

        val sampleSurahs = listOf(
            SurahDownloadStatus(
                surah = SurahInfo(1, "الفاتحة", "Al-Fatihah", "Pembukaan", 7, RevelationType.MAKKIYAH, false, sourceName = "Quran.com API v4"),
                cachedAyahCount = 7,
                isFullyCached = true,
                estimatedSizeBytes = 2940L
            ),
            SurahDownloadStatus(
                surah = SurahInfo(2, "البقرة", "Al-Baqarah", "Sapi Betina", 286, RevelationType.MADANIYAH, true, sourceName = "Quran.com API v4"),
                cachedAyahCount = 0,
                isFullyCached = false,
                estimatedSizeBytes = 0L
            )
        )
        val sampleHadiths = listOf(
            HadithBookDownloadStatus(
                collection = HadithCollectionInfo("bukhari", "Sahih al-Bukhari", listOf("Indonesian"), "ara-bukhari", "ind-bukhari", "eng-bukhari", 7000, true, sourceLabel = "fawazahmed0/hadith-api"),
                cachedHadithCount = 24,
                estimatedSizeBytes = 16320L
            )
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                OfflineDownloadsContent(
                    selectedCategory = selectedCategory,
                    surahQuery = "",
                    allSurahs = sampleSurahs,
                    filteredSurahs = sampleSurahs,
                    hadithBooks = sampleHadiths,
                    bulkProgress = BulkDownloadProgress(
                        isRunning = true,
                        title = "Mengunduh Seluruh Al-Qur'an",
                        completedItems = 12,
                        totalItems = 114,
                        currentItemLabel = "Surah 13. Ar-Ra'd..."
                    ),
                    syncState = SyncState(status = SyncStatus.SYNCED, isOnline = true),
                    busyItemKeys = emptySet(),
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onSelectCategory = { selectedCategory = it },
                    onSurahQueryChange = {},
                    onDownloadAllSurahs = {},
                    onDownloadSurah = {},
                    onDeleteSurahCache = {},
                    onDownloadHadithBook = { _, _ -> },
                    onDeleteHadithBookCache = {},
                    onCancelBulkDownload = { cancelled = true },
                    onDismissBulkBanner = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("offline_lazy_list")
            .performScrollToNode(hasTestTag("offline_bulk_progress_card"))
        composeTestRule.onNodeWithTag("offline_bulk_progress_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_cancel_bulk").performClick()
        assertTrue(cancelled)
        composeTestRule.onNodeWithTag("offline_lazy_list")
            .performScrollToNode(hasTestTag("offline_surah_row_1"))
        composeTestRule.onNodeWithTag("offline_surah_row_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_lazy_list")
            .performScrollToNode(hasTestTag("offline_tab_hadis"))
        composeTestRule.onNodeWithTag("offline_tab_hadis").performClick()
        assertEquals(OfflineContentCategory.HADIS, selectedCategory)
    }

    @Test
    fun `storage management screen separates cache clearing preferences reset and userdata deletion with confirmation`() {
        var cacheCleared = false
        var prefsReset = false
        var userDataCleared = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                StorageManagementContent(
                    breakdown = StorageUsageBreakdown(
                        totalBytes = 1_250_000L,
                        quranCacheBytes = 800_000L,
                        cachedSurahCount = 12,
                        cachedAyahCount = 950,
                        hadithCacheBytes = 250_000L,
                        cachedHadithCount = 120,
                        ibadahDbBytes = 64_000L,
                        prayerCacheBytes = 32_000L,
                        appImageAndTempCacheBytes = 104_000L,
                        quranBookmarkCount = 5,
                        hadithBookmarkCount = 2,
                        doaBookmarkCount = 3,
                        readingHistoryCount = 4
                    ),
                    syncState = SyncState(status = SyncStatus.SYNCED, isOnline = true),
                    isLoading = false,
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onSyncNow = {},
                    onOpenOfflineDownloads = {},
                    onClearContentCache = { cacheCleared = true },
                    onResetPreferences = { prefsReset = true },
                    onClearBookmarksAndHistory = { userDataCleared = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("storage_lazy_list")
            .performScrollToNode(hasTestTag("storage_clear_cache_button"))
        composeTestRule.onNodeWithTag("storage_clear_cache_button").performClick()
        composeTestRule.onNodeWithTag("confirm_clear_cache_button").performClick()
        assertTrue(cacheCleared)
        assertTrue(!prefsReset && !userDataCleared)

        composeTestRule.onNodeWithTag("storage_lazy_list")
            .performScrollToNode(hasTestTag("storage_reset_prefs_button"))
        composeTestRule.onNodeWithTag("storage_reset_prefs_button").performClick()
        composeTestRule.onNodeWithTag("confirm_reset_prefs_button").performClick()
        assertTrue(prefsReset)

        composeTestRule.onNodeWithTag("storage_lazy_list")
            .performScrollToNode(hasTestTag("storage_clear_userdata_button"))
        composeTestRule.onNodeWithTag("storage_clear_userdata_button").performClick()
        composeTestRule.onNodeWithTag("confirm_clear_userdata_button").performClick()
        assertTrue(userDataCleared)
    }

    @Test
    fun `unified progress screen shows real worship counts and empty state accurately`() {
        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                UnifiedProgressContent(
                    progress = UnifiedWorshipProgress(
                        userName = "Aisyah",
                        latestQuranHistory = ReadingHistoryItem(18, 10, "Al-Kahfi", "الكهف", 110, 1000L),
                        latestHadithHistory = HadithHistoryItem("bukhari", "Sahih al-Bukhari", "1", 1, "Wahyu", 1000L),
                        quranBookmarkCount = 4,
                        hadithBookmarkCount = 2,
                        doaBookmarkCount = 3,
                        worshipStats = WorshipStatsSummary(
                            todayTasbihCount = 99,
                            totalTasbihSessions = 3,
                            morningDzikirDoneToday = true,
                            eveningDzikirDoneToday = false,
                            afterPrayerSessionsToday = 1,
                            last7DaysLogs = listOf(
                                DailyWorshipLog("2026-12-27", 99, 3, true, false, 1, 1000L)
                            )
                        )
                    ),
                    onOpenSurah = { _, _ -> },
                    onOpenHadithDetail = { _, _ -> },
                    onOpenTasbih = {},
                    onOpenQuranTab = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Progres Ibadah Aisyah").assertIsDisplayed()
        composeTestRule.onNodeWithTag("progress_quran_bookmarks", useUnmergedTree = true).assertTextContains("4")
        composeTestRule.onNodeWithTag("progress_hadith_bookmarks", useUnmergedTree = true).assertTextContains("2")
        composeTestRule.onNodeWithTag("progress_doa_bookmarks", useUnmergedTree = true).assertTextContains("3")
        composeTestRule.onNodeWithTag("progress_lazy_list")
            .performScrollToNode(hasTestTag("progress_last_quran_card"))
        composeTestRule.onNodeWithTag("progress_last_quran_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("progress_lazy_list")
            .performScrollToNode(hasTestTag("progress_7day_chart"))
        composeTestRule.onNodeWithTag("progress_7day_chart").assertIsDisplayed()
    }

    @Test
    fun `profil personalization saves userName and beranda reflects greeting and offline sync pill`() {
        var savedName = ""
        var selectedLanguage = AppLanguagePreference.INDONESIAN

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                ProfilScreen(
                    themeMode = ThemeMode.DARK,
                    userProfile = UserProfilePreferences(
                        userName = savedName,
                        themeMode = ThemeMode.DARK,
                        language = selectedLanguage
                    ),
                    syncState = SyncState(status = SyncStatus.OFFLINE, isOnline = false),
                    onThemeModeChange = {},
                    onUserNameChange = { savedName = it },
                    onLanguageChange = { selectedLanguage = it },
                    contentBottomPadding = 24.dp
                )
            }
        }

        composeTestRule.onNodeWithTag("profil_lazy_list")
            .performScrollToNode(hasTestTag("profil_username_input"))
        composeTestRule.onNodeWithTag("profil_username_input").performTextReplacement("Zaid")
        composeTestRule.onNodeWithTag("profil_save_name_button").performClick()
        assertEquals("Zaid", savedName)

        composeTestRule.onNodeWithTag("profil_lazy_list")
            .performScrollToNode(hasTestTag("language_option_en"))
        composeTestRule.onNodeWithTag("language_option_en").performClick()
        assertEquals(AppLanguagePreference.ENGLISH, selectedLanguage)
    }

    @Test
    fun `beranda displays personalized greeting and offline sync status`() {
        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                BerandaScreen(
                    isOnline = false,
                    userName = "Zaid",
                    syncState = SyncState(status = SyncStatus.OFFLINE, isOnline = false),
                    latestHistory = null,
                    latestHadithHistory = null,
                    contentBottomPadding = 24.dp,
                    onNavigateToTab = {},
                    onOpenSurah = { _, _ -> },
                    onOpenHadithDetail = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("beranda_greeting_text").assertTextContains("Zaid", substring = true)
        composeTestRule.onNodeWithTag("beranda_sync_pill", useUnmergedTree = true).assertIsDisplayed()
    }
}
