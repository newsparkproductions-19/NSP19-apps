/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.nsp.katholiki.core.BibleText
import com.nsp.katholiki.core.Doc
import com.nsp.katholiki.core.Importers
import com.nsp.katholiki.core.ReadUnit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Books and Bibles the user adds from their own files. Each lives in its own folder in the app's
 * private storage; the original file stays untouched where it was.
 */
class Library(private val context: Context) {
    /**
     * [kind] is how it is stored: bible, commentary, doc or pdf. [shelf] is where it shows:
     * "" (library), meditation, devotional, dictionary or book. [source] says where a download came from.
     */
    data class Item(val id: String, val title: String, val kind: String, val format: String, val parts: Int, val added: Long,
                    val shelf: String = "", val source: String = "", val about: String = "") {
        val isBible get() = kind == "bible"
        val isPdf get() = kind == "pdf"
        val isCommentary get() = kind == "commentary"
        val isHtml get() = format == "HTML-SECTIONS"
    }

    private val root = File(context.filesDir, "library").apply { mkdirs() }
    private val indexFile = File(root, "index.json")

    fun items(): List<Item> = runCatching {
        val a = JSONArray(indexFile.readText())
        (0 until a.length()).map { a.getJSONObject(it).let { o ->
            Item(o.getString("id"), o.getString("title"), o.getString("kind"), o.optString("format"), o.optInt("parts"), o.optLong("added"),
                o.optString("shelf"), o.optString("source"), o.optString("about"))
        } }
    }.getOrDefault(emptyList())

    private fun saveIndex(items: List<Item>) = indexFile.writeText(JSONArray(items.map {
        JSONObject().put("id", it.id).put("title", it.title).put("kind", it.kind).put("format", it.format).put("parts", it.parts).put("added", it.added)
            .put("shelf", it.shelf).put("source", it.source).put("about", it.about)
    }).toString())

    fun folder(id: String) = File(root, id)

    fun bible(item: Item) = Bible.fromFolder("lib:${item.id}", item.title, folder(item.id))

    /** The eBible.org id a downloaded Bible came from, if any. */
    fun sourceOf(item: Item): String? = item.source.removePrefix("ebible:").takeIf { item.source.startsWith("ebible:") }
        ?: runCatching { File(folder(item.id), "source.txt").readText().trim() }.getOrNull()

    fun bySource(source: String): Item? = items().firstOrNull { it.source == source }

    fun commentary(item: Item) = Commentary("lib:${item.id}", item.title, item.about) { n -> File(folder(item.id), n).takeIf { it.isFile }?.inputStream() }

    fun setSource(id: String, source: String) = saveIndex(items().map { if (it.id == id) it.copy(source = source) else it })

    /**
     * Adds the books that ship with the app (Imitation of Christ, Spiritual Exercises, Catechism of
     * St Pius X…) to the library once. A book the reader removed is not added again unless restored.
     */
    fun installBuiltins(restore: Boolean = false) {
        val prefs = context.getSharedPreferences("katholiki", Context.MODE_PRIVATE)
        val removed = if (restore) emptySet() else prefs.getStringSet("removedBuiltins", emptySet()) ?: emptySet()
        if (restore) prefs.edit().remove("removedBuiltins").apply()
        val packs = runCatching { context.assets.list("packs")?.filter { it.startsWith("books-") && it.endsWith(".xz") } }.getOrNull() ?: return
        val have = items().map { it.source }.toSet()
        for (p in packs.sorted()) {
            val id = p.removePrefix("books-").removeSuffix(".xz")
            if ("builtin:$id" in have || id in removed) continue
            val dir = Packs.ensure(context, p.removeSuffix(".xz"))
            val meta = File(dir, "meta.txt").takeIf { it.isFile }?.readLines() ?: continue
            val sections = File(dir, "sections.txt").takeIf { it.isFile } ?: continue
            runCatching {
                add(meta.getOrElse(0) { id }, "doc", "BOOK", meta.getOrElse(1) { "book" }, "builtin:$id", meta.drop(2).joinToString("\n")) { d ->
                    sections.copyTo(File(d, "sections.txt"), overwrite = true)
                    sections.readText().count { it == '\u001e' }
                }
            }
        }
    }

    fun setShelf(id: String, shelf: String) = saveIndex(items().map { if (it.id == id) it.copy(shelf = shelf) else it })

    /** Adds a finished item whose files were written by [write] into its new folder. */
    fun add(title: String, kind: String, format: String, shelf: String, source: String, about: String, write: (File) -> Int): Item {
        val id = UUID.randomUUID().toString().substring(0, 8)
        val dir = folder(id).apply { mkdirs() }
        try {
            val parts = write(dir)
            val item = Item(id, title, kind, format, parts, System.currentTimeMillis(), shelf, source, about)
            saveIndex(items().filter { source.isEmpty() || it.source != source } + item)
            items().filter { source.isNotEmpty() && it.source == source && it.id != id }.forEach { folder(it.id).deleteRecursively() }
            return item
        } catch (e: Exception) {
            dir.deleteRecursively(); throw e
        }
    }

    /** Writes document sections (title + text) for a doc item. */
    fun writeSections(dir: File, sections: List<Pair<String, String>>) = File(dir, "sections.txt").bufferedWriter().use { w ->
        sections.forEach { (t, x) -> w.write("\u001e${t.replace('\n', ' ')}\n${x.replace('\u001e', ' ')}\n") }
    }

    fun writeBibleTo(bible: BibleText, dir: File) = writeBible(bible, dir)

    fun pdfFile(item: Item) = File(folder(item.id), "book.pdf")

    fun rename(id: String, title: String) = saveIndex(items().map { if (it.id == id) it.copy(title = title) else it })

    fun delete(id: String) {
        items().firstOrNull { it.id == id }?.source?.takeIf { it.startsWith("builtin:") }?.let { src ->
            val prefs = context.getSharedPreferences("katholiki", Context.MODE_PRIVATE)
            prefs.edit().putStringSet("removedBuiltins", (prefs.getStringSet("removedBuiltins", emptySet()) ?: emptySet()) + src.removePrefix("builtin:")).apply()
        }
        folder(id).deleteRecursively()
        saveIndex(items().filter { it.id != id })
    }

    /** Sections of an added book (not for Bibles or PDFs). */
    fun sections(item: Item): List<Doc.Section> = runCatching {
        File(folder(item.id), "sections.txt").readText().split('\u001e').filter { it.isNotEmpty() }.map {
            val nl = it.indexOf('\n')
            if (nl < 0) Doc.Section(it, "") else Doc.Section(it.substring(0, nl), it.substring(nl + 1).trimEnd('\n'))
        }
    }.getOrDefault(emptyList())

    /** What a plan can read from an item: chapters of a Bible's books, sections of a book, or PDF pages. */
    fun units(item: Item): List<ReadUnit> = when {
        item.isBible -> bible(item).books.flatMap { b ->
            b.verses.mapIndexed { i, v -> ReadUnit("lib:${item.id}:${b.code}.${b.firstChapter + i}", b.name, "${b.firstChapter + i}", maxOf(1, v)) }
        }
        item.isPdf -> (1..item.parts).map { ReadUnit("lib:${item.id}:p$it", item.title, "p. $it", 1) }
        else -> sections(item).mapIndexed { i, s -> ReadUnit("lib:${item.id}:$i", item.title, s.title, maxOf(1, s.words / 50)) }
    }

    fun displayName(uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment ?: "Book"

    /** Adds a file. Runs on a background thread; throws [Importers.ImportError] with a readable message. */
    fun import(uri: Uri): Item {
        val name = displayName(uri)
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                val n = input.read(buf); if (n < 0) break
                total += n
                if (total > MAX_BYTES) throw Importers.ImportError("This file is larger than 200 MB")
                out.write(buf, 0, n)
            }
            out.toByteArray()
        } ?: throw Importers.ImportError("Could not open the file")
        return importBytes(name, bytes)
    }

    /** Adds a book from its bytes; [title] replaces the title found in the file. */
    fun importBytes(name: String, bytes: ByteArray, title: String? = null, sourceId: String? = null): Item {
        val baseTitle = title ?: name.substringBeforeLast('.').replace('_', ' ').trim().ifEmpty { "Book" }
        val format = Importers.detect(name, bytes.copyOf(minOf(bytes.size, 8192)))
            ?: throw Importers.ImportError("KATHOLIKI can't read this kind of file. Supported: TXT, HTML, EPUB, PDF, DOCX, ODT, MOBI, USFM, OSIS and Zefania.")
        val id = UUID.randomUUID().toString().substring(0, 8)
        val dir = folder(id).apply { mkdirs() }
        try {
            val item = when (format) {
                Importers.Format.PDF -> {
                    val f = File(dir, "book.pdf").apply { writeBytes(bytes) }
                    val pages = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        try { PdfRenderer(pfd).use { it.pageCount } } catch (e: SecurityException) { throw Importers.ImportError("This PDF is password-protected") }
                    }
                    Item(id, baseTitle, "pdf", "PDF", pages, System.currentTimeMillis())
                }
                Importers.Format.USFM, Importers.Format.USFM_ZIP, Importers.Format.OSIS, Importers.Format.ZEFANIA -> {
                    val bible = when (format) {
                        Importers.Format.USFM -> BibleText(baseTitle).also { Importers.usfm(Importers.decodeText(bytes), it) }
                        Importers.Format.USFM_ZIP -> Importers.usfmZip(bytes, baseTitle)
                        Importers.Format.OSIS -> Importers.osis(Importers.decodeText(bytes), baseTitle)
                        else -> Importers.zefania(Importers.decodeText(bytes), baseTitle)
                    }
                    if (bible.books.isEmpty()) throw Importers.ImportError("No Bible books found in this file")
                    writeBible(bible, dir)
                    Item(id, title ?: bible.title, "bible", format.name, bible.books.size, System.currentTimeMillis(), "", sourceId?.let { "ebible:$it" } ?: "")
                }
                else -> {
                    val doc = when (format) {
                        Importers.Format.EPUB -> Importers.epub(bytes, baseTitle)
                        Importers.Format.DOCX -> Importers.docx(bytes, baseTitle)
                        Importers.Format.ODT -> Importers.odt(bytes, baseTitle)
                        Importers.Format.MOBI -> Importers.mobi(bytes, baseTitle)
                        Importers.Format.HTML -> Importers.decodeText(bytes).let { Doc(baseTitle, Importers.htmlSections(it, baseTitle)) }
                        else -> Doc(baseTitle, Importers.textSections(Importers.decodeText(bytes), baseTitle))
                    }
                    if (doc.sections.isEmpty()) throw Importers.ImportError("No readable text in this file")
                    File(dir, "sections.txt").bufferedWriter().use { w ->
                        doc.sections.forEach { s -> w.write("\u001e${s.title.replace('\n', ' ')}\n${s.text.replace('\u001e', ' ')}\n") }
                    }
                    Item(id, doc.title, "doc", format.name, doc.sections.size, System.currentTimeMillis())
                }
            }
            saveIndex(items() + item)
            return item
        } catch (e: Exception) {
            dir.deleteRecursively()
            throw if (e is Importers.ImportError) e else Importers.ImportError("This file could not be read (${e.javaClass.simpleName})")
        }
    }

    private fun writeBible(bible: BibleText, dir: File) {
        val rows = ArrayList<String>()
        bible.books.entries.sortedBy { Bible.order(it.key) }.forEach { (code, chapters) ->
            File(dir, "$code.txt").bufferedWriter().use { w ->
                chapters.forEach { (c, verses) -> verses.forEach { (v, t) -> w.write("$c:$v\t${t.replace('\n', ' ')}\n") } }
            }
            val first = chapters.firstKey()
            val counts = (first..chapters.lastKey()).joinToString(",") { c -> (chapters[c]?.keys?.filter { it > 0 }?.maxOrNull() ?: 0).toString() }
            rows += "$code\t$first\t$counts"
        }
        File(dir, "books.tsv").writeText(rows.joinToString("\n") + "\n")
    }

    companion object {
        const val MAX_BYTES = 200L * 1024 * 1024
        val MIME_TYPES = arrayOf("*/*")
    }
}
