/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.view.View
import android.widget.LinearLayout
import com.nsp.katholiki.data.HOME_CARDS

/** Reorder, hide and choose the first tab. Opened from Settings or by holding any tab. */
class TabsScreen(m: MainActivity) : Screen(m) {
    override val title = "Tabs"
    override val tab = 5
    override fun build(): View {
        val col = ui.column()
        col.addView(ui.sub("Use ▲ ▼ to reorder and the box to show or hide a tab. Hidden tabs move to the More tab. Settings always stays. Tip: press and hold any tab to come here."))
        val order = settings.tabOrder.toMutableList()
        val hidden = settings.hiddenTabs
        order.forEachIndexed { pos, id ->
            val (_, name) = MainActivity.TABS[id]
            col.addView(reorderRow(ui, name, id !in hidden, canHide = id != 5,
                onCheck = { show -> settings.hiddenTabs = if (show) settings.hiddenTabs - id else settings.hiddenTabs + id },
                onUp = if (pos > 0) ({ order.add(pos - 1, order.removeAt(pos)); settings.tabOrder = order; m.refresh() }) else null,
                onDown = if (pos < order.size - 1) ({ order.add(pos + 1, order.removeAt(pos)); settings.tabOrder = order; m.refresh() }) else null))
        }
        val visible = order.filter { it !in settings.hiddenTabs }
        col.addView(ui.choice("Open the app on", visible.map { MainActivity.TABS[it].second }, visible.indexOf(settings.startTab).coerceAtLeast(0)) { settings.startTab = visible[it] })
        col.addView(ui.check("Show tab names", settings.tabLabels) { settings.tabLabels = it })
        val positions = listOf("bottom" to "Bottom", "top" to "Top", "left" to "Side (left)", "right" to "Side (right)")
        col.addView(ui.choice("Tab bar position", positions.map { it.second }, positions.indexOfFirst { it.first == settings.tabPosition }.coerceAtLeast(0)) { settings.tabPosition = positions[it].first })
        col.addView(ui.button("Apply") { m.restart() })
        col.addView(ui.button("Reset tabs", primary = false) { settings.tabOrder = listOf(0, 8, 1, 2, 3, 7, 6, 4, 5); settings.hiddenTabs = setOf(6); settings.startTab = 0; m.restart() })
        return ui.scroll(col)
    }
}

/** Choose and order the cards on the Today tab. */
class HomeScreenSettings(m: MainActivity) : Screen(m) {
    override val title = "Today tab"
    override val tab = 5
    override fun build(): View {
        val col = ui.column()
        val names = mapOf("readings" to "Daily Mass readings", "reflection" to "Daily reflection", "book" to "Spiritual reading for today", "verse" to "Verse of the day", "plan" to "Reading plan", "rosary" to "Holy Rosary", "meditation" to "Meditation for today",
            "fasting" to "Fasting", "menu" to "Today's menu", "season" to "Liturgical season and feasts", "prayer" to "A prayer for today")
        col.addView(ui.sub("Choose what the Today tab shows and in which order. Press and hold a card on the Today tab to come here."))
        val order = settings.homeCards.toMutableList()
        val hidden = settings.hiddenCards
        order.forEachIndexed { pos, id ->
            col.addView(reorderRow(ui, names[id] ?: id, id !in hidden, true,
                onCheck = { show -> settings.hiddenCards = if (show) settings.hiddenCards - id else settings.hiddenCards + id },
                onUp = if (pos > 0) ({ order.add(pos - 1, order.removeAt(pos)); settings.homeCards = order; m.refresh() }) else null,
                onDown = if (pos < order.size - 1) ({ order.add(pos + 1, order.removeAt(pos)); settings.homeCards = order; m.refresh() }) else null))
        }
        col.addView(ui.heading("Header"))
        col.addView(ui.sub("Greeting at the top (empty = none), e.g. “Peace be with you, Jude”"))
        col.addView(ui.input("Greeting", settings.greeting).apply { addTextChangedListener(watch { settings.greeting = it }) })
        col.addView(ui.check("Compact cards", settings.compactHome) { settings.compactHome = it })
        col.addView(ui.button("Reset", primary = false) { settings.homeCards = HOME_CARDS; settings.hiddenCards = emptySet(); m.refresh() })
        return ui.scroll(col)
    }
}

fun reorderRow(ui: Ui, label: String, checked: Boolean, canHide: Boolean, onCheck: (Boolean) -> Unit, onUp: (() -> Unit)?, onDown: (() -> Unit)?): View =
    ui.row().apply {
        val c = ui.check(label, checked) { onCheck(it) }.apply { isEnabled = canHide }
        addView(c, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        addView(ui.text("▲", 18f, if (onUp != null) ui.p.accent else ui.p.divider).apply { setPadding(ui.dp(14), ui.dp(8), ui.dp(10), ui.dp(8)); setOnClickListener { onUp?.invoke() } })
        addView(ui.text("▼", 18f, if (onDown != null) ui.p.accent else ui.p.divider).apply { setPadding(ui.dp(10), ui.dp(8), ui.dp(6), ui.dp(8)); setOnClickListener { onDown?.invoke() } })
    }

/** Colours: theme, accent from a colour wheel, background colour, gradients and corners. */
class ColoursScreen(m: MainActivity) : Screen(m) {
    override val title = "Colours"
    override val tab = 5
    override fun build(): View {
        val col = ui.column()
        val sec = ui.sections("colours", col)
        sec.add("Theme").apply {
            val themes = listOf("light" to "Light", "sepia" to "Sepia", "dark" to "Dark", "black" to "Black (AMOLED)", "grey" to "Grey (e-ink, no colour)")
            addView(ui.choice("Theme", themes.map { it.second }, themes.indexOfFirst { it.first == settings.theme }.coerceAtLeast(0)) { settings.theme = themes[it].first; m.restart() })
            addView(ui.item("Background colour", if (settings.customBackground != 0) "Custom colour" else "From the theme") {
                ui.pickColor("Background colour", if (settings.customBackground != 0) settings.customBackground else ui.p.bg) { settings.customBackground = it; m.restart() }
            })
            if (settings.customBackground != 0) addView(ui.item("Use the theme's background") { settings.customBackground = 0; m.restart() })
        }
        sec.add("Accent colour").apply {
            addView(ui.choice("Accent", Ui.accents.map { it.second }, Ui.accents.indexOfFirst { it.first == settings.accent }.coerceAtLeast(0)) {
                if (Ui.accents[it].first == "custom") ui.pickColor("Accent colour", settings.accentColor) { c -> settings.accentColor = c; settings.accent = "custom"; m.restart() }
                else { settings.accent = Ui.accents[it].first; m.restart() }
            })
            addView(ui.item("Open the colour wheel", "Pick any colour, or type a #hex code") {
                ui.pickColor("Accent colour", ui.p.accent) { c -> settings.accentColor = c; settings.accent = "custom"; m.restart() }
            })
        }
        sec.add("Gradient").apply {
            addView(ui.check("Gradient on the top bar and tab bar", settings.gradient) { settings.gradient = it; m.restart() })
            addView(ui.check("Gradient on the Today header", settings.gradientCards) { settings.gradientCards = it })
            addView(ui.item("Second gradient colour", "The gradient runs from the accent colour to this one") {
                ui.pickColor("Second gradient colour", settings.gradientEnd) { c -> settings.gradientEnd = c; m.restart() }
            })
            val angles = listOf(0 to "Left to right", 180 to "Right to left", 90 to "Top to bottom", 45 to "Diagonal ↘", 135 to "Diagonal ↙")
            addView(ui.choice("Direction", angles.map { it.second }, angles.indexOfFirst { it.first == settings.gradientAngle }.coerceAtLeast(0)) { settings.gradientAngle = angles[it].first; m.restart() })
            val presets = listOf(Triple("Marian", 0xFF1E4F91.toInt(), 0xFF5DADE2.toInt()), Triple("Sunrise", 0xFFC2410C.toInt(), 0xFFF5B041.toInt()),
                Triple("Advent", 0xFF4A148C.toInt(), 0xFFAD1457.toInt()), Triple("Easter", 0xFF9A6B00.toInt(), 0xFFF7DC6F.toInt()),
                Triple("Ordinary Time", 0xFF1B5E20.toInt(), 0xFF26A69A.toInt()), Triple("Night", 0xFF0D1B2A.toInt(), 0xFF415A77.toInt()))
            addView(FlowRow(m).apply {
                presets.forEach { (n, a, b) -> addView(ui.button(n, primary = false) { settings.accent = "custom"; settings.accentColor = a; settings.gradientEnd = b; settings.gradient = true; m.restart() }) }
            })
        }
        sec.add("Shapes").apply {
            addView(ui.slider("Card corners", 0, 28, settings.cornerRadius, { "$it dp" }) { settings.cornerRadius = it; m.refresh() })
        }
        sec.add("Preview").apply {
            addView(ui.card(ui.heading("Verse of the day"), ui.body("The LORD is my shepherd; I shall not want."), ui.sub("— Psalm 23:1")))
            addView(View(m).apply { background = ui.barBackground(ui.p.surface) }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(40)))
        }
        return sec.attach(ui.scroll(col))
    }
}
