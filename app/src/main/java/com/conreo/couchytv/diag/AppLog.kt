package com.conreo.couchytv.diag

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tiny on-device log. Every important launcher step (launch, wizard steps, fallbacks,
 * crashes) is written to a rolling file so it can be exported and sent back for debugging.
 *
 * Design rules:
 *  - Logging must NEVER throw or block the UI: every call is wrapped and writes are tiny.
 *  - Synchronous writes, so the last lines survive a crash.
 *  - Two files (current + previous) capped at [MAX_BYTES] each, so it can't grow forever.
 */
object AppLog {
    private const val FILE = "couchy.log"
    private const val OLD = "couchy.log.1"
    private const val MAX_BYTES = 200 * 1024L
    private const val EXPORT_NAME = "CouchyLog.txt"

    @Volatile private var dir: File? = null
    private val lock = Any()
    private val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    fun init(context: Context) {
        runCatching {
            dir = File(context.filesDir, "logs").apply { mkdirs() }
            i("AppLog", "---- process start | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) | ${Build.MANUFACTURER} ${Build.MODEL} ----")
        }
    }

    fun i(tag: String, msg: String) = write("I", tag, msg, null)
    fun w(tag: String, msg: String, t: Throwable? = null) = write("W", tag, msg, t)
    fun e(tag: String, msg: String, t: Throwable? = null) = write("E", tag, msg, t)

    private fun write(level: String, tag: String, msg: String, t: Throwable?) {
        runCatching {
            when (level) {
                "E" -> Log.e(tag, msg, t)
                "W" -> Log.w(tag, msg, t)
                else -> Log.i(tag, msg)
            }
            val d = dir ?: return
            val line = buildString {
                append(stamp.format(Date())).append(' ').append(level).append('/').append(tag).append(": ").append(msg).append('\n')
                if (t != null) append(Log.getStackTraceString(t)).append('\n')
            }
            synchronized(lock) {
                val f = File(d, FILE)
                if (f.length() > MAX_BYTES) {
                    val old = File(d, OLD)
                    old.delete()
                    f.renameTo(old)
                }
                File(d, FILE).appendText(line)
            }
        }
    }

    /** Full log text (previous + current), for export / display. */
    fun readAll(): String = runCatching {
        val d = dir ?: return@runCatching ""
        synchronized(lock) {
            val old = File(d, OLD).takeIf { it.exists() }?.readText().orEmpty()
            val cur = File(d, FILE).takeIf { it.exists() }?.readText().orEmpty()
            old + cur
        }
    }.getOrDefault("")

    /**
     * Copies the log to Downloads/CouchyLog.txt. Returns a human-readable location on
     * success or null on failure (so the UI can tell the truth instead of always saying "saved").
     */
    fun exportToDownloads(context: Context): String? = runCatching {
        val text = readAll().ifEmpty { "(log is empty)" }
        if (Build.VERSION.SDK_INT >= 29) {
            val resolver = context.contentResolver
            // Replace any previous export so the file name stays stable.
            resolver.delete(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                "${MediaStore.Downloads.DISPLAY_NAME}=?",
                arrayOf(EXPORT_NAME),
            )
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, EXPORT_NAME)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("insert failed")
            resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } ?: error("no stream")
        } else {
            val out = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            out.mkdirs()
            File(out, EXPORT_NAME).writeText(text)
        }
        i("AppLog", "log exported to Downloads/$EXPORT_NAME")
        "Downloads/$EXPORT_NAME"
    }.onFailure { e("AppLog", "export failed", it) }.getOrNull()
}
