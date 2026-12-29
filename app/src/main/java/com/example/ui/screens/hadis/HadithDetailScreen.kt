package com.example.ui.screens.hadis

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.GlassBottomSheet
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LiquidGlassSkeleton
import com.example.core.model.ArabicFontChoice
import com.example.core.model.HadithItem
import com.example.ui.screens.quran.resolveArabicFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HadithDetailScreen(
    bookKey: String,
    hadithNumber: String,
    onBack: () -> Unit,
    viewModel: HadithDetailViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isBookmarked by viewModel.isBookmarked.collectAsStateWithLifecycle()

    var showTextSettings by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(bookKey, hadithNumber) {
        viewModel.loadHadith(bookKey, hadithNumber)
    }

    if (showTextSettings) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        GlassBottomSheet(
            onDismissRequest = { showTextSettings = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Pengaturan Tampilan Hadis", style = MaterialTheme.typography.titleLarge)

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ukuran Teks Arab", style = MaterialTheme.typography.titleSmall)
                        Text("${settings.arabicFontSizeSp.toInt()} sp", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.arabicFontSizeSp,
                        onValueChange = viewModel::updateArabicSize,
                        valueRange = 18f..38f
                    )
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ukuran Terjemahan", style = MaterialTheme.typography.titleSmall)
                        Text("${settings.translationFontSizeSp.toInt()} sp", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.translationFontSizeSp,
                        onValueChange = viewModel::updateTranslationSize,
                        valueRange = 12f..22f
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Jenis Font Arab", style = MaterialTheme.typography.titleSmall)
                    ArabicFontChoice.entries.forEach { font ->
                        val selected = settings.arabicFont == font
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .clickable { viewModel.updateArabicFont(font) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(font.displayName, style = MaterialTheme.typography.bodyMedium)
                            if (selected) {
                                Text("Aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    LiquidGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("screen_hadith_detail"),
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
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("hadith_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.hadith?.bookName ?: bookKey,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Hadis #$hadithNumber",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        uiState.hadith?.let { hadith ->
                            IconButton(
                                onClick = viewModel::toggleBookmark,
                                modifier = Modifier.testTag("hadith_detail_bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Bookmark hadis",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    copyHadithToClipboard(context, hadith)
                                },
                                modifier = Modifier.testTag("hadith_detail_copy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Salin hadis"
                                )
                            }
                            IconButton(
                                onClick = {
                                    shareHadith(context, hadith)
                                },
                                modifier = Modifier.testTag("hadith_detail_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Bagikan hadis"
                                )
                            }
                            IconButton(
                                onClick = { showTextSettings = true },
                                modifier = Modifier.testTag("hadith_detail_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Pengaturan teks"
                                )
                            }
                        }
                    }

                    when {
                        uiState.isLoading -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(), height = 36.dp)
                                        LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(), height = 36.dp)
                                        LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(0.8f), height = 20.dp)
                                    }
                                }
                            }
                        }

                        uiState.errorMessage != null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(38.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = uiState.errorMessage!!,
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = { viewModel.loadHadith(bookKey, hadithNumber, forceRefresh = true) }
                                        ) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(stringResource(R.string.quran_retry))
                                        }
                                    }
                                }
                            }
                        }

                        uiState.hadith != null -> {
                            HadithDetailContent(
                                hadith = uiState.hadith!!,
                                arabicFont = settings.arabicFont,
                                arabicFontSizeSp = settings.arabicFontSizeSp,
                                translationFontSizeSp = settings.translationFontSizeSp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HadithDetailContent(
    hadith: HadithItem,
    arabicFont: ArabicFontChoice,
    arabicFontSizeSp: Float,
    translationFontSizeSp: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Metadata header card
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${hadith.bookName} • Hadis #${hadith.hadithNumber}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (hadith.sectionTitle.isNotBlank()) {
                    Text(
                        text = "Bab: ${hadith.sectionTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hadith.arabicNumber.isNotBlank()) {
                        LiquidGlassPill(text = "No. Arab: ${hadith.arabicNumber}")
                    }
                    if (hadith.referenceBook != null && hadith.referenceHadith != null) {
                        LiquidGlassPill(text = "Ref: Kitab ${hadith.referenceBook}, Hadis ${hadith.referenceHadith}")
                    }
                }
            }
        }

        // Arabic Text Card (High-contrast surface, explicit RTL, full text)
        if (hadith.arabicText.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hadith_detail_arabic_card")
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(22.dp)
                    ),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassPill(
                        text = "Teks Arab (${hadith.arabicSource ?: "API"})"
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = hadith.arabicText,
                            fontFamily = resolveArabicFontFamily(arabicFont),
                            fontSize = arabicFontSizeSp.sp,
                            lineHeight = (arabicFontSizeSp * 1.90f).sp,
                            textAlign = TextAlign.Start,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Indonesian Translation Card (or honest unavailability notice + English fallback if present)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hadith_detail_translation_card")
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(22.dp)
                ),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hadith.indonesianText.isNotBlank()) {
                    LiquidGlassPill(
                        text = "Terjemahan Bahasa Indonesia (${hadith.indonesianSource ?: "fawazahmed0/hadith-api"})"
                    )
                    Text(
                        text = hadith.indonesianText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = translationFontSizeSp.sp,
                            lineHeight = (translationFontSizeSp * 1.6f).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    LiquidGlassPill(
                        text = "Bahasa Indonesia Belum Tersedia",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.hadis_no_indonesian_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hadith.englishText.isNotBlank()) {
                        LiquidGlassPill(
                            text = "Teks Bahasa Inggris (${hadith.englishSource ?: "fawazahmed0/hadith-api"})",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = hadith.englishText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = translationFontSizeSp.sp,
                                lineHeight = (translationFontSizeSp * 1.6f).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Grades, Narrator & Source Info Card
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Informasi Derajat, Perawi & Sumber",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (hadith.grades.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        hadith.grades.forEach { g ->
                            val label = if (g.scholarName.isNotBlank()) {
                                "${g.scholarName}: ${g.grade}"
                            } else {
                                g.grade
                            }
                            LiquidGlassPill(
                                text = label,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.hadis_no_grade_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = stringResource(R.string.hadis_no_narrator_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Sumber Data: ${hadith.sourceLabel} (jsDelivr CDN)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

private fun buildShareContent(hadith: HadithItem): String = buildString {
    append("${hadith.bookName} — Hadis #${hadith.hadithNumber}\n")
    if (hadith.sectionTitle.isNotBlank()) {
        append("Bab: ${hadith.sectionTitle}\n")
    }
    append("\n")
    if (hadith.arabicText.isNotBlank()) {
        append("${hadith.arabicText}\n\n")
    }
    val translation = hadith.bestTranslationText
    if (translation.isNotBlank()) {
        append("\"$translation\"\n")
        append("(${hadith.bestTranslationLanguageLabel})\n\n")
    }
    append("Sumber: ${hadith.sourceLabel}\n— Islamic App")
}

private fun copyHadithToClipboard(context: Context, hadith: HadithItem) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Hadis ${hadith.bookName} #${hadith.hadithNumber}", buildShareContent(hadith))
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, context.getString(R.string.hadis_share_copied), Toast.LENGTH_SHORT).show()
}

private fun shareHadith(context: Context, hadith: HadithItem) {
    val text = buildShareContent(hadith)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Bagikan Hadis"))
    }.onFailure {
        copyHadithToClipboard(context, hadith)
    }
}
