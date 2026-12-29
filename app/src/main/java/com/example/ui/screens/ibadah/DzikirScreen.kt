package com.example.ui.screens.ibadah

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.DzikirItem
import com.example.core.model.DzikirItemProgress
import com.example.core.model.DzikirMode
import com.example.data.repository.IbadahRepository

@Composable
fun DzikirScreen(
    mode: DzikirMode,
    onBack: () -> Unit,
    viewModel: DzikirViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val items by viewModel.items.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentIndex.collectAsStateWithLifecycle()
    val progressMap by viewModel.progressMap.collectAsStateWithLifecycle()
    val favoriteKeys by viewModel.favoriteKeys.collectAsStateWithLifecycle()

    var showResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(mode) {
        viewModel.setMode(mode)
    }

    LaunchedEffect(progressMap) {
        viewModel.resumeFirstIncompleteIfNeeded(progressMap)
    }

    if (showResetConfirm) {
        GlassDialog(
            onDismissRequest = { showResetConfirm = false },
            title = stringResource(R.string.dzikir_reset_confirm_title),
            confirmButton = {
                GlassButton(
                    text = "Reset",
                    onClick = {
                        viewModel.resetSession()
                        showResetConfirm = false
                    },
                    modifier = Modifier.testTag("dzikir_confirm_reset_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.quran_cancel))
                }
            }
        ) {
            Text(stringResource(R.string.dzikir_reset_confirm_desc))
        }
    }

    LiquidGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("screen_dzikir_${mode.routeArg}"),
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
                        modifier = Modifier.testTag("dzikir_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mode.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = mode.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = "Reset sesi dzikir",
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("dzikir_reset_button")
                    )
                }

                DzikirSessionContent(
                    mode = mode,
                    items = items,
                    currentIndex = currentIndex,
                    progressMap = progressMap,
                    favoriteKeys = favoriteKeys,
                    onSelectIndex = viewModel::selectIndex,
                    onIncrementItem = viewModel::incrementItem,
                    onToggleComplete = viewModel::toggleItemCompleted,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onPrevious = viewModel::goPrevious,
                    onNext = viewModel::goNext
                )
            }
        }
    }
}

@Composable
fun DzikirSessionContent(
    mode: DzikirMode,
    items: List<DzikirItem>,
    currentIndex: Int,
    progressMap: Map<String, DzikirItemProgress>,
    favoriteKeys: Set<String>,
    onSelectIndex: (Int) -> Unit,
    onIncrementItem: (DzikirItem) -> Unit,
    onToggleComplete: (DzikirItem, Boolean) -> Unit,
    onToggleFavorite: (DzikirItem) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedCount = items.count { progressMap[it.id]?.isCompleted == true }
    val sessionProgress = if (items.isNotEmpty()) {
        completedCount.toFloat() / items.size.toFloat()
    } else 0f

    val safeIndex = currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val currentItem = items.getOrNull(safeIndex) ?: return
    val itemProgress = progressMap[currentItem.id]
    val currentCount = itemProgress?.currentCount ?: 0
    val isItemCompleted = itemProgress?.isCompleted == true
    val isFavorite = IbadahRepository.dzikirFavoriteKey(mode, currentItem.id) in favoriteKeys

    Column(
        modifier = modifier
            .widthIn(max = 760.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Overall session progress card
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.56f),
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progres Sesi ($completedCount / ${items.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (completedCount == items.size && items.isNotEmpty()) {
                        LiquidGlassPill(
                            text = "Sesi Selesai",
                            icon = Icons.Outlined.CheckCircle,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                GlassProgressBar(
                    progress = sessionProgress,
                    height = 8.dp
                )
            }
        }

        // Step selector strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(items) { index, item ->
                val done = progressMap[item.id]?.isCompleted == true
                val selected = index == safeIndex
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            when {
                                selected -> MaterialTheme.colorScheme.primary
                                done -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            }
                        )
                        .clickable { onSelectIndex(index) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (done) "${index + 1} ✓" else "${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = when {
                            selected -> MaterialTheme.colorScheme.onPrimary
                            done -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        // Active Dzikir Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        text = "Bacaan ${safeIndex + 1} dari ${items.size} • ${currentItem.targetCount}x"
                    )
                    IconButton(
                        onClick = { onToggleFavorite(currentItem) },
                        modifier = Modifier.testTag("dzikir_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favoritkan dzikir",
                            tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = currentItem.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = currentItem.arabicText,
                        fontFamily = AmiriFontFamily,
                        fontSize = 25.sp,
                        lineHeight = 44.sp,
                        textAlign = TextAlign.Start,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = currentItem.transliteration,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = currentItem.translation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Sumber: ${currentItem.reference}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                currentItem.sourceNote?.let { note ->
                    Text(
                        text = "Catatan sumber: $note",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Repetition Counter & Mark Complete Card
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = if (isItemCompleted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Penghitung Pengulangan", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "$currentCount / ${currentItem.targetCount} kali",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("dzikir_item_counter_text")
                        )
                    }
                    LiquidGlassPill(
                        text = if (isItemCompleted) "Selesai ✓" else "Belum selesai",
                        containerColor = if (isItemCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (isItemCompleted) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                GlassProgressBar(
                    progress = (currentCount.toFloat() / currentItem.targetCount.coerceAtLeast(1).toFloat())
                        .coerceIn(0f, 1f),
                    height = 8.dp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onIncrementItem(currentItem) },
                        enabled = currentCount < currentItem.targetCount,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dzikir_tap_count_button")
                    ) {
                        Icon(Icons.Outlined.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Hitung (+1)")
                    }

                    OutlinedButton(
                        onClick = { onToggleComplete(currentItem, isItemCompleted) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dzikir_mark_complete_button")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (isItemCompleted) "Batalkan" else "Tandai Selesai")
                    }
                }
            }
        }

        // Prev / Next navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onPrevious,
                enabled = safeIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("dzikir_prev_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Sebelumnya")
            }

            Button(
                onClick = onNext,
                enabled = safeIndex < items.lastIndex,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("dzikir_next_button")
            ) {
                Text("Berikutnya")
                Spacer(modifier = Modifier.size(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
