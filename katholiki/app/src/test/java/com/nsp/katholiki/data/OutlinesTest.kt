/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OutlinesTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets", "../app/src/main/assets").map(::File).first { it.isDirectory }
    private val content = listOf("../content", "content", "../../content").map(::File).first { File(it, "bibles").isDirectory }
    private val outlines = Outlines.parse(File(assets, "outlines/bsb.tsv").readText())
    private val kjvBooks = File(content, "bibles/kjva/books.tsv").readLines().filter { !it.startsWith("#") && it.isNotBlank() }
        .associate { l -> l.split('\t').let { it[0] to (it[1].toInt() to it[2].split(',').map(String::toInt)) } }

    @Test fun every66BookHasAnOutline() {
        val protestant66 = kjvBooks.keys.filter { it !in setOf("TOB", "JDT", "ESG", "WIS", "SIR", "BAR", "1MA", "2MA", "1ES", "2ES", "MAN", "S3Y", "SUS", "BEL") }
        assertEquals(66, protestant66.size)
        protestant66.forEach { assertTrue("no outline for $it", outlines.book(it).isNotEmpty()) }
    }

    @Test fun outlineStartsPointAtRealVerses() {
        var bad = 0
        kjvBooks.forEach { (code, info) ->
            outlines.book(code).forEach { e ->
                val count = info.second.getOrElse(e.startChapter - info.first) { 0 }
                if (e.startVerse !in 1..count) bad++
            }
        }
        assertTrue("$bad outline entries point outside the KJV", bad <= 3)
    }

    @Test fun genesisHeadingsAndPath() {
        val h = outlines.headings("GEN", 1, 2)
        assertEquals(listOf("God and the World", "The Creation of the Heavens and the Earth"), h[1]!!.sortedBy { it.level }.map { it.title })
        val path = outlines.path("GEN", 22, 5).map { it.title }
        assertTrue(path.contains("The Binding of Isaac"))
        assertEquals("God and the Nation of Israel", path.first())
    }

    @Test fun csvParsingHandlesQuotes() {
        val rows = Downloads.csvRows("\"a\",\"b\"\n\"x, y\",\"say \"\"hi\"\"\"\n")
        assertEquals(listOf("x, y", "say \"hi\""), rows[1])
        val cat = Downloads.parseCatalog("\"translationId\",\"languageName\",\"languageNameInEnglish\",\"title\",\"shortTitle\",\"downloadable\",\"Redistributable\",\"OTbooks\",\"NTbooks\",\"DCbooks\",\"license\",\"Copyright\"\n" +
            "\"swhulb\",\"Kiswahili\",\"Swahili\",\"Biblia\",\"Swahili ULB\",\"True\",\"True\",\"39\",\"27\",\"0\",\"CC BY-SA\",\"©\"\n" +
            "\"secret\",\"X\",\"X\",\"t\",\"t\",\"False\",\"True\",\"39\",\"27\",\"0\",\"\",\"\"\n")
        assertEquals(1, cat.size)
        assertEquals("Old and New Testaments", cat[0].books)
    }

    @Test fun featuredHasTwelveLanguages() {
        assertEquals(12, Downloads.FEATURED.size)
        assertEquals(12, Downloads.FEATURED.map { it.languageEnglish }.toSet().size)
    }
}
