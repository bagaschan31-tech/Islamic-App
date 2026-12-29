package com.example.ui.screens.prayer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.location.CityPreset
import com.example.core.location.LocationFetchOutcome
import com.example.core.model.AsrSchool
import com.example.core.model.DailyPrayerSchedule
import com.example.core.model.LocationSource
import com.example.core.model.PrayerCalculationMethod
import com.example.core.model.PrayerNotificationSettings
import com.example.core.model.PrayerTimeSlot
import com.example.core.model.PrayerType
import com.example.core.model.RamadanModePreference
import com.example.core.model.ReminderSoundChoice
import com.example.core.model.SavedLocation
import com.example.core.model.TimeFormatPreference
import com.example.core.model.WorshipItemType
import com.example.data.local.PrayerSettings
import com.example.data.repository.NextPrayerInfo
import com.example.data.repository.RamadanCountdownInfo
import com.example.data.repository.WorshipTrackerRepository
import com.example.notifications.PrayerNotificationScheduleSummary
import com.example.widget.PrayerWidgetProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PrayerTimesUiState(
    val settings: PrayerSettings = PrayerSettings(),
    val schedule: DailyPrayerSchedule? = null,
    val slots: List<PrayerTimeSlot> = emptyList(),
    val imsakHourMinute: Pair<Int, Int>? = null,
    val nextPrayerInfo: NextPrayerInfo? = null,
    val ramadanCountdown: RamadanCountdownInfo? = null,
    val todaySalatCompleted: Map<PrayerType, Boolean> = emptyMap(),
    val currentTimeText: String = "",
    val isLoadingLocation: Boolean = false,
    val isLoadingSchedule: Boolean = false,
    val locationPermissionDenied: Boolean = false,
    val locationErrorMessage: String? = null,
    val scheduleErrorMessage: String? = null,
    val isOnline: Boolean = true,
    val notificationSummary: PrayerNotificationScheduleSummary? = null,
    val testNotificationSentMessage: String? = null
)

class PrayerTimesViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val settingsRepo = container.prayerSettingsRepository
    private val prayerRepo = container.prayerRepository
    private val worshipTrackerRepo = container.worshipTrackerRepository
    private val locationHelper = container.locationHelper
    private val scheduler = container.prayerReminderScheduler

    private val scheduleFlow = MutableStateFlow<DailyPrayerSchedule?>(null)
    private val isLoadingLocationFlow = MutableStateFlow(false)
    private val isLoadingScheduleFlow = MutableStateFlow(false)
    private val permissionDeniedFlow = MutableStateFlow(false)
    private val locationErrorFlow = MutableStateFlow<String?>(null)
    private val scheduleErrorFlow = MutableStateFlow<String?>(null)
    private val notificationSummaryFlow = MutableStateFlow<PrayerNotificationScheduleSummary?>(null)
    private val testNotificationMessageFlow = MutableStateFlow<String?>(null)

    private val todayKey: String get() = WorshipTrackerRepository.localDateKey()

    // Tick every second only while subscribers exist (no timer leaks)
    private val secondTickerFlow = flow {
        while (kotlinx.coroutines.currentCoroutineContext().isActive) {
            emit(System.currentTimeMillis())
            delay(1_000L)
        }
    }

    private data class RequestKey(
        val location: SavedLocation?,
        val method: PrayerCalculationMethod,
        val school: AsrSchool,
        val hijriAdjustment: Int
    )

    private val metaStateFlow = combine(
        isLoadingLocationFlow,
        isLoadingScheduleFlow,
        permissionDeniedFlow,
        locationErrorFlow,
        scheduleErrorFlow
    ) { locLoad, schedLoad, denied, locErr, schedErr ->
        MetaFlags(locLoad, schedLoad, denied, locErr, schedErr)
    }

    private data class MetaFlags(
        val isLoadingLocation: Boolean,
        val isLoadingSchedule: Boolean,
        val permissionDenied: Boolean,
        val locationError: String?,
        val scheduleError: String?
    )

    private val todaySalatChecklistFlow = worshipTrackerRepo
        .observeDailyDetail(todayKey)
        .map { detail ->
            mapOf(
                PrayerType.FAJR to (detail.checklist.firstOrNull { it.itemType == WorshipItemType.SALAT_SUBUH }?.isCompleted == true),
                PrayerType.DHUHR to (detail.checklist.firstOrNull { it.itemType == WorshipItemType.SALAT_ZUHUR }?.isCompleted == true),
                PrayerType.ASR to (detail.checklist.firstOrNull { it.itemType == WorshipItemType.SALAT_ASAR }?.isCompleted == true),
                PrayerType.MAGHRIB to (detail.checklist.firstOrNull { it.itemType == WorshipItemType.SALAT_MAGRIB }?.isCompleted == true),
                PrayerType.ISHA to (detail.checklist.firstOrNull { it.itemType == WorshipItemType.SALAT_ISYA }?.isCompleted == true)
            )
        }

    val uiState: StateFlow<PrayerTimesUiState> = combine(
        combine(settingsRepo.settingsFlow, todaySalatChecklistFlow) { s, checklist -> s to checklist },
        scheduleFlow,
        secondTickerFlow,
        metaStateFlow,
        combine(notificationSummaryFlow, testNotificationMessageFlow) { s, msg -> s to msg }
    ) { (settings, salatMap), schedule, nowMillis, meta, notifPair ->
        val slots = if (schedule != null) {
            prayerRepo.buildSlots(schedule, settings.offsets, nowMillis)
        } else {
            emptyList()
        }
        val imsak = schedule?.let { prayerRepo.computeImsakHourMinute(it, settings.offsets) }
        val nextInfo = prayerRepo.computeNextPrayerInfo(slots, nowMillis)
        val ramadanInfo = schedule?.let {
            prayerRepo.computeRamadanCountdown(it, settings.offsets, settings.ramadanModePreference, nowMillis)
        }
        val clockPattern = if (settings.timeFormat == TimeFormatPreference.H24) {
            "HH:mm:ss"
        } else {
            "hh:mm:ss a"
        }
        val clockText = SimpleDateFormat(clockPattern, Locale.US).format(Date(nowMillis))
        val effectiveNotifSummary = notifPair.first ?: PrayerNotificationScheduleSummary(
            hasPermission = scheduler.hasNotificationPermission(),
            exactAlarmPermitted = scheduler.canScheduleExactAlarms(),
            scheduledCount = 0,
            statusNote = if (settings.notifications.masterEnabled) {
                "Pengingat waktu salat aktif."
            } else {
                "Pengingat waktu salat nonaktif."
            }
        )

        PrayerTimesUiState(
            settings = settings,
            schedule = schedule,
            slots = slots,
            imsakHourMinute = imsak,
            nextPrayerInfo = nextInfo,
            ramadanCountdown = ramadanInfo,
            todaySalatCompleted = salatMap,
            currentTimeText = clockText,
            isLoadingLocation = meta.isLoadingLocation,
            isLoadingSchedule = meta.isLoadingSchedule,
            locationPermissionDenied = meta.permissionDenied,
            locationErrorMessage = meta.locationError,
            scheduleErrorMessage = meta.scheduleError,
            notificationSummary = effectiveNotifSummary,
            testNotificationSentMessage = notifPair.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PrayerTimesUiState()
    )

    init {
        viewModelScope.launch {
            settingsRepo.settingsFlow
                .map {
                    RequestKey(
                        location = it.savedLocation,
                        method = it.calculationMethod,
                        school = it.asrSchool,
                        hijriAdjustment = it.hijriAdjustmentDays
                    )
                }
                .distinctUntilChanged()
                .collectLatest { key ->
                    val loc = key.location
                    if (loc != null) {
                        fetchScheduleInternal(
                            location = loc,
                            method = key.method,
                            school = key.school,
                            hijriAdjustmentDays = key.hijriAdjustment
                        )
                    } else {
                        scheduleFlow.value = null
                    }
                    PrayerWidgetProvider.refreshAllWidgets(getApplication())
                }
        }
    }

    private suspend fun fetchScheduleInternal(
        location: SavedLocation,
        method: PrayerCalculationMethod,
        school: AsrSchool,
        hijriAdjustmentDays: Int
    ) {
        isLoadingScheduleFlow.value = true
        scheduleErrorFlow.value = null
        val result = prayerRepo.loadSchedule(
            location = location,
            method = method,
            school = school,
            hijriAdjustmentDays = hijriAdjustmentDays
        )
        isLoadingScheduleFlow.value = false
        result.onSuccess { schedule ->
            scheduleFlow.value = schedule
            val currentSettings = uiState.value.settings
            val slots = prayerRepo.buildSlots(schedule, currentSettings.offsets)
            val imsak = prayerRepo.computeImsakHourMinute(schedule, currentSettings.offsets)
            if (currentSettings.notifications.masterEnabled) {
                notificationSummaryFlow.value =
                    scheduler.scheduleForTodayOrNext(
                        slots = slots,
                        settings = currentSettings.notifications,
                        imsakTime = imsak
                    )
            }
            PrayerWidgetProvider.refreshAllWidgets(getApplication())
        }.onFailure { err ->
            scheduleErrorFlow.value = err.message ?: "Gagal memuat jadwal salat."
        }
    }

    fun toggleSalatChecklist(type: PrayerType) {
        val currentDone = uiState.value.todaySalatCompleted[type] == true
        val itemType = when (type) {
            PrayerType.FAJR -> WorshipItemType.SALAT_SUBUH
            PrayerType.DHUHR -> WorshipItemType.SALAT_ZUHUR
            PrayerType.ASR -> WorshipItemType.SALAT_ASAR
            PrayerType.MAGHRIB -> WorshipItemType.SALAT_MAGRIB
            PrayerType.ISHA -> WorshipItemType.SALAT_ISYA
        }
        viewModelScope.launch {
            worshipTrackerRepo.setChecklistCompleted(
                dateKey = todayKey,
                itemType = itemType,
                completed = !currentDone
            )
        }
    }

    fun setRamadanModePreference(pref: RamadanModePreference) {
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(ramadanModePreference = pref) }
        }
    }

    fun refreshSchedule() {
        val s = uiState.value.settings
        val loc = s.savedLocation ?: return
        viewModelScope.launch {
            fetchScheduleInternal(loc, s.calculationMethod, s.asrSchool, s.hijriAdjustmentDays)
        }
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
                        "Layanan GPS/Lokasi perangkat tidak aktif. Aktifkan lokasi di pengaturan atau pilih kota secara manual."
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

    fun clearSavedLocation() {
        viewModelScope.launch {
            settingsRepo.clearLocation()
            scheduleFlow.value = null
            val disabledNotif = uiState.value.settings.notifications.copy(masterEnabled = false)
            settingsRepo.updateSettings { it.copy(notifications = disabledNotif) }
            notificationSummaryFlow.value = scheduler.scheduleForTodayOrNext(emptyList(), disabledNotif)
        }
    }

    fun setCalculationMethod(method: PrayerCalculationMethod) {
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(calculationMethod = method) }
        }
    }

    fun setAsrSchool(school: AsrSchool) {
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(asrSchool = school) }
        }
    }

    fun setTimeFormat(format: TimeFormatPreference) {
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(timeFormat = format) }
        }
    }

    fun setHijriAdjustmentDays(days: Int) {
        viewModelScope.launch {
            settingsRepo.updateSettings { it.copy(hijriAdjustmentDays = days.coerceIn(-2, 2)) }
        }
    }

    fun updatePrayerOffset(type: PrayerType, minutes: Int) {
        viewModelScope.launch {
            settingsRepo.updateSettings {
                it.copy(offsets = it.offsets.withOffset(type, minutes))
            }
            rescheduleIfActive()
            PrayerWidgetProvider.refreshAllWidgets(getApplication())
        }
    }

    fun updateNotificationSettings(transform: (PrayerNotificationSettings) -> PrayerNotificationSettings) {
        viewModelScope.launch {
            var updatedNotif: PrayerNotificationSettings? = null
            settingsRepo.updateSettings { current ->
                val next = transform(current.notifications)
                updatedNotif = next
                current.copy(notifications = next)
            }
            val notif = updatedNotif ?: return@launch
            val sched = scheduleFlow.value
            val offsets = uiState.value.settings.offsets
            val slots = if (sched != null) {
                prayerRepo.buildSlots(sched, offsets)
            } else {
                emptyList()
            }
            val imsak = sched?.let { prayerRepo.computeImsakHourMinute(it, offsets) }
            notificationSummaryFlow.value = scheduler.scheduleForTodayOrNext(
                slots = slots,
                settings = notif,
                imsakTime = imsak
            )
        }
    }

    fun setReminderSound(choice: ReminderSoundChoice) {
        updateNotificationSettings { it.copy(soundChoice = choice) }
    }

    fun sendTestNotification() {
        val sent = scheduler.sendTestNotification(uiState.value.settings.notifications.soundChoice)
        testNotificationMessageFlow.value = if (sent) {
            "Notifikasi uji coba dikirim."
        } else {
            "Izin notifikasi belum diberikan."
        }
    }

    fun clearTestNotificationMessage() {
        testNotificationMessageFlow.value = null
    }

    private fun rescheduleIfActive() {
        val currentSettings = uiState.value.settings
        if (!currentSettings.notifications.masterEnabled) return
        val sched = scheduleFlow.value ?: return
        val slots = prayerRepo.buildSlots(sched, currentSettings.offsets)
        val imsak = prayerRepo.computeImsakHourMinute(sched, currentSettings.offsets)
        notificationSummaryFlow.value =
            scheduler.scheduleForTodayOrNext(
                slots = slots,
                settings = currentSettings.notifications,
                imsakTime = imsak
            )
    }
}
