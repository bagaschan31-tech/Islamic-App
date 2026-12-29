package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- Quran.com API v4 DTOs ---

@JsonClass(generateAdapter = true)
data class QuranComChaptersResponse(
    val chapters: List<QuranComChapterDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComChapterDto(
    val id: Int,
    @param:Json(name = "revelation_place") val revelationPlace: String = "makkah",
    @param:Json(name = "bismillah_pre") val bismillahPre: Boolean = true,
    @param:Json(name = "name_simple") val nameSimple: String = "",
    @param:Json(name = "name_arabic") val nameArabic: String = "",
    @param:Json(name = "verses_count") val versesCount: Int = 0,
    @param:Json(name = "translated_name") val translatedName: QuranComTranslatedNameDto? = null
)

@JsonClass(generateAdapter = true)
data class QuranComTranslatedNameDto(
    @param:Json(name = "language_name") val languageName: String = "",
    val name: String = ""
)

// --- Al-Quran Cloud API v1 DTOs ---

@JsonClass(generateAdapter = true)
data class AlQuranSurahListResponse(
    val code: Int = 0,
    val status: String = "",
    val data: List<AlQuranSurahMetaDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahMetaDto(
    val number: Int,
    val name: String = "",
    val englishName: String = "",
    val englishNameTranslation: String = "",
    val numberOfAyahs: Int = 0,
    val revelationType: String = "Meccan"
)

@JsonClass(generateAdapter = true)
data class AlQuranEditionsResponse(
    val code: Int = 0,
    val status: String = "",
    val data: List<AlQuranSurahEditionDataDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahEditionDataDto(
    val number: Int = 0,
    val name: String = "",
    val englishName: String = "",
    val englishNameTranslation: String = "",
    val revelationType: String = "",
    val numberOfAyahs: Int = 0,
    val ayahs: List<AlQuranAyahDto> = emptyList(),
    val edition: AlQuranEditionDto? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranEditionDto(
    val identifier: String = "",
    val language: String = "",
    val name: String = ""
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
    val number: Int = 0,
    val text: String = "",
    val numberInSurah: Int = 0,
    val juz: Int = 0,
    val page: Int = 0
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchResponse(
    val code: Int = 0,
    val status: String = "",
    val data: AlQuranSearchDataDto? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchDataDto(
    val count: Int = 0,
    val matches: List<AlQuranSearchMatchDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranSearchMatchDto(
    val number: Int = 0,
    val text: String = "",
    val numberInSurah: Int = 0,
    val surah: AlQuranSurahMetaDto? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranSingleEditionResponse(
    val code: Int = 0,
    val status: String = "",
    val data: AlQuranSurahEditionDataDto? = null
)

@JsonClass(generateAdapter = true)
data class QuranComTafsirsResponse(
    val tafsirs: List<QuranComTafsirEntryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComTafsirEntryDto(
    val id: Int = 0,
    @param:Json(name = "resource_id") val resourceId: Int = 0,
    @param:Json(name = "verse_key") val verseKey: String = "",
    val text: String = ""
)

@JsonClass(generateAdapter = true)
data class QuranComTajweedResponse(
    val verses: List<QuranComTajweedVerseDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranComTajweedVerseDto(
    val id: Int = 0,
    @param:Json(name = "verse_key") val verseKey: String = "",
    @param:Json(name = "text_uthmani_tajweed") val textUthmaniTajweed: String = ""
)
