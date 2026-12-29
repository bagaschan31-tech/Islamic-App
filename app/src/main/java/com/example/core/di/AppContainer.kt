package com.example.core.di

import android.content.Context
import com.example.audio.QuranAudioPlayerManager
import com.example.core.location.LocationHelper
import com.example.core.model.LocalOnlySyncBackend
import com.example.core.sensors.QiblaCompassSensorManager
import com.example.core.util.ConnectivityObserver
import com.example.data.local.HadithDatabase
import com.example.data.local.HadithSettingsRepository
import com.example.data.local.IbadahDatabase
import com.example.data.local.IbadahSettingsRepository
import com.example.data.local.PrayerDatabase
import com.example.data.local.PrayerSettingsRepository
import com.example.data.local.QuranDatabase
import com.example.data.local.QuranSettingsRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.NetworkModule
import com.example.data.repository.HadithRepository
import com.example.data.repository.IbadahRepository
import com.example.data.repository.IslamicCalendarRepository
import com.example.data.repository.OfflineDownloadManager
import com.example.data.repository.PrayerRepository
import com.example.data.repository.QuranProRepository
import com.example.data.repository.QuranRepository
import com.example.data.repository.StorageManagerRepository
import com.example.data.repository.SyncCoordinator
import com.example.data.repository.UserBackupRepository
import com.example.data.repository.WorshipTrackerRepository
import com.example.notifications.PrayerReminderScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val connectivityObserver: ConnectivityObserver by lazy {
        ConnectivityObserver(appContext)
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val quranSettingsRepository: QuranSettingsRepository by lazy {
        QuranSettingsRepository(appContext)
    }

    val hadithSettingsRepository: HadithSettingsRepository by lazy {
        HadithSettingsRepository(appContext)
    }

    val ibadahSettingsRepository: IbadahSettingsRepository by lazy {
        IbadahSettingsRepository(appContext)
    }

    val prayerSettingsRepository: PrayerSettingsRepository by lazy {
        PrayerSettingsRepository(appContext)
    }

    private val quranDatabase: QuranDatabase by lazy {
        QuranDatabase.getInstance(appContext)
    }

    private val hadithDatabase: HadithDatabase by lazy {
        HadithDatabase.getInstance(appContext)
    }

    private val ibadahDatabase: IbadahDatabase by lazy {
        IbadahDatabase.getInstance(appContext)
    }

    private val prayerDatabase: PrayerDatabase by lazy {
        PrayerDatabase.getInstance(appContext)
    }

    val quranRepository: QuranRepository by lazy {
        QuranRepository(
            quranDao = quranDatabase.quranDao(),
            quranComApi = NetworkModule.quranComApi,
            alQuranCloudApi = NetworkModule.alQuranCloudApi
        )
    }

    val hadithRepository: HadithRepository by lazy {
        HadithRepository(
            hadithDao = hadithDatabase.hadithDao(),
            primaryApi = NetworkModule.hadithCdnApi,
            fallbackApi = NetworkModule.hadithRawFallbackApi
        )
    }

    val ibadahRepository: IbadahRepository by lazy {
        IbadahRepository(
            ibadahDao = ibadahDatabase.ibadahDao()
        )
    }

    val worshipTrackerRepository: WorshipTrackerRepository by lazy {
        WorshipTrackerRepository(
            ibadahDao = ibadahDatabase.ibadahDao(),
            quranDao = quranDatabase.quranDao()
        )
    }

    val quranProRepository: QuranProRepository by lazy {
        QuranProRepository(
            quranDao = quranDatabase.quranDao(),
            worshipTrackerRepository = worshipTrackerRepository
        )
    }

    val prayerRepository: PrayerRepository by lazy {
        PrayerRepository(
            prayerDao = prayerDatabase.prayerDao(),
            alAdhanApi = NetworkModule.alAdhanApi
        )
    }

    val islamicCalendarRepository: IslamicCalendarRepository by lazy {
        IslamicCalendarRepository(
            prayerDao = prayerDatabase.prayerDao(),
            alAdhanApi = NetworkModule.alAdhanApi
        )
    }

    val offlineDownloadManager: OfflineDownloadManager by lazy {
        OfflineDownloadManager(
            quranDao = quranDatabase.quranDao(),
            quranRepository = quranRepository,
            hadithDao = hadithDatabase.hadithDao(),
            hadithRepository = hadithRepository,
            audioPlayerManager = audioPlayerManager
        )
    }

    val syncCoordinator: SyncCoordinator by lazy {
        SyncCoordinator(
            connectivityFlow = connectivityObserver.observeIsOnline(),
            quranDao = quranDatabase.quranDao(),
            quranRepository = quranRepository,
            hadithRepository = hadithRepository,
            prayerRepository = prayerRepository,
            prayerSettingsRepository = prayerSettingsRepository,
            cloudSyncBackend = LocalOnlySyncBackend()
        )
    }

    val storageManagerRepository: StorageManagerRepository by lazy {
        StorageManagerRepository(
            context = appContext,
            quranDao = quranDatabase.quranDao(),
            hadithDao = hadithDatabase.hadithDao(),
            ibadahDao = ibadahDatabase.ibadahDao(),
            prayerDao = prayerDatabase.prayerDao(),
            userPreferencesRepository = userPreferencesRepository,
            quranSettingsRepository = quranSettingsRepository,
            hadithSettingsRepository = hadithSettingsRepository,
            ibadahSettingsRepository = ibadahSettingsRepository,
            prayerSettingsRepository = prayerSettingsRepository
        )
    }

    val userBackupRepository: UserBackupRepository by lazy {
        UserBackupRepository(
            context = appContext,
            quranDao = quranDatabase.quranDao(),
            hadithDao = hadithDatabase.hadithDao(),
            ibadahDao = ibadahDatabase.ibadahDao(),
            userPreferencesRepository = userPreferencesRepository,
            quranSettingsRepository = quranSettingsRepository,
            hadithSettingsRepository = hadithSettingsRepository,
            ibadahSettingsRepository = ibadahSettingsRepository,
            prayerSettingsRepository = prayerSettingsRepository
        )
    }

    val locationHelper: LocationHelper by lazy {
        LocationHelper(appContext)
    }

    val qiblaSensorManager: QiblaCompassSensorManager by lazy {
        QiblaCompassSensorManager(appContext)
    }

    val prayerReminderScheduler: PrayerReminderScheduler by lazy {
        PrayerReminderScheduler(appContext)
    }

    val audioPlayerManager: QuranAudioPlayerManager by lazy {
        QuranAudioPlayerManager(
            quranRepository = quranRepository,
            context = appContext,
            connectivityObserver = connectivityObserver
        )
    }
}
