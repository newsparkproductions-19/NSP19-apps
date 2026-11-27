package com.nsp.linguaroots.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.config.pick
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.data.OnboardingChoices
import com.nsp.linguaroots.ui.LanguageChooser
import com.nsp.linguaroots.ui.SampleBanner
import com.nsp.linguaroots.ui.uiLang

private const val LAST_STEP = 5

/**
 * Short, skippable introduction, in this order:
 * welcome → language and variety → learning path (school grade, adult goal or explore) → level → interests → study goal.
 */
@Composable
fun OnboardingScreen(
    config: AppConfig,
    pack: ContentPack,
    onFinish: (OnboardingChoices) -> Unit,
) {
    val lang = uiLang()
    val languages = pack.enabledLanguages()
    val paths = config.learningPaths
    val pathIds = paths.enabledIds()
    var step by rememberSaveable { mutableIntStateOf(0) }
    var langCode by rememberSaveable { mutableStateOf(languages.firstOrNull()?.code) }
    var variety by rememberSaveable { mutableStateOf<String?>(null) }
    var path by rememberSaveable { mutableStateOf(pathIds.last()) }
    var grade by rememberSaveable { mutableIntStateOf(paths.school.grades.first()) }
    var adultGoal by rememberSaveable { mutableStateOf(paths.adult.goals.firstOrNull()?.id ?: "") }
    var level by rememberSaveable { mutableIntStateOf(0) }
    var interests by rememberSaveable { mutableStateOf(listOf<String>()) }
    var period by rememberSaveable { mutableStateOf("day") }
    var amount by rememberSaveable { mutableIntStateOf(config.dailyGoalOptions.first()) }

    val finish = {
        onFinish(OnboardingChoices(langCode, variety, path, grade, adultGoal, level, interests.toSet(), period, amount))
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.step_of, step + 1, LAST_STEP + 1),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = finish) { Text(stringResource(R.string.skip)) }
        }
        LinearProgressIndicator(progress = { (step + 1f) / (LAST_STEP + 1f) }, modifier = Modifier.fillMaxWidth())
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (step) {
                0 -> {
                    Text(config.displayName, style = MaterialTheme.typography.headlineMedium)
                    Text(config.shortDescription.pick(lang), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.onboarding_welcome_body), style = MaterialTheme.typography.bodyLarge)
                    if (pack.isSample) SampleBanner()
                }
                1 -> {
                    Text(stringResource(R.string.onboarding_language_title), style = MaterialTheme.typography.titleLarge)
                    if (languages.isEmpty()) {
                        Text(stringResource(R.string.no_languages_yet), style = MaterialTheme.typography.bodyLarge)
                    } else {
                        LanguageChooser(
                            regions = config.regions,
                            languages = languages,
                            selectedCode = langCode,
                            selectedVariety = variety,
                            onLanguage = { langCode = it; variety = null },
                            onVariety = { variety = it },
                        )
                    }
                }
                2 -> {
                    Text(stringResource(R.string.onboarding_path_title), style = MaterialTheme.typography.titleLarge)
                    PathPicker(config, path, grade, adultGoal, onPath = { path = it }, onGrade = { grade = it }, onGoal = { adultGoal = it })
                }
                3 -> {
                    Text(stringResource(R.string.onboarding_level_title), style = MaterialTheme.typography.titleLarge)
                    com.nsp.linguaroots.ui.Dropdown(
                        label = stringResource(R.string.your_level),
                        options = config.levels.indices.toList(),
                        selected = level,
                        optionLabel = { i -> config.levels.getOrNull(i)?.pick(lang) ?: "" },
                        onSelect = { level = it },
                    )
                    Text(stringResource(R.string.level_note), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                4 -> {
                    Text(stringResource(R.string.onboarding_interests_title), style = MaterialTheme.typography.titleLarge)
                    com.nsp.linguaroots.ui.MultiDropdown(
                        label = stringResource(R.string.interests),
                        options = config.themes.map { it.id },
                        selected = interests.toSet(),
                        optionLabel = { config.themeName(it, lang) },
                        onChange = { interests = it.toList() },
                    )
                    Text(stringResource(R.string.interests_help), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {
                    Text(stringResource(R.string.onboarding_daily_title), style = MaterialTheme.typography.titleLarge)
                    GoalPicker(config, period, amount, onChange = { p, a -> period = p; amount = a })
                    Text(stringResource(R.string.onboarding_daily_help), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) {
                OutlinedButton(onClick = { step-- }) { Text(stringResource(R.string.back)) }
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = { if (step < LAST_STEP) step++ else finish() }) {
                Text(stringResource(if (step < LAST_STEP) R.string.next else R.string.start_learning))
            }
        }
    }
}

/** Path, then grade (school) or goal (adult). Shared by onboarding and the Learn screen. */
@Composable
fun PathPicker(
    config: AppConfig,
    path: String,
    grade: Int,
    adultGoal: String,
    onPath: (String) -> Unit,
    onGrade: (Int) -> Unit,
    onGoal: (String) -> Unit,
    showNotes: Boolean = true,
) {
    val lang = uiLang()
    val paths = config.learningPaths
    val ids = paths.enabledIds()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        com.nsp.linguaroots.ui.Dropdown(
            label = stringResource(R.string.learning_path),
            options = ids,
            selected = path.takeIf { it in ids } ?: ids.last(),
            optionLabel = { paths.label(it, lang) },
            onSelect = onPath,
        )
        when (path) {
            "school" -> {
                com.nsp.linguaroots.ui.Dropdown(
                    label = stringResource(R.string.grade),
                    options = paths.school.grades,
                    selected = grade,
                    optionLabel = { paths.gradeName(it, lang) },
                    onSelect = onGrade,
                )
                if (showNotes) {
                    paths.bandFor(grade)?.note?.pick(lang)?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!paths.school.curriculumVerified) {
                        Text(paths.school.unverifiedNotice.pick(lang), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            "adult" -> {
                val goals = paths.adult.goals
                com.nsp.linguaroots.ui.Dropdown(
                    label = stringResource(R.string.your_goal),
                    options = goals.map { it.id },
                    selected = adultGoal,
                    optionLabel = { id -> goals.firstOrNull { it.id == id }?.label?.pick(lang) ?: id },
                    onSelect = onGoal,
                )
            }
        }
    }
}

/** Daily or weekly study goal. */
@Composable
fun GoalPicker(config: AppConfig, period: String, amount: Int, onChange: (String, Int) -> Unit) {
    val options = if (period == "week") config.weeklyGoalOptions else config.dailyGoalOptions
    val perDay = config.dailyGoalOptions.associateWith { stringResource(R.string.lessons_per_day, it) }
    val perWeek = config.weeklyGoalOptions.associateWith { stringResource(R.string.lessons_per_week, it) }
    val day = stringResource(R.string.goal_daily)
    val week = stringResource(R.string.goal_weekly)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        com.nsp.linguaroots.ui.Dropdown(
            label = stringResource(R.string.goal_period),
            options = listOf("day", "week"),
            selected = period,
            optionLabel = { if (it == "week") week else day },
            onSelect = { p ->
                val list = if (p == "week") config.weeklyGoalOptions else config.dailyGoalOptions
                onChange(p, if (amount in list) amount else list.first())
            },
        )
        com.nsp.linguaroots.ui.Dropdown(
            label = stringResource(R.string.goal_amount),
            options = options,
            selected = amount.takeIf { it in options } ?: options.first(),
            optionLabel = { (if (period == "week") perWeek[it] else perDay[it]) ?: it.toString() },
            onSelect = { onChange(period, it) },
        )
    }
}
