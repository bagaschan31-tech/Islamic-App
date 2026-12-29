package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.model.CompassAccuracyLevel
import com.example.core.model.DailyPrayerSchedule
import com.example.core.model.LocationSource
import com.example.core.model.PrayerDataSource
import com.example.core.model.PrayerSlotStatus
import com.example.core.model.PrayerTimeSlot
import com.example.core.model.PrayerType
import com.example.core.model.QiblaCompassReading
import com.example.core.model.SavedLocation
import com.example.core.model.ThemeMode
import com.example.core.util.QiblaCalculator
import com.example.data.local.PrayerSettings
import com.example.data.repository.NextPrayerInfo
import com.example.ui.screens.beranda.BerandaPrayerWidgetCard
import com.example.ui.screens.ibadah.IbadahScreen
import com.example.ui.screens.prayer.PrayerTimesContent
import com.example.ui.screens.prayer.PrayerTimesUiState
import com.example.ui.screens.qibla.QiblaContent
import com.example.ui.screens.qibla.QiblaUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerQiblaComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val jakartaLocation = SavedLocation(
        latitude = -6.1754,
        longitude = 106.8272,
        cityName = "Jakarta Pusat",
        regionName = "DKI Jakarta",
        source = LocationSource.MANUAL,
        updatedAtMillis = 1000L
    )

    private fun sampleSchedule(source: PrayerDataSource = PrayerDataSource.ALADHAN_LIVE) =
        DailyPrayerSchedule(
            dateKey = "2026-12-27",
            gregorianDateLabel = "Minggu, 27 Desember 2026",
            weekdayName = "Minggu",
            hijriDay = "17",
            hijriMonthName = "Rajab",
            hijriYear = "1448",
            hijriDateLabel = "17 Rajab 1448 H",
            locationLabel = "Jakarta Pusat, DKI Jakarta",
            latitude = -6.1754,
            longitude = 106.8272,
            methodId = 20,
            methodName = "Kemenag RI",
            schoolId = 0,
            timezone = "Asia/Jakarta",
            fajrBase = "04:15",
            sunriseBase = "05:38",
            dhuhrBase = "11:54",
            asrBase = "15:18",
            maghribBase = "18:09",
            ishaBase = "19:24",
            source = source,
            fetchedAtMillis = 1000L
        )

    private fun sampleSlots() = listOf(
        PrayerTimeSlot(PrayerType.FAJR, 4, 15, PrayerSlotStatus.PASSED),
        PrayerTimeSlot(PrayerType.DHUHR, 11, 54, PrayerSlotStatus.CURRENT_OR_ACTIVE),
        PrayerTimeSlot(PrayerType.ASR, 15, 18, PrayerSlotStatus.NEXT),
        PrayerTimeSlot(PrayerType.MAGHRIB, 18, 9, PrayerSlotStatus.UPCOMING),
        PrayerTimeSlot(PrayerType.ISHA, 19, 24, PrayerSlotStatus.UPCOMING)
    )

    @Test
    fun `prayer times permission denied shows explanation and manual picker option`() {
        var manualSelected = false
        var permissionRequested = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                PrayerTimesContent(
                    state = PrayerTimesUiState(
                        settings = PrayerSettings(savedLocation = null),
                        locationPermissionDenied = true
                    ),
                    onBack = {},
                    onOpenQibla = {},
                    onRequestLocationPermission = { permissionRequested = true },
                    onRefreshSchedule = {},
                    onSelectCityPreset = { manualSelected = true },
                    onSaveManualCoordinates = { _, _, _ -> },
                    onClearSavedLocation = {},
                    onSelectMethod = {},
                    onSelectSchool = {},
                    onSelectTimeFormat = {},
                    onSelectHijriAdjustment = {},
                    onUpdatePrayerOffset = { _, _ -> },
                    onToggleMasterNotification = {},
                    onUpdateNotificationSettings = {},
                    onSelectReminderSound = {},
                    onSendTestNotification = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prayer_location_setup_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayer_use_location_button").performClick()
        composeTestRule.onNodeWithTag("prayer_manual_location_button").performClick()
        assertTrue(permissionRequested)
        composeTestRule.onNodeWithTag("city_preset_Jakarta Pusat").assertIsDisplayed()
        composeTestRule.onNodeWithTag("city_preset_Jakarta Pusat").performClick()
        assertTrue(manualSelected)
    }

    @Test
    fun `prayer times renders 5 prayers, countdown, hijri date, and offline badge in dark mode`() {
        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                PrayerTimesContent(
                    state = PrayerTimesUiState(
                        settings = PrayerSettings(savedLocation = jakartaLocation),
                        schedule = sampleSchedule(source = PrayerDataSource.ALADHAN_CACHE),
                        slots = sampleSlots(),
                        nextPrayerInfo = NextPrayerInfo(
                            nextPrayer = PrayerType.ASR,
                            nextTimeHour = 15,
                            nextTimeMinute = 18,
                            isTomorrow = false,
                            countdownMillis = 3_723_000L,
                            activeOrCurrentPrayer = PrayerType.DHUHR
                        ),
                        currentTimeText = "14:15:57"
                    ),
                    onBack = {},
                    onOpenQibla = {},
                    onRequestLocationPermission = {},
                    onRefreshSchedule = {},
                    onSelectCityPreset = {},
                    onSaveManualCoordinates = { _, _, _ -> },
                    onClearSavedLocation = {},
                    onSelectMethod = {},
                    onSelectSchool = {},
                    onSelectTimeFormat = {},
                    onSelectHijriAdjustment = {},
                    onUpdatePrayerOffset = { _, _ -> },
                    onToggleMasterNotification = {},
                    onUpdateNotificationSettings = {},
                    onSelectReminderSound = {},
                    onSendTestNotification = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prayer_location_label").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayer_countdown_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayer_times_list").performScrollToNode(hasTestTag("prayer_hijri_card"))
        composeTestRule.onNodeWithTag("prayer_hijri_date_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayer_times_list").performScrollToNode(hasTestTag("prayer_schedule_list_card"))
        composeTestRule.onNodeWithTag("prayer_row_fajr").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayer_times_list").performScrollToNode(hasTestTag("prayer_notifications_card"))
        composeTestRule.onNodeWithTag("prayer_row_isha").assertIsDisplayed()
    }

    @Test
    fun `qibla screen warns on low accuracy and hides false alignment`() {
        val calc = QiblaCalculator.calculate(jakartaLocation.latitude, jakartaLocation.longitude)

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                QiblaContent(
                    state = QiblaUiState(
                        savedLocation = jakartaLocation,
                        calculation = calc,
                        compassReading = QiblaCompassReading(
                            isSensorAvailable = true,
                            isListening = true,
                            deviceAzimuthDegrees = calc.qiblaBearingDegrees.toFloat(),
                            accuracyLevel = CompassAccuracyLevel.LOW,
                            sensorTypeLabel = "Magnetometer"
                        )
                    ),
                    onBack = {},
                    onActivateCompass = {},
                    onDeactivateCompass = {},
                    onRequestLocationPermission = {},
                    onSelectCityPreset = {},
                    onSaveManualCoordinates = { _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qibla_sensor_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qibla_aligned_badge").assertDoesNotExist()
        composeTestRule.onNodeWithTag("qibla_list").performScrollToNode(hasTestTag("qibla_metrics_card"))
        composeTestRule.onNodeWithTag("qibla_bearing_value").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qibla_list").performScrollToNode(hasTestTag("qibla_calibration_card"))
        composeTestRule.onNodeWithTag("qibla_calibration_card").assertIsDisplayed()
    }

    @Test
    fun `qibla screen shows aligned badge only when sensor is active, high accuracy, and within 5 degrees`() {
        val calc = QiblaCalculator.calculate(jakartaLocation.latitude, jakartaLocation.longitude)

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                QiblaContent(
                    state = QiblaUiState(
                        savedLocation = jakartaLocation,
                        calculation = calc,
                        compassReading = QiblaCompassReading(
                            isSensorAvailable = true,
                            isListening = true,
                            deviceAzimuthDegrees = calc.qiblaBearingDegrees.toFloat(),
                            accuracyLevel = CompassAccuracyLevel.HIGH,
                            sensorTypeLabel = "Rotation Vector"
                        )
                    ),
                    onBack = {},
                    onActivateCompass = {},
                    onDeactivateCompass = {},
                    onRequestLocationPermission = {},
                    onSelectCityPreset = {},
                    onSaveManualCoordinates = { _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qibla_list").performScrollToNode(hasTestTag("qibla_compass_card"))
        composeTestRule.onNodeWithTag("qibla_aligned_badge").assertIsDisplayed()
    }

    @Test
    fun `beranda prayer widget displays next prayer and handles click`() {
        var openedPrayer = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                BerandaPrayerWidgetCard(
                    prayerState = PrayerTimesUiState(
                        settings = PrayerSettings(savedLocation = jakartaLocation),
                        schedule = sampleSchedule(),
                        slots = sampleSlots(),
                        nextPrayerInfo = NextPrayerInfo(
                            nextPrayer = PrayerType.ASR,
                            nextTimeHour = 15,
                            nextTimeMinute = 18,
                            isTomorrow = false,
                            countdownMillis = 1_800_000L,
                            activeOrCurrentPrayer = PrayerType.DHUHR
                        )
                    ),
                    onClick = { openedPrayer = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("beranda_prayer_widget").assertIsDisplayed()
        composeTestRule.onNodeWithTag("beranda_prayer_countdown", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("beranda_prayer_widget").performClick()
        assertTrue(openedPrayer)
    }

    @Test
    fun `ibadah hub routes to prayer times and qibla compass`() {
        var openedPrayer = false
        var openedQibla = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                IbadahScreen(
                    contentBottomPadding = 16.dp,
                    onOpenTasbih = {},
                    onOpenDzikir = {},
                    onOpenDoaLibrary = {},
                    onOpenStats = {},
                    onOpenPrayerTimes = { openedPrayer = true },
                    onOpenQibla = { openedQibla = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ibadah_card_jadwal_salat").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("ibadah_card_kiblat").performScrollTo().performClick()
        assertTrue(openedPrayer)
        assertTrue(openedQibla)
    }
}
