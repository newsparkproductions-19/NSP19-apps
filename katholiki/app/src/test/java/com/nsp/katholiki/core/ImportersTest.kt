/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ImportersTest {
    private fun zip(vararg files: Pair<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z -> files.forEach { (n, t) -> z.putNextEntry(ZipEntry(n)); z.write(t.toByteArray()); z.closeEntry() } }
        return out.toByteArray()
    }

    @Test fun textSplitsAtHeadingsOrIntoParts() {
        val t = "Preface line\n\nChapter 1\nIn the beginning.\n\nChapter 2\nThen.\n"
        val s = Importers.textSections(t, "Book")
        assertEquals(listOf("Book", "Chapter 1", "Chapter 2"), s.map { it.title })
        val long = (1..50).joinToString("\n\n") { "word ".repeat(100) }
        assertEquals(5, Importers.textSections(long, "Book", 1000).size)
    }

    @Test fun htmlToTextAndSections() {
        val h = "<html><head><title>x</title><style>p{}</style></head><body><h1>First</h1><p>A &amp; B&#8217;s</p><h2>Second</h2><p>C<br/>D</p></body></html>"
        assertEquals("A & B’s", Importers.htmlToText("<p>A &amp; B&#8217;s</p>"))
        val s = Importers.htmlSections(h, "T")
        assertEquals(listOf("First", "Second"), s.map { it.title })
        assertEquals("C\nD", s[1].text)
    }

    @Test fun epubFollowsTheSpine() {
        val bytes = zip(
            "mimetype" to "application/epub+zip",
            "META-INF/container.xml" to """<container><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>""",
            "OEBPS/content.opf" to """<package><metadata><dc:title>Spiritual Exercises</dc:title></metadata><manifest>
                <item id="b" href="text/two.xhtml" media-type="application/xhtml+xml"/><item id="a" href="text/one.xhtml" media-type="application/xhtml+xml"/></manifest>
                <spine><itemref idref="a"/><itemref idref="b"/></spine></package>""",
            "OEBPS/text/one.xhtml" to "<html><body><h1>First Week</h1><p>Consider.</p></body></html>",
            "OEBPS/text/two.xhtml" to "<html><body><h1>Second Week</h1><p>Contemplate.</p></body></html>",
        )
        assertEquals(Importers.Format.EPUB, Importers.detect("book.epub", bytes))
        val d = Importers.epub(bytes, "x")
        assertEquals("Spiritual Exercises", d.title)
        assertEquals(listOf("First Week", "Second Week"), d.sections.map { it.title })
    }

    @Test fun docxAndOdtUseHeadings() {
        val docx = zip("word/document.xml" to """<w:document><w:body>
            <w:p><w:pPr><w:pStyle w:val="Heading1"/></w:pPr><w:r><w:t>Day 1</w:t></w:r></w:p>
            <w:p><w:r><w:t xml:space="preserve">Pray </w:t></w:r><w:r><w:t>always.</w:t></w:r></w:p>
            <w:p><w:pPr><w:pStyle w:val="Heading1"/></w:pPr><w:r><w:t>Day 2</w:t></w:r></w:p>
            <w:p><w:r><w:t>Fast &amp; pray.</w:t></w:r></w:p></w:body></w:document>""")
        val d = Importers.docx(docx, "Notes")
        assertEquals(listOf("Day 1", "Day 2"), d.sections.map { it.title })
        assertEquals("Pray always.", d.sections[0].text)
        assertEquals("Fast & pray.", d.sections[1].text)
        val odt = zip("content.xml" to """<office:document-content><office:body><office:text>
            <text:h text:outline-level="1">Part A</text:h><text:p>One<text:s/>two</text:p><text:h text:outline-level="1">Part B</text:h><text:p>Three</text:p>
            </office:text></office:body></office:document-content>""")
        assertEquals(listOf("Part A", "Part B"), Importers.odt(odt, "x").sections.map { it.title })
    }

    private fun palmCompressedLiteral(s: String): ByteArray = s.toByteArray(Charsets.ISO_8859_1) // literals 0x09–0x7F pass through

    @Test fun palmDocDecompression() {
        // "abcabcabc" = literals "abc" + back-reference (distance 3, length 6)
        val pair = (0x8000 or (3 shl 3) or (6 - 3))
        val data = "abc".toByteArray() + byteArrayOf((pair shr 8).toByte(), pair.toByte()) +
            byteArrayOf(0xC1.toByte()) + // space + 'A'
            byteArrayOf(2, 0xE9.toByte(), 0x80.toByte()) // two raw bytes
        val out = Importers.palmDocDecompress(data)
        assertEquals("abcabcabc A", String(out, 0, 11, Charsets.ISO_8859_1))
        assertEquals(13, out.size)
    }

    @Test fun mobiPalmDocBook() {
        val html = "<html><body><h1>Chapter One</h1><p>Hello</p><mbp:pagebreak/><h1>Chapter Two</h1><p>World</p></body></html>"
        val text = palmCompressedLiteral(html)
        // PDB header (78 bytes) + 2 record entries, record 0 (PalmDOC header, no MOBI header), record 1 text
        val r0 = ByteArray(16).also {
            it[1] = 2 // compression 2 (literals only here)
            it[4] = 0; it[5] = 0; it[6] = (text.size shr 8).toByte(); it[7] = text.size.toByte()
            it[9] = 1 // one text record
        }
        val headerSize = 78 + 2 * 8 + 2
        val pdb = ByteArray(headerSize)
        "BOOKMOBI".toByteArray().copyInto(pdb, 60)
        pdb[77] = 2
        fun putU32(o: Int, v: Int) { pdb[o] = (v shr 24).toByte(); pdb[o + 1] = (v shr 16).toByte(); pdb[o + 2] = (v shr 8).toByte(); pdb[o + 3] = v.toByte() }
        putU32(78, headerSize); putU32(86, headerSize + r0.size)
        val bytes = pdb + r0 + text
        assertEquals(Importers.Format.MOBI, Importers.detect("x.mobi", bytes))
        val d = Importers.mobi(bytes, "Book")
        assertEquals(listOf("Chapter One", "Chapter Two"), d.sections.map { it.title })
    }

    @Test fun bibleFormats() {
        val osis = """<osis><osisText><header><work><title>Douay-Rheims</title></work></header><div type="book" osisID="Gen"><chapter osisID="Gen.1">
            <verse osisID="Gen.1.1">In the beginning God created heaven, and earth.</verse>
            <verse sID="Gen.1.2" osisID="Gen.1.2"/>And the earth was void<note>fn</note> and empty.<verse eID="Gen.1.2"/></chapter></div></osisText></osis>"""
        val b = Importers.osis(osis, "x")
        assertEquals("Douay-Rheims", b.title)
        assertEquals("In the beginning God created heaven, and earth.", b.books.getValue("GEN").getValue(1).getValue(1))
        assertEquals("And the earth was void and empty.", b.books.getValue("GEN").getValue(1).getValue(2))
        val zef = """<XMLBIBLE biblename="Test"><BIBLEBOOK bnumber="43" bname="John"><CHAPTER cnumber="3"><VERS vnumber="16">For God so loved</VERS></CHAPTER></BIBLEBOOK>
            <BIBLEBOOK bnumber="69" bname="Tobias"><CHAPTER cnumber="1"><VERS vnumber="1">Tobias</VERS></CHAPTER></BIBLEBOOK></XMLBIBLE>"""
        val z = Importers.zefania(zef, "x")
        assertEquals("For God so loved", z.books.getValue("JHN").getValue(3).getValue(16))
        assertTrue("TOB" in z.books)
        val u = BibleText("u")
        Importers.usfm("\\id PSA\n\\c 23\n\\d A Psalm of David.\n\\q1\n\\v 1 The \\nd LORD\\nd* is my shepherd;\n\\q2 I shall not want.\n\\v 2 He maketh\\f + \\ft note\\f* me.", u)
        assertEquals("A Psalm of David.", u.books.getValue("PSA").getValue(23).getValue(0))
        assertEquals("The LORD is my shepherd; I shall not want.", u.books.getValue("PSA").getValue(23).getValue(1))
        assertEquals("He maketh me.", u.books.getValue("PSA").getValue(23).getValue(2))
    }
}
