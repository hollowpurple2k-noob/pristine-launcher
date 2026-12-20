package com.conreo.couchytv.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape

/** Kept for existing call sites; delegates to the unified [glass] material. */
fun Modifier.liquidGlass(
    shape: Shape,
    fancy: Boolean = true,
    base: Color = Color.Black.copy(alpha = 0.16f),
    profile: GlassProfile = GlassProfile.STANDARD,
): Modifier = glass(
    profile = profile,
    shape = shape,
    fancy = fancy,
    baseAlpha = base.alpha,
    baseColor = base.copy(alpha = 1f),
)
