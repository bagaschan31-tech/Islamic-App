package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ArabicFontChoice
import com.example.core.model.ReaderThemeOverride
import com.example.core.model.ReciterOption
import com.example.data.local.QuranDatabase
import com.example.data.local.QuranSettingsRepository
import com.example.data.remote.AlQuranAyahDto
import com.example.data.remote.AlQuranCloudApiService
import com.example.data.remote.AlQuranEditionDto
import com.example.data.remote.AlQuranEditionsResponse
import com.example.data.remote.AlQuranSearchDataDto
import com.example.data.remote.AlQuranSearchMatchDto
import com.example.data.remote.AlQuranSearchResponse
import com.example.data.remote.AlQuranSingleEditionResponse
import com.example.data.remote.AlQuranSurahEditionDataDto
import com.example.data.remote.AlQuranSurahListResponse
import com.example.data.remote.AlQuranSurahMetaDto
import com.example.data.remote.QuranComApiService
import com.example.data.remote.QuranComChapterDto
import com.example.data.remote.QuranComChaptersResponse
import com.example.data.remote.QuranComTafsirsResponse
import com.example.data.remote.QuranComTajweedResponse
import com.example.data.remote.QuranComTranslatedNameDto
import com.example.data.repository.QuranRepository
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
class QuranRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: QuranDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, QuranDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `basmalah cleaning handles surah 1, surah 9, and surah 2 ayah 1 accurately`() {
        val fatihah1 = QuranRepository.cleanLeadingBasmalahIfNeeded(
            surahNumber = 1,
            ayahNumber = 1,
            rawArabic = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        )
        assertEquals("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", fatihah1)

        val baqarah1 = QuranRepository.cleanLeadingBasmalahIfNeeded(
            surahNumber = 2,
            ayahNumber = 1,
            rawArabic = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ الٓمٓ"
        )
        assertEquals("الٓمٓ", baqarah1)

        val tawbah1 = QuranRepository.cleanLeadingBasmalahIfNeeded(
            surahNumber = 9,
            ayahNumber = 1,
            rawArabic = "بَرَآءَةٌ مِّنَ ٱللَّهِ وَرَسُولِهِۦٓ"
        )
        assertEquals("بَرَآءَةٌ مِّنَ ٱللَّهِ وَرَسُولِهِۦٓ", tawbah1)
    }

    @Test
    fun `loads 114 surahs from API and caches them locally in Room`() = runBlocking {
        val fakeComApi = FakeQuranComApi(shouldFail = false)
        val fakeCloudApi = FakeAlQuranCloudApi(shouldFail = false)
        val repo = QuranRepository(db.quranDao(), fakeComApi, fakeCloudApi)

        val result = repo.ensureSurahsLoaded()
        assertTrue(result.isSuccess)
        assertEquals(114, result.getOrThrow().size)
        assertEquals("Al-Fatihah", result.getOrThrow()[0].nameLatin)
        assertEquals(false, result.getOrThrow()[0].bismillahPre)
        assertEquals(true, result.getOrThrow()[1].bismillahPre)
        assertEquals(false, result.getOrThrow()[8].bismillahPre) // Surah 9 At-Taubah

        // Second load works even when API fails (served from Room cache)
        val offlineRepo = QuranRepository(
            db.quranDao(),
            FakeQuranComApi(shouldFail = true),
            FakeAlQuranCloudApi(shouldFail = true)
        )
        val cachedResult = offlineRepo.ensureSurahsLoaded()
        assertTrue(cachedResult.isSuccess)
        assertEquals(114, cachedResult.getOrThrow().size)
    }

    @Test
    fun `network failure with empty cache returns failure without fake data`() = runBlocking {
        val repo = QuranRepository(
            db.quranDao(),
            FakeQuranComApi(shouldFail = true),
            FakeAlQuranCloudApi(shouldFail = true)
        )

        val surahListResult = repo.ensureSurahsLoaded()
        assertTrue(surahListResult.isFailure)

        val versesResult = repo.ensureSurahAyahsLoaded(1)
        assertTrue(versesResult.isFailure)
    }

    @Test
    fun `bookmarks, notes, reading history, and verse search persist locally`() = runBlocking {
        val repo = QuranRepository(
            db.quranDao(),
            FakeQuranComApi(shouldFail = false),
            FakeAlQuranCloudApi(shouldFail = false)
        )
        val surahs = repo.ensureSurahsLoaded().getOrThrow()
        val ayahs = repo.ensureSurahAyahsLoaded(2).getOrThrow()
        assertEquals(2, ayahs.size)
        assertEquals("الٓمٓ", ayahs[0].arabicText) // Basmalah separated from Surah 2 Ayah 1

        // Bookmark + note
        repo.toggleBookmark(surahs[1], ayahs[1], note = "Ayat pengingat")
        val bookmarks = repo.bookmarksFlow.first()
        assertEquals(1, bookmarks.size)
        assertEquals("Ayat pengingat", bookmarks[0].note)

        // Remove bookmark
        repo.removeBookmark(2, 2)
        assertTrue(repo.bookmarksFlow.first().isEmpty())

        // Reading history
        repo.recordReadingPosition(surahs[1], 2)
        val latest = repo.latestHistoryFlow.first()
        assertNotNull(latest)
        assertEquals(2, latest?.surahNumber)
        assertEquals(2, latest?.ayahNumber)

        // Reference search ("2:2")
        val searchRef = repo.searchVerses("2:2").getOrThrow()
        assertEquals(1, searchRef.size)
        assertEquals(2, searchRef[0].surahNumber)
        assertEquals(2, searchRef[0].ayahNumber)
    }

    @Test
    fun `quran reader settings persist font size, font family, and toggles`() = runBlocking {
        val settingsRepo = QuranSettingsRepository(context)
        settingsRepo.updateSettings {
            it.copy(
                arabicFontSizeSp = 34f,
                translationFontSizeSp = 18f,
                arabicFont = ArabicFontChoice.SCHEHERAZADE,
                showTranslation = false,
                showTransliteration = true,
                readerTheme = ReaderThemeOverride.DARK,
                reciter = ReciterOption.HUSARY
            )
        }
        val saved = settingsRepo.settingsFlow.first()
        assertEquals(34f, saved.arabicFontSizeSp)
        assertEquals(18f, saved.translationFontSizeSp)
        assertEquals(ArabicFontChoice.SCHEHERAZADE, saved.arabicFont)
        assertEquals(false, saved.showTranslation)
        assertEquals(true, saved.showTransliteration)
        assertEquals(ReaderThemeOverride.DARK, saved.readerTheme)
        assertEquals(ReciterOption.HUSARY, saved.reciter)
    }

    private class FakeQuranComApi(private val shouldFail: Boolean) : QuranComApiService {
        override suspend fun getChapters(language: String): QuranComChaptersResponse {
            if (shouldFail) throw IOException("Network unavailable")
            val chapters = (1..114).map { id ->
                QuranComChapterDto(
                    id = id,
                    revelationPlace = if (id == 2 || id == 9) "madinah" else "makkah",
                    bismillahPre = id != 1 && id != 9,
                    nameSimple = when (id) {
                        1 -> "Al-Fatihah"
                        2 -> "Al-Baqarah"
                        else -> "Surah-$id"
                    },
                    nameArabic = "سورة $id",
                    versesCount = if (id == 1) 7 else 286,
                    translatedName = QuranComTranslatedNameDto("indonesian", "Arti $id")
                )
            }
            return QuranComChaptersResponse(chapters = chapters)
        }

        override suspend fun getTafsirByChapter(tafsirId: Int, chapterNumber: Int, perPage: Int): QuranComTafsirsResponse {
            if (shouldFail) throw IOException("Network unavailable")
            return QuranComTafsirsResponse()
        }

        override suspend fun getTajweedByChapter(chapterNumber: Int): QuranComTajweedResponse {
            if (shouldFail) throw IOException("Network unavailable")
            return QuranComTajweedResponse()
        }
    }

    private class FakeAlQuranCloudApi(private val shouldFail: Boolean) : AlQuranCloudApiService {
        override suspend fun getSurahs(): AlQuranSurahListResponse {
            if (shouldFail) throw IOException("Network unavailable")
            return AlQuranSurahListResponse(code = 200, status = "OK", data = emptyList())
        }

        override suspend fun getSurahWithEditions(surahNumber: Int): AlQuranEditionsResponse {
            if (shouldFail) throw IOException("Network unavailable")
            return AlQuranEditionsResponse(
                code = 200,
                status = "OK",
                data = listOf(
                    AlQuranSurahEditionDataDto(
                        number = surahNumber,
                        edition = AlQuranEditionDto(identifier = "quran-uthmani"),
                        ayahs = listOf(
                            AlQuranAyahDto(
                                number = 8,
                                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ الٓمٓ",
                                numberInSurah = 1,
                                juz = 1,
                                page = 2
                            ),
                            AlQuranAyahDto(
                                number = 9,
                                text = "ذَٰلِكَ ٱلْكِتَٰبُ لَا رَيْبَ ۛ فِيهِ",
                                numberInSurah = 2,
                                juz = 1,
                                page = 2
                            )
                        )
                    ),
                    AlQuranSurahEditionDataDto(
                        number = surahNumber,
                        edition = AlQuranEditionDto(identifier = "id.indonesian"),
                        ayahs = listOf(
                            AlQuranAyahDto(number = 8, text = "Alif Lam Mim.", numberInSurah = 1),
                            AlQuranAyahDto(number = 9, text = "Kitab ini tidak ada keraguan padanya.", numberInSurah = 2)
                        )
                    ),
                    AlQuranSurahEditionDataDto(
                        number = surahNumber,
                        edition = AlQuranEditionDto(identifier = "en.transliteration"),
                        ayahs = listOf(
                            AlQuranAyahDto(number = 8, text = "Alif-Laaam-Meeem", numberInSurah = 1),
                            AlQuranAyahDto(number = 9, text = "Zaalikal Kitaabu laa raiba feeh", numberInSurah = 2)
                        )
                    )
                )
            )
        }

        override suspend fun getSurahSingleEdition(surahNumber: Int, edition: String): AlQuranSingleEditionResponse {
            if (shouldFail) throw IOException("Network unavailable")
            return AlQuranSingleEditionResponse(code = 404, status = "NOT_FOUND", data = null)
        }

        override suspend fun searchIndonesianTranslation(keyword: String): AlQuranSearchResponse {
            if (shouldFail) throw IOException("Network unavailable")
            return AlQuranSearchResponse(
                code = 200,
                status = "OK",
                data = AlQuranSearchDataDto(
                    count = 1,
                    matches = listOf(
                        AlQuranSearchMatchDto(
                            number = 9,
                            text = "Kitab ini tidak ada keraguan padanya.",
                            numberInSurah = 2,
                            surah = AlQuranSurahMetaDto(
                                number = 2,
                                name = "البقرة",
                                englishName = "Al-Baqarah",
                                numberOfAyahs = 286,
                                revelationType = "Medinan"
                            )
                        )
                    )
                )
            )
        }
    }
}
