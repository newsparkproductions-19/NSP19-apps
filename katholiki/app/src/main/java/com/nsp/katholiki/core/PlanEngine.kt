/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

import kotlin.math.max

/** One thing to read in a day: a chapter, a section of a book, a Catechism paragraph. */
data class ReadUnit(
    /** Where it opens, e.g. "kjva:GEN.1" or "lib:3f2a:12". */
    val ref: String,
    /** The book or source it belongs to, e.g. "Genesis". */
    val group: String,
    /** Its own name inside the group, e.g. "1" or "The First Week". */
    val name: String,
    /** How long it is (verses, words…); spreading balances days by this. */
    val weight: Int = 1,
)

enum class StreamMode {
    /** Read once over the whole plan, balanced by weight. */
    SPREAD,
    /** One unit every reading day, starting again at the end (a Psalm a day). */
    CYCLE,
}

/** Something the plan reads through: the New Testament, a Psalm a day, an imported book, one track of a split. */
data class Stream(val title: String, val mode: StreamMode, val units: List<ReadUnit>) {
    init {
        require(units.isNotEmpty()) { "$title has nothing to read" }
    }
}

/** Part of one stream read on one day: units [from, to). */
data class Segment(val stream: Int, val from: Int, val to: Int)

data class Plan(
    val id: String,
    val name: String,
    val start: Day,
    val totalDays: Int,
    /** Weekdays without readings (1 = Sunday … 7 = Saturday). */
    val restDays: Set<Int>,
    val streams: List<Stream>,
    /** Readings by plan day (1-based); rest days and empty days are absent. */
    val days: Map<Int, List<Segment>>,
) {
    val end: Day get() = start + (totalDays - 1)
    fun dateOf(planDay: Int): Day = start + (planDay - 1)
    fun planDayOf(date: Day): Int = (date - start) + 1
}

enum class ReplanMode {
    /** Same end date: a little more each day. */
    KEEP_END_DATE,
    /** Same amount each day: the plan ends later. */
    KEEP_DAILY_AMOUNT,
}

object PlanEngine {
    const val MIN_DAYS = 1
    const val MAX_DAYS = 3650 * 2

    /** Plan days (1-based) from [fromDay] that are not rest days. */
    fun readingDays(start: Day, totalDays: Int, restDays: Set<Int>, fromDay: Int = 1): List<Int> =
        (fromDay..totalDays).filter { (start + (it - 1)).dayOfWeek !in restDays }

    /**
     * Splits units [fromUnit, end) over [dayCount] days so each day's total weight is as even as
     * possible, in order. A day may get nothing when there are more days than units.
     */
    fun spread(weights: List<Int>, fromUnit: Int, dayCount: Int): List<IntRange?> {
        require(dayCount > 0)
        val n = weights.size
        val total = (fromUnit until n).sumOf { weights[it].toLong() }.toDouble()
        val result = ArrayList<IntRange?>(dayCount)
        var next = fromUnit
        var given = 0.0
        for (k in 0 until dayCount) {
            val start = next
            if (k == dayCount - 1) {
                next = n
            } else {
                val target = total * (k + 1) / dayCount
                // take a unit while the day stays closer to its share with it than without it
                while (next < n && given + weights[next] / 2.0 <= target) {
                    given += weights[next]
                    next++
                }
            }
            result.add(if (next > start) start until next else null)
        }
        return result
    }

    /**
     * Cuts [units] into [tracks] consecutive parts of about equal weight, never splitting a group
     * (a book) unless a single group is heavier than a whole track. Used for "read from 4 or 5 books
     * every day": each part becomes its own stream, read in parallel.
     */
    fun splitIntoTracks(units: List<ReadUnit>, tracks: Int): List<List<ReadUnit>> {
        require(tracks >= 1)
        if (tracks == 1 || units.size <= 1) return listOf(units)
        // groups in order
        val groups = ArrayList<MutableList<ReadUnit>>()
        for (u in units) {
            if (groups.isEmpty() || groups.last().first().group != u.group) groups.add(mutableListOf(u)) else groups.last().add(u)
        }
        val total = units.sumOf { it.weight.toLong() }.toDouble()
        val result = ArrayList<MutableList<ReadUnit>>()
        var current = mutableListOf<ReadUnit>()
        var given = 0.0
        groups.forEachIndexed { gi, g ->
            val w = g.sumOf { it.weight.toLong() }
            val target = total * (result.size + 1) / tracks
            val tracksLeft = tracks - result.size - 1
            val groupsLeft = groups.size - gi
            if (current.isNotEmpty() && tracksLeft > 0 &&
                (given + w / 2.0 > target || groupsLeft <= tracksLeft)
            ) {
                result.add(current)
                current = mutableListOf()
            }
            current.addAll(g)
            given += w
        }
        if (current.isNotEmpty()) result.add(current)
        return result
    }

    fun generate(
        id: String,
        name: String,
        start: Day,
        totalDays: Int,
        restDays: Set<Int>,
        streams: List<Stream>,
    ): Plan {
        require(totalDays in MIN_DAYS..MAX_DAYS) { "A plan lasts $MIN_DAYS to $MAX_DAYS days" }
        require(streams.isNotEmpty()) { "Choose at least one thing to read" }
        require(restDays.size < 7) { "Leave at least one reading day a week" }
        val days = readingDays(start, totalDays, restDays)
        return Plan(id, name, start, totalDays, restDays, streams, schedule(streams, days, List(streams.size) { 0 }))
    }

    private fun schedule(streams: List<Stream>, days: List<Int>, fromUnits: List<Int>): Map<Int, List<Segment>> {
        val result = sortedMapOf<Int, MutableList<Segment>>()
        if (days.isEmpty()) return result
        streams.forEachIndexed { s, stream ->
            val n = stream.units.size
            when (stream.mode) {
                StreamMode.SPREAD -> {
                    if (fromUnits[s] >= n) return@forEachIndexed
                    spread(stream.units.map { max(1, it.weight) }, fromUnits[s], days.size).forEachIndexed { k, r ->
                        if (r != null) result.getOrPut(days[k]) { mutableListOf() }.add(Segment(s, r.first, r.last + 1))
                    }
                }
                StreamMode.CYCLE -> days.forEachIndexed { k, day ->
                    val u = (fromUnits[s] + k) % n
                    result.getOrPut(day) { mutableListOf() }.add(Segment(s, u, u + 1))
                }
            }
        }
        return result
    }

    /** Where each stream carries on after the days before [planDay]. */
    fun nextUnits(plan: Plan, planDay: Int): List<Int> {
        val next = MutableList(plan.streams.size) { 0 }
        plan.days.filterKeys { it < planDay }.toSortedMap().values.flatten().forEach { seg ->
            val s = plan.streams[seg.stream]
            next[seg.stream] = if (s.mode == StreamMode.CYCLE) seg.to % s.units.size else seg.to
        }
        return next
    }

    /**
     * Re-plans from [today]: days before [firstUnreadDay] stay as they were (they were read), and
     * everything not yet read is spread from today, so the reader is no longer behind.
     */
    /**
     * Spreads the unread readings again from [today], without moving the plan's start date: past
     * days keep their dates (missed days simply stay empty). KEEP_END_DATE fits the rest into the
     * days up to the end date; KEEP_DAILY_AMOUNT keeps the daily amount and moves the end later.
     */
    fun replan(plan: Plan, firstUnreadDay: Int, today: Day, mode: ReplanMode): Plan {
        val kept = plan.days.filterKeys { it < firstUnreadDay }
        val from = nextUnits(plan, firstUnreadDay)
        val fromDay = max(firstUnreadDay, plan.planDayOf(today))
        val total = when (mode) {
            ReplanMode.KEEP_END_DATE -> max(plan.totalDays, fromDay)
            ReplanMode.KEEP_DAILY_AMOUNT -> plan.totalDays + (fromDay - firstUnreadDay)
        }.coerceAtMost(MAX_DAYS)
        val days = readingDays(plan.start, total, plan.restDays, fromDay)
        val scheduled = if (days.isEmpty()) schedule(plan.streams, listOf(fromDay), from) else schedule(plan.streams, days, from)
        val all = sortedMapOf<Int, List<Segment>>()
        all.putAll(kept)
        all.putAll(scheduled)
        val newTotal = max(total, all.keys.maxOrNull() ?: 1)
        return plan.copy(totalDays = newTotal, days = all)
    }

    /** Moves the whole plan to a new start date (every reading keeps its plan day). */
    fun moveStart(plan: Plan, start: Day): Plan = plan.copy(start = start)

    /** "Genesis 1–3", "Genesis 50 – Exodus 2", "Catechism 1–10". */
    fun label(plan: Plan, seg: Segment): String {
        val units = plan.streams[seg.stream].units
        val a = units[seg.from]
        val b = units[seg.to - 1]
        return when {
            seg.to - seg.from == 1 -> "${a.group} ${a.name}"
            a.group == b.group -> "${a.group} ${a.name}–${b.name}"
            else -> "${a.group} ${a.name} – ${b.group} ${b.name}"
        }
    }

    /** Average units per reading day of each stream. */
    fun averagePerReadingDay(plan: Plan): List<Double> {
        val days = plan.days.size.coerceAtLeast(1)
        return plan.streams.indices.map { s ->
            plan.days.values.flatten().filter { it.stream == s }.sumOf { it.to - it.from }.toDouble() / days
        }
    }
}
