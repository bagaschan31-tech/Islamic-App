package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HadithCollectionEntity::class,
        HadithSectionEntity::class,
        HadithItemEntity::class,
        HadithBookmarkEntity::class,
        HadithHistoryEntity::class,
        DailyHadithEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class HadithDatabase : RoomDatabase() {
    abstract fun hadithDao(): HadithDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_hadith_items_book_section " +
                        "ON hadith_items(bookKey, sectionNumber)"
                )
            }
        }

        @Volatile
        private var instance: HadithDatabase? = null

        fun getInstance(context: Context): HadithDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HadithDatabase::class.java,
                    "islamic_app_hadith.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
