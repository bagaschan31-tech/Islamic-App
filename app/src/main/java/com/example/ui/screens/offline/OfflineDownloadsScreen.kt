package com.example.ui.screens.offline

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.GlassSearchBar
import com.example.core.designsystem.GlassTab
import com.example.core.designsystem.GlassTabRow
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.BulkDownloadProgress
import com.example.core.model.HadithBookDownloadStatus
import com.example.core.model.SurahDownloadStatus
import com.example.core.model.SyncState
import com.example.data.ibadah.IbadahContentCatalog
import java.util.Locale

@Composable
fun OfflineDownloadsScreen(
    onBack: () -> Unit,
    viewModel: OfflineDownloadsViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val surahQuery by viewModel.surahSearchQuery.collectAsStateWithLifecycle()
    val allSurahs by viewModel.allSurahStatuses.collectAsStateWithLifecycle()
    val filteredSurahs by viewModel.filteredSurahStatuses.collectAsStateWithLifecycle()
    val hadithBooks by viewModel.hadithBookStatuses.collectAsStateWithLifecycle()
    val bulkProgress by viewModel.bulkProgress.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val busyKeys by viewModel.busyItemKeys.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    OfflineDownloadsContent(
        selectedCategory = selectedCategory,
        surahQuery = surahQuery,
        allSurahs = allSurahs,
        filteredSurahs = filteredSurahs,
        hadithBooks = hadithBooks,
        bulkProgress = bulkProgress,
        syncState = syncState,
        busyItemKeys = busyKeys,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSelectCategory = viewModel::selectCategory,
        onSurahQueryChange = viewModel::onSurahSearchQueryChange,
        onDownloadAllSurahs = viewModel::startDownloadAllSurahs,
        onDownloadSurah = viewModel::downloadSurah,
        onDeleteSurahCache = viewModel::deleteSurahCache,
        onDownloadSurahAudio = viewModel::downloadSurahAudio,
        onDeleteSurahAudio = viewModel::deleteSurahAudio,
        onDownloadHadithBook = viewModel::startDownloadHadithBook,
        onDeleteHadithBookCache = viewModel::deleteHadithBookCache,
        onCancelBulkDownload = viewModel::cancelBulkDownload,
        onDismissBulkBanner = viewModel::dismissBulkBanner
    )
}

@Composable
fun OfflineDownloadsContent(
    selectedCategory: OfflineContentCategory,
    surahQuery: String,
    allSurahs: List<SurahDownloadStatus>,
    filteredSurahs: List<SurahDownloadStatus>,
    hadithBooks: List<HadithBookDownloadStatus>,
    bulkProgress: BulkDownloadProgress,
    syncState: SyncState,
    busyItemKeys: Set<String>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSelectCategory: (OfflineContentCategory) -> Unit,
    onSurahQueryChange: (String) -> Unit,
    onDownloadAllSurahs: () -> Unit,
    onDownloadSurah: (Int) -> Unit,
    onDeleteSurahCache: (Int) -> Unit,
    onDownloadHadithBook: (bookKey: String, isSectioned: Boolean) -> Unit,
    onDeleteHadithBookCache: (String) -> Unit,
    onCancelBulkDownload: () -> Unit,
    onDismissBulkBanner: () -> Unit,
    onDownloadSurahAudio: (Int) -> Unit = {},
    onDeleteSurahAudio: (Int) -> Unit = {}
) {
    val cachedSurahCount = allSurahs.count { it.isFullyCached }
    val cachedHadithTotal = hadithBooks.sumOf { it.cachedHadithCount }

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
                    .testTag("screen_offline_downloads"),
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
                        modifier = Modifier.testTag("offline_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Unduhan & Konten Offline",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Unduh surah atau hadis agar tetap terbaca saat tanpa internet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(
                        text = if (syncState.isOnline) "Online" else "Offline",
                        icon = if (syncState.isOnline) Icons.Outlined.Wifi else Icons.Outlined.WifiOff,
                        containerColor = if (syncState.isOnline) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (syncState.isOnline) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("offline_lazy_list"),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (bulkProgress.isRunning || bulkProgress.isCompleted || bulkProgress.errorMessage != null || bulkProgress.currentItemLabel.isNotBlank()) {
                        item(key = "bulk_progress") {
                            BulkDownloadProgressCard(
                                progress = bulkProgress,
                                onCancel = onCancelBulkDownload,
                                onDismiss = onDismissBulkBanner
                            )
                        }
                    }

                    item(key = "offline_summary") {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Ketersediaan Offline Nyata",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    LiquidGlassPill(
                                        text = "$cachedSurahCount/${allSurahs.size.coerceAtLeast(114)} Surah"
                                    )
                                }
                                val dzikirCount = IbadahContentCatalog.morningDzikir.size +
                                    IbadahContentCatalog.eveningDzikir.size +
                                    IbadahContentCatalog.afterPrayerDzikir.size
                                Text(
                                    text = "• Al-Qur'an: $cachedSurahCount surah tersimpan penuh di perangkat\n" +
                                        "• Hadis: $cachedHadithTotal hadis ter-cache dari kitab yang dibuka/diunduh\n" +
                                        "• Doa & Dzikir: ${IbadahContentCatalog.dailyDoas.size} doa & $dzikirCount dzikir bawaan selalu siap offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    item(key = "category_tabs") {
                        GlassTabRow {
                            OfflineContentCategory.entries.forEach { category ->
                                GlassTab(
                                    label = category.label,
                                    selected = selectedCategory == category,
                                    onClick = { onSelectCategory(category) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("offline_tab_${category.name.lowercase()}")
                                )
                            }
                        }
                    }

                    when (selectedCategory) {
                        OfflineContentCategory.QURAN -> {
                            item(key = "quran_bulk_actions") {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "Paket Al-Qur'an Offline (114 Surah)",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Mengunduh seluruh surah menyimpan teks Arab Utsmani, terjemahan Indonesia, dan transliterasi secara lokal.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onDownloadAllSurahs,
                                                enabled = !bulkProgress.isRunning && syncState.isOnline && cachedSurahCount < 114,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("offline_download_all_quran")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CloudDownload,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text(
                                                    if (cachedSurahCount >= 114 && allSurahs.isNotEmpty()) {
                                                        "Semua 114 Surah Tersimpan"
                                                    } else {
                                                        "Unduh Semua Surah"
                                                    }
                                                )
                                            }
                                        }
                                        if (!syncState.isOnline) {
                                            Text(
                                                text = "Anda sedang offline. Sambungkan internet untuk mengunduh surah baru; surah yang sudah tersimpan tetap bisa dibaca.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "quran_search_field") {
                                GlassSearchBar(
                                    query = surahQuery,
                                    onQueryChange = onSurahQueryChange,
                                    placeholder = "Cari surah atau nomor (1-114)…",
                                    modifier = Modifier.testTag("offline_quran_search")
                                )
                            }

                            items(
                                items = filteredSurahs,
                                key = { "surah_${it.surah.number}" }
                            ) { status ->
                                val isBusy = "surah_${status.surah.number}" in busyItemKeys ||
                                    "audio_${status.surah.number}" in busyItemKeys
                                SurahOfflineRow(
                                    status = status,
                                    isBusy = isBusy,
                                    isOnline = syncState.isOnline,
                                    onDownload = { onDownloadSurah(status.surah.number) },
                                    onDelete = { onDeleteSurahCache(status.surah.number) },
                                    onDownloadAudio = { onDownloadSurahAudio(status.surah.number) },
                                    onDeleteAudio = { onDeleteSurahAudio(status.surah.number) }
                                )
                            }
                        }

                        OfflineContentCategory.HADIS -> {
                            item(key = "hadith_honest_note") {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Kitab hadis besar seperti Sahih Bukhari/Muslim memiliki ribuan hadis. Tombol Unduh Paket mengunduh 5 bab pertama (atau keseluruhan kitab pendek seperti Arba'in Nawawi) agar hemat kuota dan penyimpanan.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (hadithBooks.isEmpty()) {
                                item(key = "hadith_empty_catalog") {
                                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "Daftar kitab hadis belum termuat. Buka halaman Hadis atau tekan Perbarui Data saat online.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = hadithBooks,
                                    key = { "hadith_${it.collection.bookKey}" }
                                ) { bookStatus ->
                                    val isBusy = "hadith_${bookStatus.collection.bookKey}" in busyItemKeys
                                    HadithBookOfflineRow(
                                        status = bookStatus,
                                        isBusy = isBusy,
                                        isOnline = syncState.isOnline && !bulkProgress.isRunning,
                                        onDownload = {
                                            onDownloadHadithBook(
                                                bookStatus.collection.bookKey,
                                                bookStatus.collection.hasSections
                                            )
                                        },
                                        onDelete = {
                                            onDeleteHadithBookCache(bookStatus.collection.bookKey)
                                        }
                                    )
                                }
                            }
                        }

                        OfflineContentCategory.DOA_DZIKIR -> {
                            item(key = "doa_dzikir_bundled") {
                                val items = listOf(
                                    "Doa Harian (${IbadahContentCatalog.dailyDoas.size} doa)" to "Tersimpan bawaan di aplikasi — siap offline 100%.",
                                    "Dzikir Pagi (${IbadahContentCatalog.morningDzikir.size} bacaan)" to "Tersimpan bawaan di aplikasi — progres harian disimpan lokal.",
                                    "Dzikir Petang (${IbadahContentCatalog.eveningDzikir.size} bacaan)" to "Tersimpan bawaan di aplikasi — progres harian disimpan lokal.",
                                    "Dzikir Setelah Salat (${IbadahContentCatalog.afterPrayerDzikir.size} bacaan)" to "Tersimpan bawaan di aplikasi — siap digunakan kapan saja.",
                                    "Tasbih Digital (${IbadahContentCatalog.tasbihPresets.size} bacaan pilihan)" to "Berjalan penuh secara offline dengan penyimpanan riwayat lokal."
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items.forEach { (title, desc) ->
                                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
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
                                                        text = title,
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = desc,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = "Tersedia offline",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BulkDownloadProgressCard(
    progress: BulkDownloadProgress,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_bulk_progress_card"),
        containerColor = if (progress.errorMessage != null) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = progress.title.ifBlank { "Progres Unduhan" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (progress.totalItems > 0) {
                    Text(
                        text = "${progress.completedItems}/${progress.totalItems}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (progress.isRunning) {
                GlassProgressBar(
                    progress = progress.fraction,
                    height = 8.dp
                )
            }

            if (progress.currentItemLabel.isNotBlank()) {
                Text(
                    text = progress.currentItemLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (progress.errorMessage != null) {
                Text(
                    text = progress.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (progress.isRunning) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("offline_cancel_bulk")
                    ) {
                        Text("Batalkan Unduhan")
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text("Tutup")
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahOfflineRow(
    status: SurahDownloadStatus,
    isBusy: Boolean,
    isOnline: Boolean,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onDownloadAudio: () -> Unit = {},
    onDeleteAudio: () -> Unit = {}
) {
    val surah = status.surah
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_surah_row_${surah.number}"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${surah.number}. ${surah.nameLatin}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (status.isFullyCached) {
                        LiquidGlassPill(
                            text = "Offline",
                            icon = Icons.Outlined.DownloadDone,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                val cacheSummary = if (status.cachedAyahCount > 0) {
                    "${status.cachedAyahCount}/${surah.versesCount} ayat tersimpan • ${formatStorageBytes(status.estimatedSizeBytes)}"
                } else {
                    "${surah.versesCount} ayat • Belum diunduh"
                }
                Text(
                    text = cacheSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val audioSummary = if (status.cachedAudioAyahCount > 0) {
                    "Audio offline: ${status.cachedAudioAyahCount}/${surah.versesCount} ayat (${formatStorageBytes(status.audioSizeBytes)})"
                } else {
                    "Audio murottal: Belum diunduh"
                }
                Text(
                    text = audioSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (status.cachedAudioAyahCount >= surah.versesCount && surah.versesCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (status.cachedAudioAyahCount > 0) {
                        IconButton(
                            onClick = onDeleteAudio,
                            modifier = Modifier.testTag("offline_delete_audio_${surah.number}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AudioFile,
                                contentDescription = "Hapus audio Surah ${surah.nameLatin}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onDownloadAudio,
                            enabled = isOnline,
                            modifier = Modifier.testTag("offline_download_audio_${surah.number}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = "Unduh audio Surah ${surah.nameLatin}",
                                tint = if (isOnline) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                }
                            )
                        }
                    }
                    if (status.cachedAyahCount > 0) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("offline_delete_surah_${surah.number}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus cache Surah ${surah.nameLatin}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (!status.isFullyCached) {
                        IconButton(
                            onClick = onDownload,
                            enabled = isOnline,
                            modifier = Modifier.testTag("offline_download_surah_${surah.number}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDownload,
                                contentDescription = "Unduh Surah ${surah.nameLatin}",
                                tint = if (isOnline) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HadithBookOfflineRow(
    status: HadithBookDownloadStatus,
    isBusy: Boolean,
    isOnline: Boolean,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    val collection = status.collection
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_hadith_row_${collection.bookKey}"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val info = if (status.cachedHadithCount > 0) {
                    "${status.cachedHadithCount} hadis tersimpan • ${formatStorageBytes(status.estimatedSizeBytes)}"
                } else {
                    if (collection.hasSections) {
                        "Belum ada bab tersimpan (unduh 5 bab awal)"
                    } else {
                        "Belum diunduh (paket kitab lengkap)"
                    }
                }
                Text(
                    text = info,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
            } else {
                if (status.cachedHadithCount > 0) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("offline_delete_hadith_${collection.bookKey}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus cache ${collection.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                IconButton(
                    onClick = onDownload,
                    enabled = isOnline,
                    modifier = Modifier.testTag("offline_download_hadith_${collection.bookKey}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudDownload,
                        contentDescription = "Unduh ${collection.name}",
                        tint = if (isOnline) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                }
            }
        }
    }
}

fun formatStorageBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1.0) return "$bytes B"
    val mb = kb / 1024.0
    return if (mb < 1.0) {
        String.format(Locale.US, "%.1f KB", kb)
    } else {
        String.format(Locale.US, "%.2f MB", mb)
    }
}
