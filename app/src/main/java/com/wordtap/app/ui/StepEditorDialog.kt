package com.wordtap.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wordtap.app.model.MatchMode
import com.wordtap.app.model.NotFoundAction
import com.wordtap.app.model.Step

/** Edits one step. Pass null to create a new step. */
@Composable
fun StepEditorDialog(initial: Step?, onSave: (Step) -> Unit, onDismiss: () -> Unit) {
    val base = initial ?: Step(word = "")
    var word by remember { mutableStateOf(base.word) }
    var mode by remember { mutableStateOf(base.mode) }
    var timeout by remember { mutableStateOf((base.timeoutMs / 1000).toString()) }
    var onNotFound by remember { mutableStateOf(base.onNotFound) }
    var confirm by remember { mutableStateOf(base.confirmBeforeTap) }
    var autoScroll by remember { mutableStateOf(base.autoScroll) }
    var maxScrolls by remember { mutableStateOf(base.maxScrolls.toString()) }
    val modes = listOf(MatchMode.EXACT, MatchMode.PARTIAL, MatchMode.POSITION, MatchMode.ICON)
    val fixedTarget = mode == MatchMode.POSITION || mode == MatchMode.ICON

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add step" else "Edit step") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text(if (fixedTarget) "Label" else "Word to find and tap") },
                    singleLine = true,
                )
                Text("Match")
                ChoiceRow(
                    options = listOf("Exact", "Partial", "Position", "Icon"),
                    selectedIndex = modes.indexOf(mode),
                    enabled = listOf(true, true, base.region != null, base.hasIcon),
                ) { mode = modes[it] }
                OutlinedTextField(
                    value = timeout,
                    onValueChange = { timeout = it.filter(Char::isDigit).take(3) },
                    label = { Text("Wait up to (seconds)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                if (mode != MatchMode.POSITION) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = autoScroll, onCheckedChange = { autoScroll = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Scroll to find it")
                    }
                    if (autoScroll) {
                        OutlinedTextField(
                            value = maxScrolls,
                            onValueChange = { maxScrolls = it.filter(Char::isDigit).take(2) },
                            label = { Text("Max scrolls") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                        )
                    }
                }
                Text("If not found")
                ChoiceRow(
                    options = listOf("Stop macro", "Skip step"),
                    selectedIndex = onNotFound.ordinal,
                    enabled = listOf(true, true),
                ) { onNotFound = NotFoundAction.entries[it] }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = confirm, onCheckedChange = { confirm = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Ask before tapping")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = word.isNotBlank(),
                onClick = {
                    val seconds = (timeout.toLongOrNull() ?: 5L).coerceIn(1L, 120L)
                    val trimmed = word.trim()
                    val changed = mode != base.mode || (!fixedTarget && trimmed != base.word)
                    onSave(
                        base.copy(
                            word = trimmed,
                            mode = mode,
                            timeoutMs = seconds * 1000,
                            onNotFound = onNotFound,
                            confirmBeforeTap = confirm,
                            verified = base.verified && !changed,
                            afterSignature = if (changed) emptyList() else base.afterSignature,
                            autoScroll = autoScroll,
                            maxScrolls = (maxScrolls.toIntOrNull() ?: 15).coerceIn(1, 50),
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
