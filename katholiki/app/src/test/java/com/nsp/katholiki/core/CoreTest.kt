/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    // ---- dates ----
    @Test fun daysRoundTripAndWeekdays() {
        val d = Day.of(2026, 12, 16)
        assertEquals(2026, d.year); assertEquals(12, d.month); assertEquals(16, d.dayOfMonth)
        assertEquals(Day.WEDNESDAY, d.dayOfWeek)
        assertEquals(Day.THURSDAY, Day(0).dayOfWeek) // 1 Jan 1970
        assertEquals(Day.of(2028, 2, 29), Day.of(2028, 3, 1) - 1)
        assertEquals(Day.of(2027, 2, 28), Day.addMonths(Day.of(2027, 1, 31), 1))
        assertEquals(Day.of(1999, 12, 31), Day.parse("1999-12-31"))
        assertNull(Day.parse("2026-02-30"))
        for (e in -800_000L..800_000L step 997) { val x = Day(e); assertEquals(x, Day.of(x.year, x.month, x.dayOfMonth)) }
    }

    // ---- liturgy ----
    @Test fun easterAndMoveableFeasts() {
        assertEquals(Day.of(2024, 3, 31), Liturgy.easter(2024))
        assertEquals(Day.of(2025, 4, 20), Liturgy.easter(2025))
        assertEquals(Day.of(2026, 4, 5), Liturgy.easter(2026))
        assertEquals(Day.of(2027, 3, 28), Liturgy.easter(2027))
        assertEquals(Day.of(2038, 4, 25), Liturgy.easter(2038))
        assertEquals(Day.of(2027, 2, 10), Liturgy.ashWednesday(2027))
        assertEquals(Day.WEDNESDAY, Liturgy.ashWednesday(2031).dayOfWeek)
        assertEquals(Day.of(2026, 11, 29), Liturgy.firstSundayOfAdvent(2026))
        assertEquals(Day.of(2027, 11, 28), Liturgy.firstSundayOfAdvent(2027))
        assertEquals(Day.of(2028, 12, 3), Liturgy.firstSundayOfAdvent(2028))
        assertEquals(Liturgy.Season.ADVENT, Liturgy.season(Day.of(2026, 12, 16)))
        assertEquals(Liturgy.Season.LENT, Liturgy.season(Day.of(2027, 3, 1)))
        assertEquals(Liturgy.Season.EASTER, Liturgy.season(Day.of(2027, 4, 20)))
        assertEquals(Liturgy.Season.ORDINARY, Liturgy.season(Day.of(2027, 7, 1)))
        assertEquals(Liturgy.Mysteries.LUMINOUS, Liturgy.mysteriesFor(Day.of(2026, 12, 17)))
    }

    @Test fun emberDaysAreWednesdayFridaySaturday() {
        val e = Liturgy.emberDays(2027)
        assertEquals(12, e.size)
        assertEquals(listOf(Day.WEDNESDAY, Day.FRIDAY, Day.SATURDAY), e.take(3).map { it.dayOfWeek })
        assertEquals(Day.of(2027, 9, 15), e[6]) // Wednesday after 14 Sept 2027 (a Tuesday)
    }

    // ---- fasting ----
    @Test fun lentCalendar() {
        val lent = Fasting.schedule(Fasting.Kind.LENT_CHURCH, 2027)
        assertEquals(Liturgy.ashWednesday(2027), lent.first().day)
        assertEquals(Fasting.Rule.CHURCH_FAST, lent.first().rule)
        assertEquals(Liturgy.goodFriday(2027), lent.last().day)
        assertEquals(6, lent.count { it.rule == Fasting.Rule.ABSTINENCE }) // the six Fridays before Good Friday
        assertTrue(lent.all { it.day.dayOfWeek == Day.FRIDAY || it.day == Liturgy.ashWednesday(2027) })
    }

    @Test fun longFastsArePartialAndCapped() {
        val forty = Fasting.schedule(Fasting.Kind.FORTY_DAYS, 2027, Day.of(2027, 1, 4))
        assertTrue(forty.none { it.day.dayOfWeek == Day.SUNDAY })
        assertTrue(forty.all { it.rule == Fasting.Rule.UNTIL_NOON })
        assertEquals(53, Fasting.schedule(Fasting.Kind.FRIDAY_ABSTINENCE, 2027).size) // 2027 begins on a Friday
        try { Fasting.schedule(Fasting.Kind.CUSTOM, 2027, customDays = 41); throw AssertionError() } catch (e: IllegalArgumentException) {}
        val merged = Fasting.merge(Fasting.schedule(Fasting.Kind.FRIDAY_ABSTINENCE, 2027) + Fasting.schedule(Fasting.Kind.LENT_CHURCH, 2027))
        assertEquals(Fasting.Rule.CHURCH_FAST, merged.first { it.day == Liturgy.goodFriday(2027) }.rule)
        assertEquals(merged.size, merged.map { it.day }.toSet().size)
    }

    // ---- diet ----
    @Test fun dietRespectsStyleFridaysAndFasts() {
        val start = Day.of(2027, 2, 8) // Monday
        val fasts = mapOf(Day.of(2027, 2, 10) to Fasting.Rule.CHURCH_FAST, Day.of(2027, 2, 11) to Fasting.Rule.UNTIL_EVENING)
        val daniel = Diet.plan(Diet.Style.DANIEL, start, 14)
        assertTrue(daniel.flatMap { it.meals.values }.filterNotNull().all { it.plantOnly })
        val bib = Diet.plan(Diet.Style.BIBLICAL, start, 14, fasts)
        assertTrue(bib.filter { it.day.dayOfWeek == Day.FRIDAY }.flatMap { it.meals.values }.filterNotNull().none { "meat" in it.tags })
        assertTrue(bib.flatMap { it.meals.values }.filterNotNull().none { "pork" in it.tags })
        val evening = bib.first { it.day == Day.of(2027, 2, 11) }
        assertNull(evening.meals[Diet.Meal.BREAKFAST]); assertNull(evening.meals[Diet.Meal.LUNCH])
        // no dish twice in a row at the same meal
        bib.zipWithNext().forEach { (a, b) -> Diet.Meal.values().forEach { m -> if (a.meals[m] != null) assertTrue(a.meals[m] != b.meals[m] || a.meals[m] == null) } }
        assertTrue(Diet.shoppingList(bib).isNotEmpty())
    }

    // ---- plans ----
    private fun units(group: String, n: Int, w: Int = 10) = (1..n).map { ReadUnit("x:$group.$it", group, "$it", w) }

    @Test fun planReadsEverythingOnceAndRests() {
        val nt = Stream("NT", StreamMode.SPREAD, units("Matthew", 28) + units("Mark", 16) + units("Revelation", 22))
        val psalm = Stream("Psalm", StreamMode.CYCLE, units("Psalms", 150, 1))
        val start = Day.of(2027, 1, 1)
        val plan = PlanEngine.generate("p", "Test", start, 90, setOf(Day.SUNDAY), listOf(nt, psalm))
        assertTrue(plan.days.keys.none { plan.dateOf(it).dayOfWeek == Day.SUNDAY })
        val read = plan.days.values.flatten().filter { it.stream == 0 }.flatMap { it.from until it.to }
        assertEquals((0 until 66).toList(), read)
        assertEquals("Psalms 1", PlanEngine.label(plan, plan.days.getValue(1).first { it.stream == 1 }))
    }

    @Test fun splitIntoTracksKeepsBooksWhole() {
        val bible = units("Genesis", 50) + units("Exodus", 40) + units("Psalms", 150) + units("Matthew", 28) + units("Romans", 16)
        val tracks = PlanEngine.splitIntoTracks(bible, 4)
        assertEquals(4, tracks.size)
        assertEquals(bible, tracks.flatten())
        tracks.forEach { t -> val groups = t.map { it.group }.distinct(); groups.forEach { g -> assertEquals(bible.count { it.group == g }, t.count { it.group == g }) } }
        assertEquals(5, PlanEngine.splitIntoTracks(bible, 5).size)
        // more tracks than books: still at most one per book
        assertEquals(5, PlanEngine.splitIntoTracks(bible, 9).size)
    }

    @Test fun replanSpreadsTheRestFromToday() {
        val s = Stream("OT", StreamMode.SPREAD, units("Genesis", 50) + units("Exodus", 40))
        val start = Day.of(2027, 1, 1)
        val plan = PlanEngine.generate("p", "T", start, 30, emptySet(), listOf(s))
        val today = start + 14 // read days 1..5 only, 10 days behind
        val r = PlanEngine.replan(plan, 6, today, ReplanMode.KEEP_END_DATE)
        assertEquals("start date never moves", plan.start, r.start)
        assertEquals(15, r.days.keys.filter { it >= 6 }.minOrNull()) // unread readings resume today (plan day 15)
        assertEquals(plan.end, r.end)
        assertEquals((0 until 90).toList(), r.days.values.flatten().flatMap { it.from until it.to })
        val r2 = PlanEngine.replan(plan, 6, today, ReplanMode.KEEP_DAILY_AMOUNT)
        assertEquals(plan.start, r2.start)
        assertEquals(plan.end + 9, r2.end)
        assertEquals((0 until 90).toList(), r2.days.values.flatten().flatMap { it.from until it.to })
    }

    // ---- ics ----
    @Test fun icsIsWellFormed() {
        val text = Ics().add(Ics.Event("a@k", "Read: Genesis 1–3, Psalm 1", Day.of(2027, 1, 1), "Line one\nLine two; more"))
            .add(Ics.Event("b@k", "Rosary", Day.of(2027, 1, 1), minutes = 19 * 60 + 30, repeat = "FREQ=DAILY", alarmBefore = 0))
            .add(Ics.Event("c@k", "Long ".repeat(40), Day.of(2027, 1, 2)))
            .build("20261216T000000Z")
        assertTrue(text.startsWith("BEGIN:VCALENDAR\r\n")); assertTrue(text.endsWith("END:VCALENDAR\r\n"))
        assertTrue("DTSTART;VALUE=DATE:20270101" in text)
        assertTrue("DTSTART:20270101T193000" in text)
        assertTrue("SUMMARY:Read: Genesis 1–3\\, Psalm 1" in text)
        assertTrue("Line one\\nLine two\\; more" in text)
        text.split("\r\n").forEach { assertTrue(it.toByteArray().size <= 75) }
    }

    // ---- passcode ----
    @Test fun passcodeHashing() {
        val h = Passcode.hash("Ave Maria", iterations = 1000)
        assertTrue(Passcode.verify(" ave maria", h))
        assertFalse(Passcode.verify("ave mari", h))
        assertFalse(Passcode.verify("x", null))
        assertFalse("ave" in h.lowercase())
        assertTrue(Passcode.isAcceptable("1234", true)); assertFalse(Passcode.isAcceptable("12a4", true)); assertFalse(Passcode.isAcceptable("123", false))
    }

    // ---- calculator ----
    @Test fun calculator() {
        assertEquals("7", Calc.format(Calc.evaluate("1+2×3")))
        assertEquals("9", Calc.format(Calc.evaluate("(1+2)*3")))
        assertEquals("0.3333333333333333", Calc.format(Calc.evaluate("1/3")))
        assertEquals("0.5", Calc.format(Calc.evaluate("50%")))
        assertEquals("-4", Calc.format(Calc.evaluate("-(2+2)")))
        try { Calc.evaluate("1/0"); throw AssertionError() } catch (e: Calc.CalcError) {}
        try { Calc.evaluate("1+"); throw AssertionError() } catch (e: Calc.CalcError) {}
    }

    // ---- canon ----
    @Test fun canonAndRefs() {
        assertEquals("1CO", Canon.find("1 Cor")?.code)
        assertEquals("REV", Canon.find("Apocalypse")?.code)
        assertEquals(Ref("JHN", 3, 16, 16), Ref.parse("John 3:16"))
        assertEquals(Ref("1CO", 13, 4, 7), Ref.parse("1 Cor 13:4-7"))
        assertEquals(Ref("PSA", 23, 0, 0), Ref.parse("Psalm 23"))
        assertNull(Ref.parse("Hezekiah 1:1"))
        assertEquals(23, Canon.hebrewPsalm(22)); assertEquals(51, Canon.hebrewPsalm(50)); assertEquals(150, Canon.hebrewPsalm(150))
        assertTrue(Canon.douay.values.all { Canon.book(it) != null })
    }
}
