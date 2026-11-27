package com.nsp.linguaroots

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.content.ContentRepository
import com.nsp.linguaroots.data.FeedbackDraft
import com.nsp.linguaroots.data.Note
import com.nsp.linguaroots.data.OnboardingChoices
import com.nsp.linguaroots.data.UserPrefs
import com.nsp.linguaroots.data.UserState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ContentRepository(app)
    private val prefs = UserPrefs(app)

    private val _config = MutableStateFlow<AppConfig?>(null)
    val config: StateFlow<AppConfig?> = _config.asStateFlow()

    private val _pack = MutableStateFlow<ContentPack?>(null)
    val pack: StateFlow<ContentPack?> = _pack.asStateFlow()

    val user: StateFlow<UserState> = prefs.state.stateIn(viewModelScope, SharingStarted.Eagerly, UserState())

    /** Languages kept in memory besides the learner's own and those of saved words (least recently used last). */
    private val recent = ArrayDeque<String>()
    private val loading = mutableSetOf<String>()

    /** When Android is short of memory, keep only what the current screens need. */
    private val memoryWatcher = object : android.content.ComponentCallbacks2 {
        override fun onTrimMemory(level: Int) {
            if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
                recent.clear()
                _pack.value?.let { p -> _pack.value = trim(p) }
            }
        }
        override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {}
        @Deprecated("Required by the interface")
        override fun onLowMemory() = onTrimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
    }

    override fun onCleared() {
        getApplication<Application>().unregisterComponentCallbacks(memoryWatcher)
        super.onCleared()
    }

    init {
        app.registerComponentCallbacks(memoryWatcher)
        viewModelScope.launch {
            _config.value = repo.loadConfig()
            _pack.value = repo.loadPack()
            // Load the learner's language and the languages of saved words, and follow later changes.
            user.collect { u ->
                ensureLanguage(u.languageCode)
                u.savedEntries.mapNotNull { _pack.value?.codeForId(it) }.toSet().forEach { ensureLanguage(it) }
            }
        }
    }

    /** Loads one language's courses if they are not in memory yet. Safe to call often. */
    fun ensureLanguage(code: String?) {
        val p = _pack.value ?: return
        if (code.isNullOrBlank() || p.language(code) == null) return
        touch(code)
        if (code in p.loadedCodes() || !loading.add(code)) return
        viewModelScope.launch {
            val list = repo.loadCourses(code)
            loading.remove(code)
            val now = _pack.value ?: return@launch
            _pack.value = trim(now.withCourses(code, list))
        }
    }

    /** Loads the language an id (lesson or word) belongs to. */
    fun ensureForId(id: String?) = ensureLanguage(_pack.value?.codeForId(id))

    private fun touch(code: String) {
        recent.remove(code); recent.addFirst(code)
        while (recent.size > 3) recent.removeLast()
    }

    /** Drops course files nobody needs right now, so memory stays low however many languages are browsed. */
    private fun trim(p: ContentPack): ContentPack {
        val u = user.value
        val keep = buildSet {
            u.languageCode?.let { add(it) }
            addAll(recent)
            u.savedEntries.mapNotNull { p.codeForId(it) }.forEach { add(it) }
        }
        return if (p.loadedCodes().all { it in keep }) p else p.keepOnly(keep)
    }

    fun finishOnboarding(c: OnboardingChoices) = viewModelScope.launch { prefs.finishOnboarding(c) }
    fun setPath(path: String, grade: Int, adultGoal: String) = viewModelScope.launch { prefs.setPath(path, grade, adultGoal) }
    fun setInterests(interests: Set<String>) = viewModelScope.launch { prefs.setInterests(interests) }
    fun setGoal(period: String, amount: Int) = viewModelScope.launch { prefs.setGoal(period, amount) }

    fun resetOnboarding() = viewModelScope.launch { prefs.resetOnboarding() }
    fun setLanguage(lang: String, variety: String?) = viewModelScope.launch { prefs.setLanguage(lang, variety) }
    fun setDailyGoal(n: Int) = viewModelScope.launch { prefs.setDailyGoal(n) }
    fun setThemeMode(mode: String) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun toggleSaved(entryId: String) = viewModelScope.launch { prefs.toggleSaved(entryId) }
    fun markOpened(lessonId: String) = viewModelScope.launch { prefs.markOpened(lessonId) }
    fun completeLesson(lessonId: String) = viewModelScope.launch { prefs.completeLesson(lessonId) }

    fun saveColors(c: com.nsp.linguaroots.ui.theme.UserColors) = viewModelScope.launch { prefs.saveColors(c) }
    fun setAccent(accent: String, hue: Float) = viewModelScope.launch { prefs.setAccent(accent, hue) }
    fun saveNote(note: Note) = viewModelScope.launch { prefs.saveNote(note.copy(updatedAt = System.currentTimeMillis())) }
    fun deleteNote(id: String) = viewModelScope.launch { prefs.deleteNote(id) }

    fun saveProfile(name: String, avatarType: String, emoji: String, color: Int, argb: Int, text: String) =
        viewModelScope.launch { prefs.saveProfile(name, avatarType, emoji, color, argb, text) }
    fun setCelebrate(on: Boolean) = viewModelScope.launch { prefs.setCelebrate(on) }

    /** Copies the chosen picture into private app storage, shrunk to at most 256 px (a few KB). */
    fun setPhoto(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val app = getApplication<Application>()
                    val src = ImageDecoder.createSource(app.contentResolver, uri)
                    val bmp = ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                        val w = info.size.width
                        val h = info.size.height
                        val scale = 256f / maxOf(w, h)
                        if (scale < 1f) decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                    avatarFile().outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    true
                } catch (e: Exception) {
                    false
                }
            }
            if (ok) prefs.photoChanged(true)
            onResult(ok)
        }
    }

    fun removePhoto() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { avatarFile().delete() }
            prefs.photoChanged(false)
        }
    }

    fun avatarFile(): File = File(getApplication<Application>().filesDir, "avatar.jpg")

    fun submitFeedback(
        type: String,
        languageCode: String?,
        relatedId: String?,
        message: String,
        rating: Int?,
        contact: String?,
        onSaved: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val ref = "LR-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + (1000..9999).random()
            prefs.addFeedback(
                FeedbackDraft(
                    refNo = ref,
                    type = type,
                    languageCode = languageCode,
                    relatedId = relatedId,
                    message = message.trim(),
                    rating = rating,
                    contact = contact?.trim()?.ifBlank { null },
                    createdAt = System.currentTimeMillis(),
                )
            )
            onSaved(ref)
        }
    }
}
