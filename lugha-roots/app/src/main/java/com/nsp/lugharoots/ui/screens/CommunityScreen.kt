package com.nsp.lugharoots.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.nsp.lugharoots.ui.sendEmail
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nsp.lugharoots.R
import com.nsp.lugharoots.config.AppConfig
import com.nsp.lugharoots.config.pick
import com.nsp.lugharoots.data.UserState
import com.nsp.lugharoots.ui.SectionHeader
import com.nsp.lugharoots.ui.uiLang

@Composable
fun CommunityScreen(config: AppConfig, user: UserState, onFeedback: (String) -> Unit) {
    val lang = uiLang()
    val context = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                stringResource(if (config.features.communityPosts) R.string.community_intro_on else R.string.community_intro_off),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (config.contactEmail.isNotBlank()) {
            item {
                val subject = stringResource(R.string.email_subject_general, config.displayName)
                OutlinedCard(onClick = { sendEmail(context, config.contactEmail, subject, "") }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.contact_us), style = MaterialTheme.typography.titleSmall)
                        Text(config.contactEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.contact_us_help), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.send_feedback)) }
        items(config.feedbackCategories) { cat ->
            OutlinedCard(onClick = { onFeedback(cat.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(cat.label.pick(lang), style = MaterialTheme.typography.titleSmall)
                    val help = cat.help.pick(lang)
                    if (help.isNotBlank()) Text(help, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (user.feedback.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.my_submissions)) }
            items(user.feedback.reversed()) { f ->
                val label = config.feedbackCategories.firstOrNull { it.id == f.type }?.label?.pick(lang) ?: f.type
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.feedback_ref, f.refNo), style = MaterialTheme.typography.labelLarge)
                        Text(label, style = MaterialTheme.typography.titleSmall)
                        Text(f.message, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.status_saved_local), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
