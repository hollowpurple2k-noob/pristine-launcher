package com.conreo.couchytv.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.conreo.couchytv.diag.AppLog
import com.conreo.couchytv.diag.SafeMode

enum class PerfLevel { LIGHT, BALANCED, ENHANCED }

/** Strength multipliers for the glass material (Soft / Normal / Strong). */
val GLASS_STRENGTHS = floatArrayOf(0.75f, 1f, 1.3f)

/** User tuning for the glass material. */
object GlassTuning {
    var strength by mutableFloatStateOf(1f)
}

/** Ambient accent taken (once, cached) from the current depth wallpaper. */
object Ambient {
    var color by mutableStateOf<Color?>(null)
}

/**
 * Performance profile. mode: 0 = automatic (measured), 1..3 = forced LIGHT / BALANCED / ENHANCED.
 *  - LIGHT:    flat glass, no focus bloom, no parallax.
 *  - BALANCED: full glass material, focus bloom, parallax.
 *  - ENHANCED: stronger highlights and a real drop shadow on floating glass.
 */
object Perf {
    var mode by mutableIntStateOf(0)
    var autoLevel by mutableStateOf(PerfLevel.BALANCED)
    var p50 by mutableFloatStateOf(0f)
    var p90 by mutableFloatStateOf(0f)

    val level: PerfLevel
        get() = if (SafeMode.active || Build.VERSION.SDK_INT < 23) {
            PerfLevel.LIGHT
        } else when (mode) {
            1 -> PerfLevel.LIGHT
            2 -> PerfLevel.BALANCED
            3 -> PerfLevel.ENHANCED
            else -> autoLevel
        }

    val fancy: Boolean get() = level != PerfLevel.LIGHT
    val enhanced: Boolean get() = level == PerfLevel.ENHANCED
}

/**
 * Measures real frame times (only frames that are actually drawn) and, in automatic mode,
 * moves between profiles. Hysteresis: several consecutive slow windows to step down, many
 * consecutive fast windows (and a long pause since the last change) to step up, so a single
 * stutter never flips the look.
 */
@SuppressLint("NewApi")
class FrameMonitor(private val activity: Activity) {
    private val thread = HandlerThread("frame-monitor").apply { start() }
    private val handler = Handler(thread.looper)
    private val main = Handler(Looper.getMainLooper())
    private val buf = FloatArray(WINDOW)
    private var n = 0
    private var slow = 0
    private var fast = 0
    private var upgradeNeed = 8
    private var windows = 0
    private var lastChange = SystemClock.uptimeMillis()
    private var listener: Window.OnFrameMetricsAvailableListener? = null

    fun start() {
        if (Build.VERSION.SDK_INT < 24 || listener != null) return
        val l = Window.OnFrameMetricsAvailableListener { _, fm, _ ->
            if (fm.getMetric(FrameMetrics.FIRST_DRAW_FRAME) != 1L) {
                buf[n++] = fm.getMetric(FrameMetrics.TOTAL_DURATION) / 1_000_000f
                if (n >= buf.size) {
                    evaluate()
                    n = 0
                }
            }
        }
        listener = l
        runCatching { activity.window.addOnFrameMetricsAvailableListener(l, handler) }
            .onFailure { AppLog.w("Perf", "frame metrics unavailable", it); listener = null }
    }

    fun stop() {
        listener?.let { runCatching { activity.window.removeOnFrameMetricsAvailableListener(it) } }
        listener = null
        n = 0
    }

    fun release() {
        stop()
        thread.quitSafely()
    }

    private fun evaluate() {
        val s = buf.copyOf().also { it.sort() }
        val p50 = s[WINDOW / 2]
        val p90 = s[(WINDOW * 9) / 10]
        main.post { Perf.p50 = p50; Perf.p90 = p90 }
        windows++
        if (windows % 10 == 1) {
            AppLog.i("Perf", "frame p50=${"%.1f".format(p50)}ms p90=${"%.1f".format(p90)}ms level=${Perf.level} mode=${Perf.mode}")
        }
        if (Perf.mode != 0) { slow = 0; fast = 0; return }

        when {
            p90 > SLOW_MS -> { slow++; fast = 0 }
            p90 < FAST_MS -> { fast++; slow = 0 }
            else -> { slow = 0; fast = 0 }
        }
        val now = SystemClock.uptimeMillis()
        val cur = Perf.autoLevel
        if (slow >= 3 && now - lastChange > 15_000L && cur != PerfLevel.LIGHT) {
            val next = if (cur == PerfLevel.ENHANCED) PerfLevel.BALANCED else PerfLevel.LIGHT
            applyLevel(next, "sustained slow frames (p90=${"%.1f".format(p90)}ms)")
            slow = 0
            upgradeNeed = (upgradeNeed * 2).coerceAtMost(48)
        } else if (fast >= upgradeNeed && now - lastChange > 60_000L && cur != PerfLevel.ENHANCED) {
            val next = if (cur == PerfLevel.LIGHT) PerfLevel.BALANCED else PerfLevel.ENHANCED
            applyLevel(next, "sustained fast frames (p90=${"%.1f".format(p90)}ms)")
            fast = 0
        }
    }

    private fun applyLevel(next: PerfLevel, why: String) {
        lastChange = SystemClock.uptimeMillis()
        AppLog.i("Perf", "auto level ${Perf.autoLevel} -> $next: $why")
        main.post { Perf.autoLevel = next }
    }

    private companion object {
        const val WINDOW = 120
        const val SLOW_MS = 24f
        const val FAST_MS = 14f
    }
}
