package com.example.ui.screens.quran

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.AmiriFontFamily
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassDialog
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassInput
import com.example.core.designsystem.GlassSearchBar
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.ArabicHideLevel
import com.example.core.model.AudioPlayerState
import com.example.core.model.AyahItem
import com.example.core.model.MemorizationProgressItem
import com.example.core.model.MemorizationStatus
import com.example.core.model.ReciterOption
import com.example.core.model.SurahInfo

@Composable
fun MemorizationScreen(
    onBack: () -> Unit,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit = { _, _ -> },
    viewModel: MemorizationViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allSurahs by viewModel.allSurahs.collectAsStateWithLifecycle()
    val savedItems by viewModel.savedMemorizationItems.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    MemorizationContent(
        uiState = uiState,
        allSurahs = allSurahs,
        savedItems = savedItems,
        arabicFontSizeSp = settings.arabicFontSizeSp,
        audioState = audioState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSelectSurah = { viewModel.selectSurah(it) },
        onUpdateRange = viewModel::updateAyahRange,
        onSetHideLevel = viewModel::setHideLevel,
        onSetHideTranslation = viewModel::setHideTranslation,
        onToggleRevealAyah = viewModel::toggleRevealAyah,
        onSetStatus = viewModel::setSelectedStatus,
        onNotesChange = viewModel::updateNotesInput,
        onSaveProgress = viewModel::saveCurrentProgress,
        onLoadSavedItem = viewModel::loadSavedRange,
        onCycleSavedStatus = viewModel::cycleSavedItemStatus,
        onDeleteSavedItem = viewModel::deleteSavedItem,
        onPlayRangeLoop = viewModel::playRangeLoop,
        onLoopSingleAyah = viewModel::loopSingleAyah,
        onRetryLoad = { viewModel.selectSurah(uiState.selectedSurahNumber) },
        onOpenReader = onOpenReader,
        onToggleAudioPlayPause = viewModel::toggleAudioPlayPause,
        onPreviousAyah = viewModel::previousAyah,
        onNextAyah = viewModel::nextAyah,
        onNextSurahAudio = viewModel::nextSurahAudio,
        onCycleRepeatMode = viewModel::cycleRepeatMode,
        onCyclePlaybackSpeed = viewModel::cyclePlaybackSpeed,
        onSelectReciter = viewModel::setReciter,
        onSeekAudioTo = viewModel::seekAudioTo,
        onStopAudio = viewModel::stopAudio
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemorizationContent(
    uiState: MemorizationUiState,
    allSurahs: List<SurahInfo>,
    savedItems: List<MemorizationProgressItem>,
    arabicFontSizeSp: Float,
    audioState: AudioPlayerState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSelectSurah: (Int) -> Unit,
    onUpdateRange: (Int, Int) -> Unit,
    onSetHideLevel: (ArabicHideLevel) -> Unit,
    onSetHideTranslation: (Boolean) -> Unit,
    onToggleRevealAyah: (Int) -> Unit,
    onSetStatus: (MemorizationStatus) -> Unit,
    onNotesChange: (String) -> Unit,
    onSaveProgress: () -> Unit,
    onLoadSavedItem: (MemorizationProgressItem) -> Unit,
    onCycleSavedStatus: (MemorizationProgressItem) -> Unit,
    onDeleteSavedItem: (String) -> Unit,
    onPlayRangeLoop: () -> Unit,
    onLoopSingleAyah: (Int) -> Unit,
    onRetryLoad: () -> Unit,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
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
    var showSurahPicker by remember { mutableStateOf(false) }
    var surahFilterQuery by remember { mutableStateOf("") }
    var startInput by remember(uiState.startAyah, uiState.selectedSurahNumber) {
        mutableStateOf(uiState.startAyah.toString())
    }
    var endInput by remember(uiState.endAyah, uiState.selectedSurahNumber) {
        mutableStateOf(uiState.endAyah.toString())
    }

    if (showSurahPicker) {
        GlassDialog(
            onDismissRequest = { showSurahPicker = false },
            title = "Pilih Surah Hafalan",
            confirmButton = {
                TextButton(onClick = { showSurahPicker = false }) {
                    Text(stringResource(R.string.quran_cancel))
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassSearchBar(
                    query = surahFilterQuery,
                    onQueryChange = { surahFilterQuery = it },
                    placeholder = "Cari nama / nomor surah…"
                )
                val filtered = remember(allSurahs, surahFilterQuery) {
                    val q = surahFilterQuery.trim().lowercase()
                    if (q.isEmpty()) allSurahs
                    else allSurahs.filter {
                        it.number.toString() == q ||
                            it.nameLatin.lowercase().contains(q) ||
                            it.nameMeaning.lowercase().contains(q)
                    }
                }
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(filtered, key = { it.number }) { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectSurah(s.number)
                                    showSurahPicker = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${s.number}. ${s.nameLatin}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${s.versesCount} Ayat",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    LiquidGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("screen_memorization"),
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
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            onClick = onBack,
                            modifier = Modifier.testTag("memorization_back_button")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.quran_memorization_title),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Latihan rentang ayat, penyembunyian teks bertahap & loop murottal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("memorization_lazy_list"),
                        contentPadding = PaddingValues(
                            start = 18.dp,
                            end = 18.dp,
                            top = 8.dp,
                            bottom = if (audioState.isActive) 172.dp else 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "memorization_setup_card") {
                            val surah = uiState.selectedSurah
                            val maxAyah = uiState.allAyahsInSurah.size.coerceAtLeast(surah?.versesCount ?: 1)

                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = surah?.let { "${it.number}. ${it.nameLatin}" }
                                                    ?: "Surah ${uiState.selectedSurahNumber}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = "Rentang aktif: Ayat ${uiState.startAyah}–${uiState.endAyah} (dari $maxAyah ayat)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { showSurahPicker = true },
                                            modifier = Modifier.testTag("memorization_pick_surah_button")
                                        ) {
                                            Text("Ganti Surah")
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GlassInput(
                                            value = startInput,
                                            onValueChange = { startInput = it.filter(Char::isDigit) },
                                            placeholder = "Mulai ayat",
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        GlassInput(
                                            value = endInput,
                                            onValueChange = { endInput = it.filter(Char::isDigit) },
                                            placeholder = "Akhir ayat",
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        FilledTonalButton(
                                            onClick = {
                                                val s = (startInput.toIntOrNull() ?: 1).coerceIn(1, maxAyah)
                                                val e = (endInput.toIntOrNull() ?: s).coerceIn(s, maxAyah)
                                                onUpdateRange(s, e)
                                            },
                                            modifier = Modifier.testTag("memorization_apply_range_button")
                                        ) {
                                            Text("Terapkan")
                                        }
                                    }

                                    // Progressive Arabic Hiding controls
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Tingkat Uji Hafalan (Sembunyikan Teks Arab)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ArabicHideLevel.entries.forEach { level ->
                                                FilterChip(
                                                    selected = uiState.hideLevel == level,
                                                    onClick = { onSetHideLevel(level) },
                                                    label = { Text(level.label) },
                                                    modifier = Modifier.testTag("memorization_hide_${level.key}")
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sembunyikan terjemahan Indonesia",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = uiState.hideTranslation,
                                            onCheckedChange = onSetHideTranslation
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onPlayRangeLoop,
                                            enabled = uiState.activeRangeAyahs.isNotEmpty(),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("memorization_loop_range_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Loop,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Putar & Ulang Rentang")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onOpenReader(uiState.selectedSurahNumber, uiState.startAyah)
                                            }
                                        ) {
                                            Text("Buka Reader")
                                        }
                                    }
                                }
                            }
                        }

                        // Memorization Progress & Notes Card
                        item(key = "memorization_status_notes_card") {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Status & Catatan Hafalan Rentang ${uiState.startAyah}–${uiState.endAyah}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MemorizationStatus.entries.forEach { status ->
                                            FilterChip(
                                                selected = uiState.selectedStatus == status,
                                                onClick = { onSetStatus(status) },
                                                label = { Text(status.displayLabel) },
                                                modifier = Modifier.testTag("memorization_status_${status.key}")
                                            )
                                        }
                                    }
                                    GlassInput(
                                        value = uiState.notesInput,
                                        onValueChange = onNotesChange,
                                        placeholder = "Catatan pribadi (contoh: ayat mutasyabihat / tajwid yang perlu diperhatikan)…",
                                        singleLine = false,
                                        maxLines = 3,
                                        modifier = Modifier.testTag("memorization_notes_input")
                                    )
                                    Button(
                                        onClick = onSaveProgress,
                                        enabled = uiState.selectedSurah != null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("memorization_save_progress_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkAdded,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Simpan Progres Hafalan")
                                    }
                                }
                            }
                        }

                        // Active Ayah Drill Cards
                        when {
                            uiState.isLoading -> {
                                item(key = "memorization_loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }

                            uiState.errorMessage != null -> {
                                item(key = "memorization_error") {
                                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(uiState.errorMessage, color = MaterialTheme.colorScheme.error)
                                            Button(onClick = onRetryLoad) {
                                                Icon(Icons.Outlined.Refresh, contentDescription = null)
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text(stringResource(R.string.quran_retry))
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                items(
                                    items = uiState.activeRangeAyahs,
                                    key = { "memo_ayah_${it.surahNumber}_${it.ayahNumber}" }
                                ) { ayah ->
                                    val isRevealed = ayah.ayahNumber in uiState.revealedAyahNumbers ||
                                        uiState.hideLevel == ArabicHideLevel.SHOW_ALL
                                    val displayArabic = if (isRevealed) {
                                        ayah.arabicText
                                    } else {
                                        maskArabicTextForMemorization(ayah.arabicText, uiState.hideLevel)
                                    }

                                    MemorizationAyahCard(
                                        ayah = ayah,
                                        displayArabic = displayArabic,
                                        arabicFontSizeSp = arabicFontSizeSp,
                                        isRevealed = isRevealed,
                                        canPeek = uiState.hideLevel != ArabicHideLevel.SHOW_ALL,
                                        showTranslation = !uiState.hideTranslation || isRevealed && !uiState.hideTranslation,
                                        onTogglePeek = { onToggleRevealAyah(ayah.ayahNumber) },
                                        onLoopSingle = { onLoopSingleAyah(ayah.ayahNumber) }
                                    )
                                }
                            }
                        }

                        // Saved Memorization History
                        item(key = "memorization_saved_header") {
                            Text(
                                text = "Daftar Progres Hafalan Tersimpan (${savedItems.size})",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }

                        if (savedItems.isEmpty()) {
                            item(key = "memorization_saved_empty") {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Belum ada progres hafalan yang disimpan. Pilih rentang ayat di atas dan simpan progres latihan Anda.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(
                                items = savedItems,
                                key = { "saved_memo_${it.id}" }
                            ) { item ->
                                LiquidGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("saved_memorization_${item.id}"),
                                    onClick = { onLoadSavedItem(item) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${item.surahNameLatin} • Ayat ${item.startAyah}–${item.endAyah}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            LiquidGlassPill(text = item.status.displayLabel)
                                            if (item.notes.isNotBlank()) {
                                                Text(
                                                    text = item.notes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = { onCycleSavedStatus(item) },
                                                modifier = Modifier.testTag("cycle_memorization_status_${item.id}")
                                            ) {
                                                Text("Ubah Status")
                                            }
                                            IconButton(onClick = { onDeleteSavedItem(item.id) }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Hapus progres hafalan",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (audioState.isActive) {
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
                        onClose = onStopAudio,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 760.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MemorizationAyahCard(
    ayah: AyahItem,
    displayArabic: String,
    arabicFontSizeSp: Float,
    isRevealed: Boolean,
    canPeek: Boolean,
    showTranslation: Boolean,
    onTogglePeek: () -> Unit,
    onLoopSingle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("memo_ayah_card_${ayah.ayahNumber}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ayah.ayahNumber.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (canPeek) {
                        OutlinedButton(
                            onClick = onTogglePeek,
                            modifier = Modifier.testTag("memo_peek_${ayah.ayahNumber}")
                        ) {
                            Icon(
                                imageVector = if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (isRevealed) "Sembunyikan" else "Intip / Periksa")
                        }
                    }
                    IconButton(
                        onClick = onLoopSingle,
                        modifier = Modifier.testTag("memo_loop_single_${ayah.ayahNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = "Ulang audio ayat ${ayah.ayahNumber}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = displayArabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = arabicFontSizeSp.sp,
                    lineHeight = (arabicFontSizeSp * 1.85f).sp,
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memo_arabic_text_${ayah.ayahNumber}")
                )
            }

            if (showTranslation && ayah.translationId.isNotBlank()) {
                Text(
                    text = ayah.translationId,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
