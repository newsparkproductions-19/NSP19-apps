/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

/**
 * A calendar date without time or time zone, counted as days since 1970-01-01 (epoch day).
 * Pure arithmetic (no java.time, which needs Android 8), so it works on every supported phone.
 */
data class Day(val epochDay: Long) : Comparable<Day> {
    val year: Int get() = civil().first
    val month: Int get() = civil().second // 1..12
    val dayOfMonth: Int get() = civil().third

    /** 1 = Sunday … 7 = Saturday, like java.util.Calendar. */
    val dayOfWeek: Int get() = ((epochDay + 4).mod(7L) + 1).toInt()

    operator fun plus(days: Int) = Day(epochDay + days)
    operator fun minus(days: Int) = Day(epochDay - days)
    operator fun minus(other: Day): Int = (epochDay - other.epochDay).toInt()
    override fun compareTo(other: Day) = epochDay.compareTo(other.epochDay)

    /** ISO form, e.g. 2026-12-16. */
    override fun toString() = "%04d-%02d-%02d".format(year, month, dayOfMonth)

    /** Compact form used in calendar files, e.g. 20261216. */
    fun compact() = "%04d%02d%02d".format(year, month, dayOfMonth)

    private fun civil(): Triple<Int, Int, Int> {
        // Howard Hinnant's civil_from_days
        val z = epochDay + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        return Triple((if (m <= 2) y + 1 else y).toInt(), m.toInt(), d.toInt())
    }

    companion object {
        fun of(year: Int, month: Int, day: Int): Day {
            require(month in 1..12 && day in 1..31) { "Bad date $year-$month-$day" }
            val y = if (month <= 2) year - 1L else year.toLong()
            val era = (if (y >= 0) y else y - 399) / 400
            val yoe = y - era * 400
            val mp = (month + 9) % 12
            val doy = (153 * mp + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return Day(era * 146097 + doe - 719468)
        }

        /** Parses 2026-12-16; null if it is not such a date. */
        fun parse(text: String): Day? {
            val m = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""").matchEntire(text.trim()) ?: return null
            val (y, mo, d) = m.destructured
            return runCatching { of(y.toInt(), mo.toInt(), d.toInt()) }.getOrNull()
                ?.takeIf { it.month == mo.toInt() && it.dayOfMonth == d.toInt() }
        }

        /** Today in the phone's own time zone. */
        fun today(): Day {
            val c = java.util.Calendar.getInstance()
            return of(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH))
        }

        fun isLeapYear(year: Int) = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

        fun daysInMonth(year: Int, month: Int) = when (month) {
            2 -> if (isLeapYear(year)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }

        /** The same date [months] later, clamped to the month's last day (31 Jan + 1 month = 28/29 Feb). */
        fun addMonths(day: Day, months: Int): Day {
            val total = day.year * 12 + (day.month - 1) + months
            val y = total.floorDiv(12)
            val m = total.mod(12) + 1
            return of(y, m, minOf(day.dayOfMonth, daysInMonth(y, m)))
        }

        const val SUNDAY = 1
        const val MONDAY = 2
        const val TUESDAY = 3
        const val WEDNESDAY = 4
        const val THURSDAY = 5
        const val FRIDAY = 6
        const val SATURDAY = 7
    }
}
