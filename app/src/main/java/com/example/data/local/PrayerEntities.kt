package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_schedule_cache")
data class PrayerScheduleCacheEntity(
    @PrimaryKey val cacheKey: String,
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
    val hijriAdjustmentDays: Int,
    val timezone: String,
    val fajrBase: String,
    val sunriseBase: String,
    val dhuhrBase: String,
    val asrBase: String,
    val maghribBase: String,
    val ishaBase: String,
    val sourceName: String,
    val fetchedAtMillis: Long,
    val schemaVersion: Int = 2,
    val imsakBase: String = ""
)

@Entity(tableName = "hijri_calendar_month_cache")
data class HijriCalendarMonthCacheEntity(
    @PrimaryKey val monthKey: String,
    val gregorianYear: Int,
    val gregorianMonth: Int,
    val hijriAdjustmentDays: Int,
    val daysPayloadJson: String,
    val fetchedAtMillis: Long
)
