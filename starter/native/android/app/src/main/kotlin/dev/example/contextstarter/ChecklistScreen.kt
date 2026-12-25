package dev.example.contextstarter

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import dev.example.contextstarter.service.ItemId
import dev.example.contextstarter.service.ItemModel
import dev.example.contextstarter.service.operations.setCompleted
import dev.example.contextstarter.ui.ChecklistRow

private sealed interface Route {
  data object List : Route
  data class Detail(val id: ItemId) : Route
}

@Composable
internal fun ChecklistScreen(context: SessionUIContext, reset: () -> Unit) {
  val path by context.path.collectAsStateWithLifecycle()
  val session = context.session
  val back = { context.commitPop(path) }
  NavDisplay(
    backStack = listOf(Route.List) + path.map { Route.Detail(it) },
    onBack = back,
    entryProvider = { route ->
      NavEntry(route) {
        when (route) {
          Route.List -> Checklist(session.state.order.mapNotNull { session.state[it] }, context::show, reset)
          is Route.Detail -> {
            val item = checkNotNull(session.state[route.id]) { "Missing selected item: ${route.id}" }
            ItemDetail(item, back) { session.setCompleted(it, route.id) }
          }
        }
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Checklist(models: List<ItemModel>, show: (ItemId) -> Unit, reset: () -> Unit) {
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Checklist") },
        actions = { TextButton(onClick = reset, modifier = Modifier.testTag("items.reset")) { Text("Reset") } },
      )
    },
  ) { padding ->
    val count = models.count { it.isCompleted.collectAsStateWithLifecycle().value }
    LazyColumn(Modifier.padding(padding)) {
      item {
        Text(
          "$count of ${models.size} completed",
          Modifier.padding(16.dp).testTag("items.progress"),
          style = MaterialTheme.typography.labelLarge,
        )
      }
      items(models, key = { it.id.raw }) { item ->
        val completed by item.isCompleted.collectAsStateWithLifecycle()
        ChecklistRow(
          item.title, completed,
          Modifier.testTag("items.row." + item.id.raw).clickable { show(item.id) },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemDetail(item: ItemModel, back: () -> Unit, update: (Boolean) -> Unit) {
  val completed by item.isCompleted.collectAsStateWithLifecycle()
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(item.title) },
        navigationIcon = {
          IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        },
      )
    },
  ) { padding ->
    ListItem(
      headlineContent = { Text("Completed") },
      trailingContent = { Switch(checked = completed, onCheckedChange = null) },
      modifier = Modifier.padding(padding).testTag("item.completed")
        .toggleable(value = completed, role = Role.Switch, onValueChange = update),
    )
  }
}
