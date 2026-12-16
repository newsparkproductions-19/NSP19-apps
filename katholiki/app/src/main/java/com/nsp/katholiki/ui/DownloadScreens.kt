/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.view.View
import com.nsp.katholiki.core.Sword
import com.nsp.katholiki.data.CrossWire
import com.nsp.katholiki.data.Downloads

/** Where to get more texts: Bibles in every language, CrossWire's library and Escrivá. */
class DownloadsScreen(m: MainActivity) : Screen(m) {
    override val title = "Download more"
    override val tab = 4
    override val tip = "downloads"
    override fun build(): View {
        val col = ui.column()
        col.addView(ui.sub("Everything here is downloaded only when you tap Download, then kept on your phone for offline use. Each text keeps its own licence, shown before you download."))
        col.addView(ui.card(ui.heading("Bibles in every language"), ui.body("About 1,300 translations from eBible.org, by region, language and content."),
            ui.sub("12 featured languages are in Settings → Bibles and languages.")) { m.push(CatalogScreen(m)) })
        col.addView(ui.card(ui.heading("CrossWire SWORD library"), ui.body("About 430 Bibles, commentaries, dictionaries, daily devotionals and classic books (Imitation of Christ, Summa, Josephus…)."),
            ui.sub("By category, language and licence.")) { m.push(CrossWireScreen(m)) })
        col.addView(ui.card(ui.heading("Meditations"), ui.body("Works of St Josemaría Escrivá in 30 languages, from escriva.org.")) { m.push(MeditationsScreen(m)) })
        return ui.scroll(col)
    }
}

/** The whole eBible.org list with dropdown filters. */
class CatalogScreen(m: MainActivity) : Screen(m) {
    override val title = "Bibles on eBible.org"
    override val tab = 4
    private var all: List<Downloads.Translation>? = null
    private var error: String? = null
    private var query = ""
    private var region = 0
    private var language = 0
    private var content = 0
    private var licence = 0
    private val busy = HashMap<String, String>()

    private val regionMap: Map<String, String> by lazy {
        runCatching { m.assets.open("catalog/ebible-regions.tsv").bufferedReader().readLines() }.getOrDefault(emptyList())
            .filter { !it.startsWith("#") && '\t' in it }.associate { it.substringBefore('\t') to it.substringAfter('\t') }
    }

    override fun build(): View {
        val col = ui.column()
        val list = all
        if (list == null && error == null) {
            col.addView(ui.body("Loading the list from eBible.org…"))
            m.background({ Downloads.catalog(m) }) { r -> r.onSuccess { all = it }.onFailure { error = it.message ?: "Could not load the list." }; m.refresh() }
            return col
        }
        if (list == null) {
            col.addView(ui.body(error ?: "")); col.addView(ui.button("Try again") { error = null; m.refresh() }); return col
        }
        val regions = listOf("All regions", "Africa", "Asia", "Europe", "Americas", "Pacific", "Other")
        val regionLabels = listOf("All regions", "Africa", "Asia", "Europe", "Americas (incl. indigenous)", "Pacific (incl. indigenous)", "Other / worldwide")
        fun regionOf(t: Downloads.Translation) = regionMap[t.id] ?: "Other"
        val byRegion = if (region == 0) list else list.filter { regionOf(it) == regions[region] }
        val languages = listOf("All languages") + byRegion.map { it.languageEnglish }.distinct().sortedBy { it.lowercase() }
        if (language >= languages.size) language = 0
        val contents = listOf("Any content", "Whole Bible", "With deuterocanonical (Catholic) books", "New Testament", "Portions")
        val licences = listOf("Any licence", "Public domain", "Creative Commons", "Other")

        col.addView(ui.choice("Region", regionLabels, region) { region = it; language = 0; m.refresh() })
        col.addView(ui.choice("Language", languages, language) { language = it; m.refresh() })
        col.addView(ui.choice("Content", contents, content) { content = it; m.refresh() })
        col.addView(ui.choice("Licence", licences, licence) { licence = it; m.refresh() })
        val input = ui.input("Search language or title, e.g. Kikuyu, Polski, 日本", query)
        col.addView(input)
        col.addView(ui.button("Search", primary = false) { query = input.text.toString().trim(); m.refresh() })

        val q = query.lowercase()
        val shown = byRegion.filter { t ->
            (language == 0 || t.languageEnglish == languages[language]) &&
                when (content) { 1 -> t.books.startsWith("Old and New"); 2 -> t.books.contains("deuterocanon"); 3 -> t.books == "New Testament"; 4 -> t.books.startsWith("Portions"); else -> true } &&
                when (licence) { 1 -> t.licence.contains("public domain", true); 2 -> t.licence.contains("Creative Commons", true) || t.licence.startsWith("CC"); 3 -> !t.licence.contains("public domain", true) && !t.licence.contains("Creative", true); else -> true } &&
                (q.isEmpty() || t.languageEnglish.lowercase().contains(q) || t.language.lowercase().contains(q) || t.title.lowercase().contains(q) || t.id.lowercase() == q)
        }
        col.addView(ui.sub("${shown.size} of ${list.size} translations${if (shown.size > 150) " (first 150 shown; use the filters to narrow)" else ""}"))
        val installed = Downloads.installed(m.library)
        shown.take(150).forEach { t ->
            val sub = "${t.title}\n${t.books} · ${t.licence} · ${regionOf(t)}"
            col.addView(ui.item("${t.languageEnglish} · ${t.language}", busy[t.id] ?: if (t.id in installed) "Downloaded ✓ · $sub" else sub) {
                if (t.id in installed) { installed[t.id]?.let { openItem(m, it) }; return@item }
                if (t.id in busy) return@item
                ui.dialog().setTitle("Download ${t.languageEnglish}?").setMessage("${t.title}\n${t.books}\nLicence: ${t.licence}\n${t.copyright}\n\nFrom eBible.org.")
                    .setPositiveButton("Download") { _, _ -> download(m, t, busy) }.setNegativeButton("Cancel", null).show()
            })
        }
        col.addView(ui.space()); col.addView(ui.sub("Bible texts © their owners; shared by eBible.org under public-domain or Creative Commons terms."))
        return ui.scroll(col)
    }
}

/** CrossWire's SWORD library with dropdown filters. */
class CrossWireScreen(m: MainActivity) : Screen(m) {
    override val title = "CrossWire library"
    override val tab = 4
    private var all: List<Sword.Conf>? = null
    private var error: String? = null
    private var category = 0
    private var language = 0
    private var licence = 0
    private var readableOnly = true
    private var query = ""
    private val busy = HashMap<String, String>()

    override fun build(): View {
        val col = ui.column()
        val list = all
        if (list == null && error == null) {
            col.addView(ui.body("Loading the CrossWire list…"))
            m.background({ CrossWire.catalog(m) }) { r -> r.onSuccess { all = it }.onFailure { error = it.message ?: "Could not load the list." }; m.refresh() }
            return col
        }
        if (list == null) {
            col.addView(ui.body(error ?: "")); col.addView(ui.button("Try again") { error = null; m.refresh() }); return col
        }
        val cats = listOf<Sword.Category?>(null) + Sword.Category.values().filter { c -> list.any { it.category == c } }
        if (category >= cats.size) category = 0
        val byCat = list.filter { (cats[category] == null || it.category == cats[category]) && (!readableOnly || it.unsupportedReason == null) }
        val langs = listOf("All languages") + byCat.map { CrossWire.languageName(it.lang) }.distinct().sortedBy { it.lowercase() }
        if (language >= langs.size) language = 0
        val licences = listOf("Any licence", "Public domain", "Free to share (Creative Commons, GPL, freely distributable)", "Copyrighted, permission for SWORD")

        col.addView(ui.choice("Category", cats.map { it?.title ?: "All categories" }, category) { category = it; language = 0; m.refresh() })
        col.addView(ui.choice("Language", langs, language) { language = it; m.refresh() })
        col.addView(ui.choice("Licence", licences, licence) { licence = it; m.refresh() })
        col.addView(ui.check("Only modules KATHOLIKI can read", readableOnly) { readableOnly = it; m.refresh() })
        val input = ui.input("Search, e.g. Imitation, Spurgeon, Douay", query)
        col.addView(input)
        col.addView(ui.button("Search", primary = false) { query = input.text.toString().trim(); m.refresh() })
        val q = query.lowercase()
        val shown = byCat.filter { c ->
            val lic = c.licence
            (language == 0 || CrossWire.languageName(c.lang) == langs[language]) &&
                when (licence) {
                    1 -> lic.contains("Public Domain", true)
                    2 -> lic.contains("Creative Commons", true) || lic.contains("GPL") || lic.contains("Freely distributable", true)
                    3 -> lic.contains("Copyrighted", true)
                    else -> true
                } && (q.isEmpty() || c.description.lowercase().contains(q) || c.name.lowercase().contains(q))
        }
        col.addView(ui.sub("${shown.size} modules"))
        val installed = m.library.items().associateBy { it.source }
        shown.take(200).forEach { c ->
            val have = installed["crosswire:${c.name}"]
            val size = if (c.installSize > 0) " · ${(c.installSize + 524_288) / 1_048_576} MB" else ""
            val sub = "${CrossWire.languageName(c.lang)} · ${c.category.title}$size\n${c.licence.ifEmpty { "Licence not stated" }}" +
                (c.unsupportedReason?.let { "\n⚠ $it" } ?: "")
            col.addView(ui.item(c.description, busy[c.name] ?: if (have != null) "Downloaded ✓ · $sub" else sub) {
                if (have != null) { openItem(m, have); return@item }
                if (c.name in busy) return@item
                val reason = c.unsupportedReason
                val d = ui.dialog().setTitle(c.description).setMessage(listOf("${c.name} · ${CrossWire.languageName(c.lang)} · ${c.category.title}$size",
                    "Licence: ${c.licence.ifEmpty { "not stated" }}", c.about.take(1200), reason?.let { "Can't be read yet: $it" } ?: "").filter { it.isNotBlank() }.joinToString("\n\n"))
                if (reason == null) d.setPositiveButton("Download") { _, _ -> install(c) }
                d.setNegativeButton("Close", null).show()
            })
        }
        col.addView(ui.space()); col.addView(ui.sub("Modules © their owners; distributed by CrossWire Bible Society (crosswire.org)."))
        return ui.scroll(col)
    }

    private fun install(c: Sword.Conf) {
        busy[c.name] = "Downloading…"; m.refresh()
        var last = 0L
        m.background({
            CrossWire.install(m, m.library, c) { done, total ->
                val now = System.currentTimeMillis()
                if (now - last > 400) { last = now; m.runOnUiThread { busy[c.name] = if (total > 0) "Downloading… ${done * 100 / total}%" else "Downloading… ${done / 1024} KB"; m.refresh() } }
            }
        }) { r ->
            busy.remove(c.name)
            r.onSuccess { ui.alert("Added", "“${it.title}” is in your library${if (it.isCommentary) " and appears under Commentary in the Bible tab" else ""}.") }
                .onFailure { ui.alert("Could not add this module", it.message ?: "Please try again.") }
            m.refresh()
        }
    }
}
