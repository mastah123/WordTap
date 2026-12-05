package com.wordtap.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wordtap.app.engine.RunStatus
import com.wordtap.app.model.Macro
import com.wordtap.app.service.isServiceEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MacroListScreen(onRun: (Macro) -> Unit, vm: MacroViewModel = viewModel()) {
    val macros by vm.macros.collectAsStateWithLifecycle()
    val runState by RunStatus.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var serviceOn by remember { mutableStateOf(isServiceEnabled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { serviceOn = isServiceEnabled(context) }

    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Macro?>(null) }
    var deleting by remember { mutableStateOf<Macro?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("WordTap") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { creating = true }) { Text("New macro") }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { StatusCard(serviceOn, runState) }
            if (macros.isEmpty()) {
                item { Text("No macros yet. Tap \"New macro\" to create one.") }
            }
            items(macros, key = { it.id }) { macro ->
                MacroCard(
                    macro = macro,
                    canRun = serviceOn && macro.steps.isNotEmpty(),
                    onRun = { onRun(macro) },
                    onEdit = { editing = macro },
                    onDelete = { deleting = macro },
                )
            }
        }
    }

    if (creating) {
        MacroEditorDialog(
            initial = null,
            onSave = { vm.save(it); creating = false },
            onDismiss = { creating = false },
        )
    }
    editing?.let { macro ->
        MacroEditorDialog(
            initial = macro,
            onSave = { vm.save(it); editing = null },
            onDismiss = { editing = null },
        )
    }
    deleting?.let { macro ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete macro?") },
            text = { Text("\"${macro.name}\" will be removed.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(macro.id); deleting = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}
