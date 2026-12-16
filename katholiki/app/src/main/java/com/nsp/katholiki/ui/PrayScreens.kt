/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import com.nsp.katholiki.core.Day
import com.nsp.katholiki.core.Liturgy
import com.nsp.katholiki.core.Ref
import com.nsp.katholiki.data.Bible
import com.nsp.katholiki.data.Prayers
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class PrayScreen(m: MainActivity) : Screen(m) {
    override val title = "Pray"
    override val tab = 3
    override val tip = "pray"

    private var category = 0
    private var query = ""

    override fun build(): View {
        val col = ui.column()
        val today = Day.today()
        col.addView(ui.card(ui.heading("Digital Rosary"), ui.body("Pray the ${Liturgy.mysteriesFor(today).title} Mysteries today, bead by bead.")) {
            m.push(RosaryScreen(m, Liturgy.mysteriesFor(today)))
        })
        val all = Prayers.all + settings.customPrayers
        val favs = favourites(m)
        val groups = all.groupBy { it.group }
        val names = listOf("All categories") + (if (favs.isNotEmpty()) listOf("★ Favourites") else emptyList()) + groups.keys
        if (category >= names.size) category = 0
        col.addView(ui.choice("Category", names, category) { category = it; m.refresh() })
        val input = ui.input("Search prayers", query)
        col.addView(input)
        col.addView(ui.button("Search", primary = false) { query = input.text.toString().trim(); m.refresh() })
        col.addView(ui.sub("Tap a category to open it. Press and hold a prayer to add it to favourites, edit or share it."))
        fun row(p: Prayers.Prayer) = ui.item((if (p.id in favs) "★ " else "") + p.title) { m.push(PrayerScreen(m, p)) }.apply {
            setOnLongClickListener { prayerOptions(m, p); true }
        }
        if (query.isNotEmpty()) {
            all.filter { it.title.contains(query, true) || it.text.contains(query, true) }.forEach { col.addView(row(it)) }
            return ui.scroll(col)
        }
        val chosen = names[category]
        val sec = ui.sections("prayers", col)
        if (favs.isNotEmpty() && (category == 0 || chosen.startsWith("★"))) {
            val b = sec.add("★ Favourites", open = true)
            all.filter { it.id in favs }.forEach { b.addView(row(it)) }
        }
        groups.filter { category == 0 || it.key == chosen }.forEach { (group, list) ->
            val b = sec.add("$group (${list.size})", open = category != 0)
            list.forEach { b.addView(row(it)) }
        }
        col.addView(ui.space())
        col.addView(ui.button("Add a prayer", primary = false) { editPrayer(null) })
        return sec.attach(ui.scroll(col))
    }

    fun editPrayer(existing: Prayers.Prayer?) = editPrayer(m, existing)
}

fun editPrayer(m: MainActivity, existing: Prayers.Prayer?) {
    val ui = m.ui
    val box = ui.column(8)
    val t = ui.input("Title", existing?.title ?: "")
    val b = ui.input("Prayer", existing?.text ?: "", multiLine = true)
    box.addView(t); box.addView(b)
    val d = ui.dialog().setTitle(if (existing == null) "New prayer" else "Edit prayer").setView(box)
        .setPositiveButton("Save") { _, _ ->
            val list = m.settings.customPrayers.filter { it.id != existing?.id }
            if (t.text.isNotBlank() && b.text.isNotBlank()) {
                m.settings.customPrayers = list + Prayers.Prayer(existing?.id ?: "my-${System.currentTimeMillis()}", t.text.toString().trim(), b.text.toString().trim(), "My prayers")
            }
            m.refresh()
        }.setNegativeButton("Cancel", null)
    if (existing != null) d.setNeutralButton("Delete") { _, _ -> m.settings.customPrayers = m.settings.customPrayers.filter { it.id != existing.id }; m.onBackPressed() }
    d.show()
}

class PrayerScreen(m: MainActivity, private val prayer: Prayers.Prayer) : Screen(m) {
    override val title = prayer.title
    override val tab = 3
    override val action get() = if (prayer.group == "My prayers") "Edit" to { editPrayer(m, prayer) } else null
    override fun build(): View = ui.scroll(ui.column().apply { addView(ui.body(prayer.text)) })
}

/** The Rosary with a bead ring: tap the beads (or Next) to move on; the prayer and Scripture show below. */
class RosaryScreen(m: MainActivity, private var set: Liturgy.Mysteries) : Screen(m) {
    override val title = "Holy Rosary"
    override val tab = 3
    override val tip = "rosary"
    private var steps = Prayers.rosary(set, settings.rosaryFatima, settings.rosaryLitany)
    private var index = 0

    override fun build(): View {
        if (settings.keepScreenOn) m.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val col = ui.column()
        col.addView(ui.choice("Mysteries", Liturgy.Mysteries.values().map { it.title }, set.ordinal) {
            set = Liturgy.Mysteries.values()[it]; steps = Prayers.rosary(set, settings.rosaryFatima, settings.rosaryLitany); index = 0; m.refresh()
        })
        val step = steps[index]
        val beads = RosaryView(m, ui).apply {
            current = step.bead
            onTap = { next() }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(370))
        }
        col.addView(beads)
        col.addView(ui.text(step.title, ui.textSp + 1, ui.p.accent, bold = true).apply { setPadding(0, ui.dp(8), 0, ui.dp(4)) })
        step.mystery?.let { mys ->
            if (step.text.startsWith("Fruit")) {
                val r = Ref.parse(mys.reference)
                val scripture = r?.let { Bible.bundled(m).passage(it.book, it.chapter, it.verseFrom, it.verseTo) } ?: ""
                col.addView(ui.body("“$scripture” — ${mys.reference}"))
            }
        }
        col.addView(ui.body(step.text))
        col.addView(ui.sub("Step ${index + 1} of ${steps.size}"))
        col.addView(ui.buttons(
            ui.button("‹ Back", primary = false) { if (index > 0) { index--; m.refresh() } },
            ui.button(if (index == steps.size - 1) "Amen ✓" else "Next ›") { next() },
        ))
        col.addView(ui.check("Fatima prayer after each decade", settings.rosaryFatima) { settings.rosaryFatima = it; steps = Prayers.rosary(set, it, settings.rosaryLitany); index = 0 })
        col.addView(ui.check("Litany of Loreto at the end", settings.rosaryLitany) { settings.rosaryLitany = it; steps = Prayers.rosary(set, settings.rosaryFatima, it); index = 0 })
        return ui.scroll(col)
    }

    private fun next() {
        if (index < steps.size - 1) index++ else { index = 0; ui.alert("Rosary prayed", "May the Blessed Virgin Mary keep you in her care.") }
        m.refresh()
    }

    override fun onLeave() { m.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
}

/** Draws a five-decade rosary: a loop of 54 beads and a pendant with the crucifix; the current bead glows. */
class RosaryView(context: Context, private val ui: Ui) : View(context) {
    var current = 0
    var onTap: (() -> Unit)? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        contentDescription = "Rosary beads. Tap to go to the next prayer."
        isClickable = true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            if (ui.settings.haptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            performClick(); onTap?.invoke()
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val r = min(w * 0.36f, ui.dp(110).toFloat())
        val cx = w / 2; val cy = r + ui.dp(10)
        // loop: positions 6..59 (54 beads), starting and ending at the bottom (the centre medal)
        val loop = (6..59).toList()
        paint.strokeWidth = ui.dp(1).toFloat()
        loop.forEachIndexed { i, pos ->
            val a = Math.PI / 2 + (i + 1) * (2 * Math.PI / (loop.size + 1))
            val x = cx + (r * cos(a)).toFloat(); val y = cy + (r * sin(a)).toFloat()
            val large = pos in listOf(16, 27, 38, 49)
            bead(canvas, x, y, if (large) 9 else 6, pos)
        }
        // medal at the bottom of the loop
        paint.color = ui.p.sub
        canvas.drawCircle(cx, cy + r, ui.dp(7).toFloat(), paint)
        // pendant: 5 (large), 4,3,2 (small), 1 (large), 0 crucifix — downward from the medal
        val step = ui.dp(17).toFloat()
        listOf(5, 4, 3, 2, 1).forEachIndexed { i, pos -> bead(canvas, cx, cy + r + step * (i + 1), if (pos == 1 || pos == 5) 9 else 6, pos) }
        val crossY = cy + r + step * 6 + ui.dp(4)
        paint.color = if (current == 0) ui.p.accent else ui.p.text
        paint.strokeWidth = ui.dp(3).toFloat()
        canvas.drawLine(cx, crossY - ui.dp(9), cx, crossY + ui.dp(13), paint)
        canvas.drawLine(cx - ui.dp(7), crossY - ui.dp(2), cx + ui.dp(7), crossY - ui.dp(2), paint)
    }

    private fun bead(canvas: Canvas, x: Float, y: Float, radiusDp: Int, pos: Int) {
        val done = current >= 0 && pos < current
        paint.style = Paint.Style.FILL
        paint.color = when {
            pos == current -> ui.p.accent
            done -> Ui.withAlpha(ui.p.accent, 110)
            else -> Ui.withAlpha(ui.p.text, 70)
        }
        val rad = ui.dp(if (pos == current) radiusDp + 3 else radiusDp).toFloat()
        canvas.drawCircle(x, y, rad, paint)
    }
}


fun favourites(m: MainActivity): Set<String> = m.settings.prefs.getStringSet("favPrayers", emptySet()) ?: emptySet()

fun prayerOptions(m: MainActivity, p: Prayers.Prayer) {
    val favs = favourites(m)
    val mine = p.group == "My prayers"
    val opts = listOf(if (p.id in favs) "Remove from favourites" else "Add to favourites", "Copy text", "Share") + (if (mine) listOf("Edit") else emptyList())
    m.ui.dialog().setTitle(p.title).setItems(opts.toTypedArray()) { _, i ->
        when (opts[i]) {
            "Copy text" -> (m.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
                .setPrimaryClip(android.content.ClipData.newPlainText(p.title, p.text))
            "Share" -> { m.awaitingResult = true; m.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, "${p.title}\n\n${p.text}"), "Share prayer")) }
            "Edit" -> editPrayer(m, p)
            else -> { m.settings.prefs.edit().putStringSet("favPrayers", if (p.id in favs) favs - p.id else favs + p.id).apply(); m.refresh() }
        }
    }.show()
}
