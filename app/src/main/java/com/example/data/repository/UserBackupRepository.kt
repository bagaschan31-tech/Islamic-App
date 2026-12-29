package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.core.model.AppLanguagePreference
import com.example.core.model.ArabicFontChoice
import com.example.core.model.AsrSchool
import com.example.core.model.BackupConstants
import com.example.core.model.BackupDocumentDto
import com.example.core.model.BackupExportResult
import com.example.core.model.BackupPayloadDto
import com.example.core.model.BackupSummaryPreview
import com.example.core.model.DailyWorshipLogBackupDto
import com.example.core.model.DoaBookmarkBackupDto
import com.example.core.model.DoaHistoryBackupDto
import com.example.core.model.DzikirFavoriteBackupDto
import com.example.core.model.DzikirProgressBackupDto
import com.example.core.model.HadithBookmarkBackupDto
import com.example.core.model.HadithHistoryBackupDto
import com.example.core.model.HadithSettingsBackupDto
import com.example.core.model.IbadahSettingsBackupDto
import com.example.core.model.KhatamDailyLogBackupDto
import com.example.core.model.KhatamPlanBackupDto
import com.example.core.model.LocationSource
import com.example.core.model.MemorizationBackupDto
import com.example.core.model.PersonalWorshipTargetBackupDto
import com.example.core.model.PrayerCalculationMethod
import com.example.core.model.PrayerMinuteOffsets
import com.example.core.model.PrayerNotificationSettings
import com.example.core.model.PrayerSettingsBackupDto
import com.example.core.model.ProfileThemeBackupDto
import com.example.core.model.QuranBookmarkBackupDto
import com.example.core.model.QuranHistoryBackupDto
import com.example.core.model.QuranSettingsBackupDto
import com.example.core.model.RamadanModePreference
import com.example.core.model.ReaderThemeOverride
import com.example.core.model.ReciterOption
import com.example.core.model.ReminderSoundChoice
import com.example.core.model.RestoreMode
import com.example.core.model.SavedCustomThemeSlot
import com.example.core.model.SavedLocation
import com.example.core.model.SavedLocationBackupDto
import com.example.core.model.TasbihActiveStateBackupDto
import com.example.core.model.TasbihSessionBackupDto
import com.example.core.model.ThemeMode
import com.example.core.model.ThemePresetId
import com.example.core.model.ThemeStudioConfig
import com.example.core.model.TimeFormatPreference
import com.example.core.model.ValidatedBackup
import com.example.core.model.WorshipChecklistBackupDto
import com.example.core.model.WorshipQuranReadAyahBackupDto
import com.example.core.model.WorshipTargetLogBackupDto
import com.example.data.local.BookmarkEntity
import com.example.data.local.DailyWorshipLogEntity
import com.example.data.local.DoaBookmarkEntity
import com.example.data.local.DoaHistoryEntity
import com.example.data.local.DzikirFavoriteEntity
import com.example.data.local.DzikirProgressEntity
import com.example.data.local.HadithBookmarkEntity
import com.example.data.local.HadithDao
import com.example.data.local.HadithHistoryEntity
import com.example.data.local.HadithSettingsRepository
import com.example.data.local.IbadahDao
import com.example.data.local.IbadahSettingsRepository
import com.example.data.local.KhatamDailyLogEntity
import com.example.data.local.KhatamPlanEntity
import com.example.data.local.MemorizationProgressEntity
import com.example.data.local.PersonalWorshipTargetEntity
import com.example.data.local.PrayerSettingsRepository
import com.example.data.local.QuranDao
import com.example.data.local.QuranSettingsRepository
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.TasbihActiveStateEntity
import com.example.data.local.TasbihSessionEntity
import com.example.data.local.WorshipChecklistEntryEntity
import com.example.data.local.WorshipQuranReadAyahEntity
import com.example.data.local.WorshipTargetLogEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.widget.PrayerWidgetProvider
import com.squareup.moshi.Moshi
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class UserBackupRepository(
    private val context: Context,
    private val quranDao: QuranDao,
    private val hadithDao: HadithDao,
    private val ibadahDao: IbadahDao,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val quranSettingsRepository: QuranSettingsRepository,
    private val hadithSettingsRepository: HadithSettingsRepository,
    private val ibadahSettingsRepository: IbadahSettingsRepository,
    private val prayerSettingsRepository: PrayerSettingsRepository
) {
    private val moshi: Moshi = Moshi.Builder().build()
    private val documentAdapter = moshi.adapter(BackupDocumentDto::class.java).indent("  ")
    private val compactDocumentAdapter = moshi.adapter(BackupDocumentDto::class.java)
    private val canonicalPayloadAdapter = moshi.adapter(BackupPayloadDto::class.java)

    suspend fun buildBackupJsonAndSummary(
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<String, BackupSummaryPreview> = withContext(Dispatchers.IO) {
        val profile = userPreferencesRepository.profileFlow.first()
        val theme = userPreferencesRepository.themeConfigFlow.first()
        val quranSettings = quranSettingsRepository.settingsFlow.first()
        val hadithSettings = hadithSettingsRepository.settingsFlow.first()
        val ibadahSettings = ibadahSettingsRepository.settingsFlow.first()
        val prayerSettings = prayerSettingsRepository.settingsFlow.first()

        val quranBookmarks = quranDao.getAllBookmarksOnce()
        val quranHistory = quranDao.getAllReadingHistoryOnce()
        val quranMem = quranDao.getAllMemorizationProgressOnce()
        val khatamPlan = quranDao.getActiveKhatamPlanOnce()
        val khatamLogs = quranDao.getAllKhatamDailyLogsOnce()

        val hadithBookmarks = hadithDao.getAllBookmarksOnce()
        val hadithHistory = hadithDao.getLatestHistoryOnce()

        val tasbihActive = ibadahDao.getTasbihActiveStateOnce()
        val tasbihSessions = ibadahDao.getAllTasbihSessionsOnce()
        val dailyWorshipLogs = ibadahDao.getAllDailyWorshipLogsOnce()
        val dzikirProgress = ibadahDao.getAllDzikirProgressOnce()
        val dzikirFavorites = ibadahDao.getAllDzikirFavoritesOnce()
        val doaBookmarks = ibadahDao.getAllDoaBookmarksOnce()
        val doaHistory = ibadahDao.getAllDoaHistoryOnce()
        val checklistEntries = ibadahDao.getAllChecklistEntriesOnce()
        val personalTargets = ibadahDao.getPersonalTargetsOnce()
        val targetLogs = ibadahDao.getAllTargetLogsOnce()
        val quranReadAyahs = ibadahDao.getAllQuranReadAyahsOnce()

        val payload = BackupPayloadDto(
            profileAndTheme = ProfileThemeBackupDto(
                userName = profile.userName,
                languageCode = profile.language.code,
                themeMode = theme.themeMode.storageValue,
                activePreset = theme.activePreset.storageValue,
                customPrimaryHex = theme.customPrimaryHex,
                customBackgroundHex = theme.customBackgroundHex,
                useCustomColors = theme.useCustomColors,
                reduceMotion = theme.reduceMotion,
                savedCustomSlotName = theme.savedCustomSlot?.name,
                savedCustomSlotPrimaryHex = theme.savedCustomSlot?.primaryHex,
                savedCustomSlotBackgroundHex = theme.savedCustomSlot?.backgroundHex
            ),
            quranSettings = QuranSettingsBackupDto(
                arabicFontSizeSp = quranSettings.arabicFontSizeSp,
                translationFontSizeSp = quranSettings.translationFontSizeSp,
                arabicFontKey = quranSettings.arabicFont.key,
                verseSpacingDp = quranSettings.verseSpacingDp,
                showTranslation = quranSettings.showTranslation,
                showTransliteration = quranSettings.showTransliteration,
                translationOnlyMode = quranSettings.translationOnlyMode,
                readerThemeKey = quranSettings.readerTheme.key,
                reciterId = quranSettings.reciter.id,
                playbackSpeed = quranSettings.playbackSpeed,
                focusMode = quranSettings.focusMode,
                fullScreenMode = quranSettings.fullScreenMode,
                showTajweed = quranSettings.showTajweed,
                preferredTafsirSourceKey = quranSettings.preferredTafsirSourceKey,
                autoAdvanceAudio = quranSettings.autoAdvanceAudio
            ),
            hadithSettings = HadithSettingsBackupDto(
                arabicFontSizeSp = hadithSettings.arabicFontSizeSp,
                translationFontSizeSp = hadithSettings.translationFontSizeSp,
                arabicFontKey = hadithSettings.arabicFont.key
            ),
            ibadahSettings = IbadahSettingsBackupDto(
                tasbihVibrationEnabled = ibadahSettings.tasbihVibrationEnabled,
                tasbihSoundEnabled = ibadahSettings.tasbihSoundEnabled,
                doaArabicFontSizeSp = ibadahSettings.doaArabicFontSizeSp,
                doaTranslationFontSizeSp = ibadahSettings.doaTranslationFontSizeSp,
                doaArabicFontKey = ibadahSettings.doaArabicFont.key
            ),
            prayerSettings = PrayerSettingsBackupDto(
                savedLocation = prayerSettings.savedLocation?.let { loc ->
                    SavedLocationBackupDto(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        cityName = loc.cityName,
                        regionName = loc.regionName,
                        source = loc.source.name,
                        updatedAtMillis = loc.updatedAtMillis
                    )
                },
                calculationMethodId = prayerSettings.calculationMethod.alAdhanId,
                asrSchoolId = prayerSettings.asrSchool.alAdhanId,
                timeFormat = prayerSettings.timeFormat.name,
                hijriAdjustmentDays = prayerSettings.hijriAdjustmentDays,
                ramadanModePreference = prayerSettings.ramadanModePreference.name,
                offsetFajr = prayerSettings.offsets.fajr,
                offsetDhuhr = prayerSettings.offsets.dhuhr,
                offsetAsr = prayerSettings.offsets.asr,
                offsetMaghrib = prayerSettings.offsets.maghrib,
                offsetIsha = prayerSettings.offsets.isha,
                notifMasterEnabled = prayerSettings.notifications.masterEnabled,
                notifImsakEnabled = prayerSettings.notifications.imsakEnabled,
                notifFajrEnabled = prayerSettings.notifications.fajrEnabled,
                notifDhuhrEnabled = prayerSettings.notifications.dhuhrEnabled,
                notifAsrEnabled = prayerSettings.notifications.asrEnabled,
                notifMaghribEnabled = prayerSettings.notifications.maghribEnabled,
                notifIshaEnabled = prayerSettings.notifications.ishaEnabled,
                notifMinutesBefore = prayerSettings.notifications.minutesBefore,
                notifSoundChoice = prayerSettings.notifications.soundChoice.name
            ),
            quranBookmarks = quranBookmarks.map {
                QuranBookmarkBackupDto(
                    id = it.id,
                    surahNumber = it.surahNumber,
                    ayahNumber = it.ayahNumber,
                    surahNameLatin = it.surahNameLatin,
                    surahNameArabic = it.surahNameArabic,
                    arabicText = it.arabicText,
                    translationId = it.translationId,
                    note = it.note,
                    createdAt = it.createdAt,
                    collectionName = it.collectionName,
                    label = it.label
                )
            },
            quranHistory = quranHistory.map {
                QuranHistoryBackupDto(
                    surahNumber = it.surahNumber,
                    ayahNumber = it.ayahNumber,
                    surahNameLatin = it.surahNameLatin,
                    surahNameArabic = it.surahNameArabic,
                    versesCount = it.versesCount,
                    updatedAt = it.updatedAt
                )
            },
            quranMemorization = quranMem.map {
                MemorizationBackupDto(
                    id = it.id,
                    surahNumber = it.surahNumber,
                    surahNameLatin = it.surahNameLatin,
                    startAyah = it.startAyah,
                    endAyah = it.endAyah,
                    status = it.status,
                    notes = it.notes,
                    updatedAt = it.updatedAt
                )
            },
            khatamPlan = khatamPlan?.let {
                KhatamPlanBackupDto(
                    id = it.id,
                    title = it.title,
                    planType = it.planType,
                    totalDays = it.totalDays,
                    startDateKey = it.startDateKey,
                    totalPages = it.totalPages,
                    totalAyahs = it.totalAyahs,
                    completedPages = it.completedPages,
                    status = it.status,
                    updatedAt = it.updatedAt
                )
            },
            khatamDailyLogs = khatamLogs.map {
                KhatamDailyLogBackupDto(
                    dateKey = it.dateKey,
                    planId = it.planId,
                    targetStartPage = it.targetStartPage,
                    targetEndPage = it.targetEndPage,
                    recommendedRangeLabel = it.recommendedRangeLabel,
                    isCompleted = it.isCompleted,
                    pagesCompletedToday = it.pagesCompletedToday,
                    completedAt = it.completedAt
                )
            },
            hadithBookmarks = hadithBookmarks.map {
                HadithBookmarkBackupDto(
                    id = it.id,
                    bookKey = it.bookKey,
                    bookName = it.bookName,
                    hadithNumber = it.hadithNumber,
                    sectionNumber = it.sectionNumber,
                    sectionTitle = it.sectionTitle,
                    arabicText = it.arabicText,
                    translationText = it.translationText,
                    translationLabel = it.translationLabel,
                    gradesSummary = it.gradesSummary,
                    sourceLabel = it.sourceLabel,
                    createdAt = it.createdAt
                )
            },
            hadithHistory = hadithHistory?.let {
                HadithHistoryBackupDto(
                    bookKey = it.bookKey,
                    bookName = it.bookName,
                    hadithNumber = it.hadithNumber,
                    sectionNumber = it.sectionNumber,
                    sectionTitle = it.sectionTitle,
                    updatedAt = it.updatedAt
                )
            },
            tasbihActiveState = tasbihActive?.let {
                TasbihActiveStateBackupDto(
                    presetId = it.presetId,
                    count = it.count,
                    targetCount = it.targetCount,
                    updatedAt = it.updatedAt
                )
            },
            tasbihSessions = tasbihSessions.map {
                TasbihSessionBackupDto(
                    presetId = it.presetId,
                    presetTitle = it.presetTitle,
                    arabicText = it.arabicText,
                    count = it.count,
                    targetCount = it.targetCount,
                    completedTarget = it.completedTarget,
                    dateKey = it.dateKey,
                    createdAt = it.createdAt
                )
            },
            dailyWorshipLogs = dailyWorshipLogs.map {
                DailyWorshipLogBackupDto(
                    dateKey = it.dateKey,
                    tasbihTotalCount = it.tasbihTotalCount,
                    tasbihSessionCount = it.tasbihSessionCount,
                    morningDzikirDone = it.morningDzikirDone,
                    eveningDzikirDone = it.eveningDzikirDone,
                    afterPrayerDzikirCount = it.afterPrayerDzikirCount,
                    updatedAt = it.updatedAt
                )
            },
            dzikirProgress = dzikirProgress.map {
                DzikirProgressBackupDto(
                    id = it.id,
                    mode = it.mode,
                    itemId = it.itemId,
                    currentCount = it.currentCount,
                    targetCount = it.targetCount,
                    isCompleted = it.isCompleted,
                    dateKey = it.dateKey,
                    updatedAt = it.updatedAt
                )
            },
            dzikirFavorites = dzikirFavorites.map {
                DzikirFavoriteBackupDto(
                    itemKey = it.itemKey,
                    mode = it.mode,
                    itemId = it.itemId,
                    title = it.title,
                    arabicText = it.arabicText,
                    reference = it.reference,
                    createdAt = it.createdAt
                )
            },
            doaBookmarks = doaBookmarks.map {
                DoaBookmarkBackupDto(
                    doaId = it.doaId,
                    title = it.title,
                    categoryName = it.categoryName,
                    arabicText = it.arabicText,
                    transliteration = it.transliteration,
                    translation = it.translation,
                    reference = it.reference,
                    createdAt = it.createdAt
                )
            },
            doaHistory = doaHistory.map {
                DoaHistoryBackupDto(
                    doaId = it.doaId,
                    title = it.title,
                    categoryName = it.categoryName,
                    openedAt = it.openedAt
                )
            },
            worshipChecklistEntries = checklistEntries.map {
                WorshipChecklistBackupDto(
                    id = it.id,
                    dateKey = it.dateKey,
                    itemId = it.itemId,
                    category = it.category,
                    isCompleted = it.isCompleted,
                    completedAt = it.completedAt,
                    note = it.note
                )
            },
            personalWorshipTargets = personalTargets.map {
                PersonalWorshipTargetBackupDto(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    period = it.period,
                    unit = it.unit,
                    targetValue = it.targetValue,
                    linkedSource = it.linkedSource,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            },
            worshipTargetLogs = targetLogs.map {
                WorshipTargetLogBackupDto(
                    id = it.id,
                    targetId = it.targetId,
                    periodKey = it.periodKey,
                    currentValue = it.currentValue,
                    targetValueSnapshot = it.targetValueSnapshot,
                    isCompleted = it.isCompleted,
                    updatedAt = it.updatedAt
                )
            },
            worshipQuranReadAyahs = quranReadAyahs.map {
                WorshipQuranReadAyahBackupDto(
                    id = it.id,
                    dateKey = it.dateKey,
                    surahNumber = it.surahNumber,
                    surahNameLatin = it.surahNameLatin,
                    ayahNumber = it.ayahNumber,
                    mushafPage = it.mushafPage,
                    recordedAt = it.recordedAt
                )
            }
        )

        val checksum = sha256Hex(canonicalPayloadAdapter.toJson(payload))
        val document = BackupDocumentDto(
            format = BackupConstants.BACKUP_FORMAT,
            appId = BackupConstants.BACKUP_APP_ID,
            schemaVersion = BackupConstants.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = nowMillis,
            sha256Checksum = checksum,
            payload = payload
        )
        val json = documentAdapter.toJson(document)
        val summary = buildSummary(document)
        json to summary
    }

    suspend fun exportBackupToUri(uri: Uri): Result<BackupExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val (json, summary) = buildBackupJsonAndSummary()
            val bytes = json.toByteArray(StandardCharsets.UTF_8)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error("Tidak dapat membuka berkas tujuan untuk menyimpan cadangan.")

            BackupExportResult(
                suggestedFileName = suggestBackupFileName(summary.exportedAtMillis),
                byteSize = bytes.size.toLong(),
                summary = summary
            )
        }
    }

    suspend fun inspectBackupFromUri(uri: Uri): Result<ValidatedBackup> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val buffer = input.readBytes()
                if (buffer.size > MAX_BACKUP_FILE_BYTES) {
                    error("Ukuran berkas cadangan terlalu besar (maksimal 15 MB).")
                }
                buffer
            } ?: error("Berkas cadangan tidak dapat dibaca.")

            val rawJson = String(rawBytes, StandardCharsets.UTF_8)
            inspectAndValidateBackupJson(rawJson).getOrThrow()
        }
    }

    suspend fun inspectAndValidateBackupJson(rawJson: String): Result<ValidatedBackup> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(rawJson.isNotBlank()) { "Berkas cadangan kosong." }
                require(rawJson.length <= MAX_BACKUP_FILE_BYTES) {
                    "Ukuran berkas cadangan melebihi batas aman."
                }

                val parsed = runCatching {
                    compactDocumentAdapter.fromJson(rawJson)
                }.getOrElse { err ->
                    throw IllegalArgumentException(
                        "Format JSON cadangan rusak atau tidak valid.",
                        err
                    )
                } ?: throw IllegalArgumentException("Struktur cadangan tidak terbaca.")

                validateDocumentStructureAndChecksum(parsed)
                ValidatedBackup(
                    document = parsed,
                    summary = buildSummary(parsed)
                )
            }
        }

    suspend fun restoreBackup(
        validated: ValidatedBackup,
        mode: RestoreMode
    ): Result<BackupSummaryPreview> = withContext(Dispatchers.IO) {
        runCatching {
            // Re-verify checksum before touching any database or preference store.
            validateDocumentStructureAndChecksum(validated.document)
            val payload = validated.document.payload

            when (mode) {
                RestoreMode.REPLACE -> applyReplaceRestore(payload)
                RestoreMode.MERGE -> applyMergeRestore(payload)
            }

            PrayerWidgetProvider.refreshAllWidgets(context)
            validated.summary
        }
    }

    private suspend fun applyReplaceRestore(payload: BackupPayloadDto) {
        quranDao.replaceUserDataTransaction(
            bookmarks = payload.quranBookmarks.map { it.toEntity() },
            histories = payload.quranHistory.map { it.toEntity() },
            memorizations = payload.quranMemorization.map { it.toEntity() },
            khatamPlan = payload.khatamPlan?.toEntity(),
            khatamDailyLogs = payload.khatamDailyLogs.map { it.toEntity() }
        )

        hadithDao.replaceUserDataTransaction(
            bookmarks = payload.hadithBookmarks.map { it.toEntity() },
            history = payload.hadithHistory?.toEntity()
        )

        ibadahDao.replaceAllUserWorshipDataTransaction(
            tasbihActiveState = payload.tasbihActiveState?.toEntity(),
            tasbihSessions = payload.tasbihSessions.map { it.toEntity() },
            dailyWorshipLogs = payload.dailyWorshipLogs.map { it.toEntity() },
            dzikirProgress = payload.dzikirProgress.map { it.toEntity() },
            dzikirFavorites = payload.dzikirFavorites.map { it.toEntity() },
            doaBookmarks = payload.doaBookmarks.map { it.toEntity() },
            doaHistories = payload.doaHistory.map { it.toEntity() },
            checklistEntries = payload.worshipChecklistEntries.map { it.toEntity() },
            personalTargetsWithOriginalIds = payload.personalWorshipTargets.map { it.id to it.toEntity() },
            targetLogs = payload.worshipTargetLogs.map { it.toEntity() },
            quranReadAyahs = payload.worshipQuranReadAyahs.map { it.toEntity() }
        )

        applyAllPreferences(payload)
    }

    private suspend fun applyMergeRestore(payload: BackupPayloadDto) {
        // 1. Quran merge
        if (payload.quranBookmarks.isNotEmpty()) {
            quranDao.insertBookmarks(payload.quranBookmarks.map { it.toEntity() })
        }
        val existingQuranHistoryBySurah = quranDao.getAllReadingHistoryOnce().associateBy { it.surahNumber }
        val mergedHistory = payload.quranHistory.mapNotNull { dto ->
            val current = existingQuranHistoryBySurah[dto.surahNumber]
            if (current == null || dto.updatedAt > current.updatedAt) dto.toEntity() else null
        }
        if (mergedHistory.isNotEmpty()) {
            quranDao.insertReadingHistories(mergedHistory)
        }
        val existingMemById = quranDao.getAllMemorizationProgressOnce().associateBy { it.id }
        val mergedMem = payload.quranMemorization.mapNotNull { dto ->
            val current = existingMemById[dto.id]
            if (current == null || dto.updatedAt >= current.updatedAt) dto.toEntity() else null
        }
        if (mergedMem.isNotEmpty()) {
            quranDao.insertMemorizationProgressList(mergedMem)
        }
        val currentKhatam = quranDao.getActiveKhatamPlanOnce()
        val importedKhatam = payload.khatamPlan
        if (importedKhatam != null && (currentKhatam == null || importedKhatam.updatedAt > currentKhatam.updatedAt)) {
            quranDao.upsertKhatamPlan(importedKhatam.toEntity())
        }
        val existingKhatamLogs = quranDao.getAllKhatamDailyLogsOnce().associateBy { it.dateKey }
        val mergedKhatamLogs = payload.khatamDailyLogs.mapNotNull { dto ->
            val current = existingKhatamLogs[dto.dateKey]
            if (current == null || (!current.isCompleted && dto.isCompleted) || dto.pagesCompletedToday > current.pagesCompletedToday) {
                dto.toEntity()
            } else {
                null
            }
        }
        if (mergedKhatamLogs.isNotEmpty()) {
            quranDao.insertKhatamDailyLogs(mergedKhatamLogs)
        }

        // 2. Hadith merge
        if (payload.hadithBookmarks.isNotEmpty()) {
            hadithDao.insertBookmarks(payload.hadithBookmarks.map { it.toEntity() })
        }
        val currentHadithHistory = hadithDao.getLatestHistoryOnce()
        val importedHadithHistory = payload.hadithHistory
        if (importedHadithHistory != null && (currentHadithHistory == null || importedHadithHistory.updatedAt > currentHadithHistory.updatedAt)) {
            hadithDao.upsertHistory(importedHadithHistory.toEntity())
        }

        // 3. Ibadah & Worship Tracker merge
        val currentTasbih = ibadahDao.getTasbihActiveStateOnce()
        val importedTasbih = payload.tasbihActiveState
        if (importedTasbih != null && (currentTasbih == null || importedTasbih.updatedAt > currentTasbih.updatedAt)) {
            ibadahDao.upsertTasbihActiveState(importedTasbih.toEntity())
        }

        val existingSessionKeys = ibadahDao.getAllTasbihSessionsOnce()
            .map { Triple(it.createdAt, it.presetId, it.count) }
            .toSet()
        val newSessions = payload.tasbihSessions
            .filter { Triple(it.createdAt, it.presetId, it.count) !in existingSessionKeys }
            .map { it.toEntity().copy(id = 0L) }
        if (newSessions.isNotEmpty()) {
            ibadahDao.insertTasbihSessions(newSessions)
        }

        val existingDailyLogs = ibadahDao.getAllDailyWorshipLogsOnce().associateBy { it.dateKey }
        val mergedDailyLogs = payload.dailyWorshipLogs.map { dto ->
            val existing = existingDailyLogs[dto.dateKey]
            if (existing == null) {
                dto.toEntity()
            } else {
                existing.copy(
                    tasbihTotalCount = maxOf(existing.tasbihTotalCount, dto.tasbihTotalCount),
                    tasbihSessionCount = maxOf(existing.tasbihSessionCount, dto.tasbihSessionCount),
                    morningDzikirDone = existing.morningDzikirDone || dto.morningDzikirDone,
                    eveningDzikirDone = existing.eveningDzikirDone || dto.eveningDzikirDone,
                    afterPrayerDzikirCount = maxOf(existing.afterPrayerDzikirCount, dto.afterPrayerDzikirCount),
                    updatedAt = maxOf(existing.updatedAt, dto.updatedAt)
                )
            }
        }
        if (mergedDailyLogs.isNotEmpty()) {
            ibadahDao.insertDailyWorshipLogs(mergedDailyLogs)
        }

        val existingDzikirProgress = ibadahDao.getAllDzikirProgressOnce().associateBy { it.id }
        val mergedDzikirProgress = payload.dzikirProgress.mapNotNull { dto ->
            val existing = existingDzikirProgress[dto.id]
            if (existing == null || dto.updatedAt >= existing.updatedAt) dto.toEntity() else null
        }
        if (mergedDzikirProgress.isNotEmpty()) {
            ibadahDao.insertDzikirProgressList(mergedDzikirProgress)
        }

        if (payload.dzikirFavorites.isNotEmpty()) {
            ibadahDao.insertDzikirFavorites(payload.dzikirFavorites.map { it.toEntity() })
        }
        if (payload.doaBookmarks.isNotEmpty()) {
            ibadahDao.insertDoaBookmarks(payload.doaBookmarks.map { it.toEntity() })
        }
        val existingDoaHistory = ibadahDao.getAllDoaHistoryOnce().associateBy { it.doaId }
        val mergedDoaHistory = payload.doaHistory.mapNotNull { dto ->
            val existing = existingDoaHistory[dto.doaId]
            if (existing == null || dto.openedAt > existing.openedAt) dto.toEntity() else null
        }
        if (mergedDoaHistory.isNotEmpty()) {
            ibadahDao.insertDoaHistories(mergedDoaHistory)
        }

        val existingChecklist = ibadahDao.getAllChecklistEntriesOnce().associateBy { it.id }
        val mergedChecklist = payload.worshipChecklistEntries.mapNotNull { dto ->
            val existing = existingChecklist[dto.id]
            when {
                existing == null -> dto.toEntity()
                !existing.isCompleted && dto.isCompleted -> dto.toEntity()
                dto.completedAt > existing.completedAt -> dto.toEntity()
                else -> null
            }
        }
        if (mergedChecklist.isNotEmpty()) {
            ibadahDao.insertChecklistEntries(mergedChecklist)
        }

        // Personal targets & logs merge with referential ID mapping
        val existingTargets = ibadahDao.getPersonalTargetsOnce()
        val idRemap = mutableMapOf<Long, Long>()
        payload.personalWorshipTargets.forEach { dto ->
            val match = existingTargets.firstOrNull {
                it.title.equals(dto.title, ignoreCase = true) &&
                    it.period == dto.period &&
                    it.unit == dto.unit
            }
            if (match != null) {
                idRemap[dto.id] = match.id
            } else {
                val insertedId = ibadahDao.insertPersonalTarget(dto.toEntity().copy(id = 0L))
                idRemap[dto.id] = insertedId
            }
        }
        val existingTargetLogs = ibadahDao.getAllTargetLogsOnce().associateBy { it.id }
        val mergedTargetLogs = payload.worshipTargetLogs.mapNotNull { dto ->
            val mappedTargetId = idRemap[dto.targetId] ?: return@mapNotNull null
            val mergedKey = "${mappedTargetId}_${dto.periodKey}"
            val current = existingTargetLogs[mergedKey]
            if (current == null || dto.currentValue > current.currentValue || (!current.isCompleted && dto.isCompleted)) {
                dto.toEntity().copy(id = mergedKey, targetId = mappedTargetId)
            } else {
                null
            }
        }
        if (mergedTargetLogs.isNotEmpty()) {
            ibadahDao.insertTargetLogs(mergedTargetLogs)
        }

        if (payload.worshipQuranReadAyahs.isNotEmpty()) {
            ibadahDao.insertQuranReadAyahsIgnore(payload.worshipQuranReadAyahs.map { it.toEntity() })
        }

        // 4. Preferences merge: fill blank profile name or missing saved location without clobbering user's active theme
        val currentProfile = userPreferencesRepository.profileFlow.first()
        if (currentProfile.userName.isBlank() && payload.profileAndTheme.userName.isNotBlank()) {
            userPreferencesRepository.setUserName(payload.profileAndTheme.userName)
        }
        val currentPrayer = prayerSettingsRepository.settingsFlow.first()
        val importedLoc = payload.prayerSettings.savedLocation
        if (currentPrayer.savedLocation == null && importedLoc != null) {
            prayerSettingsRepository.saveLocation(importedLoc.toDomain())
        }
    }

    private suspend fun applyAllPreferences(payload: BackupPayloadDto) {
        val pt = payload.profileAndTheme
        userPreferencesRepository.setUserName(pt.userName)
        userPreferencesRepository.setLanguage(
            AppLanguagePreference.entries.firstOrNull { it.code == pt.languageCode }
                ?: AppLanguagePreference.INDONESIAN
        )
        userPreferencesRepository.applyThemeConfig(
            ThemeStudioConfig(
                activePreset = ThemePresetId.fromStorage(pt.activePreset),
                themeMode = ThemeMode.fromStorage(pt.themeMode),
                customPrimaryHex = pt.customPrimaryHex,
                customBackgroundHex = pt.customBackgroundHex,
                useCustomColors = pt.useCustomColors,
                reduceMotion = pt.reduceMotion
            )
        )
        if (!pt.savedCustomSlotPrimaryHex.isNullOrBlank() && !pt.savedCustomSlotBackgroundHex.isNullOrBlank()) {
            userPreferencesRepository.saveCustomThemeSlot(
                SavedCustomThemeSlot(
                    name = pt.savedCustomSlotName.orEmpty().ifBlank { "Tema Kustom Saya" },
                    primaryHex = pt.savedCustomSlotPrimaryHex,
                    backgroundHex = pt.savedCustomSlotBackgroundHex
                )
            )
        }

        val qs = payload.quranSettings
        quranSettingsRepository.updateSettings {
            it.copy(
                arabicFontSizeSp = qs.arabicFontSizeSp.coerceIn(18f, 44f),
                translationFontSizeSp = qs.translationFontSizeSp.coerceIn(12f, 24f),
                arabicFont = ArabicFontChoice.fromKey(qs.arabicFontKey),
                verseSpacingDp = qs.verseSpacingDp.coerceIn(6f, 32f),
                showTranslation = qs.showTranslation,
                showTransliteration = qs.showTransliteration,
                translationOnlyMode = qs.translationOnlyMode,
                readerTheme = ReaderThemeOverride.fromKey(qs.readerThemeKey),
                reciter = ReciterOption.fromId(qs.reciterId),
                playbackSpeed = qs.playbackSpeed.coerceIn(0.5f, 2.0f),
                focusMode = qs.focusMode,
                fullScreenMode = qs.fullScreenMode,
                showTajweed = qs.showTajweed,
                preferredTafsirSourceKey = qs.preferredTafsirSourceKey,
                autoAdvanceAudio = qs.autoAdvanceAudio
            )
        }

        val hs = payload.hadithSettings
        hadithSettingsRepository.updateSettings {
            it.copy(
                arabicFontSizeSp = hs.arabicFontSizeSp.coerceIn(18f, 38f),
                translationFontSizeSp = hs.translationFontSizeSp.coerceIn(12f, 22f),
                arabicFont = ArabicFontChoice.fromKey(hs.arabicFontKey)
            )
        }

        val ibs = payload.ibadahSettings
        ibadahSettingsRepository.updateSettings {
            it.copy(
                tasbihVibrationEnabled = ibs.tasbihVibrationEnabled,
                tasbihSoundEnabled = ibs.tasbihSoundEnabled,
                doaArabicFontSizeSp = ibs.doaArabicFontSizeSp.coerceIn(18f, 38f),
                doaTranslationFontSizeSp = ibs.doaTranslationFontSizeSp.coerceIn(12f, 22f),
                doaArabicFont = ArabicFontChoice.fromKey(ibs.doaArabicFontKey)
            )
        }

        val prs = payload.prayerSettings
        prayerSettingsRepository.updateSettings {
            it.copy(
                savedLocation = prs.savedLocation?.toDomain(),
                calculationMethod = PrayerCalculationMethod.fromId(prs.calculationMethodId),
                asrSchool = AsrSchool.fromId(prs.asrSchoolId),
                timeFormat = runCatching {
                    TimeFormatPreference.valueOf(prs.timeFormat)
                }.getOrDefault(TimeFormatPreference.H24),
                hijriAdjustmentDays = prs.hijriAdjustmentDays.coerceIn(-2, 2),
                ramadanModePreference = runCatching {
                    RamadanModePreference.valueOf(prs.ramadanModePreference)
                }.getOrDefault(RamadanModePreference.AUTO),
                offsets = PrayerMinuteOffsets(
                    fajr = prs.offsetFajr.coerceIn(-30, 30),
                    dhuhr = prs.offsetDhuhr.coerceIn(-30, 30),
                    asr = prs.offsetAsr.coerceIn(-30, 30),
                    maghrib = prs.offsetMaghrib.coerceIn(-30, 30),
                    isha = prs.offsetIsha.coerceIn(-30, 30)
                ),
                notifications = PrayerNotificationSettings(
                    masterEnabled = prs.notifMasterEnabled,
                    imsakEnabled = prs.notifImsakEnabled,
                    fajrEnabled = prs.notifFajrEnabled,
                    dhuhrEnabled = prs.notifDhuhrEnabled,
                    asrEnabled = prs.notifAsrEnabled,
                    maghribEnabled = prs.notifMaghribEnabled,
                    ishaEnabled = prs.notifIshaEnabled,
                    minutesBefore = prs.notifMinutesBefore.coerceIn(0, 30),
                    soundChoice = runCatching {
                        ReminderSoundChoice.valueOf(prs.notifSoundChoice)
                    }.getOrDefault(ReminderSoundChoice.DEFAULT)
                )
            )
        }
    }

    private fun validateDocumentStructureAndChecksum(doc: BackupDocumentDto) {
        require(doc.format == BackupConstants.BACKUP_FORMAT) {
            "Berkas ini bukan cadangan resmi Islamic App."
        }
        require(doc.appId == BackupConstants.BACKUP_APP_ID) {
            "Identitas aplikasi pada berkas cadangan tidak cocok."
        }
        require(doc.schemaVersion in 1..BackupConstants.CURRENT_SCHEMA_VERSION) {
            "Versi skema cadangan (v${doc.schemaVersion}) tidak didukung oleh versi aplikasi ini."
        }
        require(doc.exportedAtMillis > 0L) {
            "Timestamp ekspor cadangan tidak valid."
        }
        require(doc.sha256Checksum.length == 64) {
            "Checksum integritas berkas cadangan tidak lengkap."
        }

        val recomputed = sha256Hex(canonicalPayloadAdapter.toJson(doc.payload))
        require(recomputed.equals(doc.sha256Checksum, ignoreCase = true)) {
            "Checksum SHA-256 tidak cocok — berkas mungkin rusak atau telah diubah secara tidak sah."
        }

        // Semantic domain bounds validation
        val payload = doc.payload
        payload.quranBookmarks.forEach { b ->
            require(b.id.isNotBlank() && b.surahNumber in 1..114 && b.ayahNumber >= 1) {
                "Data bookmark Al-Qur'an dalam berkas cadangan tidak valid."
            }
        }
        payload.quranHistory.forEach { h ->
            require(h.surahNumber in 1..114 && h.ayahNumber >= 1 && h.versesCount >= 1) {
                "Data riwayat Al-Qur'an dalam berkas cadangan tidak valid."
            }
        }
        payload.quranMemorization.forEach { m ->
            require(m.id.isNotBlank() && m.surahNumber in 1..114 && m.startAyah >= 1 && m.endAyah >= m.startAyah) {
                "Data progres hafalan dalam berkas cadangan tidak valid."
            }
        }
        payload.khatamPlan?.let { kp ->
            require(kp.totalDays in 1..3650 && kp.totalPages >= 1 && kp.completedPages >= 0) {
                "Data rencana khatam dalam berkas cadangan tidak valid."
            }
        }
        payload.hadithBookmarks.forEach { hb ->
            require(hb.id.isNotBlank() && hb.bookKey.isNotBlank() && hb.hadithNumber.isNotBlank()) {
                "Data bookmark hadis dalam berkas cadangan tidak valid."
            }
        }
        payload.tasbihSessions.forEach { ts ->
            require(ts.count >= 0 && ts.targetCount >= 1) {
                "Data sesi tasbih dalam berkas cadangan tidak valid."
            }
        }
        payload.personalWorshipTargets.forEach { pt ->
            require(pt.title.isNotBlank() && pt.targetValue >= 1) {
                "Data target ibadah dalam berkas cadangan tidak valid."
            }
        }
        payload.prayerSettings.savedLocation?.let { loc ->
            require(loc.latitude in -90.0..90.0 && loc.longitude in -180.0..180.0) {
                "Koordinat lokasi tersimpan pada cadangan berada di luar rentang valid."
            }
        }
    }

    private fun buildSummary(doc: BackupDocumentDto): BackupSummaryPreview {
        val p = doc.payload
        return BackupSummaryPreview(
            schemaVersion = doc.schemaVersion,
            exportedAtMillis = doc.exportedAtMillis,
            userName = p.profileAndTheme.userName,
            hasSavedLocation = p.prayerSettings.savedLocation != null,
            quranBookmarkCount = p.quranBookmarks.size,
            hadithBookmarkCount = p.hadithBookmarks.size,
            doaBookmarkCount = p.doaBookmarks.size,
            dzikirFavoriteCount = p.dzikirFavorites.size,
            quranHistoryCount = p.quranHistory.size,
            memorizationCount = p.quranMemorization.size,
            hasKhatamPlan = p.khatamPlan != null,
            tasbihSessionCount = p.tasbihSessions.size,
            worshipChecklistCount = p.worshipChecklistEntries.size,
            personalTargetCount = p.personalWorshipTargets.size
        )
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val MAX_BACKUP_FILE_BYTES = 15 * 1024 * 1024

        fun suggestBackupFileName(timestampMillis: Long = System.currentTimeMillis()): String {
            val fmt = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US)
            return "islamic-app-backup-${fmt.format(Date(timestampMillis))}.json"
        }
    }
}

private fun SavedLocationBackupDto.toDomain() = SavedLocation(
    latitude = latitude,
    longitude = longitude,
    cityName = cityName,
    regionName = regionName,
    source = runCatching { LocationSource.valueOf(source) }.getOrDefault(LocationSource.MANUAL),
    updatedAtMillis = updatedAtMillis
)

private fun QuranBookmarkBackupDto.toEntity() = BookmarkEntity(
    id = id,
    surahNumber = surahNumber,
    ayahNumber = ayahNumber,
    surahNameLatin = surahNameLatin,
    surahNameArabic = surahNameArabic,
    arabicText = arabicText,
    translationId = translationId,
    note = note,
    createdAt = createdAt,
    collectionName = collectionName,
    label = label
)

private fun QuranHistoryBackupDto.toEntity() = ReadingHistoryEntity(
    surahNumber = surahNumber,
    ayahNumber = ayahNumber,
    surahNameLatin = surahNameLatin,
    surahNameArabic = surahNameArabic,
    versesCount = versesCount,
    updatedAt = updatedAt
)

private fun MemorizationBackupDto.toEntity() = MemorizationProgressEntity(
    id = id,
    surahNumber = surahNumber,
    surahNameLatin = surahNameLatin,
    startAyah = startAyah,
    endAyah = endAyah,
    status = status,
    notes = notes,
    updatedAt = updatedAt
)

private fun KhatamPlanBackupDto.toEntity() = KhatamPlanEntity(
    id = 1L,
    title = title,
    planType = planType,
    totalDays = totalDays,
    startDateKey = startDateKey,
    totalPages = totalPages,
    totalAyahs = totalAyahs,
    completedPages = completedPages,
    status = status,
    updatedAt = updatedAt
)

private fun KhatamDailyLogBackupDto.toEntity() = KhatamDailyLogEntity(
    dateKey = dateKey,
    planId = 1L,
    targetStartPage = targetStartPage,
    targetEndPage = targetEndPage,
    recommendedRangeLabel = recommendedRangeLabel,
    isCompleted = isCompleted,
    pagesCompletedToday = pagesCompletedToday,
    completedAt = completedAt
)

private fun HadithBookmarkBackupDto.toEntity() = HadithBookmarkEntity(
    id = id,
    bookKey = bookKey,
    bookName = bookName,
    hadithNumber = hadithNumber,
    sectionNumber = sectionNumber,
    sectionTitle = sectionTitle,
    arabicText = arabicText,
    translationText = translationText,
    translationLabel = translationLabel,
    gradesSummary = gradesSummary,
    sourceLabel = sourceLabel,
    createdAt = createdAt
)

private fun HadithHistoryBackupDto.toEntity() = HadithHistoryEntity(
    id = 1,
    bookKey = bookKey,
    bookName = bookName,
    hadithNumber = hadithNumber,
    sectionNumber = sectionNumber,
    sectionTitle = sectionTitle,
    updatedAt = updatedAt
)

private fun TasbihActiveStateBackupDto.toEntity() = TasbihActiveStateEntity(
    id = 1,
    presetId = presetId,
    count = count,
    targetCount = targetCount,
    updatedAt = updatedAt
)

private fun TasbihSessionBackupDto.toEntity() = TasbihSessionEntity(
    id = 0L,
    presetId = presetId,
    presetTitle = presetTitle,
    arabicText = arabicText,
    count = count,
    targetCount = targetCount,
    completedTarget = completedTarget,
    dateKey = dateKey,
    createdAt = createdAt
)

private fun DailyWorshipLogBackupDto.toEntity() = DailyWorshipLogEntity(
    dateKey = dateKey,
    tasbihTotalCount = tasbihTotalCount,
    tasbihSessionCount = tasbihSessionCount,
    morningDzikirDone = morningDzikirDone,
    eveningDzikirDone = eveningDzikirDone,
    afterPrayerDzikirCount = afterPrayerDzikirCount,
    updatedAt = updatedAt
)

private fun DzikirProgressBackupDto.toEntity() = DzikirProgressEntity(
    id = id,
    mode = mode,
    itemId = itemId,
    currentCount = currentCount,
    targetCount = targetCount,
    isCompleted = isCompleted,
    dateKey = dateKey,
    updatedAt = updatedAt
)

private fun DzikirFavoriteBackupDto.toEntity() = DzikirFavoriteEntity(
    itemKey = itemKey,
    mode = mode,
    itemId = itemId,
    title = title,
    arabicText = arabicText,
    reference = reference,
    createdAt = createdAt
)

private fun DoaBookmarkBackupDto.toEntity() = DoaBookmarkEntity(
    doaId = doaId,
    title = title,
    categoryName = categoryName,
    arabicText = arabicText,
    transliteration = transliteration,
    translation = translation,
    reference = reference,
    createdAt = createdAt
)

private fun DoaHistoryBackupDto.toEntity() = DoaHistoryEntity(
    doaId = doaId,
    title = title,
    categoryName = categoryName,
    openedAt = openedAt
)

private fun WorshipChecklistBackupDto.toEntity() = WorshipChecklistEntryEntity(
    id = id,
    dateKey = dateKey,
    itemId = itemId,
    category = category,
    isCompleted = isCompleted,
    completedAt = completedAt,
    note = note
)

private fun PersonalWorshipTargetBackupDto.toEntity() = PersonalWorshipTargetEntity(
    id = 0L,
    title = title,
    description = description,
    period = period,
    unit = unit,
    targetValue = targetValue,
    linkedSource = linkedSource,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun WorshipTargetLogBackupDto.toEntity() = WorshipTargetLogEntity(
    id = id,
    targetId = targetId,
    periodKey = periodKey,
    currentValue = currentValue,
    targetValueSnapshot = targetValueSnapshot,
    isCompleted = isCompleted,
    updatedAt = updatedAt
)

private fun WorshipQuranReadAyahBackupDto.toEntity() = WorshipQuranReadAyahEntity(
    id = id,
    dateKey = dateKey,
    surahNumber = surahNumber,
    surahNameLatin = surahNameLatin,
    ayahNumber = ayahNumber,
    mushafPage = mushafPage,
    recordedAt = recordedAt
)
