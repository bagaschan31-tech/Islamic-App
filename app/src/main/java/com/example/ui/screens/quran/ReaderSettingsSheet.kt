package com.example.ui.screens.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.designsystem.AmiriFontFamily
import com.example.core.designsystem.GlassBottomSheet
import com.example.core.designsystem.NotoNaskhArabicFontFamily
import com.example.core.designsystem.ScheherazadeNewFontFamily
import com.example.core.model.ArabicFontChoice
import com.example.core.model.QuranReaderSettings
import com.example.core.model.ReaderThemeOverride
import com.example.core.model.ReciterOption
import com.example.core.model.TafsirSourceOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSettingsSheet(
    settings: QuranReaderSettings,
    onDismiss: () -> Unit,
    onArabicFontSizeChange: (Float) -> Unit,
    onTranslationFontSizeChange: (Float) -> Unit,
    onArabicFontChange: (ArabicFontChoice) -> Unit,
    onVerseSpacingChange: (Float) -> Unit,
    onShowTranslationChange: (Boolean) -> Unit,
    onShowTransliterationChange: (Boolean) -> Unit,
    onTranslationOnlyChange: (Boolean) -> Unit,
    onReaderThemeChange: (ReaderThemeOverride) -> Unit,
    onReciterChange: (ReciterOption) -> Unit,
    onFocusModeChange: (Boolean) -> Unit = {},
    onFullScreenModeChange: (Boolean) -> Unit = {},
    onShowTajweedChange: (Boolean) -> Unit = {},
    onAutoAdvanceAudioChange: (Boolean) -> Unit = {},
    onPreferredTafsirChange: (TafsirSourceOption) -> Unit = {},
    onOpenTajweedLegend: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.quran_settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Live Arabic preview box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    .padding(16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = stringResource(R.string.quran_bismillah_text),
                        fontFamily = resolveArabicFontFamily(settings.arabicFont),
                        fontSize = settings.arabicFontSizeSp.sp,
                        lineHeight = (settings.arabicFontSizeSp * 1.75f).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Arabic Font Size
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.quran_settings_arabic_size),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${settings.arabicFontSizeSp.toInt()} sp",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.arabicFontSizeSp,
                    onValueChange = onArabicFontSizeChange,
                    valueRange = 20f..44f
                )
            }

            // Translation Font Size
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.quran_settings_translation_size),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${settings.translationFontSizeSp.toInt()} sp",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.translationFontSizeSp,
                    onValueChange = onTranslationFontSizeChange,
                    valueRange = 12f..22f
                )
            }

            // Verse Spacing
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.quran_settings_verse_spacing),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${settings.verseSpacingDp.toInt()} dp",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.verseSpacingDp,
                    onValueChange = onVerseSpacingChange,
                    valueRange = 8f..28f
                )
            }

            // Arabic Font Family
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.quran_settings_arabic_font),
                    style = MaterialTheme.typography.titleSmall
                )
                ArabicFontChoice.entries.forEach { fontChoice ->
                    ChoicePillRow(
                        label = fontChoice.displayName,
                        selected = settings.arabicFont == fontChoice,
                        onClick = { onArabicFontChange(fontChoice) }
                    )
                }
            }

            // Display & Pro Reader Toggles
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tampilan & Mode Baca Pro",
                    style = MaterialTheme.typography.titleSmall
                )
                SettingSwitchRow(
                    title = stringResource(R.string.quran_settings_focus_mode),
                    checked = settings.focusMode,
                    onCheckedChange = onFocusModeChange,
                    testTag = "setting_switch_focus_mode"
                )
                SettingSwitchRow(
                    title = stringResource(R.string.quran_settings_fullscreen_mode),
                    checked = settings.fullScreenMode,
                    onCheckedChange = onFullScreenModeChange,
                    testTag = "setting_switch_fullscreen"
                )
                SettingSwitchRow(
                    title = stringResource(R.string.quran_settings_show_tajweed),
                    checked = settings.showTajweed,
                    onCheckedChange = onShowTajweedChange,
                    testTag = "setting_switch_tajweed"
                )
                OutlinedButton(
                    onClick = onOpenTajweedLegend,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setting_tajweed_legend_button")
                ) {
                    Text(stringResource(R.string.quran_tajweed_legend_button))
                }
                SettingSwitchRow(
                    title = stringResource(R.string.quran_settings_show_translation),
                    checked = settings.showTranslation,
                    onCheckedChange = onShowTranslationChange
                )
                SettingSwitchRow(
                    title = stringResource(R.string.quran_settings_show_transliteration),
                    checked = settings.showTransliteration,
                    onCheckedChange = onShowTransliterationChange
                )
                SettingSwitchRow(
                    title = stringResource(R.string.quran_settings_translation_only),
                    checked = settings.translationOnlyMode,
                    onCheckedChange = onTranslationOnlyChange
                )
                SettingSwitchRow(
                    title = stringResource(R.string.quran_settings_auto_advance_audio),
                    checked = settings.autoAdvanceAudio,
                    onCheckedChange = onAutoAdvanceAudioChange,
                    testTag = "setting_switch_auto_advance"
                )
            }

            // Preferred Tafsir Source
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.quran_settings_tafsir_source),
                    style = MaterialTheme.typography.titleSmall
                )
                TafsirSourceOption.entries.forEach { source ->
                    ChoicePillRow(
                        label = source.displayName,
                        selected = settings.preferredTafsirSourceKey == source.key,
                        onClick = { onPreferredTafsirChange(source) }
                    )
                }
            }

            // Reader Theme Override
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.quran_settings_reader_theme),
                    style = MaterialTheme.typography.titleSmall
                )
                ReaderThemeOverride.entries.forEach { mode ->
                    ChoicePillRow(
                        label = mode.displayName,
                        selected = settings.readerTheme == mode,
                        onClick = { onReaderThemeChange(mode) }
                    )
                }
            }

            // Reciter selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.quran_settings_reciter),
                    style = MaterialTheme.typography.titleSmall
                )
                ReciterOption.entries.forEach { reciter ->
                    ChoicePillRow(
                        label = reciter.displayName,
                        selected = settings.reciter == reciter,
                        onClick = { onReciterChange(reciter) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun ChoicePillRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Text(
                text = "Aktif",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

fun resolveArabicFontFamily(choice: ArabicFontChoice) = when (choice) {
    ArabicFontChoice.AMIRI -> AmiriFontFamily
    ArabicFontChoice.SCHEHERAZADE -> ScheherazadeNewFontFamily
    ArabicFontChoice.NOTO_NASKH -> NotoNaskhArabicFontFamily
}
