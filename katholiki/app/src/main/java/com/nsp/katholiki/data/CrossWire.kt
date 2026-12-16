/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import android.content.Context
import com.nsp.katholiki.core.BibleText
import com.nsp.katholiki.core.Importers
import com.nsp.katholiki.core.Sword
import java.io.File
import java.util.Locale

/**
 * CrossWire's SWORD library (Bibles, commentaries, dictionaries, devotionals and books, about 430
 * modules). The list and each module are downloaded only when the reader asks for them.
 */
object CrossWire {
    private const val REPO = "https://crosswire.org/ftpmirror/pub/sword/"

    /** KJV book order used by SWORD's KJV versification. */
    val KJV_ORDER = listOf("GEN", "EXO", "LEV", "NUM", "DEU", "JOS", "JDG", "RUT", "1SA", "2SA", "1KI", "2KI", "1CH", "2CH", "EZR", "NEH", "EST",
        "JOB", "PSA", "PRO", "ECC", "SNG", "ISA", "JER", "LAM", "EZK", "DAN", "HOS", "JOL", "AMO", "OBA", "JON", "MIC", "NAM", "HAB", "ZEP",
        "HAG", "ZEC", "MAL", "MAT", "MRK", "LUK", "JHN", "ACT", "ROM", "1CO", "2CO", "GAL", "EPH", "PHP", "COL", "1TH", "2TH", "1TI", "2TI",
        "TIT", "PHM", "HEB", "JAS", "1PE", "2PE", "1JN", "2JN", "3JN", "JUD", "REV")

    fun versification(context: Context): Sword.Versification {
        val books = Bible.bundled(context).books.associateBy { it.code }
        return Sword.Versification(KJV_ORDER.map { code -> code to (books[code]?.verses ?: emptyList()) })
    }

    /** All modules in CrossWire's main repository, cached for a week. */
    fun catalog(context: Context, refresh: Boolean = false): List<Sword.Conf> {
        val cache = File(context.filesDir, "crosswire-mods.d.tar.gz")
        if (refresh || !cache.exists() || System.currentTimeMillis() - cache.lastModified() > 7L * 86_400_000) {
            cache.writeBytes(Downloads.fetch(REPO + "raw/mods.d.tar.gz") { _, _ -> })
        }
        return Sword.confsFromTarGz(cache.readBytes()).sortedWith(compareBy({ languageName(it.lang) }, { it.description.lowercase() }))
    }

    fun languageName(code: String): String {
        if (code.isEmpty()) return "Other"
        val base = code.substringBefore('-').substringBefore('_')
        val name = Locale(base).getDisplayLanguage(Locale.ENGLISH)
        return if (name.isNullOrEmpty() || name == base) code else name
    }

    /** Downloads a module and adds it to the library in the right shelf. */
    fun install(context: Context, library: Library, conf: Sword.Conf, progress: (Long, Long) -> Unit): Library.Item {
        conf.unsupportedReason?.let { throw Importers.ImportError(it) }
        val zip = Downloads.fetch("${REPO}packages/rawzip/${conf.name}.zip", 120L * 1024 * 1024, progress)
        val files = Sword.Files(Importers.unzip(zip).mapKeys { it.key.lowercase() })
        val c = files.conf() ?: conf
        val title = c.description
        val source = "crosswire:${c.name}"
        val about = listOf(c.about.take(1500), c.licence, "Module ${c.name}${if (c.version.isNotEmpty()) " " + c.version else ""} from CrossWire (crosswire.org)")
            .filter { it.isNotBlank() }.joinToString("\n\n")
        return when (c.category) {
            Sword.Category.BIBLE -> {
                val bible = BibleText(title)
                Sword.readVerses(files, c, versification(context)) { b, ch, v, raw ->
                    if (ch > 0 && v > 0) Sword.plain(raw, c.markup).takeIf { it.isNotEmpty() }?.let { bible.put(b, ch, v, it) }
                }
                if (bible.books.isEmpty()) throw Importers.ImportError("No Bible text found in this module")
                library.add(title, "bible", "SWORD", "", source, about) { dir -> library.writeBibleTo(bible, dir); bible.books.size }
            }
            Sword.Category.COMMENTARY -> {
                val byBook = LinkedHashMap<String, StringBuilder>()
                Sword.readVerses(files, c, versification(context)) { b, ch, v, raw ->
                    val t = Sword.plain(raw, c.markup, paragraphs = true)
                    if (t.isNotEmpty() && ch > 0) byBook.getOrPut(b) { StringBuilder() }.append("$ch:$v\t").append(t.replace("\n", " ")).append('\n')
                }
                if (byBook.isEmpty()) throw Importers.ImportError("No notes found in this module")
                library.add(title, "commentary", "SWORD", "", source, about) { dir ->
                    byBook.forEach { (b, sb) -> File(dir, "$b.txt").writeText(sb.toString()) }; byBook.size
                }
            }
            Sword.Category.BOOK -> {
                val parts = Sword.readGenBook(files, c).map { (path, raw) -> path.joinToString(" › ").ifEmpty { title } to Sword.plain(raw, c.markup, paragraphs = true) }
                    .filter { it.second.isNotBlank() }
                if (parts.isEmpty()) throw Importers.ImportError("No text found in this book")
                library.add(title, "doc", "SWORD", "book", source, about) { dir -> library.writeSections(dir, parts); parts.size }
            }
            else -> {
                val devotional = c.category == Sword.Category.DEVOTIONAL
                val parts = Sword.readLD(files, c).map { (k, raw) -> (if (devotional) dayTitle(k) else k) to Sword.plain(raw, c.markup, paragraphs = true) }
                    .filter { it.second.isNotBlank() }
                if (parts.isEmpty()) throw Importers.ImportError("No entries found in this module")
                library.add(title, "doc", "SWORD", if (devotional) "devotional" else "dictionary", source, about) { dir ->
                    library.writeSections(dir, parts); parts.size
                }
            }
        }
    }

    private val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

    /** "01.31" → "January 31"; other keys unchanged. */
    fun dayTitle(key: String): String {
        val m = Regex("""^(\d\d)\.(\d\d)$""").find(key.trim()) ?: return key
        val mo = m.groupValues[1].toInt(); val d = m.groupValues[2].toInt()
        return if (mo in 1..12) "${MONTHS[mo - 1]} $d" else key
    }
}
