package com.example.ui.screens.beranda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.designsystem.AmiriFontFamily
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.GreetingPeriod
import com.example.core.model.HadithHistoryItem
import com.example.core.model.NavigationDestination
import com.example.core.model.PrayerSlotStatus
import com.example.core.model.ReadingHistoryItem
import com.example.core.model.SyncState
import com.example.core.model.SyncStatus
import com.example.core.model.WorshipStatsSummary
import com.example.core.util.DateTimeHelper
import com.example.ui.screens.prayer.PrayerTimesUiState
import com.example.ui.screens.prayer.PrayerTimesViewModel
import com.example.ui.screens.prayer.formatCountdown
import com.example.ui.screens.prayer.formatHourMinute
import kotlinx.coroutines.delay

@Composable
fun BerandaScreen(
    isOnline: Boolean,
    latestHistory: ReadingHistoryItem?,
    latestHadithHistory: HadithHistoryItem?,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
    onNavigateToTab: (NavigationDestination) -> Unit,
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenHadithDetail: (bookKey: String, hadithNumber: String) -> Unit,
    onOpenTasbih: () -> Unit = {},
    onOpenDoaLibrary: () -> Unit = {},
    onOpenPrayerTimes: () -> Unit = {},
    onOpenQibla: () -> Unit = {},
    userName: String = "",
    syncState: SyncState = SyncState(isOnline = isOnline),
    worshipStats: WorshipStatsSummary = WorshipStatsSummary(),
    onOpenUnifiedProgress: () -> Unit = {},
    onOpenWorshipTracker: () -> Unit = {},
    onOpenOfflineDownloads: () -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    onOpenPengaturan: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    modifier: Modifier = Modifier,
    prayerViewModel: PrayerTimesViewModel = viewModel()
) {
    val prayerState by prayerViewModel.uiState.collectAsStateWithLifecycle()
    var dateInfo by remember { mutableStateOf(DateTimeHelper.currentDateBannerInfo()) }

    LaunchedEffect(prayerState.settings.hijriAdjustmentDays) {
        while (true) {
            dateInfo = DateTimeHelper.currentDateBannerInfo(
                hijriAdjustmentDays = prayerState.settings.hijriAdjustmentDays
            )
            delay(60_000L)
        }
    }

    val baseGreeting = when (dateInfo.greetingPeriod) {
        GreetingPeriod.MORNING -> stringResource(R.string.greeting_morning)
        GreetingPeriod.AFTERNOON -> stringResource(R.string.greeting_afternoon)
        GreetingPeriod.EVENING -> stringResource(R.string.greeting_evening)
        GreetingPeriod.NIGHT -> stringResource(R.string.greeting_night)
    }
    val greetingText = if (userName.isNotBlank()) "$baseGreeting, $userName" else baseGreeting

    val syncVisual = when (syncState.status) {
        SyncStatus.OFFLINE -> SyncBadgeVisual(
            text = stringResource(R.string.status_offline),
            icon = Icons.Outlined.WifiOff,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SyncStatus.SYNCING -> SyncBadgeVisual(
            text = "Menyinkronkan…",
            icon = Icons.Outlined.CloudSync,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
        SyncStatus.FAILED -> SyncBadgeVisual(
            text = "Sinkronisasi Gagal",
            icon = Icons.Outlined.ErrorOutline,
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
        SyncStatus.SYNCED -> SyncBadgeVisual(
            text = "Tersinkron",
            icon = Icons.Outlined.Wifi,
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        SyncStatus.IDLE -> SyncBadgeVisual(
            text = stringResource(if (isOnline) R.string.status_online else R.string.status_offline),
            icon = if (isOnline) Icons.Outlined.Wifi else Icons.Outlined.WifiOff,
            containerColor = if (isOnline) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
            },
            contentColor = if (isOnline) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_beranda"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 740.dp)
                .fillMaxSize()
                .testTag("beranda_lazy_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = contentBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. HEADER GREETING, HIJRI/MASEHI DATES & QUICK STUDIO BUTTONS
            item(key = "beranda_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            LiquidGlassPill(
                                text = dateInfo.hijriDate,
                                icon = Icons.Outlined.CalendarToday
                            )
                            LiquidGlassPill(
                                text = syncVisual.text,
                                icon = syncVisual.icon,
                                containerColor = syncVisual.containerColor,
                                contentColor = syncVisual.contentColor,
                                modifier = Modifier.testTag("beranda_sync_pill")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassIconButton(
                                icon = Icons.Outlined.Palette,
                                contentDescription = "Theme Studio",
                                onClick = onOpenThemeStudio,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("beranda_theme_studio_button")
                            )
                            GlassIconButton(
                                icon = Icons.Outlined.Settings,
                                contentDescription = "Pengaturan",
                                onClick = onOpenPengaturan,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("beranda_settings_button")
                            )
                        }
                    }

                    Text(
                        text = greetingText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("beranda_greeting_text")
                    )
                    Text(
                        text = dateInfo.gregorianDate,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. JADWAL SALAT BERIKUTNYA & COUNTDOWN HERO CARD
            item(key = "beranda_prayer_hero") {
                BerandaPrayerWidgetCard(
                    prayerState = prayerState,
                    onClick = onOpenPrayerTimes
                )
            }

            // 3. PINTASAN CEPAT (Al-Qur'an, Hadis, Tasbih, Doa & Dzikir, Kiblat)
            item(key = "beranda_shortcuts") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_quick_access_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    val shortcuts = listOf(
                        QuickAccessItem(
                            title = stringResource(R.string.quick_quran_title),
                            subtitle = stringResource(R.string.quick_quran_subtitle),
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            testTag = "quick_quran",
                            onClick = { onNavigateToTab(NavigationDestination.QURAN) }
                        ),
                        QuickAccessItem(
                            title = stringResource(R.string.quick_hadis_title),
                            subtitle = stringResource(R.string.quick_hadis_subtitle),
                            icon = Icons.Outlined.AutoStories,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            testTag = "quick_hadis",
                            onClick = { onNavigateToTab(NavigationDestination.HADIS) }
                        ),
                        QuickAccessItem(
                            title = stringResource(R.string.quick_tasbih_title),
                            subtitle = stringResource(R.string.quick_tasbih_subtitle),
                            icon = Icons.Outlined.RadioButtonChecked,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            testTag = "quick_tasbih",
                            onClick = onOpenTasbih
                        ),
                        QuickAccessItem(
                            title = "Doa & Dzikir",
                            subtitle = "17 Kategori Doa",
                            icon = Icons.Outlined.FavoriteBorder,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            testTag = "quick_doa_dzikir",
                            onClick = onOpenDoaLibrary
                        ),
                        QuickAccessItem(
                            title = "Worship Tracker",
                            subtitle = "Ibadah & Target",
                            icon = Icons.Outlined.TaskAlt,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            testTag = "quick_worship_tracker",
                            onClick = onOpenWorshipTracker
                        ),
                        QuickAccessItem(
                            title = stringResource(R.string.quick_kiblat_title),
                            subtitle = stringResource(R.string.quick_kiblat_subtitle),
                            icon = Icons.Outlined.Explore,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            testTag = "quick_kiblat",
                            onClick = onOpenQibla
                        )
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth >= 560.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                shortcuts.forEach { item ->
                                    QuickAccessTile(item = item, modifier = Modifier.weight(1f))
                                }
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(end = 4.dp)
                            ) {
                                items(shortcuts, key = { it.testTag }) { item ->
                                    QuickAccessTile(
                                        item = item,
                                        modifier = Modifier.widthIn(min = 128.dp, max = 148.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. TERAKHIR MEMBACA AL-QUR'AN CARD
            item(key = "beranda_last_quran") {
                LastReadQuranSpotlightCard(
                    latestHistory = latestHistory,
                    onClick = {
                        if (latestHistory != null) {
                            onOpenSurah(latestHistory.surahNumber, latestHistory.ayahNumber)
                        } else {
                            onNavigateToTab(NavigationDestination.QURAN)
                        }
                    }
                )
            }

            // 5. RINGKASAN PROGRES IBADAH & AKTIVITAS HARIAN (REAL DATA)
            item(key = "beranda_worship_summary") {
                WorshipSummaryGlassCard(
                    stats = worshipStats,
                    latestHadithHistory = latestHadithHistory,
                    onOpenStats = onOpenUnifiedProgress,
                    onOpenTasbih = onOpenTasbih,
                    onOpenHadith = {
                        if (latestHadithHistory != null) {
                            onOpenHadithDetail(
                                latestHadithHistory.bookKey,
                                latestHadithHistory.hadithNumber
                            )
                        } else {
                            onNavigateToTab(NavigationDestination.HADIS)
                        }
                    }
                )
            }

            // 6. SERENITY HERO BANNER CARD
            item(key = "beranda_hero_banner") {
                HeroDashboardCard()
            }

            // 7. PROGRESS TERPADU & UNDUHAN OFFLINE TILES
            item(key = "beranda_bottom_tools") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickAccessTile(
                        item = QuickAccessItem(
                            title = "Progres Terpadu",
                            subtitle = "Qur'an, Hadis & Dzikir",
                            icon = Icons.Outlined.BarChart,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            testTag = "beranda_progress_card",
                            onClick = onOpenUnifiedProgress
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        item = QuickAccessItem(
                            title = "Unduhan Offline",
                            subtitle = "Kelola cache surah",
                            icon = Icons.Outlined.CloudDownload,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            testTag = "beranda_offline_card",
                            onClick = onOpenOfflineDownloads
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun LastReadQuranSpotlightCard(
    latestHistory: ReadingHistoryItem?,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("beranda_last_quran_card"),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LiquidGlassPill(
                    text = if (latestHistory != null) "Terakhir Membaca Al-Qur'an" else "Al-Qur'an Al-Karim",
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (latestHistory != null) {
                        "${latestHistory.surahNameLatin} • Ayat ${latestHistory.ayahNumber}"
                    } else {
                        "Mulai tilawah 114 surah hari ini"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (latestHistory != null) {
                        "Ketuk untuk melanjutkan tepat di ayat terakhir"
                    } else {
                        "Teks Uthmani, terjemahan Kemenag RI & murottal"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (latestHistory != null && latestHistory.surahNameArabic.isNotBlank()) {
                Text(
                    text = latestHistory.surahNameArabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Buka Al-Qur'an",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun WorshipSummaryGlassCard(
    stats: WorshipStatsSummary,
    latestHadithHistory: HadithHistoryItem?,
    onOpenStats: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenHadith: () -> Unit
) {
    val dailyStepsDone = listOf(
        stats.todayTasbihCount > 0,
        stats.morningDzikirDoneToday,
        stats.eveningDzikirDoneToday,
        stats.afterPrayerSessionsToday > 0
    ).count { it }
    val completionFraction = dailyStepsDone / 4f

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("beranda_worship_summary_card"),
        onClick = onOpenStats
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ringkasan Progres & Aktivitas Harian",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$dailyStepsDone dari 4 target ibadah harian tercatat",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LiquidGlassPill(text = "${(completionFraction * 100).toInt()}%")
            }

            GlassProgressBar(progress = completionFraction, height = 9.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DailyActivityChip(
                    icon = Icons.Outlined.RadioButtonChecked,
                    label = "Tasbih",
                    value = "${stats.todayTasbihCount}x",
                    active = stats.todayTasbihCount > 0,
                    modifier = Modifier.weight(1f)
                )
                DailyActivityChip(
                    icon = Icons.Outlined.WbSunny,
                    label = "Pagi",
                    value = if (stats.morningDzikirDoneToday) "Selesai" else "Belum",
                    active = stats.morningDzikirDoneToday,
                    modifier = Modifier.weight(1f)
                )
                DailyActivityChip(
                    icon = Icons.Outlined.NightsStay,
                    label = "Petang",
                    value = if (stats.eveningDzikirDoneToday) "Selesai" else "Belum",
                    active = stats.eveningDzikirDoneToday,
                    modifier = Modifier.weight(1f)
                )
            }

            if (latestHadithHistory != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hadis Terakhir Dibaca",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${latestHadithHistory.bookName} #${latestHadithHistory.hadithNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlassButton(
                        text = "Buka",
                        onClick = onOpenHadith,
                        style = GlassButtonStyle.TONAL,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            } else {
                GlassButton(
                    text = "Mulai Dzikir & Tasbih",
                    icon = Icons.Outlined.RadioButtonChecked,
                    onClick = onOpenTasbih,
                    style = GlassButtonStyle.TONAL,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DailyActivityChip(
    icon: ImageVector,
    label: String,
    value: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (active) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val fg = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(
                width = 0.8.dp,
                color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (active) Icons.Filled.CheckCircle else icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroDashboardCard() {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_serenity_1798368259248)
    } else {
        null
    }
    val heroImageRequest = remember(context, reduceMotion) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_hero_serenity_1798368259248)
            .crossfade(if (reduceMotion) 0 else 220)
            .build()
    }
    val scrimColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    val scrimBrush = remember(scrimColor) {
        Brush.verticalGradient(colors = listOf(Color.Transparent, scrimColor))
    }

    GlassCard(
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            ) {
                AsyncImage(
                    model = heroImageRequest,
                    contentDescription = stringResource(R.string.dashboard_hero_title),
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scrimBrush)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    LiquidGlassPill(text = stringResource(R.string.dashboard_hero_badge))
                }
            }

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_hero_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.dashboard_hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class QuickAccessItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun QuickAccessTile(
    item: QuickAccessItem,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.testTag(item.testTag),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(14.dp),
        onClick = item.onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(item.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    modifier = Modifier.size(21.dp),
                    tint = item.contentColor
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun BerandaPrayerWidgetCard(
    prayerState: PrayerTimesUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val savedLocation = prayerState.settings.savedLocation
    val nextInfo = prayerState.nextPrayerInfo
    val slots = prayerState.slots

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("beranda_prayer_widget"),
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.52f),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccessTime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Jadwal Salat",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                LiquidGlassPill(
                    text = if (savedLocation != null) {
                        savedLocation.displayLabel
                    } else {
                        "Atur Lokasi"
                    },
                    icon = Icons.Outlined.LocationOn,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            if (savedLocation == null || slots.isEmpty() || nextInfo == null) {
                Text(
                    text = "Ketuk untuk mengatur lokasi Anda (GPS atau manual) guna menampilkan jadwal Subuh hingga Isya serta hitung mundur.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (prayerState.ramadanCountdown != null) {
                    val r = prayerState.ramadanCountdown
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ramadan • ${r.targetLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "${formatHourMinute(r.targetTimeHour, r.targetTimeMinute, prayerState.settings.timeFormat)} (${formatCountdown(r.countdownMillis)})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                } else if (prayerState.imsakHourMinute != null) {
                    val (ih, im) = prayerState.imsakHourMinute
                    Text(
                        text = "Imsak: ${formatHourMinute(ih, im, prayerState.settings.timeFormat)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Salat berikutnya: ${nextInfo.nextPrayer.displayName}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val activeText = nextInfo.activeOrCurrentPrayer?.let {
                            "Waktu aktif: ${it.displayName}"
                        } ?: "Menjelang waktu Subuh"
                        Text(
                            text = activeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatHourMinute(
                                nextInfo.nextTimeHour,
                                nextInfo.nextTimeMinute,
                                prayerState.settings.timeFormat
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = formatCountdown(nextInfo.countdownMillis),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("beranda_prayer_countdown")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slots.forEach { slot ->
                        val highlighted = slot.status == PrayerSlotStatus.NEXT
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (highlighted) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                    }
                                )
                                .border(
                                    width = if (highlighted) 1.dp else 0.dp,
                                    color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = slot.type.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (highlighted) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = formatHourMinute(
                                    slot.hour,
                                    slot.minute,
                                    prayerState.settings.timeFormat
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                                color = if (highlighted) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class SyncBadgeVisual(
    val text: String,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color
)
