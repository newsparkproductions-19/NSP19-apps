package com.nsp.linguaroots.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R

/**
 * One dropdown used for every choice in the app.
 * Built not to break: an empty list shows a disabled field, a selection that is not in the list
 * shows "Choose…", long labels wrap to two lines, long lists scroll, and nothing is looked up by index.
 */
@Composable
fun <T> Dropdown(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable (T) -> Unit)? = null,
    /** Optional heading for each option; a heading row is shown whenever it changes. Sort options by it first. */
    sectionOf: ((T) -> String?)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val enabled = options.isNotEmpty()
    val current = selected?.takeIf { s -> options.any { it == s } }
    val shown = when {
        !enabled -> stringResource(R.string.none_available)
        current == null -> stringResource(R.string.choose)
        else -> optionLabel(current)
    }
    val shape = RoundedCornerShape(12.dp)
    val outline = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .heightIn(min = 52.dp)
                    .clip(shape)
                    .border(if (expanded) 2.dp else 1.dp, outline, shape)
                    .clickable(enabled = enabled, role = Role.DropdownList) { expanded = true }
                    .semantics {
                        contentDescription = label
                        stateDescription = shown
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (current != null && leading != null) {
                    leading(current)
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    shown,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(min = 220.dp).heightIn(max = 420.dp),
            ) {
                var lastSection: String? = null
                options.forEach { opt ->
                    val section = sectionOf?.invoke(opt)
                    if (section != null && section != lastSection) {
                        Text(
                            section,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                                .semantics { heading() },
                        )
                    }
                    lastSection = section
                    val isSel = opt == current
                    DropdownMenuItem(
                        text = { Text(optionLabel(opt), maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        onClick = {
                            expanded = false
                            onSelect(opt)
                        },
                        leadingIcon = if (leading != null) {
                            { leading(opt) }
                        } else null,
                        trailingIcon = if (isSel) {
                            { Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.selected)) }
                        } else null,
                    )
                }
            }
        }
    }
}

/**
 * Dropdown that allows several choices (e.g. interests). The menu stays open while ticking; "Done" closes it.
 * Same guarantees as [Dropdown]: empty lists disable it, unknown values are ignored, long lists scroll.
 */
@Composable
fun <T> MultiDropdown(
    label: String,
    options: List<T>,
    selected: Set<T>,
    optionLabel: (T) -> String,
    onChange: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val enabled = options.isNotEmpty()
    val chosen = options.filter { it in selected }
    val shown = when {
        !enabled -> stringResource(R.string.none_available)
        chosen.isEmpty() -> stringResource(R.string.none_chosen)
        else -> chosen.joinToString(", ") { optionLabel(it) }
    }
    val shape = RoundedCornerShape(12.dp)
    val outline = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .heightIn(min = 52.dp)
                    .clip(shape)
                    .border(if (expanded) 2.dp else 1.dp, outline, shape)
                    .clickable(enabled = enabled, role = Role.DropdownList) { expanded = true }
                    .semantics {
                        contentDescription = label
                        stateDescription = shown
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(shown, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(min = 220.dp).heightIn(max = 420.dp),
            ) {
                options.forEach { opt ->
                    val isOn = opt in selected
                    DropdownMenuItem(
                        text = { Text(optionLabel(opt), maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        onClick = { onChange(if (isOn) selected - opt else selected + opt) },
                        leadingIcon = { Checkbox(checked = isOn, onCheckedChange = null) },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.done), color = MaterialTheme.colorScheme.primary) },
                    onClick = { expanded = false },
                )
            }
        }
    }
}
