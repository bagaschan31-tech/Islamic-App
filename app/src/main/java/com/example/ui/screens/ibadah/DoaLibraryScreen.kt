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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.AmiriFontFamily
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassSearchBar
import com.example.core.designsystem.GlassTab
import com.example.core.designsystem.GlassTabRow
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.model.DoaBookmarkItem
import com.example.core.model.DoaCategory
import com.example.core.model.DoaHistoryItem
import com.example.core.model.DoaItem
import com.example.core.model.DzikirFavoriteItem
import com.example.core.model.DzikirMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DoaLibraryScreen(
    featuredOnly: Boolean,
    onOpenDoaDetail: (doaId: String) -> Unit,
    onOpenDzikir: (DzikirMode) -> Unit,
    onBack: () -> Unit,
    viewModel: DoaViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(featuredOnly) {
        viewModel.initFeaturedMode(featuredOnly)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredDoas by viewModel.filteredDoas.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val dzikirFavorites by viewModel.dzikirFavorites.collectAsStateWithLifecycle()

    val bookmarkedIds = bookmarks.map { it.doaId }.toSet()

    LiquidGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("screen_doa_library"),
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
                        modifier = Modifier.testTag("doa_library_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.doa_library_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "17 kategori doa harian & doa pilihan Al-Qur'an/Hadis",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Sub-tabs
                    item {
                        DoaLibraryTabSwitcher(
                            activeTab = uiState.activeTab,
                            favoriteCount = bookmarks.size + dzikirFavorites.size,
                            onSelectTab = viewModel::selectTab
                        )
                    }

                    when (uiState.activeTab) {
                        DoaLibraryTab.ALL, DoaLibraryTab.FEATURED -> {
                            item {
                                GlassSearchBar(
                                    query = uiState.searchQuery,
                                    onQueryChange = viewModel::onSearchQueryChange,
                                    placeholder = stringResource(R.string.doa_search_hint),
                                    modifier = Modifier.testTag("doa_search_input")
                                )
                            }

                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = uiState.selectedCategory == null,
                                            onClick = { viewModel.selectCategory(null) },
                                            label = { Text("Semua Kategori (17)") }
                                        )
                                    }
                                    items(DoaCategory.entries) { cat ->
                                        FilterChip(
                                            selected = uiState.selectedCategory == cat,
                                            onClick = { viewModel.selectCategory(cat) },
                                            label = { Text(cat.displayName) }
                                        )
                                    }
                                }
                            }

                            if (filteredDoas.isEmpty()) {
                                item {
                                    DoaEmptyStateCard(
                                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                                        title = "Doa Tidak Ditemukan",
                                        description = "Coba ubah kata kunci pencarian atau pilih semua kategori."
                                    )
                                }
                            } else {
                                items(
                                    items = filteredDoas,
                                    key = { it.id }
                                ) { doa ->
                                    DoaListCard(
                                        doa = doa,
                                        isBookmarked = doa.id in bookmarkedIds,
                                        onToggleBookmark = { viewModel.toggleDoaBookmark(doa) },
                                        onClick = { onOpenDoaDetail(doa.id) }
                                    )
                                }
                            }
                        }

                        DoaLibraryTab.FAVORITES -> {
                            if (bookmarks.isEmpty() && dzikirFavorites.isEmpty()) {
                                item {
                                    DoaEmptyStateCard(
                                        icon = Icons.Outlined.BookmarkBorder,
                                        title = "Belum Ada Doa atau Dzikir Favorit",
                                        description = "Ketuk ikon bookmark pada doa atau ikon hati pada bacaan dzikir untuk menyimpannya di sini."
                                    )
                                }
                            } else {
                                if (bookmarks.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "Doa Favorit (${bookmarks.size})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    items(bookmarks, key = { it.doaId }) { bm ->
                                        DoaBookmarkRowCard(
                                            bookmark = bm,
                                            onOpen = { onOpenDoaDetail(bm.doaId) },
                                            onDelete = { viewModel.removeDoaBookmark(bm.doaId) }
                                        )
                                    }
                                }
                                if (dzikirFavorites.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "Dzikir Favorit (${dzikirFavorites.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                    items(dzikirFavorites, key = { it.itemKey }) { fav ->
                                        DzikirFavoriteRowCard(
                                            favorite = fav,
                                            onOpenMode = { onOpenDzikir(fav.mode) }
                                        )
                                    }
                                }
                            }
                        }

                        DoaLibraryTab.HISTORY -> {
                            if (history.isEmpty()) {
                                item {
                                    DoaEmptyStateCard(
                                        icon = Icons.Outlined.History,
                                        title = "Belum Ada Riwayat Doa",
                                        description = "Doa yang Anda buka akan tercatat secara lokal di halaman ini."
                                    )
                                }
                            } else {
                                items(history, key = { it.doaId }) { item ->
                                    DoaHistoryRowCard(
                                        item = item,
                                        onClick = { onOpenDoaDetail(item.doaId) }
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}

@Composable
private fun DoaLibraryTabSwitcher(
    activeTab: DoaLibraryTab,
    favoriteCount: Int,
    onSelectTab: (DoaLibraryTab) -> Unit
) {
    GlassTabRow {
        val tabs = listOf(
            DoaLibraryTab.ALL to "Semua",
            DoaLibraryTab.FEATURED to "Pilihan",
            DoaLibraryTab.FAVORITES to if (favoriteCount > 0) "Favorit ($favoriteCount)" else "Favorit",
            DoaLibraryTab.HISTORY to "Riwayat"
        )
        tabs.forEach { (tab, label) ->
            GlassTab(
                label = label,
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("doa_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun DoaListCard(
    doa: DoaItem,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doa_card_${doa.id}"),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    LiquidGlassPill(text = doa.category.displayName)
                    if (doa.isFeatured) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Doa Pilihan",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("doa_bookmark_toggle_${doa.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Bookmark doa",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = doa.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = doa.arabicText,
                    fontFamily = AmiriFontFamily,
                    fontSize = 21.sp,
                    lineHeight = 36.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = doa.translation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "Sumber: ${doa.reference}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun DoaBookmarkRowCard(
    bookmark: DoaBookmarkItem,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        onClick = onOpen
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(text = bookmark.categoryName, icon = Icons.Filled.Bookmark)
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.quran_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            Text(bookmark.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = bookmark.translation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DzikirFavoriteRowCard(
    favorite: DzikirFavoriteItem,
    onOpenMode: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        onClick = onOpenMode
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LiquidGlassPill(
                text = favorite.mode.displayName,
                icon = Icons.Outlined.FavoriteBorder
            )
            Text(favorite.title, style = MaterialTheme.typography.titleMedium)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = favorite.arabicText,
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 34.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                text = "Sumber: ${favorite.reference}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun DoaHistoryRowCard(
    item: DoaHistoryItem,
    onClick: () -> Unit
) {
    val dateStr = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID"))
        .format(Date(item.openedAt))
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${item.categoryName} • $dateStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("Buka →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun DoaEmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
