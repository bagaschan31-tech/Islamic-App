package com.example.ui.screens.ibadah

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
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
import com.example.core.model.ArabicFontChoice
import com.example.core.model.DoaItem
import com.example.data.ibadah.IbadahContentCatalog
import com.example.ui.screens.quran.resolveArabicFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoaDetailScreen(
    doaId: String,
    onBack: () -> Unit,
    viewModel: DoaViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val doa = remember(doaId) { IbadahContentCatalog.getDoaById(doaId) }
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isBookmarked = bookmarks.any { it.doaId == doaId }

    val context = LocalContext.current
    var showTextSettings by remember { mutableStateOf(false) }

    LaunchedEffect(doa) {
        if (doa != null) {
            viewModel.recordDoaOpened(doa)
        }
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
                Text("Pengaturan Tampilan Doa", style = MaterialTheme.typography.titleLarge)

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ukuran Teks Arab", style = MaterialTheme.typography.titleSmall)
                        Text("${settings.doaArabicFontSizeSp.toInt()} sp", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.doaArabicFontSizeSp,
                        onValueChange = viewModel::updateDoaArabicSize,
                        valueRange = 18f..38f
                    )
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ukuran Terjemahan", style = MaterialTheme.typography.titleSmall)
                        Text("${settings.doaTranslationFontSizeSp.toInt()} sp", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = settings.doaTranslationFontSizeSp,
                        onValueChange = viewModel::updateDoaTranslationSize,
                        valueRange = 12f..22f
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Jenis Font Arab", style = MaterialTheme.typography.titleSmall)
                    ArabicFontChoice.entries.forEach { font ->
                        val selected = settings.doaArabicFont == font
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .clickable { viewModel.updateDoaArabicFont(font) }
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
                    .testTag("screen_doa_detail"),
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
                            modifier = Modifier.testTag("doa_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = doa?.title ?: "Detail Doa",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = doa?.category?.displayName ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (doa != null) {
                            IconButton(
                                onClick = { viewModel.toggleDoaBookmark(doa) },
                                modifier = Modifier.testTag("doa_detail_bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Bookmark doa",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { copyDoaToClipboard(context, doa) },
                                modifier = Modifier.testTag("doa_detail_copy_button")
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Salin teks doa")
                            }
                            IconButton(
                                onClick = { shareDoa(context, doa) },
                                modifier = Modifier.testTag("doa_detail_share_button")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Bagikan doa")
                            }
                            IconButton(
                                onClick = { showTextSettings = true },
                                modifier = Modifier.testTag("doa_detail_settings_button")
                            ) {
                                Icon(Icons.Outlined.Tune, contentDescription = "Pengaturan tulisan")
                            }
                        }
                    }

                    if (doa == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Doa tidak ditemukan.", style = MaterialTheme.typography.bodyLarge)
                        }
                    } else {
                        DoaDetailContent(
                            doa = doa,
                            arabicFont = settings.doaArabicFont,
                            arabicFontSizeSp = settings.doaArabicFontSizeSp,
                            translationFontSizeSp = settings.doaTranslationFontSizeSp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DoaDetailContent(
    doa: DoaItem,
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
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassPill(text = doa.category.displayName)
                Text(
                    text = doa.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Arabic Text
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("doa_detail_arabic_card")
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
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = doa.arabicText,
                        fontFamily = resolveArabicFontFamily(arabicFont),
                        fontSize = arabicFontSizeSp.sp,
                        lineHeight = (arabicFontSizeSp * 1.90f).sp,
                        textAlign = TextAlign.Start,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = doa.transliteration,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Translation & Reference
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("doa_detail_translation_card")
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
                LiquidGlassPill(text = "Arti & Terjemahan")
                Text(
                    text = doa.translation,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = translationFontSizeSp.sp,
                        lineHeight = (translationFontSizeSp * 1.6f).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Referensi: ${doa.reference}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                doa.notes?.let { note ->
                    Text(
                        text = "Catatan: $note",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

private fun buildDoaShareText(doa: DoaItem): String = buildString {
    append("${doa.title}\n")
    append("${doa.category.displayName}\n\n")
    append("${doa.arabicText}\n\n")
    append("${doa.transliteration}\n\n")
    append("Artinya: \"${doa.translation}\"\n\n")
    append("Referensi: ${doa.reference}\n— Islamic App")
}

private fun copyDoaToClipboard(context: Context, doa: DoaItem) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(doa.title, buildDoaShareText(doa))
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, context.getString(R.string.doa_share_copied), Toast.LENGTH_SHORT).show()
}

private fun shareDoa(context: Context, doa: DoaItem) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, buildDoaShareText(doa))
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Bagikan Doa"))
    }.onFailure {
        copyDoaToClipboard(context, doa)
    }
}
