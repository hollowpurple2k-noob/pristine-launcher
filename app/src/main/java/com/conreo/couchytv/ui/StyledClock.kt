package com.conreo.couchytv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.conreo.couchytv.R
import com.conreo.couchytv.data.LauncherConfig
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val BebasNeue: FontFamily = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))

const val CLOCK_CLASSIC = 0
const val CLOCK_STRETCH = 1
const val CLOCK_TALL = 2
const val CLOCK_DUO = 3
const val CLOCK_EDITORIAL = 4
const val CLOCK_INSTRUMENT = 5

/** Everything that defines how the big clock looks (mirrors the clock* fields of the config). */
data class ClockSpec(
    val style: Int = CLOCK_STRETCH,
    val size: Int = 1,
    val weight: Int = 0,
    val stretch: Int = 1,
    val color: Int = 0,
    val glass: Boolean = true,
    val layout: Int = 0,
    val hours: Int = 0,
    val date: Boolean = true,
    val pos: Int = 0,
)

fun LauncherConfig.clockSpec() = ClockSpec(
    style = clockStyle,
    size = clockSize,
    weight = clockWeight,
    stretch = clockStretch,
    color = clockColor,
    glass = clockGlass,
    layout = clockLayout,
    hours = clockHours,
    date = clockDate,
    pos = clockPos,
)

private val SIZES = floatArrayOf(0.8f, 1f, 1.25f, 1.5f)
private val STRETCHES = floatArrayOf(1.35f, 1.7f, 2.1f)

private fun ClockSpec.sizeScale(): Float = SIZES[size.coerceIn(0, 3)]

/** Vertical stretch factor of the digits (Stretch uses Inter Black, Tall uses the condensed Bebas). */
private fun ClockSpec.stretchFactor(): Float {
    val f = STRETCHES[stretch.coerceIn(0, 2)]
    return if (style == CLOCK_TALL) f * 0.8f else f
}

private fun ClockSpec.stacked(): Boolean = when (layout) {
    1 -> true
    2 -> false
    else -> style == CLOCK_STRETCH || style == CLOCK_TALL
}

/** Approximate height of the clock as a fraction of the screen height (for smart placement). */
fun ClockSpec.heightFrac(): Float {
    val s = sizeScale()
    val base = when (style) {
        CLOCK_STRETCH -> (if (stacked()) 0.46f else 0.24f) * stretchFactor() / 1.7f
        CLOCK_TALL -> (if (stacked()) 0.46f else 0.24f) * stretchFactor() / 1.36f
        CLOCK_DUO -> 0.22f
        CLOCK_EDITORIAL -> 0.24f
        CLOCK_INSTRUMENT -> 0.22f
        else -> if (stacked()) 0.38f else 0.20f
    }
    return (base * s + if (date) 0.04f else 0f).coerceIn(0.12f, 0.7f)
}

/** Takes the layout height of [f] times the real height, so a stretched glyph does not overlap its neighbours. */
private fun Modifier.stretchY(f: Float): Modifier = if (f == 1f) this else layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val h = (p.height * f).toInt()
    layout(p.width, h) {
        p.placeWithLayer(0, (h - p.height) / 2) {
            scaleY = f
        }
    }
}

@Composable
private fun Digits(
    text: String,
    family: FontFamily,
    weight: FontWeight,
    sizeSp: Float,
    brush: Brush,
    letterSpacing: Float = 0f,
    stretch: Float = 1f,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        modifier = modifier.stretchY(stretch),
        style = TextStyle(
            brush = brush,
            fontFamily = family,
            fontWeight = weight,
            fontSize = sizeSp.sp,
            lineHeight = (sizeSp * 1.05f).sp,
            letterSpacing = letterSpacing.sp,
            fontFeatureSettings = "tnum",
            shadow = Shadow(Color.Black.copy(alpha = 0.28f), Offset(0f, 6f), 22f),
        ),
    )
}

/**
 * The big home / idle clock. Four looks:
 *  - Classic: one line, light Inter.
 *  - Stretch (Apple-inspired): hours stacked over minutes, heavy digits stretched tall, glass fill.
 *  - Tall: the same idea in a condensed display face (Bebas Neue).
 *  - Duo (original): thin hours, heavy coloured minutes, and a hairline that fills over each minute.
 */
@Composable
fun StyledClock(
    spec: ClockSpec,
    modifier: Modifier = Modifier,
    boost: Float = 1f,
) {
    val context = LocalContext.current
    val now by produceState(System.currentTimeMillis(), spec.style) {
        while (true) {
            value = System.currentTimeMillis()
            // Duo shows seconds as a hairline; the others only change once a minute.
            val wait = if (spec.style == CLOCK_DUO) 1000L - value % 1000L + 20L else 60_000L - value % 60_000L + 50L
            delay(wait)
        }
    }
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val use12 = when (spec.hours) {
        1 -> true
        2 -> false
        else -> !android.text.format.DateFormat.is24HourFormat(context)
    }
    val h24 = cal.get(Calendar.HOUR_OF_DAY)
    val hourText = if (use12) ((h24 % 12).let { if (it == 0) 12 else it }).toString() else "%02d".format(h24)
    val minuteText = "%02d".format(cal.get(Calendar.MINUTE))
    val dateText = remember(now / 60_000L, spec.style) {
        SimpleDateFormat(
            if (spec.style == CLOCK_DUO) "EEEE · d MMM" else "EEEE, d MMMM",
            Locale.getDefault(),
        ).format(Date(now)).let { if (spec.style == CLOCK_DUO) it.uppercase(Locale.getDefault()) else it }
    }

    val ambient = Ambient.color
    val base = when (spec.color) {
        1 -> ambient ?: Color.White
        2 -> Color(0xFFFFD58A)
        3 -> Color(0xFFA8D8FF)
        else -> Color.White
    }
    val fill = if (spec.glass) {
        Brush.verticalGradient(listOf(base.copy(alpha = 0.96f), base.copy(alpha = 0.52f)))
    } else {
        Brush.verticalGradient(listOf(base.copy(alpha = 0.95f), base.copy(alpha = 0.95f)))
    }
    val scale = spec.sizeScale() * boost
    val stackedLayout = spec.stacked()

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        when (spec.style) {
            CLOCK_EDITORIAL -> {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
                    Digits(hourText, Inter, FontWeight.Light, 142f * scale, fill, -5f)
                    Digits(minuteText, Inter, FontWeight.SemiBold, 142f * scale, fill, -5f)
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.width(104.dp).height(2.dp).background(base.copy(alpha = 0.9f)))
            }
            CLOCK_INSTRUMENT -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Digits(hourText + ":" + minuteText, FontFamily.Monospace, FontWeight.Medium, 112f * scale, fill, -2f)
                    Spacer(Modifier.height(8.dp))
                    Text("SYSTEM TIME / LIVE", color = Color.White.copy(alpha = 0.65f),
                        style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, letterSpacing = 2.sp))
                }
            }
            CLOCK_DUO -> {
                val seconds = (now / 1000L % 60L).toInt()
                val minuteBrush = Brush.verticalGradient(
                    listOf(
                        (if (spec.color == 0) (ambient ?: Color(0xFFFFD58A)) else base).copy(alpha = 1f),
                        (if (spec.color == 0) (ambient ?: Color(0xFFFFD58A)) else base).copy(alpha = if (spec.glass) 0.6f else 1f),
                    )
                )
                val hourBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.92f)))
                val line = (if (spec.color == 0) (ambient ?: Color(0xFFFFD58A)) else base).copy(alpha = 0.9f)
                val w = when (spec.weight) { 1 -> FontWeight.Light; 2 -> FontWeight.Medium; 3 -> FontWeight.Black; else -> FontWeight.Black }
                Row(
                    Modifier
                        .padding(bottom = 10.dp)
                        .drawBehind {
                            val frac = (seconds + 1) / 60f
                            drawRect(Color.White.copy(alpha = 0.18f), Offset(0f, size.height + 4.dp.toPx()), Size(size.width, 2.dp.toPx()))
                            drawRoundRect(
                                line,
                                Offset(0f, size.height + 3.dp.toPx()),
                                Size(size.width * frac, 4.dp.toPx()),
                                CornerRadius(2.dp.toPx()),
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Digits(hourText, Inter, FontWeight.Thin, 130f * scale, hourBrush, letterSpacing = -2f)
                    Spacer(Modifier.width((14 * scale).dp))
                    Digits(minuteText, Inter, w, 130f * scale, minuteBrush, letterSpacing = -2f)
                }
                Spacer(Modifier.height(8.dp))
            }
            CLOCK_TALL -> {
                val f = spec.stretchFactor()
                val w = FontWeight.Normal
                if (stackedLayout) {
                    Digits(hourText, BebasNeue, w, 150f * scale, fill, 4f, f)
                    Digits(minuteText, BebasNeue, w, 150f * scale, fill, 4f, f)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Digits(hourText, BebasNeue, w, 170f * scale, fill, 4f, f)
                        Digits(":", BebasNeue, w, 170f * scale, fill, 0f, f)
                        Digits(minuteText, BebasNeue, w, 170f * scale, fill, 4f, f)
                    }
                }
            }
            CLOCK_STRETCH -> {
                val f = spec.stretchFactor()
                val w = when (spec.weight) { 1 -> FontWeight.Light; 2 -> FontWeight.Medium; else -> FontWeight.Black }
                if (stackedLayout) {
                    Digits(hourText, Inter, w, 118f * scale, fill, -3f, f)
                    Digits(minuteText, Inter, w, 118f * scale, fill, -3f, f)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Digits(hourText, Inter, w, 130f * scale, fill, -3f, f)
                        Digits(":", Inter, w, 130f * scale, fill, 0f, f)
                        Digits(minuteText, Inter, w, 130f * scale, fill, -3f, f)
                    }
                }
            }
            else -> {
                val w = when (spec.weight) { 2 -> FontWeight.Medium; 3 -> FontWeight.Black; else -> FontWeight.Light }
                if (stackedLayout) {
                    Digits(hourText, Inter, w, 140f * scale, fill, -4f)
                    Digits(minuteText, Inter, w, 140f * scale, fill, -4f)
                } else {
                    Digits("$hourText:$minuteText", Inter, w, 170f * scale, fill, -4f)
                }
            }
        }
        if (spec.date) {
            Text(
                dateText,
                style = TextStyle(
                    fontFamily = Inter,
                    fontSize = (if (spec.style == CLOCK_DUO) 20f else 28f).times(scale.coerceIn(0.8f, 1.3f)).sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = if (spec.style == CLOCK_DUO) 4.sp else 0.sp,
                ),
                color = Color.White.copy(alpha = 0.78f),
            )
        }
    }
}
