package com.example

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.audio.QuranAudioPlayerManager
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.model.ArabicHideLevel
import com.example.core.model.AudioPlayerState
import com.example.core.model.AudioRepeatMode
import com.example.core.model.AyahItem
import com.example.core.model.KhatamDailyLog
import com.example.core.model.KhatamPlan
import com.example.core.model.KhatamPlanStatus
import com.example.core.model.KhatamPlanType
import com.example.core.model.MemorizationProgressItem
import com.example.core.model.MemorizationStatus
import com.example.core.model.QuranBookmark
import com.example.core.model.QuranMushafStructure
import com.example.core.model.QuranReaderSettings
import com.example.core.model.ReciterOption
import com.example.core.model.RevelationType
import com.example.core.model.SurahInfo
import com.example.core.model.TafsirSourceOption
import com.example.core.model.TajweedRuleType
import com.example.core.model.ThemeMode
import com.example.core.model.WorshipItemType
import com.example.core.util.TajweedParser
import com.example.data.local.AyahTafsirEntity
import com.example.data.local.AyahTajweedEntity
import com.example.data.local.HadithDatabase
import com.example.data.local.HadithSettingsRepository
import com.example.data.local.IbadahDatabase
import com.example.data.local.IbadahSettingsRepository
import com.example.data.local.PrayerDatabase
import com.example.data.local.PrayerSettingsRepository
import com.example.data.local.QuranDatabase
import com.example.data.local.QuranSettingsRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.AlQuranAyahDto
import com.example.data.remote.AlQuranCloudApiService
import com.example.data.remote.AlQuranEditionDto
import com.example.data.remote.AlQuranEditionsResponse
import com.example.data.remote.AlQuranSearchResponse
import com.example.data.remote.AlQuranSingleEditionResponse
import com.example.data.remote.AlQuranSurahEditionDataDto
import com.example.data.remote.AlQuranSurahListResponse
import com.example.data.remote.QuranComApiService
import com.example.data.remote.QuranComChapterDto
import com.example.data.remote.QuranComChaptersResponse
import com.example.data.remote.QuranComTafsirEntryDto
import com.example.data.remote.QuranComTafsirsResponse
import com.example.data.remote.QuranComTajweedResponse
import com.example.data.remote.QuranComTajweedVerseDto
import com.example.data.remote.QuranComTranslatedNameDto
import com.example.data.repository.QuranProRepository
import com.example.data.repository.QuranRepository
import com.example.data.repository.StorageManagerRepository
import com.example.data.repository.TodayKhatamRecommendation
import com.example.data.repository.WorshipTrackerRepository
import com.example.ui.screens.quran.KhatamPlanContent
import com.example.ui.screens.quran.KhatamPlanUiState
import com.example.ui.screens.quran.MemorizationContent
import com.example.ui.screens.quran.MemorizationUiState
import com.example.ui.screens.quran.ReaderSettingsSheet
import com.example.ui.screens.quran.maskArabicTextForMemorization
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranProTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var quranDb: QuranDatabase
    private lateinit var ibadahDb: IbadahDatabase
    private lateinit var hadithDb: HadithDatabase
    private lateinit var prayerDb: PrayerDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        quranDb = Room.inMemoryDatabaseBuilder(context, QuranDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        ibadahDb = Room.inMemoryDatabaseBuilder(context, IbadahDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        hadithDb = Room.inMemoryDatabaseBuilder(context, HadithDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prayerDb = Room.inMemoryDatabaseBuilder(context, PrayerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        quranDb.close()
        ibadahDb.close()
        hadithDb.close()
        prayerDb.close()
        File(context.filesDir, "quran_audio").deleteRecursively()
    }

    @Test
    fun `quran migration 2 to 3 preserves legacy bookmarks and creates phase 10 tables`() {
        val dbName = "test_quran_v2_v3_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `surahs` (`number` INTEGER NOT NULL, `nameArabic` TEXT NOT NULL, `nameLatin` TEXT NOT NULL, `nameMeaning` TEXT NOT NULL, `versesCount` INTEGER NOT NULL, `revelationType` TEXT NOT NULL, `bismillahPre` INTEGER NOT NULL, `sourceName` TEXT NOT NULL, PRIMARY KEY(`number`))"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `ayahs` (`surahNumber` INTEGER NOT NULL, `ayahNumber` INTEGER NOT NULL, `globalAyahNumber` INTEGER NOT NULL, `arabicText` TEXT NOT NULL, `translationId` TEXT NOT NULL, `transliteration` TEXT NOT NULL, `juz` INTEGER NOT NULL, `page` INTEGER NOT NULL, `sourceName` TEXT NOT NULL, PRIMARY KEY(`surahNumber`, `ayahNumber`))"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `quran_bookmarks` (`id` TEXT NOT NULL, `surahNumber` INTEGER NOT NULL, `ayahNumber` INTEGER NOT NULL, `surahNameLatin` TEXT NOT NULL, `surahNameArabic` TEXT NOT NULL, `arabicText` TEXT NOT NULL, `translationId` TEXT NOT NULL, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `reading_history` (`surahNumber` INTEGER NOT NULL, `ayahNumber` INTEGER NOT NULL, `surahNameLatin` TEXT NOT NULL, `surahNameArabic` TEXT NOT NULL, `versesCount` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`surahNumber`))"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `sync_metadata` (`id` TEXT NOT NULL, `lastSyncedAtMillis` INTEGER, `status` TEXT NOT NULL, `lastError` TEXT NOT NULL, `details` TEXT NOT NULL, PRIMARY KEY(`id`))"
                        )
                        db.execSQL(
                            "INSERT INTO quran_bookmarks VALUES ('2:255', 2, 255, 'Al-Baqarah', 'البقرة', 'الله لا إله إلا هو', 'Ayat Kursi', 'Murojaah pagi', 99999)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val db = helper.writableDatabase
        QuranDatabase.MIGRATION_2_3.migrate(db)

        db.query("SELECT id, note, collectionName, label FROM quran_bookmarks WHERE id = '2:255'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Murojaah pagi", cursor.getString(1))
            assertEquals("Favorit", cursor.getString(2))
            assertEquals("", cursor.getString(3))
        }

        val tables = listOf(
            "ayah_tafsirs",
            "ayah_tajweed",
            "memorization_progress",
            "khatam_plans",
            "khatam_daily_logs"
        )
        tables.forEach { table ->
            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { cursor ->
                assertTrue("Expected table $table to exist", cursor.moveToFirst())
            }
        }
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `tajweed parser parses verified markup accurately and strips verse end marker`() {
        val quranComHtml =
            """<tajweed class=ghunnah>إِنَّ</tajweed> <tajweed class=qalaqah>قَدْ</tajweed> <span class=end>١</span>"""
        val segments = TajweedParser.parseSegments(quranComHtml)
        assertEquals(TajweedRuleType.GHUNNAH, segments.first { it.rule != null }.rule)
        assertTrue(segments.any { it.rule == TajweedRuleType.QALQALAH && it.text == "قَدْ" })
        assertFalse(segments.any { it.text.contains("١") })

        val bracketSample = "[g[ثُمَّ]] [i[مِنۢ]]"
        val bracketSegments = TajweedParser.parseSegments(bracketSample)
        assertEquals(TajweedRuleType.GHUNNAH, bracketSegments.first { it.text == "ثُمَّ" }.rule)
        assertEquals(TajweedRuleType.IQLAB, bracketSegments.first { it.text == "مِنۢ" }.rule)

        val formattedTafsir = TajweedParser.formatTafsirPlainText("<h1>Judul</h1><p>Isi &amp; makna</p>")
        assertEquals("Judul\n\nIsi & makna", formattedTafsir)
    }

    @Test
    fun `tafsir and tajweed load from API cache locally and return failure when empty and offline`() = runBlocking {
        val onlineRepo = QuranRepository(
            quranDb.quranDao(),
            FakeProQuranComApi(shouldFail = false),
            FakeProAlQuranCloudApi(shouldFail = false)
        )

        val tafsirResult = onlineRepo.ensureSurahTafsirLoaded(1, TafsirSourceOption.MUNTAKHAB_ID)
        assertTrue(tafsirResult.isSuccess)
        val cachedTafsir = onlineRepo.getCachedTafsirForAyah(1, 1, TafsirSourceOption.MUNTAKHAB_ID.key)
        assertNotNull(cachedTafsir)
        assertTrue(cachedTafsir!!.tafsirText.contains("Al-Muntakhab"))
        assertTrue(cachedTafsir.referenceUrl.startsWith("https://"))

        val tajweedResult = onlineRepo.ensureSurahTajweedLoaded(1)
        assertTrue(tajweedResult.isSuccess)
        assertEquals(1, tajweedResult.getOrThrow().size)

        // Offline repo serves cached data for Surah 1, fails honestly for uncached Surah 3
        val offlineRepo = QuranRepository(
            quranDb.quranDao(),
            FakeProQuranComApi(shouldFail = true),
            FakeProAlQuranCloudApi(shouldFail = true)
        )
        assertTrue(offlineRepo.ensureSurahTafsirLoaded(1, TafsirSourceOption.MUNTAKHAB_ID).isSuccess)
        assertTrue(offlineRepo.ensureSurahTafsirLoaded(3, TafsirSourceOption.JALALAYN_ID).isFailure)
        assertTrue(offlineRepo.ensureSurahTajweedLoaded(3).isFailure)
    }

    @Test
    fun `search supports offline arabic transliteration translation and bookmark collections`() = runBlocking {
        val onlineRepo = QuranRepository(
            quranDb.quranDao(),
            FakeProQuranComApi(shouldFail = false),
            FakeProAlQuranCloudApi(shouldFail = false)
        )
        val surahs = onlineRepo.ensureSurahsLoaded().getOrThrow()
        val ayahs = onlineRepo.ensureSurahAyahsLoaded(1).getOrThrow()

        // Query cached transliteration & Arabic while offline
        val offlineRepo = QuranRepository(
            quranDb.quranDao(),
            FakeProQuranComApi(shouldFail = true),
            FakeProAlQuranCloudApi(shouldFail = true)
        )
        val translitHits = offlineRepo.searchVerses("Bismillaahir").getOrThrow()
        assertEquals(1, translitHits.size)
        assertEquals(1, translitHits[0].surahNumber)

        val arabicHits = offlineRepo.searchVerses("ٱلرَّحْمَٰنِ").getOrThrow()
        assertEquals(1, arabicHits.size)

        // Bookmark with collection, label, note
        onlineRepo.toggleBookmark(
            surah = surahs.first(),
            ayah = ayahs.first(),
            note = "Pembuka Al-Qur'an",
            collectionName = "Hafalan",
            label = "Penting"
        )
        val bookmarks = onlineRepo.bookmarksFlow.first()
        assertEquals(1, bookmarks.size)
        assertEquals("Hafalan", bookmarks[0].collectionName)
        assertEquals("Penting", bookmarks[0].label)

        onlineRepo.updateBookmarkDetails(
            bookmark = bookmarks[0],
            note = "Doa sehari-hari",
            collectionName = "Doa & Dzikir",
            label = "Utama"
        )
        val updated = onlineRepo.bookmarksFlow.first().first()
        assertEquals("Doa & Dzikir", updated.collectionName)
        assertEquals("Utama", updated.label)
        assertEquals("Doa sehari-hari", updated.note)
    }

    @Test
    fun `memorization repository saves updates cycles statuses and masks arabic cleanly`() = runBlocking {
        val worshipRepo = WorshipTrackerRepository(ibadahDb.ibadahDao(), quranDb.quranDao())
        val proRepo = QuranProRepository(quranDb.quranDao(), worshipRepo)
        val fatihah = SurahInfo(1, "الفاتحة", "Al-Fatihah", "Pembukaan", 7, RevelationType.MAKKIYAH, false, "Test")

        val saved = proRepo.saveMemorizationProgress(
            surah = fatihah,
            startAyah = 1,
            endAyah = 7,
            status = MemorizationStatus.SEDANG_DIHAFAL,
            notes = "Perhatikan mad aridh"
        ).getOrThrow()

        assertEquals("1:1-7", saved.id)
        assertEquals(MemorizationStatus.SEDANG_DIHAFAL, saved.status)

        proRepo.updateMemorizationStatus(saved, MemorizationStatus.SUDAH_LANCAR, notes = "Sudah lancar mutqin")
        val all = proRepo.observeAllMemorizationProgress().first()
        assertEquals(1, all.size)
        assertEquals(MemorizationStatus.SUDAH_LANCAR, all[0].status)
        assertEquals("Sudah lancar mutqin", all[0].notes)

        proRepo.deleteMemorizationProgress(saved.id)
        assertTrue(proRepo.observeAllMemorizationProgress().first().isEmpty())

        // Progressive Arabic masking test
        val sample = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        assertEquals(sample, maskArabicTextForMemorization(sample, ArabicHideLevel.SHOW_ALL))
        assertEquals("••••••••••••", maskArabicTextForMemorization(sample, ArabicHideLevel.HIDE_ALL))
        assertTrue(maskArabicTextForMemorization(sample, ArabicHideLevel.FIRST_WORD_ONLY).startsWith("بِسْمِ ••••"))
        assertTrue(maskArabicTextForMemorization(sample, ArabicHideLevel.HIDE_ENDING).contains("••••"))
    }

    @Test
    fun `khatam plan calculates recommendation avoids duplicate counting and syncs worship tracker`() = runBlocking {
        val worshipRepo = WorshipTrackerRepository(ibadahDb.ibadahDao(), quranDb.quranDao())
        val proRepo = QuranProRepository(quranDb.quranDao(), worshipRepo)
        val fatihah = SurahInfo(1, "الفاتحة", "Al-Fatihah", "Pembukaan", 7, RevelationType.MAKKIYAH, false, "Test")
        val baqarah = SurahInfo(2, "البقرة", "Al-Baqarah", "Sapi Betina", 286, RevelationType.MADANIYAH, true, "Test")

        val plan = proRepo.createOrUpdateKhatamPlan(
            planType = KhatamPlanType.KHATAM_30,
            startDateKey = "2026-12-28"
        ).getOrThrow()
        assertEquals(604, plan.totalPages)
        assertEquals(21, plan.pagesPerDayTarget)

        val logsBefore = proRepo.observeKhatamDailyLogs().first()
        val rec = proRepo.buildTodayRecommendation(plan, logsBefore, listOf(fatihah, baqarah), dateKey = "2026-12-28")
        assertEquals(1, rec.targetStartPage)
        assertEquals(21, rec.targetEndPage)
        assertFalse(rec.alreadyCompletedToday)

        // Mark completed once
        val updatedOnce = proRepo.markTodayKhatamCompleted(listOf(fatihah, baqarah), dateKey = "2026-12-28").getOrThrow()
        assertEquals(21, updatedOnce.completedPages)

        // Calling again same dateKey must NOT double count
        val updatedTwice = proRepo.markTodayKhatamCompleted(listOf(fatihah, baqarah), dateKey = "2026-12-28").getOrThrow()
        assertEquals(21, updatedTwice.completedPages)

        // Worship Tracker TILAWAH_QURAN checklist item must be marked completed
        val checklist = ibadahDb.ibadahDao().observeChecklistForDate("2026-12-28").first()
        assertTrue(checklist.any { it.itemId == WorshipItemType.TILAWAH_QURAN.id && it.isCompleted })

        // Pause and resume
        proRepo.setKhatamPlanStatus(KhatamPlanStatus.PAUSED)
        assertEquals(KhatamPlanStatus.PAUSED, proRepo.observeActiveKhatamPlan().first()?.status)
        proRepo.setKhatamPlanStatus(KhatamPlanStatus.ACTIVE)
        assertEquals(KhatamPlanStatus.ACTIVE, proRepo.observeActiveKhatamPlan().first()?.status)
    }

    @Test
    fun `audio range repeat and local file inspection delete cleanly`() {
        val repo = QuranRepository(
            quranDb.quranDao(),
            FakeProQuranComApi(shouldFail = false),
            FakeProAlQuranCloudApi(shouldFail = false)
        )
        val audioManager = QuranAudioPlayerManager(repo, context, connectivityObserver = null)
        val ayahs = listOf(
            AyahItem(1, 1, 1, "بِسْمِ", "Dengan nama Allah", "Bismillah", 1, 1, "Test"),
            AyahItem(1, 2, 2, "ٱلْحَمْدُ", "Segala puji", "Alhamdulillah", 1, 1, "Test"),
            AyahItem(1, 3, 3, "ٱلرَّحْمَٰنِ", "Maha Pengasih", "Ar-Rahman", 1, 1, "Test")
        )

        val cacheDir = File(context.filesDir, "quran_audio/${ReciterOption.ALAFASY.id}")
        cacheDir.mkdirs()
        File(cacheDir, "1.mp3").writeBytes(ByteArray(2048) { 1 })
        File(cacheDir, "2.mp3").writeBytes(ByteArray(3072) { 2 })

        val status = audioManager.inspectSurahAudioStatus(1, ayahs, ReciterOption.ALAFASY)
        assertEquals(2, status.cachedAyahAudioCount)
        assertEquals(3, status.totalAyahCount)
        assertEquals(5120L, status.actualSizeBytes)
        assertFalse(status.isFullyDownloaded)

        val freed = audioManager.deleteSurahAudio(ayahs, ReciterOption.ALAFASY)
        assertEquals(5120L, freed)
        assertEquals(0, audioManager.inspectSurahAudioStatus(1, ayahs, ReciterOption.ALAFASY).cachedAyahAudioCount)

        // Repeat range state
        val fatihah = SurahInfo(1, "الفاتحة", "Al-Fatihah", "Pembukaan", 7, RevelationType.MAKKIYAH, false, "Test")
        audioManager.playAyahRange(fatihah, ayahs, 1, 2, ReciterOption.ALAFASY, 1.0f)
        assertEquals(AudioRepeatMode.REPEAT_RANGE, audioManager.state.value.repeatMode)
        assertTrue(audioManager.state.value.hasActiveRange)
        assertEquals(1, audioManager.state.value.rangeStartAyah)
        assertEquals(2, audioManager.state.value.rangeEndAyah)
        audioManager.clearRepeatRange()
        assertEquals(AudioRepeatMode.NONE, audioManager.state.value.repeatMode)
        audioManager.stop()
    }

    @Test
    fun `clear content cache clears tafsir and tajweed while preserving memorization khatam and bookmarks`() = runBlocking {
        val worshipRepo = WorshipTrackerRepository(ibadahDb.ibadahDao(), quranDb.quranDao())
        val proRepo = QuranProRepository(quranDb.quranDao(), worshipRepo)
        val quranRepo = QuranRepository(
            quranDb.quranDao(),
            FakeProQuranComApi(shouldFail = false),
            FakeProAlQuranCloudApi(shouldFail = false)
        )
        val surahs = quranRepo.ensureSurahsLoaded().getOrThrow()
        val ayahs = quranRepo.ensureSurahAyahsLoaded(1).getOrThrow()
        quranRepo.toggleBookmark(surahs.first(), ayahs.first(), note = "Penting", collectionName = "Hafalan", label = "Wajib")
        quranDb.quranDao().insertTafsirs(
            listOf(AyahTafsirEntity(1, 1, TafsirSourceOption.MUNTAKHAB_ID.key, "Muntakhab", "ID", "Tafsir...", "https://alquran.cloud", 1L))
        )
        quranDb.quranDao().insertTajweedItems(
            listOf(AyahTajweedEntity(1, 1, "<tajweed class=ghunnah>إِنَّ</tajweed>", "Quran.com", 1L))
        )
        proRepo.saveMemorizationProgress(surahs.first(), 1, 7, MemorizationStatus.SEDANG_DIHAFAL, "Catatan hafalan")
        proRepo.createOrUpdateKhatamPlan(KhatamPlanType.KHATAM_30)

        val storageRepo = StorageManagerRepository(
            context = context,
            quranDao = quranDb.quranDao(),
            hadithDao = hadithDb.hadithDao(),
            ibadahDao = ibadahDb.ibadahDao(),
            prayerDao = prayerDb.prayerDao(),
            userPreferencesRepository = UserPreferencesRepository(context),
            quranSettingsRepository = QuranSettingsRepository(context),
            hadithSettingsRepository = HadithSettingsRepository(context),
            ibadahSettingsRepository = IbadahSettingsRepository(context),
            prayerSettingsRepository = PrayerSettingsRepository(context)
        )

        storageRepo.clearContentCachePreservingUserData().getOrThrow()

        assertTrue(quranDb.quranDao().getTafsirsForSurahOnce(1, TafsirSourceOption.MUNTAKHAB_ID.key).isEmpty())
        assertTrue(quranDb.quranDao().getTajweedBySurahOnce(1).isEmpty())
        assertEquals(1, quranDb.quranDao().getBookmarkCountOnce())
        assertEquals(1, proRepo.observeAllMemorizationProgress().first().size)
        assertNotNull(proRepo.observeActiveKhatamPlan().first())
    }

    @Test
    fun `memorization screen displays controls and triggers loop and peek in light theme`() {
        var loopClicked = false
        var peekClicked = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                MemorizationContent(
                    uiState = MemorizationUiState(
                        selectedSurahNumber = 1,
                        selectedSurah = SurahInfo(1, "الفاتحة", "Al-Fatihah", "Pembukaan", 7, RevelationType.MAKKIYAH, false, "Test"),
                        allAyahsInSurah = listOf(
                            AyahItem(1, 1, 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "Dengan nama Allah...", "Bismillaah", 1, 1, "Test")
                        ),
                        startAyah = 1,
                        endAyah = 1,
                        hideLevel = ArabicHideLevel.HIDE_ALL,
                        isLoading = false
                    ),
                    allSurahs = emptyList(),
                    savedItems = emptyList(),
                    arabicFontSizeSp = 28f,
                    audioState = AudioPlayerState(),
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onSelectSurah = {},
                    onUpdateRange = { _, _ -> },
                    onSetHideLevel = {},
                    onSetHideTranslation = {},
                    onToggleRevealAyah = { peekClicked = true },
                    onSetStatus = {},
                    onNotesChange = {},
                    onSaveProgress = {},
                    onLoadSavedItem = {},
                    onCycleSavedStatus = {},
                    onDeleteSavedItem = {},
                    onPlayRangeLoop = { loopClicked = true },
                    onLoopSingleAyah = {},
                    onRetryLoad = {},
                    onOpenReader = { _, _ -> },
                    onToggleAudioPlayPause = {},
                    onPreviousAyah = {},
                    onNextAyah = {},
                    onNextSurahAudio = {},
                    onCycleRepeatMode = {},
                    onCyclePlaybackSpeed = {},
                    onSelectReciter = {},
                    onSeekAudioTo = {},
                    onStopAudio = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("memorization_loop_range_button").performClick()
        composeTestRule.onNodeWithTag("memorization_lazy_list")
            .performScrollToNode(hasTestTag("memo_peek_1"))
        composeTestRule.onNodeWithTag("memo_peek_1").assertIsDisplayed().performClick()

        assertTrue(loopClicked)
        assertTrue(peekClicked)
    }

    @Test
    fun `khatam plan screen displays progress recommendation and triggers completion in dark theme`() {
        var markTodayClicked = false

        val plan = KhatamPlan(
            title = "Khatam 30 Hari",
            planType = KhatamPlanType.KHATAM_30,
            totalDays = 30,
            startDateKey = "2026-12-28",
            completedPages = 21,
            status = KhatamPlanStatus.ACTIVE
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.DARK) {
                KhatamPlanContent(
                    uiState = KhatamPlanUiState(
                        activePlan = plan,
                        recommendation = TodayKhatamRecommendation(
                            dateKey = "2026-12-28",
                            targetStartPage = 22,
                            targetEndPage = 42,
                            rangeLabel = "Hal. 22–42 (Juz 2 • QS. Al-Baqarah)",
                            recommendedSurahNumber = 2,
                            pagesTargetToday = 21,
                            alreadyCompletedToday = false
                        ),
                        dailyLogs = listOf(
                            KhatamDailyLog("2026-12-27", 1L, 1, 21, "Hal. 1–21 (Juz 1)", true, 21, 100L)
                        )
                    ),
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onCreateOrUpdatePlan = { _, _, _ -> },
                    onMarkTodayCompleted = { markTodayClicked = true },
                    onTogglePauseResume = {},
                    onUpdateCompletedPages = {},
                    onDeletePlan = {},
                    onOpenSurah = { _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("khatam_active_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("khatam_lazy_list")
            .performScrollToNode(hasTestTag("khatam_today_card"))
        composeTestRule.onNodeWithTag("khatam_today_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hal. 22–42 (Juz 2 • QS. Al-Baqarah)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("khatam_mark_today_button").performScrollTo().performClick()

        assertTrue(markTodayClicked)
    }

    @Test
    fun `reader settings sheet toggles phase 10 controls`() {
        var focusToggled = false
        var tajweedToggled = false

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                ReaderSettingsSheet(
                    settings = QuranReaderSettings(),
                    onDismiss = {},
                    onArabicFontSizeChange = {},
                    onTranslationFontSizeChange = {},
                    onArabicFontChange = {},
                    onVerseSpacingChange = {},
                    onShowTranslationChange = {},
                    onShowTransliterationChange = {},
                    onTranslationOnlyChange = {},
                    onReaderThemeChange = {},
                    onReciterChange = {},
                    onFocusModeChange = { focusToggled = true },
                    onShowTajweedChange = { tajweedToggled = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("setting_switch_focus_mode").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("setting_switch_tajweed").performScrollTo().performClick()
        assertTrue(focusToggled)
        assertTrue(tajweedToggled)
    }

    private class FakeProQuranComApi(private val shouldFail: Boolean) : QuranComApiService {
        override suspend fun getChapters(language: String): QuranComChaptersResponse {
            if (shouldFail) throw IOException("Offline")
            val chapters = (1..114).map { id ->
                QuranComChapterDto(
                    id = id,
                    revelationPlace = if (id == 2 || id == 9) "madinah" else "makkah",
                    bismillahPre = id != 1 && id != 9,
                    nameSimple = if (id == 1) "Al-Fatihah" else "Surah $id",
                    nameArabic = "سورة $id",
                    versesCount = if (id == 1) 7 else 286,
                    translatedName = QuranComTranslatedNameDto("indonesian", "Arti $id")
                )
            }
            return QuranComChaptersResponse(chapters = chapters)
        }

        override suspend fun getTafsirByChapter(
            tafsirId: Int,
            chapterNumber: Int,
            perPage: Int
        ): QuranComTafsirsResponse {
            if (shouldFail) throw IOException("Offline")
            return QuranComTafsirsResponse(
                tafsirs = listOf(
                    QuranComTafsirEntryDto(
                        id = 1,
                        resourceId = tafsirId,
                        verseKey = "$chapterNumber:1",
                        text = "<p>Tafsir Ibn Kathir untuk $chapterNumber:1.</p>"
                    )
                )
            )
        }

        override suspend fun getTajweedByChapter(chapterNumber: Int): QuranComTajweedResponse {
            if (shouldFail) throw IOException("Offline")
            if (chapterNumber != 1) return QuranComTajweedResponse(emptyList())
            return QuranComTajweedResponse(
                verses = listOf(
                    QuranComTajweedVerseDto(
                        id = 1,
                        verseKey = "1:1",
                        textUthmaniTajweed = "<tajweed class=ham_wasl>ب</tajweed>ِسْمِ ٱللَّهِ <span class=end>١</span>"
                    )
                )
            )
        }
    }

    private class FakeProAlQuranCloudApi(private val shouldFail: Boolean) : AlQuranCloudApiService {
        override suspend fun getSurahs(): AlQuranSurahListResponse {
            if (shouldFail) throw IOException("Offline")
            return AlQuranSurahListResponse(code = 200, status = "OK", data = emptyList())
        }

        override suspend fun getSurahWithEditions(surahNumber: Int): AlQuranEditionsResponse {
            if (shouldFail) throw IOException("Offline")
            return AlQuranEditionsResponse(
                code = 200,
                status = "OK",
                data = listOf(
                    AlQuranSurahEditionDataDto(
                        number = surahNumber,
                        edition = AlQuranEditionDto("quran-uthmani"),
                        ayahs = listOf(
                            AlQuranAyahDto(
                                number = 1,
                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                numberInSurah = 1,
                                juz = 1,
                                page = 1
                            )
                        )
                    ),
                    AlQuranSurahEditionDataDto(
                        number = surahNumber,
                        edition = AlQuranEditionDto("id.indonesian"),
                        ayahs = listOf(
                            AlQuranAyahDto(number = 1, text = "Dengan nama Allah Yang Maha Pengasih.", numberInSurah = 1)
                        )
                    ),
                    AlQuranSurahEditionDataDto(
                        number = surahNumber,
                        edition = AlQuranEditionDto("en.transliteration"),
                        ayahs = listOf(
                            AlQuranAyahDto(number = 1, text = "Bismillaahir Rahmaanir Raheem", numberInSurah = 1)
                        )
                    )
                )
            )
        }

        override suspend fun getSurahSingleEdition(surahNumber: Int, edition: String): AlQuranSingleEditionResponse {
            if (shouldFail) throw IOException("Offline")
            if (surahNumber != 1) {
                return AlQuranSingleEditionResponse(code = 404, status = "NOT_FOUND", data = null)
            }
            return AlQuranSingleEditionResponse(
                code = 200,
                status = "OK",
                data = AlQuranSurahEditionDataDto(
                    number = surahNumber,
                    edition = AlQuranEditionDto(edition),
                    ayahs = listOf(
                        AlQuranAyahDto(
                            number = 1,
                            text = "Penjelasan Tafsir Al-Muntakhab untuk QS Al-Fatihah ayat 1.",
                            numberInSurah = 1
                        )
                    )
                )
            )
        }

        override suspend fun searchIndonesianTranslation(keyword: String): AlQuranSearchResponse {
            if (shouldFail) throw IOException("Offline")
            return AlQuranSearchResponse(code = 200, status = "OK", data = null)
        }
    }
}
