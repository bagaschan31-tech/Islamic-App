package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.ArabicFontChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hadithSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "islamic_app_hadith_settings"
)

data class HadithReaderSettings(
    val arabicFontSizeSp: Float = 24f,
    val translationFontSizeSp: Float = 15f,
    val arabicFont: ArabicFontChoice = ArabicFontChoice.AMIRI
)

class HadithSettingsRepository(private val context: Context) {

    private object Keys {
        val ARABIC_SIZE = floatPreferencesKey("hadith_arabic_size")
        val TRANSLATION_SIZE = floatPreferencesKey("hadith_translation_size")
        val ARABIC_FONT = stringPreferencesKey("hadith_arabic_font")
    }

    val settingsFlow: Flow<HadithReaderSettings> = context.hadithSettingsDataStore.data.map { prefs ->
        HadithReaderSettings(
            arabicFontSizeSp = prefs[Keys.ARABIC_SIZE] ?: 24f,
            translationFontSizeSp = prefs[Keys.TRANSLATION_SIZE] ?: 15f,
            arabicFont = ArabicFontChoice.fromKey(prefs[Keys.ARABIC_FONT])
        )
    }

    suspend fun updateSettings(transform: (HadithReaderSettings) -> HadithReaderSettings) {
        context.hadithSettingsDataStore.edit { prefs ->
            val current = HadithReaderSettings(
                arabicFontSizeSp = prefs[Keys.ARABIC_SIZE] ?: 24f,
                translationFontSizeSp = prefs[Keys.TRANSLATION_SIZE] ?: 15f,
                arabicFont = ArabicFontChoice.fromKey(prefs[Keys.ARABIC_FONT])
            )
            val updated = transform(current)
            prefs[Keys.ARABIC_SIZE] = updated.arabicFontSizeSp.coerceIn(18f, 38f)
            prefs[Keys.TRANSLATION_SIZE] = updated.translationFontSizeSp.coerceIn(12f, 22f)
            prefs[Keys.ARABIC_FONT] = updated.arabicFont.key
        }
    }

    suspend fun resetToDefaults() {
        context.hadithSettingsDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
