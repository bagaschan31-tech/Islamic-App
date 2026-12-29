package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HadithDao {

    @Query("SELECT * FROM hadith_collections")
    fun observeCollections(): Flow<List<HadithCollectionEntity>>

    @Query("SELECT * FROM hadith_collections")
    suspend fun getCollectionsOnce(): List<HadithCollectionEntity>

    @Query("SELECT * FROM hadith_collections WHERE bookKey = :bookKey LIMIT 1")
    suspend fun getCollectionByKey(bookKey: String): HadithCollectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollections(collections: List<HadithCollectionEntity>)

    @Query("SELECT * FROM hadith_sections WHERE bookKey = :bookKey ORDER BY sectionNumber ASC")
    fun observeSections(bookKey: String): Flow<List<HadithSectionEntity>>

    @Query("SELECT * FROM hadith_sections WHERE bookKey = :bookKey ORDER BY sectionNumber ASC")
    suspend fun getSectionsOnce(bookKey: String): List<HadithSectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSections(sections: List<HadithSectionEntity>)

    @Query(
        "SELECT * FROM hadith_items WHERE bookKey = :bookKey AND sectionNumber = :sectionNumber " +
            "ORDER BY CAST(hadithNumber AS REAL) ASC"
    )
    fun observeHadithsBySection(bookKey: String, sectionNumber: Int): Flow<List<HadithItemEntity>>

    @Query(
        "SELECT * FROM hadith_items WHERE bookKey = :bookKey AND sectionNumber = :sectionNumber " +
            "ORDER BY CAST(hadithNumber AS REAL) ASC"
    )
    suspend fun getHadithsBySectionOnce(bookKey: String, sectionNumber: Int): List<HadithItemEntity>

    @Query("SELECT * FROM hadith_items WHERE bookKey = :bookKey AND hadithNumber = :hadithNumber LIMIT 1")
    suspend fun getHadithOnce(bookKey: String, hadithNumber: String): HadithItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHadiths(items: List<HadithItemEntity>)

    @Query("SELECT bookKey, COUNT(*) AS cachedCount FROM hadith_items GROUP BY bookKey")
    fun observeCachedBookCounts(): Flow<List<HadithBookCachedCountRow>>

    @Query("SELECT COUNT(*) FROM hadith_items")
    suspend fun getTotalCachedHadithCountOnce(): Int

    @Query("DELETE FROM hadith_items WHERE bookKey = :bookKey")
    suspend fun deleteCachedHadithsForBook(bookKey: String)

    @Transaction
    suspend fun clearAllHadithContentCachePreservingBookmarks() {
        deleteAllCachedHadithItems()
        deleteAllDailyHadith()
    }

    @Query("DELETE FROM hadith_items")
    suspend fun deleteAllCachedHadithItems()

    @Query("DELETE FROM daily_hadith")
    suspend fun deleteAllDailyHadith()

    @Query(
        "SELECT * FROM hadith_items WHERE " +
            "arabicText LIKE '%' || :query || '%' OR " +
            "indonesianText LIKE '%' || :query || '%' OR " +
            "englishText LIKE '%' || :query || '%' OR " +
            "bookName LIKE '%' || :query || '%' OR " +
            "sectionTitle LIKE '%' || :query || '%' OR " +
            "hadithNumber = :query " +
            "ORDER BY cachedAt DESC LIMIT 80"
    )
    suspend fun searchCachedHadiths(query: String): List<HadithItemEntity>

    @Query("SELECT * FROM hadith_bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<HadithBookmarkEntity>>

    @Query("SELECT COUNT(*) FROM hadith_bookmarks")
    suspend fun getBookmarkCountOnce(): Int

    @Query("SELECT * FROM hadith_bookmarks WHERE id = :id LIMIT 1")
    suspend fun getBookmarkByIdOnce(id: String): HadithBookmarkEntity?

    @Query("SELECT * FROM hadith_bookmarks ORDER BY createdAt DESC")
    suspend fun getAllBookmarksOnce(): List<HadithBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: HadithBookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<HadithBookmarkEntity>)

    @Query("DELETE FROM hadith_bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: String)

    @Query("DELETE FROM hadith_bookmarks")
    suspend fun deleteAllBookmarks()

    @Query("SELECT * FROM hadith_history WHERE id = 1 LIMIT 1")
    fun observeLatestHistory(): Flow<HadithHistoryEntity?>

    @Query("SELECT * FROM hadith_history WHERE id = 1 LIMIT 1")
    suspend fun getLatestHistoryOnce(): HadithHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(history: HadithHistoryEntity)

    @Query("DELETE FROM hadith_history")
    suspend fun deleteAllHistory()

    @Query("SELECT * FROM daily_hadith WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyHadithEntry(dateKey: String): DailyHadithEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyHadithEntry(entry: DailyHadithEntity)

    @Transaction
    suspend fun replaceUserDataTransaction(
        bookmarks: List<HadithBookmarkEntity>,
        history: HadithHistoryEntity?
    ) {
        deleteAllBookmarks()
        if (bookmarks.isNotEmpty()) insertBookmarks(bookmarks)
        deleteAllHistory()
        if (history != null) upsertHistory(history)
    }
}

data class HadithBookCachedCountRow(
    val bookKey: String,
    val cachedCount: Int
)
