/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

import org.junit.Assert.assertEquals
import org.junit.Test

class LectionaryTest {
    private fun p(s: String) = Lectionary.parse(s).map { "${it.book} ${it.c1}:${it.v1}-${it.c2}:${it.v2}" }

    @Test fun usccbCitations() {
        assertEquals(listOf("ISA 45:6-45:8", "ISA 45:18-45:18", "ISA 45:21-45:25"), p("Isaiah 45:6c-8, 18, 21c-25"))
        assertEquals(listOf("PSA 85:9-85:9", "PSA 85:10-85:10", "PSA 85:11-85:12", "PSA 85:13-85:14"), p("Psalm 85:9ab, 10, 11-12, 13-14"))
        assertEquals(listOf("ISA 40:9-40:10"), p("See Isaiah 40:9-10"))
        assertEquals(listOf("LUK 7:18-7:23"), p("Luke 7:18b-23"))
        assertEquals(listOf("ISA 52:13-53:12"), p("Isaiah 52:13—53:12"))
        assertEquals(listOf("MAT 26:14-27:66"), p("Matthew 26:14—27:66 or 27:11-54"))
        assertEquals(listOf("1TH 5:16-5:24"), p("1 Thessalonians 5:16-24"))
        assertEquals(listOf("2SA 7:1-7:5", "2SA 7:8-7:12", "2SA 7:14-7:14", "2SA 7:16-7:16"), p("2 Samuel 7:1-5, 8b-12, 14a, 16"))
        assertEquals(listOf("SIR 48:1-48:4", "SIR 48:9-48:11"), p("Sirach 48:1-4, 9-11"))
    }
}
