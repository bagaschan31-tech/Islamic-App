package com.example.ui.screens.tracker

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassDialog
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassInput
import com.example.core.designsystem.GlassTab
import com.example.core.designsystem.GlassTabRow
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.PersonalWorshipTarget
import com.example.core.model.TargetLinkedSource
import com.example.core.model.TargetPeriod
import com.example.core.model.TargetUnit
import com.example.core.model.WorshipChecklistEntry
import com.example.core.model.WorshipItemType

enum class WorshipTrackerTab(val label: String, val tag: String) {
    TODAY("Hari Ini", "tracker_tab_today"),
    TARGETS("Target", "tracker_tab_targets"),
    CALENDAR("Kalender", "tracker_tab_calendar"),
    ANALYTICS("Analitik", "tracker_tab_analytics")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorshipTrackerScreen(
    onOpenQuranTab: () -> Unit,
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorshipTrackerViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        viewModel.refreshTodayIfNeeded()
    }

    val todayKey by viewModel.todayDateKey.collectAsStateWithLifecycle()
    val todayDetail by viewModel.todayDetail.collectAsStateWithLifecycle()
    val personalTargets by viewModel.personalTargets.collectAsStateWithLifecycle()
    val calendarMonthYear by viewModel.calendarMonthYear.collectAsStateWithLifecycle()
    val calendarDays by viewModel.calendarDays.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedCalendarDateKey.collectAsStateWithLifecycle()
    val selectedCalendarDetail by viewModel.selectedCalendarDetail.collectAsStateWithLifecycle()
    val analytics by viewModel.analyticsSummary.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(WorshipTrackerTab.TODAY) }
    var fastingDialogEntry by remember { mutableStateOf<WorshipChecklistEntry?>(null) }
    var showTargetEditor by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<PersonalWorshipTarget?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<PersonalWorshipTarget?>(null) }
    val reduceMotion = LocalReduceMotion.current

    if (fastingDialogEntry != null) {
        val entry = fastingDialogEntry!!
        var fastingNote by remember(entry) {
            mutableStateOf(entry.note.ifBlank { "Senin–Kamis" })
        }
        val presets = listOf("Senin–Kamis", "Ayyamul Bidh", "Puasa Daud", "Puasa Syawal", "Lainnya")

        GlassDialog(
            onDismissRequest = { fastingDialogEntry = null },
            title = "Catat Puasa Sunah (${entry.dateKey})",
            confirmButton = {
                GlassButton(
                    text = "Simpan",
                    onClick = {
                        viewModel.toggleChecklistItem(
                            dateKey = entry.dateKey,
                            itemType = WorshipItemType.PUASA_SUNAH,
                            completed = true,
                            note = fastingNote
                        )
                        fastingDialogEntry = null
                    },
                    modifier = Modifier.testTag("fasting_dialog_save")
                )
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (entry.isCompleted) {
                        TextButton(
                            onClick = {
                                viewModel.toggleChecklistItem(
                                    dateKey = entry.dateKey,
                                    itemType = WorshipItemType.PUASA_SUNAH,
                                    completed = false
                                )
                                fastingDialogEntry = null
                            }
                        ) {
                            Text("Batalkan", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { fastingDialogEntry = null }) {
                        Text("Tutup")
                    }
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Puasa sunah dicatat per tanggal (${entry.dateKey}). Pilih jenis atau tulis catatan singkat:",
                    style = MaterialTheme.typography.bodySmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = fastingNote.equals(preset, ignoreCase = true),
                            onClick = { fastingNote = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                GlassInput(
                    value = fastingNote,
                    onValueChange = { fastingNote = it },
                    label = "Catatan Puasa",
                    placeholder = "Misal: Puasa Senin"
                )
            }
        }
    }

    if (showTargetEditor) {
        TargetEditorDialog(
            initialTarget = editingTarget,
            onDismiss = {
                showTargetEditor = false
                editingTarget = null
            },
            onSave = { title, desc, period, unit, targetValue, linkedSource ->
                val existing = editingTarget
                if (existing == null) {
                    viewModel.createPersonalTarget(title, desc, period, unit, targetValue, linkedSource)
                } else {
                    viewModel.updatePersonalTarget(
                        existing.copy(
                            title = title,
                            description = desc,
                            period = period,
                            unit = unit,
                            targetValue = targetValue,
                            linkedSource = linkedSource
                        )
                    )
                }
                showTargetEditor = false
                editingTarget = null
            }
        )
    }

    if (deleteConfirmTarget != null) {
        val target = deleteConfirmTarget!!
        GlassDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            title = "Hapus Target?",
            confirmButton = {
                GlassButton(
                    text = "Hapus",
                    style = GlassButtonStyle.DESTRUCTIVE,
                    onClick = {
                        viewModel.deletePersonalTarget(target.id)
                        deleteConfirmTarget = null
                    },
                    modifier = Modifier.testTag("target_delete_confirm")
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTarget = null }) {
                    Text("Batal")
                }
            }
        ) {
            Text("Target \"${target.title}\" dan catatan progresnya akan dihapus.")
        }
    }

    LiquidGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("screen_worship_tracker"),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            onClick = onBack,
                            modifier = Modifier.testTag("tracker_back_button")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Worship Tracker",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Pantau ibadah harian, target pribadi & kalender",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 4-Section Navigation Tabs
                    GlassTabRow(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                    ) {
                        WorshipTrackerTab.entries.forEach { tab ->
                            GlassTab(
                                label = tab.label,
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tab.tag)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val dur = if (reduceMotion) 0 else 200
                            fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                        },
                        label = "trackerTabTransition",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            WorshipTrackerTab.TODAY -> {
                                WorshipTodayTabContent(
                                    detail = todayDetail,
                                    targets = personalTargets,
                                    onToggleItem = { itemType, completed ->
                                        viewModel.toggleChecklistItem(
                                            dateKey = todayKey,
                                            itemType = itemType,
                                            completed = completed
                                        )
                                    },
                                    onEditFastingNote = { entry -> fastingDialogEntry = entry },
                                    onOpenQuranTab = onOpenQuranTab,
                                    onOpenSurah = onOpenSurah,
                                    onOpenTargetsTab = { selectedTab = WorshipTrackerTab.TARGETS }
                                )
                            }

                            WorshipTrackerTab.TARGETS -> {
                                WorshipTargetsTabContent(
                                    targets = personalTargets,
                                    onCreateClick = {
                                        editingTarget = null
                                        showTargetEditor = true
                                    },
                                    onCreateFromTemplate = { tmpl ->
                                        viewModel.createPersonalTarget(
                                            title = tmpl.title,
                                            description = tmpl.description,
                                            period = tmpl.period,
                                            unit = tmpl.unit,
                                            targetValue = tmpl.targetValue,
                                            linkedSource = tmpl.linkedSource
                                        )
                                    },
                                    onEditTarget = { target ->
                                        editingTarget = target
                                        showTargetEditor = true
                                    },
                                    onDeleteTarget = { target ->
                                        deleteConfirmTarget = target
                                    },
                                    onAdjustProgress = { target, delta ->
                                        viewModel.adjustTargetProgress(target, delta)
                                    }
                                )
                            }

                            WorshipTrackerTab.CALENDAR -> {
                                WorshipCalendarTabContent(
                                    year = calendarMonthYear.first,
                                    monthOneBased = calendarMonthYear.second,
                                    calendarDays = calendarDays,
                                    selectedDateKey = selectedDateKey,
                                    selectedDetail = selectedCalendarDetail,
                                    analytics = analytics,
                                    onShiftMonth = viewModel::shiftCalendarMonth,
                                    onSelectDate = viewModel::selectCalendarDate
                                )
                            }

                            WorshipTrackerTab.ANALYTICS -> {
                                WorshipAnalyticsTabContent(analytics = analytics)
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
private fun TargetEditorDialog(
    initialTarget: PersonalWorshipTarget?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        period: TargetPeriod,
        unit: TargetUnit,
        targetValue: Int,
        linkedSource: TargetLinkedSource
    ) -> Unit
) {
    var title by remember(initialTarget) { mutableStateOf(initialTarget?.title.orEmpty()) }
    var description by remember(initialTarget) { mutableStateOf(initialTarget?.description.orEmpty()) }
    var period by remember(initialTarget) { mutableStateOf(initialTarget?.period ?: TargetPeriod.DAILY) }
    var unit by remember(initialTarget) { mutableStateOf(initialTarget?.unit ?: TargetUnit.PAGES) }
    var targetValueText by remember(initialTarget) {
        mutableStateOf((initialTarget?.targetValue ?: 2).toString())
    }
    var linkedSource by remember(initialTarget) {
        mutableStateOf(initialTarget?.linkedSource ?: TargetLinkedSource.MANUAL)
    }

    val parsedValue = targetValueText.toIntOrNull()
    val isValid = title.trim().isNotEmpty() && parsedValue != null && parsedValue in 1..100_000

    GlassDialog(
        onDismissRequest = onDismiss,
        title = if (initialTarget == null) "Tambah Target Ibadah" else "Edit Target Ibadah",
        confirmButton = {
            GlassButton(
                text = "Simpan",
                enabled = isValid,
                onClick = {
                    onSave(
                        title.trim(),
                        description.trim(),
                        period,
                        unit,
                        parsedValue ?: 1,
                        linkedSource
                    )
                },
                modifier = Modifier.testTag("target_editor_save")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassInput(
                value = title,
                onValueChange = { title = it },
                label = "Nama Target",
                placeholder = "Misal: Baca Al-Qur'an 2 halaman",
                isError = title.isNotEmpty() && title.trim().isEmpty(),
                modifier = Modifier.testTag("target_editor_title_input")
            )

            GlassInput(
                value = targetValueText,
                onValueChange = { raw ->
                    targetValueText = raw.filter { it.isDigit() }.take(6)
                },
                label = "Jumlah Target",
                placeholder = "2",
                isError = parsedValue == null || parsedValue !in 1..100_000,
                supportingText = if (parsedValue == null || parsedValue <= 0) "Masukkan angka minimal 1" else null,
                modifier = Modifier.testTag("target_editor_value_input")
            )

            GlassInput(
                value = description,
                onValueChange = { description = it },
                label = "Catatan (Opsional)",
                placeholder = "Waktu atau niat target",
                singleLine = false,
                maxLines = 2
            )

            Text("Periode Reset", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TargetPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.displayName) },
                        modifier = Modifier.testTag("target_editor_period_${p.name.lowercase()}")
                    )
                }
            }

            Text("Satuan", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TargetUnit.entries.forEach { u ->
                    FilterChip(
                        selected = unit == u,
                        onClick = { unit = u },
                        label = { Text(u.displayLabel) }
                    )
                }
            }

            Text("Sumber Pelacakan", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TargetLinkedSource.entries.forEach { src ->
                    FilterChip(
                        selected = linkedSource == src,
                        onClick = { linkedSource = src },
                        label = { Text(src.displayName) }
                    )
                }
            }
        }
    }
}
