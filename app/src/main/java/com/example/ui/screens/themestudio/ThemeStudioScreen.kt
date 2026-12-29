package com.example.ui.screens.themestudio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassCard
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassInput
import com.example.core.designsystem.GlassNavigationBar
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.GlassTab
import com.example.core.designsystem.GlassTabRow
import com.example.core.designsystem.HexColorUtils
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalLiquidGlassPalette
import com.example.core.designsystem.ThemeEngine
import com.example.core.model.SavedCustomThemeSlot
import com.example.core.model.ThemeMode
import com.example.core.model.ThemePresetId
import com.example.core.model.ThemeStudioConfig
import java.util.Locale
import kotlinx.coroutines.launch

private enum class CustomColorTarget(val label: String) {
    ACCENT("Warna Aksen"),
    BACKGROUND("Warna Background")
}

@Composable
fun ThemeStudioScreen(
    activeConfig: ThemeStudioConfig,
    onApplyThemeConfig: (ThemeStudioConfig) -> Unit,
    onSaveCustomThemeSlot: (SavedCustomThemeSlot) -> Unit,
    onResetThemeStudio: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var draftConfig by remember { mutableStateOf(activeConfig) }
    androidx.compose.runtime.LaunchedEffect(activeConfig.savedCustomSlot) {
        if (draftConfig.savedCustomSlot != activeConfig.savedCustomSlot) {
            draftConfig = draftConfig.copy(savedCustomSlot = activeConfig.savedCustomSlot)
        }
    }
    val systemIsDark = isSystemInDarkTheme()
    val effectivePreviewDark = when (draftConfig.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemIsDark
    }
    val draftTokens = remember(draftConfig, effectivePreviewDark) {
        ThemeEngine.resolveTokens(draftConfig, effectivePreviewDark)
    }

    var colorTarget by remember { mutableStateOf(CustomColorTarget.ACCENT) }
    var showAdvancedColors by remember { mutableStateOf(false) }
    var accentHexInput by remember(activeConfig) {
        mutableStateOf(
            activeConfig.customPrimaryHex ?: HexColorUtils.toHexString(
                ThemeEngine.presetTokensFor(activeConfig.activePreset, effectivePreviewDark).primary
            )
        )
    }
    var backgroundHexInput by remember(activeConfig) {
        mutableStateOf(
            activeConfig.customBackgroundHex ?: HexColorUtils.toHexString(
                ThemeEngine.presetTokensFor(activeConfig.activePreset, effectivePreviewDark).background
            )
        )
    }

    val activeHexInput = if (colorTarget == CustomColorTarget.ACCENT) accentHexInput else backgroundHexInput
    val isAccentHexValid = HexColorUtils.isValidHex(accentHexInput)
    val isBackgroundHexValid = HexColorUtils.isValidHex(backgroundHexInput)
    val isCurrentHexValid = if (colorTarget == CustomColorTarget.ACCENT) isAccentHexValid else isBackgroundHexValid

    val activeParsedColor = HexColorUtils.parseHexColorOrNull(activeHexInput)
        ?: if (colorTarget == CustomColorTarget.ACCENT) draftTokens.primary else draftTokens.background
    val hsv = remember(activeParsedColor) { HexColorUtils.colorToHsv(activeParsedColor) }
    var hue by remember(activeParsedColor) { mutableFloatStateOf(hsv[0]) }
    var saturation by remember(activeParsedColor) { mutableFloatStateOf(hsv[1].coerceAtLeast(0.08f)) }
    var brightness by remember(activeParsedColor) { mutableFloatStateOf(hsv[2].coerceAtLeast(0.12f)) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val hasUnappliedChanges = draftConfig != activeConfig

    fun updateDraftWithHex(newPrimaryHex: String, newBgHex: String) {
        val validPrimary = if (HexColorUtils.isValidHex(newPrimaryHex)) newPrimaryHex.uppercase() else draftConfig.customPrimaryHex
        val validBg = if (HexColorUtils.isValidHex(newBgHex)) newBgHex.uppercase() else draftConfig.customBackgroundHex
        draftConfig = draftConfig.copy(
            activePreset = ThemePresetId.CUSTOM,
            useCustomColors = true,
            customPrimaryHex = validPrimary,
            customBackgroundHex = validBg
        )
    }

    fun applyHsvSelection(newH: Float, newS: Float, newV: Float) {
        hue = newH
        saturation = newS
        brightness = newV
        val hex = HexColorUtils.toHexString(HexColorUtils.hsvToColor(newH, newS, newV))
        if (colorTarget == CustomColorTarget.ACCENT) {
            accentHexInput = hex
            updateDraftWithHex(hex, backgroundHexInput)
        } else {
            backgroundHexInput = hex
            updateDraftWithHex(accentHexInput, hex)
        }
    }

    val quickSwatches = remember(colorTarget) {
        if (colorTarget == CustomColorTarget.ACCENT) {
            listOf("#365E52", "#634E8E", "#1D5C83", "#9E4461", "#7B5728", "#147259", "#0F6B4E", "#384558")
        } else {
            listOf("#F7F5F0", "#F8F5FC", "#F2F7FB", "#FDF5F7", "#FAF5EC", "#F1FAF7", "#091410", "#111317")
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("screen_theme_studio"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                // Top Bar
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
                        modifier = Modifier.testTag("theme_studio_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Pilih tampilan yang nyaman dalam beberapa ketukan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(
                        text = if (hasUnappliedChanges) "Preview" else "Aktif",
                        icon = if (hasUnappliedChanges) Icons.Outlined.AutoAwesome else Icons.Outlined.CheckCircle,
                        modifier = Modifier.testTag("theme_studio_status_pill")
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("theme_studio_list"),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. LIVE THEME PREVIEW CARD (Updates in real-time without altering app until Terapkan)
                    item(key = "live_preview") {
                        LiveThemePreviewSection(
                            draftConfig = draftConfig,
                            hasUnappliedChanges = hasUnappliedChanges
                        )
                    }

                    // 2. LIGHT / DARK / SYSTEM MODE SWITCHER
                    item(key = "mode_selector") {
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
                                        text = "Mode Tampilan (Light / Dark / System)",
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
                                            selected = draftConfig.themeMode == mode,
                                            onClick = { draftConfig = draftConfig.copy(themeMode = mode) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("theme_studio_mode_${mode.storageValue}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. PRESET THEMES (8 Curated Presets + Saved Custom Slot)
                    item(key = "preset_grid") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Palette,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "Preset Tema Harmonis",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Setiap preset memiliki variasi Light & Dark serasi",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val columns = if (maxWidth >= 520.dp) 2 else 1
                                    val presets = ThemePresetId.selectablePresets
                                    if (columns == 2) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            presets.chunked(2).forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    pair.forEach { preset ->
                                                        PresetOptionCard(
                                                            preset = preset,
                                                            darkPreview = effectivePreviewDark,
                                                            selected = !draftConfig.useCustomColors && draftConfig.activePreset == preset,
                                                            onClick = {
                                                                val pTokens = ThemeEngine.presetTokensFor(preset, effectivePreviewDark)
                                                                accentHexInput = HexColorUtils.toHexString(pTokens.primary)
                                                                backgroundHexInput = HexColorUtils.toHexString(pTokens.background)
                                                                draftConfig = draftConfig.copy(
                                                                    activePreset = preset,
                                                                    useCustomColors = false,
                                                                    customPrimaryHex = null,
                                                                    customBackgroundHex = null
                                                                )
                                                            },
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            presets.forEach { preset ->
                                                PresetOptionCard(
                                                    preset = preset,
                                                    darkPreview = effectivePreviewDark,
                                                    selected = !draftConfig.useCustomColors && draftConfig.activePreset == preset,
                                                    onClick = {
                                                        val pTokens = ThemeEngine.presetTokensFor(preset, effectivePreviewDark)
                                                        accentHexInput = HexColorUtils.toHexString(pTokens.primary)
                                                        backgroundHexInput = HexColorUtils.toHexString(pTokens.background)
                                                        draftConfig = draftConfig.copy(
                                                            activePreset = preset,
                                                            useCustomColors = false,
                                                            customPrimaryHex = null,
                                                            customBackgroundHex = null
                                                        )
                                                    },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }

                                val savedSlot = draftConfig.savedCustomSlot ?: activeConfig.savedCustomSlot
                                if (savedSlot != null) {
                                    GlassCard(
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(12.dp),
                                        onClick = {
                                            accentHexInput = savedSlot.primaryHex
                                            backgroundHexInput = savedSlot.backgroundHex
                                            updateDraftWithHex(savedSlot.primaryHex, savedSlot.backgroundHex)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("theme_studio_saved_slot_card")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.BookmarkAdded,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Tema Tersimpan: ${savedSlot.name}",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "Aksen ${savedSlot.primaryHex} • Latar ${savedSlot.backgroundHex}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            LiquidGlassPill(text = "Muat")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. CUSTOM COLOR PICKER + HEX INPUT + CONTRAST GUARD
                    item(key = "custom_color_picker_entry") {
                        GlassCard(
                            onClick = { showAdvancedColors = !showAdvancedColors },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Kustomisasi warna (opsional)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Ubah warna aksen dan latar jika ingin tampilan sendiri",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LiquidGlassPill(text = if (showAdvancedColors) "Tutup" else "Atur")
                            }
                        }
                    }

                    if (showAdvancedColors) {
                        item(key = "custom_color_picker") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ColorLens,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "Custom Color Picker & HEX",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "Pilih warna aksen dan background sesuai selera Anda",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
    
                                    GlassTabRow {
                                        CustomColorTarget.entries.forEach { target ->
                                            GlassTab(
                                                label = target.label,
                                                selected = colorTarget == target,
                                                onClick = { colorTarget = target },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("theme_studio_target_${target.name.lowercase()}")
                                            )
                                        }
                                    }
    
                                    // Quick Swatches Row
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(quickSwatches) { swatchHex ->
                                            val swatchColor = HexColorUtils.parseHexColorOrNull(swatchHex) ?: Color.Gray
                                            val isChosen = activeHexInput.equals(swatchHex, ignoreCase = true)
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColor)
                                                    .border(
                                                        width = if (isChosen) 2.5.dp else 1.dp,
                                                        color = if (isChosen) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                        },
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        if (colorTarget == CustomColorTarget.ACCENT) {
                                                            accentHexInput = swatchHex
                                                            updateDraftWithHex(swatchHex, backgroundHexInput)
                                                        } else {
                                                            backgroundHexInput = swatchHex
                                                            updateDraftWithHex(accentHexInput, swatchHex)
                                                        }
                                                    }
                                                    .testTag("theme_swatch_$swatchHex"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isChosen) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = "Dipilih",
                                                        tint = HexColorUtils.bestOnColor(swatchColor),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
    
                                    // Visual Spectrum Hue Bar + Sliders
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Spektrum Warna (Hue)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(16.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        ) {
                                            val spectrum = listOf(
                                                Color.Red, Color.Yellow, Color.Green,
                                                Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                            )
                                            drawRoundRect(
                                                brush = Brush.horizontalGradient(spectrum),
                                                cornerRadius = CornerRadius(12f, 12f)
                                            )
                                        }
                                        Slider(
                                            value = hue,
                                            onValueChange = { applyHsvSelection(it, saturation, brightness) },
                                            valueRange = 0f..360f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = activeParsedColor,
                                                activeTrackColor = activeParsedColor
                                            ),
                                            modifier = Modifier.testTag("theme_studio_hue_slider")
                                        )
    
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Saturasi (${(saturation * 100).toInt()}%)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Slider(
                                                    value = saturation,
                                                    onValueChange = { applyHsvSelection(hue, it, brightness) },
                                                    valueRange = 0.05f..1f
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Kecerahan (${(brightness * 100).toInt()}%)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Slider(
                                                    value = brightness,
                                                    onValueChange = { applyHsvSelection(hue, saturation, it) },
                                                    valueRange = 0.12f..1f
                                                )
                                            }
                                        }
                                    }
    
                                    // HEX Input with strict validation
                                    GlassInput(
                                        value = activeHexInput,
                                        onValueChange = { typed ->
                                            val normalized = HexColorUtils.normalizeInput(typed)
                                            if (colorTarget == CustomColorTarget.ACCENT) {
                                                accentHexInput = normalized
                                                if (HexColorUtils.isValidHex(normalized)) {
                                                    updateDraftWithHex(normalized, backgroundHexInput)
                                                }
                                            } else {
                                                backgroundHexInput = normalized
                                                if (HexColorUtils.isValidHex(normalized)) {
                                                    updateDraftWithHex(accentHexInput, normalized)
                                                }
                                            }
                                        },
                                        label = "Kode HEX (${colorTarget.label})",
                                        placeholder = "#365E52",
                                        isError = !isCurrentHexValid,
                                        supportingText = if (isCurrentHexValid) {
                                            "Format HEX valid (#RRGGBB)"
                                        } else {
                                            "Format HEX tidak valid. Masukkan 6 karakter hex, contoh #365E52"
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(activeParsedColor)
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            )
                                        },
                                        modifier = Modifier.testTag("theme_studio_hex_input")
                                    )
    
                                    // Automatic Contrast & Readability Status
                                    val textContrast = HexColorUtils.contrastRatio(draftTokens.textPrimary, draftTokens.surface)
                                    val primaryContrast = HexColorUtils.contrastRatio(draftTokens.onPrimary, draftTokens.primary)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "Perlindungan keterbacaan aktif • Kontras teks %.1f:1, tombol %.1f:1",
                                                textContrast,
                                                primaryContrast
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
    
    
                    }

                    // 5. REDUCE MOTION ACCESSIBILITY OPTION
                    item(key = "reduce_motion_toggle") {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Kurangi Animasi (Reduce Motion)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Membuat transisi halaman, kartu, dan pergantian tema instan tanpa efek gerak",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = draftConfig.reduceMotion,
                                    onCheckedChange = { draftConfig = draftConfig.copy(reduceMotion = it) },
                                    modifier = Modifier.testTag("theme_studio_reduce_motion_switch")
                                )
                            }
                        }
                    }

                    // 6. ACTION BUTTONS: TERAPKAN, SIMPAN, RESET
                    item(key = "actions") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassButton(
                                text = "Terapkan Tema",
                                icon = Icons.Filled.Check,
                                enabled = isAccentHexValid && isBackgroundHexValid,
                                style = GlassButtonStyle.PRIMARY,
                                onClick = {
                                    onApplyThemeConfig(draftConfig)
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar("Tema berhasil diterapkan ke seluruh aplikasi.")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("theme_studio_apply_button")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
                                    text = "Simpan Tema",
                                    icon = Icons.Outlined.Save,
                                    enabled = isAccentHexValid && isBackgroundHexValid,
                                    style = GlassButtonStyle.TONAL,
                                    onClick = {
                                        val pHex = if (HexColorUtils.isValidHex(accentHexInput)) {
                                            accentHexInput.uppercase()
                                        } else {
                                            HexColorUtils.toHexString(draftTokens.primary)
                                        }
                                        val bgHex = if (HexColorUtils.isValidHex(backgroundHexInput)) {
                                            backgroundHexInput.uppercase()
                                        } else {
                                            HexColorUtils.toHexString(draftTokens.background)
                                        }
                                        val slot = SavedCustomThemeSlot(
                                            name = "Palet Kustom",
                                            primaryHex = pHex,
                                            backgroundHex = bgHex
                                        )
                                        draftConfig = draftConfig.copy(savedCustomSlot = slot)
                                        onSaveCustomThemeSlot(slot)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar("Kombinasi warna disimpan ke slot Tema Tersimpan.")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_studio_save_button")
                                )

                                GlassButton(
                                    text = "Reset Tema",
                                    icon = Icons.Outlined.RestartAlt,
                                    style = GlassButtonStyle.SECONDARY,
                                    onClick = {
                                        val defaultTokens = ThemeEngine.presetTokensFor(
                                            ThemePresetId.SAGE_GREEN,
                                            effectivePreviewDark
                                        )
                                        accentHexInput = HexColorUtils.toHexString(defaultTokens.primary)
                                        backgroundHexInput = HexColorUtils.toHexString(defaultTokens.background)
                                        draftConfig = ThemeStudioConfig(savedCustomSlot = draftConfig.savedCustomSlot)
                                        onResetThemeStudio()
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar("Tema dikembalikan ke Sage Green default.")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_studio_reset_button")
                                )
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .testTag("theme_studio_bottom_spacer")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveThemePreviewSection(
    draftConfig: ThemeStudioConfig,
    hasUnappliedChanges: Boolean
) {
    // Nested IslamicAppTheme scopes the live preview strictly to this preview card
    // until user taps "Terapkan Tema".
    IslamicAppTheme(themeConfig = draftConfig) {
        val glass = LocalLiquidGlassPalette.current
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(listOf(glass.glassBorderStart, glass.glassBorderEnd)),
                    shape = RoundedCornerShape(26.dp)
                )
                .testTag("theme_studio_live_preview")
        ) {
            LiquidGlassBackdrop(modifier = Modifier.matchParentSize()) {}
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Live Theme Preview",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (hasUnappliedChanges) {
                                "Pratinjau langsung — tekan Terapkan untuk menyimpan"
                            } else {
                                "Tampilan tema saat ini (${draftConfig.activePreset.displayName})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LiquidGlassPill(
                        text = if (draftConfig.useCustomColors) "Kustom" else draftConfig.activePreset.displayName
                    )
                }

                // Miniature Glass Prayer Card inside Preview
                GlassCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Assalamu'alaikum",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Magrib • 18:04 WIB (-01:12:08)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        GlassProgressBar(progress = 0.68f, height = 8.dp)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(
                                text = "Lanjut Baca",
                                onClick = {},
                                style = GlassButtonStyle.PRIMARY,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            )
                            GlassButton(
                                text = "Dzikir",
                                onClick = {},
                                style = GlassButtonStyle.TONAL,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Miniature Glass Navigation Bar Preview
                GlassNavigationBar(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Triple(Icons.Filled.Home, "Beranda", true),
                        Triple(Icons.AutoMirrored.Outlined.MenuBook, "Al-Qur'an", false),
                        Triple(Icons.Outlined.Explore, "Ibadah", false)
                    ).forEach { (icon, title, active) ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (active) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) {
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
    }
}

@Composable
private fun PresetOptionCard(
    preset: ThemePresetId,
    darkPreview: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = remember(preset, darkPreview) {
        ThemeEngine.presetTokensFor(preset, darkPreview)
    }
    val shape = RoundedCornerShape(18.dp)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                }
            )
            .border(width = if (selected) 1.5.dp else 1.dp, color = borderColor, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(12.dp)
            .testTag("theme_preset_${preset.storageValue}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Color cluster preview
        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            listOf(tokens.background, tokens.primary, tokens.secondary, tokens.accent).forEach { color ->
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Aktif",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
