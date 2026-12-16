/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.LinearLayout
import com.nsp.katholiki.core.Day
import com.nsp.katholiki.core.Lectionary
import com.nsp.katholiki.data.Bible
import com.nsp.katholiki.data.Readings
import java.text.DateFormat

/** Opens a web page in the phone's browser (stays unlocked while away). */
fun openWeb(m: MainActivity, url: String) {
    m.awaitingResult = true
    runCatching { m.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.onFailure { m.awaitingResult = false; m.ui.alert("No browser", url) }
}

/** The text of a lectionary citation from [bible], verse by verse, or "" if the Bible lacks it. */
fun lectionaryText(bible: Bible, citation: String): String {
    val sb = StringBuilder()
    for (sp in Lectionary.parse(citation)) {
        for (c in sp.c1..sp.c2) {
            val from = if (c == sp.c1) sp.v1 else 1
            val to = if (c == sp.c2) sp.v2 else 999
            bible.chapter(sp.book, c).filter { (v, _) -> v in from..to }.forEach { (v, t) ->
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(if (sp.c1 != sp.c2) "$c:$v " else "$v ").append(Bible.plain(t))
            }
        }
    }
    return sb.toString()
}

/** The Mass readings and the daily reflection for any day, with day-by-day navigation. */
class ReadingsScreen(m: MainActivity, private var day: Day = Day.today()) : Screen(m) {
    override val title = "Daily readings"
    override val tab = 8
    override val tip = "readings"
    override val reading = true
    override val action get() = "⋮" to { menu() }
    private var data: Readings.Day_? = null
    private var reflection: Readings.Reflection? = null
    private var reflectionsLoaded = false
    private var error: String? = null
    private var loading = false

    override fun build(): View {
        val outer = LinearLayout(m).apply { orientation = LinearLayout.VERTICAL }
        // sticky date bar: never scrolls away
        outer.addView(ui.row().apply {
            setPadding(ui.dp(8), ui.dp(4), ui.dp(8), ui.dp(4)); setBackgroundColor(ui.p.surface)
            addView(ui.button("‹", primary = false) { go(day - 1) })
            addView(ui.text(formatDay(day, DateFormat.MEDIUM) + " ▾", ui.textSp - 2, ui.p.accent, bold = true).apply {
                gravity = android.view.Gravity.CENTER; background = ui.dropdownBackground(); setPadding(ui.dp(8), ui.dp(10), ui.dp(8), ui.dp(10)); setOnClickListener { pickDate() }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(ui.button("›", primary = false) { go(day + 1) })
        })
        val col = readerColumn(m)
        val d = data ?: Readings.cached(m, day).also { data = it }
        if (d == null) {
            if (error != null) {
                col.addView(ui.body(error!!))
                col.addView(ui.buttons(ui.button("Try again") { error = null; m.refresh() }, ui.button("Open on USCCB", primary = false) { openWeb(m, Readings.url(day)) }))
            } else {
                col.addView(ui.body("Loading the readings…"))
                load()
            }
        } else {
            col.addView(ui.title(d.title))
            col.addView(ui.sub("Readings: USCCB lectionary · text: ${m.bible.name}"))
            d.readings.forEach { r ->
                val text = lectionaryText(m.bible, r.citation).ifEmpty { lectionaryText(Bible.bundled(m), r.citation) }
                val card = ui.card(ui.heading(r.name), ui.text(r.citation, ui.textSp - 2, ui.p.sub, bold = true))
                card.addView(ui.body(text.ifEmpty { "This passage is not in the Bibles on your phone. Tap below to read it on the USCCB site." })
                    .apply { setPadding(0, ui.dp(6), 0, ui.dp(6)) })
                card.addView(ui.text("Read on USCCB ›", ui.textSp - 3, ui.p.accent).apply { setOnClickListener { openWeb(m, r.link.ifEmpty { d.url }) } })
                card.setOnLongClickListener { share("${d.title}\n${r.name}: ${r.citation}\n\n$text"); true }
                col.addView(card)
            }
        }
        // daily reflection
        col.addView(ui.heading("Daily reflection"))
        val refl = reflection
        when {
            refl != null -> {
                col.addView(ui.title(refl.title))
                @Suppress("DEPRECATION")
                val html = if (android.os.Build.VERSION.SDK_INT >= 24) android.text.Html.fromHtml(refl.html, android.text.Html.FROM_HTML_MODE_LEGACY) else android.text.Html.fromHtml(refl.html)
                col.addView(ui.body(html.trimEnd()).apply { movementMethod = android.text.method.LinkMovementMethod.getInstance() })
                col.addView(ui.text("Open on catholic-daily-reflections.com ›", ui.textSp - 3, ui.p.accent).apply { setPadding(0, ui.dp(8), 0, 0); setOnClickListener { openWeb(m, refl.link) } })
                col.addView(ui.sub(Readings.REFLECTION_CREDIT))
            }
            reflectionsLoaded -> col.addView(ui.sub("No reflection for this day in the feed (it keeps about ten days). Older and later ones are on the website.").apply {
                setOnClickListener { openWeb(m, "https://catholic-daily-reflections.com/") }
            })
            else -> col.addView(ui.sub("Loading…"))
        }
        outer.addView(readerFrame(m, ui.scroll(col)), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        return outer
    }

    private fun load() {
        if (loading) return
        loading = true
        val target = day
        m.background({ Readings.forDay(m, target) to runCatching { Readings.reflections(m) }.getOrNull() }) { r ->
            loading = false
            if (target != day) return@background
            r.onSuccess { (d, list) -> data = d; reflectionsLoaded = list != null; reflection = list?.let { Readings.reflectionFor(it, day) } }
                .onFailure { error = (it.message ?: "Could not load the readings.") + "\nThe readings need an internet connection the first time; after that they stay on your phone." }
            m.refresh()
        }
    }

    private fun go(d: Day) { day = d; data = null; reflection = null; reflectionsLoaded = false; error = null; m.refresh() }

    private fun pickDate() = DatePickerDialog(m, { _, y, mo, dd -> go(Day.of(y, mo + 1, dd)) }, day.year, day.month - 1, day.dayOfMonth).show()

    private fun share(text: String) {
        m.awaitingResult = true
        runCatching { m.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share")) }
    }

    private fun menu() {
        val opts = listOf("Today", "Choose a date…", "Reload", "Open on USCCB (official text)", "Choose Bible for the readings", "Reading options")
        ui.dialog().setItems(opts.toTypedArray()) { _, i ->
            when (i) {
                0 -> go(Day.today())
                1 -> pickDate()
                2 -> { data = null; m.background({ Readings.forDay(m, day, refresh = true) to runCatching { Readings.reflections(m, refresh = true) }.getOrNull() }) { r ->
                    r.onSuccess { (d, l) -> data = d; reflectionsLoaded = l != null; reflection = l?.let { Readings.reflectionFor(it, day) } }.onFailure { error = it.message }; m.refresh() } }
                3 -> openWeb(m, Readings.url(day))
                4 -> m.push(BiblesScreen(m))
                else -> readingOptions(m)
            }
        }.show()
    }
}
