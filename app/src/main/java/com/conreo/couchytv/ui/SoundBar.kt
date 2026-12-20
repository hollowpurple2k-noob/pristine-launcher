package com.conreo.couchytv.ui

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.conreo.couchytv.audio.Sfx
import com.conreo.couchytv.diag.AppLog
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Custom volume bar. Left/Right change the volume; the bar TILTS and stretches by how fast
 * you are changing it (key-repeat speed), then settles back with a soft spring.
 */
@Composable
fun PremiumVolumeBar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val fancy = rememberFancy()
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxV = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    var focused by remember { mutableStateOf(false) }
    var lastAt by remember { mutableLongStateOf(0L) }
    var tiltTarget by remember { mutableFloatStateOf(0f) }
    var stamp by remember { mutableIntStateOf(0) }

    val frac by animateFloatAsState(
        targetValue = vol / maxV.toFloat(),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 380f),
        label = "volFrac",
    )
    val tilt by animateFloatAsState(
        targetValue = tiltTarget,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 140f),
        label = "volTilt",
    )
    LaunchedEffect(stamp) {
        if (stamp > 0) {
            delay(160)
            tiltTarget = 0f
        }
    }

    fun step(dir: Int) {
        val now = SystemClock.uptimeMillis()
        val dt = (now - lastAt).coerceAtLeast(25L)
        lastAt = now
        val speed = (1000f / dt).coerceAtMost(14f) // steps per second
        val next = (vol + dir).coerceIn(0, maxV)
        if (next == vol) {
            Sfx.play(Sfx.Kind.ERROR)
            return
        }
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0) }
            .onFailure { AppLog.w("VolumeBar", "setStreamVolume failed", it) }
        // Verify what the system actually did (HDMI / fixed-volume devices may ignore us).
        vol = runCatching { audio.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(next)
        tiltTarget = dir * (speed / 14f) * 9f
        stamp++
        Sfx.play(Sfx.Kind.TICK, 0.8f + 0.6f * (vol / maxV.toFloat()))
    }

    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(AppIcons.Volume, contentDescription = null, modifier = Modifier.size(24.dp), tint = Color.White)
        Spacer(Modifier.width(14.dp))
        Box(
            Modifier
                .width(360.dp)
                .height(30.dp)
                .graphicsLayer {
                    rotationZ = tilt
                    scaleX = 1f + abs(tilt) * 0.004f
                    scaleY = 1f - abs(tilt) * 0.003f
                }
                .onFocusChanged { focused = it.isFocused }
                .onKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (e.key) {
                        Key.DirectionLeft -> { step(-1); true }
                        Key.DirectionRight -> { step(1); true }
                        else -> false
                    }
                }
                .focusable()
                .liquidGlass(CircleShape, fancy, profile = GlassProfile.THIN)
                .then(if (focused) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape) else Modifier)
                .drawBehind {
                    val w = (size.width * frac).coerceAtLeast(size.height)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.92f))
                        ),
                        size = Size(w, size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
        )
        Spacer(Modifier.width(14.dp))
        Text(
            "${(vol * 100f / maxV).toInt()}%",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
