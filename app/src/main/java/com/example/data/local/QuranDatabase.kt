package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        BookmarkEntity::class,
        ReadingHistoryEntity::class,
        OfflineSyncLogEntity::class,
        AyahTafsirEntity::class,
        AyahTajweedEntity::class,
        MemorizationProgressEntity::class,
        KhatamPlanEntity::class,
        KhatamDailyLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ayahs_surahNumber ON ayahs(surahNumber)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `offline_sync_logs` (" +
                        "`id` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`message` TEXT NOT NULL, " +
                        "`syncedAtMillis` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `quran_bookmarks` ADD COLUMN `collectionName` TEXT NOT NULL DEFAULT 'Favorit'"
                )
                db.execSQL(
                    "ALTER TABLE `quran_bookmarks` ADD COLUMN `label` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ayah_tafsirs` (" +
                        "`surahNumber` INTEGER NOT NULL, " +
                        "`ayahNumber` INTEGER NOT NULL, " +
                        "`sourceKey` TEXT NOT NULL, " +
                        "`sourceName` TEXT NOT NULL, " +
                        "`languageLabel` TEXT NOT NULL, " +
                        "`tafsirText` TEXT NOT NULL, " +
                        "`referenceUrl` TEXT NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`surahNumber`, `ayahNumber`, `sourceKey`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_tafsirs_surah_source ON ayah_tafsirs(surahNumber, sourceKey)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ayah_tajweed` (" +
                        "`surahNumber` INTEGER NOT NULL, " +
                        "`ayahNumber` INTEGER NOT NULL, " +
                        "`rawTaggedText` TEXT NOT NULL, " +
                        "`sourceName` TEXT NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`surahNumber`, `ayahNumber`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_tajweed_surahNumber ON ayah_tajweed(surahNumber)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `memorization_progress` (" +
                        "`id` TEXT NOT NULL, " +
                        "`surahNumber` INTEGER NOT NULL, " +
                        "`surahNameLatin` TEXT NOT NULL, " +
                        "`startAyah` INTEGER NOT NULL, " +
                        "`endAyah` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`notes` TEXT NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `khatam_plans` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`planType` TEXT NOT NULL, " +
                        "`totalDays` INTEGER NOT NULL, " +
                        "`startDateKey` TEXT NOT NULL, " +
                        "`totalPages` INTEGER NOT NULL, " +
                        "`totalAyahs` INTEGER NOT NULL, " +
                        "`completedPages` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `khatam_daily_logs` (" +
                        "`dateKey` TEXT NOT NULL, " +
                        "`planId` INTEGER NOT NULL, " +
                        "`targetStartPage` INTEGER NOT NULL, " +
                        "`targetEndPage` INTEGER NOT NULL, " +
                        "`recommendedRangeLabel` TEXT NOT NULL, " +
                        "`isCompleted` INTEGER NOT NULL, " +
                        "`pagesCompletedToday` INTEGER NOT NULL, " +
                        "`completedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`dateKey`))"
                )
            }
        }

        @Volatile
        private var instance: QuranDatabase? = null

        fun getInstance(context: Context): QuranDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "islamic_app_quran.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
