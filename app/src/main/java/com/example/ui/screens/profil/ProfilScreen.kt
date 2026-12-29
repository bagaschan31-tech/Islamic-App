package com.example.ui.screens.profil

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassInput
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalLiquidGlassPalette
import com.example.core.model.AppLanguagePreference
import com.example.core.model.SyncState
import com.example.core.model.SyncStatus
import com.example.core.model.ThemeMode
import com.example.core.model.ThemeStudioConfig
import com.example.core.model.UserProfilePreferences
import com.example.ui.screens.offline.SyncStatusBadge

@Composable
fun ProfilScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    contentBottomPadding: Dp,
    userProfile: UserProfilePreferences = UserProfilePreferences(themeMode = themeMode),
    themeConfig: ThemeStudioConfig = ThemeStudioConfig(themeMode = themeMode),
    syncState: SyncState = SyncState(),
    onUserNameChange: (String) -> Unit = {},
    onLanguageChange: (AppLanguagePreference) -> Unit = {},
    onSyncNow: () -> Unit = {},
    onOpenOfflineDownloads: () -> Unit = {},
    onOpenStorageManagement: () -> Unit = {},
    onOpenUnifiedProgress: () -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    onOpenPengaturan: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    var nameDraft by remember(userProfile.userName) { mutableStateOf(userProfile.userName) }
    var nameSavedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(nameSavedNotice) {
        if (nameSavedNotice) {
            kotlinx.coroutines.delay(2500L)
            nameSavedNotice = false
        }
    }

    val swatches = listOf(
        MaterialTheme.colorScheme.background to "Latar",
        MaterialTheme.colorScheme.surface to "Surface",
        MaterialTheme.colorScheme.primary to "Primary",
        MaterialTheme.colorScheme.secondary to "Secondary",
        MaterialTheme.colorScheme.tertiary to "Aksen",
        glass.ambientSage to "Glass"
    )

    val roadmapPhases = listOf(
        stringResource(R.string.phase_1_label) to true,
        stringResource(R.string.phase_2_label) to true,
        stringResource(R.string.phase_3_label) to true,
        stringResource(R.string.phase_4_label) to true,
        stringResource(R.string.phase_5_label) to true,
        stringResource(R.string.phase_6_label) to true,
        stringResource(R.string.phase_7_label) to true,
        stringResource(R.string.phase_8_label) to true,
        stringResource(R.string.phase_9_label) to true,
        stringResource(R.string.phase_10_label) to true,
        stringResource(R.string.phase_11_label) to true
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_profil"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 740.dp)
                .fillMaxSize()
                .testTag("profil_lazy_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = contentBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "profil_header") {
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
                            text = stringResource(R.string.profil_header_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.profil_header_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Buka Pengaturan",
                        onClick = onOpenPengaturan,
                        modifier = Modifier.testTag("profil_header_settings_button")
                    )
                }
            }

            // Highlighted Theme Studio & Pengaturan Card
            item(key = "profil_theme_studio_entry") {
                GlassCard(
                    onClick = onOpenThemeStudio,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profil_open_theme_studio")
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
                                text = "8 preset tema Liquid Glass, color picker HEX & live preview",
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

            item(key = "profil_personalization") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PersonOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Personalisasi Profil",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Nama panggilan tampil di sapaan Beranda dan Ringkasan Ibadah",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassInput(
                                value = nameDraft,
                                onValueChange = { nameDraft = it },
                                placeholder = "Masukkan nama Anda (opsional)…",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profil_username_input")
                            )
                            GlassButton(
                                text = "Simpan",
                                onClick = {
                                    onUserNameChange(nameDraft)
                                    nameSavedNotice = true
                                },
                                modifier = Modifier.testTag("profil_save_name_button")
                            )
                        }

                        if (nameSavedNotice) {
                            Text(
                                text = "Nama panggilan disimpan secara lokal.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Preferensi Bahasa Antarmuka",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        AppLanguagePreference.entries.forEach { lang ->
                            ThemeOptionRow(
                                title = lang.label,
                                subtitle = if (lang == AppLanguagePreference.INDONESIAN) {
                                    "Bahasa utama seluruh modul dan terjemahan"
                                } else {
                                    "Teks utama Al-Qur'an & Doa tetap dalam Arab/Indonesia"
                                },
                                icon = Icons.Outlined.Language,
                                selected = userProfile.language == lang,
                                testTag = "language_option_${lang.code}",
                                onClick = { onLanguageChange(lang) }
                            )
                        }
                    }
                }
            }

            item(key = "profil_offline_sync_hub") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                    text = "Offline, Sinkronisasi & Pengaturan",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            SyncStatusBadge(syncState = syncState)
                        }

                        Text(
                            text = syncState.cloudSyncNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        GlassButton(
                            text = if (syncState.status == SyncStatus.SYNCING) {
                                "Sedang Menyinkronkan…"
                            } else {
                                "Perbarui & Sinkronkan Data Lokal"
                            },
                            enabled = syncState.isOnline && syncState.status != SyncStatus.SYNCING,
                            style = GlassButtonStyle.SECONDARY,
                            onClick = onSyncNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profil_sync_now_button")
                        )

                        ProfilNavigationRow(
                            icon = Icons.Outlined.Settings,
                            title = "Pengaturan Aplikasi",
                            subtitle = "Theme Studio, Reduce Motion, bahasa & preferensi global",
                            testTag = "profil_open_pengaturan",
                            onClick = onOpenPengaturan
                        )
                        ProfilNavigationRow(
                            icon = Icons.Outlined.BarChart,
                            title = "Progres Ibadah Terpadu",
                            subtitle = "Ringkasan Qur'an, Hadis, Doa, Dzikir & Tasbih",
                            testTag = "profil_open_progress",
                            onClick = onOpenUnifiedProgress
                        )
                        ProfilNavigationRow(
                            icon = Icons.Outlined.CloudDownload,
                            title = "Unduhan & Konten Offline",
                            subtitle = "Unduh 114 surah, paket kitab hadis & cek doa bawaan",
                            testTag = "profil_open_offline",
                            onClick = onOpenOfflineDownloads
                        )
                        ProfilNavigationRow(
                            icon = Icons.Outlined.Storage,
                            title = "Penyimpanan & Manajemen Data",
                            subtitle = "Cek ukuran cache, backup & pulihkan JSON, dan kelola data",
                            testTag = "profil_open_storage",
                            onClick = onOpenStorageManagement
                        )
                    }
                }
            }

            item(key = "profil_theme") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.profil_theme_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.profil_theme_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        ThemeOptionRow(
                            title = stringResource(R.string.theme_light),
                            subtitle = stringResource(R.string.theme_light_desc),
                            icon = Icons.Outlined.LightMode,
                            selected = themeMode == ThemeMode.LIGHT,
                            testTag = "theme_option_light",
                            onClick = { onThemeModeChange(ThemeMode.LIGHT) }
                        )

                        ThemeOptionRow(
                            title = stringResource(R.string.theme_dark),
                            subtitle = stringResource(R.string.theme_dark_desc),
                            icon = Icons.Outlined.DarkMode,
                            selected = themeMode == ThemeMode.DARK,
                            testTag = "theme_option_dark",
                            onClick = { onThemeModeChange(ThemeMode.DARK) }
                        )

                        ThemeOptionRow(
                            title = stringResource(R.string.theme_system),
                            subtitle = stringResource(R.string.theme_system_desc),
                            icon = Icons.Outlined.BrightnessAuto,
                            selected = themeMode == ThemeMode.SYSTEM,
                            testTag = "theme_option_system",
                            onClick = { onThemeModeChange(ThemeMode.SYSTEM) }
                        )
                    }
                }
            }

            item(key = "profil_palette") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.profil_palette_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            LiquidGlassPill(
                                text = if (themeConfig.useCustomColors) "Kustom" else themeConfig.activePreset.displayName
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            swatches.forEach { (color, name) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                    )
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "profil_roadmap") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.profil_roadmap_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        roadmapPhases.forEach { (phaseLabel, isActive) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isActive) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = phaseLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                LiquidGlassPill(
                                    text = if (isActive) stringResource(R.string.badge_active) else "Terjadwal",
                                    containerColor = if (isActive) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (isActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "profil_about") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = stringResource(R.string.profil_about_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = stringResource(R.string.profil_about_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.profil_future_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        LiquidGlassPill(text = stringResource(R.string.profil_version))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilNavigationRow(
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

@Composable
private fun ThemeOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.Transparent
    }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = shape)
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
            contentDescription = title,
            tint = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}
