/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.SuperscriptSpan
import android.view.View
import android.widget.LinearLayout
import com.nsp.katholiki.core.Day
import com.nsp.katholiki.core.Diet
import com.nsp.katholiki.core.Fasting
import com.nsp.katholiki.core.Liturgy
import com.nsp.katholiki.core.PlanEngine
import com.nsp.katholiki.core.Ref
import com.nsp.katholiki.data.Bible
import com.nsp.katholiki.data.PlanStore
import com.nsp.katholiki.data.Verses
import java.text.DateFormat
import java.util.Calendar

fun formatDay(day: Day, style: Int = DateFormat.FULL): String {
    val c = Calendar.getInstance().apply { clear(); set(day.year, day.month - 1, day.dayOfMonth) }
    return DateFormat.getDateInstance(style).format(c.time)
}

/** Today: the verse of the day, today's plan readings, the Rosary mysteries, fasting and the day's menu. */
class TodayScreen(m: MainActivity) : Screen(m) {
    override val title = "Today"
    override val tab = 0
    override val tip = "today"
    private var prefetched = false

    override fun build(): View {
        val today = Day.today()
        val col = ui.column()
        // header: date, season and an optional greeting, on a gradient if chosen
        val header = ui.column(if (settings.gradientCards) 16 else 0)
        if (settings.gradientCards && ui.p.name != "grey") {
            header.background = android.graphics.drawable.GradientDrawable(Ui.gradientOrientation(settings.gradientAngle), intArrayOf(ui.p.accent, settings.gradientEnd)).apply { cornerRadius = ui.dp(settings.cornerRadius).toFloat() }
        }
        val hc = if (settings.gradientCards && ui.p.name != "grey") ui.onBar(ui.p.text) else ui.p.text
        if (settings.greeting.isNotBlank()) header.addView(ui.text(settings.greeting, ui.textSp - 1, hc))
        header.addView(ui.text(formatDay(today), ui.textSp + 4, hc, bold = true).apply { setPadding(0, ui.dp(4), 0, ui.dp(2)) })
        header.addView(ui.text(seasonName(today), ui.textSp - 3, if (hc == ui.p.text) ui.p.sub else hc))
        col.addView(header)
        col.addView(ui.space(10))
        val hidden = settings.hiddenCards
        settings.homeCards.filter { it !in hidden }.forEach { id ->
            val card = runCatching { card(id, today) }.getOrNull() ?: return@forEach
            card.setOnLongClickListener { m.push(HomeScreenSettings(m)); true }
            if (settings.compactHome) card.setPadding(ui.dp(10), ui.dp(6), ui.dp(10), ui.dp(6))
            col.addView(card)
        }
        col.addView(ui.text("Customise this page", ui.textSp - 3, ui.p.accent).apply {
            setPadding(0, ui.dp(8), 0, ui.dp(8)); setOnClickListener { m.push(HomeScreenSettings(m)) }
        })
        return ui.scroll(col)
    }

    private fun card(id: String, today: Day): View? = when (id) {
        "readings" -> {
            val d = com.nsp.katholiki.data.Readings.cached(m, today)
            if (d == null) prefetch(today)
            ui.card(ui.heading("Daily Mass readings"), ui.body(d?.title ?: "Tap to open today's readings."),
                ui.sub(d?.readings?.joinToString("\n") { "${it.name}: ${it.citation}" } ?: "Needs internet the first time each day.")) { m.showTab(8) }
        }
        "reflection" -> {
            val r = runCatching { java.io.File(m.filesDir, "readings/reflections.xml").takeIf { it.exists() }?.readText()?.let { com.nsp.katholiki.data.Readings.parseFeed(it) } }.getOrNull()
                ?.let { com.nsp.katholiki.data.Readings.reflectionFor(it, today) }
            ui.card(ui.heading("Daily reflection"), ui.body(r?.title ?: "Today's Gospel reflection"), ui.sub("catholic-daily-reflections.com")) { m.showTab(8) }
        }
        "book" -> todaysBookReading(m)?.let { (item, i, t) ->
            ui.card(ui.heading("Spiritual reading for today"), ui.body(t), ui.sub(item.title)) { openPortion(m, item, i) }
        }
        "verse" -> Verses.referenceFor(today).let { ref ->
            Ref.parse(ref)?.let { r ->
                val text = m.bible.passage(r.book, r.chapter, r.verseFrom, r.verseTo).ifEmpty { Bible.bundled(m).passage(r.book, r.chapter, r.verseFrom, r.verseTo) }
                ui.card(ui.heading("Verse of the day"), ui.body("“$text”"), ui.sub("— $ref")) { m.push(BibleScreen(m, r.book, r.chapter, r.verseFrom)) }
            }
        }
        "plan" -> planCard(today)
        "rosary" -> Liturgy.mysteriesFor(today).let { set -> ui.card(ui.heading("Holy Rosary"), ui.body("Today: the ${set.title} Mysteries")) { m.push(RosaryScreen(m, set)) } }
        "meditation" -> todaysMeditation(m)?.let { (item, i, t) -> ui.card(ui.heading("Meditation for today"), ui.body(t), ui.sub(item.title)) { m.push(SectionScreen(m, item, i)) } }
            ?: ui.card(ui.heading("Meditations"), ui.body("Download a book by St Josemaría Escrivá or add your own for a daily meditation.")) { m.push(MeditationsScreen(m)) }
        "fasting" -> {
            val fasts = fastDays(m, today.year) + fastDays(m, today.year + 1)
            val todayFast = fasts.firstOrNull { it.day == today }
            val next = fasts.firstOrNull { it.day > today }
            ui.card(ui.heading("Fasting"),
                ui.body(todayFast?.let { "Today: ${it.rule.title}${if (it.note.isNotEmpty()) " (${it.note})" else ""}" } ?: "No fast or abstinence today."),
                ui.sub(next?.let { "Next: ${formatDay(it.day, DateFormat.MEDIUM)} — ${it.rule.title}" } ?: "")) { m.push(FastingScreen(m)) }
        }
        "menu" -> {
            val fasts = fastDays(m, today.year) + fastDays(m, today.year + 1)
            val style = runCatching { Diet.Style.valueOf(settings.dietStyle) }.getOrDefault(Diet.Style.BIBLICAL)
            val menu = Diet.plan(style, today, 1, fasts.associate { it.day to it.rule }, settings.meatlessFridays).first()
            val lines = Diet.Meal.values().mapNotNull { meal -> menu.meals[meal]?.let { "${meal.name.lowercase().replaceFirstChar { c -> c.uppercase() }}: ${it.name}" } }
            ui.card(ui.heading("Today's menu · ${style.title}"), ui.body(lines.joinToString("\n").ifEmpty { "Fasting today." }), ui.sub(menu.note)) { m.push(DietScreen(m)) }
        }
        "season" -> {
            val y = today.year
            val feasts = listOf("Ash Wednesday" to Liturgy.ashWednesday(y), "Palm Sunday" to Liturgy.palmSunday(y), "Easter Sunday" to Liturgy.easter(y),
                "Pentecost" to Liturgy.pentecost(y), "First Sunday of Advent" to Liturgy.firstSundayOfAdvent(y), "Christmas" to Day.of(y, 12, 25),
                "Ash Wednesday" to Liturgy.ashWednesday(y + 1), "Easter Sunday" to Liturgy.easter(y + 1)).filter { it.second >= today }.sortedBy { it.second }.take(3)
            ui.card(ui.heading(seasonName(today)), ui.body(feasts.joinToString("\n") { (n, d) ->
                val days = d - today
                "$n: ${formatDay(d, DateFormat.MEDIUM)}${if (days == 0) " (today)" else " (in $days days)"}"
            }))
        }
        "prayer" -> com.nsp.katholiki.data.Prayers.all.let { all ->
            val p = all[(today.epochDay % all.size).toInt().let { if (it < 0) it + all.size else it }]
            ui.card(ui.heading("A prayer for today · ${p.title}"), ui.body(p.text.lineSequence().take(6).joinToString("\n") + if (p.text.lines().size > 6) "…" else "")) { m.push(PrayerScreen(m, p)) }
        }
        else -> null
    }

    private fun prefetch(day: Day) {
        if (prefetched) return
        prefetched = true
        m.background({ com.nsp.katholiki.data.Readings.forDay(m, day).also { runCatching { com.nsp.katholiki.data.Readings.reflections(m) } } }) { r ->
            if (r.isSuccess && m.isTopScreen(this)) m.refresh()
        }
    }

    private fun planCard(today: Day): View {
        val saved = settings.currentPlan?.let { m.plans.load(it) }
            ?: return ui.card(ui.heading("Reading plan"), ui.body("Make your own plan for the Bible, the Catechism or any book you add."), ui.button("Create a plan") { m.push(PlanBuilderScreen(m)) })
        val day = saved.firstUnread
        val card = ui.card(ui.heading("Reading plan · ${saved.plan.name}"))
        if (day == null) { card.addView(ui.body("Finished. Thanks be to God!")); return card }
        val due = saved.plan.planDayOf(today)
        if (due < 1) { card.addView(ui.body("Starts ${formatDay(saved.plan.start, DateFormat.MEDIUM)}.")) }
        card.addView(ui.text("Day $day · ${formatDay(saved.plan.dateOf(day), DateFormat.MEDIUM)}" + when {
            due >= 1 && day < due -> " · ${due - day} days behind"
            day > due && due >= 1 -> " · ahead of schedule"
            else -> ""
        }, ui.textSp - 2, ui.p.sub))
        saved.plan.days[day]?.forEach { seg ->
            card.addView(ui.item(PlanEngine.label(saved.plan, seg)) { openReading(m, saved.plan.streams[seg.stream].units[seg.from].ref) })
        }
        card.addView(ui.buttons(ui.button("Mark day $day as read") {
            m.plans.save(saved.copy(done = saved.done + day)); m.refresh()
        }, ui.button("Open plan", primary = false) { m.push(PlanScreen(m, saved.plan.id)) }))
        return card
    }

    private fun seasonName(day: Day) = when (Liturgy.season(day)) {
        Liturgy.Season.ADVENT -> "Season of Advent"
        Liturgy.Season.CHRISTMAS -> "Christmas season"
        Liturgy.Season.LENT -> "Season of Lent"
        Liturgy.Season.TRIDUUM -> "The Easter Triduum"
        Liturgy.Season.EASTER -> "Easter season"
        Liturgy.Season.ORDINARY -> "Ordinary Time"
    }
}

/** Fast days the reader chose, for one year, merged. */
fun fastDays(m: MainActivity, year: Int): List<Fasting.FastDay> =
    Fasting.merge(m.settings.fastKinds.mapNotNull { runCatching { Fasting.Kind.valueOf(it) }.getOrNull() }
        .filter { it !in listOf(Fasting.Kind.DANIEL_21, Fasting.Kind.ESTHER_3, Fasting.Kind.NINEVEH_1, Fasting.Kind.FORTY_DAYS, Fasting.Kind.CUSTOM) }
        .flatMap { Fasting.schedule(it, year) } + m.settings.customFasts.filter { it.day.year == year })

/** Opens a plan reading: "kjva:GEN.1", "lib:<id>:<section>", "lib:<id>:GEN.1", "lib:<id>:p3" or "ccc:12". */
fun openReading(m: MainActivity, ref: String) {
    val parts = ref.split(':')
    when (parts[0]) {
        "ccc" -> m.ui.alert("Catechism §${parts.getOrNull(1)}", "Read paragraph ${parts.getOrNull(1)} in your copy of the Catechism. If you added the Catechism as a book in Library, open it there.")
        "lib" -> {
            val item = m.library.items().firstOrNull { it.id == parts.getOrNull(1) } ?: return m.ui.alert("Book not found", "This book was removed from your library.").let { }
            val target = parts.getOrNull(2) ?: ""
            when {
                item.isBible -> {
                    val (book, ch) = target.split('.').let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: 1) }
                    m.settings.bibleId = "lib:${item.id}"
                    m.push(BibleScreen(m, book, ch, 0, m.library.bible(item)))
                }
                item.isPdf -> m.push(PdfScreen(m, item, target.removePrefix("p").toIntOrNull() ?: 1))
                else -> m.push(SectionScreen(m, item, target.toIntOrNull() ?: 0))
            }
        }
        else -> {
            val (book, ch) = parts.getOrElse(1) { "GEN.1" }.split('.').let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: 1) }
            m.push(BibleScreen(m, book, ch))
        }
    }
}

/** Reads one chapter of a Bible, with chapter and book navigation and commentary. */
class BibleScreen(
    m: MainActivity,
    private var book: String = m.settings.lastBook,
    private var chapter: Int = m.settings.lastChapter,
    private val highlight: Int = 0,
    private val bible: Bible = m.bible,
) : Screen(m) {
    override val title: String get() = "${bible.book(book)?.name ?: book} $chapter"
    override val tab = 1
    override val tip = "bible"
    override val reading = true
    override val action get() = "⋮" to { bibleMenu() }

    override fun build(): View {
        val info = bible.book(book) ?: bible.books.firstOrNull()?.also { book = it.code; chapter = it.firstChapter }
        if (info == null) return ui.column().apply { addView(ui.body("This Bible has no books.")) }
        chapter = chapter.coerceIn(info.firstChapter, info.lastChapter)
        settings.lastBook = book; settings.lastChapter = chapter
        val col = readerColumn(m)
        // the navigation bar stays on top while the text scrolls
        val nav = ui.row().apply {
            setPadding(ui.dp(6), ui.dp(2), ui.dp(4), ui.dp(2)); setBackgroundColor(ui.p.surface)
            fun chip(label: String, weight: Float, click: () -> Unit) = ui.text(label, ui.textSp - 3, ui.p.accent, bold = true).apply {
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8)); background = ui.dropdownBackground(); setOnClickListener { click() }
            }.also { addView(it, (if (weight > 0) LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight) else LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)).apply { setMargins(ui.dp(2), ui.dp(3), ui.dp(2), ui.dp(3)) }) }
            chip("${info.name} ▾", 1.4f) { pickBook() }
            chip("Ch $chapter ▾", 0f) { pickChapter(info) }
            chip("v ▾", 0f) { pickVerse(info) }
            chip(bibleShort(bible.name) + " ▾", 1f) { pickBible() }
            chip("⋮", 0f) { bibleMenu() }
        }
        val verses = bible.chapter(book, chapter)
        val text = ui.body(render(verses)).apply { setPadding(0, ui.dp(8), 0, ui.dp(8)) }
        col.addView(text)
        col.addView(ui.buttons(
            ui.button("‹ Previous", primary = false) { move(-1) },
            ui.button("Next ›") { move(1) },
            ui.button("More ⋮", primary = false) { bibleMenu() },
        ))
        val sv = ui.scroll(col)
        val frame = LinearLayout(m).apply {
            orientation = LinearLayout.VERTICAL
            addView(nav)
            addView(View(m).apply { setBackgroundColor(ui.p.divider) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(1)))
            addView(readerFrame(m, sv, bible = true), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        // jump to the chosen verse once the text is laid out
        verseOffsets[highlight]?.let { off ->
            text.post {
                val layout = text.layout ?: return@post
                sv.scrollTo(0, (text.top + layout.getLineTop(layout.getLineForOffset(off)) - ui.dp(12)).coerceAtLeast(0))
            }
        }
        return frame
    }

    private val outlines get() = com.nsp.katholiki.data.Outlines.get(m)

    private fun bibleShort(name: String) = name.substringBefore(" (").substringBefore(":").let { if (it.length > 14) it.split(' ').filter { w -> w.isNotEmpty() }.joinToString("") { w -> w.take(1) } else it }

    /** Everything that used to sit below the text: commentaries, outline, search, options. */
    private fun bibleMenu() {
        val info = bible.book(book) ?: return
        val notes = m.commentaries.filter { it.covers(book) }
        val items = ArrayList<Pair<String, () -> Unit>>()
        notes.forEach { c -> items += "Commentary: ${c.name}" to { m.push(CommentaryScreen(m, c, book, chapter, info.name)) } }
        if (outlines.book(book).isNotEmpty()) items += "Outline of ${info.name}" to { m.push(OutlineScreen(m, book, info.name, bible)) }
        items += "Search the Bible" to { m.push(SearchScreen(m, bible)) }
        items += "Previous chapter" to { move(-1) }
        items += "Next chapter" to { move(1) }
        items += "Change Bible" to { pickBible() }
        items += "Daily readings" to { m.showTab(8) }
        items += "Reading options and eye comfort" to { readingOptions(m, bible = true) }
        items += "Copy this chapter" to {
            val t = "${info.name} $chapter (${bible.name})\n" + bible.chapter(book, chapter).filter { it.first > 0 }.joinToString(" ") { "${it.first} ${Bible.plain(it.second)}" }
            (m.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("chapter", t))
        }
        items += "Bibles and languages" to { m.push(BiblesScreen(m)) }
        ui.dialog().setTitle("${info.name} $chapter").setItems(items.map { it.first }.toTypedArray()) { _, i -> items[i].second() }.show()
    }
    private val verseOffsets = HashMap<Int, Int>()

    private fun headings(sb: SpannableStringBuilder, list: List<com.nsp.katholiki.data.Outlines.Entry>?) {
        list?.sortedBy { it.level }?.forEach { e ->
            if (sb.isNotEmpty() && sb.last() != '\n') sb.append("\n")
            if (sb.isNotEmpty()) sb.append("\n")
            val s = sb.length
            sb.append(e.title).append("\n")
            sb.setSpan(StyleSpan(Typeface.BOLD), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(RelativeSizeSpan(if (e.level <= 1) 1.12f else if (e.level == 2) 1.0f else 0.9f), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(ForegroundColorSpan(if (e.level <= 2) ui.p.accent else ui.p.sub), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun pickVerse(info: Bible.BookInfo) {
        val n = info.verses.getOrElse(chapter - info.firstChapter) { 0 }
        if (n <= 0) return
        ui.dialog().setTitle("${info.name} $chapter").setItems((1..n).map { "Verse $it" }.toTypedArray()) { _, i ->
            m.replace(BibleScreen(m, book, chapter, i + 1, bible))
        }.show()
    }

    private fun render(verses: List<Pair<Int, String>>): CharSequence {
        val sb = SpannableStringBuilder()
        val red = ui.p.red
        val depth = settings.outlineDepth
        val heads = if (depth > 0) outlines.headings(book, chapter, depth).toMutableMap() else HashMap()
        verseOffsets.clear()
        for ((v, raw) in verses) {
            headings(sb, heads.remove(if (v == 0) 1 else v))
            if (v == 0) {
                val s = sb.length; sb.append(Bible.plain(raw)).append("\n\n")
                sb.setSpan(StyleSpan(Typeface.ITALIC), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                continue
            }
            if (sb.isNotEmpty() && sb.last() != '\n') { if (settings.versePerLine) sb.append("\n") else sb.append(" ") }
            verseOffsets[v] = sb.length
            if (settings.verseNumbers) {
                val s = sb.length; sb.append("$v ")
                sb.setSpan(SuperscriptSpan(), s, sb.length - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(RelativeSizeSpan(0.65f), s, sb.length - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(ForegroundColorSpan(ui.p.accent), s, sb.length - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val verseStart = sb.length
            var wj = -1; var add = -1
            for (ch in raw.replace("¶ ", "")) {
                when (ch) {
                    '' -> wj = sb.length
                    '' -> { if (wj >= 0 && settings.redLetters) sb.setSpan(ForegroundColorSpan(red), wj, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); wj = -1 }
                    '' -> add = sb.length
                    '' -> { if (add >= 0) sb.setSpan(StyleSpan(Typeface.ITALIC), add, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); add = -1 }
                    else -> sb.append(ch)
                }
            }
            if (highlight > 0 && v == highlight) sb.setSpan(android.text.style.BackgroundColorSpan(Ui.withAlpha(ui.p.accent, 50)), verseStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return sb
    }

    private fun move(delta: Int) {
        val info = bible.book(book) ?: return
        val next = chapter + delta
        if (next in info.firstChapter..info.lastChapter) { chapter = next } else {
            val i = bible.books.indexOf(info) + delta
            val b = bible.books.getOrNull(i) ?: return
            book = b.code; chapter = if (delta > 0) b.firstChapter else b.lastChapter
        }
        m.replace(BibleScreen(m, book, chapter, 0, bible))
    }

    private fun pickBook() {
        val names = bible.books.map { it.name }
        ui.dialog().setTitle("Book").setItems(names.toTypedArray()) { _, i ->
            val b = bible.books[i]; m.replace(BibleScreen(m, b.code, b.firstChapter, 0, bible))
        }.show()
    }

    private fun pickChapter(info: Bible.BookInfo) {
        val list = (info.firstChapter..info.lastChapter).map { it.toString() }
        ui.dialog().setTitle(info.name).setItems(list.toTypedArray()) { _, i ->
            m.replace(BibleScreen(m, book, info.firstChapter + i, 0, bible))
        }.show()
    }

    private fun pickBible() {
        val options = Bible.allBuiltIn(m) + m.library.items().filter { it.isBible }.map { m.library.bible(it) }
        ui.dialog().setTitle("Translation").setItems(options.map { it.name }.toTypedArray()) { _, i ->
            settings.bibleId = options[i].id
            m.replace(BibleScreen(m, book, chapter, 0, options[i]))
        }.show()
    }
}

class CommentaryScreen(m: MainActivity, private val c: com.nsp.katholiki.data.Commentary, private val book: String, private val chapter: Int, private val bookName: String) : Screen(m) {
    override val title = "$bookName $chapter"
    override val tab = 1
    override val reading = true
    override val action get() = "Aa" to { readingOptions(m) }
    override fun build(): View {
        val col = readerColumn(m)
        col.addView(ui.heading(c.name))
        val notes = c.chapter(book, chapter)
        if (notes.isEmpty()) col.addView(ui.sub("No notes on this chapter."))
        notes.forEach { (v, t) ->
            if (v > 0) col.addView(ui.text("Verse $v", ui.textSp - 3, ui.p.accent, bold = true).apply { setPadding(0, ui.dp(10), 0, 0) })
            t.split('\n').filter { it.isNotBlank() }.forEach { para -> col.addView(ui.body(para).apply { setPadding(0, 0, 0, ui.dp(settings.paragraphSpacing)) }) }
        }
        col.addView(ui.space()); col.addView(ui.sub(c.about))
        return readerFrame(m, ui.scroll(col))
    }
}

/** Finds words in the whole Bible (on a background thread). */
class SearchScreen(m: MainActivity, private val bible: Bible) : Screen(m) {
    override val title = "Search"
    override val tab = 1
    private var query = ""
    private var results: List<Triple<String, Int, Pair<Int, String>>> = emptyList()

    override fun build(): View {
        val col = ui.column()
        val input = ui.input("Words to find, e.g. good shepherd", query)
        col.addView(input)
        val status = ui.sub(if (query.isEmpty()) "" else "${results.size} verses${if (results.size >= LIMIT) " (first $LIMIT)" else ""}")
        col.addView(ui.button("Search") {
            query = input.text.toString().trim()
            if (query.length < 2) return@button
            status.text = "Searching…"
            val words = query.lowercase().split(Regex("\\s+"))
            m.background({
                val found = ArrayList<Triple<String, Int, Pair<Int, String>>>()
                loop@ for (b in bible.books) for (c in b.firstChapter..b.lastChapter) for (v in bible.chapter(b.code, c)) {
                    val t = Bible.plain(v.second).lowercase()
                    if (words.all { it in t }) { found.add(Triple(b.code, c, v)); if (found.size >= LIMIT) break@loop }
                }
                found
            }) { r -> results = r.getOrDefault(emptyList()); m.refresh() }
        })
        col.addView(status)
        results.forEach { (code, c, v) ->
            col.addView(ui.item("${bible.book(code)?.name} $c:${v.first}", Bible.plain(v.second).take(140)) { m.push(BibleScreen(m, code, c, v.first, bible)) })
        }
        return ui.scroll(col)
    }

    companion object { const val LIMIT = 300 }
}
