package com.example.ui.screens.hadis

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.AmiriFontFamily
import com.example.core.designsystem.GlassSearchBar
import com.example.core.designsystem.GlassTab
import com.example.core.designsystem.GlassTabRow
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LiquidGlassSkeleton
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.DailyHadithItem
import com.example.core.model.HadithBookmark
import com.example.core.model.HadithCollectionInfo
import com.example.core.model.HadithHistoryItem
import com.example.core.model.HadithSearchResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HadisScreen(
    isOnline: Boolean,
    contentBottomPadding: Dp,
    onOpenBook: (bookKey: String) -> Unit,
    onOpenHadithDetail: (bookKey: String, hadithNumber: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HadisViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredCollections by viewModel.filteredCollections.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val latestHistory by viewModel.latestHistory.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_hadis"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = contentBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.hadis_library_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        LiquidGlassPill(
                            text = stringResource(
                                if (isOnline) R.string.status_online else R.string.status_offline
                            ),
                            icon = if (isOnline) Icons.Outlined.Wifi else Icons.Outlined.WifiOff,
                            containerColor = if (isOnline) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                            },
                            contentColor = if (isOnline) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Text(
                        text = stringResource(R.string.hadis_library_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isOnline) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WifiOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.hadis_offline_cache_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Hadis Pilihan Hari Ini
            item {
                DailyHadithCard(
                    isLoading = uiState.isLoadingDaily,
                    dailyHadith = uiState.dailyHadith,
                    errorMessage = uiState.dailyError,
                    onRetry = { viewModel.loadDailyHadith(forceRefresh = true) },
                    onOpenDetail = { item ->
                        onOpenHadithDetail(item.hadith.bookKey, item.hadith.hadithNumber)
                    }
                )
            }

            // Terakhir Dibaca
            if (latestHistory != null) {
                item {
                    HadithHistoryBanner(
                        history = latestHistory!!,
                        onClick = {
                            onOpenHadithDetail(latestHistory!!.bookKey, latestHistory!!.hadithNumber)
                        }
                    )
                }
            }

            // Sub-tab switcher
            item {
                HadisSubTabSwitcher(
                    activeTab = uiState.activeSubTab,
                    bookmarkCount = bookmarks.size,
                    onSelectTab = viewModel::setActiveSubTab
                )
            }

            when (uiState.activeSubTab) {
                HadisSubTab.BOOKS -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassSearchBar(
                                query = uiState.bookFilterQuery,
                                onQueryChange = viewModel::onBookFilterQueryChange,
                                placeholder = "Filter nama kitab hadis…",
                                modifier = Modifier.testTag("hadis_book_filter_input")
                            )

                            val languageOptions = listOf("Semua", "Indonesia", "Arab", "Inggris")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(languageOptions) { lang ->
                                    FilterChip(
                                        selected = uiState.selectedLanguageFilter == lang,
                                        onClick = { viewModel.onLanguageFilterChange(lang) },
                                        label = { Text(lang) }
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.isLoadingCollections && filteredCollections.isEmpty()) {
                        items(5, contentType = { "hadith_collection_skeleton" }) {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(0.55f), height = 18.dp)
                                    LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(0.8f), height = 14.dp)
                                }
                            }
                        }
                    } else if (uiState.collectionsError != null && filteredCollections.isEmpty()) {
                        item(contentType = "hadith_error") {
                            HadisErrorRetryCard(
                                message = stringResource(R.string.hadis_load_error),
                                onRetry = { viewModel.loadCollections(forceRefresh = true) }
                            )
                        }
                    } else if (filteredCollections.isEmpty()) {
                        item(contentType = "hadith_empty") {
                            HadisEmptyCard(
                                icon = Icons.AutoMirrored.Outlined.MenuBook,
                                title = "Koleksi Tidak Ditemukan",
                                description = "Coba ubah filter bahasa atau kata kunci pencarian kitab."
                            )
                        }
                    } else {
                        items(
                            items = filteredCollections,
                            key = { it.bookKey },
                            contentType = { "hadith_collection_card" }
                        ) { collection ->
                            HadithCollectionCard(
                                collection = collection,
                                onClick = { onOpenBook(collection.bookKey) }
                            )
                        }

                        item {
                            Text(
                                text = stringResource(R.string.hadis_source_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                HadisSubTab.SEARCH -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassSearchBar(
                                query = uiState.searchQuery,
                                onQueryChange = viewModel::onSearchQueryChange,
                                placeholder = stringResource(R.string.hadis_search_hint),
                                onSearchSubmit = viewModel::submitSearch,
                                modifier = Modifier.testTag("hadis_search_input")
                            )

                            Text(
                                text = stringResource(R.string.hadis_search_scope_notice),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (uiState.isSearching) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    } else if (!uiState.hasSearched) {
                        item {
                            HadisEmptyCard(
                                icon = Icons.Outlined.AutoStories,
                                title = "Cari Hadis",
                                description = "Ketik kata kunci (Indonesia/Inggris/Arab), nomor hadis, atau format kitab:nomor seperti bukhari:1."
                            )
                        }
                    } else if (uiState.searchResults.isEmpty()) {
                        item {
                            HadisEmptyCard(
                                icon = Icons.Outlined.AutoStories,
                                title = stringResource(R.string.hadis_search_empty_title),
                                description = stringResource(R.string.hadis_search_empty_desc)
                            )
                        }
                    } else {
                        items(
                            items = uiState.searchResults,
                            key = { "${it.hadith.bookKey}:${it.hadith.hadithNumber}" }
                        ) { res ->
                            HadithSearchResultCard(
                                result = res,
                                onOpenDetail = {
                                    onOpenHadithDetail(res.hadith.bookKey, res.hadith.hadithNumber)
                                }
                            )
                        }
                    }
                }

                HadisSubTab.BOOKMARKS -> {
                    if (bookmarks.isEmpty()) {
                        item {
                            HadisEmptyCard(
                                icon = Icons.Outlined.BookmarkBorder,
                                title = stringResource(R.string.hadis_bookmarks_empty_title),
                                description = stringResource(R.string.hadis_bookmarks_empty_desc)
                            )
                        }
                    } else {
                        items(
                            items = bookmarks,
                            key = { it.id }
                        ) { bookmark ->
                            HadithBookmarkCard(
                                bookmark = bookmark,
                                onOpen = { onOpenHadithDetail(bookmark.bookKey, bookmark.hadithNumber) },
                                onDelete = { viewModel.deleteBookmark(bookmark.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyHadithCard(
    isLoading: Boolean,
    dailyHadith: DailyHadithItem?,
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenDetail: (DailyHadithItem) -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadis_daily_card"),
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.58f),
        onClick = dailyHadith?.let { item -> { onOpenDetail(item) } }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    text = stringResource(R.string.hadis_daily_title),
                    icon = Icons.Outlined.WbSunny,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.secondary
                )
                if (dailyHadith != null) {
                    Text(
                        text = "${dailyHadith.hadith.bookName} #${dailyHadith.hadith.hadithNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            val reduceMotion = LocalReduceMotion.current
            val dailyStage = when {
                isLoading && dailyHadith == null -> 0
                errorMessage != null && dailyHadith == null -> 1
                dailyHadith != null -> 2
                else -> 3
            }

            AnimatedContent(
                targetState = dailyStage,
                transitionSpec = {
                    if (reduceMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                    }
                },
                label = "dailyHadithCrossfade"
            ) { stage ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (stage) {
                        0 -> {
                            LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(), height = 22.dp)
                            LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(0.75f), height = 16.dp)
                            Text(
                                text = stringResource(R.string.hadis_daily_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }

                        1 -> {
                            Text(
                                text = stringResource(R.string.hadis_daily_error),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            TextButton(onClick = onRetry) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.quran_retry))
                            }
                        }

                        2 -> {
                            dailyHadith?.let { item ->
                                val h = item.hadith
                                if (h.arabicText.isNotBlank()) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = h.arabicText,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 20.sp,
                                            lineHeight = 34.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                val translation = h.bestTranslationText
                                if (translation.isNotBlank()) {
                                    Text(
                                        text = translation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.hadis_no_indonesian_notice),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }

                                Text(
                                    text = "Sumber: ${h.sourceLabel} • Ketuk untuk baca selengkapnya",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun HadithHistoryBanner(
    history: HadithHistoryItem,
    onClick: () -> Unit
) {
    val timeText = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID"))
        .format(Date(history.updatedAt))

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadis_last_read_banner"),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LiquidGlassPill(
                    text = stringResource(R.string.hadis_last_read_label),
                    icon = Icons.Outlined.History,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${history.bookName} • Hadis #${history.hadithNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "${history.sectionTitle} • $timeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(R.string.hadis_continue_reading),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun HadisSubTabSwitcher(
    activeTab: HadisSubTab,
    bookmarkCount: Int,
    onSelectTab: (HadisSubTab) -> Unit
) {
    GlassTabRow {
        val tabs = listOf(
            HadisSubTab.BOOKS to stringResource(R.string.hadis_tab_books),
            HadisSubTab.SEARCH to stringResource(R.string.hadis_tab_search),
            HadisSubTab.BOOKMARKS to if (bookmarkCount > 0) {
                "${stringResource(R.string.hadis_tab_bookmarks)} ($bookmarkCount)"
            } else {
                stringResource(R.string.hadis_tab_bookmarks)
            }
        )
        tabs.forEach { (tab, label) ->
            GlassTab(
                label = label,
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("hadis_subtab_${tab.name.lowercase()}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HadithCollectionCard(
    collection: HadithCollectionInfo,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadith_collection_${collection.bookKey}"),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = collection.name,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = collection.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val countText = if (collection.totalHadiths > 0) {
                            "Koleksi ${collection.bookKey} • ${collection.totalHadiths} Hadis"
                        } else {
                            "Koleksi ${collection.bookKey}"
                        }
                        Text(
                            text = countText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (collection.indonesianEdition != null) {
                    LiquidGlassPill(
                        text = "Indonesia",
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (collection.arabicEdition != null) {
                    LiquidGlassPill(
                        text = "Arab",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                if (collection.englishEdition != null) {
                    LiquidGlassPill(
                        text = "Inggris",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val otherLangCount = (collection.availableLanguages.size -
                    listOfNotNull(
                        collection.indonesianEdition,
                        collection.arabicEdition,
                        collection.englishEdition
                    ).size).coerceAtLeast(0)
                if (otherLangCount > 0) {
                    LiquidGlassPill(
                        text = "+$otherLangCount bahasa",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Sumber: ${collection.sourceLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HadithSearchResultCard(
    result: HadithSearchResult,
    onOpenDetail: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        onClick = onOpenDetail
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    text = "${result.hadith.bookName} #${result.hadith.hadithNumber}"
                )
                Text(
                    text = if (result.isFromLocalCache) "Cache Lokal" else "API",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = result.matchedSnippet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Buka Detail Hadis →",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun HadithBookmarkCard(
    bookmark: HadithBookmark,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
        .format(Date(bookmark.createdAt))

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadith_bookmark_${bookmark.bookKey}_${bookmark.hadithNumber}"),
        shape = RoundedCornerShape(20.dp),
        onClick = onOpen
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    text = "${bookmark.bookName} #${bookmark.hadithNumber}",
                    icon = Icons.Filled.Bookmark
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_hadith_bookmark_${bookmark.bookKey}_${bookmark.hadithNumber}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.quran_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (bookmark.arabicText.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = bookmark.arabicText,
                        fontFamily = AmiriFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 34.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (bookmark.translationText.isNotBlank()) {
                Text(
                    text = bookmark.translationText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Disimpan $dateStr • ${bookmark.sourceLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HadisErrorRetryCard(
    message: String,
    onRetry: () -> Unit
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
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Button(onClick = onRetry) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.quran_retry))
            }
        }
    }
}

@Composable
private fun HadisEmptyCard(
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
