package com.nsp.linguaroots.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.ui.ColorSquarePicker
import com.nsp.linguaroots.ui.ColorStrip
import com.nsp.linguaroots.ui.Dropdown
import com.nsp.linguaroots.ui.theme.UserColors
import kotlinx.coroutines.delay

/**
 * Colour settings: app background, header and buttons. Background and header can be one colour or a gradient.
 * Changes apply to the whole app as you go (saved shortly after you stop dragging).
 */
@Composable
fun ColoursScreen(saved: UserColors, onSave: (UserColors) -> Unit) {
    var draft by remember { mutableStateOf(saved) }
    var target by rememberSaveable { mutableStateOf("bg") }
    var slot by rememberSaveable { mutableIntStateOf(1) }
    val save by rememberUpdatedState(onSave)
    LaunchedEffect(draft) {
        delay(250)
        save(draft)
    }

    val targetNames = mapOf(
        "bg" to stringResource(R.string.colour_target_bg),
        "header" to stringResource(R.string.colour_target_header),
        "accent" to stringResource(R.string.colour_target_accent),
    )
    val styleNames = mapOf(
        "default" to stringResource(R.string.colour_default),
        "solid" to stringResource(R.string.colour_solid),
        "gradient" to stringResource(R.string.colour_gradient),
        "custom" to stringResource(R.string.colour_custom),
    )
    val style = when (target) {
        "bg" -> draft.bgStyle
        "header" -> draft.headerStyle
        else -> draft.accentStyle
    }
    val styles = if (target == "accent") listOf("default", "custom") else listOf("default", "solid", "gradient")

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.colours_intro), style = MaterialTheme.typography.bodyMedium)
        Dropdown(
            label = stringResource(R.string.colour_what),
            options = listOf("bg", "header", "accent"),
            selected = target,
            optionLabel = { targetNames[it] ?: it },
            onSelect = { target = it; slot = 1 },
        )
        Dropdown(
            label = stringResource(R.string.colour_style),
            options = styles,
            selected = style.takeIf { it in styles } ?: "default",
            optionLabel = { styleNames[it] ?: it },
            onSelect = { s ->
                draft = when (target) {
                    "bg" -> draft.copy(bgStyle = s)
                    "header" -> draft.copy(headerStyle = s)
                    else -> draft.copy(accentStyle = s)
                }
                if (s != "gradient") slot = 1
            },
        )
        if (style == "gradient") {
            val first = stringResource(if (target == "bg") R.string.gradient_top else R.string.gradient_left)
            val second = stringResource(if (target == "bg") R.string.gradient_bottom else R.string.gradient_right)
            Dropdown(
                label = stringResource(R.string.colour_editing),
                options = listOf(1, 2),
                selected = slot,
                optionLabel = { if (it == 1) first else second },
                onSelect = { slot = it },
            )
        }
        if (style != "default") {
            val current = when (target) {
                "bg" -> if (slot == 1) draft.bg1 else draft.bg2
                "header" -> if (slot == 1) draft.header1 else draft.header2
                else -> draft.accent
            }
            val preview: Brush = when {
                target == "bg" && style == "gradient" -> Brush.verticalGradient(listOf(Color(draft.bg1), Color(draft.bg2)))
                target == "header" && style == "gradient" -> Brush.horizontalGradient(listOf(Color(draft.header1), Color(draft.header2)))
                else -> SolidColor(Color(current))
            }
            ColorStrip(preview)
            ColorSquarePicker(key = "$target-$slot-$style", color = current) { c ->
                draft = when (target) {
                    "bg" -> if (slot == 1) draft.copy(bg1 = c) else draft.copy(bg2 = c)
                    "header" -> if (slot == 1) draft.copy(header1 = c) else draft.copy(header2 = c)
                    else -> draft.copy(accent = c)
                }
            }
        } else {
            Text(stringResource(R.string.colour_default_help), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(stringResource(R.string.colour_auto_text), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = { draft = UserColors() }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.colour_reset))
        }
    }
}
