/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import com.nsp.katholiki.core.Liturgy
import com.nsp.katholiki.core.Ref
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the bundled content: every verse the app quotes exists in the bundled Bible. */
class ContentTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets", "../app/src/main/assets").map(::File).first { it.isDirectory }
    private val content = listOf("../content", "content", "../../content").map(::File).first { File(it, "bibles").isDirectory }

    private fun verseExists(r: Ref): Boolean {
        val f = File(content, "bibles/kjva/${r.book}.txt")
        if (!f.exists()) return false
        val keys = f.readLines().map { it.substringBefore('\t') }.toSet()
        return if (r.verseFrom == 0) keys.any { it.startsWith("${r.chapter}:") } else (r.verseFrom..r.verseTo).all { "${r.chapter}:$it" in keys }
    }

    @Test fun dailyVersesExist() {
        val bad = Verses.references.filter { val r = Ref.parse(it); r == null || !verseExists(r) }
        assertEquals(emptyList<String>(), bad)
        assertTrue(Verses.references.size >= 200)
    }

    @Test fun rosaryScriptureExists() {
        val refs = Prayers.mysteries.values.flatten().map { it.reference }
        assertEquals(emptyList<String>(), refs.filter { val r = Ref.parse(it); r == null || !verseExists(r) })
    }

    @Test fun rosaryHasFiftyThreeHailMarys() {
        Liturgy.Mysteries.values().forEach { set ->
            val steps = Prayers.rosary(set)
            assertEquals(53, steps.count { it.text == Prayers.HAIL_MARY })
            assertEquals(6, steps.count { it.text == Prayers.OUR_FATHER })
            assertTrue(steps.all { it.bead in -1 until Prayers.BEADS })
            // beads only move forward
            val beads = steps.map { it.bead }.filter { it >= 0 }
            assertEquals(beads, beads.sorted())
        }
    }

    @Test fun everyBookInTheBibleListHasAFile() {
        val rows = File(content, "bibles/kjva/books.tsv").readLines().filter { !it.startsWith("#") && it.isNotBlank() }
        assertEquals(80, rows.size)
        rows.forEach { assertTrue(File(content, "bibles/kjva/${it.substringBefore('\t')}.txt").exists()) }
    }
}
