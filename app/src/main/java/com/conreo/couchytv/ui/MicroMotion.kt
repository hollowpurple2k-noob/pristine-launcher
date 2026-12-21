package com.conreo.couchytv.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * A catalogue of 100 event-driven micro-motion recipes.
 *
 * Recipes are deliberately small: no infinite transitions, no per-frame timers,
 * no blur, and no off-screen animation. They run only while a control changes
 * state (focus/press/selection), and become static in LIGHT performance mode.
 */
data class MicroMotionRecipe(
    val durationMs: Int,
    val scaleX: Float,
    val scaleY: Float,
    val translateY: Float,
    val rotationZ: Float,
)

object MicroMotion {
    private val families = listOf(
        { i: Float -> MicroMotionRecipe(110 + (i * 40).toInt(), 1f + .012f*i, 1f + .012f*i, -1.5f*i, 0f) },
        { i: Float -> MicroMotionRecipe(120 + (i * 45).toInt(), 1f + .018f*i, 1f - .008f*i, 0f, 0f) },
        { i: Float -> MicroMotionRecipe(100 + (i * 35).toInt(), 1f - .006f*i, 1f + .016f*i, -2f*i, 0f) },
        { i: Float -> MicroMotionRecipe(130 + (i * 40).toInt(), 1f, 1f, -3f*i, 0f) },
        { i: Float -> MicroMotionRecipe(120 + (i * 50).toInt(), 1f + .01f*i, 1f + .01f*i, 0f, .8f*i) },
        { i: Float -> MicroMotionRecipe(100 + (i * 35).toInt(), 1f + .014f*i, 1f + .004f*i, 0f, -.7f*i) },
        { i: Float -> MicroMotionRecipe(140 + (i * 45).toInt(), 1f + .008f*i, 1f + .008f*i, -2.5f*i, .35f*i) },
        { i: Float -> MicroMotionRecipe(110 + (i * 40).toInt(), 1f - .004f*i, 1f - .004f*i, 1.5f*i, 0f) },
        { i: Float -> MicroMotionRecipe(150 + (i * 50).toInt(), 1f + .02f*i, 1f + .02f*i, -1f*i, 0f) },
        { i: Float -> MicroMotionRecipe(90 + (i * 45).toInt(), 1f + .006f*i, 1f + .012f*i, -2f*i, -.25f*i) },
    )

    /** Exactly 100 deterministic presets: ten motion families × ten strengths. */
    val presets: List<MicroMotionRecipe> = List(100) { index ->
        val strength = ((index % 10) + 1) / 10f
        families[index / 10](strength)
    }

    fun recipe(index: Int): MicroMotionRecipe = presets[index.coerceIn(0, 99)]
}

/** Applies one tiny focus/selection response. Keep [active] event-driven. */
fun Modifier.microMotion(index: Int, active: Boolean): Modifier = composed {
    val recipe = MicroMotion.recipe(index)
    val enabled = Perf.fancy
    val progress = animateFloatAsState(
        targetValue = if (active && enabled) 1f else 0f,
        animationSpec = tween(recipe.durationMs, easing = FastOutSlowInEasing),
        label = "microMotion$index",
    )
    graphicsLayer {
        val p = progress.value
        scaleX = 1f + (recipe.scaleX - 1f) * p
        scaleY = 1f + (recipe.scaleY - 1f) * p
        translationY = recipe.translateY * p
        rotationZ = recipe.rotationZ * p
    }
}
