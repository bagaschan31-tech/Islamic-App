package com.example.data.repository

import com.example.core.model.CloudSyncBackend
import com.example.core.model.LocalOnlySyncBackend
import com.example.core.model.SyncState
import com.example.core.model.SyncStatus
import com.example.core.util.AppErrorFormatter
import com.example.data.local.OfflineSyncLogEntity
import com.example.data.local.PrayerSettingsRepository
import com.example.data.local.QuranDao
import java.util.Date
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SyncCoordinator(
    private val connectivityFlow: Flow<Boolean>,
    private val quranDao: QuranDao,
    private val quranRepository: QuranRepository,
    private val hadithRepository: HadithRepository,
    private val prayerRepository: PrayerRepository,
    private val prayerSettingsRepository: PrayerSettingsRepository,
    private val cloudSyncBackend: CloudSyncBackend = LocalOnlySyncBackend(),
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {

    private val syncMutex = Mutex()
    private val _syncState = MutableStateFlow(
        SyncState(
            isAccountConnected = cloudSyncBackend.isConfigured,
            cloudSyncNotice = cloudSyncBackend.providerDescription
        )
    )
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    init {
        quranDao.observeLatestSyncLog()
            .onEach { log ->
                if (log != null) {
                    _syncState.update { current ->
                        current.copy(
                            lastSyncedAtMillis = current.lastSyncedAtMillis ?: log.syncedAtMillis
                        )
                    }
                }
            }
            .launchIn(scope)

        connectivityFlow
            .onEach { online ->
                val wasOffline = !_syncState.value.isOnline
                _syncState.update { current ->
                    if (!online) {
                        current.copy(
                            isOnline = false,
                            status = SyncStatus.OFFLINE,
                            statusMessage = "Mode offline — membaca dari penyimpanan lokal"
                        )
                    } else {
                        current.copy(
                            isOnline = true,
                            status = if (current.status == SyncStatus.OFFLINE) SyncStatus.IDLE else current.status,
                            statusMessage = if (current.status == SyncStatus.OFFLINE) {
                                "Koneksi kembali tersedia"
                            } else {
                                current.statusMessage
                            }
                        )
                    }
                }
                if (online && (wasOffline || _syncState.value.lastSyncedAtMillis == null)) {
                    val last = _syncState.value.lastSyncedAtMillis
                    val shouldAutoSync = last == null || (clockMillis() - last) >= AUTO_SYNC_COOLDOWN_MS
                    if (shouldAutoSync) {
                        syncNow(force = false, isAuto = true)
                    }
                }
            }
            .launchIn(scope)
    }

    suspend fun syncNow(force: Boolean = false, isAuto: Boolean = false): Result<Unit> =
        withContext(ioDispatcher) {
            syncMutex.withLock {
                val current = _syncState.value
                if (!current.isOnline) {
                    _syncState.update {
                        it.copy(
                            status = SyncStatus.OFFLINE,
                            statusMessage = "Offline — pembaruan ditunda sampai koneksi tersedia",
                            errorMessage = null
                        )
                    }
                    return@withLock Result.failure(
                        IllegalStateException("Perangkat sedang offline. Konten lokal tetap dapat digunakan.")
                    )
                }

                val now = clockMillis()
                val lastSynced = current.lastSyncedAtMillis
                if (!force && lastSynced != null) {
                    val cooldown = if (isAuto) AUTO_SYNC_COOLDOWN_MS else MANUAL_COOLDOWN_MS
                    if ((now - lastSynced) < cooldown) {
                        _syncState.update {
                            it.copy(
                                status = SyncStatus.SYNCED,
                                statusMessage = "Data lokal sudah mutakhir"
                            )
                        }
                        return@withLock Result.success(Unit)
                    }
                }

                _syncState.update {
                    it.copy(
                        status = SyncStatus.SYNCING,
                        statusMessage = "Sedang menyinkronkan data...",
                        errorMessage = null
                    )
                }

                val errors = mutableListOf<Throwable>()

                val surahResult = quranRepository.ensureSurahsLoaded(forceRefresh = force)
                surahResult.exceptionOrNull()?.let { errors.add(it) }

                val collectionsResult = hadithRepository.ensureCollectionsLoaded(forceRefresh = force)
                collectionsResult.exceptionOrNull()?.let { errors.add(it) }

                val dailyHadithResult = hadithRepository.ensureDailyHadithLoaded(forceRefresh = false)
                dailyHadithResult.exceptionOrNull()?.let { errors.add(it) }

                val prayerSettings = runCatching { prayerSettingsRepository.settingsFlow.first() }.getOrNull()
                if (prayerSettings?.savedLocation != null) {
                    val prayerRes = prayerRepository.loadSchedule(
                        location = prayerSettings.savedLocation,
                        method = prayerSettings.calculationMethod,
                        school = prayerSettings.asrSchool,
                        hijriAdjustmentDays = prayerSettings.hijriAdjustmentDays,
                        now = Date(now)
                    )
                    prayerRes.exceptionOrNull()?.let { errors.add(it) }
                }

                if (cloudSyncBackend.isConfigured) {
                    cloudSyncBackend.pushLocalSnapshotIfConfigured(now)
                        .exceptionOrNull()
                        ?.let { errors.add(it) }
                }

                val anySucceeded = surahResult.isSuccess || collectionsResult.isSuccess || dailyHadithResult.isSuccess
                if (errors.isEmpty() || anySucceeded) {
                    val summary = if (errors.isEmpty()) {
                        "Online • Data & jadwal lokal diperbarui"
                    } else {
                        "Online • Sebagian pembaruan selesai dengan cadangan lokal"
                    }
                    runCatching {
                        quranDao.upsertSyncLog(
                            OfflineSyncLogEntity(
                                id = "global_sync",
                                category = "all",
                                status = SyncStatus.SYNCED.name,
                                message = summary,
                                syncedAtMillis = now
                            )
                        )
                    }
                    _syncState.update {
                        it.copy(
                            status = SyncStatus.SYNCED,
                            lastSyncedAtMillis = now,
                            statusMessage = summary,
                            errorMessage = null,
                            retryCount = 0
                        )
                    }
                    Result.success(Unit)
                } else {
                    val primaryErr = errors.first()
                    val friendly = AppErrorFormatter.toUserFriendlyMessage(
                        primaryErr,
                        "Gagal memperbarui data dari server."
                    )
                    runCatching {
                        quranDao.upsertSyncLog(
                            OfflineSyncLogEntity(
                                id = "global_sync",
                                category = "all",
                                status = SyncStatus.FAILED.name,
                                message = friendly,
                                syncedAtMillis = now
                            )
                        )
                    }
                    _syncState.update {
                        it.copy(
                            status = SyncStatus.FAILED,
                            statusMessage = "Sinkronisasi gagal",
                            errorMessage = friendly,
                            retryCount = it.retryCount + 1
                        )
                    }
                    Result.failure(IllegalStateException(friendly, primaryErr))
                }
            }
        }

    companion object {
        const val MANUAL_COOLDOWN_MS = 10_000L
        const val AUTO_SYNC_COOLDOWN_MS = 15 * 60_000L
    }
}
