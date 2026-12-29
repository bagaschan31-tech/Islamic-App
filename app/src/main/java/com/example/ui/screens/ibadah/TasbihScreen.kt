package com.example.ui.screens.ibadah

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.AmiriFontFamily
import com.example.core.designsystem.GlassBottomSheet
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassDialog
import com.example.core.designsystem.GlassProgressBar
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.TasbihActiveState
import com.example.core.model.TasbihPreset
import com.example.core.model.TasbihSessionRecord
import com.example.data.ibadah.IbadahContentCatalog
import com.example.data.local.IbadahSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TasbihScreen(
    onBack: () -> Unit,
    onOpenStats: () -> Unit,
    viewModel: TasbihViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val activeState by viewModel.activeState.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val worshipStats by viewModel.worshipStats.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val feedbackEvent by viewModel.feedbackEvent.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showPresetSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var customTargetInput by remember(activeState.targetCount) {
        mutableStateOf(activeState.targetCount.toString())
    }

    LaunchedEffect(feedbackEvent) {
        val event = feedbackEvent ?: return@LaunchedEffect
        if (settings.tasbihVibrationEnabled) {
            triggerTasbihVibration(
                context = context,
                isTargetReached = event.reachedTarget,
                fallbackHaptic = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
            )
        }
        if (settings.tasbihSoundEnabled) {
            runCatching {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                audioManager?.playSoundEffect(SoundEffectConstants.CLICK)
                    ?: view.playSoundEffect(SoundEffectConstants.CLICK)
            }
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    if (showResetConfirm) {
        GlassDialog(
            onDismissRequest = { showResetConfirm = false },
            title = stringResource(R.string.tasbih_reset_confirm_title),
            confirmButton = {
                if (activeState.count > 0) {
                    GlassButton(
                        text = "Simpan & Reset",
                        onClick = {
                            viewModel.resetCounter(saveSessionFirst = true)
                            showResetConfirm = false
                        },
                        modifier = Modifier.testTag("tasbih_confirm_save_reset")
                    )
                } else {
                    GlassButton(
                        text = "Reset",
                        onClick = {
                            viewModel.resetCounter(saveSessionFirst = false)
                            showResetConfirm = false
                        }
                    )
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (activeState.count > 0) {
                        TextButton(
                            onClick = {
                                viewModel.resetCounter(saveSessionFirst = false)
                                showResetConfirm = false
                            },
                            modifier = Modifier.testTag("tasbih_confirm_reset_only")
                        ) {
                            Text("Reset Saja")
                        }
                    }
                    TextButton(onClick = { showResetConfirm = false }) {
                        Text(stringResource(R.string.quran_cancel))
                    }
                }
            }
        ) {
            Text(stringResource(R.string.tasbih_reset_confirm_desc))
        }
    }

    if (showPresetSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        GlassBottomSheet(
            onDismissRequest = { showPresetSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.tasbih_choose_dzikir), style = MaterialTheme.typography.titleLarge)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = IbadahContentCatalog.tasbihPresets,
                        key = { it.id }
                    ) { preset ->
                        val selected = preset.id == activeState.presetId
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tasbih_preset_${preset.id}"),
                            shape = RoundedCornerShape(18.dp),
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                viewModel.selectPreset(preset, applyDefaultTarget = true)
                                showPresetSheet = false
                            }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    LiquidGlassPill(text = "Target ${preset.defaultTarget}x")
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = preset.arabicText,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 36.sp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Text(
                                    text = "${preset.transliteration} — ${preset.translation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = preset.reference,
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

    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        GlassBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Pengaturan Tasbih", style = MaterialTheme.typography.titleLarge)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Target Hitungan", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IbadahContentCatalog.tasbihTargetOptions.forEach { target ->
                            FilterChip(
                                selected = activeState.targetCount == target,
                                onClick = {
                                    viewModel.setTarget(target)
                                    customTargetInput = target.toString()
                                },
                                label = { Text("${target}x") },
                                modifier = Modifier.testTag("tasbih_target_chip_$target")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customTargetInput,
                            onValueChange = { raw ->
                                customTargetInput = raw.filter { it.isDigit() }.take(5)
                            },
                            label = { Text("Target kustom") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tasbih_custom_target_input")
                        )
                        Button(
                            onClick = {
                                val parsed = customTargetInput.toIntOrNull()
                                if (parsed != null && parsed >= 1) {
                                    viewModel.setTarget(parsed)
                                    showSettingsSheet = false
                                }
                            },
                            enabled = (customTargetInput.toIntOrNull() ?: 0) >= 1,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Terapkan")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Getaran Haptik", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Bergetar lembut di setiap ketukan dan saat target tercapai",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.tasbihVibrationEnabled,
                        onCheckedChange = viewModel::setVibrationEnabled
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Suara Klik Opsional", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Efek ketukan lembut menggunakan suara sistem perangkat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.tasbihSoundEnabled,
                        onCheckedChange = viewModel::setSoundEnabled
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    LiquidGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("screen_tasbih"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tasbih_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.tasbih_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Hari ini: ${worshipStats.todayTasbihCount} dzikir • ${sessions.size} sesi tersimpan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenStats,
                        modifier = Modifier.testTag("tasbih_stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BarChart,
                            contentDescription = "Statistik Ibadah"
                        )
                    }
                    IconButton(
                        onClick = { showPresetSheet = true },
                        modifier = Modifier.testTag("tasbih_choose_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ListAlt,
                            contentDescription = stringResource(R.string.tasbih_choose_dzikir)
                        )
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("tasbih_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.tasbih_settings)
                        )
                    }
                }

                TasbihContent(
                    activeState = activeState,
                    preset = IbadahContentCatalog.getPresetById(activeState.presetId),
                    todayTotal = worshipStats.todayTasbihCount,
                    recentSessions = sessions.take(5),
                    onTapCounter = viewModel::onCounterTap,
                    onRequestReset = { showResetConfirm = true },
                    onSaveSession = { viewModel.saveSession(resetAfterSave = false) },
                    onOpenPresetPicker = { showPresetSheet = true },
                    onOpenSettings = { showSettingsSheet = true }
                )
            }
        }
    }
}

@Composable
fun TasbihContent(
    activeState: TasbihActiveState,
    preset: TasbihPreset,
    todayTotal: Int,
    recentSessions: List<TasbihSessionRecord>,
    onTapCounter: () -> Unit,
    onRequestReset: () -> Unit,
    onSaveSession: () -> Unit,
    onOpenPresetPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val targetReached = activeState.count >= activeState.targetCount
    val progress = (activeState.count.toFloat() / activeState.targetCount.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 420f),
        label = "tasbihProgress"
    )
    val celebrationScale by animateFloatAsState(
        targetValue = if (targetReached && !reduceMotion) 1.03f else 1.0f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 420f
        ),
        label = "tasbihGlowScale"
    )

    LazyColumn(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .testTag("tasbih_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Selected dzikir header card
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                onClick = onOpenPresetPicker
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(text = preset.title)
                        Text(
                            text = "Ganti Dzikir",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = preset.arabicText,
                            fontFamily = AmiriFontFamily,
                            fontSize = 28.sp,
                            lineHeight = 46.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text(
                        text = preset.transliteration,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = preset.translation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Main counter & progress visual card
        item {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = celebrationScale
                        scaleY = celebrationScale
                    },
                containerColor = if (targetReached) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.56f)
                }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPill(
                            text = "Target: ${activeState.targetCount}x",
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        )
                        if (targetReached) {
                            LiquidGlassPill(
                                text = stringResource(R.string.tasbih_target_reached),
                                icon = Icons.Outlined.CheckCircle,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = "Sisa ${(activeState.targetCount - activeState.count).coerceAtLeast(0)}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = activeState.count,
                        transitionSpec = {
                            if (reduceMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (fadeIn(tween(140)) + scaleIn(initialScale = 0.88f, animationSpec = tween(140))) togetherWith
                                    (fadeOut(tween(100)) + scaleOut(targetScale = 1.06f, animationSpec = tween(100)))
                            }
                        },
                        label = "tasbihNumberAnimation"
                    ) { animatedCount ->
                        Text(
                            text = animatedCount.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 68.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("tasbih_count_text")
                        )
                    }

                    GlassProgressBar(
                        progress = animatedProgress,
                        height = 9.dp
                    )
                }
            }
        }

        // Large Ergonomic One-Handed Tap Button
        item {
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val tapButtonScale by animateFloatAsState(
                targetValue = if (isPressed && !reduceMotion) 0.93f else 1f,
                animationSpec = if (reduceMotion) snap() else spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = 750f
                ),
                label = "tasbihTapScale"
            )
            val primaryColor = MaterialTheme.colorScheme.primary
            val buttonBrush = remember(primaryColor) {
                Brush.radialGradient(
                    colors = listOf(
                        primaryColor,
                        primaryColor.copy(alpha = 0.84f)
                    )
                )
            }
            Box(
                modifier = Modifier
                    .size(176.dp)
                    .graphicsLayer {
                        scaleX = tapButtonScale
                        scaleY = tapButtonScale
                    }
                    .clip(CircleShape)
                    .background(buttonBrush)
                    .border(
                        width = 6.dp,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true),
                        onClick = onTapCounter
                    )
                    .testTag("tasbih_tap_button"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = stringResource(R.string.tasbih_tap_hint),
                        modifier = Modifier.size(34.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = stringResource(R.string.tasbih_tap_hint),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Action row (Reset, Simpan Sesi, Target)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRequestReset,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("tasbih_reset_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Reset")
                }

                Button(
                    onClick = onSaveSession,
                    enabled = activeState.count > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("tasbih_save_session_button")
                ) {
                    Icon(Icons.Outlined.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.tasbih_save_session))
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Atur Target (${activeState.targetCount}x) • Getar & Suara")
            }
        }

        // Recent Sessions History
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Riwayat Sesi Tasbih", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Total hari ini: $todayTotal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (recentSessions.isEmpty()) {
                        Text(
                            text = "Belum ada sesi yang disimpan. Ketuk \"Simpan Sesi\" setelah selesai berdzikir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        recentSessions.forEach { session ->
                            val dateStr = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID"))
                                .format(Date(session.createdAt))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(session.presetTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LiquidGlassPill(
                                    text = "${session.count}/${session.targetCount}x"
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@SuppressLint("MissingPermission")
private fun triggerTasbihVibration(
    context: Context,
    isTargetReached: Boolean,
    fallbackHaptic: () -> Unit
) {
    val durationMs = if (isTargetReached) 95L else 28L
    val handledByVibrator = runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
            true
        } else {
            false
        }
    }.getOrDefault(false)

    if (!handledByVibrator) {
        fallbackHaptic()
    }
}
