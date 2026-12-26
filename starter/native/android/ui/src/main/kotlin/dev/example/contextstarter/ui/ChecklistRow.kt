package dev.example.contextstarter.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun ChecklistRow(title: String, completed: Boolean, modifier: Modifier = Modifier) {
  ListItem(
    modifier = modifier,
    headlineContent = {
      Text(title, textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None)
    },
    trailingContent = {
      if (completed) {
        Icon(Icons.Default.Check, "Completed", tint = MaterialTheme.colorScheme.primary)
      }
    },
  )
}

@Preview
@Composable
private fun OpenRow() {
  MaterialTheme { ChecklistRow("Read a chapter", false) }
}

@Preview
@Composable
private fun CompletedRow() {
  MaterialTheme { ChecklistRow("Take a walk", true) }
}
