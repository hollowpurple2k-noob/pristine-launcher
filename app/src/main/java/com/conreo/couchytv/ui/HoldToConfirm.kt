package com.conreo.couchytv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.conreo.couchytv.audio.Sfx
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A row for risky actions. Hold OK: the row fills up like liquid, the sound climbs in pitch,
 * and the action fires only when it reaches 100%. Letting go drains it back — nothing happens.
 */
@Composable
fun HoldToConfirmRow(
    label: String,
    icon: ImageVector,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 1000,
    fillColor: Color = Color(0xFFE5484D),
    hint: String = "Hold OK to confirm",
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var done by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier
            .fillMaxWidth()
            .focusLift(focused, Color.White, lift = 0.dp, scale = 1.02f, glow = false)
            .onFocusChanged {
                val f = it.isFocused
                if (f && !focused) Sfx.tick()
                focused = f
                if (!f) {
                    job?.cancel()
                    done = false
                    scope.launch { progress.snapTo(0f) }
                }
            }
            .onKeyEvent { e ->
                val select = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                if (!select) return@onKeyEvent false
                when (e.type) {
                    KeyEventType.KeyDown -> {
                        if (job?.isActive != true && !done) {
                            job = scope.launch {
                                var next = 0.25f
                                progress.animateTo(1f, tween(holdMillis, easing = LinearEasing)) {
                                    if (value >= next && next < 1f) {
                                        Sfx.play(Sfx.Kind.HOLD, 0.8f + value * 0.8f)
                                        next += 0.25f
                                    }
                                }
                                done = true
                                Sfx.play(Sfx.Kind.CONFIRM)
                                onConfirm()
                            }
                        }
                        true
                    }
                    KeyEventType.KeyUp -> {
                        if (!done) {
                            job?.cancel()
                            scope.launch { progress.animateTo(0f, tween(260)) }
                        }
                        true
                    }
                    else -> true
                }
            }
            .focusable()
            .clip(shape)
            .background(if (focused) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
            .drawBehind {
                drawRect(
                    fillColor.copy(alpha = 0.55f),
                    size = Size(size.width * progress.value, size.height),
                )
            }
            .then(
                if (focused) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.8f), shape) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = Color.White)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(label, color = Color.White, style = MaterialTheme.typography.titleMedium)
                if (focused) {
                    Text(hint, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
