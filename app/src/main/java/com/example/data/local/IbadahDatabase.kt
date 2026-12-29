package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TasbihActiveStateEntity::class,
        TasbihSessionEntity::class,
        DailyWorshipLogEntity::class,
        DzikirProgressEntity::class,
        DzikirFavoriteEntity::class,
        DoaBookmarkEntity::class,
        DoaHistoryEntity::class,
        WorshipChecklistEntryEntity::class,
        PersonalWorshipTargetEntity::class,
        WorshipTargetLogEntity::class,
        WorshipQuranReadAyahEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class IbadahDatabase : RoomDatabase() {
    abstract fun ibadahDao(): IbadahDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `worship_checklist_entries` (" +
                        "`id` TEXT NOT NULL, " +
                        "`dateKey` TEXT NOT NULL, " +
                        "`itemId` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`isCompleted` INTEGER NOT NULL, " +
                        "`completedAt` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_worship_checklist_dateKey ON worship_checklist_entries(dateKey)"
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `worship_personal_targets` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`period` TEXT NOT NULL, " +
                        "`unit` TEXT NOT NULL, " +
                        "`targetValue` INTEGER NOT NULL, " +
                        "`linkedSource` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `worship_target_logs` (" +
                        "`id` TEXT NOT NULL, " +
                        "`targetId` INTEGER NOT NULL, " +
                        "`periodKey` TEXT NOT NULL, " +
                        "`currentValue` INTEGER NOT NULL, " +
                        "`targetValueSnapshot` INTEGER NOT NULL, " +
                        "`isCompleted` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_worship_target_logs_targetId ON worship_target_logs(targetId)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_worship_target_logs_periodKey ON worship_target_logs(periodKey)"
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `worship_quran_daily_ayahs` (" +
                        "`id` TEXT NOT NULL, " +
                        "`dateKey` TEXT NOT NULL, " +
                        "`surahNumber` INTEGER NOT NULL, " +
                        "`surahNameLatin` TEXT NOT NULL, " +
                        "`ayahNumber` INTEGER NOT NULL, " +
                        "`mushafPage` INTEGER NOT NULL, " +
                        "`recordedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_worship_quran_dateKey ON worship_quran_daily_ayahs(dateKey)"
                )
            }
        }

        @Volatile
        private var INSTANCE: IbadahDatabase? = null

        fun getInstance(context: Context): IbadahDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IbadahDatabase::class.java,
                    "islamic_app_ibadah.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
