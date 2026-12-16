/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/** A column with the reader's chosen margins. */
fun readerColumn(m: MainActivity): LinearLayout = m.ui.column(0).apply {
    val h = m.ui.dp(m.settings.readerMargin); setPadding(h, m.ui.dp(12), h, m.ui.dp(24))
}

/**
 * Wraps a reading screen's scroll view: registers it for auto-scroll and volume keys, and in full
 * screen adds a small button to bring the bars back.
 */
fun readerFrame(m: MainActivity, sv: ScrollView, bible: Boolean = false): View {
    m.readerScroll = sv
    val f = FrameLayout(m)
    f.addView(sv)
    val ui = m.ui
    val chip = ui.text(if (m.settings.readingFullscreen) "⤡" else "Aa", 15f, ui.p.onAccent, bold = true).apply {
        background = ui.rounded(Ui.withAlpha(ui.p.accent, 200), 20)
        gravity = Gravity.CENTER
        setPadding(ui.dp(12), ui.dp(6), ui.dp(12), ui.dp(6))
        contentDescription = "Reading options"
        setOnClickListener { readingOptions(m, bible) }
        setOnLongClickListener { m.settings.readingFullscreen = !m.settings.readingFullscreen; m.refresh(); true }
    }
    f.addView(chip, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.END).apply {
        setMargins(0, 0, ui.dp(14), ui.dp(14))
    })
    return f
}

/**
 * Reading settings in one sheet: text, layout, colours and eye comfort. Changes show at once.
 * Bible options appear when [bible] is true.
 */
fun readingOptions(m: MainActivity, bible: Boolean = false) {
    val ui = m.ui
    val s = m.settings
    val col = ui.column(16)
    val sec = ui.sections("reading", col)
    fun live(restart: Boolean = false) { if (restart) m.restart() else { m.applyComfort(); m.refresh() } }
    var dialog: android.app.AlertDialog? = null
    fun restartAndClose() { dialog?.dismiss(); m.restart() }

    sec.add("Text").apply {
        addView(ui.row().apply {
            addView(ui.button("A−", primary = false) { s.fontSize = s.fontSize - 1; restartAndClose() })
            addView(ui.text("  ${s.fontSize} sp  ", ui.textSp - 1, ui.p.text))
            addView(ui.button("A+", primary = false) { s.fontSize = s.fontSize + 1; restartAndClose() })
        })
        val fonts = listOf("serif" to "Serif", "sans" to "Sans serif", "condensed" to "Condensed", "mono" to "Monospace")
        addView(ui.choice("Font", fonts.map { it.second }, fonts.indexOfFirst { it.first == s.fontFamily }.coerceAtLeast(0)) { s.fontFamily = fonts[it].first; restartAndClose() })
        addView(ui.check("Bold text", s.boldText) { s.boldText = it; live() })
        addView(ui.slider("Letter spacing", 0, 20, s.letterSpacing, { "${it}%" }) { s.letterSpacing = it; live() })
    }
    sec.add("Layout").apply {
        addView(ui.slider("Line spacing", 100, 220, (s.lineSpacing * 100).toInt(), { "%.2f".format(it / 100f) }) { s.lineSpacing = it / 100f; live() })
        addView(ui.slider("Space between paragraphs", 0, 32, s.paragraphSpacing, { "$it dp" }) { s.paragraphSpacing = it; live() })
        addView(ui.slider("Side margins", 0, 64, s.readerMargin, { "$it dp" }) { s.readerMargin = it; live() })
        val aligns = listOf("start" to "Left", "justify" to "Justified", "center" to "Centred")
        addView(ui.choice("Alignment", aligns.map { it.second }, aligns.indexOfFirst { it.first == s.textAlign }.coerceAtLeast(0)) { s.textAlign = aligns[it].first; live() })
        addView(ui.check("Full screen while reading (hide bars)", s.readingFullscreen) { s.readingFullscreen = it; live() })
        addView(ui.check("Volume keys turn the page", s.volumeKeysScroll) { s.volumeKeysScroll = it })
        addView(ui.check("Keep the screen on while reading", s.readingKeepAwake) { s.readingKeepAwake = it; live() })
        addView(ui.slider("Auto-scroll speed (0 = off)", 0, 10, s.autoScroll, { if (it == 0) "off" else "$it" }) { s.autoScroll = it; m.startAutoScroll() })
    }
    if (bible) sec.add("Bible").apply {
        addView(ui.check("Words of Jesus in red", s.redLetters) { s.redLetters = it; live() })
        addView(ui.check("Verse numbers", s.verseNumbers) { s.verseNumbers = it; live() })
        addView(ui.check("Each verse on its own line", s.versePerLine) { s.versePerLine = it; live() })
        val depths = listOf("Off", "Main sections", "Sections and parts", "Three levels", "Four levels", "Five levels", "All levels")
        addView(ui.choice("Outline headings", depths, s.outlineDepth) { s.outlineDepth = it; live() })
    }
    sec.add("Colours").apply {
        val themes = listOf("light" to "Light", "sepia" to "Sepia", "dark" to "Dark", "black" to "Black (AMOLED)", "grey" to "Grey (e-ink)")
        addView(FlowRow(m).apply {
            themes.forEach { (id, name) -> addView(ui.button(name, primary = s.theme == id) { s.theme = id; s.customBackground = 0; restartAndClose() }) }
        })
        addView(ui.item("Background colour…", if (s.customBackground != 0) "Custom" else "From the theme") {
            ui.pickColor("Background", if (s.customBackground != 0) s.customBackground else ui.p.bg) { s.customBackground = it; restartAndClose() }
        })
        if (s.customBackground != 0) addView(ui.item("Use the theme's background") { s.customBackground = 0; restartAndClose() })
    }
    sec.add("Eye comfort").apply {
        addView(ui.slider("Warm light (blue-light filter)", 0, 80, s.warmth, { if (it == 0) "off" else "$it" }) { s.warmth = it; m.applyComfort() })
        addView(ui.slider("Extra dimming", 0, 70, s.dimming, { if (it == 0) "off" else "$it%" }) { s.dimming = it; m.applyComfort() })
        addView(ui.slider("Brightness in the app (0 = follow phone)", 0, 100, s.brightness.coerceAtLeast(0), { if (it == 0) "phone" else "$it%" }) {
            s.brightness = if (it == 0) -1 else it; m.applyComfort()
        })
        val nights = listOf(-1 to "Off", 19 * 60 to "From 7 pm", 20 * 60 to "From 8 pm", 21 * 60 to "From 9 pm", 22 * 60 to "From 10 pm")
        addView(ui.choice("Automatic night mode (dark until 6 am)", nights.map { it.second }, nights.indexOfFirst { it.first == s.nightFrom }.coerceAtLeast(0)) {
            s.nightFrom = nights[it].first; restartAndClose()
        })
        addView(ui.sub("Tip: Sepia or Dark with a little warm light is easiest on the eyes at night. Take a short break every 20 minutes."))
    }
    dialog = ui.dialog().setTitle("Reading options").setView(ui.scroll(col).also { sec.attach(it) }).setPositiveButton("Done", null).show()
}
