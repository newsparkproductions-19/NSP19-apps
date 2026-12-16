/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.app

import android.content.Context
import android.os.Build
import com.nsp.katholiki.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Keeps the last crash on the phone (never sent anywhere by itself) so the app can offer to email
 * it to support the next time it opens.
 */
object CrashLog {
    private fun file(context: Context) = File(context.filesDir, "last-crash.txt")

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { record(app, e, "thread ${t.name}") }
            previous?.uncaughtException(t, e)
        }
    }

    fun record(context: Context, e: Throwable, where: String) {
        val sw = StringWriter(); e.printStackTrace(PrintWriter(sw))
        file(context).writeText("KATHOLIKI ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}\n$where\n\n${sw.toString().take(6000)}")
    }

    /** The saved report, removed once read. */
    fun take(context: Context): String? = file(context).takeIf { it.exists() }?.let { f -> runCatching { f.readText() }.getOrNull().also { f.delete() } }
}
