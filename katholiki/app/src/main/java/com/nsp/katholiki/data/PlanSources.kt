/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import com.nsp.katholiki.core.Canon
import com.nsp.katholiki.core.PlanEngine
import com.nsp.katholiki.core.ReadUnit
import com.nsp.katholiki.core.Stream
import com.nsp.katholiki.core.StreamMode

/** The things a reading plan can be made of, turned into streams for [PlanEngine]. */
object PlanSources {
    /** Chapters of [codes] in [bible], weighted by verse count, in the given order. */
    fun bibleUnits(bible: Bible, codes: List<String>): List<ReadUnit> = codes.mapNotNull { bible.book(it) }.flatMap { b ->
        b.verses.mapIndexed { i, v -> ReadUnit("${bible.id}:${b.code}.${b.firstChapter + i}", b.name, "${b.firstChapter + i}", maxOf(1, v)) }
    }

    val oldTestamentCatholic = Canon.catholicOldTestament.map { it.code }
    val oldTestamentProtestant = Canon.protestantOldTestament.map { it.code }
    val newTestament = Canon.newTestament.map { it.code }
    val gospels = listOf("MAT", "MRK", "LUK", "JHN")

    /** Ready-made splits for "read from several books every day". */
    data class TrackPreset(val title: String, val tracks: List<Pair<String, List<String>>>)

    private fun range(from: String, to: String, catholic: Boolean): List<String> {
        val all = (if (catholic) oldTestamentCatholic else oldTestamentProtestant) + newTestament
        return all.subList(all.indexOf(from), all.indexOf(to) + 1)
    }

    fun trackPresets(catholic: Boolean, withoutPsalmsProverbs: Boolean): List<TrackPreset> {
        fun f(list: List<String>) = if (withoutPsalmsProverbs) list.filter { it != "PSA" && it != "PRO" } else list
        return listOf(
            TrackPreset("4 tracks: History · Wisdom & Prophets · Gospels & Acts · Letters", listOf(
                "Law and history" to f(range("GEN", if (catholic) "2MA" else "EST", catholic)),
                "Wisdom and prophets" to f(range("JOB", "MAL", catholic)),
                "Gospels and Acts" to range("MAT", "ACT", catholic),
                "Letters and Revelation" to range("ROM", "REV", catholic),
            )),
            TrackPreset("5 tracks: Law · History · Wisdom · Prophets · New Testament", listOf(
                "Law" to range("GEN", "DEU", catholic),
                "History" to f(range("JOS", if (catholic) "2MA" else "EST", catholic)),
                "Wisdom and poetry" to f(range("JOB", if (catholic) "SIR" else "SNG", catholic)),
                "Prophets" to range("ISA", "MAL", catholic),
                "New Testament" to newTestament,
            )),
        )
    }

    fun catechism(): Stream = Stream("Catechism of the Catholic Church", StreamMode.SPREAD,
        (1..2865).map { ReadUnit("ccc:$it", "Catechism", "§$it", 1) })

    fun psalmDaily(bible: Bible) = Stream("A Psalm a day", StreamMode.CYCLE, bibleUnits(bible, listOf("PSA")).map { it.copy(weight = 1) })
    fun proverbDaily(bible: Bible) = Stream("A chapter of Proverbs a day", StreamMode.CYCLE, bibleUnits(bible, listOf("PRO")).map { it.copy(weight = 1) })

    /** Splits [units] into [n] streams read side by side (at least one book each). */
    fun split(title: String, units: List<ReadUnit>, n: Int): List<Stream> =
        PlanEngine.splitIntoTracks(units, n).mapIndexed { i, part ->
            val first = part.first().group; val last = part.last().group
            Stream(if (n == 1) title else "$title ${i + 1}: ${if (first == last) first else "$first – $last"}", StreamMode.SPREAD, part)
        }
}
