package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AlAdhanApiService {
    @GET("v1/timings/{date}")
    suspend fun getTimings(
        @Path("date") dateDdMmYyyy: String,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int,
        @Query("school") school: Int,
        @Query("adjustment") hijriAdjustment: Int
    ): AlAdhanTimingsResponse

    @GET("v1/gToHCalendar/{month}/{year}")
    suspend fun getGregorianToHijriCalendar(
        @Path("month") month: Int,
        @Path("year") year: Int,
        @Query("adjustment") hijriAdjustment: Int = 0
    ): AlAdhanCalendarResponse
}

@JsonClass(generateAdapter = true)
data class AlAdhanCalendarResponse(
    @param:Json(name = "code") val code: Int = 0,
    @param:Json(name = "status") val status: String = "",
    @param:Json(name = "data") val data: List<AlAdhanDateDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimingsResponse(
    @param:Json(name = "code") val code: Int = 0,
    @param:Json(name = "status") val status: String = "",
    @param:Json(name = "data") val data: AlAdhanTimingsData? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimingsData(
    @param:Json(name = "timings") val timings: AlAdhanTimingsMap? = null,
    @param:Json(name = "date") val date: AlAdhanDateDto? = null,
    @param:Json(name = "meta") val meta: AlAdhanMetaDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimingsMap(
    @param:Json(name = "Imsak") val imsak: String = "",
    @param:Json(name = "Fajr") val fajr: String = "",
    @param:Json(name = "Sunrise") val sunrise: String = "",
    @param:Json(name = "Dhuhr") val dhuhr: String = "",
    @param:Json(name = "Asr") val asr: String = "",
    @param:Json(name = "Maghrib") val maghrib: String = "",
    @param:Json(name = "Isha") val isha: String = ""
)

@JsonClass(generateAdapter = true)
data class AlAdhanDateDto(
    @param:Json(name = "readable") val readable: String = "",
    @param:Json(name = "hijri") val hijri: AlAdhanHijriDto? = null,
    @param:Json(name = "gregorian") val gregorian: AlAdhanGregorianDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijriDto(
    @param:Json(name = "date") val date: String = "",
    @param:Json(name = "day") val day: String = "",
    @param:Json(name = "year") val year: String = "",
    @param:Json(name = "month") val month: AlAdhanMonthDto? = null,
    @param:Json(name = "weekday") val weekday: AlAdhanWeekdayDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanGregorianDto(
    @param:Json(name = "date") val date: String = "",
    @param:Json(name = "day") val day: String = "",
    @param:Json(name = "year") val year: String = "",
    @param:Json(name = "month") val month: AlAdhanMonthDto? = null,
    @param:Json(name = "weekday") val weekday: AlAdhanWeekdayDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanMonthDto(
    @param:Json(name = "number") val number: Int = 1,
    @param:Json(name = "en") val en: String = "",
    @param:Json(name = "ar") val ar: String? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanWeekdayDto(
    @param:Json(name = "en") val en: String = "",
    @param:Json(name = "ar") val ar: String? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanMetaDto(
    @param:Json(name = "latitude") val latitude: Double = 0.0,
    @param:Json(name = "longitude") val longitude: Double = 0.0,
    @param:Json(name = "timezone") val timezone: String = "",
    @param:Json(name = "method") val method: AlAdhanMethodMetaDto? = null,
    @param:Json(name = "school") val school: String = ""
)

@JsonClass(generateAdapter = true)
data class AlAdhanMethodMetaDto(
    @param:Json(name = "id") val id: Int = 20,
    @param:Json(name = "name") val name: String = ""
)
