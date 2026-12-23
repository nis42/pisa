package com.pisa.app.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pisa.app.core.designsystem.theme.PisaGlass
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.GlassDefaults
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

private val GlassCardShape = RoundedCornerShape(28.dp)
private val NoCorners = RoundedCornerShape(0.dp)

/**
 * Haze's dark material response (same values as its internal `regularDark`). [GlassStyle.regular]
 * picks light or dark from the OS appearance, so we force the variant that matches [PisaGlass].
 */
private val DarkGlassResponse = GlassStyle {
    specularIntensity(0.38f)
    edgeShadow(Color.Black.copy(alpha = 0.32f))
    ambientResponse(0.08f)
    contrast(0.08f)
    whitePoint(-0.22f)
    chromaMultiplier(1.1f)
}

/** Haze's light material response (its `GlassDefaults`, written by `regularLight`). */
private val LightGlassResponse = GlassStyle {
    specularIntensity(GlassDefaults.specularIntensity)
    edgeShadow(GlassDefaults.edgeShadow)
    ambientResponse(GlassDefaults.ambientResponse)
    contrast(GlassDefaults.contrast)
    whitePoint(GlassDefaults.whitePoint)
    chromaMultiplier(GlassDefaults.chromaMultiplier)
}

/**
 * Card made of Haze glass over [GlassBackground]: blur, milky tint, specular highlight and edge
 * lighting all come from [hazeGlass]. Clickable when [onClick] is set.
 *
 * The card has a thin edge, bright at the top-left and faint at the bottom-right. Clickable cards get
 * a Material ripple (with hover and focus state layers), and on keyboard focus the edge becomes a
 * primary-colored outline. All of these sit *outside* the glass in the modifier chain, so they are
 * drawn on top of the finished glass and clipped to [shape]. Drawn inside the glass they would be bent by
 * its refraction and look misplaced. The glass additionally lights up via the shared interactions.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = GlassCardShape,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isClickable = onClick != null
    // The clickable itself shows nothing; the ripple is attached above the glass (see KDoc).
    val clickModifier = if (onClick != null) {
        Modifier.clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val rippleModifier = if (isClickable) Modifier.indication(interactionSource, ripple()) else Modifier
    val glassColors = PisaGlass.colors
    val edge = remember(glassColors) {
        Brush.linearGradient(listOf(glassColors.borderHighlight, glassColors.borderShade))
    }
    val borderModifier = if (isFocused) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
    } else {
        Modifier.border(1.dp, edge, shape)
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .clip(shape)
                .then(rippleModifier)
                .then(borderModifier)
                .glass(shape, interactionSource.takeIf { isClickable })
                .then(clickModifier),
            content = content,
        )
    }
}

/**
 * Turns this element into milky Haze glass with the given [shape], refracting and blurring the
 * [GlassBackground] behind it. Outside a [GlassBackground] it is just the milky tint.
 *
 * @param shape a rounded-corner shape (including [androidx.compose.foundation.shape.CircleShape]) or
 *   [RectangleShape]; these are the shapes Haze glass can draw.
 * @param interactionSource lets the glass light up on hover, press and focus.
 */
@Composable
fun Modifier.glass(shape: Shape, interactionSource: InteractionSource? = null): Modifier {
    val glassShape = shape.toGlassShape()
    val glassColors = PisaGlass.colors
    val glassTint = glassColors.tint
    val isDark = glassColors.isDark
    val backdrop = LocalGlassBackdrop.current
    // Styles compare by identity, so they must be remembered. The response written after `regular`
    // overrides its OS-dependent light/dark choice (last write wins).
    val style = remember(glassTint, isDark, glassShape) {
        GlassStyle.regular.then(if (isDark) DarkGlassResponse else LightGlassResponse).then {
            tint(glassTint)
            shape(glassShape)
        }
    }
    val input = remember(backdrop) { if (backdrop != null) HazeInput.Backdrop(backdrop) else HazeInput.Backdrop() }
    return hazeGlass(input = input, style = style, interactionSource = interactionSource)
}

private fun Shape.toGlassShape(): RoundedCornerShape = when (this) {
    is RoundedCornerShape -> this
    RectangleShape -> NoCorners
    else -> throw IllegalArgumentException("Glass supports rounded-corner and rectangle shapes, not $this")
}

/** Top app bar that lets [GlassBackground] show through. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun glassTopAppBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Color.Transparent,
)
