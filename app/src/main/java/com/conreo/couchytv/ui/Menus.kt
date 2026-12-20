package com.conreo.couchytv.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.conreo.couchytv.R
import com.conreo.couchytv.audio.Sfx
import com.conreo.couchytv.data.AppEntry
import kotlinx.coroutines.launch

data class MenuEntry(
    val label: String,
    val icon: ImageVector,
    val action: () -> Unit,
    /** Risky action: must be held (OK) until the row fills up. */
    val hold: Boolean = false,
)

/** Long-press menu: open, move, pin, hide, app info, close, uninstall (hold to confirm). */
@Composable
fun AppContextMenu(
    app: AppEntry,
    isHidden: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onMove: () -> Unit,
    onToggleHide: () -> Unit,
    onAppInfo: () -> Unit,
    onClose: () -> Unit,
    onUninstall: () -> Unit,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
) {
    val entries = buildList {
        add(MenuEntry(stringResource(R.string.menu_open), AppIcons.Play, onOpen))
        add(MenuEntry(stringResource(R.string.menu_move), AppIcons.Move, onMove))
        if (onTogglePin != null) {
            add(
                MenuEntry(
                    if (isPinned) stringResource(R.string.menu_unpin) else stringResource(R.string.menu_pin),
                    AppIcons.Pin,
                    onTogglePin,
                )
            )
        }
        add(
            MenuEntry(
                if (isHidden) stringResource(R.string.menu_unhide) else stringResource(R.string.menu_hide),
                AppIcons.Hide,
                onToggleHide,
            )
        )
        add(MenuEntry(stringResource(R.string.menu_app_info), AppIcons.Info, onAppInfo))
        add(MenuEntry(stringResource(R.string.menu_close), AppIcons.Stop, onClose))
        add(MenuEntry(stringResource(R.string.menu_uninstall), AppIcons.Delete, onUninstall, hold = true))
    }
    MenuDialog(title = app.label, entries = entries, onDismiss = onDismiss)
}

@Composable
private fun MenuDialog(
    title: String,
    entries: List<MenuEntry>,
    onDismiss: () -> Unit,
) {
    val fancy = rememberFancy()
    val scope = rememberCoroutineScope()
    val appear = remember { Animatable(0f) }
    var center by remember { mutableStateOf(Offset.Zero) }
    // The menu opens while the OK button is still physically HELD (long-press).
    // Ignore every OK event — held repeats AND the final release — until the
    // button has been fully released once. Only a fresh press activates items.
    var released by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        Sfx.play(Sfx.Kind.SWELL)
        appear.animateTo(1f, Motion.Soft)
    }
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
                .width(320.dp)
                .growFromOrigin({ appear.value }, { center })
                .onGloballyPositioned { center = it.boundsInWindow().center }
                .liquidGlass(RoundedCornerShape(24.dp), fancy, base = Color.Black.copy(alpha = 0.45f), profile = GlassProfile.THICK)
                .onPreviewKeyEvent { e ->
                    val select = e.key == Key.DirectionCenter || e.key == Key.Enter ||
                        e.key == Key.NumPadEnter
                    when {
                        !select -> false
                        released -> false // normal operation after the first release
                        e.type == KeyEventType.KeyUp -> { released = true; true }
                        else -> true // swallow auto-repeats of the initiating hold
                    }
                }
                .padding(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            val firstFocus = remember { FocusRequester() }
            entries.forEachIndexed { index, entry ->
                val rowModifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier
                if (entry.hold) {
                    HoldToConfirmRow(
                        label = entry.label,
                        icon = entry.icon,
                        onConfirm = entry.action,
                        modifier = rowModifier.padding(top = 4.dp),
                    )
                } else {
                    ListItem(
                        selected = false,
                        onClick = entry.action,
                        headlineContent = { Text(entry.label) },
                        leadingContent = {
                            Icon(entry.icon, contentDescription = null)
                        },
                        modifier = rowModifier,
                    )
                }
            }
            LaunchedEffect(Unit) {
                runCatching { firstFocus.requestFocus() }
            }
        }
    }
}
