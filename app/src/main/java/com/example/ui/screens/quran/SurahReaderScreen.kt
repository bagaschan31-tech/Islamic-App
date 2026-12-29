package com.example.ui.screens.quran

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.AmiriFontFamily
import com.example.core.designsystem.GlassBottomSheet
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassButtonStyle
import com.example.core.designsystem.GlassDialog
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassInput
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LiquidGlassSkeleton
import com.example.core.designsystem.LocalLiquidGlassPalette
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.AyahItem
import com.example.core.model.AyahTajweedData
import com.example.core.model.QuranBookmark
import com.example.core.model.QuranReaderSettings
import com.example.core.model.ReaderThemeOverride
import com.example.core.model.SurahAudioDownloadStatus
import com.example.core.model.SurahInfo
import com.example.core.model.TafsirSourceOption
import com.example.core.model.TajweedRuleType
import com.example.core.model.ThemeMode
import com.example.core.model.ThemeStudioConfig
import com.example.core.util.TajweedParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SurahReaderScreen(
    surahNumber: Int,
    initialAyah: Int,
    appThemeMode: ThemeMode,
    onNavigateToSurah: (surahNumber: Int) -> Unit,
    onBack: () -> Unit,
    appThemeConfig: ThemeStudioConfig = ThemeStudioConfig(themeMode = appThemeMode),
    viewModel: SurahReaderViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bookmarksMap by viewModel.bookmarksForCurrentSurah.collectAsStateWithLifecycle()
    val tajweedByAyah by viewModel.tajweedByAyah.collectAsStateWithLifecycle()
    val tafsirSheetState by viewModel.tafsirSheetState.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current

    // Isolate high-frequency currentPositionMs ticks from the Ayah LazyColumn:
    // only discrete playback visibility & playing ayah transitions trigger reader recompositions.
    val isAudioBarVisible by remember(viewModel) {
        viewModel.audioState.map { it.isActive }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val activeAudioAyah by remember(viewModel, surahNumber) {
        viewModel.audioState.map { state ->
            if (state.isActive && state.surahNumber == surahNumber) {
                state.currentAyahNumber to state.isPlaying
            } else {
                null
            }
        }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)

    BackHandler(onBack = {
        when {
            tafsirSheetState.isVisible -> viewModel.closeTafsirSheet()
            settings.fullScreenMode -> viewModel.setFullScreenMode(false)
            else -> onBack()
        }
    })

    LaunchedEffect(surahNumber) {
        viewModel.loadSurah(surahNumber = surahNumber, initialAyah = initialAyah)
    }

    val effectiveThemeMode = when (settings.readerTheme) {
        ReaderThemeOverride.FOLLOW_APP -> appThemeConfig.themeMode
        ReaderThemeOverride.LIGHT -> ThemeMode.LIGHT
        ReaderThemeOverride.DARK -> ThemeMode.DARK
    }
    val effectiveReaderConfig = appThemeConfig.copy(themeMode = effectiveThemeMode)

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showTajweedLegend by remember { mutableStateOf(false) }
    var showJumpAyahDialog by remember { mutableStateOf(false) }
    var jumpAyahInput by remember { mutableStateOf("") }
    var showAudioProDialog by remember { mutableStateOf(false) }
    var bookmarkTargetAyah by remember { mutableStateOf<AyahItem?>(null) }
    var noteDraft by remember { mutableStateOf("") }
    var collectionDraft by remember { mutableStateOf(QuranBookmark.DEFAULT_BOOKMARK_COLLECTION) }
    var labelDraft by remember { mutableStateOf("") }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val headerOffset = remember(uiState.surahInfo) {
        if (uiState.surahInfo?.bismillahPre == true) 2 else 1
    }

    val currentVisibleAyahNumber by remember(uiState.ayahs, headerOffset) {
        derivedStateOf {
            if (uiState.ayahs.isEmpty()) 1
            else {
                val ayahIdx = (listState.firstVisibleItemIndex - headerOffset)
                    .coerceIn(0, (uiState.ayahs.size - 1).coerceAtLeast(0))
                uiState.ayahs[ayahIdx].ayahNumber
            }
        }
    }

    fun scrollToAyahNumber(targetAyahNum: Int) {
        val idx = uiState.ayahs.indexOfFirst { it.ayahNumber == targetAyahNum }
        if (idx >= 0) {
            coroutineScope.launch {
                listState.animateScrollToItem(idx + headerOffset)
                viewModel.recordAyahViewed(targetAyahNum)
            }
        }
    }

    // Scroll to initialAyah once loaded if initialAyah > 1
    var scrolledToInitialForSurah by remember { mutableStateOf(-1) }
    LaunchedEffect(uiState.ayahs, surahNumber) {
        if (
            uiState.ayahs.isNotEmpty() &&
            uiState.surahNumber == surahNumber &&
            scrolledToInitialForSurah != surahNumber
        ) {
            scrolledToInitialForSurah = surahNumber
            if (initialAyah > 1) {
                val ayahIndex = uiState.ayahs.indexOfFirst { it.ayahNumber == initialAyah }
                if (ayahIndex >= 0) {
                    listState.scrollToItem(ayahIndex + headerOffset)
                }
            }
        }
    }

    // Track real visible ayahs read in this session
    LaunchedEffect(uiState.ayahs, surahNumber) {
        if (uiState.ayahs.isEmpty() || uiState.surahNumber != surahNumber) return@LaunchedEffect
        val ayahsByKey = uiState.ayahs.associateBy { "${it.surahNumber}:${it.ayahNumber}" }
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                ayahsByKey[info.key]
            }
        }
            .distinctUntilChanged()
            .collectLatest { visibleAyahs ->
                if (visibleAyahs.isNotEmpty()) {
                    delay(650L)
                    viewModel.recordVisibleAyahs(visibleAyahs)
                }
            }
    }

    IslamicAppTheme(themeMode = effectiveThemeMode, themeConfig = effectiveReaderConfig) {
        val isDarkSurface = LocalLiquidGlassPalette.current.isDark

        if (showSettingsSheet) {
            ReaderSettingsSheet(
                settings = settings,
                onDismiss = { showSettingsSheet = false },
                onArabicFontSizeChange = viewModel::updateArabicFontSize,
                onTranslationFontSizeChange = viewModel::updateTranslationFontSize,
                onArabicFontChange = viewModel::updateArabicFont,
                onVerseSpacingChange = viewModel::updateVerseSpacing,
                onShowTranslationChange = viewModel::setShowTranslation,
                onShowTransliterationChange = viewModel::setShowTransliteration,
                onTranslationOnlyChange = viewModel::setTranslationOnlyMode,
                onReaderThemeChange = viewModel::setReaderTheme,
                onReciterChange = viewModel::setReciter,
                onFocusModeChange = viewModel::setFocusMode,
                onFullScreenModeChange = viewModel::setFullScreenMode,
                onShowTajweedChange = viewModel::setShowTajweed,
                onAutoAdvanceAudioChange = viewModel::setAutoAdvanceAudio,
                onPreferredTafsirChange = viewModel::setPreferredTafsirSource,
                onOpenTajweedLegend = {
                    showSettingsSheet = false
                    showTajweedLegend = true
                }
            )
        }

        if (tafsirSheetState.isVisible && tafsirSheetState.ayah != null) {
            TafsirBottomSheet(
                state = tafsirSheetState,
                surahInfo = uiState.surahInfo,
                onSelectSource = viewModel::selectTafsirSource,
                onRetry = {
                    tafsirSheetState.ayah?.let {
                        viewModel.openTafsirForAyah(it, tafsirSheetState.selectedSource)
                    }
                },
                onDismiss = viewModel::closeTafsirSheet
            )
        }

        if (showTajweedLegend) {
            TajweedLegendDialog(
                isDarkTheme = isDarkSurface,
                onDismiss = { showTajweedLegend = false }
            )
        }

        if (showJumpAyahDialog) {
            val maxAyah = uiState.surahInfo?.versesCount ?: uiState.ayahs.size.coerceAtLeast(1)
            GlassDialog(
                onDismissRequest = { showJumpAyahDialog = false },
                title = "Lompat ke Ayat (1–$maxAyah)",
                confirmButton = {
                    GlassButton(
                        text = "Buka Ayat",
                        onClick = {
                            val num = jumpAyahInput.trim().toIntOrNull()
                            if (num != null && num in 1..maxAyah) {
                                scrollToAyahNumber(num)
                                showJumpAyahDialog = false
                            }
                        }
                    )
                },
                dismissButton = {
                    TextButton(onClick = { showJumpAyahDialog = false }) {
                        Text(stringResource(R.string.quran_cancel))
                    }
                }
            ) {
                GlassInput(
                    value = jumpAyahInput,
                    onValueChange = { jumpAyahInput = it.filter { ch -> ch.isDigit() } },
                    placeholder = "Masukkan nomor ayat (contoh: 5)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        }

        if (showAudioProDialog) {
            SurahAudioProDialogHost(
                viewModel = viewModel,
                surahInfo = uiState.surahInfo,
                surahNumber = surahNumber,
                totalAyahs = uiState.ayahs.size,
                audioStatus = uiState.surahAudioStatus,
                isDownloading = uiState.isDownloadingAudio,
                completedCount = uiState.audioDownloadCompleted,
                totalCount = uiState.audioDownloadTotal,
                message = uiState.surahAudioMessage,
                onDismiss = {
                    viewModel.clearSurahAudioMessage()
                    showAudioProDialog = false
                }
            )
        }

        if (bookmarkTargetAyah != null) {
            EnhancedBookmarkDialog(
                ayahNumber = bookmarkTargetAyah!!.ayahNumber,
                noteDraft = noteDraft,
                onNoteChange = { noteDraft = it },
                collectionDraft = collectionDraft,
                onCollectionChange = { collectionDraft = it },
                labelDraft = labelDraft,
                onLabelChange = { labelDraft = it },
                onSave = {
                    bookmarkTargetAyah?.let {
                        viewModel.saveBookmarkDetails(
                            ayah = it,
                            note = noteDraft,
                            collectionName = collectionDraft,
                            label = labelDraft
                        )
                    }
                    bookmarkTargetAyah = null
                },
                onDismiss = { bookmarkTargetAyah = null }
            )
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
                        .testTag("screen_surah_reader"),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        if (!settings.fullScreenMode) {
                            ReaderTopBar(
                                surahInfo = uiState.surahInfo,
                                surahNumber = surahNumber,
                                currentAyahNumber = currentVisibleAyahNumber,
                                onBack = onBack,
                                onPlaySurah = viewModel::playSurahFromStart,
                                onOpenAudioPro = { showAudioProDialog = true },
                                onOpenSettings = { showSettingsSheet = true }
                            )

                            if (uiState.ayahs.isNotEmpty()) {
                                ReaderQuickProBar(
                                    currentAyah = currentVisibleAyahNumber,
                                    totalAyahs = uiState.ayahs.size,
                                    settings = settings,
                                    audioStatus = uiState.surahAudioStatus,
                                    onPrevAyah = {
                                        if (currentVisibleAyahNumber > 1) {
                                            scrollToAyahNumber(currentVisibleAyahNumber - 1)
                                        }
                                    },
                                    onNextAyah = {
                                        if (currentVisibleAyahNumber < uiState.ayahs.size) {
                                            scrollToAyahNumber(currentVisibleAyahNumber + 1)
                                        }
                                    },
                                    onJumpClick = {
                                        jumpAyahInput = currentVisibleAyahNumber.toString()
                                        showJumpAyahDialog = true
                                    },
                                    onToggleTajweed = { viewModel.setShowTajweed(!settings.showTajweed) },
                                    onToggleFocusMode = { viewModel.setFocusMode(!settings.focusMode) },
                                    onToggleFullScreen = { viewModel.setFullScreenMode(true) },
                                    onOpenAudioDialog = { showAudioProDialog = true }
                                )
                            }
                        } else {
                            // Unobtrusive full-screen floating bar
                            FullScreenFloatingHeader(
                                surahName = uiState.surahInfo?.nameLatin ?: "Surah $surahNumber",
                                currentAyah = currentVisibleAyahNumber,
                                totalAyahs = uiState.ayahs.size.coerceAtLeast(1),
                                onExitFullScreen = { viewModel.setFullScreenMode(false) },
                                onOpenSettings = { showSettingsSheet = true }
                            )
                        }

                        if (settings.showTajweed && uiState.isTajweedLoading) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 2.dp)
                            )
                        }

                        if (settings.showTajweed && uiState.tajweedError != null && tajweedByAyah.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = uiState.tajweedError ?: "Markup tajwid belum tersedia offline.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        val readerStage = when {
                            uiState.isLoading -> 0
                            uiState.errorMessage != null -> 1
                            else -> 2
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            AnimatedContent(
                                targetState = readerStage,
                                transitionSpec = {
                                    if (reduceMotion) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                                            fadeOut(tween(160, easing = FastOutSlowInEasing))
                                    }
                                },
                                label = "surahReaderLoadCrossfade"
                            ) { stage ->
                                when (stage) {
                                    0 -> {
                                        LazyColumn(
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            items(5, contentType = { "reader_skeleton" }) {
                                                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                        LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(), height = 34.dp)
                                                        LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(0.85f), height = 16.dp)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    1 -> {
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
                                                        text = stringResource(R.string.quran_error_network),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        textAlign = TextAlign.Center,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Button(
                                                        onClick = {
                                                            viewModel.loadSurah(
                                                                surahNumber = surahNumber,
                                                                initialAyah = initialAyah,
                                                                forceRefresh = true
                                                            )
                                                        }
                                                    ) {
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
                                    }

                                    else -> {
                                        LazyColumn(
                                            state = listState,
                                            modifier = Modifier.testTag("surah_reader_list"),
                                            contentPadding = PaddingValues(
                                                start = 18.dp,
                                                end = 18.dp,
                                                top = 8.dp,
                                                bottom = if (isAudioBarVisible) 172.dp else 36.dp
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(
                                                if (settings.focusMode) (settings.verseSpacingDp + 6f).dp else settings.verseSpacingDp.dp
                                            )
                                        ) {
                                            item(key = "surah_header", contentType = "surah_header") {
                                                uiState.surahInfo?.let { info ->
                                                    SurahHeaderBanner(info = info, isFocusMode = settings.focusMode)
                                                }
                                            }

                                            if (uiState.surahInfo?.bismillahPre == true) {
                                                item(key = "bismillah_banner", contentType = "bismillah_banner") {
                                                    BasmalahBannerCard(settings = settings)
                                                }
                                            }

                                            items(
                                                items = uiState.ayahs,
                                                key = { "${it.surahNumber}:${it.ayahNumber}" },
                                                contentType = { "ayah_card" }
                                            ) { ayah ->
                                                val isSelectedAudioAyah = activeAudioAyah?.first == ayah.ayahNumber
                                                val isPlayingThisAyah = isSelectedAudioAyah && (activeAudioAyah?.second == true)
                                                val bookmark = bookmarksMap[ayah.ayahNumber]
                                                val tajweedData = if (settings.showTajweed) tajweedByAyah[ayah.ayahNumber] else null

                                                val onPlayClick = remember(ayah.ayahNumber) {
                                                    { viewModel.playAyah(ayah.ayahNumber) }
                                                }
                                                val onTafsirClick = remember(ayah) {
                                                    { viewModel.openTafsirForAyah(ayah) }
                                                }
                                                val onBookmarkClick = remember(ayah) {
                                                    { viewModel.toggleBookmark(ayah) }
                                                }
                                                val onNoteClick = remember(ayah, bookmark) {
                                                    {
                                                        bookmarkTargetAyah = ayah
                                                        noteDraft = bookmark?.note.orEmpty()
                                                        collectionDraft = bookmark?.collectionName
                                                            ?: QuranBookmark.DEFAULT_BOOKMARK_COLLECTION
                                                        labelDraft = bookmark?.label.orEmpty()
                                                    }
                                                }
                                                val onShareClick = remember(ayah, uiState.surahInfo?.nameLatin) {
                                                    {
                                                        val surahTitle = uiState.surahInfo?.nameLatin ?: "Surah $surahNumber"
                                                        val shareText = buildString {
                                                            append("QS. $surahTitle (${ayah.surahNumber}:${ayah.ayahNumber})\n\n")
                                                            append("${ayah.arabicText}\n\n")
                                                            if (ayah.translationId.isNotBlank()) {
                                                                append("\"${ayah.translationId}\"\n\n")
                                                            }
                                                            append("— Islamic App")
                                                        }
                                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                                        }
                                                        context.startActivity(Intent.createChooser(intent, "Bagikan Ayat"))
                                                    }
                                                }
                                                val onMarkAsLastRead = remember(ayah.ayahNumber) {
                                                    { viewModel.recordAyahViewed(ayah.ayahNumber) }
                                                }

                                                AyahReaderCard(
                                                    ayah = ayah,
                                                    settings = settings,
                                                    tajweedData = tajweedData,
                                                    isDarkTheme = isDarkSurface,
                                                    isBookmarked = bookmark != null,
                                                    hasNote = bookmark?.note?.isNotBlank() == true,
                                                    bookmarkLabel = bookmark?.label.orEmpty(),
                                                    isPlayingThisAyah = isPlayingThisAyah,
                                                    isSelectedAudioAyah = isSelectedAudioAyah,
                                                    onPlayClick = onPlayClick,
                                                    onTafsirClick = onTafsirClick,
                                                    onBookmarkClick = onBookmarkClick,
                                                    onNoteClick = onNoteClick,
                                                    onShareClick = onShareClick,
                                                    onMarkAsLastRead = onMarkAsLastRead
                                                )
                                            }

                                            item(key = "surah_footer_nav", contentType = "surah_footer") {
                                                SurahPrevNextFooter(
                                                    surahNumber = surahNumber,
                                                    onPreviousSurah = {
                                                        if (surahNumber > 1) onNavigateToSurah(surahNumber - 1)
                                                    },
                                                    onNextSurah = {
                                                        if (surahNumber < 114) onNavigateToSurah(surahNumber + 1)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isAudioBarVisible,
                        enter = if (reduceMotion) EnterTransition.None else {
                            fadeIn(tween(220)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 2 }
                        },
                        exit = if (reduceMotion) ExitTransition.None else {
                            fadeOut(tween(180)) + slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 760.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        SurahReaderAudioBarHost(
                            viewModel = viewModel,
                            onOpenRangeLoop = { showAudioProDialog = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahReaderAudioBarHost(
    viewModel: SurahReaderViewModel,
    onOpenRangeLoop: () -> Unit
) {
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
        onClose = viewModel::stopAudio,
        onOpenRangeLoop = onOpenRangeLoop
    )
}

@Composable
private fun SurahAudioProDialogHost(
    viewModel: SurahReaderViewModel,
    surahInfo: SurahInfo?,
    surahNumber: Int,
    totalAyahs: Int,
    audioStatus: SurahAudioDownloadStatus?,
    isDownloading: Boolean,
    completedCount: Int,
    totalCount: Int,
    message: String?,
    onDismiss: () -> Unit
) {
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    AudioProManagementDialog(
        surahInfo = surahInfo,
        surahNumber = surahNumber,
        totalAyahs = totalAyahs,
        audioStatus = audioStatus,
        isDownloading = isDownloading,
        completedCount = completedCount,
        totalCount = totalCount,
        message = message,
        currentAudioState = audioState,
        onDownloadSurahAudio = viewModel::downloadCurrentSurahAudio,
        onDeleteSurahAudio = viewModel::deleteCurrentSurahAudio,
        onPlayRange = { start, end ->
            viewModel.playAyahRange(start, end)
            onDismiss()
        },
        onClearRange = viewModel::clearAudioRepeatRange,
        onDismiss = onDismiss
    )
}

@Composable
private fun ReaderTopBar(
    surahInfo: SurahInfo?,
    surahNumber: Int,
    currentAyahNumber: Int,
    onBack: () -> Unit,
    onPlaySurah: () -> Unit,
    onOpenAudioPro: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Kembali",
            onClick = onBack,
            modifier = Modifier.testTag("reader_back_button")
        )

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = surahInfo?.nameLatin ?: "Surah $surahNumber",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (surahInfo != null) {
                Text(
                    text = "${surahInfo.revelationType.labelId} • Ayat $currentAyahNumber/${surahInfo.versesCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GlassIconButton(
                icon = Icons.Outlined.CloudDownload,
                contentDescription = "Audio offline & ulang rentang",
                onClick = onOpenAudioPro,
                modifier = Modifier.testTag("reader_audio_pro_button")
            )
            GlassIconButton(
                icon = Icons.Outlined.PlayCircle,
                contentDescription = "Putar surah",
                onClick = onPlaySurah,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("reader_play_surah_button")
            )
            GlassIconButton(
                icon = Icons.Outlined.Tune,
                contentDescription = stringResource(R.string.quran_settings_title),
                onClick = onOpenSettings,
                modifier = Modifier.testTag("reader_settings_button")
            )
        }
    }
}

@Composable
private fun FullScreenFloatingHeader(
    surahName: String,
    currentAyah: Int,
    totalAyahs: Int,
    onExitFullScreen: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onExitFullScreen)
                .testTag("reader_exit_fullscreen_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FullscreenExit,
                    contentDescription = "Keluar layar penuh",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "$surahName • $currentAyah/$totalAyahs",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        GlassIconButton(
            icon = Icons.Outlined.Tune,
            contentDescription = stringResource(R.string.quran_settings_title),
            onClick = onOpenSettings
        )
    }
}

@Composable
private fun ReaderQuickProBar(
    currentAyah: Int,
    totalAyahs: Int,
    settings: QuranReaderSettings,
    audioStatus: SurahAudioDownloadStatus?,
    onPrevAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onJumpClick: () -> Unit,
    onToggleTajweed: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onOpenAudioDialog: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = false,
            onClick = onPrevAyah,
            enabled = currentAyah > 1,
            label = { Text("Ayat Prev") },
            modifier = Modifier.testTag("reader_prev_ayah_chip")
        )
        FilterChip(
            selected = false,
            onClick = onJumpClick,
            label = { Text("Ayat $currentAyah/$totalAyahs") },
            modifier = Modifier.testTag("reader_jump_ayah_chip")
        )
        FilterChip(
            selected = false,
            onClick = onNextAyah,
            enabled = currentAyah < totalAyahs,
            label = { Text("Ayat Next") },
            modifier = Modifier.testTag("reader_next_ayah_chip")
        )
        FilterChip(
            selected = settings.showTajweed,
            onClick = onToggleTajweed,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text("Tajwid") },
            modifier = Modifier.testTag("reader_toggle_tajweed_chip")
        )
        FilterChip(
            selected = settings.focusMode,
            onClick = onToggleFocusMode,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text("Fokus") },
            modifier = Modifier.testTag("reader_toggle_focus_chip")
        )
        FilterChip(
            selected = false,
            onClick = onToggleFullScreen,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Fullscreen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text("Penuh") },
            modifier = Modifier.testTag("reader_enter_fullscreen_chip")
        )
        FilterChip(
            selected = audioStatus?.isFullyDownloaded == true,
            onClick = onOpenAudioDialog,
            leadingIcon = {
                Icon(
                    imageVector = if (audioStatus?.isFullyDownloaded == true) Icons.Outlined.CloudDone else Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = {
                val cached = audioStatus?.cachedAyahAudioCount ?: 0
                Text(if (cached > 0) "Audio ($cached/$totalAyahs)" else "Audio Offline")
            },
            modifier = Modifier.testTag("reader_audio_status_chip")
        )
    }
}

@Composable
private fun SurahHeaderBanner(info: SurahInfo, isFocusMode: Boolean) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isFocusMode) 0.85f else 1f),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = info.nameArabic,
                fontFamily = AmiriFontFamily,
                fontSize = 34.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "${info.number}. ${info.nameLatin}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = buildString {
                    if (info.nameMeaning.isNotBlank()) {
                        append(info.nameMeaning)
                        append(" • ")
                    }
                    append("${info.versesCount} Ayat • ${info.revelationType.labelId}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun BasmalahBannerCard(settings: QuranReaderSettings) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!settings.translationOnlyMode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = stringResource(R.string.quran_bismillah_text),
                        fontFamily = resolveArabicFontFamily(settings.arabicFont),
                        fontSize = (settings.arabicFontSizeSp * 0.92f).sp,
                        lineHeight = (settings.arabicFontSizeSp * 1.6f).sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if ((settings.showTranslation || settings.translationOnlyMode) && !settings.focusMode) {
                Text(
                    text = stringResource(R.string.quran_bismillah_translation),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AyahReaderCard(
    ayah: AyahItem,
    settings: QuranReaderSettings,
    tajweedData: AyahTajweedData?,
    isDarkTheme: Boolean,
    isBookmarked: Boolean,
    hasNote: Boolean,
    bookmarkLabel: String,
    isPlayingThisAyah: Boolean,
    isSelectedAudioAyah: Boolean,
    onPlayClick: () -> Unit,
    onTafsirClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onNoteClick: () -> Unit,
    onShareClick: () -> Unit,
    onMarkAsLastRead: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val shape = RoundedCornerShape(22.dp)
    val cardBg by animateColorAsState(
        targetValue = if (isSelectedAudioAyah) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else if (settings.focusMode) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        },
        animationSpec = if (reduceMotion) snap() else tween(220, easing = FastOutSlowInEasing),
        label = "ayahCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelectedAudioAyah) {
            MaterialTheme.colorScheme.primary
        } else if (settings.focusMode) {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        },
        animationSpec = if (reduceMotion) snap() else tween(220, easing = FastOutSlowInEasing),
        label = "ayahBorderColor"
    )
    val bookmarkPop = remember { Animatable(1f) }
    var previousBookmarked by remember { mutableStateOf(isBookmarked) }
    LaunchedEffect(isBookmarked) {
        if (isBookmarked != previousBookmarked) {
            previousBookmarked = isBookmarked
            if (!reduceMotion && isBookmarked) {
                bookmarkPop.snapTo(1.26f)
                bookmarkPop.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = 520f
                    )
                )
            } else {
                bookmarkPop.snapTo(1f)
            }
        }
    }

    val defaultArabicColor = MaterialTheme.colorScheme.onSurface
    val coloredArabic: AnnotatedString? = remember(tajweedData?.rawTaggedText, isDarkTheme, defaultArabicColor) {
        if (tajweedData != null && tajweedData.rawTaggedText.isNotBlank()) {
            TajweedParser.buildColoredArabicString(
                rawTaggedText = tajweedData.rawTaggedText,
                isDarkTheme = isDarkTheme,
                defaultTextColor = defaultArabicColor
            )
        } else {
            null
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = borderColor, shape = shape)
            .testTag("ayah_card_${ayah.ayahNumber}"),
        shape = shape,
        color = cardBg,
        onClick = onMarkAsLastRead
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar: Ayah number badge + action icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ayah.ayahNumber.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (!settings.focusMode) {
                        LiquidGlassPill(text = "Juz ${ayah.juz}")
                    }
                    if (bookmarkLabel.isNotBlank() && !settings.focusMode) {
                        LiquidGlassPill(text = bookmarkLabel)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.alpha(if (settings.focusMode) 0.7f else 1f)
                ) {
                    IconButton(
                        onClick = onPlayClick,
                        modifier = Modifier.testTag("ayah_play_${ayah.ayahNumber}")
                    ) {
                        Icon(
                            imageVector = if (isPlayingThisAyah) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Putar ayat ${ayah.ayahNumber}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onTafsirClick,
                        modifier = Modifier.testTag("ayah_tafsir_${ayah.ayahNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = "Tafsir ayat ${ayah.ayahNumber}",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    if (!settings.focusMode) {
                        IconButton(
                            onClick = onBookmarkClick,
                            modifier = Modifier.testTag("ayah_bookmark_${ayah.ayahNumber}")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark ayat ${ayah.ayahNumber}",
                                modifier = Modifier.graphicsLayer {
                                    val s = bookmarkPop.value
                                    scaleX = s
                                    scaleY = s
                                },
                                tint = if (isBookmarked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = onNoteClick,
                            modifier = Modifier.testTag("ayah_note_${ayah.ayahNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = "Catatan & koleksi ayat ${ayah.ayahNumber}",
                                tint = if (hasNote) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier.testTag("ayah_share_${ayah.ayahNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Bagikan ayat ${ayah.ayahNumber}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Arabic Uthmani Text (explicit RTL) — colored Tajwid when verified data exists & enabled
            if (!settings.translationOnlyMode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    if (coloredArabic != null) {
                        Text(
                            text = coloredArabic,
                            fontFamily = resolveArabicFontFamily(settings.arabicFont),
                            fontSize = settings.arabicFontSizeSp.sp,
                            lineHeight = (settings.arabicFontSizeSp * 1.90f).sp,
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ayah_arabic_tajweed_${ayah.ayahNumber}")
                        )
                    } else {
                        Text(
                            text = ayah.arabicText,
                            fontFamily = resolveArabicFontFamily(settings.arabicFont),
                            fontSize = settings.arabicFontSizeSp.sp,
                            lineHeight = (settings.arabicFontSizeSp * 1.90f).sp,
                            textAlign = TextAlign.Start,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Optional Transliteration
            if (settings.showTransliteration && !settings.translationOnlyMode && !settings.focusMode && ayah.transliteration.isNotBlank()) {
                Text(
                    text = ayah.transliteration,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (settings.translationFontSizeSp - 1f).coerceAtLeast(12f).sp,
                        lineHeight = (settings.translationFontSizeSp * 1.45f).sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Indonesian Translation
            if ((settings.showTranslation || settings.translationOnlyMode) && !settings.focusMode && ayah.translationId.isNotBlank()) {
                Text(
                    text = ayah.translationId,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = settings.translationFontSizeSp.sp,
                        lineHeight = (settings.translationFontSizeSp * 1.55f).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TafsirBottomSheet(
    state: TafsirSheetState,
    surahInfo: SurahInfo?,
    onSelectSource: (TafsirSourceOption) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uriHandler = LocalUriHandler.current
    val ayah = state.ayah ?: return

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("tafsir_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tafsir Ayat ${ayah.ayahNumber}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "QS. ${surahInfo?.nameLatin ?: "Surah ${ayah.surahNumber}"} (${ayah.surahNumber}:${ayah.ayahNumber})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LiquidGlassPill(text = state.selectedSource.languageLabel)
            }

            // Source switcher
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TafsirSourceOption.entries.forEach { option ->
                    FilterChip(
                        selected = state.selectedSource == option,
                        onClick = { onSelectSource(option) },
                        label = {
                            Text(
                                text = when (option) {
                                    TafsirSourceOption.MUNTAKHAB_ID -> "Al-Muntakhab (ID)"
                                    TafsirSourceOption.JALALAYN_ID -> "Jalalayn (ID)"
                                    TafsirSourceOption.IBN_KATHIR_EN -> "Ibn Kathir (EN)"
                                }
                            )
                        },
                        modifier = Modifier.testTag("tafsir_source_${option.key}")
                    )
                }
            }

            // Section 1: Arabic Text
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "TEKS AYAT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = ayah.arabicText,
                            fontFamily = AmiriFontFamily,
                            fontSize = 24.sp,
                            lineHeight = 42.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (ayah.translationId.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Text(
                            text = "TERJEMAHAN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = ayah.translationId,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Section 2: Tafsir Body
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "TAFSIR • ${state.selectedSource.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    when {
                        state.isLoading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Memuat tafsir dari sumber terverifikasi…",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        state.errorMessage != null -> {
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(onClick = onRetry) {
                                Text(stringResource(R.string.quran_retry))
                            }
                        }

                        state.tafsirItem != null -> {
                            Text(
                                text = state.tafsirItem.tafsirText,
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("tafsir_content_text")
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                            Text(
                                text = "Sumber: ${state.tafsirItem.sourceName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.tafsirItem.referenceUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { uriHandler.openUri(state.tafsirItem.referenceUrl) },
                                    modifier = Modifier.testTag("tafsir_open_reference_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Buka Referensi Sumber")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun TajweedLegendDialog(
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Legenda & Panduan Tajwid",
        confirmButton = {
            GlassButton(text = "Tutup", onClick = onDismiss)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Warna tajwid hanya diterapkan dari markup resmi Quran.com API v4 / Al-Quran Cloud — tidak pernah ditebak otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TajweedRuleType.entries.forEach { rule ->
                val ruleColor = Color(if (isDarkTheme) rule.darkColorHex else rule.lightColorHex)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(ruleColor)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = rule.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = ruleColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = rule.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Contoh: ${rule.pronunciationExample}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun EnhancedBookmarkDialog(
    ayahNumber: Int,
    noteDraft: String,
    onNoteChange: (String) -> Unit,
    collectionDraft: String,
    onCollectionChange: (String) -> Unit,
    labelDraft: String,
    onLabelChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val presetCollections = listOf("Favorit", "Hafalan", "Doa & Dzikir", "Kajian")
    val presetLabels = listOf("Penting", "Pengingat", "Ayat Hukum", "Motivasi")

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Bookmark, Koleksi & Catatan • Ayat $ayahNumber",
        confirmButton = {
            GlassButton(
                text = stringResource(R.string.quran_save),
                onClick = onSave
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.quran_cancel))
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Koleksi Bookmark", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetCollections.forEach { preset ->
                    FilterChip(
                        selected = collectionDraft.equals(preset, ignoreCase = true),
                        onClick = { onCollectionChange(preset) },
                        label = { Text(preset) }
                    )
                }
            }
            GlassInput(
                value = collectionDraft,
                onValueChange = onCollectionChange,
                placeholder = "Nama koleksi (contoh: Favorit)",
                singleLine = true
            )

            Text("Label / Kategori (Opsional)", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetLabels.forEach { tag ->
                    FilterChip(
                        selected = labelDraft.equals(tag, ignoreCase = true),
                        onClick = { onLabelChange(if (labelDraft == tag) "" else tag) },
                        label = { Text(tag) }
                    )
                }
            }
            GlassInput(
                value = labelDraft,
                onValueChange = onLabelChange,
                placeholder = "Label tambahan (contoh: Penting)…",
                singleLine = true
            )

            Text("Catatan Pribadi", style = MaterialTheme.typography.labelMedium)
            GlassInput(
                value = noteDraft,
                onValueChange = onNoteChange,
                placeholder = stringResource(R.string.quran_bookmark_note_hint),
                singleLine = false,
                maxLines = 4
            )
        }
    }
}

@Composable
private fun AudioProManagementDialog(
    surahInfo: SurahInfo?,
    surahNumber: Int,
    totalAyahs: Int,
    audioStatus: SurahAudioDownloadStatus?,
    isDownloading: Boolean,
    completedCount: Int,
    totalCount: Int,
    message: String?,
    currentAudioState: com.example.core.model.AudioPlayerState,
    onDownloadSurahAudio: () -> Unit,
    onDeleteSurahAudio: () -> Unit,
    onPlayRange: (startAyah: Int, endAyah: Int) -> Unit,
    onClearRange: () -> Unit,
    onDismiss: () -> Unit
) {
    val maxAyah = totalAyahs.coerceAtLeast(1)
    var startInput by remember {
        mutableStateOf(
            if (currentAudioState.hasActiveRange) currentAudioState.rangeStartAyah.toString() else "1"
        )
    }
    var endInput by remember {
        mutableStateOf(
            if (currentAudioState.hasActiveRange) currentAudioState.rangeEndAyah.toString()
            else maxAyah.coerceAtMost(5).toString()
        )
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Audio Pro • ${surahInfo?.nameLatin ?: "Surah $surahNumber"}",
        confirmButton = {
            GlassButton(text = "Selesai", onClick = onDismiss)
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section 1: Per-surah offline murottal cache
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Simpan Audio Murottal Offline",
                        style = MaterialTheme.typography.titleSmall
                    )
                    val cachedCount = audioStatus?.cachedAyahAudioCount ?: 0
                    val sizeKb = ((audioStatus?.actualSizeBytes ?: 0L) / 1024L).coerceAtLeast(0L)
                    Text(
                        text = "Qari: ${audioStatus?.reciter?.displayName ?: currentAudioState.reciter.displayName}\nTersimpan: $cachedCount / $maxAyah ayat ($sizeKb KB)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isDownloading) {
                        val frac = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
                        LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                        Text(
                            text = "Mengunduh $completedCount / $totalCount ayat…",
                            style = MaterialTheme.typography.labelSmall
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onDownloadSurahAudio,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dialog_download_surah_audio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (cachedCount >= maxAyah && maxAyah > 0) "Lengkap" else "Unduh Audio")
                            }
                            if (cachedCount > 0) {
                                OutlinedButton(
                                    onClick = onDeleteSurahAudio,
                                    modifier = Modifier.testTag("dialog_delete_surah_audio_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Hapus audio offline",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!message.isNullOrBlank()) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Section 2: Repeat Range Loop
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Loop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Ulang Rentang Ayat (Loop 1–$maxAyah)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInput(
                            value = startInput,
                            onValueChange = { startInput = it.filter(Char::isDigit) },
                            placeholder = "Dari ayat",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GlassInput(
                            value = endInput,
                            onValueChange = { endInput = it.filter(Char::isDigit) },
                            placeholder = "Sampai ayat",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                val s = (startInput.toIntOrNull() ?: 1).coerceIn(1, maxAyah)
                                val e = (endInput.toIntOrNull() ?: s).coerceIn(s, maxAyah)
                                onPlayRange(s, e)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dialog_play_range_button")
                        ) {
                            Text("Putar & Ulang Rentang")
                        }
                        if (currentAudioState.hasActiveRange) {
                            OutlinedButton(onClick = onClearRange) {
                                Text("Hapus Loop")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahPrevNextFooter(
    surahNumber: Int,
    onPreviousSurah: () -> Unit,
    onNextSurah: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onPreviousSurah,
            enabled = surahNumber > 1,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(stringResource(R.string.quran_prev_surah))
        }

        FilledTonalButton(
            onClick = onNextSurah,
            enabled = surahNumber < 114,
            modifier = Modifier.weight(1f)
        ) {
            Text(stringResource(R.string.quran_next_surah))
            Spacer(modifier = Modifier.size(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
