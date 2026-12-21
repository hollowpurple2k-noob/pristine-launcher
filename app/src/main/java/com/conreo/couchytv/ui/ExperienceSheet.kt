package com.conreo.couchytv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.conreo.couchytv.R
import com.conreo.couchytv.audio.Sfx
import com.conreo.couchytv.data.ConfigStore
import com.conreo.couchytv.data.LauncherConfig
import kotlinx.coroutines.launch

private val VOLUMES = listOf(30, 60, 90)
private val IDLE_MINUTES = listOf(0, 2, 5, 10)

/** Settings for the premium experience: sounds, wake animation, idle screen, depth wallpapers. */
@Composable
fun ExperienceSheet(
    config: LauncherConfig,
    store: ConfigStore,
    accent: Color,
    onIdleNow: () -> Unit,
    onClock: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val fancy = rememberFancy()
    val scope = rememberCoroutineScope()
    val appear = remember { Animatable(0f) }
    var center by remember { mutableStateOf(Offset.Zero) }
    val walls = remember { DepthWallpapers.list(context) }
    LaunchedEffect(Unit) { appear.animateTo(1f, Motion.Soft) }
    fun close() {
        scope.launch {
            appear.animateTo(0f, tween(160))
            onDismiss()
        }
    }
    fun save(t: (LauncherConfig) -> LauncherConfig) { scope.launch { store.update(t) } }

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier
                .width(680.dp)
                .growFromOrigin({ appear.value }, { center })
                .onGloballyPositioned { center = it.boundsInWindow().center }
                .liquidGlass(RoundedCornerShape(28.dp), fancy, base = Color.Black.copy(alpha = 0.45f), profile = GlassProfile.THICK)
                .verticalScroll(rememberScrollState())
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.exp_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(Modifier.height(4.dp))

            GlassRow(
                icon = AppIcons.Volume,
                label = stringResource(R.string.quick_sfx),
                sub = stringResource(if (config.soundOn) R.string.quick_on else R.string.quick_off),
                accent = accent,
                onClick = { save { it.copy(soundOn = !it.soundOn) } },
            )

            Label(stringResource(R.string.exp_volume))
            GlideTabs(
                items = listOf(
                    stringResource(R.string.exp_low),
                    stringResource(R.string.exp_medium),
                    stringResource(R.string.exp_high),
                ),
                selected = VOLUMES.indexOfFirst { it >= config.soundVolume }.let { if (it < 0) 2 else it },
                onSelect = { i ->
                    Sfx.volume = VOLUMES[i] / 100f
                    save { it.copy(soundVolume = VOLUMES[i]) }
                    Sfx.tick()
                },
            )

            GlassRow(
                icon = AppIcons.Image,
                label = stringResource(R.string.clock_customize),
                sub = stringResource(R.string.clock_customize_sub),
                accent = accent,
                onClick = { onDismiss(); onClock() },
            )

            Label(stringResource(R.string.perf_title))
            GlideTabs(
                items = listOf(
                    stringResource(R.string.perf_auto),
                    stringResource(R.string.perf_light),
                    stringResource(R.string.perf_balanced),
                    stringResource(R.string.perf_enhanced),
                ),
                selected = config.perfMode.coerceIn(0, 3),
                onSelect = { i -> save { it.copy(perfMode = i) } },
                itemWidth = 120.dp,
            )
            Text(
                stringResource(
                    R.string.perf_now,
                    Perf.level.name.lowercase(),
                    Perf.p90.toInt(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(start = 4.dp),
            )

            Label(stringResource(R.string.glass_title))
            GlideTabs(
                items = listOf(
                    stringResource(R.string.glass_soft),
                    stringResource(R.string.glass_normal),
                    stringResource(R.string.glass_strong),
                ),
                selected = config.glassStrength.coerceIn(0, 2),
                onSelect = { i -> save { it.copy(glassStrength = i) } },
            )

            GlassRow(
                icon = AppIcons.Image,
                label = stringResource(R.string.exp_parallax),
                sub = stringResource(if (config.parallax) R.string.quick_on else R.string.quick_off),
                accent = accent,
                onClick = { save { it.copy(parallax = !it.parallax) } },
            )
            GlassRow(
                icon = AppIcons.Image,
                label = stringResource(R.string.exp_depth_clock),
                sub = stringResource(if (config.depthClock) R.string.quick_on else R.string.quick_off),
                accent = accent,
                onClick = { save { it.copy(depthClock = !it.depthClock) } },
            )

            Label(stringResource(R.string.exp_wake))
            GlideTabs(
                items = listOf(
                    stringResource(R.string.exp_fade),
                    stringResource(R.string.exp_float),
                    stringResource(R.string.exp_slide),
                ),
                selected = config.wakeAnim.coerceIn(0, 2),
                onSelect = { i -> save { it.copy(wakeAnim = i) } },
            )

            Label(stringResource(R.string.exp_idle))
            GlideTabs(
                items = listOf(
                    stringResource(R.string.exp_off),
                    "2 min",
                    "5 min",
                    "10 min",
                ),
                selected = IDLE_MINUTES.indexOf(config.idleMinutes).let { if (it < 0) 2 else it },
                onSelect = { i -> save { it.copy(idleMinutes = IDLE_MINUTES[i]) } },
                itemWidth = 90.dp,
            )
            GlassRow(
                icon = AppIcons.Image,
                label = stringResource(R.string.exp_preview),
                sub = null,
                accent = accent,
                onClick = { onDismiss(); onIdleNow() },
            )

            Label("WALLPAPER PLAYLIST")
            GlassRow(
                icon = AppIcons.Image,
                label = "Automatic wallpaper rotation",
                sub = if (config.wallpaperPlaylist) "On • every " + config.wallpaperPlaylistMinutes + " min" else "Off",
                accent = accent,
                onClick = { save { it.copy(wallpaperPlaylist = !it.wallpaperPlaylist) } },
            )
            GlideTabs(
                items = listOf("15 min", "30 min", "60 min"),
                selected = listOf(15, 30, 60).indexOf(config.wallpaperPlaylistMinutes).coerceAtLeast(0),
                onSelect = { i -> save { it.copy(wallpaperPlaylistMinutes = listOf(15, 30, 60)[i]) } },
                itemWidth = 110.dp,
            )
            if (walls.isNotEmpty()) {
                Label(stringResource(R.string.exp_depth))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        GlassRow(
                            icon = AppIcons.Hide,
                            label = stringResource(R.string.exp_off),
                            sub = null,
                            accent = accent,
                            onClick = { save { it.copy(depthWall = "") } },
                            modifier = Modifier.width(150.dp),
                        )
                    }
                    items(walls, key = { it.id }) { w ->
                        GlassRow(
                            icon = AppIcons.Image,
                            label = w.name,
                            sub = if (config.depthWall == w.id) stringResource(R.string.quick_on) else w.theme,
                            accent = accent,
                            onClick = { save { it.copy(depthWall = w.id) } },
                            modifier = Modifier.width(230.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White.copy(alpha = 0.65f),
        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
    )
}
