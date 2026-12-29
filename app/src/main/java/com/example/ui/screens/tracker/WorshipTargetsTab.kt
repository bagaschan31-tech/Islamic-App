package com.example.ui.screens.tracker

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.GlassTab
import com.example.core.designsystem.GlassTabRow
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.PersonalTargetProgressRecord
import com.example.core.model.PersonalWorshipTarget
import com.example.core.model.TargetLinkedSource
import com.example.core.model.TargetPeriod
import com.example.core.model.TargetUnit

data class TargetPresetTemplate(
    val title: String,
    val description: String,
    val period: TargetPeriod,
    val unit: TargetUnit,
    val targetValue: Int,
    val linkedSource: TargetLinkedSource
)

val recommendedTargetTemplates = listOf(
    TargetPresetTemplate(
        title = "Baca Al-Qur'an 2 Halaman",
        description = "Sinkron otomatis dengan halaman Al-Qur'an yang dibaca hari ini",
        period = TargetPeriod.DAILY,
        unit = TargetUnit.PAGES,
        targetValue = 2,
        linkedSource = TargetLinkedSource.QURAN_PAGES
    ),
    TargetPresetTemplate(
        title = "Baca Al-Qur'an 1 Juz",
        description = "Target tilawah 1 juz (20 halaman) per hari atau per pekan",
        period = TargetPeriod.DAILY,
        unit = TargetUnit.JUZ,
        targetValue = 1,
        linkedSource = TargetLinkedSource.QURAN_JUZ
    ),
    TargetPresetTemplate(
        title = "Zikir 100 Kali",
        description = "Tersinkron otomatis dengan hitungan Tasbih Digital harian",
        period = TargetPeriod.DAILY,
        unit = TargetUnit.TIMES,
        targetValue = 100,
        linkedSource = TargetLinkedSource.DZIKIR_COUNT
    ),
    TargetPresetTemplate(
        title = "Menghafal 5 Ayat",
        description = "Target hafalan harian mandiri",
        period = TargetPeriod.DAILY,
        unit = TargetUnit.AYAHS,
        targetValue = 5,
        linkedSource = TargetLinkedSource.MANUAL
    ),
    TargetPresetTemplate(
        title = "Khatam 14 Halaman Mingguan",
        description = "Konsisten minimal 2 halaman setiap hari dalam sepekan",
        period = TargetPeriod.WEEKLY,
        unit = TargetUnit.PAGES,
        targetValue = 14,
        linkedSource = TargetLinkedSource.QURAN_PAGES
    ),
    TargetPresetTemplate(
        title = "Puasa Sunah Bulanan",
        description = "Target puasa sunah minimal 4 hari setiap bulan",
        period = TargetPeriod.MONTHLY,
        unit = TargetUnit.DAYS,
        targetValue = 4,
        linkedSource = TargetLinkedSource.MANUAL
    )
)

private enum class TargetPeriodFilter(val label: String, val period: TargetPeriod?) {
    ALL("Semua", null),
    DAILY("Harian", TargetPeriod.DAILY),
    WEEKLY("Mingguan", TargetPeriod.WEEKLY),
    MONTHLY("Bulanan", TargetPeriod.MONTHLY)
}

@Composable
fun WorshipTargetsTabContent(
    targets: List<PersonalTargetProgressRecord>,
    onCreateClick: () -> Unit,
    onCreateFromTemplate: (TargetPresetTemplate) -> Unit,
    onEditTarget: (PersonalWorshipTarget) -> Unit,
    onDeleteTarget: (PersonalWorshipTarget) -> Unit,
    onAdjustProgress: (PersonalWorshipTarget, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(TargetPeriodFilter.ALL) }
    val filteredTargets = remember(targets, selectedFilter) {
        val period = selectedFilter.period
        if (period == null) targets else targets.filter { it.target.period == period }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tracker_targets_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "targets_header_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Target Ibadah Personal",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Reset otomatis sesuai periode harian, mingguan, dan bulanan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        LiquidGlassPill(text = "${targets.count { it.isCompleted }}/${targets.size}")
                    }

                    GlassButton(
                        text = "Tambah Target Baru",
                        icon = Icons.Outlined.Add,
                        onClick = onCreateClick,
                        style = GlassButtonStyle.PRIMARY,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("targets_add_button")
                    )
                }
            }
        }

        // Period Filter
        item(key = "targets_period_filter") {
            GlassTabRow {
                TargetPeriodFilter.entries.forEach { filter ->
                    GlassTab(
                        label = filter.label,
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("targets_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Quick Templates
        item(key = "targets_templates") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Inspirasi Target Cepat",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recommendedTargetTemplates, key = { it.title }) { template ->
                        GlassCard(
                            contentPadding = PaddingValues(12.dp),
                            onClick = { onCreateFromTemplate(template) },
                            modifier = Modifier
                                .fillParentMaxWidth(0.74f)
                                .testTag("target_template_${template.title.lowercase().replace(" ", "_")}")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = template.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = template.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                                LiquidGlassPill(
                                    text = "+ Pakai (${template.period.displayName})"
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredTargets.isEmpty()) {
            item(key = "targets_empty") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("targets_empty_state")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Belum ada target pada periode ini",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Ketuk \"Tambah Target Baru\" atau pilih salah satu template cepat di atas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredTargets, key = { it.target.id }) { record ->
                PersonalTargetCard(
                    record = record,
                    onEdit = { onEditTarget(record.target) },
                    onDelete = { onDeleteTarget(record.target) },
                    onAdjust = { delta -> onAdjustProgress(record.target, delta) }
                )
            }
        }

        item(key = "targets_bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PersonalTargetCard(
    record: PersonalTargetProgressRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAdjust: (Int) -> Unit
) {
    val target = record.target
    val isAutoSynced = target.linkedSource != TargetLinkedSource.MANUAL

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("personal_target_card_${target.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(
                            text = target.period.displayName,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (isAutoSynced) {
                            LiquidGlassPill(
                                text = target.linkedSource.displayName,
                                icon = Icons.Outlined.Sync,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (record.isCompleted) {
                            LiquidGlassPill(
                                text = "Tercapai",
                                icon = Icons.Outlined.CheckCircle
                            )
                        }
                    }

                    Text(
                        text = target.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (target.description.isNotBlank()) {
                        Text(
                            text = target.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassIconButton(
                        icon = Icons.Outlined.Edit,
                        contentDescription = "Edit Target",
                        onClick = onEdit,
                        modifier = Modifier.testTag("target_edit_${target.id}")
                    )
                    GlassIconButton(
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus Target",
                        onClick = onDelete,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("target_delete_${target.id}")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${record.currentValue} / ${target.targetValue} ${target.unit.displayLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${record.progressPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassProgressBar(progress = record.progressFraction, height = 9.dp)
            }

            if (isAutoSynced) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Progres diperbarui otomatis dari aktivitas ${target.linkedSource.displayName.lowercase()} (Periode: ${record.periodKey}).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = Icons.Outlined.Remove,
                        contentDescription = "Kurangi Progres",
                        enabled = record.currentValue > 0,
                        onClick = { onAdjust(-1) },
                        modifier = Modifier.testTag("target_dec_${target.id}")
                    )
                    GlassButton(
                        text = "+1 ${target.unit.displayLabel}",
                        onClick = { onAdjust(1) },
                        style = GlassButtonStyle.TONAL,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("target_inc1_${target.id}")
                    )
                    if (target.targetValue >= 5) {
                        GlassButton(
                            text = "+5",
                            onClick = { onAdjust(5) },
                            style = GlassButtonStyle.SECONDARY,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("target_inc5_${target.id}")
                        )
                    }
                }
            }
        }
    }
}
