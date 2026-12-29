package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

interface HadithApiService {

    @GET("editions.min.json")
    suspend fun getEditionsMin(): Map<String, HadithBookEditionsDto>

    @GET("editions.json")
    suspend fun getEditionsFull(): Map<String, HadithBookEditionsDto>

    @GET("info.min.json")
    suspend fun getInfoMin(): Map<String, HadithInfoBookDto>

    @GET("info.json")
    suspend fun getInfoFull(): Map<String, HadithInfoBookDto>

    @GET("editions/{edition}/sections/{section}.min.json")
    suspend fun getSectionMin(
        @Path("edition") edition: String,
        @Path("section") section: Int
    ): HadithEditionResponseDto

    @GET("editions/{edition}/sections/{section}.json")
    suspend fun getSectionFull(
        @Path("edition") edition: String,
        @Path("section") section: Int
    ): HadithEditionResponseDto

    @GET("editions/{edition}/{hadithNumber}.min.json")
    suspend fun getSingleHadithMin(
        @Path("edition") edition: String,
        @Path("hadithNumber") hadithNumber: String
    ): HadithEditionResponseDto

    @GET("editions/{edition}/{hadithNumber}.json")
    suspend fun getSingleHadithFull(
        @Path("edition") edition: String,
        @Path("hadithNumber") hadithNumber: String
    ): HadithEditionResponseDto

    @GET("editions/{edition}.min.json")
    suspend fun getFullEditionMin(
        @Path("edition") edition: String
    ): HadithEditionResponseDto
}
