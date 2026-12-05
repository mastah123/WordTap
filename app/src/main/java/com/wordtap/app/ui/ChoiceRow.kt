package com.wordtap.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A row of buttons where exactly one is selected. */
@Composable
fun ChoiceRow(
    options: List<String>,
    selectedIndex: Int,
    enabled: List<Boolean>,
    onSelect: (Int) -> Unit,
) {
    val padding = PaddingValues(horizontal = 4.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { index, label ->
            if (index == selectedIndex) {
                Button(
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                    enabled = enabled[index],
                    contentPadding = padding,
                ) { Text(label, maxLines = 1) }
            } else {
                OutlinedButton(
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                    enabled = enabled[index],
                    contentPadding = padding,
                ) { Text(label, maxLines = 1) }
            }
        }
    }
}
