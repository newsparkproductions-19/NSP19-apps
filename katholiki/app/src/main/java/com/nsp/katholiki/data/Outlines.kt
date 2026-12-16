/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import android.content.Context

/**
 * Book outlines used as the common framework for every Bible: sections and sub-sections with the
 * verses they cover, keyed by book code, so they work for the bundled Bibles and any added one.
 * Source: Berean Standard Bible book outlines (public domain).
 */
class Outlines private constructor(private val byBook: Map<String, List<Entry>>) {
    data class Entry(val book: String, val level: Int, val startChapter: Int, val startVerse: Int, val endChapter: Int, val endVerse: Int, val title: String) {
        val range: String get() = if (startChapter == endChapter) "$startChapter:$startVerse–$endVerse" else "$startChapter:$startVerse–$endChapter:$endVerse"
    }

    fun book(code: String): List<Entry> = byBook[code] ?: emptyList()

    /** Headings that begin in this chapter, by verse (verse 1 also gets headings that start before it). */
    fun headings(code: String, chapter: Int, maxLevel: Int): Map<Int, List<Entry>> =
        book(code).filter { it.level <= maxLevel && it.startChapter == chapter }.groupBy { it.startVerse }

    /** The deepest sections that contain a verse, from the top level down. */
    fun path(code: String, chapter: Int, verse: Int): List<Entry> {
        val k = chapter * 1000 + verse
        return book(code).filter { k >= it.startChapter * 1000 + it.startVerse && k <= it.endChapter * 1000 + it.endVerse }
            .sortedBy { it.level }
    }

    companion object {
        @Volatile private var cached: Outlines? = null

        fun get(context: Context): Outlines = cached ?: synchronized(this) {
            cached ?: parse(runCatching { context.assets.open("outlines/bsb.tsv").bufferedReader().readText() }.getOrDefault("")).also { cached = it }
        }

        fun parse(text: String): Outlines {
            val map = LinkedHashMap<String, MutableList<Entry>>()
            text.lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.forEach { line ->
                val p = line.split('\t')
                if (p.size < 5) return@forEach
                val (sc, sv) = p[2].split(':').map { it.toIntOrNull() ?: 1 }
                val (ec, ev) = p[3].split(':').map { it.toIntOrNull() ?: 1 }
                map.getOrPut(p[0]) { ArrayList() } += Entry(p[0], p[1].toIntOrNull() ?: 1, sc, sv, ec, ev, p[4])
            }
            return Outlines(map)
        }

        const val SOURCE = "Book outlines: Berean Standard Bible (BSB), public domain."
    }
}
