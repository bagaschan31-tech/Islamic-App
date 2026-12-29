package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.ArabicFontChoice
import com.example.core.model.QuranReaderSettings
import com.example.core.model.ReaderThemeOverride
import com.example.core.model.ReciterOption
import com.example.core.model.TafsirSourceOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.quranSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "islamic_app_quran_settings"
)

class QuranSettingsRepository(private val context: Context) {

    private object Keys {
        val ARABIC_FONT_SIZE = floatPreferencesKey("arabic_font_size")
        val TRANSLATION_FONT_SIZE = floatPreferencesKey("translation_font_size")
        val ARABIC_FONT_FAMILY = stringPreferencesKey("arabic_font_family")
        val VERSE_SPACING = floatPreferencesKey("verse_spacing")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_translation")
        val SHOW_TRANSLITERATION = booleanPreferencesKey("show_transliteration")
        val TRANSLATION_ONLY = booleanPreferencesKey("translation_only")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val FOCUS_MODE = booleanPreferencesKey("focus_mode")
        val FULL_SCREEN_MODE = booleanPreferencesKey("full_screen_mode")
        val SHOW_TAJWEED = booleanPreferencesKey("show_tajweed")
        val PREFERRED_TAFSIR_SOURCE = stringPreferencesKey("preferred_tafsir_source")
        val AUTO_ADVANCE_AUDIO = booleanPreferencesKey("auto_advance_audio")
    }

    val settingsFlow: Flow<QuranReaderSettings> = context.quranSettingsDataStore.data.map { prefs ->
        readSettings(prefs)
    }

    suspend fun updateSettings(transform: (QuranReaderSettings) -> QuranReaderSettings) {
        context.quranSettingsDataStore.edit { prefs ->
            val current = readSettings(prefs)
            val updated = transform(current)
            prefs[Keys.ARABIC_FONT_SIZE] = updated.arabicFontSizeSp
            prefs[Keys.TRANSLATION_FONT_SIZE] = updated.translationFontSizeSp
            prefs[Keys.ARABIC_FONT_FAMILY] = updated.arabicFont.key
            prefs[Keys.VERSE_SPACING] = updated.verseSpacingDp
            prefs[Keys.SHOW_TRANSLATION] = updated.showTranslation
            prefs[Keys.SHOW_TRANSLITERATION] = updated.showTransliteration
            prefs[Keys.TRANSLATION_ONLY] = updated.translationOnlyMode
            prefs[Keys.READER_THEME] = updated.readerTheme.key
            prefs[Keys.RECITER_ID] = updated.reciter.id
            prefs[Keys.PLAYBACK_SPEED] = updated.playbackSpeed
            prefs[Keys.FOCUS_MODE] = updated.focusMode
            prefs[Keys.FULL_SCREEN_MODE] = updated.fullScreenMode
            prefs[Keys.SHOW_TAJWEED] = updated.showTajweed
            prefs[Keys.PREFERRED_TAFSIR_SOURCE] = updated.preferredTafsirSourceKey
            prefs[Keys.AUTO_ADVANCE_AUDIO] = updated.autoAdvanceAudio
        }
    }

    private fun readSettings(prefs: Preferences): QuranReaderSettings = QuranReaderSettings(
        arabicFontSizeSp = prefs[Keys.ARABIC_FONT_SIZE] ?: 28f,
        translationFontSizeSp = prefs[Keys.TRANSLATION_FONT_SIZE] ?: 15f,
        arabicFont = ArabicFontChoice.fromKey(prefs[Keys.ARABIC_FONT_FAMILY]),
        verseSpacingDp = prefs[Keys.VERSE_SPACING] ?: 14f,
        showTranslation = prefs[Keys.SHOW_TRANSLATION] ?: true,
        showTransliteration = prefs[Keys.SHOW_TRANSLITERATION] ?: false,
        translationOnlyMode = prefs[Keys.TRANSLATION_ONLY] ?: false,
        readerTheme = ReaderThemeOverride.fromKey(prefs[Keys.READER_THEME]),
        reciter = ReciterOption.fromId(prefs[Keys.RECITER_ID]),
        playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
        focusMode = prefs[Keys.FOCUS_MODE] ?: false,
        fullScreenMode = prefs[Keys.FULL_SCREEN_MODE] ?: false,
        showTajweed = prefs[Keys.SHOW_TAJWEED] ?: false,
        preferredTafsirSourceKey = prefs[Keys.PREFERRED_TAFSIR_SOURCE] ?: TafsirSourceOption.MUNTAKHAB_ID.key,
        autoAdvanceAudio = prefs[Keys.AUTO_ADVANCE_AUDIO] ?: true
    )

    suspend fun resetToDefaults() {
        context.quranSettingsDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
