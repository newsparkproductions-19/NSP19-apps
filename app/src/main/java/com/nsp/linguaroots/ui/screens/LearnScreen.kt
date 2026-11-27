package com.nsp.linguaroots.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.config.pick
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.content.Lesson
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.EmptyState
import com.nsp.linguaroots.ui.SampleBanner
import com.nsp.linguaroots.ui.SectionHeader
import com.nsp.linguaroots.ui.UnitCard
import com.nsp.linguaroots.ui.languageLabel
import com.nsp.linguaroots.ui.uiLang

/**
 * Learn home, kept short: one card with the language, the goal and a big "Continue" button,
 * up to three lessons picked for the learner, then the course as folding unit cards.
 * Learning path, goal and interests are changed in Settings.
 */
@Composable
fun LearnScreen(
    config: AppConfig,
    pack: ContentPack,
    user: UserState,
    onOpenLesson: (String) -> Unit,
    onChangeLanguage: () -> Unit,
    onOpenSaved: () -> Unit,
) {
    val lang = uiLang()
    val language = pack.language(user.languageCode)
    if (language == null) {
        EmptyState(
            title = stringResource(R.string.no_language_title),
            body = stringResource(R.string.no_language_body),
            actionLabel = stringResource(R.string.choose_language),
            onAction = onChangeLanguage,
        )
        return
    }
    if (language.code !in pack.loadedCodes()) {
        com.nsp.linguaroots.ui.LoadingScreen()
        return
    }
    val paths = config.learningPaths
    val courses = pack.coursesFor(language.code)
    val units = courses.flatMap { it.units }
    val lessons = units.flatMap { it.lessons }
    val continueLesson = lessons.firstOrNull { it.id == user.lastLessonId && it.id !in user.completedLessons }
        ?: lessons.firstOrNull { it.id !in user.completedLessons }
    val done = user.lessonsInGoalPeriod()
    val target = user.dailyGoal.coerceAtLeast(1)
    val totalDone = lessons.count { it.id in user.completedLessons }

    // Picks, each with a plain-language reason.
    val goal = paths.adult.goals.firstOrNull { it.id == user.adultGoal }
    val band = paths.bandFor(user.grade)
    val picks: List<Pair<Lesson, String>> = buildList {
        val open = lessons.filter { it.id !in user.completedLessons && it.id != continueLesson?.id }
        if (user.path == "school" && band != null) {
            open.filter { band.id in it.gradeBands }.forEach { add(it to "grade") }
        }
        if (user.path == "adult" && goal != null) {
            open.filter { l -> l.themes.any { it in goal.themes } }
                .forEach { add(it to "goal:" + it.themes.first { t -> t in goal.themes }) }
        }
        open.filter { l -> l.themes.any { it in user.interests } }
            .forEach { add(it to "interest:" + it.themes.first { t -> t in user.interests }) }
    }.distinctBy { it.first.id }.take(3)

    // The unit holding the next lesson starts open; the others stay folded.
    val startUnit = units.firstOrNull { u -> u.lessons.any { it.id == continueLesson?.id } }?.id
    var openUnit by rememberSaveable(language.code) { mutableStateOf(startUnit) }

    // The goal ring fills smoothly, and reaching the goal gets one small celebration per day.
    val ring by androidx.compose.animation.core.animateFloatAsState(
        targetValue = (done.toFloat() / target).coerceIn(0f, 1f),
        animationSpec = androidx.compose.animation.core.tween(900),
        label = "goal",
    )
    val goalMet = done >= target
    val todayKey = java.time.LocalDate.now().toString()
    var cheeredOn by rememberSaveable { mutableStateOf("") }
    val cheerNow = goalMet && cheeredOn != todayKey && done > 0
    androidx.compose.runtime.LaunchedEffect(cheerNow) {
        if (cheerNow) { kotlinx.coroutines.delay(3000); cheeredOn = todayKey }
    }

    Box(Modifier.fillMaxSize()) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (pack.isSample) item { SampleBanner() }

        // The one card that matters most.
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        if (user.profileName.isNotBlank()) stringResource(R.string.hello_name, user.profileName)
                        else stringResource(R.string.welcome_learner),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    AssistChip(
                        onClick = onChangeLanguage,
                        label = { Text(languageLabel(language), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { ring },
                                modifier = Modifier.size(56.dp),
                                strokeWidth = 6.dp,
                            )
                            Text("${minOf(done, target)}/$target", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(if (user.goalPeriod == "week") R.string.goal_week_title else R.string.goal_today_title),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                stringResource(if (goalMet) R.string.goal_reached_cheer else R.string.goal_encourage),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    when {
                        continueLesson != null -> Button(onClick = { onOpenLesson(continueLesson.id) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                            Text(
                                stringResource(if (totalDone == 0) R.string.start_lesson else R.string.continue_lesson, continueLesson.title),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        lessons.isNotEmpty() -> Text(stringResource(R.string.all_lessons_done), style = MaterialTheme.typography.bodyLarge)
                        else -> Text(stringResource(R.string.no_lessons_yet), style = MaterialTheme.typography.bodyLarge)
                    }
                    if (user.savedEntries.isNotEmpty()) {
                        AssistChip(onClick = onOpenSaved, label = { Text(stringResource(R.string.saved_ready, user.savedEntries.size)) })
                    }
                }
            }
        }

        if (picks.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.picked_for_you)) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(picks, key = { "pick-" + it.first.id }) { (l, why) ->
                        val reason = when {
                            why == "grade" -> stringResource(R.string.why_grade, paths.gradeName(user.grade, lang))
                            why.startsWith("goal:") -> stringResource(R.string.why_goal, goal?.label?.pick(lang) ?: "", config.themeName(why.removePrefix("goal:"), lang))
                            else -> stringResource(R.string.why_interest, config.themeName(why.removePrefix("interest:"), lang))
                        }
                        OutlinedCard(onClick = { onOpenLesson(l.id) }, modifier = Modifier.width(220.dp)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(l.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(reason, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                l.estimatedMinutes?.let { Text(stringResource(R.string.minutes, it), style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }

        if (units.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(stringResource(R.string.your_course))
                    Text(
                        stringResource(R.string.lessons_done_of, totalDone, lessons.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // Keys include the position, so two units that happen to share an id can never crash the list.
            itemsIndexed(units, key = { i, u -> "unit-$i-" + u.id }) { _, u ->
                UnitCard(
                    unit = u,
                    user = user,
                    expanded = openUnit == u.id,
                    onToggle = { openUnit = if (openUnit == u.id) null else u.id },
                    onOpenLesson = onOpenLesson,
                )
            }
        }
    }
    if (cheerNow) com.nsp.linguaroots.ui.Celebration(play = true, enabled = user.celebrate)
    }
}
