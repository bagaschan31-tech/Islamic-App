package com.example.ui.screens.offline

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslamicAppApplication
import com.example.core.model.RestoreMode
import com.example.core.model.StorageUsageBreakdown
import com.example.core.model.SyncState
import com.example.core.model.ValidatedBackup
import com.example.data.repository.UserBackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StorageManagementViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as IslamicAppApplication).container
    private val storageManager = container.storageManagerRepository
    private val syncCoordinator = container.syncCoordinator
    private val userBackupRepository = container.userBackupRepository

    private val _breakdown = MutableStateFlow(StorageUsageBreakdown())
    val breakdown: StateFlow<StorageUsageBreakdown> = _breakdown.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _pendingRestoreBackup = MutableStateFlow<ValidatedBackup?>(null)
    val pendingRestoreBackup: StateFlow<ValidatedBackup?> = _pendingRestoreBackup.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val syncState: StateFlow<SyncState> = syncCoordinator.syncState

    init {
        refreshUsage()
    }

    fun suggestedBackupFileName(): String = UserBackupRepository.suggestBackupFileName()

    fun refreshUsage() {
        viewModelScope.launch {
            _isLoading.value = true
            _breakdown.value = runCatching { storageManager.inspectStorageUsage() }
                .getOrDefault(StorageUsageBreakdown())
            _isLoading.value = false
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val result = syncCoordinator.syncNow(force = true, isAuto = false)
            refreshUsage()
            _feedbackMessage.value = result.fold(
                onSuccess = { "Data lokal & jadwal salat berhasil diperbarui." },
                onFailure = { it.message ?: "Gagal menyinkronkan data." }
            )
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val res = userBackupRepository.exportBackupToUri(uri)
            _isBackupBusy.value = false
            _feedbackMessage.value = res.fold(
                onSuccess = { exported ->
                    val kb = maxOf(1L, exported.byteSize / 1024L)
                    "Cadangan JSON berhasil disimpan ($kb KB, checksum SHA-256 terverifikasi)."
                },
                onFailure = { it.message ?: "Gagal mengekspor cadangan." }
            )
        }
    }

    fun inspectBackupUri(uri: Uri) {
        viewModelScope.launch {
            _isBackupBusy.value = true
            val res = userBackupRepository.inspectBackupFromUri(uri)
            _isBackupBusy.value = false
            res.fold(
                onSuccess = { validated ->
                    _pendingRestoreBackup.value = validated
                },
                onFailure = { err ->
                    _pendingRestoreBackup.value = null
                    _feedbackMessage.value = err.message ?: "Berkas cadangan tidak valid atau rusak."
                }
            )
        }
    }

    fun dismissPendingRestore() {
        _pendingRestoreBackup.value = null
    }

    fun confirmRestore(mode: RestoreMode) {
        val pending = _pendingRestoreBackup.value ?: return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val res = userBackupRepository.restoreBackup(pending, mode)
            _isBackupBusy.value = false
            _pendingRestoreBackup.value = null
            refreshUsage()
            _feedbackMessage.value = res.fold(
                onSuccess = {
                    if (mode == RestoreMode.MERGE) {
                        "Cadangan berhasil digabungkan ke data saat ini."
                    } else {
                        "Cadangan berhasil dipulihkan sepenuhnya."
                    }
                },
                onFailure = { it.message ?: "Gagal memulihkan berkas cadangan." }
            )
        }
    }

    fun clearContentCachePreservingUserData() {
        viewModelScope.launch {
            val res = storageManager.clearContentCachePreservingUserData()
            refreshUsage()
            _feedbackMessage.value = res.fold(
                onSuccess = { "Cache konten dibersihkan. Bookmark, riwayat, dan pengaturan tetap aman." },
                onFailure = { it.message ?: "Gagal membersihkan cache konten." }
            )
        }
    }

    fun resetPreferencesOnly(preserveLocation: Boolean = true) {
        viewModelScope.launch {
            val res = storageManager.resetPreferencesOnlyPreservingContentAndBookmarks(preserveLocation)
            refreshUsage()
            _feedbackMessage.value = res.fold(
                onSuccess = { "Pengaturan dikembalikan ke default. Bookmark & cache offline tetap aman." },
                onFailure = { it.message ?: "Gagal mereset pengaturan." }
            )
        }
    }

    fun clearBookmarksAndHistoryOnly() {
        viewModelScope.launch {
            val res = storageManager.clearBookmarksAndHistoryOnly()
            refreshUsage()
            _feedbackMessage.value = res.fold(
                onSuccess = { "Seluruh bookmark dan riwayat ibadah telah dihapus." },
                onFailure = { it.message ?: "Gagal menghapus bookmark dan riwayat." }
            )
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}

