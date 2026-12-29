package com.example.core.model

enum class DzikirMode(val routeArg: String, val displayName: String, val subtitle: String) {
    PAGI(
        routeArg = "pagi",
        displayName = "Dzikir Pagi",
        subtitle = "Dibaca setelah salat Subuh hingga terbit matahari / waktu Dhuha"
    ),
    PETANG(
        routeArg = "petang",
        displayName = "Dzikir Petang",
        subtitle = "Dibaca setelah salat Asar hingga menjelang waktu Magrib / malam"
    ),
    SETELAH_SALAT(
        routeArg = "setelah_salat",
        displayName = "Dzikir Setelah Salat",
        subtitle = "Urutan dzikir ba'da salat fardhu sesuai riwayat hadis sahih"
    );

    companion object {
        fun fromRouteArg(arg: String?): DzikirMode =
            entries.firstOrNull { it.routeArg.equals(arg, ignoreCase = true) } ?: PAGI
    }
}

data class TasbihPreset(
    val id: String,
    val title: String,
    val arabicText: String,
    val transliteration: String,
    val translation: String,
    val defaultTarget: Int,
    val reference: String
)

data class TasbihActiveState(
    val presetId: String = "subhanallah",
    val count: Int = 0,
    val targetCount: Int = 33,
    val updatedAt: Long = 0L
)

data class TasbihSessionRecord(
    val id: Long = 0L,
    val presetId: String,
    val presetTitle: String,
    val arabicText: String,
    val count: Int,
    val targetCount: Int,
    val completedTarget: Boolean,
    val dateKey: String,
    val createdAt: Long
)

data class DzikirItem(
    val id: String,
    val mode: DzikirMode,
    val orderIndex: Int,
    val title: String,
    val arabicText: String,
    val transliteration: String,
    val translation: String,
    val targetCount: Int,
    val reference: String,
    val sourceNote: String? = null
)

data class DzikirItemProgress(
    val id: String,
    val mode: DzikirMode,
    val itemId: String,
    val currentCount: Int,
    val targetCount: Int,
    val isCompleted: Boolean,
    val dateKey: String,
    val updatedAt: Long
)

data class DzikirFavoriteItem(
    val itemKey: String,
    val mode: DzikirMode,
    val itemId: String,
    val title: String,
    val arabicText: String,
    val reference: String,
    val createdAt: Long
)

enum class DoaCategory(val id: String, val displayName: String) {
    BANGUN_TIDUR("bangun_tidur", "Doa Bangun Tidur"),
    SEBELUM_TIDUR("sebelum_tidur", "Doa Sebelum Tidur"),
    MASUK_KAMAR_MANDI("masuk_kamar_mandi", "Doa Masuk Kamar Mandi"),
    KELUAR_KAMAR_MANDI("keluar_kamar_mandi", "Doa Keluar Kamar Mandi"),
    SEBELUM_MAKAN("sebelum_makan", "Doa Sebelum Makan"),
    SESUDAH_MAKAN("sesudah_makan", "Doa Sesudah Makan"),
    MASUK_RUMAH("masuk_rumah", "Doa Masuk Rumah"),
    KELUAR_RUMAH("keluar_rumah", "Doa Keluar Rumah"),
    BEPERGIAN("bepergian", "Doa Bepergian"),
    ORANG_TUA("orang_tua", "Doa untuk Orang Tua"),
    PERLINDUNGAN("perlindungan", "Doa Memohon Perlindungan"),
    AMPUNAN("ampunan", "Doa Memohon Ampunan"),
    KETIKA_SEDIH("ketika_sedih", "Doa Ketika Sedih"),
    KETIKA_SAKIT("ketika_sakit", "Doa Ketika Sakit"),
    BELAJAR("belajar", "Doa Belajar"),
    MEMOHON_REZEKI("memohon_rezeki", "Doa Memohon Rezeki"),
    SETELAH_SALAT("setelah_salat", "Doa Setelah Salat")
}

data class DoaItem(
    val id: String,
    val category: DoaCategory,
    val title: String,
    val arabicText: String,
    val transliteration: String,
    val translation: String,
    val reference: String,
    val notes: String? = null,
    val isFeatured: Boolean = false
)

data class DoaBookmarkItem(
    val doaId: String,
    val title: String,
    val categoryName: String,
    val arabicText: String,
    val transliteration: String,
    val translation: String,
    val reference: String,
    val createdAt: Long
)

data class DoaHistoryItem(
    val doaId: String,
    val title: String,
    val categoryName: String,
    val openedAt: Long
)

data class DailyWorshipLog(
    val dateKey: String,
    val tasbihTotalCount: Int,
    val tasbihSessionCount: Int,
    val morningDzikirDone: Boolean,
    val eveningDzikirDone: Boolean,
    val afterPrayerDzikirCount: Int,
    val updatedAt: Long
)

data class WorshipStatsSummary(
    val todayTasbihCount: Int = 0,
    val totalTasbihSessions: Int = 0,
    val morningDzikirDoneToday: Boolean = false,
    val eveningDzikirDoneToday: Boolean = false,
    val afterPrayerSessionsToday: Int = 0,
    val last7DaysLogs: List<DailyWorshipLog> = emptyList(),
    val recentSessions: List<TasbihSessionRecord> = emptyList()
) {
    val hasAnyActivity: Boolean
        get() = todayTasbihCount > 0 ||
            totalTasbihSessions > 0 ||
            morningDzikirDoneToday ||
            eveningDzikirDoneToday ||
            afterPrayerSessionsToday > 0 ||
            last7DaysLogs.any {
                it.tasbihTotalCount > 0 ||
                    it.tasbihSessionCount > 0 ||
                    it.morningDzikirDone ||
                    it.eveningDzikirDone ||
                    it.afterPrayerDzikirCount > 0
            } ||
            recentSessions.isNotEmpty()
}
