/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import com.nsp.katholiki.core.Day
import com.nsp.katholiki.data.Escriva
import com.nsp.katholiki.data.Gutenberg
import com.nsp.katholiki.data.Library
import java.text.DateFormat

/** Books for spiritual reading: today's portion of each, the books themselves, and where to get more. */
fun spiritualBooks(m: MainActivity): List<Library.Item> = m.library.items().filter { it.shelf == "book" }

/** Every book that can have a daily portion (any book, devotional, meditation or PDF; not Bibles or commentaries). */
fun readableBooks(m: MainActivity): List<Library.Item> = m.library.items().filter { !it.isBible && !it.isCommentary && it.shelf != "dictionary" }

/** Books chosen for daily portions; by default every book on the Books shelf. */
fun portionBooks(m: MainActivity): List<Library.Item> {
    val chosen = m.settings.prefs.getStringSet("portionBooks", null)
    val all = readableBooks(m)
    return if (chosen == null) all.filter { it.shelf == "book" } else all.filter { it.id in chosen }
}

fun setPortion(m: MainActivity, item: Library.Item, on: Boolean) {
    val current = portionBooks(m).map { it.id }.toSet()
    m.settings.prefs.edit().putStringSet("portionBooks", if (on) current + item.id else current - item.id).apply()
}

fun inPortions(m: MainActivity, item: Library.Item) = portionBooks(m).any { it.id == item.id }

/** Opens the portion [i] of [item] (a page for PDFs, a section otherwise). */
fun openPortion(m: MainActivity, item: Library.Item, i: Int) = if (item.isPdf) m.push(PdfScreen(m, item, i + 1)) else m.push(SectionScreen(m, item, i))

/** One section a day from the reader's chosen daily book (default: the first book). */
fun todaysBookReading(m: MainActivity, day: Day = Day.today()): Triple<Library.Item, Int, String>? {
    val books = portionBooks(m)
    if (books.isEmpty()) return null
    val chosen = m.settings.prefs.getString("dailyBook", null)
    val item = books.firstOrNull { it.id == chosen } ?: books.firstOrNull { it.source == "builtin:imitation" } ?: books.first()
    return portion(m, item, day)?.let { Triple(item, it.first, it.second) }
}

/** The section of [item] for [day]: the book is read through one section a day, again and again. */
fun portion(m: MainActivity, item: Library.Item, day: Day): Pair<Int, String>? {
    if (item.isPdf) {
        if (item.parts <= 0) return null
        val p = (day.epochDay % item.parts).toInt().let { if (it < 0) it + item.parts else it }
        return p to "Page ${p + 1} of ${item.parts}"
    }
    val secs = m.library.sections(item)
    if (secs.isEmpty()) return null
    val i = (day.epochDay % secs.size).toInt().let { if (it < 0) it + secs.size else it }
    return i to secs[i].title
}

class BooksScreen(m: MainActivity, private var day: Day = Day.today()) : Screen(m) {
    override val title = "Books"
    override val tab = 7
    override val tip = "books"
    override val action get() = "⋮" to { menu() }
    private val busy = HashMap<String, String>()

    override fun build(): View {
        val outer = LinearLayout(m).apply { orientation = LinearLayout.VERTICAL }
        outer.addView(ui.row().apply {
            setPadding(ui.dp(8), ui.dp(4), ui.dp(8), ui.dp(4)); setBackgroundColor(ui.p.surface)
            addView(ui.button("‹", primary = false) { day -= 1; m.refresh() })
            addView(ui.text("Reading for ${formatDay(day, DateFormat.MEDIUM)} ▾", ui.textSp - 2, ui.p.accent, bold = true).apply {
                gravity = android.view.Gravity.CENTER; background = ui.dropdownBackground(); setPadding(ui.dp(8), ui.dp(10), ui.dp(8), ui.dp(10))
                setOnClickListener { DatePickerDialog(m, { _, y, mo, d -> day = Day.of(y, mo + 1, d); m.refresh() }, day.year, day.month - 1, day.dayOfMonth).show() }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.button("›", primary = false) { day += 1; m.refresh() })
        })
        val col = ui.column()
        val sec = ui.sections("books", col)
        val books = spiritualBooks(m)
        val chosen = portionBooks(m)
        val today = sec.add("Today's portions")
        if (chosen.isEmpty()) today.addView(ui.sub(if (books.isEmpty()) "The built-in books are being prepared… come back in a moment, or restore them from the ⋮ menu." else "No books chosen. Tap “Choose books for daily portions”."))
        chosen.forEach { item ->
            portion(m, item, day)?.let { (i, t) ->
                today.addView(ui.card(ui.text(item.title, ui.textSp - 2, ui.p.sub, bold = true), ui.body(t)) { openPortion(m, item, i) }
                    .apply { setOnLongClickListener { bookOptions(m, item); true } })
            }
        }
        today.addView(ui.button("Choose books for daily portions", primary = false) { choosePortions() })
        today.addView(ui.sub("Any book can have a daily portion and its own reading plan, including books you download (The Way, Escrivá, Gutenberg) or add yourself. Hold a book for options."))

        val shelf = sec.add("My books (${books.size})", open = false)
        books.forEach { item ->
            shelf.addView(ui.item(item.title, "${item.parts} sections${if (item.source.startsWith("builtin:")) " · included with the app" else ""}") { openItem(m, item) }
                .apply { setOnLongClickListener { bookOptions(m, item); true } })
        }
        shelf.addView(ui.item("+ Add a book from your phone", "EPUB, PDF, DOCX, ODT, MOBI, TXT or HTML") { addOwn() })

        val way = sec.add("The Way · St Josemaría Escrivá")
        val installed = m.library.items().associateBy { it.source }
        val wayItem = installed["escriva:12"]
        way.addView(if (wayItem != null) ui.item("The Way", "Downloaded ✓ · 999 points in 46 chapters") { openItem(m, wayItem) }
            else ui.item("The Way", busy["way"] ?: "Free from escriva.org: tap to download (copyright: St Josemaría's heirs, so it can't be built into the app)") {
                if ("way" !in busy) getTheWay()
            })
        way.addView(ui.item("Other books by St Josemaría", "Furrow, The Forge, Christ is Passing By… in 30 languages") { m.push(MeditationsScreen(m)) })

        val classics = sec.add("Classics to download (public domain)", open = false)
        Gutenberg.CLASSICS.forEach { t ->
            val have = installed["gutenberg:${t.id}"]
            classics.addView(ui.item(t.title, busy["pg${t.id}"] ?: if (have != null) "${t.author} · downloaded ✓" else "${t.author} · Project Gutenberg") {
                when {
                    have != null -> openItem(m, have)
                    "pg${t.id}" !in busy -> download(t)
                }
            })
        }
        val more = sec.add("Find more books", open = false)
        more.addView(ui.item("CrossWire library", "Dark Night of the Soul, Interior life classics, Josephus, the Fathers…") { m.push(CrossWireScreen(m)) })
        more.addView(ui.item("Saints' Books (saintsbooks.com)", "Free books and excerpts by Catholic saints · opens in your browser") { openWeb(m, "https://saintsbooks.com/") })
        more.addView(ui.item("Christian Classics Ethereal Library (ccel.org)", "Download EPUB or text, then add it here with + Add") { openWeb(m, "https://ccel.org/") })
        more.addView(ui.item("Project Gutenberg", "Thousands of public-domain books") { openWeb(m, "https://www.gutenberg.org/ebooks/subject/2081") })
        more.addView(ui.sub("Books you download in the browser can be added with “+ Add a book from your phone”."))
        outer.addView(sec.attach(ui.scroll(col)), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return outer
    }

    private fun choosePortions() {
        val all = readableBooks(m)
        if (all.isEmpty()) return ui.alert("No books yet", "Add or download a book first.").let { }
        val checked = all.map { inPortions(m, it) }.toBooleanArray()
        ui.dialog().setTitle("Daily portions").setMultiChoiceItems(all.map { it.title }.toTypedArray(), checked) { _, i, c -> checked[i] = c }
            .setPositiveButton("Save") { _, _ ->
                m.settings.prefs.edit().putStringSet("portionBooks", all.filterIndexed { i, _ -> checked[i] }.map { it.id }.toSet()).apply(); m.refresh()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun menu() {
        val opts = listOf("Today", "Choose a date…", "Restore the built-in books", "Add a book from your phone", "Download more books")
        ui.dialog().setItems(opts.toTypedArray()) { _, i ->
            when (i) {
                0 -> { day = Day.today(); m.refresh() }
                1 -> DatePickerDialog(m, { _, y, mo, d -> day = Day.of(y, mo + 1, d); m.refresh() }, day.year, day.month - 1, day.dayOfMonth).show()
                2 -> m.background({ m.library.installBuiltins(restore = true) }) { m.refresh() }
                3 -> addOwn()
                else -> m.push(DownloadsScreen(m))
            }
        }.show()
    }

    private fun getTheWay() {
        busy["way"] = "Downloading…"; m.refresh()
        m.background({ Escriva.download(m.library, Escriva.Book(12, "The Way", "base", "English")) { d, t -> m.runOnUiThread { busy["way"] = "Downloading… $d of $t"; m.refresh() } } }) { r ->
            busy.remove("way")
            r.onSuccess { m.library.setShelf(it.id, "book"); openItem(m, it.copy(shelf = "book")) }.onFailure { ui.alert("Download failed", it.message ?: "Please check your internet connection.") }
            m.refresh()
        }
    }

    private fun download(t: Gutenberg.Title) {
        val key = "pg${t.id}"
        busy[key] = "Downloading…"; m.refresh()
        var last = 0L
        m.background({
            Gutenberg.download(m.library, t) { d, total ->
                val now = System.currentTimeMillis()
                if (now - last > 400) { last = now; m.runOnUiThread { busy[key] = if (total > 0) "Downloading… ${d * 100 / total}%" else "Downloading… ${d / 1024} KB"; m.refresh() } }
            }
        }) { r ->
            busy.remove(key)
            r.onFailure { ui.alert("Download failed", it.message ?: "Please try again.") }
            m.refresh()
        }
    }

    private fun addOwn() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        m.startForResult(i) { code, data ->
            val uri = data?.data
            if (code == Activity.RESULT_OK && uri != null) {
                m.background({ m.library.import(uri).also { m.library.setShelf(it.id, "book") } }) { r ->
                    r.onSuccess { ui.alert("Added", "“${it.title}” is in your books.") }.onFailure { ui.alert("Could not add this file", it.message ?: "") }
                    m.refresh()
                }
            }
        }
    }
}
