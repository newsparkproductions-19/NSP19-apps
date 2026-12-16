/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.nsp.katholiki.app.Disguise
import com.nsp.katholiki.core.Calc
import com.nsp.katholiki.core.Passcode
import com.nsp.katholiki.data.Settings

/** Opens the real app after the passcode is accepted. */
private fun Activity.unlock() {
    Disguise.unlocked = true
    startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    finish()
    overridePendingTransition(0, 0)
}

private fun Activity.secure() = window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

/**
 * A plain, fully working calculator. Typing the passcode digits and pressing "=" opens KATHOLIKI;
 * any other sum is simply worked out.
 */
class CalculatorActivity : Activity() {
    private var expr = ""
    private lateinit var display: TextView
    private lateinit var history: TextView
    private lateinit var settings: Settings

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        secure()
        settings = Settings(this)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val bg = Color.rgb(32, 33, 36)
        window.statusBarColor = bg
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(dp(12), dp(24), dp(12), dp(12)) }
        history = TextView(this).apply { textSize = 18f; setTextColor(Color.GRAY); gravity = Gravity.END }
        display = TextView(this).apply { textSize = 44f; setTextColor(Color.WHITE); gravity = Gravity.END; text = "0"; maxLines = 2 }
        root.addView(history, LinearLayout.LayoutParams(-1, 0, 1f).apply { })
        root.addView(display, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })
        history.gravity = Gravity.END or Gravity.BOTTOM
        val keys = listOf("C", "( )", "%", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "⌫", "0", ".", "=")
        val grid = GridLayout(this).apply { columnCount = 4 }
        keys.forEach { k ->
            val b = Button(this).apply {
                text = k; textSize = 24f; isAllCaps = false
                setTextColor(if (k == "=") Color.BLACK else Color.WHITE)
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = dp(40).toFloat()
                    setColor(when { k == "=" -> Color.rgb(138, 180, 248); k in listOf("÷", "×", "−", "+", "%", "( )", "C") -> Color.rgb(60, 64, 67); else -> Color.rgb(48, 49, 52) })
                }
                setOnClickListener { press(k) }
            }
            grid.addView(b, GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED, 1f), GridLayout.spec(GridLayout.UNDEFINED, 1f)).apply {
                width = 0; height = dp(72); setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        root.addView(grid, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
        padForSystemBars(root)
    }

    private fun press(k: String) {
        when (k) {
            "C" -> { expr = ""; history.text = "" }
            "⌫" -> expr = expr.dropLast(1)
            "( )" -> expr += if (expr.count { it == '(' } > expr.count { it == ')' } && expr.lastOrNull()?.let { it.isDigit() || it == ')' } == true) ")" else "("
            "=" -> {
                val hash = settings.passcodeHash
                if (hash != null && expr.all { it.isDigit() } && expr.isNotEmpty() && Passcode.verify(expr, hash)) { expr = ""; unlock(); return }
                try {
                    val r = Calc.format(Calc.evaluate(expr))
                    history.text = expr; expr = r
                } catch (e: Calc.CalcError) { history.text = "Error" }
            }
            else -> expr += k
        }
        display.text = expr.ifEmpty { "0" }
    }
}

/**
 * A plain notes app (the notes are real and kept). Typing the passphrase in the search bar and
 * pressing search/enter opens KATHOLIKI.
 */
class NotepadActivity : Activity() {
    private lateinit var settings: Settings
    private data class Note(val id: Long, var title: String, var body: String, var updated: Long)
    private val notes = ArrayList<Note>()
    private var editing: Note? = null
    private lateinit var root: android.widget.FrameLayout
    private var query = ""
    private var density = 1f
    private fun dp(v: Int) = (v * density + 0.5f).toInt()
    private val bg = Color.rgb(255, 255, 255)
    private val ink = Color.rgb(32, 33, 36)
    private val faint = Color.rgb(95, 99, 104)
    private val accent = Color.rgb(242, 170, 0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        secure()
        settings = Settings(this)
        density = resources.displayMetrics.density
        load()
        root = android.widget.FrameLayout(this).apply { setBackgroundColor(bg) }
        setContentView(root)
        padForSystemBars(root)
        showList()
    }

    private fun load() {
        notes.clear()
        runCatching {
            val a = org.json.JSONArray(settings.notesJson)
            for (i in 0 until a.length()) a.getJSONObject(i).let { o -> notes += Note(o.getLong("id"), o.optString("title"), o.optString("body"), o.optLong("updated")) }
        }
        if (notes.isEmpty() && settings.notes.isNotBlank()) notes += Note(System.currentTimeMillis(), "", settings.notes, System.currentTimeMillis())
    }

    private fun save() {
        settings.notesJson = org.json.JSONArray(notes.map { org.json.JSONObject().put("id", it.id).put("title", it.title).put("body", it.body).put("updated", it.updated) }).toString()
    }

    private fun showList() {
        editing = null
        root.removeAllViews()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), 0) }
        col.addView(TextView(this).apply { text = "Notes"; textSize = 28f; setTypeface(typeface, Typeface.BOLD); setTextColor(ink); setPadding(dp(4), dp(8), 0, dp(12)) })
        val search = EditText(this).apply {
            hint = "Search notes"; setSingleLine(); imeOptions = EditorInfo.IME_ACTION_SEARCH
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            setText(query); setTextColor(ink); setHintTextColor(faint); textSize = 16f
            background = android.graphics.drawable.GradientDrawable().apply { setColor(Color.rgb(241, 243, 244)); cornerRadius = dp(24).toFloat() }
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        col.addView(search, LinearLayout.LayoutParams(-1, -2))
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, dp(96)) }
        val scroll = android.widget.ScrollView(this).apply { addView(list) }
        col.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        fun fill() {
            list.removeAllViews()
            val q = query.trim()
            val shown = notes.sortedByDescending { it.updated }.filter { q.isEmpty() || it.title.contains(q, true) || it.body.contains(q, true) }
            if (shown.isEmpty()) list.addView(TextView(this).apply { text = if (q.isEmpty()) "No notes yet. Tap + to write one." else "No matching notes."; setTextColor(faint); setPadding(dp(4), dp(24), 0, 0) })
            shown.forEach { n ->
                list.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = android.graphics.drawable.GradientDrawable().apply { setColor(bg); setStroke(dp(1), Color.rgb(218, 220, 224)); cornerRadius = dp(12).toFloat() }
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    val title = n.title.ifBlank { n.body.lineSequence().firstOrNull { it.isNotBlank() } ?: "Untitled" }
                    addView(TextView(context).apply { text = title; textSize = 16f; setTypeface(typeface, Typeface.BOLD); setTextColor(ink); maxLines = 1 })
                    val rest = if (n.title.isBlank()) n.body.lines().drop(1).joinToString(" ") else n.body
                    if (rest.isNotBlank()) addView(TextView(context).apply { text = rest.trim(); textSize = 14f; setTextColor(faint); maxLines = 3 })
                    addView(TextView(context).apply { text = android.text.format.DateFormat.getMediumDateFormat(context).format(java.util.Date(n.updated)); textSize = 12f; setTextColor(faint); setPadding(0, dp(4), 0, 0) })
                    setOnClickListener { edit(n) }
                    setOnLongClickListener {
                        android.app.AlertDialog.Builder(context).setMessage("Delete this note?").setPositiveButton("Delete") { _, _ -> notes.remove(n); save(); fill() }
                            .setNegativeButton("Cancel", null).show(); true
                    }
                }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
            }
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) { query = s?.toString() ?: ""; fill() }
        })
        search.setOnEditorActionListener { v, action, ev ->
            val enter = action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_DONE || ev?.keyCode == android.view.KeyEvent.KEYCODE_ENTER
            if (enter) {
                val hash = settings.passcodeHash
                if (hash != null && Passcode.verify(v.text.toString(), hash)) { query = ""; unlock(); return@setOnEditorActionListener true }
            }
            enter
        }
        fill()
        root.addView(col)
        val fab = TextView(this).apply {
            text = "+"; textSize = 30f; gravity = Gravity.CENTER; setTextColor(ink)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(accent); cornerRadius = dp(20).toFloat() }
            elevation = dp(6).toFloat(); contentDescription = "New note"
            setOnClickListener { val n = Note(System.currentTimeMillis(), "", "", System.currentTimeMillis()); notes += n; edit(n) }
        }
        root.addView(fab, android.widget.FrameLayout.LayoutParams(dp(60), dp(60), Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(20), dp(24)) })
    }

    private fun edit(n: Note) {
        editing = n
        root.removeAllViews()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), 0) }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bar.addView(TextView(this).apply { text = "‹"; textSize = 30f; setTextColor(ink); setPadding(dp(10), 0, dp(16), dp(4)); setOnClickListener { finishEdit() } })
        bar.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        bar.addView(TextView(this).apply { text = "Done"; textSize = 16f; setTextColor(Color.rgb(176, 112, 0)); setTypeface(typeface, Typeface.BOLD); setPadding(dp(12), dp(8), dp(12), dp(8)); setOnClickListener { finishEdit() } })
        col.addView(bar)
        val title = EditText(this).apply {
            setText(n.title); hint = "Title"; textSize = 22f; setTypeface(typeface, Typeface.BOLD); setTextColor(ink); setHintTextColor(faint); background = null
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        val body = EditText(this).apply {
            setText(n.body); hint = "Note"; textSize = 17f; setTextColor(ink); setHintTextColor(faint); background = null; gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setLineSpacing(0f, 1.25f)
        }
        val watcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) { n.title = title.text.toString(); n.body = body.text.toString(); n.updated = System.currentTimeMillis() }
        }
        title.addTextChangedListener(watcher); body.addTextChangedListener(watcher)
        col.addView(title, LinearLayout.LayoutParams(-1, -2))
        col.addView(android.widget.ScrollView(this).apply { isFillViewport = true; addView(body) }, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(col)
        if (n.body.isEmpty()) body.requestFocus()
    }

    private fun finishEdit() {
        editing?.let { n -> if (n.title.isBlank() && n.body.isBlank()) notes.remove(n) }
        save(); showList()
    }

    @Deprecated("Activity back handling for all API levels")
    override fun onBackPressed() { if (editing != null) finishEdit() else @Suppress("DEPRECATION") super.onBackPressed() }

    override fun onPause() { super.onPause(); save() }
}
