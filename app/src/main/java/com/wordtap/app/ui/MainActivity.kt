package com.wordtap.app.ui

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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors) {
                MacroListScreen(onRun = ::runMacro)
            }
        }
    }

    private fun runMacro(macro: Macro) {
        val service = WordTapService.instance
        when {
            service == null ->
                Toast.makeText(this, "Enable the WordTap accessibility service first", Toast.LENGTH_LONG).show()
            service.runMacro(macro) -> moveTaskToBack(true)
            else -> Toast.makeText(this, "A macro is already running or has no steps", Toast.LENGTH_SHORT).show()
        }
    }
}
