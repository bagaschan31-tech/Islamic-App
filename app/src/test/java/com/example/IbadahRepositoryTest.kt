package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ArabicFontChoice
import com.example.core.model.DoaCategory
import com.example.core.model.DzikirMode
import com.example.data.ibadah.IbadahContentCatalog
import com.example.data.local.IbadahDatabase
import com.example.data.local.IbadahSettingsRepository
import com.example.data.repository.IbadahRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IbadahRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: IbadahDatabase
    private lateinit var repo: IbadahRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, IbadahDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = IbadahRepository(db.hadithCompatibleDaoOrIbadah())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `tasbih increments count, changes target, saves session, and resets without deleting history`() =
        runBlocking {
            // Initial state starts at 0 with target 33
            val initial = repo.tasbihActiveStateFlow.first()
            assertEquals(0, initial.count)
            assertEquals(33, initial.targetCount)

            // Select preset and custom target
            val shalawat = IbadahContentCatalog.getPresetById("shalawat")
            repo.selectTasbihPreset(shalawat, applyDefaultTarget = true)
            repo.updateTasbihTarget(100)

            repeat(3) {
                val res = repo.incrementTasbihCount()
                assertTrue(res.isSuccess)
            }

            // Verify persisted count & daily log
            val afterIncrement = repo.tasbihActiveStateFlow.first()
            assertEquals("shalawat", afterIncrement.presetId)
            assertEquals(3, afterIncrement.count)
            assertEquals(100, afterIncrement.targetCount)

            // Reset while saving session first
            repo.resetTasbihCount(saveSessionFirst = true)
            val afterReset = repo.tasbihActiveStateFlow.first()
            assertEquals(0, afterReset.count)

            // Session history is preserved even after counter resets to 0
            val sessions = repo.tasbihSessionsFlow.first()
            assertEquals(1, sessions.size)
            assertEquals(3, sessions[0].count)
            assertEquals("Shalawat", sessions[0].presetTitle)

            // Re-instantiate repository on same DB to verify persistence across restarts
            val reopenedRepo = IbadahRepository(db.ibadahDao())
            reopenedRepo.incrementTasbihCount()
            assertEquals(1, reopenedRepo.tasbihActiveStateFlow.first().count)
            assertEquals(1, reopenedRepo.tasbihSessionsFlow.first().size)
            assertEquals(4, reopenedRepo.observeWorshipStats().first().todayTasbihCount)
        }

    @Test
    fun `dzikir pagi, petang, and setelah salat track repetitions, completion, favorites, and reset`() =
        runBlocking {
            // Dzikir Pagi: complete all items and verify daily log updates
            val pagiItems = IbadahContentCatalog.dzikirByMode(DzikirMode.PAGI)
            assertTrue(pagiItems.isNotEmpty())
            val firstPagi = pagiItems.first()
            repo.incrementDzikirItem(firstPagi)
            assertTrue(repo.observeDzikirProgress(DzikirMode.PAGI).first()[firstPagi.id]?.isCompleted == true)

            pagiItems.forEach { repo.markDzikirItemCompleted(it, completed = true) }
            assertTrue(repo.observeWorshipStats().first().morningDzikirDoneToday)

            // Dzikir Petang: complete all items
            val petangItems = IbadahContentCatalog.dzikirByMode(DzikirMode.PETANG)
            petangItems.forEach { repo.markDzikirItemCompleted(it, completed = true) }
            assertTrue(repo.observeWorshipStats().first().eveningDzikirDoneToday)

            // Dzikir Setelah Salat: increment repetition counter & favorite toggle
            val salatItems = IbadahContentCatalog.dzikirByMode(DzikirMode.SETELAH_SALAT)
            val istighfarSalat = salatItems.first() // targetCount = 3
            repo.incrementDzikirItem(istighfarSalat)
            repo.incrementDzikirItem(istighfarSalat)
            val midProgress = repo.observeDzikirProgress(DzikirMode.SETELAH_SALAT).first()[istighfarSalat.id]
            assertEquals(2, midProgress?.currentCount)
            assertFalse(midProgress?.isCompleted ?: true)

            repo.toggleDzikirFavorite(istighfarSalat)
            assertEquals(1, repo.dzikirFavoritesFlow.first().size)

            salatItems.forEach { repo.markDzikirItemCompleted(it, completed = true) }
            assertTrue(repo.observeWorshipStats().first().afterPrayerSessionsToday >= 1)

            // Reset session clears dzikir progress cleanly
            repo.resetDzikirSession(DzikirMode.SETELAH_SALAT)
            assertTrue(repo.observeDzikirProgress(DzikirMode.SETELAH_SALAT).first().isEmpty())
        }

    @Test
    fun `doa catalog covers all 17 categories and persists bookmarks and history`() = runBlocking {
        val coveredCategories = IbadahContentCatalog.dailyDoas.map { it.category }.toSet()
        assertEquals(DoaCategory.entries.toSet(), coveredCategories)

        val doa = IbadahContentCatalog.getDoaById("doa_orang_tua")
        assertNotNull(doa)
        doa!!

        // Bookmark add & remove
        val added = repo.toggleDoaBookmark(doa).getOrThrow()
        assertTrue(added)
        assertEquals(1, repo.doaBookmarksFlow.first().size)

        val removed = repo.toggleDoaBookmark(doa).getOrThrow()
        assertFalse(removed)
        assertTrue(repo.doaBookmarksFlow.first().isEmpty())

        // History recording
        repo.recordDoaOpened(doa)
        val history = repo.doaHistoryFlow.first()
        assertEquals(1, history.size)
        assertEquals("doa_orang_tua", history[0].doaId)
    }

    @Test
    fun `worship stats starts empty without fake data`() = runBlocking {
        val stats = repo.observeWorshipStats().first()
        assertFalse(stats.hasAnyActivity)
        assertEquals(0, stats.todayTasbihCount)
        assertEquals(0, stats.totalTasbihSessions)
        assertEquals(7, stats.last7DaysLogs.size)
        assertTrue(stats.last7DaysLogs.all { it.tasbihTotalCount == 0 })
    }

    @Test
    fun `ibadah settings persist vibration, sound, and doa typography`() = runBlocking {
        val settingsRepo = IbadahSettingsRepository(context)
        settingsRepo.updateSettings {
            it.copy(
                tasbihVibrationEnabled = false,
                tasbihSoundEnabled = true,
                doaArabicFontSizeSp = 32f,
                doaTranslationFontSizeSp = 18f,
                doaArabicFont = ArabicFontChoice.SCHEHERAZADE
            )
        }
        val saved = settingsRepo.settingsFlow.first()
        assertFalse(saved.tasbihVibrationEnabled)
        assertTrue(saved.tasbihSoundEnabled)
        assertEquals(32f, saved.doaArabicFontSizeSp)
        assertEquals(18f, saved.doaTranslationFontSizeSp)
        assertEquals(ArabicFontChoice.SCHEHERAZADE, saved.doaArabicFont)
    }

    private fun IbadahDatabase.hadithCompatibleDaoOrIbadah() = ibadahDao()
}
