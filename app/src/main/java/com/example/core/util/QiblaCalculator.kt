package com.example.core.util

import com.example.core.model.QiblaCalculationResult
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {

    const val KAABA_LATITUDE = 21.4225
    const val KAABA_LONGITUDE = 39.8262
    private const val EARTH_RADIUS_KM = 6371.0088

    /**
     * Computes great-circle initial bearing (degrees clockwise from True North, [0, 360))
     * and Haversine distance in kilometers from the user's coordinates to the Kaaba.
     */
    fun calculate(latitude: Double, longitude: Double): QiblaCalculationResult {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)
        val lon2 = Math.toRadians(KAABA_LONGITUDE)

        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)

        val initialBearingRad = atan2(y, x)
        val bearingDeg = ((Math.toDegrees(initialBearingRad) + 360.0) % 360.0)

        val dLat = lat2 - lat1
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        val distanceKm = EARTH_RADIUS_KM * c

        return QiblaCalculationResult(
            qiblaBearingDegrees = bearingDeg,
            distanceToKaabaKm = distanceKm,
            cardinalDirection = cardinalDirectionIndonesian(bearingDeg)
        )
    }

    /**
     * Shortest signed angular delta in [-180, +180] from current device heading to target bearing.
     * Positive means turn right (clockwise), negative means turn left (counter-clockwise).
     */
    fun signedAngleDelta(currentAzimuth: Double, targetBearing: Double): Double {
        return ((targetBearing - currentAzimuth + 540.0) % 360.0) - 180.0
    }

    fun cardinalDirectionIndonesian(degrees: Double): String {
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        val directions = listOf(
            "Utara (U)",
            "Timur Laut (TL)",
            "Timur (T)",
            "Tenggara (TG)",
            "Selatan (S)",
            "Barat Daya (BD)",
            "Barat (B)",
            "Barat Laut (BL)"
        )
        val index = ((normalized / 45.0).roundToInt()) % 8
        return directions[index]
    }
}
