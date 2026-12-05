package com.wordtap.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordtap.app.model.Macro
import com.wordtap.app.model.Step

/** Full-screen editor: rename the macro, and add, edit, reorder, copy or delete steps. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MacroEditorScreen(initial: Macro?, onSave: (Macro) -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var steps by remember { mutableStateOf(initial?.steps.orEmpty()) }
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
                            onSave(base.copy(name = name.trim(), steps = steps))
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
            itemsIndexed(steps) { index, step ->
                StepRow(
                    step = step,
                    index = index,
                    count = steps.size,
                    onUp = { steps = steps.swap(index, index - 1) },
                    onDown = { steps = steps.swap(index, index + 1) },
                    onEdit = { dialogIndex = index },
                    onCopy = { steps = steps.toMutableList().apply { add(index + 1, step) } },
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
