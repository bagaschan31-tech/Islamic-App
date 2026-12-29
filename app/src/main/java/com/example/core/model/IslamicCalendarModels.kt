package com.example.core.model

enum class IslamicEventCategory(val label: String) {
    HARI_RAYA("Hari Raya"),
    KEAGAMAAN("Hari Besar Islam"),
    RAMADAN("Momen Ramadan")
}

data class IslamicEvent(
    val id: String,
    val title: String,
    val description: String,
    val category: IslamicEventCategory,
    val hijriDay: Int,
    val hijriMonth: Int
)

enum class SunnahFastingType(
    val label: String,
    val shortBadge: String,
    val note: String
) {
    SENIN("Puasa Senin", "Senin", "Sunah rutin setiap hari Senin."),
    KAMIS("Puasa Kamis", "Kamis", "Sunah rutin setiap hari Kamis."),
    AYYAMUL_BIDH("Ayyamul Bidh", "Ayyamul Bidh", "Pertengahan bulan Hijriah (13, 14, 15)."),
    TASUA("Puasa Tasu'a", "Tasu'a", "9 Muharram, disunahkan mengiringi Asyura."),
    ASYURA("Puasa Asyura", "Asyura", "10 Muharram, keutamaan penghapus dosa setahun."),
    ARAFAH("Puasa Arafah", "Arafah", "9 Zulhijjah bagi yang tidak sedang berhaji."),
    SYAWAL("Puasa 6 Hari Syawal", "Syawal", "Dianjurkan 6 hari di bulan Syawal (sebaiknya setelah 1 Syawal).")
}

enum class CalendarDataOrigin(val label: String) {
    ALADHAN_LIVE("AlAdhan Live"),
    ALADHAN_CACHE("Cache Lokal AlAdhan"),
    ICU_OFFLINE("Hisab Lokal (ICU Umm al-Qura)")
}

data class IslamicCalendarDay(
    val dateKey: String,
    val gregorianYear: Int,
    val gregorianMonth: Int,
    val gregorianDay: Int,
    val dayOfWeek: Int,
    val weekdayName: String,
    val hijriDay: Int,
    val hijriMonthNumber: Int,
    val hijriMonthName: String,
    val hijriYear: Int,
    val hijriDateLabel: String,
    val events: List<IslamicEvent>,
    val sunnahFastingOptions: List<SunnahFastingType>,
    val isFastingProhibitedDay: Boolean,
    val isRamadanDay: Boolean,
    val isFastingLogged: Boolean,
    val isToday: Boolean,
    val worshipCompletedCount: Int,
    val dataOrigin: CalendarDataOrigin
)

data class IslamicCalendarMonthSummary(
    val year: Int,
    val month: Int,
    val monthTitleGregorian: String,
    val hijriSpanLabel: String,
    val firstDayOffsetMondayZero: Int,
    val days: List<IslamicCalendarDay>,
    val dataOrigin: CalendarDataOrigin
) {
    val upcomingEvents: List<Pair<IslamicCalendarDay, IslamicEvent>>
        get() = days.flatMap { day -> day.events.map { event -> day to event } }

    val recommendedFastingDays: List<IslamicCalendarDay>
        get() = days.filter { it.sunnahFastingOptions.isNotEmpty() && !it.isFastingProhibitedDay }
}
