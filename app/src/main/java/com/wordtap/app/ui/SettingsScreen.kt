package com.wordtap.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.wordtap.app.data.AppSettings
import com.wordtap.app.data.ExportData
import com.wordtap.app.data.MacroTransfer
import com.wordtap.app.service.WordTapService
import com.wordtap.app.voice.HandsFree
import com.wordtap.app.voice.VoiceListener
import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val MAX_IMPORT_BYTES = 8 * 1024 * 1024

/** Quick launch, voice, the volume-key stop, and export/import of macros. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    val transfer = remember { MacroTransfer(context) }
    var idleButton by remember { mutableStateOf(settings.idleButton) }
    var volumeStop by remember { mutableStateOf(settings.volumeStop) }
    var voiceConfirm by remember { mutableStateOf(settings.voiceConfirm) }
    var onDeviceOnly by remember { mutableStateOf(settings.voiceOnDeviceOnly) }
    var handsFree by remember { mutableStateOf(settings.handsFree) }
    var wakeWord by remember { mutableStateOf(settings.wakeWord) }
    var pendingImport by remember { mutableStateOf<ExportData?>(null) }

    BackHandler(onBack = onBack)

    val handsFreePermissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        val micGranted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            settings.handsFree = true
            handsFree = true
            HandsFree.start(context)
        } else {
            Toast.makeText(context, "Microphone permission is needed for hands-free listening", Toast.LENGTH_LONG).show()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(transfer.exportText().toByteArray()) }
                    ?: error("no output stream")
            }.isSuccess
            Toast.makeText(context, if (saved) "Macros exported" else "Export failed", Toast.LENGTH_SHORT).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { readLimited(it, MAX_IMPORT_BYTES) }
            }.getOrNull()?.toString(Charsets.UTF_8)
            val data = text?.let { transfer.parse(it) }
            if (data == null) {
                Toast.makeText(context, "Not a WordTap export file", Toast.LENGTH_LONG).show()
            } else {
                pendingImport = data
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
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
                SettingsCard("Quick launch") {
                    Text(
                        "Choose the quick-launch macro with the switch in a macro's editor. The Quick Settings " +
                            "tile runs it, or stops a running macro. Add the tile from the edit button in your " +
                            "Quick Settings panel.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    SwitchRow("Floating GO button when idle", idleButton) {
                        idleButton = it
                        settings.idleButton = it
                        WordTapService.instance?.refreshIdleButton()
                    }
                    Text(
                        "GO runs the quick-launch macro. Long-press it to pick any macro. During a run it " +
                            "becomes the red STOP button. Drag it anywhere.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            item {
                SettingsCard("Voice") {
                    Text(
                        "Give a macro a voice phrase in its editor, then tap the \"WordTap Voice\" tile (or " +
                            "\"Speak a command\" in the app) and say the phrase.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    SwitchRow("Ask before running a voice command", voiceConfirm) {
                        voiceConfirm = it
                        settings.voiceConfirm = it
                    }
                    SwitchRow("Require on-device recognition", onDeviceOnly) {
                        onDeviceOnly = it
                        settings.voiceOnDeviceOnly = it
                    }
                    Text(
                        "On: uses the phone's offline speech model only (Android 12 or newer, with the offline " +
                            "language installed). Off: also allows your phone's speech service, which may send " +
                            "audio to its provider.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    SwitchRow("Hands-free: listen for the wake word", handsFree) { on ->
                        when {
                            !on -> {
                                handsFree = false
                                settings.handsFree = false
                                HandsFree.stop(context)
                            }
                            !VoiceListener.onDeviceAvailable(context) ->
                                Toast.makeText(
                                    context,
                                    "Hands-free needs offline speech recognition (Android 12 or newer)",
                                    Toast.LENGTH_LONG,
                                ).show()
                            else -> {
                                val permissions = buildList {
                                    add(Manifest.permission.RECORD_AUDIO)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                handsFreePermissions.launch(permissions.toTypedArray())
                            }
                        }
                    }
                    OutlinedTextField(
                        value = wakeWord,
                        onValueChange = {
                            wakeWord = it
                            val clean = it.trim().lowercase()
                            if (clean.length >= 3) settings.wakeWord = clean
                        },
                        label = { Text("Wake word") },
                        supportingText = { Text("At least 3 letters. Say it first: \"wordtap auto report\".") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "Hands-free keeps the microphone on with a notification and uses battery. Only speech " +
                            "that starts with the wake word is used. While a macro runs, only \"stop\" works. " +
                            "Turn off \"Ask before running\" for fully hands-free starts.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            item {
                SettingsCard("Backup stop") {
                    SwitchRow("Press volume-down twice to stop", volumeStop) {
                        volumeStop = it
                        settings.volumeStop = it
                    }
                    Text(
                        "Only while a macro is running. The volume does not change during a run.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            item {
                SettingsCard("Export and import") {
                    Text(
                        "Save all macros (with their icon images) to a file, or add macros from a file. " +
                            "Imports never overwrite existing macros.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(
                        onClick = { exportLauncher.launch("wordtap-macros.json") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Export macros") }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Import macros") }
                }
            }
        }
    }

    pendingImport?.let { data ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Import ${data.macros.size} macros?") },
            text = {
                Text(
                    "Only import files you trust. A macro can tap things on your screen. " +
                        "Existing macros are kept.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val count = transfer.import(data)
                    pendingImport = null
                    Toast.makeText(context, "Imported $count macros", Toast.LENGTH_SHORT).show()
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = checked, onCheckedChange = onChange)
        Spacer(Modifier.width(12.dp))
        Text(label)
    }
}

/** Reads at most [max] bytes. Returns null if the stream is bigger. */
private fun readLimited(stream: InputStream, max: Int): ByteArray? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val read = stream.read(buffer)
        if (read < 0) break
        if (out.size() + read > max) return null
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}
