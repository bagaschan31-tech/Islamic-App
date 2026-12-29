package com.example.data.repository

import com.example.core.model.AyahItem
import com.example.core.model.AyahSearchResult
import com.example.core.model.AyahTafsirItem
import com.example.core.model.AyahTajweedData
import com.example.core.model.QuranBookmark
import com.example.core.model.ReadingHistoryItem
import com.example.core.model.SurahInfo
import com.example.core.model.TafsirSourceOption
import com.example.core.util.TajweedParser
import com.example.data.local.AyahEntity
import com.example.data.local.AyahTafsirEntity
import com.example.data.local.AyahTajweedEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.QuranDao
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.SurahEntity
import com.example.data.remote.AlQuranCloudApiService
import com.example.data.remote.QuranComApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class QuranRepository(
    private val quranDao: QuranDao,
    private val quranComApi: QuranComApiService,
    private val alQuranCloudApi: AlQuranCloudApiService
) {

    val surahsFlow: Flow<List<SurahInfo>> =
        quranDao.observeAllSurahs().map { entities -> entities.map { it.toDomain() } }

    val bookmarksFlow: Flow<List<QuranBookmark>> =
        quranDao.observeBookmarks().map { entities -> entities.map { it.toDomain() } }

    val latestHistoryFlow: Flow<ReadingHistoryItem?> =
        quranDao.observeLatestReadingHistory().map { it?.toDomain() }

    val allHistoryFlow: Flow<List<ReadingHistoryItem>> =
        quranDao.observeAllReadingHistory().map { entities -> entities.map { it.toDomain() } }

    fun observeAyahs(surahNumber: Int): Flow<List<AyahItem>> =
        quranDao.observeAyahsBySurah(surahNumber).map { entities -> entities.map { it.toDomain() } }

    fun observeTajweed(surahNumber: Int): Flow<List<AyahTajweedData>> =
        quranDao.observeTajweedBySurah(surahNumber).map { entities -> entities.map { it.toDomain() } }

    suspend fun getSurahInfo(surahNumber: Int): SurahInfo? = withContext(Dispatchers.IO) {
        quranDao.getSurahByNumber(surahNumber)?.toDomain()
    }

    suspend fun ensureSurahsLoaded(forceRefresh: Boolean = false): Result<List<SurahInfo>> =
        withContext(Dispatchers.IO) {
            val cached = quranDao.getAllSurahsOnce()
            if (cached.size == 114 && !forceRefresh) {
                return@withContext Result.success(cached.map { it.toDomain() })
            }

            // Primary source: Quran.com API v4 (Indonesian translated surah names + bismillah_pre)
            val primaryResult = runCatching {
                val response = quranComApi.getChapters(language = "id")
                require(response.chapters.size == 114) {
                    "Respons daftar surah tidak lengkap (${response.chapters.size})"
                }
                response.chapters.map { ch ->
                    SurahEntity(
                        number = ch.id,
                        nameArabic = ch.nameArabic,
                        nameLatin = ch.nameSimple,
                        nameMeaning = ch.translatedName?.name.orEmpty(),
                        versesCount = ch.versesCount,
                        revelationType = ch.revelationPlace,
                        bismillahPre = ch.bismillahPre,
                        sourceName = "Quran.com API v4"
                    )
                }
            }

            val entities = primaryResult.getOrElse {
                // Fallback source: Al-Quran Cloud API v1
                val fallbackResult = runCatching {
                    val response = alQuranCloudApi.getSurahs()
                    require(response.code == 200 && response.data.size == 114) {
                        "Respons cadangan surah tidak valid"
                    }
                    response.data.map { s ->
                        SurahEntity(
                            number = s.number,
                            nameArabic = s.name,
                            nameLatin = s.englishName,
                            nameMeaning = s.englishNameTranslation,
                            versesCount = s.numberOfAyahs,
                            revelationType = s.revelationType,
                            bismillahPre = s.number != 1 && s.number != 9,
                            sourceName = "Al-Quran Cloud API v1"
                        )
                    }
                }
                fallbackResult.getOrElse { error ->
                    if (cached.isNotEmpty()) {
                        return@withContext Result.success(cached.map { it.toDomain() })
                    }
                    return@withContext Result.failure(error)
                }
            }

            quranDao.insertSurahs(entities)
            Result.success(entities.map { it.toDomain() })
        }

    suspend fun ensureSurahAyahsLoaded(
        surahNumber: Int,
        forceRefresh: Boolean = false
    ): Result<List<AyahItem>> = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114) { "Nomor surah harus antara 1 dan 114" }

        val cached = quranDao.getAyahsBySurahOnce(surahNumber)
        if (cached.isNotEmpty() && !forceRefresh) {
            return@withContext Result.success(cached.map { it.toDomain() })
        }

        val networkResult = runCatching {
            val response = alQuranCloudApi.getSurahWithEditions(surahNumber)
            require(response.code == 200 && response.data.size >= 2) {
                "Respons ayat surah $surahNumber tidak valid"
            }

            val arabicEdition = response.data.firstOrNull {
                it.edition?.identifier == "quran-uthmani"
            } ?: response.data[0]
            val idEdition = response.data.firstOrNull {
                it.edition?.identifier == "id.indonesian"
            } ?: response.data[1]
            val translitEdition = response.data.firstOrNull {
                it.edition?.identifier == "en.transliteration"
            }

            val arabicAyahs = arabicEdition.ayahs
            val idAyahsByNumber = idEdition.ayahs.associateBy { it.numberInSurah }
            val translitByNumber = translitEdition?.ayahs?.associateBy { it.numberInSurah }.orEmpty()

            require(arabicAyahs.isNotEmpty()) { "Daftar ayat kosong" }

            arabicAyahs.sortedBy { it.numberInSurah }.map { ayah ->
                val cleanedArabic = cleanLeadingBasmalahIfNeeded(
                    surahNumber = surahNumber,
                    ayahNumber = ayah.numberInSurah,
                    rawArabic = ayah.text
                )
                AyahEntity(
                    surahNumber = surahNumber,
                    ayahNumber = ayah.numberInSurah,
                    globalAyahNumber = ayah.number,
                    arabicText = cleanedArabic,
                    translationId = idAyahsByNumber[ayah.numberInSurah]?.text.orEmpty(),
                    transliteration = translitByNumber[ayah.numberInSurah]?.text.orEmpty(),
                    juz = ayah.juz,
                    page = ayah.page,
                    sourceName = "Al-Quran Cloud (quran-uthmani & id.indonesian)"
                )
            }
        }

        networkResult.fold(
            onSuccess = { entities ->
                quranDao.insertAyahs(entities)
                Result.success(entities.map { it.toDomain() })
            },
            onFailure = { error ->
                if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    Result.failure(error)
                }
            }
        )
    }

    /**
     * Loads and caches verified Tajwid markup for a surah from Quran.com API v4 (`uthmani_tajweed`)
     * or Al-Quran Cloud (`quran-tajweed`). Never invents heuristic Tajwid colors.
     */
    suspend fun ensureSurahTajweedLoaded(
        surahNumber: Int,
        forceRefresh: Boolean = false
    ): Result<List<AyahTajweedData>> = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114) { "Nomor surah harus antara 1 dan 114" }

        val cached = quranDao.getTajweedBySurahOnce(surahNumber)
        if (cached.isNotEmpty() && !forceRefresh) {
            return@withContext Result.success(cached.map { it.toDomain() })
        }

        val now = System.currentTimeMillis()
        val primary = runCatching {
            val res = quranComApi.getTajweedByChapter(surahNumber)
            require(res.verses.isNotEmpty()) { "Data tajwid Quran.com kosong" }
            res.verses.mapNotNull { verse ->
                val ayahNum = verse.verseKey.substringAfter(":").toIntOrNull() ?: return@mapNotNull null
                val cleaned = TajweedParser.cleanLeadingBasmalahInTaggedText(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNum,
                    rawTaggedText = verse.textUthmaniTajweed
                )
                AyahTajweedEntity(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNum,
                    rawTaggedText = cleaned,
                    sourceName = "Quran.com API v4 (uthmani_tajweed)",
                    updatedAt = now
                )
            }.also { require(it.isNotEmpty()) { "Mapping tajwid kosong" } }
        }

        val entities = primary.getOrElse {
            val fallback = runCatching {
                val res = alQuranCloudApi.getSurahSingleEdition(surahNumber, "quran-tajweed")
                val ayahs = res.data?.ayahs.orEmpty()
                require(res.code == 200 && ayahs.isNotEmpty()) { "Data tajwid Al-Quran Cloud kosong" }
                ayahs.map { dto ->
                    val cleaned = TajweedParser.cleanLeadingBasmalahInTaggedText(
                        surahNumber = surahNumber,
                        ayahNumber = dto.numberInSurah,
                        rawTaggedText = dto.text
                    )
                    AyahTajweedEntity(
                        surahNumber = surahNumber,
                        ayahNumber = dto.numberInSurah,
                        rawTaggedText = cleaned,
                        sourceName = "Al-Quran Cloud (quran-tajweed)",
                        updatedAt = now
                    )
                }
            }
            fallback.getOrElse { err ->
                if (cached.isNotEmpty()) {
                    return@withContext Result.success(cached.map { it.toDomain() })
                }
                return@withContext Result.failure(err)
            }
        }

        quranDao.insertTajweedItems(entities)
        Result.success(entities.map { it.toDomain() })
    }

    /**
     * Offline-first Tafsir retrieval for a surah and source. Never generates fake tafsir text.
     */
    suspend fun ensureSurahTafsirLoaded(
        surahNumber: Int,
        source: TafsirSourceOption,
        forceRefresh: Boolean = false
    ): Result<List<AyahTafsirItem>> = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114) { "Nomor surah harus antara 1 dan 114" }

        val cached = quranDao.getTafsirsForSurahOnce(surahNumber, source.key)
        if (cached.isNotEmpty() && !forceRefresh) {
            return@withContext Result.success(cached.map { it.toDomain() })
        }

        val now = System.currentTimeMillis()
        val fetched = runCatching {
            when (source) {
                TafsirSourceOption.MUNTAKHAB_ID,
                TafsirSourceOption.JALALAYN_ID -> {
                    val res = alQuranCloudApi.getSurahSingleEdition(surahNumber, source.key)
                    val ayahs = res.data?.ayahs.orEmpty()
                    require(res.code == 200 && ayahs.isNotEmpty()) {
                        "Sumber tafsir ${source.displayName} belum tersedia untuk surah ini."
                    }
                    ayahs.map { dto ->
                        AyahTafsirEntity(
                            surahNumber = surahNumber,
                            ayahNumber = dto.numberInSurah,
                            sourceKey = source.key,
                            sourceName = source.displayName,
                            languageLabel = source.languageLabel,
                            tafsirText = TajweedParser.formatTafsirPlainText(dto.text),
                            referenceUrl = "https://alquran.cloud/surah/$surahNumber/${dto.numberInSurah}",
                            updatedAt = now
                        )
                    }
                }

                TafsirSourceOption.IBN_KATHIR_EN -> {
                    val res = quranComApi.getTafsirByChapter(tafsirId = 169, chapterNumber = surahNumber)
                    require(res.tafsirs.isNotEmpty()) {
                        "Sumber tafsir ${source.displayName} belum tersedia untuk surah ini."
                    }
                    res.tafsirs.mapNotNull { entry ->
                        val ayahNum = entry.verseKey.substringAfter(":").toIntOrNull() ?: return@mapNotNull null
                        AyahTafsirEntity(
                            surahNumber = surahNumber,
                            ayahNumber = ayahNum,
                            sourceKey = source.key,
                            sourceName = source.displayName,
                            languageLabel = source.languageLabel,
                            tafsirText = TajweedParser.formatTafsirPlainText(entry.text),
                            referenceUrl = "https://quran.com/$surahNumber/$ayahNum/tafsirs/en-tafisr-ibn-kathir",
                            updatedAt = now
                        )
                    }.also {
                        require(it.isNotEmpty()) { "Data tafsir tidak memiliki nomor ayat yang valid." }
                    }
                }
            }
        }

        fetched.fold(
            onSuccess = { entities ->
                quranDao.insertTafsirs(entities)
                Result.success(entities.map { it.toDomain() })
            },
            onFailure = { error ->
                if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    Result.failure(error)
                }
            }
        )
    }

    suspend fun getCachedTafsirForAyah(
        surahNumber: Int,
        ayahNumber: Int,
        sourceKey: String
    ): AyahTafsirItem? = withContext(Dispatchers.IO) {
        quranDao.getTafsirForAyahOnce(surahNumber, ayahNumber, sourceKey)?.toDomain()
    }

    suspend fun searchVerses(rawQuery: String): Result<List<AyahSearchResult>> =
        withContext(Dispatchers.IO) {
            val query = rawQuery.trim()
            if (query.isEmpty()) return@withContext Result.success(emptyList())

            // 1. Direct surah:ayah reference lookup (e.g. "2:255" or "2 255")
            val refMatch = Regex("^(\\d{1,3})\\s*[:\\s]\\s*(\\d{1,3})$").matchEntire(query)
            if (refMatch != null) {
                val surahNum = refMatch.groupValues[1].toIntOrNull()
                val ayahNum = refMatch.groupValues[2].toIntOrNull()
                if (surahNum != null && ayahNum != null && surahNum in 1..114) {
                    val surah = quranDao.getSurahByNumber(surahNum)
                    val ayahsResult = ensureSurahAyahsLoaded(surahNum)
                    val targetAyah = ayahsResult.getOrNull()?.firstOrNull { it.ayahNumber == ayahNum }
                    if (targetAyah != null) {
                        return@withContext Result.success(
                            listOf(
                                AyahSearchResult(
                                    surahNumber = surahNum,
                                    surahNameLatin = surah?.nameLatin ?: "Surah $surahNum",
                                    surahNameArabic = surah?.nameArabic.orEmpty(),
                                    ayahNumber = ayahNum,
                                    translationText = targetAyah.translationId
                                )
                            )
                        )
                    }
                }
            }

            if (query.length < 3) {
                return@withContext Result.success(emptyList())
            }

            // 2. Local offline-first search across cached Arabic, Transliteration & Indonesian Translation
            val localMatches = quranDao.searchCachedAyahs(query).map { row ->
                AyahSearchResult(
                    surahNumber = row.surahNumber,
                    surahNameLatin = row.surahNameLatin,
                    surahNameArabic = row.surahNameArabic,
                    ayahNumber = row.ayahNumber,
                    translationText = row.translationId
                )
            }

            // 3. Also query remote Indonesian search API when online and merge unique results
            val remoteResult = runCatching {
                val response = alQuranCloudApi.searchIndonesianTranslation(query)
                val matches = response.data?.matches.orEmpty()
                matches.take(50).mapNotNull { match ->
                    val s = match.surah ?: return@mapNotNull null
                    AyahSearchResult(
                        surahNumber = s.number,
                        surahNameLatin = s.englishName,
                        surahNameArabic = s.name,
                        ayahNumber = match.numberInSurah,
                        translationText = match.text
                    )
                }
            }

            remoteResult.fold(
                onSuccess = { remoteMatches ->
                    val merged = LinkedHashMap<String, AyahSearchResult>()
                    localMatches.forEach { merged["${it.surahNumber}:${it.ayahNumber}"] = it }
                    remoteMatches.forEach {
                        merged.putIfAbsent("${it.surahNumber}:${it.ayahNumber}", it)
                    }
                    Result.success(merged.values.take(60))
                },
                onFailure = { error ->
                    if (localMatches.isNotEmpty()) {
                        Result.success(localMatches)
                    } else if (quranDao.getTotalCachedAyahCountOnce() > 0) {
                        // Offline and no cached matches found — return empty matches honestly
                        Result.success(emptyList())
                    } else {
                        Result.failure(error)
                    }
                }
            )
        }

    suspend fun toggleBookmark(
        surah: SurahInfo,
        ayah: AyahItem,
        note: String = "",
        collectionName: String = QuranBookmark.DEFAULT_BOOKMARK_COLLECTION,
        label: String = ""
    ) = withContext(Dispatchers.IO) {
        val id = bookmarkId(surah.number, ayah.ayahNumber)
        quranDao.upsertBookmark(
            BookmarkEntity(
                id = id,
                surahNumber = surah.number,
                ayahNumber = ayah.ayahNumber,
                surahNameLatin = surah.nameLatin,
                surahNameArabic = surah.nameArabic,
                arabicText = ayah.arabicText,
                translationId = ayah.translationId,
                note = note.trim(),
                createdAt = System.currentTimeMillis(),
                collectionName = collectionName.trim().ifBlank { QuranBookmark.DEFAULT_BOOKMARK_COLLECTION },
                label = label.trim()
            )
        )
    }

    suspend fun updateBookmarkNote(bookmark: QuranBookmark, note: String) =
        updateBookmarkDetails(
            bookmark = bookmark,
            note = note,
            collectionName = bookmark.collectionName,
            label = bookmark.label
        )

    suspend fun updateBookmarkDetails(
        bookmark: QuranBookmark,
        note: String,
        collectionName: String,
        label: String
    ) = withContext(Dispatchers.IO) {
        quranDao.upsertBookmark(
            BookmarkEntity(
                id = bookmark.id,
                surahNumber = bookmark.surahNumber,
                ayahNumber = bookmark.ayahNumber,
                surahNameLatin = bookmark.surahNameLatin,
                surahNameArabic = bookmark.surahNameArabic,
                arabicText = bookmark.arabicText,
                translationId = bookmark.translationId,
                note = note.trim(),
                createdAt = bookmark.createdAt,
                collectionName = collectionName.trim().ifBlank { QuranBookmark.DEFAULT_BOOKMARK_COLLECTION },
                label = label.trim()
            )
        )
    }

    suspend fun removeBookmark(surahNumber: Int, ayahNumber: Int) =
        withContext(Dispatchers.IO) {
            quranDao.deleteBookmarkById(bookmarkId(surahNumber, ayahNumber))
        }

    suspend fun deleteBookmarkById(id: String) = withContext(Dispatchers.IO) {
        quranDao.deleteBookmarkById(id)
    }

    suspend fun recordReadingPosition(surah: SurahInfo, ayahNumber: Int) =
        withContext(Dispatchers.IO) {
            quranDao.upsertReadingHistory(
                ReadingHistoryEntity(
                    surahNumber = surah.number,
                    ayahNumber = ayahNumber.coerceIn(1, surah.versesCount.coerceAtLeast(1)),
                    surahNameLatin = surah.nameLatin,
                    surahNameArabic = surah.nameArabic,
                    versesCount = surah.versesCount,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

    companion object {
        fun bookmarkId(surahNumber: Int, ayahNumber: Int): String = "$surahNumber:$ayahNumber"

        /**
         * In Al-Quran Cloud's quran-uthmani edition, Ayah 1 of Surahs 2..114 (except Surah 9)
         * includes the opening Basmalah prefix inside Ayah 1's string.
         * Surah 1 keeps Basmalah as Ayah 1; Surah 9 has no Basmalah.
         */
        internal fun cleanLeadingBasmalahIfNeeded(
            surahNumber: Int,
            ayahNumber: Int,
            rawArabic: String
        ): String {
            val trimmed = rawArabic.trim()
            if (ayahNumber != 1 || surahNumber == 1 || surahNumber == 9) {
                return trimmed
            }
            val rahimMarker = "ٱلرَّحِيمِ"
            if (trimmed.startsWith("بِسْمِ")) {
                val idx = trimmed.indexOf(rahimMarker)
                if (idx in 15..55) {
                    val remainder = trimmed.substring(idx + rahimMarker.length).trim()
                    if (remainder.isNotEmpty()) {
                        return remainder
                    }
                }
            }
            return trimmed
        }
    }
}
