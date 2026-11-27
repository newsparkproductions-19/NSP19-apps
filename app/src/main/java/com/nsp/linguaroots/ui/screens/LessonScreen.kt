package com.nsp.linguaroots.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.content.Lesson
import com.nsp.linguaroots.content.Pronunciation
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.Celebration
import com.nsp.linguaroots.ui.EmptyState
import com.nsp.linguaroots.ui.EntryCard
import com.nsp.linguaroots.ui.SampleBanner
import com.nsp.linguaroots.ui.SectionHeader
import com.nsp.linguaroots.ui.StatusBadge
import com.nsp.linguaroots.ui.sourcesText
import com.nsp.linguaroots.ui.uiLang

/**
 * A short lesson: 1. swipe through the cards (word, how to say it, tap for the meaning), 2. practise.
 * Finishing a practice round marks the lesson complete; "Mark as complete" is still there.
 */
@Composable
fun LessonScreen(
    config: AppConfig,
    pack: ContentPack,
    user: UserState,
    lessonId: String,
    onOpened: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onFeedback: (String) -> Unit,
    onPractice: () -> Unit,
    onComplete: () -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val lesson = pack.lesson(lessonId)
    if (lesson == null && pack.codeForId(lessonId).let { it != null && it !in pack.loadedCodes() }) {
        com.nsp.linguaroots.ui.LoadingScreen()
        return
    }
    if (lesson == null) {
        EmptyState(stringResource(R.string.lesson_missing_title), stringResource(R.string.lesson_missing_body))
        return
    }
    LaunchedEffect(lessonId) { onOpened(lessonId) }
    val next = pack.nextLesson(lessonId)
    val done = lesson.id in user.completedLessons
    var party by rememberSaveable(lessonId) { mutableIntStateOf(0) }
    var showList by rememberSaveable(lessonId) { mutableStateOf(false) }
    val complete: () -> Unit = {
        if (!done) {
            onComplete()
            party++
        }
    }
    val canPractise = lesson.entries.size >= 2

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (pack.isSample) item { SampleBanner() }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(lesson.title, style = MaterialTheme.typography.headlineSmall)
                    StatusBadge(lesson.status, pack.isSample)
                    lesson.objective?.takeIf { it.isNotBlank() }?.let {
                        Text(stringResource(R.string.objective, it), style = MaterialTheme.typography.bodyMedium)
                    }
                    lesson.estimatedMinutes?.let {
                        Text(stringResource(R.string.minutes, it), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    lesson.teacherNotes?.takeIf { it.isNotBlank() }?.let {
                        Text(stringResource(R.string.teacher_notes, it), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            lesson.grammarNote?.takeIf { it.isNotBlank() }?.let { note ->
                item {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(if (lesson.kind == "alphabet") R.string.about_letters else R.string.how_sentences_built),
                                style = MaterialTheme.typography.titleMedium)
                            Text(note, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (lesson.entries.isEmpty()) {
                item { Text(stringResource(R.string.lesson_no_entries), style = MaterialTheme.typography.bodyLarge) }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(stringResource(R.string.step_swipe))
                        Text(stringResource(R.string.swipe_help), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SwipeCards(
                            pack = pack,
                            lesson = lesson,
                            showSounds = config.features.pronunciationGuide,
                            onLastCard = { if (!canPractise) complete() },
                        )
                    }
                }
                if (config.features.pronunciationGuide) item { SoundTips(pack, lesson) }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canPractise) {
                        SectionHeader(stringResource(R.string.step_practice))
                        Button(onClick = onPractice, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                            Text(stringResource(R.string.practice_this_lesson))
                        }
                    }
                    if (!done) {
                        OutlinedButton(onClick = complete, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.mark_complete))
                        }
                    } else {
                        Text(stringResource(R.string.lesson_done_cheer), style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                    if (next != null) {
                        TextButton(onClick = { onOpenLesson(next.id) }) {
                            Text(stringResource(R.string.next_lesson, next.title))
                        }
                    }
                }
            }
            if (lesson.entries.isNotEmpty()) {
                item {
                    TextButton(onClick = { showList = !showList }) {
                        Text(if (showList) stringResource(R.string.hide_all_words) else stringResource(R.string.see_all_words, lesson.entries.size))
                    }
                }
                if (showList) {
                    items(lesson.entries, key = { "entry-" + it.id }) { e ->
                        EntryCard(
                            entry = e,
                            isSample = pack.isSample,
                            saved = e.id in user.savedEntries,
                            onToggleSave = { onToggleSave(e.id) },
                            onFeedback = { onFeedback(e.id) },
                        )
                    }
                }
            }
            val src = sourcesText(lesson.sources)
            if (src.isNotBlank()) {
                item {
                    Column {
                        SectionHeader(stringResource(R.string.sources))
                        Text(src, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item { TextButton(onClick = { onFeedback(lesson.id) }) { Text(stringResource(R.string.comment_on_lesson)) } }
        }
        if (party > 0) key(party) { Celebration(play = true, enabled = user.celebrate) }
    }
}

/** Cards to swipe through: the word, how to say it, and its meaning when the card is tapped. */
@Composable
private fun SwipeCards(pack: ContentPack, lesson: Lesson, showSounds: Boolean, onLastCard: () -> Unit) {
    val count = lesson.entries.size
    if (count == 0) return
    val lang = remember(lesson.id) { pack.languageOfLesson(lesson.id) }
    val pager = rememberPagerState(pageCount = { count })
    val latest by rememberUpdatedState(onLastCard)
    LaunchedEffect(pager.currentPage) { if (pager.currentPage == count - 1) latest() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val e = lesson.entries.getOrNull(page) ?: return@HorizontalPager
            val g = remember(e.id, showSounds) {
                if (showSounds) (try { Pronunciation.guide(lang, e) } catch (x: Exception) { null }) else null
            }
            ElevatedCard(modifier = Modifier.fillMaxWidth().height(280.dp)) {
                Column(
                    Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                ) {
                    Text(e.term, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    g?.fromSource?.let { Text(it, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center) }
                    g?.auto?.let { Text(stringResource(R.string.pron_auto, it), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
                    if (g != null && g.syllables.isNotBlank() && g.syllables != e.term) {
                        Text(g.syllables, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 24.dp))
                    Text(e.meanings.joinToString("; "), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    e.usageNote?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        LinearProgressIndicator(
            progress = { (pager.currentPage + 1).toFloat() / count },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        Text(
            stringResource(R.string.card_n, pager.currentPage + 1, count),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

/** The sounds to watch in this lesson, in one small card. */
@Composable
private fun SoundTips(pack: ContentPack, lesson: Lesson) {
    val tips = remember(lesson.id) {
        try {
            val lang = pack.languageOfLesson(lesson.id)
            val general = lang?.sounds.orEmpty().filter { it.letters.startsWith("(") && it.hint.isNotBlank() }
            (general + lesson.entries.flatMap { Pronunciation.tipsFor(lang, it.term) }).distinctBy { it.letters }.take(8)
        } catch (e: Exception) {
            emptyList()
        }
    }
    if (tips.isEmpty()) return
    var open by rememberSaveable(lesson.id) { mutableStateOf(false) }
    OutlinedCard(onClick = { open = !open }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.sounds_in_lesson), style = MaterialTheme.typography.titleSmall)
            if (open) {
                tips.forEach { h -> Text("${h.letters.trim('(', ')')} — ${h.hint}", style = MaterialTheme.typography.bodyMedium) }
            } else {
                Text(tips.joinToString("   ") { it.letters.trim('(', ')') }, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
