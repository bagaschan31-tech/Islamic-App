package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.ArabicFontChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ibadahSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ibadah_settings"
)

data class IbadahSettings(
    val tasbihVibrationEnabled: Boolean = true,
    val tasbihSoundEnabled: Boolean = false,
    val doaArabicFontSizeSp: Float = 26f,
    val doaTranslationFontSizeSp: Float = 15f,
    val doaArabicFont: ArabicFontChoice = ArabicFontChoice.AMIRI,
    val schemaVersion: Int = 1
)

class IbadahSettingsRepository(private val context: Context) {

    private val keyVibration = booleanPreferencesKey("tasbih_vibration")
    private val keySound = booleanPreferencesKey("tasbih_sound")
    private val keyDoaArabicSize = floatPreferencesKey("doa_arabic_size")
    private val keyDoaTransSize = floatPreferencesKey("doa_trans_size")
    private val keyDoaFont = stringPreferencesKey("doa_arabic_font")
    private val keySchemaVersion = intPreferencesKey("schema_version")

    val settingsFlow: Flow<IbadahSettings> = context.ibadahSettingsDataStore.data.map { prefs ->
        IbadahSettings(
            tasbihVibrationEnabled = prefs[keyVibration] ?: true,
            tasbihSoundEnabled = prefs[keySound] ?: false,
            doaArabicFontSizeSp = (prefs[keyDoaArabicSize] ?: 26f).coerceIn(18f, 38f),
            doaTranslationFontSizeSp = (prefs[keyDoaTransSize] ?: 15f).coerceIn(12f, 22f),
            doaArabicFont = runCatching {
                ArabicFontChoice.valueOf(prefs[keyDoaFont] ?: ArabicFontChoice.AMIRI.name)
            }.getOrDefault(ArabicFontChoice.AMIRI),
            schemaVersion = prefs[keySchemaVersion] ?: 1
        )
    }

    suspend fun updateSettings(transform: (IbadahSettings) -> IbadahSettings) {
        context.ibadahSettingsDataStore.edit { prefs ->
            val current = IbadahSettings(
                tasbihVibrationEnabled = prefs[keyVibration] ?: true,
                tasbihSoundEnabled = prefs[keySound] ?: false,
                doaArabicFontSizeSp = (prefs[keyDoaArabicSize] ?: 26f).coerceIn(18f, 38f),
                doaTranslationFontSizeSp = (prefs[keyDoaTransSize] ?: 15f).coerceIn(12f, 22f),
                doaArabicFont = runCatching {
                    ArabicFontChoice.valueOf(prefs[keyDoaFont] ?: ArabicFontChoice.AMIRI.name)
                }.getOrDefault(ArabicFontChoice.AMIRI),
                schemaVersion = prefs[keySchemaVersion] ?: 1
            )
            val updated = transform(current)
            prefs[keyVibration] = updated.tasbihVibrationEnabled
            prefs[keySound] = updated.tasbihSoundEnabled
            prefs[keyDoaArabicSize] = updated.doaArabicFontSizeSp.coerceIn(18f, 38f)
            prefs[keyDoaTransSize] = updated.doaTranslationFontSizeSp.coerceIn(12f, 22f)
            prefs[keyDoaFont] = updated.doaArabicFont.name
            prefs[keySchemaVersion] = updated.schemaVersion
        }
    }

    suspend fun resetToDefaults() {
        context.ibadahSettingsDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
