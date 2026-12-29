package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.location.LocationFetchOutcome
import com.example.core.location.LocationHelper
import com.example.core.model.AsrSchool
import com.example.core.model.CompassAccuracyLevel
import com.example.core.model.LocationSource
import com.example.core.model.PrayerCalculationMethod
import com.example.core.model.PrayerDataSource
import com.example.core.model.PrayerMinuteOffsets
import com.example.core.model.PrayerNotificationSettings
import com.example.core.model.PrayerSlotStatus
import com.example.core.model.PrayerType
import com.example.core.model.ReminderSoundChoice
import com.example.core.model.SavedLocation
import com.example.core.model.TimeFormatPreference
import com.example.core.sensors.QiblaCompassSensorManager
import com.example.core.util.AstronomicalPrayerCalculator
import com.example.core.util.DateTimeHelper
import com.example.core.util.QiblaCalculator
import com.example.data.local.PrayerDatabase
import com.example.data.local.PrayerScheduleCacheEntity
import com.example.data.local.PrayerSettingsRepository
import com.example.data.remote.AlAdhanApiService
import com.example.data.remote.AlAdhanCalendarResponse
import com.example.data.remote.AlAdhanDateDto
import com.example.data.remote.AlAdhanHijriDto
import com.example.data.remote.AlAdhanMetaDto
import com.example.data.remote.AlAdhanMethodMetaDto
import com.example.data.remote.AlAdhanMonthDto
import com.example.data.remote.AlAdhanTimingsData
import com.example.data.remote.AlAdhanTimingsMap
import com.example.data.remote.AlAdhanTimingsResponse
import com.example.data.repository.PrayerRepository
import com.example.notifications.PrayerReminderReceiver
import com.example.notifications.PrayerReminderScheduler
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowSensor

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerQiblaMathAndRepositoryTest {

    private lateinit var context: Context
    private lateinit var database: PrayerDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PrayerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `qibla calculator matches known geodesic bearings and distances`() {
        val jakarta = QiblaCalculator.calculate(-6.1754, 106.8272)
        assertEquals(295.15, jakarta.qiblaBearingDegrees, 0.3)
        assertEquals(7920.0, jakarta.distanceToKaabaKm, 60.0)
        assertEquals("Barat Laut (BL)", jakarta.cardinalDirection)

        val aceh = QiblaCalculator.calculate(5.5483, 95.3238)
        assertEquals(292.2, aceh.qiblaBearingDegrees, 0.5)

        val london = QiblaCalculator.calculate(51.5074, -0.1278)
        assertEquals(119.0, london.qiblaBearingDegrees, 0.5)

        val newYork = QiblaCalculator.calculate(40.7128, -74.0060)
        assertEquals(58.5, newYork.qiblaBearingDegrees, 0.5)

        val tokyo = QiblaCalculator.calculate(35.6762, 139.6503)
        assertEquals(293.0, tokyo.qiblaBearingDegrees, 0.5)

        assertEquals(20.0, QiblaCalculator.signedAngleDelta(350.0, 10.0), 0.001)
        assertEquals(-20.0, QiblaCalculator.signedAngleDelta(10.0, 350.0), 0.001)
    }

    @Test
    fun `astronomical calculator differentiates asr school and calculation method`() {
        val fixedDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.parse("2026-12-27 12:00")!!
        val wib = TimeZone.getTimeZone("Asia/Jakarta")

        val shafiiKemenag = AstronomicalPrayerCalculator.calculate(
            date = fixedDate,
            latitude = -6.1754,
            longitude = 106.8272,
            locationLabel = "Jakarta Pusat",
            method = PrayerCalculationMethod.KEMENAG,
            school = AsrSchool.SHAFII,
            hijriAdjustmentDays = 0,
            timeZone = wib
        )
        val hanafiKemenag = AstronomicalPrayerCalculator.calculate(
            date = fixedDate,
            latitude = -6.1754,
            longitude = 106.8272,
            locationLabel = "Jakarta Pusat",
            method = PrayerCalculationMethod.KEMENAG,
            school = AsrSchool.HANAFI,
            hijriAdjustmentDays = 0,
            timeZone = wib
        )
        val isna = AstronomicalPrayerCalculator.calculate(
            date = fixedDate,
            latitude = -6.1754,
            longitude = 106.8272,
            locationLabel = "Jakarta Pusat",
            method = PrayerCalculationMethod.ISNA,
            school = AsrSchool.SHAFII,
            hijriAdjustmentDays = 0,
            timeZone = wib
        )

        assertTrue(hanafiKemenag.asrBase > shafiiKemenag.asrBase)
        assertNotEquals(shafiiKemenag.fajrBase, isna.fajrBase)
        assertEquals(PrayerDataSource.LOCAL_ASTRONOMICAL, shafiiKemenag.source)
    }

    @Test
    fun `repository fetches AlAdhan timings, caches offline, applies offsets, and computes countdown`() = runTest {
        var shouldFailNetwork = false
        val fakeApi = object : AlAdhanApiService {
            override suspend fun getTimings(
                dateDdMmYyyy: String,
                latitude: Double,
                longitude: Double,
                method: Int,
                school: Int,
                hijriAdjustment: Int
            ): AlAdhanTimingsResponse {
                if (shouldFailNetwork) throw IOException("Offline")
                return AlAdhanTimingsResponse(
                    code = 200,
                    status = "OK",
                    data = AlAdhanTimingsData(
                        timings = AlAdhanTimingsMap(
                            fajr = "04:15 (WIB)",
                            sunrise = "05:38",
                            dhuhr = "11:54",
                            asr = "15:18",
                            maghrib = "18:09",
                            isha = "19:24"
                        ),
                        date = AlAdhanDateDto(
                            readable = "27 Dec 2026",
                            hijri = AlAdhanHijriDto(
                                date = "17-07-1448",
                                day = "17",
                                year = "1448",
                                month = AlAdhanMonthDto(number = 7, en = "Rajab")
                            )
                        ),
                        meta = AlAdhanMetaDto(
                            latitude = latitude,
                            longitude = longitude,
                            timezone = "Asia/Jakarta",
                            method = AlAdhanMethodMetaDto(id = 20, name = "KEMENAG"),
                            school = "STANDARD"
                        )
                    )
                )
            }

            override suspend fun getGregorianToHijriCalendar(
                month: Int,
                year: Int,
                hijriAdjustment: Int
            ): AlAdhanCalendarResponse = AlAdhanCalendarResponse(code = 200, status = "OK", data = emptyList())
        }

        val repo = PrayerRepository(database.prayerDao(), fakeApi)
        val jakarta = SavedLocation(
            latitude = -6.1754,
            longitude = 106.8272,
            cityName = "Jakarta Pusat",
            regionName = "DKI Jakarta",
            source = LocationSource.MANUAL,
            updatedAtMillis = 1_000L
        )

        val live = repo.loadSchedule(
            location = jakarta,
            method = PrayerCalculationMethod.KEMENAG,
            school = AsrSchool.SHAFII,
            hijriAdjustmentDays = 0
        ).getOrThrow()
        assertEquals(PrayerDataSource.ALADHAN_LIVE, live.source)
        assertEquals("04:15", live.fajrBase)
        assertEquals("17 Rajab 1448 H", live.hijriDateLabel)

        // Go offline -> exact cached AlAdhan schedule should be returned
        shouldFailNetwork = true
        val cached = repo.loadSchedule(
            location = jakarta,
            method = PrayerCalculationMethod.KEMENAG,
            school = AsrSchool.SHAFII,
            hijriAdjustmentDays = 0
        ).getOrThrow()
        assertEquals(PrayerDataSource.ALADHAN_CACHE, cached.source)
        assertEquals("04:15", cached.fajrBase)

        // Apply +5 minute offset to Fajr and verify countdown before Fajr
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 4)
            set(Calendar.MINUTE, 10)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val slots = repo.buildSlots(
            schedule = cached,
            offsets = PrayerMinuteOffsets(fajr = 5),
            nowMillis = cal.timeInMillis
        )
        assertEquals(4, slots[0].hour)
        assertEquals(20, slots[0].minute)
        assertEquals(PrayerSlotStatus.NEXT, slots[0].status)

        val next = repo.computeNextPrayerInfo(slots, cal.timeInMillis)
        assertNotNull(next)
        assertEquals(PrayerType.FAJR, next!!.nextPrayer)
        assertEquals(10 * 60 * 1000L, next.countdownMillis)
    }

    @Test
    fun `hijri adjustment shifts Hijri date cleanly`() {
        val now = Date()
        val base = DateTimeHelper.currentDateBannerInfo(now, 0)
        val plusOne = DateTimeHelper.currentDateBannerInfo(now, 1)
        assertNotEquals(base.hijriDate, plusOne.hijriDate)
    }

    @Test
    fun `prayer settings repository persists location, method, offsets, and notification preferences`() = runTest {
        val repo = PrayerSettingsRepository(context)
        val location = SavedLocation(
            latitude = -7.2575,
            longitude = 112.7521,
            cityName = "Surabaya",
            regionName = "Jawa Timur",
            source = LocationSource.MANUAL,
            updatedAtMillis = 999L
        )
        repo.updateSettings {
            it.copy(
                savedLocation = location,
                calculationMethod = PrayerCalculationMethod.MWL,
                asrSchool = AsrSchool.HANAFI,
                timeFormat = TimeFormatPreference.H12,
                hijriAdjustmentDays = -1,
                offsets = PrayerMinuteOffsets(dhuhr = 3, maghrib = -2),
                notifications = PrayerNotificationSettings(
                    masterEnabled = true,
                    fajrEnabled = false,
                    minutesBefore = 10,
                    soundChoice = ReminderSoundChoice.GENTLE_VIBRATE
                )
            )
        }

        val loaded = repo.settingsFlow.first()
        assertEquals("Surabaya", loaded.savedLocation?.cityName)
        assertEquals(PrayerCalculationMethod.MWL, loaded.calculationMethod)
        assertEquals(AsrSchool.HANAFI, loaded.asrSchool)
        assertEquals(TimeFormatPreference.H12, loaded.timeFormat)
        assertEquals(-1, loaded.hijriAdjustmentDays)
        assertEquals(3, loaded.offsets.dhuhr)
        assertEquals(-2, loaded.offsets.maghrib)
        assertTrue(loaded.notifications.masterEnabled)
        assertFalse(loaded.notifications.fajrEnabled)
        assertEquals(10, loaded.notifications.minutesBefore)
        assertEquals(ReminderSoundChoice.GENTLE_VIBRATE, loaded.notifications.soundChoice)
    }

    @Test
    fun `location permission denied does not crash and returns PermissionMissing`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).denyPermissions(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        val helper = LocationHelper(context)
        assertFalse(helper.hasLocationPermission())
        assertEquals(LocationFetchOutcome.PermissionMissing, helper.fetchCurrentLocation())
    }

    @Test
    fun `compass sensor manager handles unavailable sensors and registers when present`() {
        val sensorManager = context.getSystemService(SensorManager::class.java)!!
        val shadowSm = Shadows.shadowOf(sensorManager)

        // Initially no rotation/magnetometer sensors in Robolectric
        val unavailableCompass = QiblaCompassSensorManager(context)
        assertFalse(unavailableCompass.reading.value.isSensorAvailable)
        assertFalse(unavailableCompass.start())
        assertEquals(CompassAccuracyLevel.UNAVAILABLE, unavailableCompass.reading.value.accuracyLevel)

        // Now attach a synthetic rotation vector sensor
        val rotationSensor = ShadowSensor.newInstance(Sensor.TYPE_ROTATION_VECTOR)
        shadowSm.addSensor(rotationSensor)
        val activeCompass = QiblaCompassSensorManager(context)
        assertTrue(activeCompass.reading.value.isSensorAvailable)
        assertTrue(activeCompass.start())
        assertTrue(activeCompass.reading.value.isListening)
        activeCompass.stop()
        assertFalse(activeCompass.reading.value.isListening)
    }

    @Test
    fun `prayer reminder scheduler schedules alarms and posts notification when permitted`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val scheduler = PrayerReminderScheduler(context)
        val slots = listOf(
            com.example.core.model.PrayerTimeSlot(PrayerType.FAJR, 4, 30, PrayerSlotStatus.UPCOMING),
            com.example.core.model.PrayerTimeSlot(PrayerType.DHUHR, 12, 0, PrayerSlotStatus.UPCOMING),
            com.example.core.model.PrayerTimeSlot(PrayerType.ASR, 15, 15, PrayerSlotStatus.UPCOMING),
            com.example.core.model.PrayerTimeSlot(PrayerType.MAGHRIB, 18, 5, PrayerSlotStatus.UPCOMING),
            com.example.core.model.PrayerTimeSlot(PrayerType.ISHA, 19, 20, PrayerSlotStatus.UPCOMING)
        )
        val summary = scheduler.scheduleForTodayOrNext(
            slots = slots,
            settings = PrayerNotificationSettings(
                masterEnabled = true,
                fajrEnabled = true,
                dhuhrEnabled = true,
                asrEnabled = false,
                maghribEnabled = true,
                ishaEnabled = true,
                minutesBefore = 5
            )
        )

        assertTrue(summary.hasPermission)
        assertEquals(4, summary.scheduledCount)

        val alarmManager = context.getSystemService(android.app.AlarmManager::class.java)!!
        val shadowAlarm: ShadowAlarmManager = Shadows.shadowOf(alarmManager)
        assertEquals(4, shadowAlarm.scheduledAlarms.size)

        assertTrue(scheduler.sendTestNotification(ReminderSoundChoice.DEFAULT))
        val notifManager = context.getSystemService(NotificationManager::class.java)!!
        assertTrue(Shadows.shadowOf(notifManager).allNotifications.isNotEmpty())
    }

    @Test
    fun `previous date cache is flagged as stale`() = runTest {
        database.prayerDao().upsert(
            PrayerScheduleCacheEntity(
                cacheKey = "old_key",
                dateKey = "2025-01-01",
                gregorianDateLabel = "Rabu, 1 Januari 2025",
                weekdayName = "Rabu",
                hijriDay = "1",
                hijriMonthName = "Rajab",
                hijriYear = "1446",
                hijriDateLabel = "1 Rajab 1446 H",
                locationLabel = "Jakarta Pusat",
                latitude = -6.1754,
                longitude = 106.8272,
                methodId = 20,
                methodName = "KEMENAG",
                schoolId = 0,
                hijriAdjustmentDays = 0,
                timezone = "Asia/Jakarta",
                fajrBase = "04:20",
                sunriseBase = "05:40",
                dhuhrBase = "11:58",
                asrBase = "15:22",
                maghribBase = "18:10",
                ishaBase = "19:25",
                sourceName = PrayerDataSource.ALADHAN_LIVE.name,
                fetchedAtMillis = 12345L
            )
        )
        val repo = PrayerRepository(
            prayerDao = database.prayerDao(),
            alAdhanApi = object : AlAdhanApiService {
                override suspend fun getTimings(
                    dateDdMmYyyy: String,
                    latitude: Double,
                    longitude: Double,
                    method: Int,
                    school: Int,
                    hijriAdjustment: Int
                ): AlAdhanTimingsResponse = throw IOException("Unused")

                override suspend fun getGregorianToHijriCalendar(
                    month: Int,
                    year: Int,
                    hijriAdjustment: Int
                ): AlAdhanCalendarResponse = throw IOException("Unused")
            }
        )
        val recent = repo.getMostRecentCachedSchedule()
        assertNotNull(recent)
        assertTrue(recent!!.isFromPreviousDateCache)
    }
}
