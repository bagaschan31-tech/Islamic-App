package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PrayerScheduleCacheEntity::class,
        HijriCalendarMonthCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PrayerDatabase : RoomDatabase() {
    abstract fun prayerDao(): PrayerDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE prayer_schedule_cache ADD COLUMN imsakBase TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hijri_calendar_month_cache (
                        monthKey TEXT NOT NULL PRIMARY KEY,
                        gregorianYear INTEGER NOT NULL,
                        gregorianMonth INTEGER NOT NULL,
                        hijriAdjustmentDays INTEGER NOT NULL,
                        daysPayloadJson TEXT NOT NULL,
                        fetchedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: PrayerDatabase? = null

        fun getInstance(context: Context): PrayerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PrayerDatabase::class.java,
                    "islamic_app_prayer.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
