package com.example.data.repository

import com.example.core.model.DailyHadithItem
import com.example.core.model.HadithBookmark
import com.example.core.model.HadithCollectionInfo
import com.example.core.model.HadithGrade
import com.example.core.model.HadithHistoryItem
import com.example.core.model.HadithItem
import com.example.core.model.HadithSearchResult
import com.example.core.model.HadithSectionInfo
import com.example.data.local.DailyHadithEntity
import com.example.data.local.HadithBookmarkEntity
import com.example.data.local.HadithCollectionEntity
import com.example.data.local.HadithDao
import com.example.data.local.HadithHistoryEntity
import com.example.data.local.HadithItemEntity
import com.example.data.local.HadithSectionEntity
import com.example.data.remote.HadithApiService
import com.example.data.remote.HadithBookEditionsDto
import com.example.data.remote.HadithEditionResponseDto
import com.example.data.remote.HadithInfoBookDto
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class HadithRepository(
    private val hadithDao: HadithDao,
    private val primaryApi: HadithApiService,
    private val fallbackApi: HadithApiService
) {

    val collectionsFlow: Flow<List<HadithCollectionInfo>> =
        hadithDao.observeCollections().map { list -> sortCollections(list.map { it.toDomain() }) }

    val bookmarksFlow: Flow<List<HadithBookmark>> =
        hadithDao.observeBookmarks().map { list -> list.map { it.toDomain() } }

    val latestHistoryFlow: Flow<HadithHistoryItem?> =
        hadithDao.observeLatestHistory().map { it?.toDomain() }

    fun observeSections(bookKey: String): Flow<List<HadithSectionInfo>> =
        hadithDao.observeSections(bookKey).map { list -> list.map { it.toDomain() } }

    fun observeHadithsBySection(bookKey: String, sectionNumber: Int): Flow<List<HadithItem>> =
        hadithDao.observeHadithsBySection(bookKey, sectionNumber).map { list -> list.map { it.toDomain() } }

    suspend fun getCollectionInfo(bookKey: String): HadithCollectionInfo? = withContext(Dispatchers.IO) {
        hadithDao.getCollectionByKey(bookKey)?.toDomain()
    }

    suspend fun ensureCollectionsLoaded(forceRefresh: Boolean = false): Result<List<HadithCollectionInfo>> =
        withContext(Dispatchers.IO) {
            val cached = hadithDao.getCollectionsOnce()
            if (cached.isNotEmpty() && !forceRefresh) {
                return@withContext Result.success(sortCollections(cached.map { it.toDomain() }))
            }

            val networkResult = runCatching {
                coroutineScope {
                    val editionsDeferred = async { fetchEditionsWithFallback() }
                    val infoDeferred = async { runCatching { fetchInfoWithFallback() }.getOrNull() }

                    val editionsMap = editionsDeferred.await()
                    val infoMap = infoDeferred.await().orEmpty()

                    require(editionsMap.isNotEmpty()) { "Daftar koleksi hadis kosong dari API" }

                    val sectionEntities = mutableListOf<HadithSectionEntity>()
                    val collectionEntities = editionsMap.mapNotNull { (bookKey, bookDto) ->
                        mapCollectionEntity(
                            bookKey = bookKey,
                            bookDto = bookDto,
                            infoDto = infoMap[bookKey],
                            outSections = sectionEntities
                        )
                    }

                    require(collectionEntities.isNotEmpty()) { "Tidak ada koleksi hadis yang valid" }

                    hadithDao.insertCollections(collectionEntities)
                    if (sectionEntities.isNotEmpty()) {
                        hadithDao.insertSections(sectionEntities)
                    }

                    sortCollections(collectionEntities.map { it.toDomain() })
                }
            }

            networkResult.fold(
                onSuccess = { Result.success(it) },
                onFailure = { err ->
                    if (cached.isNotEmpty()) {
                        Result.success(sortCollections(cached.map { it.toDomain() }))
                    } else {
                        Result.failure(err)
                    }
                }
            )
        }

    suspend fun ensureBookSectionsLoaded(bookKey: String): Result<List<HadithSectionInfo>> =
        withContext(Dispatchers.IO) {
            val cached = hadithDao.getSectionsOnce(bookKey)
            if (cached.isNotEmpty()) {
                return@withContext Result.success(cached.map { it.toDomain() })
            }

            // Refresh info map to extract sections
            val infoResult = runCatching {
                val infoMap = fetchInfoWithFallback()
                val info = infoMap[bookKey]
                val extracted = extractSectionsFromMetadata(bookKey, info?.metadata)
                if (extracted.isNotEmpty()) {
                    hadithDao.insertSections(extracted)
                    extracted.map { it.toDomain() }
                } else {
                    emptyList()
                }
            }

            infoResult.fold(
                onSuccess = { list ->
                    if (list.isNotEmpty()) {
                        Result.success(list)
                    } else {
                        // Some smaller collections (like nawawi40 / qudsi40 / dehlawi40) have no sections
                        val collection = hadithDao.getCollectionByKey(bookKey)?.toDomain()
                        if (collection != null && !collection.hasSections) {
                            val singleSection = HadithSectionEntity(
                                bookKey = bookKey,
                                sectionNumber = 0,
                                title = collection.name,
                                hadithFirst = 1.0,
                                hadithLast = collection.totalHadiths.toDouble()
                            )
                            hadithDao.insertSections(listOf(singleSection))
                            Result.success(listOf(singleSection.toDomain()))
                        } else {
                            Result.success(emptyList())
                        }
                    }
                },
                onFailure = { err ->
                    if (cached.isNotEmpty()) {
                        Result.success(cached.map { it.toDomain() })
                    } else {
                        Result.failure(err)
                    }
                }
            )
        }

    suspend fun ensureSectionHadithsLoaded(
        bookKey: String,
        sectionNumber: Int,
        forceRefresh: Boolean = false
    ): Result<List<HadithItem>> = withContext(Dispatchers.IO) {
        val cached = hadithDao.getHadithsBySectionOnce(bookKey, sectionNumber)
        if (cached.isNotEmpty() && !forceRefresh) {
            return@withContext Result.success(cached.map { it.toDomain() })
        }

        if (hadithDao.getCollectionByKey(bookKey) == null) {
            ensureCollectionsLoaded(forceRefresh = false)
        }
        val collection = hadithDao.getCollectionByKey(bookKey)?.toDomain()
            ?: return@withContext Result.failure(IllegalStateException("Koleksi $bookKey tidak ditemukan"))

        val sections = hadithDao.getSectionsOnce(bookKey)
        val sectionTitle = sections.firstOrNull { it.sectionNumber == sectionNumber }?.title ?: "Bab $sectionNumber"

        val networkResult = runCatching {
            coroutineScope {
                val araDeferred = collection.arabicEdition?.let { ed ->
                    async {
                        runCatching {
                            if (collection.hasSections) {
                                fetchSectionWithFallback(ed, sectionNumber)
                            } else {
                                fetchFullEditionWithFallback(ed)
                            }
                        }.getOrNull()
                    }
                }
                val indDeferred = collection.indonesianEdition?.let { ed ->
                    async {
                        runCatching {
                            if (collection.hasSections) {
                                fetchSectionWithFallback(ed, sectionNumber)
                            } else {
                                fetchFullEditionWithFallback(ed)
                            }
                        }.getOrNull()
                    }
                }
                val engDeferred = collection.englishEdition?.let { ed ->
                    async {
                        runCatching {
                            if (collection.hasSections) {
                                fetchSectionWithFallback(ed, sectionNumber)
                            } else {
                                fetchFullEditionWithFallback(ed)
                            }
                        }.getOrNull()
                    }
                }

                val araResp = araDeferred?.await()
                val indResp = indDeferred?.await()
                val engResp = engDeferred?.await()

                require(araResp != null || indResp != null || engResp != null) {
                    "Gagal mengambil data bab $sectionNumber dari $bookKey"
                }

                val merged = mergeResponsesToEntities(
                    collection = collection,
                    sectionNumber = sectionNumber,
                    sectionTitle = sectionTitle,
                    araResp = araResp,
                    indResp = indResp,
                    engResp = engResp
                )

                require(merged.isNotEmpty()) { "Daftar hadis pada bab ini kosong" }
                hadithDao.insertHadiths(merged)
                merged.map { it.toDomain() }
            }
        }

        networkResult.fold(
            onSuccess = { Result.success(it) },
            onFailure = { err ->
                if (cached.isNotEmpty()) {
                    Result.success(cached.map { it.toDomain() })
                } else {
                    Result.failure(err)
                }
            }
        )
    }

    suspend fun getOrFetchHadith(
        bookKey: String,
        hadithNumber: String
    ): Result<HadithItem> = withContext(Dispatchers.IO) {
        val cleanNum = hadithNumber.trim()
        val cached = hadithDao.getHadithOnce(bookKey, cleanNum)
        if (cached != null) {
            return@withContext Result.success(cached.toDomain())
        }

        if (hadithDao.getCollectionByKey(bookKey) == null) {
            ensureCollectionsLoaded(forceRefresh = false)
        }
        val collection = hadithDao.getCollectionByKey(bookKey)?.toDomain()
            ?: return@withContext Result.failure(IllegalStateException("Kitab $bookKey tidak ditemukan"))

        val networkResult = runCatching {
            coroutineScope {
                val araDeferred = collection.arabicEdition?.let { ed ->
                    async { runCatching { fetchSingleHadithWithFallback(ed, cleanNum) }.getOrNull() }
                }
                val indDeferred = collection.indonesianEdition?.let { ed ->
                    async { runCatching { fetchSingleHadithWithFallback(ed, cleanNum) }.getOrNull() }
                }
                val engDeferred = collection.englishEdition?.let { ed ->
                    async { runCatching { fetchSingleHadithWithFallback(ed, cleanNum) }.getOrNull() }
                }

                val araResp = araDeferred?.await()
                val indResp = indDeferred?.await()
                val engResp = engDeferred?.await()

                require(araResp != null || indResp != null || engResp != null) {
                    "Hadis nomor $cleanNum tidak ditemukan pada ${collection.name}"
                }

                val sectionMap = (indResp?.metadata ?: engResp?.metadata ?: araResp?.metadata)?.resolvedSections().orEmpty()
                val refBook = indResp?.hadiths?.firstOrNull()?.reference?.book
                    ?: engResp?.hadiths?.firstOrNull()?.reference?.book
                    ?: araResp?.hadiths?.firstOrNull()?.reference?.book
                    ?: 0
                val sectionTitle = sectionMap[refBook.toString()] ?: "Hadis #$cleanNum"

                val merged = mergeResponsesToEntities(
                    collection = collection,
                    sectionNumber = refBook,
                    sectionTitle = sectionTitle,
                    araResp = araResp,
                    indResp = indResp,
                    engResp = engResp
                )

                val item = merged.firstOrNull()
                    ?: error("Data hadis nomor $cleanNum kosong")
                hadithDao.insertHadiths(listOf(item))
                item.toDomain()
            }
        }

        networkResult
    }

    suspend fun ensureDailyHadithLoaded(forceRefresh: Boolean = false): Result<DailyHadithItem> =
        withContext(Dispatchers.IO) {
            val todayKey = currentLocalDateKey()
            if (!forceRefresh) {
                val savedDaily = hadithDao.getDailyHadithEntry(todayKey)
                if (savedDaily != null) {
                    val savedItem = hadithDao.getHadithOnce(savedDaily.bookKey, savedDaily.hadithNumber)
                    if (savedItem != null) {
                        return@withContext Result.success(
                            DailyHadithItem(
                                dateKey = todayKey,
                                hadith = savedItem.toDomain(),
                                fetchedAt = savedDaily.fetchedAt
                            )
                        )
                    }
                }
            }

            // Ensure collections metadata exists first
            val collectionsResult = ensureCollectionsLoaded(forceRefresh = false)
            val collections = collectionsResult.getOrElse {
                return@withContext Result.failure(it)
            }

            val preferredKeys = listOf("bukhari", "muslim", "abudawud", "tirmidhi", "nasai", "ibnmajah")
            val candidates = collections.filter { it.bookKey in preferredKeys && it.totalHadiths > 0 }
                .ifEmpty { collections.filter { it.totalHadiths > 0 } }

            if (candidates.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Koleksi hadis tidak tersedia"))
            }

            val daySeed = abs(todayKey.hashCode())
            val selectedBook = candidates[daySeed % candidates.size]
            val maxHadith = selectedBook.totalHadiths.coerceAtMost(2000).coerceAtLeast(1)

            // Try up to 4 deterministic offsets so a skipped API number never breaks Daily Hadith
            for (attempt in 0 until 4) {
                val targetNum = (((daySeed / 7) + attempt * 13) % maxHadith) + 1
                val fetched = getOrFetchHadith(selectedBook.bookKey, targetNum.toString())
                val item = fetched.getOrNull()
                if (item != null && (item.arabicText.isNotBlank() || item.bestTranslationText.isNotBlank())) {
                    val now = System.currentTimeMillis()
                    hadithDao.upsertDailyHadithEntry(
                        DailyHadithEntity(
                            dateKey = todayKey,
                            bookKey = item.bookKey,
                            hadithNumber = item.hadithNumber,
                            fetchedAt = now
                        )
                    )
                    return@withContext Result.success(
                        DailyHadithItem(
                            dateKey = todayKey,
                            hadith = item,
                            fetchedAt = now
                        )
                    )
                }
            }

            Result.failure(IllegalStateException("Tidak dapat mengambil hadis harian dari API"))
        }

    suspend fun searchLocalCache(rawQuery: String): List<HadithSearchResult> =
        withContext(Dispatchers.IO) {
            val query = rawQuery.trim()
            if (query.isEmpty()) return@withContext emptyList()
            val matches = hadithDao.searchCachedHadiths(query)
            matches.map { entity ->
                val domain = entity.toDomain()
                val sourceText = domain.bestTranslationText.ifBlank { domain.arabicText }
                val idx = sourceText.indexOf(query, ignoreCase = true)
                val snippet = if (idx >= 0) {
                    val start = (idx - 35).coerceAtLeast(0)
                    val end = (idx + query.length + 95).coerceAtMost(sourceText.length)
                    val prefix = if (start > 0) "…" else ""
                    val suffix = if (end < sourceText.length) "…" else ""
                    "$prefix${sourceText.substring(start, end)}$suffix"
                } else {
                    sourceText.take(140) + if (sourceText.length > 140) "…" else ""
                }
                HadithSearchResult(
                    hadith = domain,
                    matchedSnippet = snippet,
                    isFromLocalCache = true
                )
            }
        }

    suspend fun toggleBookmark(item: HadithItem) = withContext(Dispatchers.IO) {
        val id = bookmarkId(item.bookKey, item.hadithNumber)
        val existing = hadithDao.getBookmarkByIdOnce(id)
        if (existing != null) {
            hadithDao.deleteBookmarkById(id)
            return@withContext
        }
        hadithDao.upsertBookmark(
            HadithBookmarkEntity(
                id = id,
                bookKey = item.bookKey,
                bookName = item.bookName,
                hadithNumber = item.hadithNumber,
                sectionNumber = item.sectionNumber,
                sectionTitle = item.sectionTitle,
                arabicText = item.arabicText,
                translationText = item.bestTranslationText,
                translationLabel = item.bestTranslationLanguageLabel,
                gradesSummary = item.grades.joinToString(" • ") {
                    if (it.scholarName.isNotBlank()) "${it.scholarName}: ${it.grade}" else it.grade
                },
                sourceLabel = item.sourceLabel,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeBookmark(bookKey: String, hadithNumber: String) = withContext(Dispatchers.IO) {
        hadithDao.deleteBookmarkById(bookmarkId(bookKey, hadithNumber))
    }

    suspend fun deleteBookmarkById(id: String) = withContext(Dispatchers.IO) {
        hadithDao.deleteBookmarkById(id)
    }

    suspend fun recordReadingHistory(item: HadithItem) = withContext(Dispatchers.IO) {
        hadithDao.upsertHistory(
            HadithHistoryEntity(
                id = 1,
                bookKey = item.bookKey,
                bookName = item.bookName,
                hadithNumber = item.hadithNumber,
                sectionNumber = item.sectionNumber,
                sectionTitle = item.sectionTitle,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun fetchEditionsWithFallback(): Map<String, HadithBookEditionsDto> {
        return runCatching { primaryApi.getEditionsMin() }
            .recoverCatching { primaryApi.getEditionsFull() }
            .recoverCatching { fallbackApi.getEditionsMin() }
            .getOrThrow()
    }

    private suspend fun fetchInfoWithFallback(): Map<String, HadithInfoBookDto> {
        return runCatching { primaryApi.getInfoMin() }
            .recoverCatching { primaryApi.getInfoFull() }
            .recoverCatching { fallbackApi.getInfoMin() }
            .getOrThrow()
    }

    private suspend fun fetchSectionWithFallback(edition: String, section: Int): HadithEditionResponseDto {
        return runCatching { primaryApi.getSectionMin(edition, section) }
            .recoverCatching { primaryApi.getSectionFull(edition, section) }
            .recoverCatching { fallbackApi.getSectionMin(edition, section) }
            .getOrThrow()
    }

    private suspend fun fetchSingleHadithWithFallback(edition: String, number: String): HadithEditionResponseDto {
        return runCatching { primaryApi.getSingleHadithMin(edition, number) }
            .recoverCatching { primaryApi.getSingleHadithFull(edition, number) }
            .recoverCatching { fallbackApi.getSingleHadithMin(edition, number) }
            .getOrThrow()
    }

    private suspend fun fetchFullEditionWithFallback(edition: String): HadithEditionResponseDto {
        return runCatching { primaryApi.getFullEditionMin(edition) }
            .recoverCatching { fallbackApi.getFullEditionMin(edition) }
            .getOrThrow()
    }

    private fun mapCollectionEntity(
        bookKey: String,
        bookDto: HadithBookEditionsDto,
        infoDto: HadithInfoBookDto?,
        outSections: MutableList<HadithSectionEntity>
    ): HadithCollectionEntity? {
        if (bookDto.collection.isEmpty()) return null

        val languages = bookDto.collection
            .map { it.language.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        // Prefer diacritic Arabic edition (e.g. ara-bukhari over ara-bukhari1)
        val arabicEdition = bookDto.collection
            .filter { it.name.startsWith("ara-") }
            .minByOrNull { if (it.name.last().isDigit()) 1 else 0 }
            ?.name

        val indonesianEdition = bookDto.collection
            .firstOrNull { it.name.startsWith("ind-") || it.language.equals("Indonesian", ignoreCase = true) }
            ?.name

        val englishEdition = bookDto.collection
            .firstOrNull { it.name.startsWith("eng-") || it.language.equals("English", ignoreCase = true) }
            ?.name

        val hasSections = bookDto.collection.any { it.hasSections }

        val sections = extractSectionsFromMetadata(bookKey, infoDto?.metadata)
        outSections.addAll(sections)

        val totalHadiths = sections
            .maxOfOrNull { it.hadithLast.toInt() }
            ?.takeIf { it > 0 }
            ?: 0

        return HadithCollectionEntity(
            bookKey = bookKey,
            name = bookDto.name.ifBlank { bookKey.replaceFirstChar { it.uppercase() } },
            availableLanguagesCsv = languages.joinToString(","),
            arabicEdition = arabicEdition,
            indonesianEdition = indonesianEdition,
            englishEdition = englishEdition,
            totalHadiths = totalHadiths,
            hasSections = hasSections,
            sourceLabel = "fawazahmed0/hadith-api"
        )
    }

    private fun extractSectionsFromMetadata(
        bookKey: String,
        metadata: com.example.data.remote.HadithMetadataDto?
    ): List<HadithSectionEntity> {
        if (metadata == null) return emptyList()
        val titles = metadata.resolvedSections()
        val details = metadata.resolvedSectionDetails()
        val keys = (titles.keys + details.keys).distinct()
        return keys.mapNotNull { key ->
            val secNum = key.toIntOrNull() ?: return@mapNotNull null
            val title = titles[key]?.trim().orEmpty()
            val detail = details[key]
            if (title.isBlank() && detail == null) return@mapNotNull null
            HadithSectionEntity(
                bookKey = bookKey,
                sectionNumber = secNum,
                title = title.ifBlank { "Bab $secNum" },
                hadithFirst = detail?.hadithnumberFirst ?: 0.0,
                hadithLast = detail?.hadithnumberLast ?: 0.0
            )
        }.sortedBy { it.sectionNumber }
    }

    private fun mergeResponsesToEntities(
        collection: HadithCollectionInfo,
        sectionNumber: Int,
        sectionTitle: String,
        araResp: HadithEditionResponseDto?,
        indResp: HadithEditionResponseDto?,
        engResp: HadithEditionResponseDto?
    ): List<HadithItemEntity> {
        val araMap = araResp?.hadiths?.associateBy { it.hadithnumber }.orEmpty()
        val indMap = indResp?.hadiths?.associateBy { it.hadithnumber }.orEmpty()
        val engMap = engResp?.hadiths?.associateBy { it.hadithnumber }.orEmpty()

        val orderedNumbers = linkedSetOf<String>().apply {
            araResp?.hadiths?.forEach { if (it.hadithnumber.isNotBlank()) add(it.hadithnumber) }
            indResp?.hadiths?.forEach { if (it.hadithnumber.isNotBlank()) add(it.hadithnumber) }
            engResp?.hadiths?.forEach { if (it.hadithnumber.isNotBlank()) add(it.hadithnumber) }
        }

        val now = System.currentTimeMillis()
        return orderedNumbers.mapNotNull { num ->
            val ara = araMap[num]
            val ind = indMap[num]
            val eng = engMap[num]

            val arabicText = ara?.text?.trim().orEmpty()
            val indText = ind?.text?.trim().orEmpty()
            val engText = eng?.text?.trim().orEmpty()
            if (arabicText.isBlank() && indText.isBlank() && engText.isBlank()) return@mapNotNull null

            val rawGrades = (ind?.grades.orEmpty() + eng?.grades.orEmpty() + ara?.grades.orEmpty())
                .mapNotNull { g ->
                    val gradeVal = g.grade.trim()
                    if (gradeVal.isBlank()) null
                    else HadithGrade(scholarName = g.name.trim(), grade = gradeVal)
                }
                .distinct()

            val ref = ind?.reference ?: eng?.reference ?: ara?.reference
            val arabicNum = ara?.arabicnumber?.ifBlank { ind?.arabicnumber.orEmpty() }
                ?: ind?.arabicnumber.orEmpty()

            HadithItemEntity(
                bookKey = collection.bookKey,
                bookName = collection.name,
                sectionNumber = sectionNumber,
                sectionTitle = sectionTitle,
                hadithNumber = num,
                arabicNumber = arabicNum,
                arabicText = arabicText,
                indonesianText = indText,
                englishText = engText,
                arabicSource = collection.arabicEdition,
                indonesianSource = collection.indonesianEdition,
                englishSource = collection.englishEdition,
                gradesEncoded = HadithItemEntity.encodeGrades(rawGrades),
                referenceBook = ref?.book,
                referenceHadith = ref?.hadith,
                sourceLabel = "fawazahmed0/hadith-api",
                cachedAt = now
            )
        }
    }

    private fun sortCollections(list: List<HadithCollectionInfo>): List<HadithCollectionInfo> {
        val priority = listOf(
            "bukhari",
            "muslim",
            "abudawud",
            "tirmidhi",
            "nasai",
            "ibnmajah",
            "malik",
            "nawawi",
            "qudsi",
            "dehlawi"
        )
        return list.sortedWith(
            compareBy<HadithCollectionInfo> {
                val idx = priority.indexOf(it.bookKey)
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenBy { it.name }
        )
    }

    companion object {
        fun bookmarkId(bookKey: String, hadithNumber: String): String = "$bookKey:$hadithNumber"

        fun currentLocalDateKey(date: Date = Date()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().apply { time = date }.time)
    }
}
