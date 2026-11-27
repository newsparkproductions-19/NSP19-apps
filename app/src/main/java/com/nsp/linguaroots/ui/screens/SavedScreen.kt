package com.nsp.linguaroots.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.EmptyState
import com.nsp.linguaroots.ui.EntryCard
import java.text.DateFormat
import java.util.Date

@Composable
fun SavedScreen(
    pack: ContentPack,
    user: UserState,
    notesEnabled: Boolean,
    onToggleSave: (String) -> Unit,
    onReview: () -> Unit,
    onExplore: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    var section by rememberSaveable { mutableStateOf("words") }
    Column(Modifier.fillMaxSize()) {
        if (notesEnabled) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                SectionTab(stringResource(R.string.words), section == "words", Modifier.weight(1f)) { section = "words" }
                SectionTab(stringResource(R.string.notes), section == "notes", Modifier.weight(1f)) { section = "notes" }
            }
        }
        if (section == "notes" && notesEnabled) NotesList(user, onOpenNote) else WordsList(pack, user, onToggleSave, onReview, onExplore)
    }
}

@Composable
private fun SectionTab(text: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.semantics { role = Role.Tab; selected = active }) {
        TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Text(text, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(
            thickness = if (active) 2.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun WordsList(pack: ContentPack, user: UserState, onToggleSave: (String) -> Unit, onReview: () -> Unit, onExplore: () -> Unit) {
    // Saved items whose content is no longer in the pack are skipped, not shown broken.
    val entries = user.savedEntries.mapNotNull { pack.entry(it) }
    if (entries.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.saved_empty_title),
            body = stringResource(R.string.saved_empty_body),
            actionLabel = stringResource(R.string.tab_explore),
            onAction = onExplore,
        )
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (entries.size >= 2) {
            item {
                Button(onClick = onReview, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.review_saved)) }
            }
        }
        items(entries, key = { it.id }) { e ->
            EntryCard(e, pack.isSample, saved = true, onToggleSave = { onToggleSave(e.id) }, onFeedback = null)
        }
    }
}

@Composable
private fun NotesList(user: UserState, onOpenNote: (String) -> Unit) {
    val fmt = DateFormat.getDateInstance(DateFormat.MEDIUM)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(onClick = { onOpenNote("new") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.new_note), modifier = Modifier.padding(start = 8.dp))
            }
        }
        if (user.notes.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.notes_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }
        items(user.notes, key = { it.id }) { n ->
            OutlinedCard(onClick = { onOpenNote(n.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        n.title.ifBlank { n.text.lineSequence().firstOrNull { it.isNotBlank() } ?: stringResource(R.string.untitled) },
                        style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (n.title.isNotBlank() && n.text.isNotBlank()) {
                        Text(n.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text(fmt.format(Date(n.updatedAt)), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp)) }
    }
}
