package com.example.core.model

data class HadithCollectionInfo(
    val bookKey: String,
    val name: String,
    val availableLanguages: List<String>,
    val arabicEdition: String?,
    val indonesianEdition: String?,
    val englishEdition: String?,
    val totalHadiths: Int,
    val hasSections: Boolean,
    val sourceLabel: String
)

data class HadithSectionInfo(
    val bookKey: String,
    val sectionNumber: Int,
    val title: String,
    val hadithFirst: Double,
    val hadithLast: Double
)

data class HadithGrade(
    val scholarName: String,
    val grade: String
)

data class HadithItem(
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
    val grades: List<HadithGrade>,
    val referenceBook: Int?,
    val referenceHadith: Int?,
    val sourceLabel: String
) {
    val bestTranslationText: String
        get() = when {
            indonesianText.isNotBlank() -> indonesianText
            englishText.isNotBlank() -> englishText
            else -> ""
        }

    val bestTranslationLanguageLabel: String
        get() = when {
            indonesianText.isNotBlank() -> "Bahasa Indonesia (${indonesianSource ?: "fawazahmed0/hadith-api"})"
            englishText.isNotBlank() -> "Bahasa Inggris (${englishSource ?: "fawazahmed0/hadith-api"})"
            else -> "Terjemahan belum tersedia"
        }
}

data class HadithBookmark(
    val id: String,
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
)

data class HadithHistoryItem(
    val bookKey: String,
    val bookName: String,
    val hadithNumber: String,
    val sectionNumber: Int,
    val sectionTitle: String,
    val updatedAt: Long
)

data class DailyHadithItem(
    val dateKey: String,
    val hadith: HadithItem,
    val fetchedAt: Long
)

data class HadithSearchResult(
    val hadith: HadithItem,
    val matchedSnippet: String,
    val isFromLocalCache: Boolean = true
)
