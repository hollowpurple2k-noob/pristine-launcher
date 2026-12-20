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
data class DepthLayers(
    val id: String,
    val bg: ImageBitmap,
    val fg: ImageBitmap?,
    /** Where the clock starts, as a fraction of the screen height (chosen from the cutout). */
    val clockY: Float,
    /** Accent colour taken once from the wallpaper. */
    val ambient: Color,
)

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
        val clockY = chooseClockY(fg)
        val ambient = ambientColor(bg)
        AppLog.i(TAG, "${entry.id}: ready (cutout=${fg != null}, clockY=$clockY)")
        return DepthLayers(entry.id, bg.asImageBitmap(), fg?.asImageBitmap(), clockY, ambient)
    }

    /** Picks the clock height whose overlap with the subject is partial (readable, but behind it). */
    private fun chooseClockY(fg: Bitmap?): Float {
        if (fg == null) return 0.12f
        return runCatching {
            val gw = 64
            val gh = 36
            val small = Bitmap.createScaledBitmap(fg, gw, gh, true)
            val px = IntArray(gw * gh)
            small.getPixels(px, 0, gw, 0, 0, gw, gh)
            if (small !== fg) small.recycle()

            fun coverage(y0: Float): Float {
                val x0 = (gw * 0.2f).toInt()
                val x1 = (gw * 0.8f).toInt()
                val ya = (y0 * gh).toInt().coerceIn(0, gh - 1)
                val yb = ((y0 + 0.26f) * gh).toInt().coerceIn(ya + 1, gh)
                var sum = 0f
                var cnt = 0
                for (y in ya until yb) for (x in x0 until x1) {
                    sum += (px[y * gw + x] ushr 24) / 255f
                    cnt++
                }
                return if (cnt == 0) 0f else sum / cnt
            }

            var best = 0.12f
            var bestScore = Float.MAX_VALUE
            for (c in floatArrayOf(0.06f, 0.12f, 0.18f, 0.26f)) {
                val cov = coverage(c)
                val score = abs(cov - 0.28f) + (if (cov > 0.55f) 1f else 0f)
                if (score < bestScore) {
                    bestScore = score
                    best = c
                }
            }
            best
        }.getOrDefault(0.12f)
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
    time: String,
    date: String,
    showClock: Boolean,
    modifier: Modifier = Modifier,
    bigClock: Boolean = false,
    zoom: () -> Float = { 1f },
    parallax: () -> Float = { 0f },
) {
    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) {
        val top = maxHeight * layers.clockY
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
                Modifier.fillMaxSize().padding(top = top),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ClockText(time, date, big = bigClock)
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
