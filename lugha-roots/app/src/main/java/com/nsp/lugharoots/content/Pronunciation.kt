package com.nsp.linguaroots.content

import java.text.Normalizer

/**
 * Builds the "Say it first" guide for a word: the pronunciation printed in the source (when there is one),
 * the word split into syllables, and the sound tips for the special letters it contains.
 *
 * Everything here is worked out from the spelling, so it is only a guide: tone and most vowel length are not
 * written in these languages' spelling, and a speaker should always have the last word.
 */
object Pronunciation {

    data class Guide(
        /** Pronunciation or romanisation printed in the source, if any. */
        val fromSource: String?,
        /** Automatic romanisation (Ethiopic script only), when the source gives none. */
        val auto: String?,
        /** The word split into syllables, e.g. "ha·ba·ri". Empty when it cannot be worked out. */
        val syllables: String,
        /** Sound tips for letters found in the word. */
        val tips: List<SoundHint>,
    )

    fun guide(lang: Language?, entry: VocabEntry): Guide {
        val source = entry.pronunciation?.takeIf { it.isNotBlank() } ?: entry.transliteration?.takeIf { it.isNotBlank() }
        val ethiopic = isEthiopic(entry.term)
        val auto = if (ethiopic && source == null) romanizeEthiopic(entry.term) else null
        val latin = when {
            !ethiopic -> entry.term
            source != null -> source
            else -> auto ?: ""
        }
        val sylls = try {
            syllabify(latin, lang?.openSyllables ?: false, lang?.penultStress ?: false, lang?.code)
        } catch (e: Exception) {
            ""
        }
        val tips = if (ethiopic) emptyList() else tipsFor(lang, entry.term)
        return Guide(source, auto, sylls, tips)
    }

    /** Sound tips whose letters occur in [text], longest letters first, without repeats. */
    fun tipsFor(lang: Language?, text: String): List<SoundHint> {
        val hints = lang?.sounds.orEmpty().filter { it.letters.isNotBlank() && it.hint.isNotBlank() }
        if (hints.isEmpty()) return emptyList()
        var rest = nfc(text.lowercase())
        val found = mutableListOf<SoundHint>()
        for (h in hints.sortedByDescending { it.letters.length }) {
            val key = nfc(h.letters.lowercase())
            if (key.startsWith("(")) continue // general notes such as "(stress)" are shown once per lesson, not per word
            if (rest.contains(key)) {
                found += h
                rest = rest.replace(key, " ")
            }
        }
        return found.take(4)
    }

    // ---------- syllables ----------

    private const val VOWELS = "aeiouɛɔəɨäïʊɪ"

    private fun nfc(s: String) = Normalizer.normalize(s, Normalizer.Form.NFC)

    private fun isVowel(c: Char): Boolean {
        val base = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).firstOrNull()?.lowercaseChar() ?: return false
        return base in VOWELS
    }

    private fun baseOf(c: Char): Char =
        Normalizer.normalize(c.toString(), Normalizer.Form.NFD).firstOrNull()?.lowercaseChar() ?: c

    /**
     * Splits each word into syllables.
     * Open-syllable languages: every syllable ends in a vowel (consonants go with the next vowel).
     * Others: a run of two or more consonants between vowels is split before its last consonant.
     * A doubled vowel (aa) stays in one syllable; two different vowels are separate syllables.
     */
    fun syllabify(text: String, open: Boolean, penult: Boolean, code: String?): String {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return ""
        return words.joinToString(" ") { w -> syllabifyWord(w, open, penult, code) }
    }

    private fun syllabifyWord(word: String, open: Boolean, penult: Boolean, code: String?): String {
        // Keep leading/trailing punctuation out of the syllables.
        val core = word.trim { !it.isLetter() && it != '\'' && it != '’' }
        if (core.isEmpty() || core.none { isVowel(it) }) return word
        val chars = core.toList()
        val syllables = mutableListOf<StringBuilder>()
        var current = StringBuilder()
        var i = 0
        // Kiswahili (and the sources that copy its rules): a word-initial m before a consonant is its own syllable.
        if (code == "swh" && chars.size > 2 && baseOf(chars[0]) == 'm' && !isVowel(chars[1]) && chars[1].isLetter()) {
            syllables += StringBuilder("m")
            i = 1
        }
        while (i < chars.size) {
            val c = chars[i]
            current.append(c)
            if (isVowel(c)) {
                // Doubled vowel stays together (aa, ĩĩ, ää).
                while (i + 1 < chars.size && isVowel(chars[i + 1]) && baseOf(chars[i + 1]) == baseOf(c)) {
                    current.append(chars[i + 1]); i++
                }
                // Look ahead: consonants up to the next vowel.
                var j = i + 1
                while (j < chars.size && !isVowel(chars[j])) j++
                val cluster = chars.subList(i + 1, j)
                if (j >= chars.size) {
                    // Word-final consonants stay with this syllable.
                    cluster.forEach { current.append(it) }
                    syllables += current; current = StringBuilder(); i = j; continue
                }
                val letters = cluster.count { it.isLetter() }
                if (!open && letters >= 2) {
                    // Keep digraphs and ng' together; give the last unit to the next syllable.
                    val split = splitPoint(cluster)
                    cluster.subList(0, split).forEach { current.append(it) }
                    syllables += current; current = StringBuilder()
                    i += split
                } else {
                    syllables += current; current = StringBuilder()
                }
            }
            i++
        }
        if (current.isNotEmpty()) {
            if (syllables.isEmpty()) syllables += current else syllables.last().append(current)
        }
        val parts = syllables.map { it.toString() }.filter { it.isNotEmpty() }.toMutableList()
        if (penult && parts.size >= 2) {
            val k = parts.size - 2
            parts[k] = parts[k].uppercase()
        }
        val prefix = word.takeWhile { !it.isLetter() && it != '\'' && it != '’' }
        val suffix = word.takeLastWhile { !it.isLetter() && it != '\'' && it != '’' }
        return prefix + parts.joinToString("·") + suffix
    }

    private val DIGRAPHS = setOf("ch", "sh", "th", "dh", "kh", "gh", "ph", "bh", "ny", "ng", "ts", "hl", "dl", "tsh", "ng'", "ng’", "ŋ")

    /** Index in the consonant cluster where the next syllable starts. */
    private fun splitPoint(cluster: List<Char>): Int {
        val s = cluster.joinToString("").lowercase()
        // A single digraph (th, ch, ny…) is one sound: it all starts the next syllable.
        if (s in DIGRAPHS) return 0
        // Prefer to leave a whole digraph (or ng') at the start of the next syllable.
        for (d in DIGRAPHS.sortedByDescending { it.length }) {
            if (s.endsWith(d) && s.length > d.length) return s.length - d.length
        }
        // Doubled consonant (tt, mm) is split in the middle: sod·daa.
        return (cluster.size - 1).coerceAtLeast(1)
    }

    // ---------- Ethiopic ----------

    fun isEthiopic(text: String): Boolean = text.any { it.code in 0x1200..0x137F }

    /** Consonant for each Ethiopic row, following the Peace Corps Ethiopia (2015) pronunciation guide. */
    private val ROWS: Map<Int, String> = mapOf(
        0x1200 to "h", 0x1208 to "l", 0x1210 to "h", 0x1218 to "m", 0x1220 to "s", 0x1228 to "r",
        0x1230 to "s", 0x1238 to "š", 0x1240 to "k’", 0x1260 to "b", 0x1268 to "v", 0x1270 to "t",
        0x1278 to "č", 0x1280 to "h", 0x1290 to "n", 0x1298 to "ň", 0x12A0 to "", 0x12A8 to "k",
        0x12B8 to "h", 0x12C8 to "w", 0x12D0 to "", 0x12D8 to "z", 0x12E0 to "ž", 0x12E8 to "y",
        0x12F0 to "d", 0x1300 to "j", 0x1308 to "g", 0x1320 to "t’", 0x1328 to "č’", 0x1330 to "p’",
        0x1338 to "s’", 0x1340 to "s’", 0x1348 to "f", 0x1350 to "p",
    )
    /** Labialised rows (ቈ ኈ ኰ ጐ) have their own layout. */
    private val LABIAL_ROWS: Map<Int, String> = mapOf(0x1248 to "k’w", 0x1288 to "hw", 0x12B0 to "kw", 0x1310 to "gw")
    private val ORDERS = listOf("ä", "u", "i", "a", "e", "ï", "o")
    private val LABIAL_ORDERS = mapOf(0 to "ä", 2 to "i", 3 to "a", 4 to "e", 5 to "ï")

    fun romanizeEthiopic(text: String): String {
        val out = StringBuilder()
        val cps = text.codePoints().toArray()
        for ((idx, cp) in cps.withIndex()) {
            val nextIsLetter = idx + 1 < cps.size && cps[idx + 1] in 0x1200..0x135A
            when {
                cp == 0x1361 -> out.append(' ')
                cp == 0x1362 -> out.append('.')
                cp == 0x1363 -> out.append(',')
                cp == 0x1364 -> out.append(';')
                cp == 0x1367 -> out.append('?')
                cp in 0x1200..0x135A -> {
                    val order = (cp - 0x1200) % 8
                    val base = cp - order
                    val lab = LABIAL_ROWS[base]
                    if (lab != null) {
                        out.append(lab).append(LABIAL_ORDERS[order] ?: "")
                        continue
                    }
                    val cons = ROWS[base]
                    if (cons == null) { out.appendCodePoint(cp); continue }
                    if (order == 7) {
                        out.append(cons).append("wa")
                    } else if (order == 5) {
                        // Sixth order: the vowel is short and is usually silent at the end of a word.
                        out.append(cons)
                        if (cons.isEmpty() || nextIsLetter) out.append("ï")
                    } else if (cons.isEmpty() && order == 0) {
                        out.append("a") // አ / ዐ in the first order, as the guide writes it
                    } else {
                        out.append(cons).append(ORDERS[order])
                    }
                }
                else -> out.appendCodePoint(cp)
            }
        }
        return out.toString()
    }
}
