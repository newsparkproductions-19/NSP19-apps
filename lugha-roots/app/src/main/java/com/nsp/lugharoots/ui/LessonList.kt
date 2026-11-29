package com.nsp.linguaroots.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.R
import com.nsp.linguaroots.content.CourseUnit
import com.nsp.linguaroots.data.UserState

/** One unit as a card: title, progress, and its lessons when opened. Used by Learn and Explore. */
@Composable
fun UnitCard(
    unit: CourseUnit,
    user: UserState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenLesson: (String) -> Unit,
) {
    val total = unit.lessons.size
    val done = unit.lessons.count { it.id in user.completedLessons }
    OutlinedCard(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(unit.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.lessons_done_of, done, total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(if (expanded) R.string.hide_lessons else R.string.show_lessons),
                )
            }
            LinearProgressIndicator(
                progress = { if (total == 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            if (expanded) {
                if (unit.lessons.isEmpty()) {
                    Text(stringResource(R.string.no_lessons_yet), style = MaterialTheme.typography.bodyMedium)
                }
                unit.lessons.forEach { l -> LessonRow(l, l.id in user.completedLessons) { onOpenLesson(l.id) } }
            }
        }
    }
}
