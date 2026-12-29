package com.example.ui.screens.hadis

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.AmiriFontFamily
import com.example.core.designsystem.GlassBottomSheet
import com.example.core.designsystem.GlassIconButton
import com.example.core.designsystem.GlassSearchBar
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LiquidGlassSkeleton
import com.example.core.model.HadithItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithBookScreen(
    bookKey: String,
    onOpenHadithDetail: (bookKey: String, hadithNumber: String) -> Unit,
    onBack: () -> Unit,
    viewModel: HadithBookViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAllSectionsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(bookKey) {
        viewModel.loadBook(bookKey)
    }

    if (showAllSectionsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        GlassBottomSheet(
            onDismissRequest = { showAllSectionsSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.hadis_section_select),
                    style = MaterialTheme.typography.titleLarge
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = uiState.sections,
                        key = { it.sectionNumber }
                    ) { section ->
                        val selected = section.sectionNumber == uiState.selectedSectionNumber
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            onClick = {
                                viewModel.selectSection(section.sectionNumber)
                                showAllSectionsSheet = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${section.sectionNumber}. ${section.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (section.hadithLast > 0) {
                                    Text(
                                        text = "#${section.hadithFirst.toInt()}–${section.hadithLast.toInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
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
                    .testTag("screen_hadith_book"),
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
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            onClick = onBack,
                            modifier = Modifier.testTag("hadith_book_back_button")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.collection?.name ?: bookKey,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = if (uiState.collection?.indonesianEdition != null) {
                                "Teks Arab & Terjemahan Bahasa Indonesia"
                            } else {
                                "Terjemahan Bahasa Indonesia belum tersedia pada sumber API"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (uiState.sections.size > 1) {
                            GlassIconButton(
                                icon = Icons.AutoMirrored.Outlined.ListAlt,
                                contentDescription = stringResource(R.string.hadis_section_select),
                                onClick = { showAllSectionsSheet = true },
                                modifier = Modifier.testTag("hadith_sections_picker_button")
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Direct number jump + filter in section
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = uiState.jumpNumberInput,
                                        onValueChange = viewModel::onJumpNumberInputChange,
                                        placeholder = { Text(stringResource(R.string.hadis_jump_number_hint)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Go
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onGo = {
                                                val num = uiState.jumpNumberInput.trim()
                                                if (num.isNotEmpty()) onOpenHadithDetail(bookKey, num)
                                            }
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.56f)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val num = uiState.jumpNumberInput.trim()
                                            if (num.isNotEmpty()) onOpenHadithDetail(bookKey, num)
                                        },
                                        enabled = uiState.jumpNumberInput.isNotBlank()
                                    ) {
                                        Text(stringResource(R.string.hadis_jump_button))
                                    }
                                }

                                GlassSearchBar(
                                    query = uiState.filterQuery,
                                    onQueryChange = viewModel::onFilterQueryChange,
                                    placeholder = "Saring hadis pada bab ini…"
                                )
                            }
                        }

                        // Section chips
                        if (uiState.sections.isNotEmpty()) {
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(
                                        items = uiState.sections,
                                        key = { it.sectionNumber }
                                    ) { sec ->
                                        FilterChip(
                                            selected = sec.sectionNumber == uiState.selectedSectionNumber,
                                            onClick = { viewModel.selectSection(sec.sectionNumber) },
                                            label = {
                                                Text(
                                                    text = "${sec.sectionNumber}. ${sec.title}",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.widthIn(max = 200.dp)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        when {
                            uiState.isLoadingSections || uiState.isLoadingHadiths -> {
                                items(5) {
                                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(0.4f), height = 16.dp)
                                            LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(), height = 28.dp)
                                            LiquidGlassSkeleton(modifier = Modifier.fillMaxWidth(0.9f), height = 16.dp)
                                        }
                                    }
                                }
                            }

                            uiState.errorMessage != null && uiState.allHadithsInSection.isEmpty() -> {
                                item {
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
                                                text = uiState.errorMessage!!,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Button(
                                                onClick = {
                                                    viewModel.loadSection(
                                                        bookKey = bookKey,
                                                        sectionNumber = uiState.selectedSectionNumber,
                                                        forceRefresh = true
                                                    )
                                                }
                                            ) {
                                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(stringResource(R.string.quran_retry))
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                items(
                                    items = uiState.visibleHadiths,
                                    key = { "${it.bookKey}:${it.hadithNumber}" }
                                ) { hadith ->
                                    HadithListPreviewCard(
                                        hadith = hadith,
                                        onClick = { onOpenHadithDetail(hadith.bookKey, hadith.hadithNumber) }
                                    )
                                }

                                if (uiState.hasMoreToShow) {
                                    item {
                                        OutlinedButton(
                                            onClick = viewModel::loadMoreInSection,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Muat Lebih Banyak Hadis")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HadithListPreviewCard(
    hadith: HadithItem,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hadith_item_${hadith.hadithNumber}"),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassPill(text = "Hadis #${hadith.hadithNumber}")
                val primaryGrade = hadith.grades.firstOrNull()
                if (primaryGrade != null) {
                    LiquidGlassPill(
                        text = primaryGrade.grade,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (hadith.arabicText.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = hadith.arabicText,
                        fontFamily = AmiriFontFamily,
                        fontSize = 21.sp,
                        lineHeight = 36.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val translation = hadith.bestTranslationText
            if (translation.isNotBlank()) {
                Text(
                    text = translation,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
