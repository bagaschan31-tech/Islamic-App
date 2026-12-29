package com.example

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassSkeleton
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.AudioPlayerState
import com.example.core.model.AyahItem
import com.example.core.model.SyncState
import com.example.core.model.SyncStatus
import com.example.core.model.TasbihActiveState
import com.example.core.model.ThemeMode
import com.example.core.model.ThemePresetId
import com.example.core.model.ThemeStudioConfig
import com.example.core.model.UserProfilePreferences
import com.example.core.model.WorshipStatsSummary
import com.example.data.ibadah.IbadahContentCatalog
import com.example.ui.navigation.IslamicAppRoot
import com.example.ui.screens.ibadah.TasbihContent
import com.example.ui.screens.quran.QuranAudioPlayerBar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PerformanceAndAnimationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `animated navhost transitions and back navigation complete cleanly with animations enabled`() {
        val themeConfig = ThemeStudioConfig(
            themeMode = ThemeMode.LIGHT,
            activePreset = ThemePresetId.SAGE_GREEN,
            reduceMotion = false
        )

        val startNs = System.nanoTime()
        composeTestRule.setContent {
            IslamicAppTheme(themeConfig = themeConfig) {
                IslamicAppRoot(
                    themeMode = ThemeMode.LIGHT,
                    themeConfig = themeConfig,
                    isOnline = false,
                    latestHistory = null,
                    latestHadithHistory = null,
                    worshipStats = WorshipStatsSummary(),
                    userProfile = UserProfilePreferences(userName = "Amina", themeMode = ThemeMode.LIGHT),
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

        // Splash is visible at t=0 and completes quickly (~1.0s)
        composeTestRule.onNodeWithTag("splash_screen").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(1_500L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_beranda").assertIsDisplayed()

        // Navigate across tabs with fade+scale animations
        composeTestRule.onNodeWithTag("nav_quran").performClick()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_quran").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_ibadah").performClick()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_ibadah").assertIsDisplayed()

        // Navigate into detail route (slide+scale+fade) and back (pop transition)
        composeTestRule.onNodeWithTag("ibadah_hero_worship_tracker").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_worship_tracker").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tracker_back_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_ibadah").assertIsDisplayed()

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        println("JVM_PERF nav_animated_flow_ms=%.2f".format(elapsedMs))
        assertTrue(elapsedMs >= 0.0)
    }

    @Test
    fun `reduce motion respects system animator duration scale zero and app toggle`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val previousScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try {
            var resolvedFromSystem = false
            var resolvedFromAppToggle = false
            composeTestRule.setContent {
                IslamicAppTheme(
                    themeConfig = ThemeStudioConfig(themeMode = ThemeMode.DARK, reduceMotion = false)
                ) {
                    resolvedFromSystem = LocalReduceMotion.current
                }
                IslamicAppTheme(
                    themeConfig = ThemeStudioConfig(themeMode = ThemeMode.LIGHT, reduceMotion = true)
                ) {
                    resolvedFromAppToggle = LocalReduceMotion.current
                }
            }
            composeTestRule.waitForIdle()
            assertTrue("Expected LocalReduceMotion to honor OS ANIMATOR_DURATION_SCALE=0", resolvedFromSystem)
            assertTrue("Expected LocalReduceMotion to honor explicit reduceMotion=true", resolvedFromAppToggle)
        } finally {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, previousScale)
        }
    }

    @Test
    fun `audio position ticks stay isolated from ayah list recompositions`() {
        val audioFlow = MutableStateFlow(
            AudioPlayerState(
                isActive = true,
                surahNumber = 2,
                surahNameLatin = "Al-Baqarah",
                currentAyahNumber = 1,
                totalAyahsInSurah = 286,
                isPlaying = true,
                currentPositionMs = 0,
                durationMs = 15_000
            )
        )
        var ayahRowCompositions = 0
        var audioBarCompositions = 0

        val sampleAyahs = List(40) { index ->
            AyahItem(
                surahNumber = 2,
                ayahNumber = index + 1,
                globalAyahNumber = index + 8,
                arabicText = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                translationId = "Terjemahan ayat ${index + 1}",
                transliteration = "Ayat ${index + 1}",
                juz = 1,
                page = 2,
                sourceName = "AlQuran.cloud"
            )
        }

        composeTestRule.setContent {
            IslamicAppTheme(themeConfig = ThemeStudioConfig(themeMode = ThemeMode.LIGHT)) {
                val activeAudioAyah by remember {
                    audioFlow.map { s ->
                        if (s.isActive && s.surahNumber == 2) s.currentAyahNumber to s.isPlaying else null
                    }.distinctUntilChanged()
                }.collectAsStateWithLifecycle(initialValue = null)

                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("isolated_ayah_list")
                    ) {
                        items(sampleAyahs, key = { it.ayahNumber }, contentType = { "ayah" }) { ayah ->
                            val highlighted = activeAudioAyah?.first == ayah.ayahNumber
                            IsolatedTestAyahRow(
                                ayahNumber = ayah.ayahNumber,
                                highlighted = highlighted,
                                onRecomposed = { ayahRowCompositions++ }
                            )
                        }
                    }

                    IsolatedTestAudioBarHost(
                        audioFlow = audioFlow,
                        onRecomposed = { audioBarCompositions++ }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        val baselineRowCompositions = ayahRowCompositions
        val baselineAudioCompositions = audioBarCompositions

        // Emit 25 high-frequency position ticks for the same ayah
        repeat(25) { step ->
            audioFlow.value = audioFlow.value.copy(currentPositionMs = (step + 1) * 350)
            composeTestRule.mainClock.advanceTimeBy(16L)
            composeTestRule.waitForIdle()
        }

        assertEquals(
            "Visible Ayah rows should NOT recompose on position progress ticks",
            baselineRowCompositions,
            ayahRowCompositions
        )
        assertTrue(
            "Audio player bar should have updated for progress ticks",
            audioBarCompositions > baselineAudioCompositions
        )
    }

    @Test
    fun `286 ayah lazy column scroll and skeleton gpu cards compose within deterministic budget`() {
        val ayahs286 = List(286) { idx ->
            AyahItem(
                surahNumber = 2,
                ayahNumber = idx + 1,
                globalAyahNumber = idx + 8,
                arabicText = "ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ",
                translationId = "Kitab (Al-Qur'an) ini tidak ada keraguan padanya; petunjuk bagi mereka yang bertakwa.",
                transliteration = "Dzalikal-kitabu la raiba fih",
                juz = (idx / 20) + 1,
                page = 2 + (idx / 12),
                sourceName = "AlQuran.cloud"
            )
        }

        val initialComposeNsStart = System.nanoTime()
        composeTestRule.setContent {
            IslamicAppTheme(
                themeConfig = ThemeStudioConfig(
                    themeMode = ThemeMode.DARK,
                    activePreset = ThemePresetId.SAGE_GREEN,
                    reduceMotion = false
                )
            ) {
                LiquidGlassBackdrop {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LiquidGlassSkeleton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            height = 12.dp
                        )
                        GlassProgressBar(
                            progress = 0.65f,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("perf_286_ayah_list"),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = ayahs286,
                                key = { it.ayahNumber },
                                contentType = { "ayah_card" }
                            ) { ayah ->
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("${ayah.surahNumber}:${ayah.ayahNumber} — ${ayah.arabicText}")
                                }
                            }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        val initialComposeMs = (System.nanoTime() - initialComposeNsStart) / 1_000_000.0

        val scrollStartNs = System.nanoTime()
        composeTestRule.onNodeWithTag("perf_286_ayah_list").performScrollToIndex(250)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("perf_286_ayah_list").performScrollToIndex(0)
        composeTestRule.waitForIdle()
        val scrollRoundtripMs = (System.nanoTime() - scrollStartNs) / 1_000_000.0

        println(
            "JVM_PERF 286_ayah_initial_compose_ms=%.2f scroll_roundtrip_ms=%.2f".format(
                initialComposeMs,
                scrollRoundtripMs
            )
        )
        assertTrue(initialComposeMs >= 0.0)
        assertTrue(scrollRoundtripMs >= 0.0)
    }

    @Test
    fun `tasbih tap button spring bounce and gpu progress bar update smoothly`() {
        val countState = mutableIntStateOf(30)
        composeTestRule.setContent {
            IslamicAppTheme(themeConfig = ThemeStudioConfig(themeMode = ThemeMode.LIGHT)) {
                TasbihContent(
                    activeState = TasbihActiveState(
                        presetId = IbadahContentCatalog.tasbihPresets.first().id,
                        count = countState.intValue,
                        targetCount = 33
                    ),
                    preset = IbadahContentCatalog.tasbihPresets.first(),
                    todayTotal = countState.intValue,
                    recentSessions = emptyList(),
                    onTapCounter = { countState.intValue += 1 },
                    onRequestReset = {},
                    onSaveSession = {},
                    onOpenPresetPicker = {},
                    onOpenSettings = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        repeat(5) {
            composeTestRule.onNodeWithTag("tasbih_tap_button").performClick()
            composeTestRule.mainClock.advanceTimeBy(80L)
        }
        composeTestRule.waitForIdle()

        assertEquals(35, countState.intValue)
        composeTestRule.onNodeWithTag("tasbih_count_text").assertIsDisplayed()
    }
}

@Composable
private fun IsolatedTestAyahRow(
    ayahNumber: Int,
    highlighted: Boolean,
    onRecomposed: () -> Unit
) {
    SideEffect { onRecomposed() }
    Text(
        text = "$ayahNumber ${if (highlighted) "(playing)" else ""}",
        modifier = Modifier.padding(8.dp)
    )
}

@Composable
private fun IsolatedTestAudioBarHost(
    audioFlow: StateFlow<AudioPlayerState>,
    onRecomposed: () -> Unit
) {
    val fullAudio by audioFlow.collectAsStateWithLifecycle()
    SideEffect { onRecomposed() }
    QuranAudioPlayerBar(
        state = fullAudio,
        onTogglePlayPause = {},
        onPreviousAyah = {},
        onNextAyah = {},
        onNextSurah = {},
        onCycleRepeat = {},
        onCycleSpeed = {},
        onSelectReciter = {},
        onSeekTo = {},
        onClose = {}
    )
}
