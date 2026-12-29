package com.example.ui.screens.quran

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassDialog
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassInput
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.KhatamPlanStatus
import com.example.core.model.KhatamPlanType
import com.example.core.model.QuranMushafStructure
import kotlin.math.roundToInt

@Composable
fun KhatamPlanScreen(
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onBack: () -> Unit,
    viewModel: KhatamPlanViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    KhatamPlanContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onCreateOrUpdatePlan = viewModel::createOrUpdatePlan,
        onMarkTodayCompleted = viewModel::markTodayCompleted,
        onTogglePauseResume = viewModel::togglePauseResume,
        onUpdateCompletedPages = viewModel::updateCompletedPagesManual,
        onDeletePlan = viewModel::deletePlan,
        onOpenSurah = onOpenSurah
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KhatamPlanContent(
    uiState: KhatamPlanUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onCreateOrUpdatePlan: (KhatamPlanType, Int, Boolean) -> Unit,
    onMarkTodayCompleted: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onUpdateCompletedPages: (Int) -> Unit,
    onDeletePlan: () -> Unit,
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit
) {
    var selectedType by remember(uiState.activePlan?.planType) {
        mutableStateOf(uiState.activePlan?.planType ?: KhatamPlanType.KHATAM_30)
    }
    var customDaysInput by remember(uiState.activePlan?.totalDays) {
        mutableStateOf((uiState.activePlan?.totalDays ?: 45).toString())
    }
    var showEditPagesDialog by remember { mutableStateOf(false) }
    var manualPagesInput by remember(uiState.activePlan?.completedPages) {
        mutableStateOf((uiState.activePlan?.completedPages ?: 0).toString())
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showEditPagesDialog && uiState.activePlan != null) {
        GlassDialog(
            onDismissRequest = { showEditPagesDialog = false },
            title = "Atur Halaman Selesai (0–${uiState.activePlan.totalPages})",
            confirmButton = {
                GlassButton(
                    text = stringResource(R.string.quran_save),
                    onClick = {
                        val pages = manualPagesInput.toIntOrNull() ?: uiState.activePlan.completedPages
                        onUpdateCompletedPages(pages)
                        showEditPagesDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditPagesDialog = false }) {
                    Text(stringResource(R.string.quran_cancel))
                }
            }
        ) {
            GlassInput(
                value = manualPagesInput,
                onValueChange = { manualPagesInput = it.filter(Char::isDigit) },
                placeholder = "Jumlah halaman selesai (0–604)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        }
    }

    if (showDeleteConfirm) {
        GlassDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = "Hentikan & Hapus Rencana Khatam?",
            confirmButton = {
                GlassButton(
                    text = "Hapus Rencana",
                    style = GlassButtonStyle.DESTRUCTIVE,
                    onClick = {
                        onDeletePlan()
                        showDeleteConfirm = false
                    },
                    modifier = Modifier.testTag("confirm_delete_khatam_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.quran_cancel))
                }
            }
        ) {
            Text("Rencana khatam dan log harian target ini akan dihapus. Data tilawah di Daily Worship Tracker tetap terjaga.")
        }
    }

    LiquidGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("screen_khatam_plan"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        onClick = onBack,
                        modifier = Modifier.testTag("khatam_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.quran_khatam_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = QuranMushafStructure.MUSHAF_REFERENCE_LABEL,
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
                        .testTag("khatam_lazy_list"),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val activePlan = uiState.activePlan
                    if (activePlan != null) {
                        item(key = "khatam_active_progress") {
                            val percent = (activePlan.progressFraction * 100f).roundToInt()
                            LiquidGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("khatam_active_card"),
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = activePlan.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        LiquidGlassPill(text = activePlan.status.displayLabel)
                                    }

                                    GlassProgressBar(progress = activePlan.progressFraction, height = 10.dp)

                                    Text(
                                        text = "$percent% selesai • ${activePlan.completedPages}/${activePlan.totalPages} halaman • Sisa ${activePlan.remainingPages} halaman",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Target harian: ${activePlan.pagesPerDayTarget} halaman/hari (${activePlan.totalDays} hari)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (activePlan.status != KhatamPlanStatus.COMPLETED) {
                                            OutlinedButton(
                                                onClick = onTogglePauseResume,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("khatam_pause_resume_button")
                                            ) {
                                                Icon(
                                                    imageVector = if (activePlan.status == KhatamPlanStatus.ACTIVE) {
                                                        Icons.Outlined.PauseCircle
                                                    } else {
                                                        Icons.Outlined.PlayArrow
                                                    },
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.size(4.dp))
                                                Text(if (activePlan.status == KhatamPlanStatus.ACTIVE) "Jeda" else "Lanjutkan")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                manualPagesInput = activePlan.completedPages.toString()
                                                showEditPagesDialog = true
                                            },
                                            modifier = Modifier.testTag("khatam_edit_pages_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text("Atur Hal.")
                                        }
                                        OutlinedButton(
                                            onClick = { showDeleteConfirm = true },
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier.testTag("khatam_delete_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Hapus rencana khatam",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val rec = uiState.recommendation
                        if (rec != null && activePlan.status != KhatamPlanStatus.COMPLETED) {
                            item(key = "khatam_today_recommendation") {
                                LiquidGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("khatam_today_card")
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoStories,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Rekomendasi Bacaan Hari Ini",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                        Text(
                                            text = rec.rangeLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Porsi hari ini: ${rec.pagesTargetToday} halaman (Hal. ${rec.targetStartPage} s.d. ${rec.targetEndPage}).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onOpenSurah(rec.recommendedSurahNumber, 1) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("khatam_open_recommended_surah_button")
                                            ) {
                                                Text("Buka Surah")
                                            }
                                            Button(
                                                onClick = onMarkTodayCompleted,
                                                enabled = !rec.alreadyCompletedToday && activePlan.status == KhatamPlanStatus.ACTIVE && !uiState.isBusy,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("khatam_mark_today_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text(if (rec.alreadyCompletedToday) "Selesai Hari Ini" else "Tandai Selesai")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Worship Tracker Integration Card
                    val worshipDetail = uiState.todayTilawahSummary
                    if (worshipDetail != null) {
                        item(key = "khatam_worship_integration") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Sinkronisasi Daily Worship Tracker (Hari Ini)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Ayat dibaca tercatat hari ini: ${worshipDetail.quranSummary.distinctAyahsRead} ayat (${worshipDetail.quranSummary.distinctPagesRead} halaman).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // Create / Switch Target Plan Form
                    item(key = "khatam_plan_selector") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (activePlan == null) "Buat Rencana Khatam Baru" else "Ubah Target Rencana Khatam",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KhatamPlanType.entries.forEach { type ->
                                        FilterChip(
                                            selected = selectedType == type,
                                            onClick = {
                                                selectedType = type
                                                if (type != KhatamPlanType.CUSTOM) {
                                                    customDaysInput = type.defaultDays.toString()
                                                }
                                            },
                                            label = { Text(type.title) },
                                            modifier = Modifier.testTag("khatam_type_${type.key}")
                                        )
                                    }
                                }

                                Text(
                                    text = selectedType.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (selectedType == KhatamPlanType.CUSTOM) {
                                    GlassInput(
                                        value = customDaysInput,
                                        onValueChange = { customDaysInput = it.filter(Char::isDigit) },
                                        placeholder = "Jumlah hari target (7–365)",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.testTag("khatam_custom_days_input")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val days = customDaysInput.toIntOrNull() ?: selectedType.defaultDays
                                            onCreateOrUpdatePlan(selectedType, days, false)
                                        },
                                        enabled = !uiState.isBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("khatam_save_plan_button")
                                    ) {
                                        Text(if (activePlan == null) "Mulai Rencana Khatam" else "Perbarui Target")
                                    }
                                    if (activePlan != null) {
                                        OutlinedButton(
                                            onClick = {
                                                val days = customDaysInput.toIntOrNull() ?: selectedType.defaultDays
                                                onCreateOrUpdatePlan(selectedType, days, true)
                                            },
                                            enabled = !uiState.isBusy
                                        ) {
                                            Text("Mulai Ulang")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.dailyLogs.isNotEmpty()) {
                        item(key = "khatam_logs_header") {
                            Text(
                                text = "Riwayat Target Harian Khatam",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        items(
                            items = uiState.dailyLogs,
                            key = { "khatam_log_${it.dateKey}" }
                        ) { log ->
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = log.dateKey,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            text = log.recommendedRangeLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LiquidGlassPill(
                                        text = "${log.pagesCompletedToday} hal."
                                    )
                                }
                            }
                        }
                    }

                    item(key = "khatam_bottom_spacer") {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
