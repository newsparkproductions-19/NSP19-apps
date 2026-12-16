/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

/**
 * Reads lectionary citations such as "Isaiah 45:6c-8, 18, 21c-25", "Psalm 85:9ab, 10, 11-12",
 * "Isaiah 52:13—53:12" or "Matthew 26:14—27:66 or 27:11-54" (the first choice is used).
 * Verse-part letters (a, b, c…) are dropped, so whole verses are shown.
 */
object Lectionary {
    /** A run of verses, possibly across chapters: from [c1]:[v1] to [c2]:[v2]. */
    data class Span(val book: String, val c1: Int, val v1: Int, val c2: Int, val v2: Int)

    private val head = Regex("""^\s*((?:[1-3]\s*)?[A-Za-z][A-Za-z .]*?)\s+(\d.*)$""")
    private val point = Regex("""^(\d+)(?::(\d+))?[a-g]*$""")

    fun parse(citation: String): List<Span> {
        var s = citation.replace(' ', ' ').trim()
        s = s.replace(Regex("""^(See|Cf\.?|cf\.?)\s+"""), "")
        s = s.split(Regex("""\s+or\s+""")).first()
        val out = ArrayList<Span>()
        var book: String? = null
        for (part in s.split(';').map { it.trim() }.filter { it.isNotEmpty() }) {
            val m = head.matchEntire(part)
            var rest = part
            if (m != null && Canon.find(m.groupValues[1].trim()) != null) {
                book = Canon.find(m.groupValues[1].trim())!!.code; rest = m.groupValues[2]
            }
            val b = book ?: continue
            var chapter = -1
            for (tok in rest.split(',').map { it.trim().replace(" ", "") }.filter { it.isNotEmpty() }) {
                val ends = tok.split('-', '–', '—')
                fun pt(t: String): Pair<Int, Int>? {
                    val pm = point.matchEntire(t) ?: return null
                    return if (pm.groupValues[2].isNotEmpty()) pm.groupValues[1].toInt() to pm.groupValues[2].toInt()
                    else if (chapter < 0) pm.groupValues[1].toInt() to 0 // "Psalm 23" style: whole chapter
                    else chapter to pm.groupValues[1].toInt()
                }
                val a = pt(ends[0]) ?: continue
                chapter = a.first
                val z = if (ends.size > 1 && ends[1].isNotEmpty()) pt(ends[1]) ?: a else a
                if (a.second == 0) { out += Span(b, a.first, 1, a.first, 999); continue }
                out += Span(b, a.first, a.second, z.first, if (z.second == 0) 999 else z.second)
                chapter = z.first
            }
        }
        return out
    }
}
