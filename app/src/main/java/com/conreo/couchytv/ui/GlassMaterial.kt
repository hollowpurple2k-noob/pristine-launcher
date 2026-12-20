package com.conreo.couchytv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One glass material, five thickness profiles. Pure lighting (no background sampling), so the
 * glass stays correct while panels move: tint, top sheen, a specular highlight, a luminous
 * inner edge (Fresnel-like), a crisp rim and a darker lower edge that reads as thickness.
 * Only the background layers are drawn here; content placed on top is never distorted.
 */
enum class GlassProfile(
    val base: Float,
    val sheenTop: Float,
    val sheenMid: Float,
    val sheenBottom: Float,
    val specular: Float,
    val rimStrong: Float,
    val rimWeak: Float,
    val thickness: Float,
    val innerShadow: Float,
    val elevation: Dp,
) {
    THIN(0.10f, 0.12f, 0.03f, 0.06f, 0.16f, 0.55f, 0.08f, 0.6f, 0.05f, 0.dp),
    STANDARD(0.16f, 0.20f, 0.05f, 0.11f, 0.28f, 0.85f, 0.10f, 1.2f, 0.10f, 0.dp),
    THICK(0.22f, 0.24f, 0.07f, 0.14f, 0.34f, 0.95f, 0.12f, 2.0f, 0.18f, 0.dp),
    FLOATING(0.18f, 0.22f, 0.06f, 0.12f, 0.32f, 0.90f, 0.12f, 1.4f, 0.12f, 14.dp),
    INTERACTIVE(0.14f, 0.20f, 0.05f, 0.11f, 0.30f, 0.85f, 0.10f, 1.2f, 0.10f, 0.dp),
}

fun Modifier.glass(
    profile: GlassProfile,
    shape: Shape,
    fancy: Boolean = true,
    baseAlpha: Float? = null,
    baseColor: Color = Color.Black,
    /** 0..1, read while drawing so focus changes animate without recomposition. */
    focus: () -> Float = { 0f },
): Modifier {
    if (!fancy) {
        return this
            .clip(shape)
            .background(Color(0x99121418))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
    }
    return this
        .then(
            if (profile.elevation > 0.dp && Perf.enhanced) {
                Modifier.shadow(profile.elevation, shape, clip = false)
            } else Modifier
        )
        .clip(shape)
        .drawBehind {
            val s = GlassTuning.strength
            val f = focus()
            val boost = if (Perf.enhanced) 1.15f else 1f
            val outline = shape.createOutline(size, layoutDirection, this)
            val path = outlinePath(outline)

            drawPath(path, baseColor.copy(alpha = ((baseAlpha ?: profile.base) * s).coerceIn(0f, 0.9f)))
            drawPath(
                path,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = (profile.sheenTop * s).coerceIn(0f, 1f)),
                        Color.White.copy(alpha = (profile.sheenMid * s).coerceIn(0f, 1f)),
                        Color.White.copy(alpha = (profile.sheenBottom * s).coerceIn(0f, 1f)),
                    )
                ),
            )
            // Specular highlight, top-left.
            drawRect(
                Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = (profile.specular * (1f + 0.5f * f) * boost).coerceIn(0f, 1f)),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.15f, -size.height * 0.1f),
                    radius = size.width * 0.55f,
                )
            )
            // Thickness cue: the lower edge of real glass is darker.
            if (profile.innerShadow > 0f) {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = profile.innerShadow)),
                        startY = size.height * 0.8f,
                        endY = size.height,
                    ),
                    topLeft = Offset(0f, size.height * 0.8f),
                    size = Size(size.width, size.height * 0.2f),
                )
            }
            // Luminous inner edge (the visible half of a centred stroke).
            drawPath(
                path,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = (profile.rimStrong * 0.55f * (1f + 0.4f * f)).coerceIn(0f, 1f)),
                        Color.White.copy(alpha = profile.rimWeak * 0.6f),
                        Color.White.copy(alpha = (profile.rimStrong * 0.30f).coerceIn(0f, 1f)),
                    )
                ),
                style = Stroke(width = profile.thickness.dp.toPx() * 2f),
            )
            // Crisp outer rim.
            drawPath(
                path,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = (profile.rimStrong * (1f + 0.3f * f)).coerceIn(0f, 1f)),
                        Color.White.copy(alpha = profile.rimWeak),
                        Color.White.copy(alpha = (profile.rimStrong * 0.5f).coerceIn(0f, 1f)),
                    )
                ),
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }
}

private fun outlinePath(outline: Outline): Path = when (outline) {
    is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
    is Outline.Generic -> outline.path
}
