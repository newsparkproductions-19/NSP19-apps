/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.view.View
import android.widget.LinearLayout
import com.nsp.katholiki.app.Reminders
import com.nsp.katholiki.core.Day
import com.nsp.katholiki.core.PlanEngine
import com.nsp.katholiki.core.ReplanMode
import com.nsp.katholiki.core.Stream
import com.nsp.katholiki.core.StreamMode
import com.nsp.katholiki.data.PlanSources
import com.nsp.katholiki.data.PlanStore
import java.text.DateFormat
import java.util.UUID

class PlansScreen(m: MainActivity) : Screen(m) {
    override val title = "Reading plans"
    override val tab = 2
    override val tip = "plans"
    override val action get() = "+ New" to { m.push(PlanBuilderScreen(m)) }

    override fun build(): View {
        val col = ui.column()
        val all = m.plans.all()
        if (all.isEmpty()) {
            col.addView(ui.body("You have no reading plans yet. Build one for the Bible, the Catechism or any book in your library — any length, with rest days, catch-up and reminders."))
        }
        all.forEach { s ->
            val current = s.plan.id == settings.currentPlan
            col.addView(ui.card(
                ui.text(s.plan.name + if (current) "  ★" else "", ui.textSp, ui.p.text, bold = true),
                ui.sub("${(s.progress * 100).toInt()}% read · ${formatDay(s.plan.start, DateFormat.MEDIUM)} – ${formatDay(s.plan.end, DateFormat.MEDIUM)}"),
                ui.sub(s.description + if (s.reminder >= 0) "\n⏰ Reminder %02d:%02d".format(s.reminder / 60, s.reminder % 60) else ""),
            ) { m.push(PlanScreen(m, s.plan.id)) }.apply { setOnLongClickListener { planOptions(m, s.plan.id); true } })
        }
        col.addView(ui.button("Create a plan") { m.push(PlanBuilderScreen(m)) })
        if (all.isNotEmpty()) col.addView(ui.sub("Tip: press and hold a plan for options: reminder, rename, start date, duplicate, export, delete."))
        return ui.scroll(col)
    }
}

/** One plan: browse days by month or date, catch up, mark read, reminders and options. */
class PlanScreen(m: MainActivity, private val id: String) : Screen(m) {
    private var saved: PlanStore.Saved? = m.plans.load(id)
    override val title get() = saved?.plan?.name ?: "Plan"
    override val tab = 2
    override val tip = "plan"
    override val action get() = "⋮" to { planOptions(m, id) { saved = m.plans.load(id); m.refresh() } }
    private var month = -1
    private var filter = 0
    private var focus = -1

    override fun build(): View {
        saved = m.plans.load(id)
        val s = saved ?: return ui.column().apply { addView(ui.body("This plan was deleted.")) }
        val plan = s.plan
        val today = Day.today()
        val col = ui.column()
        col.addView(ui.sub(s.description))
        col.addView(ui.sub("${(s.progress * 100).toInt()}% read · ${formatDay(plan.start, DateFormat.MEDIUM)} – ${formatDay(plan.end, DateFormat.MEDIUM)}" +
            if (s.reminder >= 0) " · ⏰ %02d:%02d".format(s.reminder / 60, s.reminder % 60) else ""))
        if (settings.currentPlan != plan.id) col.addView(ui.button("Make this my current plan") { settings.currentPlan = plan.id; m.refresh() })

        val first = s.firstUnread
        val due = plan.planDayOf(today)
        if (first != null && due > first && plan.days.keys.count { it in first until due } > 1) {
            col.addView(ui.card(ui.heading("Catch up"), ui.body("You are ${due - first} days behind. Spread the unread readings from today on. Your start date and past days stay as they are."),
                ui.buttons(
                    ui.button("Keep the end date") { replan(ReplanMode.KEEP_END_DATE) },
                    ui.button("Keep the daily amount", primary = false) { replan(ReplanMode.KEEP_DAILY_AMOUNT) },
                )))
        }

        // ---- navigation: month dropdown, go to date, today, next unread, filter ----
        val months = (0 until plan.totalDays step 1).map { plan.dateOf(it + 1) }.map { it.year to it.month }.distinct()
        if (month !in months.indices) {
            val target = if (focus > 0) plan.dateOf(focus) else if (due in 1..plan.totalDays) today else plan.dateOf(first ?: 1)
            month = months.indexOf(target.year to target.month).coerceAtLeast(0)
        }
        val monthNames = months.map { (y, mo) -> java.text.DateFormatSymbols.getInstance().months[mo - 1] + " $y" }
        col.addView(ui.choice("Month", monthNames, month) { month = it; focus = -1; m.refresh() })
        col.addView(ui.buttons(
            ui.button("‹", primary = false) { if (month > 0) { month--; focus = -1; m.refresh() } },
            ui.button("Today", primary = false) { focus = due.coerceIn(1, plan.totalDays); month = -1; m.refresh() },
            ui.button("Next unread", primary = false) { focus = first ?: 1; month = -1; m.refresh() },
            ui.button("Go to date…", primary = false) {
                val d = if (focus > 0) plan.dateOf(focus) else today
                DatePickerDialog(m, { _, y, mo, dd -> focus = plan.planDayOf(Day.of(y, mo + 1, dd)).coerceIn(1, plan.totalDays); month = -1; m.refresh() }, d.year, d.month - 1, d.dayOfMonth).apply {
                    datePicker.minDate = millis(plan.start); datePicker.maxDate = millis(plan.end)
                }.show()
            },
            ui.button("›", primary = false) { if (month < months.size - 1) { month++; focus = -1; m.refresh() } },
        ))
        val filters = listOf("All days", "Unread", "Read")
        col.addView(ui.choice("Show", filters, filter) { filter = it; m.refresh() })

        val (y, mo) = months[month]
        val days = plan.days.keys.sorted().filter { d -> plan.dateOf(d).let { it.year == y && it.month == mo } }
            .filter { when (filter) { 1 -> it !in s.done; 2 -> it in s.done; else -> true } }
        if (days.isEmpty()) col.addView(ui.sub("No readings to show in ${monthNames[month]}."))
        var focusView: View? = null
        days.forEach { d -> val v = dayCard(s, d, d == focus || (focus < 0 && d == due)); col.addView(v); if (d == focus || (focus < 0 && d == due)) focusView = v }
        col.addView(ui.sub("Tip: press and hold a day to mark everything up to it as read."))
        val sv = ui.scroll(col)
        focusView?.let { v -> v.post { sv.scrollTo(0, (v.top - ui.dp(60)).coerceAtLeast(0)) } }
        return sv
    }

    private fun millis(d: Day) = java.util.Calendar.getInstance().apply { clear(); set(d.year, d.month - 1, d.dayOfMonth) }.timeInMillis

    private fun dayCard(s: PlanStore.Saved, d: Int, highlight: Boolean): View {
        val done = d in s.done
        val card = ui.card()
        if (highlight) card.background = ui.rounded(Ui.withAlpha(ui.p.accent, 30), settings.cornerRadius, ui.p.accent)
        val isToday = s.plan.dateOf(d) == Day.today()
        card.addView(ui.check("Day $d · ${formatDay(s.plan.dateOf(d), DateFormat.MEDIUM)}${if (isToday) " · today" else ""}", done) { c ->
            saved = s.copy(done = if (c) s.done + d else s.done - d).also { m.plans.save(it) }
            m.refresh()
        })
        s.plan.days[d]?.forEach { seg ->
            card.addView(ui.item(PlanEngine.label(s.plan, seg)) { openReading(m, s.plan.streams[seg.stream].units[seg.from].ref) })
        }
        card.setOnLongClickListener {
            val opts = listOf("Mark everything up to here as read", "Mark this day unread", "Mark everything from here unread")
            ui.dialog().setTitle("Day $d").setItems(opts.toTypedArray()) { _, i ->
                val keys = s.plan.days.keys
                saved = when (i) {
                    0 -> s.copy(done = s.done + keys.filter { it <= d })
                    1 -> s.copy(done = s.done - d)
                    else -> s.copy(done = s.done - keys.filter { it >= d }.toSet())
                }.also { m.plans.save(it) }
                m.refresh()
            }.show(); true
        }
        return card
    }

    private fun replan(mode: ReplanMode) {
        val s = saved ?: return
        val first = s.firstUnread ?: return
        val p = PlanEngine.replan(s.plan, first, Day.today(), mode)
        saved = s.copy(plan = p).also { m.plans.save(it) }
        m.refresh()
    }
}

/** Plan options (from the ⋮ button or by holding a plan). */
fun planOptions(m: MainActivity, id: String, changed: () -> Unit = { m.refresh() }) {
    val s = m.plans.load(id) ?: return
    val ui = m.ui
    val opts = listOf(
        if (m.settings.currentPlan == id) "✓ Current plan" else "Make current plan",
        "Reminder time…", "Turn reminder off", "Rename…", "Change start date…", "Duplicate",
        "Mark all days before today as read", "Reset progress", "Export to calendar (.ics)", "Delete plan")
    ui.dialog().setTitle(s.plan.name).setItems(opts.toTypedArray()) { _, i ->
        when (i) {
            0 -> { m.settings.currentPlan = id; changed() }
            1 -> {
                val cur = s.reminder.takeIf { it >= 0 } ?: (6 * 60 + 30)
                TimePickerDialog(m, { _, h, min ->
                    m.plans.save(s.copy(reminder = h * 60 + min)); Reminders.schedule(m, "plan:$id", h * 60 + min); m.askNotificationPermission(); changed()
                }, cur / 60, cur % 60, android.text.format.DateFormat.is24HourFormat(m)).show()
            }
            2 -> { m.plans.save(s.copy(reminder = -1)); Reminders.schedule(m, "plan:$id", -1); changed() }
            3 -> {
                val t = ui.input("Name", s.plan.name)
                ui.dialog().setTitle("Rename plan").setView(ui.column(8).apply { addView(t) }).setPositiveButton("Save") { _, _ ->
                    m.plans.save(s.copy(plan = s.plan.copy(name = t.text.toString().trim().ifEmpty { s.plan.name }))); changed()
                }.setNegativeButton("Cancel", null).show()
            }
            4 -> {
                val d = s.plan.start
                DatePickerDialog(m, { _, y, mo, dd ->
                    val start = Day.of(y, mo + 1, dd)
                    ui.dialog().setTitle("Move the plan?").setMessage("The whole plan will start on ${formatDay(start)}. Every day keeps its readings and what you have read stays marked.")
                        .setPositiveButton("Move") { _, _ -> m.plans.save(s.copy(plan = PlanEngine.moveStart(s.plan, start))); changed() }
                        .setNegativeButton("Cancel", null).show()
                }, d.year, d.month - 1, d.dayOfMonth).show()
            }
            5 -> {
                val nid = java.util.UUID.randomUUID().toString().substring(0, 8)
                m.plans.save(s.copy(plan = s.plan.copy(id = nid, name = s.plan.name + " (copy)"), done = emptySet(), reminder = -1)); changed()
            }
            6 -> { val due = s.plan.planDayOf(Day.today()); m.plans.save(s.copy(done = s.done + s.plan.days.keys.filter { it < due })); changed() }
            7 -> ui.dialog().setTitle("Reset progress?").setMessage("All days will be marked unread.").setPositiveButton("Reset") { _, _ -> m.plans.save(s.copy(done = emptySet())); changed() }
                .setNegativeButton("Cancel", null).show()
            8 -> exportIcs(m, listOf(s), includeFasts = false)
            else -> ui.dialog().setTitle("Delete “${s.plan.name}”?").setMessage("Its progress will be lost.")
                .setPositiveButton("Delete") { _, _ ->
                    Reminders.schedule(m, "plan:$id", -1); m.plans.delete(id); if (m.settings.currentPlan == id) m.settings.currentPlan = null
                    m.showTab(2)
                }.setNegativeButton("Cancel", null).show()
        }
    }.show()
}

/**
 * Builds a plan: what to read (Bible parts, a Psalm or Proverb a day, the Catechism, any added
 * book), whether to read several books side by side, how long, from when and which days to rest.
 */
class PlanBuilderScreen(m: MainActivity, preselect: String? = null) : Screen(m) {
    override val title = "New reading plan"
    override val tab = 2
    override val tip = "builder"

    private val pre = preselect?.let { id -> m.library.items().firstOrNull { it.id == id } }
    private var name = pre?.let { "Reading ${it.title}" } ?: "My reading plan"
    private var whole = pre == null
    private var ot = false
    private var nt = false
    private var gospels = false
    private var deutero = true
    private var psalms = false
    private var proverbs = false
    private var catechism = false
    private val books = HashSet<String>().apply { pre?.let { add(it.id) } }
    private var tracksChoice = 0 // 0 = one track per choice, 1..2 = presets, 3.. = even split into N
    private var lengthChoice = 2
    private var customDays = 120
    private var start = Day.today()
    private var startChoice = 0
    private val rest = HashSet<Int>()
    private var reminder = -1

    private val lengths = listOf("1 month" to 1, "3 months" to 3, "6 months" to 6, "1 year" to 12, "18 months" to 18, "2 years" to 24, "3 years" to 36, "Number of days…" to 0)
        .also { lengthChoice = 3 }

    override fun build(): View {
        val col = ui.column()
        col.addView(ui.heading("Name"))
        col.addView(ui.input("Plan name", name).apply { addTextChangedListener(watch { name = it }) })

        col.addView(ui.heading("What to read"))
        col.addView(ui.check("The whole Bible", whole) { whole = it; m.refresh() })
        if (!whole) {
            col.addView(ui.check("Old Testament", ot) { ot = it })
            col.addView(ui.check("New Testament", nt) { nt = it })
            col.addView(ui.check("The four Gospels only", gospels) { gospels = it })
        }
        col.addView(ui.check("Include the deuterocanonical books (Catholic Bible)", deutero) { deutero = it })
        col.addView(ui.check("A Psalm every day", psalms) { psalms = it })
        col.addView(ui.check("A chapter of Proverbs every day", proverbs) { proverbs = it })
        col.addView(ui.check("Catechism of the Catholic Church (§1–2865)", catechism) { catechism = it })
        val items = m.library.items()
        if (items.isNotEmpty()) {
            col.addView(ui.sub("From your library"))
            items.forEach { item -> col.addView(ui.check("${item.title} (${item.format})", item.id in books) { if (it) books += item.id else books -= item.id }) }
        }

        col.addView(ui.heading("Read side by side"))
        val presets = PlanSources.trackPresets(deutero, psalms || proverbs)
        val trackOptions = listOf("One track for each choice") + presets.map { it.title } + (2..10).map { "Split the Bible evenly into $it tracks" }
        col.addView(ui.choice("Tracks", trackOptions, tracksChoice) { tracksChoice = it })
        col.addView(ui.sub("Tracks are read in parallel: each day has a reading from every track, e.g. Old Testament, Wisdom, Gospels and Letters."))

        col.addView(ui.heading("How long"))
        col.addView(ui.choice("Length", lengths.map { it.first }, lengthChoice) { lengthChoice = it; m.refresh() })
        if (lengths[lengthChoice].second == 0) col.addView(ui.input("Days (7–3650)", customDays.toString(), number = true).apply {
            addTextChangedListener(watch { customDays = it.toIntOrNull() ?: customDays })
        })
        val startOptions = listOf("Today", "Tomorrow", "Next Sunday", "1st of next month", "1 January", "Choose a date…")
        col.addView(ui.choice("Start", startOptions, startChoice) { i ->
            startChoice = i
            val t = Day.today()
            start = when (i) {
                1 -> t + 1
                2 -> generateSequence(t + 1) { it + 1 }.first { it.dayOfWeek == Day.SUNDAY }
                3 -> Day.addMonths(Day.of(t.year, t.month, 1), 1)
                4 -> Day.of(t.year + 1, 1, 1)
                5 -> { pickDate(); start }
                else -> t
            }
            if (i != 5) m.refresh()
        })
        col.addView(ui.sub("Starts ${formatDay(start)}"))
        col.addView(ui.heading("Rest days (no readings)"))
        val names = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        col.addView(FlowRow(m).apply { names.forEachIndexed { i, n -> addView(ui.check(n, (i + 1) in rest) { c -> if (c) rest += i + 1 else rest -= i + 1 }) } })

        col.addView(ui.heading("Reminder"))
        col.addView(ui.item(if (reminder >= 0) "Daily reminder at %02d:%02d".format(reminder / 60, reminder % 60) else "No reminder", "Tap to choose a time") {
            val cur = reminder.takeIf { it >= 0 } ?: (6 * 60 + 30)
            TimePickerDialog(m, { _, h, mi -> reminder = h * 60 + mi; m.refresh() }, cur / 60, cur % 60, android.text.format.DateFormat.is24HourFormat(m)).show()
        })
        if (reminder >= 0) col.addView(ui.item("Remove reminder") { reminder = -1; m.refresh() })
        col.addView(ui.space())
        col.addView(ui.button("Create plan") { create(presets) })
        return ui.scroll(col)
    }

    private fun pickDate() {
        DatePickerDialog(m, { _, y, mo, d -> start = Day.of(y, mo + 1, d); m.refresh() }, start.year, start.month - 1, start.dayOfMonth).show()
    }

    private fun create(presets: List<PlanSources.TrackPreset>) {
        val bible = m.bible
        val otCodes = if (deutero) PlanSources.oldTestamentCatholic else PlanSources.oldTestamentProtestant
        val dailyOnes = setOf("PSA", "PRO").filter { (it == "PSA" && psalms) || (it == "PRO" && proverbs) }
        val streams = ArrayList<Stream>()
        val chosenBible = ArrayList<Pair<String, List<String>>>()
        if (whole) {
            chosenBible += "Old Testament" to otCodes.filter { it !in dailyOnes }
            chosenBible += "New Testament" to PlanSources.newTestament
        } else {
            if (ot) chosenBible += "Old Testament" to otCodes.filter { it !in dailyOnes }
            if (nt) chosenBible += "New Testament" to PlanSources.newTestament
            if (gospels && !nt) chosenBible += "Gospels" to PlanSources.gospels
        }
        when {
            tracksChoice == 0 -> chosenBible.forEach { (t, codes) -> streams += Stream(t, StreamMode.SPREAD, PlanSources.bibleUnits(bible, codes)) }
            tracksChoice <= presets.size -> presets[tracksChoice - 1].tracks.forEach { (t, codes) ->
                val wanted = codes.filter { c -> chosenBible.any { c in it.second } || (whole && c !in dailyOnes) }
                val u = PlanSources.bibleUnits(bible, wanted)
                if (u.isNotEmpty()) streams += Stream(t, StreamMode.SPREAD, u)
            }
            else -> {
                val n = tracksChoice - presets.size + 1
                val all = PlanSources.bibleUnits(bible, chosenBible.flatMap { it.second })
                if (all.isNotEmpty()) streams += PlanSources.split("Track", all, n)
            }
        }
        if (psalms) streams += PlanSources.psalmDaily(bible)
        if (proverbs) streams += PlanSources.proverbDaily(bible)
        if (catechism) streams += PlanSources.catechism()
        m.library.items().filter { it.id in books }.forEach { item ->
            val u = m.library.units(item)
            if (u.isNotEmpty()) streams += Stream(item.title, StreamMode.SPREAD, u)
        }
        streams.removeAll { it.units.isEmpty() }
        if (streams.isEmpty()) return ui.alert("Nothing to read", "Choose at least one thing to read.").let { }
        if (rest.size >= 7) return ui.alert("No reading days", "Leave at least one day of the week for reading.").let { }
        val months = lengths[lengthChoice].second
        val days = if (months == 0) customDays.coerceIn(7, 3650) else Day.addMonths(start, months) - start
        val plan = try {
            PlanEngine.generate(UUID.randomUUID().toString().substring(0, 8), name.ifBlank { "My reading plan" }, start, days, rest.toSet(), streams)
        } catch (e: IllegalArgumentException) { return ui.alert("Can't make this plan", e.message ?: "").let { } }
        val dayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val desc = streams.joinToString(", ") { it.title } + " · $days days" + (if (rest.isNotEmpty()) " · rests " + rest.sorted().joinToString("/") { dayNames[it - 1] } else "")
        m.plans.save(PlanStore.Saved(plan, emptySet(), desc, reminder))
        if (reminder >= 0) { Reminders.schedule(m, "plan:${plan.id}", reminder); m.askNotificationPermission() }
        settings.currentPlan = plan.id
        m.replace(PlanScreen(m, plan.id))
    }
}

fun watch(onChange: (String) -> Unit) = object : android.text.TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
    override fun afterTextChanged(s: android.text.Editable?) { onChange(s?.toString() ?: "") }
}
