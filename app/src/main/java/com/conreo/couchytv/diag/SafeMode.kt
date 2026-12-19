package com.conreo.couchytv.diag

import android.content.Context
import android.content.SharedPreferences

/**
 * Crash-loop protection. A home launcher that crashes on every start leaves the TV unusable,
 * so we count launches that never reached a healthy state. After [THRESHOLD] in a row,
 * safe mode turns on: the fancy visuals (glass refraction, blur, heavy animation) are skipped
 * and the plain, proven UI is used instead. It stays on until the user turns it off in settings.
 *
 * Usage:
 *  - CouchyApp.onCreate  -> SafeMode.onProcessStart(context)
 *  - MainActivity        -> SafeMode.markHealthy(context) a few seconds after the first frame
 *  - UI code             -> if (SafeMode.active) { use the simple path }
 */
object SafeMode {
    private const val PREFS = "safe_mode"
    private const val K_PENDING = "pending"
    private const val K_CRASHES = "crashes"
    private const val K_ACTIVE = "active"
    private const val THRESHOLD = 3

    @Volatile var active: Boolean = false
        private set

    private fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun onProcessStart(context: Context) {
        runCatching {
            val p = prefs(context)
            var crashes = p.getInt(K_CRASHES, 0)
            if (p.getBoolean(K_PENDING, false)) {
                // The previous launch never reported healthy: it crashed or was killed early.
                crashes++
                AppLog.w("SafeMode", "previous launch did not finish healthy (count=$crashes)")
            }
            var on = p.getBoolean(K_ACTIVE, false)
            if (crashes >= THRESHOLD && !on) {
                on = true
                AppLog.e("SafeMode", "crash loop detected -> SAFE MODE ON (fancy effects disabled)")
            }
            p.edit().putInt(K_CRASHES, crashes).putBoolean(K_PENDING, true).putBoolean(K_ACTIVE, on).apply()
            active = on
        }
    }

    /** Call once the launcher has been up and drawing for a few seconds. */
    fun markHealthy(context: Context) {
        runCatching {
            prefs(context).edit().putBoolean(K_PENDING, false).putInt(K_CRASHES, 0).apply()
            AppLog.i("SafeMode", "launch healthy (safeMode=$active)")
        }
    }

    /** User switch from settings: leave safe mode and try the full UI again. */
    fun setActive(context: Context, on: Boolean) {
        runCatching {
            active = on
            prefs(context).edit().putBoolean(K_ACTIVE, on).putInt(K_CRASHES, 0).apply()
            AppLog.i("SafeMode", "safe mode set to $on by user")
        }
    }
}
