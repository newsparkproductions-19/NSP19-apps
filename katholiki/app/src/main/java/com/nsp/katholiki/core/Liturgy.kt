/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

/**
 * Dates of the Roman (Latin-rite) liturgical year, computed for any year: Easter by the Gregorian
 * computus, and the feasts and penitential days that follow from it.
 */
object Liturgy {
    /** Easter Sunday (Gregorian calendar), anonymous Gregorian algorithm (Meeus/Jones/Butcher). */
    fun easter(year: Int): Day {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return Day.of(year, month, day)
    }

    fun ashWednesday(year: Int) = easter(year) - 46
    fun palmSunday(year: Int) = easter(year) - 7
    fun holyThursday(year: Int) = easter(year) - 3
    fun goodFriday(year: Int) = easter(year) - 2
    fun holySaturday(year: Int) = easter(year) - 1
    fun divineMercySunday(year: Int) = easter(year) + 7
    fun pentecost(year: Int) = easter(year) + 49

    /** First Sunday of Advent: the fourth Sunday before Christmas (27 Nov … 3 Dec). */
    fun firstSundayOfAdvent(year: Int): Day {
        val christmas = Day.of(year, 12, 25)
        val sundayBefore = christmas - ((christmas.dayOfWeek - Day.SUNDAY).let { if (it == 0) 7 else it })
        return sundayBefore - 21
    }

    enum class Season { ADVENT, CHRISTMAS, ORDINARY, LENT, TRIDUUM, EASTER }

    fun season(day: Day): Season {
        val y = day.year
        val easter = easter(y)
        val advent = firstSundayOfAdvent(y)
        return when {
            day >= advent && day < Day.of(y, 12, 25) -> Season.ADVENT
            day >= Day.of(y, 12, 25) -> Season.CHRISTMAS
            day <= baptismOfTheLord(y) -> Season.CHRISTMAS
            day >= ashWednesday(y) && day < holyThursday(y) -> Season.LENT
            day >= holyThursday(y) && day < easter -> Season.TRIDUUM
            day >= easter && day <= pentecost(y) -> Season.EASTER
            else -> Season.ORDINARY
        }
    }

    /** Sunday after 6 January (or Monday 7/8 Jan when Epiphany falls on 7 or 8 Jan; general calendar uses Sunday after Epiphany). */
    fun baptismOfTheLord(year: Int): Day {
        val jan6 = Day.of(year, 1, 6)
        val toSunday = (Day.SUNDAY - jan6.dayOfWeek + 7) % 7
        return jan6 + (if (toSunday == 0) 7 else toSunday)
    }

    /**
     * Ember days (traditional, optional today): Wednesday, Friday and Saturday after the first Sunday
     * of Lent, after Pentecost, after 14 September (Holy Cross) and after 13 December (St Lucy).
     */
    fun emberDays(year: Int): List<Day> {
        fun weekAfter(anchor: Day): List<Day> {
            // the Wednesday after the anchor day
            var wed = anchor + 1
            while (wed.dayOfWeek != Day.WEDNESDAY) wed += 1
            return listOf(wed, wed + 2, wed + 3)
        }
        val lent1 = ashWednesday(year) + 4 // first Sunday of Lent
        return weekAfter(lent1) + weekAfter(pentecost(year)) +
            weekAfter(Day.of(year, 9, 14)) + weekAfter(Day.of(year, 12, 13))
    }

    enum class Mysteries(val title: String) { JOYFUL("Joyful"), SORROWFUL("Sorrowful"), GLORIOUS("Glorious"), LUMINOUS("Luminous") }

    /** The usual weekday mysteries (St John Paul II, Rosarium Virginis Mariae 38). */
    fun mysteriesFor(day: Day): Mysteries = when (day.dayOfWeek) {
        Day.MONDAY, Day.SATURDAY -> Mysteries.JOYFUL
        Day.TUESDAY, Day.FRIDAY -> Mysteries.SORROWFUL
        Day.THURSDAY -> Mysteries.LUMINOUS
        else -> Mysteries.GLORIOUS // Sunday, Wednesday
    }
}
