package com.nsp.linguaroots.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.content.VocabEntry
import com.nsp.linguaroots.ui.EmptyState
import com.nsp.linguaroots.ui.Dropdown
import com.nsp.linguaroots.ui.SampleBanner
import com.nsp.linguaroots.ui.flashColor
import androidx.compose.material3.LocalContentColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeScreen(
    entries: List<VocabEntry>,
    isSample: Boolean,
    flash: Boolean = true,
    sentences: Boolean = true,
    celebrate: Boolean = true,
    /** Called each time a round is finished; a lesson uses it to mark itself complete. */
    onFinished: () -> Unit = {},
) {
    val usable = remember(entries) { entries.filter { it.term.isNotBlank() && it.meanings.isNotEmpty() } }
    if (usable.size < 2) {
        EmptyState(stringResource(R.string.practice_need_more_title), stringResource(R.string.practice_need_more_body))
        return
    }
    val buildable = remember(usable) { if (sentences) usable.filter { sentenceWords(it.term).size in 3..12 } else emptyList() }
    val modes = if (buildable.isNotEmpty()) listOf(0, 1, 2) else listOf(0, 1)
    var mode by rememberSaveable { mutableIntStateOf(if (buildable.size * 2 >= usable.size) 2 else 0) }
    val shownMode = if (mode in modes) mode else 0
    var party by rememberSaveable { mutableIntStateOf(0) }
    val finished: () -> Unit = { party++; onFinished() }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isSample) SampleBanner()
        val modeNames = listOf(stringResource(R.string.mode_choose), stringResource(R.string.mode_match), stringResource(R.string.mode_build))
        Dropdown(
            label = stringResource(R.string.practice_type),
            options = modes,
            selected = shownMode,
            optionLabel = { modeNames.getOrElse(it) { "" } },
            onSelect = { mode = it },
        )
        when (shownMode) {
            1 -> MatchPairs(usable, flash, finished)
            2 -> BuildSentence(buildable, flash, finished)
            else -> ChooseMeaning(usable, flash, finished)
        }
    }
    // A burst of confetti each time a round ends (skipped if the learner turned celebrations off).
    if (party > 0) androidx.compose.runtime.key(party) { com.nsp.linguaroots.ui.Celebration(play = true, enabled = celebrate) }
    }
}

/** Runs [onFinished] once per finished round, and shows a cheerful line. */
@Composable
private fun RoundDone(round: Int, onFinished: () -> Unit) {
    val latest by androidx.compose.runtime.rememberUpdatedState(onFinished)
    androidx.compose.runtime.LaunchedEffect(round) { latest() }
    Text(stringResource(R.string.round_cheer), style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.secondary)
}

@Composable
private fun ChooseMeaning(entries: List<VocabEntry>, flash: Boolean, onFinished: () -> Unit) {
    var round by rememberSaveable { mutableIntStateOf(0) }
    val order: List<String> = rememberSaveable(round) { ArrayList(entries.shuffled().map { it.id }) }
    var index by rememberSaveable(round) { mutableIntStateOf(0) }
    var firstTry by rememberSaveable(round) { mutableIntStateOf(0) }
    var picked by rememberSaveable(round, index) { mutableStateOf<String?>(null) }
    var missed by rememberSaveable(round, index) { mutableStateOf(false) }

    if (index >= order.size) {
        RoundDone(round, onFinished)
        Text(stringResource(R.string.practice_result, firstTry, order.size), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.practice_not_test), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { round++ }) { Text(stringResource(R.string.practice_again)) }
        return
    }
    val entry = entries.firstOrNull { it.id == order[index] } ?: entries.first()
    val correct = entry.meanings.first()
    val options: List<String> = rememberSaveable(round, index) {
        val others = entries.filter { it.id != entry.id }.map { it.meanings.first() }
            .filter { it != correct }.distinct().shuffled().take(3)
        ArrayList((others + correct).shuffled())
    }
    val answeredRight = picked == correct

    Text(stringResource(R.string.question_n, index + 1, order.size), style = MaterialTheme.typography.labelLarge)
    Text(stringResource(R.string.what_does_mean), style = MaterialTheme.typography.bodyLarge)
    Text(entry.term, style = MaterialTheme.typography.headlineSmall)
    options.forEach { opt ->
        val mark = when {
            picked == opt && opt == correct -> "✓ "
            picked == opt -> "✗ "
            else -> ""
        }
        val bg = flashColor(picked == opt && opt == correct, flash)
        val ink = LocalContentColor.current
        OutlinedButton(
            onClick = {
                picked = opt
                if (opt != correct) missed = true
            },
            enabled = !answeredRight,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = bg, disabledContainerColor = bg,
                disabledContentColor = if (picked == opt) ink else ink.copy(alpha = 0.38f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(mark + opt) }
    }
    val p = picked
    if (p != null) {
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (answeredRight) {
                Text(stringResource(R.string.correct), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary)
                Text(stringResource(R.string.explain_meaning, entry.term, correct))
                Button(onClick = {
                    if (!missed) firstTry++
                    index++
                }) { Text(stringResource(R.string.next)) }
            } else {
                Text(stringResource(R.string.not_quite), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error)
                Text(stringResource(R.string.try_again_hint))
            }
        }
    }
}

@Composable
private fun MatchPairs(entries: List<VocabEntry>, flash: Boolean, onFinished: () -> Unit) {
    var round by rememberSaveable { mutableIntStateOf(0) }
    val ids: List<String> = rememberSaveable(round) { ArrayList(entries.shuffled().take(5).map { it.id }) }
    val rightOrder: List<String> = rememberSaveable(round) { ArrayList(ids.shuffled()) }
    var selected by rememberSaveable(round) { mutableStateOf<String?>(null) }
    var matched by rememberSaveable(round) { mutableStateOf(listOf<String>()) }
    var feedback by rememberSaveable(round) { mutableIntStateOf(0) }
    val byId = entries.associateBy { it.id }

    Text(stringResource(R.string.match_help), style = MaterialTheme.typography.bodyLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ids.forEach { id ->
                val e = byId[id] ?: return@forEach
                val isMatched = id in matched
                if (selected == id) {
                    Button(onClick = { selected = null }, modifier = Modifier.fillMaxWidth()) { Text(e.term) }
                } else {
                    val bg = flashColor(isMatched, flash)
                    val ink = LocalContentColor.current
                    OutlinedButton(
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = bg, disabledContainerColor = bg, disabledContentColor = ink),
                        onClick = { selected = id; feedback = 0 },
                        enabled = !isMatched,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (isMatched) "✓ ${e.term}" else e.term) }
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rightOrder.forEach { id ->
                val e = byId[id] ?: return@forEach
                val isMatched = id in matched
                val bg = flashColor(isMatched, flash)
                val ink = LocalContentColor.current
                OutlinedButton(
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = bg, disabledContainerColor = bg, disabledContentColor = ink),
                    onClick = {
                        val s = selected
                        when {
                            s == null -> feedback = R.string.pick_term_first
                            s == id -> {
                                matched = matched + id
                                selected = null
                                feedback = R.string.matched
                            }
                            else -> feedback = R.string.not_a_match
                        }
                    },
                    enabled = !isMatched,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (isMatched) "✓ ${e.meanings.first()}" else e.meanings.first()) }
            }
        }
    }
    if (feedback != 0) {
        Text(
            stringResource(feedback),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    if (matched.size == ids.size) {
        RoundDone(round, onFinished)
        Text(stringResource(R.string.all_matched), style = MaterialTheme.typography.titleMedium)
        Button(onClick = { round++ }) { Text(stringResource(R.string.practice_again)) }
    }
}

/** Words of a sentence, split on spaces; punctuation stays attached to its word. */
fun sentenceWords(term: String): List<String> = term.trim().split(Regex("\\s+")).filter { it.isNotBlank() }

/** Put the words of a sentence from the source back in order. Only real sentences are used; nothing is made up. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildSentence(entries: List<VocabEntry>, flash: Boolean, onFinished: () -> Unit) {
    if (entries.isEmpty()) return
    var round by rememberSaveable { mutableIntStateOf(0) }
    val order: List<String> = rememberSaveable(round) { ArrayList(entries.shuffled().map { it.id }) }
    var index by rememberSaveable(round) { mutableIntStateOf(0) }
    var firstTry by rememberSaveable(round) { mutableIntStateOf(0) }
    var missed by rememberSaveable(round, index) { mutableStateOf(false) }

    if (index >= order.size) {
        RoundDone(round, onFinished)
        Text(stringResource(R.string.practice_result, firstTry, order.size), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.practice_not_test), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { round++ }) { Text(stringResource(R.string.practice_again)) }
        return
    }
    val entry = entries.firstOrNull { it.id == order[index] } ?: entries.first()
    val words = remember(entry.id) { sentenceWords(entry.term) }
    val shuffled: List<Int> = rememberSaveable(round, index) {
        var s = words.indices.shuffled()
        var tries = 0
        while (words.size > 1 && s.map { words[it] } == words && tries < 5) { s = words.indices.shuffled(); tries++ }
        ArrayList(s)
    }
    var chosen by rememberSaveable(round, index) { mutableStateOf(listOf<Int>()) }
    val complete = chosen.size == words.size
    val right = complete && chosen.map { words[it] } == words

    Text(stringResource(R.string.question_n, index + 1, order.size), style = MaterialTheme.typography.labelLarge)
    Text(stringResource(R.string.build_help), style = MaterialTheme.typography.bodyLarge)
    Text(entry.meanings.first(), style = MaterialTheme.typography.titleMedium)

    // The sentence so far. Tap a word to take it back.
    val bg = flashColor(right, flash)
    androidx.compose.material3.OutlinedCard(
        colors = androidx.compose.material3.CardDefaults.outlinedCardColors(containerColor = bg),
        modifier = Modifier.fillMaxWidth(),
    ) {
        FlowRow(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (chosen.isEmpty()) {
                Text(stringResource(R.string.build_empty), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            chosen.forEach { k ->
                FilterChip(
                    selected = true,
                    onClick = { if (!right) chosen = chosen - k },
                    label = { Text(words.getOrElse(k) { "" }) },
                )
            }
        }
    }
    // Words still to place.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        shuffled.filter { it !in chosen }.forEach { k ->
            FilterChip(
                selected = false,
                onClick = { chosen = chosen + k },
                label = { Text(words.getOrElse(k) { "" }) },
            )
        }
    }
    if (complete) {
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (right) {
                Text(stringResource(R.string.correct), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary)
                Button(onClick = {
                    if (!missed) firstTry++
                    index++
                }) { Text(stringResource(R.string.next)) }
            } else {
                Text(stringResource(R.string.not_quite), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error)
                Text(stringResource(R.string.build_try_again))
                OutlinedButton(onClick = { missed = true; chosen = listOf() }) { Text(stringResource(R.string.build_reset)) }
            }
        }
    }
}
