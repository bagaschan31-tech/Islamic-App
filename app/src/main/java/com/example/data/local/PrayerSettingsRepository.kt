package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AsrSchool
import com.example.core.model.LocationSource
import com.example.core.model.PrayerCalculationMethod
import com.example.core.model.PrayerMinuteOffsets
import com.example.core.model.PrayerNotificationSettings
import com.example.core.model.RamadanModePreference
import com.example.core.model.ReminderSoundChoice
import com.example.core.model.SavedLocation
import com.example.core.model.TimeFormatPreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.prayerSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "prayer_settings"
)

data class PrayerSettings(
    val savedLocation: SavedLocation? = null,
    val calculationMethod: PrayerCalculationMethod = PrayerCalculationMethod.KEMENAG,
    val asrSchool: AsrSchool = AsrSchool.SHAFII,
    val timeFormat: TimeFormatPreference = TimeFormatPreference.H24,
    val hijriAdjustmentDays: Int = 0,
    val ramadanModePreference: RamadanModePreference = RamadanModePreference.AUTO,
    val offsets: PrayerMinuteOffsets = PrayerMinuteOffsets(),
    val notifications: PrayerNotificationSettings = PrayerNotificationSettings(),
    val schemaVersion: Int = 2
)

class PrayerSettingsRepository(private val context: Context) {

    private object Keys {
        val HAS_LOCATION = booleanPreferencesKey("has_location")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val CITY_NAME = stringPreferencesKey("city_name")
        val REGION_NAME = stringPreferencesKey("region_name")
        val LOCATION_SOURCE = stringPreferencesKey("location_source")
        val LOCATION_UPDATED_AT = longPreferencesKey("location_updated_at")

        val METHOD_ID = intPreferencesKey("calculation_method_id")
        val SCHOOL_ID = intPreferencesKey("asr_school_id")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val HIJRI_ADJUSTMENT = intPreferencesKey("hijri_adjustment_days")

        val OFFSET_FAJR = intPreferencesKey("offset_fajr")
        val OFFSET_DHUHR = intPreferencesKey("offset_dhuhr")
        val OFFSET_ASR = intPreferencesKey("offset_asr")
        val OFFSET_MAGHRIB = intPreferencesKey("offset_maghrib")
        val OFFSET_ISHA = intPreferencesKey("offset_isha")

        val NOTIF_MASTER = booleanPreferencesKey("notif_master")
        val NOTIF_IMSAK = booleanPreferencesKey("notif_imsak")
        val NOTIF_FAJR = booleanPreferencesKey("notif_fajr")
        val NOTIF_DHUHR = booleanPreferencesKey("notif_dhuhr")
        val NOTIF_ASR = booleanPreferencesKey("notif_asr")
        val NOTIF_MAGHRIB = booleanPreferencesKey("notif_maghrib")
        val NOTIF_ISHA = booleanPreferencesKey("notif_isha")
        val NOTIF_MINUTES_BEFORE = intPreferencesKey("notif_minutes_before")
        val NOTIF_SOUND = stringPreferencesKey("notif_sound")
        val RAMADAN_MODE = stringPreferencesKey("ramadan_mode")
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
    }

    val settingsFlow: Flow<PrayerSettings> = context.prayerSettingsDataStore.data.map { prefs ->
        decodeSettings(prefs)
    }

    suspend fun saveLocation(location: SavedLocation) {
        updateSettings { it.copy(savedLocation = location) }
    }

    suspend fun clearLocation() {
        updateSettings { it.copy(savedLocation = null) }
    }

    suspend fun updateSettings(transform: (PrayerSettings) -> PrayerSettings) {
        context.prayerSettingsDataStore.edit { prefs ->
            val current = decodeSettings(prefs)
            val updated = transform(current)

            if (updated.savedLocation != null) {
                prefs[Keys.HAS_LOCATION] = true
                prefs[Keys.LATITUDE] = updated.savedLocation.latitude
                prefs[Keys.LONGITUDE] = updated.savedLocation.longitude
                prefs[Keys.CITY_NAME] = updated.savedLocation.cityName
                prefs[Keys.REGION_NAME] = updated.savedLocation.regionName
                prefs[Keys.LOCATION_SOURCE] = updated.savedLocation.source.name
                prefs[Keys.LOCATION_UPDATED_AT] = updated.savedLocation.updatedAtMillis
            } else {
                prefs[Keys.HAS_LOCATION] = false
                prefs.remove(Keys.LATITUDE)
                prefs.remove(Keys.LONGITUDE)
                prefs.remove(Keys.CITY_NAME)
                prefs.remove(Keys.REGION_NAME)
                prefs.remove(Keys.LOCATION_SOURCE)
                prefs.remove(Keys.LOCATION_UPDATED_AT)
            }

            prefs[Keys.METHOD_ID] = updated.calculationMethod.alAdhanId
            prefs[Keys.SCHOOL_ID] = updated.asrSchool.alAdhanId
            prefs[Keys.TIME_FORMAT] = updated.timeFormat.name
            prefs[Keys.HIJRI_ADJUSTMENT] = updated.hijriAdjustmentDays.coerceIn(-2, 2)

            prefs[Keys.OFFSET_FAJR] = updated.offsets.fajr.coerceIn(-30, 30)
            prefs[Keys.OFFSET_DHUHR] = updated.offsets.dhuhr.coerceIn(-30, 30)
            prefs[Keys.OFFSET_ASR] = updated.offsets.asr.coerceIn(-30, 30)
            prefs[Keys.OFFSET_MAGHRIB] = updated.offsets.maghrib.coerceIn(-30, 30)
            prefs[Keys.OFFSET_ISHA] = updated.offsets.isha.coerceIn(-30, 30)

            prefs[Keys.NOTIF_MASTER] = updated.notifications.masterEnabled
            prefs[Keys.NOTIF_IMSAK] = updated.notifications.imsakEnabled
            prefs[Keys.NOTIF_FAJR] = updated.notifications.fajrEnabled
            prefs[Keys.NOTIF_DHUHR] = updated.notifications.dhuhrEnabled
            prefs[Keys.NOTIF_ASR] = updated.notifications.asrEnabled
            prefs[Keys.NOTIF_MAGHRIB] = updated.notifications.maghribEnabled
            prefs[Keys.NOTIF_ISHA] = updated.notifications.ishaEnabled
            prefs[Keys.NOTIF_MINUTES_BEFORE] = updated.notifications.minutesBefore.coerceIn(0, 30)
            prefs[Keys.NOTIF_SOUND] = updated.notifications.soundChoice.name
            prefs[Keys.RAMADAN_MODE] = updated.ramadanModePreference.name
            prefs[Keys.SCHEMA_VERSION] = updated.schemaVersion
        }
    }

    suspend fun resetToDefaults(preserveLocation: Boolean = true) {
        context.prayerSettingsDataStore.edit { prefs ->
            val savedLoc = if (preserveLocation) decodeSettings(prefs).savedLocation else null
            prefs.clear()
            if (savedLoc != null) {
                prefs[Keys.HAS_LOCATION] = true
                prefs[Keys.LATITUDE] = savedLoc.latitude
                prefs[Keys.LONGITUDE] = savedLoc.longitude
                prefs[Keys.CITY_NAME] = savedLoc.cityName
                prefs[Keys.REGION_NAME] = savedLoc.regionName
                prefs[Keys.LOCATION_SOURCE] = savedLoc.source.name
                prefs[Keys.LOCATION_UPDATED_AT] = savedLoc.updatedAtMillis
            }
        }
    }

    private fun decodeSettings(prefs: Preferences): PrayerSettings {
        val hasLocation = prefs[Keys.HAS_LOCATION] ?: false
        val savedLocation = if (hasLocation) {
            val lat = prefs[Keys.LATITUDE]
            val lon = prefs[Keys.LONGITUDE]
            if (lat != null && lon != null) {
                SavedLocation(
                    latitude = lat,
                    longitude = lon,
                    cityName = prefs[Keys.CITY_NAME].orEmpty(),
                    regionName = prefs[Keys.REGION_NAME].orEmpty(),
                    source = runCatching {
                        LocationSource.valueOf(prefs[Keys.LOCATION_SOURCE] ?: LocationSource.MANUAL.name)
                    }.getOrDefault(LocationSource.MANUAL),
                    updatedAtMillis = prefs[Keys.LOCATION_UPDATED_AT] ?: 0L
                )
            } else {
                null
            }
        } else {
            null
        }

        return PrayerSettings(
            savedLocation = savedLocation,
            calculationMethod = PrayerCalculationMethod.fromId(
                prefs[Keys.METHOD_ID] ?: PrayerCalculationMethod.KEMENAG.alAdhanId
            ),
            asrSchool = AsrSchool.fromId(
                prefs[Keys.SCHOOL_ID] ?: AsrSchool.SHAFII.alAdhanId
            ),
            timeFormat = runCatching {
                TimeFormatPreference.valueOf(prefs[Keys.TIME_FORMAT] ?: TimeFormatPreference.H24.name)
            }.getOrDefault(TimeFormatPreference.H24),
            hijriAdjustmentDays = (prefs[Keys.HIJRI_ADJUSTMENT] ?: 0).coerceIn(-2, 2),
            ramadanModePreference = runCatching {
                RamadanModePreference.valueOf(
                    prefs[Keys.RAMADAN_MODE] ?: RamadanModePreference.AUTO.name
                )
            }.getOrDefault(RamadanModePreference.AUTO),
            offsets = PrayerMinuteOffsets(
                fajr = (prefs[Keys.OFFSET_FAJR] ?: 0).coerceIn(-30, 30),
                dhuhr = (prefs[Keys.OFFSET_DHUHR] ?: 0).coerceIn(-30, 30),
                asr = (prefs[Keys.OFFSET_ASR] ?: 0).coerceIn(-30, 30),
                maghrib = (prefs[Keys.OFFSET_MAGHRIB] ?: 0).coerceIn(-30, 30),
                isha = (prefs[Keys.OFFSET_ISHA] ?: 0).coerceIn(-30, 30)
            ),
            notifications = PrayerNotificationSettings(
                masterEnabled = prefs[Keys.NOTIF_MASTER] ?: false,
                imsakEnabled = prefs[Keys.NOTIF_IMSAK] ?: false,
                fajrEnabled = prefs[Keys.NOTIF_FAJR] ?: true,
                dhuhrEnabled = prefs[Keys.NOTIF_DHUHR] ?: true,
                asrEnabled = prefs[Keys.NOTIF_ASR] ?: true,
                maghribEnabled = prefs[Keys.NOTIF_MAGHRIB] ?: true,
                ishaEnabled = prefs[Keys.NOTIF_ISHA] ?: true,
                minutesBefore = (prefs[Keys.NOTIF_MINUTES_BEFORE] ?: 0).coerceIn(0, 30),
                soundChoice = runCatching {
                    ReminderSoundChoice.valueOf(
                        prefs[Keys.NOTIF_SOUND] ?: ReminderSoundChoice.DEFAULT.name
                    )
                }.getOrDefault(ReminderSoundChoice.DEFAULT)
            ),
            schemaVersion = prefs[Keys.SCHEMA_VERSION] ?: 2
        )
    }
}
