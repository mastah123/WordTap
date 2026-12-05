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
import com.wordtap.app.model.Macro

@Composable
fun MacroCard(
    macro: Macro,
    canRun: Boolean,
    isQuick: Boolean,
    onRun: () -> Unit,
    onRecord: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val padding = PaddingValues(horizontal = 4.dp)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(macro.name, style = MaterialTheme.typography.titleMedium)
            Text(
                macro.steps.joinToString(" \u2192 ") { it.word },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (macro.repeatCount > 1) {
                Text("Repeats ${macro.repeatCount} times", style = MaterialTheme.typography.bodySmall)
            }
            if (isQuick) {
                Text("Quick-launch macro", style = MaterialTheme.typography.bodySmall)
            }
            if (macro.voicePhrase.isNotBlank()) {
                Text("Voice: \"${macro.voicePhrase}\"", style = MaterialTheme.typography.bodySmall)
            }
            Row {
                TextButton(onClick = onRun, enabled = canRun, modifier = Modifier.weight(1f), contentPadding = padding) { Text("Run") }
                TextButton(onClick = onRecord, enabled = canRun, modifier = Modifier.weight(1f), contentPadding = padding) { Text("Record") }
                TextButton(onClick = onEdit, modifier = Modifier.weight(1f), contentPadding = padding) { Text("Edit") }
                TextButton(onClick = onDelete, modifier = Modifier.weight(1f), contentPadding = padding) { Text("Delete") }
            }
        }
    }
}
