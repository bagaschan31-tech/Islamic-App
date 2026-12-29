package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguagePreference
import com.example.core.model.SavedCustomThemeSlot
import com.example.core.model.ThemeMode
import com.example.core.model.ThemePresetId
import com.example.core.model.ThemeStudioConfig
import com.example.core.model.UserProfilePreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "islamic_app_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PRESET_ID = stringPreferencesKey("theme_preset_id")
        val THEME_CUSTOM_PRIMARY_HEX = stringPreferencesKey("theme_custom_primary_hex")
        val THEME_CUSTOM_BACKGROUND_HEX = stringPreferencesKey("theme_custom_background_hex")
        val THEME_USE_CUSTOM_COLORS = booleanPreferencesKey("theme_use_custom_colors")
        val THEME_REDUCE_MOTION = booleanPreferencesKey("theme_reduce_motion")
        val SAVED_CUSTOM_NAME = stringPreferencesKey("saved_custom_theme_name")
        val SAVED_CUSTOM_PRIMARY_HEX = stringPreferencesKey("saved_custom_primary_hex")
        val SAVED_CUSTOM_BACKGROUND_HEX = stringPreferencesKey("saved_custom_background_hex")
        val USER_NAME = stringPreferencesKey("user_name")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
    }

    val themeModeFlow: Flow<ThemeMode> = context.userPrefsDataStore.data.map { prefs ->
        ThemeMode.fromStorage(prefs[Keys.THEME_MODE])
    }

    val themeConfigFlow: Flow<ThemeStudioConfig> = context.userPrefsDataStore.data.map { prefs ->
        val savedPrimary = prefs[Keys.SAVED_CUSTOM_PRIMARY_HEX]
        val savedBg = prefs[Keys.SAVED_CUSTOM_BACKGROUND_HEX]
        val savedSlot = if (!savedPrimary.isNullOrBlank() && !savedBg.isNullOrBlank()) {
            SavedCustomThemeSlot(
                name = prefs[Keys.SAVED_CUSTOM_NAME].orEmpty().ifBlank { "Tema Kustom Saya" },
                primaryHex = savedPrimary,
                backgroundHex = savedBg
            )
        } else {
            null
        }
        ThemeStudioConfig(
            activePreset = ThemePresetId.fromStorage(prefs[Keys.THEME_PRESET_ID]),
            themeMode = ThemeMode.fromStorage(prefs[Keys.THEME_MODE]),
            customPrimaryHex = prefs[Keys.THEME_CUSTOM_PRIMARY_HEX],
            customBackgroundHex = prefs[Keys.THEME_CUSTOM_BACKGROUND_HEX],
            useCustomColors = prefs[Keys.THEME_USE_CUSTOM_COLORS] ?: false,
            reduceMotion = prefs[Keys.THEME_REDUCE_MOTION] ?: false,
            savedCustomSlot = savedSlot
        )
    }

    val profileFlow: Flow<UserProfilePreferences> = context.userPrefsDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE_CODE] ?: AppLanguagePreference.INDONESIAN.code
        UserProfilePreferences(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            themeMode = ThemeMode.fromStorage(prefs[Keys.THEME_MODE]),
            language = AppLanguagePreference.entries.firstOrNull { it.code == langCode }
                ?: AppLanguagePreference.INDONESIAN,
            schemaVersion = prefs[Keys.SCHEMA_VERSION] ?: 1
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageValue
            prefs[Keys.SCHEMA_VERSION] = 2
        }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_REDUCE_MOTION] = enabled
            prefs[Keys.SCHEMA_VERSION] = 2
        }
    }

    suspend fun applyThemeConfig(config: ThemeStudioConfig) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = config.themeMode.storageValue
            prefs[Keys.THEME_PRESET_ID] = config.activePreset.storageValue
            prefs[Keys.THEME_USE_CUSTOM_COLORS] = config.useCustomColors
            prefs[Keys.THEME_REDUCE_MOTION] = config.reduceMotion
            if (config.customPrimaryHex.isNullOrBlank()) {
                prefs.remove(Keys.THEME_CUSTOM_PRIMARY_HEX)
            } else {
                prefs[Keys.THEME_CUSTOM_PRIMARY_HEX] = config.customPrimaryHex
            }
            if (config.customBackgroundHex.isNullOrBlank()) {
                prefs.remove(Keys.THEME_CUSTOM_BACKGROUND_HEX)
            } else {
                prefs[Keys.THEME_CUSTOM_BACKGROUND_HEX] = config.customBackgroundHex
            }
            prefs[Keys.SCHEMA_VERSION] = 2
        }
    }

    suspend fun saveCustomThemeSlot(slot: SavedCustomThemeSlot) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.SAVED_CUSTOM_NAME] = slot.name.trim().ifBlank { "Tema Kustom Saya" }
            prefs[Keys.SAVED_CUSTOM_PRIMARY_HEX] = slot.primaryHex
            prefs[Keys.SAVED_CUSTOM_BACKGROUND_HEX] = slot.backgroundHex
            prefs[Keys.SCHEMA_VERSION] = 2
        }
    }

    suspend fun resetThemeStudioToDefaults() {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = ThemeMode.SYSTEM.storageValue
            prefs[Keys.THEME_PRESET_ID] = ThemePresetId.SAGE_GREEN.storageValue
            prefs[Keys.THEME_USE_CUSTOM_COLORS] = false
            prefs[Keys.THEME_REDUCE_MOTION] = false
            prefs.remove(Keys.THEME_CUSTOM_PRIMARY_HEX)
            prefs.remove(Keys.THEME_CUSTOM_BACKGROUND_HEX)
            prefs[Keys.SCHEMA_VERSION] = 2
        }
    }

    suspend fun setUserName(name: String) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim().take(40)
            prefs[Keys.SCHEMA_VERSION] = 2
        }
    }

    suspend fun setLanguage(language: AppLanguagePreference) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = language.code
            prefs[Keys.SCHEMA_VERSION] = 2
        }
    }

    suspend fun resetToDefaults() {
        context.userPrefsDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.SCHEMA_VERSION] = 2
        }
    }
}
