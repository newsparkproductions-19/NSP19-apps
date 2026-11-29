package com.nsp.linguaroots.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.content.ContentStatus
import com.nsp.linguaroots.content.Language
import com.nsp.linguaroots.config.Region
import com.nsp.linguaroots.config.pick
import com.nsp.linguaroots.content.Lesson
import com.nsp.linguaroots.content.SourceRef
import com.nsp.linguaroots.content.VocabEntry

/** Current interface language code, e.g. "en" or "sw". */
@Composable
fun uiLang(): String = LocalConfiguration.current.locales.get(0).language

@Composable
fun LoadingScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.padding(8.dp))
        Text(stringResource(R.string.loading))
    }
}

@Composable
fun EmptyState(title: String, body: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.padding(6.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.padding(10.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
fun SampleBanner() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.sample_banner),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Status is always shown as words plus an icon, never colour alone. */
@Composable
fun StatusBadge(status: ContentStatus, isSample: Boolean) {
    val verified = !isSample && (status == ContentStatus.REVIEWED || status == ContentStatus.VARIATION_NOTED)
    val label = when {
        isSample -> stringResource(R.string.status_sample)
        status == ContentStatus.REVIEWED -> stringResource(R.string.status_reviewed)
        status == ContentStatus.VARIATION_NOTED -> stringResource(R.string.status_variation)
        status == ContentStatus.IN_REVIEW -> stringResource(R.string.status_in_review)
        else -> stringResource(R.string.status_draft)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = if (verified) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (verified) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (verified) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (verified) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ChoiceRow(text: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Region label for a language, or "Other" when it has none. Regions come from config, in config order. */
fun regionIndex(lang: Language, regions: List<Region>): Int =
    regions.indexOfFirst { it.id == lang.region }.let { if (it < 0) regions.size else it }

@Composable
fun LanguageChooser(
    regions: List<Region>,
    languages: List<Language>,
    selectedCode: String?,
    selectedVariety: String?,
    onLanguage: (String) -> Unit,
    onVariety: (String?) -> Unit,
) {
    // Top level: every language without a group, plus one entry per group (e.g. "Luhya").
    val groups = languages.mapNotNull { it.group }.distinct()
    val top = (languages.filter { it.group == null }.map { "l:" + it.code } + groups.map { "g:" + it })
    val labels = top.associateWith { key ->
        if (key.startsWith("g:")) key.removePrefix("g:") else languages.firstOrNull { "l:" + it.code == key }?.let { languageLabel(it) } ?: key
    }
    val ui = uiLang()
    val other = stringResource(R.string.region_other)
    fun regionOfKey(key: String): Int {
        val member = if (key.startsWith("g:")) languages.firstOrNull { it.group == key.removePrefix("g:") }
        else languages.firstOrNull { "l:" + it.code == key }
        return member?.let { regionIndex(it, regions) } ?: regions.size
    }
    val sortedTop = top.sortedWith(compareBy<String>({ regionOfKey(it) }, { (labels[it] ?: it).lowercase() }))
    val current = languages.firstOrNull { it.code == selectedCode }
    val topSelected = current?.let { if (it.group != null) "g:" + it.group else "l:" + it.code }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.choose_by_region), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val onTop: (String) -> Unit = { key ->
            if (key.startsWith("g:")) {
                val first = languages.filter { it.group == key.removePrefix("g:") }.minByOrNull { dialectLabel(it) }
                if (first != null) onLanguage(first.code)
            } else {
                onLanguage(key.removePrefix("l:"))
            }
        }
        // One dropdown per African region, in the configured order. Regions without languages yet stay visible but disabled.
        regions.forEachIndexed { idx, region ->
            val inRegion = sortedTop.filter { regionOfKey(it) == idx }
            Dropdown(
                label = region.label.pick(ui),
                options = inRegion,
                selected = topSelected?.takeIf { it in inRegion },
                optionLabel = { labels[it] ?: it },
                onSelect = onTop,
            )
        }
        val others = sortedTop.filter { regionOfKey(it) >= regions.size }
        if (others.isNotEmpty()) {
            Dropdown(
                label = other,
                options = others,
                selected = topSelected?.takeIf { it in others },
                optionLabel = { labels[it] ?: it },
                onSelect = onTop,
            )
        }
        val group = current?.group
        if (group != null) {
            val dialects = languages.filter { it.group == group }.sortedBy { dialectLabel(it).lowercase() }
            Dropdown(
                label = stringResource(R.string.dialect),
                options = dialects,
                selected = current,
                optionLabel = { dialectLabel(it) },
                onSelect = { onLanguage(it.code) },
            )
        }
        if (current != null && current.varieties.isNotEmpty()) {
            val none = stringResource(R.string.variety_none)
            val options: List<String?> = listOf<String?>(null) + current.varieties.map { it.id }
            Dropdown(
                label = stringResource(R.string.variety_title),
                options = options,
                selected = selectedVariety?.takeIf { v -> current.varieties.any { it.id == v } },
                optionLabel = { id -> if (id == null) none else current.varieties.firstOrNull { it.id == id }?.name ?: id },
                onSelect = { onVariety(it) },
            )
        }
    }
}

/** "Bukusu (Lubukusu)" — the dialect on its own, for use under its group. */
fun dialectLabel(lang: Language): String =
    if (lang.nativeName.isNotBlank() && lang.nativeName != lang.englishName) "${lang.englishName} (${lang.nativeName})"
    else lang.englishName.ifBlank { lang.code }

/** "Kiswahili (Swahili)", or "Luhya – Bukusu (Lubukusu)" for a language in a group. */
fun languageLabel(lang: Language): String {
    val base = if (lang.group != null) dialectLabel(lang)
    else if (lang.nativeName.isNotBlank() && lang.nativeName != lang.englishName) "${lang.nativeName} (${lang.englishName})"
    else lang.englishName.ifBlank { lang.code }
    return if (lang.group != null) "${lang.group} – $base" else base
}

fun sourcesText(sources: List<SourceRef>): String =
    sources.filter { it.title.isNotBlank() }
        .joinToString("; ") { s -> if (s.locator.isNullOrBlank()) s.title else "${s.title}, ${s.locator}" }

@Composable
fun LessonRow(lesson: Lesson, done: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(lesson.title) },
        supportingContent = {
            val mins = lesson.estimatedMinutes
            if (mins != null) Text(stringResource(R.string.minutes, mins))
        },
        trailingContent = {
            if (done) Icon(
                Icons.Filled.CheckCircle,
                contentDescription = stringResource(R.string.completed),
                tint = MaterialTheme.colorScheme.secondary,
            )
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
fun EntryCard(
    entry: VocabEntry,
    isSample: Boolean,
    saved: Boolean,
    onToggleSave: () -> Unit,
    onFeedback: (() -> Unit)?,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.term, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onToggleSave) {
                    Icon(
                        if (saved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(if (saved) R.string.unsave_word else R.string.save_word),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            entry.transliteration?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(R.string.transliteration, it), style = MaterialTheme.typography.bodySmall)
            }
            entry.partOfSpeech?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            entry.meanings.filter { it.isNotBlank() }.forEachIndexed { i, m ->
                Text(if (entry.meanings.size > 1) "${i + 1}. $m" else m, style = MaterialTheme.typography.bodyLarge)
            }
            entry.example?.takeIf { it.isNotBlank() }?.let { ex ->
                Text(stringResource(R.string.example, ex), style = MaterialTheme.typography.bodyMedium)
                entry.exampleTranslation?.takeIf { it.isNotBlank() }?.let {
                    Text(stringResource(R.string.translation, it), style = MaterialTheme.typography.bodyMedium)
                }
            }
            entry.usageNote?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(R.string.usage_note, it), style = MaterialTheme.typography.bodyMedium)
            }
            if (entry.variants.isNotEmpty()) {
                Text(stringResource(R.string.variants, entry.variants.joinToString(", ")), style = MaterialTheme.typography.bodyMedium)
            }
            entry.uncertaintyNote?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(R.string.uncertainty_note, it), style = MaterialTheme.typography.bodyMedium)
            }
            StatusBadge(entry.status, isSample)
            val src = sourcesText(entry.sources)
            if (src.isNotBlank()) {
                Text(stringResource(R.string.source_line, src), style = MaterialTheme.typography.bodySmall)
            }
            if (onFeedback != null) {
                TextButton(onClick = onFeedback) { Text(stringResource(R.string.ask_or_correct)) }
            }
        }
    }
}
