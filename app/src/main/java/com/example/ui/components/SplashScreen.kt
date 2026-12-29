package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.LiquidGlassBackdrop
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LiquidGlassSkeleton
import com.example.core.designsystem.LocalReduceMotion
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val scaleAnim = remember { Animatable(if (reduceMotion) 1f else 0.90f) }
    val alphaAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(350L)
        } else {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
            delay(580L)
        }
        onFinished()
    }

    LiquidGlassBackdrop(modifier = modifier.testTag("splash_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    alpha = alphaAnim.value
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LiquidGlassCard(
                shape = CircleShape,
                modifier = Modifier.size(132.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.ic_brand_emblem),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.size(88.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            LiquidGlassPill(text = stringResource(R.string.app_phase_badge))

            Spacer(modifier = Modifier.height(36.dp))

            LiquidGlassSkeleton(
                modifier = Modifier.width(140.dp),
                height = 6.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.splash_loading),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun IslamicEmblemCanvas(
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = minOf(w, h) * 0.42f

        // Subtle outer geometric arch ring
        drawCircle(
            color = accentColor.copy(alpha = 0.25f),
            radius = outerR * 1.12f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.025f)
        )

        // Crescent moon using overlapping arcs/circles in a path
        val crescentPath = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = cx - outerR,
                    top = cy - outerR,
                    right = cx + outerR,
                    bottom = cy + outerR
                )
            )
        }
        val cutoutPath = Path().apply {
            val offsetX = outerR * 0.34f
            val offsetY = -outerR * 0.14f
            val cutR = outerR * 0.80f
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = cx + offsetX - cutR,
                    top = cy + offsetY - cutR,
                    right = cx + offsetX + cutR,
                    bottom = cy + offsetY + cutR
                )
            )
        }
        val finalCrescent = Path.combine(
            androidx.compose.ui.graphics.PathOperation.Difference,
            crescentPath,
            cutoutPath
        )
        drawPath(path = finalCrescent, color = primaryColor)

        // Eight-pointed star inside the crescent opening
        val starCx = cx + outerR * 0.30f
        val starCy = cy - outerR * 0.14f
        val starR = outerR * 0.24f
        val innerStarR = starR * 0.46f
        val starPath = Path()
        val points = 16
        for (i in 0 until points) {
            val angle = Math.toRadians((i * 360.0 / points) - 90.0)
            val r = if (i % 2 == 0) starR else innerStarR
            val px = starCx + (r * cos(angle)).toFloat()
            val py = starCy + (r * sin(angle)).toFloat()
            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
        }
        starPath.close()
        drawPath(path = starPath, color = accentColor)
    }
}
