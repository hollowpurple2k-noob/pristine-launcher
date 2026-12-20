package com.conreo.couchytv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.conreo.couchytv.R
import com.conreo.couchytv.audio.Sfx
import com.conreo.couchytv.data.AppEntry
import kotlinx.coroutines.launch

/** Search icon expands into a glass search field; matching apps appear below it. */
@Composable
fun SearchOverlay(
    apps: List<AppEntry>,
    accent: Color,
    onLaunch: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val fancy = rememberFancy()
    val scope = rememberCoroutineScope()
    val expand = remember { Animatable(0f) }
    val field = remember { FocusRequester() }
    var query by remember { mutableStateOf("") }
    var center by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(Unit) {
        Sfx.play(Sfx.Kind.SHIMMER)
        expand.animateTo(1f, Motion.Soft)
        runCatching { field.requestFocus() }
    }
    fun close() {
        scope.launch {
            expand.animateTo(0f, tween(170))
            onDismiss()
        }
    }

    val results = remember(query, apps) {
        val q = query.trim()
        val base = apps.sortedBy { it.label.lowercase() }
        (if (q.isEmpty()) base else base.filter { it.label.contains(q, ignoreCase = true) }).take(8)
    }

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().padding(top = 120.dp), contentAlignment = Alignment.TopCenter) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val width = lerp(56.dp, 640.dp, expand.value.coerceIn(0f, 1f))
                Row(
                    Modifier
                        .width(width)
                        .height(56.dp)
                        .onGloballyPositioned { center = it.boundsInWindow().center }
                        .liquidGlass(CircleShape, fancy, base = Color.Black.copy(alpha = 0.40f), profile = GlassProfile.THIN)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.Search, contentDescription = null, modifier = Modifier.size(26.dp), tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 22.sp),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(field)
                            .graphicsLayer { alpha = expand.value.coerceIn(0f, 1f) },
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(
                                        stringResource(R.string.search_hint),
                                        color = Color.White.copy(alpha = 0.5f),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
                Spacer(Modifier.height(28.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.graphicsLayer { alpha = expand.value.coerceIn(0f, 1f) },
                ) {
                    items(results, key = { it.pkg }) { app ->
                        AppCard(
                            app = app,
                            isMoving = false,
                            isHidden = false,
                            accent = accent,
                            cardWidth = 170.dp,
                            onLaunch = { onDismiss(); onLaunch(app) },
                            onLongPress = {},
                        )
                    }
                }
            }
        }
    }
}
