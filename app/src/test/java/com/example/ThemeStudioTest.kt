package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.core.designsystem.HexColorUtils
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.designsystem.ThemeEngine
import com.example.core.model.SavedCustomThemeSlot
import com.example.core.model.SyncState
import com.example.core.model.SyncStatus
import com.example.core.model.ThemeMode
import com.example.core.model.ThemePresetId
import com.example.core.model.ThemeStudioConfig
import com.example.core.model.UserProfilePreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.screens.settings.PengaturanScreen
import com.example.ui.screens.themestudio.ThemeStudioScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeStudioTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `all 8 curated presets resolve valid light and dark palettes with strong text contrast`() {
        val presets = ThemePresetId.selectablePresets
        assertEquals(8, presets.size)

        val lightPrimaries = mutableSetOf<Color>()
        presets.forEach { preset ->
            val light = ThemeEngine.presetTokensFor(preset, darkTheme = false)
            val dark = ThemeEngine.presetTokensFor(preset, darkTheme = true)

            assertFalse(light.isDark)
            assertTrue(dark.isDark)
            assertNotEquals(light.background, dark.background)

            val lightTextRatio = HexColorUtils.contrastRatio(light.textPrimary, light.surface)
            val darkTextRatio = HexColorUtils.contrastRatio(dark.textPrimary, dark.surface)
            val lightOnPrimaryRatio = HexColorUtils.contrastRatio(light.onPrimary, light.primary)
            val darkOnPrimaryRatio = HexColorUtils.contrastRatio(dark.onPrimary, dark.primary)

            assertTrue("${preset.name} light text contrast too low: $lightTextRatio", lightTextRatio >= 7.0f)
            assertTrue("${preset.name} dark text contrast too low: $darkTextRatio", darkTextRatio >= 7.0f)
            assertTrue("${preset.name} light onPrimary contrast too low: $lightOnPrimaryRatio", lightOnPrimaryRatio >= 4.5f)
            assertTrue("${preset.name} dark onPrimary contrast too low: $darkOnPrimaryRatio", darkOnPrimaryRatio >= 4.5f)

            lightPrimaries.add(light.primary)
        }

        // All 8 presets have distinct brand primary colors
        assertEquals(8, lightPrimaries.size)
    }

    @Test
    fun `hex validation and normalization reject invalid codes and preserve valid 6-digit hex`() {
        assertTrue(HexColorUtils.isValidHex("#365E52"))
        assertTrue(HexColorUtils.isValidHex("634e8e"))
        assertFalse(HexColorUtils.isValidHex("#12345"))
        assertFalse(HexColorUtils.isValidHex("#GGGGGG"))
        assertFalse(HexColorUtils.isValidHex(""))

        assertEquals("#AABBCC", HexColorUtils.normalizeInput("aabbcczz"))
        assertEquals("", HexColorUtils.normalizeInput("!!!"))

        val parsed = HexColorUtils.parseHexColorOrNull("#1D5C83")
        assertNotNull(parsed)
        assertEquals("#1D5C83", HexColorUtils.toHexString(parsed!!))
        assertNull(HexColorUtils.parseHexColorOrNull("#XYZ123"))

        // HSV round-trip produces valid #RRGGBB
        val hsvColor = HexColorUtils.hsvToColor(160f, 0.65f, 0.55f)
        val hsvHex = HexColorUtils.toHexString(hsvColor)
        assertTrue(HexColorUtils.isValidHex(hsvHex))
    }

    @Test
    fun `automatic contrast guard protects unreadable primary and background combinations`() {
        // Extremely low contrast: white primary on white background
        val guardedLight = HexColorUtils.ensureReadablePrimaryForBackground(
            candidatePrimary = Color(0xFFFAFAFA),
            background = Color(0xFFFFFFFF)
        )
        assertTrue(HexColorUtils.contrastRatio(guardedLight, Color(0xFFFFFFFF)) >= 3.2f)

        // Extremely low contrast: near-black primary on near-black background
        val guardedDark = HexColorUtils.ensureReadablePrimaryForBackground(
            candidatePrimary = Color(0xFF101214),
            background = Color(0xFF0E1012)
        )
        assertTrue(HexColorUtils.contrastRatio(guardedDark, Color(0xFF0E1012)) >= 3.2f)

        // Custom dark-mode config with light background hex still maintains readable text
        val resolved = ThemeEngine.resolveTokens(
            config = ThemeStudioConfig(
                activePreset = ThemePresetId.CUSTOM,
                themeMode = ThemeMode.DARK,
                useCustomColors = true,
                customPrimaryHex = "#111111",
                customBackgroundHex = "#FFFFFF"
            ),
            darkTheme = true
        )
        assertTrue(HexColorUtils.contrastRatio(resolved.textPrimary, resolved.surface) >= 7.0f)
        assertTrue(HexColorUtils.contrastRatio(resolved.onPrimary, resolved.primary) >= 4.5f)
    }

    @Test
    fun `live preview updates immediately without altering active theme until terapkan is clicked`() {
        var appliedConfig by mutableStateOf(
            ThemeStudioConfig(
                activePreset = ThemePresetId.SAGE_GREEN,
                themeMode = ThemeMode.LIGHT
            )
        )
        var savedSlot: SavedCustomThemeSlot? = null
        var resetCalled = false

        composeTestRule.setContent {
            IslamicAppTheme(themeConfig = appliedConfig) {
                ThemeStudioScreen(
                    activeConfig = appliedConfig,
                    onApplyThemeConfig = { appliedConfig = it },
                    onSaveCustomThemeSlot = { savedSlot = it },
                    onResetThemeStudio = {
                        resetCalled = true
                        appliedConfig = ThemeStudioConfig(savedCustomSlot = appliedConfig.savedCustomSlot)
                    },
                    onBack = {}
                )
            }
        }

        // Initially active Sage Green
        composeTestRule.onNodeWithTag("theme_studio_status_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aktif").assertIsDisplayed()
        assertEquals(ThemePresetId.SAGE_GREEN, appliedConfig.activePreset)

        // Select Ocean Blue preset -> live preview updates pill & changes to "Preview", global appliedConfig stays Sage Green!
        composeTestRule.onNodeWithTag("theme_studio_list")
            .performScrollToNode(hasTestTag("theme_preset_ocean_blue"))
        composeTestRule.onNodeWithTag("theme_preset_ocean_blue").performClick()

        composeTestRule.onNodeWithText("Preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_studio_list")
            .performScrollToNode(hasTestTag("theme_studio_live_preview"))
        composeTestRule.onNodeWithTag("theme_studio_live_preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pratinjau langsung — tekan Terapkan untuk menyimpan").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Ocean Blue").fetchSemanticsNodes().isNotEmpty())
        assertEquals(ThemePresetId.SAGE_GREEN, appliedConfig.activePreset)

        // Invalid HEX disables Apply button
        composeTestRule.onNodeWithTag("theme_studio_list")
            .performScrollToNode(hasTestTag("theme_studio_hex_input"))
        composeTestRule.onNodeWithTag("theme_studio_hex_input").performTextReplacement("#12Z")
        composeTestRule.onNodeWithTag("theme_studio_list")
            .performScrollToNode(hasTestTag("theme_studio_apply_button"))
        composeTestRule.onNodeWithTag("theme_studio_apply_button").assertIsNotEnabled()

        // Enter valid custom HEX -> Apply becomes enabled, Save stores custom slot, Apply persists globally
        composeTestRule.onNodeWithTag("theme_studio_list")
            .performScrollToNode(hasTestTag("theme_studio_hex_input"))
        composeTestRule.onNodeWithTag("theme_studio_hex_input").performTextReplacement("#1B7A68")

        composeTestRule.onNodeWithTag("theme_studio_list")
            .performScrollToNode(hasTestTag("theme_studio_bottom_spacer"))
        composeTestRule.onNodeWithTag("theme_studio_save_button").assertIsEnabled().performClick()
        assertNotNull(savedSlot)
        assertEquals("#1B7A68", savedSlot?.primaryHex)

        composeTestRule.onNodeWithTag("theme_studio_apply_button").assertIsEnabled().performClick()
        assertEquals(ThemePresetId.CUSTOM, appliedConfig.activePreset)
        assertTrue(appliedConfig.useCustomColors)
        assertEquals("#1B7A68", appliedConfig.customPrimaryHex)

        // Reset restores Sage Green default
        composeTestRule.onNodeWithTag("theme_studio_list")
            .performScrollToNode(hasTestTag("theme_studio_bottom_spacer"))
        composeTestRule.onNodeWithTag("theme_studio_reset_button").performClick()
        assertTrue(resetCalled)
        assertEquals(ThemePresetId.SAGE_GREEN, appliedConfig.activePreset)
        assertFalse(appliedConfig.useCustomColors)
    }

    @Test
    fun `datastore persists theme preset mode custom hex reduce motion and preserves profile on theme reset`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = UserPreferencesRepository(context)
        repo1.resetToDefaults()

        repo1.setUserName("Aisyah")
        val customSlot = SavedCustomThemeSlot(
            name = "Palet Favorit",
            primaryHex = "#634E8E",
            backgroundHex = "#F8F5FC"
        )
        repo1.saveCustomThemeSlot(customSlot)
        repo1.applyThemeConfig(
            ThemeStudioConfig(
                activePreset = ThemePresetId.CUSTOM,
                themeMode = ThemeMode.DARK,
                useCustomColors = true,
                customPrimaryHex = "#634E8E",
                customBackgroundHex = "#F8F5FC",
                savedCustomSlot = customSlot,
                reduceMotion = true
            )
        )

        // Read back through a fresh repository instance using the same DataStore
        val repo2 = UserPreferencesRepository(context)
        val loadedConfig = repo2.themeConfigFlow.first()
        val loadedProfile = repo2.profileFlow.first()

        assertEquals(ThemePresetId.CUSTOM, loadedConfig.activePreset)
        assertEquals(ThemeMode.DARK, loadedConfig.themeMode)
        assertTrue(loadedConfig.useCustomColors)
        assertEquals("#634E8E", loadedConfig.customPrimaryHex)
        assertEquals("#F8F5FC", loadedConfig.customBackgroundHex)
        assertEquals(customSlot, loadedConfig.savedCustomSlot)
        assertTrue(loadedConfig.reduceMotion)
        assertEquals("Aisyah", loadedProfile.userName)

        // Reset Theme Studio resets theme to Sage Green/System but keeps user name
        repo2.resetThemeStudioToDefaults()
        val afterResetConfig = repo2.themeConfigFlow.first()
        val afterResetProfile = repo2.profileFlow.first()

        assertEquals(ThemePresetId.SAGE_GREEN, afterResetConfig.activePreset)
        assertEquals(ThemeMode.SYSTEM, afterResetConfig.themeMode)
        assertFalse(afterResetConfig.useCustomColors)
        assertEquals("Aisyah", afterResetProfile.userName)

        repo2.resetToDefaults()
    }

    @Test
    fun `pengaturan screen opens theme studio switches display mode and toggles reduce motion`() {
        var openedThemeStudio = false
        var selectedMode = ThemeMode.SYSTEM
        var reduceMotion = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = selectedMode) {
                PengaturanScreen(
                    themeConfig = ThemeStudioConfig(
                        activePreset = ThemePresetId.MIDNIGHT_EMERALD,
                        themeMode = selectedMode,
                        reduceMotion = reduceMotion
                    ),
                    userProfile = UserProfilePreferences(userName = "Ahmad", themeMode = selectedMode),
                    syncState = SyncState(status = SyncStatus.SYNCED, isOnline = true),
                    onOpenThemeStudio = { openedThemeStudio = true },
                    onThemeModeChange = { selectedMode = it },
                    onReduceMotionChange = { reduceMotion = it },
                    onLanguageChange = {},
                    onSyncNow = {},
                    onOpenOfflineDownloads = {},
                    onOpenStorageManagement = {},
                    onOpenPrayerTimes = {},
                    onOpenUnifiedProgress = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_open_theme_studio").assertIsDisplayed().performClick()
        assertTrue(openedThemeStudio)

        composeTestRule.onNodeWithTag("settings_theme_mode_dark").performClick()
        assertEquals(ThemeMode.DARK, selectedMode)

        composeTestRule.onNodeWithTag("settings_reduce_motion_switch").performClick()
        assertTrue(reduceMotion)
    }
}
