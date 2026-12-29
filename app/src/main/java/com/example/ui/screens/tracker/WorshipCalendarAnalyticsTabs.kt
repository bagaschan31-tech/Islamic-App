package com.example.ui.screens.tracker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.AnalyticsChartPoint
import com.example.core.model.CalendarDaySummary
import com.example.core.model.DailyWorshipDetail
import com.example.core.model.PeriodComparisonSummary
import com.example.core.model.WorshipAnalyticsSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun WorshipCalendarTabContent(
    year: Int,
    monthOneBased: Int,
    calendarDays: List<CalendarDaySummary>,
    selectedDateKey: String,
    selectedDetail: DailyWorshipDetail,
    analytics: WorshipAnalyticsSummary,
    onShiftMonth: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthTitle = remember(year, monthOneBased) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (monthOneBased - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID"))
            .format(cal.time)
            .replaceFirstChar { it.uppercaseChar() }
    }

    val leadingEmptySlots = remember(year, monthOneBased) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (monthOneBased - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        // Monday-first grid offset (0..6)
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    val monthlyActiveDays = remember(calendarDays) { calendarDays.count { it.hasAnyActivity } }
    val monthlyWajibTotal = remember(calendarDays) { calendarDays.sumOf { it.wajibDoneCount } }
    val monthlyTilawahTotal = remember(calendarDays) { calendarDays.sumOf { it.quranAyahsRead } }
    val monthlyDzikirTotal = remember(calendarDays) { calendarDays.sumOf { it.tasbihCount } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tracker_calendar_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. MONTHLY CALENDAR GRID
        item(key = "calendar_grid_card") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Bulan Sebelumnya",
                            onClick = { onShiftMonth(-1) },
                            modifier = Modifier.testTag("calendar_prev_month")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = monthTitle,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.testTag("calendar_month_title")
                            )
                        }
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Bulan Berikutnya",
                            onClick = { onShiftMonth(1) },
                            modifier = Modifier.testTag("calendar_next_month")
                        )
                    }

                    // Weekday Headers (Sen..Min)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { dayName ->
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Calendar cells
                    val cells: List<CalendarDaySummary?> = List(leadingEmptySlots) { null } + calendarDays
                    val weeks = cells.chunked(7)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        weeks.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val cell = week.getOrNull(col)
                                    if (cell == null) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        CalendarDayCell(
                                            day = cell,
                                            selected = cell.dateKey == selectedDateKey,
                                            onClick = { onSelectDate(cell.dateKey) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. SELECTED DATE DETAIL (Non-judgmental & clear)
        item(key = "selected_date_detail") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_selected_date_detail"),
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
                                text = selectedDetail.gregorianDate,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = selectedDetail.hijriDate,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LiquidGlassPill(text = "${selectedDetail.completionPercent}%")
                    }

                    if (!selectedDetail.hasAnyActivity) {
                        Text(
                            text = "Belum ada catatan ibadah pada tanggal ini. Setiap hari adalah kesempatan baru untuk memulai kebaikan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Salat Wajib: ${selectedDetail.wajibDoneCount}/5 • Sunah: ${selectedDetail.sunnahDoneCount}/${selectedDetail.sunnahTotalCount}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        if (selectedDetail.quranSummary.distinctAyahsRead > 0) {
                            Text(
                                text = "Tilawah: ${selectedDetail.quranSummary.distinctAyahsRead} ayat (${selectedDetail.quranSummary.distinctPagesRead} halaman)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (selectedDetail.tasbihCount > 0) {
                            Text(
                                text = "Tasbih & Dzikir: ${selectedDetail.tasbihCount} hitungan",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        val fastingEntry = selectedDetail.sunnahEntries.firstOrNull { it.itemType.isDateBasedFasting }
                        if (fastingEntry?.isCompleted == true) {
                            val noteText = if (fastingEntry.note.isNotBlank()) " (${fastingEntry.note})" else ""
                            Text(
                                text = "Puasa Sunah tercatat$noteText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        // Show completed items neatly
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            selectedDetail.checklist.filter { it.isCompleted }.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = item.itemType.title,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. WEEKLY & MONTHLY SUMMARIES + BREAKDOWN STATS
        item(key = "calendar_summaries") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Ringkasan Mingguan & Bulanan",
                        style = MaterialTheme.typography.titleMedium
                    )
                    PeriodMiniSummaryRow(
                        title = "7 Hari Terakhir",
                        subtitle = "${analytics.weeklyComparison.currentActivitiesCount} amalan tercatat (${analytics.weeklyComparison.currentCompletionPercent}%)"
                    )
                    PeriodMiniSummaryRow(
                        title = "Bulan $monthTitle",
                        subtitle = "$monthlyActiveDays hari aktif • $monthlyWajibTotal salat wajib • $monthlyTilawahTotal ayat tilawah • $monthlyDzikirTotal dzikir"
                    )
                    PeriodMiniSummaryRow(
                        title = "Statistik Target Tercapai",
                        subtitle = "${analytics.targetsAchievedCount} dari ${analytics.activeTargetsCount} target aktif periode berjalan"
                    )
                }
            }
        }

        item(key = "calendar_bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: CalendarDaySummary,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        selected -> MaterialTheme.colorScheme.primary
        day.intensityFraction >= 0.6f -> MaterialTheme.colorScheme.primaryContainer
        day.hasAnyActivity -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
    }
    val textColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        day.hasAnyActivity -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(
                width = if (selected) 1.5.dp else 0.7.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(2.dp)
            .testTag("calendar_day_${day.dateKey}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected || day.hasAnyActivity) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor
        )
        if (day.hasAnyActivity) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun PeriodMiniSummaryRow(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun WorshipAnalyticsTabContent(
    analytics: WorshipAnalyticsSummary,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tracker_analytics_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. REAL TOTALS OVERVIEW CARDS
        item(key = "analytics_totals_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnalyticsMetricCard(
                        title = "Total Aktivitas",
                        value = analytics.totalRecordedActivities.toString(),
                        subtitle = "catatan ibadah nyata",
                        tag = "analytics_total_activities",
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsMetricCard(
                        title = "Salat Wajib",
                        value = analytics.totalWajibCompleted.toString(),
                        subtitle = "waktu tercatat",
                        tag = "analytics_total_wajib",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnalyticsMetricCard(
                        title = "Tilawah Qur'an",
                        value = "${analytics.totalTilawahAyahs} ayat",
                        subtitle = "${analytics.totalTilawahPages} halaman dibaca",
                        tag = "analytics_total_tilawah",
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsMetricCard(
                        title = "Target Tercapai",
                        value = "${analytics.targetsAchievedCount}/${analytics.activeTargetsCount}",
                        subtitle = "${analytics.totalDzikirCount}x zikir tercatat",
                        tag = "analytics_targets_achieved",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (!analytics.hasAnyData) {
            item(key = "analytics_empty_state") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_empty_state")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BarChart,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Menunggu Catatan Pertama Anda",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Grafik mingguan, bulanan, dan perbandingan periode hanya menampilkan data asli dari database perangkat Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // 2. WEEKLY BAR CHART
            item(key = "analytics_weekly_chart") {
                AnalyticsBarChartCard(
                    title = "Progres Mingguan (7 Hari Terakhir)",
                    points = analytics.weeklyPoints,
                    chartTag = "analytics_weekly_canvas"
                )
            }

            // 3. MONTHLY BAR CHART (4 WEEKS)
            item(key = "analytics_monthly_chart") {
                AnalyticsBarChartCard(
                    title = "Progres Bulanan (Per Pekan)",
                    points = analytics.monthlyBucketPoints,
                    chartTag = "analytics_monthly_canvas"
                )
            }

            // 4. PERIOD COMPARISON
            item(key = "analytics_period_comparison") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Insights,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Perbandingan Antarperiode",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        ComparisonCardRow(analytics.weeklyComparison)
                        ComparisonCardRow(analytics.monthlyComparison)
                    }
                }
            }
        }

        item(key = "analytics_bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AnalyticsMetricCard(
    title: String,
    value: String,
    subtitle: String,
    tag: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag(tag)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnalyticsBarChartCard(
    title: String,
    points: List<AnalyticsChartPoint>,
    chartTag: String
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)

            val barColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            val maxItems = (points.maxOfOrNull { it.completedItems } ?: 1).coerceAtLeast(1)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .testTag(chartTag)
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.46f).coerceAtMost(36.dp.toPx())
                val maxHeight = size.height - 12.dp.toPx()

                points.forEachIndexed { idx, pt ->
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 6.dp.toPx()),
                        size = Size(barWidth, maxHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    if (pt.completedItems > 0) {
                        val ratio = pt.completedItems.toFloat() / maxItems.toFloat()
                        val barHeight = (maxHeight * ratio).coerceAtLeast(8.dp.toPx())
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, 6.dp.toPx() + (maxHeight - barHeight)),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEach { pt ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${pt.completedItems}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonCardRow(comp: PeriodComparisonSummary) {
    val deltaText = when {
        comp.deltaPercent > 0 -> "+${comp.deltaPercent}% dibanding ${comp.previousLabel.lowercase()}"
        comp.deltaPercent < 0 -> "${comp.deltaPercent}% dibanding ${comp.previousLabel.lowercase()}"
        else -> "Stabil dibanding ${comp.previousLabel.lowercase()}"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${comp.currentLabel} vs ${comp.previousLabel}",
                style = MaterialTheme.typography.titleSmall
            )
            LiquidGlassPill(text = deltaText)
        }
        Text(
            text = "${comp.currentLabel}: ${comp.currentActivitiesCount} amalan (${comp.currentCompletionPercent}%) • ${comp.previousLabel}: ${comp.previousActivitiesCount} amalan (${comp.previousCompletionPercent}%)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        GlassProgressBar(
            progress = (comp.currentCompletionPercent / 100f).coerceIn(0f, 1f),
            height = 7.dp
        )
    }
}
