/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

/**
 * Writes iCalendar (.ics, RFC 5545) files that any calendar app can import: all-day events for
 * plan readings and fast days, and repeating events for reminders.
 */
class Ics(private val productId: String = "-//New Spark Productions//KATHOLIKI//EN") {
    data class Event(
        val uid: String,
        val title: String,
        val day: Day,
        val description: String = "",
        /** Minutes after midnight for a timed event; null for an all-day event. */
        val minutes: Int? = null,
        val durationMinutes: Int = 15,
        /** RRULE value such as "FREQ=DAILY", or null. */
        val repeat: String? = null,
        /** Minutes before the event to alert; null for no alarm. */
        val alarmBefore: Int? = null,
    )

    private val events = ArrayList<Event>()

    fun add(event: Event) = apply { events.add(event) }

    /** The calendar text, with CRLF line ends and long lines folded at 75 octets as the standard requires. */
    fun build(stamp: String): String {
        val lines = ArrayList<String>()
        lines += "BEGIN:VCALENDAR"
        lines += "VERSION:2.0"
        lines += "PRODID:$productId"
        lines += "CALSCALE:GREGORIAN"
        lines += "METHOD:PUBLISH"
        for (e in events) {
            lines += "BEGIN:VEVENT"
            lines += "UID:${e.uid}"
            lines += "DTSTAMP:$stamp"
            if (e.minutes == null) {
                lines += "DTSTART;VALUE=DATE:${e.day.compact()}"
                lines += "DTEND;VALUE=DATE:${(e.day + 1).compact()}"
            } else {
                // floating local time: shown at that clock time wherever the phone is
                lines += "DTSTART:${e.day.compact()}T${hhmm(e.minutes)}00"
                lines += "DURATION:PT${e.durationMinutes}M"
            }
            e.repeat?.let { lines += "RRULE:$it" }
            lines += "SUMMARY:${escape(e.title)}"
            if (e.description.isNotEmpty()) lines += "DESCRIPTION:${escape(e.description)}"
            e.alarmBefore?.let {
                lines += "BEGIN:VALARM"
                lines += "ACTION:DISPLAY"
                lines += "DESCRIPTION:${escape(e.title)}"
                lines += "TRIGGER:-PT${it}M"
                lines += "END:VALARM"
            }
            lines += "END:VEVENT"
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("") { fold(it) + "\r\n" }
    }

    companion object {
        fun hhmm(minutes: Int) = "%02d%02d".format(minutes / 60, minutes % 60)

        fun escape(text: String) = text.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
            .replace("\r\n", "\\n").replace("\n", "\\n")

        /** Splits a content line into 75-octet pieces (UTF-8, never inside a character). */
        fun fold(line: String): String {
            val out = StringBuilder()
            var octets = 0
            var limit = 75
            var i = 0
            while (i < line.length) {
                val cp = line.codePointAt(i)
                val chars = Character.charCount(cp)
                val size = String(Character.toChars(cp)).toByteArray(Charsets.UTF_8).size
                if (octets + size > limit) {
                    out.append("\r\n ")
                    octets = 1
                    limit = 75
                }
                out.appendCodePoint(cp)
                octets += size
                i += chars
            }
            return out.toString()
        }
    }
}
