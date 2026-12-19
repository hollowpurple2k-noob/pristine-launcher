package com.conreo.couchytv.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import com.conreo.couchytv.diag.AppLog
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Soft, relaxing interface sounds. Nothing is downloaded or bundled: every sound is
 * synthesized once (small sine/noise "droplets") into cache WAVs and played through a
 * SoundPool, so playback is instant and the APK stays small. Similar actions share a
 * family; the focus tick rotates through 4 pitches so it never repeats the same note.
 *
 * Everything is best-effort: if init or playback fails, the launcher just stays silent.
 */
object Sfx {
    enum class Kind { TICK, GLIDE, PRESS, RELEASE, HOLD, CONFIRM, SWELL, SHIMMER, ERROR }

    @Volatile var enabled: Boolean = true
    @Volatile var volume: Float = 0.6f

    private const val SR = 22050
    private val TICK_RATES = floatArrayOf(0.89f, 1.0f, 1.12f, 1.26f)

    @Volatile private var pool: SoundPool? = null
    private val ids = HashMap<Kind, Int>()
    private val ready = HashSet<Int>()
    private val lastPlay = HashMap<Kind, Long>()
    private var tickIndex = 0

    fun init(context: Context) {
        if (pool != null) return
        val app = context.applicationContext
        Thread {
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val sp = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
                sp.setOnLoadCompleteListener { _, id, status ->
                    if (status == 0) synchronized(ready) { ready.add(id) }
                }
                val dir = File(app.cacheDir, "sfx").apply { mkdirs() }
                for (k in Kind.values()) {
                    val f = File(dir, k.name.lowercase() + ".wav")
                    f.writeBytes(wav(render(k)))
                    ids[k] = sp.load(f.absolutePath, 1)
                }
                pool = sp
                AppLog.i("Sfx", "sound effects ready")
            }.onFailure { AppLog.e("Sfx", "init failed, staying silent", it) }
        }.apply { name = "sfx-init"; priority = Thread.MIN_PRIORITY }.start()
    }

    fun tick() {
        tickIndex = (tickIndex + 1) % TICK_RATES.size
        play(Kind.TICK, TICK_RATES[tickIndex])
    }

    fun play(kind: Kind, rate: Float = 1f) {
        if (!enabled || volume <= 0f) return
        val sp = pool ?: return
        val id = ids[kind] ?: return
        val loaded = synchronized(ready) { id in ready }
        if (!loaded) return
        val now = SystemClock.uptimeMillis()
        val gap = if (kind == Kind.TICK) 45L else 60L
        if (now - (lastPlay[kind] ?: 0L) < gap) return
        lastPlay[kind] = now
        val v = (volume * gain(kind)).coerceIn(0f, 1f)
        runCatching { sp.play(id, v, v, 1, 0, rate.coerceIn(0.5f, 2f)) }
    }

    private fun gain(k: Kind): Float = when (k) {
        Kind.TICK -> 0.55f
        Kind.GLIDE -> 0.7f
        Kind.PRESS -> 0.7f
        Kind.RELEASE -> 0.6f
        Kind.HOLD -> 0.6f
        Kind.CONFIRM -> 0.7f
        Kind.SWELL -> 0.6f
        Kind.SHIMMER -> 0.55f
        Kind.ERROR -> 0.6f
    }

    // ---------------------------------------------------------------- synthesis

    private fun synth(ms: Int, f: (t: Float, p: Float) -> Float): ShortArray {
        val n = SR * ms / 1000
        val out = ShortArray(n)
        val tail = (SR * 0.008f).toInt().coerceAtLeast(1)
        for (i in 0 until n) {
            val t = i / SR.toFloat()
            val p = i / n.toFloat()
            var s = f(t, p).coerceIn(-1f, 1f)
            if (i > n - tail) s *= (n - i) / tail.toFloat()
            out[i] = (s * 30000f).toInt().toShort()
        }
        return out
    }

    private fun sine(freq: Float, t: Float): Float = sin(2f * PI.toFloat() * freq * t)
    private fun sweep(f0: Float, f1: Float, d: Float, t: Float): Float =
        sin(2f * PI.toFloat() * (f0 * t + (f1 - f0) / (2f * d) * t * t))
    private fun decay(t: Float, tau: Float): Float = exp(-t / tau)
    private fun attack(t: Float, a: Float): Float = (t / a).coerceAtMost(1f)
    private fun hann(p: Float): Float = 0.5f - 0.5f * kotlin.math.cos(2f * PI.toFloat() * p)

    private fun render(k: Kind): ShortArray = when (k) {
        // Water-droplet tick (focus move).
        Kind.TICK -> synth(110) { t, _ ->
            0.5f * sweep(680f, 1020f, 0.11f, t) * attack(t, 0.004f) * decay(t, 0.028f) +
                0.16f * sine(2040f, t) * decay(t, 0.012f)
        }
        // Silky air whoosh (pill glide).
        Kind.GLIDE -> {
            val rnd = Random(7)
            var y = 0f
            synth(240) { _, p ->
                val a = 0.04f + 0.16f * sin(PI.toFloat() * p)
                y += a * ((rnd.nextFloat() * 2f - 1f) - y)
                y * hann(p) * 3.2f
            }
        }
        // Soft bubble pop (press / squash).
        Kind.PRESS -> synth(90) { t, _ ->
            0.7f * sweep(320f, 170f, 0.09f, t) * attack(t, 0.003f) * decay(t, 0.03f)
        }
        // Gentle rising bloop (release / stretch back).
        Kind.RELEASE -> synth(130) { t, _ ->
            0.6f * sweep(210f, 430f, 0.13f, t) * attack(t, 0.004f) * decay(t, 0.05f)
        }
        // Low hum step for hold-to-confirm (pitch is raised with the playback rate).
        Kind.HOLD -> synth(120) { t, _ ->
            (0.5f * sine(330f, t) + 0.2f * sine(660f, t)) * attack(t, 0.01f) * decay(t, 0.05f)
        }
        // Soft chime when a hold completes.
        Kind.CONFIRM -> synth(520) { t, _ ->
            (0.45f * sine(784f, t) * decay(t, 0.18f) +
                0.25f * sine(1175f, t) * decay(t, 0.12f) +
                0.12f * sine(1568f, t) * decay(t, 0.08f)) * attack(t, 0.005f)
        }
        // Warm airy swell (menu open/close).
        Kind.SWELL -> {
            val rnd = Random(11)
            var y = 0f
            synth(320) { t, p ->
                val a = 0.03f + 0.10f * p
                y += a * ((rnd.nextFloat() * 2f - 1f) - y)
                val env = hann(p)
                (y * 2.6f + 0.25f * sine(196f, t)) * env
            }
        }
        // Glass shimmer (search expand).
        Kind.SHIMMER -> synth(280) { t, _ ->
            val vib = 1f + 0.004f * sine(9f, t)
            (0.30f * sine(1319f * vib, t) + 0.20f * sine(1760f * vib, t) + 0.12f * sine(2349f * vib, t)) *
                attack(t, 0.003f) * decay(t, 0.09f)
        }
        // Muted thud (blocked / limit reached) — never harsh.
        Kind.ERROR -> synth(150) { t, _ ->
            0.7f * sweep(130f, 80f, 0.15f, t) * attack(t, 0.004f) * decay(t, 0.05f)
        }
    }

    private fun wav(pcm: ShortArray): ByteArray {
        val bb = ByteBuffer.allocate(44 + pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray())
        bb.putInt(36 + pcm.size * 2)
        bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray())
        bb.putInt(16)
        bb.putShort(1.toShort())
        bb.putShort(1.toShort())
        bb.putInt(SR)
        bb.putInt(SR * 2)
        bb.putShort(2.toShort())
        bb.putShort(16.toShort())
        bb.put("data".toByteArray())
        bb.putInt(pcm.size * 2)
        for (s in pcm) bb.putShort(s)
        return bb.array()
    }
}
