package com.nsp.linguaroots.config

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Text in several interface languages, keyed by language code ("en", "sw"). */
typealias L10n = Map<String, String>

fun L10n.pick(lang: String): String = this[lang] ?: this["en"] ?: values.firstOrNull() ?: ""

@Serializable
data class ThemeColors(
    val primary: String = "#B5532E",
    val onPrimary: String = "#FFFFFF",
    val secondary: String = "#3E7C59",
    val onSecondary: String = "#FFFFFF",
    val background: String = "#FFF8F3",
    val onBackground: String = "#2A211C",
    val surface: String = "#FFFFFF",
    val onSurface: String = "#2A211C",
    val surfaceVariant: String = "#F3E6DC",
    val onSurfaceVariant: String = "#5A4A40",
    val error: String = "#B3261E",
    /** Used for the flash on a correct answer. */
    val success: String = "#2E7D32",
)

val DefaultDarkColors = ThemeColors(
    primary = "#F0A47E",
    onPrimary = "#4A1A05",
    secondary = "#8FD0A8",
    onSecondary = "#0B3A21",
    background = "#1C1714",
    onBackground = "#EFE2D9",
    surface = "#26201C",
    onSurface = "#EFE2D9",
    surfaceVariant = "#3A302A",
    onSurfaceVariant = "#D4C3B8",
    error = "#F2B8B5",
    success = "#81C784",
)

@Serializable
data class ThemeConfig(
    val light: ThemeColors = ThemeColors(),
    val dark: ThemeColors = DefaultDarkColors,
    /** "default", "sans" or "serif". Must support the diacritics of your languages. */
    val fontFamily: String = "default",
)

@Serializable
data class LessonTheme(
    val id: String = "",
    val label: L10n = emptyMap(),
)

@Serializable
data class GradeBand(
    val id: String = "",
    val grades: List<Int> = emptyList(),
    val label: L10n = emptyMap(),
    /** Editable design default for this band (how lessons should feel). */
    val note: L10n = emptyMap(),
)

@Serializable
data class SchoolPath(
    val enabled: Boolean = true,
    val label: L10n = mapOf("en" to "School (Grades 1–12)"),
    val educationSystem: String = "",
    val curriculumName: String = "",
    /** Only set true when a real curriculum has been supplied and reviewed. */
    val curriculumVerified: Boolean = false,
    val grades: List<Int> = (1..12).toList(),
    /** "%d" is replaced by the grade number. */
    val gradeLabel: L10n = mapOf("en" to "Grade %d"),
    val bands: List<GradeBand> = emptyList(),
    val unverifiedNotice: L10n = mapOf("en" to "Example outcomes—not curriculum verified."),
)

@Serializable
data class AdultGoal(
    val id: String = "",
    val label: L10n = emptyMap(),
    /** Lesson themes that serve this goal; used to recommend lessons. */
    val themes: List<String> = emptyList(),
)

@Serializable
data class AdultPath(
    val enabled: Boolean = true,
    val label: L10n = mapOf("en" to "Adult learner"),
    val goals: List<AdultGoal> = listOf(AdultGoal("conversation", mapOf("en" to "Conversation"), listOf("greetings"))),
)

@Serializable
data class ExplorePath(
    val enabled: Boolean = true,
    val label: L10n = mapOf("en" to "Explore at my own pace"),
)

@Serializable
data class LearningPaths(
    val school: SchoolPath = SchoolPath(),
    val adult: AdultPath = AdultPath(),
    val explore: ExplorePath = ExplorePath(),
) {
    /** Enabled path ids in display order; never empty. */
    fun enabledIds(): List<String> =
        listOfNotNull("school".takeIf { school.enabled }, "adult".takeIf { adult.enabled && adult.goals.isNotEmpty() },
            "explore".takeIf { explore.enabled }).ifEmpty { listOf("explore") }

    fun label(id: String, lang: String): String = when (id) {
        "school" -> school.label.pick(lang)
        "adult" -> adult.label.pick(lang)
        else -> explore.label.pick(lang)
    }

    fun gradeName(grade: Int, lang: String): String =
        school.gradeLabel.pick(lang).let { if (it.contains("%d")) it.replace("%d", grade.toString()) else "$it $grade" }

    fun bandFor(grade: Int): GradeBand? = school.bands.firstOrNull { grade in it.grades }
}

@Serializable
data class Region(
    val id: String = "",
    val label: L10n = emptyMap(),
)

val DefaultRegions: List<Region> = listOf(
    Region("east", mapOf("en" to "East Africa")),
    Region("west", mapOf("en" to "West Africa")),
    Region("central", mapOf("en" to "Central Africa")),
    Region("south", mapOf("en" to "South Africa")),
    Region("north", mapOf("en" to "North Africa")),
)

/** A colour choice learners can pick in Profile → Appearance. */
@Serializable
data class AccentPreset(
    val name: L10n = emptyMap(),
    val light: String = "#B5532E",
    val dark: String = "#F0A47E",
)

val DefaultAccentPresets: List<AccentPreset> = listOf(
    AccentPreset(mapOf("en" to "Terracotta", "sw" to "Udongo"), "#B5532E", "#F0A47E"),
    AccentPreset(mapOf("en" to "Forest", "sw" to "Msitu"), "#2E6B4A", "#8FD0A8"),
    AccentPreset(mapOf("en" to "Lake", "sw" to "Ziwa"), "#245E8F", "#9CC8F0"),
    AccentPreset(mapOf("en" to "Sunset", "sw" to "Machweo"), "#9A3B6B", "#F0A2C8"),
    AccentPreset(mapOf("en" to "Savanna", "sw" to "Nyika"), "#8A6212", "#E8C477"),
    AccentPreset(mapOf("en" to "Charcoal", "sw" to "Mkaa"), "#3D3D3D", "#D0D0D0"),
)

@Serializable
data class FeatureFlags(
    val audio: Boolean = false,
    val notifications: Boolean = false,
    val accounts: Boolean = false,
    val communityPosts: Boolean = false,
    val contributorUploads: Boolean = false,
    val secondReview: Boolean = false,
    /** Local learner profile with name and avatar. Stored only on the phone. */
    val profile: Boolean = true,
    /** Flash the answer green when it is correct. */
    val flashOnCorrect: Boolean = true,
    /** Offer to send feedback by email to contactEmail. */
    val emailFeedback: Boolean = true,
    /** Let learners change the app colours in Profile → Appearance. */
    val userColours: Boolean = true,
    /** Notes in the Saved tab. */
    val notes: Boolean = true,
    /** Show the app logo beside each section title in the header. */
    val headerLogo: Boolean = true,
    /** "Say it first": syllables and sound tips before the words of each lesson. */
    val pronunciationGuide: Boolean = true,
    /** "Build the sentence" practice for lessons with sentences. */
    val sentenceBuilder: Boolean = true,
    /** The "Articles & media" tab in Explore. */
    val articles: Boolean = true,
)

/** A link to an article, video or audio about African languages, shown in Explore → Articles & media. */
@Serializable
data class ArticleLink(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    /** "article", "video", "audio" or "website". */
    val kind: String = "article",
    /** Language code it is about, or empty for general items. */
    val languageCode: String = "",
    val summary: String = "",
    /** Who published it, e.g. "Wikipedia". */
    val source: String = "",
)

@Serializable
data class FeedbackCategory(
    val id: String = "",
    val label: L10n = emptyMap(),
    val help: L10n = emptyMap(),
    val allowsRating: Boolean = false,
)

@Serializable
data class InfoTexts(
    val about: L10n = emptyMap(),
    val privacy: L10n = emptyMap(),
    val attribution: L10n = emptyMap(),
    val guidelines: L10n = emptyMap(),
)

@Serializable
data class AppConfig(
    val configVersion: Int = 1,
    val displayName: String = "Lingua Roots",
    val shortDescription: L10n = mapOf("en" to "Short lessons in African languages, built from reviewed sources."),
    val theme: ThemeConfig = ThemeConfig(),
    val levels: List<L10n> = DefaultLevels,
    val learningGoals: List<L10n> = DefaultGoals,
    val dailyGoalOptions: List<Int> = listOf(1, 2, 3),
    val feedbackCategories: List<FeedbackCategory> = DefaultFeedbackCategories,
    val texts: InfoTexts = InfoTexts(),
    val features: FeatureFlags = FeatureFlags(),
    /** Address for queries, ratings, corrections and contributions. Empty = email options hidden. */
    val contactEmail: String = "",
    val avatarEmojis: List<String> = DefaultAvatarEmojis,
    val avatarColors: List<String> = DefaultAvatarColors,
    val accentPresets: List<AccentPreset> = DefaultAccentPresets,
    /** Sections in Explore and the language list, shown in this order. */
    val regions: List<Region> = DefaultRegions,
    val themes: List<LessonTheme> = emptyList(),
    val learningPaths: LearningPaths = LearningPaths(),
    val weeklyGoalOptions: List<Int> = listOf(3, 5, 7, 10),
    /** Explore → Articles & media: links about the languages in the app. */
    val articles: List<ArticleLink> = emptyList(),
) {
    fun themeName(id: String, lang: String): String = themes.firstOrNull { it.id == id }?.label?.pick(lang) ?: id

    /** Replaces empty or invalid values with defaults so the app never crashes on bad config. */
    fun validated(): AppConfig = copy(
        displayName = displayName.ifBlank { "Lingua Roots" },
        levels = levels.filter { it.isNotEmpty() }.ifEmpty { DefaultLevels },
        learningGoals = learningGoals.filter { it.isNotEmpty() }.ifEmpty { DefaultGoals },
        dailyGoalOptions = dailyGoalOptions.filter { it in 1..20 }.distinct().ifEmpty { listOf(1, 2, 3) },
        feedbackCategories = feedbackCategories.filter { it.id.isNotBlank() && it.label.isNotEmpty() }
            .ifEmpty { DefaultFeedbackCategories },
        contactEmail = contactEmail.trim().takeIf { it.contains('@') && !it.contains(' ') } ?: "",
        avatarEmojis = avatarEmojis.filter { it.isNotBlank() }.take(24).ifEmpty { DefaultAvatarEmojis },
        weeklyGoalOptions = weeklyGoalOptions.filter { it in 1..50 }.distinct().ifEmpty { listOf(3, 5, 7, 10) },
        themes = themes.filter { it.id.isNotBlank() && it.label.isNotEmpty() }.distinctBy { it.id },
        learningPaths = learningPaths.copy(
            school = learningPaths.school.copy(grades = learningPaths.school.grades.filter { it in 1..13 }.distinct().ifEmpty { (1..12).toList() }),
            adult = learningPaths.adult.copy(goals = learningPaths.adult.goals.filter { it.id.isNotBlank() && it.label.isNotEmpty() }),
        ),
        regions = regions.filter { it.id.isNotBlank() && it.label.isNotEmpty() }.distinctBy { it.id }.ifEmpty { DefaultRegions },
        articles = articles.filter { a ->
            a.id.isNotBlank() && a.title.isNotBlank() &&
                (a.url.startsWith("https://") || a.url.startsWith("http://")) && !a.url.contains(' ')
        }.distinctBy { it.id }.take(500),
        accentPresets = accentPresets.filter { hex(it.light) && hex(it.dark) && it.name.isNotEmpty() }.take(12).ifEmpty { DefaultAccentPresets },
        avatarColors = avatarColors.filter { Regex("^#[0-9A-Fa-f]{6}$").matches(it) }.take(12).ifEmpty { DefaultAvatarColors },
    )
}

private fun hex(s: String) = Regex("^#[0-9A-Fa-f]{6}$").matches(s)

val DefaultAvatarEmojis: List<String> = listOf("🌱", "🦁", "🐘", "🦒", "🌍", "📚", "☀️", "🥁")
val DefaultAvatarColors: List<String> = listOf("#B5532E", "#3E7C59", "#2F5D8A", "#8A4F9E", "#C28A1E", "#5A4A40")

val DefaultLevels: List<L10n> = listOf(
    mapOf("en" to "New to this language"),
    mapOf("en" to "I know a few words"),
    mapOf("en" to "I can hold a simple conversation"),
)

val DefaultGoals: List<L10n> = listOf(
    mapOf("en" to "Talk with family and friends"),
    mapOf("en" to "Travel"),
    mapOf("en" to "Study or work"),
    mapOf("en" to "Personal interest"),
)

val DefaultFeedbackCategories: List<FeedbackCategory> = listOf(
    FeedbackCategory("review", mapOf("en" to "Review the app or a course"), allowsRating = true),
    FeedbackCategory("comment", mapOf("en" to "Comment on a lesson or word")),
    FeedbackCategory("question", mapOf("en" to "Ask about a meaning, spelling or usage")),
    FeedbackCategory("correction", mapOf("en" to "Suggest a correction")),
    FeedbackCategory("technical", mapOf("en" to "Report a technical problem")),
)

object ConfigParser {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }
    private val writer = Json { encodeDefaults = true; prettyPrint = true }

    /** Null when the text is missing or not a valid config (so the caller can fall back). */
    fun parseOrNull(text: String?): AppConfig? {
        if (text.isNullOrBlank()) return null
        return try {
            json.decodeFromString(AppConfig.serializer(), text).validated()
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    fun encode(config: AppConfig): String = writer.encodeToString(AppConfig.serializer(), config)

    fun parse(text: String?): AppConfig {
        if (text.isNullOrBlank()) return AppConfig()
        return try {
            json.decodeFromString(AppConfig.serializer(), text).validated()
        } catch (e: Exception) {
            AppConfig()
        }
    }
}
