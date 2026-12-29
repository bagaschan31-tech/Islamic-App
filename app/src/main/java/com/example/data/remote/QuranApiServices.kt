package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface QuranComApiService {
    @GET("api/v4/chapters")
    suspend fun getChapters(
        @Query("language") language: String = "id"
    ): QuranComChaptersResponse

    @GET("api/v4/tafsirs/{tafsirId}/by_chapter/{chapterNumber}")
    suspend fun getTafsirByChapter(
        @Path("tafsirId") tafsirId: Int,
        @Path("chapterNumber") chapterNumber: Int,
        @Query("per_page") perPage: Int = 300
    ): QuranComTafsirsResponse

    @GET("api/v4/quran/verses/uthmani_tajweed")
    suspend fun getTajweedByChapter(
        @Query("chapter_number") chapterNumber: Int
    ): QuranComTajweedResponse
}

interface AlQuranCloudApiService {
    @GET("v1/surah")
    suspend fun getSurahs(): AlQuranSurahListResponse

    @GET("v1/surah/{surahNumber}/editions/quran-uthmani,id.indonesian,en.transliteration")
    suspend fun getSurahWithEditions(
        @Path("surahNumber") surahNumber: Int
    ): AlQuranEditionsResponse

    @GET("v1/surah/{surahNumber}/{edition}")
    suspend fun getSurahSingleEdition(
        @Path("surahNumber") surahNumber: Int,
        @Path("edition") edition: String
    ): AlQuranSingleEditionResponse

    @GET("v1/search/{keyword}/all/id.indonesian")
    suspend fun searchIndonesianTranslation(
        @Path("keyword") keyword: String
    ): AlQuranSearchResponse
}
