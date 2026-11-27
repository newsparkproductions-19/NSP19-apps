package com.nsp.linguaroots.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Switch
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import com.nsp.linguaroots.data.UiLocale
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.Dropdown
import com.nsp.linguaroots.ui.MultiDropdown
import com.nsp.linguaroots.ui.languageLabel
import com.nsp.linguaroots.ui.uiLang

/** Every customisation in one place, reached from the gear icon in the header. */
@Composable
fun SettingsScreen(
    config: AppConfig,
    pack: ContentPack,
    user: UserState,
    onChangeLanguage: () -> Unit,
    onPath: (path: String, grade: Int, goal: String) -> Unit,
    onGoal: (String, Int) -> Unit,
    onInterests: (Set<String>) -> Unit,
    onThemeMode: (String) -> Unit,
    onOpenColours: () -> Unit,
    onEditProfile: () -> Unit,
    onShowIntro: () -> Unit,
    onCelebrate: (Boolean) -> Unit,
) {
    val lang = uiLang()
    val context = LocalContext.current
    val language = pack.language(user.languageCode)

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SettingsGroup(stringResource(R.string.settings_language)) {
                Text(language?.let { languageLabel(it) } ?: stringResource(R.string.none_chosen), style = MaterialTheme.typography.bodyLarge)
                val v = language?.varieties?.firstOrNull { it.id == user.varietyId }
                if (v != null) Text(stringResource(R.string.variety_line, v.name), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onChangeLanguage, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.change)) }
            }
        }
        item {
            SettingsGroup(stringResource(R.string.settings_path)) {
                PathPicker(
                    config = config,
                    path = user.path,
                    grade = user.grade,
                    adultGoal = user.adultGoal,
                    onPath = { onPath(it, user.grade, user.adultGoal) },
                    onGrade = { onPath(user.path, it, user.adultGoal) },
                    onGoal = { onPath(user.path, user.grade, it) },
                )
            }
        }
        item {
            SettingsGroup(stringResource(R.string.study)) {
                GoalPicker(config, user.goalPeriod, user.dailyGoal, onChange = onGoal)
                MultiDropdown(
                    label = stringResource(R.string.interests),
                    options = config.themes.map { it.id },
                    selected = user.interests,
                    optionLabel = { config.themeName(it, lang) },
                    onChange = onInterests,
                )
            }
        }
        item {
            SettingsGroup(stringResource(R.string.appearance)) {
                val modes = listOf("system", "light", "dark")
                val modeNames = mapOf(
                    "system" to stringResource(R.string.theme_system),
                    "light" to stringResource(R.string.theme_light),
                    "dark" to stringResource(R.string.theme_dark),
                )
                Dropdown(
                    label = stringResource(R.string.theme_mode),
                    options = modes,
                    selected = user.themeMode,
                    optionLabel = { modeNames[it] ?: it },
                    onSelect = onThemeMode,
                )
                if (config.features.userColours) {
                    OutlinedButton(onClick = onOpenColours, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.customise_colours))
                    }
                }
                if (config.features.profile) {
                    OutlinedButton(onClick = onEditProfile, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.settings_profile))
                    }
                }
            }
        }
        item {
            SettingsGroup(stringResource(R.string.ui_language)) {
                val current = remember { UiLocale.get(context) }
                val system = stringResource(R.string.ui_language_system)
                Dropdown(
                    label = stringResource(R.string.ui_language),
                    options = UiLocale.SUPPORTED,
                    selected = current,
                    optionLabel = { tag -> if (tag.isBlank()) system else UiLocale.NAMES[tag] ?: tag },
                    onSelect = { tag ->
                        if (tag != current) {
                            UiLocale.set(context, tag)
                            // Redraw the screens in the new language.
                            (context as? Activity)?.recreate()
                        }
                    },
                )
                Text(stringResource(R.string.ui_language_note), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            SettingsGroup(stringResource(R.string.celebrations)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.celebrations_help), style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f))
                    Switch(checked = user.celebrate, onCheckedChange = onCelebrate)
                }
            }
        }
        item { TextButton(onClick = onShowIntro) { Text(stringResource(R.string.show_intro)) } }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
