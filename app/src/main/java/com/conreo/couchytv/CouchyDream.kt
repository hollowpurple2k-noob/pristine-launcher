package com.conreo.couchytv

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.service.dreams.DreamService
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextClock
import com.conreo.couchytv.diag.AppLog

/**
 * Couchy's own system screensaver. Registering it (see the setup wizard) replaces Google's
 * ambient screen. Plain Views on purpose: no Compose, nothing that can fail to initialize
 * inside a DreamService. A slowly shifting dark gradient with a large, thin clock that
 * drifts a few pixels every minute (protects OLED/plasma panels from burn-in).
 */
class CouchyDream : DreamService() {

    private var animator: ValueAnimator? = null
    private var clockBox: LinearLayout? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        runCatching {
            isInteractive = false
            isFullscreen = true
            val root = FrameLayout(this)
            val bg = GradientView(this)
            root.addView(bg, FrameLayout.LayoutParams(-1, -1))

            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }
            val clock = TextClock(this).apply {
                format12Hour = "h:mm"
                format24Hour = "HH:mm"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 150f)
                setTextColor(Color.argb(225, 255, 255, 255))
                typeface = android.graphics.Typeface.create("sans-serif-thin", android.graphics.Typeface.NORMAL)
                setShadowLayer(24f, 0f, 6f, Color.argb(70, 0, 0, 0))
                letterSpacing = -0.03f
            }
            val date = TextClock(this).apply {
                format12Hour = "EEEE, d MMMM"
                format24Hour = "EEEE, d MMMM"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
                setTextColor(Color.argb(190, 255, 255, 255))
                typeface = android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL)
            }
            box.addView(clock)
            box.addView(date)
            clockBox = box
            root.addView(box, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
            setContentView(root)

            animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 60_000L
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                addUpdateListener {
                    val v = it.animatedValue as Float
                    bg.phase = v
                    bg.invalidate()
                    // Slow drift of the clock (a few dp in a loop).
                    val r = (v * 2f * Math.PI).toFloat()
                    box.translationX = 36f * kotlin.math.sin(r)
                    box.translationY = 24f * kotlin.math.cos(r)
                }
                start()
            }
            AppLog.i("CouchyDream", "screensaver started")
        }.onFailure { AppLog.e("CouchyDream", "failed to start", it) }
    }

    override fun onDetachedFromWindow() {
        runCatching { animator?.cancel() }
        animator = null
        AppLog.i("CouchyDream", "screensaver stopped")
        super.onDetachedFromWindow()
    }

    private class GradientView(context: Context) : View(context) {
        var phase = 0f
        private val paint = Paint()
        private val a = Color.parseColor("#0F2027")
        private val b = Color.parseColor("#203A43")
        private val c = Color.parseColor("#2C5364")
        private val d = Color.parseColor("#41295A")

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            // Gradient start/end slide around slowly; colors cross-fade between two palettes.
            val t = (kotlin.math.sin(phase * 2f * Math.PI).toFloat() + 1f) / 2f
            val mid = blend(b, d, t)
            val end = blend(c, a, t)
            val x = w * (0.2f + 0.6f * phase)
            paint.shader = LinearGradient(x - w, 0f, x, h, intArrayOf(a, mid, end), null, Shader.TileMode.MIRROR)
            canvas.drawRect(0f, 0f, w, h, paint)
        }

        private fun blend(x: Int, y: Int, t: Float): Int {
            val r = (Color.red(x) + (Color.red(y) - Color.red(x)) * t).toInt()
            val g = (Color.green(x) + (Color.green(y) - Color.green(x)) * t).toInt()
            val bl = (Color.blue(x) + (Color.blue(y) - Color.blue(x)) * t).toInt()
            return Color.rgb(r, g, bl)
        }
    }
}
