package com.pisa.app.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colors of the glass surfaces (cards, bars) and the backdrop behind them. */
@Immutable
data class GlassColors(
    /** Backdrop behind the moving shapes. */
    val background: Color,
    /** Milky tint of the Haze glass. */
    val tint: Color,
    /** Edge at the top-left of a glass card, where the light catches it. */
    val borderHighlight: Color,
    /** Fainter edge at the bottom-right. */
    val borderShade: Color,
    /**
     * Whether the glass uses Haze's dark material response. Haze would otherwise pick it from the
     * OS appearance, which doesn't match the app theme (e.g. a dark app on a Mac in light mode).
     */
    val isDark: Boolean,
)

private val DarkGlassColors = GlassColors(
    background = Color(0xFF070906),
    tint = Color.White.copy(alpha = 0.17f),
    borderHighlight = Color.White.copy(alpha = 0.15f),
    borderShade = Color.White.copy(alpha = 0.06f),
    isDark = true,
)

private val LightGlassColors = GlassColors(
    background = PisaLightColorScheme.surfaceContainerHighest,
    tint = Color.White.copy(alpha = 0.45f),
    borderHighlight = Color.White.copy(alpha = 0.9f),
    borderShade = Color.White.copy(alpha = 0.25f),
    isDark = false,
)

val LocalGlassColors = staticCompositionLocalOf { DarkGlassColors }

/**
 * App theme: the brand-based Material 3 color scheme plus the glass colors.
 *
 * Dark by default: the milky glass needs a dark backdrop for contrast, so the app doesn't follow
 * the system light mode. Pass `darkTheme = isSystemInDarkTheme()` to follow it again.
 */
@Composable
fun PisaTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    val glassColors = if (darkTheme) DarkGlassColors else LightGlassColors
    CompositionLocalProvider(LocalGlassColors provides glassColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) PisaDarkColorScheme else PisaLightColorScheme,
            typography = pisaTypography(),
            content = content,
        )
    }
}

/** Shortcut to the current [GlassColors], like `MaterialTheme.colorScheme`. */
object PisaGlass {
    val colors: GlassColors
        @Composable get() = LocalGlassColors.current
}
