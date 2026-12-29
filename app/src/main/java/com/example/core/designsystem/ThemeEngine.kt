package com.example.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.core.model.ThemePresetId
import com.example.core.model.ThemeStudioConfig
import kotlin.math.max
import kotlin.math.min

object GlassDesignTokens {
    val SpacingXs = 4.dp
    val SpacingSm = 8.dp
    val SpacingMd = 12.dp
    val SpacingLg = 16.dp
    val SpacingXl = 20.dp
    val SpacingXxl = 24.dp

    val RadiusSm = 12.dp
    val RadiusMd = 16.dp
    val RadiusLg = 20.dp
    val RadiusXl = 24.dp
    val RadiusPill = 50

    val ElevationSoft = 8.dp
    val ElevationMedium = 12.dp
    val ElevationFloating = 16.dp

    const val OpacityGlassLight = 0.78f
    const val OpacityGlassStrongLight = 0.90f
    const val OpacityGlassDark = 0.68f
    const val OpacityGlassStrongDark = 0.84f
}

@Immutable
data class ResolvedThemeTokens(
    val presetId: ThemePresetId,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val glassCard: Color,
    val glassCardStrong: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val borderStart: Color,
    val borderEnd: Color,
    val navigationBar: Color,
    val pillContainer: Color,
    val ambient1: Color,
    val ambient2: Color,
    val ambient3: Color,
    val ambient4: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val shadowColor: Color
)

object HexColorUtils {
    private val HEX_6_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun normalizeInput(raw: String): String {
        val cleaned = raw.trim().uppercase().replace("0X", "")
        val hexBody = cleaned.removePrefix("#").filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
        return if (hexBody.isEmpty()) "" else "#$hexBody"
    }

    fun isValidHex(input: String): Boolean {
        val normalized = if (input.trim().startsWith("#")) input.trim() else "#${input.trim()}"
        return HEX_6_REGEX.matches(normalized)
    }

    fun parseHexColorOrNull(input: String?): Color? {
        if (input.isNullOrBlank()) return null
        val trimmed = input.trim()
        val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        if (!HEX_6_REGEX.matches(withHash)) return null
        return runCatching {
            val rgb = withHash.substring(1).toLong(16).toInt()
            Color(
                red = ((rgb shr 16) and 0xFF) / 255f,
                green = ((rgb shr 8) and 0xFF) / 255f,
                blue = (rgb and 0xFF) / 255f,
                alpha = 1f
            )
        }.getOrNull()
    }

    fun toHexString(color: Color): String {
        val r = (color.red.coerceIn(0f, 1f) * 255f).toInt()
        val g = (color.green.coerceIn(0f, 1f) * 255f).toInt()
        val b = (color.blue.coerceIn(0f, 1f) * 255f).toInt()
        return String.format("#%02X%02X%02X", r, g, b)
    }

    fun contrastRatio(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    fun bestOnColor(background: Color): Color {
        val darkInk = Color(0xFF14191D)
        val lightInk = Color(0xFFFFFFFF)
        return if (contrastRatio(darkInk, background) >= contrastRatio(lightInk, background)) {
            darkInk
        } else {
            lightInk
        }
    }

    fun ensureReadablePrimaryForBackground(candidatePrimary: Color, background: Color): Color {
        val ratio = contrastRatio(candidatePrimary, background)
        if (ratio >= 3.2f) return candidatePrimary
        val bgIsDark = background.luminance() < 0.45f
        val target = if (bgIsDark) Color(0xFFF2F5F4) else Color(0xFF16221F)
        var adjusted = candidatePrimary
        for (step in 1..6) {
            adjusted = lerp(candidatePrimary, target, step * 0.14f)
            if (contrastRatio(adjusted, background) >= 3.6f) break
        }
        return adjusted
    }

    fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
        val androidColor = android.graphics.Color.HSVToColor(
            floatArrayOf(
                hue.coerceIn(0f, 360f),
                saturation.coerceIn(0f, 1f),
                value.coerceIn(0f, 1f)
            )
        )
        return Color(androidColor)
    }

    fun colorToHsv(color: Color): FloatArray {
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (color.red * 255f).toInt(),
            (color.green * 255f).toInt(),
            (color.blue * 255f).toInt(),
            hsv
        )
        return hsv
    }
}

object ThemeEngine {

    fun resolveTokens(
        config: ThemeStudioConfig,
        darkTheme: Boolean
    ): ResolvedThemeTokens {
        val basePreset = if (config.activePreset == ThemePresetId.CUSTOM && !config.useCustomColors) {
            ThemePresetId.SAGE_GREEN
        } else {
            config.activePreset
        }

        val presetTokens = presetTokensFor(basePreset, darkTheme)

        if (!config.useCustomColors) {
            return presetTokens
        }

        val customPrimary = HexColorUtils.parseHexColorOrNull(config.customPrimaryHex)
        val customBg = HexColorUtils.parseHexColorOrNull(config.customBackgroundHex)

        if (customPrimary == null && customBg == null) {
            return presetTokens
        }

        return applyCustomColors(
            base = presetTokens,
            customPrimary = customPrimary,
            customBackground = customBg,
            darkTheme = darkTheme
        )
    }

    fun presetTokensFor(preset: ThemePresetId, darkTheme: Boolean): ResolvedThemeTokens {
        return when (preset) {
            ThemePresetId.SAGE_GREEN, ThemePresetId.CUSTOM -> if (darkTheme) {
                buildDarkPreset(
                    presetId = preset,
                    background = DarkBackground,
                    surface = DarkSurface,
                    primary = MintPrimaryDark,
                    secondary = DustyBlueSecondaryDark,
                    accent = LavenderTertiaryDark,
                    ambient1 = Color(0xFF1F352E),
                    ambient2 = Color(0xFF1D2B3A),
                    ambient3 = Color(0xFF282238),
                    ambient4 = Color(0xFF2C261F)
                )
            } else {
                buildLightPreset(
                    presetId = preset,
                    background = WarmIvory,
                    surface = Color(0xFFFAF8F4),
                    primary = SagePrimaryLight,
                    secondary = DustyBlueSecondaryLight,
                    accent = LavenderTertiaryLight,
                    ambient1 = SoftSage,
                    ambient2 = DustyBlue,
                    ambient3 = LavenderMist,
                    ambient4 = SoftSand
                )
            }

            ThemePresetId.LAVENDER_DREAM -> if (darkTheme) {
                buildDarkPreset(
                    presetId = preset,
                    background = Color(0xFF14121C),
                    surface = Color(0xFF1D1A28),
                    primary = Color(0xFFCBB8F2),
                    secondary = Color(0xFFAEC8E8),
                    accent = Color(0xFFE6B7D5),
                    ambient1 = Color(0xFF2E2247),
                    ambient2 = Color(0xFF1E2942),
                    ambient3 = Color(0xFF392138),
                    ambient4 = Color(0xFF272236)
                )
            } else {
                buildLightPreset(
                    presetId = preset,
                    background = Color(0xFFF8F5FC),
                    surface = Color(0xFFFCF9FF),
                    primary = Color(0xFF634E8E),
                    secondary = Color(0xFF4B6587),
                    accent = Color(0xFF8C5376),
                    ambient1 = Color(0xFFE8DFF8),
                    ambient2 = Color(0xFFDCE6F7),
                    ambient3 = Color(0xFFF3DFF0),
                    ambient4 = Color(0xFFECE6F5)
                )
            }

            ThemePresetId.OCEAN_BLUE -> if (darkTheme) {
                buildDarkPreset(
                    presetId = preset,
                    background = Color(0xFF0E1721),
                    surface = Color(0xFF162230),
                    primary = Color(0xFF8ECAE6),
                    secondary = Color(0xFF80DED9),
                    accent = Color(0xFFB5C7ED),
                    ambient1 = Color(0xFF16334D),
                    ambient2 = Color(0xFF143C3E),
                    ambient3 = Color(0xFF1F2B47),
                    ambient4 = Color(0xFF192736)
                )
            } else {
                buildLightPreset(
                    presetId = preset,
                    background = Color(0xFFF2F7FB),
                    surface = Color(0xFFF9FCFF),
                    primary = Color(0xFF1D5C83),
                    secondary = Color(0xFF23707A),
                    accent = Color(0xFF4B5E94),
                    ambient1 = Color(0xFFD5EAF8),
                    ambient2 = Color(0xFFD2F0EE),
                    ambient3 = Color(0xFFDFE6FA),
                    ambient4 = Color(0xFFE8F1F8)
                )
            }

            ThemePresetId.ROSE_BLUSH -> if (darkTheme) {
                buildDarkPreset(
                    presetId = preset,
                    background = Color(0xFF1C1317),
                    surface = Color(0xFF261A20),
                    primary = Color(0xFFF0B4C5),
                    secondary = Color(0xFFE4C09F),
                    accent = Color(0xFFD7B6E3),
                    ambient1 = Color(0xFF44202E),
                    ambient2 = Color(0xFF3A2B1F),
                    ambient3 = Color(0xFF34223B),
                    ambient4 = Color(0xFF2B1D23)
                )
            } else {
                buildLightPreset(
                    presetId = preset,
                    background = Color(0xFFFDF5F7),
                    surface = Color(0xFFFFFAFB),
                    primary = Color(0xFF9E4461),
                    secondary = Color(0xFF876143),
                    accent = Color(0xFF7B4D82),
                    ambient1 = Color(0xFFF9DCE5),
                    ambient2 = Color(0xFFF5E6D8),
                    ambient3 = Color(0xFFEEDDF5),
                    ambient4 = Color(0xFFF7E9EE)
                )
            }

            ThemePresetId.WARM_CREAM -> if (darkTheme) {
                buildDarkPreset(
                    presetId = preset,
                    background = Color(0xFF191510),
                    surface = Color(0xFF231D16),
                    primary = Color(0xFFE5C496),
                    secondary = Color(0xFFB5C9B4),
                    accent = Color(0xFFD9AE94),
                    ambient1 = Color(0xFF3D2E1B),
                    ambient2 = Color(0xFF243326),
                    ambient3 = Color(0xFF3A261E),
                    ambient4 = Color(0xFF2E261D)
                )
            } else {
                buildLightPreset(
                    presetId = preset,
                    background = Color(0xFFFAF5EC),
                    surface = Color(0xFFFFFCF6),
                    primary = Color(0xFF7B5728),
                    secondary = Color(0xFF4C6851),
                    accent = Color(0xFF8F5239),
                    ambient1 = Color(0xFFF3E4CA),
                    ambient2 = Color(0xFFDFEADA),
                    ambient3 = Color(0xFFF2DDD0),
                    ambient4 = Color(0xFFEDE4D4)
                )
            }

            ThemePresetId.MINT_FRESH -> if (darkTheme) {
                buildDarkPreset(
                    presetId = preset,
                    background = Color(0xFF0E1A18),
                    surface = Color(0xFF152522),
                    primary = Color(0xFF86E3C6),
                    secondary = Color(0xFF93D5E8),
                    accent = Color(0xFFC9D99B),
                    ambient1 = Color(0xFF133B32),
                    ambient2 = Color(0xFF153442),
                    ambient3 = Color(0xFF283621),
                    ambient4 = Color(0xFF182A27)
                )
            } else {
                buildLightPreset(
                    presetId = preset,
                    background = Color(0xFFF1FAF7),
                    surface = Color(0xFFF8FFFC),
                    primary = Color(0xFF147259),
                    secondary = Color(0xFF246A84),
                    accent = Color(0xFF567336),
                    ambient1 = Color(0xFFCFF4E7),
                    ambient2 = Color(0xFFD2EEF7),
                    ambient3 = Color(0xFFE4F0D0),
                    ambient4 = Color(0xFFE1F5EE)
                )
            }

            ThemePresetId.MIDNIGHT_EMERALD -> if (darkTheme) {
                buildDarkPreset(
                    presetId = preset,
                    background = Color(0xFF091410),
                    surface = Color(0xFF10201A),
                    primary = Color(0xFF5FD3A6),
                    secondary = Color(0xFFE4C46E),
                    accent = Color(0xFF7EC8D9),
                    ambient1 = Color(0xFF0F3829),
                    ambient2 = Color(0xFF2E2712),
                    ambient3 = Color(0xFF122C38),
                    ambient4 = Color(0xFF152921)
                )
            } else {
                buildLightPreset(
                    presetId = preset,
                    background = Color(0xFFF0F6F3),
                    surface = Color(0xFFF8FCFA),
                    primary = Color(0xFF0F6B4E),
                    secondary = Color(0xFF8A691B),
                    accent = Color(0xFF1D6A7B),
                    ambient1 = Color(0xFFCFEBE0),
                    ambient2 = Color(0xFFF2E6C4),
                    ambient3 = Color(0xFFD1EBF2),
                    ambient4 = Color(0xFFE0EFE8)
                )
            }

            ThemePresetId.GRAPHITE_DARK -> if (darkTheme) {
                buildDarkPreset(
                    presetId = preset,
                    background = Color(0xFF111317),
                    surface = Color(0xFF1A1D24),
                    primary = Color(0xFFA9BDD9),
                    secondary = Color(0xFFD9BE8B),
                    accent = Color(0xFF9AC9BE),
                    ambient1 = Color(0xFF252B38),
                    ambient2 = Color(0xFF332D21),
                    ambient3 = Color(0xFF1E302E),
                    ambient4 = Color(0xFF22252D)
                )
            } else {
                buildLightPreset(
                    presetId = preset,
                    background = Color(0xFFF3F4F7),
                    surface = Color(0xFFFAFAFC),
                    primary = Color(0xFF384558),
                    secondary = Color(0xFF6F5B37),
                    accent = Color(0xFF34625A),
                    ambient1 = Color(0xFFDDE2EC),
                    ambient2 = Color(0xFFECE3D3),
                    ambient3 = Color(0xFFD8EAE5),
                    ambient4 = Color(0xFFE6E8EE)
                )
            }
        }
    }

    private fun applyCustomColors(
        base: ResolvedThemeTokens,
        customPrimary: Color?,
        customBackground: Color?,
        darkTheme: Boolean
    ): ResolvedThemeTokens {
        val rawBg = customBackground ?: base.background
        // Ensure background luminance matches user's active Light/Dark expectation subtly if custom background conflicts strongly,
        // while keeping user's hue intact and guaranteeing text contrast!
        val resolvedBg = if (customBackground != null) {
            if (darkTheme && rawBg.luminance() > 0.45f) {
                lerp(rawBg, Color(0xFF111518), 0.78f)
            } else if (!darkTheme && rawBg.luminance() < 0.28f) {
                lerp(rawBg, Color(0xFFF6F5F1), 0.80f)
            } else {
                rawBg
            }
        } else {
            base.background
        }

        val bgIsDark = resolvedBg.luminance() < 0.40f
        val rawPrimary = customPrimary ?: base.primary
        val safePrimary = HexColorUtils.ensureReadablePrimaryForBackground(rawPrimary, resolvedBg)
        val onPrimary = HexColorUtils.bestOnColor(safePrimary)
        val primaryContainer = if (bgIsDark) {
            lerp(resolvedBg, safePrimary, 0.28f)
        } else {
            lerp(Color.White, safePrimary, 0.20f)
        }
        val onPrimaryContainer = if (bgIsDark) {
            lerp(safePrimary, Color.White, 0.65f)
        } else {
            lerp(safePrimary, Color(0xFF101815), 0.45f)
        }

        val secondary = lerp(safePrimary, base.secondary, 0.52f)
        val onSecondary = HexColorUtils.bestOnColor(secondary)
        val secondaryContainer = if (bgIsDark) {
            lerp(resolvedBg, secondary, 0.24f)
        } else {
            lerp(Color.White, secondary, 0.17f)
        }
        val onSecondaryContainer = if (bgIsDark) {
            lerp(secondary, Color.White, 0.62f)
        } else {
            lerp(secondary, Color(0xFF121920), 0.45f)
        }

        val accent = lerp(safePrimary, base.accent, 0.65f)
        val onAccent = HexColorUtils.bestOnColor(accent)
        val accentContainer = if (bgIsDark) {
            lerp(resolvedBg, accent, 0.24f)
        } else {
            lerp(Color.White, accent, 0.17f)
        }
        val onAccentContainer = if (bgIsDark) {
            lerp(accent, Color.White, 0.62f)
        } else {
            lerp(accent, Color(0xFF1C1726), 0.45f)
        }

        val surface = if (bgIsDark) {
            lerp(resolvedBg, Color.White, 0.055f)
        } else {
            lerp(resolvedBg, Color.White, 0.65f)
        }
        val surfaceVariant = if (bgIsDark) {
            lerp(resolvedBg, safePrimary, 0.14f)
        } else {
            lerp(resolvedBg, safePrimary, 0.10f)
        }
        val textPrimary = if (bgIsDark) Color(0xFFF3F3F0) else Color(0xFF1B2024)
        val textSecondary = if (bgIsDark) Color(0xFFBDC4CA) else Color(0xFF535B63)
        val glassCard = if (bgIsDark) {
            surface.copy(alpha = 0.72f)
        } else {
            Color.White.copy(alpha = 0.78f)
        }
        val glassCardStrong = if (bgIsDark) {
            surface.copy(alpha = 0.88f)
        } else {
            Color.White.copy(alpha = 0.90f)
        }
        val border = if (bgIsDark) {
            Color.White.copy(alpha = 0.18f)
        } else {
            lerp(safePrimary, Color.Black, 0.1f).copy(alpha = 0.18f)
        }
        val navigationBar = if (bgIsDark) {
            surface.copy(alpha = 0.86f)
        } else {
            lerp(resolvedBg, Color.White, 0.55f).copy(alpha = 0.88f)
        }

        return ResolvedThemeTokens(
            presetId = ThemePresetId.CUSTOM,
            isDark = bgIsDark,
            background = resolvedBg,
            surface = surface,
            surfaceVariant = surfaceVariant,
            glassCard = glassCard,
            glassCardStrong = glassCardStrong,
            primary = safePrimary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            accent = accent,
            onAccent = onAccent,
            accentContainer = accentContainer,
            onAccentContainer = onAccentContainer,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            border = border,
            borderStart = if (bgIsDark) Color(0x42FFFFFF) else Color(0xEDFFFFFF),
            borderEnd = safePrimary.copy(alpha = if (bgIsDark) 0.24f else 0.34f),
            navigationBar = navigationBar,
            pillContainer = primaryContainer.copy(alpha = 0.84f),
            ambient1 = lerp(resolvedBg, safePrimary, if (bgIsDark) 0.34f else 0.25f),
            ambient2 = lerp(resolvedBg, secondary, if (bgIsDark) 0.30f else 0.22f),
            ambient3 = lerp(resolvedBg, accent, if (bgIsDark) 0.28f else 0.20f),
            ambient4 = lerp(resolvedBg, surfaceVariant, 0.65f),
            shimmerBase = primaryContainer.copy(alpha = 0.48f),
            shimmerHighlight = if (bgIsDark) safePrimary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.78f),
            shadowColor = if (bgIsDark) Color(0x48000000) else Color(0x16242D35)
        )
    }

    private fun buildLightPreset(
        presetId: ThemePresetId,
        background: Color,
        surface: Color,
        primary: Color,
        secondary: Color,
        accent: Color,
        ambient1: Color,
        ambient2: Color,
        ambient3: Color,
        ambient4: Color
    ): ResolvedThemeTokens {
        val primaryContainer = lerp(Color.White, primary, 0.16f)
        val onPrimaryContainer = lerp(primary, Color(0xFF0E1614), 0.48f)
        val secondaryContainer = lerp(Color.White, secondary, 0.16f)
        val onSecondaryContainer = lerp(secondary, Color(0xFF101820), 0.48f)
        val accentContainer = lerp(Color.White, accent, 0.16f)
        val onAccentContainer = lerp(accent, Color(0xFF1B1424), 0.48f)
        val surfaceVariant = lerp(background, primary, 0.08f)

        return ResolvedThemeTokens(
            presetId = presetId,
            isDark = false,
            background = background,
            surface = surface,
            surfaceVariant = surfaceVariant,
            glassCard = Color.White.copy(alpha = GlassDesignTokens.OpacityGlassLight),
            glassCardStrong = Color.White.copy(alpha = GlassDesignTokens.OpacityGlassStrongLight),
            primary = primary,
            onPrimary = HexColorUtils.bestOnColor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = HexColorUtils.bestOnColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            accent = accent,
            onAccent = HexColorUtils.bestOnColor(accent),
            accentContainer = accentContainer,
            onAccentContainer = onAccentContainer,
            textPrimary = Color(0xFF20262B),
            textSecondary = Color(0xFF565E66),
            border = lerp(background, primary, 0.28f).copy(alpha = 0.55f),
            borderStart = Color(0xF0FFFFFF),
            borderEnd = primary.copy(alpha = 0.24f),
            navigationBar = lerp(background, Color.White, 0.55f).copy(alpha = 0.88f),
            pillContainer = primaryContainer.copy(alpha = 0.86f),
            ambient1 = ambient1,
            ambient2 = ambient2,
            ambient3 = ambient3,
            ambient4 = ambient4,
            shimmerBase = primaryContainer.copy(alpha = 0.52f),
            shimmerHighlight = Color(0xCCFFFFFF),
            shadowColor = Color(0x16242D35)
        )
    }

    private fun buildDarkPreset(
        presetId: ThemePresetId,
        background: Color,
        surface: Color,
        primary: Color,
        secondary: Color,
        accent: Color,
        ambient1: Color,
        ambient2: Color,
        ambient3: Color,
        ambient4: Color
    ): ResolvedThemeTokens {
        val primaryContainer = lerp(surface, primary, 0.24f)
        val onPrimaryContainer = lerp(primary, Color.White, 0.65f)
        val secondaryContainer = lerp(surface, secondary, 0.22f)
        val onSecondaryContainer = lerp(secondary, Color.White, 0.62f)
        val accentContainer = lerp(surface, accent, 0.22f)
        val onAccentContainer = lerp(accent, Color.White, 0.62f)
        val surfaceVariant = lerp(surface, primary, 0.12f)

        return ResolvedThemeTokens(
            presetId = presetId,
            isDark = true,
            background = background,
            surface = surface,
            surfaceVariant = surfaceVariant,
            glassCard = surface.copy(alpha = GlassDesignTokens.OpacityGlassDark),
            glassCardStrong = surface.copy(alpha = GlassDesignTokens.OpacityGlassStrongDark),
            primary = primary,
            onPrimary = HexColorUtils.bestOnColor(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = HexColorUtils.bestOnColor(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            accent = accent,
            onAccent = HexColorUtils.bestOnColor(accent),
            accentContainer = accentContainer,
            onAccentContainer = onAccentContainer,
            textPrimary = Color(0xFFF2EFE9),
            textSecondary = Color(0xFFB8C0C7),
            border = Color.White.copy(alpha = 0.16f),
            borderStart = Color(0x40FFFFFF),
            borderEnd = primary.copy(alpha = 0.22f),
            navigationBar = surface.copy(alpha = 0.86f),
            pillContainer = primaryContainer.copy(alpha = 0.72f),
            ambient1 = ambient1,
            ambient2 = ambient2,
            ambient3 = ambient3,
            ambient4 = ambient4,
            shimmerBase = primaryContainer.copy(alpha = 0.45f),
            shimmerHighlight = primary.copy(alpha = 0.26f),
            shadowColor = Color(0x4A000000)
        )
    }
}
