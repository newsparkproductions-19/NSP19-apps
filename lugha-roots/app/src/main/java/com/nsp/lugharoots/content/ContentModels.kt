package com.nsp.linguaroots.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class ContentStatus {
    @SerialName("reviewed") REVIEWED,
    @SerialName("in_review") IN_REVIEW,
    @SerialName("draft") DRAFT,
    @SerialName("variation_noted") VARIATION_NOTED,
}

@Serializable
data class SourceRef(
    val title: String = "",
    /** Page number, timestamp or section. */
    val locator: String? = null,
)

@Serializable
data class Variety(
    val id: String = "",
    val name: String = "",
    val note: String? = null,
)

@Serializable
data class Language(
    val code: String = "",
    val englishName: String = "",
    val nativeName: String = "",
    /** "ltr" or "rtl". */
    val direction: String = "ltr",
    val varieties: List<Variety> = emptyList(),
    val enabled: Boolean = true,
    /** Languages sharing a group (e.g. "Luhya") are chosen through one entry plus a dialect dropdown. */
    val group: String? = null,
    /** Region id from config "regions" (east, west, central, south, north). */
    val region: String? = null,
    /** Sound tips for this language's spelling, used by the "Say it first" step. */
    val sounds: List<SoundHint> = emptyList(),
    /** "latin" or "ethiopic"; Ethiopic words get an automatic romanisation when none is given. */
    val script: String = "latin",
    /** True for languages whose syllables are open (end in a vowel), as most Bantu languages are. */
    val openSyllables: Boolean = false,
    /** True when stress falls on the second-last syllable (as the sources say for Kiswahili). */
    val penultStress: Boolean = false,
)

@Serializable
data class SoundHint(
    /** The letter or letters, as written (e.g. "ng'", "kh", "ĩ"). */
    val letters: String = "",
    /** How to say it, in plain words. */
    val hint: String = "",
)

@Serializable
data class VocabEntry(
    val id: String = "",
    val varietyId: String? = null,
    val term: String = "",
    val transliteration: String? = null,
    /** Pronunciation as printed in the source (IPA, tone-marked form…). */
    val pronunciation: String? = null,
    val meanings: List<String> = emptyList(),
    val partOfSpeech: String? = null,
    val example: String? = null,
    val exampleTranslation: String? = null,
    val usageNote: String? = null,
    val variants: List<String> = emptyList(),
    val uncertaintyNote: String? = null,
    val status: ContentStatus = ContentStatus.DRAFT,
    val lastReviewed: String? = null,
    val sources: List<SourceRef> = emptyList(),
)

@Serializable
data class Lesson(
    val id: String = "",
    val title: String = "",
    val objective: String? = null,
    val estimatedMinutes: Int? = null,
    val status: ContentStatus = ContentStatus.DRAFT,
    val entries: List<VocabEntry> = emptyList(),
    val sources: List<SourceRef> = emptyList(),
    /** Theme ids from config "themes" (greetings, food, travel…). */
    val themes: List<String> = emptyList(),
    /** Grade bands this lesson is meant for (e.g. "g1-3"). Empty = not yet assigned to any grade. */
    val gradeBands: List<String> = emptyList(),
    val teacherNotes: String? = null,
    /** "words" (default), "alphabet" or "sentences". */
    val kind: String = "words",
    /** For sentence lessons: how these sentences are put together, in plain words. */
    val grammarNote: String? = null,
)

@Serializable
data class CourseUnit(
    val id: String = "",
    val title: String = "",
    val lessons: List<Lesson> = emptyList(),
)

@Serializable
data class Course(
    val id: String = "",
    val languageCode: String = "",
    val title: String = "",
    val description: String? = null,
    val status: ContentStatus = ContentStatus.DRAFT,
    val units: List<CourseUnit> = emptyList(),
)

@Serializable
data class ContentPack(
    val packId: String = "",
    val version: Int = 0,
    /** True for demonstration content. Everything is then labelled "Sample content—not verified". */
    val isSample: Boolean = true,
    val languages: List<Language> = emptyList(),
    val courses: List<Course> = emptyList(),
) {
    fun language(code: String?): Language? = languages.firstOrNull { it.code == code && it.enabled }
    fun enabledLanguages(): List<Language> = languages.filter { it.enabled && it.code.isNotBlank() }
    fun coursesFor(code: String): List<Course> = courses.filter { it.languageCode == code }
    fun allLessons(): List<Lesson> = courses.flatMap { c -> c.units.flatMap { it.lessons } }
    fun lesson(id: String?): Lesson? = if (id == null) null else allLessons().firstOrNull { it.id == id }
    fun entry(id: String?): VocabEntry? =
        if (id == null) null else allLessons().flatMap { it.entries }.firstOrNull { it.id == id }

    fun nextLesson(id: String): Lesson? {
        val course = courses.firstOrNull { c -> c.units.any { u -> u.lessons.any { it.id == id } } } ?: return null
        val list = course.units.flatMap { it.lessons }
        val i = list.indexOfFirst { it.id == id }
        return list.getOrNull(i + 1)
    }

    /** The language a lesson belongs to (through its course). */
    fun languageOfLesson(id: String): Language? {
        val course = courses.firstOrNull { c -> c.units.any { u -> u.lessons.any { it.id == id } } } ?: return null
        return languages.firstOrNull { it.code == course.languageCode }
    }

    /** Languages whose course files are in memory. */
    fun loadedCodes(): Set<String> = courses.map { it.languageCode }.toSet()

    /** The language an id (lesson, unit or entry) belongs to: ids start with "<code>-". */
    fun codeForId(id: String?): String? {
        if (id.isNullOrBlank()) return null
        return languages.map { it.code }.filter { id.startsWith("$it-") }.maxByOrNull { it.length }
    }

    /** Same pack with the courses of one language replaced (or dropped when [list] is empty). */
    fun withCourses(code: String, list: List<Course>): ContentPack =
        copy(courses = courses.filter { it.languageCode != code } + list.filter { it.languageCode == code })

    /** Keeps only the courses of the given languages, to free memory. */
    fun keepOnly(codes: Set<String>): ContentPack = copy(courses = courses.filter { it.languageCode in codes })

    /** Only reviewed content from a non-sample pack may be shown as verified. */
    fun isVerified(status: ContentStatus): Boolean =
        !isSample && (status == ContentStatus.REVIEWED || status == ContentStatus.VARIATION_NOTED)
}

object ContentParser {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val writer = Json { encodeDefaults = false }

    fun parse(text: String?): ContentPack {
        if (text.isNullOrBlank()) return ContentPack()
        return try {
            json.decodeFromString(ContentPack.serializer(), text)
        } catch (e: Exception) {
            ContentPack()
        } catch (e: OutOfMemoryError) {
            ContentPack()
        }
    }

    /** Null when the text is missing, invalid or has no languages (so the caller can fall back). */
    fun parseOrNull(text: String?): ContentPack? {
        if (text.isNullOrBlank()) return null
        return try {
            json.decodeFromString(ContentPack.serializer(), text).takeIf { it.languages.isNotEmpty() }
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    private val courseList = kotlinx.serialization.builtins.ListSerializer(Course.serializer())

    /** One language's course file: a JSON list of courses. Empty on any error. */
    fun parseCourses(text: String?): List<Course> {
        if (text.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(courseList, text)
        } catch (e: Exception) {
            emptyList()
        } catch (e: OutOfMemoryError) {
            emptyList()
        }
    }

    /** Compact JSON: fields left at their default are not written, which keeps files small. */
    fun encode(pack: ContentPack): String = writer.encodeToString(ContentPack.serializer(), pack)
}
