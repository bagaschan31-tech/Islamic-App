package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.model.AppLanguagePreference
import com.example.core.model.AsrSchool
import com.example.core.model.CalendarDataOrigin
import com.example.core.model.DailyPrayerSchedule
import com.example.core.model.IslamicCalendarDay
import com.example.core.model.IslamicCalendarMonthSummary
import com.example.core.model.IslamicEvent
import com.example.core.model.IslamicEventCategory
import com.example.core.model.LocationSource
import com.example.core.model.PrayerCalculationMethod
import com.example.core.model.PrayerDataSource
import com.example.core.model.PrayerMinuteOffsets
import com.example.core.model.PrayerNotificationSettings
import com.example.core.model.PrayerSlotStatus
import com.example.core.model.PrayerTimeSlot
import com.example.core.model.PrayerType
import com.example.core.model.RamadanModePreference
import com.example.core.model.RestoreMode
import com.example.core.model.SavedLocation
import com.example.core.model.StorageUsageBreakdown
import com.example.core.model.SunnahFastingType
import com.example.core.model.SyncState
import com.example.core.model.ThemeMode
import com.example.core.model.ThemePresetId
import com.example.core.model.ThemeStudioConfig
import com.example.data.local.BookmarkEntity
import com.example.data.local.HadithBookmarkEntity
import com.example.data.local.HadithDatabase
import com.example.data.local.HadithSettingsRepository
import com.example.data.local.IbadahDatabase
import com.example.data.local.IbadahSettingsRepository
import com.example.data.local.MemorizationProgressEntity
import com.example.data.local.PersonalWorshipTargetEntity
import com.example.data.local.PrayerDatabase
import com.example.data.local.PrayerSettings
import com.example.data.local.PrayerSettingsRepository
import com.example.data.local.QuranDatabase
import com.example.data.local.QuranSettingsRepository
import com.example.data.local.TasbihSessionEntity
import com.example.data.local.WorshipChecklistEntryEntity
import com.example.data.local.WorshipTargetLogEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.AlAdhanApiService
import com.example.data.remote.AlAdhanCalendarResponse
import com.example.data.remote.AlAdhanDateDto
import com.example.data.remote.AlAdhanGregorianDto
import com.example.data.remote.AlAdhanHijriDto
import com.example.data.remote.AlAdhanMonthDto
import com.example.data.remote.AlAdhanTimingsResponse
import com.example.data.repository.IslamicCalendarRepository
import com.example.data.repository.NextPrayerInfo
import com.example.data.repository.PrayerRepository
import com.example.data.repository.RamadanCountdownInfo
import com.example.data.repository.UserBackupRepository
import com.example.notifications.PrayerReminderScheduler
import com.example.ui.screens.offline.StorageManagementContent
import com.example.ui.screens.prayer.IslamicCalendarContent
import com.example.ui.screens.prayer.IslamicCalendarUiState
import com.example.ui.screens.prayer.PrayerTimesContent
import com.example.ui.screens.prayer.PrayerTimesUiState
import com.example.widget.PrayerWidgetProvider
import java.io.IOException
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase11CalendarWidgetBackupTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var quranDb: QuranDatabase
    private lateinit var hadithDb: HadithDatabase
    private lateinit var ibadahDb: IbadahDatabase
    private lateinit var prayerDb: PrayerDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        quranDb = Room.inMemoryDatabaseBuilder(context, QuranDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        hadithDb = Room.inMemoryDatabaseBuilder(context, HadithDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ibadahDb = Room.inMemoryDatabaseBuilder(context, IbadahDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prayerDb = Room.inMemoryDatabaseBuilder(context, PrayerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        quranDb.close()
        hadithDb.close()
        ibadahDb.close()
        prayerDb.close()
    }

    @Test
    fun `prayer database migration 1 to 2 preserves schedule rows and adds imsakBase and hijri cache`() {
        val dbName = "migration_prayer_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `prayer_schedule_cache` (" +
                                "`cacheKey` TEXT NOT NULL, `dateKey` TEXT NOT NULL, `gregorianDateLabel` TEXT NOT NULL, " +
                                "`weekdayName` TEXT NOT NULL, `hijriDay` TEXT NOT NULL, `hijriMonthName` TEXT NOT NULL, " +
                                "`hijriYear` TEXT NOT NULL, `hijriDateLabel` TEXT NOT NULL, `locationLabel` TEXT NOT NULL, " +
                                "`latitude` REAL NOT NULL, `longitude` REAL NOT NULL, `methodId` INTEGER NOT NULL, " +
                                "`methodName` TEXT NOT NULL, `schoolId` INTEGER NOT NULL, `hijriAdjustmentDays` INTEGER NOT NULL, " +
                                "`timezone` TEXT NOT NULL, `fajrBase` TEXT NOT NULL, `sunriseBase` TEXT NOT NULL, " +
                                "`dhuhrBase` TEXT NOT NULL, `asrBase` TEXT NOT NULL, `maghribBase` TEXT NOT NULL, " +
                                "`ishaBase` TEXT NOT NULL, `sourceName` TEXT NOT NULL, `fetchedAtMillis` INTEGER NOT NULL, " +
                                "`schemaVersion` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))"
                        )
                        db.execSQL(
                            "INSERT INTO prayer_schedule_cache VALUES (" +
                                "'k1','2026-12-27','Minggu','Minggu','17','Rajab','1448','17 Rajab 1448 H'," +
                                "'Jakarta',-6.1754,106.8272,20,'Kemenag RI',0,0,'Asia/Jakarta'," +
                                "'04:15','05:38','11:54','15:18','18:09','19:24','ALADHAN_LIVE',1000,1)"
                        )
                    }

                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldV: Int, newV: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val migrated = Room.databaseBuilder(context, PrayerDatabase::class.java, dbName)
            .addMigrations(PrayerDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        runTest {
            val cached = migrated.prayerDao().getByKey("k1")
            assertNotNull(cached)
            assertEquals("04:15", cached!!.fajrBase)
            assertEquals("", cached.imsakBase)
        }
        migrated.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `islamic calendar repository loads AlAdhan month, caches locally, falls back offline and classifies events and fasting`() = runTest {
        var failApi = false
        val fakeApi = object : AlAdhanApiService {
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
            ): AlAdhanCalendarResponse {
                if (failApi) throw IOException("Offline")
                val entries = (1..30).map { d ->
                    AlAdhanDateDto(
                        gregorian = AlAdhanGregorianDto(day = d.toString()),
                        hijri = AlAdhanHijriDto(
                            day = d.toString(),
                            year = "1448",
                            month = AlAdhanMonthDto(number = 12, en = "Dhul Hijjah")
                        )
                    )
                }
                return AlAdhanCalendarResponse(code = 200, status = "OK", data = entries)
            }
        }

        val repo = IslamicCalendarRepository(prayerDb.prayerDao(), fakeApi)
        val live = repo.loadMonthCalendar(year = 2026, monthOneBased = 6)
        assertEquals(CalendarDataOrigin.ALADHAN_LIVE, live.dataOrigin)
        assertEquals(30, live.days.size)
        // 9 Zulhijjah = Hari Arafah + Puasa Arafah
        val day9 = live.days[8]
        assertTrue(day9.events.any { it.title.contains("Arafah") })
        assertTrue(day9.sunnahFastingOptions.contains(SunnahFastingType.ARAFAH))
        assertFalse(day9.isFastingProhibitedDay)
        // 10 Zulhijjah = Iduladha -> prohibited fasting
        val day10 = live.days[9]
        assertTrue(day10.events.any { it.title.contains("Iduladha") })
        assertTrue(day10.isFastingProhibitedDay)
        assertTrue(day10.sunnahFastingOptions.isEmpty())

        // Offline -> serves cached AlAdhan month
        failApi = true
        val cached = repo.loadMonthCalendar(year = 2026, monthOneBased = 6)
        assertEquals(CalendarDataOrigin.ALADHAN_CACHE, cached.dataOrigin)
        assertEquals(30, cached.days.size)

        // Different uncached month while offline -> ICU_OFFLINE fallback
        val icuFallback = repo.loadMonthCalendar(year = 2026, monthOneBased = 7)
        assertEquals(CalendarDataOrigin.ICU_OFFLINE, icuFallback.dataOrigin)
        assertEquals(31, icuFallback.days.size)
    }

    @Test
    fun `ramadan countdown computes imsak and iftar targets cleanly`() {
        val repo = PrayerRepository(
            prayerDao = prayerDb.prayerDao(),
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
        val schedule = DailyPrayerSchedule(
            dateKey = "2027-02-15",
            gregorianDateLabel = "Senin",
            weekdayName = "Senin",
            hijriDay = "8",
            hijriMonthName = "Ramadan",
            hijriYear = "1448",
            hijriDateLabel = "8 Ramadan 1448 H",
            locationLabel = "Jakarta",
            latitude = -6.1754,
            longitude = 106.8272,
            methodId = 20,
            methodName = "KEMENAG",
            schoolId = 0,
            timezone = "Asia/Jakarta",
            imsakBase = "04:15",
            fajrBase = "04:25",
            sunriseBase = "05:45",
            dhuhrBase = "12:00",
            asrBase = "15:15",
            maghribBase = "18:10",
            ishaBase = "19:20",
            source = PrayerDataSource.ALADHAN_LIVE,
            fetchedAtMillis = 1000L
        )
        val imsak = repo.computeImsakHourMinute(schedule, PrayerMinuteOffsets())
        assertEquals(4 to 15, imsak)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 16)
            set(Calendar.MINUTE, 10)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val info = repo.computeRamadanCountdown(
            schedule = schedule,
            offsets = PrayerMinuteOffsets(),
            preference = RamadanModePreference.AUTO,
            nowMillis = cal.timeInMillis
        )
        assertNotNull(info)
        assertTrue(info!!.isRamadanActive)
        assertTrue(info.targetLabel.contains("Berbuka"))
        assertEquals(2 * 60 * 60 * 1000L, info.countdownMillis)

        // OFF suppresses Ramadan card even in month 9
        val suppressed = repo.computeRamadanCountdown(
            schedule = schedule,
            offsets = PrayerMinuteOffsets(),
            preference = RamadanModePreference.OFF,
            nowMillis = cal.timeInMillis
        )
        assertEquals(null, suppressed)
    }

    @Test
    fun `prayer reminder scheduler schedules 5 prayers plus imsak without duplicate alarms`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val scheduler = PrayerReminderScheduler(context)

        val slots = listOf(
            PrayerTimeSlot(PrayerType.FAJR, 4, 25, PrayerSlotStatus.UPCOMING),
            PrayerTimeSlot(PrayerType.DHUHR, 12, 0, PrayerSlotStatus.UPCOMING),
            PrayerTimeSlot(PrayerType.ASR, 15, 15, PrayerSlotStatus.UPCOMING),
            PrayerTimeSlot(PrayerType.MAGHRIB, 18, 10, PrayerSlotStatus.UPCOMING),
            PrayerTimeSlot(PrayerType.ISHA, 19, 20, PrayerSlotStatus.UPCOMING)
        )
        val settings = PrayerNotificationSettings(
            masterEnabled = true,
            imsakEnabled = true,
            fajrEnabled = true,
            dhuhrEnabled = true,
            asrEnabled = true,
            maghribEnabled = true,
            ishaEnabled = true
        )

        val firstSummary = scheduler.scheduleForTodayOrNext(slots, settings, imsakTime = 4 to 15)
        assertEquals(6, firstSummary.scheduledCount)

        // Re-scheduling replaces existing PendingIntents rather than duplicating
        val secondSummary = scheduler.scheduleForTodayOrNext(slots, settings, imsakTime = 4 to 15)
        assertEquals(6, secondSummary.scheduledCount)

        val shadowAlarm: ShadowAlarmManager = Shadows.shadowOf(context.getSystemService(AlarmManager::class.java)!!)
        assertEquals(6, shadowAlarm.scheduledAlarms.size)
    }

    @Test
    fun `prayer widget provider updates remote views without crashing when location is unset and renders times when set`() = runTest {
        val container = android.widget.LinearLayout(context)
        val initialRemoteViews = PrayerWidgetProvider.buildRemoteViews(context)
        val initialInflated = initialRemoteViews.apply(context, container)
        val initialLoc = initialInflated.findViewById<android.widget.TextView>(R.id.widget_location)?.text?.toString().orEmpty()
        assertTrue(initialLoc.isNotBlank())

        val app = context.applicationContext as com.example.IslamicAppApplication
        app.container.prayerSettingsRepository.saveLocation(
            SavedLocation(-6.9175, 107.6191, "Bandung", "Jawa Barat", LocationSource.MANUAL, 2000L)
        )
        val updatedRemoteViews = PrayerWidgetProvider.buildRemoteViews(context)
        val updatedInflated = updatedRemoteViews.apply(context, android.widget.LinearLayout(context))
        val updatedLoc = updatedInflated.findViewById<android.widget.TextView>(R.id.widget_location)?.text?.toString().orEmpty()
        val fajrText = updatedInflated.findViewById<android.widget.TextView>(R.id.widget_time_fajr)?.text?.toString().orEmpty()
        assertTrue(updatedLoc.contains("Bandung"))
        assertTrue(Regex("\\d{2}:\\d{2}").matches(fajrText))

        val widgetManager = AppWidgetManager.getInstance(context)
        PrayerWidgetProvider.updateWidgetsNow(context, widgetManager, intArrayOf())
    }

    @Test
    fun `user backup repository exports checksummed json, rejects tampering, and restores replace vs merge`() = runTest {
        val userPrefs = UserPreferencesRepository(context)
        val quranSettings = QuranSettingsRepository(context)
        val hadithSettings = HadithSettingsRepository(context)
        val ibadahSettings = IbadahSettingsRepository(context)
        val prayerSettings = PrayerSettingsRepository(context)

        val backupRepo = UserBackupRepository(
            context = context,
            quranDao = quranDb.quranDao(),
            hadithDao = hadithDb.hadithDao(),
            ibadahDao = ibadahDb.ibadahDao(),
            userPreferencesRepository = userPrefs,
            quranSettingsRepository = quranSettings,
            hadithSettingsRepository = hadithSettings,
            ibadahSettingsRepository = ibadahSettings,
            prayerSettingsRepository = prayerSettings
        )

        // Populate rich user data across DBs & DataStores
        userPrefs.setUserName("Fulan")
        userPrefs.setLanguage(AppLanguagePreference.INDONESIAN)
        userPrefs.applyThemeConfig(ThemeStudioConfig(activePreset = ThemePresetId.OCEAN_BLUE, themeMode = ThemeMode.DARK))
        prayerSettings.saveLocation(
            SavedLocation(-6.1754, 106.8272, "Jakarta Pusat", "DKI Jakarta", LocationSource.MANUAL, 1000L)
        )
        quranDb.quranDao().upsertBookmark(
            BookmarkEntity(
                id = "1:1",
                surahNumber = 1,
                ayahNumber = 1,
                surahNameLatin = "Al-Fatihah",
                surahNameArabic = "الفاتحة",
                arabicText = "بِسْمِ ٱللَّهِ",
                translationId = "Dengan nama Allah",
                note = "Catatan uji",
                createdAt = 5000L
            )
        )
        quranDb.quranDao().upsertMemorizationProgress(
            MemorizationProgressEntity(
                id = "mem_1_1_7",
                surahNumber = 1,
                surahNameLatin = "Al-Fatihah",
                startAyah = 1,
                endAyah = 7,
                status = "MEMORIZED",
                notes = "Mutqin",
                updatedAt = 5000L
            )
        )
        hadithDb.hadithDao().upsertBookmark(
            HadithBookmarkEntity(
                id = "bukhari:1",
                bookKey = "bukhari",
                bookName = "Sahih al-Bukhari",
                hadithNumber = "1",
                sectionNumber = 1,
                sectionTitle = "Wahyu",
                arabicText = "إنما الأعمال بالنيات",
                translationText = "Sesungguhnya amal bergantung pada niat",
                translationLabel = "ID",
                gradesSummary = "Sahih",
                sourceLabel = "fawazahmed0",
                createdAt = 5000L
            )
        )
        val oldTargetId = ibadahDb.ibadahDao().insertPersonalTarget(
            PersonalWorshipTargetEntity(
                title = "Baca 4 Halaman",
                description = "Tilawah harian",
                period = "DAILY",
                unit = "PAGES",
                targetValue = 4,
                linkedSource = "QURAN_PAGES",
                createdAt = 1000L,
                updatedAt = 1000L
            )
        )
        ibadahDb.ibadahDao().upsertTargetLog(
            WorshipTargetLogEntity(
                id = "${oldTargetId}_2026-12-27",
                targetId = oldTargetId,
                periodKey = "2026-12-27",
                currentValue = 3,
                targetValueSnapshot = 4,
                isCompleted = false,
                updatedAt = 2000L
            )
        )
        ibadahDb.ibadahDao().insertTasbihSession(
            TasbihSessionEntity(
                presetId = "subhanallah",
                presetTitle = "Subhanallah",
                arabicText = "سبحان الله",
                count = 33,
                targetCount = 33,
                completedTarget = true,
                dateKey = "2026-12-27",
                createdAt = 2500L
            )
        )
        ibadahDb.ibadahDao().upsertChecklistEntry(
            WorshipChecklistEntryEntity(
                id = "2026-12-27_salat_subuh",
                dateKey = "2026-12-27",
                itemId = "salat_subuh",
                category = "WAJIB",
                isCompleted = true,
                completedAt = 3000L,
                note = ""
            )
        )

        val (json, exportSummary) = backupRepo.buildBackupJsonAndSummary(nowMillis = 99_999L)
        assertEquals(1, exportSummary.quranBookmarkCount)
        assertEquals(1, exportSummary.hadithBookmarkCount)
        assertEquals(1, exportSummary.personalTargetCount)
        assertEquals("Fulan", exportSummary.userName)

        // Tampered JSON must be rejected strictly
        val tampered = json.replace("Catatan uji", "Catatan dipalsukan")
        val tamperedResult = backupRepo.inspectAndValidateBackupJson(tampered)
        assertTrue(tamperedResult.isFailure)

        // Truncated JSON must be rejected cleanly
        val truncatedResult = backupRepo.inspectAndValidateBackupJson(json.take(json.length / 2))
        assertTrue(truncatedResult.isFailure)

        // Wipe DB & prefs, then validate & REPLACE restore
        quranDb.quranDao().deleteAllBookmarks()
        quranDb.quranDao().deleteAllMemorizationProgress()
        hadithDb.hadithDao().deleteAllBookmarks()
        ibadahDb.ibadahDao().clearAllUserWorshipDataTransaction()
        userPrefs.resetToDefaults()

        val validated = backupRepo.inspectAndValidateBackupJson(json).getOrThrow()
        backupRepo.restoreBackup(validated, RestoreMode.REPLACE).getOrThrow()

        assertEquals(1, quranDb.quranDao().getAllBookmarksOnce().size)
        assertEquals("Catatan uji", quranDb.quranDao().getAllBookmarksOnce().first().note)
        assertEquals(1, quranDb.quranDao().getAllMemorizationProgressOnce().size)
        assertEquals(1, hadithDb.hadithDao().getAllBookmarksOnce().size)
        assertEquals(1, ibadahDb.ibadahDao().getAllTasbihSessionsOnce().size)
        assertEquals(1, ibadahDb.ibadahDao().getPersonalTargetsOnce().size)
        val restoredTargetId = ibadahDb.ibadahDao().getPersonalTargetsOnce().first().id
        val restoredLogs = ibadahDb.ibadahDao().getAllTargetLogsOnce()
        assertEquals(1, restoredLogs.size)
        assertEquals(restoredTargetId, restoredLogs.first().targetId)
        assertEquals("Fulan", userPrefs.profileFlow.first().userName)

        // Add another local bookmark, then MERGE restore -> preserves local bookmark AND keeps backup items
        quranDb.quranDao().upsertBookmark(
            BookmarkEntity(
                id = "2:255",
                surahNumber = 2,
                ayahNumber = 255,
                surahNameLatin = "Al-Baqarah",
                surahNameArabic = "البقرة",
                arabicText = "ٱللَّهُ لَآ إِلَـٰهَ إِلَّا هُوَ",
                translationId = "Ayat Kursi",
                note = "Lokal baru",
                createdAt = 6000L
            )
        )
        backupRepo.restoreBackup(validated, RestoreMode.MERGE).getOrThrow()
        val afterMerge = quranDb.quranDao().getAllBookmarksOnce()
        assertEquals(2, afterMerge.size)
        assertTrue(afterMerge.any { it.id == "1:1" })
        assertTrue(afterMerge.any { it.id == "2:255" })
    }

    @Test
    fun `islamic calendar screen renders grid, events, fasting tracker and toggles fasting`() {
        var toggled = false
        val day1 = IslamicCalendarDay(
            dateKey = "2026-12-28",
            gregorianYear = 2026,
            gregorianMonth = 12,
            gregorianDay = 28,
            dayOfWeek = Calendar.MONDAY,
            weekdayName = "Senin",
            hijriDay = 18,
            hijriMonthNumber = 7,
            hijriMonthName = "Rajab",
            hijriYear = 1448,
            hijriDateLabel = "18 Rajab 1448 H",
            events = listOf(
                IslamicEvent(
                    id = "ev1",
                    title = "Momen Uji Rajab",
                    description = "Deskripsi uji",
                    category = IslamicEventCategory.KEAGAMAAN,
                    hijriDay = 18,
                    hijriMonth = 7
                )
            ),
            sunnahFastingOptions = listOf(SunnahFastingType.SENIN),
            isFastingProhibitedDay = false,
            isRamadanDay = false,
            isFastingLogged = false,
            isToday = true,
            worshipCompletedCount = 2,
            dataOrigin = CalendarDataOrigin.ALADHAN_LIVE
        )
        val summary = IslamicCalendarMonthSummary(
            year = 2026,
            month = 12,
            monthTitleGregorian = "Desember 2026",
            hijriSpanLabel = "Jumadil Akhir – Rajab 1448 H",
            firstDayOffsetMondayZero = 1,
            days = listOf(day1),
            dataOrigin = CalendarDataOrigin.ALADHAN_LIVE
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                IslamicCalendarContent(
                    state = IslamicCalendarUiState(
                        selectedYear = 2026,
                        selectedMonth = 12,
                        selectedDateKey = "2026-12-28",
                        monthSummary = summary
                    ),
                    onBack = {},
                    onOpenPrayerTimes = {},
                    onShiftMonth = {},
                    onJumpToday = {},
                    onSelectDay = {},
                    onToggleFasting = { toggled = true },
                    onRefresh = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("screen_islamic_calendar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calendar_cell_2026-12-28").assertIsDisplayed()
        composeTestRule.onNodeWithTag("islamic_calendar_list").performScrollToNode(hasTestTag("calendar_selected_day_card"))
        composeTestRule.onNodeWithTag("calendar_selected_fasting_button").performClick()
        assertTrue(toggled)
    }

    @Test
    fun `prayer times screen renders imsak, ramadan mode card and worship completion check`() {
        var toggledSalat: PrayerType? = null
        val jakarta = SavedLocation(-6.1754, 106.8272, "Jakarta Pusat", "DKI Jakarta", LocationSource.MANUAL, 1000L)
        val schedule = DailyPrayerSchedule(
            dateKey = "2027-02-15",
            gregorianDateLabel = "Senin, 15 Februari 2027",
            weekdayName = "Senin",
            hijriDay = "8",
            hijriMonthName = "Ramadan",
            hijriYear = "1448",
            hijriDateLabel = "8 Ramadan 1448 H",
            locationLabel = "Jakarta Pusat, DKI Jakarta",
            latitude = -6.1754,
            longitude = 106.8272,
            methodId = 20,
            methodName = "Kemenag RI",
            schoolId = 0,
            timezone = "Asia/Jakarta",
            imsakBase = "04:15",
            fajrBase = "04:25",
            sunriseBase = "05:45",
            dhuhrBase = "12:00",
            asrBase = "15:15",
            maghribBase = "18:10",
            ishaBase = "19:20",
            source = PrayerDataSource.ALADHAN_LIVE,
            fetchedAtMillis = 1000L
        )
        val slots = listOf(
            PrayerTimeSlot(PrayerType.FAJR, 4, 25, PrayerSlotStatus.PASSED),
            PrayerTimeSlot(PrayerType.DHUHR, 12, 0, PrayerSlotStatus.CURRENT_OR_ACTIVE),
            PrayerTimeSlot(PrayerType.ASR, 15, 15, PrayerSlotStatus.NEXT),
            PrayerTimeSlot(PrayerType.MAGHRIB, 18, 10, PrayerSlotStatus.UPCOMING),
            PrayerTimeSlot(PrayerType.ISHA, 19, 20, PrayerSlotStatus.UPCOMING)
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                PrayerTimesContent(
                    state = PrayerTimesUiState(
                        settings = PrayerSettings(savedLocation = jakarta),
                        schedule = schedule,
                        slots = slots,
                        imsakHourMinute = 4 to 15,
                        nextPrayerInfo = NextPrayerInfo(PrayerType.ASR, 15, 15, false, 1_800_000L, PrayerType.DHUHR),
                        ramadanCountdown = RamadanCountdownInfo(
                            isRamadanActive = true,
                            targetLabel = "Menuju Berbuka (Magrib)",
                            targetTimeHour = 18,
                            targetTimeMinute = 10,
                            countdownMillis = 3_600_000L,
                            imsakHour = 4,
                            imsakMinute = 15,
                            maghribHour = 18,
                            maghribMinute = 10
                        ),
                        currentTimeText = "14:45:00"
                    ),
                    onBack = {},
                    onOpenQibla = {},
                    onOpenIslamicCalendar = {},
                    onToggleSalatChecklist = { toggledSalat = it },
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
        composeTestRule.onNodeWithTag("prayer_times_list").performScrollToNode(hasTestTag("prayer_ramadan_card"))
        composeTestRule.onNodeWithTag("prayer_ramadan_countdown").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayer_times_list").performScrollToNode(hasTestTag("prayer_schedule_list_card"))
        composeTestRule.onNodeWithTag("prayer_row_imsak").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prayer_check_fajr").performClick()
        assertEquals(PrayerType.FAJR, toggledSalat)
    }

    @Test
    fun `storage management screen displays json backup actions`() {
        var exportClicked = false
        var importClicked = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                StorageManagementContent(
                    breakdown = StorageUsageBreakdown(quranBookmarkCount = 3, hadithBookmarkCount = 2),
                    syncState = SyncState(isOnline = false),
                    isLoading = false,
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onSyncNow = {},
                    onOpenOfflineDownloads = {},
                    onExportBackupClick = { exportClicked = true },
                    onImportBackupClick = { importClicked = true },
                    onClearContentCache = {},
                    onResetPreferences = {},
                    onClearBookmarksAndHistory = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("storage_lazy_list").performScrollToNode(hasTestTag("storage_export_backup_button"))
        composeTestRule.onNodeWithTag("storage_export_backup_button").performClick()
        composeTestRule.onNodeWithTag("storage_import_backup_button").performClick()
        assertTrue(exportClicked)
        assertTrue(importClicked)
    }
}
