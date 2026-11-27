package com.nsp.linguaroots.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import com.nsp.linguaroots.ui.Avatar
import com.nsp.linguaroots.ui.Dropdown
import com.nsp.linguaroots.ui.theme.col
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.nsp.linguaroots.ui.sendEmail
import java.io.File
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.BuildConfig
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.config.L10n
import com.nsp.linguaroots.config.pick
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.SectionHeader
import com.nsp.linguaroots.ui.languageLabel
import com.nsp.linguaroots.ui.uiLang

@Composable
fun ProfileScreen(
    config: AppConfig,
    user: UserState,
    photo: File,
    onEditProfile: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val lang = uiLang()
    val context = LocalContext.current
    val infoItems: List<Pair<Int, L10n>> = listOf(
        R.string.about to config.texts.about,
        R.string.privacy to config.texts.privacy,
        R.string.attribution to config.texts.attribution,
        R.string.guidelines to config.texts.guidelines,
    ).filter { it.second.isNotEmpty() }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (config.features.profile) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(user, config, photo, size = 64.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            user.profileName.ifBlank { stringResource(R.string.guest) },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(stringResource(R.string.profile_on_phone), style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = onEditProfile) {
                        Text(stringResource(if (user.profileName.isBlank()) R.string.create_profile else R.string.edit))
                    }
                }
            }
        }
        item {
            Text(
                stringResource(R.string.profile_progress, user.completedLessons.size, user.savedEntries.size),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        item {
            OutlinedCard(onClick = onOpenCommunity, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.community_feedback), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.community_feedback_help), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            OutlinedCard(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.settings_help), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(infoItems) { (title, body) -> InfoSection(stringResource(title), body.pick(lang)) }
        if (config.contactEmail.isNotBlank()) {
            item {
                val subject = stringResource(R.string.email_subject_general, config.displayName)
                TextButton(onClick = { sendEmail(context, config.contactEmail, subject, "") }) {
                    Text(stringResource(R.string.contact_line, config.contactEmail))
                }
            }
        }
        item {
            Text(
                stringResource(R.string.version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun InfoSection(title: String, body: String) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Column {
        TextButton(onClick = { open = !open }) { Text(if (open) "▾ $title" else "▸ $title") }
        if (open) Text(body, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 12.dp))
    }
}
