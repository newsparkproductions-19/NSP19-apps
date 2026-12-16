/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipInputStream

class SwordTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets", "../app/src/main/assets").map(::File).firstOrNull { it.isDirectory }
    private val content = listOf("../content", "content", "../../content").map(::File).first { File(it, "bibles").isDirectory }
    private val order = listOf("GEN", "EXO", "LEV", "NUM", "DEU", "JOS", "JDG", "RUT", "1SA", "2SA", "1KI", "2KI", "1CH", "2CH", "EZR", "NEH", "EST",
        "JOB", "PSA", "PRO", "ECC", "SNG", "ISA", "JER", "LAM", "EZK", "DAN", "HOS", "JOL", "AMO", "OBA", "JON", "MIC", "NAM", "HAB", "ZEP",
        "HAG", "ZEC", "MAL", "MAT", "MRK", "LUK", "JHN", "ACT", "ROM", "1CO", "2CO", "GAL", "EPH", "PHP", "COL", "1TH", "2TH", "1TI", "2TI",
        "TIT", "PHM", "HEB", "JAS", "1PE", "2PE", "1JN", "2JN", "3JN", "JUD", "REV")

    private fun v11n(): Sword.Versification {
        val rows = File(content, "bibles/kjva/books.tsv").readLines().filter { !it.startsWith("#") && it.isNotBlank() }
            .associate { l -> l.split('\t').let { it[0] to it[2].split(',').map(String::toInt) } }
        return Sword.Versification(order.map { it to rows.getValue(it) })
    }

    private fun zip(path: String): Sword.Files? {
        val f = listOf(path, "/mnt/user-data/uploads/android/katholiki-work/" + File(path).name).map(::File).firstOrNull { it.isFile } ?: return null
        val map = HashMap<String, ByteArray>()
        ZipInputStream(f.inputStream()).use { z -> while (true) { val e = z.nextEntry ?: break; if (!e.isDirectory) map[e.name.lowercase()] = z.readBytes() } }
        return Sword.Files(map)
    }

    @Test fun kjvVersificationIndexMatchesSword() {
        val v = v11n()
        // KJV OT in SWORD: 2 headers + 39 book headings + 929 chapter headings + 23145 verses = 24115 entries
        val last = v.index(v.ot, 38, 4, 6) // Malachi 4:6
        assertEquals(24114, last)
        assertEquals(4, v.index(v.ot, 0, 1, 1)) // Genesis 1:1: module, testament, book, chapter headings come first
    }

    @Test fun catenaCommentaryReads() {
        val files = zip("Catena.zip"); assumeTrue(files != null)
        val conf = files!!.conf()!!
        assertEquals("zCom", conf.driver)
        var count = 0; var john11 = ""
        Sword.readVerses(files, conf, v11n()) { b, c, v, raw -> count++; if (b == "JHN" && c == 1 && v == 1) john11 = Sword.plain(raw, conf.markup, true) }
        assertTrue("entries: $count", count > 700)
        assertTrue(john11.isNotBlank())
    }

    @Test fun markupBecomesPlainText() {
        val osis = "<w lemma=\"strong:G2532\">And</w> <q marker=\"\" who=\"Jesus\">I <transChange type=\"added\">am</transChange> the light</q><note type=\"x-strongsMarkup\">n</note>."
        assertEquals("And I am the light.", Sword.plain(osis))
        assertEquals("Title\nLine one\nLine two", Sword.plain("<title>Title</title><p>Line one<lb/>Line two</p>", paragraphs = true))
        assertEquals("a & b", Sword.plain("a &amp; b"))
        assertEquals("red", Sword.plain("<FR>red<Fr><RF>note<Rf>", "GBF").replace("", "").replace("", ""))
    }

    @Test fun confParsing() {
        val c = Sword.parseConf("[KJV]\nDescription=King James Version\nModDrv=zText\nCompressType=ZIP\nLang=en\nDataPath=./modules/texts/ztext/kjv/\nAbout=Line\\par Two\n")!!
        assertEquals("KJV", c.name); assertEquals(Sword.Category.BIBLE, c.category); assertEquals(null, c.unsupportedReason)
        assertEquals("modules/texts/ztext/kjv", c.dataPath)
        val v = Sword.parseConf("[X]\nModDrv=zText\nVersification=Vulg\n")!!
        assertTrue(v.unsupportedReason!!.contains("Vulg"))
    }
}
