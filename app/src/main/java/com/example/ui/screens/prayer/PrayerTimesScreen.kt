package com.example.ui.screens.prayer

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.GlassBottomSheet
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.location.CityPreset
import com.example.core.model.AsrSchool
import com.example.core.model.PrayerCalculationMethod
import com.example.core.model.PrayerDataSource
import com.example.core.model.PrayerNotificationSettings
import com.example.core.model.PrayerSlotStatus
import com.example.core.model.PrayerTimeSlot
import com.example.core.model.PrayerType
import com.example.core.model.RamadanModePreference
import com.example.core.model.ReminderSoundChoice
import com.example.core.model.TimeFormatPreference
import com.example.core.util.DateTimeHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PrayerTimesScreen(
    isOnline: Boolean,
    onOpenQibla: () -> Unit,
    onBack: () -> Unit,
    onOpenIslamicCalendar: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: PrayerTimesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.fetchDeviceLocation()
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateNotificationSettings { it.copy(masterEnabled = granted) }
    }

    BackHandler(onBack = onBack)

    PrayerTimesContent(
        state = state.copy(isOnline = isOnline),
        onBack = onBack,
        onOpenQibla = onOpenQibla,
        onOpenIslamicCalendar = onOpenIslamicCalendar,
        onRequestLocationPermission = {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        },
        onRefreshSchedule = viewModel::refreshSchedule,
        onSelectCityPreset = viewModel::selectCityPreset,
        onSaveManualCoordinates = viewModel::saveManualCoordinates,
        onClearSavedLocation = viewModel::clearSavedLocation,
        onSelectMethod = viewModel::setCalculationMethod,
        onSelectSchool = viewModel::setAsrSchool,
        onSelectTimeFormat = viewModel::setTimeFormat,
        onSelectHijriAdjustment = viewModel::setHijriAdjustmentDays,
        onSelectRamadanMode = viewModel::setRamadanModePreference,
        onUpdatePrayerOffset = viewModel::updatePrayerOffset,
        onToggleSalatChecklist = viewModel::toggleSalatChecklist,
        onToggleMasterNotification = { enable ->
            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                state.notificationSummary?.hasPermission != true
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.updateNotificationSettings { it.copy(masterEnabled = enable) }
            }
        },
        onUpdateNotificationSettings = viewModel::updateNotificationSettings,
        onSelectReminderSound = viewModel::setReminderSound,
        onSendTestNotification = viewModel::sendTestNotification,
        modifier = modifier
    )
}

@Composable
fun PrayerTimesContent(
    state: PrayerTimesUiState,
    onBack: () -> Unit,
    onOpenQibla: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRefreshSchedule: () -> Unit,
    onSelectCityPreset: (CityPreset) -> Unit,
    onSaveManualCoordinates: (String, Double, Double) -> Unit,
    onClearSavedLocation: () -> Unit,
    onSelectMethod: (PrayerCalculationMethod) -> Unit,
    onSelectSchool: (AsrSchool) -> Unit,
    onSelectTimeFormat: (TimeFormatPreference) -> Unit,
    onSelectHijriAdjustment: (Int) -> Unit,
    onUpdatePrayerOffset: (PrayerType, Int) -> Unit,
    onToggleMasterNotification: (Boolean) -> Unit,
    onUpdateNotificationSettings: ((PrayerNotificationSettings) -> PrayerNotificationSettings) -> Unit,
    onSelectReminderSound: (ReminderSoundChoice) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenIslamicCalendar: () -> Unit = {},
    onSelectRamadanMode: (RamadanModePreference) -> Unit = {},
    onToggleSalatChecklist: (PrayerType) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showLocationSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val savedLocation = state.settings.savedLocation
    val schedule = state.schedule

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("screen_prayer_times"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("prayer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.prayer_screen_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.prayer_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showLocationSheet = true },
                        modifier = Modifier.testTag("prayer_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditLocationAlt,
                            contentDescription = "Ubah Lokasi"
                        )
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("prayer_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Pengaturan Perhitungan"
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("prayer_times_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (savedLocation == null) {
                    item {
                        LocationSetupCard(
                            permissionDenied = state.locationPermissionDenied,
                            errorMessage = state.locationErrorMessage,
                            isLoading = state.isLoadingLocation,
                            onUseCurrentLocation = onRequestLocationPermission,
                            onOpenManualPicker = { showLocationSheet = true }
                        )
                    }
                    item {
                        HijriCalendarCard(
                            hijriAdjustmentDays = state.settings.hijriAdjustmentDays,
                            schedule = null,
                            onAdjustDays = onSelectHijriAdjustment,
                            onOpenIslamicCalendar = onOpenIslamicCalendar
                        )
                    }
                } else {
                    // Location & Source strip
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = savedLocation.displayLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.testTag("prayer_location_label")
                                            )
                                            Text(
                                                text = "${savedLocation.source.label} • ${
                                                    String.format(
                                                        Locale.US,
                                                        "%.4f, %.4f",
                                                        savedLocation.latitude,
                                                        savedLocation.longitude
                                                    )
                                                }",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = onRequestLocationPermission,
                                            modifier = Modifier.testTag("prayer_refresh_gps_button")
                                        ) {
                                            if (state.isLoadingLocation) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.MyLocation,
                                                    contentDescription = stringResource(R.string.prayer_refresh_location)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = onRefreshSchedule,
                                            modifier = Modifier.testTag("prayer_refresh_schedule_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Refresh,
                                                contentDescription = "Muat Ulang Jadwal"
                                            )
                                        }
                                    }
                                }

                                if (schedule != null) {
                                    val sourceText = when {
                                        schedule.isFromPreviousDateCache ->
                                            stringResource(
                                                R.string.prayer_offline_stale_notice,
                                                schedule.dateKey,
                                                schedule.locationLabel
                                            )
                                        schedule.source == PrayerDataSource.ALADHAN_CACHE ->
                                            stringResource(
                                                R.string.prayer_offline_cached_notice,
                                                schedule.gregorianDateLabel,
                                                schedule.locationLabel
                                            )
                                        schedule.source == PrayerDataSource.LOCAL_ASTRONOMICAL ->
                                            "Mode offline — dihitung dengan kalkulator astronomis lokal (${schedule.methodName})."
                                        else ->
                                            "Sumber: AlAdhan API (${state.settings.calculationMethod.shortLabel} • ${state.settings.asrSchool.label})"
                                    }
                                    LiquidGlassPill(
                                        text = sourceText,
                                        containerColor = if (schedule.source == PrayerDataSource.ALADHAN_LIVE) {
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                                        },
                                        contentColor = if (schedule.source == PrayerDataSource.ALADHAN_LIVE) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        }
                                    )
                                }

                                if (state.locationErrorMessage != null) {
                                    Text(
                                        text = state.locationErrorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    // Next Prayer + Countdown Hero Card
                    item {
                        NextPrayerHeroCard(
                            state = state,
                            onOpenQibla = onOpenQibla
                        )
                    }

                    // Ramadan Mode Card (active automatically in Ramadan or when enabled manually)
                    if (state.ramadanCountdown != null) {
                        item {
                            RamadanModeHeroCard(
                                info = state.ramadanCountdown,
                                timeFormat = state.settings.timeFormat
                            )
                        }
                    }

                    // Hijri & Gregorian Calendar Card
                    item {
                        HijriCalendarCard(
                            hijriAdjustmentDays = state.settings.hijriAdjustmentDays,
                            schedule = schedule,
                            onAdjustDays = onSelectHijriAdjustment,
                            onOpenIslamicCalendar = onOpenIslamicCalendar
                        )
                    }

                    // 5 Prayer Times List Card
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prayer_schedule_list_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Jadwal Salat Hari Ini",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = state.settings.timeFormat.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                if (state.imsakHourMinute != null) {
                                    val (ih, im) = state.imsakHourMinute
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f))
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                            .testTag("prayer_row_imsak"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.NightsStay,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = stringResource(R.string.prayer_imsak_label),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Batas persiapan sahur (10 mnt sebelum Subuh)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = formatHourMinute(ih, im, state.settings.timeFormat),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.testTag("prayer_time_imsak")
                                        )
                                    }
                                }

                                if (state.isLoadingSchedule && state.slots.isEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Memuat jadwal salat…",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                } else {
                                    state.slots.forEach { slot ->
                                        PrayerTimeRow(
                                            slot = slot,
                                            offsetMinutes = state.settings.offsets.offsetFor(slot.type),
                                            timeFormat = state.settings.timeFormat,
                                            isCompletedInTracker = state.todaySalatCompleted[slot.type] == true,
                                            onToggleChecklist = { onToggleSalatChecklist(slot.type) }
                                        )
                                    }
                                }

                                if (schedule != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                            )
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.WbSunny,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Terbit (Syuruq)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = formatHhMmString(schedule.sunriseBase, state.settings.timeFormat),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.prayer_method_disclaimer),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Prayer Notifications Card
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prayer_notifications_card"),
                            onClick = { showNotificationsSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (state.settings.notifications.masterEnabled) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (state.settings.notifications.masterEnabled) {
                                                Icons.Outlined.NotificationsActive
                                            } else {
                                                Icons.Outlined.NotificationsOff
                                            },
                                            contentDescription = null,
                                            tint = if (state.settings.notifications.masterEnabled) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Pengingat Waktu Salat",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = state.notificationSummary?.statusNote
                                                ?: "Ketuk untuk mengatur pengingat 5 waktu salat.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = state.settings.notifications.masterEnabled,
                                    onCheckedChange = onToggleMasterNotification,
                                    modifier = Modifier.testTag("prayer_master_notif_switch")
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (showLocationSheet) {
        ManualLocationBottomSheet(
            onDismiss = { showLocationSheet = false },
            onRequestDeviceLocation = onRequestLocationPermission,
            onSelectPreset = onSelectCityPreset,
            onSaveCustomCoordinates = onSaveManualCoordinates
        )
    }

    if (showSettingsSheet) {
        PrayerCalculationSettingsSheet(
            state = state,
            onDismiss = { showSettingsSheet = false },
            onSelectMethod = onSelectMethod,
            onSelectSchool = onSelectSchool,
            onSelectTimeFormat = onSelectTimeFormat,
            onSelectHijriAdjustment = onSelectHijriAdjustment,
            onSelectRamadanMode = onSelectRamadanMode,
            onUpdatePrayerOffset = onUpdatePrayerOffset,
            onClearSavedLocation = onClearSavedLocation
        )
    }

    if (showNotificationsSheet) {
        PrayerNotificationsBottomSheet(
            state = state,
            onDismiss = { showNotificationsSheet = false },
            onToggleMaster = onToggleMasterNotification,
            onUpdateSettings = onUpdateNotificationSettings,
            onSelectSound = onSelectReminderSound,
            onSendTest = onSendTestNotification
        )
    }
}

@Composable
private fun LocationSetupCard(
    permissionDenied: Boolean,
    errorMessage: String?,
    isLoading: Boolean,
    onUseCurrentLocation: () -> Unit,
    onOpenManualPicker: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_location_setup_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LiquidGlassPill(
                text = "Privasi & Akurasi Lokasi",
                icon = Icons.Outlined.LocationOn
            )
            Text(
                text = stringResource(R.string.prayer_location_needed_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (permissionDenied) {
                    stringResource(R.string.prayer_permission_denied_desc)
                } else {
                    stringResource(R.string.prayer_location_needed_desc)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onUseCurrentLocation,
                    enabled = !isLoading,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("prayer_use_location_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(stringResource(R.string.prayer_allow_location))
                    }
                }
                OutlinedButton(
                    onClick = onOpenManualPicker,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("prayer_manual_location_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.prayer_manual_location))
                }
            }
        }
    }
}

@Composable
private fun NextPrayerHeroCard(
    state: PrayerTimesUiState,
    onOpenQibla: () -> Unit
) {
    val nextInfo = state.nextPrayerInfo
    val timeFormat = state.settings.timeFormat

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_next_hero_card"),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    text = stringResource(R.string.prayer_next_label),
                    icon = Icons.Outlined.AccessTime
                )
                Text(
                    text = state.currentTimeText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("prayer_current_clock")
                )
            }

            if (nextInfo != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${nextInfo.nextPrayer.displayName}${if (nextInfo.isTomorrow) " (Besok)" else ""}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("prayer_next_name")
                        )
                        Text(
                            text = "Pukul ${formatHourMinute(nextInfo.nextTimeHour, nextInfo.nextTimeMinute, timeFormat)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Menuju Waktu",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = formatCountdown(nextInfo.countdownMillis),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("prayer_countdown_text")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeLabel = nextInfo.activeOrCurrentPrayer?.let {
                        "Waktu berlangsung: ${it.displayName}"
                    } ?: "Menjelang Subuh"
                    Text(
                        text = activeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    TextButton(
                        onClick = onOpenQibla,
                        modifier = Modifier.testTag("prayer_open_qibla_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kompas Kiblat")
                    }
                }
            } else {
                Text(
                    text = "Menunggu jadwal salat…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun RamadanModeHeroCard(
    info: com.example.data.repository.RamadanCountdownInfo,
    timeFormat: TimeFormatPreference
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_ramadan_card"),
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.58f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    text = stringResource(R.string.prayer_ramadan_mode),
                    icon = Icons.Outlined.NightsStay
                )
                Text(
                    text = formatCountdown(info.countdownMillis),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.testTag("prayer_ramadan_countdown")
                )
            }
            Text(
                text = "${info.targetLabel}: Pukul ${formatHourMinute(info.targetTimeHour, info.targetTimeMinute, timeFormat)}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Imsak: ${formatHourMinute(info.imsakHour, info.imsakMinute, timeFormat)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Berbuka: ${formatHourMinute(info.maghribHour, info.maghribMinute, timeFormat)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HijriCalendarCard(
    hijriAdjustmentDays: Int,
    schedule: com.example.core.model.DailyPrayerSchedule?,
    onAdjustDays: (Int) -> Unit,
    onOpenIslamicCalendar: () -> Unit = {}
) {
    val banner = remember(schedule?.hijriDateLabel, hijriAdjustmentDays) {
        DateTimeHelper.currentDateBannerInfo(hijriAdjustmentDays = hijriAdjustmentDays)
    }
    val hijriLabel = schedule?.hijriDateLabel ?: banner.hijriDate
    val gregorianLabel = schedule?.gregorianDateLabel ?: banner.gregorianDate
    val hijriMonth = schedule?.hijriMonthName ?: banner.hijriMonthName

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_hijri_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    text = "Kalender Hijriah • $hijriMonth",
                    icon = Icons.Outlined.CalendarToday
                )
                TextButton(
                    onClick = onOpenIslamicCalendar,
                    modifier = Modifier.testTag("prayer_open_calendar_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Kalender & Puasa")
                }
            }
            Text(
                text = hijriLabel,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("prayer_hijri_date_text")
            )
            Text(
                text = gregorianLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Koreksi Hijriah:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(-2, -1, 0, 1, 2).forEach { delta ->
                    FilterChip(
                        selected = hijriAdjustmentDays == delta,
                        onClick = { onAdjustDays(delta) },
                        label = { Text(if (delta > 0) "+$delta" else "$delta") },
                        modifier = Modifier.testTag("hijri_adjust_$delta")
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(top = 2.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.prayer_hijri_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PrayerTimeRow(
    slot: PrayerTimeSlot,
    offsetMinutes: Int,
    timeFormat: TimeFormatPreference,
    isCompletedInTracker: Boolean = false,
    onToggleChecklist: () -> Unit = {}
) {
    val isHighlighted = slot.status == PrayerSlotStatus.NEXT ||
        slot.status == PrayerSlotStatus.CURRENT_OR_ACTIVE

    val bgColor = when (slot.status) {
        PrayerSlotStatus.NEXT -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        PrayerSlotStatus.CURRENT_OR_ACTIVE -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.58f)
        PrayerSlotStatus.PASSED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        PrayerSlotStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    }

    val statusText = when (slot.status) {
        PrayerSlotStatus.NEXT -> "Berikutnya"
        PrayerSlotStatus.CURRENT_OR_ACTIVE -> "Sedang Berlangsung"
        PrayerSlotStatus.PASSED -> "Sudah Lewat"
        PrayerSlotStatus.UPCOMING -> "Akan Datang"
    }

    val borderMod = if (slot.status == PrayerSlotStatus.NEXT) {
        Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            shape = RoundedCornerShape(16.dp)
        )
    } else {
        Modifier
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .then(borderMod)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("prayer_row_${slot.type.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onToggleChecklist,
            modifier = Modifier.testTag("prayer_check_${slot.type.id}")
        ) {
            Icon(
                imageVector = if (isCompletedInTracker) {
                    Icons.Filled.CheckCircle
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = if (isCompletedInTracker) {
                    "${slot.type.displayName} sudah ditunaikan"
                } else {
                    "Tandai ${slot.type.displayName} sudah ditunaikan"
                },
                tint = if (isCompletedInTracker) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = slot.type.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = slot.type.arabicName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val offsetNote = if (offsetMinutes != 0) {
                val sign = if (offsetMinutes > 0) "+" else ""
                " • Koreksi $sign$offsetMinutes mnt"
            } else {
                ""
            }
            Text(
                text = "$statusText$offsetNote",
                style = MaterialTheme.typography.bodySmall,
                color = if (slot.status == PrayerSlotStatus.NEXT) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        Text(
            text = formatHourMinute(slot.hour, slot.minute, timeFormat),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold,
            color = if (slot.status == PrayerSlotStatus.PASSED) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.testTag("prayer_time_${slot.type.id}")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PrayerCalculationSettingsSheet(
    state: PrayerTimesUiState,
    onDismiss: () -> Unit,
    onSelectMethod: (PrayerCalculationMethod) -> Unit,
    onSelectSchool: (AsrSchool) -> Unit,
    onSelectTimeFormat: (TimeFormatPreference) -> Unit,
    onSelectHijriAdjustment: (Int) -> Unit,
    onSelectRamadanMode: (RamadanModePreference) -> Unit,
    onUpdatePrayerOffset: (PrayerType, Int) -> Unit,
    onClearSavedLocation: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Pengaturan Jadwal Salat",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Metode Perhitungan",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PrayerCalculationMethod.entries.forEach { method ->
                    FilterChip(
                        selected = state.settings.calculationMethod == method,
                        onClick = { onSelectMethod(method) },
                        label = { Text(method.shortLabel) },
                        modifier = Modifier.testTag("method_chip_${method.alAdhanId}")
                    )
                }
            }
            Text(
                text = state.settings.calculationMethod.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Mazhab Waktu Asar",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AsrSchool.entries.forEach { school ->
                    FilterChip(
                        selected = state.settings.asrSchool == school,
                        onClick = { onSelectSchool(school) },
                        label = { Text(school.label) },
                        modifier = Modifier.testTag("school_chip_${school.alAdhanId}")
                    )
                }
            }
            Text(
                text = state.settings.asrSchool.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Format Jam",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeFormatPreference.entries.forEach { fmt ->
                    FilterChip(
                        selected = state.settings.timeFormat == fmt,
                        onClick = { onSelectTimeFormat(fmt) },
                        label = { Text(fmt.label) },
                        modifier = Modifier.testTag("time_format_${fmt.name}")
                    )
                }
            }

            Text(
                text = "Koreksi Tanggal Hijriah",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(-2, -1, 0, 1, 2).forEach { delta ->
                    FilterChip(
                        selected = state.settings.hijriAdjustmentDays == delta,
                        onClick = { onSelectHijriAdjustment(delta) },
                        label = { Text(if (delta > 0) "+$delta hari" else "$delta hari") }
                    )
                }
            }

            Text(
                text = stringResource(R.string.prayer_ramadan_mode),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RamadanModePreference.entries.forEach { pref ->
                    FilterChip(
                        selected = state.settings.ramadanModePreference == pref,
                        onClick = { onSelectRamadanMode(pref) },
                        label = { Text(pref.label) },
                        modifier = Modifier.testTag("ramadan_mode_${pref.name}")
                    )
                }
            }

            Text(
                text = "Koreksi Menit Tiap Waktu Salat (-30 s/d +30 menit)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            PrayerType.entries.forEach { type ->
                val currentOffset = state.settings.offsets.offsetFor(type)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = type.displayName,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        val sign = if (currentOffset > 0) "+" else ""
                        Text(
                            text = "$sign$currentOffset menit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = currentOffset.toFloat(),
                        onValueChange = { onUpdatePrayerOffset(type, it.roundToInt()) },
                        valueRange = -30f..30f,
                        steps = 59,
                        modifier = Modifier.testTag("offset_slider_${type.id}")
                    )
                }
            }

            if (state.settings.savedLocation != null) {
                OutlinedButton(
                    onClick = {
                        onClearSavedLocation()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("clear_location_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hapus Lokasi Tersimpan")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PrayerNotificationsBottomSheet(
    state: PrayerTimesUiState,
    onDismiss: () -> Unit,
    onToggleMaster: (Boolean) -> Unit,
    onUpdateSettings: ((PrayerNotificationSettings) -> PrayerNotificationSettings) -> Unit,
    onSelectSound: (ReminderSoundChoice) -> Unit,
    onSendTest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val notif = state.settings.notifications

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Notifikasi Waktu Salat",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aktifkan Pengingat Salat",
                    style = MaterialTheme.typography.titleMedium
                )
                Switch(
                    checked = notif.masterEnabled,
                    onCheckedChange = onToggleMaster
                )
            }

            if (state.notificationSummary != null) {
                Text(
                    text = state.notificationSummary.statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "Pilih Waktu Salat & Imsak",
                style = MaterialTheme.typography.titleSmall
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Imsak (Persiapan Sahur)",
                    style = MaterialTheme.typography.bodyMedium
                )
                Switch(
                    checked = notif.imsakEnabled,
                    enabled = notif.masterEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(imsakEnabled = checked) }
                    },
                    modifier = Modifier.testTag("notif_switch_imsak")
                )
            }
            PrayerType.entries.forEach { type ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${type.displayName} (${type.arabicName})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = notif.isEnabledFor(type),
                        enabled = notif.masterEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.togglePrayer(type, checked) }
                        },
                        modifier = Modifier.testTag("notif_switch_${type.id}")
                    )
                }
            }

            Text(
                text = "Waktu Pengingat Sebelum Azan",
                style = MaterialTheme.typography.titleSmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 5, 10, 15).forEach { mins ->
                    FilterChip(
                        selected = notif.minutesBefore == mins,
                        onClick = { onUpdateSettings { it.copy(minutesBefore = mins) } },
                        label = { Text(if (mins == 0) "Tepat Waktu" else "$mins mnt") },
                        modifier = Modifier.testTag("notif_lead_$mins")
                    )
                }
            }

            Text(
                text = "Pilihan Suara Notifikasi",
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReminderSoundChoice.entries.forEach { sound ->
                    FilterChip(
                        selected = notif.soundChoice == sound,
                        onClick = { onSelectSound(sound) },
                        label = { Text(sound.label) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.prayer_notification_honest_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onSendTest,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("send_test_notification_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Kirim Notifikasi Uji Coba")
            }

            if (state.testNotificationSentMessage != null) {
                Text(
                    text = state.testNotificationSentMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

fun formatHourMinute(
    hour: Int,
    minute: Int,
    format: TimeFormatPreference
): String {
    return if (format == TimeFormatPreference.H24) {
        String.format(Locale.US, "%02d:%02d", hour, minute)
    } else {
        val amPm = if (hour < 12) "AM" else "PM"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        String.format(Locale.US, "%02d:%02d %s", h12, minute, amPm)
    }
}

private fun formatHhMmString(hhMm: String, format: TimeFormatPreference): String {
    val parts = hhMm.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return formatHourMinute(h, m, format)
}

fun formatCountdown(millis: Long): String {
    val totalSec = (millis / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}
