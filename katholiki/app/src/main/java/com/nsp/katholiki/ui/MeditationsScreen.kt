/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.app.Activity
import android.content.Intent
import android.view.View
import com.nsp.katholiki.core.Day
import com.nsp.katholiki.data.Escriva
import com.nsp.katholiki.data.Library

/**
 * Meditations: the works of St Josemaría Escrivá (from escriva.org, by language), a meditation
 * for each day from the books you have, and your own meditation books.
 */
class MeditationsScreen(m: MainActivity) : Screen(m) {
    override val title = "Meditations"
    override val tab = 6
    override val tip = "meditations"
    override val action get() = "+ Add" to { addOwn() }

    override fun build(): View {
        val col = ui.column()
        val mine = m.library.items().filter { it.shelf == "meditation" || it.shelf == "devotional" }
        todaysMeditation(m, mine)?.let { (item, i, title) ->
            col.addView(ui.card(ui.heading("Meditation for today"), ui.body(title), ui.sub(item.title)) { m.push(SectionScreen(m, item, i)) })
        }
        val sec = ui.sections("meditations", col)
        val have = sec.add("My meditations (${mine.size})")
        if (mine.isEmpty()) have.addView(ui.sub("Download a book below, or add your own file with + Add."))
        mine.forEach { item ->
            have.addView(ui.card(ui.text(item.title, ui.textSp, ui.p.text, bold = true), ui.sub("${item.parts} sections${if (item.source.startsWith("escriva:")) " · escriva.org" else ""}")) {
                openItem(m, item)
            }.apply { setOnLongClickListener { bookOptions(m, item); true } })
        }

        val esc = sec.add("St Josemaría Escrivá")
        val sites = cachedSites
        val books = cachedBooks[siteId]
        if (sites == null) {
            esc.addView(ui.body(status.ifEmpty { "Loading books from escriva.org…" }))
            if (status.isEmpty()) load()
            else esc.addView(ui.button("Try again") { status = ""; m.refresh() })
        } else {
            esc.addView(ui.choice("Language", sites.map { it.name }, sites.indexOfFirst { it.id == siteId }.coerceAtLeast(0)) {
                siteId = sites[it].id; m.settings.prefs.edit().putInt("escrivaSite", siteId).apply(); m.refresh()
            })
            if (books == null) { esc.addView(ui.body("Loading…")); load() } else {
                val installed = m.library.items().associateBy { it.source }
                books.forEach { b ->
                    val item = installed["escriva:${b.id}"]
                    val state = busy[b.id]
                    esc.addView(ui.item(b.name, state ?: if (item != null) "Downloaded ✓ · tap to read" else "Tap to download") {
                        when {
                            item != null -> openItem(m, item)
                            state == null -> download(b)
                        }
                    })
                }
            }
            esc.addView(ui.sub(Escriva.ATTRIBUTION))
        }

        val more = sec.add("More meditations", open = false)
        more.addView(ui.item("Classic books from CrossWire", "Imitation of Christ, Dark Night of the Soul, Practice of the Presence of God…") { m.push(CrossWireScreen(m)) })
        more.addView(ui.item("Add your own book", "EPUB, PDF, DOCX, ODT, MOBI, TXT or HTML") { addOwn() })
        more.addView(ui.item("Move a library book here", "Press and hold a book in My library → Move to → Meditations") { m.push(LibraryScreen(m)) })
        return sec.attach(ui.scroll(col))
    }

    private val siteIdDefault get() = m.settings.prefs.getInt("escrivaSite", 1)
    private var siteId = siteIdDefault
    private var status = ""
    private val busy = HashMap<Int, String>()

    private fun load() {
        m.background({
            val sites = cachedSites ?: Escriva.sites().also { cachedSites = it }
            if (cachedBooks[siteId] == null) cachedBooks[siteId] = Escriva.books(siteId)
            sites
        }) { r -> r.onFailure { status = it.message ?: "Could not reach escriva.org." }; m.refresh() }
    }

    private fun download(b: Escriva.Book) {
        busy[b.id] = "Downloading…"; m.refresh()
        m.background({
            Escriva.download(m.library, b) { done, total -> m.runOnUiThread { busy[b.id] = "Downloading… $done of $total"; m.refresh() } }
        }) { r ->
            busy.remove(b.id)
            r.onSuccess { openItem(m, it) }.onFailure { ui.alert("Download failed", it.message ?: "Please try again.") }
            m.refresh()
        }
    }

    private fun addOwn() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        m.startForResult(i) { code, data ->
            val uri = data?.data
            if (code == Activity.RESULT_OK && uri != null) {
                m.background({ m.library.import(uri).also { m.library.setShelf(it.id, "meditation") } }) { r ->
                    r.onSuccess { ui.alert("Added", "“${it.title}” is in your meditations.") }.onFailure { ui.alert("Could not add this file", it.message ?: "") }
                    m.refresh()
                }
            }
        }
    }

    companion object {
        private var cachedSites: List<Escriva.Site>? = null
        private val cachedBooks = HashMap<Int, List<Escriva.Book>>()
    }
}

/** A section for today, the same all day: today's page of a devotional, else a point from a meditation book. */
fun todaysMeditation(m: MainActivity, items: List<Library.Item> = m.library.items().filter { it.shelf == "meditation" || it.shelf == "devotional" }): Triple<Library.Item, Int, String>? {
    if (items.isEmpty()) return null
    val key = java.text.SimpleDateFormat("MMMM d", java.util.Locale.ENGLISH).format(java.util.Date())
    items.filter { it.shelf == "devotional" }.forEach { item ->
        val secs = m.library.sections(item)
        secs.indexOfFirst { it.title.equals(key, true) }.takeIf { it >= 0 }?.let { return Triple(item, it, secs[it].title) }
    }
    val day = Day.today().epochDay
    val item = items[(day % items.size).toInt().let { if (it < 0) it + items.size else it }]
    val secs = m.library.sections(item)
    if (secs.isEmpty()) return null
    val i = (day % secs.size).toInt().let { if (it < 0) it + secs.size else it }
    return Triple(item, i, secs[i].title)
}
