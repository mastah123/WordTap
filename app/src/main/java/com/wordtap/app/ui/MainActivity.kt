package com.wordtap.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.wordtap.app.model.Macro
import com.wordtap.app.service.WordTapService
import com.wordtap.app.voice.VoiceCommandActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors) {
                MacroListScreen(onRun = ::runMacro, onRecord = ::recordMacro, onSpeak = ::startVoice)
            }
        }
    }

    private fun runMacro(macro: Macro) {
        val service = WordTapService.instance
        when {
            service == null -> needService()
            service.runMacro(macro) -> moveTaskToBack(true)
            else -> toast("Finish the current run or recording first, or the macro has no steps")
        }
    }

    private fun recordMacro(name: String, existing: Macro?) {
        val service = WordTapService.instance
        when {
            service == null -> needService()
            service.startRecording(name, existing) -> moveTaskToBack(true)
            else -> toast("Finish the current run or recording first")
        }
    }

    private fun startVoice() {
        if (WordTapService.instance == null) {
            needService()
            return
        }
        startActivity(Intent(this, VoiceCommandActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        moveTaskToBack(true)
    }

    private fun needService() = toast("Enable the WordTap accessibility service first")

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
