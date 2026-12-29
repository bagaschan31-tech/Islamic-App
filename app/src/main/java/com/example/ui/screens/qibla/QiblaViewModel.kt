package com.example.ui.screens.qibla

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.location.CityPreset
import com.example.core.location.LocationFetchOutcome
import com.example.core.model.LocationSource
import com.example.core.model.QiblaCalculationResult
import com.example.core.model.QiblaCompassReading
import com.example.core.model.SavedLocation
import com.example.core.util.QiblaCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QiblaUiState(
    val savedLocation: SavedLocation? = null,
    val calculation: QiblaCalculationResult? = null,
    val compassReading: QiblaCompassReading = QiblaCompassReading(),
    val isLoadingLocation: Boolean = false,
    val permissionDenied: Boolean = false,
    val locationError: String? = null
)

class QiblaViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val settingsRepo = container.prayerSettingsRepository
    private val locationHelper = container.locationHelper
    private val sensorManager = container.qiblaSensorManager

    private val isLoadingLocationFlow = MutableStateFlow(false)
    private val permissionDeniedFlow = MutableStateFlow(false)
    private val locationErrorFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<QiblaUiState> = combine(
        settingsRepo.settingsFlow,
        sensorManager.reading,
        isLoadingLocationFlow,
        permissionDeniedFlow,
        locationErrorFlow
    ) { settings, reading, loadingLoc, denied, locErr ->
        val loc = settings.savedLocation
        val calc = loc?.let { QiblaCalculator.calculate(it.latitude, it.longitude) }
        QiblaUiState(
            savedLocation = loc,
            calculation = calc,
            compassReading = reading,
            isLoadingLocation = loadingLoc,
            permissionDenied = denied,
            locationError = locErr
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = QiblaUiState()
    )

    fun activateCompass() {
        sensorManager.start()
    }

    fun deactivateCompass() {
        sensorManager.stop()
    }

    fun fetchDeviceLocation() {
        viewModelScope.launch {
            isLoadingLocationFlow.value = true
            locationErrorFlow.value = null
            permissionDeniedFlow.value = false
            when (val outcome = locationHelper.fetchCurrentLocation()) {
                is LocationFetchOutcome.Success -> {
                    settingsRepo.saveLocation(outcome.location)
                }
                LocationFetchOutcome.PermissionMissing -> {
                    permissionDeniedFlow.value = true
                }
                LocationFetchOutcome.ProviderUnavailable -> {
                    locationErrorFlow.value =
                        "GPS/Lokasi perangkat belum aktif. Pilih lokasi manual atau aktifkan GPS."
                }
                is LocationFetchOutcome.Error -> {
                    locationErrorFlow.value = outcome.message
                }
            }
            isLoadingLocationFlow.value = false
        }
    }

    fun onLocationPermissionDenied() {
        permissionDeniedFlow.value = true
        isLoadingLocationFlow.value = false
    }

    fun selectCityPreset(preset: CityPreset) {
        viewModelScope.launch {
            permissionDeniedFlow.value = false
            locationErrorFlow.value = null
            settingsRepo.saveLocation(
                SavedLocation(
                    latitude = preset.latitude,
                    longitude = preset.longitude,
                    cityName = preset.cityName,
                    regionName = preset.regionName,
                    source = LocationSource.MANUAL,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun saveManualCoordinates(cityName: String, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            permissionDeniedFlow.value = false
            locationErrorFlow.value = null
            val (geocodedCity, geocodedRegion) = if (cityName.isBlank()) {
                locationHelper.reverseGeocode(latitude, longitude)
            } else {
                cityName.trim() to "Lokasi Manual"
            }
            settingsRepo.saveLocation(
                SavedLocation(
                    latitude = latitude,
                    longitude = longitude,
                    cityName = geocodedCity.ifBlank { cityName.trim() },
                    regionName = geocodedRegion,
                    source = LocationSource.MANUAL,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.stop()
    }
}
