package com.example.ui.screens.quran

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LocalReduceMotion
import com.example.core.model.AudioPlayerState
import com.example.core.model.AudioRepeatMode
import com.example.core.model.ReciterOption

@Composable
fun QuranAudioPlayerBar(
    state: AudioPlayerState,
    onTogglePlayPause: () -> Unit,
    onPreviousAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onNextSurah: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSelectReciter: (ReciterOption) -> Unit,
    onSeekTo: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRangeLoop: (() -> Unit)? = null
) {
    if (!state.isActive) return

    var showReciterMenu by remember { mutableStateOf(false) }
    var isCompact by rememberSaveable { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current

    val repeatStatusText = when (state.repeatMode) {
        AudioRepeatMode.REPEAT_ONE_AYAH -> "Ulang 1 Ayat"
        AudioRepeatMode.REPEAT_SURAH -> "Ulang Surah"
        AudioRepeatMode.REPEAT_RANGE -> if (state.hasActiveRange) {
            "Ulang Ayat ${state.rangeStartAyah}–${state.rangeEndAyah}"
        } else {
            "Ulang Rentang"
        }
        AudioRepeatMode.NONE -> null
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = if (reduceMotion) snap() else spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 460f
                )
            )
            .testTag("quran_audio_player_bar"),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${state.surahNameLatin} • Ayat ${state.currentAyahNumber}/${state.totalAyahsInSurah}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            state.errorMessage != null -> state.errorMessage
                            state.isBuffering -> stringResource(R.string.quran_audio_buffering)
                            repeatStatusText != null -> "${state.reciter.displayName} • $repeatStatusText"
                            else -> state.reciter.displayName
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.errorMessage != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isCompact) {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.testTag("audio_compact_play_pause")
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Jeda" else "Putar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { showReciterMenu = true }
                                .testTag("audio_reciter_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RecordVoiceOver,
                                    contentDescription = stringResource(R.string.quran_settings_reciter),
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Qari",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showReciterMenu,
                            onDismissRequest = { showReciterMenu = false }
                        ) {
                            ReciterOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.displayName) },
                                    onClick = {
                                        onSelectReciter(option)
                                        showReciterMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = { isCompact = !isCompact },
                    modifier = Modifier.testTag("audio_toggle_compact_button")
                ) {
                    Icon(
                        imageVector = if (isCompact) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isCompact) "Perluas pemutar audio" else "Perkecil pemutar audio",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("audio_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Tutup pemutar audio",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = !isCompact,
                enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(140)) + shrinkVertically(tween(180))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state.durationMs > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatMs(state.currentPositionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = state.currentPositionMs.toFloat().coerceIn(0f, state.durationMs.toFloat()),
                            onValueChange = { onSeekTo(it.toInt()) },
                            valueRange = 0f..state.durationMs.toFloat().coerceAtLeast(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .height(28.dp)
                        )
                        Text(
                            text = formatMs(state.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier.testTag("audio_repeat_button")
                        ) {
                            val icon = when (state.repeatMode) {
                                AudioRepeatMode.REPEAT_ONE_AYAH -> Icons.Filled.RepeatOne
                                AudioRepeatMode.REPEAT_RANGE -> Icons.Outlined.Loop
                                AudioRepeatMode.REPEAT_SURAH,
                                AudioRepeatMode.NONE -> Icons.Filled.Repeat
                            }
                            val tint = when (state.repeatMode) {
                                AudioRepeatMode.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                                AudioRepeatMode.REPEAT_ONE_AYAH,
                                AudioRepeatMode.REPEAT_SURAH,
                                AudioRepeatMode.REPEAT_RANGE -> MaterialTheme.colorScheme.primary
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = repeatStatusText ?: "Mode ulang",
                                modifier = Modifier.size(20.dp),
                                tint = tint
                            )
                        }

                        if (onOpenRangeLoop != null) {
                            IconButton(
                                onClick = onOpenRangeLoop,
                                modifier = Modifier.testTag("audio_range_loop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Loop,
                                    contentDescription = "Atur rentang ulang ayat",
                                    modifier = Modifier.size(20.dp),
                                    tint = if (state.hasActiveRange) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onPreviousAyah,
                            modifier = Modifier.testTag("audio_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Ayat sebelumnya",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val playInteraction = remember { MutableInteractionSource() }
                        val playPressed by playInteraction.collectIsPressedAsState()
                        val playScale by animateFloatAsState(
                            targetValue = if (playPressed && !reduceMotion) 0.90f else 1f,
                            animationSpec = if (reduceMotion) snap() else spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = 680f
                            ),
                            label = "audioPlayScale"
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer {
                                    scaleX = playScale
                                    scaleY = playScale
                                }
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable(
                                    interactionSource = playInteraction,
                                    indication = null,
                                    onClick = onTogglePlayPause
                                )
                                .testTag("audio_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                AnimatedContent(
                                    targetState = state.isPlaying,
                                    transitionSpec = {
                                        if (reduceMotion) {
                                            EnterTransition.None togetherWith ExitTransition.None
                                        } else {
                                            (fadeIn(tween(160)) + scaleIn(initialScale = 0.80f, animationSpec = tween(160))) togetherWith
                                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.80f, animationSpec = tween(120)))
                                        }
                                    },
                                    label = "audioPlayPauseIcon"
                                ) { playing ->
                                    Icon(
                                        imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (playing) "Jeda" else "Putar",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onNextAyah,
                            modifier = Modifier.testTag("audio_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Ayat berikutnya",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = onNextSurah,
                            modifier = Modifier.testTag("audio_next_surah_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FastForward,
                                contentDescription = stringResource(R.string.quran_next_surah),
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onCycleSpeed)
                            .testTag("audio_speed_button")
                    ) {
                        Text(
                            text = "${state.playbackSpeed}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                }
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
