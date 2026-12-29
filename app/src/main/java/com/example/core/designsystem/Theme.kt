package com.example.core.designsystem

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.core.model.ThemeMode
import com.example.core.model.ThemePresetId
import com.example.core.model.ThemeStudioConfig

@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val backdropBase: Color,
    val ambientSage: Color,
    val ambientBlue: Color,
    val ambientLavender: Color,
    val ambientSand: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorderStart: Color,
    val glassBorderEnd: Color,
    val glassNavBar: Color,
    val glassPill: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val shadowColor: Color,
    val accent: Color = LavenderTertiaryLight,
    val textPrimary: Color = Charcoal,
    val textSecondary: Color = LightOnSurfaceVariant,
    val borderColor: Color = LightOutline,
    val reduceMotion: Boolean = false
)

private val DefaultLightTokens = ThemeEngine.presetTokensFor(ThemePresetId.SAGE_GREEN, darkTheme = false)

private fun ResolvedThemeTokens.toLiquidGlassPalette(reduceMotion: Boolean): LiquidGlassPalette {
    return LiquidGlassPalette(
        isDark = isDark,
        backdropBase = background,
        ambientSage = ambient1,
        ambientBlue = ambient2,
        ambientLavender = ambient3,
        ambientSand = ambient4,
        glassSurface = glassCard,
        glassSurfaceStrong = glassCardStrong,
        glassBorderStart = borderStart,
        glassBorderEnd = borderEnd,
        glassNavBar = navigationBar,
        glassPill = pillContainer,
        shimmerBase = shimmerBase,
        shimmerHighlight = shimmerHighlight,
        shadowColor = shadowColor,
        accent = accent,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        borderColor = border,
        reduceMotion = reduceMotion
    )
}

private fun ResolvedThemeTokens.toColorScheme(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = accentContainer,
            onTertiaryContainer = onAccentContainer,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = accentContainer,
            onTertiaryContainer = onAccentContainer,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    }
}

val LocalLiquidGlassPalette = staticCompositionLocalOf {
    DefaultLightTokens.toLiquidGlassPalette(reduceMotion = false)
}

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun rememberPrefersReducedMotion(appReduceMotion: Boolean = false): Boolean {
    if (appReduceMotion) return true
    val isInspection = LocalInspectionMode.current
    if (isInspection) return false
    val context = LocalContext.current
    val systemScaleZero = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    return systemScaleZero
}

@Composable
fun IslamicAppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeConfig: ThemeStudioConfig? = null,
    content: @Composable () -> Unit
) {
    val effectiveConfig = themeConfig ?: ThemeStudioConfig(themeMode = themeMode)
    val darkTheme = when (effectiveConfig.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val reduceMotion = rememberPrefersReducedMotion(effectiveConfig.reduceMotion)
    val targetTokens = remember(effectiveConfig, darkTheme) {
        ThemeEngine.resolveTokens(effectiveConfig, darkTheme = darkTheme)
    }

    val animatedTokens = if (reduceMotion) {
        targetTokens
    } else {
        val transition = updateTransition(targetState = targetTokens, label = "islamicAppTheme")
        val colorSpec: @Composable androidx.compose.animation.core.Transition.Segment<ResolvedThemeTokens>.() -> androidx.compose.animation.core.FiniteAnimationSpec<Color> = {
            tween(durationMillis = 260, easing = FastOutSlowInEasing)
        }
        val animBg by transition.animateColor(transitionSpec = colorSpec, label = "bg") { it.background }
        val animSurface by transition.animateColor(transitionSpec = colorSpec, label = "surface") { it.surface }
        val animSurfaceVariant by transition.animateColor(transitionSpec = colorSpec, label = "surfaceVariant") { it.surfaceVariant }
        val animPrimary by transition.animateColor(transitionSpec = colorSpec, label = "primary") { it.primary }
        val animPrimaryContainer by transition.animateColor(transitionSpec = colorSpec, label = "primaryContainer") { it.primaryContainer }
        val animSecondary by transition.animateColor(transitionSpec = colorSpec, label = "secondary") { it.secondary }
        val animSecondaryContainer by transition.animateColor(transitionSpec = colorSpec, label = "secondaryContainer") { it.secondaryContainer }
        val animAccent by transition.animateColor(transitionSpec = colorSpec, label = "accent") { it.accent }
        val animGlassCard by transition.animateColor(transitionSpec = colorSpec, label = "glassCard") { it.glassCard }
        val animGlassCardStrong by transition.animateColor(transitionSpec = colorSpec, label = "glassCardStrong") { it.glassCardStrong }
        val animNavBar by transition.animateColor(transitionSpec = colorSpec, label = "navBar") { it.navigationBar }
        val animTextPrimary by transition.animateColor(transitionSpec = colorSpec, label = "textPrimary") { it.textPrimary }
        val animTextSecondary by transition.animateColor(transitionSpec = colorSpec, label = "textSecondary") { it.textSecondary }

        targetTokens.copy(
            background = animBg,
            surface = animSurface,
            surfaceVariant = animSurfaceVariant,
            primary = animPrimary,
            primaryContainer = animPrimaryContainer,
            secondary = animSecondary,
            secondaryContainer = animSecondaryContainer,
            accent = animAccent,
            glassCard = animGlassCard,
            glassCardStrong = animGlassCardStrong,
            navigationBar = animNavBar,
            textPrimary = animTextPrimary,
            textSecondary = animTextSecondary
        )
    }

    val colorScheme = remember(animatedTokens) { animatedTokens.toColorScheme() }
    val glassPalette = remember(animatedTokens, reduceMotion) {
        animatedTokens.toLiquidGlassPalette(reduceMotion = reduceMotion)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !animatedTokens.isDark
                controller.isAppearanceLightNavigationBars = !animatedTokens.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLiquidGlassPalette provides glassPalette,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IslamicAppTypography,
            content = content
        )
    }
}
