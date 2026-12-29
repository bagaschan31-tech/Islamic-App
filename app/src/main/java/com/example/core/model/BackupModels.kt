package com.example.core.model

import com.squareup.moshi.JsonClass

object BackupConstants {
    const val BACKUP_FORMAT = "islamic_app_backup"
    const val BACKUP_APP_ID = "com.aistudio.islamicapp.qalbun"
    const val CURRENT_SCHEMA_VERSION = 1
}

enum class RestoreMode {
    MERGE,
    REPLACE
}

data class BackupSummaryPreview(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val userName: String,
    val hasSavedLocation: Boolean,
    val quranBookmarkCount: Int,
    val hadithBookmarkCount: Int,
    val doaBookmarkCount: Int,
    val dzikirFavoriteCount: Int,
    val quranHistoryCount: Int,
    val memorizationCount: Int,
    val hasKhatamPlan: Boolean,
    val tasbihSessionCount: Int,
    val worshipChecklistCount: Int,
    val personalTargetCount: Int
)

data class BackupExportResult(
    val suggestedFileName: String,
    val byteSize: Long,
    val summary: BackupSummaryPreview
)

data class ValidatedBackup(
    val document: BackupDocumentDto,
    val summary: BackupSummaryPreview
)

@JsonClass(generateAdapter = true)
data class BackupDocumentDto(
    val format: String,
    val appId: String,
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val sha256Checksum: String,
    val payload: BackupPayloadDto
)

@JsonClass(generateAdapter = true)
data class BackupPayloadDto(
    val profileAndTheme: ProfileThemeBackupDto,
    val quranSettings: QuranSettingsBackupDto,
    val hadithSettings: HadithSettingsBackupDto,
    val ibadahSettings: IbadahSettingsBackupDto,
    val prayerSettings: PrayerSettingsBackupDto,
    val quranBookmarks: List<QuranBookmarkBackupDto>,
    val quranHistory: List<QuranHistoryBackupDto>,
    val quranMemorization: List<MemorizationBackupDto>,
    val khatamPlan: KhatamPlanBackupDto?,
    val khatamDailyLogs: List<KhatamDailyLogBackupDto>,
    val hadithBookmarks: List<HadithBookmarkBackupDto>,
    val hadithHistory: HadithHistoryBackupDto?,
    val tasbihActiveState: TasbihActiveStateBackupDto?,
    val tasbihSessions: List<TasbihSessionBackupDto>,
    val dailyWorshipLogs: List<DailyWorshipLogBackupDto>,
    val dzikirProgress: List<DzikirProgressBackupDto>,
    val dzikirFavorites: List<DzikirFavoriteBackupDto>,
    val doaBookmarks: List<DoaBookmarkBackupDto>,
    val doaHistory: List<DoaHistoryBackupDto>,
    val worshipChecklistEntries: List<WorshipChecklistBackupDto>,
    val personalWorshipTargets: List<PersonalWorshipTargetBackupDto>,
    val worshipTargetLogs: List<WorshipTargetLogBackupDto>,
    val worshipQuranReadAyahs: List<WorshipQuranReadAyahBackupDto>
)

@JsonClass(generateAdapter = true)
data class ProfileThemeBackupDto(
    val userName: String,
    val languageCode: String,
    val themeMode: String,
    val activePreset: String,
    val customPrimaryHex: String?,
    val customBackgroundHex: String?,
    val useCustomColors: Boolean,
    val reduceMotion: Boolean,
    val savedCustomSlotName: String?,
    val savedCustomSlotPrimaryHex: String?,
    val savedCustomSlotBackgroundHex: String?
)

@JsonClass(generateAdapter = true)
data class QuranSettingsBackupDto(
    val arabicFontSizeSp: Float,
    val translationFontSizeSp: Float,
    val arabicFontKey: String,
    val verseSpacingDp: Float,
    val showTranslation: Boolean,
    val showTransliteration: Boolean,
    val translationOnlyMode: Boolean,
    val readerThemeKey: String,
    val reciterId: String,
    val playbackSpeed: Float,
    val focusMode: Boolean,
    val fullScreenMode: Boolean,
    val showTajweed: Boolean,
    val preferredTafsirSourceKey: String,
    val autoAdvanceAudio: Boolean
)

@JsonClass(generateAdapter = true)
data class HadithSettingsBackupDto(
    val arabicFontSizeSp: Float,
    val translationFontSizeSp: Float,
    val arabicFontKey: String
)

@JsonClass(generateAdapter = true)
data class IbadahSettingsBackupDto(
    val tasbihVibrationEnabled: Boolean,
    val tasbihSoundEnabled: Boolean,
    val doaArabicFontSizeSp: Float,
    val doaTranslationFontSizeSp: Float,
    val doaArabicFontKey: String
)

@JsonClass(generateAdapter = true)
data class SavedLocationBackupDto(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val regionName: String,
    val source: String,
    val updatedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class PrayerSettingsBackupDto(
    val savedLocation: SavedLocationBackupDto?,
    val calculationMethodId: Int,
    val asrSchoolId: Int,
    val timeFormat: String,
    val hijriAdjustmentDays: Int,
    val ramadanModePreference: String,
    val offsetFajr: Int,
    val offsetDhuhr: Int,
    val offsetAsr: Int,
    val offsetMaghrib: Int,
    val offsetIsha: Int,
    val notifMasterEnabled: Boolean,
    val notifImsakEnabled: Boolean,
    val notifFajrEnabled: Boolean,
    val notifDhuhrEnabled: Boolean,
    val notifAsrEnabled: Boolean,
    val notifMaghribEnabled: Boolean,
    val notifIshaEnabled: Boolean,
    val notifMinutesBefore: Int,
    val notifSoundChoice: String
)

@JsonClass(generateAdapter = true)
data class QuranBookmarkBackupDto(
    val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameLatin: String,
    val surahNameArabic: String,
    val arabicText: String,
    val translationId: String,
    val note: String,
    val createdAt: Long,
    val collectionName: String,
    val label: String
)

@JsonClass(generateAdapter = true)
data class QuranHistoryBackupDto(
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameLatin: String,
    val surahNameArabic: String,
    val versesCount: Int,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class MemorizationBackupDto(
    val id: String,
    val surahNumber: Int,
    val surahNameLatin: String,
    val startAyah: Int,
    val endAyah: Int,
    val status: String,
    val notes: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class KhatamPlanBackupDto(
    val id: Long,
    val title: String,
    val planType: String,
    val totalDays: Int,
    val startDateKey: String,
    val totalPages: Int,
    val totalAyahs: Int,
    val completedPages: Int,
    val status: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class KhatamDailyLogBackupDto(
    val dateKey: String,
    val planId: Long,
    val targetStartPage: Int,
    val targetEndPage: Int,
    val recommendedRangeLabel: String,
    val isCompleted: Boolean,
    val pagesCompletedToday: Int,
    val completedAt: Long
)

@JsonClass(generateAdapter = true)
data class HadithBookmarkBackupDto(
    val id: String,
    val bookKey: String,
    val bookName: String,
    val hadithNumber: String,
    val sectionNumber: Int,
    val sectionTitle: String,
    val arabicText: String,
    val translationText: String,
    val translationLabel: String,
    val gradesSummary: String,
    val sourceLabel: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class HadithHistoryBackupDto(
    val bookKey: String,
    val bookName: String,
    val hadithNumber: String,
    val sectionNumber: Int,
    val sectionTitle: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class TasbihActiveStateBackupDto(
    val presetId: String,
    val count: Int,
    val targetCount: Int,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class TasbihSessionBackupDto(
    val presetId: String,
    val presetTitle: String,
    val arabicText: String,
    val count: Int,
    val targetCount: Int,
    val completedTarget: Boolean,
    val dateKey: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class DailyWorshipLogBackupDto(
    val dateKey: String,
    val tasbihTotalCount: Int,
    val tasbihSessionCount: Int,
    val morningDzikirDone: Boolean,
    val eveningDzikirDone: Boolean,
    val afterPrayerDzikirCount: Int,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class DzikirProgressBackupDto(
    val id: String,
    val mode: String,
    val itemId: String,
    val currentCount: Int,
    val targetCount: Int,
    val isCompleted: Boolean,
    val dateKey: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class DzikirFavoriteBackupDto(
    val itemKey: String,
    val mode: String,
    val itemId: String,
    val title: String,
    val arabicText: String,
    val reference: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class DoaBookmarkBackupDto(
    val doaId: String,
    val title: String,
    val categoryName: String,
    val arabicText: String,
    val transliteration: String,
    val translation: String,
    val reference: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class DoaHistoryBackupDto(
    val doaId: String,
    val title: String,
    val categoryName: String,
    val openedAt: Long
)

@JsonClass(generateAdapter = true)
data class WorshipChecklistBackupDto(
    val id: String,
    val dateKey: String,
    val itemId: String,
    val category: String,
    val isCompleted: Boolean,
    val completedAt: Long,
    val note: String
)

@JsonClass(generateAdapter = true)
data class PersonalWorshipTargetBackupDto(
    val id: Long,
    val title: String,
    val description: String,
    val period: String,
    val unit: String,
    val targetValue: Int,
    val linkedSource: String,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class WorshipTargetLogBackupDto(
    val id: String,
    val targetId: Long,
    val periodKey: String,
    val currentValue: Int,
    val targetValueSnapshot: Int,
    val isCompleted: Boolean,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class WorshipQuranReadAyahBackupDto(
    val id: String,
    val dateKey: String,
    val surahNumber: Int,
    val surahNameLatin: String,
    val ayahNumber: Int,
    val mushafPage: Int,
    val recordedAt: Long
)
