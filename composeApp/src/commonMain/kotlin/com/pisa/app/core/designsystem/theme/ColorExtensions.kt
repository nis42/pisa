package com.pisa.app.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Returns this color darkened by [fraction]: `0f` leaves it unchanged, `1f` makes it black.
 *
 * Blends toward black perceptually (Compose's [lerp] works in Oklab), so the hue stays recognizable
 * instead of drifting muddy. Alpha is kept.
 */
fun Color.darken(fraction: Float = .5f): Color {
    require(fraction in 0f..1f) { "fraction must be in 0..1, was $fraction" }
    return lerp(this, Color.Black.copy(alpha = alpha), fraction)
}
