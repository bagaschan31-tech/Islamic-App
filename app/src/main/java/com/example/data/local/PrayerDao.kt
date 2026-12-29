package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PrayerDao {
    @Query("SELECT * FROM prayer_schedule_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getByKey(cacheKey: String): PrayerScheduleCacheEntity?

    @Query("SELECT * FROM prayer_schedule_cache ORDER BY fetchedAtMillis DESC LIMIT 1")
    suspend fun getMostRecent(): PrayerScheduleCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PrayerScheduleCacheEntity)

    @Query("SELECT COUNT(*) FROM prayer_schedule_cache")
    suspend fun getCachedCountOnce(): Int

    @Query("DELETE FROM prayer_schedule_cache")
    suspend fun clearAll()

    @Query("SELECT * FROM hijri_calendar_month_cache WHERE monthKey = :monthKey LIMIT 1")
    suspend fun getHijriMonthCache(monthKey: String): HijriCalendarMonthCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHijriMonthCache(entity: HijriCalendarMonthCacheEntity)

    @Query("DELETE FROM hijri_calendar_month_cache")
    suspend fun clearHijriMonthCache()
}
