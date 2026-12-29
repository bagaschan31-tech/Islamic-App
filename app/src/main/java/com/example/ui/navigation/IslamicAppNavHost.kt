package com.example.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.AppLanguagePreference
import com.example.core.model.AudioPlayerState
import com.example.core.model.DzikirMode
import com.example.core.model.HadithHistoryItem
import com.example.core.model.NavigationDestination
import com.example.core.model.ReadingHistoryItem
import com.example.core.model.ReciterOption
import com.example.core.model.SavedCustomThemeSlot
import com.example.core.model.SyncState
import com.example.core.model.ThemeMode
import com.example.core.model.ThemeStudioConfig
import com.example.core.model.UserProfilePreferences
import com.example.core.model.WorshipStatsSummary
import com.example.ui.components.FloatingLiquidBottomBar
import com.example.ui.components.LiquidGlassNavigationRail
import com.example.ui.components.SplashScreen
import com.example.ui.screens.beranda.BerandaScreen
import com.example.ui.screens.hadis.HadisScreen
import com.example.ui.screens.hadis.HadithBookScreen
import com.example.ui.screens.hadis.HadithDetailScreen
import com.example.ui.screens.ibadah.DoaDetailScreen
import com.example.ui.screens.ibadah.DoaLibraryScreen
import com.example.ui.screens.ibadah.DzikirScreen
import com.example.ui.screens.ibadah.IbadahScreen
import com.example.ui.screens.ibadah.IbadahStatsScreen
import com.example.ui.screens.ibadah.TasbihScreen
import com.example.ui.screens.offline.OfflineDownloadsScreen
import com.example.ui.screens.offline.StorageManagementScreen
import com.example.ui.screens.prayer.IslamicCalendarScreen
import com.example.ui.screens.prayer.PrayerTimesScreen
import com.example.ui.screens.profil.ProfilScreen
import com.example.ui.screens.progress.UnifiedProgressScreen
import com.example.ui.screens.qibla.QiblaScreen
import com.example.ui.screens.quran.KhatamPlanScreen
import com.example.ui.screens.quran.MemorizationScreen
import com.example.ui.screens.quran.QuranAudioPlayerBar
import com.example.ui.screens.quran.QuranScreen
import com.example.ui.screens.quran.SurahReaderScreen
import com.example.ui.screens.settings.PengaturanScreen
import com.example.ui.screens.themestudio.ThemeStudioScreen
import com.example.ui.screens.tracker.WorshipTrackerScreen

private const val ROUTE_SURAH_READER_BASE = "surah_reader"
private const val ROUTE_SURAH_READER_PATTERN = "surah_reader/{surahNumber}?ayah={ayah}"
private const val ROUTE_HADITH_BOOK_BASE = "hadith_book"
private const val ROUTE_HADITH_BOOK_PATTERN = "hadith_book/{bookKey}"
private const val ROUTE_HADITH_DETAIL_BASE = "hadith_detail"
private const val ROUTE_HADITH_DETAIL_PATTERN = "hadith_detail/{bookKey}/{hadithNumber}"
private const val ROUTE_TASBIH = "ibadah_tasbih"
private const val ROUTE_DZIKIR_BASE = "ibadah_dzikir"
private const val ROUTE_DZIKIR_PATTERN = "ibadah_dzikir/{mode}"
private const val ROUTE_DOA_LIBRARY_BASE = "ibadah_doa"
private const val ROUTE_DOA_LIBRARY_PATTERN = "ibadah_doa?featured={featured}"
private const val ROUTE_DOA_DETAIL_BASE = "ibadah_doa_detail"
private const val ROUTE_DOA_DETAIL_PATTERN = "ibadah_doa_detail/{doaId}"
private const val ROUTE_IBADAH_STATS = "ibadah_stats"
private const val ROUTE_WORSHIP_TRACKER = "ibadah_worship_tracker"
private const val ROUTE_PRAYER_TIMES = "ibadah_jadwal_salat"
private const val ROUTE_ISLAMIC_CALENDAR = "ibadah_kalender_islam"
private const val ROUTE_QIBLA = "ibadah_kiblat"
private const val ROUTE_OFFLINE_DOWNLOADS = "offline_downloads"
private const val ROUTE_STORAGE_MANAGEMENT = "storage_management"
private const val ROUTE_UNIFIED_PROGRESS = "unified_progress"
private const val ROUTE_PENGATURAN = "pengaturan"
private const val ROUTE_THEME_STUDIO = "theme_studio"
private const val ROUTE_QURAN_MEMORIZATION = "quran_memorization"
private const val ROUTE_QURAN_KHATAM = "quran_khatam"

@Composable
fun IslamicAppRoot(
    themeMode: ThemeMode,
    isOnline: Boolean,
    latestHistory: ReadingHistoryItem?,
    latestHadithHistory: HadithHistoryItem?,
    audioState: AudioPlayerState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onPreviousAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onNextSurahAudio: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onSelectReciter: (ReciterOption) -> Unit,
    onSeekAudioTo: (Int) -> Unit,
    onStopAudio: () -> Unit,
    themeConfig: ThemeStudioConfig = ThemeStudioConfig(themeMode = themeMode),
    worshipStats: WorshipStatsSummary = WorshipStatsSummary(),
    userProfile: UserProfilePreferences = UserProfilePreferences(themeMode = themeMode),
    syncState: SyncState = SyncState(isOnline = isOnline),
    onApplyThemeConfig: (ThemeStudioConfig) -> Unit = {},
    onSaveCustomThemeSlot: (SavedCustomThemeSlot) -> Unit = {},
    onResetThemeStudio: () -> Unit = {},
    onSetReduceMotion: (Boolean) -> Unit = {},
    onUserNameChange: (String) -> Unit = {},
    onLanguageChange: (AppLanguagePreference) -> Unit = {},
    onSyncNow: () -> Unit = {}
) {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val reduceMotion = LocalReduceMotion.current

    AnimatedContent(
        targetState = showSplash,
        transitionSpec = {
            val dur = if (reduceMotion) 0 else 380
            fadeIn(animationSpec = tween(dur)) togetherWith fadeOut(animationSpec = tween(dur))
        },
        label = "splashToMain"
    ) { splashActive ->
        if (splashActive) {
            SplashScreen(onFinished = { showSplash = false })
        } else {
            MainAppShell(
                themeMode = themeMode,
                themeConfig = themeConfig,
                userProfile = userProfile,
                syncState = syncState,
                isOnline = isOnline,
                latestHistory = latestHistory,
                latestHadithHistory = latestHadithHistory,
                worshipStats = worshipStats,
                audioState = audioState,
                onThemeModeChange = onThemeModeChange,
                onApplyThemeConfig = onApplyThemeConfig,
                onSaveCustomThemeSlot = onSaveCustomThemeSlot,
                onResetThemeStudio = onResetThemeStudio,
                onSetReduceMotion = onSetReduceMotion,
                onUserNameChange = onUserNameChange,
                onLanguageChange = onLanguageChange,
                onSyncNow = onSyncNow,
                onToggleAudioPlayPause = onToggleAudioPlayPause,
                onPreviousAyah = onPreviousAyah,
                onNextAyah = onNextAyah,
                onNextSurahAudio = onNextSurahAudio,
                onCycleRepeatMode = onCycleRepeatMode,
                onCyclePlaybackSpeed = onCyclePlaybackSpeed,
                onSelectReciter = onSelectReciter,
                onSeekAudioTo = onSeekAudioTo,
                onStopAudio = onStopAudio
            )
        }
    }
}

@Composable
private fun MainAppShell(
    themeMode: ThemeMode,
    themeConfig: ThemeStudioConfig,
    userProfile: UserProfilePreferences,
    syncState: SyncState,
    isOnline: Boolean,
    latestHistory: ReadingHistoryItem?,
    latestHadithHistory: HadithHistoryItem?,
    worshipStats: WorshipStatsSummary,
    audioState: AudioPlayerState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onApplyThemeConfig: (ThemeStudioConfig) -> Unit,
    onSaveCustomThemeSlot: (SavedCustomThemeSlot) -> Unit,
    onResetThemeStudio: () -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onUserNameChange: (String) -> Unit,
    onLanguageChange: (AppLanguagePreference) -> Unit,
    onSyncNow: () -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onPreviousAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onNextSurahAudio: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onSelectReciter: (ReciterOption) -> Unit,
    onSeekAudioTo: (Int) -> Unit,
    onStopAudio: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val reduceMotion = LocalReduceMotion.current

    val isInDetailPage =
        currentRoute?.startsWith(ROUTE_SURAH_READER_BASE) == true ||
            currentRoute?.startsWith(ROUTE_HADITH_BOOK_BASE) == true ||
            currentRoute?.startsWith(ROUTE_HADITH_DETAIL_BASE) == true ||
            currentRoute == ROUTE_TASBIH ||
            currentRoute?.startsWith(ROUTE_DZIKIR_BASE) == true ||
            currentRoute?.startsWith(ROUTE_DOA_LIBRARY_BASE) == true ||
            currentRoute?.startsWith(ROUTE_DOA_DETAIL_BASE) == true ||
            currentRoute == ROUTE_IBADAH_STATS ||
            currentRoute == ROUTE_WORSHIP_TRACKER ||
            currentRoute == ROUTE_PRAYER_TIMES ||
            currentRoute == ROUTE_ISLAMIC_CALENDAR ||
            currentRoute == ROUTE_QIBLA ||
            currentRoute == ROUTE_OFFLINE_DOWNLOADS ||
            currentRoute == ROUTE_STORAGE_MANAGEMENT ||
            currentRoute == ROUTE_UNIFIED_PROGRESS ||
            currentRoute == ROUTE_PENGATURAN ||
            currentRoute == ROUTE_THEME_STUDIO ||
            currentRoute == ROUTE_QURAN_MEMORIZATION ||
            currentRoute == ROUTE_QURAN_KHATAM

    val navigateToDestination: (NavigationDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openSurahReader: (Int, Int) -> Unit = { surahNumber, ayahNumber ->
        navController.navigate("$ROUTE_SURAH_READER_BASE/$surahNumber?ayah=$ayahNumber")
    }

    val openHadithBook: (String) -> Unit = { bookKey ->
        navController.navigate("$ROUTE_HADITH_BOOK_BASE/$bookKey")
    }

    val openHadithDetail: (String, String) -> Unit = { bookKey, hadithNumber ->
        navController.navigate("$ROUTE_HADITH_DETAIL_BASE/$bookKey/$hadithNumber")
    }

    val openTasbih: () -> Unit = { navController.navigate(ROUTE_TASBIH) }
    val openDzikir: (DzikirMode) -> Unit = { mode ->
        navController.navigate("$ROUTE_DZIKIR_BASE/${mode.routeArg}")
    }
    val openDoaLibrary: (Boolean) -> Unit = { featuredOnly ->
        navController.navigate("$ROUTE_DOA_LIBRARY_BASE?featured=$featuredOnly")
    }
    val openDoaDetail: (String) -> Unit = { doaId ->
        navController.navigate("$ROUTE_DOA_DETAIL_BASE/$doaId")
    }
    val openIbadahStats: () -> Unit = { navController.navigate(ROUTE_IBADAH_STATS) }
    val openWorshipTracker: () -> Unit = { navController.navigate(ROUTE_WORSHIP_TRACKER) }
    val openPrayerTimes: () -> Unit = { navController.navigate(ROUTE_PRAYER_TIMES) }
    val openIslamicCalendar: () -> Unit = { navController.navigate(ROUTE_ISLAMIC_CALENDAR) }
    val openQibla: () -> Unit = { navController.navigate(ROUTE_QIBLA) }
    val openOfflineDownloads: () -> Unit = { navController.navigate(ROUTE_OFFLINE_DOWNLOADS) }
    val openStorageManagement: () -> Unit = { navController.navigate(ROUTE_STORAGE_MANAGEMENT) }
    val openUnifiedProgress: () -> Unit = { navController.navigate(ROUTE_UNIFIED_PROGRESS) }
    val openPengaturan: () -> Unit = { navController.navigate(ROUTE_PENGATURAN) }
    val openThemeStudio: () -> Unit = { navController.navigate(ROUTE_THEME_STUDIO) }
    val openQuranMemorization: () -> Unit = { navController.navigate(ROUTE_QURAN_MEMORIZATION) }
    val openQuranKhatam: () -> Unit = { navController.navigate(ROUTE_QURAN_KHATAM) }

    LiquidGlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = if (isInDetailPage) 0.dp else innerPadding.calculateTopPadding(),
                            start = if (useRail && !isInDetailPage) innerPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) else 0.dp,
                            end = if (useRail && !isInDetailPage) innerPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr) else 0.dp
                        )
                ) {
                    val contentBottomPadding = if (useRail) {
                        innerPadding.calculateBottomPadding() + 24.dp
                    } else {
                        innerPadding.calculateBottomPadding() + 104.dp
                    }

                    val primaryRoutes = remember {
                        NavigationDestination.entries.map { it.route }.toSet()
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = useRail && !isInDetailPage,
                            enter = if (reduceMotion) EnterTransition.None else {
                                fadeIn(tween(220)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it }
                            },
                            exit = if (reduceMotion) ExitTransition.None else {
                                fadeOut(tween(180)) + slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it }
                            }
                        ) {
                            LiquidGlassNavigationRail(
                                currentRoute = currentRoute,
                                onNavigate = navigateToDestination,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            )
                        }

                        NavHost(
                            navController = navController,
                            startDestination = NavigationDestination.BERANDA.route,
                            enterTransition = {
                                if (reduceMotion) {
                                    EnterTransition.None
                                } else {
                                    val targetIsTab = targetState.destination.route in primaryRoutes
                                    val initialIsTab = initialState.destination.route in primaryRoutes
                                    if (targetIsTab && initialIsTab) {
                                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                            scaleIn(
                                                initialScale = 0.985f,
                                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                                            )
                                    } else {
                                        slideInHorizontally(
                                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                                        ) { fullWidth -> fullWidth / 5 } +
                                            fadeIn(tween(250, easing = FastOutSlowInEasing)) +
                                            scaleIn(
                                                initialScale = 0.97f,
                                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                                            )
                                    }
                                }
                            },
                            exitTransition = {
                                if (reduceMotion) {
                                    ExitTransition.None
                                } else {
                                    val targetIsTab = targetState.destination.route in primaryRoutes
                                    val initialIsTab = initialState.destination.route in primaryRoutes
                                    if (targetIsTab && initialIsTab) {
                                        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                            scaleOut(
                                                targetScale = 0.985f,
                                                animationSpec = tween(180, easing = FastOutSlowInEasing)
                                            )
                                    } else {
                                        slideOutHorizontally(
                                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                                        ) { fullWidth -> -fullWidth / 12 } +
                                            fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                            scaleOut(
                                                targetScale = 0.98f,
                                                animationSpec = tween(260, easing = FastOutSlowInEasing)
                                            )
                                    }
                                }
                            },
                            popEnterTransition = {
                                if (reduceMotion) {
                                    EnterTransition.None
                                } else {
                                    slideInHorizontally(
                                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                                    ) { fullWidth -> -fullWidth / 12 } +
                                        fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                        scaleIn(
                                            initialScale = 0.98f,
                                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                                        )
                                }
                            },
                            popExitTransition = {
                                if (reduceMotion) {
                                    ExitTransition.None
                                } else {
                                    slideOutHorizontally(
                                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                                    ) { fullWidth -> fullWidth / 4 } +
                                        fadeOut(tween(210, easing = FastOutSlowInEasing)) +
                                        scaleOut(
                                            targetScale = 0.965f,
                                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                                        )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(NavigationDestination.BERANDA.route) {
                                BerandaScreen(
                                    isOnline = isOnline,
                                    userName = userProfile.userName,
                                    syncState = syncState,
                                    latestHistory = latestHistory,
                                    latestHadithHistory = latestHadithHistory,
                                    worshipStats = worshipStats,
                                    contentBottomPadding = if (audioState.isActive) contentBottomPadding + 124.dp else contentBottomPadding,
                                    onNavigateToTab = navigateToDestination,
                                    onOpenSurah = openSurahReader,
                                    onOpenHadithDetail = openHadithDetail,
                                    onOpenTasbih = openTasbih,
                                    onOpenDoaLibrary = { openDoaLibrary(false) },
                                    onOpenPrayerTimes = openPrayerTimes,
                                    onOpenQibla = openQibla,
                                    onOpenUnifiedProgress = openUnifiedProgress,
                                    onOpenWorshipTracker = openWorshipTracker,
                                    onOpenOfflineDownloads = openOfflineDownloads,
                                    onOpenThemeStudio = openThemeStudio,
                                    onOpenPengaturan = openPengaturan,
                                    onSyncNow = onSyncNow
                                )
                            }
                            composable(NavigationDestination.QURAN.route) {
                                QuranScreen(
                                    contentBottomPadding = contentBottomPadding,
                                    onOpenSurah = openSurahReader,
                                    onOpenMemorization = openQuranMemorization,
                                    onOpenKhatamPlan = openQuranKhatam
                                )
                            }
                            composable(NavigationDestination.HADIS.route) {
                                HadisScreen(
                                    isOnline = isOnline,
                                    contentBottomPadding = if (audioState.isActive) contentBottomPadding + 124.dp else contentBottomPadding,
                                    onOpenBook = openHadithBook,
                                    onOpenHadithDetail = openHadithDetail
                                )
                            }
                            composable(NavigationDestination.IBADAH.route) {
                                IbadahScreen(
                                    contentBottomPadding = if (audioState.isActive) contentBottomPadding + 124.dp else contentBottomPadding,
                                    onOpenTasbih = openTasbih,
                                    onOpenDzikir = openDzikir,
                                    onOpenDoaLibrary = openDoaLibrary,
                                    onOpenStats = openIbadahStats,
                                    onOpenPrayerTimes = openPrayerTimes,
                                    onOpenQibla = openQibla,
                                    onOpenWorshipTracker = openWorshipTracker,
                                    onOpenIslamicCalendar = openIslamicCalendar
                                )
                            }
                            composable(NavigationDestination.PROFIL.route) {
                                ProfilScreen(
                                    themeMode = themeMode,
                                    themeConfig = themeConfig,
                                    userProfile = userProfile,
                                    syncState = syncState,
                                    onThemeModeChange = onThemeModeChange,
                                    onUserNameChange = onUserNameChange,
                                    onLanguageChange = onLanguageChange,
                                    onSyncNow = onSyncNow,
                                    onOpenOfflineDownloads = openOfflineDownloads,
                                    onOpenStorageManagement = openStorageManagement,
                                    onOpenUnifiedProgress = openUnifiedProgress,
                                    onOpenThemeStudio = openThemeStudio,
                                    onOpenPengaturan = openPengaturan,
                                    contentBottomPadding = if (audioState.isActive) contentBottomPadding + 124.dp else contentBottomPadding
                                )
                            }
                            composable(ROUTE_PENGATURAN) {
                                PengaturanScreen(
                                    themeConfig = themeConfig,
                                    userProfile = userProfile,
                                    syncState = syncState,
                                    onOpenThemeStudio = openThemeStudio,
                                    onThemeModeChange = onThemeModeChange,
                                    onReduceMotionChange = onSetReduceMotion,
                                    onLanguageChange = onLanguageChange,
                                    onSyncNow = onSyncNow,
                                    onOpenOfflineDownloads = openOfflineDownloads,
                                    onOpenStorageManagement = openStorageManagement,
                                    onOpenPrayerTimes = openPrayerTimes,
                                    onOpenUnifiedProgress = openUnifiedProgress,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_THEME_STUDIO) {
                                ThemeStudioScreen(
                                    activeConfig = themeConfig,
                                    onApplyThemeConfig = onApplyThemeConfig,
                                    onSaveCustomThemeSlot = onSaveCustomThemeSlot,
                                    onResetThemeStudio = onResetThemeStudio,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = ROUTE_SURAH_READER_PATTERN,
                                arguments = listOf(
                                    navArgument("surahNumber") { type = NavType.IntType },
                                    navArgument("ayah") {
                                        type = NavType.IntType
                                        defaultValue = 1
                                    }
                                )
                            ) { backStackEntry ->
                                val surahNum = backStackEntry.arguments?.getInt("surahNumber") ?: 1
                                val ayahNum = backStackEntry.arguments?.getInt("ayah") ?: 1
                                SurahReaderScreen(
                                    surahNumber = surahNum,
                                    initialAyah = ayahNum,
                                    appThemeMode = themeMode,
                                    appThemeConfig = themeConfig,
                                    onNavigateToSurah = { nextNum ->
                                        navController.navigate("$ROUTE_SURAH_READER_BASE/$nextNum?ayah=1") {
                                            popUpTo(ROUTE_SURAH_READER_PATTERN) { inclusive = true }
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = ROUTE_HADITH_BOOK_PATTERN,
                                arguments = listOf(
                                    navArgument("bookKey") { type = NavType.StringType }
                                )
                            ) { backStackEntry ->
                                val bookKey = backStackEntry.arguments?.getString("bookKey") ?: "bukhari"
                                HadithBookScreen(
                                    bookKey = bookKey,
                                    onOpenHadithDetail = openHadithDetail,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = ROUTE_HADITH_DETAIL_PATTERN,
                                arguments = listOf(
                                    navArgument("bookKey") { type = NavType.StringType },
                                    navArgument("hadithNumber") { type = NavType.StringType }
                                )
                            ) { backStackEntry ->
                                val bookKey = backStackEntry.arguments?.getString("bookKey") ?: "bukhari"
                                val hadithNumber = backStackEntry.arguments?.getString("hadithNumber") ?: "1"
                                HadithDetailScreen(
                                    bookKey = bookKey,
                                    hadithNumber = hadithNumber,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_TASBIH) {
                                TasbihScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenStats = openIbadahStats
                                )
                            }
                            composable(
                                route = ROUTE_DZIKIR_PATTERN,
                                arguments = listOf(
                                    navArgument("mode") { type = NavType.StringType }
                                )
                            ) { backStackEntry ->
                                val modeArg = backStackEntry.arguments?.getString("mode")
                                DzikirScreen(
                                    mode = DzikirMode.fromRouteArg(modeArg),
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = ROUTE_DOA_LIBRARY_PATTERN,
                                arguments = listOf(
                                    navArgument("featured") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    }
                                )
                            ) { backStackEntry ->
                                val featuredOnly = backStackEntry.arguments?.getBoolean("featured") ?: false
                                DoaLibraryScreen(
                                    featuredOnly = featuredOnly,
                                    onOpenDoaDetail = openDoaDetail,
                                    onOpenDzikir = openDzikir,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = ROUTE_DOA_DETAIL_PATTERN,
                                arguments = listOf(
                                    navArgument("doaId") { type = NavType.StringType }
                                )
                            ) { backStackEntry ->
                                val doaId = backStackEntry.arguments?.getString("doaId").orEmpty()
                                DoaDetailScreen(
                                    doaId = doaId,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_IBADAH_STATS) {
                                IbadahStatsScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_WORSHIP_TRACKER) {
                                WorshipTrackerScreen(
                                    onOpenQuranTab = {
                                        navController.popBackStack()
                                        navigateToDestination(NavigationDestination.QURAN)
                                    },
                                    onOpenSurah = openSurahReader,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_PRAYER_TIMES) {
                                PrayerTimesScreen(
                                    isOnline = isOnline,
                                    onOpenQibla = openQibla,
                                    onOpenIslamicCalendar = openIslamicCalendar,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_ISLAMIC_CALENDAR) {
                                IslamicCalendarScreen(
                                    onOpenPrayerTimes = openPrayerTimes,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_QIBLA) {
                                QiblaScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_OFFLINE_DOWNLOADS) {
                                OfflineDownloadsScreen(
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_STORAGE_MANAGEMENT) {
                                StorageManagementScreen(
                                    onOpenOfflineDownloads = openOfflineDownloads,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_UNIFIED_PROGRESS) {
                                UnifiedProgressScreen(
                                    onOpenSurah = openSurahReader,
                                    onOpenHadithDetail = openHadithDetail,
                                    onOpenTasbih = openTasbih,
                                    onOpenQuranTab = {
                                        navController.popBackStack()
                                        navigateToDestination(NavigationDestination.QURAN)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_QURAN_MEMORIZATION) {
                                MemorizationScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenReader = openSurahReader
                                )
                            }
                            composable(ROUTE_QURAN_KHATAM) {
                                KhatamPlanScreen(
                                    onOpenSurah = openSurahReader,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }

                    val routeHasOwnAudioBar =
                        currentRoute == NavigationDestination.QURAN.route ||
                            currentRoute?.startsWith(ROUTE_SURAH_READER_BASE) == true ||
                            currentRoute == ROUTE_QURAN_MEMORIZATION
                    val playerBottomPadding = if (isInDetailPage) {
                        innerPadding.calculateBottomPadding() + 14.dp
                    } else {
                        contentBottomPadding
                    }
                    AnimatedVisibility(
                        visible = audioState.isActive && !routeHasOwnAudioBar,
                        enter = if (reduceMotion) EnterTransition.None else {
                            fadeIn(tween(220)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 2 }
                        },
                        exit = if (reduceMotion) ExitTransition.None else {
                            fadeOut(tween(180)) + slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 720.dp)
                            .padding(start = 16.dp, end = 16.dp, bottom = playerBottomPadding)
                    ) {
                        QuranAudioPlayerBar(
                            state = audioState,
                            onTogglePlayPause = onToggleAudioPlayPause,
                            onPreviousAyah = onPreviousAyah,
                            onNextAyah = onNextAyah,
                            onNextSurah = onNextSurahAudio,
                            onCycleRepeat = onCycleRepeatMode,
                            onCycleSpeed = onCyclePlaybackSpeed,
                            onSelectReciter = onSelectReciter,
                            onSeekTo = onSeekAudioTo,
                            onClose = onStopAudio
                        )
                    }

                    AnimatedVisibility(
                        visible = !useRail && !isInDetailPage,
                        enter = if (reduceMotion) EnterTransition.None else {
                            fadeIn(tween(220)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it }
                        },
                        exit = if (reduceMotion) ExitTransition.None else {
                            fadeOut(tween(180)) + slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        FloatingLiquidBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = navigateToDestination
                        )
                    }
                }
            }
        }
    }
}
