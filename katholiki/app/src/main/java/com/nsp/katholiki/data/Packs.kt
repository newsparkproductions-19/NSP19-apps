/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import android.content.Context
import org.tukaani.xz.XZInputStream
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.File
import java.io.InputStream

/**
 * The bundled Bibles, commentaries and books ship as xz packs (much smaller than plain files in the
 * APK). Each pack is unpacked into the app's private storage the first time it is needed.
 */
object Packs {
    private val locks = HashMap<String, Any>()

    fun dir(context: Context, pack: String) = File(context.filesDir, "texts/$pack")

    /** Unpacks [pack] if needed and returns its folder (empty folder if the pack is missing). */
    fun ensure(context: Context, pack: String): File {
        val d = dir(context, pack)
        val done = File(d, ".ok-${versionOf(context)}")
        if (done.exists()) return d
        val lock = synchronized(locks) { locks.getOrPut(pack) { Any() } }
        synchronized(lock) {
            if (done.exists()) return d
            d.deleteRecursively(); d.mkdirs()
            try {
                context.assets.open("packs/$pack.xz").use { raw -> unpack(BufferedInputStream(raw, 65536), d) }
                done.writeText("ok")
            } catch (e: Exception) {
                // a missing or damaged pack leaves an empty folder; readers then show nothing instead of crashing
            }
        }
        return d
    }

    /** Opens one file of a pack, or null. */
    fun open(context: Context, pack: String, name: String): InputStream? =
        File(ensure(context, pack), name).takeIf { it.isFile }?.inputStream()

    /** Unpacks every pack in the background (called at start-up). */
    fun ensureAllAsync(context: Context) {
        val app = context.applicationContext
        Thread({
            runCatching { app.assets.list("packs")?.filter { it.endsWith(".xz") }?.sortedBy { if (it.startsWith("bibles-kjva")) "0" else it } }.getOrNull()?.forEach {
                runCatching { ensure(app, it.removeSuffix(".xz")) }
            }
            runCatching { Library(app).installBuiltins() }
        }, "unpack").apply { priority = Thread.MIN_PRIORITY }.start()
    }

    internal fun unpack(input: InputStream, into: File) {
        val data = DataInputStream(XZInputStream(input))
        val buf = ByteArray(65536)
        while (true) {
            val name = readLine(data) ?: break
            val len = readLine(data)?.toLongOrNull() ?: break
            require(!name.contains('/') && !name.contains("..")) { "bad name" }
            File(into, name).outputStream().buffered().use { out ->
                var left = len
                while (left > 0) {
                    val n = data.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                    if (n < 0) throw java.io.EOFException()
                    out.write(buf, 0, n); left -= n
                }
            }
        }
    }

    private fun readLine(s: InputStream): String? {
        val sb = StringBuilder()
        while (true) {
            val c = s.read()
            if (c < 0) return if (sb.isEmpty()) null else sb.toString()
            if (c == '\n'.code) return sb.toString()
            sb.append(c.toChar())
        }
    }

    /** Re-unpack after an app update (the packs may have changed). */
    private fun versionOf(context: Context): Long = runCatching {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
    }.getOrDefault(0L)
}
