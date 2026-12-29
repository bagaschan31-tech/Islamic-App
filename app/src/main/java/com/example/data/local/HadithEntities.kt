package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.model.HadithBookmark
import com.example.core.model.HadithCollectionInfo
import com.example.core.model.HadithGrade
import com.example.core.model.HadithHistoryItem
import com.example.core.model.HadithItem
import com.example.core.model.HadithSectionInfo

@Entity(tableName = "hadith_collections")
data class HadithCollectionEntity(
    @PrimaryKey val bookKey: String,
    val name: String,
    val availableLanguagesCsv: String,
    val arabicEdition: String?,
    val indonesianEdition: String?,
    val englishEdition: String?,
    val totalHadiths: Int,
    val hasSections: Boolean,
    val sourceLabel: String
) {
    fun toDomain() = HadithCollectionInfo(
        bookKey = bookKey,
        name = name,
        availableLanguages = availableLanguagesCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() },
        arabicEdition = arabicEdition,
        indonesianEdition = indonesianEdition,
        englishEdition = englishEdition,
        totalHadiths = totalHadiths,
        hasSections = hasSections,
        sourceLabel = sourceLabel
    )
}

@Entity(tableName = "hadith_sections", primaryKeys = ["bookKey", "sectionNumber"])
data class HadithSectionEntity(
    val bookKey: String,
    val sectionNumber: Int,
    val title: String,
    val hadithFirst: Double,
    val hadithLast: Double
) {
    fun toDomain() = HadithSectionInfo(
        bookKey = bookKey,
        sectionNumber = sectionNumber,
        title = title,
        hadithFirst = hadithFirst,
        hadithLast = hadithLast
    )
}

@Entity(
    tableName = "hadith_items",
    primaryKeys = ["bookKey", "hadithNumber"],
    indices = [Index(value = ["bookKey", "sectionNumber"], name = "index_hadith_items_book_section")]
)
data class HadithItemEntity(
    val bookKey: String,
    val bookName: String,
    val sectionNumber: Int,
    val sectionTitle: String,
    val hadithNumber: String,
    val arabicNumber: String,
    val arabicText: String,
    val indonesianText: String,
    val englishText: String,
    val arabicSource: String?,
    val indonesianSource: String?,
    val englishSource: String?,
    val gradesEncoded: String,
    val referenceBook: Int?,
    val referenceHadith: Int?,
    val sourceLabel: String,
    val cachedAt: Long
) {
    fun toDomain() = HadithItem(
        bookKey = bookKey,
        bookName = bookName,
        sectionNumber = sectionNumber,
        sectionTitle = sectionTitle,
        hadithNumber = hadithNumber,
        arabicNumber = arabicNumber,
        arabicText = arabicText,
        indonesianText = indonesianText,
        englishText = englishText,
        arabicSource = arabicSource,
        indonesianSource = indonesianSource,
        englishSource = englishSource,
        grades = decodeGrades(gradesEncoded),
        referenceBook = referenceBook,
        referenceHadith = referenceHadith,
        sourceLabel = sourceLabel
    )

    companion object {
        fun encodeGrades(grades: List<HadithGrade>): String =
            grades.joinToString("||") { "${it.scholarName.replace("|", " ")}::${it.grade.replace("|", " ")}" }

        fun decodeGrades(raw: String): List<HadithGrade> {
            if (raw.isBlank()) return emptyList()
            return raw.split("||").mapNotNull { entry ->
                val parts = entry.split("::", limit = 2)
                if (parts.size == 2 && parts[1].isNotBlank()) {
                    HadithGrade(scholarName = parts[0], grade = parts[1])
                } else {
                    null
                }
            }
        }
    }
}

@Entity(tableName = "hadith_bookmarks")
data class HadithBookmarkEntity(
    @PrimaryKey val id: String,
    val bookKey: String,
    val bookName: String,
    val hadithNumber: String,
    val sectionNumber: Int,
    val sectionTitle: String,
    val arabicText: String,
    val translationText: String,
    val translationLabel: String,
    val gradesSummary: String,
    val sourceLabel: String,
    val createdAt: Long
) {
    fun toDomain() = HadithBookmark(
        id = id,
        bookKey = bookKey,
        bookName = bookName,
        hadithNumber = hadithNumber,
        sectionNumber = sectionNumber,
        sectionTitle = sectionTitle,
        arabicText = arabicText,
        translationText = translationText,
        translationLabel = translationLabel,
        gradesSummary = gradesSummary,
        sourceLabel = sourceLabel,
        createdAt = createdAt
    )
}

@Entity(tableName = "hadith_history")
data class HadithHistoryEntity(
    @PrimaryKey val id: Int = 1,
    val bookKey: String,
    val bookName: String,
    val hadithNumber: String,
    val sectionNumber: Int,
    val sectionTitle: String,
    val updatedAt: Long
) {
    fun toDomain() = HadithHistoryItem(
        bookKey = bookKey,
        bookName = bookName,
        hadithNumber = hadithNumber,
        sectionNumber = sectionNumber,
        sectionTitle = sectionTitle,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "daily_hadith")
data class DailyHadithEntity(
    @PrimaryKey val dateKey: String,
    val bookKey: String,
    val hadithNumber: String,
    val fetchedAt: Long
)
