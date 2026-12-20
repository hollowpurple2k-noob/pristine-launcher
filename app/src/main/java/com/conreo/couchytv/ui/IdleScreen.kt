package com.conreo.couchytv.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.conreo.couchytv.diag.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/** One two-layer wallpaper: [bg] behind the clock, optional transparent [fg] cutout in front of it. */
data class DepthEntry(
    val id: String,
    val name: String,
    val theme: String,
    val bg: String,
    val fg: String?,
)

/**
 * Depth wallpapers live in assets/wallpapers/ with an index.json. If the folder or index is
 * missing the list is simply empty — the launcher never depends on them.
 */
object DepthWallpapers {
    @Volatile private var cache: List<DepthEntry>? = null

    fun list(context: Context): List<DepthEntry> {
        cache?.let { return it }
        val out = runCatching {
            val text = context.assets.open("wallpapers/index.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(text)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val fg: String? = o.optString("fg").ifEmpty { null }
                DepthEntry(
                    id = o.getString("id"),
                    name = o.optString("name", o.getString("id")),
                    theme = o.optString("theme", ""),
                    bg = o.getString("bg"),
                    fg = fg,
                )
            }
        }.onFailure { AppLog.w("DepthWallpapers", "no wallpaper index (that is fine)", it) }
            .getOrDefault(emptyList())
        cache = out
        return out
    }

    fun find(context: Context, id: String): DepthEntry? =
        if (id.isEmpty()) null else list(context).firstOrNull { it.id == id }

    fun load(context: Context, path: String?, maxWidth: Int): ImageBitmap? {
        if (path == null) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxWidth) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            var bmp = context.assets.open(path).use { BitmapFactory.decodeStream(it, null, opts) }
                ?: error("decode returned null for $path")
            // Budget TV GPUs choke on big textures: keep them at most maxWidth wide.
            if (bmp.width > maxWidth) {
                val h = (bmp.height * (maxWidth / bmp.width.toFloat())).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(bmp, maxWidth, h, true)
                if (scaled !== bmp) bmp.recycle()
                bmp = scaled
            }
            bmp.prepareToDraw()
            AppLog.i("DepthWallpapers", "loaded $path as ${bmp.width}x${bmp.height}")
            bmp.asImageBitmap()
        }.onFailure { AppLog.e("DepthWallpapers", "failed to load $path", it) }.getOrNull()
    }
}

/**
 * Idle screen (the in-app screensaver): the wallpaper drifts slowly, the big clock floats
 * BEHIND the foreground cutout, like the iPhone lock screen. Any key wakes it (handled by
 * the caller's root key handler).
 */
@Composable
fun IdleScreen(
    time: String,
    date: String,
    entry: DepthEntry?,
    presetBrush: Brush,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bg by produceState<ImageBitmap?>(null, entry) {
        value = withContext(Dispatchers.IO) { DepthWallpapers.load(context, entry?.bg, 1280) }
    }
    val fg by produceState<ImageBitmap?>(null, entry) {
        value = withContext(Dispatchers.IO) { DepthWallpapers.load(context, entry?.fg, 1280) }
    }
    val drift = rememberInfiniteTransition(label = "drift")
    val zoom by drift.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "zoom",
    )
    val layer = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        val b = bg
        if (b != null) {
            Image(b, contentDescription = null, contentScale = ContentScale.Crop, modifier = layer)
        } else {
            Box(Modifier.fillMaxSize().background(presetBrush))
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.30f)))
            )
        )
        Column(
            Modifier.fillMaxSize().padding(top = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                time,
                style = TextStyle(
                    fontFamily = Inter,
                    fontSize = 190.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-4).sp,
                    fontFeatureSettings = "tnum",
                    shadow = Shadow(Color.Black.copy(alpha = 0.25f), Offset(0f, 6f), 24f),
                ),
                color = Color.White.copy(alpha = 0.88f),
            )
            if (date.isNotEmpty()) {
                Text(
                    date,
                    style = TextStyle(fontFamily = Inter, fontSize = 30.sp, fontWeight = FontWeight.Normal),
                    color = Color.White.copy(alpha = 0.75f),
                )
            }
        }
        val f = fg
        if (f != null) {
            Image(f, contentDescription = null, contentScale = ContentScale.Crop, modifier = layer)
        }
    }
}
