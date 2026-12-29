package com.example.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.core.model.LocationSource
import com.example.core.model.SavedLocation
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class CityPreset(
    val cityName: String,
    val regionName: String,
    val latitude: Double,
    val longitude: Double
)

sealed interface LocationFetchOutcome {
    data class Success(val location: SavedLocation) : LocationFetchOutcome
    data object PermissionMissing : LocationFetchOutcome
    data object ProviderUnavailable : LocationFetchOutcome
    data class Error(val message: String) : LocationFetchOutcome
}

class LocationHelper(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): LocationFetchOutcome {
        if (!hasLocationPermission()) return LocationFetchOutcome.PermissionMissing

        val locationManager = context.getSystemService(LocationManager::class.java)
            ?: return LocationFetchOutcome.ProviderUnavailable

        val bestLastKnown = getBestLastKnownLocation(locationManager)
        if (bestLastKnown != null && (System.currentTimeMillis() - bestLastKnown.time) < 5 * 60_000L) {
            return LocationFetchOutcome.Success(toSavedLocation(bestLastKnown))
        }

        val freshLocation = withTimeoutOrNull(8_000L) {
            requestSingleLocationUpdate(locationManager)
        } ?: bestLastKnown

        return if (freshLocation != null) {
            LocationFetchOutcome.Success(toSavedLocation(freshLocation))
        } else {
            val anyEnabled = runCatching {
                locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(false)
            if (!anyEnabled) {
                LocationFetchOutcome.ProviderUnavailable
            } else {
                LocationFetchOutcome.Error(
                    "Koordinat lokasi belum diterima tepat waktu. Anda dapat mencoba lagi atau memilih kota secara manual."
                )
            }
        }
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): Pair<String, String> =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) {
                return@withContext Pair("", "")
            }
            val geocoder = Geocoder(context, Locale.forLanguageTag("id-ID"))
            val address: Address? = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
            }.getOrNull()

            if (address == null) {
                Pair("", "")
            } else {
                val city = address.locality
                    ?: address.subAdminArea
                    ?: address.adminArea
                    ?: ""
                val region = address.adminArea
                    ?.takeIf { it != city }
                    ?: address.countryName
                    ?: ""
                Pair(city, region)
            }
        }

    private suspend fun toSavedLocation(location: Location): SavedLocation {
        val (city, region) = reverseGeocode(location.latitude, location.longitude)
        return SavedLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            cityName = city,
            regionName = region,
            source = LocationSource.GPS,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(locationManager: LocationManager): Location? {
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        return providers.mapNotNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocationUpdate(locationManager: LocationManager): Location? {
        val candidateProvider = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return null
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return suspendCancellableCoroutine { cont ->
                val cancellation = CancellationSignal()
                cont.invokeOnCancellation { cancellation.cancel() }
                runCatching {
                    locationManager.getCurrentLocation(
                        candidateProvider,
                        cancellation,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }

        return suspendCancellableCoroutine { cont ->
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    locationManager.removeUpdates(this)
                    if (cont.isActive) cont.resume(location)
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }
            cont.invokeOnCancellation {
                runCatching { locationManager.removeUpdates(listener) }
            }
            runCatching {
                @Suppress("DEPRECATION")
                locationManager.requestSingleUpdate(candidateProvider, listener, Looper.getMainLooper())
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    companion object {
        val referenceCities: List<CityPreset> = listOf(
            CityPreset("Jakarta Pusat", "DKI Jakarta, Indonesia", -6.1754, 106.8272),
            CityPreset("Bandung", "Jawa Barat, Indonesia", -6.9175, 107.6191),
            CityPreset("Surabaya", "Jawa Timur, Indonesia", -7.2575, 112.7521),
            CityPreset("Yogyakarta", "DI Yogyakarta, Indonesia", -7.7956, 110.3695),
            CityPreset("Semarang", "Jawa Tengah, Indonesia", -6.9667, 110.4167),
            CityPreset("Medan", "Sumatera Utara, Indonesia", 3.5952, 98.6722),
            CityPreset("Banda Aceh", "Aceh, Indonesia", 5.5483, 95.3238),
            CityPreset("Padang", "Sumatera Barat, Indonesia", -0.9471, 100.4172),
            CityPreset("Palembang", "Sumatera Selatan, Indonesia", -2.9761, 104.7754),
            CityPreset("Makassar", "Sulawesi Selatan, Indonesia", -5.1477, 119.4327),
            CityPreset("Balikpapan", "Kalimantan Timur, Indonesia", -1.2379, 116.8529),
            CityPreset("Denpasar", "Bali, Indonesia", -8.6705, 115.2126),
            CityPreset("Makkah", "Arab Saudi", 21.3891, 39.8579),
            CityPreset("Madinah", "Arab Saudi", 24.5247, 39.5692),
            CityPreset("Kuala Lumpur", "Malaysia", 3.1390, 101.6869),
            CityPreset("Singapura", "Singapura", 1.3521, 103.8198)
        )
    }
}
