package com.example.ui.screens.progress

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.UnifiedWorshipProgress

@Composable
fun UnifiedProgressScreen(
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenHadithDetail: (bookKey: String, hadithNumber: String) -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenQuranTab: () -> Unit,
    onBack: () -> Unit,
    viewModel: UnifiedProgressViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val progress by viewModel.progress.collectAsStateWithLifecycle()

    UnifiedProgressContent(
        progress = progress,
        onOpenSurah = onOpenSurah,
        onOpenHadithDetail = onOpenHadithDetail,
        onOpenTasbih = onOpenTasbih,
        onOpenQuranTab = onOpenQuranTab,
        onBack = onBack
    )
}

@Composable
fun UnifiedProgressContent(
    progress: UnifiedWorshipProgress,
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenHadithDetail: (bookKey: String, hadithNumber: String) -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenQuranTab: () -> Unit,
    onBack: () -> Unit
) {
    val hasAnyData = progress.latestQuranHistory != null ||
        progress.latestHadithHistory != null ||
        progress.quranBookmarkCount > 0 ||
        progress.hadithBookmarkCount > 0 ||
        progress.doaBookmarkCount > 0 ||
        progress.worshipStats.hasAnyActivity

    LiquidGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("screen_unified_progress"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("progress_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (progress.userName.isNotBlank()) {
                                "Progres Ibadah ${progress.userName}"
                            } else {
                                "Progres Ibadah Terpadu"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Seluruh angka berasal dari aktivitas nyata Anda di perangkat ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("progress_lazy_list"),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!hasAnyData) {
                        item(key = "progress_empty") {
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("progress_empty_state")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.BarChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Belum Ada Catatan Aktivitas",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Baca Al-Qur'an, simpan bookmark hadis atau doa, atau mulai dzikir di Tasbih Digital untuk melihat progres nyata Anda di sini.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(onClick = onOpenQuranTab) {
                                            Text("Buka Al-Qur'an")
                                        }
                                        OutlinedButton(onClick = onOpenTasbih) {
                                            Text("Mulai Tasbih")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "progress_bookmarks") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BookmarkCountMiniCard(
                                    label = "Bookmark Qur'an",
                                    count = progress.quranBookmarkCount,
                                    tag = "progress_quran_bookmarks",
                                    modifier = Modifier.weight(1f)
                                )
                                BookmarkCountMiniCard(
                                    label = "Bookmark Hadis",
                                    count = progress.hadithBookmarkCount,
                                    tag = "progress_hadith_bookmarks",
                                    modifier = Modifier.weight(1f)
                                )
                                BookmarkCountMiniCard(
                                    label = "Bookmark Doa",
                                    count = progress.doaBookmarkCount,
                                    tag = "progress_doa_bookmarks",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item(key = "progress_last_reads") {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Terakhir Dibaca",
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    val quranHist = progress.latestQuranHistory
                                    if (quranHist != null) {
                                        LiquidGlassCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("progress_last_quran_card"),
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                                            contentPadding = PaddingValues(12.dp),
                                            onClick = { onOpenSurah(quranHist.surahNumber, quranHist.ayahNumber) }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Al-Qur'an: ${quranHist.surahNameLatin}",
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = "Ayat ${quranHist.ayahNumber} dari ${quranHist.versesCount}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                LiquidGlassPill(text = "Lanjutkan")
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Belum ada riwayat bacaan Al-Qur'an.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    val hadithHist = progress.latestHadithHistory
                                    if (hadithHist != null) {
                                        LiquidGlassCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("progress_last_hadith_card"),
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.48f),
                                            contentPadding = PaddingValues(12.dp),
                                            onClick = {
                                                onOpenHadithDetail(hadithHist.bookKey, hadithHist.hadithNumber)
                                            }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.AutoStories,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.tertiary
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = hadithHist.bookName,
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = "Hadis #${hadithHist.hadithNumber}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                LiquidGlassPill(text = "Buka")
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Belum ada riwayat bacaan hadis.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "progress_tasbih_dzikir") {
                            val stats = progress.worshipStats
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Dzikir & Tasbih Hari Ini",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        LiquidGlassPill(
                                            text = "${stats.todayTasbihCount} dzikir • ${stats.totalTasbihSessions} sesi"
                                        )
                                    }

                                    StatusCheckRow(
                                        label = "Dzikir Pagi",
                                        done = stats.morningDzikirDoneToday
                                    )
                                    StatusCheckRow(
                                        label = "Dzikir Petang",
                                        done = stats.eveningDzikirDoneToday
                                    )

                                    val barColor = MaterialTheme.colorScheme.primary
                                    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    val maxCount = (stats.last7DaysLogs.maxOfOrNull { it.tasbihTotalCount } ?: 1)
                                        .coerceAtLeast(1)

                                    Text(
                                        text = "Grafik Tasbih 7 Hari Terakhir",
                                        style = MaterialTheme.typography.labelLarge
                                    )

                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(120.dp)
                                            .testTag("progress_7day_chart")
                                    ) {
                                        val count = stats.last7DaysLogs.size.coerceAtLeast(1)
                                        val slotWidth = size.width / count
                                        val barWidth = (slotWidth * 0.48f).coerceAtMost(32.dp.toPx())
                                        val maxHeight = size.height - 12.dp.toPx()

                                        stats.last7DaysLogs.forEachIndexed { idx, log ->
                                            val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                                            drawRoundRect(
                                                color = trackColor,
                                                topLeft = Offset(x, 6.dp.toPx()),
                                                size = Size(barWidth, maxHeight),
                                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                            )
                                            if (log.tasbihTotalCount > 0) {
                                                val ratio = log.tasbihTotalCount.toFloat() / maxCount.toFloat()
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
                                        stats.last7DaysLogs.forEach { log ->
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = log.tasbihTotalCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = log.dateKey.takeLast(2),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "progress_bottom_spacer") {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkCountMiniCard(
    label: String,
    count: Int,
    tag: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag(tag)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusCheckRow(label: String, done: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (done) "Selesai" else "Belum selesai",
                style = MaterialTheme.typography.labelMedium,
                color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
