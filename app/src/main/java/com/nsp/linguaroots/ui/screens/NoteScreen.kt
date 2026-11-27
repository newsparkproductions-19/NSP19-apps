package com.nsp.linguaroots.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.data.Note
import kotlinx.coroutines.delay
import java.util.UUID

/** A plain note. Saves itself while you type and when you leave; an empty note is not kept. */
@Composable
fun NoteScreen(
    existing: Note?,
    onSave: (Note) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit,
) {
    val id = rememberSaveable { existing?.id ?: UUID.randomUUID().toString() }
    var title by rememberSaveable { mutableStateOf(existing?.title ?: "") }
    var text by rememberSaveable { mutableStateOf(existing?.text ?: "") }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var deleted by rememberSaveable { mutableStateOf(false) }

    val latestSave by rememberUpdatedState(onSave)
    // Autosave shortly after typing stops.
    LaunchedEffect(title, text) {
        if (deleted) return@LaunchedEffect
        delay(600)
        if (title.isNotBlank() || text.isNotBlank() || existing != null) latestSave(Note(id, title, text))
    }
    // And once more when the screen closes, using the latest text (not the text when the screen opened).
    val latestTitle by rememberUpdatedState(title)
    val latestText by rememberUpdatedState(text)
    val wasDeleted by rememberUpdatedState(deleted)
    DisposableEffect(Unit) {
        onDispose { if (!wasDeleted) latestSave(Note(id, latestTitle, latestText)) }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 120) title = it },
            label = { Text(stringResource(R.string.note_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = text,
            onValueChange = { if (it.length <= 5000) text = it },
            label = { Text(stringResource(R.string.note_text)) },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        Row(Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.note_autosave),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(top = 12.dp),
            )
            if (existing != null || title.isNotBlank() || text.isNotBlank()) {
                TextButton(onClick = { confirmDelete = true }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Spacer(Modifier.padding(4.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_note_q)) },
            text = { Text(stringResource(R.string.delete_note_body)) },
            confirmButton = {
                TextButton(onClick = {
                    deleted = true
                    confirmDelete = false
                    onDelete(id)
                    onClose()
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
