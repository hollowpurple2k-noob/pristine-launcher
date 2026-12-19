package com.conreo.couchytv.setup

import android.content.Context
import android.provider.Settings
import com.conreo.couchytv.diag.AppLog

/**
 * Registers Couchy's own screensaver (CouchyDream) as the system screensaver, which is how we
 * stop Google's ambient screen from taking over. Every step is verified by reading the
 * setting back; failures are logged and the wizard falls back to showing adb commands.
 */
object Screensaver {
    private const val TAG = "Screensaver"
    const val COMPONENT = "com.conreo.couchytv/com.conreo.couchytv.CouchyDream"
    const val GRANT_CMD = "adb shell pm grant com.conreo.couchytv android.permission.WRITE_SECURE_SETTINGS"
    val ADB_LINES = listOf(
        "adb shell settings put secure screensaver_components $COMPONENT",
        "adb shell settings put secure screensaver_default_component $COMPONENT",
        "adb shell settings put secure screensaver_enabled 1",
    )
    /** Optional: turns Google's ambient screen off for good (package name may differ per device). */
    const val DISABLE_GOOGLE_CMD = "adb shell pm disable-user --user 0 com.google.android.backdrop"

    fun isActive(context: Context): Boolean = runCatching {
        val cr = context.contentResolver
        val comps = Settings.Secure.getString(cr, "screensaver_components").orEmpty()
        val def = Settings.Secure.getString(cr, "screensaver_default_component").orEmpty()
        val ok = comps.contains("com.conreo.couchytv") || def.contains("com.conreo.couchytv")
        AppLog.i(TAG, "check: components='$comps' default='$def' -> active=$ok")
        ok
    }.onFailure { AppLog.w(TAG, "could not read screensaver settings", it) }.getOrDefault(false)

    sealed class Result {
        object Applied : Result()
        object NeedsPermission : Result()
        data class Failed(val reason: String) : Result()
    }

    /** Works only if WRITE_SECURE_SETTINGS was granted once over adb. */
    fun tryApply(context: Context): Result {
        return try {
            val cr = context.contentResolver
            Settings.Secure.putString(cr, "screensaver_components", COMPONENT)
            Settings.Secure.putString(cr, "screensaver_default_component", COMPONENT)
            Settings.Secure.putInt(cr, "screensaver_enabled", 1)
            if (isActive(context)) {
                AppLog.i(TAG, "applied and verified")
                Result.Applied
            } else {
                AppLog.w(TAG, "wrote settings but read-back does not match")
                Result.Failed("read-back mismatch")
            }
        } catch (e: SecurityException) {
            AppLog.w(TAG, "WRITE_SECURE_SETTINGS not granted", e)
            Result.NeedsPermission
        } catch (t: Throwable) {
            AppLog.e(TAG, "apply failed", t)
            Result.Failed(t.message ?: t.javaClass.simpleName)
        }
    }
}
