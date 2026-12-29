package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassTab
import com.example.core.designsystem.GlassTabRow
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.AppLanguagePreference
import com.example.core.model.SyncState
import com.example.core.model.SyncStatus
import com.example.core.model.ThemeMode
import com.example.core.model.ThemeStudioConfig
import com.example.core.model.UserProfilePreferences
import com.example.ui.screens.offline.SyncStatusBadge

@Composable
fun PengaturanScreen(
    themeConfig: ThemeStudioConfig,
    userProfile: UserProfilePreferences,
    syncState: SyncState,
    onOpenThemeStudio: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguagePreference) -> Unit,
    onSyncNow: () -> Unit,
    onOpenOfflineDownloads: () -> Unit,
    onOpenStorageManagement: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenUnifiedProgress: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("screen_pengaturan"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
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
                        modifier = Modifier.testTag("pengaturan_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pengaturan",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tampilan, aksesibilitas, bahasa & penyimpanan offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("pengaturan_lazy_list"),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Featured Theme Studio Card in Pengaturan
                    item(key = "settings_theme_studio") {
                        GlassCard(
                            onClick = onOpenThemeStudio,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_open_theme_studio")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Palette,
                                        contentDescription = "Theme Studio",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Theme Studio",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        LiquidGlassPill(
                                            text = if (themeConfig.useCustomColors) "Kustom" else themeConfig.activePreset.displayName
                                        )
                                    }
                                    Text(
                                        text = "Ganti preset warna Liquid Glass, pilih HEX kustom & live preview",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Display Mode & Reduce Motion
                    item(key = "settings_display_mode") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Mode Tampilan & Gerak",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }

                                GlassTabRow {
                                    ThemeMode.entries.forEach { mode ->
                                        val label = when (mode) {
                                            ThemeMode.LIGHT -> "Light"
                                            ThemeMode.DARK -> "Dark"
                                            ThemeMode.SYSTEM -> "System"
                                        }
                                        GlassTab(
                                            label = label,
                                            selected = themeConfig.themeMode == mode,
                                            onClick = { onThemeModeChange(mode) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_theme_mode_${mode.storageValue}")
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Kurangi Animasi (Reduce Motion)",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Mengurangi transisi dan efek gerak untuk kenyamanan mata & baterai",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Switch(
                                        checked = themeConfig.reduceMotion,
                                        onCheckedChange = onReduceMotionChange,
                                        modifier = Modifier.testTag("settings_reduce_motion_switch")
                                    )
                                }
                            }
                        }
                    }

                    // Language Preferences
                    item(key = "settings_language") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Language,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Preferensi Bahasa",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }

                                GlassTabRow {
                                    AppLanguagePreference.entries.forEach { lang ->
                                        GlassTab(
                                            label = if (lang == AppLanguagePreference.INDONESIAN) "Indonesia" else "English (Parsial)",
                                            selected = userProfile.language == lang,
                                            onClick = { onLanguageChange(lang) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("settings_language_${lang.code}")
                                        )
                                    }
                                }

                                Text(
                                    text = if (userProfile.language == AppLanguagePreference.INDONESIAN) {
                                        "Menggunakan Bahasa Indonesia untuk seluruh antarmuka dan terjemahan."
                                    } else {
                                        "Preferensi bahasa Inggris tersimpan. Teks ayat & doa utama tetap menggunakan Arab/Indonesia."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Offline, Sync, Storage & Prayer Shortcuts
                    item(key = "settings_modules") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                                            text = "Data, Offline & Pengingat",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    SyncStatusBadge(syncState = syncState)
                                }

                                GlassButton(
                                    text = if (syncState.status == SyncStatus.SYNCING) {
                                        "Menyinkronkan…"
                                    } else {
                                        "Sinkronkan Data Sekarang"
                                    },
                                    icon = Icons.Outlined.CloudSync,
                                    enabled = syncState.isOnline && syncState.status != SyncStatus.SYNCING,
                                    style = GlassButtonStyle.SECONDARY,
                                    onClick = onSyncNow,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                SettingsNavItem(
                                    icon = Icons.Outlined.CloudDownload,
                                    title = "Download Manager Offline",
                                    subtitle = "Unduh 114 surah dan kitab hadis untuk akses offline",
                                    testTag = "settings_open_offline_downloads",
                                    onClick = onOpenOfflineDownloads
                                )
                                SettingsNavItem(
                                    icon = Icons.Outlined.Storage,
                                    title = "Manajemen Penyimpanan & Backup",
                                    subtitle = "Pantau ukuran cache, ekspor/impor JSON & kelola data lokal",
                                    testTag = "settings_open_storage",
                                    onClick = onOpenStorageManagement
                                )
                                SettingsNavItem(
                                    icon = Icons.Outlined.AccessTime,
                                    title = "Jadwal Salat & Notifikasi",
                                    subtitle = "Metode hisab, koreksi Hijriah, lokasi & alarm adzan",
                                    testTag = "settings_open_prayer",
                                    onClick = onOpenPrayerTimes
                                )
                                SettingsNavItem(
                                    icon = Icons.Outlined.BarChart,
                                    title = "Riwayat & Progres Ibadah",
                                    subtitle = "Statistik bacaan Qur'an, hadis, dzikir & tasbih",
                                    testTag = "settings_open_progress",
                                    onClick = onOpenUnifiedProgress
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.62f))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
