package com.example.ui.screens.offline

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassDialog
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.RestoreMode
import com.example.core.model.StorageUsageBreakdown
import com.example.core.model.SyncState
import com.example.core.model.SyncStatus
import com.example.core.model.ValidatedBackup
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StorageConfirmAction {
    CLEAR_CACHE_ONLY,
    RESET_PREFS_ONLY,
    CLEAR_BOOKMARKS_AND_HISTORY
}

@Composable
fun StorageManagementScreen(
    onOpenOfflineDownloads: () -> Unit,
    onBack: () -> Unit,
    viewModel: StorageManagementViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val breakdown by viewModel.breakdown.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val pendingRestoreBackup by viewModel.pendingRestoreBackup.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupUri(uri)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    StorageManagementContent(
        breakdown = breakdown,
        syncState = syncState,
        isLoading = isLoading,
        isBackupBusy = isBackupBusy,
        pendingRestoreBackup = pendingRestoreBackup,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSyncNow = viewModel::syncNow,
        onOpenOfflineDownloads = onOpenOfflineDownloads,
        onExportBackupClick = {
            exportLauncher.launch(viewModel.suggestedBackupFileName())
        },
        onImportBackupClick = {
            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        },
        onConfirmRestore = viewModel::confirmRestore,
        onDismissRestorePreview = viewModel::dismissPendingRestore,
        onClearContentCache = viewModel::clearContentCachePreservingUserData,
        onResetPreferences = { viewModel.resetPreferencesOnly(preserveLocation = true) },
        onClearBookmarksAndHistory = viewModel::clearBookmarksAndHistoryOnly
    )
}

@Composable
fun StorageManagementContent(
    breakdown: StorageUsageBreakdown,
    syncState: SyncState,
    isLoading: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onClearContentCache: () -> Unit,
    onResetPreferences: () -> Unit,
    onClearBookmarksAndHistory: () -> Unit,
    isBackupBusy: Boolean = false,
    pendingRestoreBackup: ValidatedBackup? = null,
    onExportBackupClick: () -> Unit = {},
    onImportBackupClick: () -> Unit = {},
    onConfirmRestore: (RestoreMode) -> Unit = {},
    onDismissRestorePreview: () -> Unit = {}
) {
    var pendingAction by remember { mutableStateOf<StorageConfirmAction?>(null) }
    var selectedRestoreMode by remember(pendingRestoreBackup) { mutableStateOf(RestoreMode.MERGE) }

    when (pendingAction) {
        StorageConfirmAction.CLEAR_CACHE_ONLY -> {
            GlassDialog(
                onDismissRequest = { pendingAction = null },
                title = "Hapus Cache Konten?",
                confirmButton = {
                    GlassButton(
                        text = "Hapus Cache",
                        onClick = {
                            onClearContentCache()
                            pendingAction = null
                        },
                        modifier = Modifier.testTag("confirm_clear_cache_button")
                    )
                },
                dismissButton = {
                    TextButton(onClick = { pendingAction = null }) {
                        Text("Batal")
                    }
                }
            ) {
                Text(
                    "Teks ayat Al-Qur'an, cache hadis, cache jadwal salat, dan cache sementara akan dihapus untuk menghemat ruang. " +
                        "Bookmark Al-Qur'an/Hadis/Doa, riwayat bacaan, progres dzikir, dan pengaturan Anda TIDAK akan dihapus."
                )
            }
        }

        StorageConfirmAction.RESET_PREFS_ONLY -> {
            GlassDialog(
                onDismissRequest = { pendingAction = null },
                title = "Reset Pengaturan Saja?",
                confirmButton = {
                    GlassButton(
                        text = "Reset Pengaturan",
                        onClick = {
                            onResetPreferences()
                            pendingAction = null
                        },
                        modifier = Modifier.testTag("confirm_reset_prefs_button")
                    )
                },
                dismissButton = {
                    TextButton(onClick = { pendingAction = null }) {
                        Text("Batal")
                    }
                }
            ) {
                Text(
                    "Tema, nama profil, bahasa antarmuka, dan preferensi ukuran huruf akan dikembalikan ke default. " +
                        "Bookmark, riwayat bacaan, dan surah/hadis yang sudah diunduh tetap tersimpan aman."
                )
            }
        }

        StorageConfirmAction.CLEAR_BOOKMARKS_AND_HISTORY -> {
            GlassDialog(
                onDismissRequest = { pendingAction = null },
                title = "Hapus Bookmark & Riwayat?",
                confirmButton = {
                    GlassButton(
                        text = "Hapus Permanen",
                        onClick = {
                            onClearBookmarksAndHistory()
                            pendingAction = null
                        },
                        style = GlassButtonStyle.DESTRUCTIVE,
                        modifier = Modifier.testTag("confirm_clear_userdata_button")
                    )
                },
                dismissButton = {
                    TextButton(onClick = { pendingAction = null }) {
                        Text("Batal")
                    }
                }
            ) {
                Text(
                    "Tindakan ini menghapus permanen seluruh bookmark Al-Qur'an, bookmark hadis, bookmark doa, riwayat bacaan, dan log sesi tasbih/dzikir dari perangkat ini."
                )
            }
        }

        null -> Unit
    }

    if (pendingRestoreBackup != null) {
        val summary = pendingRestoreBackup.summary
        val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
        GlassDialog(
            onDismissRequest = onDismissRestorePreview,
            title = "Pratinjau & Pulihkan Cadangan",
            confirmButton = {
                GlassButton(
                    text = if (selectedRestoreMode == RestoreMode.MERGE) {
                        "Gabungkan Data"
                    } else {
                        "Timpa & Pulihkan"
                    },
                    enabled = !isBackupBusy,
                    style = if (selectedRestoreMode == RestoreMode.REPLACE) {
                        GlassButtonStyle.DESTRUCTIVE
                    } else {
                        GlassButtonStyle.PRIMARY
                    },
                    onClick = { onConfirmRestore(selectedRestoreMode) },
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                )
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissRestorePreview,
                    enabled = !isBackupBusy
                ) {
                    Text("Batal")
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Checksum SHA-256 terverifikasi (Skema v${summary.schemaVersion} • ${fmt.format(Date(summary.exportedAtMillis))}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = buildString {
                        if (summary.userName.isNotBlank()) append("Profil: ${summary.userName} • ")
                        append("${summary.quranBookmarkCount} bookmark Qur'an, ")
                        append("${summary.hadithBookmarkCount} bookmark hadis, ")
                        append("${summary.doaBookmarkCount} bookmark doa, ")
                        append("${summary.memorizationCount} progres hafalan, ")
                        append("${summary.tasbihSessionCount} sesi tasbih, ")
                        append("${summary.worshipChecklistCount} catatan ibadah, ")
                        append("${summary.personalTargetCount} target ibadah")
                        if (summary.hasKhatamPlan) append(", + rencana khatam")
                        if (summary.hasSavedLocation) append(", + lokasi tersimpan")
                        append(".")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Pilih Mode Pemulihan:",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassButton(
                        text = "Gabungkan",
                        style = if (selectedRestoreMode == RestoreMode.MERGE) {
                            GlassButtonStyle.PRIMARY
                        } else {
                            GlassButtonStyle.SECONDARY
                        },
                        onClick = { selectedRestoreMode = RestoreMode.MERGE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("restore_mode_merge")
                    )
                    GlassButton(
                        text = "Timpa Semua",
                        style = if (selectedRestoreMode == RestoreMode.REPLACE) {
                            GlassButtonStyle.PRIMARY
                        } else {
                            GlassButtonStyle.SECONDARY
                        },
                        onClick = { selectedRestoreMode = RestoreMode.REPLACE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("restore_mode_replace")
                    )
                }
                Text(
                    text = if (selectedRestoreMode == RestoreMode.MERGE) {
                        "Mode Gabungkan menambahkan bookmark, riwayat, hafalan, dan log ibadah dari cadangan tanpa menghapus data saat ini."
                    } else {
                        "Mode Timpa Semua mengganti seluruh data pribadi dan pengaturan saat ini dengan isi berkas cadangan."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selectedRestoreMode == RestoreMode.REPLACE) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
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
                    .testTag("screen_storage_management"),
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
                        modifier = Modifier.testTag("storage_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Penyimpanan & Sinkronisasi",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Kelola ukuran cache, pembaruan data, dan keamanan data pengguna",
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
                        .testTag("storage_lazy_list"),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "sync_status_card") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                            imageVector = Icons.Outlined.CloudSync,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Status Sinkronisasi",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    SyncStatusBadge(syncState = syncState)
                                }

                                Text(
                                    text = syncState.statusMessage,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                val lastSyncedText = syncState.lastSyncedAtMillis?.let { ts ->
                                    val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
                                    "Pembaruan terakhir: ${fmt.format(Date(ts))}"
                                } ?: "Belum ada sinkronisasi penuh pada sesi ini"
                                Text(
                                    text = lastSyncedText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = syncState.cloudSyncNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Button(
                                    onClick = onSyncNow,
                                    enabled = syncState.isOnline && syncState.status != SyncStatus.SYNCING,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("storage_sync_now_button")
                                ) {
                                    if (syncState.status == SyncStatus.SYNCING) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text("Sedang Menyinkronkan…")
                                    } else {
                                        Text("Perbarui Data Sekarang")
                                    }
                                }
                            }
                        }
                    }

                    item(key = "storage_breakdown_card") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                            imageVector = Icons.Outlined.Storage,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Penggunaan Penyimpanan Lokal",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    if (isLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        LiquidGlassPill(
                                            text = formatStorageBytes(breakdown.totalBytes)
                                        )
                                    }
                                }

                                StorageMetricRow(
                                    title = "Cache Ayat Al-Qur'an",
                                    subtitle = "${breakdown.cachedSurahCount}/114 surah • ${breakdown.cachedAyahCount} ayat • ${breakdown.cachedTafsirSurahCount} tafsir • ${breakdown.cachedTajweedSurahCount} tajwid",
                                    sizeText = formatStorageBytes(breakdown.quranCacheBytes)
                                )
                                StorageMetricRow(
                                    title = "Cache Audio Murottal Al-Qur'an",
                                    subtitle = "Berkas MP3 audio per ayat tersimpan offline",
                                    sizeText = formatStorageBytes(breakdown.quranAudioCacheBytes)
                                )
                                StorageMetricRow(
                                    title = "Cache Kitab Hadis",
                                    subtitle = "${breakdown.cachedHadithCount} hadis tersimpan lokal",
                                    sizeText = formatStorageBytes(breakdown.hadithCacheBytes)
                                )
                                StorageMetricRow(
                                    title = "Ibadah, Doa & Dzikir",
                                    subtitle = "${breakdown.doaCount} doa, ${breakdown.dzikirCount} dzikir, ${breakdown.tasbihSessionsCount} sesi tasbih",
                                    sizeText = formatStorageBytes(breakdown.ibadahDbBytes)
                                )
                                StorageMetricRow(
                                    title = "Cache Jadwal Salat",
                                    subtitle = "${breakdown.cachedPrayerSchedulesCount} jadwal wilayah tersimpan",
                                    sizeText = formatStorageBytes(breakdown.prayerCacheBytes)
                                )
                                StorageMetricRow(
                                    title = "Cache Gambar & Sementara",
                                    subtitle = "Berkas cache internal aplikasi",
                                    sizeText = formatStorageBytes(breakdown.appImageAndTempCacheBytes)
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "Data pribadi terjaga: ${breakdown.quranBookmarkCount} bookmark Qur'an • " +
                                            "${breakdown.hadithBookmarkCount} bookmark hadis • " +
                                            "${breakdown.doaBookmarkCount} bookmark doa • " +
                                            "${breakdown.readingHistoryCount} riwayat bacaan",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    item(key = "backup_restore_card") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                            imageVector = Icons.Outlined.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Cadangkan & Pulihkan (JSON Lokal)",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    if (isBackupBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }

                                Text(
                                    text = "Ekspor seluruh bookmark, catatan ayat, hafalan, rencana khatam, tasbih, dzikir, " +
                                        "checklist ibadah harian, lokasi & pengaturan tema ke berkas JSON ber-checksum SHA-256.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "Cadangan disimpan secara lokal ke berkas JSON melalui pemilih berkas Android — " +
                                            "sinkronisasi cloud atau akun jarak jauh belum diaktifkan.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onExportBackupClick,
                                        enabled = !isBackupBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("storage_export_backup_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SaveAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Ekspor JSON")
                                    }

                                    OutlinedButton(
                                        onClick = onImportBackupClick,
                                        enabled = !isBackupBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("storage_import_backup_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Restore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Impor JSON")
                                    }
                                }
                            }
                        }
                    }

                    item(key = "storage_actions_card") {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Tindakan Pengelolaan Data",
                                    style = MaterialTheme.typography.titleMedium
                                )

                                OutlinedButton(
                                    onClick = onOpenOfflineDownloads,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("storage_open_offline_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Kelola Unduhan Offline")
                                }

                                OutlinedButton(
                                    onClick = { pendingAction = StorageConfirmAction.CLEAR_CACHE_ONLY },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("storage_clear_cache_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Hapus Cache Konten (Bookmark Aman)")
                                }

                                OutlinedButton(
                                    onClick = { pendingAction = StorageConfirmAction.RESET_PREFS_ONLY },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("storage_reset_prefs_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Reset Pengaturan Saja")
                                }

                                OutlinedButton(
                                    onClick = { pendingAction = StorageConfirmAction.CLEAR_BOOKMARKS_AND_HISTORY },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("storage_clear_userdata_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Hapus Bookmark & Riwayat")
                                }
                            }
                        }
                    }

                    item(key = "storage_bottom_spacer") {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageMetricRow(
    title: String,
    subtitle: String,
    sizeText: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = sizeText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun SyncStatusBadge(syncState: SyncState) {
    val (label, container, content) = when (syncState.status) {
        SyncStatus.OFFLINE -> Triple(
            "Offline",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        SyncStatus.SYNCING -> Triple(
            "Menyinkronkan…",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        SyncStatus.FAILED -> Triple(
            "Sinkronisasi Gagal",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        SyncStatus.SYNCED -> Triple(
            "Tersinkron",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        SyncStatus.IDLE -> Triple(
            if (syncState.isOnline) "Online" else "Offline",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
    LiquidGlassPill(
        text = label,
        containerColor = container,
        contentColor = content
    )
}
