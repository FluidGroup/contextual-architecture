package dev.example.contextstarter.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.example.contextstarter.ui.ChecklistRow

class CatalogActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MaterialTheme {
        Scaffold { padding ->
          Column(Modifier.padding(padding)) {
            Text("Checklist", Modifier.padding(16.dp), style = MaterialTheme.typography.headlineSmall)
            ChecklistRow("Read a chapter", false)
            ChecklistRow("Take a walk", true)
          }
        }
      }
    }
  }
}
