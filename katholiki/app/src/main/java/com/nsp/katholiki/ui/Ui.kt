/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.app.AlertDialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.InputType
import android.text.Layout
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import com.nsp.katholiki.core.Day
import com.nsp.katholiki.core.Liturgy
import com.nsp.katholiki.data.Settings

/** Colours of one theme. */
data class Palette(
    val name: String, val dark: Boolean, val bg: Int, val surface: Int, val text: Int, val sub: Int,
    val divider: Int, var accent: Int, var onAccent: Int, val red: Int,
)

/**
 * Builds the app's views in code (no layout files, no extra libraries), styled from the reader's
 * theme, accent, font and text-size choices.
 */
class Ui(val ctx: Context, val settings: Settings) {
    val p: Palette = palette(Ui.effectiveTheme(settings)).let { base ->
        val bg = settings.customBackground
        if (bg != 0 && base.name != "grey") {
            val dark = luminance(bg) < 0.18
            base.copy(bg = bg, dark = dark, surface = blend(bg, if (dark) Color.WHITE else Color.WHITE, if (dark) 0.07f else 0.6f),
                text = if (dark) 0xFFEDEBE6.toInt() else 0xFF1D1B18.toInt(), sub = if (dark) 0xFFA8A49C.toInt() else 0xFF5F5B54.toInt(),
                divider = blend(bg, if (dark) Color.WHITE else Color.BLACK, 0.12f))
        } else base
    }.also { pal ->
        val acc = if (settings.accent == "custom" && pal.name != "grey") settings.accentColor else accent(settings.accent, pal)
        pal.accent = acc
        pal.onAccent = if (luminance(acc) > 0.55) Color.BLACK else Color.WHITE
    }

    /** Background for the top bar, tab bar and headers: the theme colour, or a gradient. */
    fun barBackground(solid: Int): android.graphics.drawable.Drawable =
        if (settings.gradient && p.name != "grey") GradientDrawable(gradientOrientation(settings.gradientAngle), intArrayOf(p.accent, settings.gradientEnd))
        else android.graphics.drawable.ColorDrawable(solid)

    /** Text colour readable on [barBackground]. */
    fun onBar(normal: Int): Int = if (settings.gradient && p.name != "grey")
        (if (luminance(blend(p.accent, settings.gradientEnd, 0.5f)) > 0.5) Color.BLACK else Color.WHITE) else normal

    val typeface: Typeface = when (settings.fontFamily) {
        "sans" -> Typeface.SANS_SERIF
        "mono" -> Typeface.MONOSPACE
        "condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        else -> Typeface.SERIF
    }
    val textSp = settings.fontSize.toFloat()

    fun dp(v: Int) = (v * ctx.resources.displayMetrics.density + 0.5f).toInt()

    // ---------- views ----------

    fun column(padding: Int = 16): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(padding), dp(padding), dp(padding), dp(padding))
    }

    fun row(): LinearLayout = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }

    fun scroll(child: View): ScrollView = ScrollView(ctx).apply { isFillViewport = true; addView(child) }

    fun text(s: CharSequence, sizeSp: Float = textSp, color: Int = p.text, bold: Boolean = false, reading: Boolean = false): TextView =
        TextView(ctx).apply {
            text = s
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            typeface = if (reading) this@Ui.typeface else Typeface.DEFAULT
            if (bold) setTypeface(typeface, Typeface.BOLD)
            if (reading) {
                setLineSpacing(0f, settings.lineSpacing)
                setTextIsSelectable(true)
                letterSpacing = settings.letterSpacing / 100f
                if (settings.boldText) setTypeface(typeface, Typeface.BOLD)
                when (settings.textAlign) {
                    "justify" -> if (Build.VERSION.SDK_INT >= 26) justificationMode = Layout.JUSTIFICATION_MODE_INTER_WORD
                    "center" -> gravity = Gravity.CENTER_HORIZONTAL
                }
                if (settings.justify && Build.VERSION.SDK_INT >= 26) justificationMode = Layout.JUSTIFICATION_MODE_INTER_WORD
            }
            setLinkTextColor(p.accent)
        }

    fun title(s: String) = text(s, textSp + 4, p.text, bold = true).apply { setPadding(0, dp(8), 0, dp(6)) }
    fun heading(s: String) = text(s.uppercase(), 13f, p.accent, bold = true).apply { setPadding(0, dp(18), 0, dp(6)); letterSpacing = 0.06f }
    fun sub(s: CharSequence) = text(s, (textSp - 3).coerceAtLeast(12f), p.sub)
    fun body(s: CharSequence) = text(s, textSp, p.text, reading = true)

    fun rounded(color: Int, radiusDp: Int = 12, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radiusDp).toFloat()
        stroke?.let { setStroke(dp(1), it) }
    }

    private fun ripple(base: GradientDrawable) = RippleDrawable(ColorStateList.valueOf(withAlpha(p.accent, 60)), base, null)

    fun card(vararg children: View, onClick: (() -> Unit)? = null): LinearLayout = column(14).apply {
        val r = settings.cornerRadius
        background = if (onClick != null) ripple(rounded(p.surface, r, p.divider)) else rounded(p.surface, r, p.divider)
        children.forEach { addView(it) }
        onClick?.let { c -> isClickable = true; setOnClickListener { c() } }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
    }

    fun button(label: String, primary: Boolean = true, onClick: () -> Unit): Button = Button(ctx).apply {
        text = label
        isAllCaps = false
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        setTextColor(if (primary) p.onAccent else p.accent)
        background = ripple(rounded(if (primary) p.accent else Color.TRANSPARENT, 24, if (primary) null else p.accent))
        setPadding(dp(18), dp(10), dp(18), dp(10))
        minHeight = dp(44)
        stateListAnimator = null
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(6), dp(8), dp(6)) }
    }

    fun buttons(vararg b: Button): View = FlowRow(ctx).apply { b.forEach { addView(it) } }

    /** A tappable line in a list: title, optional subtitle, chevron. */
    fun item(title: String, subtitle: String? = null, onClick: () -> Unit): View = row().apply {
        setPadding(dp(4), dp(12), dp(4), dp(12))
        background = ripple(rounded(Color.TRANSPARENT, 8))
        isClickable = true
        setOnClickListener { onClick() }
        addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            addView(text(title, textSp - 1, p.text))
            subtitle?.let { addView(sub(it)) }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(text("›", textSp + 4, p.sub))
    }

    fun divider(): View = View(ctx).apply {
        setBackgroundColor(p.divider)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { setMargins(0, dp(4), 0, dp(4)) }
    }

    fun space(h: Int = 12): View = View(ctx).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }

    fun check(label: String, checked: Boolean, onChange: (Boolean) -> Unit): CheckBox = CheckBox(ctx).apply {
        text = label; isChecked = checked
        setTextColor(p.text); setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp - 2)
        buttonTintList = ColorStateList.valueOf(p.accent)
        setPadding(dp(6), dp(8), 0, dp(8))
        setOnCheckedChangeListener { _, c -> onChange(c) }
    }

    fun input(hint: String, value: String = "", multiLine: Boolean = false, number: Boolean = false, password: Boolean = false): EditText = EditText(ctx).apply {
        setText(value); this.hint = hint
        setTextColor(p.text); setHintTextColor(p.sub)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp - 1)
        background = rounded(p.surface, 10, p.divider)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        inputType = when {
            number -> InputType.TYPE_CLASS_NUMBER
            password -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            multiLine -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            else -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        if (multiLine) { minLines = 4; gravity = Gravity.TOP or Gravity.START }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, dp(4), 0, dp(8)) }
    }

    /** A labelled choice that opens a list dialog. */
    /** Soft grey tint that marks dropdowns and section headers in every theme. */
    fun dropdownColor(): Int = withAlpha(if (p.dark) Color.WHITE else Color.BLACK, if (p.name == "grey") 0 else 16)

    fun dropdownBackground(radius: Int = 10) = if (p.name == "grey") rounded(Color.TRANSPARENT, radius, Color.BLACK) else rounded(dropdownColor(), radius)

    fun choice(label: String, options: List<String>, selected: Int, onPick: (Int) -> Unit): View {
        val value = text(options.getOrElse(selected) { "" } + "  ▾", textSp - 1, p.accent, bold = true)
        return row().apply {
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = ripple(dropdownBackground())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(3); bottomMargin = dp(3) }
            addView(text(label, textSp - 1, p.text), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(value, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(8) })
            setOnClickListener {
                dialog().setTitle(label).setSingleChoiceItems(options.toTypedArray(), selected) { d, which ->
                    value.text = options[which] + "  ▾"; d.dismiss(); onPick(which)
                }.show()
            }
        }
    }

    fun slider(label: String, min: Int, max: Int, value: Int, format: (Int) -> String, onChange: (Int) -> Unit): View = column(0).apply {
        val l = text("$label: ${format(value)}", textSp - 2, p.text)
        addView(l)
        addView(SeekBar(ctx).apply {
            this.max = max - min; progress = value - min
            progressTintList = ColorStateList.valueOf(p.accent); thumbTintList = ColorStateList.valueOf(p.accent)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, v: Int, fromUser: Boolean) { l.text = "$label: ${format(v + min)}" }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { onChange((s?.progress ?: 0) + min) }
            })
        })
        setPadding(dp(4), dp(8), dp(4), dp(8))
    }

    /** Collapsible sections with a "Go to section" menu, so long pages need little scrolling. */
    fun sections(key: String, col: LinearLayout): Sections = Sections(this, key, col)

    /** Colour wheel with brightness, hex entry and preview. */
    fun pickColor(title: String, initial: Int, onPick: (Int) -> Unit) {
        val box = column(12)
        val hsv = FloatArray(3).also { Color.colorToHSV(initial, it) }
        val preview = View(ctx).apply { background = rounded(initial, 10) }
        val hex = input("#RRGGBB", String.format("#%06X", initial and 0xFFFFFF))
        val wheel = ColorWheel(ctx).apply { hue = hsv[0]; sat = hsv[1]; value = hsv[2] }
        fun update(fromHex: Boolean = false) {
            val c = Color.HSVToColor(floatArrayOf(wheel.hue, wheel.sat, wheel.value))
            preview.background = rounded(c, 10)
            if (!fromHex) hex.setText(String.format("#%06X", c and 0xFFFFFF))
        }
        wheel.onChange = { update() }
        box.addView(wheel, LinearLayout.LayoutParams(dp(240), dp(240)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        box.addView(slider("Brightness", 5, 100, (hsv[2] * 100).toInt(), { "$it%" }) { wheel.value = it / 100f; wheel.invalidate(); update() })
        box.addView(preview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)).apply { topMargin = dp(8); bottomMargin = dp(8) })
        box.addView(hex)
        val swatches = FlowRow(ctx)
        listOf(0xFF1E4F91, 0xFF0B7A75, 0xFF2E7D32, 0xFF9A6B00, 0xFFC2410C, 0xFF9E1B32, 0xFFAD1457, 0xFF5E35B1, 0xFF37474F, 0xFF000000, 0xFF8AB4F8, 0xFFE2B44F).forEach { c ->
            swatches.addView(View(ctx).apply {
                background = rounded(c.toInt(), 16); layoutParams = ViewGroup.MarginLayoutParams(dp(32), dp(32)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }
                setOnClickListener { Color.colorToHSV(c.toInt(), hsv); wheel.hue = hsv[0]; wheel.sat = hsv[1]; wheel.value = hsv[2]; wheel.invalidate(); update() }
            })
        }
        box.addView(swatches)
        dialog().setTitle(title).setView(ScrollView(ctx).apply { addView(box) }).setPositiveButton("Use colour") { _, _ ->
            val typed = runCatching { Color.parseColor(hex.text.toString().trim()) }.getOrNull()
            onPick(typed ?: Color.HSVToColor(floatArrayOf(wheel.hue, wheel.sat, wheel.value)))
        }.setNegativeButton("Cancel", null).show()
    }

    fun dialog(): AlertDialog.Builder = AlertDialog.Builder(ctx, if (p.dark) android.R.style.Theme_Material_Dialog_Alert else android.R.style.Theme_Material_Light_Dialog_Alert)

    fun alert(title: String, message: String) = dialog().setTitle(title).setMessage(message).setPositiveButton("OK", null).show()

    companion object {
        fun palette(theme: String): Palette = when (theme) {
            "dark" -> Palette("dark", true, 0xFF121417.toInt(), 0xFF1E2126.toInt(), 0xFFE8E6E1.toInt(), 0xFFA5A29B.toInt(), 0xFF2E3238.toInt(), 0, 0, 0xFFFF7B72.toInt())
            "black" -> Palette("black", true, Color.BLACK, 0xFF0E0E0E.toInt(), 0xFFE0E0E0.toInt(), 0xFF9A9A9A.toInt(), 0xFF262626.toInt(), 0, 0, 0xFFFF6B6B.toInt())
            "sepia" -> Palette("sepia", false, 0xFFF4ECD8.toInt(), 0xFFFBF5E6.toInt(), 0xFF3B2F20.toInt(), 0xFF7A6A55.toInt(), 0xFFE0D3B5.toInt(), 0, 0, 0xFFA8321E.toInt())
            "grey" -> Palette("grey", false, Color.WHITE, Color.WHITE, Color.BLACK, 0xFF555555.toInt(), 0xFF999999.toInt(), 0, 0, Color.BLACK)
            else -> Palette("light", false, 0xFFF7F6F3.toInt(), Color.WHITE, 0xFF1D1B18.toInt(), 0xFF6B675F.toInt(), 0xFFE4E1DA.toInt(), 0, 0, 0xFFB3261E.toInt())
        }

        val accents = listOf("marian" to "Marian blue", "gold" to "Gold", "crimson" to "Crimson", "green" to "Green", "purple" to "Purple",
            "season" to "Liturgical season", "custom" to "My colour (colour wheel)")

        /** The theme in use now: the chosen one, or dark during automatic night hours. */
        fun effectiveTheme(s: Settings): String {
            val from = s.nightFrom
            if (from >= 0 && s.theme != "grey") {
                val c = java.util.Calendar.getInstance()
                val now = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
                val to = s.nightTo
                val night = if (from <= to) now in from until to else now >= from || now < to
                if (night && s.theme != "black") return "dark"
            }
            return s.theme
        }

        fun blend(a: Int, b: Int, t: Float): Int = Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())

        fun gradientOrientation(angle: Int) = when (angle) {
            90 -> GradientDrawable.Orientation.TOP_BOTTOM
            45 -> GradientDrawable.Orientation.TL_BR
            135 -> GradientDrawable.Orientation.TR_BL
            180 -> GradientDrawable.Orientation.RIGHT_LEFT
            else -> GradientDrawable.Orientation.LEFT_RIGHT
        }

        fun accent(name: String, pal: Palette): Int {
            if (pal.name == "grey") return Color.BLACK // e-ink: no colour
            val d = pal.dark
            return when (if (name == "season") seasonAccent(Day.today()) else name) {
                "gold" -> if (d) 0xFFE2B44F.toInt() else 0xFF9A6B00.toInt()
                "crimson" -> if (d) 0xFFFF8A80.toInt() else 0xFF9E1B32.toInt()
                "green" -> if (d) 0xFF7BD389.toInt() else 0xFF2E7D32.toInt()
                "purple" -> if (d) 0xFFC9A7F5.toInt() else 0xFF5E35B1.toInt()
                "white" -> if (d) 0xFFE8E6E1.toInt() else 0xFF8A6D1F.toInt()
                else -> if (d) 0xFF8AB4F8.toInt() else 0xFF1E4F91.toInt()
            }
        }

        /** Liturgical colours: purple in Advent and Lent, gold for Christmas and Easter, green otherwise. */
        fun seasonAccent(day: Day) = when (Liturgy.season(day)) {
            Liturgy.Season.ADVENT, Liturgy.Season.LENT -> "purple"
            Liturgy.Season.TRIDUUM -> "crimson"
            Liturgy.Season.CHRISTMAS, Liturgy.Season.EASTER -> "gold"
            Liturgy.Season.ORDINARY -> "green"
        }

        fun withAlpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)

        fun luminance(c: Int): Double {
            fun ch(x: Int) = (x / 255.0).let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
            return 0.2126 * ch(Color.red(c)) + 0.7152 * ch(Color.green(c)) + 0.0722 * ch(Color.blue(c))
        }
    }
}

/** A row that wraps its children onto new lines, for groups of buttons. */
class FlowRow(context: Context) : ViewGroup(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxW = MeasureSpec.getSize(widthMeasureSpec)
        var x = 0; var y = 0; var lineH = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            measureChildWithMargins(c, widthMeasureSpec, 0, heightMeasureSpec, 0)
            val lp = c.layoutParams as MarginLayoutParams
            val w = c.measuredWidth + lp.leftMargin + lp.rightMargin
            val h = c.measuredHeight + lp.topMargin + lp.bottomMargin
            if (x + w > maxW && x > 0) { x = 0; y += lineH; lineH = 0 }
            x += w; lineH = maxOf(lineH, h)
        }
        setMeasuredDimension(maxW, resolveSize(y + lineH, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxW = r - l
        var x = 0; var y = 0; var lineH = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            val lp = c.layoutParams as MarginLayoutParams
            val w = c.measuredWidth + lp.leftMargin + lp.rightMargin
            val h = c.measuredHeight + lp.topMargin + lp.bottomMargin
            if (x + w > maxW && x > 0) { x = 0; y += lineH; lineH = 0 }
            c.layout(x + lp.leftMargin, y + lp.topMargin, x + lp.leftMargin + c.measuredWidth, y + lp.topMargin + c.measuredHeight)
            x += w; lineH = maxOf(lineH, h)
        }
    }

    override fun generateLayoutParams(attrs: android.util.AttributeSet?) = MarginLayoutParams(context, attrs)
    override fun generateDefaultLayoutParams() = MarginLayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
    override fun generateLayoutParams(p: LayoutParams?) = MarginLayoutParams(p)
    override fun checkLayoutParams(p: LayoutParams?) = p is MarginLayoutParams
}

/** System bar and keyboard sizes for [insets] (zero where the window already keeps clear of them). */
@Suppress("DEPRECATION")
private fun barSizes(insets: android.view.WindowInsets): IntArray =
    if (android.os.Build.VERSION.SDK_INT >= 30) {
        val t = android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout()
        val bars = insets.getInsets(t)
        val ime = insets.getInsets(android.view.WindowInsets.Type.ime())
        intArrayOf(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
    } else intArrayOf(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)

/**
 * Keeps the app clear of the status bar, navigation bar and keyboard. Android 15 draws apps
 * edge-to-edge, so without this the top bar and tab bar slide under the system bars.
 */
fun applyInsets(root: View, topSpace: View, bottomSpace: View) {
    root.setOnApplyWindowInsetsListener { v, insets ->
        val s = barSizes(insets)
        v.setPadding(s[0], 0, s[2], 0)
        topSpace.layoutParams = topSpace.layoutParams.apply { height = s[1] }
        bottomSpace.layoutParams = bottomSpace.layoutParams.apply { height = s[3] }
        insets
    }
    root.requestApplyInsets()
}

/** Same as [applyInsets] for simple screens: adds the bar sizes to the view's own padding. */
fun padForSystemBars(root: View) {
    val l = root.paddingLeft; val t = root.paddingTop; val r = root.paddingRight; val b = root.paddingBottom
    root.setOnApplyWindowInsetsListener { v, insets ->
        val s = barSizes(insets)
        v.setPadding(l + s[0], t + s[1], r + s[2], b + s[3])
        insets
    }
    root.requestApplyInsets()
}


/**
 * Hue (around) and saturation (from the centre) wheel. Brightness is set separately.
 */
class ColorWheel(context: Context) : View(context) {
    var hue = 0f; var sat = 1f; var value = 1f
    var onChange: (() -> Unit)? = null
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val ring = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = 4f }

    override fun onDraw(c: android.graphics.Canvas) {
        val r = minOf(width, height) / 2f - 6f; val cx = width / 2f; val cy = height / 2f
        val hues = IntArray(13) { Color.HSVToColor(floatArrayOf((it * 30f) % 360f, 1f, value)) }
        paint.shader = android.graphics.SweepGradient(cx, cy, hues, null)
        c.drawCircle(cx, cy, r, paint)
        paint.shader = android.graphics.RadialGradient(cx, cy, r, Color.HSVToColor(floatArrayOf(0f, 0f, value)), Color.TRANSPARENT, android.graphics.Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, paint)
        paint.shader = null
        val a = Math.toRadians(hue.toDouble())
        val x = cx + (Math.cos(a) * sat * r).toFloat(); val y = cy + (Math.sin(a) * sat * r).toFloat()
        ring.color = if (value > 0.5f) Color.BLACK else Color.WHITE
        c.drawCircle(x, y, 14f, ring)
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: android.view.MotionEvent): Boolean {
        val r = minOf(width, height) / 2f - 6f
        val dx = e.x - width / 2f; val dy = e.y - height / 2f
        hue = ((Math.toDegrees(Math.atan2(dy.toDouble(), dx.toDouble())) + 360) % 360).toFloat()
        sat = (Math.hypot(dx.toDouble(), dy.toDouble()) / r).toFloat().coerceIn(0f, 1f)
        parent?.requestDisallowInterceptTouchEvent(true)
        invalidate(); onChange?.invoke()
        return true
    }
}

/**
 * Collapsible sections plus a "Go to section" menu at the top. Open/closed state is remembered
 * while the app runs.
 */
class Sections(private val ui: Ui, private val key: String, private val col: LinearLayout) {
    private val entries = ArrayList<Triple<String, View, LinearLayout>>()
    private var scroll: ScrollView? = null

    init {
        col.addView(ui.row().apply {
            setPadding(0, 0, 0, ui.dp(4))
            addView(ui.text("☰  Go to section ▾", ui.textSp - 2, ui.p.accent, bold = true).apply {
                background = ui.dropdownBackground(16)
                setPadding(ui.dp(4), ui.dp(8), ui.dp(12), ui.dp(8))
                setOnClickListener { jump() }
            })
            addView(View(ui.ctx), LinearLayout.LayoutParams(0, 1, 1f))
            addView(ui.text("Expand all", ui.textSp - 3, ui.p.sub).apply { setPadding(ui.dp(8), ui.dp(8), ui.dp(4), ui.dp(8)); setOnClickListener { setAll(true) } })
            addView(ui.text("Collapse all", ui.textSp - 3, ui.p.sub).apply { setPadding(ui.dp(8), ui.dp(8), ui.dp(4), ui.dp(8)); setOnClickListener { setAll(false) } })
        })
    }

    /** Adds a section and returns the container for its content. */
    fun add(title: String, open: Boolean = true): LinearLayout {
        val id = "$key/$title"
        val isOpen = state[id] ?: open
        val body = LinearLayout(ui.ctx).apply { orientation = LinearLayout.VERTICAL; visibility = if (isOpen) View.VISIBLE else View.GONE }
        val arrow = ui.text(if (isOpen) "▾" else "▸", 16f, ui.p.accent, bold = true)
        val header = ui.row().apply {
            setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12))
            background = ui.dropdownBackground()
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = ui.dp(10); bottomMargin = ui.dp(6) }
            addView(ui.text(title.uppercase(), 13f, ui.p.accent, bold = true).apply { letterSpacing = 0.06f }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(arrow)
            setOnClickListener {
                val show = body.visibility != View.VISIBLE
                body.visibility = if (show) View.VISIBLE else View.GONE
                arrow.text = if (show) "▾" else "▸"; state[id] = show
            }
        }
        col.addView(header); col.addView(body)
        entries += Triple(title, header, body)
        return body
    }

    fun attach(sv: ScrollView): ScrollView { scroll = sv; return sv }

    private fun setAll(open: Boolean) = entries.forEach { (t, h, b) ->
        b.visibility = if (open) View.VISIBLE else View.GONE
        ((h as LinearLayout).getChildAt(1) as TextView).text = if (open) "▾" else "▸"
        state["$key/$t"] = open
    }

    private fun jump() {
        val titles = listOf("↑ Top") + entries.map { it.first }
        ui.dialog().setTitle("Go to section").setItems(titles.toTypedArray()) { _, i ->
            if (i == 0) { scroll?.smoothScrollTo(0, 0); return@setItems }
            val (t, h, b) = entries[i - 1]
            b.visibility = View.VISIBLE; ((h as LinearLayout).getChildAt(1) as TextView).text = "▾"; state["$key/$t"] = true
            h.post { scroll?.smoothScrollTo(0, h.top) }
        }.show()
    }

    companion object { private val state = HashMap<String, Boolean>() }
}
