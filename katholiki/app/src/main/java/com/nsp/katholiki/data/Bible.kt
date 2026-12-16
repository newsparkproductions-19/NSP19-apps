/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import android.content.Context
import com.nsp.katholiki.core.Canon
import java.io.File
import java.io.InputStream

/**
 * A Bible the app can show: the bundled KJV with Apocrypha, or one the user added. Both use the
 * same small text format (books.tsv + one file per book), read lazily one book at a time.
 */
class Bible(val id: String, val name: String, private val open: (String) -> InputStream?) {
    data class BookInfo(val code: String, val name: String, val firstChapter: Int, val verses: List<Int>) {
        val chapters: Int get() = verses.size
        val lastChapter: Int get() = firstChapter + verses.size - 1
    }

    val books: List<BookInfo> by lazy {
        open("books.tsv")?.bufferedReader()?.useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
                val p = line.split('\t')
                BookInfo(p[0], Canon.book(p[0])?.name ?: p[0], p[1].toInt(), p[2].split(',').map { it.toInt() })
            }.toList()
        }?.sortedBy { order(it.code) } ?: emptyList()
    }

    fun book(code: String) = books.firstOrNull { it.code == code }

    private var cachedCode: String? = null
    private var cached: Map<Int, List<Pair<Int, String>>> = emptyMap()

    /** Verses of one chapter as (verse, text); verse 0 is a psalm title. */
    @Synchronized
    fun chapter(code: String, chapter: Int): List<Pair<Int, String>> {
        if (cachedCode != code) {
            val map = HashMap<Int, MutableList<Pair<Int, String>>>()
            open("$code.txt")?.bufferedReader()?.useLines { lines ->
                for (line in lines) {
                    val tab = line.indexOf('\t'); val colon = line.indexOf(':')
                    if (tab < 0 || colon < 0 || colon > tab) continue
                    val c = line.substring(0, colon).toIntOrNull() ?: continue
                    val v = line.substring(colon + 1, tab).toIntOrNull() ?: continue
                    map.getOrPut(c) { ArrayList() }.add(v to line.substring(tab + 1))
                }
            }
            cached = map
            cachedCode = code
        }
        return cached[chapter] ?: emptyList()
    }

    /** The text of a passage, e.g. for John 3:16 or Psalm 23 (whole chapter when [from] is 0). */
    fun passage(code: String, chapter: Int, from: Int, to: Int): String =
        chapter(code, chapter).filter { (v, _) -> if (from == 0) v > 0 else v in from..to }.joinToString(" ") { plain(it.second) }

    companion object {
        /** Removes the words-of-Jesus and added-word markers for plain display. */
        fun plain(text: String) = text.replace(Regex("[-]"), "").replace("¶ ", "")

        private val catholicOrder = (Canon.catholicOldTestament + Canon.newTestament + Canon.appendix).map { it.code }
        fun order(code: String) = catholicOrder.indexOf(code).let { if (it < 0) 999 else it }

        fun bundled(context: Context) = builtIn(context, "kjva")!!

        /** Bibles inside the app: id to name. */
        val BUILT_IN = listOf(
            "kjva" to "King James Version with Apocrypha",
            "jpswey" to "JPS Tanakh 1917 / Weymouth NT",
            "bsb" to "Berean Standard Bible (BSB)",
        )

        fun builtIn(context: Context, id: String): Bible? = BUILT_IN.firstOrNull { it.first == id }?.let { (bid, name) ->
            Bible(bid, name) { n -> runCatching { Packs.open(context, "bibles-$bid", n) }.getOrNull() }
        }

        fun allBuiltIn(context: Context) = BUILT_IN.map { builtIn(context, it.first)!! }

        fun fromFolder(id: String, name: String, dir: File) = Bible(id, name) { n -> File(dir, n).takeIf { it.exists() }?.inputStream() }
    }
}

/** A verse-by-verse commentary bundled with the app. */
class Commentary(val id: String, val name: String, val about: String, private val open: (String) -> InputStream?) {
    private var cachedCode: String? = null
    private var cached: Map<Int, List<Pair<Int, String>>> = emptyMap()

    fun covers(code: String) = open("$code.txt")?.use { true } ?: false

    /** Notes on one chapter as (verse, text); verse 0 introduces the chapter. Paragraphs are split by U+2029. */
    @Synchronized
    fun chapter(code: String, chapter: Int): List<Pair<Int, String>> {
        if (cachedCode != code) {
            val map = HashMap<Int, MutableList<Pair<Int, String>>>()
            open("$code.txt")?.bufferedReader()?.useLines { lines ->
                for (line in lines) {
                    val tab = line.indexOf('\t'); val colon = line.indexOf(':')
                    if (tab < 0 || colon < 0 || colon > tab) continue
                    val c = line.substring(0, colon).toIntOrNull() ?: continue
                    val v = line.substring(colon + 1, tab).toIntOrNull() ?: continue
                    map.getOrPut(c) { ArrayList() }.add(v to line.substring(tab + 1).replace(' ', '\n'))
                }
            }
            cached = map
            cachedCode = code
        }
        return cached[chapter] ?: emptyList()
    }

    companion object {
        fun bundled(context: Context): List<Commentary> = listOf(
            Commentary("haydock", "Haydock Catholic Bible Commentary",
                "Notes by Rev. George Leo Haydock on the Douay–Rheims Bible (1859 edition). Public domain. Its psalm numbers follow the Douay; here they are placed at the matching Hebrew (KJV) psalm.") { n ->
                runCatching { Packs.open(context, "commentary-haydock", n) }.getOrNull()
            },
            Commentary("catena", "Catena Aurea (St Thomas Aquinas)",
                "The Fathers of the Church on the four Gospels, compiled by St Thomas Aquinas, translated under John Henry Newman (1841–45). Public domain, from CrossWire's SWORD module.") { n ->
                runCatching { Packs.open(context, "commentary-catena", n) }.getOrNull()
            },
        )
    }
}
