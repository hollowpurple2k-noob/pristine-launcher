package com.conreo.couchytv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.conreo.couchytv.R
import com.conreo.couchytv.data.ConfigStore
import com.conreo.couchytv.data.LauncherConfig
import kotlinx.coroutines.launch

/** Clock customization with a live preview. Every change is saved immediately. */
@Composable
fun ClockSheet(
    config: LauncherConfig,
    store: ConfigStore,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val fancy = rememberFancy()
    val scope = rememberCoroutineScope()
    val appear = remember { Animatable(0f) }
    var center by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(Unit) { appear.animateTo(1f, Motion.Soft) }
    fun close() {
        scope.launch {
            appear.animateTo(0f, tween(160))
            onDismiss()
        }
    }
    fun save(t: (LauncherConfig) -> LauncherConfig) { scope.launch { store.update(t) } }
    val spec = config.clockSpec()

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier
                .width(700.dp)
                .fillMaxHeight(0.92f)
                .growFromOrigin({ appear.value }, { center })
                .onGloballyPositioned { center = it.boundsInWindow().center }
                .liquidGlass(RoundedCornerShape(28.dp), fancy, base = Color.Black.copy(alpha = 0.55f), profile = GlassProfile.THICK)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.clock_title), style = MaterialTheme.typography.titleLarge, color = Color.White)

            // Live preview (scaled down so the tall styles fit).
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0F2027),
                                (Ambient.color ?: Color(0xFF2C5364)).copy(alpha = 0.55f),
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                StyledClock(
                    spec,
                    modifier = Modifier.graphicsLayer {
                        val k = if (spec.style == CLOCK_DUO) 0.55f else 0.42f
                        scaleX = k
                        scaleY = k
                    },
                )
            }

            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Opt(stringResource(R.string.clock_style))
                GlideTabs(
                    items = listOf(
                        stringResource(R.string.clock_classic),
                        stringResource(R.string.clock_stretch),
                        stringResource(R.string.clock_tall),
                        stringResource(R.string.clock_duo),
                        "Editorial",
                        "Instrument",
                    ),
                    selected = config.clockStyle.coerceIn(0, 5),
                    onSelect = { i -> save { it.copy(clockStyle = i) } },
                    itemWidth = 120.dp,
                )
                Opt(stringResource(R.string.clock_size))
                GlideTabs(
                    items = listOf("S", "M", "L", "XL"),
                    selected = config.clockSize.coerceIn(0, 3),
                    onSelect = { i -> save { it.copy(clockSize = i) } },
                    itemWidth = 90.dp,
                )
                Opt(stringResource(R.string.clock_weight))
                GlideTabs(
                    items = listOf(
                        stringResource(R.string.perf_auto),
                        stringResource(R.string.clock_light),
                        stringResource(R.string.clock_regular),
                        stringResource(R.string.clock_heavy),
                    ),
                    selected = config.clockWeight.coerceIn(0, 3),
                    onSelect = { i -> save { it.copy(clockWeight = i) } },
                    itemWidth = 110.dp,
                )
                Opt(stringResource(R.string.clock_stretch_label))
                GlideTabs(
                    items = listOf(
                        stringResource(R.string.clock_normal),
                        stringResource(R.string.clock_tall_opt),
                        stringResource(R.string.clock_xtall),
                    ),
                    selected = config.clockStretch.coerceIn(0, 2),
                    onSelect = { i -> save { it.copy(clockStretch = i) } },
                    itemWidth = 120.dp,
                )
                Opt(stringResource(R.string.clock_layout))
                GlideTabs(
                    items = listOf(
                        stringResource(R.string.perf_auto),
                        stringResource(R.string.clock_stacked),
                        stringResource(R.string.clock_oneline),
                    ),
                    selected = config.clockLayout.coerceIn(0, 2),
                    onSelect = { i -> save { it.copy(clockLayout = i) } },
                    itemWidth = 120.dp,
                )
                Opt(stringResource(R.string.clock_color))
                GlideTabs(
                    items = listOf(
                        stringResource(R.string.clock_white),
                        stringResource(R.string.clock_wallpaper),
                        stringResource(R.string.clock_gold),
                        stringResource(R.string.clock_ice),
                    ),
                    selected = config.clockColor.coerceIn(0, 3),
                    onSelect = { i -> save { it.copy(clockColor = i) } },
                    itemWidth = 120.dp,
                )
                Opt(stringResource(R.string.clock_fill))
                GlideTabs(
                    items = listOf(stringResource(R.string.clock_solid), stringResource(R.string.clock_glass)),
                    selected = if (config.clockGlass) 1 else 0,
                    onSelect = { i -> save { it.copy(clockGlass = i == 1) } },
                    itemWidth = 120.dp,
                )
                Opt(stringResource(R.string.clock_hours))
                GlideTabs(
                    items = listOf(stringResource(R.string.perf_auto), "12h", "24h"),
                    selected = config.clockHours.coerceIn(0, 2),
                    onSelect = { i -> save { it.copy(clockHours = i) } },
                    itemWidth = 100.dp,
                )
                Opt(stringResource(R.string.clock_position))
                GlideTabs(
                    items = listOf(
                        stringResource(R.string.perf_auto),
                        stringResource(R.string.clock_high),
                        stringResource(R.string.clock_middle),
                        stringResource(R.string.clock_low),
                    ),
                    selected = config.clockPos.coerceIn(0, 3),
                    onSelect = { i -> save { it.copy(clockPos = i) } },
                    itemWidth = 110.dp,
                )
                GlassRow(
                    icon = AppIcons.Image,
                    label = stringResource(R.string.clock_show_date),
                    sub = stringResource(if (config.clockDate) R.string.quick_on else R.string.quick_off),
                    accent = accent,
                    onClick = { save { it.copy(clockDate = !it.clockDate) } },
                )
                GlassRow(
                    icon = AppIcons.Hide,
                    label = stringResource(R.string.clock_reset),
                    sub = null,
                    accent = accent,
                    onClick = {
                        save {
                            it.copy(
                                clockStyle = 1, clockSize = 1, clockWeight = 0, clockStretch = 1,
                                clockColor = 0, clockGlass = true, clockLayout = 0, clockHours = 0,
                                clockDate = true, clockPos = 0,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun Opt(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White.copy(alpha = 0.65f),
        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
    )
}
