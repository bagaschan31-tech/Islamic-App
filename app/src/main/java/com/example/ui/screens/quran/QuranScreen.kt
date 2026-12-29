package com.example.ui.screens.quran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TrackChanges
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassDialog
import com.example.core.designsystem.GlassInput
import com.example.core.designsystem.GlassSearchBar
import com.example.core.designsystem.GlassTab
import com.example.core.designsystem.GlassTabRow
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LiquidGlassSkeleton
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.AyahSearchResult
import com.example.core.model.KhatamPlan
import com.example.core.model.QuranBookmark
import com.example.core.model.ReadingHistoryItem
import com.example.core.model.SurahFilter
import com.example.core.model.SurahInfo
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuranScreen(
    contentBottomPadding: Dp,
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier,
    onOpenMemorization: () -> Unit = {},
    onOpenKhatamPlan: () -> Unit = {},
    viewModel: QuranViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredSurahs by viewModel.filteredSurahs.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val bookmarkCollections by viewModel.bookmarkCollections.collectAsStateWithLifecycle()
    val filteredBookmarks by viewModel.filteredBookmarks.collectAsStateWithLifecycle()
    val activeKhatamPlan by viewModel.activeKhatamPlan.collectAsStateWithLifecycle()
    val memorizationActiveCount by viewModel.memorizationActiveCount.collectAsStateWithLifecycle()
    val latestHistory by viewModel.latestHistory.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current
    val isAudioActive by remember(viewModel) {
        viewModel.audioState.map { it.isActive }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    var editingBookmark by remember { mutableStateOf<QuranBookmark?>(null) }
    var editingNoteDraft by remember { mutableStateOf("") }
    var editingCollectionDraft by remember { mutableStateOf(QuranBookmark.DEFAULT_BOOKMARK_COLLECTION) }
    var editingLabelDraft by remember { mutableStateOf("") }

    if (editingBookmark != null) {
        GlassDialog(
            onDismissRequest = { editingBookmark = null },
            title = "Edit Bookmark, Koleksi & Catatan",
            confirmButton = {
                GlassButton(
                    text = stringResource(R.string.quran_save),
                    onClick = {
                        editingBookmark?.let {
                            viewModel.updateBookmarkDetails(
                                bookmark = it,
                                note = editingNoteDraft,
                                collectionName = editingCollectionDraft,
                                label = editingLabelDraft
                            )
                        }
                        editingBookmark = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { editingBookmark = null }) {
                    Text(stringResource(R.string.quran_cancel))
                }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val presetCollections = listOf("Favorit", "Hafalan", "Doa & Dzikir", "Kajian")
                Text("Koleksi", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetCollections.forEach { coll ->
                        FilterChip(
                            selected = editingCollectionDraft.equals(coll, ignoreCase = true),
                            onClick = { editingCollectionDraft = coll },
                            label = { Text(coll) }
                        )
                    }
                }
                GlassInput(
                    value = editingCollectionDraft,
                    onValueChange = { editingCollectionDraft = it },
                    placeholder = "Nama koleksi…",
                    singleLine = true
                )
                GlassInput(
                    value = editingLabelDraft,
                    onValueChange = { editingLabelDraft = it },
                    placeholder = "Label (opsional, mis. Penting)…",
                    singleLine = true
                )
                GlassInput(
                    value = editingNoteDraft,
                    onValueChange = { editingNoteDraft = it },
                    placeholder = stringResource(R.string.quran_bookmark_note_hint),
                    singleLine = false,
                    maxLines = 4
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_quran"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 16.dp,
                    bottom = if (isAudioActive) contentBottomPadding + 124.dp else contentBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.quran_header_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.quran_header_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quran Experience Pro Quick Access Strip: Mode Hafalan & Rencana Khatam
                item {
                    QuranProQuickStrip(
                        memorizationCount = memorizationActiveCount,
                        activeKhatamPlan = activeKhatamPlan,
                        onOpenMemorization = onOpenMemorization,
                        onOpenKhatamPlan = onOpenKhatamPlan
                    )
                }

                if (latestHistory != null) {
                    item {
                        LastReadBannerCard(
                            history = latestHistory!!,
                            onClick = {
                                onOpenSurah(latestHistory!!.surahNumber, latestHistory!!.ayahNumber)
                            }
                        )
                    }
                }

                item {
                    QuranSubTabSwitcher(
                        activeTab = uiState.activeSubTab,
                        bookmarkCount = bookmarks.size,
                        onSelectTab = viewModel::setActiveSubTab
                    )
                }

                when (uiState.activeSubTab) {
                    QuranSubTab.SURAHS -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassSearchBar(
                                    query = uiState.surahQuery,
                                    onQueryChange = viewModel::onSurahQueryChange,
                                    placeholder = stringResource(R.string.quran_search_surah_hint),
                                    modifier = Modifier.testTag("quran_surah_search_input")
                                )

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = uiState.surahFilter == SurahFilter.ALL,
                                            onClick = { viewModel.onSurahFilterChange(SurahFilter.ALL) },
                                            label = { Text(stringResource(R.string.quran_filter_all)) }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = uiState.surahFilter == SurahFilter.MAKKIYAH,
                                            onClick = { viewModel.onSurahFilterChange(SurahFilter.MAKKIYAH) },
                                            label = { Text(stringResource(R.string.quran_filter_makkiyah)) }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = uiState.surahFilter == SurahFilter.MADANIYAH,
                                            onClick = { viewModel.onSurahFilterChange(SurahFilter.MADANIYAH) },
                                            label = { Text(stringResource(R.string.quran_filter_madaniyah)) }
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.isLoadingSurahs && filteredSurahs.isEmpty()) {
                            items(6, contentType = { "surah_skeleton" }) {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(0.55f), height = 18.dp)
                                        LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(0.8f), height = 14.dp)
                                    }
                                }
                            }
                        } else if (uiState.surahLoadError != null && filteredSurahs.isEmpty()) {
                            item(contentType = "surah_error") {
                                ErrorRetryCard(
                                    message = stringResource(R.string.quran_error_network),
                                    onRetry = { viewModel.loadSurahs(forceRefresh = true) }
                                )
                            }
                        } else if (filteredSurahs.isEmpty()) {
                            item(contentType = "surah_empty") {
                                SimpleEmptyStateCard(
                                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                                    title = stringResource(R.string.quran_search_empty_title),
                                    description = stringResource(R.string.quran_search_empty_desc)
                                )
                            }
                        } else {
                            items(
                                items = filteredSurahs,
                                key = { it.number },
                                contentType = { "surah_card" }
                            ) { surah ->
                                val onClickSurah = remember(surah.number, latestHistory) {
                                    {
                                        val startAyah = if (latestHistory?.surahNumber == surah.number) {
                                            latestHistory!!.ayahNumber
                                        } else {
                                            1
                                        }
                                        onOpenSurah(surah.number, startAyah)
                                    }
                                }
                                SurahListItemCard(
                                    surah = surah,
                                    isLastRead = latestHistory?.surahNumber == surah.number,
                                    onClick = onClickSurah
                                )
                            }

                            item {
                                Text(
                                    text = stringResource(R.string.quran_source_attribution),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    QuranSubTab.SEARCH_AYAH -> {
                        item {
                            GlassSearchBar(
                                query = uiState.verseQuery,
                                onQueryChange = viewModel::onVerseQueryChange,
                                placeholder = "Cari kata Arab, transliterasi, terjemahan, atau 2:255…",
                                onSearchSubmit = viewModel::submitVerseSearch,
                                modifier = Modifier.testTag("quran_verse_search_input")
                            )
                        }

                        if (uiState.isSearchingVerses) {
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
                        } else if (uiState.verseSearchError != null) {
                            item {
                                ErrorRetryCard(
                                    message = uiState.verseSearchError!!,
                                    onRetry = viewModel::submitVerseSearch
                                )
                            }
                        } else if (!uiState.hasSearchedVerses) {
                            item {
                                SimpleEmptyStateCard(
                                    icon = Icons.Outlined.AutoStories,
                                    title = stringResource(R.string.quran_search_prompt_title),
                                    description = "Cari kata pada terjemahan Indonesia, teks Arab atau transliterasi yang tersimpan offline, atau ketik surah:ayat seperti 2:255."
                                )
                            }
                        } else if (uiState.verseSearchResults.isEmpty()) {
                            item {
                                SimpleEmptyStateCard(
                                    icon = Icons.Outlined.AutoStories,
                                    title = stringResource(R.string.quran_search_empty_title),
                                    description = stringResource(R.string.quran_search_empty_desc)
                                )
                            }
                        } else {
                            items(
                                items = uiState.verseSearchResults,
                                key = { "${it.surahNumber}:${it.ayahNumber}" }
                            ) { result ->
                                VerseSearchResultCard(
                                    result = result,
                                    onClick = { onOpenSurah(result.surahNumber, result.ayahNumber) }
                                )
                            }
                        }
                    }

                    QuranSubTab.BOOKMARKS -> {
                        if (bookmarks.isEmpty()) {
                            item {
                                SimpleEmptyStateCard(
                                    icon = Icons.Outlined.BookmarkBorder,
                                    title = stringResource(R.string.quran_bookmarks_empty_title),
                                    description = stringResource(R.string.quran_bookmarks_empty_desc)
                                )
                            }
                        } else {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassSearchBar(
                                        query = uiState.bookmarkQuery,
                                        onQueryChange = viewModel::onBookmarkQueryChange,
                                        placeholder = "Cari bookmark, catatan, koleksi, atau label…",
                                        modifier = Modifier.testTag("quran_bookmark_search_input")
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(bookmarkCollections, key = { it }) { collection ->
                                            FilterChip(
                                                selected = uiState.selectedBookmarkCollection == collection,
                                                onClick = { viewModel.onBookmarkCollectionChange(collection) },
                                                label = { Text(collection) },
                                                modifier = Modifier.testTag("bookmark_collection_chip_$collection")
                                            )
                                        }
                                    }
                                }
                            }

                            if (filteredBookmarks.isEmpty()) {
                                item {
                                    SimpleEmptyStateCard(
                                        icon = Icons.Outlined.BookmarkBorder,
                                        title = "Bookmark Tidak Ditemukan",
                                        description = "Ubah filter koleksi atau kata kunci pencarian bookmark Anda."
                                    )
                                }
                            } else {
                                items(
                                    items = filteredBookmarks,
                                    key = { it.id },
                                    contentType = { "bookmark_card" }
                                ) { bookmark ->
                                    BookmarkCard(
                                        bookmark = bookmark,
                                        onOpen = { onOpenSurah(bookmark.surahNumber, bookmark.ayahNumber) },
                                        onEditNote = {
                                            editingBookmark = bookmark
                                            editingNoteDraft = bookmark.note
                                            editingCollectionDraft = bookmark.collectionName
                                            editingLabelDraft = bookmark.label
                                        },
                                        onDelete = { viewModel.deleteBookmark(bookmark.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isAudioActive,
            enter = if (reduceMotion) EnterTransition.None else {
                fadeIn(tween(220)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 2 }
            },
            exit = if (reduceMotion) ExitTransition.None else {
                fadeOut(tween(180)) + slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 720.dp)
                .padding(start = 16.dp, end = 16.dp, bottom = contentBottomPadding)
        ) {
            QuranTabAudioBarHost(viewModel = viewModel)
        }
    }
}

@Composable
private fun QuranTabAudioBarHost(viewModel: QuranViewModel) {
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    QuranAudioPlayerBar(
        state = audioState,
        onTogglePlayPause = viewModel::toggleAudioPlayPause,
        onPreviousAyah = viewModel::previousAyah,
        onNextAyah = viewModel::nextAyah,
        onNextSurah = viewModel::nextSurahAudio,
        onCycleRepeat = viewModel::cycleRepeatMode,
        onCycleSpeed = viewModel::cyclePlaybackSpeed,
        onSelectReciter = viewModel::setReciter,
        onSeekTo = viewModel::seekAudioTo,
        onClose = viewModel::stopAudio
    )
}

@Composable
private fun QuranProQuickStrip(
    memorizationCount: Int,
    activeKhatamPlan: KhatamPlan?,
    onOpenMemorization: () -> Unit,
    onOpenKhatamPlan: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .weight(1f)
                .testTag("quran_pro_memorization_card"),
            contentPadding = PaddingValues(14.dp),
            onClick = onOpenMemorization
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Mode Hafalan",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (memorizationCount > 0) {
                        "$memorizationCount rentang ayat dalam latihan"
                    } else {
                        "Latih rentang & sembunyikan ayat"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LiquidGlassCard(
            modifier = Modifier
                .weight(1f)
                .testTag("quran_pro_khatam_card"),
            contentPadding = PaddingValues(14.dp),
            onClick = onOpenKhatamPlan
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TrackChanges,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Rencana Khatam",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val khatamSubtitle = if (activeKhatamPlan != null) {
                    val pct = (activeKhatamPlan.progressFraction * 100f).roundToInt()
                    "$pct% • ${activeKhatamPlan.completedPages}/${activeKhatamPlan.totalPages} hal."
                } else {
                    "Target 30/60/90 hari atau kustom"
                }
                Text(
                    text = khatamSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LastReadBannerCard(
    history: ReadingHistoryItem,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("last_read_banner"),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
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
                    text = stringResource(R.string.quran_last_read_label),
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${history.surahNameLatin} • Ayat ${history.ayahNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.quran_continue_reading),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (history.surahNameArabic.isNotBlank()) {
                Text(
                    text = history.surahNameArabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun QuranSubTabSwitcher(
    activeTab: QuranSubTab,
    bookmarkCount: Int,
    onSelectTab: (QuranSubTab) -> Unit
) {
    GlassTabRow {
        val tabs = listOf(
            QuranSubTab.SURAHS to stringResource(R.string.quran_tab_surah),
            QuranSubTab.SEARCH_AYAH to stringResource(R.string.quran_tab_search_ayah),
            QuranSubTab.BOOKMARKS to if (bookmarkCount > 0) {
                "${stringResource(R.string.quran_tab_bookmarks)} ($bookmarkCount)"
            } else {
                stringResource(R.string.quran_tab_bookmarks)
            }
        )
        tabs.forEach { (tab, label) ->
            GlassTab(
                label = label,
                selected = activeTab == tab,
                onClick = { onSelectTab(tab) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("quran_subtab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun SurahListItemCard(
    surah: SurahInfo,
    isLastRead: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surah_item_${surah.number}"),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = surah.number.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = surah.nameLatin,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isLastRead) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Terakhir",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = buildString {
                        if (surah.nameMeaning.isNotBlank()) {
                            append(surah.nameMeaning)
                            append(" • ")
                        }
                        append(surah.revelationType.labelId)
                        append(" • ")
                        append("${surah.versesCount} Ayat")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = surah.nameArabic,
                fontFamily = AmiriFontFamily,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun VerseSearchResultCard(
    result: AyahSearchResult,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(
                    text = "${result.surahNameLatin} • Ayat ${result.ayahNumber}"
                )
                if (result.surahNameArabic.isNotBlank()) {
                    Text(
                        text = result.surahNameArabic,
                        fontFamily = AmiriFontFamily,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = result.translationText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookmarkCard(
    bookmark: QuranBookmark,
    onOpen: () -> Unit,
    onEditNote: () -> Unit,
    onDelete: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bookmark_card_${bookmark.surahNumber}_${bookmark.ayahNumber}"),
        shape = RoundedCornerShape(20.dp),
        onClick = onOpen
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LiquidGlassPill(
                        text = "${bookmark.surahNameLatin} • Ayat ${bookmark.ayahNumber}",
                        icon = Icons.Filled.Bookmark
                    )
                    LiquidGlassPill(text = bookmark.collectionName)
                    if (bookmark.label.isNotBlank()) {
                        LiquidGlassPill(text = bookmark.label)
                    }
                }
                Row {
                    IconButton(onClick = onEditNote) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = stringResource(R.string.quran_bookmark_note_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.quran_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = bookmark.arabicText,
                    fontFamily = AmiriFontFamily,
                    fontSize = 22.sp,
                    lineHeight = 38.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = bookmark.translationId,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (bookmark.note.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Catatan: ${bookmark.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorRetryCard(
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
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.quran_retry))
            }
        }
    }
}

@Composable
private fun SimpleEmptyStateCard(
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
