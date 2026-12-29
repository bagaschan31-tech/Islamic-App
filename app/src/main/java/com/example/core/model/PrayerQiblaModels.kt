package com.example.core.model

enum class PrayerType(
    val id: String,
    val displayName: String,
    val arabicName: String
) {
    FAJR("fajr", "Subuh", "الفجر"),
    DHUHR("dhuhr", "Zuhur", "الظهر"),
    ASR("asr", "Asar", "العصر"),
    MAGHRIB("maghrib", "Magrib", "المغرب"),
    ISHA("isha", "Isya", "العشاء");

    companion object {
        fun fromId(id: String): PrayerType = entries.firstOrNull { it.id == id } ?: FAJR
    }
}

enum class PrayerCalculationMethod(
    val alAdhanId: Int,
    val label: String,
    val shortLabel: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int? = null,
    val description: String
) {
    KEMENAG(
        alAdhanId = 20,
        label = "Kementerian Agama RI (Kemenag)",
        shortLabel = "Kemenag RI",
        fajrAngle = 20.0,
        ishaAngle = 18.0,
        description = "Standar resmi Indonesia (Subuh 20°, Isya 18°)."
    ),
    MWL(
        alAdhanId = 3,
        label = "Muslim World League (MWL)",
        shortLabel = "MWL",
        fajrAngle = 18.0,
        ishaAngle = 17.0,
        description = "Standar internasional (Subuh 18°, Isya 17°)."
    ),
    MUIS(
        alAdhanId = 11,
        label = "MUIS Singapura",
        shortLabel = "MUIS",
        fajrAngle = 20.0,
        ishaAngle = 18.0,
        description = "Majlis Ugama Islam Singapura (Subuh 20°, Isya 18°)."
    ),
    JAKIM(
        alAdhanId = 17,
        label = "JAKIM Malaysia",
        shortLabel = "JAKIM",
        fajrAngle = 20.0,
        ishaAngle = 18.0,
        description = "Jabatan Kemajuan Islam Malaysia (Subuh 20°, Isya 18°)."
    ),
    EGYPT(
        alAdhanId = 5,
        label = "Egyptian General Authority",
        shortLabel = "Mesir",
        fajrAngle = 19.5,
        ishaAngle = 17.5,
        description = "Otoritas Survei Mesir (Subuh 19,5°, Isya 17,5°)."
    ),
    MAKKAH(
        alAdhanId = 4,
        label = "Umm Al-Qura, Makkah",
        shortLabel = "Umm Al-Qura",
        fajrAngle = 18.5,
        ishaAngle = null,
        ishaMinutesAfterMaghrib = 90,
        description = "Arab Saudi (Subuh 18,5°, Isya 90 menit pasca Magrib)."
    ),
    ISNA(
        alAdhanId = 2,
        label = "ISNA (Amerika Utara)",
        shortLabel = "ISNA",
        fajrAngle = 15.0,
        ishaAngle = 15.0,
        description = "Islamic Society of North America (15° / 15°)."
    ),
    KARACHI(
        alAdhanId = 1,
        label = "University of Islamic Sciences, Karachi",
        shortLabel = "Karachi",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        description = "Asia Selatan & sekitarnya (18° / 18°)."
    );

    companion object {
        fun fromId(id: Int): PrayerCalculationMethod =
            entries.firstOrNull { it.alAdhanId == id } ?: KEMENAG
    }
}

enum class AsrSchool(
    val alAdhanId: Int,
    val label: String,
    val description: String
) {
    SHAFII(
        alAdhanId = 0,
        label = "Syafi'i / Jumhur",
        description = "Bayangan benda sama dengan panjang benda (standar Indonesia)."
    ),
    HANAFI(
        alAdhanId = 1,
        label = "Hanafi",
        description = "Bayangan benda dua kali panjang benda."
    );

    companion object {
        fun fromId(id: Int): AsrSchool = entries.firstOrNull { it.alAdhanId == id } ?: SHAFII
    }
}

enum class TimeFormatPreference(val label: String) {
    H24("24 Jam"),
    H12("12 Jam")
}

enum class LocationSource(val label: String) {
    GPS("Lokasi Perangkat"),
    MANUAL("Lokasi Manual")
}

data class SavedLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val regionName: String,
    val source: LocationSource,
    val updatedAtMillis: Long
) {
    val displayLabel: String
        get() = listOf(cityName, regionName)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
            .ifBlank { String.format(java.util.Locale.US, "%.4f, %.4f", latitude, longitude) }
}

data class PrayerMinuteOffsets(
    val fajr: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
) {
    fun offsetFor(type: PrayerType): Int = when (type) {
        PrayerType.FAJR -> fajr
        PrayerType.DHUHR -> dhuhr
        PrayerType.ASR -> asr
        PrayerType.MAGHRIB -> maghrib
        PrayerType.ISHA -> isha
    }

    fun withOffset(type: PrayerType, minutes: Int): PrayerMinuteOffsets {
        val clamped = minutes.coerceIn(-30, 30)
        return when (type) {
            PrayerType.FAJR -> copy(fajr = clamped)
            PrayerType.DHUHR -> copy(dhuhr = clamped)
            PrayerType.ASR -> copy(asr = clamped)
            PrayerType.MAGHRIB -> copy(maghrib = clamped)
            PrayerType.ISHA -> copy(isha = clamped)
        }
    }
}

enum class ReminderSoundChoice(val label: String) {
    DEFAULT("Nada Notifikasi Default"),
    GENTLE_VIBRATE("Getar Lembut"),
    SILENT("Hening (Tanpa Suara)")
}

data class PrayerNotificationSettings(
    val masterEnabled: Boolean = false,
    val imsakEnabled: Boolean = false,
    val fajrEnabled: Boolean = true,
    val dhuhrEnabled: Boolean = true,
    val asrEnabled: Boolean = true,
    val maghribEnabled: Boolean = true,
    val ishaEnabled: Boolean = true,
    val minutesBefore: Int = 0,
    val soundChoice: ReminderSoundChoice = ReminderSoundChoice.DEFAULT
) {
    fun isEnabledFor(type: PrayerType): Boolean = when (type) {
        PrayerType.FAJR -> fajrEnabled
        PrayerType.DHUHR -> dhuhrEnabled
        PrayerType.ASR -> asrEnabled
        PrayerType.MAGHRIB -> maghribEnabled
        PrayerType.ISHA -> ishaEnabled
    }

    fun togglePrayer(type: PrayerType, enabled: Boolean): PrayerNotificationSettings = when (type) {
        PrayerType.FAJR -> copy(fajrEnabled = enabled)
        PrayerType.DHUHR -> copy(dhuhrEnabled = enabled)
        PrayerType.ASR -> copy(asrEnabled = enabled)
        PrayerType.MAGHRIB -> copy(maghribEnabled = enabled)
        PrayerType.ISHA -> copy(ishaEnabled = enabled)
    }
}

enum class RamadanModePreference(val label: String) {
    AUTO("Otomatis saat Bulan Ramadan"),
    ALWAYS_ON("Selalu Tampilkan"),
    OFF("Nonaktif")
}

enum class PrayerDataSource {
    ALADHAN_LIVE,
    ALADHAN_CACHE,
    LOCAL_ASTRONOMICAL
}

data class PrayerTimeSlot(
    val type: PrayerType,
    val hour: Int,
    val minute: Int,
    val status: PrayerSlotStatus
) {
    val totalMinutes: Int get() = hour * 60 + minute
}

enum class PrayerSlotStatus {
    PASSED,
    CURRENT_OR_ACTIVE,
    NEXT,
    UPCOMING
}

data class DailyPrayerSchedule(
    val dateKey: String,
    val gregorianDateLabel: String,
    val weekdayName: String,
    val hijriDay: String,
    val hijriMonthName: String,
    val hijriYear: String,
    val hijriDateLabel: String,
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val methodId: Int,
    val methodName: String,
    val schoolId: Int,
    val timezone: String,
    val imsakBase: String = "",
    val fajrBase: String,
    val sunriseBase: String,
    val dhuhrBase: String,
    val asrBase: String,
    val maghribBase: String,
    val ishaBase: String,
    val source: PrayerDataSource,
    val fetchedAtMillis: Long,
    val isFromPreviousDateCache: Boolean = false
) {
    val hijriMonthNumber: Int
        get() = com.example.core.util.DateTimeHelper.hijriMonthNumberByName(hijriMonthName)

    val isRamadanMonth: Boolean
        get() = hijriMonthNumber == 9 || hijriMonthName.contains("Ramadan", ignoreCase = true)
}

enum class CompassAccuracyLevel(val label: String) {
    UNAVAILABLE("Tidak Tersedia"),
    UNRELIABLE("Tidak Andal"),
    LOW("Akurasi Rendah"),
    MEDIUM("Akurasi Sedang"),
    HIGH("Akurasi Tinggi")
}

data class QiblaCompassReading(
    val isSensorAvailable: Boolean = false,
    val isListening: Boolean = false,
    val deviceAzimuthDegrees: Float? = null,
    val accuracyLevel: CompassAccuracyLevel = CompassAccuracyLevel.UNAVAILABLE,
    val sensorTypeLabel: String = "Belum Aktif"
)

data class QiblaCalculationResult(
    val qiblaBearingDegrees: Double,
    val distanceToKaabaKm: Double,
    val cardinalDirection: String
)
