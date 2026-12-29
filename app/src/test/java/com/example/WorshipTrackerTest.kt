package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.model.AnalyticsChartPoint
import com.example.core.model.AyahItem
import com.example.core.model.CalendarDaySummary
import com.example.core.model.DailyWorshipDetail
import com.example.core.model.PeriodComparisonSummary
import com.example.core.model.PersonalTargetProgressRecord
import com.example.core.model.PersonalWorshipTarget
import com.example.core.model.QuranDailyReadSummary
import com.example.core.model.RevelationType
import com.example.core.model.SurahInfo
import com.example.core.model.TargetLinkedSource
import com.example.core.model.TargetPeriod
import com.example.core.model.TargetUnit
import com.example.core.model.ThemeMode
import com.example.core.model.WorshipAnalyticsSummary
import com.example.core.model.WorshipChecklistEntry
import com.example.core.model.WorshipItemType
import com.example.data.local.IbadahDatabase
import com.example.data.local.QuranDatabase
import com.example.data.repository.IbadahRepository
import com.example.data.repository.WorshipTrackerRepository
import com.example.ui.screens.ibadah.IbadahScreen
import com.example.ui.screens.tracker.WorshipAnalyticsTabContent
import com.example.ui.screens.tracker.WorshipCalendarTabContent
import com.example.ui.screens.tracker.WorshipTargetsTabContent
import com.example.ui.screens.tracker.WorshipTodayTabContent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorshipTrackerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var ibadahDb: IbadahDatabase
    private lateinit var quranDb: QuranDatabase
    private lateinit var trackerRepo: WorshipTrackerRepository
    private lateinit var ibadahRepo: IbadahRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ibadahDb = Room.inMemoryDatabaseBuilder(context, IbadahDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        quranDb = Room.inMemoryDatabaseBuilder(context, QuranDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        trackerRepo = WorshipTrackerRepository(
            ibadahDao = ibadahDb.ibadahDao(),
            quranDao = quranDb.quranDao()
        )
        ibadahRepo = IbadahRepository(ibadahDb.ibadahDao())
    }

    @After
    fun tearDown() {
        ibadahDb.close()
        quranDb.close()
    }

    @Test
    fun `ibadah database migration 1 to 2 validates schema and preserves existing tasbih and doa data`() =
        runBlocking {
            val dbName = "test_ibadah_migration_${System.nanoTime()}.db"
            val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(dbName)
                    .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `tasbih_active_state` (`id` INTEGER NOT NULL, `presetId` TEXT NOT NULL, `count` INTEGER NOT NULL, `targetCount` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `schemaVersion` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `tasbih_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `presetId` TEXT NOT NULL, `presetTitle` TEXT NOT NULL, `arabicText` TEXT NOT NULL, `count` INTEGER NOT NULL, `targetCount` INTEGER NOT NULL, `completedTarget` INTEGER NOT NULL, `dateKey` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `schemaVersion` INTEGER NOT NULL)"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `daily_worship_logs` (`dateKey` TEXT NOT NULL, `tasbihTotalCount` INTEGER NOT NULL, `tasbihSessionCount` INTEGER NOT NULL, `morningDzikirDone` INTEGER NOT NULL, `eveningDzikirDone` INTEGER NOT NULL, `afterPrayerDzikirCount` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `schemaVersion` INTEGER NOT NULL, PRIMARY KEY(`dateKey`))"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `dzikir_progress` (`id` TEXT NOT NULL, `mode` TEXT NOT NULL, `itemId` TEXT NOT NULL, `currentCount` INTEGER NOT NULL, `targetCount` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `dateKey` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `schemaVersion` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `dzikir_favorites` (`itemKey` TEXT NOT NULL, `mode` TEXT NOT NULL, `itemId` TEXT NOT NULL, `title` TEXT NOT NULL, `arabicText` TEXT NOT NULL, `reference` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `schemaVersion` INTEGER NOT NULL, PRIMARY KEY(`itemKey`))"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `doa_bookmarks` (`doaId` TEXT NOT NULL, `title` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `arabicText` TEXT NOT NULL, `transliteration` TEXT NOT NULL, `translation` TEXT NOT NULL, `reference` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `schemaVersion` INTEGER NOT NULL, PRIMARY KEY(`doaId`))"
                            )
                            db.execSQL(
                                "CREATE TABLE IF NOT EXISTS `doa_history` (`doaId` TEXT NOT NULL, `title` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `openedAt` INTEGER NOT NULL, `schemaVersion` INTEGER NOT NULL, PRIMARY KEY(`doaId`))"
                            )

                            db.execSQL(
                                "INSERT INTO tasbih_sessions (id, presetId, presetTitle, arabicText, count, targetCount, completedTarget, dateKey, createdAt, schemaVersion) " +
                                    "VALUES (1, 'subhanallah', 'Subhanallah', 'سُبْحَانَ اللّٰهِ', 33, 33, 1, '2026-12-27', 1000, 1)"
                            )
                            db.execSQL(
                                "INSERT INTO daily_worship_logs VALUES ('2026-12-27', 33, 1, 1, 0, 1, 1000, 1)"
                            )
                            db.execSQL(
                                "INSERT INTO doa_bookmarks VALUES ('doa_pagi', 'Doa Pagi', 'HARIAN', 'أصبحنا', 'Ashbahna', 'Kami masuk waktu pagi', 'HR. Muslim', 1000, 1)"
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    })
                    .build()
            )
            // Force v1 creation on disk, then close before opening with Room v2 + MIGRATION_1_2
            v1Helper.writableDatabase.close()
            v1Helper.close()

            val migratedDb = Room.databaseBuilder(context, IbadahDatabase::class.java, dbName)
                .addMigrations(IbadahDatabase.MIGRATION_1_2)
                .allowMainThreadQueries()
                .build()

            try {
                // Schema verification + preservation of v1 Phase 4 data
                assertEquals(1, migratedDb.ibadahDao().getTasbihSessionCountOnce())
                assertEquals(1, migratedDb.ibadahDao().getDoaBookmarkCountOnce())
                val oldLog = migratedDb.ibadahDao().getDailyWorshipLogOnce("2026-12-27")
                assertEquals(33, oldLog?.tasbihTotalCount)
                assertTrue(oldLog?.morningDzikirDone == true)

                // Verify new v2 Phase 9 tables work cleanly after migration
                val migratedTracker = WorshipTrackerRepository(migratedDb.ibadahDao(), quranDb.quranDao())
                migratedTracker.setChecklistCompleted("2026-12-28", WorshipItemType.SALAT_SUBUH, true).getOrThrow()
                val detail = migratedTracker.observeDailyDetail("2026-12-28").first()
                assertEquals(1, detail.wajibDoneCount)
            } finally {
                migratedDb.close()
                context.deleteDatabase(dbName)
            }
        }

    @Test
    fun `fresh checklist starts incomplete without auto-completion and persists check uncheck and fasting note`() =
        runBlocking {
            val dateKey = "2026-12-28"
            val initial = trackerRepo.observeDailyDetail(dateKey).first()

            // Must NEVER auto-mark items as completed
            assertEquals(12, initial.totalChecklistCount)
            assertEquals(5, initial.wajibTotalCount)
            assertEquals(7, initial.sunnahTotalCount)
            assertEquals(0, initial.totalDoneCount)
            assertEquals(0, initial.completionPercent)
            assertFalse(initial.hasAnyActivity)
            assertTrue(initial.checklist.none { it.isCompleted })

            // Check Wajib & Sunah items
            trackerRepo.setChecklistCompleted(dateKey, WorshipItemType.SALAT_SUBUH, true).getOrThrow()
            trackerRepo.setChecklistCompleted(dateKey, WorshipItemType.SALAT_ZUHUR, true).getOrThrow()
            trackerRepo.setChecklistCompleted(dateKey, WorshipItemType.SALAT_DUHA, true).getOrThrow()
            trackerRepo.setChecklistCompleted(
                dateKey = dateKey,
                itemType = WorshipItemType.PUASA_SUNAH,
                completed = true,
                note = "Senin–Kamis"
            ).getOrThrow()

            val afterChecks = trackerRepo.observeDailyDetail(dateKey).first()
            assertEquals(2, afterChecks.wajibDoneCount)
            assertEquals(2, afterChecks.sunnahDoneCount)
            assertEquals(4, afterChecks.totalDoneCount)
            assertEquals(33, afterChecks.completionPercent)
            val fasting = afterChecks.sunnahEntries.first { it.itemType == WorshipItemType.PUASA_SUNAH }
            assertTrue(fasting.isCompleted)
            assertEquals("Senin–Kamis", fasting.note)

            // Uncheck item cleanly reverts state & note
            trackerRepo.setChecklistCompleted(dateKey, WorshipItemType.SALAT_DUHA, false).getOrThrow()
            trackerRepo.setChecklistCompleted(dateKey, WorshipItemType.PUASA_SUNAH, false).getOrThrow()

            // Re-open repository on same DB to verify persistent storage
            val reopenedRepo = WorshipTrackerRepository(ibadahDb.ibadahDao(), quranDb.quranDao())
            val afterReopen = reopenedRepo.observeDailyDetail(dateKey).first()
            assertEquals(2, afterReopen.wajibDoneCount)
            assertEquals(0, afterReopen.sunnahDoneCount)
            assertFalse(afterReopen.sunnahEntries.first { it.itemType == WorshipItemType.PUASA_SUNAH }.isCompleted)
            assertEquals("", afterReopen.sunnahEntries.first { it.itemType == WorshipItemType.PUASA_SUNAH }.note)
        }

    @Test
    fun `personal targets support CRUD and automatic daily weekly and monthly period rollovers`() =
        runBlocking {
            val day1 = parseDate("2026-12-28") // Monday
            val day2SameWeekSameMonth = parseDate("2026-12-29") // Tuesday
            val nextWeekNextMonth = parseDate("2027-01-04") // Next Monday in Jan 2027

            val dailyId = trackerRepo.createPersonalTarget(
                title = "Hafalan 5 Ayat",
                description = "Ba'da Subuh",
                period = TargetPeriod.DAILY,
                unit = TargetUnit.AYAHS,
                targetValue = 5,
                linkedSource = TargetLinkedSource.MANUAL,
                now = day1
            ).getOrThrow()

            val weeklyId = trackerRepo.createPersonalTarget(
                title = "Salat Duha Pekanan",
                description = "",
                period = TargetPeriod.WEEKLY,
                unit = TargetUnit.DAYS,
                targetValue = 5,
                linkedSource = TargetLinkedSource.MANUAL,
                now = day1
            ).getOrThrow()

            val monthlyId = trackerRepo.createPersonalTarget(
                title = "Puasa Sunah Bulanan",
                description = "",
                period = TargetPeriod.MONTHLY,
                unit = TargetUnit.DAYS,
                targetValue = 4,
                linkedSource = TargetLinkedSource.MANUAL,
                now = day1
            ).getOrThrow()

            // Edit daily target title & targetValue
            val day1Records = trackerRepo.observeTargetProgressForDate(day1).first()
            val dailyTarget = day1Records.first { it.target.id == dailyId }.target
            val weeklyTarget = day1Records.first { it.target.id == weeklyId }.target
            val monthlyTarget = day1Records.first { it.target.id == monthlyId }.target

            trackerRepo.updatePersonalTarget(
                dailyTarget.copy(title = "Hafalan 3 Ayat", targetValue = 3),
                now = day1
            ).getOrThrow()
            val updatedDailyTarget = trackerRepo.observeTargetProgressForDate(day1).first()
                .first { it.target.id == dailyId }.target
            assertEquals("Hafalan 3 Ayat", updatedDailyTarget.title)
            assertEquals(3, updatedDailyTarget.targetValue)

            // Update progress on Day 1
            trackerRepo.adjustTargetProgress(updatedDailyTarget, +3, referenceDate = day1, now = day1).getOrThrow()
            trackerRepo.adjustTargetProgress(weeklyTarget, +2, referenceDate = day1, now = day1).getOrThrow()
            trackerRepo.adjustTargetProgress(monthlyTarget, +1, referenceDate = day1, now = day1).getOrThrow()

            val day1After = trackerRepo.observeTargetProgressForDate(day1).first()
            assertTrue(day1After.first { it.target.id == dailyId }.isCompleted)
            assertEquals(2, day1After.first { it.target.id == weeklyId }.currentValue)
            assertEquals(1, day1After.first { it.target.id == monthlyId }.currentValue)

            // Day 2 (same week, same month): DAILY resets to 0, WEEKLY & MONTHLY keep progress!
            val day2Progress = trackerRepo.observeTargetProgressForDate(day2SameWeekSameMonth).first()
            assertEquals(0, day2Progress.first { it.target.id == dailyId }.currentValue)
            assertFalse(day2Progress.first { it.target.id == dailyId }.isCompleted)
            assertEquals(2, day2Progress.first { it.target.id == weeklyId }.currentValue)
            assertEquals(1, day2Progress.first { it.target.id == monthlyId }.currentValue)

            // Next week & next month: WEEKLY & MONTHLY both reset cleanly for the new period
            val nextMonthProgress = trackerRepo.observeTargetProgressForDate(nextWeekNextMonth).first()
            assertEquals(0, nextMonthProgress.first { it.target.id == weeklyId }.currentValue)
            assertEquals(0, nextMonthProgress.first { it.target.id == monthlyId }.currentValue)

            // Past Day 1 daily log stays intact for historical inspection
            val day1LogAfterRollover = ibadahDb.ibadahDao()
                .getTargetLogByIdOnce(WorshipTrackerRepository.targetLogId(dailyId, "2026-12-28"))
            assertEquals(3, day1LogAfterRollover?.currentValue)

            // Delete target cleans both target and its logs
            trackerRepo.deletePersonalTarget(dailyId).getOrThrow()
            val afterDelete = trackerRepo.observeTargetProgressForDate(day1).first()
            assertTrue(afterDelete.none { it.target.id == dailyId })
        }

    @Test
    fun `quran integration syncs real ayahs and pages without duplicating repeated reads`() =
        runBlocking {
            val today = parseDate("2026-12-28")
            val dateKey = WorshipTrackerRepository.localDateKey(today)

            val pagesTargetId = trackerRepo.createPersonalTarget(
                title = "Tilawah 2 Halaman",
                description = "",
                period = TargetPeriod.DAILY,
                unit = TargetUnit.PAGES,
                targetValue = 2,
                linkedSource = TargetLinkedSource.QURAN_PAGES,
                now = today
            ).getOrThrow()

            val ayahsTargetId = trackerRepo.createPersonalTarget(
                title = "Baca 5 Ayat",
                description = "",
                period = TargetPeriod.DAILY,
                unit = TargetUnit.AYAHS,
                targetValue = 5,
                linkedSource = TargetLinkedSource.QURAN_AYAHS,
                now = today
            ).getOrThrow()

            val dzikirTargetId = trackerRepo.createPersonalTarget(
                title = "Zikir 3 Kali",
                description = "",
                period = TargetPeriod.DAILY,
                unit = TargetUnit.TIMES,
                targetValue = 3,
                linkedSource = TargetLinkedSource.DZIKIR_COUNT,
                now = today
            ).getOrThrow()

            val alBaqarah = SurahInfo(
                number = 2,
                nameArabic = "البقرة",
                nameLatin = "Al-Baqarah",
                nameMeaning = "Sapi Betina",
                versesCount = 286,
                revelationType = RevelationType.MADANIYAH,
                bismillahPre = true,
                sourceName = "Test"
            )
            val batch1 = (1..5).map { ayahNum ->
                AyahItem(
                    surahNumber = 2,
                    ayahNumber = ayahNum,
                    globalAyahNumber = 7 + ayahNum,
                    arabicText = "آية $ayahNum",
                    translationId = "Terjemah $ayahNum",
                    transliteration = "",
                    juz = 1,
                    page = if (ayahNum <= 3) 2 else 3,
                    sourceName = "Test"
                )
            }

            // Record initial 5 ayahs across pages 2 & 3
            trackerRepo.recordQuranAyahsRead(alBaqarah, batch1, now = today).getOrThrow()
            // Re-record overlapping ayahs 3..5 (e.g. re-opening Surah from another navigation tab)
            trackerRepo.recordQuranAyahsRead(alBaqarah, batch1.drop(2), now = today).getOrThrow()

            val detail = trackerRepo.observeDailyDetail(dateKey).first()
            assertEquals(5, detail.quranSummary.distinctAyahsRead)
            assertEquals(2, detail.quranSummary.distinctPagesRead)
            assertEquals("Al-Baqarah", detail.quranSummary.lastSurahName)

            val targetsAfterQuran = trackerRepo.observeTargetProgressForDate(today).first()
            val pagesProgress = targetsAfterQuran.first { it.target.id == pagesTargetId }
            val ayahsProgress = targetsAfterQuran.first { it.target.id == ayahsTargetId }
            assertEquals(2, pagesProgress.currentValue)
            assertTrue(pagesProgress.isCompleted)
            assertEquals(5, ayahsProgress.currentValue)
            assertTrue(ayahsProgress.isCompleted)

            // Tasbih counts via IbadahRepository sync into DZIKIR_COUNT target
            repeat(3) { ibadahRepo.incrementTasbihCount(now = today).getOrThrow() }
            val dzikirProgress = trackerRepo.observeTargetProgressForDate(today).first()
                .first { it.target.id == dzikirTargetId }
            assertEquals(3, dzikirProgress.currentValue)
            assertTrue(dzikirProgress.isCompleted)
        }

    @Test
    fun `calendar and analytics report accurate totals and empty state without mock numbers`() =
        runBlocking {
            val dec28 = parseDate("2026-12-28")
            val emptyAnalytics = trackerRepo.observeAnalyticsSummary(dec28).first()
            assertFalse(emptyAnalytics.hasAnyData)
            assertEquals(0, emptyAnalytics.totalRecordedActivities)
            assertEquals(0, emptyAnalytics.totalWajibCompleted)
            assertEquals(0, emptyAnalytics.totalTilawahAyahs)
            assertEquals(7, emptyAnalytics.weeklyPoints.size)
            assertEquals(4, emptyAnalytics.monthlyBucketPoints.size)

            // Record real worship & Quran entries on 27 and 28 Dec 2026
            trackerRepo.setChecklistCompleted("2026-12-27", WorshipItemType.SALAT_SUBUH, true, now = parseDate("2026-12-27")).getOrThrow()
            trackerRepo.setChecklistCompleted("2026-12-28", WorshipItemType.SALAT_SUBUH, true, now = dec28).getOrThrow()
            trackerRepo.setChecklistCompleted("2026-12-28", WorshipItemType.SALAT_ZUHUR, true, now = dec28).getOrThrow()
            trackerRepo.setChecklistCompleted("2026-12-28", WorshipItemType.PUASA_SUNAH, true, note = "Senin", now = dec28).getOrThrow()

            val monthDays = trackerRepo.observeMonthCalendar(2026, 12).first()
            assertEquals(31, monthDays.size)
            val day27 = monthDays.first { it.dateKey == "2026-12-27" }
            val day28 = monthDays.first { it.dateKey == "2026-12-28" }
            assertEquals(1, day27.completedCount)
            assertEquals(1, day27.wajibDoneCount)
            assertEquals(3, day28.completedCount)
            assertEquals(2, day28.wajibDoneCount)
            assertTrue(day28.fastingDone)

            val populated = trackerRepo.observeAnalyticsSummary(dec28).first()
            assertTrue(populated.hasAnyData)
            assertEquals(4, populated.totalRecordedActivities)
            assertEquals(3, populated.totalWajibCompleted)
            assertEquals(1, populated.totalFastingDays)
        }

    @Test
    fun `worship today tab displays wajib distinction, hijri date, and toggles check items in light mode`() {
        var toggledItem: Pair<WorshipItemType, Boolean>? = null
        val detail = DailyWorshipDetail(
            dateKey = "2026-12-28",
            gregorianDate = "Senin, 28 Desember 2026",
            hijriDate = "18 Rajab 1448 H",
            checklist = WorshipItemType.entries.map { type ->
                WorshipChecklistEntry(
                    dateKey = "2026-12-28",
                    itemType = type,
                    isCompleted = type == WorshipItemType.SALAT_SUBUH
                )
            },
            quranSummary = QuranDailyReadSummary(
                dateKey = "2026-12-28",
                distinctAyahsRead = 7,
                distinctPagesRead = 1,
                lastSurahNumber = 1,
                lastSurahName = "Al-Fatihah",
                lastAyahNumber = 7
            )
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                WorshipTodayTabContent(
                    detail = detail,
                    targets = emptyList(),
                    onToggleItem = { item, next -> toggledItem = item to next },
                    onEditFastingNote = {},
                    onOpenQuranTab = {},
                    onOpenSurah = { _, _ -> },
                    onOpenTargetsTab = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Senin, 28 Desember 2026").assertIsDisplayed()
        composeTestRule.onNodeWithText("18 Rajab 1448 H").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tracker_wajib_count").assertTextEquals("1/5")
        composeTestRule.onNodeWithTag("tracker_sunnah_count").assertTextEquals("0/7")
        composeTestRule.onNodeWithTag("tracker_today_list")
            .performScrollToNode(hasTestTag("checklist_item_salat_zuhur"))
        composeTestRule.onNodeWithTag("checklist_item_salat_zuhur").performClick()
        assertEquals(WorshipItemType.SALAT_ZUHUR to true, toggledItem)
    }

    @Test
    fun `targets tab renders and opens creation flow in dark mode`() {
        var addTargetClicked = false

        val target = PersonalWorshipTarget(
            id = 10L,
            title = "Tilawah Harian",
            period = TargetPeriod.DAILY,
            unit = TargetUnit.PAGES,
            targetValue = 4,
            linkedSource = TargetLinkedSource.MANUAL
        )
        val record = PersonalTargetProgressRecord(
            target = target,
            periodKey = "2026-12-28",
            currentValue = 2,
            isCompleted = false
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                WorshipTargetsTabContent(
                    targets = listOf(record),
                    onCreateClick = { addTargetClicked = true },
                    onCreateFromTemplate = {},
                    onEditTarget = {},
                    onDeleteTarget = {},
                    onAdjustProgress = { _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tracker_targets_list")
            .performScrollToNode(hasText("Tilawah Harian"))
        composeTestRule.onNodeWithText("Tilawah Harian").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tracker_targets_list")
            .performScrollToNode(hasTestTag("targets_add_button"))
        composeTestRule.onNodeWithTag("targets_add_button").performClick()
        assertTrue(addTargetClicked)
    }

    @Test
    fun `calendar tab displays month grid and handles date selection in dark mode`() {
        var selectedCalendarDay: String? = null

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                WorshipCalendarTabContent(
                    year = 2026,
                    monthOneBased = 12,
                    calendarDays = (1..31).map { d ->
                        CalendarDaySummary(
                            dateKey = String.format(Locale.US, "2026-12-%02d", d),
                            dayOfMonth = d,
                            completedCount = if (d == 28) 3 else 0,
                            wajibDoneCount = if (d == 28) 2 else 0,
                            quranAyahsRead = 0,
                            tasbihCount = 0,
                            fastingDone = false
                        )
                    },
                    selectedDateKey = "2026-12-28",
                    selectedDetail = DailyWorshipDetail(
                        dateKey = "2026-12-28",
                        gregorianDate = "Senin, 28 Desember 2026",
                        hijriDate = "18 Rajab 1448 H",
                        checklist = WorshipItemType.entries.map {
                            WorshipChecklistEntry("2026-12-28", it, it == WorshipItemType.SALAT_SUBUH)
                        },
                        quranSummary = QuranDailyReadSummary("2026-12-28")
                    ),
                    analytics = WorshipAnalyticsSummary(),
                    onShiftMonth = {},
                    onSelectDate = { selectedCalendarDay = it }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calendar_day_2026-12-15").performClick()
        assertEquals("2026-12-15", selectedCalendarDay)
    }

    @Test
    fun `analytics tab renders populated charts and empty state in dark mode`() {
        val populatedAnalytics = WorshipAnalyticsSummary(
            weeklyPoints = (1..7).map { i ->
                AnalyticsChartPoint("d$i", "H$i", completedItems = i, completionPercent = i * 10, quranAyahs = i, dzikirCount = 10)
            },
            monthlyBucketPoints = (1..4).map { w ->
                AnalyticsChartPoint("W$w", "Mgg $w", completedItems = w * 3, completionPercent = w * 20, quranAyahs = w * 5, dzikirCount = 33)
            },
            weeklyComparison = PeriodComparisonSummary("7 Hari Terakhir", "7 Hari Sebelumnya", 45, 30, 38, 25),
            monthlyComparison = PeriodComparisonSummary("Bulan Ini", "Bulan Lalu", 40, 20, 120, 60),
            totalRecordedActivities = 42,
            totalWajibCompleted = 30,
            totalTilawahAyahs = 50,
            totalTilawahPages = 6,
            totalDzikirCount = 198,
            totalFastingDays = 2,
            targetsAchievedCount = 1,
            activeTargetsCount = 2
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                WorshipAnalyticsTabContent(analytics = populatedAnalytics)
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("analytics_total_activities").assertTextEquals("42")
        composeTestRule.onNodeWithTag("tracker_analytics_list")
            .performScrollToNode(hasTestTag("analytics_weekly_canvas"))
        composeTestRule.onNodeWithTag("analytics_weekly_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tracker_analytics_list")
            .performScrollToNode(hasTestTag("analytics_monthly_canvas"))
        composeTestRule.onNodeWithTag("analytics_monthly_canvas").assertIsDisplayed()
    }

    @Test
    fun `analytics tab shows honest empty state when database has no records`() {
        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                WorshipAnalyticsTabContent(analytics = WorshipAnalyticsSummary())
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("analytics_total_activities").assertTextEquals("0")
        composeTestRule.onNodeWithTag("tracker_analytics_list")
            .performScrollToNode(hasTestTag("analytics_empty_state"))
        composeTestRule.onNodeWithTag("analytics_empty_state").assertIsDisplayed()
    }

    @Test
    fun `ibadah hub hero card routes cleanly to daily worship tracker`() {
        var openedTracker = false
        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                IbadahScreen(
                    contentBottomPadding = 24.dp,
                    onOpenWorshipTracker = { openedTracker = true },
                    onOpenTasbih = {},
                    onOpenDzikir = {},
                    onOpenDoaLibrary = {},
                    onOpenStats = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ibadah_list")
            .performScrollToNode(hasTestTag("ibadah_hero_worship_tracker"))
        composeTestRule.onNodeWithTag("ibadah_hero_worship_tracker").performClick()
        assertTrue(openedTracker)
    }

    private fun parseDate(dateKey: String): Date {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey)!!
        return java.util.Calendar.getInstance().apply {
            time = parsed
            set(java.util.Calendar.HOUR_OF_DAY, 12)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.time
    }
}
