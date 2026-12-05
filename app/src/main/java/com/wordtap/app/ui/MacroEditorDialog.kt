package com.wordtap.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordtap.app.model.Macro
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.Step

@Composable
fun MacroEditorDialog(initial: Macro?, onSave: (Macro) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var steps by remember { mutableStateOf(initial?.steps.orEmpty()) }
    var word by remember { mutableStateOf("") }
    var exact by remember { mutableStateOf(true) }

    fun pendingStep() = Step(word.trim(), if (exact) MatchMode.EXACT else MatchMode.PARTIAL)
    val canSave = name.isNotBlank() && (steps.isNotEmpty() || word.isNotBlank())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New macro" else "Edit macro") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Macro name") },
                    singleLine = true,
                )
                Text("Steps", style = MaterialTheme.typography.titleSmall)
                steps.forEachIndexed { index, step ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val mode = if (step.mode == MatchMode.EXACT) "exact" else "partial"
                        Text("${index + 1}. ${step.word} ($mode)", Modifier.weight(1f))
                        TextButton(onClick = {
                            steps = steps.filterIndexed { i, _ -> i != index }
                        }) { Text("Remove") }
                    }
                }
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text("Word to find and tap") },
                    singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = exact, onCheckedChange = { exact = it })
                    Spacer(Modifier.width(8.dp))
                    Text(if (exact) "Exact word" else "Partial match")
                }
                OutlinedButton(
                    onClick = {
                        steps = steps + pendingStep()
                        word = ""
                    },
                    enabled = word.isNotBlank(),
                ) { Text("Add step") }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val finalSteps = if (word.isNotBlank()) steps + pendingStep() else steps
                    val base = initial ?: Macro(name = "", steps = emptyList())
                    onSave(base.copy(name = name.trim(), steps = finalSteps))
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
