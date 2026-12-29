package com.example.core.model

enum class WorshipCategory(val displayName: String) {
    WAJIB("Ibadah Wajib"),
    SUNNAH("Sunah & Amalan Harian")
}

enum class WorshipItemType(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: WorshipCategory,
    val isDateBasedFasting: Boolean = false
) {
    SALAT_SUBUH(
        id = "salat_subuh",
        title = "Salat Subuh",
        subtitle = "2 rakaat fardhu fajar",
        category = WorshipCategory.WAJIB
    ),
    SALAT_ZUHUR(
        id = "salat_zuhur",
        title = "Salat Zuhur",
        subtitle = "4 rakaat fardhu siang",
        category = WorshipCategory.WAJIB
    ),
    SALAT_ASAR(
        id = "salat_asar",
        title = "Salat Asar",
        subtitle = "4 rakaat fardhu sore",
        category = WorshipCategory.WAJIB
    ),
    SALAT_MAGRIB(
        id = "salat_magrib",
        title = "Salat Magrib",
        subtitle = "3 rakaat fardhu senja",
        category = WorshipCategory.WAJIB
    ),
    SALAT_ISYA(
        id = "salat_isya",
        title = "Salat Isya",
        subtitle = "4 rakaat fardhu malam",
        category = WorshipCategory.WAJIB
    ),
    TILAWAH_QURAN(
        id = "tilawah_quran",
        title = "Tilawah Al-Qur'an",
        subtitle = "Membaca atau menyimak ayat Al-Qur'an hari ini",
        category = WorshipCategory.SUNNAH
    ),
    ZIKIR_PAGI(
        id = "zikir_pagi",
        title = "Zikir Pagi",
        subtitle = "Rangkaian dzikir pagi sesuai sunnah",
        category = WorshipCategory.SUNNAH
    ),
    ZIKIR_PETANG(
        id = "zikir_petang",
        title = "Zikir Petang",
        subtitle = "Rangkaian dzikir petang menuju malam",
        category = WorshipCategory.SUNNAH
    ),
    DOA_HARIAN(
        id = "doa_harian",
        title = "Doa Harian",
        subtitle = "Membaca doa sehari-hari dengan khusyuk",
        category = WorshipCategory.SUNNAH
    ),
    SALAT_DUHA(
        id = "salat_duha",
        title = "Salat Duha",
        subtitle = "Salat sunah di waktu pagi setelah terbit matahari",
        category = WorshipCategory.SUNNAH
    ),
    SALAT_TAHAJUD(
        id = "salat_tahajud",
        title = "Salat Tahajud",
        subtitle = "Salat sunah malam (Qiyamul Lail)",
        category = WorshipCategory.SUNNAH
    ),
    PUASA_SUNAH(
        id = "puasa_sunah",
        title = "Puasa Sunah",
        subtitle = "Dicatat per tanggal (Senin–Kamis, Ayyamul Bidh, atau lainnya)",
        category = WorshipCategory.SUNNAH,
        isDateBasedFasting = true
    );

    companion object {
        val wajibItems: List<WorshipItemType> = entries.filter { it.category == WorshipCategory.WAJIB }
        val sunnahItems: List<WorshipItemType> = entries.filter { it.category == WorshipCategory.SUNNAH }

        fun fromId(id: String): WorshipItemType? = entries.firstOrNull { it.id == id }
    }
}

data class WorshipChecklistEntry(
    val dateKey: String,
    val itemType: WorshipItemType,
    val isCompleted: Boolean = false,
    val completedAt: Long = 0L,
    val note: String = ""
)

enum class TargetPeriod(val storageValue: String, val displayName: String) {
    DAILY("DAILY", "Harian"),
    WEEKLY("WEEKLY", "Mingguan"),
    MONTHLY("MONTHLY", "Bulanan");

    companion object {
        fun fromStorage(raw: String): TargetPeriod =
            entries.firstOrNull { it.storageValue == raw } ?: DAILY
    }
}

enum class TargetUnit(val storageValue: String, val displayLabel: String) {
    PAGES("PAGES", "Halaman"),
    JUZ("JUZ", "Juz"),
    AYAHS("AYAHS", "Ayat"),
    TIMES("TIMES", "Kali"),
    MINUTES("MINUTES", "Menit"),
    DAYS("DAYS", "Hari");

    companion object {
        fun fromStorage(raw: String): TargetUnit =
            entries.firstOrNull { it.storageValue == raw } ?: TIMES
    }
}

enum class TargetLinkedSource(val storageValue: String, val displayName: String) {
    MANUAL("MANUAL", "Catat Manual"),
    QURAN_PAGES("QURAN_PAGES", "Sinkron Halaman Al-Qur'an"),
    QURAN_AYAHS("QURAN_AYAHS", "Sinkron Ayat Al-Qur'an"),
    QURAN_JUZ("QURAN_JUZ", "Sinkron Juz Al-Qur'an"),
    DZIKIR_COUNT("DZIKIR_COUNT", "Sinkron Hitungan Tasbih");

    companion object {
        fun fromStorage(raw: String): TargetLinkedSource =
            entries.firstOrNull { it.storageValue == raw } ?: MANUAL
    }
}

data class PersonalWorshipTarget(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val period: TargetPeriod = TargetPeriod.DAILY,
    val unit: TargetUnit = TargetUnit.PAGES,
    val targetValue: Int = 2,
    val linkedSource: TargetLinkedSource = TargetLinkedSource.MANUAL,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class PersonalTargetProgressRecord(
    val target: PersonalWorshipTarget,
    val periodKey: String,
    val currentValue: Int = 0,
    val isCompleted: Boolean = false,
    val updatedAt: Long = 0L
) {
    val progressFraction: Float
        get() = if (target.targetValue <= 0) 0f else (currentValue.toFloat() / target.targetValue.toFloat()).coerceIn(0f, 1f)

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

data class QuranDailyReadSummary(
    val dateKey: String,
    val distinctAyahsRead: Int = 0,
    val distinctPagesRead: Int = 0,
    val estimatedJuzCompleted: Int = 0,
    val lastSurahNumber: Int? = null,
    val lastSurahName: String? = null,
    val lastAyahNumber: Int? = null,
    val updatedAt: Long = 0L
)

data class WorshipActivityFeedItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryLabel: String,
    val timestamp: Long
)

data class DailyWorshipDetail(
    val dateKey: String,
    val gregorianDate: String,
    val hijriDate: String,
    val checklist: List<WorshipChecklistEntry>,
    val quranSummary: QuranDailyReadSummary,
    val tasbihCount: Int = 0,
    val morningDzikirDone: Boolean = false,
    val eveningDzikirDone: Boolean = false,
    val activeTargetsCompleted: Int = 0,
    val activeTargetsTotal: Int = 0,
    val recentActivities: List<WorshipActivityFeedItem> = emptyList()
) {
    val wajibEntries: List<WorshipChecklistEntry>
        get() = checklist.filter { it.itemType.category == WorshipCategory.WAJIB }

    val sunnahEntries: List<WorshipChecklistEntry>
        get() = checklist.filter { it.itemType.category == WorshipCategory.SUNNAH }

    val wajibDoneCount: Int
        get() = wajibEntries.count { it.isCompleted }

    val wajibTotalCount: Int
        get() = wajibEntries.size

    val sunnahDoneCount: Int
        get() = sunnahEntries.count { it.isCompleted }

    val sunnahTotalCount: Int
        get() = sunnahEntries.size

    val totalDoneCount: Int
        get() = checklist.count { it.isCompleted }

    val totalChecklistCount: Int
        get() = checklist.size

    val completionFraction: Float
        get() = if (totalChecklistCount <= 0) 0f else totalDoneCount.toFloat() / totalChecklistCount.toFloat()

    val completionPercent: Int
        get() = (completionFraction * 100f).toInt().coerceIn(0, 100)

    val hasAnyActivity: Boolean
        get() = totalDoneCount > 0 ||
            quranSummary.distinctAyahsRead > 0 ||
            tasbihCount > 0 ||
            morningDzikirDone ||
            eveningDzikirDone
}

data class CalendarDaySummary(
    val dateKey: String,
    val dayOfMonth: Int,
    val completedCount: Int,
    val wajibDoneCount: Int,
    val quranAyahsRead: Int,
    val tasbihCount: Int,
    val fastingDone: Boolean,
    val totalChecklistItems: Int = WorshipItemType.entries.size
) {
    val intensityFraction: Float
        get() = if (totalChecklistItems <= 0) 0f else (completedCount.toFloat() / totalChecklistItems.toFloat()).coerceIn(0f, 1f)

    val hasAnyActivity: Boolean
        get() = completedCount > 0 || quranAyahsRead > 0 || tasbihCount > 0 || fastingDone
}

data class AnalyticsChartPoint(
    val key: String,
    val label: String,
    val completedItems: Int,
    val completionPercent: Int,
    val quranAyahs: Int,
    val dzikirCount: Int
)

data class PeriodComparisonSummary(
    val currentLabel: String,
    val previousLabel: String,
    val currentCompletionPercent: Int,
    val previousCompletionPercent: Int,
    val currentActivitiesCount: Int,
    val previousActivitiesCount: Int
) {
    val deltaPercent: Int
        get() = currentCompletionPercent - previousCompletionPercent
}

data class WorshipAnalyticsSummary(
    val weeklyPoints: List<AnalyticsChartPoint> = emptyList(),
    val monthlyBucketPoints: List<AnalyticsChartPoint> = emptyList(),
    val weeklyComparison: PeriodComparisonSummary = PeriodComparisonSummary(
        currentLabel = "Minggu Ini",
        previousLabel = "Minggu Lalu",
        currentCompletionPercent = 0,
        previousCompletionPercent = 0,
        currentActivitiesCount = 0,
        previousActivitiesCount = 0
    ),
    val monthlyComparison: PeriodComparisonSummary = PeriodComparisonSummary(
        currentLabel = "Bulan Ini",
        previousLabel = "Bulan Lalu",
        currentCompletionPercent = 0,
        previousCompletionPercent = 0,
        currentActivitiesCount = 0,
        previousActivitiesCount = 0
    ),
    val totalRecordedActivities: Int = 0,
    val totalWajibCompleted: Int = 0,
    val totalTilawahAyahs: Int = 0,
    val totalTilawahPages: Int = 0,
    val totalDzikirCount: Int = 0,
    val totalFastingDays: Int = 0,
    val targetsAchievedCount: Int = 0,
    val activeTargetsCount: Int = 0
) {
    val hasAnyData: Boolean
        get() = totalRecordedActivities > 0 ||
            totalWajibCompleted > 0 ||
            totalTilawahAyahs > 0 ||
            totalDzikirCount > 0 ||
            targetsAchievedCount > 0
}
