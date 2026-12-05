package com.wordtap.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wordtap.app.data.AppSettings
import com.wordtap.app.data.IconStore
import com.wordtap.app.model.Macro
import com.wordtap.app.model.Step
import java.util.UUID

/** Full-screen editor: rename the macro, set repeats and quick launch, and manage its steps. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MacroEditorScreen(initial: Macro?, onSave: (Macro) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var steps by remember { mutableStateOf(initial?.steps.orEmpty()) }
    var repeat by remember { mutableStateOf((initial?.repeatCount ?: 1).toString()) }
    var pause by remember { mutableStateOf(((initial?.repeatDelayMs ?: 2_000L) / 1000).toString()) }
    var quick by remember { mutableStateOf(initial != null && settings.quickMacroId == initial.id) }
    var phrase by remember { mutableStateOf(initial?.voicePhrase.orEmpty()) }
    // null = no dialog, -1 = adding a new step, otherwise the index being edited.
    var dialogIndex by remember { mutableStateOf<Int?>(null) }

    BackHandler(onBack = onCancel)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (initial == null) "New macro" else "Edit macro") },
                navigationIcon = { TextButton(onClick = onCancel) { Text("Cancel") } },
                actions = {
                    TextButton(
                        enabled = name.isNotBlank() && steps.isNotEmpty(),
                        onClick = {
                            val base = initial ?: Macro(name = "", steps = emptyList())
                            if (quick) {
                                settings.quickMacroId = base.id
                            } else if (settings.quickMacroId == base.id) {
                                settings.quickMacroId = null
                            }
                            onSave(
                                base.copy(
                                    name = name.trim(),
                                    steps = steps,
                                    repeatCount = (repeat.toIntOrNull() ?: 1).coerceIn(1, 999),
                                    repeatDelayMs = (pause.toLongOrNull() ?: 2L).coerceIn(0L, 3600L) * 1000,
                                    voicePhrase = phrase.trim().take(60),
                                ),
                            )
                        },
                    ) { Text("Save") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Macro name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = repeat,
                        onValueChange = { repeat = it.filter(Char::isDigit).take(3) },
                        label = { Text("Repeat (times)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = pause,
                        onValueChange = { pause = it.filter(Char::isDigit).take(4) },
                        label = { Text("Pause between (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = quick, onCheckedChange = { quick = it })
                    Spacer(Modifier.width(12.dp))
                    Text("Quick-launch macro (tile and GO button)")
                }
            }
            item {
                OutlinedTextField(
                    value = phrase,
                    onValueChange = { phrase = it.take(60) },
                    label = { Text("Voice phrase (optional)") },
                    supportingText = { Text("For example: auto report. Give each macro a different phrase.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            itemsIndexed(steps) { index, step ->
                StepRow(
                    step = step,
                    index = index,
                    count = steps.size,
                    onUp = { steps = steps.swap(index, index - 1) },
                    onDown = { steps = steps.swap(index, index + 1) },
                    onEdit = { dialogIndex = index },
                    onCopy = {
                        val copy = step.copy(id = UUID.randomUUID().toString())
                        if (step.hasIcon) IconStore(context).copy(step.id, copy.id)
                        steps = steps.toMutableList().apply { add(index + 1, copy) }
                    },
                    onDelete = { steps = steps.filterIndexed { i, _ -> i != index } },
                )
            }
            item {
                OutlinedButton(onClick = { dialogIndex = -1 }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add step manually")
                }
            }
        }
    }

    dialogIndex?.let { index ->
        StepEditorDialog(
            initial = steps.getOrNull(index),
            onSave = { saved ->
                steps = if (index in steps.indices) {
                    steps.mapIndexed { i, old -> if (i == index) saved else old }
                } else {
                    steps + saved
                }
                dialogIndex = null
            },
            onDismiss = { dialogIndex = null },
        )
    }
}

private fun List<Step>.swap(a: Int, b: Int): List<Step> =
    toMutableList().also { list ->
        val temp = list[a]
        list[a] = list[b]
        list[b] = temp
    }
