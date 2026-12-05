package com.wordtap.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.wordtap.app.data.LearningRepository
import com.wordtap.app.data.MacroRepository
import com.wordtap.app.engine.LearningMath
import com.wordtap.app.model.Macro
import com.wordtap.app.model.Step
import com.wordtap.app.model.StepLearning

/** What WordTap has learned, with an on/off switch and reset buttons. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { LearningRepository(context) }
    val macros = remember { MacroRepository(context).load() }
    var entries by remember { mutableStateOf(repository.loadAll().values.toList()) }
    var enabled by remember { mutableStateOf(!repository.isPaused()) }
    var confirmResetAll by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val groups = macros.map { macro ->
        macro to macro.steps.flatMap { step -> entries.filter { it.stepId == step.id }.map { step to it } }
    }.filter { it.second.isNotEmpty() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Learning") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = enabled, onCheckedChange = {
                                enabled = it
                                repository.setPaused(!it)
                            })
                            Spacer(Modifier.width(12.dp))
                            Text("Background learning", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Learns where words usually appear, how many scrolls it takes and how long screens " +
                                "take to load. It only learns from runs that finish, and always checks the word " +
                                "is really there before tapping. When off, nothing is learned or used. " +
                                "Everything stays on this device.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { confirmResetAll = true },
                    enabled = entries.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Reset all learning") }
            }
            if (groups.isEmpty()) {
                item { Text("Nothing learned yet. Run a macro a few times.") }
            }
            items(groups, key = { it.first.id }) { (macro, rows) ->
                MacroLearningCard(macro, rows) {
                    repository.resetSteps(macro.steps.map { it.id }.toSet())
                    entries = repository.loadAll().values.toList()
                }
            }
        }
    }

    if (confirmResetAll) {
        AlertDialog(
            onDismissRequest = { confirmResetAll = false },
            title = { Text("Reset all learning?") },
            text = { Text("Learned hints for every macro will be removed. Macros are not changed.") },
            confirmButton = {
                TextButton(onClick = {
                    repository.resetAll()
                    entries = emptyList()
                    confirmResetAll = false
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmResetAll = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MacroLearningCard(macro: Macro, rows: List<Pair<Step, StepLearning>>, onReset: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(macro.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = onReset) { Text("Reset") }
            }
            rows.forEach { (step, learning) ->
                val profile = learning.profile
                Text(
                    "${step.word} \u00b7 ${profile.pkg.substringAfterLast('.')} \u00b7 ${profile.width}x${profile.height}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(LearningMath.describe(learning), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
