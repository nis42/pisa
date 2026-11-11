package com.pisa.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.pisa.app.core.designsystem.theme.PisaBrand
import com.pisa.app.core.designsystem.theme.PisaGlass
import com.pisa.app.core.designsystem.theme.darken
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

/**
 * The backdrop that glass surfaces blur. Provided by [GlassBackground]; null outside of it, where
 * [GlassCard] falls back to a plain milky fill.
 */
val LocalGlassBackdrop = staticCompositionLocalOf<HazeState?> { null }

/**
 * One colored disc drifting on an ellipse around [center]. Positions and sizes are fractions of the
 * screen; the disc is shaded from [light] (top-left) to [deep] (bottom-right).
 */
@Immutable
private data class Blob(
    val light: Color,
    val deep: Color,
    val center: Offset,
    val radius: Float,
    val orbit: Offset,
    /** Whole laps per animation cycle, so the loop restarts without a jump. Negative runs the other way. */
    val laps: Int,
    val phase: Float,
)

private const val CYCLE_MILLIS = 60_000
private const val TWO_PI = 2 * PI.toFloat()

/**
 * Time between animation steps. The discs move a few pixels per second under a 90dp blur, so 20 steps
 * a second look smooth while redrawing the blur and every glass surface a third as often as at 60 fps.
 */
private val Step = 50.milliseconds

/** How much the disc colors are darkened, so they glow against the dark backdrop instead of glaring. */
private const val BLOB_DARKENING = 0.5f

/** Blurs the discs into soft glowing clouds. */
private val BlobBlur = HazeBlurStyle {
    blurRadius(90.dp)
    noiseFactor(0f)
}

/**
 * Screen background for the glass design: heavily blurred colored discs slowly drifting over a dark
 * backdrop, behind [content]. Glass surfaces ([GlassCard], the navigation bar) refract them via
 * [LocalGlassBackdrop]. [content] gets `onBackground` as its content color, so plain text is readable.
 *
 * The animation runs only while the app is resumed, and it is only read while drawing: it redraws
 * the discs but never recomposes [content].
 */
@Composable
fun GlassBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val glass = PisaGlass.colors
    val backdrop = rememberHazeState()
    val blobs = remember(colorScheme) {
        listOf(
            Blob(colorScheme.primary, colorScheme.primaryContainer, Offset(0.82f, 0.14f), 0.44f, Offset(0.08f, 0.05f), 1, 0f),
            Blob(colorScheme.tertiary, colorScheme.tertiaryContainer, Offset(0.15f, 0.38f), 0.38f, Offset(0.06f, 0.08f), -1, 1.4f),
            Blob(PisaBrand, colorScheme.secondary, Offset(0.70f, 0.62f), 0.30f, Offset(0.20f, 0.06f), 2, 2.6f),
            Blob(colorScheme.primary, colorScheme.tertiaryContainer, Offset(0.25f, 0.88f), 0.36f, Offset(0.08f, 0.04f), -2, 4.1f),
            Blob(colorScheme.tertiary, colorScheme.primaryContainer, Offset(0.92f, 0.92f), 0.33f, Offset(0.05f, 0.05f), 1, 5.3f),
        ).map { it.copy(light = it.light.darken(BLOB_DARKENING), deep = it.deep.darken(BLOB_DARKENING)) }
    }
    val time = rememberBlobTime()

    Box(modifier = modifier.fillMaxSize().background(glass.background)) {
        // Only the (blurred) discs are the glass source; the content on top is a sibling, so glass
        // never picks up itself.
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(backdrop)
                .hazeBlur(input = HazeInput.Content, style = BlobBlur)
                .drawWithCache {
                    // Built once per size: each gradient is laid out around the origin and moved with the disc.
                    val radii = blobs.map { it.radius * size.minDimension }
                    val brushes = blobs.mapIndexed { index, blob ->
                        val radius = radii[index]
                        Brush.linearGradient(
                            colors = listOf(blob.light, blob.deep),
                            start = Offset(-radius, -radius),
                            end = Offset(radius, radius),
                        )
                    }
                    onDrawBehind {
                        val t = time.floatValue
                        blobs.forEachIndexed { index, blob ->
                            val angle = blob.laps * t + blob.phase
                            translate(
                                left = (blob.center.x + blob.orbit.x * sin(angle)) * size.width,
                                top = (blob.center.y + blob.orbit.y * cos(angle)) * size.height,
                            ) {
                                drawCircle(brush = brushes[index], radius = radii[index], center = Offset.Zero)
                            }
                        }
                    }
                },
        )
        CompositionLocalProvider(
            LocalGlassBackdrop provides backdrop,
            LocalContentColor provides colorScheme.onBackground,
        ) {
            content()
        }
    }
}

/**
 * Animation time in radians (0 until 2π per [CYCLE_MILLIS]), advanced every [Step] while the
 * app is resumed. Paused in the background, it continues where it stopped.
 */
@Composable
private fun rememberBlobTime(): MutableFloatState {
    val time = remember { mutableFloatStateOf(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = withFrameMillis { it }
            while (true) {
                delay(Step)
                val now = withFrameMillis { it }
                time.floatValue = (time.floatValue + (now - last) * TWO_PI / CYCLE_MILLIS) % TWO_PI
                last = now
            }
        }
    }
    return time
}
