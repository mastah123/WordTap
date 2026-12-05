package com.wordtap.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.OutlinedButton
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
import com.wordtap.app.data.AppSettings
import com.wordtap.app.engine.RunStatus
import com.wordtap.app.model.Macro
import com.wordtap.app.service.isServiceEnabled
import com.wordtap.app.voice.HandsFree

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MacroListScreen(
    onRun: (Macro) -> Unit,
    onRecord: (String, Macro?) -> Unit,
    onSpeak: () -> Unit,
    vm: MacroViewModel = viewModel(),
) {
    val macros by vm.macros.collectAsStateWithLifecycle()
    val runState by RunStatus.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var serviceOn by remember { mutableStateOf(isServiceEnabled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        serviceOn = isServiceEnabled(context)
        vm.reload()
        quickId = AppSettings(context).quickMacroId
        HandsFree.ensureRunning(context)
    }

    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Macro?>(null) }
    var deleting by remember { mutableStateOf<Macro?>(null) }
    var naming by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showLearning by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var quickId by remember { mutableStateOf(AppSettings(context).quickMacroId) }

    when {
        showHistory -> HistoryScreen(onBack = { showHistory = false })
        showLearning -> LearningScreen(onBack = { showLearning = false })
        showSettings -> SettingsScreen(onBack = {
            showSettings = false
            vm.reload()
        })
        creating || editing != null -> MacroEditorScreen(
            initial = editing,
            onSave = {
                vm.save(it)
                quickId = AppSettings(context).quickMacroId
                creating = false
                editing = null
            },
            onCancel = {
                creating = false
                editing = null
            },
        )
        else -> Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("WordTap") },
                    actions = {
                        TextButton(onClick = { showLearning = true }) { Text("Learning") }
                        TextButton(onClick = { showHistory = true }) { Text("History") }
                        TextButton(onClick = { showSettings = true }) { Text("Settings") }
                    },
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(onClick = {
                    if (serviceOn) {
                        naming = true
                    } else {
                        Toast.makeText(context, "Enable the accessibility service first", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Record macro") }
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { StatusCard(serviceOn, runState) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { creating = true }, modifier = Modifier.weight(1f)) {
                            Text("New manual")
                        }
                        OutlinedButton(onClick = onSpeak, modifier = Modifier.weight(1f)) {
                            Text("Speak a command")
                        }
                    }
                }
                if (macros.isEmpty()) {
                    item { Text("No macros yet. Tap \"Record macro\" to create one.") }
                }
                items(macros, key = { it.id }) { macro ->
                    MacroCard(
                        macro = macro,
                        canRun = serviceOn && macro.steps.isNotEmpty(),
                        isQuick = macro.id == quickId,
                        onRun = { onRun(macro) },
                        onRecord = { onRecord(macro.name, macro) },
                        onEdit = { editing = macro },
                        onDelete = { deleting = macro },
                    )
                }
            }
        }
    }

    if (naming) {
        RecordNameDialog(
            onStart = {
                naming = false
                onRecord(it, null)
            },
            onDismiss = { naming = false },
        )
    }
    deleting?.let { macro ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete macro?") },
            text = { Text("\"${macro.name}\" will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(macro.id)
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}
