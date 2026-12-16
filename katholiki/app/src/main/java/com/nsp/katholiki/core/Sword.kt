/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.Inflater

/**
 * Reads SWORD modules (the format used by CrossWire, AndBible, Xiphos…) so readers can download
 * Bibles, commentaries, dictionaries, devotionals and books and read them in KATHOLIKI.
 *
 * Supported drivers: zText, zText4, RawText, RawText4 (Bibles); zCom, zCom4, RawCom, RawCom4
 * (commentaries); zLD, RawLD, RawLD4 (dictionaries and daily devotionals); RawGenBook (books).
 * Verse-keyed modules must use the KJV versification; ciphered and LZSS-compressed modules are not
 * read.
 */
object Sword {
    /** A module's .conf file. */
    class Conf(val name: String, val values: Map<String, String>, val about: String) {
        operator fun get(key: String) = values[key] ?: ""
        val driver get() = this["ModDrv"]
        val description get() = this["Description"].ifEmpty { name }
        val lang get() = this["Lang"]
        val versification get() = this["Versification"].ifEmpty { "KJV" }
        val licence get() = this["DistributionLicense"]
        val dataPath get() = this["DataPath"].removePrefix("./").trimEnd('/').lowercase()
        val markup get() = this["SourceType"]
        val compress get() = this["CompressType"]
        val ciphered get() = values.containsKey("CipherKey")
        val installSize get() = this["InstallSize"].toLongOrNull() ?: 0L
        val version get() = this["Version"]

        val category: Category get() {
            val c = this["Category"]
            return when {
                c.contains("Devotional", true) -> Category.DEVOTIONAL
                c.contains("Glossar", true) -> Category.GLOSSARY
                c.contains("Cults", true) -> Category.QUESTIONABLE
                c.contains("Essay", true) || c.contains("Generic", true) -> Category.BOOK
                driver.contains("Text") -> Category.BIBLE
                driver.contains("Com") -> Category.COMMENTARY
                driver.contains("LD") -> Category.DICTIONARY
                driver.contains("GenBook") -> Category.BOOK
                else -> Category.OTHER
            }
        }

        /** Why KATHOLIKI can't read this module, or null if it can. */
        val unsupportedReason: String? get() = when {
            ciphered -> "Locked: needs an unlock key from the publisher"
            driver !in DRIVERS -> "Format $driver is not supported yet"
            compress.isNotEmpty() && compress != "ZIP" -> "$compress compression is not supported yet"
            (category == Category.BIBLE || category == Category.COMMENTARY || driver.contains("Text") || driver.contains("Com")) &&
                versification != "KJV" -> "$versification verse numbering is not supported yet"
            else -> null
        }
    }

    enum class Category(val title: String) {
        BIBLE("Bibles"), COMMENTARY("Commentaries"), DICTIONARY("Dictionaries and lexicons"), DEVOTIONAL("Daily devotionals"),
        BOOK("Books"), GLOSSARY("Glossaries"), QUESTIONABLE("Questionable material"), OTHER("Other")
    }

    val DRIVERS = setOf("zText", "zText4", "RawText", "RawText4", "zCom", "zCom4", "RawCom", "RawCom4", "zLD", "RawLD", "RawLD4", "RawGenBook")

    fun parseConf(text: String): Conf? {
        val name = Regex("""^\s*\[([^\]]+)\]""", RegexOption.MULTILINE).find(text)?.groupValues?.get(1)?.trim() ?: return null
        val values = LinkedHashMap<String, String>()
        var about = ""
        val lines = text.replace("\r", "").lines()
        var i = 0
        while (i < lines.size) {
            var line = lines[i]
            // continuation lines end with a backslash
            while (line.endsWith("\\") && i + 1 < lines.size) { i++; line = line.dropLast(1) + "\n" + lines[i] }
            val eq = line.indexOf('=')
            if (eq > 0 && !line.startsWith("#")) {
                val k = line.substring(0, eq).trim(); val v = line.substring(eq + 1).trim()
                if (k == "About") about = v.replace(Regex("""\\(par|pard|qc|u\d+\?)"""), "\n").replace(Regex("""\n{3,}"""), "\n\n").trim()
                else if (k !in values) values[k] = v
            }
            i++
        }
        return Conf(name, values, about)
    }

    /** The .conf files inside CrossWire's mods.d.tar.gz. */
    fun confsFromTarGz(bytes: ByteArray): List<Conf> {
        val tar = GZIPInputStream(ByteArrayInputStream(bytes)).readBytes()
        val out = ArrayList<Conf>()
        var o = 0
        while (o + 512 <= tar.size) {
            val name = String(tar, o, 100, Charsets.ISO_8859_1).substringBefore('\u0000')
            if (name.isEmpty()) break
            val size = String(tar, o + 124, 12, Charsets.ISO_8859_1).replace("\u0000", "").trim().toLongOrNull(8)?.toInt() ?: 0
            o += 512
            if (name.endsWith(".conf") && o + size <= tar.size) parseConf(String(tar, o, size, Charsets.UTF_8))?.let(out::add)
            o += (size + 511) / 512 * 512
        }
        return out
    }

    // ---------------- reading ----------------

    /** Module files by lower-case path inside the zip, e.g. "modules/texts/ztext/kjv/nt.bzz". */
    class Files(private val map: Map<String, ByteArray>) {
        fun find(path: String): ByteArray? = map[path.lowercase()]
        fun conf(): Conf? = map.entries.firstOrNull { it.key.startsWith("mods.d/") && it.key.endsWith(".conf") }?.let { parseConf(String(it.value, Charsets.UTF_8)) }
        fun inDir(dir: String): Map<String, ByteArray> = map.filterKeys { it.startsWith("$dir/") }.mapKeys { it.key.removePrefix("$dir/") }
    }

    /** KJV book codes and verse counts per chapter, in SWORD order (39 OT, then 27 NT). */
    class Versification(val books: List<Pair<String, List<Int>>>) {
        val ot get() = books.take(39)
        val nt get() = books.drop(39)

        /** Index of (book, chapter, verse) inside its testament; verse 0 = chapter heading, chapter 0 = book heading. */
        fun index(testament: List<Pair<String, List<Int>>>, book: Int, chapter: Int, verse: Int): Int {
            var i = 2
            for (b in 0 until book) i += 1 + testament[b].second.sumOf { it + 1 }
            if (chapter == 0) return i
            i += 1
            for (c in 0 until chapter - 1) i += 1 + testament[book].second[c]
            return i + verse
        }
    }

    /** Reads verse-keyed entries (Bible text or commentary) and calls [each] for every non-empty one. */
    fun readVerses(files: Files, conf: Conf, v11n: Versification, each: (book: String, chapter: Int, verse: Int, raw: String) -> Unit) {
        val dir = conf.dataPath
        val compressed = conf.driver.startsWith("z")
        val wide = conf.driver.endsWith("4")
        val all = files.inDir(dir)
        for ((tName, testament) in listOf("ot" to v11n.ot, "nt" to v11n.nt)) {
            val entry: (Int) -> String?
            if (compressed) {
                // nt.bzv / nt.czv / nt.vzv: the letter is the block size (book, chapter, verse); use the set that has data
                val idxEntry = all.entries.filter { it.key.length == tName.length + 4 && it.key.startsWith("$tName.") && it.key.endsWith("zv") && it.value.isNotEmpty() }
                    .maxByOrNull { it.value.size } ?: continue
                val letter = idxEntry.key[tName.length + 1]
                val idx = idxEntry.value
                val blocks = all["$tName.${letter}zs"]?.takeIf { it.isNotEmpty() } ?: continue
                val data = all["$tName.${letter}zz"]?.takeIf { it.isNotEmpty() } ?: continue
                val cache = HashMap<Int, ByteArray>()
                val rec = if (wide) 12 else 10
                entry = { i ->
                    if ((i + 1) * rec > idx.size) null else {
                        val block = u32(idx, i * rec).toInt(); val off = u32(idx, i * rec + 4).toInt()
                        val size = if (wide) u32(idx, i * rec + 8).toInt() else u16(idx, i * rec + 8)
                        if (size == 0 || (block + 1) * 12 > blocks.size) null else {
                            val b = cache.getOrPut(block) {
                                if (cache.size > 4) cache.clear()
                                inflate(data, u32(blocks, block * 12).toInt(), u32(blocks, block * 12 + 4).toInt())
                            }
                            if (off + size <= b.size) String(b, off, size, Charsets.UTF_8) else null
                        }
                    }
                }
            } else {
                val idx = all["$tName.vss"] ?: continue
                val data = all[tName] ?: continue
                val rec = if (wide) 8 else 6
                entry = { i ->
                    if ((i + 1) * rec > idx.size) null else {
                        val off = u32(idx, i * rec).toInt(); val size = if (wide) u32(idx, i * rec + 4).toInt() else u16(idx, i * rec + 4)
                        if (size == 0 || off + size > data.size) null else String(data, off, size, Charsets.UTF_8)
                    }
                }
            }
            testament.forEachIndexed { b, (code, counts) ->
                entry(v11n.index(testament, b, 0, 0))?.let { if (it.isNotBlank()) each(code, 0, 0, it) }
                counts.forEachIndexed { ci, n ->
                    for (v in 0..n) entry(v11n.index(testament, b, ci + 1, v))?.let { if (it.isNotBlank()) each(code, ci + 1, v, it) }
                }
            }
        }
    }

    /** Dictionary or devotional entries as (key, raw text), in file order. */
    fun readLD(files: Files, conf: Conf): List<Pair<String, String>> {
        val base = conf.dataPath
        val idx = files.find("$base.idx") ?: return emptyList()
        val dat = files.find("$base.dat") ?: return emptyList()
        val out = ArrayList<Pair<String, String>>()
        val keyEnd: (ByteArray, Int, Int) -> Int = { b, from, to -> var p = from; while (p < to && b[p] != '\n'.code.toByte()) p++; p }
        if (conf.driver == "zLD") {
            val zdx = files.find("$base.zdx") ?: return emptyList(); val zdt = files.find("$base.zdt") ?: return emptyList()
            val cache = HashMap<Int, ByteArray>()
            var i = 0
            while ((i + 1) * 8 <= idx.size) {
                val off = u32(idx, i * 8).toInt(); val size = u32(idx, i * 8 + 4).toInt(); i++
                if (size < 9 || off + size > dat.size) continue
                val e = keyEnd(dat, off, off + size)
                val key = String(dat, off, e - off, Charsets.UTF_8).trimEnd('\r')
                if (e + 9 > off + size) continue
                val block = u32(dat, e + 1).toInt(); val n = u32(dat, e + 5).toInt()
                if ((block + 1) * 8 > zdx.size) continue
                val b = cache.getOrPut(block) { if (cache.size > 4) cache.clear(); inflate(zdt, u32(zdx, block * 8).toInt(), u32(zdx, block * 8 + 4).toInt()) }
                if (b.size < 4 || 4 + (n + 1) * 8 > b.size) continue
                val eo = u32(b, 4 + n * 8).toInt(); val es = u32(b, 8 + n * 8).toInt()
                if (eo + es <= b.size) out += key to String(b, eo, es, Charsets.UTF_8).trimEnd('\u0000')
            }
        } else {
            val rec = if (conf.driver == "RawLD4") 8 else 6
            var i = 0
            while ((i + 1) * rec <= idx.size) {
                val off = u32(idx, i * rec).toInt(); val size = if (rec == 8) u32(idx, i * rec + 4).toInt() else u16(idx, i * rec + 4); i++
                if (size == 0 || off + size > dat.size) continue
                val e = keyEnd(dat, off, off + size)
                val key = String(dat, off, e - off, Charsets.UTF_8).trimEnd('\r')
                val text = if (e + 1 < off + size) String(dat, e + 1, off + size - e - 1, Charsets.UTF_8) else ""
                if (key.isNotEmpty()) out += key to text
            }
        }
        // "@LINK key" entries point to another entry
        val byKey = out.associate { it.first to it.second }
        return out.map { (k, t) -> if (t.startsWith("@LINK")) k to (byKey[t.removePrefix("@LINK").trim()] ?: "") else k to t }.filter { it.second.isNotBlank() }
    }

    /** A general book as (title path, raw text) in reading order. */
    fun readGenBook(files: Files, conf: Conf): List<Pair<List<String>, String>> {
        val base = conf.dataPath
        val idx = files.find("$base.idx") ?: return emptyList()
        val dat = files.find("$base.dat") ?: return emptyList()
        val bdt = files.find("$base.bdt") ?: return emptyList()
        val out = ArrayList<Pair<List<String>, String>>()
        val seen = HashSet<Int>()
        fun node(at: Int, path: List<String>) {
            var p = at
            while (p >= 0 && p + 4 <= idx.size && seen.add(p)) {
                val off = u32(idx, p).toInt()
                if (off + 12 > dat.size) return
                val next = i32(dat, off + 4); val first = i32(dat, off + 8)
                var e = off + 12
                while (e < dat.size && dat[e] != 0.toByte()) e++
                val name = String(dat, off + 12, e - off - 12, Charsets.UTF_8)
                val here = if (name.isEmpty()) path else path + name
                val us = if (e + 3 <= dat.size) u16(dat, e + 1) else 0
                if (us >= 8 && e + 3 + 8 <= dat.size) {
                    val start = u32(dat, e + 3).toInt(); val size = u32(dat, e + 7).toInt()
                    if (size > 0 && start + size <= bdt.size) out += here to String(bdt, start, size, Charsets.UTF_8)
                }
                if (first >= 0) node(first, here)
                p = next
            }
        }
        node(0, emptyList())
        return out
    }

    // ---------------- markup ----------------

    /**
     * Turns OSIS, ThML, GBF or TEI markup into plain text. Words of Jesus become U+E000…U+E001 and
     * added words U+E002…U+E003 (as in KATHOLIKI's own Bible files); notes are dropped. With
     * [paragraphs] block elements become line breaks; otherwise the text is one line (a verse).
     */
    fun plain(raw: String, markup: String = "OSIS", paragraphs: Boolean = false): String {
        var s = raw
        s = s.replace(Regex("""<note\b[^>]*/>"""), "")
        repeat(2) { s = s.replace(Regex("""<note\b[^>]*>(?:(?!<note\b).)*?</note>""", RegexOption.DOT_MATCHES_ALL), "") }
        s = s.replace(Regex("""<rdg\b[^>]*>.*?</rdg>""", RegexOption.DOT_MATCHES_ALL), "")
        if (markup.equals("GBF", true)) {
            s = s.replace(Regex("""<RF>.*?<Rf>""", RegexOption.DOT_MATCHES_ALL), "")
                .replace("<FR>", "\uE000").replace("<Fr>", "\uE001").replace("<FI>", "\uE002").replace("<Fi>", "\uE003")
                .replace(Regex("""<CM>|<CL>"""), if (paragraphs) "\n" else " ")
        }
        // words of Jesus
        s = s.replace(Regex("""<q\b[^>]*who="Jesus"[^>]*?/>""")) { if (it.value.contains("eID")) "\uE001" else "\uE000" }
            .replace(Regex("""<q\b[^>]*who="Jesus"[^>]*>"""), "\uE000")
        s = closeJesusQuotes(s)
        s = s.replace(Regex("""<transChange\b[^>]*type="added"[^>]*>"""), "\uE002").replace(Regex("""</transChange>"""), "\uE003")
        s = s.replace(Regex("""<title\b[^>]*>"""), if (paragraphs) "\n" else "").replace("</title>", if (paragraphs) "\n" else " ")
        val br = if (paragraphs) "\n" else " "
        s = s.replace(Regex("""<(lb|br)\b[^>]*/?>""", RegexOption.IGNORE_CASE), br)
            .replace(Regex("""</?(p|div|l|lg|item|list|sense|entryFree|h\d)\b[^>]*>""", RegexOption.IGNORE_CASE), br)
            .replace(Regex("""<milestone\b[^>]*type="x-p"[^>]*/>"""), br)
        s = s.replace(Regex("""<[^>]+>"""), "")
        s = unescape(s)
        s = if (paragraphs) s.replace(Regex("""[ \t\u00A0]+"""), " ").replace(Regex(""" *\n *"""), "\n").replace(Regex("""\n{2,}"""), "\n").trim()
        else s.replace(Regex("""\s+"""), " ").trim()
        // remove empty or unbalanced marker pairs
        if (s.count { it == '\uE000' } != s.count { it == '\uE001' }) s = s.replace("\uE000", "").replace("\uE001", "")
        if (s.count { it == '\uE002' } != s.count { it == '\uE003' }) s = s.replace("\uE002", "").replace("\uE003", "")
        return s
    }

    /** "</q>" closes a words-of-Jesus quote only when one is open (other quotes are dropped). */
    private fun closeJesusQuotes(s: String): String {
        val sb = StringBuilder(); var open = 0; var i = 0
        val starts = Regex("""<q\b[^>]*>""")
        while (i < s.length) {
            if (s[i] == '\uE000') { open++; sb.append(s[i]); i++; continue }
            if (s.startsWith("</q>", i)) { if (open > 0) { sb.append('\uE001'); open-- }; i += 4; continue }
            val m = starts.matchAt(s, i)
            if (m != null) { i += m.value.length; continue }
            sb.append(s[i]); i++
        }
        return sb.toString()
    }

    private fun unescape(s: String): String = Regex("""&(#x?[0-9a-fA-F]+|[a-zA-Z]+);""").replace(s) { m ->
        val e = m.groupValues[1]
        when {
            e.startsWith("#x") || e.startsWith("#X") -> e.substring(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
            e.startsWith("#") -> e.substring(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
            else -> when (e) { "amp" -> "&"; "lt" -> "<"; "gt" -> ">"; "quot" -> "\""; "apos" -> "'"; "nbsp" -> " "; "mdash" -> "—"; "ndash" -> "–"; else -> m.value }
        }
    }

    // ---------------- bytes ----------------

    private fun u32(b: ByteArray, o: Int): Long = (b[o].toLong() and 0xFF) or ((b[o + 1].toLong() and 0xFF) shl 8) or
        ((b[o + 2].toLong() and 0xFF) shl 16) or ((b[o + 3].toLong() and 0xFF) shl 24)
    private fun i32(b: ByteArray, o: Int): Int = u32(b, o).toInt()
    private fun u16(b: ByteArray, o: Int): Int = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)

    /** zlib block; trailing padding after the stream is ignored (some modules have it). */
    fun inflate(b: ByteArray, off: Int, len: Int): ByteArray {
        if (off < 0 || len <= 0 || off + len > b.size) return ByteArray(0)
        val inf = Inflater()
        inf.setInput(b, off, len)
        val out = ByteArrayOutputStream(len * 4)
        val buf = ByteArray(64 * 1024)
        try {
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n == 0 && (inf.needsInput() || inf.needsDictionary())) break
                out.write(buf, 0, n)
            }
        } catch (e: java.util.zip.DataFormatException) { /* keep what was read */ } finally { inf.end() }
        return out.toByteArray()
    }
}
