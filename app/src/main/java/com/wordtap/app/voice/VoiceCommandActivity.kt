package com.wordtap.app.voice

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordtap.app.data.AppSettings

/** Push-to-talk: a small see-through window that listens once, runs the matching macro, and closes. */
class VoiceCommandActivity : ComponentActivity() {
    private var status by mutableStateOf("Starting\u2026")
    private var listener: VoiceListener? = null
    private val handler = Handler(Looper.getMainLooper())

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startListening() else finishWith("Microphone permission is needed for voice commands", FAIL_MS)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors) { VoiceCard(status, onCancel = { finish() }) }
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        val voice = VoiceListener(this, AppSettings(this).voiceOnDeviceOnly)
        listener = voice
        if (!voice.isAvailable()) {
            finishWith("Offline speech recognition is not available here. See Settings > Voice.", FAIL_MS)
            return
        }
        status = "Listening\u2026 say a macro's voice phrase"
        voice.start(
            object : VoiceListener.Callback {
                override fun onHeard(alternatives: List<String>) {
                    val result = VoiceCommands.dispatch(
                        this@VoiceCommandActivity,
                        VoiceCommands.resolve(this@VoiceCommandActivity, alternatives, wakeWord = null),
                    )
                    val ran = result.startsWith("Heard")
                    finishWith(result, if (ran) RAN_MS else FAIL_MS)
                }

                override fun onError(message: String, retry: Boolean) = finishWith(message, FAIL_MS)
            },
        )
    }

    private fun finishWith(message: String, delayMs: Long) {
        status = message
        handler.postDelayed({ finish() }, delayMs)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        listener?.release()
        super.onDestroy()
    }

    private companion object {
        const val RAN_MS = 600L
        const val FAIL_MS = 2_500L
    }
}

@Composable
private fun VoiceCard(status: String, onCancel: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("WordTap voice", style = MaterialTheme.typography.titleMedium)
                Text(status)
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        }
    }
}
