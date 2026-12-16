/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * The works of St Josemaría Escrivá through the official escriva.org API (free for personal,
 * educational and non-commercial use; texts are shown as delivered, with a link to escriva.org).
 * Books are downloaded on request and kept on the phone for offline reading.
 */
object Escriva {
    private const val API = "https://escriva.org/api/v1/"
    const val ATTRIBUTION = "Texts © the heirs of St Josemaría Escrivá, from escriva.org (used under the escriva.org API licence for personal, non-commercial use)."

    data class Site(val id: Int, val name: String)
    data class Book(val id: Int, val name: String, val group: String, val site: String)

    private fun get(url: String): JSONObject = JSONObject(String(Downloads.fetch(url) { _, _ -> }, Charsets.UTF_8))

    /** Every page of a paginated list. */
    private fun all(url: String, progress: (Int, Int) -> Unit = { _, _ -> }): List<JSONObject> {
        val out = ArrayList<JSONObject>()
        var next: String? = url + (if ('?' in url) "&" else "?") + "limit=100"
        while (next != null) {
            val page = get(next)
            val r = page.optJSONArray("results") ?: JSONArray()
            for (i in 0 until r.length()) out += r.getJSONObject(i)
            progress(out.size, page.optInt("count", out.size))
            next = page.optString("next").takeIf { it.startsWith("https://escriva.org/") }
        }
        return out
    }

    fun sites(): List<Site> = all("${API}sites/").map { Site(it.getInt("id"), it.getString("name")) }

    fun books(siteId: Int): List<Book> = all("${API}books/?site_id=$siteId").map {
        Book(it.getInt("id"), it.getString("name"), it.optString("book_group"), it.optJSONObject("site")?.optString("name") ?: "")
    }

    /** Downloads a whole book as sections of HTML (one per chapter, mystery or station). */
    fun download(library: Library, book: Book, progress: (Int, Int) -> Unit): Library.Item {
        val sections = ArrayList<Pair<String, String>>()
        fun link(url: String) = if (url.startsWith("https://escriva.org/")) "<p><small><a href=\"$url\">escriva.org</a></small></p>" else ""
        when (book.group) {
            "holy-rosary" -> {
                val chapters = all("${API}holy-rosary-chapters/?book_id=${book.id}")
                val mysteries = all("${API}mysteries/?book_id=${book.id}", progress)
                val byChapter = mysteries.groupBy { it.optJSONObject("chapter")?.optString("name") ?: "" }
                chapters.map { it.getString("name") }.ifEmpty { byChapter.keys.toList() }.forEach { ch ->
                    byChapter[ch]?.forEach { m ->
                        sections += "$ch · ${m.optString("name")}" to (m.optString("text") + link(m.optString("public_url")))
                    }
                }
                if (sections.isEmpty()) mysteries.forEach { m -> sections += m.optString("name") to (m.optString("text") + link(m.optString("public_url"))) }
            }
            "one-level" -> all("${API}one-level-texts/?book_id=${book.id}", progress).forEach { t ->
                sections += t.optString("name").trim() to (t.optString("text") + link(t.optString("public_url")))
            }
            else -> {
                val points = all("${API}points/?book_id=${book.id}", progress)
                val chapterOrder = runCatching { all("${API}chapters/?book_id=${book.id}").map { it.getString("name") } }.getOrDefault(emptyList())
                val byChapter = LinkedHashMap<String, StringBuilder>()
                chapterOrder.forEach { byChapter[it] = StringBuilder() }
                points.sortedBy { it.optInt("number") }.forEach { p ->
                    val ch = p.optJSONObject("chapter")?.optString("name") ?: book.name
                    byChapter.getOrPut(ch) { StringBuilder() }
                        .append("<h4>").append(p.optString("label")).append("</h4>")
                        .append(p.optString("text")).append(link(p.optString("public_url")))
                }
                byChapter.forEach { (ch, sb) -> if (sb.isNotEmpty()) sections += ch to sb.toString() }
            }
        }
        if (sections.isEmpty()) throw com.nsp.katholiki.core.Importers.ImportError("This book has no texts yet.")
        return library.add(book.name, "doc", "HTML-SECTIONS", "meditation", "escriva:${book.id}", "${book.site} · $ATTRIBUTION") { dir ->
            library.writeSections(dir, sections.map { (t, h) -> t to h.replace("\r", "").replace("\n", " ") }); sections.size
        }
    }
}
