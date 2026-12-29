package com.example.core.model

enum class GreetingPeriod {
    MORNING,
    AFTERNOON,
    EVENING,
    NIGHT
}

data class DateBannerInfo(
    val greetingPeriod: GreetingPeriod,
    val gregorianDate: String,
    val hijriDate: String,
    val hijriDay: String = "",
    val hijriMonthName: String = "",
    val hijriYear: String = ""
)
