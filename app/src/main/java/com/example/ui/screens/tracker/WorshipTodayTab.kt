package com.example.ui.screens.tracker

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.DailyWorshipDetail
import com.example.core.model.PersonalTargetProgressRecord
import com.example.core.model.WorshipChecklistEntry
import com.example.core.model.WorshipItemType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorshipTodayTabContent(
    detail: DailyWorshipDetail,
    targets: List<PersonalTargetProgressRecord>,
    onToggleItem: (WorshipItemType, Boolean) -> Unit,
    onEditFastingNote: (WorshipChecklistEntry) -> Unit,
    onOpenQuranTab: () -> Unit,
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenTargetsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tracker_today_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. HERO DATE & DAILY PROGRESS SUMMARY
        item(key = "today_summary_hero") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tracker_today_summary_card"),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(
                            text = detail.hijriDate,
                            icon = Icons.Outlined.CalendarToday,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                        LiquidGlassPill(
                            text = "${detail.completionPercent}%",
                            icon = Icons.Outlined.TaskAlt,
                            modifier = Modifier.testTag("tracker_today_percent_pill")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = detail.gregorianDate,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${detail.totalDoneCount} dari ${detail.totalChecklistCount} amalan hari ini tercatat selesai",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f)
                        )
                    }

                    GlassProgressBar(progress = detail.completionFraction, height = 10.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryStatMiniBox(
                            label = "Salat Wajib",
                            value = "${detail.wajibDoneCount}/${detail.wajibTotalCount}",
                            modifier = Modifier.weight(1f),
                            tag = "tracker_wajib_count"
                        )
                        SummaryStatMiniBox(
                            label = "Ibadah Sunah",
                            value = "${detail.sunnahDoneCount}/${detail.sunnahTotalCount}",
                            modifier = Modifier.weight(1f),
                            tag = "tracker_sunnah_count"
                        )
                        SummaryStatMiniBox(
                            label = "Target",
                            value = "${detail.activeTargetsCompleted}/${detail.activeTargetsTotal}",
                            modifier = Modifier.weight(1f),
                            tag = "tracker_target_count"
                        )
                    }
                }
            }
        }

        // 2. AL-QUR'AN INTEGRATION SUMMARY CARD
        item(key = "quran_sync_card") {
            val q = detail.quranSummary
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tracker_quran_sync_card"),
                onClick = {
                    val sNum = q.lastSurahNumber
                    val aNum = q.lastAyahNumber ?: 1
                    if (sNum != null) onOpenSurah(sNum, aNum) else onOpenQuranTab()
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Sinkron Tilawah Al-Qur'an",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val desc = if (q.distinctAyahsRead > 0) {
                            val surahLabel = q.lastSurahName ?: "Surah ${q.lastSurahNumber ?: 1}"
                            val ayahLabel = q.lastAyahNumber ?: 1
                            val pageLabel = if (q.distinctPagesRead > 0) " • ${q.distinctPagesRead} hal" else ""
                            "$surahLabel : Ayat $ayahLabel • ${q.distinctAyahsRead} ayat hari ini$pageLabel"
                        } else if (q.lastSurahName != null && q.lastAyahNumber != null) {
                            "Terakhir dibaca: ${q.lastSurahName} ayat ${q.lastAyahNumber} (belum ada bacaan baru hari ini)"
                        } else {
                            "Baca Al-Qur'an agar progres ayat & target tilawah tersinkron otomatis"
                        }
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(text = if (q.lastSurahNumber != null) "Lanjut" else "Baca")
                }
            }
        }

        // 3. DAILY TARGETS MINI STRIP
        if (targets.isNotEmpty()) {
            item(key = "daily_targets_strip") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenTargetsTab
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Target Ibadah Aktif",
                                style = MaterialTheme.typography.titleSmall
                            )
                            LiquidGlassPill(text = "${targets.count { it.isCompleted }}/${targets.size} tercapai")
                        }
                        targets.take(3).forEach { record ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${record.target.title} (${record.target.period.displayName})",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${record.currentValue}/${record.target.targetValue} ${record.target.unit.displayLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                GlassProgressBar(progress = record.progressFraction, height = 6.dp)
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "daily_targets_empty_cta") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Belum Ada Target Pribadi",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Buat target tilawah, zikir, atau hafalan harian Anda",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        GlassButton(
                            text = "Buat Target",
                            onClick = onOpenTargetsTab,
                            style = GlassButtonStyle.TONAL,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("tracker_quick_create_target")
                        )
                    }
                }
            }
        }

        // 4. CHECKLIST IBADAH WAJIB (VISUALLY DISTINCT PRIMARY GROUP)
        item(key = "section_wajib_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TaskAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Salat Wajib (5 Waktu)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                LiquidGlassPill(
                    text = "Wajib • ${detail.wajibDoneCount}/5",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        items(detail.wajibEntries, key = { it.itemType.id }) { entry ->
            WorshipChecklistRowCard(
                entry = entry,
                isWajib = true,
                onToggle = { nextChecked -> onToggleItem(entry.itemType, nextChecked) },
                onFastingNoteClick = null
            )
        }

        // 5. CHECKLIST IBADAH SUNAH & AMALAN HARIAN (VISUALLY DISTINCT SECONDARY/TERTIARY GROUP)
        item(key = "section_sunnah_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = "Ibadah Sunah & Amalan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                LiquidGlassPill(
                    text = "Sunah • ${detail.sunnahDoneCount}/${detail.sunnahTotalCount}",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }

        items(detail.sunnahEntries, key = { it.itemType.id }) { entry ->
            WorshipChecklistRowCard(
                entry = entry,
                isWajib = false,
                onToggle = { nextChecked ->
                    if (entry.itemType.isDateBasedFasting && nextChecked) {
                        onEditFastingNote(entry)
                    } else {
                        onToggleItem(entry.itemType, nextChecked)
                    }
                },
                onFastingNoteClick = if (entry.itemType.isDateBasedFasting) {
                    { onEditFastingNote(entry) }
                } else {
                    null
                }
            )
        }

        // 6. RIWAYAT AKTIVITAS TERBARU
        item(key = "recent_activity_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Riwayat Aktivitas Terbaru",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        if (detail.recentActivities.isEmpty()) {
            item(key = "recent_activity_empty") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Belum ada aktivitas yang ditandai hari ini. Ketuk item ibadah di atas setelah Anda melaksanakannya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(detail.recentActivities.take(10), key = { it.id }) { item ->
                val timeLabel = if (item.timestamp > 0L) {
                    SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID"))
                        .format(Date(item.timestamp))
                } else {
                    ""
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(
                        text = if (timeLabel.isNotBlank()) "${item.categoryLabel} • $timeLabel" else item.categoryLabel
                    )
                }
            }
        }

        item(key = "today_bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WorshipChecklistRowCard(
    entry: WorshipChecklistEntry,
    isWajib: Boolean,
    onToggle: (Boolean) -> Unit,
    onFastingNoteClick: (() -> Unit)?
) {
    val reduceMotion = LocalReduceMotion.current
    val activeBg = if (isWajib) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.52f)
    }
    val inactiveBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.68f)

    val containerColor by animateColorAsState(
        targetValue = if (entry.isCompleted) activeBg else inactiveBg,
        animationSpec = if (reduceMotion) snap() else tween(220),
        label = "checklistBg"
    )
    val accentColor = if (isWajib) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    val borderColor = if (entry.isCompleted) {
        accentColor.copy(alpha = 0.55f)
    } else if (isWajib) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
    }

    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(containerColor)
            .border(width = if (isWajib) 1.2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = { onToggle(!entry.isCompleted) }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("checklist_item_${entry.itemType.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    if (entry.isCompleted) accentColor.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (entry.isCompleted) {
                    Icons.Filled.CheckCircle
                } else if (entry.itemType.isDateBasedFasting) {
                    Icons.Outlined.RestaurantMenu
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = if (entry.isCompleted) {
                    "${entry.itemType.title} selesai"
                } else {
                    "${entry.itemType.title} belum selesai"
                },
                tint = if (entry.isCompleted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.itemType.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isWajib) {
                    Text(
                        text = "WAJIB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            val subtitleText = when {
                entry.itemType.isDateBasedFasting && entry.isCompleted && entry.note.isNotBlank() ->
                    "Tercatat pada ${entry.dateKey} • ${entry.note}"
                entry.itemType.isDateBasedFasting && entry.isCompleted ->
                    "Puasa sunah tercatat untuk tanggal ${entry.dateKey}"
                else -> entry.itemType.subtitle
            }

            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (onFastingNoteClick != null && entry.isCompleted) {
            LiquidGlassPill(
                text = "Ubah",
                icon = Icons.Outlined.AutoAwesome,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onFastingNoteClick)
            )
        } else {
            LiquidGlassPill(
                text = if (entry.isCompleted) "Selesai" else "Tandai",
                containerColor = if (entry.isCompleted) {
                    accentColor.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                },
                contentColor = if (entry.isCompleted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SummaryStatMiniBox(
    label: String,
    value: String,
    tag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag(tag)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
