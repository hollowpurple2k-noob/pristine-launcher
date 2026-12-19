package com.conreo.couchytv.ui

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.conreo.couchytv.audio.Sfx
import com.conreo.couchytv.diag.AppLog
import com.conreo.couchytv.diag.SafeMode

/** One motion language for the whole launcher: the same few springs everywhere. */
object Motion {
    val Focus: SpringSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 320f)
    val Soft: SpringSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 260f)
    val Squish: SpringSpec<Float> = spring(dampingRatio = 0.42f, stiffness = 600f)
}

/** Where the last pressed icon/button was (window px). Menus grow out of this point. */
object MenuOrigin {
    @Volatile var x: Float = -1f
    @Volatile var y: Float = -1f
    fun set(cx: Float, cy: Float) { x = cx; y = cy }
}

/** LOW = plain translucent UI, MID/HIGH = full glass. Safe mode always forces LOW. */
object PerfTier {
    enum class Level { LOW, MID, HIGH }

    @Volatile private var cached: Level? = null

    fun level(context: Context): Level {
        if (SafeMode.active) return Level.LOW
        cached?.let { return it }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val lowRam = am?.isLowRamDevice == true
        val mem = am?.memoryClass ?: 128
        val lvl = when {
            lowRam || mem <= 96 || Build.VERSION.SDK_INT < 24 -> Level.LOW
            mem <= 192 || Build.VERSION.SDK_INT < 29 -> Level.MID
            else -> Level.HIGH
        }
        AppLog.i("PerfTier", "tier=$lvl (lowRam=$lowRam, heap=${mem}MB, API ${Build.VERSION.SDK_INT})")
        cached = lvl
        return lvl
    }
}

@Composable
fun rememberFancy(): Boolean {
    val c = LocalContext.current
    return remember { PerfTier.level(c) != PerfTier.Level.LOW }
}

/**
 * Premium focus: a spring lift (scale + rise) with a soft accent bloom behind the item.
 * [focused] drives it; pass false to keep an item flat.
 */
fun Modifier.focusLift(
    focused: Boolean,
    accent: Color,
    lift: Dp = 8.dp,
    scale: Float = 1.07f,
    glow: Boolean = true,
): Modifier = composed {
    val p = animateFloatAsState(if (focused) 1f else 0f, Motion.Focus, label = "lift")
    val liftPx = with(LocalDensity.current) { lift.toPx() }
    this
        .graphicsLayer {
            val v = p.value
            val s = 1f + (scale - 1f) * v
            scaleX = s
            scaleY = s
            translationY = -liftPx * v
        }
        .drawBehind {
            val v = p.value
            if (glow && v > 0.01f) {
                val center = Offset(size.width / 2f, size.height * 0.62f)
                val r = size.maxDimension * 0.8f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.30f * v), Color.Transparent),
                        center = center,
                        radius = r,
                    ),
                    radius = r,
                    center = center,
                )
            }
        }
}

/** Squash & stretch on OK press: squishes wide on press, springs back with a soft overshoot. */
fun Modifier.squishPress(sound: Boolean = true): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val sx = animateFloatAsState(if (pressed) 1.035f else 1f, Motion.Squish, label = "sx")
    val sy = animateFloatAsState(if (pressed) 0.93f else 1f, Motion.Squish, label = "sy")
    this
        .onPreviewKeyEvent { e ->
            val select = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
            if (select) {
                if (e.type == KeyEventType.KeyDown && !pressed) {
                    pressed = true
                    if (sound) Sfx.play(Sfx.Kind.PRESS)
                } else if (e.type == KeyEventType.KeyUp && pressed) {
                    pressed = false
                    if (sound) Sfx.play(Sfx.Kind.RELEASE)
                }
            }
            false
        }
        .graphicsLayer {
            scaleX = sx.value
            scaleY = sy.value
        }
}

/** Grows a popup out of [MenuOrigin] (the icon that opened it); progress 0..1. */
fun Modifier.growFromOrigin(progress: () -> Float, selfCenter: () -> Offset): Modifier =
    this.graphicsLayer {
        val a = progress()
        val s = 0.35f + 0.65f * a
        scaleX = s
        scaleY = s
        alpha = a.coerceIn(0f, 1f)
        val c = selfCenter()
        if (MenuOrigin.x >= 0f && c != Offset.Zero) {
            translationX = (MenuOrigin.x - c.x) * (1f - a)
            translationY = (MenuOrigin.y - c.y) * (1f - a)
        }
    }
