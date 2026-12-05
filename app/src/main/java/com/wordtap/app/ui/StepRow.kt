package com.wordtap.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.NotFoundAction
import com.wordtap.app.model.Step

@Composable
fun StepRow(
    step: Step,
    index: Int,
    count: Int,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    val padding = PaddingValues(horizontal = 2.dp)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("${index + 1}. ${step.word}", style = MaterialTheme.typography.titleSmall)
            Text(describe(step), style = MaterialTheme.typography.bodySmall)
            Row {
                TextButton(onClick = onUp, enabled = index > 0, modifier = Modifier.weight(1f), contentPadding = padding) { Text("Up") }
                TextButton(onClick = onDown, enabled = index < count - 1, modifier = Modifier.weight(1f), contentPadding = padding) { Text("Down") }
                TextButton(onClick = onEdit, modifier = Modifier.weight(1f), contentPadding = padding) { Text("Edit") }
                TextButton(onClick = onCopy, modifier = Modifier.weight(1f), contentPadding = padding) { Text("Copy") }
                TextButton(onClick = onDelete, modifier = Modifier.weight(1f), contentPadding = padding) { Text("Delete") }
            }
        }
    }
}

private fun describe(step: Step): String {
    val parts = mutableListOf(
        when (step.mode) {
            MatchMode.EXACT -> "Exact"
            MatchMode.PARTIAL -> "Partial"
            MatchMode.POSITION -> "Position"
            MatchMode.ICON -> "Icon"
        },
        "${step.timeoutMs / 1000}s",
        if (step.onNotFound == NotFoundAction.STOP) "stop if missing" else "skip if missing",
    )
    if (step.confirmBeforeTap) parts.add("asks before tap")
    if (step.autoScroll && step.mode != MatchMode.POSITION) parts.add("scrolls up to ${step.maxScrolls}")
    parts.add(if (step.verified) "\u2713 verified" else "unverified")
    return parts.joinToString(" \u00b7 ")
}
