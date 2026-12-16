/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.app

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.nsp.katholiki.R
import com.nsp.katholiki.core.Day
import com.nsp.katholiki.core.Fasting
import com.nsp.katholiki.core.Liturgy
import com.nsp.katholiki.core.PlanEngine
import com.nsp.katholiki.core.Ref
import com.nsp.katholiki.data.Bible
import com.nsp.katholiki.data.PlanStore
import com.nsp.katholiki.data.Settings
import com.nsp.katholiki.data.Verses
import com.nsp.katholiki.ui.MainActivity
import java.util.Calendar

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        com.nsp.katholiki.data.Packs.ensureAllAsync(this)
        runCatching { Reminders.scheduleAll(this) }
    }
}

/**
 * Daily reminders: verse of the day, reading plan, Rosary, the Angelus, night prayer and fast days.
 * Each is an inexact daily alarm (no special permission needed); the text is worked out when it fires.
 */
object Reminders {
    data class Kind(val id: String, val title: String, val defaultMinutes: Int)

    val kinds = listOf(
        Kind("verse", "Verse of the day", 7 * 60),
        Kind("plan", "Reading plan", 6 * 60 + 30),
        Kind("rosary", "Rosary", 19 * 60 + 30),
        Kind("angelus6", "Angelus (morning)", 6 * 60),
        Kind("angelus12", "Angelus (noon)", 12 * 60),
        Kind("angelus18", "Angelus (evening)", 18 * 60),
        Kind("night", "Night prayer and examen", 21 * 60 + 30),
        Kind("fast", "Fast and abstinence days", 20 * 60),
        Kind("diet", "Today's menu", 6 * 60 + 45),
    )

    private const val CHANNEL = "reminders"
    private const val ACTION = "com.nsp.katholiki.REMIND"

    fun scheduleAll(context: Context) {
        val settings = Settings(context)
        kinds.forEach { schedule(context, it.id, settings.reminder(it.id)) }
        PlanStore(context).all().forEach { schedule(context, "plan:${it.plan.id}", it.reminder) }
    }

    private fun requestCode(kind: String) = if (kind.startsWith("plan:")) 1000 + (kind.hashCode() and 0x7FFF) else kinds.indexOfFirst { it.id == kind }.coerceAtLeast(0) + 100

    fun schedule(context: Context, kind: String, minutes: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(context, kind)
        am.cancel(pi)
        if (minutes < 0) return
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutes / 60); set(Calendar.MINUTE, minutes % 60); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, c.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }

    private fun pending(context: Context, kind: String): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).setAction(ACTION).putExtra("kind", kind)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        return PendingIntent.getBroadcast(context, requestCode(kind), i, flags)
    }

    private fun planKinds(kind: String) = if (kind.startsWith("plan:")) listOf(kind) else emptyList()

    /** Title and text for a reminder firing today, or null when there is nothing to say (e.g. no fast tomorrow). */
    fun content(context: Context, kind: String, today: Day = Day.today()): Pair<String, String>? {
        val settings = Settings(context)
        return when (kind) {
            "verse" -> {
                val ref = Verses.referenceFor(today)
                val r = Ref.parse(ref) ?: return null
                "Verse of the day" to "${Bible.bundled(context).passage(r.book, r.chapter, r.verseFrom, r.verseTo)} — $ref"
            }
            "plan", in planKinds(kind) -> {
                val id = if (kind.startsWith("plan:")) kind.removePrefix("plan:") else settings.currentPlan
                val saved = id?.let { PlanStore(context).load(it) } ?: return null
                val day = saved.firstUnread ?: return null
                val due = saved.plan.planDayOf(today)
                if (day > due) return null // ahead, or a rest day
                val readings = saved.plan.days[day]?.joinToString(", ") { PlanEngine.label(saved.plan, it) } ?: return null
                val behind = due - day
                saved.plan.name to ("Day $day: $readings" + if (behind > 0) " ($behind days behind)" else "")
            }
            "rosary" -> "Rosary" to "Today: the ${Liturgy.mysteriesFor(today).title} Mysteries."
            "angelus6", "angelus12", "angelus18" ->
                if (Liturgy.season(today) == Liturgy.Season.EASTER) "Regina Caeli" to "Queen of Heaven, rejoice, alleluia."
                else "The Angelus" to "The Angel of the Lord declared unto Mary…"
            "night" -> "Night prayer" to "Examine your day, give thanks, and rest in God's peace."
            "fast" -> {
                val tomorrow = today + 1
                val days = settings.fastKinds.mapNotNull { runCatching { Fasting.Kind.valueOf(it) }.getOrNull() }
                    .flatMap { Fasting.schedule(it, tomorrow.year) } + settings.customFasts
                val f = Fasting.merge(days).firstOrNull { it.day == tomorrow } ?: return null
                "Tomorrow: ${f.rule.title}" to listOf(f.note, f.rule.detail).filter { it.isNotEmpty() }.joinToString(" — ")
            }
            "diet" -> "Today's menu" to "Open KATHOLIKI to see today's meals."
            else -> null
        }
    }

    fun notify(context: Context, kind: String) {
        val (title, text) = content(context, kind) ?: return
        val settings = Settings(context)
        val neutral = settings.neutralNotifications || settings.disguise != "none"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0))
        @Suppress("DEPRECATION")
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
        b.setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(if (neutral) "Reminder" else title)
            .setContentText(if (neutral) "You have a reminder." else text)
            .setAutoCancel(true)
            .setContentIntent(pi)
        if (!neutral) b.setStyle(Notification.BigTextStyle().bigText(text))
        try {
            nm.notify(if (kind.startsWith("plan:")) requestCode(kind) else kinds.indexOfFirst { it.id == kind } + 1, b.build())
        } catch (e: SecurityException) {
            // notifications not allowed (Android 13+): nothing to do
        }
    }
}

/** Fires reminders, and sets them again after the phone restarts or the app is updated. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> Reminders.scheduleAll(context)
            else -> intent.getStringExtra("kind")?.let { runCatching { Reminders.notify(context, it) } }
        }
    }
}

/**
 * Hides the app behind a calculator or notepad launcher icon. Switching enables one launcher alias
 * and disables the others; the launcher may take a few seconds to show the change.
 */
object Disguise {
    val modes = listOf("none" to "KATHOLIKI (no disguise)", "calculator" to "Calculator", "notepad" to "Notepad")

    private fun alias(context: Context, name: String) = ComponentName(context, "com.nsp.katholiki.$name")

    fun apply(context: Context, mode: String) {
        Settings(context).disguise = mode
        val pm = context.packageManager
        listOf("none" to "LauncherDefault", "calculator" to "LauncherCalculator", "notepad" to "LauncherNotepad").forEach { (m, a) ->
            pm.setComponentEnabledSetting(alias(context, a),
                if (m == mode) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP)
        }
    }

    /** Unlocked until the app goes to the background. */
    @Volatile var unlocked = false
}
