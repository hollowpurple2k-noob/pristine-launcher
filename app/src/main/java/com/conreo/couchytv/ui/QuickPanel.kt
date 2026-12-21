package com.conreo.couchytv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.conreo.couchytv.R
import com.conreo.couchytv.audio.Sfx
import com.conreo.couchytv.data.ConfigStore
import com.conreo.couchytv.data.LauncherConfig
import kotlinx.coroutines.launch

/** Glass quick panel from the status bar: volume, sound effects, idle screen, settings. */
@Composable
fun QuickPanel(
    config: LauncherConfig,
    store: ConfigStore,
    accent: Color,
    onIdleNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onNetwork: () -> Unit,
    onRecentApps: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onWeather: () -> Unit = {},
    onAudioVisualizer: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val fancy = rememberFancy()
    val scope = rememberCoroutineScope()
    val appear = remember { Animatable(0f) }
    var center by remember { mutableStateOf(Offset.Zero) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        Sfx.play(Sfx.Kind.SWELL)
        appear.animateTo(1f, Motion.Soft)
    }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    fun close() {
        scope.launch {
            Sfx.play(Sfx.Kind.SWELL, 0.8f)
            appear.animateTo(0f, tween(170))
            onDismiss()
        }
    }
    Dialog(onDismissRequest = { close() }) {
        Column(
            Modifier
                .width(520.dp)
                .growFromOrigin({ appear.value }, { center })
                .onGloballyPositioned { center = it.boundsInWindow().center }
                .liquidGlass(RoundedCornerShape(26.dp), fancy, base = Color.Black.copy(alpha = 0.42f), profile = GlassProfile.THICK)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.quick_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Box(Modifier.focusRequester(first)) { PremiumVolumeBar() }
            Spacer(Modifier.height(4.dp))
            GlassRow(
                icon = AppIcons.Volume,
                label = stringResource(R.string.quick_sfx),
                sub = stringResource(if (config.soundOn) R.string.quick_on else R.string.quick_off),
                accent = accent,
                onClick = { scope.launch { store.update { it.copy(soundOn = !it.soundOn) } } },
            )
            GlassRow(
                icon = AppIcons.Bolt,
                label = "Audio visualiser",
                sub = "Live output spectrum",
                accent = accent,
                onClick = { onDismiss(); onAudioVisualizer() },
            )
            GlassRow(
                icon = AppIcons.Image,
                label = "Ambient weather",
                sub = if (config.weatherEnabled) config.weatherCity else "Set a city",
                accent = accent,
                onClick = { onDismiss(); onWeather() },
            )
            GlassRow(
                icon = AppIcons.Play,
                label = "Remote shortcuts",
                sub = if (config.remoteShortcuts) "Media keys enabled" else "Disabled",
                accent = accent,
                onClick = { scope.launch { store.update { it.copy(remoteShortcuts = !it.remoteShortcuts) } } },
            )
            GlassRow(
                icon = AppIcons.Info,
                label = "Notification centre",
                sub = "System notifications",
                accent = accent,
                onClick = { onDismiss(); onNotifications() },
            )
            GlassRow(
                icon = AppIcons.Apps,
                label = "Recent apps",
                sub = "Recently launched",
                accent = accent,
                onClick = { onDismiss(); onRecentApps() },
            )
            GlassRow(
                icon = AppIcons.Image,
                label = "Dynamic theme",
                sub = if (config.dynamicTheme) "Wallpaper colour" else "Static accent",
                accent = accent,
                onClick = { scope.launch { store.update { it.copy(dynamicTheme = !it.dynamicTheme) } } },
            )
            GlassRow(
                icon = AppIcons.Image,
                label = stringResource(R.string.quick_idle),
                sub = stringResource(R.string.quick_idle_sub),
                accent = accent,
                onClick = { onDismiss(); onIdleNow() },
            )
            GlassRow(
                icon = AppIcons.Wifi,
                label = stringResource(R.string.cd_network),
                sub = null,
                accent = accent,
                onClick = { onDismiss(); onNetwork() },
            )
            GlassRow(
                icon = AppIcons.Gear,
                label = stringResource(R.string.cd_settings),
                sub = null,
                accent = accent,
                onClick = { onDismiss(); onOpenSettings() },
            )
        }
    }
}

@Composable
internal fun GlassRow(
    icon: ImageVector,
    label: String,
    sub: String?,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged {
                if (it.hasFocus && !focused) Sfx.tick()
                focused = it.hasFocus
            }
            .focusLift(focused, accent, lift = 0.dp, scale = 1.02f, glow = false)
            .microMotion(index = 21, active = focused)
            .squishPress(),
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.07f),
            focusedContainerColor = Color.White.copy(alpha = 0.22f),
            contentColor = Color.White,
            focusedContentColor = Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (sub != null) {
                    Text(
                        sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}
