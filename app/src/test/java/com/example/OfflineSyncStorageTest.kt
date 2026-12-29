package com.example

import android.content.Context
import android.database.sqlite.SQLiteFullException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.AppLanguagePreference
import com.example.core.model.AsrSchool
import com.example.core.model.LocationSource
import com.example.core.model.PrayerCalculationMethod
import com.example.core.model.SavedLocation
import com.example.core.model.SyncStatus
import com.example.core.model.ThemeMode
import com.example.core.util.AppErrorFormatter
import com.example.data.ibadah.IbadahContentCatalog
import com.example.data.local.AyahEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.HadithBookmarkEntity
import com.example.data.local.HadithDatabase
import com.example.data.local.HadithHistoryEntity
import com.example.data.local.HadithItemEntity
import com.example.data.local.HadithSettingsRepository
import com.example.data.local.IbadahDatabase
import com.example.data.local.IbadahSettingsRepository
import com.example.data.local.PrayerDatabase
import com.example.data.local.PrayerScheduleCacheEntity
import com.example.data.local.PrayerSettingsRepository
import com.example.data.local.QuranDatabase
import com.example.data.local.QuranSettingsRepository
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.SurahEntity
import com.example.data.preferences.UserPreferencesRepository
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
import com.example.data.remote.AlQuranAyahDto
import com.example.data.remote.AlQuranCloudApiService
import com.example.data.remote.AlQuranEditionDto
import com.example.data.remote.AlQuranEditionsResponse
import com.example.data.remote.AlQuranSearchResponse
import com.example.data.remote.AlQuranSingleEditionResponse
import com.example.data.remote.AlQuranSurahEditionDataDto
import com.example.data.remote.AlQuranSurahListResponse
import com.example.data.remote.HadithApiService
import com.example.data.remote.HadithBookEditionsDto
import com.example.data.remote.HadithEditionItemDto
import com.example.data.remote.HadithEditionResponseDto
import com.example.data.remote.HadithEntryDto
import com.example.data.remote.HadithInfoBookDto
import com.example.data.remote.HadithMetadataDto
import com.example.data.remote.QuranComApiService
import com.example.data.remote.QuranComChapterDto
import com.example.data.remote.QuranComChaptersResponse
import com.example.data.remote.QuranComTafsirsResponse
import com.example.data.remote.QuranComTajweedResponse
import com.example.data.remote.QuranComTranslatedNameDto
import com.example.data.repository.HadithRepository
import com.example.data.repository.IbadahRepository
import com.example.data.repository.OfflineDownloadManager
import com.example.data.repository.PrayerRepository
import com.example.data.repository.QuranRepository
import com.example.data.repository.StorageManagerRepository
import com.example.data.repository.SyncCoordinator
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineSyncStorageTest {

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
    fun `quran migration 1 to 2 preserves bookmarks and adds index and sync logs table`() {
        val dbName = "test_quran_migration_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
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
                            "INSERT INTO quran_bookmarks VALUES ('2:255', 2, 255, 'Al-Baqarah', 'البقرة', 'الله لا إله إلا هو', 'Ayat Kursi', 'Hafalan', 12345)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val v1Db = helper.writableDatabase
        QuranDatabase.MIGRATION_1_2.migrate(v1Db)

        val bookmarkCursor = v1Db.query("SELECT id, note FROM quran_bookmarks WHERE id = '2:255'")
        assertTrue(bookmarkCursor.moveToFirst())
        assertEquals("Hafalan", bookmarkCursor.getString(1))
        bookmarkCursor.close()

        val indexCursor = v1Db.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_ayahs_surahNumber'"
        )
        assertTrue(indexCursor.moveToFirst())
        indexCursor.close()

        val syncTableCursor = v1Db.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'offline_sync_logs'"
        )
        assertTrue(syncTableCursor.moveToFirst())
        syncTableCursor.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `hadith migration 1 to 2 preserves bookmarks and creates book section index`() {
        val dbName = "test_hadith_migration_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `hadith_items` (`bookKey` TEXT NOT NULL, `bookName` TEXT NOT NULL, `sectionNumber` INTEGER NOT NULL, `sectionTitle` TEXT NOT NULL, `hadithNumber` TEXT NOT NULL, `arabicNumber` TEXT NOT NULL, `arabicText` TEXT NOT NULL, `indonesianText` TEXT NOT NULL, `englishText` TEXT NOT NULL, `arabicSource` TEXT, `indonesianSource` TEXT, `englishSource` TEXT, `gradesEncoded` TEXT NOT NULL, `referenceBook` INTEGER, `referenceHadith` INTEGER, `sourceLabel` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`bookKey`, `hadithNumber`))"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `hadith_bookmarks` (`id` TEXT NOT NULL, `bookKey` TEXT NOT NULL, `bookName` TEXT NOT NULL, `hadithNumber` TEXT NOT NULL, `sectionNumber` INTEGER NOT NULL, `sectionTitle` TEXT NOT NULL, `arabicText` TEXT NOT NULL, `translationText` TEXT NOT NULL, `translationLabel` TEXT NOT NULL, `gradesSummary` TEXT NOT NULL, `sourceLabel` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        db.execSQL(
                            "INSERT INTO hadith_bookmarks VALUES ('bukhari:1', 'bukhari', 'Sahih al-Bukhari', '1', 1, 'Wahyu', 'إنما الأعمال', 'Sesungguhnya amal', 'Indonesia', 'Sahih', 'fawazahmed0', 5000)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val v1Db = helper.writableDatabase
        HadithDatabase.MIGRATION_1_2.migrate(v1Db)

        val bookmarkCursor = v1Db.query("SELECT id FROM hadith_bookmarks WHERE id = 'bukhari:1'")
        assertTrue(bookmarkCursor.moveToFirst())
        bookmarkCursor.close()

        val indexCursor = v1Db.query(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_hadith_items_book_section'"
        )
        assertTrue(indexCursor.moveToFirst())
        indexCursor.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `offline download manager preserves partial downloads on mid-batch error and resumes cleanly`() = runTest {
        val fakeQuranCom = FakeQuranComApi()
        val fakeAlQuran = FakeAlQuranCloudApi(failOnSurah = 4)
        val quranRepo = QuranRepository(quranDb.quranDao(), fakeQuranCom, fakeAlQuran)
        val hadithRepo = HadithRepository(hadithDb.hadithDao(), FakeHadithApi(), FakeHadithApi())

        val manager = OfflineDownloadManager(
            quranDao = quranDb.quranDao(),
            quranRepository = quranRepo,
            hadithDao = hadithDb.hadithDao(),
            hadithRepository = hadithRepo
        )

        val firstRun = manager.downloadRemainingSurahs()
        assertTrue(firstRun.isFailure)
        // Surahs 1..3 must be preserved cleanly in local Room DB
        assertEquals(3, quranDb.quranDao().getCachedSurahCountOnce())
        val progressAfterError = manager.bulkProgress.value
        assertFalse(progressAfterError.isRunning)
        assertNotNull(progressAfterError.errorMessage)
        assertFalse(progressAfterError.errorMessage!!.contains("Exception"))

        // Recover internet and resume
        fakeAlQuran.failOnSurah = null
        val secondRun = manager.downloadRemainingSurahs()
        assertTrue(secondRun.isSuccess)
        assertEquals(114, quranDb.quranDao().getCachedSurahCountOnce())
        assertTrue(manager.bulkProgress.value.isCompleted)
    }

    @Test
    fun `clearContentCachePreservingUserData deletes caches but keeps all bookmarks history and preferences`() = runTest {
        val userPrefs = UserPreferencesRepository(context)
        val quranPrefs = QuranSettingsRepository(context)
        val hadithPrefs = HadithSettingsRepository(context)
        val ibadahPrefs = IbadahSettingsRepository(context)
        val prayerPrefs = PrayerSettingsRepository(context)

        userPrefs.setUserName("Fauzan")
        userPrefs.setThemeMode(ThemeMode.DARK)
        userPrefs.setLanguage(AppLanguagePreference.ENGLISH)

        quranDb.quranDao().insertSurahs(
            listOf(SurahEntity(1, "الفاتحة", "Al-Fatihah", "Pembukaan", 7, "makkah", false, "test"))
        )
        quranDb.quranDao().insertAyahs(
            listOf(AyahEntity(1, 1, 1, "بِسْمِ", "Dengan nama", "Bismi", 1, 1, "test"))
        )
        quranDb.quranDao().upsertBookmark(
            BookmarkEntity("1:1", 1, 1, "Al-Fatihah", "الفاتحة", "بِسْمِ", "Dengan nama", "Penting", 100L)
        )
        quranDb.quranDao().upsertReadingHistory(
            ReadingHistoryEntity(1, 5, "Al-Fatihah", "الفاتحة", 7, 200L)
        )

        hadithDb.hadithDao().insertHadiths(
            listOf(
                HadithItemEntity(
                    bookKey = "bukhari",
                    bookName = "Sahih al-Bukhari",
                    sectionNumber = 1,
                    sectionTitle = "Wahyu",
                    hadithNumber = "1",
                    arabicNumber = "1",
                    arabicText = "إنما الأعمال",
                    indonesianText = "Sesungguhnya amal",
                    englishText = "Deeds by intentions",
                    arabicSource = "ara-bukhari",
                    indonesianSource = "ind-bukhari",
                    englishSource = "eng-bukhari",
                    gradesEncoded = "",
                    referenceBook = 1,
                    referenceHadith = 1,
                    sourceLabel = "test",
                    cachedAt = 300L
                )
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
                arabicText = "إنما الأعمال",
                translationText = "Sesungguhnya amal",
                translationLabel = "Indonesia",
                gradesSummary = "Sahih",
                sourceLabel = "test",
                createdAt = 400L
            )
        )
        hadithDb.hadithDao().upsertHistory(
            HadithHistoryEntity(1, "bukhari", "Sahih al-Bukhari", "1", 1, "Wahyu", 450L)
        )

        val ibadahRepo = IbadahRepository(ibadahDb.ibadahDao())
        ibadahRepo.incrementTasbihCount()
        ibadahRepo.saveCurrentTasbihSession(resetAfterSave = false)
        ibadahRepo.toggleDoaBookmark(IbadahContentCatalog.dailyDoas.first())

        prayerDb.prayerDao().upsert(
            PrayerScheduleCacheEntity(
                cacheKey = "k",
                dateKey = "2026-12-27",
                gregorianDateLabel = "Minggu",
                weekdayName = "Minggu",
                hijriDay = "17",
                hijriMonthName = "Rajab",
                hijriYear = "1448",
                hijriDateLabel = "17 Rajab 1448 H",
                locationLabel = "Jakarta",
                latitude = -6.2,
                longitude = 106.8,
                methodId = 20,
                methodName = "Kemenag",
                schoolId = 0,
                hijriAdjustmentDays = 0,
                timezone = "Asia/Jakarta",
                fajrBase = "04:15",
                sunriseBase = "05:38",
                dhuhrBase = "11:54",
                asrBase = "15:18",
                maghribBase = "18:09",
                ishaBase = "19:24",
                sourceName = "ALADHAN_LIVE",
                fetchedAtMillis = 500L
            )
        )

        val audioCacheDir = java.io.File(context.filesDir, "quran_audio/ar.alafasy")
        audioCacheDir.mkdirs()
        val cachedMp3 = java.io.File(audioCacheDir, "1.mp3")
        cachedMp3.writeBytes(ByteArray(2048) { 1 })

        val storageRepo = StorageManagerRepository(
            context = context,
            quranDao = quranDb.quranDao(),
            hadithDao = hadithDb.hadithDao(),
            ibadahDao = ibadahDb.ibadahDao(),
            prayerDao = prayerDb.prayerDao(),
            userPreferencesRepository = userPrefs,
            quranSettingsRepository = quranPrefs,
            hadithSettingsRepository = hadithPrefs,
            ibadahSettingsRepository = ibadahPrefs,
            prayerSettingsRepository = prayerPrefs
        )

        val before = storageRepo.inspectStorageUsage()
        assertEquals(1, before.cachedAyahCount)
        assertEquals(1, before.cachedHadithCount)
        assertEquals(1, before.cachedPrayerSchedulesCount)
        assertEquals(1, before.quranBookmarkCount)
        assertEquals(1, before.hadithBookmarkCount)
        assertEquals(1, before.doaBookmarkCount)
        assertTrue(before.appImageAndTempCacheBytes >= 2048L)

        // Execute safe content cache clearing
        val clearRes = storageRepo.clearContentCachePreservingUserData()
        assertTrue(clearRes.isSuccess)
        assertFalse(cachedMp3.exists())

        val after = storageRepo.inspectStorageUsage()
        assertEquals(0, after.cachedAyahCount)
        assertEquals(0, after.cachedHadithCount)
        assertEquals(0, after.cachedPrayerSchedulesCount)
        // User data & preferences MUST remain untouched
        assertEquals(1, after.quranBookmarkCount)
        assertEquals(1, after.hadithBookmarkCount)
        assertEquals(1, after.doaBookmarkCount)
        assertEquals(1, after.readingHistoryCount)
        assertEquals(1, after.tasbihSessionsCount)
        assertEquals("Fauzan", userPrefs.profileFlow.first().userName)
        assertEquals(ThemeMode.DARK, userPrefs.profileFlow.first().themeMode)

        // Reset preferences only: keeps bookmarks & history intact
        val resetRes = storageRepo.resetPreferencesOnlyPreservingContentAndBookmarks()
        assertTrue(resetRes.isSuccess)
        val resetProfile = userPrefs.profileFlow.first()
        assertEquals("", resetProfile.userName)
        assertEquals(ThemeMode.SYSTEM, resetProfile.themeMode)
        assertEquals(AppLanguagePreference.INDONESIAN, resetProfile.language)
        assertEquals(1, quranDb.quranDao().getBookmarkCountOnce())
        assertEquals(1, hadithDb.hadithDao().getBookmarkCountOnce())
    }

    @Test
    fun `syncCoordinator handles offline online synced and failed states honestly`() = runTest {
        val connectivityFlow = MutableStateFlow(false)
        val fakeQuranCom = FakeQuranComApi()
        val fakeAlQuran = FakeAlQuranCloudApi()
        val fakeHadith = FakeHadithApi()
        val fakePrayer = FakeAlAdhanApi()
        val prayerSettings = PrayerSettingsRepository(context)
        prayerSettings.saveLocation(
            SavedLocation(-6.1754, 106.8272, "Jakarta", "DKI Jakarta", LocationSource.MANUAL, 100L)
        )

        val testScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        var nowMs = 1_000_000L

        val coordinator = SyncCoordinator(
            connectivityFlow = connectivityFlow,
            quranDao = quranDb.quranDao(),
            quranRepository = QuranRepository(quranDb.quranDao(), fakeQuranCom, fakeAlQuran),
            hadithRepository = HadithRepository(hadithDb.hadithDao(), fakeHadith, fakeHadith),
            prayerRepository = PrayerRepository(prayerDb.prayerDao(), fakePrayer),
            prayerSettingsRepository = prayerSettings,
            clockMillis = { nowMs },
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
            scope = testScope
        )

        // 1. Offline initial state
        assertEquals(SyncStatus.OFFLINE, coordinator.syncState.value.status)
        assertFalse(coordinator.syncState.value.isAccountConnected)
        assertTrue(coordinator.syncNow(force = true).isFailure)

        // 2. Come online with failing remote APIs and no cache -> FAILED + retryCount incremented
        fakeQuranCom.shouldFail = true
        fakeAlQuran.failOnSurahsList = true
        fakeHadith.shouldFail = true
        connectivityFlow.value = true
        val deadline = System.currentTimeMillis() + 3_000L
        while (coordinator.syncState.value.status == SyncStatus.SYNCING && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
        }
        assertEquals(SyncStatus.FAILED, coordinator.syncState.value.status)
        assertEquals(1, coordinator.syncState.value.retryCount)

        // 3. Recover APIs and trigger manual sync -> SYNCED + retryCount reset
        nowMs += 60_000L
        fakeQuranCom.shouldFail = false
        fakeAlQuran.failOnSurahsList = false
        fakeHadith.shouldFail = false
        val recoverRes = coordinator.syncNow(force = true)
        assertTrue(recoverRes.isSuccess)
        assertEquals(SyncStatus.SYNCED, coordinator.syncState.value.status)
        assertEquals(0, coordinator.syncState.value.retryCount)
        assertNotNull(coordinator.syncState.value.lastSyncedAtMillis)
    }

    @Test
    fun `appErrorFormatter returns clear Indonesian messages without stack traces`() {
        val fullMsg = AppErrorFormatter.toUserFriendlyMessage(SQLiteFullException("ENOSPC"))
        assertTrue(fullMsg.contains("Penyimpanan"))
        assertFalse(fullMsg.contains("SQLiteFullException"))

        val offlineMsg = AppErrorFormatter.toUserFriendlyMessage(UnknownHostException("dns"))
        assertTrue(offlineMsg.contains("offline"))

        val timeoutMsg = AppErrorFormatter.toUserFriendlyMessage(SocketTimeoutException("timeout"))
        assertTrue(timeoutMsg.contains("habis waktu"))
    }
}

private class FakeQuranComApi : QuranComApiService {
    var shouldFail = false
    override suspend fun getChapters(language: String): QuranComChaptersResponse {
        if (shouldFail) throw IOException("network error")
        val list = (1..114).map { num ->
            QuranComChapterDto(
                id = num,
                revelationPlace = if (num % 2 == 0) "madinah" else "makkah",
                bismillahPre = num != 1 && num != 9,
                nameSimple = "Surah $num",
                nameArabic = "سورة $num",
                versesCount = 3,
                translatedName = QuranComTranslatedNameDto("id", "Arti $num")
            )
        }
        return QuranComChaptersResponse(list)
    }

    override suspend fun getTafsirByChapter(tafsirId: Int, chapterNumber: Int, perPage: Int) =
        QuranComTafsirsResponse()

    override suspend fun getTajweedByChapter(chapterNumber: Int) =
        QuranComTajweedResponse()
}

private class FakeAlQuranCloudApi(
    var failOnSurah: Int? = null,
    var failOnSurahsList: Boolean = false
) : AlQuranCloudApiService {
    override suspend fun getSurahs(): AlQuranSurahListResponse {
        if (failOnSurahsList) throw IOException("network error")
        return AlQuranSurahListResponse(code = 200, status = "OK", data = emptyList())
    }

    override suspend fun getSurahWithEditions(surahNumber: Int): AlQuranEditionsResponse {
        if (failOnSurah == surahNumber) throw IOException("Disconnected mid-download")
        val ayahsArabic = (1..3).map { a -> AlQuranAyahDto(a, "آية $surahNumber-$a", a, 1, 1) }
        val ayahsId = (1..3).map { a -> AlQuranAyahDto(a, "Terjemah $surahNumber-$a", a, 1, 1) }
        return AlQuranEditionsResponse(
            code = 200,
            status = "OK",
            data = listOf(
                AlQuranSurahEditionDataDto(
                    number = surahNumber,
                    ayahs = ayahsArabic,
                    edition = AlQuranEditionDto("quran-uthmani")
                ),
                AlQuranSurahEditionDataDto(
                    number = surahNumber,
                    ayahs = ayahsId,
                    edition = AlQuranEditionDto("id.indonesian")
                )
            )
        )
    }

    override suspend fun getSurahSingleEdition(surahNumber: Int, edition: String): AlQuranSingleEditionResponse {
        return AlQuranSingleEditionResponse(code = 404, status = "NOT_FOUND", data = null)
    }

    override suspend fun searchIndonesianTranslation(keyword: String): AlQuranSearchResponse {
        return AlQuranSearchResponse(code = 200, status = "OK", data = null)
    }
}

private class FakeHadithApi : HadithApiService {
    var shouldFail = false
    override suspend fun getEditionsMin(): Map<String, HadithBookEditionsDto> {
        if (shouldFail) throw IOException("network error")
        return mapOf(
            "bukhari" to HadithBookEditionsDto(
                name = "Sahih al-Bukhari",
                collection = listOf(
                    HadithEditionItemDto(
                        name = "ara-bukhari",
                        book = "bukhari",
                        language = "Arabic",
                        hasSections = true
                    ),
                    HadithEditionItemDto(
                        name = "ind-bukhari",
                        book = "bukhari",
                        language = "Indonesian",
                        hasSections = true
                    )
                )
            )
        )
    }

    override suspend fun getEditionsFull() = getEditionsMin()
    override suspend fun getInfoMin(): Map<String, HadithInfoBookDto> {
        if (shouldFail) throw IOException("network error")
        return mapOf(
            "bukhari" to HadithInfoBookDto(
                metadata = HadithMetadataDto(
                    name = "Sahih al-Bukhari",
                    sections = mapOf("1" to "Wahyu")
                )
            )
        )
    }

    override suspend fun getInfoFull() = getInfoMin()
    override suspend fun getSectionMin(edition: String, section: Int): HadithEditionResponseDto {
        if (shouldFail) throw IOException("network error")
        return HadithEditionResponseDto(
            hadiths = listOf(
                HadithEntryDto(hadithnumber = "1", arabicnumber = "1", text = "Hadis contoh $edition")
            )
        )
    }

    override suspend fun getSectionFull(edition: String, section: Int) = getSectionMin(edition, section)
    override suspend fun getSingleHadithMin(edition: String, hadithNumber: String) = getSectionMin(edition, 1)
    override suspend fun getSingleHadithFull(edition: String, hadithNumber: String) = getSectionMin(edition, 1)
    override suspend fun getFullEditionMin(edition: String) = getSectionMin(edition, 1)
}

private class FakeAlAdhanApi : AlAdhanApiService {
    override suspend fun getTimings(
        dateDdMmYyyy: String,
        latitude: Double,
        longitude: Double,
        method: Int,
        school: Int,
        hijriAdjustment: Int
    ): AlAdhanTimingsResponse {
        return AlAdhanTimingsResponse(
            code = 200,
            status = "OK",
            data = AlAdhanTimingsData(
                timings = AlAdhanTimingsMap("04:15", "05:38", "11:54", "15:18", "18:09", "19:24"),
                date = AlAdhanDateDto(
                    hijri = AlAdhanHijriDto(
                        day = "17",
                        year = "1448",
                        month = AlAdhanMonthDto(number = 7, en = "Rajab")
                    )
                ),
                meta = AlAdhanMetaDto(
                    timezone = "Asia/Jakarta",
                    method = AlAdhanMethodMetaDto(name = "Kemenag RI")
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
