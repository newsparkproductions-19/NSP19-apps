/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

/**
 * Fasting and abstinence timetables drawn from Scripture and the Church's discipline. The app
 * shows them as calendars and reminders; it never asks anyone to go without water, and long fasts
 * are always partial (until noon or evening, or a plant-based diet).
 */
object Fasting {
    /** How much food a fast day allows. */
    enum class Rule(val title: String, val detail: String) {
        CHURCH_FAST("Fast and abstinence", "One full meal and two small meals that together are less than a full meal; no meat. Binds ages 18–59; abstinence from age 14."),
        ABSTINENCE("Abstinence", "No meat. Fish, eggs and dairy are allowed. From age 14."),
        UNTIL_NOON("Partial fast until noon", "Water only until noon, then ordinary meals."),
        UNTIL_EVENING("Partial fast until evening", "Water, and only light food, until 3 pm or sunset; then an ordinary meal."),
        ONE_MEAL("One meal", "One ordinary meal in the day, with water and small snacks if needed."),
        DANIEL("Daniel fast", "Vegetables, fruit, grains, pulses and water. No meat, wine, sweets or rich food (Daniel 1:12; 10:3)."),
        EUCHARISTIC("Eucharistic fast", "No food or drink except water and medicine for one hour before Holy Communion."),
    }

    enum class Kind(val title: String, val basis: String, val about: String) {
        LENT_CHURCH(
            "Lent: Church fast days",
            "Joel 2:12; Matthew 6:16–18; canons 1250–1253",
            "Ash Wednesday and Good Friday are days of fast and abstinence; every Friday of Lent is a day of abstinence.",
        ),
        FRIDAY_ABSTINENCE(
            "Every Friday",
            "Canon 1251; Mark 2:20",
            "Fridays recall the Lord's Passion. Abstain from meat (or, where your bishops allow, do another penance).",
        ),
        WEDNESDAY_FRIDAY(
            "Wednesday and Friday (Didache)",
            "Didache 8:1; Luke 18:12",
            "The early Christians fasted on Wednesdays and Fridays. Partial fast until evening.",
        ),
        EMBER_DAYS(
            "Ember days",
            "Traditional Roman calendar; Zechariah 8:19",
            "Wednesday, Friday and Saturday in four weeks of the year, praying for the seasons and for vocations.",
        ),
        ADVENT_FRIDAYS(
            "Advent Fridays",
            "Traditional devotion; Isaiah 40:3",
            "A voluntary penance on the Fridays of Advent while preparing for Christmas.",
        ),
        DANIEL_21(
            "Daniel fast (21 days)",
            "Daniel 1:8–16; 10:2–3",
            "Three weeks of simple plant-based food and water, with prayer and Scripture.",
        ),
        ESTHER_3(
            "Esther fast (3 days)",
            "Esther 4:15–17",
            "Three days of prayer before a hard decision. Here a partial fast until evening, always with water.",
        ),
        NINEVEH_1(
            "Nineveh day of repentance",
            "Jonah 3:5–10",
            "One day of repentance and prayer for conversion, with a partial fast until evening.",
        ),
        FORTY_DAYS(
            "Forty days (partial)",
            "Exodus 34:28; 1 Kings 19:8; Matthew 4:2",
            "Forty days inspired by Moses, Elijah and the Lord. Here a partial fast until noon, never a total fast.",
        ),
        CUSTOM("My own fast", "", "A fast you plan yourself."),
    }

    data class FastDay(val day: Day, val kind: Kind, val rule: Rule, val note: String = "")

    /** Safety text shown before any fasting timetable. */
    const val SAFETY =
        "Fasting is a spiritual practice, not a health treatment. Do not fast (or only as your doctor allows) " +
            "if you are pregnant or breastfeeding, under 18, elderly or frail, diabetic, on medication, have or had " +
            "an eating disorder, or are unwell. Always drink water. Stop and eat if you feel faint, dizzy or ill. " +
            "The Church does not bind the sick to fast (canon 1252); a confessor or priest can help you choose a penance."

    /** Longest partial fast the app will schedule in one go. */
    const val MAX_CUSTOM_DAYS = 40

    /** The days of one kind of fast in [year] (yearly kinds) or from [start] (one-off kinds). */
    fun schedule(kind: Kind, year: Int, start: Day = Day.of(year, 1, 1), customDays: Int = 1, customRule: Rule = Rule.UNTIL_EVENING): List<FastDay> =
        when (kind) {
            Kind.LENT_CHURCH -> {
                val ash = Liturgy.ashWednesday(year)
                val gf = Liturgy.goodFriday(year)
                val fridays = generateSequence(ash + 2) { it + 7 }.takeWhile { it < gf }.map { FastDay(it, kind, Rule.ABSTINENCE, "Friday of Lent") }
                listOf(FastDay(ash, kind, Rule.CHURCH_FAST, "Ash Wednesday")) + fridays + FastDay(gf, kind, Rule.CHURCH_FAST, "Good Friday")
            }
            Kind.FRIDAY_ABSTINENCE -> everyWeekday(year, Day.FRIDAY).map { FastDay(it, kind, Rule.ABSTINENCE) }
            Kind.WEDNESDAY_FRIDAY -> (everyWeekday(year, Day.WEDNESDAY) + everyWeekday(year, Day.FRIDAY)).sorted()
                .map { FastDay(it, kind, Rule.UNTIL_EVENING) }
            Kind.EMBER_DAYS -> Liturgy.emberDays(year).map { FastDay(it, kind, Rule.UNTIL_NOON, "Ember day") }
            Kind.ADVENT_FRIDAYS -> {
                val advent = Liturgy.firstSundayOfAdvent(year)
                generateSequence(advent + 5) { it + 7 }.takeWhile { it < Day.of(year, 12, 25) }
                    .map { FastDay(it, kind, Rule.ABSTINENCE, "Friday of Advent") }.toList()
            }
            Kind.DANIEL_21 -> (0 until 21).map { FastDay(start + it, kind, Rule.DANIEL, "Day ${it + 1} of 21") }
            Kind.ESTHER_3 -> (0 until 3).map { FastDay(start + it, kind, Rule.UNTIL_EVENING, "Day ${it + 1} of 3") }
            Kind.NINEVEH_1 -> listOf(FastDay(start, kind, Rule.UNTIL_EVENING))
            Kind.FORTY_DAYS -> (0 until 40).map { s ->
                val d = start + s
                // Sundays are feast days: no fasting
                if (d.dayOfWeek == Day.SUNDAY) null else FastDay(d, kind, Rule.UNTIL_NOON, "Day ${s + 1} of 40")
            }.filterNotNull()
            Kind.CUSTOM -> {
                require(customDays in 1..MAX_CUSTOM_DAYS) { "Choose 1 to $MAX_CUSTOM_DAYS days" }
                (0 until customDays).map { FastDay(start + it, kind, customRule, "Day ${it + 1} of $customDays") }
            }
        }

    private fun everyWeekday(year: Int, weekday: Int): List<Day> {
        var d = Day.of(year, 1, 1)
        while (d.dayOfWeek != weekday) d += 1
        return generateSequence(d) { it + 7 }.takeWhile { it.year == year }.toList()
    }

    /** All chosen kinds merged: one entry per date; the Church's own fast days come first, then the earlier-listed rule. */
    fun merge(days: List<FastDay>): List<FastDay> =
        days.groupBy { it.day }.map { (_, list) -> list.minByOrNull { it.rule.ordinal }!! }.sortedBy { it.day }
}
