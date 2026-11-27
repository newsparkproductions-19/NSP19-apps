package com.nsp.linguaroots.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.LocalDate
import com.nsp.linguaroots.ui.theme.UserColors

private val Context.dataStore by preferencesDataStore(name = "user_prefs")

@Serializable
data class FeedbackDraft(
    val refNo: String = "",
    val type: String = "",
    val languageCode: String? = null,
    val relatedId: String? = null,
    val message: String = "",
    val rating: Int? = null,
    val contact: String? = null,
    val createdAt: Long = 0L,
    /** "local" = saved on this phone, not sent yet (Stage 1 has no server). */
    val status: String = "local",
)

/** Everything chosen during the short introduction. */
data class OnboardingChoices(
    val lang: String?,
    val variety: String?,
    val path: String,
    val grade: Int,
    val adultGoal: String,
    val level: Int,
    val interests: Set<String>,
    val goalPeriod: String,
    val goalAmount: Int,
)

@Serializable
data class Note(
    val id: String = "",
    val title: String = "",
    val text: String = "",
    val updatedAt: Long = 0L,
)

data class UserState(
    val loaded: Boolean = false,
    val onboardingDone: Boolean = false,
    val languageCode: String? = null,
    val varietyId: String? = null,
    val levelIndex: Int = 0,
    val goalIndex: Int = 0,
    val dailyGoal: Int = 1,
    val completedLessons: Set<String> = emptySet(),
    val todayKey: String = "",
    val todayCount: Int = 0,
    val lastLessonId: String? = null,
    val recentLessons: List<String> = emptyList(),
    val savedEntries: Set<String> = emptySet(),
    val themeMode: String = "system",
    val feedback: List<FeedbackDraft> = emptyList(),
    val profileName: String = "",
    /** "initials", "emoji" or "photo". */
    val avatarType: String = "initials",
    val avatarEmoji: String = "",
    val avatarColor: Int = 0,
    /** A colour the learner mixed on the colour wheel (ARGB); 0 = use the preset avatarColor. */
    val avatarArgb: Int = 0,
    /** Initials the learner typed; empty = taken from the name. */
    val avatarText: String = "",
    /** Confetti and other small celebrations. */
    val celebrate: Boolean = true,
    /** Changes whenever the photo file changes, so the screen reloads it. */
    val avatarVersion: Int = 0,
    /** "default", "preset:N" or "custom". */
    val accent: String = "default",
    /** Hue (0–360) used when accent is "custom". */
    val accentHue: Float = 20f,
    val notes: List<Note> = emptyList(),
    val colors: UserColors = UserColors(),
    /** "school", "adult" or "explore". */
    val path: String = "explore",
    val grade: Int = 1,
    val adultGoal: String = "",
    val interests: Set<String> = emptySet(),
    /** "day" or "week". */
    val goalPeriod: String = "day",
    val weekKey: String = "",
    val weekCount: Int = 0,
) {
    fun lessonsThisWeek(): Int = if (weekKey == currentWeekKey()) weekCount else 0
    fun lessonsInGoalPeriod(): Int = if (goalPeriod == "week") lessonsThisWeek() else lessonsToday()

    fun lessonsToday(): Int = if (todayKey == LocalDate.now().toString()) todayCount else 0
}

fun currentWeekKey(): String {
    val d = LocalDate.now()
    return "${d.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)}-W${d.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"
}

class UserPrefs(private val context: Context) {

    private object K {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val LANG = stringPreferencesKey("lang")
        val VARIETY = stringPreferencesKey("variety")
        val LEVEL = intPreferencesKey("level")
        val GOAL = intPreferencesKey("goal")
        val DAILY = intPreferencesKey("daily")
        val COMPLETED = stringSetPreferencesKey("completed")
        val TODAY_KEY = stringPreferencesKey("today_key")
        val TODAY_COUNT = intPreferencesKey("today_count")
        val LAST = stringPreferencesKey("last_lesson")
        val RECENT = stringPreferencesKey("recent")
        val SAVED = stringSetPreferencesKey("saved")
        val THEME = stringPreferencesKey("theme")
        val FEEDBACK = stringPreferencesKey("feedback")
        val NAME = stringPreferencesKey("profile_name")
        val AVATAR_TYPE = stringPreferencesKey("avatar_type")
        val AVATAR_EMOJI = stringPreferencesKey("avatar_emoji")
        val AVATAR_COLOR = intPreferencesKey("avatar_color")
        val AVATAR_ARGB = intPreferencesKey("avatar_argb")
        val AVATAR_TEXT = stringPreferencesKey("avatar_text")
        val CELEBRATE = booleanPreferencesKey("celebrate")
        val AVATAR_VERSION = intPreferencesKey("avatar_version")
        val ACCENT = stringPreferencesKey("accent")
        val ACCENT_HUE = floatPreferencesKey("accent_hue")
        val NOTES = stringPreferencesKey("notes")
        val BG_STYLE = stringPreferencesKey("bg_style")
        val BG1 = intPreferencesKey("bg1")
        val BG2 = intPreferencesKey("bg2")
        val HD_STYLE = stringPreferencesKey("header_style")
        val HD1 = intPreferencesKey("header1")
        val HD2 = intPreferencesKey("header2")
        val ACC_STYLE = stringPreferencesKey("accent_style")
        val ACC = intPreferencesKey("accent_color")
        val PATH = stringPreferencesKey("path")
        val GRADE = intPreferencesKey("grade")
        val ADULT_GOAL = stringPreferencesKey("adult_goal")
        val INTERESTS = stringSetPreferencesKey("interests")
        val GOAL_PERIOD = stringPreferencesKey("goal_period")
        val WEEK_KEY = stringPreferencesKey("week_key")
        val WEEK_COUNT = intPreferencesKey("week_count")
    }

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val feedbackSerializer = ListSerializer(FeedbackDraft.serializer())
    private val notesSerializer = ListSerializer(Note.serializer())

    private fun decodeNotes(s: String?): List<Note> {
        if (s.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(notesSerializer, s)
        } catch (e: Exception) {
            emptyList()
        }
    }

    val state: Flow<UserState> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            UserState(
                loaded = true,
                onboardingDone = p[K.ONBOARDED] ?: false,
                languageCode = p[K.LANG],
                varietyId = p[K.VARIETY],
                levelIndex = p[K.LEVEL] ?: 0,
                goalIndex = p[K.GOAL] ?: 0,
                dailyGoal = p[K.DAILY] ?: 1,
                completedLessons = p[K.COMPLETED] ?: emptySet(),
                todayKey = p[K.TODAY_KEY] ?: "",
                todayCount = p[K.TODAY_COUNT] ?: 0,
                lastLessonId = p[K.LAST],
                recentLessons = p[K.RECENT]?.split(',')?.filter { it.isNotBlank() } ?: emptyList(),
                savedEntries = p[K.SAVED] ?: emptySet(),
                themeMode = p[K.THEME] ?: "system",
                feedback = decodeFeedback(p[K.FEEDBACK]),
                profileName = p[K.NAME] ?: "",
                avatarType = p[K.AVATAR_TYPE] ?: "initials",
                avatarEmoji = p[K.AVATAR_EMOJI] ?: "",
                avatarColor = p[K.AVATAR_COLOR] ?: 0,
                avatarArgb = p[K.AVATAR_ARGB] ?: 0,
                avatarText = p[K.AVATAR_TEXT] ?: "",
                celebrate = p[K.CELEBRATE] ?: true,
                avatarVersion = p[K.AVATAR_VERSION] ?: 0,
                accent = p[K.ACCENT] ?: "default",
                accentHue = (p[K.ACCENT_HUE] ?: 20f).coerceIn(0f, 360f),
                notes = decodeNotes(p[K.NOTES]).sortedByDescending { it.updatedAt },
                path = p[K.PATH] ?: "explore",
                grade = p[K.GRADE] ?: 1,
                adultGoal = p[K.ADULT_GOAL] ?: "",
                interests = p[K.INTERESTS] ?: emptySet(),
                goalPeriod = p[K.GOAL_PERIOD] ?: "day",
                weekKey = p[K.WEEK_KEY] ?: "",
                weekCount = p[K.WEEK_COUNT] ?: 0,
                colors = UserColors().let { d ->
                    UserColors(
                        bgStyle = p[K.BG_STYLE] ?: d.bgStyle,
                        bg1 = p[K.BG1] ?: d.bg1, bg2 = p[K.BG2] ?: d.bg2,
                        headerStyle = p[K.HD_STYLE] ?: d.headerStyle,
                        header1 = p[K.HD1] ?: d.header1, header2 = p[K.HD2] ?: d.header2,
                        accentStyle = p[K.ACC_STYLE] ?: d.accentStyle,
                        accent = p[K.ACC] ?: d.accent,
                    )
                },
            )
        }

    private fun decodeFeedback(s: String?): List<FeedbackDraft> {
        if (s.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(feedbackSerializer, s)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun finishOnboarding(c: OnboardingChoices) {
        context.dataStore.edit { p ->
            p[K.ONBOARDED] = true
            if (c.lang != null) p[K.LANG] = c.lang else p.remove(K.LANG)
            if (c.variety != null) p[K.VARIETY] = c.variety else p.remove(K.VARIETY)
            p[K.PATH] = c.path
            p[K.GRADE] = c.grade
            p[K.ADULT_GOAL] = c.adultGoal
            p[K.LEVEL] = c.level
            p[K.INTERESTS] = c.interests
            p[K.GOAL_PERIOD] = c.goalPeriod
            p[K.DAILY] = c.goalAmount
        }
    }

    suspend fun setPath(path: String, grade: Int, adultGoal: String) {
        context.dataStore.edit { p ->
            p[K.PATH] = path
            p[K.GRADE] = grade
            p[K.ADULT_GOAL] = adultGoal
        }
    }

    suspend fun setInterests(interests: Set<String>) {
        context.dataStore.edit { p -> p[K.INTERESTS] = interests }
    }

    suspend fun setGoal(period: String, amount: Int) {
        context.dataStore.edit { p ->
            p[K.GOAL_PERIOD] = period
            p[K.DAILY] = amount
        }
    }

    suspend fun resetOnboarding() {
        context.dataStore.edit { p -> p[K.ONBOARDED] = false }
    }

    suspend fun setLanguage(lang: String, variety: String?) {
        context.dataStore.edit { p ->
            p[K.LANG] = lang
            if (variety != null) p[K.VARIETY] = variety else p.remove(K.VARIETY)
        }
    }

    suspend fun setDailyGoal(n: Int) {
        context.dataStore.edit { p -> p[K.DAILY] = n }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { p -> p[K.THEME] = mode }
    }

    suspend fun toggleSaved(entryId: String) {
        context.dataStore.edit { p ->
            val current = p[K.SAVED] ?: emptySet()
            p[K.SAVED] = if (entryId in current) current - entryId else current + entryId
        }
    }

    suspend fun markOpened(lessonId: String) {
        context.dataStore.edit { p ->
            p[K.LAST] = lessonId
            val old = p[K.RECENT]?.split(',')?.filter { it.isNotBlank() } ?: emptyList()
            p[K.RECENT] = (listOf(lessonId) + old.filter { it != lessonId }).take(5).joinToString(",")
        }
    }

    suspend fun completeLesson(lessonId: String) {
        context.dataStore.edit { p ->
            val done = p[K.COMPLETED] ?: emptySet()
            if (lessonId !in done) {
                p[K.COMPLETED] = done + lessonId
                val today = LocalDate.now().toString()
                val count = if (p[K.TODAY_KEY] == today) (p[K.TODAY_COUNT] ?: 0) else 0
                p[K.TODAY_KEY] = today
                p[K.TODAY_COUNT] = count + 1
                val week = currentWeekKey()
                val wCount = if (p[K.WEEK_KEY] == week) (p[K.WEEK_COUNT] ?: 0) else 0
                p[K.WEEK_KEY] = week
                p[K.WEEK_COUNT] = wCount + 1
            }
        }
    }

    suspend fun saveProfile(name: String, avatarType: String, emoji: String, color: Int, argb: Int = 0, text: String = "") {
        context.dataStore.edit { p ->
            p[K.NAME] = name.trim().take(40)
            p[K.AVATAR_TYPE] = avatarType
            p[K.AVATAR_EMOJI] = emoji.take(16)
            p[K.AVATAR_COLOR] = color
            p[K.AVATAR_ARGB] = argb
            p[K.AVATAR_TEXT] = text.trim().take(3)
        }
    }

    suspend fun setCelebrate(on: Boolean) {
        context.dataStore.edit { it[K.CELEBRATE] = on }
    }

    suspend fun photoChanged(hasPhoto: Boolean) {
        context.dataStore.edit { p ->
            p[K.AVATAR_VERSION] = (p[K.AVATAR_VERSION] ?: 0) + 1
            p[K.AVATAR_TYPE] = if (hasPhoto) "photo" else "initials"
        }
    }

    suspend fun saveColors(c: UserColors) {
        context.dataStore.edit { p ->
            p[K.BG_STYLE] = c.bgStyle; p[K.BG1] = c.bg1; p[K.BG2] = c.bg2
            p[K.HD_STYLE] = c.headerStyle; p[K.HD1] = c.header1; p[K.HD2] = c.header2
            p[K.ACC_STYLE] = c.accentStyle; p[K.ACC] = c.accent
        }
    }

    suspend fun setAccent(accent: String, hue: Float) {
        context.dataStore.edit { p ->
            p[K.ACCENT] = accent
            p[K.ACCENT_HUE] = hue.coerceIn(0f, 360f)
        }
    }

    /** Creates or updates a note. Empty notes are removed instead of saved. */
    suspend fun saveNote(note: Note) {
        context.dataStore.edit { p ->
            val others = decodeNotes(p[K.NOTES]).filter { it.id != note.id }
            val keep = note.title.isNotBlank() || note.text.isNotBlank()
            val list = if (keep) others + note.copy(title = note.title.take(120), text = note.text.take(5000)) else others
            p[K.NOTES] = json.encodeToString(notesSerializer, list.sortedByDescending { it.updatedAt }.take(300))
        }
    }

    suspend fun deleteNote(id: String) {
        context.dataStore.edit { p ->
            p[K.NOTES] = json.encodeToString(notesSerializer, decodeNotes(p[K.NOTES]).filter { it.id != id })
        }
    }

    suspend fun addFeedback(draft: FeedbackDraft) {
        context.dataStore.edit { p ->
            val list = decodeFeedback(p[K.FEEDBACK]) + draft
            p[K.FEEDBACK] = json.encodeToString(feedbackSerializer, list.takeLast(50))
        }
    }
}
