/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.view.View
import android.widget.LinearLayout

/** Short tips shown at the top of each page until dismissed, and the full guide in Help. */
object Tutorials {
    data class Tip(val key: String, val title: String, val text: String)

    val TIPS = listOf(
        Tip("today", "Your day at a glance", "The Today tab gathers the day's Mass readings, verse, reading plan, Rosary, spiritual reading, fasting and menu. Tap a card to open it. Hold any card (or tap “Customise this page”) to choose and order the cards."),
        Tip("readings", "Daily readings", "The Mass readings of any day, from the USCCB calendar, shown in your chosen Bible, with the daily Gospel reflection below. Use ‹ › or tap the date to move between days. Hold a reading to share it. “Read on USCCB” opens the official text."),
        Tip("bible", "Reading the Bible", "The bar at the top stays put: tap the book, chapter or verse to jump, the Bible name to change translation, and ⋮ for commentaries, the book outline, search and more. Tap Aa (bottom right) for reading options and eye comfort; hold it for full screen."),
        Tip("plans", "Reading plans", "Plan to read the Bible, the Catechism or any book in any number of days, even several books side by side. Hold a plan for options: reminder time, rename, start date, duplicate, export or delete."),
        Tip("plan", "Inside a plan", "Use the Month dropdown, ‹ ›, Today, Next unread or Go to date to move around. Tick a day when you've read it; hold a day to mark everything up to it. If you fall behind, “Catch up” spreads the rest from today without changing your start date."),
        Tip("builder", "Making a plan", "Choose what to read, how many tracks to read side by side, how long, the start date (any date, past or future), rest days and a daily reminder. Then tap Create plan."),
        Tip("pray", "Prayers", "Open a category from the dropdown, or search. Hold a prayer to add it to favourites, copy, share or edit it. Add your own prayers at the bottom."),
        Tip("rosary", "The Digital Rosary", "Tap the beads or Next to move through the Rosary. The mysteries for today are chosen for you; change them at the top. Scripture for each mystery is shown with it."),
        Tip("books", "Books", "Each book gives you a portion for each day; use ‹ › to see other days. Choose which books have daily portions, hold a book for options (daily portion, reading plan, Today tab), and download The Way or classic books for free."),
        Tip("meditations", "Meditations", "Download the works of St Josemaría Escrivá in your language, read the meditation for today, or add your own meditation books with + Add."),
        Tip("more", "More", "Fasting timetables, the Biblical diet, your library, downloads and calendar export are here, along with any tabs you have hidden."),
        Tip("library", "My library", "Everything you've added or downloaded, by kind. Tap to open; hold for options such as rename, move, daily portion or reading plan."),
        Tip("downloads", "Downloading", "Bibles in about 1,300 languages, CrossWire's library and Escrivá's works. Everything is downloaded only when you tap, then works offline."),
        Tip("fasting", "Fasting", "Tick the fasts you keep each year, or start a fast (Daniel, Esther, 40 days or your own). Read the safety notes first: fasting is not for everyone."),
        Tip("settings", "Settings", "Colours (with a colour wheel and gradients), tabs, the Today tab, reading options, Bibles, reminders, privacy, tutorials and help."),
        Tip("privacy", "Privacy and disguise", "Make KATHOLIKI look like a calculator or notepad that opens only with your passcode. Write the passcode down somewhere safe."),
    )

    fun tip(key: String) = TIPS.firstOrNull { it.key == key }

    /** The tip banner for [key], or null if tips are off or this one was dismissed. */
    fun banner(m: MainActivity, key: String?): View? {
        val s = m.settings
        if (key == null || !s.tutorials || key in s.seenTips) return null
        val t = tip(key) ?: return null
        val ui = m.ui
        return ui.card(
            ui.text("💡 ${t.title}", ui.textSp - 1, ui.p.accent, bold = true),
            ui.text(t.text, ui.textSp - 2, ui.p.text).apply { setPadding(0, ui.dp(4), 0, ui.dp(6)) },
            ui.buttons(
                ui.button("Got it") { s.seenTips = s.seenTips + key; m.refresh() },
                ui.button("Turn off tips", primary = false) { s.tutorials = false; m.refresh() },
            ),
        ).apply {
            background = ui.rounded(Ui.withAlpha(ui.p.accent, 26), s.cornerRadius, Ui.withAlpha(ui.p.accent, 90))
            (layoutParams as? LinearLayout.LayoutParams)?.setMargins(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(4))
        }
    }

    /** The first-run tour: a few short pages with Back, Next and Skip. */
    fun tour(m: MainActivity, onDone: () -> Unit = {}) {
        val pages = listOf(
            "Welcome to KATHOLIKI" to "A small, private companion for prayer and Scripture. Everything works offline, with no ads and no account.",
            "Tabs" to "Today, Daily readings, Bible, Plans, Pray, Books, More and Settings. Hold any tab to reorder or hide tabs; hidden tabs move to More.",
            "Dropdowns and menus" to "Tinted boxes with ▾ open a list. ⋮ opens more options. Long pages have “Go to section” at the top, and their sections open and close.",
            "Hold for options" to "Hold a card, plan, day, prayer or book to see what else you can do with it.",
            "Make it yours" to "Settings has colours, a colour wheel and gradients, text size, eye comfort, reminders and a calculator or notepad disguise.",
            "Help is always here" to "Short tips appear at the top of each page the first time. Turn them off, or read the full guide, in Settings → Help → Tutorials.",
        )
        var i = 0
        fun show() {
            val (title, text) = pages[i]
            val d = m.ui.dialog().setTitle("${i + 1}/${pages.size} · $title").setMessage(text).setCancelable(false)
            if (i < pages.size - 1) d.setPositiveButton("Next") { _, _ -> i++; show() } else d.setPositiveButton("Start") { _, _ -> onDone() }
            if (i > 0) d.setNeutralButton("Back") { _, _ -> i--; show() }
            if (i < pages.size - 1) d.setNegativeButton("Skip") { _, _ -> onDone() }
            d.show()
        }
        show()
    }
}

/** Help → Tutorials: every guide in one place, and the switches for tips, tour and welcome. */
class TutorialsScreen(m: MainActivity) : Screen(m) {
    override val title = "Tutorials"
    override val tab = 5
    override fun build(): View {
        val col = ui.column()
        col.addView(ui.check("Show a tip at the top of each page", settings.tutorials) { settings.tutorials = it })
        col.addView(ui.check("Welcome animation when the app opens", settings.welcomeAnimation) { settings.welcomeAnimation = it })
        col.addView(ui.input("Your name for the welcome (optional)", settings.userName).apply { addTextChangedListener(watch { settings.userName = it }) })
        col.addView(ui.buttons(
            ui.button("Show all tips again", primary = false) { settings.seenTips = emptySet(); settings.tutorials = true; ui.alert("Tips", "Tips will show again on each page.") },
            ui.button("Take the tour") { Tutorials.tour(m) },
        ))
        val sec = ui.sections("tutorials", col)
        val body = sec.add("All guides")
        Tutorials.TIPS.forEach { t -> body.addView(ui.item(t.title, t.text.take(90) + "…") { ui.alert(t.title, t.text) }) }
        val faq = sec.add("Questions", open = false)
        listOf(
            "Where are my downloads?" to "In More → My library, sorted by kind. Bibles also appear in the Bible button; commentaries under ⋮ in the Bible.",
            "Do I need the internet?" to "No, except to download texts and to load each day's readings and reflection once.",
            "How do I get my tabs back?" to "Open More → Hidden tabs and hold a tab, or go to Settings → Tabs.",
            "I forgot my disguise passcode." to "Clear the app's data in Android settings. This also deletes your plans and notes.",
            "Text too small or too bright?" to "Tap Aa while reading: text size, spacing, warm light, dimming and night mode.",
        ).forEach { (q, a) -> faq.addView(ui.item(q) { ui.alert(q, a) }) }
        return sec.attach(ui.scroll(col))
    }
}
