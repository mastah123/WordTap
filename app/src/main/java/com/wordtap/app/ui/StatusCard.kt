package com.wordtap.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wordtap.app.engine.RunState
import com.wordtap.app.engine.label

@Composable
fun StatusCard(serviceOn: Boolean, runState: RunState) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (serviceOn) "Accessibility service: ON" else "Accessibility service: OFF",
                style = MaterialTheme.typography.titleMedium,
            )
            if (!serviceOn) {
                Text(
                    "Enable WordTap in Accessibility settings. If the switch is greyed out, open App info, " +
                        "tap the three-dot menu and choose \"Allow restricted settings\".",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }) { Text("Accessibility") }
                    OutlinedButton(onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    }) { Text("App info") }
                }
            }
            if (runState != RunState.Idle) {
                Text(runState.label(), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
