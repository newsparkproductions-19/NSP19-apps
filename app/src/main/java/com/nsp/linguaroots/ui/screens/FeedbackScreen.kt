package com.nsp.linguaroots.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.OutlinedButton
import com.nsp.linguaroots.ui.sendEmail
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.config.pick
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.languageLabel
import com.nsp.linguaroots.ui.Dropdown
import com.nsp.linguaroots.ui.uiLang

private const val MAX_MESSAGE = 2000

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackScreen(
    config: AppConfig,
    pack: ContentPack,
    user: UserState,
    initialType: String?,
    relatedId: String?,
    onSubmit: (type: String, related: String?, message: String, rating: Int?, contact: String?, onSaved: (String) -> Unit) -> Unit,
    onDone: () -> Unit,
) {
    val lang = uiLang()
    val context = LocalContext.current
    val categories = config.feedbackCategories
    val defaultType = when {
        initialType != null && categories.any { it.id == initialType } -> initialType
        relatedId != null && categories.any { it.id == "question" } -> "question"
        else -> categories.first().id
    }
    // rememberSaveable keeps the draft if the screen rotates or Android restores the app.
    var type by rememberSaveable { mutableStateOf(defaultType) }
    var message by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var rating by rememberSaveable { mutableIntStateOf(0) }
    var showError by rememberSaveable { mutableStateOf(false) }
    var savedRef by rememberSaveable { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val ref = savedRef
    if (ref != null) {
        Column(
            Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.secondary)
            Text(stringResource(R.string.feedback_saved_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.feedback_ref, ref), style = MaterialTheme.typography.titleMedium)
            val canEmail = config.features.emailFeedback && config.contactEmail.isNotBlank()
            if (canEmail) {
                val cat = categories.firstOrNull { it.id == type } ?: categories.first()
                val about = pack.entry(relatedId)?.term ?: pack.lesson(relatedId)?.title
                val langName = pack.language(user.languageCode)?.let { languageLabel(it) }
                val subject = stringResource(R.string.email_subject_feedback, config.displayName, cat.label.pick("en"), ref)
                val body = buildString {
                    append("Type: ").append(cat.label.pick("en")).append('\n')
                    if (langName != null) append("Language: ").append(langName).append('\n')
                    if (about != null) append("About: ").append(about).append(" (").append(relatedId).append(")\n")
                    if (rating > 0 && cat.allowsRating) append("Rating: ").append(rating).append("/5\n")
                    append("Reference: ").append(ref).append("\n\n").append(message.trim())
                }
                Text(stringResource(R.string.feedback_email_offer), style = MaterialTheme.typography.bodyLarge)
                Button(onClick = { sendEmail(context, config.contactEmail, subject, body) }) {
                    Text(stringResource(R.string.send_by_email))
                }
                Text(stringResource(R.string.email_privacy_note), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onDone) { Text(stringResource(R.string.done)) }
            } else {
                Text(stringResource(R.string.feedback_not_sent_note), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.feedback_visibility), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onDone) { Text(stringResource(R.string.done)) }
            }
        }
        return
    }

    val category = categories.firstOrNull { it.id == type } ?: categories.first()
    val relatedTitle = pack.entry(relatedId)?.term ?: pack.lesson(relatedId)?.title
    val language = pack.language(user.languageCode)

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Dropdown(
            label = stringResource(R.string.feedback_type),
            options = categories.map { it.id },
            selected = type,
            optionLabel = { id -> categories.firstOrNull { it.id == id }?.label?.pick(lang) ?: id },
            onSelect = { type = it },
        )
        val help = category.help.pick(lang)
        if (help.isNotBlank()) Text(help, style = MaterialTheme.typography.bodySmall)
        if (language != null) {
            Text(stringResource(R.string.feedback_language, languageLabel(language)), style = MaterialTheme.typography.bodyMedium)
        }
        if (relatedTitle != null) {
            Text(stringResource(R.string.feedback_about, relatedTitle), style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedTextField(
            value = message,
            onValueChange = { if (it.length <= MAX_MESSAGE) message = it; showError = false },
            label = { Text(stringResource(R.string.feedback_message)) },
            isError = showError,
            supportingText = {
                Text(
                    if (showError) stringResource(R.string.feedback_error_empty)
                    else stringResource(R.string.char_count, message.length, MAX_MESSAGE)
                )
            },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        if (category.allowsRating) {
            Text(stringResource(R.string.feedback_rating), style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                (1..5).forEach { n ->
                    IconButton(onClick = { rating = if (rating == n) 0 else n }) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = stringResource(R.string.rate_n, n),
                            tint = if (n <= rating) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        )
                    }
                }
                Text(
                    if (rating == 0) stringResource(R.string.no_rating) else stringResource(R.string.rating_value, rating),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        OutlinedTextField(
            value = contact,
            onValueChange = { if (it.length <= 200) contact = it },
            label = { Text(stringResource(R.string.feedback_contact)) },
            supportingText = { Text(stringResource(R.string.feedback_contact_help)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.feedback_privacy_note), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.feedback_visibility), style = MaterialTheme.typography.bodyMedium)
        Button(
            enabled = !submitting,
            onClick = {
                if (message.trim().length < 3) {
                    showError = true
                } else {
                    submitting = true
                    onSubmit(type, relatedId, message, rating.takeIf { it > 0 && category.allowsRating }, contact) { r ->
                        savedRef = r
                        submitting = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.submit))
        }
    }
}
