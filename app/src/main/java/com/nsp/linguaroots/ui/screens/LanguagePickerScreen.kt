package com.nsp.linguaroots.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.nsp.linguaroots.R
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.config.Region
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.EmptyState
import com.nsp.linguaroots.ui.LanguageChooser

@Composable
fun LanguagePickerScreen(regions: List<Region>, pack: ContentPack, user: UserState, onSave: (String, String?) -> Unit) {
    val languages = pack.enabledLanguages()
    if (languages.isEmpty()) {
        EmptyState(stringResource(R.string.no_languages_title), stringResource(R.string.no_languages_yet))
        return
    }
    var code by rememberSaveable { mutableStateOf(user.languageCode ?: languages.first().code) }
    var variety by rememberSaveable { mutableStateOf(user.varietyId) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            LanguageChooser(
                regions = regions,
                languages = languages,
                selectedCode = code,
                selectedVariety = variety,
                onLanguage = { code = it; variety = null },
                onVariety = { variety = it },
            )
        }
        Button(onClick = { onSave(code, variety) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.save))
        }
    }
}
