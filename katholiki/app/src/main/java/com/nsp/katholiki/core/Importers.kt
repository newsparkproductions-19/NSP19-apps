/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/** A book the user added: titled sections of plain text (paragraphs separated by newlines). */
data class Doc(val title: String, val sections: List<Section>) {
    data class Section(val title: String, val text: String) {
        val words: Int get() = text.split(Regex("\\s+")).count { it.isNotBlank() }
    }
}

/** A Bible the user added: verses by USFM book code, chapter and verse (verse 0 = a psalm title). */
class BibleText(val title: String) {
    val books = LinkedHashMap<String, java.util.TreeMap<Int, java.util.TreeMap<Int, String>>>()

    fun put(book: String, chapter: Int, verse: Int, text: String) {
        if (text.isBlank()) return
        val v = books.getOrPut(book) { java.util.TreeMap() }.getOrPut(chapter) { java.util.TreeMap() }
        v[verse] = (v[verse]?.let { "$it " } ?: "") + text.trim()
    }

    val verseCount: Int get() = books.values.sumOf { b -> b.values.sumOf { it.size } }
}

/**
 * Reads the file formats people can add as their own books and Bibles. Everything here is plain
 * Kotlin/Java with no libraries, so the app stays small; PDF pages are drawn by Android itself.
 */
object Importers {
    class ImportError(message: String) : Exception(message)

    enum class Format(val extensions: List<String>, val isBible: Boolean = false) {
        TXT(listOf("txt", "text", "md")), HTML(listOf("html", "htm", "xhtml")), EPUB(listOf("epub")),
        DOCX(listOf("docx")), ODT(listOf("odt")), MOBI(listOf("mobi", "prc", "azw", "azw3")), PDF(listOf("pdf")),
        USFM(listOf("usfm", "sfm"), true), OSIS(listOf("osis"), true), ZEFANIA(listOf("zefania"), true),
        USFM_ZIP(listOf(), true),
    }

    /** Guesses the format from the file name and its first bytes. */
    fun detect(fileName: String, head: ByteArray): Format? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val start = String(head, 0, minOf(head.size, 4096), Charsets.ISO_8859_1)
        if (head.size >= 68 && String(head, 60, 8, Charsets.ISO_8859_1).let { it == "BOOKMOBI" || it == "TEXtREAd" }) return Format.MOBI
        if (start.startsWith("%PDF")) return Format.PDF
        if (ext == "xml" || ext == "osis" || ext == "zefania") {
            if ("<osis" in start) return Format.OSIS
            if ("<XMLBIBLE" in start || "<xmlbible" in start) return Format.ZEFANIA
        }
        if (start.startsWith("PK")) {
            return when (ext) {
                "epub" -> Format.EPUB
                "docx" -> Format.DOCX
                "odt" -> Format.ODT
                else -> if ("mimetypeapplication/epub+zip" in start) Format.EPUB else if (ext == "zip") Format.USFM_ZIP else null
            }
        }
        if ("\\id " in start || "\\c 1" in start) return Format.USFM
        return Format.values().firstOrNull { ext in it.extensions }
    }

    // ---------- text and HTML ----------

    private val entity = Regex("&(#x[0-9a-fA-F]+|#\\d+|[a-zA-Z]+);")
    private val named = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ",
        "mdash" to "—", "ndash" to "–", "hellip" to "…", "lsquo" to "‘", "rsquo" to "’", "ldquo" to "“", "rdquo" to "”", "copy" to "©")

    fun unescape(s: String): String = entity.replace(s) { m ->
        val e = m.groupValues[1]
        when {
            e.startsWith("#x") -> e.substring(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
            e.startsWith("#") -> e.substring(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
            else -> named[e] ?: m.value
        }
    }

    /** HTML to plain paragraphs. */
    fun htmlToText(html: String): String {
        var s = html.replace(Regex("(?is)<(script|style|head)\\b.*?</\\1>"), " ")
        s = s.replace(Regex("(?i)<br\\s*/?>"), "\n")
        s = s.replace(Regex("(?i)</?(p|div|h[1-6]|li|tr|blockquote|section|article|mbp:pagebreak)\\b[^>]*>"), "\n")
        s = s.replace(Regex("<[^>]+>"), "")
        s = unescape(s)
        return s.lines().map { it.replace(Regex("[ \\t\\u00a0]+"), " ").trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    }

    /** Splits HTML into sections at h1–h3 headings. */
    fun htmlSections(html: String, fallbackTitle: String): List<Doc.Section> {
        val parts = Regex("(?is)<h([1-3])\\b[^>]*>(.*?)</h\\1>").findAll(html).toList()
        if (parts.isEmpty()) return listOf(Doc.Section(fallbackTitle, htmlToText(html))).filter { it.text.isNotBlank() }
        val result = ArrayList<Doc.Section>()
        val before = htmlToText(html.substring(0, parts.first().range.first))
        if (before.isNotBlank()) result.add(Doc.Section(fallbackTitle, before))
        parts.forEachIndexed { i, m ->
            val end = if (i + 1 < parts.size) parts[i + 1].range.first else html.length
            val title = htmlToText(m.groupValues[2]).replace("\n", " ").ifBlank { "Part ${i + 1}" }
            val body = htmlToText(html.substring(m.range.last + 1, end))
            result.add(Doc.Section(title, body))
        }
        return result.filter { it.text.isNotBlank() || it.title.isNotBlank() }
    }

    private val headingLine = Regex("^(chapter|part|book|section|day|week|lesson|article|psalm|canto)\\b.{0,60}$", RegexOption.IGNORE_CASE)

    /**
     * Plain text: sections start at lines such as "Chapter 3" or "Day 12"; without such lines the
     * text is cut into parts of about [wordsPerPart] words at paragraph ends.
     */
    fun textSections(text: String, fallbackTitle: String, wordsPerPart: Int = 1200): List<Doc.Section> {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').lines()
        val heads = lines.indices.filter { headingLine.matches(lines[it].trim()) }
        if (heads.size >= 2) {
            val result = ArrayList<Doc.Section>()
            val intro = lines.subList(0, heads.first()).joinToString("\n").trim()
            if (intro.isNotEmpty()) result.add(Doc.Section(fallbackTitle, intro))
            heads.forEachIndexed { i, h ->
                val end = if (i + 1 < heads.size) heads[i + 1] else lines.size
                result.add(Doc.Section(lines[h].trim(), lines.subList(h + 1, end).joinToString("\n").trim()))
            }
            return result
        }
        val paragraphs = text.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
        val result = ArrayList<Doc.Section>()
        val cur = StringBuilder()
        var words = 0
        for (p in paragraphs) {
            cur.append(p).append("\n")
            words += p.split(Regex("\\s+")).size
            if (words >= wordsPerPart) {
                result.add(Doc.Section("Part ${result.size + 1}", cur.toString().trim()))
                cur.clear(); words = 0
            }
        }
        if (cur.isNotBlank()) result.add(Doc.Section("Part ${result.size + 1}", cur.toString().trim()))
        return result
    }

    fun decodeText(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        val utf8 = String(bytes, Charsets.UTF_8)
        return if ('\uFFFD' in utf8) String(bytes, charset("windows-1252")) else utf8
    }

    // ---------- zip-based formats ----------

    fun unzip(bytes: ByteArray, limitBytes: Long = 200L * 1024 * 1024): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        var total = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.isDirectory) continue
                val data = z.readBytes()
                total += data.size
                if (total > limitBytes) throw ImportError("This file is too large once unpacked")
                out[e.name.removePrefix("/")] = data
            }
        }
        return out
    }

    private fun attr(tag: String, name: String): String? =
        Regex("""\b$name\s*=\s*["']([^"']*)["']""").find(tag)?.groupValues?.get(1)

    fun epub(bytes: ByteArray, fallbackTitle: String): Doc {
        val files = unzip(bytes)
        if (files.keys.any { it.endsWith("encryption.xml") && "Adobe" in String(files.getValue(it)) })
            throw ImportError("This EPUB is protected by DRM and can't be opened")
        val container = files["META-INF/container.xml"]?.let { String(it) } ?: throw ImportError("Not an EPUB file")
        val opfPath = attr(Regex("<rootfile\\b[^>]*>").find(container)?.value ?: "", "full-path") ?: throw ImportError("EPUB has no content list")
        val opf = files[opfPath]?.let { String(it, Charsets.UTF_8) } ?: throw ImportError("EPUB content list missing")
        val base = opfPath.substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }
        val title = Regex("(?is)<dc:title[^>]*>(.*?)</dc:title>").find(opf)?.groupValues?.get(1)?.let { htmlToText(it) }?.ifBlank { null } ?: fallbackTitle
        val manifest = Regex("<item\\b[^>]*>").findAll(opf).mapNotNull { m ->
            val id = attr(m.value, "id"); val href = attr(m.value, "href")
            if (id != null && href != null) id to href else null
        }.toMap()
        val spine = Regex("<itemref\\b[^>]*>").findAll(opf).mapNotNull { attr(it.value, "idref") }.toList()
        val sections = ArrayList<Doc.Section>()
        for (id in spine) {
            val href = manifest[id] ?: continue
            val path = normalizePath(base + java.net.URLDecoder.decode(href.substringBefore('#'), "UTF-8"))
            val html = files[path]?.let { String(it, Charsets.UTF_8) } ?: continue
            val text = htmlToText(html)
            if (text.isBlank()) continue
            val heading = Regex("(?is)<h[1-3][^>]*>(.*?)</h[1-3]>").find(html)?.groupValues?.get(1)?.let { htmlToText(it).replace("\n", " ") }
            val docTitle = Regex("(?is)<title>(.*?)</title>").find(html)?.groupValues?.get(1)?.let { htmlToText(it) }
            sections.add(Doc.Section(heading?.ifBlank { null } ?: docTitle?.ifBlank { null } ?: "Part ${sections.size + 1}", text))
        }
        if (sections.isEmpty()) throw ImportError("No readable text in this EPUB")
        return Doc(title, sections)
    }

    private fun normalizePath(p: String): String {
        val out = ArrayList<String>()
        for (part in p.split('/')) when (part) { "", "." -> {}; ".." -> if (out.isNotEmpty()) out.removeAt(out.size - 1); else -> out.add(part) }
        return out.joinToString("/")
    }

    /** Word documents: paragraphs from word/document.xml, new sections at Heading 1/2 or Title styles. */
    fun docx(bytes: ByteArray, fallbackTitle: String): Doc {
        val xml = unzip(bytes)["word/document.xml"]?.let { String(it, Charsets.UTF_8) } ?: throw ImportError("Not a Word document")
        val paragraphs = Regex("(?s)<w:p[ >].*?</w:p>").findAll(xml).map { p ->
            val style = Regex("<w:pStyle w:val=\"([^\"]+)\"").find(p.value)?.groupValues?.get(1) ?: ""
            val text = Regex("(?s)<w:t(?: [^>]*)?>(.*?)</w:t>|<w:tab/>|<w:br/>").findAll(p.value).joinToString("") {
                if (it.value.startsWith("<w:t")) unescape(it.groupValues[1]) else if (it.value == "<w:tab/>") "\t" else "\n"
            }
            style to text
        }.toList()
        return sectionsFromStyled(paragraphs.map { (st, t) -> Triple(st.matches(Regex("(?i)(heading[12]|title)")), t, st) }, fallbackTitle)
    }

    /** LibreOffice documents: text:h headings and text:p paragraphs from content.xml. */
    fun odt(bytes: ByteArray, fallbackTitle: String): Doc {
        val xml = unzip(bytes)["content.xml"]?.let { String(it, Charsets.UTF_8) } ?: throw ImportError("Not an OpenDocument text file")
        val items = Regex("(?s)<text:(h|p)\\b([^>]*)>(.*?)</text:\\1>|<text:(h|p)\\b[^>]*/>").findAll(xml).map { m ->
            val isHead = m.groupValues[1] == "h" && Regex("text:outline-level=\"([12])\"").containsMatchIn(m.groupValues[2])
            val inner = m.groupValues[3].replace("<text:tab/>", "\t").replace(Regex("<text:line-break/>"), "\n").replace(Regex("<text:s(?: [^>]*)?/>"), " ")
            Triple(isHead, unescape(inner.replace(Regex("<[^>]+>"), "")), "")
        }.toList()
        return sectionsFromStyled(items, fallbackTitle)
    }

    private fun sectionsFromStyled(items: List<Triple<Boolean, String, String>>, fallbackTitle: String): Doc {
        val sections = ArrayList<Doc.Section>()
        var title = fallbackTitle
        val buf = StringBuilder()
        fun flush() { if (buf.isNotBlank()) sections.add(Doc.Section(title, buf.toString().trim())); buf.clear() }
        for ((isHead, text, _) in items) {
            if (isHead && text.isNotBlank()) { flush(); title = text.trim() } else if (text.isNotBlank()) buf.append(text.trim()).append('\n')
        }
        flush()
        if (sections.isEmpty()) throw ImportError("No text found")
        // a very long document without headings is cut into parts
        return if (sections.size == 1 && sections[0].words > 3000) Doc(fallbackTitle, textSections(sections[0].text, fallbackTitle)) else Doc(fallbackTitle, sections)
    }

    // ---------- MOBI (unencrypted, PalmDOC compression) ----------

    private fun u16(b: ByteArray, o: Int) = ((b[o].toInt() and 0xFF) shl 8) or (b[o + 1].toInt() and 0xFF)
    private fun u32(b: ByteArray, o: Int) = (u16(b, o).toLong() shl 16) or u16(b, o + 2).toLong()

    /** PalmDOC LZ77 decompression. */
    fun palmDocDecompress(src: ByteArray): ByteArray {
        val out = java.io.ByteArrayOutputStream(src.size * 2)
        var i = 0
        val buf = ArrayList<Byte>(8192)
        fun put(b: Byte) { buf.add(b) }
        while (i < src.size) {
            val c = src[i++].toInt() and 0xFF
            when {
                c == 0 || c in 0x09..0x7F -> put(c.toByte())
                c in 0x01..0x08 -> repeat(c) { if (i < src.size) put(src[i++]) }
                c in 0x80..0xBF -> {
                    if (i >= src.size) break
                    val pair = (c shl 8) or (src[i++].toInt() and 0xFF)
                    val distance = (pair shr 3) and 0x07FF
                    val length = (pair and 0x07) + 3
                    if (distance == 0 || distance > buf.size) throw ImportError("Damaged MOBI text")
                    repeat(length) { put(buf[buf.size - distance]) }
                }
                else -> { put(' '.code.toByte()); put((c xor 0x80).toByte()) } // 0xC0..0xFF: space + char
            }
        }
        out.write(buf.toByteArray())
        return out.toByteArray()
    }

    /** Bytes at the end of a MOBI text record that are not text (extra data flags). */
    private fun trailingSize(record: ByteArray, flags: Int): Int {
        var size = 0
        var f = flags shr 1
        while (f != 0) {
            if (f and 1 != 0) {
                // backward-encoded variable-width integer
                var value = 0
                var shift = 0
                var pos = record.size - size - 1
                while (pos >= 0) {
                    val b = record[pos].toInt() and 0xFF
                    value = value or ((b and 0x7F) shl shift)
                    shift += 7
                    if (b and 0x80 != 0 || shift >= 28) break
                    pos--
                }
                size += value
            }
            f = f shr 1
        }
        if (flags and 1 != 0) {
            val pos = record.size - size - 1
            if (pos >= 0) size += (record[pos].toInt() and 0x3) + 1
        }
        return size
    }

    fun mobi(bytes: ByteArray, fallbackTitle: String): Doc {
        if (bytes.size < 78) throw ImportError("Not a MOBI file")
        val records = u16(bytes, 76)
        val offsets = (0 until records).map { u32(bytes, 78 + it * 8).toInt() } + bytes.size
        val r0 = bytes.copyOfRange(offsets[0], offsets[1])
        val compression = u16(r0, 0)
        val textRecords = u16(r0, 8)
        if (u16(r0, 12) != 0) throw ImportError("This book is protected by DRM and can't be opened")
        if (compression == 17480) throw ImportError("This MOBI uses Huffman compression, which KATHOLIKI can't read yet. Convert it to EPUB (e.g. with Calibre).")
        var encoding = "windows-1252"
        var flags = 0
        var title = fallbackTitle
        if (r0.size > 0x20 && String(r0, 16, 4, Charsets.ISO_8859_1) == "MOBI") {
            val headerLen = u32(r0, 20).toInt()
            if (u32(r0, 28).toInt() == 65001) encoding = "UTF-8"
            if (headerLen >= 0xE4 && r0.size >= 0xF4) flags = u16(r0, 0xF2)
            val tOff = u32(r0, 0x54).toInt(); val tLen = u32(r0, 0x58).toInt()
            if (tOff > 0 && tLen in 1..500 && tOff + tLen <= r0.size) title = String(r0, tOff, tLen, charset(encoding))
        }
        val text = java.io.ByteArrayOutputStream()
        for (r in 1..minOf(textRecords, records - 1)) {
            var rec = bytes.copyOfRange(offsets[r], offsets[r + 1])
            if (flags != 0) rec = rec.copyOfRange(0, maxOf(0, rec.size - trailingSize(rec, flags)))
            text.write(if (compression == 2) palmDocDecompress(rec) else rec)
        }
        val html = String(text.toByteArray(), charset(encoding))
        val parts = html.split(Regex("(?i)<mbp:pagebreak\\s*/?>")).map { htmlSections(it, title) }.flatten()
        val sections = if (parts.size <= 1) textSections(htmlToText(html), title) else parts
        if (sections.isEmpty()) throw ImportError("No readable text in this file")
        return Doc(title, sections)
    }

    // ---------- Bible formats ----------

    private val osisBooks = mapOf(
        "Gen" to "GEN", "Exod" to "EXO", "Lev" to "LEV", "Num" to "NUM", "Deut" to "DEU", "Josh" to "JOS", "Judg" to "JDG", "Ruth" to "RUT",
        "1Sam" to "1SA", "2Sam" to "2SA", "1Kgs" to "1KI", "2Kgs" to "2KI", "1Chr" to "1CH", "2Chr" to "2CH", "Ezra" to "EZR", "Neh" to "NEH",
        "Esth" to "EST", "Job" to "JOB", "Ps" to "PSA", "Prov" to "PRO", "Eccl" to "ECC", "Song" to "SNG", "Isa" to "ISA", "Jer" to "JER",
        "Lam" to "LAM", "Ezek" to "EZK", "Dan" to "DAN", "Hos" to "HOS", "Joel" to "JOL", "Amos" to "AMO", "Obad" to "OBA", "Jonah" to "JON",
        "Mic" to "MIC", "Nah" to "NAM", "Hab" to "HAB", "Zeph" to "ZEP", "Hag" to "HAG", "Zech" to "ZEC", "Mal" to "MAL",
        "Matt" to "MAT", "Mark" to "MRK", "Luke" to "LUK", "John" to "JHN", "Acts" to "ACT", "Rom" to "ROM", "1Cor" to "1CO", "2Cor" to "2CO",
        "Gal" to "GAL", "Eph" to "EPH", "Phil" to "PHP", "Col" to "COL", "1Thess" to "1TH", "2Thess" to "2TH", "1Tim" to "1TI", "2Tim" to "2TI",
        "Titus" to "TIT", "Phlm" to "PHM", "Heb" to "HEB", "Jas" to "JAS", "1Pet" to "1PE", "2Pet" to "2PE", "1John" to "1JN", "2John" to "2JN",
        "3John" to "3JN", "Jude" to "JUD", "Rev" to "REV", "Tob" to "TOB", "Jdt" to "JDT", "AddEsth" to "ESG", "EsthGr" to "ESG", "Wis" to "WIS",
        "Sir" to "SIR", "Bar" to "BAR", "PrAzar" to "S3Y", "Sus" to "SUS", "Bel" to "BEL", "1Macc" to "1MA", "2Macc" to "2MA",
        "1Esd" to "1ES", "2Esd" to "2ES", "PrMan" to "MAN", "EpJer" to "LJE",
    )

    private val protestantOrder = Canon.protestantOldTestament.map { it.code } + Canon.newTestament.map { it.code }

    fun osis(xml: String, fallbackTitle: String): BibleText {
        val title = Regex("(?is)<title[^>]*>(.*?)</title>").find(xml)?.groupValues?.get(1)?.let { htmlToText(it) }?.ifBlank { null } ?: fallbackTitle
        val bible = BibleText(title)
        // remove notes, then walk verse starts (containers or milestones)
        val body = xml.replace(Regex("(?s)<note\\b.*?</note>"), "")
        val verse = Regex("<verse\\b[^>]*>|</verse>")
        var current: Triple<String, Int, Int>? = null
        var last = 0
        fun emit(end: Int) {
            val c = current ?: return
            bible.put(c.first, c.second, c.third, htmlToText(body.substring(last, end)).replace('\n', ' '))
        }
        for (m in verse.findAll(body)) {
            val tag = m.value
            if (tag.startsWith("</") || attr(tag, "eID") != null) { emit(m.range.first); current = null; last = m.range.last + 1; continue }
            emit(m.range.first)
            val id = (attr(tag, "osisID") ?: attr(tag, "sID") ?: continue).split(' ').first()
            val p = id.split('.')
            if (p.size < 3) { current = null; continue }
            val code = osisBooks[p[0]] ?: Canon.find(p[0])?.code
            current = if (code == null) null else Triple(code, p[1].toIntOrNull() ?: 1, p[2].toIntOrNull() ?: 1)
            last = m.range.last + 1
            if (tag.endsWith("/>") && attr(tag, "sID") == null) { emit(last); current = null }
        }
        if (bible.verseCount == 0) throw ImportError("No verses found in this OSIS file")
        return bible
    }

    fun zefania(xml: String, fallbackTitle: String): BibleText {
        val title = Regex("(?is)<title>(.*?)</title>").find(xml)?.groupValues?.get(1)?.let { htmlToText(it) }?.ifBlank { null }
            ?: attr(Regex("<XMLBIBLE\\b[^>]*>", RegexOption.IGNORE_CASE).find(xml)?.value ?: "", "biblename") ?: fallbackTitle
        val bible = BibleText(title)
        val zefExtra = mapOf(67 to "JDT", 68 to "WIS", 69 to "TOB", 70 to "SIR", 71 to "BAR", 72 to "1MA", 73 to "2MA")
        for (b in Regex("(?is)<BIBLEBOOK\\b([^>]*)>(.*?)</BIBLEBOOK>").findAll(xml)) {
            val n = attr(b.groupValues[1], "bnumber")?.toIntOrNull()
            val name = attr(b.groupValues[1], "bname")
            val code = (if (n != null && n in 1..66) protestantOrder[n - 1] else zefExtra[n]) ?: name?.let { Canon.find(it)?.code } ?: continue
            for (c in Regex("(?is)<CHAPTER\\b([^>]*)>(.*?)</CHAPTER>").findAll(b.groupValues[2])) {
                val ch = attr(c.groupValues[1], "cnumber")?.toIntOrNull() ?: continue
                for (v in Regex("(?is)<VERS\\b([^>]*)>(.*?)</VERS>").findAll(c.groupValues[2])) {
                    val vn = attr(v.groupValues[1], "vnumber")?.toIntOrNull() ?: continue
                    bible.put(code, ch, vn, htmlToText(v.groupValues[2].replace(Regex("(?is)<NOTE\\b.*?</NOTE>"), "")).replace('\n', ' '))
                }
            }
        }
        if (bible.verseCount == 0) throw ImportError("No verses found in this Zefania file")
        return bible
    }

    private fun usfmInline(s: String): String {
        var t = s.replace(Regex("""\\f .*?\\f\*"""), "").replace(Regex("""\\x .*?\\x\*"""), "")
        t = t.replace(Regex("""\\\+?w ([^|\\]*)\|[^\\]*\\\+?w\*"""), "$1")
        t = t.replace(Regex("""\\\+?[a-z]+\d*\*?"""), "")
        return t.replace(Regex("\\s+"), " ").trim()
    }

    /** Adds one USFM book to [bible]. */
    fun usfm(text: String, bible: BibleText) {
        val code = Regex("""\\id\s+(\w+)""").find(text)?.groupValues?.get(1)?.uppercase() ?: throw ImportError("USFM file has no \\id line")
        var c = 0
        var v = -1
        for (tok in text.split(Regex("""(?=\\(?:c|v|d|p|q\d?|m|b|s\d?|mt\d?|h|toc\d|id)\b)"""))) {
            val t = tok.trim()
            Regex("""^\\c\s+(\d+)""").find(t)?.let { c = it.groupValues[1].toInt(); v = -1; return@let } ?: run {
                val vm = Regex("""^\\v\s+(\d+)\S*\s?(.*)""", RegexOption.DOT_MATCHES_ALL).find(t)
                when {
                    vm != null && c > 0 -> { v = vm.groupValues[1].toInt(); bible.put(code, c, v, usfmInline(vm.groupValues[2])) }
                    t.startsWith("\\d ") && c > 0 -> { bible.put(code, c, 0, usfmInline(t.substring(3))); v = -1 }
                    Regex("""^\\(p|q\d?|m|b)\b""").containsMatchIn(t) && c > 0 && v > 0 ->
                        usfmInline(t.replaceFirst(Regex("""^\\\w+\s?"""), "")).takeIf { it.isNotEmpty() }?.let { bible.put(code, c, v, it) }
                }
            }
        }
    }

    fun usfmZip(bytes: ByteArray, fallbackTitle: String): BibleText {
        val bible = BibleText(fallbackTitle)
        unzip(bytes).filterKeys { it.lowercase().let { n -> n.endsWith(".usfm") || n.endsWith(".sfm") } }.toSortedMap()
            .forEach { (_, data) -> runCatching { usfm(decodeText(data), bible) } }
        if (bible.verseCount == 0) throw ImportError("No USFM books found in this zip")
        return bible
    }
}
