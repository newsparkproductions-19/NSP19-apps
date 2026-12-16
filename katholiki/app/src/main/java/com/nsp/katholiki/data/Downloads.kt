/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import android.content.Context
import com.nsp.katholiki.core.Importers
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Bibles in other languages, downloaded on request from eBible.org (USFM zip files) and added to
 * the library. The app connects to the internet only here, and only when the reader taps Download.
 */
object Downloads {
    data class Translation(
        val id: String, val language: String, val languageEnglish: String, val title: String,
        val region: String, val books: String, val licence: String, val copyright: String,
    )

    /** Twelve languages from every continent; Catholic books (deuterocanon) where available. */
    val FEATURED = listOf(
        Translation("swhulb", "Kiswahili", "Swahili", "Biblia Takatifu (Unlocked Literal Bible)", "Africa", "Old and New Testaments", "CC BY-SA 4.0", "© 2019 Door43 World Missions Community"),
        Translation("yor", "Yorùbá", "Yoruba", "Bíbélì Mímọ́ ní Èdè Yorùbá Òde-Òní", "Africa", "Old and New Testaments", "CC BY-SA 4.0", "© 2009, 2017 Biblica, Inc."),
        Translation("arb-vd", "العربية", "Arabic", "الكتاب المقدس، فان دايك (Van Dyck)", "Africa and Asia", "Old and New Testaments", "Public domain", ""),
        Translation("francl", "Français", "French (France)", "Sainte Bible néo-Crampon Libre", "Europe", "With deuterocanonical books", "CC BY-SA 4.0", "© 2022 Fraternité de Tibériade"),
        Translation("itafb", "Italiano", "Italian", "Bibbia della libertà italiana", "Europe", "With deuterocanonical books", "Public domain", ""),
        Translation("latVUC", "Latine", "Latin", "Biblia Sacra Vulgata Clementina (1598)", "Europe", "With deuterocanonical books", "Public domain", ""),
        Translation("noblb", "Norsk (bokmål)", "Norwegian", "En Levende Bok: Det Nye Testamentet", "Europe", "New Testament only", "CC BY-SA 4.0", "© 1978, 1988, 2005 Biblica, Inc."),
        Translation("spabll", "Español", "Spanish", "Santa Biblia libre Latinoamericana", "Americas", "With deuterocanonical books", "Public domain", ""),
        Translation("porbrbsl", "Português", "Portuguese", "Bíblia Portuguesa Mundial", "Americas", "With deuterocanonical books", "Public domain", ""),
        Translation("haw1868", "ʻŌlelo Hawaiʻi", "Hawaiian", "Baibala Hemolele (1868)", "Pacific and Americas", "Old and New Testaments", "Public domain", ""),
        Translation("cmn-cu89s", "中文", "Chinese (Simplified)", "新标点和合本 (Chinese Union Version)", "Asia", "Old and New Testaments", "Public domain", ""),
        Translation("hin2017", "हिन्दी", "Hindi", "इंडियन रिवाइज्ड वर्जन (IRV) हिंदी", "Asia", "Old and New Testaments", "CC BY-SA 4.0", "© 2017–2019 Bridge Connectivity Solutions"),
    )

    private const val BASE = "https://ebible.org/Scriptures/"
    const val MAX = 60L * 1024 * 1024

    fun url(id: String) = "$BASE${id}_usfm.zip"

    /** Downloads and adds one translation; [progress] gets bytes so far and total (-1 if unknown). */
    fun download(library: Library, t: Translation, progress: (Long, Long) -> Unit = { _, _ -> }): Library.Item {
        val bytes = fetch(url(t.id), progress = progress)
        return library.importBytes("${t.id}_usfm.zip", bytes, "${t.languageEnglish}: ${t.title}", t.id)
    }

    fun installed(library: Library): Map<String, Library.Item> =
        library.items().filter { it.isBible }.mapNotNull { item -> library.sourceOf(item)?.let { it to item } }.toMap()

    /** The full eBible.org list (about 1,300 translations), cached for a week. */
    fun catalog(context: Context, refresh: Boolean = false): List<Translation> {
        val cache = File(context.filesDir, "ebible-translations.csv")
        if (refresh || !cache.exists() || System.currentTimeMillis() - cache.lastModified() > 7L * 86_400_000) {
            cache.writeBytes(fetch(BASE + "translations.csv") { _, _ -> })
        }
        return parseCatalog(cache.readText())
    }

    fun parseCatalog(csv: String): List<Translation> {
        val rows = csvRows(csv)
        if (rows.isEmpty()) return emptyList()
        val h = rows[0]
        fun col(r: List<String>, name: String) = h.indexOf(name).let { if (it in r.indices) r[it] else "" }
        return rows.drop(1).filter { col(it, "downloadable") == "True" && col(it, "Redistributable") == "True" }.map { r ->
            val ot = col(r, "OTbooks").toIntOrNull() ?: 0; val nt = col(r, "NTbooks").toIntOrNull() ?: 0; val dc = col(r, "DCbooks").toIntOrNull() ?: 0
            val books = when {
                ot > 0 && nt > 0 && dc > 0 -> "Old and New Testaments, deuterocanon"
                ot > 0 && nt > 0 -> "Old and New Testaments"
                nt >= 27 -> "New Testament"
                else -> "Portions (${ot + nt + dc} books)"
            }
            Translation(col(r, "translationId"), col(r, "languageName"), col(r, "languageNameInEnglish"),
                col(r, "shortTitle").ifEmpty { col(r, "title") }, "", books,
                col(r, "license").ifEmpty { col(r, "Copyright") }, col(r, "Copyright"))
        }.sortedWith(compareBy({ it.languageEnglish.lowercase() }, { it.title }))
    }

    /** RFC 4180 CSV (quoted fields with doubled quotes and line breaks). */
    fun csvRows(text: String): List<List<String>> {
        val rows = ArrayList<List<String>>(); var row = ArrayList<String>(); val f = StringBuilder(); var q = false; var i = 0
        while (i < text.length) {
            val c = text[i]
            if (q) {
                if (c == '"') { if (i + 1 < text.length && text[i + 1] == '"') { f.append('"'); i++ } else q = false } else f.append(c)
            } else when (c) {
                '"' -> q = true
                ',' -> { row.add(f.toString()); f.setLength(0) }
                '\n' -> { row.add(f.toString()); f.setLength(0); rows.add(row); row = ArrayList() }
                '\r' -> {}
                else -> f.append(c)
            }
            i++
        }
        if (f.isNotEmpty() || row.isNotEmpty()) { row.add(f.toString()); rows.add(row) }
        return rows
    }

    fun fetch(address: String, max: Long = MAX, progress: (Long, Long) -> Unit): ByteArray {
        var url = URL(address)
        repeat(5) {
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 20_000; c.readTimeout = 60_000; c.instanceFollowRedirects = false
            c.setRequestProperty("User-Agent", "KATHOLIKI (Android; +https://github.com/newsparkproductions-19/NSP19-apps)")
            try {
                val code = c.responseCode
                if (code in 300..399) { url = URL(url, c.getHeaderField("Location") ?: throw Importers.ImportError("Bad redirect")); return@repeat }
                if (code != 200) throw Importers.ImportError("The download failed (HTTP $code). Try again later.")
                val total = c.contentLength.toLong()
                if (total > max) throw Importers.ImportError("This file is too large")
                val out = ByteArrayOutputStream(if (total > 0) total.toInt() else 1 shl 20)
                c.inputStream.use { input ->
                    val buf = ByteArray(64 * 1024); var done = 0L
                    while (true) {
                        val n = input.read(buf); if (n < 0) break
                        out.write(buf, 0, n); done += n
                        if (done > max) throw Importers.ImportError("This file is too large")
                        progress(done, total)
                    }
                }
                return out.toByteArray()
            } catch (e: java.io.IOException) {
                throw Importers.ImportError("No connection to eBible.org. Check your internet and try again.")
            } finally { c.disconnect() }
        }
        throw Importers.ImportError("Too many redirects")
    }
}
