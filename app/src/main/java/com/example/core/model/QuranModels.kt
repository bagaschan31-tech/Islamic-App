package com.example.core.model

enum class RevelationType(val labelId: String) {
    MAKKIYAH("Makkiyah"),
    MADANIYAH("Madaniyah");

    companion object {
        fun fromApi(raw: String?): RevelationType = when (raw?.lowercase()) {
            "madinah", "medinan" -> MADANIYAH
            else -> MAKKIYAH
        }
    }
}

enum class SurahFilter {
    ALL,
    MAKKIYAH,
    MADANIYAH
}

data class SurahInfo(
    val number: Int,
    val nameArabic: String,
    val nameLatin: String,
    val nameMeaning: String,
    val versesCount: Int,
    val revelationType: RevelationType,
    val bismillahPre: Boolean,
    val sourceName: String
)

data class AyahItem(
    val surahNumber: Int,
    val ayahNumber: Int,
    val globalAyahNumber: Int,
    val arabicText: String,
    val translationId: String,
    val transliteration: String,
    val juz: Int,
    val page: Int,
    val sourceName: String
)

data class AyahSearchResult(
    val surahNumber: Int,
    val surahNameLatin: String,
    val surahNameArabic: String,
    val ayahNumber: Int,
    val translationText: String
)

data class QuranBookmark(
    val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameLatin: String,
    val surahNameArabic: String,
    val arabicText: String,
    val translationId: String,
    val note: String,
    val createdAt: Long,
    val collectionName: String = DEFAULT_BOOKMARK_COLLECTION,
    val label: String = ""
) {
    companion object {
        const val DEFAULT_BOOKMARK_COLLECTION = "Favorit"
    }
}

data class ReadingHistoryItem(
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameLatin: String,
    val surahNameArabic: String,
    val versesCount: Int,
    val updatedAt: Long
)

enum class ArabicFontChoice(val key: String, val displayName: String) {
    AMIRI("amiri", "Amiri"),
    SCHEHERAZADE("scheherazade", "Scheherazade New"),
    NOTO_NASKH("noto_naskh", "Noto Naskh Arabic");

    companion object {
        fun fromKey(key: String?): ArabicFontChoice =
            entries.firstOrNull { it.key == key } ?: AMIRI
    }
}

enum class ReaderThemeOverride(val key: String, val displayName: String) {
    FOLLOW_APP("app", "Ikuti Tema Aplikasi"),
    LIGHT("light", "Terang (Ivory)"),
    DARK("dark", "Gelap (Teduh)");

    companion object {
        fun fromKey(key: String?): ReaderThemeOverride =
            entries.firstOrNull { it.key == key } ?: FOLLOW_APP
    }
}

enum class ReciterOption(val id: String, val displayName: String) {
    ALAFASY("ar.alafasy", "Mishary Rashid Alafasy"),
    HUSARY("ar.husary", "Mahmoud Khalil Al-Husary"),
    MINSHAWI("ar.minshawi", "Mohamed Siddiq El-Minshawi"),
    ABDUL_BASIT("ar.abdulbasitmurattal", "Abdul Basit (Murattal)"),
    SUDAIS("ar.abdurrahmaansudais", "Abdurrahman As-Sudais");

    companion object {
        fun fromId(id: String?): ReciterOption =
            entries.firstOrNull { it.id == id } ?: ALAFASY
    }
}

enum class AudioRepeatMode {
    NONE,
    REPEAT_ONE_AYAH,
    REPEAT_SURAH,
    REPEAT_RANGE
}

data class QuranReaderSettings(
    val arabicFontSizeSp: Float = 28f,
    val translationFontSizeSp: Float = 15f,
    val arabicFont: ArabicFontChoice = ArabicFontChoice.AMIRI,
    val verseSpacingDp: Float = 14f,
    val showTranslation: Boolean = true,
    val showTransliteration: Boolean = false,
    val translationOnlyMode: Boolean = false,
    val readerTheme: ReaderThemeOverride = ReaderThemeOverride.FOLLOW_APP,
    val reciter: ReciterOption = ReciterOption.ALAFASY,
    val playbackSpeed: Float = 1.0f,
    val focusMode: Boolean = false,
    val fullScreenMode: Boolean = false,
    val showTajweed: Boolean = false,
    val preferredTafsirSourceKey: String = TafsirSourceOption.MUNTAKHAB_ID.key,
    val autoAdvanceAudio: Boolean = true
)

data class AudioPlayerState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val surahNumber: Int = 0,
    val surahNameLatin: String = "",
    val currentAyahNumber: Int = 0,
    val totalAyahsInSurah: Int = 0,
    val currentPositionMs: Int = 0,
    val durationMs: Int = 0,
    val reciter: ReciterOption = ReciterOption.ALAFASY,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.NONE,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
    val rangeStartAyah: Int = 0,
    val rangeEndAyah: Int = 0
) {
    val hasActiveRange: Boolean
        get() = rangeStartAyah in 1..totalAyahsInSurah &&
            rangeEndAyah in rangeStartAyah..totalAyahsInSurah
}
