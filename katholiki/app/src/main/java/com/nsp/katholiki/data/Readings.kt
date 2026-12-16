/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import android.content.Context
import com.nsp.katholiki.core.Day
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * The Mass readings of a day, following the USCCB lectionary calendar (bible.usccb.org). Only the
 * day's name and the citations are taken; the texts are shown from the reader's own Bible, with a
 * button to read the official translation on the USCCB site. Also the daily Gospel reflection from
 * catholic-daily-reflections.com (My Catholic Life!), shown as published with its link.
 */
object Readings {
    data class Reading(val name: String, val citation: String, val link: String)
    data class Day_(val title: String, val readings: List<Reading>, val url: String)
    data class Reflection(val title: String, val link: String, val date: String, val html: String)

    const val REFLECTION_CREDIT = "Reflection © My Catholic Life! Inc., from catholic-daily-reflections.com, for personal, non-commercial use."

    fun url(day: Day) = "https://bible.usccb.org/bible/readings/%02d%02d%02d.cfm".format(day.month, day.dayOfMonth, day.year % 100)

    private fun cache(context: Context, name: String) = File(context.filesDir, "readings").apply { mkdirs() }.let { File(it, name) }

    /** Cached for the day; downloaded when missing. */
    fun forDay(context: Context, day: Day, refresh: Boolean = false): Day_ {
        val f = cache(context, "usccb-${day.compact()}.json")
        if (!refresh && f.exists()) runCatching { return decode(JSONObject(f.readText())) }
        val html = String(Downloads.fetch(url(day)) { _, _ -> }, Charsets.UTF_8)
        val parsed = parse(html, url(day))
        if (parsed.readings.isEmpty()) throw com.nsp.katholiki.core.Importers.ImportError("No readings were found for this day on the USCCB site.")
        f.writeText(encode(parsed).toString())
        return parsed
    }

    fun cached(context: Context, day: Day): Day_? = cache(context, "usccb-${day.compact()}.json").takeIf { it.exists() }
        ?.let { runCatching { decode(JSONObject(it.readText())) }.getOrNull() }

    fun parse(html: String, url: String): Day_ {
        val title = Regex("""<title>\s*(.*?)\s*(\|[^<]*)?</title>""", RegexOption.DOT_MATCHES_ALL).find(html)?.groupValues?.get(1)?.let(::clean) ?: ""
        val block = Regex("""<h3 class="name">(.*?)</h3>\s*<p class="address">(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
        val readings = block.findAll(html).map { m ->
            val addr = m.groupValues[2]
            val link = Regex("""href="([^"]+)"""").find(addr)?.groupValues?.get(1)?.trim() ?: ""
            Reading(clean(m.groupValues[1]), clean(addr), link)
        }.filter { it.citation.isNotEmpty() }.toList()
        return Day_(title, readings, url)
    }

    private fun clean(s: String) = s.replace(Regex("<[^>]+>"), " ").replace("&nbsp;", " ").replace("&amp;", "&").replace("&#039;", "'")
        .replace(Regex("""\s+"""), " ").trim()

    private fun encode(d: Day_) = JSONObject().put("title", d.title).put("url", d.url)
        .put("readings", JSONArray(d.readings.map { JSONObject().put("name", it.name).put("citation", it.citation).put("link", it.link) }))

    private fun decode(o: JSONObject): Day_ {
        val a = o.getJSONArray("readings")
        return Day_(o.optString("title"), (0 until a.length()).map { a.getJSONObject(it).let { r -> Reading(r.optString("name"), r.optString("citation"), r.optString("link")) } }, o.optString("url"))
    }

    // ---------------- daily reflection ----------------

    /** The reflections in the feed (about ten days), cached for six hours. */
    fun reflections(context: Context, refresh: Boolean = false): List<Reflection> {
        val f = cache(context, "reflections.xml")
        if (refresh || !f.exists() || System.currentTimeMillis() - f.lastModified() > 6L * 3_600_000) {
            runCatching { f.writeBytes(Downloads.fetch("https://catholic-daily-reflections.com/feed/") { _, _ -> }) }
                .onFailure { if (!f.exists()) throw it }
        }
        return parseFeed(f.readText())
    }

    fun parseFeed(xml: String): List<Reflection> {
        val inFmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH)
        val outFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return Regex("""<item>(.*?)</item>""", RegexOption.DOT_MATCHES_ALL).findAll(xml).map { m ->
            val it = m.groupValues[1]
            fun tag(t: String) = Regex("""<$t>(.*?)</$t>""", RegexOption.DOT_MATCHES_ALL).find(it)?.groupValues?.get(1)
                ?.replace("<![CDATA[", "")?.replace("]]>", "")?.trim() ?: ""
            val date = runCatching { outFmt.format(inFmt.parse(tag("pubDate"))!!) }.getOrDefault("")
            Reflection(clean(tag("title")), tag("link"), date, tag("content:encoded"))
        }.toList()
    }

    /** The reflection published for [day], if the feed still has it. */
    fun reflectionFor(list: List<Reflection>, day: Day): Reflection? {
        val key = "%04d-%02d-%02d".format(day.year, day.month, day.dayOfMonth)
        return list.firstOrNull { it.date == key }
    }
}
