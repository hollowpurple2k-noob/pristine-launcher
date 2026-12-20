package com.conreo.couchytv.ui

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.conreo.couchytv.audio.Sfx

/**
 * Segmented control with one glass pill that glides between options with a soft spring.
 * The pill follows focus (so you see where you are) and OK selects.
 */
@Composable
fun GlideTabs(
    items: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemWidth: Dp = 104.dp,
) {
    val fancy = rememberFancy()
    var focusIdx by remember { mutableIntStateOf(-1) }
    val target = if (focusIdx >= 0) focusIdx else selected.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val x by animateDpAsState(
        targetValue = itemWidth * target,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "pillX",
    )
    Box(
        modifier
            .liquidGlass(CircleShape, fancy, profile = GlassProfile.THIN)
            .padding(4.dp)
    ) {
        Box(
            Modifier
                .offset(x = x)
                .width(itemWidth)
                .height(40.dp)
                .liquidGlass(CircleShape, fancy, base = Color.White.copy(alpha = 0.18f), profile = GlassProfile.INTERACTIVE)
        )
        Row {
            items.forEachIndexed { i, label ->
                Box(
                    Modifier
                        .width(itemWidth)
                        .height(40.dp)
                        .onFocusChanged {
                            if (it.isFocused) {
                                if (focusIdx != i) Sfx.play(Sfx.Kind.GLIDE)
                                focusIdx = i
                            } else if (focusIdx == i) {
                                focusIdx = -1
                            }
                        }
                        .clickable {
                            Sfx.play(Sfx.Kind.PRESS)
                            onSelect(i)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal,
                        color = Color.White.copy(alpha = if (i == selected) 1f else 0.75f),
                    )
                }
            }
        }
    }
}
