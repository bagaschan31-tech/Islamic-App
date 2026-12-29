package com.example.core.model

enum class TafsirSourceOption(
    val key: String,
    val displayName: String,
    val languageLabel: String,
    val providerLabel: String,
    val referenceBaseUrl: String
) {
    MUNTAKHAB_ID(
        key = "id.muntakhab",
        displayName = "Tafsir Al-Muntakhab (Bahasa Indonesia)",
        languageLabel = "Bahasa Indonesia",
        providerLabel = "Al-Quran Cloud API (id.muntakhab)",
        referenceBaseUrl = "https://alquran.cloud/api"
    ),
    JALALAYN_ID(
        key = "id.jalalayn",
        displayName = "Tafsir Jalalayn (Bahasa Indonesia)",
        languageLabel = "Bahasa Indonesia",
        providerLabel = "Al-Quran Cloud API (id.jalalayn)",
        referenceBaseUrl = "https://alquran.cloud/api"
    ),
    IBN_KATHIR_EN(
        key = "qurancom.169",
        displayName = "Tafsir Ibn Kathir (Abridged)",
        languageLabel = "English",
        providerLabel = "Quran.com API v4 (Resource #169)",
        referenceBaseUrl = "https://quran.com"
    );

    companion object {
        fun fromKey(key: String?): TafsirSourceOption =
            entries.firstOrNull { it.key == key } ?: MUNTAKHAB_ID
    }
}

data class AyahTafsirItem(
    val surahNumber: Int,
    val ayahNumber: Int,
    val sourceKey: String,
    val sourceName: String,
    val languageLabel: String,
    val tafsirText: String,
    val referenceUrl: String,
    val updatedAt: Long
)

/**
 * Verified Tajwid classification categories matching Quran.com API v4 `uthmani_tajweed`
 * and Al-Quran Cloud `quran-tajweed` markup classes. Never inferred heuristically.
 */
enum class TajweedRuleType(
    val displayName: String,
    val shortCode: String,
    val lightColorHex: Long,
    val darkColorHex: Long,
    val explanation: String,
    val pronunciationExample: String
) {
    GHUNNAH(
        displayName = "Ghunnah (Dengung)",
        shortCode = "Ghunnah",
        lightColorHex = 0xFF15803D,
        darkColorHex = 0xFF4ADE80,
        explanation = "Nun atau Mim bertasydid dibaca mendengung halus di pangkal hidung selama ~2 harakat.",
        pronunciationExample = "إِنَّ (Inna), ثُمَّ (Tsumma)"
    ),
    IDGHAM_GHUNNAH(
        displayName = "Idgham Bighunnah / Syafawi",
        shortCode = "Idgham+",
        lightColorHex = 0xFF047857,
        darkColorHex = 0xFF34D399,
        explanation = "Memasukkan bunyi nun sukun/tanwin atau mim sukun ke huruf berikutnya disertai dengung 2 harakat.",
        pronunciationExample = "مَن يَقُولُ (May-yaquulu)"
    ),
    IDGHAM_NO_GHUNNAH(
        displayName = "Idgham Bilaghunnah / Mutajanisayn",
        shortCode = "Idgham",
        lightColorHex = 0xFF64748B,
        darkColorHex = 0xFF94A3B8,
        explanation = "Meleburkan bunyi huruf sukun ke huruf berikutnya secara jelas tanpa dengung (lam/ra atau makhraj serumpun).",
        pronunciationExample = "مِن رَّبِّهِمْ (Mir-rabbihim)"
    ),
    IKHFA(
        displayName = "Ikhfa / Ikhfa Syafawi (Samar)",
        shortCode = "Ikhfa",
        lightColorHex = 0xFFB45309,
        darkColorHex = 0xFFFBBF24,
        explanation = "Menyamarkan bacaan nun sukun/tanwin atau mim sukun di antara izhar dan idgham disertai dengung.",
        pronunciationExample = "مِن قَبْلِ (Ming qabli)"
    ),
    IQLAB(
        displayName = "Iqlab (Membalik Bunyi)",
        shortCode = "Iqlab",
        lightColorHex = 0xFF0369A1,
        darkColorHex = 0xFF38BDF8,
        explanation = "Mengubah bunyi nun sukun atau tanwin menjadi mim samar disertai dengung ketika bertemu huruf Ba (ب).",
        pronunciationExample = "مِنۢ بَعْدِ (Mim ba'di)"
    ),
    QALQALAH(
        displayName = "Qalqalah (Pantulan)",
        shortCode = "Qalqalah",
        lightColorHex = 0xFFDC2626,
        darkColorHex = 0xFFF87171,
        explanation = "Memantulkan bunyi huruf ق ط ب ج د saat bertanda sukun atau waqaf di akhir ayat.",
        pronunciationExample = "أَحَدٌ (Ahad), يَجْعَلُ (Yaj'alu)"
    ),
    MAD_NORMAL(
        displayName = "Mad Thabi'i (2 Harakat)",
        shortCode = "Mad 2",
        lightColorHex = 0xFF7C3AED,
        darkColorHex = 0xFFC084FC,
        explanation = "Bacaan panjang dasar selama 2 harakat (alif setelah fathah, ya setelah kasrah, wau setelah dammah).",
        pronunciationExample = "ٱلرَّحْمَـٰنِ (Ar-Rahmaani)"
    ),
    MAD_LONG(
        displayName = "Mad Wajib / Jaiz / Lazim (4–6 Harakat)",
        shortCode = "Mad 4-6",
        lightColorHex = 0xFFBE185D,
        darkColorHex = 0xFFF472B6,
        explanation = "Bacaan panjang tambahan 4–6 harakat karena bertemu hamzah, sukun asli, atau tasydid.",
        pronunciationExample = "جَآءَ (Jaaa'a), ٱلضَّآلِّينَ (Adh-Dhaaaalliiin)"
    ),
    HAMZAH_WASL_SILENT(
        displayName = "Hamzah Washal / Huruf Tidak Dilafalkan",
        shortCode = "Washal/Silent",
        lightColorHex = 0xFF6B7280,
        darkColorHex = 0xFF9CA3AF,
        explanation = "Huruf atau hamzah washal/lam syamsiyah yang dilewati saat bacaan disambung (washal).",
        pronunciationExample = "بِسْمِ ٱللَّهِ (Bismillaahi), ٱلشَّمْسِ (Asy-Syamsi)"
    )
}

data class TajweedSegment(
    val text: String,
    val rule: TajweedRuleType? = null
)

data class AyahTajweedData(
    val surahNumber: Int,
    val ayahNumber: Int,
    val rawTaggedText: String,
    val sourceName: String
)

enum class MemorizationStatus(
    val key: String,
    val displayLabel: String
) {
    BELUM_DIPELAJARI("belum", "Belum Dipelajari"),
    SEDANG_DIHAFAL("sedang", "Sedang Dihafal"),
    SUDAH_LANCAR("lancar", "Sudah Lancar");

    companion object {
        fun fromKey(key: String?): MemorizationStatus =
            entries.firstOrNull { it.key == key } ?: BELUM_DIPELAJARI
    }
}

enum class ArabicHideLevel(val key: String, val label: String) {
    SHOW_ALL("show_all", "Tampil Penuh"),
    HIDE_ENDING("hide_ending", "Sembunyikan Akhir Kata"),
    FIRST_WORD_ONLY("first_word", "Hanya Kata Pertama"),
    HIDE_ALL("hide_all", "Sembunyikan Semua Arab")
}

data class MemorizationProgressItem(
    val id: String,
    val surahNumber: Int,
    val surahNameLatin: String,
    val startAyah: Int,
    val endAyah: Int,
    val status: MemorizationStatus,
    val notes: String,
    val updatedAt: Long
)

enum class KhatamPlanType(
    val key: String,
    val title: String,
    val defaultDays: Int,
    val subtitle: String
) {
    KHATAM_30("khatam_30", "Khatam 30 Hari", 30, "±20 halaman Mushaf Madani / hari (1 Juz)"),
    KHATAM_60("khatam_60", "Khatam 60 Hari", 60, "±10 halaman Mushaf Madani / hari (½ Juz)"),
    KHATAM_90("khatam_90", "Khatam 90 Hari", 90, "±7 halaman Mushaf Madani / hari"),
    CUSTOM("custom", "Target Kustom", 45, "Atur jumlah hari & target sesuai ritme pribadi");

    companion object {
        fun fromKey(key: String?): KhatamPlanType =
            entries.firstOrNull { it.key == key } ?: KHATAM_30
    }
}

enum class KhatamPlanStatus(val key: String, val displayLabel: String) {
    ACTIVE("active", "Aktif"),
    PAUSED("paused", "Dijeda"),
    STOPPED("stopped", "Dihentikan"),
    COMPLETED("completed", "Khatam Selesai");

    companion object {
        fun fromKey(key: String?): KhatamPlanStatus =
            entries.firstOrNull { it.key == key } ?: ACTIVE
    }
}

data class KhatamPlan(
    val id: Long = 1L,
    val title: String,
    val planType: KhatamPlanType,
    val totalDays: Int,
    val startDateKey: String,
    val totalPages: Int = QuranMushafStructure.TOTAL_MADANI_PAGES,
    val totalAyahs: Int = QuranMushafStructure.TOTAL_AYAHS,
    val completedPages: Int = 0,
    val status: KhatamPlanStatus = KhatamPlanStatus.ACTIVE,
    val updatedAt: Long = 0L
) {
    val pagesPerDayTarget: Int
        get() = ((totalPages.toFloat() / totalDays.coerceAtLeast(1)) + 0.99f).toInt().coerceAtLeast(1)

    val remainingPages: Int
        get() = (totalPages - completedPages).coerceAtLeast(0)

    val progressFraction: Float
        get() = if (totalPages <= 0) 0f else (completedPages.toFloat() / totalPages).coerceIn(0f, 1f)
}

data class KhatamDailyLog(
    val dateKey: String,
    val planId: Long,
    val targetStartPage: Int,
    val targetEndPage: Int,
    val recommendedRangeLabel: String,
    val isCompleted: Boolean,
    val pagesCompletedToday: Int,
    val completedAt: Long
)

data class SurahAudioDownloadStatus(
    val surahNumber: Int,
    val reciter: ReciterOption,
    val cachedAyahAudioCount: Int,
    val totalAyahCount: Int,
    val actualSizeBytes: Long
) {
    val isFullyDownloaded: Boolean
        get() = totalAyahCount > 0 && cachedAyahAudioCount >= totalAyahCount
}

/**
 * Standard 604-page Mushaf Al-Madinah reference data & Juz page milestones.
 * Kept explicit as Madani Mushaf 15-line standard so calculations are transparent and accurate.
 */
object QuranMushafStructure {
    const val TOTAL_MADANI_PAGES = 604
    const val TOTAL_AYAHS = 6236
    const val MUSHAF_REFERENCE_LABEL = "Mushaf Al-Madinah standar (604 halaman • 6.236 ayat)"

    // Starting Mushaf page for each Surah (1..114) in standard 604-page Madani Mushaf.
    private val surahStartPages = intArrayOf(
        1, 2, 50, 77, 106, 128, 151, 177, 187, 208,
        221, 235, 249, 255, 262, 267, 282, 293, 305, 312,
        322, 332, 342, 350, 359, 367, 377, 385, 396, 404,
        411, 415, 418, 428, 434, 440, 446, 453, 458, 467,
        477, 483, 489, 496, 499, 502, 507, 511, 515, 518,
        520, 523, 526, 528, 531, 534, 537, 542, 545, 549,
        551, 553, 554, 556, 558, 560, 562, 564, 566, 568,
        570, 572, 574, 575, 577, 578, 580, 582, 583, 585,
        586, 587, 587, 589, 590, 591, 591, 592, 593, 594,
        595, 595, 596, 596, 597, 597, 598, 598, 599, 599,
        600, 600, 601, 601, 601, 602, 602, 602, 603, 603,
        603, 604, 604, 604
    )

    private val defaultSurahNames = arrayOf(
        "Al-Fatihah", "Al-Baqarah", "Ali 'Imran", "An-Nisa'", "Al-Ma'idah",
        "Al-An'am", "Al-A'raf", "Al-Anfal", "At-Taubah", "Yunus",
        "Hud", "Yusuf", "Ar-Ra'd", "Ibrahim", "Al-Hijr",
        "An-Nahl", "Al-Isra'", "Al-Kahf", "Maryam", "Taha",
        "Al-Anbiya'", "Al-Hajj", "Al-Mu'minun", "An-Nur", "Al-Furqan",
        "Asy-Syu'ara'", "An-Naml", "Al-Qasas", "Al-'Ankabut", "Ar-Rum",
        "Luqman", "As-Sajdah", "Al-Ahzab", "Saba'", "Fatir",
        "Yasin", "As-Saffat", "Sad", "Az-Zumar", "Gafir",
        "Fussilat", "Asy-Syura", "Az-Zukhruf", "Ad-Dukhan", "Al-Jasiyah",
        "Al-Ahqaf", "Muhammad", "Al-Fath", "Al-Hujurat", "Qaf",
        "Az-Zariyat", "At-Tur", "An-Najm", "Al-Qamar", "Ar-Rahman",
        "Al-Waqi'ah", "Al-Hadid", "Al-Mujadalah", "Al-Hasyr", "Al-Mumtahanah",
        "As-Saff", "Al-Jumu'ah", "Al-Munafiqun", "At-Tagabun", "At-Talaq",
        "At-Tahrim", "Al-Mulk", "Al-Qalam", "Al-Haqqah", "Al-Ma'arij",
        "Nuh", "Al-Jinn", "Al-Muzzammil", "Al-Muddassir", "Al-Qiyamah",
        "Al-Insan", "Al-Mursalat", "An-Naba'", "An-Nazi'at", "'Abasa",
        "At-Takwir", "Al-Infitar", "Al-Mutaffifin", "Al-Insyiqaq", "Al-Buruj",
        "At-Tariq", "Al-A'la", "Al-Gasyiyah", "Al-Fajr", "Al-Balad",
        "Asy-Syams", "Al-Lail", "Ad-Duha", "Asy-Syarh", "At-Tin",
        "Al-'Alaq", "Al-Qadr", "Al-Bayyinah", "Az-Zalzalah", "Al-'Adiyat",
        "Al-Qari'ah", "At-Takasur", "Al-'Asr", "Al-Humazah", "Al-Fil",
        "Quraisy", "Al-Ma'un", "Al-Kausar", "Al-Kafirun", "An-Nasr",
        "Al-Lahab", "Al-Ikhlas", "Al-Falaq", "An-Nas"
    )

    fun startPageForSurah(surahNumber: Int): Int =
        surahStartPages.getOrElse(surahNumber - 1) { 1 }

    fun describePageRange(startPage: Int, endPage: Int, surahs: List<SurahInfo> = emptyList()): String {
        val safeStart = startPage.coerceIn(1, TOTAL_MADANI_PAGES)
        val safeEnd = endPage.coerceIn(safeStart, TOTAL_MADANI_PAGES)
        val startSurahNum = surahAtPage(safeStart)
        val endSurahNum = surahAtPage(safeEnd)
        val startName = surahs.firstOrNull { it.number == startSurahNum }?.nameLatin
            ?: defaultSurahNames.getOrElse(startSurahNum - 1) { "Surah $startSurahNum" }
        val endName = surahs.firstOrNull { it.number == endSurahNum }?.nameLatin
            ?: defaultSurahNames.getOrElse(endSurahNum - 1) { "Surah $endSurahNum" }
        val juzStart = approximateJuzForPage(safeStart)
        val surahSpan = if (startSurahNum == endSurahNum) {
            "QS. $startName"
        } else {
            "QS. $startName – $endName"
        }
        return "Hal. $safeStart–$safeEnd (Juz $juzStart • $surahSpan)"
    }

    fun surahAtPage(page: Int): Int {
        val safePage = page.coerceIn(1, TOTAL_MADANI_PAGES)
        var found = 1
        for (i in surahStartPages.indices) {
            if (surahStartPages[i] <= safePage) {
                found = i + 1
            } else {
                break
            }
        }
        return found
    }

    fun approximateJuzForPage(page: Int): Int {
        val safePage = page.coerceIn(1, TOTAL_MADANI_PAGES)
        if (safePage <= 21) return 1
        return (((safePage - 2) / 20) + 1).coerceIn(1, 30)
    }
}
