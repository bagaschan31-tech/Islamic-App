package com.example.core.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLiquidGlassPalette.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.backdropBase)
    ) {
        // GPU-friendly cached radial mesh orbs: avoids expensive full-screen RenderEffect blur passes
        // on mid-range devices while keeping the same multi-layered frosted Liquid Glass atmosphere.
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val c1 = Offset(w * 0.14f, h * 0.12f)
                    val r1 = (w * 0.86f).coerceAtLeast(1f)
                    val b1 = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to glass.ambientSage.copy(alpha = 0.72f),
                            0.55f to glass.ambientSage.copy(alpha = 0.24f),
                            1.0f to Color.Transparent
                        ),
                        center = c1,
                        radius = r1
                    )

                    val c2 = Offset(w * 0.88f, h * 0.26f)
                    val r2 = (w * 0.78f).coerceAtLeast(1f)
                    val b2 = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to glass.ambientBlue.copy(alpha = 0.62f),
                            0.55f to glass.ambientBlue.copy(alpha = 0.20f),
                            1.0f to Color.Transparent
                        ),
                        center = c2,
                        radius = r2
                    )

                    val c3 = Offset(w * 0.22f, h * 0.68f)
                    val r3 = (w * 0.80f).coerceAtLeast(1f)
                    val b3 = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to glass.ambientLavender.copy(alpha = 0.54f),
                            0.55f to glass.ambientLavender.copy(alpha = 0.18f),
                            1.0f to Color.Transparent
                        ),
                        center = c3,
                        radius = r3
                    )

                    val c4 = Offset(w * 0.84f, h * 0.86f)
                    val r4 = (w * 0.74f).coerceAtLeast(1f)
                    val b4 = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to glass.ambientSand.copy(alpha = 0.50f),
                            0.55f to glass.ambientSand.copy(alpha = 0.16f),
                            1.0f to Color.Transparent
                        ),
                        center = c4,
                        radius = r4
                    )

                    onDrawBehind {
                        drawCircle(brush = b1, radius = r1, center = c1)
                        drawCircle(brush = b2, radius = r2, center = c2)
                        drawCircle(brush = b3, radius = r3, center = c3)
                        drawCircle(brush = b4, radius = r4, center = c4)
                    }
                }
        )
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassDesignTokens.RadiusXl),
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(GlassDesignTokens.SpacingXl),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    val reduceMotion = LocalReduceMotion.current
    val resolvedColor = containerColor ?: glass.glassSurface

    val surfaceBrush = remember(resolvedColor) {
        Brush.verticalGradient(
            colors = listOf(
                resolvedColor.copy(alpha = (resolvedColor.alpha + 0.08f).coerceAtMost(0.95f)),
                resolvedColor
            )
        )
    }
    val borderBrush = remember(glass.glassBorderStart, glass.glassBorderEnd) {
        Brush.linearGradient(
            colors = listOf(glass.glassBorderStart, glass.glassBorderEnd)
        )
    }
    val topSheenColor = remember(glass.isDark) {
        if (glass.isDark) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color.White.copy(alpha = 0.68f)
        }
    }

    val interactiveModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed && !reduceMotion) 0.982f else 1f,
            animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 560f),
            label = "glassCardScale"
        )
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = GlassDesignTokens.ElevationSoft,
                shape = shape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor
            )
            .clip(shape)
            .background(brush = surfaceBrush)
            .drawWithContent {
                drawContent()
                drawLine(
                    color = topSheenColor,
                    start = Offset(x = size.width * 0.08f, y = 1.dp.toPx()),
                    end = Offset(x = size.width * 0.92f, y = 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
    } else {
        Modifier
            .shadow(
                elevation = GlassDesignTokens.ElevationSoft,
                shape = shape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor
            )
            .clip(shape)
            .background(brush = surfaceBrush)
            .drawWithContent {
                drawContent()
                drawLine(
                    color = topSheenColor,
                    start = Offset(x = size.width * 0.08f, y = 1.dp.toPx()),
                    end = Offset(x = size.width * 0.92f, y = 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape)
    }

    Box(
        modifier = modifier
            .then(interactiveModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val glass = LocalLiquidGlassPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(GlassDesignTokens.RadiusPill),
        color = containerColor,
        border = BorderStroke(0.8.dp, glass.glassBorderStart)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = contentColor
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor
            )
        }
    }
}

@Composable
fun LiquidGlassSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 18.dp,
    shape: Shape = RoundedCornerShape(GlassDesignTokens.RadiusSm)
) {
    val glass = LocalLiquidGlassPalette.current
    val reduceMotion = LocalReduceMotion.current

    if (reduceMotion) {
        Box(
            modifier = modifier
                .height(height)
                .clip(shape)
                .background(glass.shimmerBase)
        )
        return
    }

    val transition = rememberInfiniteTransition(label = "glassSkeleton")
    val sweepFraction by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerSweep"
    )

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(glass.shimmerBase)
            .drawBehind {
                val bandWidth = (size.width * 0.55f).coerceAtLeast(120f)
                val startX = (size.width + bandWidth) * sweepFraction - bandWidth
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            glass.shimmerHighlight,
                            Color.Transparent
                        ),
                        startX = startX,
                        endX = startX + bandWidth
                    )
                )
            }
    )
}

@Composable
fun LiquidGlassEmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    phaseBadge: String,
    roadmapItems: List<String>,
    accentContainerColor: Color,
    accentContentColor: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(accentContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = accentContentColor
                    )
                }

                LiquidGlassPill(
                    text = phaseBadge,
                    containerColor = accentContainerColor.copy(alpha = 0.85f),
                    contentColor = accentContentColor
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (roadmapItems.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    roadmapItems.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(accentContentColor)
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
