package com.nsp.linguaroots.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.data.UserState
import com.nsp.linguaroots.ui.Avatar
import com.nsp.linguaroots.ui.Dropdown
import com.nsp.linguaroots.ui.theme.col
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    config: AppConfig,
    user: UserState,
    photo: File,
    onSave: (name: String, type: String, emoji: String, color: Int, argb: Int, text: String) -> Unit,
    onPhoto: (Uri, (Boolean) -> Unit) -> Unit,
    onRemovePhoto: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(user.profileName) }
    var type by rememberSaveable { mutableStateOf(user.avatarType) }
    var emoji by rememberSaveable { mutableStateOf(user.avatarEmoji.ifBlank { config.avatarEmojis.first() }) }
    var color by rememberSaveable { mutableIntStateOf(user.avatarColor.coerceIn(0, (config.avatarColors.size - 1).coerceAtLeast(0))) }
    var photoError by rememberSaveable { mutableStateOf(false) }
    var argb by rememberSaveable { mutableIntStateOf(user.avatarArgb) }
    var text by rememberSaveable { mutableStateOf(user.avatarText) }
    var typedEmoji by rememberSaveable { mutableStateOf("") }

    // Android's photo picker: no storage permission needed. Older phones fall back to the file chooser.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhoto(uri) { ok -> photoError = !ok; if (ok) type = "photo" }
    }
    val preview = user.copy(profileName = name, avatarType = type, avatarEmoji = emoji, avatarColor = color, avatarArgb = argb, avatarText = text)

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Avatar(preview, config, photo, size = 96.dp)
        }
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 40) name = it },
            label = { Text(stringResource(R.string.your_name)) },
            supportingText = { Text(stringResource(R.string.your_name_help)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        val styleNames = mapOf(
            "initials" to stringResource(R.string.avatar_initials),
            "emoji" to stringResource(R.string.avatar_emoji),
            "photo" to stringResource(R.string.avatar_photo),
        )
        Dropdown(
            label = stringResource(R.string.avatar_style),
            options = listOf("photo", "emoji", "initials"),
            selected = type,
            optionLabel = { styleNames[it] ?: it },
            onSelect = { type = it },
        )
        when (type) {
            "emoji" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Dropdown(
                    label = stringResource(R.string.avatar_emoji),
                    options = config.avatarEmojis,
                    selected = emoji.takeIf { it in config.avatarEmojis },
                    optionLabel = { it },
                    onSelect = { emoji = it; typedEmoji = "" },
                )
                // Or any emoji from the keyboard: only the first character (one emoji) is kept.
                OutlinedTextField(
                    value = typedEmoji,
                    onValueChange = { v ->
                        val first = firstCharacter(v)
                        typedEmoji = first
                        if (first.isNotBlank()) emoji = first
                    },
                    label = { Text(stringResource(R.string.avatar_type_emoji)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            "initials" -> OutlinedTextField(
                value = text,
                onValueChange = { v -> text = v.filter { !it.isWhitespace() }.take(3) },
                label = { Text(stringResource(R.string.avatar_type_initials)) },
                supportingText = { Text(stringResource(R.string.avatar_type_initials_help)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            "photo" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text(stringResource(if (photo.exists()) R.string.change_photo else R.string.choose_photo)) }
                    if (photo.exists()) {
                        TextButton(onClick = { onRemovePhoto(); type = "initials" }) { Text(stringResource(R.string.remove_photo)) }
                    }
                }
                Text(stringResource(R.string.photo_private_note), style = MaterialTheme.typography.bodySmall)
                if (photoError) Text(stringResource(R.string.photo_error), color = MaterialTheme.colorScheme.error)
            }
        }
        if (type != "photo") {
            val colourNames = config.avatarColors.indices.associateWith { stringResource(R.string.colour_n, it + 1) }
            val customName = stringResource(R.string.avatar_colour_custom)
            Dropdown(
                label = stringResource(R.string.avatar_colour),
                options = listOf(-1) + config.avatarColors.indices.toList(),
                selected = if (argb != 0) -1 else color,
                optionLabel = { i -> if (i == -1) customName else colourNames[i] ?: "" },
                onSelect = { i ->
                    if (i == -1) { if (argb == 0) argb = 0xFFB5532E.toInt() } else { color = i; argb = 0 }
                },
                leading = { i ->
                    val swatch = if (i == -1) (if (argb != 0) androidx.compose.ui.graphics.Color(argb) else androidx.compose.ui.graphics.Color.Gray)
                    else col(config.avatarColors.getOrElse(i) { "#B5532E" }, "#B5532E")
                    Box(Modifier.size(20.dp).clip(CircleShape).background(swatch))
                },
            )
            if (argb != 0) {
                com.nsp.linguaroots.ui.ColorWheel(
                    argb = argb,
                    onChange = { argb = it },
                    saturationLabel = stringResource(R.string.saturation),
                    lightnessLabel = stringResource(R.string.lightness),
                )
            }
        }

        Button(
            onClick = { onSave(name, if (type == "photo" && !photo.exists()) "initials" else type, emoji, color, argb, text) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.save)) }
    }
}

/** The first character as a person sees it (one emoji, even one made of several code points). */
private fun firstCharacter(s: String): String {
    if (s.isEmpty()) return ""
    return try {
        val bi = java.text.BreakIterator.getCharacterInstance()
        bi.setText(s)
        val end = bi.next()
        if (end <= 0) s.take(2) else s.substring(0, end)
    } catch (e: Exception) {
        s.take(2)
    }
}
