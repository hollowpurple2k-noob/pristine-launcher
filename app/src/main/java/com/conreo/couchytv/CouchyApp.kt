package com.conreo.couchytv

import android.app.Application
import com.conreo.couchytv.audio.Sfx
import com.conreo.couchytv.diag.AppLog
import com.conreo.couchytv.diag.SafeMode

class CouchyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        SafeMode.onProcessStart(this)
        if (!SafeMode.active) Sfx.init(this)

        // Record the stack trace of any crash in our log (then let Android handle it as usual).
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            AppLog.e("CRASH", "uncaught exception on thread '${thread.name}'", throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }
}
