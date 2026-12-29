package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.model.AyahItem
import com.example.core.model.AyahTafsirItem
import com.example.core.model.AyahTajweedData
import com.example.core.model.KhatamDailyLog
import com.example.core.model.KhatamPlan
import com.example.core.model.KhatamPlanStatus
import com.example.core.model.KhatamPlanType
import com.example.core.model.MemorizationProgressItem
import com.example.core.model.MemorizationStatus
import com.example.core.model.QuranBookmark
import com.example.core.model.ReadingHistoryItem
import com.example.core.model.RevelationType
import com.example.core.model.SurahInfo

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameArabic: String,
    val nameLatin: String,
    val nameMeaning: String,
    val versesCount: Int,
    val revelationType: String,
    val bismillahPre: Boolean,
    val sourceName: String
) {
    fun toDomain() = SurahInfo(
        number = number,
        nameArabic = nameArabic,
        nameLatin = nameLatin,
        nameMeaning = nameMeaning,
        versesCount = versesCount,
        revelationType = RevelationType.fromApi(revelationType),
        bismillahPre = bismillahPre,
        sourceName = sourceName
    )
}

@Entity(
    tableName = "ayahs",
    primaryKeys = ["surahNumber", "ayahNumber"],
    indices = [Index(value = ["surahNumber"], name = "index_ayahs_surahNumber")]
)
data class AyahEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val globalAyahNumber: Int,
    val arabicText: String,
    val translationId: String,
    val transliteration: String,
    val juz: Int,
    val page: Int,
    val sourceName: String
) {
    fun toDomain() = AyahItem(
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        globalAyahNumber = globalAyahNumber,
        arabicText = arabicText,
        translationId = translationId,
        transliteration = transliteration,
        juz = juz,
        page = page,
        sourceName = sourceName
    )
}

@Entity(tableName = "quran_bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameLatin: String,
    val surahNameArabic: String,
    val arabicText: String,
    val translationId: String,
    val note: String,
    val createdAt: Long,
    val collectionName: String = QuranBookmark.DEFAULT_BOOKMARK_COLLECTION,
    val label: String = ""
) {
    fun toDomain() = QuranBookmark(
        id = id,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        surahNameLatin = surahNameLatin,
        surahNameArabic = surahNameArabic,
        arabicText = arabicText,
        translationId = translationId,
        note = note,
        createdAt = createdAt,
        collectionName = collectionName.ifBlank { QuranBookmark.DEFAULT_BOOKMARK_COLLECTION },
        label = label
    )
}

@Entity(tableName = "reading_history")
data class ReadingHistoryEntity(
    @PrimaryKey val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameLatin: String,
    val surahNameArabic: String,
    val versesCount: Int,
    val updatedAt: Long
) {
    fun toDomain() = ReadingHistoryItem(
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        surahNameLatin = surahNameLatin,
        surahNameArabic = surahNameArabic,
        versesCount = versesCount,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "offline_sync_logs")
data class OfflineSyncLogEntity(
    @PrimaryKey val id: String,
    val category: String,
    val status: String,
    val message: String,
    val syncedAtMillis: Long
)

@Entity(
    tableName = "ayah_tafsirs",
    primaryKeys = ["surahNumber", "ayahNumber", "sourceKey"],
    indices = [Index(value = ["surahNumber", "sourceKey"], name = "index_tafsirs_surah_source")]
)
data class AyahTafsirEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val sourceKey: String,
    val sourceName: String,
    val languageLabel: String,
    val tafsirText: String,
    val referenceUrl: String,
    val updatedAt: Long
) {
    fun toDomain() = AyahTafsirItem(
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        sourceKey = sourceKey,
        sourceName = sourceName,
        languageLabel = languageLabel,
        tafsirText = tafsirText,
        referenceUrl = referenceUrl,
        updatedAt = updatedAt
    )
}

@Entity(
    tableName = "ayah_tajweed",
    primaryKeys = ["surahNumber", "ayahNumber"],
    indices = [Index(value = ["surahNumber"], name = "index_tajweed_surahNumber")]
)
data class AyahTajweedEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val rawTaggedText: String,
    val sourceName: String,
    val updatedAt: Long
) {
    fun toDomain() = AyahTajweedData(
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        rawTaggedText = rawTaggedText,
        sourceName = sourceName
    )
}

@Entity(tableName = "memorization_progress")
data class MemorizationProgressEntity(
    @PrimaryKey val id: String,
    val surahNumber: Int,
    val surahNameLatin: String,
    val startAyah: Int,
    val endAyah: Int,
    val status: String,
    val notes: String,
    val updatedAt: Long
) {
    fun toDomain() = MemorizationProgressItem(
        id = id,
        surahNumber = surahNumber,
        surahNameLatin = surahNameLatin,
        startAyah = startAyah,
        endAyah = endAyah,
        status = MemorizationStatus.fromKey(status),
        notes = notes,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "khatam_plans")
data class KhatamPlanEntity(
    @PrimaryKey val id: Long = 1L,
    val title: String,
    val planType: String,
    val totalDays: Int,
    val startDateKey: String,
    val totalPages: Int,
    val totalAyahs: Int,
    val completedPages: Int,
    val status: String,
    val updatedAt: Long
) {
    fun toDomain() = KhatamPlan(
        id = id,
        title = title,
        planType = KhatamPlanType.fromKey(planType),
        totalDays = totalDays,
        startDateKey = startDateKey,
        totalPages = totalPages,
        totalAyahs = totalAyahs,
        completedPages = completedPages,
        status = KhatamPlanStatus.fromKey(status),
        updatedAt = updatedAt
    )
}

@Entity(tableName = "khatam_daily_logs")
data class KhatamDailyLogEntity(
    @PrimaryKey val dateKey: String,
    val planId: Long,
    val targetStartPage: Int,
    val targetEndPage: Int,
    val recommendedRangeLabel: String,
    val isCompleted: Boolean,
    val pagesCompletedToday: Int,
    val completedAt: Long
) {
    fun toDomain() = KhatamDailyLog(
        dateKey = dateKey,
        planId = planId,
        targetStartPage = targetStartPage,
        targetEndPage = targetEndPage,
        recommendedRangeLabel = recommendedRangeLabel,
        isCompleted = isCompleted,
        pagesCompletedToday = pagesCompletedToday,
        completedAt = completedAt
    )
}
