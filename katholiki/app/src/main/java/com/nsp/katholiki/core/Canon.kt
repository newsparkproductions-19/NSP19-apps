/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

/** The books of the Bible, keyed by their USFM codes (GEN, EXO … REV, TOB, 1MA …). */
object Canon {
    enum class Part { OT, DEUTERO, NT, APPENDIX }

    data class Book(val code: String, val name: String, val part: Part, val aliases: List<String> = emptyList())

    /** Old Testament in the Catholic order, deuterocanonical books in place. */
    val catholicOldTestament = listOf(
        Book("GEN", "Genesis", Part.OT, listOf("Gen", "Gn")), Book("EXO", "Exodus", Part.OT, listOf("Exod", "Ex")),
        Book("LEV", "Leviticus", Part.OT, listOf("Lev", "Lv")), Book("NUM", "Numbers", Part.OT, listOf("Num", "Nm")),
        Book("DEU", "Deuteronomy", Part.OT, listOf("Deut", "Dt")), Book("JOS", "Joshua", Part.OT, listOf("Josh", "Josue")),
        Book("JDG", "Judges", Part.OT, listOf("Judg", "Jgs")), Book("RUT", "Ruth", Part.OT, listOf("Ru")),
        Book("1SA", "1 Samuel", Part.OT, listOf("1 Sam", "1 Kingdoms")), Book("2SA", "2 Samuel", Part.OT, listOf("2 Sam")),
        Book("1KI", "1 Kings", Part.OT, listOf("1 Kgs")), Book("2KI", "2 Kings", Part.OT, listOf("2 Kgs")),
        Book("1CH", "1 Chronicles", Part.OT, listOf("1 Chr", "1 Paralipomenon")), Book("2CH", "2 Chronicles", Part.OT, listOf("2 Chr", "2 Paralipomenon")),
        Book("EZR", "Ezra", Part.OT, listOf("Ezr", "1 Esdras (Douay)")), Book("NEH", "Nehemiah", Part.OT, listOf("Neh", "2 Esdras (Douay)")),
        Book("TOB", "Tobit", Part.DEUTERO, listOf("Tob", "Tobias")), Book("JDT", "Judith", Part.DEUTERO, listOf("Jdt")),
        Book("EST", "Esther", Part.OT, listOf("Esth")), Book("ESG", "Esther (Greek additions)", Part.DEUTERO),
        Book("1MA", "1 Maccabees", Part.DEUTERO, listOf("1 Macc", "1 Machabees")), Book("2MA", "2 Maccabees", Part.DEUTERO, listOf("2 Macc", "2 Machabees")),
        Book("JOB", "Job", Part.OT, listOf("Jb")), Book("PSA", "Psalms", Part.OT, listOf("Ps", "Psalm")),
        Book("PRO", "Proverbs", Part.OT, listOf("Prov", "Prv")), Book("ECC", "Ecclesiastes", Part.OT, listOf("Eccl", "Qoheleth")),
        Book("SNG", "Song of Songs", Part.OT, listOf("Song", "Canticle of Canticles", "Song of Solomon")),
        Book("WIS", "Wisdom", Part.DEUTERO, listOf("Wis")), Book("SIR", "Sirach", Part.DEUTERO, listOf("Sir", "Ecclesiasticus")),
        Book("ISA", "Isaiah", Part.OT, listOf("Isa", "Is", "Isaias")), Book("JER", "Jeremiah", Part.OT, listOf("Jer", "Jeremias")),
        Book("LAM", "Lamentations", Part.OT, listOf("Lam")), Book("BAR", "Baruch", Part.DEUTERO, listOf("Bar")),
        Book("EZK", "Ezekiel", Part.OT, listOf("Ezek", "Ez", "Ezechiel")), Book("DAN", "Daniel", Part.OT, listOf("Dan", "Dn")),
        Book("S3Y", "Song of the Three Young Men", Part.DEUTERO), Book("SUS", "Susanna", Part.DEUTERO), Book("BEL", "Bel and the Dragon", Part.DEUTERO),
        Book("HOS", "Hosea", Part.OT, listOf("Hos", "Osee")), Book("JOL", "Joel", Part.OT, listOf("Jl")), Book("AMO", "Amos", Part.OT, listOf("Am")),
        Book("OBA", "Obadiah", Part.OT, listOf("Obad", "Abdias")), Book("JON", "Jonah", Part.OT, listOf("Jon", "Jonas")),
        Book("MIC", "Micah", Part.OT, listOf("Mic", "Micheas")), Book("NAM", "Nahum", Part.OT, listOf("Nah")),
        Book("HAB", "Habakkuk", Part.OT, listOf("Hab", "Habacuc")), Book("ZEP", "Zephaniah", Part.OT, listOf("Zeph", "Sophonias")),
        Book("HAG", "Haggai", Part.OT, listOf("Hag", "Aggeus")), Book("ZEC", "Zechariah", Part.OT, listOf("Zech", "Zacharias")),
        Book("MAL", "Malachi", Part.OT, listOf("Mal", "Malachias")),
    )

    val newTestament = listOf(
        Book("MAT", "Matthew", Part.NT, listOf("Matt", "Mt")), Book("MRK", "Mark", Part.NT, listOf("Mk")),
        Book("LUK", "Luke", Part.NT, listOf("Lk")), Book("JHN", "John", Part.NT, listOf("Jn")),
        Book("ACT", "Acts", Part.NT, listOf("Acts of the Apostles")), Book("ROM", "Romans", Part.NT, listOf("Rom")),
        Book("1CO", "1 Corinthians", Part.NT, listOf("1 Cor")), Book("2CO", "2 Corinthians", Part.NT, listOf("2 Cor")),
        Book("GAL", "Galatians", Part.NT, listOf("Gal")), Book("EPH", "Ephesians", Part.NT, listOf("Eph")),
        Book("PHP", "Philippians", Part.NT, listOf("Phil")), Book("COL", "Colossians", Part.NT, listOf("Col")),
        Book("1TH", "1 Thessalonians", Part.NT, listOf("1 Thess")), Book("2TH", "2 Thessalonians", Part.NT, listOf("2 Thess")),
        Book("1TI", "1 Timothy", Part.NT, listOf("1 Tim")), Book("2TI", "2 Timothy", Part.NT, listOf("2 Tim")),
        Book("TIT", "Titus", Part.NT, listOf("Ti")), Book("PHM", "Philemon", Part.NT, listOf("Phlm")),
        Book("HEB", "Hebrews", Part.NT, listOf("Heb")), Book("JAS", "James", Part.NT, listOf("Jas")),
        Book("1PE", "1 Peter", Part.NT, listOf("1 Pet")), Book("2PE", "2 Peter", Part.NT, listOf("2 Pet")),
        Book("1JN", "1 John", Part.NT, listOf("1 Jn")), Book("2JN", "2 John", Part.NT, listOf("2 Jn")),
        Book("3JN", "3 John", Part.NT, listOf("3 Jn")), Book("JUD", "Jude", Part.NT, listOf("Jud")),
        Book("REV", "Revelation", Part.NT, listOf("Rev", "Apocalypse", "Apoc")),
    )

    /** In the KJV's Apocrypha but not in the Catholic canon. */
    val appendix = listOf(
        Book("1ES", "1 Esdras", Part.APPENDIX), Book("2ES", "2 Esdras", Part.APPENDIX),
        Book("MAN", "Prayer of Manasseh", Part.APPENDIX),
    )

    val all = catholicOldTestament + newTestament + appendix
    private val byCode = all.associateBy { it.code }

    fun book(code: String): Book? = byCode[code.uppercase()]

    /** Protestant order: the Old Testament without the deuterocanonical books. */
    val protestantOldTestament = catholicOldTestament.filter { it.part == Part.OT }

    /** Finds a book from a name or abbreviation ("1 Cor", "Apocalypse", "Ps"). */
    fun find(name: String): Book? {
        val key = norm(name)
        return all.firstOrNull { norm(it.name) == key || norm(it.code) == key || it.aliases.any { a -> norm(a) == key } }
    }

    private fun norm(s: String) = s.lowercase().replace(".", "").replace(" ", "").replace("first", "1").replace("second", "2").replace("third", "3")

    /**
     * Douay–Vulgate psalm number to the Hebrew (KJV) number that starts it. The Vulgate joins
     * Psalms 9–10 and 114–115 and splits 116 and 147; this gives the matching Hebrew psalm.
     */
    fun hebrewPsalm(vulgate: Int): Int = when (vulgate) {
        in 1..8 -> vulgate
        9 -> 9
        in 10..112 -> vulgate + 1
        113 -> 114
        114, 115 -> 116
        in 116..145 -> vulgate + 1
        146, 147 -> 147
        else -> vulgate
    }

    /** Douay book names used by the Haydock commentary → USFM codes. */
    val douay = mapOf(
        "GENESIS" to "GEN", "EXODUS" to "EXO", "LEVITICUS" to "LEV", "NUMBERS" to "NUM", "DEUTERONOMY" to "DEU",
        "JOSUE" to "JOS", "JUDGES" to "JDG", "RUTH" to "RUT", "1 KINGS" to "1SA", "2 KINGS" to "2SA", "3 KINGS" to "1KI",
        "4 KINGS" to "2KI", "1 PARALIPOMENON" to "1CH", "2 PARALIPOMENON" to "2CH", "1 ESDRAS" to "EZR", "2 ESDRAS" to "NEH",
        "TOBIAS" to "TOB", "JUDITH" to "JDT", "ESTHER" to "EST", "JOB" to "JOB", "PSALM" to "PSA", "PSALMS" to "PSA",
        "PROVERBS" to "PRO", "ECCLESIASTES" to "ECC", "CANTICLE OF CANTICLES" to "SNG", "WISDOM" to "WIS",
        "ECCLESIASTICUS" to "SIR", "ISAIAS" to "ISA", "JEREMIAS" to "JER", "LAMENTATIONS" to "LAM", "BARUCH" to "BAR",
        "EZECHIEL" to "EZK", "DANIEL" to "DAN", "OSEE" to "HOS", "JOEL" to "JOL", "AMOS" to "AMO", "ABDIAS" to "OBA",
        "JONAS" to "JON", "MICHEAS" to "MIC", "NAHUM" to "NAM", "HABACUC" to "HAB", "SOPHONIAS" to "ZEP", "AGGEUS" to "HAG",
        "ZACHARIAS" to "ZEC", "MALACHIAS" to "MAL", "1 MACHABEES" to "1MA", "2 MACHABEES" to "2MA",
        "MATTHEW" to "MAT", "MARK" to "MRK", "LUKE" to "LUK", "JOHN" to "JHN", "ACTS" to "ACT", "ROMANS" to "ROM",
        "1 CORINTHIANS" to "1CO", "2 CORINTHIANS" to "2CO", "GALATIANS" to "GAL", "EPHESIANS" to "EPH", "PHILIPPIANS" to "PHP",
        "COLOSSIANS" to "COL", "1 THESSALONIANS" to "1TH", "2 THESSALONIANS" to "2TH", "1 TIMOTHY" to "1TI", "2 TIMOTHY" to "2TI",
        "TITUS" to "TIT", "PHILEMON" to "PHM", "HEBREWS" to "HEB", "JAMES" to "JAS", "1 PETER" to "1PE", "2 PETER" to "2PE",
        "1 JOHN" to "1JN", "2 JOHN" to "2JN", "3 JOHN" to "3JN", "JUDE" to "JUD", "APOCALYPSE" to "REV",
    )
}

/** A Bible reference such as "John 3:16", "Psalm 23", "1 Cor 13:4-7". */
data class Ref(val book: String, val chapter: Int, val verseFrom: Int = 0, val verseTo: Int = 0) {
    companion object {
        private val pattern = Regex("""^\s*((?:[1-3]\s*)?[A-Za-z][A-Za-z .]*?)\s+(\d+)(?::(\d+)(?:\s*[-–]\s*(\d+))?)?\s*$""")

        fun parse(text: String): Ref? {
            val m = pattern.matchEntire(text) ?: return null
            val book = Canon.find(m.groupValues[1].trim()) ?: return null
            val ch = m.groupValues[2].toInt()
            val v1 = m.groupValues[3].toIntOrNull() ?: 0
            val v2 = m.groupValues[4].toIntOrNull() ?: v1
            return Ref(book.code, ch, v1, v2)
        }
    }
}
