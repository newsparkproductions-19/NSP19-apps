/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.nsp.katholiki.R
import com.nsp.katholiki.app.Disguise
import com.nsp.katholiki.data.Bible
import com.nsp.katholiki.data.Commentary
import com.nsp.katholiki.data.Library
import com.nsp.katholiki.data.PlanStore
import com.nsp.katholiki.data.Settings
import java.util.concurrent.Executors

/** One page of the app. Screens build their views in code and can be stacked. */
abstract class Screen(val m: MainActivity) {
    val ui get() = m.ui
    val settings get() = m.settings
    abstract val title: String
    /** Tab this screen belongs to (0 Today, 1 Bible, 2 Plans, 3 Pray, 4 More, 5 Settings). */
    abstract val tab: Int
    abstract fun build(): View
    /** Optional action in the top bar: label and what it does. */
    open val action: Pair<String, () -> Unit>? = null
    /** Reading screens get reading options (full screen, auto-scroll, volume keys). */
    open val reading: Boolean = false
    /** Key of the tip shown at the top of this page (see Tutorials). */
    open val tip: String? = null
    open fun onLeave() {}
}

/**
 * The app's single window: a top bar, the current screen and five tabs. Using one activity and
 * code-built views keeps the app small and fast on old phones.
 */
class MainActivity : Activity() {
    companion object {
        /** Tab id → icon and name. Ids: 0 Today, 1 Bible, 2 Plans, 3 Pray, 4 More, 5 Settings, 6 Meditate, 7 Books, 8 Readings. */
        val TABS = listOf(R.drawable.ic_today to "Today", R.drawable.ic_bible to "Bible", R.drawable.ic_plans to "Plans",
            R.drawable.ic_pray to "Pray", R.drawable.ic_more to "More", R.drawable.ic_settings to "Settings", R.drawable.ic_meditate to "Meditate",
            R.drawable.ic_books to "Books", R.drawable.ic_readings to "Daily readings")
    }

    lateinit var settings: Settings
    lateinit var ui: Ui
    val bible: Bible by lazy { currentBible() }
    val commentaries: List<Commentary> by lazy { Commentary.bundled(this) + library.items().filter { it.isCommentary }.map { library.commentary(it) } }
    val plans: PlanStore by lazy { PlanStore(this) }
    val library: Library by lazy { Library(this) }

    private val stack = ArrayList<Screen>()
    private lateinit var content: FrameLayout
    private lateinit var titleView: TextView
    private lateinit var backView: TextView
    private lateinit var actionView: TextView
    private val tabViews = ArrayList<Pair<Int, TextView>>()
    private lateinit var warmView: View
    private lateinit var dimView: View
    private val io = Executors.newFixedThreadPool(3)
    private val main = Handler(Looper.getMainLooper())
    private val results = HashMap<Int, (Int, Intent?) -> Unit>()
    private var nextRequest = 1
    /** True while another app (file picker, email) is in front on our behalf: don't lock. */
    var awaitingResult = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(this)
        if (needsUnlock()) { openDisguise(); return }
        ui = Ui(this, settings)
        setTheme(if (ui.p.dark) android.R.style.Theme_Material_NoActionBar else android.R.style.Theme_Material_Light_NoActionBar)
        if (settings.secureScreen || settings.disguise != "none") window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        window.statusBarColor = ui.p.bg
        window.navigationBarColor = ui.p.surface
        if (Build.VERSION.SDK_INT >= 23 && !ui.p.dark) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }
        val frame = buildFrame()
        setContentView(frame)
        if (savedInstanceState == null && !intent.getBooleanExtra("restarted", false)) welcome(frame as FrameLayout)
        com.nsp.katholiki.app.CrashLog.take(this)?.let { report ->
            ui.dialog().setTitle("KATHOLIKI closed unexpectedly").setMessage("Would you like to email a short technical report to help fix it? You can read it before sending.")
                .setPositiveButton("Send report") { _, _ -> sendReport(report) }.setNegativeButton("No thanks", null).show()
        }
        val start = savedInstanceState?.getInt("tab") ?: settings.startTab.takeIf { it !in settings.hiddenTabs } ?: 0
        showTab(start)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        stack.lastOrNull()?.let { outState.putInt("tab", it.tab) }
    }

    private fun needsUnlock() = settings.disguise != "none" && settings.passcodeHash != null && !Disguise.unlocked

    private fun openDisguise() {
        startActivity(Intent(this, if (settings.disguise == "notepad") NotepadActivity::class.java else CalculatorActivity::class.java))
        finish()
    }

    override fun onResume() {
        super.onResume()
        awaitingResult = false
        if (::ui.isInitialized && needsUnlock()) openDisguise()
    }

    override fun onStop() {
        super.onStop()
        // leaving the app locks it again when it is disguised
        if (!awaitingResult && !isChangingConfigurations && settings.disguise != "none") Disguise.unlocked = false
    }

    private fun buildFrame(): View {
        val pos = settings.tabPosition
        val side = pos == "left" || pos == "right"
        // Spacers under the status bar and above the navigation bar / keyboard (edge-to-edge on Android 15+).
        val statusSpace = View(this).apply { background = ui.barBackground(ui.p.bg) }
        val navSpace = View(this).apply { if (pos == "bottom") background = ui.barBackground(ui.p.surface) else setBackgroundColor(ui.p.bg) }
        val outer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(ui.p.bg) }
        outer.addView(statusSpace, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0))

        val bar = ui.row().apply { setPadding(ui.dp(8), ui.dp(10), ui.dp(12), ui.dp(10)); background = ui.barBackground(ui.p.bg) }
        val barText = ui.onBar(ui.p.text)
        backView = ui.text("‹", 30f, barText).apply {
            setPadding(ui.dp(10), 0, ui.dp(12), ui.dp(4)); setOnClickListener { onBackPressed() }
            contentDescription = "Back"
        }
        titleView = ui.text("", 20f, barText, bold = true).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }
        actionView = ui.text("", 15f, if (settings.gradient && ui.p.name != "grey") barText else ui.p.accent, bold = true).apply { setPadding(ui.dp(12), ui.dp(6), ui.dp(4), ui.dp(6)) }
        bar.addView(backView)
        bar.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = ui.dp(4) })
        bar.addView(actionView)
        content = FrameLayout(this)

        val nav = LinearLayout(this).apply {
            orientation = if (side) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            background = ui.barBackground(ui.p.surface)
            if (side) gravity = Gravity.CENTER_VERTICAL
        }
        tabViews.clear()
        settings.tabOrder.filter { it !in settings.hiddenTabs && it in TABS.indices }.forEach { i ->
            val (icon, label) = TABS[i]
            val t = TextView(this).apply {
                text = if (settings.tabLabels) label else ""; gravity = Gravity.CENTER; textSize = 11f; maxLines = 2
                setCompoundDrawablesWithIntrinsicBounds(0, icon, 0, 0)
                compoundDrawablePadding = ui.dp(2)
                setPadding(ui.dp(4), ui.dp(8), ui.dp(4), ui.dp(8)); setOnClickListener { showTab(i) }
                setOnLongClickListener { push(TabsScreen(this@MainActivity)); true }
                contentDescription = label
            }
            tabViews.add(i to t)
            nav.addView(t, if (side) LinearLayout.LayoutParams(ui.dp(76), 0, 1f).apply { }
                else LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        fun line(vertical: Boolean) = View(this).apply { setBackgroundColor(ui.p.divider) }.let { v ->
            v to if (vertical) LinearLayout.LayoutParams(ui.dp(1), ViewGroup.LayoutParams.MATCH_PARENT)
            else LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(1))
        }
        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        when (pos) {
            "top" -> {
                outer.addView(bar)
                outer.addView(nav)
                line(false).let { (v, lp) -> outer.addView(v, lp) }
                outer.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            }
            "left", "right" -> {
                outer.addView(bar)
                val main = FrameLayout(this).apply { addView(content) }
                val sideNav = android.widget.ScrollView(this).apply { isFillViewport = true; setBackgroundColor(ui.p.surface); addView(nav) }
                if (pos == "left") {
                    body.addView(sideNav, LinearLayout.LayoutParams(ui.dp(76), ViewGroup.LayoutParams.MATCH_PARENT))
                    line(true).let { (v, lp) -> body.addView(v, lp) }
                    body.addView(main, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
                } else {
                    body.addView(main, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
                    line(true).let { (v, lp) -> body.addView(v, lp) }
                    body.addView(sideNav, LinearLayout.LayoutParams(ui.dp(76), ViewGroup.LayoutParams.MATCH_PARENT))
                }
                outer.addView(body, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            }
            else -> {
                outer.addView(bar)
                outer.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
                line(false).let { (v, lp) -> outer.addView(v, lp) }
                outer.addView(nav)
            }
        }
        outer.addView(navSpace, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0))
        applyInsets(outer, statusSpace, navSpace)
        this.topBar = bar; this.navBar = if (side) (nav.parent as View) else nav
        // eye comfort: a warm filter and a dimming veil over everything (they let touches through)
        val frame = FrameLayout(this)
        frame.addView(outer)
        warmView = View(this).apply { isClickable = false; isFocusable = false }
        dimView = View(this).apply { isClickable = false; isFocusable = false }
        frame.addView(warmView); frame.addView(dimView)
        applyComfort()
        return frame
    }

    fun showTab(i: Int) {
        stack.lastOrNull()?.onLeave()
        stack.clear()
        push(when (i) { 1 -> BibleScreen(this); 2 -> PlansScreen(this); 3 -> PrayScreen(this); 4 -> MoreScreen(this); 5 -> SettingsScreen(this); 6 -> MeditationsScreen(this); 7 -> BooksScreen(this); 8 -> ReadingsScreen(this); else -> TodayScreen(this) })
    }

    fun push(screen: Screen) {
        stack.lastOrNull()?.onLeave()
        stack.add(screen)
        render()
    }

    /** Replaces the current screen (e.g. after a change) without growing the stack. */
    fun replace(screen: Screen) {
        stack.lastOrNull()?.onLeave()
        if (stack.isNotEmpty()) stack.removeAt(stack.size - 1)
        stack.add(screen)
        render()
    }

    fun refresh() = render()

    fun isTopScreen(s: Screen) = stack.lastOrNull() === s

    /** The scrolling text of the reading screen on show, for auto-scroll and volume keys. */
    var readerScroll: android.widget.ScrollView? = null
    private var lastShown: Screen? = null
    private val autoScroller = object : Runnable {
        override fun run() {
            val sv = readerScroll ?: return
            val speed = settings.autoScroll
            if (speed <= 0 || stack.lastOrNull()?.reading != true) return
            sv.scrollBy(0, speed)
            main.postDelayed(this, 40)
        }
    }

    fun startAutoScroll() { main.removeCallbacks(autoScroller); if (settings.autoScroll > 0) main.postDelayed(autoScroller, 600) }
    fun stopAutoScroll() = main.removeCallbacks(autoScroller)

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        val sv = readerScroll
        if (settings.volumeKeysScroll && sv != null && stack.lastOrNull()?.reading == true &&
            (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP)) {
            val page = (sv.height * 0.85f).toInt()
            sv.smoothScrollBy(0, if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) page else -page)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun render() {
        val s = stack.last()
        titleView.text = s.title
        backView.visibility = if (stack.size > 1) View.VISIBLE else View.GONE
        val a = s.action
        actionView.text = a?.first ?: ""
        actionView.setOnClickListener { a?.second?.invoke() }
        val keepY = if (s === lastShown) readerScroll?.scrollY ?: (content.getChildAt(0) as? android.widget.ScrollView)?.scrollY else null
        lastShown = s
        content.removeAllViews()
        readerScroll = null
        stopAutoScroll()
        val built = try { s.build() } catch (e: Exception) {
            com.nsp.katholiki.app.CrashLog.record(this, e, "screen ${s.javaClass.simpleName}")
            errorView(s, e)
        }
        val banner = runCatching { Tutorials.banner(this, s.tip) }.getOrNull()
        content.addView(if (banner == null) built else LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(banner)
            addView(built, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        })
        setReadingFullscreen(s.reading && settings.readingFullscreen)
        if (s.reading && settings.readingKeepAwake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else if (s !is RosaryScreen) window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (s.reading) startAutoScroll()
        keepY?.let { y -> (readerScroll ?: content.getChildAt(0) as? android.widget.ScrollView)?.let { sv -> sv.post { sv.scrollTo(0, y) } } }
        val onBar = settings.gradient && ui.p.name != "grey"
        tabViews.forEach { (i, t) ->
            val c = if (onBar) (if (i == s.tab) ui.onBar(ui.p.text) else Ui.withAlpha(ui.onBar(ui.p.text), 170)) else if (i == s.tab) ui.p.accent else ui.p.sub
            t.setTextColor(c)
            t.compoundDrawables[1]?.mutate()?.setTint(c)
            t.setBackgroundColor(if (i == s.tab) Ui.withAlpha(if (onBar) Color.WHITE else ui.p.accent, if (onBar) 40 else 28) else Color.TRANSPARENT)
        }
    }

    @Deprecated("Activity back handling for all API levels")
    override fun onBackPressed() {
        if (stack.size > 1) {
            stack.removeAt(stack.size - 1).onLeave()
            render()
        } else if (stack.lastOrNull()?.tab != home()) {
            showTab(home())
        } else {
            @Suppress("DEPRECATION") super.onBackPressed()
        }
    }

    /** Shown instead of a screen that failed, so one problem never closes the whole app. */
    private fun errorView(s: Screen, e: Exception): View = ui.column().apply {
        addView(ui.title("Something went wrong"))
        addView(ui.body("This page could not be shown (${e.javaClass.simpleName}). The rest of KATHOLIKI still works."))
        addView(ui.buttons(
            ui.button("Go back") { onBackPressed() },
            ui.button("Send a report", primary = false) { sendReport(com.nsp.katholiki.app.CrashLog.take(this@MainActivity) ?: e.toString()) },
        ))
    }

    fun sendReport(text: String) {
        val i = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:")).putExtra(Intent.EXTRA_EMAIL, arrayOf(SupportScreen.EMAIL))
            .putExtra(Intent.EXTRA_SUBJECT, "KATHOLIKI problem report").putExtra(Intent.EXTRA_TEXT, "What were you doing when it happened?\n\n\n---\n$text")
        awaitingResult = true
        runCatching { startActivity(i) }.onFailure { awaitingResult = false; ui.alert("No email app", "Please write to ${SupportScreen.EMAIL}.") }
    }

    /**
     * A short welcome on opening: a cross fades and grows, then a greeting. The first time it
     * leads into the tour. Skipped when animations are turned off (in the app or in Android).
     */
    private fun welcome(frame: FrameLayout) {
        val first = !settings.firstRunDone
        val systemAnimations = runCatching { android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
        val animate = settings.welcomeAnimation && systemAnimations > 0f && settings.disguise == "none"
        fun afterWelcome() {
            if (first) {
                settings.firstRunDone = true
                if (settings.tutorials) Tutorials.tour(this)
            }
        }
        if (!animate) { afterWelcome(); return }
        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; isClickable = true
            background = if (settings.gradient && ui.p.name != "grey") android.graphics.drawable.GradientDrawable(Ui.gradientOrientation(90), intArrayOf(ui.p.accent, settings.gradientEnd))
                else android.graphics.drawable.ColorDrawable(ui.p.bg)
        }
        val onColor = if (settings.gradient && ui.p.name != "grey") ui.onBar(ui.p.text) else ui.p.accent
        val cross = ui.text("✝", 72f, onColor).apply { gravity = Gravity.CENTER; alpha = 0f; scaleX = 0.6f; scaleY = 0.6f }
        val name = settings.userName
        val hello = ui.text(if (first) "Welcome to KATHOLIKI" else if (name.isNotEmpty()) "Peace be with you, $name" else "Peace be with you",
            22f, if (onColor == ui.p.accent) ui.p.text else onColor, bold = true).apply { gravity = Gravity.CENTER; alpha = 0f; translationY = ui.dp(16).toFloat() }
        val sub = ui.text(if (first) "Prayer · Scripture · Peace" else formatDay(com.nsp.katholiki.core.Day.today()), 14f,
            if (onColor == ui.p.accent) ui.p.sub else onColor).apply { gravity = Gravity.CENTER; alpha = 0f }
        overlay.addView(cross); overlay.addView(hello); overlay.addView(sub)
        frame.addView(overlay, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        var closed = false
        fun close() {
            if (closed) return
            closed = true
            overlay.animate().alpha(0f).setDuration(350).withEndAction { frame.removeView(overlay); afterWelcome() }.start()
        }
        overlay.setOnClickListener { close() }
        cross.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(600).start()
        hello.animate().alpha(1f).translationY(0f).setStartDelay(350).setDuration(500).start()
        sub.animate().alpha(1f).setStartDelay(650).setDuration(450).start()
        main.postDelayed({ close() }, if (first) 2600L else 1700L)
    }

    var topBar: View? = null
    var navBar: View? = null

    /** Applies the warm filter, dimming and brightness from Settings. */
    fun applyComfort() {
        if (!::warmView.isInitialized) return
        val w = settings.warmth
        warmView.setBackgroundColor(if (w > 0) Color.argb(w * 2, 255, 140, 0) else Color.TRANSPARENT)
        dimView.setBackgroundColor(if (settings.dimming > 0) Color.argb(settings.dimming * 255 / 100, 0, 0, 0) else Color.TRANSPARENT)
        window.attributes = window.attributes.apply { screenBrightness = if (settings.brightness in 1..100) settings.brightness / 100f else -1f }
    }

    /** Hides the top bar and tabs while reading (tap the text's corner button to bring them back). */
    fun setReadingFullscreen(on: Boolean) {
        topBar?.visibility = if (on) View.GONE else View.VISIBLE
        navBar?.visibility = if (on) View.GONE else View.VISIBLE
    }

    private fun home() = settings.startTab.takeIf { it !in settings.hiddenTabs } ?: 0

    /** Theme or font changed: rebuild everything. */
    fun restart() {
        val tab = stack.lastOrNull()?.tab ?: 0
        awaitingResult = true // the new window is still us: stay unlocked
        finish()
        startActivity(Intent(this, MainActivity::class.java).putExtra("tab", tab).putExtra("restarted", true))
        overridePendingTransition(0, 0)
    }

    fun currentBible(): Bible {
        val id = settings.bibleId
        if (id.startsWith("lib:")) {
            library.items().firstOrNull { "lib:${it.id}" == id }?.let { return library.bible(it) }
        }
        return Bible.builtIn(this, id) ?: Bible.bundled(this)
    }

    /** Runs [work] off the main thread, then [done] on it. */
    fun <T> background(work: () -> T, done: (Result<T>) -> Unit) {
        io.execute {
            val r = runCatching(work)
            main.post {
                if (!isFinishing) runCatching { done(r) }.onFailure { e ->
                    com.nsp.katholiki.app.CrashLog.record(this, e, "after background work")
                    runCatching { ui.alert("Something went wrong", e.message ?: e.javaClass.simpleName) }
                }
            }
        }
    }

    fun startForResult(intent: Intent, onResult: (Int, Intent?) -> Unit) {
        val code = nextRequest++
        results[code] = onResult
        awaitingResult = true
        try {
            @Suppress("DEPRECATION") startActivityForResult(intent, code)
        } catch (e: Exception) {
            awaitingResult = false
            results.remove(code)
            ui.alert("Not available", "No app on this phone can do that.")
        }
    }

    @Deprecated("Activity results for all API levels")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        awaitingResult = false
        results.remove(requestCode)?.invoke(resultCode, data)
    }

    /** Android 13+ asks before an app may show notifications. */
    fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            awaitingResult = true
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 9000)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        awaitingResult = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        intent?.getIntExtra("tab", -1)?.takeIf { it in TABS.indices && ::ui.isInitialized && savedInstanceState == null }?.let { showTab(it) }
    }
}
