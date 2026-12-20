package com.conreo.couchytv.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.conreo.couchytv.diag.AppLog
import kotlin.math.abs

/** Everything needed to draw one depth wallpaper, prepared off the main thread. */
internal const val GRID_W = 64
internal const val GRID_H = 36

data class DepthLayers(
    val id: String,
    val bg: ImageBitmap,
    val fg: ImageBitmap?,
    /** 64x36 alpha map of the cutout (null when there is no cutout). */
    val alphaGrid: ByteArray?,
    /** Accent colour taken once from the wallpaper. */
    val ambient: Color,
) {
    /**
     * Best top position (fraction of screen height) for a clock that is [h] screen-heights tall:
     * partly behind the subject so the depth effect shows, but never mostly hidden.
     */
    fun bestClockY(h: Float): Float {
        val g = alphaGrid ?: return 0.10f
        val x0 = (GRID_W * 0.2f).toInt()
        val x1 = (GRID_W * 0.8f).toInt()
        var best = 0.04f
        var bestScore = Float.MAX_VALUE
        val maxY = (0.92f - h).coerceAtLeast(0.02f)
        var y = 0.02f
        while (y <= maxY + 0.001f) {
            val ya = (y * GRID_H).toInt().coerceIn(0, GRID_H - 1)
            val yb = ((y + h) * GRID_H).toInt().coerceIn(ya + 1, GRID_H)
            var sum = 0f
            var cnt = 0
            for (yy in ya until yb) for (xx in x0 until x1) {
                sum += (g[yy * GRID_W + xx].toInt() and 0xFF) / 255f
                cnt++
            }
            val cov = if (cnt == 0) 0f else sum / cnt
            val score = abs(cov - 0.28f) + (if (cov > 0.55f) 1f else 0f) + y * 0.15f
            if (score < bestScore) {
                bestScore = score
                best = y
            }
            y += 0.02f
        }
        return best
    }
}

object DepthEngine {
    private const val TAG = "DepthEngine"

    /** Loads both layers, validates alignment, picks the clock position and ambient colour. */
    fun load(context: Context, entry: DepthEntry, maxWidth: Int = 1280): DepthLayers? {
        val bg = DepthWallpapers.loadBitmap(context, entry.bg, maxWidth) ?: return null
        var fg = DepthWallpapers.loadBitmap(context, entry.fg, maxWidth)
        if (fg != null && (fg.width != bg.width || fg.height != bg.height)) {
            // Different sizes would misalign the layers: never show a broken cutout.
            AppLog.w(TAG, "${entry.id}: foreground ${fg.width}x${fg.height} != background ${bg.width}x${bg.height}, ignoring cutout")
            fg = null
        }
        val grid = buildAlphaGrid(fg)
        val ambient = ambientColor(bg)
        AppLog.i(TAG, "${entry.id}: ready (cutout=${fg != null})")
        return DepthLayers(entry.id, bg.asImageBitmap(), fg?.asImageBitmap(), grid, ambient)
    }

    private fun buildAlphaGrid(fg: Bitmap?): ByteArray? {
        if (fg == null) return null
        return runCatching {
            val small = Bitmap.createScaledBitmap(fg, GRID_W, GRID_H, true)
            val px = IntArray(GRID_W * GRID_H)
            small.getPixels(px, 0, GRID_W, 0, 0, GRID_W, GRID_H)
            if (small !== fg) small.recycle()
            ByteArray(px.size) { i -> (px[i] ushr 24).toByte() }
        }.getOrNull()
    }

    private fun ambientColor(bg: Bitmap): Color = runCatching {
        val w = 24
        val h = 14
        val small = Bitmap.createScaledBitmap(bg, w, h, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        if (small !== bg) small.recycle()
        var r = 0f
        var g = 0f
        var b = 0f
        var wt = 0f
        val hsv = FloatArray(3)
        for (p in px) {
            android.graphics.Color.colorToHSV(p, hsv)
            val weight = hsv[1] * hsv[2] + 0.02f
            r += android.graphics.Color.red(p) * weight
            g += android.graphics.Color.green(p) * weight
            b += android.graphics.Color.blue(p) * weight
            wt += weight
        }
        val avg = android.graphics.Color.rgb((r / wt).toInt(), (g / wt).toInt(), (b / wt).toInt())
        android.graphics.Color.colorToHSV(avg, hsv)
        hsv[1] = hsv[1].coerceIn(0.35f, 0.85f)
        hsv[2] = hsv[2].coerceIn(0.65f, 1f)
        Color(android.graphics.Color.HSVToColor(hsv))
    }.getOrDefault(Color.White)
}

/**
 * Background, then the clock, then the foreground cutout on top. Both images use the same crop
 * and the same base scale, so they stay aligned; parallax only moves them relative to each
 * other by a few dp.
 */
@Composable
fun DepthWallpaper(
    layers: DepthLayers,
    clock: ClockSpec,
    showClock: Boolean,
    modifier: Modifier = Modifier,
    bigClock: Boolean = false,
    zoom: () -> Float = { 1f },
    parallax: () -> Float = { 0f },
) {
    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) {
        val autoY = remember(layers, clock.style, clock.size, clock.layout, clock.stretch, clock.date) {
            layers.bestClockY(clock.heightFrac())
        }
        val topFrac = when (clock.pos) {
            1 -> 0.03f
            2 -> 0.15f
            3 -> 0.30f
            else -> autoY
        }
        Image(
            bitmap = layers.bg,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val z = 1.04f * zoom()
                scaleX = z
                scaleY = z
                translationX = -parallax() * 8.dp.toPx()
            },
        )
        if (showClock) {
            Column(
                Modifier.fillMaxSize().padding(top = maxHeight * topFrac),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StyledClock(clock, boost = if (bigClock) 1.15f else 1f)
            }
        }
        val fg = layers.fg
        if (fg != null) {
            Image(
                bitmap = fg,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val z = 1.04f * zoom()
                    scaleX = z
                    scaleY = z
                    translationX = -parallax() * 18.dp.toPx()
                },
            )
        }
    }
}
