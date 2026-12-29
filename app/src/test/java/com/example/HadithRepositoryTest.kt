package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ArabicFontChoice
import com.example.data.local.HadithDatabase
import com.example.data.local.HadithSettingsRepository
import com.example.data.remote.HadithApiService
import com.example.data.remote.HadithBookEditionsDto
import com.example.data.remote.HadithEditionItemDto
import com.example.data.remote.HadithEditionResponseDto
import com.example.data.remote.HadithEntryDto
import com.example.data.remote.HadithGradeDto
import com.example.data.remote.HadithInfoBookDto
import com.example.data.remote.HadithMetadataDto
import com.example.data.remote.HadithReferenceDto
import com.example.data.remote.HadithSectionDetailDto
import com.example.data.repository.HadithRepository
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HadithRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: HadithDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HadithDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `loads collections and sections from API, detects exact languages, and falls back to Room offline`() =
        runBlocking {
            val fakeApi = FakeHadithApi(shouldFail = false)
            val repo = HadithRepository(db.hadithDao(), fakeApi, fakeApi)

            val result = repo.ensureCollectionsLoaded()
            assertTrue(result.isSuccess)
            val collections = result.getOrThrow()
            assertEquals(2, collections.size)

            // Priority sorting places bukhari first
            val bukhari = collections[0]
            assertEquals("bukhari", bukhari.bookKey)
            assertEquals("ara-bukhari", bukhari.arabicEdition)
            assertEquals("ind-bukhari", bukhari.indonesianEdition)
            assertEquals("eng-bukhari", bukhari.englishEdition)
            assertEquals(7563, bukhari.totalHadiths)

            // Abu Dawud does not pretend Indonesian exists if API only returns ara + eng
            val abuDawud = collections[1]
            assertEquals("abudawud", abuDawud.bookKey)
            assertEquals("ara-abudawud", abuDawud.arabicEdition)
            assertNull(abuDawud.indonesianEdition)
            assertEquals("eng-abudawud", abuDawud.englishEdition)

            // Offline fallback serves cached collections without network
            val failingApi = FakeHadithApi(shouldFail = true)
            val offlineRepo = HadithRepository(db.hadithDao(), failingApi, failingApi)
            val offlineCollections = offlineRepo.ensureCollectionsLoaded()
            assertTrue(offlineCollections.isSuccess)
            assertEquals(2, offlineCollections.getOrThrow().size)

            val cachedSections = offlineRepo.ensureBookSectionsLoaded("bukhari")
            assertTrue(cachedSections.isSuccess)
            assertEquals(1, cachedSections.getOrThrow().size)
            assertEquals("Wahyu", cachedSections.getOrThrow()[0].title)
        }

    @Test
    fun `network failure with empty cache returns failure without fake data`() = runBlocking {
        val failingApi = FakeHadithApi(shouldFail = true)
        val repo = HadithRepository(db.hadithDao(), failingApi, failingApi)

        assertTrue(repo.ensureCollectionsLoaded().isFailure)
        assertTrue(repo.ensureSectionHadithsLoaded("bukhari", 1).isFailure)
        assertTrue(repo.getOrFetchHadith("bukhari", "1").isFailure)
        assertTrue(repo.ensureDailyHadithLoaded().isFailure)
    }

    @Test
    fun `loads section hadiths merging arabic, indonesian, english, and grades accurately`() =
        runBlocking {
            val api = FakeHadithApi(shouldFail = false)
            val repo = HadithRepository(db.hadithDao(), api, api)

            repo.ensureCollectionsLoaded().getOrThrow()
            val hadiths = repo.ensureSectionHadithsLoaded("bukhari", 1).getOrThrow()
            assertEquals(2, hadiths.size)

            val first = hadiths[0]
            assertEquals("1", first.hadithNumber)
            assertTrue(first.arabicText.contains("إِنَّمَا الأَعْمَالُ"))
            assertTrue(first.indonesianText.contains("niat"))
            assertTrue(first.englishText.contains("intentions"))
            assertEquals(1, first.grades.size)
            assertEquals("Sahih", first.grades[0].grade)
            assertEquals("Al-Albani", first.grades[0].scholarName)
        }

    @Test
    fun `fetches single hadith, records history, toggles bookmark without duplicates, and searches local cache`() =
        runBlocking {
            val api = FakeHadithApi(shouldFail = false)
            val repo = HadithRepository(db.hadithDao(), api, api)

            val single = repo.getOrFetchHadith("bukhari", "1").getOrThrow()
            assertEquals("1", single.hadithNumber)
            assertEquals("Sahih al-Bukhari", single.bookName)

            // Record history
            repo.recordReadingHistory(single)
            val latest = repo.latestHistoryFlow.first()
            assertNotNull(latest)
            assertEquals("bukhari", latest?.bookKey)
            assertEquals("1", latest?.hadithNumber)

            // Toggle bookmark add -> verify single entry -> toggle remove
            repo.toggleBookmark(single)
            val bookmarksAfterAdd = repo.bookmarksFlow.first()
            assertEquals(1, bookmarksAfterAdd.size)
            assertEquals("bukhari:1", bookmarksAfterAdd[0].id)

            repo.toggleBookmark(single)
            assertTrue(repo.bookmarksFlow.first().isEmpty())

            // Search local cache
            val searchMatches = repo.searchLocalCache("niat")
            assertEquals(1, searchMatches.size)
            assertEquals("1", searchMatches[0].hadith.hadithNumber)
            assertTrue(searchMatches[0].isFromLocalCache)
        }

    @Test
    fun `daily hadith is deterministic for the same local date and cached offline`() =
        runBlocking {
            val api = FakeHadithApi(shouldFail = false)
            val repo = HadithRepository(db.hadithDao(), api, api)

            val firstDaily = repo.ensureDailyHadithLoaded().getOrThrow()
            assertTrue(firstDaily.hadith.arabicText.isNotBlank())

            // Same day offline reuses saved daily_hadith entry from Room
            val failingApi = FakeHadithApi(shouldFail = true)
            val offlineRepo = HadithRepository(db.hadithDao(), failingApi, failingApi)
            val cachedDaily = offlineRepo.ensureDailyHadithLoaded().getOrThrow()
            assertEquals(firstDaily.dateKey, cachedDaily.dateKey)
            assertEquals(firstDaily.hadith.bookKey, cachedDaily.hadith.bookKey)
            assertEquals(firstDaily.hadith.hadithNumber, cachedDaily.hadith.hadithNumber)
        }

    @Test
    fun `hadith reader settings persist arabic font size, translation size, and font choice`() =
        runBlocking {
            val settingsRepo = HadithSettingsRepository(context)
            settingsRepo.updateSettings {
                it.copy(
                    arabicFontSizeSp = 30f,
                    translationFontSizeSp = 17f,
                    arabicFont = ArabicFontChoice.NOTO_NASKH
                )
            }
            val saved = settingsRepo.settingsFlow.first()
            assertEquals(30f, saved.arabicFontSizeSp)
            assertEquals(17f, saved.translationFontSizeSp)
            assertEquals(ArabicFontChoice.NOTO_NASKH, saved.arabicFont)
        }

    private class FakeHadithApi(private val shouldFail: Boolean) : HadithApiService {
        override suspend fun getEditionsMin(): Map<String, HadithBookEditionsDto> {
            if (shouldFail) throw IOException("Network unavailable")
            return mapOf(
                "bukhari" to HadithBookEditionsDto(
                    name = "Sahih al-Bukhari",
                    collection = listOf(
                        HadithEditionItemDto(name = "ara-bukhari", book = "bukhari", language = "Arabic", hasSections = true),
                        HadithEditionItemDto(name = "ara-bukhari1", book = "bukhari", language = "Arabic", hasSections = true),
                        HadithEditionItemDto(name = "ind-bukhari", book = "bukhari", language = "Indonesian", hasSections = true),
                        HadithEditionItemDto(name = "eng-bukhari", book = "bukhari", language = "English", hasSections = true)
                    )
                ),
                "abudawud" to HadithBookEditionsDto(
                    name = "Sunan Abi Dawud",
                    collection = listOf(
                        HadithEditionItemDto(name = "ara-abudawud", book = "abudawud", language = "Arabic", hasSections = true),
                        HadithEditionItemDto(name = "eng-abudawud", book = "abudawud", language = "English", hasSections = true)
                    )
                )
            )
        }

        override suspend fun getEditionsFull(): Map<String, HadithBookEditionsDto> = getEditionsMin()

        override suspend fun getInfoMin(): Map<String, HadithInfoBookDto> {
            if (shouldFail) throw IOException("Network unavailable")
            return mapOf(
                "bukhari" to HadithInfoBookDto(
                    metadata = HadithMetadataDto(
                        name = "Sahih al-Bukhari",
                        sections = mapOf("1" to "Wahyu"),
                        sectionDetails = mapOf(
                            "1" to HadithSectionDetailDto(
                                hadithnumberFirst = 1.0,
                                hadithnumberLast = 7563.0
                            )
                        )
                    )
                ),
                "abudawud" to HadithInfoBookDto(
                    metadata = HadithMetadataDto(
                        name = "Sunan Abi Dawud",
                        section = mapOf("1" to "Purification"),
                        sectionDetail = mapOf(
                            "1" to HadithSectionDetailDto(
                                hadithnumberFirst = 1.0,
                                hadithnumberLast = 5274.0
                            )
                        )
                    )
                )
            )
        }

        override suspend fun getInfoFull(): Map<String, HadithInfoBookDto> = getInfoMin()

        override suspend fun getSectionMin(edition: String, section: Int): HadithEditionResponseDto {
            if (shouldFail) throw IOException("Network unavailable")
            return buildSectionResponse(edition)
        }

        override suspend fun getSectionFull(edition: String, section: Int): HadithEditionResponseDto =
            getSectionMin(edition, section)

        override suspend fun getSingleHadithMin(edition: String, hadithNumber: String): HadithEditionResponseDto {
            if (shouldFail) throw IOException("Network unavailable")
            return HadithEditionResponseDto(
                metadata = HadithMetadataDto(
                    name = "Sahih al-Bukhari",
                    sections = mapOf("1" to "Wahyu")
                ),
                hadiths = listOf(
                    HadithEntryDto(
                        hadithnumber = hadithNumber,
                        arabicnumber = hadithNumber,
                        text = when {
                            edition.startsWith("ara-") -> "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ"
                            edition.startsWith("ind-") -> "Sesungguhnya setiap amal tergantung pada niatnya."
                            else -> "Actions are judged by intentions."
                        },
                        grades = listOf(HadithGradeDto(name = "Al-Albani", grade = "Sahih")),
                        reference = HadithReferenceDto(book = 1, hadith = 1)
                    )
                )
            )
        }

        override suspend fun getSingleHadithFull(edition: String, hadithNumber: String): HadithEditionResponseDto =
            getSingleHadithMin(edition, hadithNumber)

        override suspend fun getFullEditionMin(edition: String): HadithEditionResponseDto =
            getSectionMin(edition, 0)

        private fun buildSectionResponse(edition: String): HadithEditionResponseDto {
            val isAra = edition.startsWith("ara-")
            val isInd = edition.startsWith("ind-")
            return HadithEditionResponseDto(
                metadata = HadithMetadataDto(
                    name = "Sahih al-Bukhari",
                    sections = mapOf("1" to "Wahyu")
                ),
                hadiths = listOf(
                    HadithEntryDto(
                        hadithnumber = "1",
                        arabicnumber = "1",
                        text = when {
                            isAra -> "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ"
                            isInd -> "Sesungguhnya setiap amal tergantung pada niatnya."
                            else -> "Actions are judged by intentions."
                        },
                        grades = if (!isAra) listOf(HadithGradeDto(name = "Al-Albani", grade = "Sahih")) else emptyList(),
                        reference = HadithReferenceDto(book = 1, hadith = 1)
                    ),
                    HadithEntryDto(
                        hadithnumber = "2",
                        arabicnumber = "2",
                        text = when {
                            isAra -> "حَدَّثَنَا عَبْدُ اللَّهِ بْنُ يُوسُفَ"
                            isInd -> "Telah menceritakan kepada kami Abdullah bin Yusuf."
                            else -> "Narrated Abdullah bin Yusuf."
                        },
                        grades = emptyList(),
                        reference = HadithReferenceDto(book = 1, hadith = 2)
                    )
                )
            )
        }
    }
}
