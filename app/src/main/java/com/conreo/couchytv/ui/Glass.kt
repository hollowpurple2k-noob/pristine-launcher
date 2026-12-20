package com.conreo.couchytv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Clear "liquid glass": almost no tint, so the wallpaper shows straight through; the glass
 * is suggested by a light top sheen, a soft specular highlight and a bright rim that fades
 * around the edge. Deliberately NOT tinted by the wallpaper colors.
 *
 * [fancy] = false (weak devices / safe mode) falls back to a flat translucent panel.
 */
fun Modifier.liquidGlass(
    shape: Shape,
    fancy: Boolean = true,
    base: Color = Color.Black.copy(alpha = 0.16f),
): Modifier =
    if (!fancy) {
        this
            .clip(shape)
            .background(Color(0x99121418))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
    } else {
        this
            .clip(shape)
            .background(base)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.05f),
                        Color.White.copy(alpha = 0.11f),
                    )
                )
            )
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.15f, -size.height * 0.1f),
                        radius = size.width * 0.55f,
                    )
                )
            }
            .border(
                1.2.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.45f),
                    )
                ),
                shape,
            )
    }
