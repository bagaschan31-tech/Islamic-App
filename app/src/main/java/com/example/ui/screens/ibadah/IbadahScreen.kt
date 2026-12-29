package com.example.ui.screens.ibadah

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.DzikirMode

private data class IbadahModuleSpec(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val badge: String,
    val containerColor: Color,
    val contentColor: Color,
    val testTag: String,
    val onClick: (() -> Unit)? = null
)

@Composable
fun IbadahScreen(
    contentBottomPadding: Dp,
    onOpenTasbih: () -> Unit,
    onOpenDzikir: (DzikirMode) -> Unit,
    onOpenDoaLibrary: (featuredOnly: Boolean) -> Unit,
    onOpenStats: () -> Unit,
    onOpenPrayerTimes: () -> Unit = {},
    onOpenQibla: () -> Unit = {},
    onOpenWorshipTracker: () -> Unit = {},
    onOpenIslamicCalendar: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: IbadahHubViewModel = viewModel()
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val trackerToday by viewModel.todayTrackerDetail.collectAsStateWithLifecycle()

    val activeModules = listOf(
        IbadahModuleSpec(
            icon = Icons.Outlined.AccessTime,
            title = stringResource(R.string.ibadah_jadwal_title),
            description = stringResource(R.string.ibadah_jadwal_desc),
            badge = stringResource(R.string.badge_ready),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            testTag = "ibadah_card_jadwal_salat",
            onClick = onOpenPrayerTimes
        ),
        IbadahModuleSpec(
            icon = Icons.Outlined.CalendarMonth,
            title = stringResource(R.string.calendar_screen_title),
            description = stringResource(R.string.calendar_screen_subtitle),
            badge = stringResource(R.string.badge_ready),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            testTag = "ibadah_card_kalender_islam",
            onClick = onOpenIslamicCalendar
        ),
        IbadahModuleSpec(
            icon = Icons.Outlined.Explore,
            title = stringResource(R.string.ibadah_kiblat_title),
            description = stringResource(R.string.ibadah_kiblat_desc),
            badge = stringResource(R.string.badge_ready),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            testTag = "ibadah_card_kiblat",
            onClick = onOpenQibla
        ),
        IbadahModuleSpec(
            icon = Icons.Outlined.RadioButtonChecked,
            title = stringResource(R.string.ibadah_tasbih_title),
            description = stringResource(R.string.ibadah_tasbih_live_desc),
            badge = if (stats.todayTasbihCount > 0) "${stats.todayTasbihCount}x hari ini" else stringResource(R.string.badge_ready),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            testTag = "ibadah_card_tasbih",
            onClick = onOpenTasbih
        ),
        IbadahModuleSpec(
            icon = Icons.Outlined.WbSunny,
            title = stringResource(R.string.ibadah_dzikir_pagi_title),
            description = stringResource(R.string.ibadah_dzikir_pagi_desc),
            badge = if (stats.morningDzikirDoneToday) "Selesai" else stringResource(R.string.badge_ready),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            testTag = "ibadah_card_dzikir_pagi",
            onClick = { onOpenDzikir(DzikirMode.PAGI) }
        ),
        IbadahModuleSpec(
            icon = Icons.Outlined.NightsStay,
            title = stringResource(R.string.ibadah_dzikir_petang_title),
            description = stringResource(R.string.ibadah_dzikir_petang_desc),
            badge = if (stats.eveningDzikirDoneToday) "Selesai" else stringResource(R.string.badge_ready),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            testTag = "ibadah_card_dzikir_petang",
            onClick = { onOpenDzikir(DzikirMode.PETANG) }
        ),
        IbadahModuleSpec(
            icon = Icons.Outlined.SelfImprovement,
            title = stringResource(R.string.ibadah_dzikir_salat_title),
            description = stringResource(R.string.ibadah_dzikir_salat_desc),
            badge = if (stats.afterPrayerSessionsToday > 0) "${stats.afterPrayerSessionsToday}x hari ini" else stringResource(R.string.badge_ready),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            testTag = "ibadah_card_dzikir_salat",
            onClick = { onOpenDzikir(DzikirMode.SETELAH_SALAT) }
        ),
        IbadahModuleSpec(
            icon = Icons.AutoMirrored.Outlined.MenuBook,
            title = stringResource(R.string.ibadah_doa_harian_title),
            description = stringResource(R.string.ibadah_doa_harian_desc),
            badge = "17 Kategori",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            testTag = "ibadah_card_doa_harian",
            onClick = { onOpenDoaLibrary(false) }
        ),
        IbadahModuleSpec(
            icon = Icons.Outlined.AutoAwesome,
            title = stringResource(R.string.ibadah_doa_pilihan_title),
            description = stringResource(R.string.ibadah_doa_pilihan_desc),
            badge = stringResource(R.string.badge_ready),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            testTag = "ibadah_card_doa_pilihan",
            onClick = { onOpenDoaLibrary(true) }
        ),
        IbadahModuleSpec(
            icon = Icons.Outlined.BarChart,
            title = stringResource(R.string.ibadah_stats_title),
            description = stringResource(R.string.ibadah_stats_desc),
            badge = if (stats.totalTasbihSessions > 0) "${stats.totalTasbihSessions} sesi" else stringResource(R.string.badge_ready),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            testTag = "ibadah_card_stats",
            onClick = onOpenStats
        ),
        IbadahModuleSpec(
            icon = Icons.Outlined.TaskAlt,
            title = "Daily Worship Tracker",
            description = "Checklist salat wajib & sunah, target pribadi, kalender & analitik ibadah.",
            badge = "${trackerToday.completionPercent}%",
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            testTag = "ibadah_card_worship_tracker",
            onClick = onOpenWorshipTracker
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_ibadah"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .testTag("ibadah_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = contentBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.ibadah_header_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.ibadah_header_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Daily Worship Tracker hero card (primary entry point in Ibadah tab)
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ibadah_hero_worship_tracker"),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f),
                    onClick = onOpenWorshipTracker
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassPill(
                                text = "Daily Worship Tracker",
                                icon = Icons.Outlined.TaskAlt
                            )
                            LiquidGlassPill(
                                text = "${trackerToday.totalDoneCount}/${trackerToday.totalChecklistCount} • ${trackerToday.completionPercent}%"
                            )
                        }
                        Text(
                            text = "${trackerToday.hijriDate} • ${trackerToday.gregorianDate}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        GlassProgressBar(progress = trackerToday.completionFraction, height = 8.dp)
                        val pagiText = if (stats.morningDzikirDoneToday) "Dzikir Pagi ✓" else "Pagi —"
                        val petangText = if (stats.eveningDzikirDoneToday) "Petang ✓" else "Petang —"
                        Text(
                            text = "Wajib ${trackerToday.wajibDoneCount}/5  •  Tasbih ${stats.todayTasbihCount}x  •  $pagiText • $petangText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val twoColumns = maxWidth >= 540.dp
                    if (twoColumns) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            activeModules.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    IbadahModuleCard(pair[0], Modifier.weight(1f))
                                    if (pair.size > 1) {
                                        IbadahModuleCard(pair[1], Modifier.weight(1f))
                                    } else {
                                        Box(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            activeModules.forEach { module ->
                                IbadahModuleCard(module, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IbadahModuleCard(
    spec: IbadahModuleSpec,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.testTag(spec.testTag),
        onClick = spec.onClick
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
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(spec.containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        modifier = Modifier.size(22.dp),
                        tint = spec.contentColor
                    )
                }

                LiquidGlassPill(
                    text = spec.badge,
                    containerColor = spec.containerColor.copy(alpha = 0.85f),
                    contentColor = spec.contentColor
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = spec.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
