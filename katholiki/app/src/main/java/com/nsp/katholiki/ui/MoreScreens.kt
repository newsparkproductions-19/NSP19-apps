/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import com.nsp.katholiki.BuildConfig
import com.nsp.katholiki.app.Disguise
import com.nsp.katholiki.app.Reminders
import com.nsp.katholiki.core.Day
import com.nsp.katholiki.core.Diet
import com.nsp.katholiki.core.Fasting
import com.nsp.katholiki.core.Ics
import com.nsp.katholiki.core.Importers
import com.nsp.katholiki.core.Passcode
import com.nsp.katholiki.core.PlanEngine
import com.nsp.katholiki.data.Bible
import com.nsp.katholiki.data.Library
import com.nsp.katholiki.data.PlanStore
import java.text.DateFormat

class MoreScreen(m: MainActivity) : Screen(m) {
    override val title = "More"
    override val tab = 4
    override val tip = "more"
    override fun build(): View {
        val col = ui.column()
        val sec = ui.sections("more", col)
        // tabs that are switched off live here (switch them on again in Settings → Tabs)
        val hidden = settings.tabOrder.filter { it in settings.hiddenTabs && it != 4 && it != 5 }
        if (hidden.isNotEmpty()) sec.add("Hidden tabs").apply {
            hidden.forEach { id ->
                val name = MainActivity.TABS[id].second
                addView(ui.item(name, "Tab is hidden · hold to show it in the tab bar") { m.showTab(id) }.apply {
                    setOnLongClickListener { settings.hiddenTabs = settings.hiddenTabs - id; m.restart(); true }
                })
            }
        }
        sec.add("Daily readings").apply {
            addView(ui.item("Mass readings and reflection", "Today's readings (USCCB calendar) in your Bible, and the daily Gospel reflection") { m.showTab(8) })
        }
        sec.add("Fasting and food").apply {
            addView(ui.item("Fasting timetables", "Church fast days, Wednesday & Friday, Daniel fast and more") { m.push(FastingScreen(m)) })
            addView(ui.item("Biblical diet planner", "Weekly menus with foods of the Bible") { m.push(DietScreen(m)) })
        }
        sec.add("Books").apply {
            addView(ui.item("My library", "Your Bibles, commentaries, books, devotionals, dictionaries and files") { m.push(LibraryScreen(m)) })
            addView(ui.item("Meditations", "St Josemaría Escrivá and your own meditation books") { m.push(MeditationsScreen(m)) })
            addView(ui.item("Download more", "Bibles in every language, CrossWire library, Escrivá") { m.push(DownloadsScreen(m)) })
        }
        sec.add("Calendar").apply {
            addView(ui.item("Export to your calendar (.ics)", "Plans, fast days and reminders for any calendar app") { m.push(ExportScreen(m)) })
        }
        col.addView(ui.sub("Colours, tabs, the Today tab, reading options, reminders and privacy are in the Settings tab."))
        return sec.attach(ui.scroll(col))
    }
}

// ---------------- fasting ----------------

class FastingScreen(m: MainActivity) : Screen(m) {
    override val title = "Fasting"
    override val tab = 4
    override val tip = "fasting"

    override fun build(): View {
        if (!settings.fastingSafetySeen) {
            ui.dialog().setTitle("Before you fast").setMessage(Fasting.SAFETY).setPositiveButton("I understand") { _, _ -> settings.fastingSafetySeen = true }.setCancelable(false).show()
        }
        val col = ui.column()
        val sec = ui.sections("fasting", col)
        sec.add("Safety first", open = !settings.fastingSafetySeen).addView(ui.card(ui.sub(Fasting.SAFETY)))
        var target = sec.add("Every year")
        val yearly = listOf(Fasting.Kind.LENT_CHURCH, Fasting.Kind.FRIDAY_ABSTINENCE, Fasting.Kind.WEDNESDAY_FRIDAY, Fasting.Kind.EMBER_DAYS, Fasting.Kind.ADVENT_FRIDAYS)
        yearly.forEach { k ->
            target.addView(ui.check(k.title, k.name in settings.fastKinds) { c -> settings.fastKinds = if (c) settings.fastKinds + k.name else settings.fastKinds - k.name })
            target.addView(ui.sub("${k.about} (${k.basis})").apply { setPadding(ui.dp(40), 0, 0, ui.dp(6)) })
        }
        target = sec.add("Start a fast")
        listOf(Fasting.Kind.DANIEL_21, Fasting.Kind.ESTHER_3, Fasting.Kind.NINEVEH_1, Fasting.Kind.FORTY_DAYS, Fasting.Kind.CUSTOM).forEach { k ->
            target.addView(ui.item(k.title, listOf(k.about, k.basis).filter { it.isNotEmpty() }.joinToString(" · ")) { startFast(k) })
        }
        val today = Day.today()
        val upcoming = (fastDays(m, today.year) + fastDays(m, today.year + 1)).filter { it.day >= today }.take(30)
        target = sec.add("Coming days")
        if (upcoming.isEmpty()) target.addView(ui.sub("No fast days chosen."))
        upcoming.forEach { f ->
            target.addView(ui.text("${formatDay(f.day, DateFormat.MEDIUM)} — ${f.rule.title}${if (f.note.isNotEmpty()) " · ${f.note}" else ""}", ui.textSp - 2, ui.p.text))
            target.addView(ui.sub(f.rule.detail).apply { setPadding(0, 0, 0, ui.dp(8)) })
        }
        sec.add("Reminders and calendar").addView(ui.buttons(
            ui.button("Reminder the evening before", primary = false) { pickTime(m, "fast") },
            ui.button("Export to calendar", primary = false) { exportIcs(m, emptyList(), includeFasts = true) },
            ui.button("Clear my own fasts", primary = false) { settings.customFasts = emptyList(); m.refresh() },
        ))
        return sec.attach(ui.scroll(col))
    }

    private fun startFast(kind: Fasting.Kind) {
        val ruleNames = listOf(Fasting.Rule.UNTIL_NOON, Fasting.Rule.UNTIL_EVENING, Fasting.Rule.ONE_MEAL, Fasting.Rule.DANIEL, Fasting.Rule.ABSTINENCE)
        fun schedule(start: Day, days: Int, rule: Fasting.Rule) {
            val list = Fasting.schedule(kind, start.year, start, days, rule)
            settings.customFasts = (settings.customFasts.filter { it.day < Day.today() || it.kind != kind } + list)
            ui.alert(kind.title, "Added ${list.size} days from ${formatDay(start, DateFormat.MEDIUM)}. They appear in Today, the coming days and fast reminders.")
            m.refresh()
        }
        val t = Day.today()
        DatePickerDialog(m, { _, y, mo, d ->
            val start = Day.of(y, mo + 1, d)
            if (kind == Fasting.Kind.CUSTOM) {
                val box = ui.column(8)
                val days = ui.input("Number of days (1–${Fasting.MAX_CUSTOM_DAYS})", "3", number = true)
                box.addView(days)
                var rule = ruleNames[1]
                box.addView(ui.choice("Kind of fast", ruleNames.map { it.title }, 1) { rule = ruleNames[it] })
                ui.dialog().setTitle("My own fast").setView(box).setPositiveButton("Add") { _, _ ->
                    schedule(start, (days.text.toString().toIntOrNull() ?: 1).coerceIn(1, Fasting.MAX_CUSTOM_DAYS), rule)
                }.setNegativeButton("Cancel", null).show()
            } else schedule(start, 1, Fasting.Rule.UNTIL_EVENING)
        }, t.year, t.month - 1, t.dayOfMonth).apply { setTitle("Start on") }.show()
    }
}

// ---------------- diet ----------------

class DietScreen(m: MainActivity) : Screen(m) {
    override val title = "Biblical diet"
    override val tab = 4
    private var days = 7

    override fun build(): View {
        val col = ui.column()
        val styles = Diet.Style.values()
        val style = runCatching { Diet.Style.valueOf(settings.dietStyle) }.getOrDefault(Diet.Style.BIBLICAL)
        col.addView(ui.choice("Diet", styles.map { it.title }, style.ordinal) { settings.dietStyle = styles[it].name; m.refresh() })
        col.addView(ui.sub("${style.about} (${style.basis})"))
        col.addView(ui.check("No meat on Fridays", settings.meatlessFridays) { settings.meatlessFridays = it; m.refresh() })
        col.addView(ui.choice("Plan for", listOf("1 week", "2 weeks", "4 weeks"), listOf(7, 14, 28).indexOf(days)) { days = listOf(7, 14, 28)[it]; m.refresh() })
        val today = Day.today()
        val fasts = (fastDays(m, today.year) + fastDays(m, today.year + 1)).associate { it.day to it.rule }
        val menus = Diet.plan(style, today, days, fasts, settings.meatlessFridays)
        menus.forEach { menu ->
            val card = ui.card(ui.text(formatDay(menu.day, DateFormat.FULL), ui.textSp - 1, ui.p.text, bold = true))
            Diet.Meal.values().forEach { meal ->
                val dish = menu.meals[meal]
                card.addView(ui.text("${meal.name.lowercase().replaceFirstChar { it.uppercase() }}: ${dish?.name ?: "—"}", ui.textSp - 2, ui.p.text))
                dish?.let { card.addView(ui.sub("${it.ingredients.joinToString(", ")} · ${it.verse}")) }
            }
            if (menu.note.isNotEmpty()) card.addView(ui.sub(menu.note))
            col.addView(card)
        }
        col.addView(ui.heading("Shopping list"))
        col.addView(ui.body(Diet.shoppingList(menus).joinToString("\n") { "• ${it.first} (${it.second})" }))
        col.addView(ui.space()); col.addView(ui.sub(Diet.NOTE))
        col.addView(ui.button("Morning reminder with the menu", primary = false) { pickTime(m, "diet") })
        return ui.scroll(col)
    }
}

// ---------------- library ----------------

class LibraryScreen(m: MainActivity) : Screen(m) {
    override val title = "My library"
    override val tab = 4
    override val tip = "library"
    override val action get() = "+ Add" to { add() }

    override fun build(): View {
        val col = ui.column()
        col.addView(ui.sub("Your Bibles, commentaries, books, devotionals and dictionaries. Tap to open; press and hold for options."))
        col.addView(ui.buttons(
            ui.button("Add a file") { add() },
            ui.button("Download more", primary = false) { m.push(DownloadsScreen(m)) },
        ))
        col.addView(ui.sub("Files: EPUB, PDF, Word (DOCX), LibreOffice (ODT), MOBI without DRM, TXT, HTML; Bibles in USFM (file or zip), OSIS and Zefania XML."))
        val sec = ui.sections("library", col)
        val items = m.library.items()
        val groups = listOf(
            "Bibles" to items.filter { it.isBible },
            "Commentaries" to items.filter { it.isCommentary },
            "Meditations" to items.filter { it.shelf == "meditation" },
            "Daily devotionals" to items.filter { it.shelf == "devotional" },
            "Books" to items.filter { it.shelf == "book" },
            "Dictionaries" to items.filter { it.shelf == "dictionary" },
            "My files" to items.filter { !it.isBible && !it.isCommentary && it.shelf.isEmpty() },
        )
        groups.filter { it.second.isNotEmpty() }.forEach { (name, list) ->
            val body = sec.add("$name (${list.size})")
            list.forEach { item ->
                body.addView(ui.card(
                    ui.text(item.title, ui.textSp, ui.p.text, bold = true),
                    ui.sub("${item.format} · ${when { item.isBible -> "${item.parts} books"; item.isPdf -> "${item.parts} pages"; item.isCommentary -> "${item.parts} books"; else -> "${item.parts} sections" }}"),
                ) { openItem(m, item) }.apply { setOnLongClickListener { bookOptions(m, item); true } })
            }
        }
        if (items.isEmpty()) col.addView(ui.body("Nothing here yet."))
        return sec.attach(ui.scroll(col))
    }

    private fun open(item: Library.Item) {
        val options = listOf("Open", "Rename", "Remove")
        ui.dialog().setTitle(item.title).setItems(options.toTypedArray()) { _, i ->
            when (i) {
                0 -> when {
                    item.isBible -> { settings.bibleId = "lib:${item.id}"; m.push(BibleScreen(m, m.library.bible(item).books.firstOrNull()?.code ?: "GEN", 1, 0, m.library.bible(item))) }
                    item.isPdf -> m.push(PdfScreen(m, item, 1))
                    else -> m.push(DocScreen(m, item))
                }
                1 -> {
                    val t = ui.input("Title", item.title)
                    ui.dialog().setTitle("Rename").setView(ui.column(8).apply { addView(t) }).setPositiveButton("Save") { _, _ -> m.library.rename(item.id, t.text.toString().trim().ifEmpty { item.title }); m.refresh() }.show()
                }
                else -> ui.dialog().setTitle("Remove “${item.title}”?").setMessage("The copy in KATHOLIKI is deleted; your original file is not touched.")
                    .setPositiveButton("Remove") { _, _ -> m.library.delete(item.id); if (settings.bibleId == "lib:${item.id}") settings.bibleId = "kjva"; m.refresh() }
                    .setNegativeButton("Cancel", null).show()
            }
        }.show()
    }

    private fun add() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        m.startForResult(i) { code, data ->
            val uri = data?.data
            if (code == Activity.RESULT_OK && uri != null) {
                val wait = ui.dialog().setMessage("Adding ${m.library.displayName(uri)}…").setCancelable(false).show()
                m.background({ m.library.import(uri) }) { r ->
                    wait.dismiss()
                    r.onSuccess { ui.alert("Added", "“${it.title}” is in your library.") }
                        .onFailure { e -> ui.alert("Could not add this file", (e as? Importers.ImportError)?.message ?: e.message ?: "Unknown error") }
                    m.refresh()
                }
            }
        }
    }
}

/** Contents of a book: search, groups in a dropdown for long books, and today's page for devotionals. */
class DocScreen(m: MainActivity, private val item: Library.Item) : Screen(m) {
    override val title = item.title
    override val tab = if (item.shelf == "meditation") 6 else 4
    override val action get() = "⋮" to { bookOptions(m, item) }
    private var query = ""
    private var group = -1

    override fun build(): View {
        val col = ui.column()
        val all = m.library.sections(item)
        if (item.shelf == "devotional") {
            val key = java.text.SimpleDateFormat("MMMM d", java.util.Locale.ENGLISH).format(java.util.Date())
            all.indexOfFirst { it.title.equals(key, true) }.takeIf { it >= 0 }?.let { i ->
                col.addView(ui.card(ui.heading("Today"), ui.body(all[i].title)) { m.push(SectionScreen(m, item, i)) })
            }
        }
        m.settings.lastSection.split(':').takeIf { it.size == 2 && it[0] == item.id }?.get(1)?.toIntOrNull()?.takeIf { it in all.indices }?.let { i ->
            col.addView(ui.item("Continue: ${all[i].title}") { m.push(SectionScreen(m, item, i)) })
        }
        val input = ui.input("Search titles", query)
        col.addView(input)
        col.addView(ui.button("Search", primary = false) { query = input.text.toString().trim(); m.refresh() })
        val indexed = all.withIndex().toList()
        val shown: List<IndexedValue<com.nsp.katholiki.core.Doc.Section>>
        if (query.isNotEmpty()) {
            shown = indexed.filter { it.value.title.contains(query, true) }
        } else if (all.size > 80) {
            // long books: choose a group from a dropdown
            val groups = indexed.groupBy { groupOf(it.value.title) }.toList()
            if (group !in groups.indices) group = 0
            col.addView(ui.choice("Show", groups.map { "${it.first} (${it.second.size})" }, group) { group = it; m.refresh() })
            shown = groups[group].second
        } else shown = indexed
        shown.take(400).forEach { (i, s) -> col.addView(ui.item(s.title, if (item.isHtml) null else "${s.words} words") { m.push(SectionScreen(m, item, i)) }) }
        if (item.about.isNotEmpty()) { col.addView(ui.space()); col.addView(ui.sub(item.about)) }
        return ui.scroll(col)
    }

    private fun groupOf(title: String): String {
        if (item.shelf == "devotional") return title.substringBefore(' ')
        val c = title.trim().firstOrNull()?.uppercaseChar() ?: '#'
        return if (c.isLetter()) c.toString() else "#"
    }
}

/** Rename, move between shelves or remove a book (also on long-press in lists). */
fun bookOptions(m: MainActivity, item: Library.Item) {
    val ui = m.ui
    val shelves = listOf("" to "My library", "meditation" to "Meditations", "devotional" to "Devotionals", "book" to "Books", "dictionary" to "Dictionaries")
    val readable = !item.isBible && !item.isCommentary && item.shelf != "dictionary"
    val portionLabel = if (inPortions(m, item)) "Remove from daily portions" else "Add to daily portions"
    val opts = listOf("Rename", "Move to…", "About this book", "Remove") + (if (readable) listOf(portionLabel, "Make a reading plan from this book", "Use for the Today tab's spiritual reading") else emptyList())
    ui.dialog().setTitle(item.title).setItems(opts.toTypedArray()) { _, i ->
        when (i) {
            4 -> { setPortion(m, item, !inPortions(m, item)); m.refresh() }
            5 -> m.push(PlanBuilderScreen(m, preselect = item.id))
            6 -> { setPortion(m, item, true); m.settings.prefs.edit().putString("dailyBook", item.id).apply(); ui.alert("Daily book", "“${item.title}” is now the spiritual reading on the Today tab.") }
            0 -> {
                val t = ui.input("Title", item.title)
                ui.dialog().setTitle("Rename").setView(ui.column(8).apply { addView(t) }).setPositiveButton("Save") { _, _ -> m.library.rename(item.id, t.text.toString().trim().ifEmpty { item.title }); m.refresh() }.show()
            }
            1 -> ui.dialog().setTitle("Move to").setItems(shelves.map { it.second }.toTypedArray()) { _, j -> m.library.setShelf(item.id, shelves[j].first); m.refresh() }.show()
            2 -> ui.alert(item.title, listOf(item.format, item.about).filter { it.isNotEmpty() }.joinToString("\n\n").ifEmpty { "Added from your files." })
            else -> ui.dialog().setTitle("Remove “${item.title}”?").setMessage("The copy in KATHOLIKI is deleted.")
                .setPositiveButton("Remove") { _, _ -> m.library.delete(item.id); if (m.settings.bibleId == "lib:${item.id}") m.settings.bibleId = "kjva"; m.onBackPressed() }
                .setNegativeButton("Cancel", null).show()
        }
    }.show()
}

class SectionScreen(m: MainActivity, private val item: Library.Item, private val index: Int) : Screen(m) {
    private val sections = m.library.sections(item)
    override val title = sections.getOrNull(index)?.title ?: item.title
    override val tab = if (item.shelf == "meditation") 6 else 4
    override val reading = true
    override val action get() = "Aa" to { readingOptions(m) }
    override fun build(): View {
        val col = readerColumn(m)
        val s = sections.getOrNull(index) ?: return col.apply { addView(ui.body("Section not found.")) }
        m.settings.lastSection = "${item.id}:$index"
        col.addView(ui.sub("${item.title} · ${index + 1} of ${sections.size}"))
        col.addView(ui.title(s.title))
        if (item.isHtml) {
            @Suppress("DEPRECATION")
            val html = if (android.os.Build.VERSION.SDK_INT >= 24) android.text.Html.fromHtml(s.text, android.text.Html.FROM_HTML_MODE_LEGACY) else android.text.Html.fromHtml(s.text)
            col.addView(ui.body(html.trimEnd()).apply { movementMethod = android.text.method.LinkMovementMethod.getInstance() })
            if (item.about.isNotEmpty()) col.addView(ui.sub(item.about).apply { setPadding(0, ui.dp(12), 0, 0) })
        } else {
            s.text.split('\n').filter { it.isNotBlank() }.forEach { p -> col.addView(ui.body(p).apply { setPadding(0, 0, 0, ui.dp(settings.paragraphSpacing)) }) }
        }
        col.addView(ui.buttons(
            ui.button("‹ Previous", primary = false) { if (index > 0) m.replace(SectionScreen(m, item, index - 1)) },
            ui.button("Next ›") { if (index < sections.size - 1) m.replace(SectionScreen(m, item, index + 1)) },
            ui.button("Contents ▾", primary = false) {
                ui.dialog().setTitle(item.title).setItems(sections.map { it.title }.toTypedArray()) { _, i -> m.replace(SectionScreen(m, item, i)) }.show()
            },
        ))
        val nav = ui.row().apply {
            setPadding(ui.dp(6), ui.dp(2), ui.dp(4), ui.dp(2)); setBackgroundColor(ui.p.surface)
            fun chip(label: String, weight: Float, click: () -> Unit) = ui.text(label, ui.textSp - 3, ui.p.accent, bold = true).apply {
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END; setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8)); background = ui.dropdownBackground(); setOnClickListener { click() }
            }.also { addView(it, (if (weight > 0) LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight) else LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)).apply { setMargins(ui.dp(2), ui.dp(3), ui.dp(2), ui.dp(3)) }) }
            chip("${s.title} ▾", 1f) { ui.dialog().setTitle(item.title).setItems(sections.map { it.title }.toTypedArray()) { _, i -> m.replace(SectionScreen(m, item, i)) }.show() }
            chip("‹", 0f) { if (index > 0) m.replace(SectionScreen(m, item, index - 1)) }
            chip("›", 0f) { if (index < sections.size - 1) m.replace(SectionScreen(m, item, index + 1)) }
            chip("⋮", 0f) {
                val opts = listOf("Reading options and eye comfort", "Contents", "Book options", "Copy this section")
                ui.dialog().setItems(opts.toTypedArray()) { _, i ->
                    when (i) {
                        0 -> readingOptions(m)
                        1 -> m.replace(DocScreen(m, item))
                        2 -> bookOptions(m, item)
                        else -> (m.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                            .setPrimaryClip(android.content.ClipData.newPlainText(s.title, if (item.isHtml) android.text.Html.fromHtml(s.text).toString() else s.text))
                    }
                }.show()
            }
        }
        return LinearLayout(m).apply {
            orientation = LinearLayout.VERTICAL
            addView(nav)
            addView(View(m).apply { setBackgroundColor(ui.p.divider) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(1)))
            addView(readerFrame(m, ui.scroll(col)), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        }
    }
}

/** Shows a PDF one page at a time, drawn by Android's own PDF renderer. */
class PdfScreen(m: MainActivity, private val item: Library.Item, private var page: Int) : Screen(m) {
    override val title get() = "${item.title} · p. $page"
    override val tab = 4
    override fun build(): View {
        val col = ui.column(8)
        val width = m.resources.displayMetrics.widthPixels - ui.dp(16)
        val bmp = runCatching {
            ParcelFileDescriptor.open(m.library.pdfFile(item), ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { r ->
                    page = page.coerceIn(1, r.pageCount)
                    r.openPage(page - 1).use { pg ->
                        val h = (width.toFloat() * pg.height / pg.width).toInt()
                        Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888).also { b ->
                            b.eraseColor(Color.WHITE)
                            pg.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }
                }
            }
        }.getOrNull()
        if (bmp == null) col.addView(ui.body("This page could not be shown."))
        else col.addView(ImageView(m).apply { setImageBitmap(bmp); adjustViewBounds = true })
        col.addView(ui.buttons(
            ui.button("‹ Previous", primary = false) { if (page > 1) m.replace(PdfScreen(m, item, page - 1)) },
            ui.button("Next ›") { if (page < item.parts) m.replace(PdfScreen(m, item, page + 1)) },
            ui.button("Go to page", primary = false) {
                val inp = ui.input("Page (1–${item.parts})", page.toString(), number = true)
                ui.dialog().setView(ui.column(8).apply { addView(inp) }).setPositiveButton("Go") { _, _ ->
                    m.replace(PdfScreen(m, item, (inp.text.toString().toIntOrNull() ?: page).coerceIn(1, item.parts)))
                }.show()
            },
        ))
        return ui.scroll(col)
    }
}

// ---------------- reminders and calendar ----------------

fun pickTime(m: MainActivity, kind: String, after: () -> Unit = {}) {
    val cur = m.settings.reminder(kind).takeIf { it >= 0 } ?: Reminders.kinds.first { it.id == kind }.defaultMinutes
    TimePickerDialog(m, { _, h, min ->
        m.settings.setReminder(kind, h * 60 + min); Reminders.schedule(m, kind, h * 60 + min); m.askNotificationPermission(); after()
    }, cur / 60, cur % 60, android.text.format.DateFormat.is24HourFormat(m)).show()
}

class RemindersScreen(m: MainActivity) : Screen(m) {
    override val title = "Reminders"
    override val tab = 5
    override fun build(): View {
        val col = ui.column()
        col.addView(ui.sub("Reminders arrive about the time you choose (Android may delay them a little to save battery)."))
        Reminders.kinds.forEach { k ->
            val minutes = settings.reminder(k.id)
            val on = minutes >= 0
            val row = ui.row()
            row.addView(ui.check(k.title, on) { c ->
                if (c) pickTime(m, k.id) { m.refresh() } else { settings.setReminder(k.id, -1); Reminders.schedule(m, k.id, -1); m.refresh() }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            if (on) row.addView(ui.text("%02d:%02d".format(minutes / 60, minutes % 60), ui.textSp - 1, ui.p.accent, bold = true).apply {
                setPadding(ui.dp(12), ui.dp(8), ui.dp(4), ui.dp(8)); setOnClickListener { pickTime(m, k.id) { m.refresh() } }
            })
            col.addView(row)
        }
        col.addView(ui.button("Send a test reminder", primary = false) { m.askNotificationPermission(); Reminders.notify(m, "verse") })
        return ui.scroll(col)
    }
}

/** Writes an .ics file that any calendar app can import. */
fun exportIcs(m: MainActivity, plans: List<PlanStore.Saved>, includeFasts: Boolean, includeReminders: Boolean = false) {
    val ics = Ics()
    plans.forEach { s ->
        s.plan.days.forEach { (d, segs) ->
            ics.add(Ics.Event("plan-${s.plan.id}-$d@katholiki", "${s.plan.name}: day $d", s.plan.dateOf(d),
                segs.joinToString("\n") { PlanEngine.label(s.plan, it) }, alarmBefore = null))
        }
    }
    if (includeFasts) {
        val y = Day.today().year
        (fastDays(m, y) + fastDays(m, y + 1)).forEach { f ->
            ics.add(Ics.Event("fast-${f.day.compact()}@katholiki", f.rule.title + if (f.note.isNotEmpty()) " (${f.note})" else "", f.day, f.rule.detail))
        }
    }
    if (includeReminders) {
        Reminders.kinds.forEach { k ->
            val min = m.settings.reminder(k.id)
            if (min >= 0) ics.add(Ics.Event("rem-${k.id}@katholiki", k.title, Day.today(), "KATHOLIKI reminder", minutes = min, repeat = "FREQ=DAILY", alarmBefore = 0))
        }
    }
    val stamp = java.text.SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date())
    val text = ics.build(stamp)
    val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/calendar").putExtra(Intent.EXTRA_TITLE, "katholiki.ics")
    m.startForResult(i) { code, data ->
        val uri: Uri = data?.data ?: return@startForResult
        if (code != Activity.RESULT_OK) return@startForResult
        runCatching { m.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } }
            .onSuccess {
                m.ui.dialog().setTitle("Calendar file saved").setMessage("Open it with your calendar app to add the events.")
                    .setPositiveButton("Open") { _, _ ->
                        runCatching { m.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "text/calendar").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                            .onFailure { m.ui.alert("No calendar app", "Import the file from your calendar's settings instead.") }
                    }.setNegativeButton("Close", null).show()
            }
            .onFailure { m.ui.alert("Could not save", it.message ?: "") }
    }
}

class ExportScreen(m: MainActivity) : Screen(m) {
    override val title = "Export to calendar"
    override val tab = 4
    private val chosen = HashSet<String>()
    private var fasts = true
    private var reminders = false
    override fun build(): View {
        val col = ui.column()
        col.addView(ui.sub("Makes an .ics file you can import into Google Calendar, Proton Calendar, Etar, Outlook or any calendar."))
        col.addView(ui.heading("Reading plans"))
        val all = m.plans.all()
        if (all.isEmpty()) col.addView(ui.sub("No plans yet."))
        all.forEach { s -> col.addView(ui.check(s.plan.name, s.plan.id in chosen) { if (it) chosen += s.plan.id else chosen -= s.plan.id }) }
        col.addView(ui.heading("Also"))
        col.addView(ui.check("Fast and abstinence days (this year and next)", fasts) { fasts = it })
        col.addView(ui.check("Daily reminders as repeating events", reminders) { reminders = it })
        col.addView(ui.button("Create .ics file") { exportIcs(m, all.filter { it.plan.id in chosen }, fasts, reminders) })
        return ui.scroll(col)
    }
}

// ---------------- settings ----------------

class AppearanceScreen(m: MainActivity) : Screen(m) {
    override val title = "Appearance"
    override val tab = 5
    override fun build(): View {
        val col = ui.column()
        val themes = listOf("light" to "Light", "sepia" to "Sepia", "dark" to "Dark", "black" to "Black (AMOLED)", "grey" to "Grey (e-ink, no colour)")
        col.addView(ui.choice("Theme", themes.map { it.second }, themes.indexOfFirst { it.first == settings.theme }) { settings.theme = themes[it].first; m.restart() })
        col.addView(ui.item("Colours, colour wheel and gradients…") { m.push(ColoursScreen(m)) })
        val fonts = listOf("serif" to "Serif", "sans" to "Sans serif", "condensed" to "Condensed", "mono" to "Monospace")
        col.addView(ui.choice("Font", fonts.map { it.second }, fonts.indexOfFirst { it.first == settings.fontFamily }) { settings.fontFamily = fonts[it].first; m.restart() })
        col.addView(ui.slider("Text size", 12, 34, settings.fontSize, { "$it" }) { settings.fontSize = it; m.restart() })
        col.addView(ui.slider("Line spacing", 100, 220, (settings.lineSpacing * 100).toInt(), { "%.2f".format(it / 100f) }) { settings.lineSpacing = it / 100f; m.restart() })
        if (Build.VERSION.SDK_INT >= 26) col.addView(ui.check("Justify text", settings.justify) { settings.justify = it })
        col.addView(ui.heading("Bible"))
        col.addView(ui.check("Words of Jesus in red", settings.redLetters) { settings.redLetters = it })
        col.addView(ui.check("Verse numbers", settings.verseNumbers) { settings.verseNumbers = it })
        col.addView(ui.check("Each verse on its own line", settings.versePerLine) { settings.versePerLine = it })
        col.addView(ui.heading("Rosary"))
        col.addView(ui.check("Keep the screen on while praying", settings.keepScreenOn) { settings.keepScreenOn = it })
        col.addView(ui.check("Vibrate on each bead", settings.haptics) { settings.haptics = it })
        col.addView(ui.heading("Preview"))
        col.addView(ui.body("The LORD is my shepherd; I shall not want. He maketh me to lie down in green pastures: he leadeth me beside the still waters. — Psalm 23:1–2"))
        return ui.scroll(col)
    }
}

class PrivacyScreen(m: MainActivity) : Screen(m) {
    override val title = "Privacy and disguise"
    override val tab = 5
    override val tip = "privacy"
    override fun build(): View {
        val col = ui.column()
        col.addView(ui.body("For places where faith must be kept private, KATHOLIKI can look like an ordinary calculator or notepad. It opens only after you enter your passcode:"))
        col.addView(ui.sub("• Calculator: type your number code, then press =.\n• Notepad: type your passphrase in the search box and press Search.\n\nThe passcode is stored only as a scrambled hash. Disguise hides the app; it does not encrypt your phone."))
        val modes = Disguise.modes
        col.addView(ui.choice("Disguise", modes.map { it.second }, modes.indexOfFirst { it.first == settings.disguise }.coerceAtLeast(0)) { i ->
            val mode = modes[i].first
            if (mode == "none") { Disguise.apply(m, "none"); m.refresh(); return@choice }
            setPasscode(mode == "calculator") {
                Disguise.apply(m, mode)
                settings.secureScreen = true
                ui.alert("Disguise on", "The app now appears as “${modes[i].second}”. Your launcher may take a moment to update. ${if (mode == "calculator") "Type your code and press = to open KATHOLIKI." else "Search for your passphrase to open KATHOLIKI."}")
                m.refresh()
            }
        })
        if (settings.disguise != "none") col.addView(ui.button("Change passcode", primary = false) { setPasscode(settings.disguise == "calculator") { ui.alert("Saved", "Your new passcode is set.") } })
        col.addView(ui.check("Hide content in recent apps and block screenshots", settings.secureScreen || settings.disguise != "none") { settings.secureScreen = it; m.restart() })
        col.addView(ui.check("Neutral notifications (no religious words)", settings.neutralNotifications || settings.disguise != "none") { settings.neutralNotifications = it })
        col.addView(ui.heading("Your data"))
        col.addView(ui.sub("KATHOLIKI has no ads, no tracking and no account. It goes online only when you tap Download for a Bible (from eBible.org). Everything else stays on this phone."))
        return ui.scroll(col)
    }

    private fun setPasscode(digitsOnly: Boolean, then: () -> Unit) {
        val box = ui.column(8)
        val a = ui.input(if (digitsOnly) "Number code (4+ digits)" else "Passphrase (4+ characters)", number = digitsOnly, password = !digitsOnly)
        val b = ui.input("Repeat it", number = digitsOnly, password = !digitsOnly)
        box.addView(a); box.addView(b)
        box.addView(ui.sub("Write it down somewhere safe. If you forget it, clear the app's data in Android settings (this also deletes your plans)."))
        ui.dialog().setTitle("Set passcode").setView(box).setPositiveButton("Save") { _, _ ->
            val x = a.text.toString(); val y = b.text.toString()
            when {
                Passcode.normalize(x) != Passcode.normalize(y) -> ui.alert("Not the same", "The two entries differ. Try again.")
                !Passcode.isAcceptable(x, digitsOnly) -> ui.alert("Too short", if (digitsOnly) "Use at least 4 digits." else "Use at least 4 characters.")
                else -> { settings.passcodeHash = Passcode.hash(x); Disguise.unlocked = true; then() }
            }
        }.setNegativeButton("Cancel", null).show()
    }
}

class SupportScreen(m: MainActivity) : Screen(m) {
    override val title = "Support and contact"
    override val tab = 5
    private var topic = 0
    override fun build(): View {
        val col = ui.column()
        col.addView(ui.body("Write to New Spark Productions at $EMAIL. Your email app opens with the message ready; nothing is sent until you press send."))
        val topics = listOf("Question", "Something isn't working", "Idea for a feature", "Content correction", "Other")
        col.addView(ui.choice("About", topics, topic) { topic = it })
        val msg = ui.input("Your message", multiLine = true)
        col.addView(msg)
        var details = true
        col.addView(ui.check("Add app version and Android version (helps with problems)", details) { details = it })
        col.addView(ui.buttons(
            ui.button("Write email") {
                val body = msg.text.toString() + if (details) "\n\n—\nKATHOLIKI ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}" else ""
                val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_EMAIL, arrayOf(EMAIL))
                    .putExtra(Intent.EXTRA_SUBJECT, "KATHOLIKI: ${topics[topic]}").putExtra(Intent.EXTRA_TEXT, body)
                m.awaitingResult = true
                runCatching { m.startActivity(i) }.onFailure { m.awaitingResult = false; ui.alert("No email app", "Please write to $EMAIL from any email app.") }
            },
            ui.button("Copy address", primary = false) {
                (m.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("email", EMAIL))
                ui.alert("Copied", EMAIL)
            },
        ))
        col.addView(ui.heading("Other ways"))
        col.addView(ui.item("Report a problem on GitHub", "github.com/newsparkproductions-19/NSP19-apps/issues") {
            m.awaitingResult = true
            runCatching { m.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/newsparkproductions-19/NSP19-apps/issues"))) }.onFailure { m.awaitingResult = false }
        })
        return ui.scroll(col)
    }

    companion object { const val EMAIL = "nsp2019@protonmail.com" }
}

class AboutScreen(m: MainActivity) : Screen(m) {
    override val title = "About"
    override val tab = 5
    override fun build(): View {
        val col = ui.column()
        col.addView(ui.title("KATHOLIKI ${BuildConfig.VERSION_NAME}"))
        col.addView(ui.body("A small, private companion for Catholic prayer and Scripture by New Spark Productions (NSP19). It is public domain: anyone may use, copy, change and share it, free of charge. No ads, no tracking, no account."))
        col.addView(ui.item("Terms and conditions", "Public domain dedication, privacy, content licences, disclaimers") { m.push(TermsScreen(m)) })
        col.addView(ui.heading("Texts included"))
        col.addView(ui.sub("• King James Version with Apocrypha — public domain (text from eBible.org). In the United Kingdom the KJV is under Crown letters patent.\n" +
            "• Haydock Catholic Bible Commentary, Rev. George Leo Haydock, 1859 edition — public domain.\n" +
            "• Catena Aurea, St Thomas Aquinas, tr. under J. H. Newman, 1841–45 — public domain (CrossWire SWORD module by Tom Lemmens).\n" +
            "• JPS Tanakh (1917) and Weymouth New Testament (1903) — public domain.\n" +
            "• Berean Standard Bible — dedicated to the public domain (2023).\n" +
            "• The Imitation of Christ (Benham, 1886), Spiritual Exercises (Mullan, 1914), Catechism of St Pius X (Hagan, 1910) — public domain.\n" +
            "• Book outlines from the Berean Standard Bible — public domain.\n" +
            "• Prayers and litanies in traditional public-domain English translations.\n" +
            "• Downloaded Bibles come from eBible.org; each keeps its own licence, shown where you download it.\n" +
            "Books you add yourself stay on your phone and are your responsibility."))
        col.addView(ui.heading("Not medical advice"))
        col.addView(ui.sub(Fasting.SAFETY + "\n\n" + Diet.NOTE))
        return ui.scroll(col)
    }
}


/** Opens any library item in the right reader. */
fun openItem(m: MainActivity, item: Library.Item) {
    when {
        item.isBible -> { m.settings.bibleId = "lib:${item.id}"; val b = m.library.bible(item); m.push(BibleScreen(m, b.books.firstOrNull()?.code ?: "GEN", b.books.firstOrNull()?.firstChapter ?: 1, 0, b)) }
        item.isCommentary -> m.push(CommentaryBooksScreen(m, item))
        item.isPdf -> m.push(PdfScreen(m, item, 1))
        else -> m.push(DocScreen(m, item))
    }
}

/** A downloaded commentary: choose a book and chapter to read its notes. */
class CommentaryBooksScreen(m: MainActivity, private val item: Library.Item) : Screen(m) {
    override val title = item.title
    override val tab = 1
    override val action get() = "⋮" to { bookOptions(m, item) }
    override fun build(): View {
        val col = ui.column()
        val c = m.library.commentary(item)
        val bible = Bible.bundled(m)
        bible.books.filter { c.covers(it.code) }.forEach { b ->
            col.addView(ui.item(b.name, "${b.chapters} chapters") {
                ui.dialog().setTitle(b.name).setItems((b.firstChapter..b.lastChapter).map { "Chapter $it" }.toTypedArray()) { _, i ->
                    m.push(CommentaryScreen(m, c, b.code, b.firstChapter + i, b.name))
                }.show()
            })
        }
        if (item.about.isNotEmpty()) { col.addView(ui.space()); col.addView(ui.sub(item.about)) }
        return ui.scroll(col)
    }
}


/** Terms and conditions (Help section). */
class TermsScreen(m: MainActivity) : Screen(m) {
    override val title = "Terms and conditions"
    override val tab = 5
    override val reading = true
    override fun build(): View {
        val col = readerColumn(m)
        val sec = ui.sections("terms", col)
        fun part(title: String, text: String) = sec.add(title).addView(ui.body(text))
        part("1. Public domain", "KATHOLIKI is released into the public domain under The Unlicense. Anyone may use, copy, change, translate, publish and share the app and its source code, in any way, without asking and without paying. New Spark Productions (NSP19) does not use KATHOLIKI for any commercial purpose: it has no ads, no in-app purchases, no paid features and no data collection.")
        part("2. No warranty", "The app is given freely, as it is, without any warranty. We try hard to make it correct and reliable, but we cannot promise it will be free of mistakes, and we are not responsible for any loss that comes from using it. Always check important texts against an approved edition.")
        part("3. Texts inside the app", "The Bibles, commentaries, outlines, prayers and books that come with the app are public-domain works (see About for the list). Our own texts (verse lists, fasting and diet notes, help) are public domain too.")
        part("4. Texts you download", "Bibles, books and meditations you download from eBible.org, CrossWire, Project Gutenberg, escriva.org and catholic-daily-reflections.com keep their own licences, shown before you download. Some are for personal, non-commercial use only (for example escriva.org and My Catholic Life! texts): please respect those terms, and do not copy them out of the app for other uses. The daily readings follow the USCCB calendar; their official text is on the USCCB website.")
        part("5. Your own files", "Books and Bibles you add stay on your phone. You are responsible for having the right to use them.")
        part("6. Privacy", "KATHOLIKI has no account, no ads and no tracking. Your plans, notes, prayers and settings never leave your phone. The app uses the internet only when you ask it to: to download a Bible, book or list, or to load the day's readings and reflection. Crash reports are kept on your phone and sent only if you choose to email them.")
        part("7. Disguise mode", "The calculator and notepad disguise hides the app's icon and needs your passcode to open. It is a help for discretion, not encryption or a guarantee of safety. If you forget the passcode, clearing the app's data in Android settings resets it (and deletes your plans and notes).")
        part("8. Health", "Fasting timetables and diet plans are for spiritual practice, not medical advice. Do not fast if you are ill, pregnant or breastfeeding, under 18, elderly or frail, or have diabetes or an eating disorder, and ask a doctor if unsure. The Church does not require fasting from those for whom it would be harmful (canon 1252).")
        part("9. Faith content", "KATHOLIKI is an independent project, not an official publication of the Catholic Church or any bishops' conference. For official texts, use editions approved by the Church.")
        part("10. Contact", "Questions or corrections: ${SupportScreen.EMAIL}. These terms may be updated with new versions of the app.")
        return readerFrame(m, sec.attach(ui.scroll(col)))
    }
}
