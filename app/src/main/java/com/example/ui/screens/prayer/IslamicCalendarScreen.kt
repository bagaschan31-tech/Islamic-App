package com.example.ui.screens.prayer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.IslamicCalendarDay
import com.example.core.model.IslamicCalendarMonthSummary
import com.example.core.model.IslamicEventCategory

@Composable
fun IslamicCalendarScreen(
    onOpenPrayerTimes: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IslamicCalendarViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(onBack = onBack)

    IslamicCalendarContent(
        state = state,
        onBack = onBack,
        onOpenPrayerTimes = onOpenPrayerTimes,
        onShiftMonth = viewModel::shiftMonth,
        onJumpToday = viewModel::jumpToToday,
        onSelectDay = viewModel::selectDay,
        onToggleFasting = viewModel::toggleSunnahFastingForDay,
        onRefresh = viewModel::refresh,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IslamicCalendarContent(
    state: IslamicCalendarUiState,
    onBack: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onSelectDay: (String) -> Unit,
    onToggleFasting: (IslamicCalendarDay) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = state.monthSummary
    val selectedDay = state.selectedDay

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("screen_islamic_calendar"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 740.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calendar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.calendar_screen_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.calendar_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onJumpToday,
                        modifier = Modifier.testTag("calendar_today_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Today,
                            contentDescription = "Hari Ini"
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("calendar_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Muat Ulang Kalender"
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("islamic_calendar_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Month navigator card
                item(key = "calendar_month_card") {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { onShiftMonth(-1) },
                                    modifier = Modifier.testTag("calendar_prev_month")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Bulan Sebelumnya"
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = summary?.monthTitleGregorian ?: "${state.selectedMonth}/${state.selectedYear}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = summary?.hijriSpanLabel ?: "Memuat tanggal Hijriah…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onShiftMonth(1) },
                                    modifier = Modifier.testTag("calendar_next_month")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Bulan Berikutnya"
                                    )
                                }
                            }

                            if (summary != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LiquidGlassPill(
                                        text = summary.dataOrigin.label,
                                        icon = Icons.Outlined.CalendarMonth
                                    )
                                    TextButton(onClick = onOpenPrayerTimes) {
                                        Text("Jadwal Salat")
                                    }
                                }

                                MonthGridView(
                                    summary = summary,
                                    selectedDateKey = selectedDay?.dateKey ?: state.selectedDateKey,
                                    onSelectDay = onSelectDay
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LegendDot(MaterialTheme.colorScheme.tertiary, "Hari Besar")
                                    LegendDot(MaterialTheme.colorScheme.primary, "Puasa Sunah")
                                    LegendDot(MaterialTheme.colorScheme.secondary, "Tercatat ✓")
                                }
                            } else if (state.isLoading) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Menyusun kalender Hijriah…")
                                }
                            } else if (state.errorMessage != null) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // Selected Day Detail Card
                if (selectedDay != null) {
                    item(key = "calendar_selected_day") {
                        SelectedDayDetailCard(
                            day = selectedDay,
                            onToggleFasting = { onToggleFasting(selectedDay) }
                        )
                    }
                }

                // Hari Penting Islam bulan ini
                val monthEvents = summary?.upcomingEvents.orEmpty()
                item(key = "calendar_events_section") {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_events_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Hari Penting Islam Bulan Ini",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (monthEvents.isEmpty()) {
                                Text(
                                    text = "Tidak ada peringatan hari besar Islam khusus pada rentang bulan ini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                monthEvents.forEach { (day, event) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f))
                                            .clickable { onSelectDay(day.dateKey) }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${day.hijriDay}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = event.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${day.weekdayName}, ${day.gregorianDay} • ${day.hijriDateLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = event.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Kalender Puasa Sunah bulan ini
                val fastingDays = summary?.recommendedFastingDays.orEmpty()
                item(key = "calendar_fasting_section") {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_fasting_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Kalender Puasa Sunah Bulan Ini",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ketuk hari untuk melihat detail atau mencatat Puasa Sunah langsung ke Daily Worship Tracker.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (fastingDays.isEmpty()) {
                                Text(
                                    text = "Bulan ini bertepatan dengan puasa wajib Ramadan atau hari terlarang berpuasa.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                fastingDays.forEach { day ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (day.isFastingLogged) {
                                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                                }
                                            )
                                            .clickable { onSelectDay(day.dateKey) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "${day.weekdayName}, ${day.gregorianDay}/${day.gregorianMonth} (${day.hijriDateLabel})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                day.sunnahFastingOptions.forEach { opt ->
                                                    LiquidGlassPill(text = opt.shortBadge)
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { onToggleFasting(day) },
                                            modifier = Modifier.testTag("calendar_fasting_toggle_${day.dateKey}")
                                        ) {
                                            Icon(
                                                imageVector = if (day.isFastingLogged) {
                                                    Icons.Filled.CheckCircle
                                                } else {
                                                    Icons.Outlined.EventAvailable
                                                },
                                                contentDescription = if (day.isFastingLogged) {
                                                    "Puasa sunah tercatat"
                                                } else {
                                                    "Catat puasa sunah"
                                                },
                                                tint = if (day.isFastingLogged) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun MonthGridView(
    summary: IslamicCalendarMonthSummary,
    selectedDateKey: String,
    onSelectDay: (String) -> Unit
) {
    val weekHeaders = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val cells: List<IslamicCalendarDay?> = List(summary.firstDayOffsetMondayZero) { null } + summary.days
    val rows = cells.chunked(7)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekHeaders.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        rows.forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (colIdx in 0 until 7) {
                    val day = week.getOrNull(colIdx)
                    if (day == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val isSelected = day.dateKey == selectedDateKey
                        val bgColor = when {
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            day.isRamadanDay -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            day.isToday -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                        }
                        val borderColor = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            day.isToday -> MaterialTheme.colorScheme.tertiary
                            else -> Color.Transparent
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.9f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgColor)
                                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                .clickable { onSelectDay(day.dateKey) }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                .testTag("calendar_cell_${day.dateKey}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${day.gregorianDay}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (day.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${day.hijriDay}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (day.events.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.tertiary)
                                    )
                                }
                                if (day.sunnahFastingOptions.isNotEmpty() && !day.isFastingProhibitedDay) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                                if (day.isFastingLogged) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedDayDetailCard(
    day: IslamicCalendarDay,
    onToggleFasting: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calendar_selected_day_card"),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${day.weekdayName}, ${day.gregorianDay}/${day.gregorianMonth}/${day.gregorianYear}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = day.hijriDateLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (day.isToday) {
                    LiquidGlassPill(text = "Hari Ini")
                } else if (day.isRamadanDay) {
                    LiquidGlassPill(
                        text = "Ramadan",
                        icon = Icons.Outlined.NightsStay
                    )
                }
            }

            if (day.events.isNotEmpty()) {
                day.events.forEach { ev ->
                    val badgeLabel = when (ev.category) {
                        IslamicEventCategory.HARI_RAYA -> "Hari Raya"
                        IslamicEventCategory.RAMADAN -> "Ramadan"
                        IslamicEventCategory.KEAGAMAAN -> "Momen Islam"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(text = badgeLabel)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, style = MaterialTheme.typography.labelLarge)
                            Text(
                                ev.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            when {
                day.isFastingProhibitedDay -> {
                    Text(
                        text = "Hari Raya / Hari Tasyrik — tidak disyariatkan berpuasa pada tanggal ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                day.isRamadanDay -> {
                    Text(
                        text = "Bulan Suci Ramadan — hari pelaksanaan puasa wajib Ramadan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                else -> {
                    if (day.sunnahFastingOptions.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            day.sunnahFastingOptions.forEach { fasting ->
                                LiquidGlassPill(text = fasting.label)
                            }
                        }
                    }
                    GlassButton(
                        text = if (day.isFastingLogged) {
                            "Puasa Sunah Tercatat ✓ (Ketuk untuk Batal)"
                        } else {
                            "Catat Puasa Sunah Tanggal Ini"
                        },
                        style = if (day.isFastingLogged) GlassButtonStyle.SECONDARY else GlassButtonStyle.PRIMARY,
                        onClick = onToggleFasting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_selected_fasting_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
