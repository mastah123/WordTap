package com.wordtap.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import com.wordtap.app.data.HistoryRepository
import com.wordtap.app.model.RunOutcome
import com.wordtap.app.model.RunRecord
import com.wordtap.app.model.StepOutcome
import com.wordtap.app.model.StepResult
import java.text.DateFormat
import java.util.Date

/** Last runs with a success or failure line per step. Tap a run to expand it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { HistoryRepository(context) }
    var runs by remember { mutableStateOf(repository.load()) }
    var expanded by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Run history") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
                actions = {
                    TextButton(enabled = runs.isNotEmpty(), onClick = { confirmClear = true }) { Text("Clear") }
                },
            )
        },
    ) { padding ->
        if (runs.isEmpty()) {
            Text("No runs yet.", Modifier.padding(padding).padding(16.dp))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(runs, key = { it.id }) { run ->
                    RunCard(run, expanded == run.id) { expanded = if (expanded == run.id) null else run.id }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear history?") },
            text = { Text("All run records will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    repository.clear()
                    runs = emptyList()
                    confirmClear = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun RunCard(run: RunRecord, expanded: Boolean, onClick: () -> Unit) {
    val whenText = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(run.startedAt))
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(run.macroName, style = MaterialTheme.typography.titleMedium)
            Text(
                "$whenText \u00b7 ${outcomeLabel(run.outcome)} \u00b7 ${seconds(run.durationMs)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (run.message.isNotBlank()) Text(run.message, style = MaterialTheme.typography.bodySmall)
            if (expanded) {
                run.steps.forEach { Text(stepLine(it, run.rounds > 1), style = MaterialTheme.typography.bodySmall) }
            } else if (run.steps.isNotEmpty()) {
                Text("Tap for step details", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun outcomeLabel(outcome: RunOutcome) = when (outcome) {
    RunOutcome.FINISHED -> "Finished"
    RunOutcome.FAILED -> "Failed"
    RunOutcome.STOPPED -> "Stopped"
}

private fun seconds(ms: Long) = "%.1fs".format(ms / 1000.0)

private fun stepLine(r: StepResult, multiRound: Boolean): String {
    val prefix = if (multiRound) "Run ${r.round} \u00b7 " else ""
    val label = when (r.outcome) {
        StepOutcome.TAPPED -> "tapped"
        StepOutcome.SKIPPED -> "skipped (not found)"
        StepOutcome.NOT_FOUND -> "not found"
        StepOutcome.TAP_FAILED -> "tap failed"
        StepOutcome.DECLINED -> "skipped by you"
    }
    val details = buildList {
        if (r.via.isNotEmpty()) add(r.via)
        if (r.scrolls > 0) add("${r.scrolls} scrolls")
        add(seconds(r.millis))
    }.joinToString(", ")
    return "$prefix${r.index}. ${r.word}: $label ($details)"
}
