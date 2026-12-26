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
import dev.example.contextstarter.service.ItemModel.SaveState
import dev.example.contextstarter.ui.ChecklistRow

private sealed interface Route {
  data object List : Route
  data class Detail(val child: ItemUIContext) : Route
}

@Composable
internal fun ChecklistScreen(context: SessionUIContext, connection: DemoConnection, reset: () -> Unit) {
  val detail = context.detail.collectAsStateWithLifecycle().value
  val session = context.session
  val back = context.backAction(detail)
  NavDisplay(
    backStack = listOfNotNull(Route.List, detail?.let { Route.Detail(it) }),
    onBack = back,
    entryProvider = { route ->
      NavEntry(route) {
        when (route) {
          Route.List -> Checklist(session.state.order.mapNotNull { session.state[it] }, context::show, reset)
          is Route.Detail -> {
            ItemDetail(route.child, connection, context.backAction(route.child))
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
private fun ItemDetail(detail: ItemUIContext, connection: DemoConnection, back: () -> Unit) {
  val item = detail.item
  val status by item.saveState.collectAsStateWithLifecycle()
  val enabled = status != SaveState.Saving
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
    LazyColumn(Modifier.padding(padding)) {
      item {
        ListItem(
          headlineContent = { Text("Completed") },
          trailingContent = { Switch(checked = completed, enabled = enabled, onCheckedChange = null) },
          modifier = Modifier.testTag("item.completed")
            .toggleable(value = completed, enabled = enabled, role = Role.Switch, onValueChange = detail::update),
        )
      }
      item {
        when (status) {
          SaveState.Saving -> Text("Saving", Modifier.padding(16.dp))
          is SaveState.Failed -> TextButton(onClick = detail::retry, modifier = Modifier.testTag("item.retry")) {
            Text("Couldn’t save. Retry")
          }
          SaveState.Idle -> Unit
        }
      }
      item {
        ListItem(
          headlineContent = { Text("Simulate offline") },
          supportingContent = { Text("Demo connection") },
          trailingContent = { Switch(checked = connection.offline, onCheckedChange = null) },
          modifier = Modifier.testTag("item.offline")
            .toggleable(value = connection.offline, role = Role.Switch) { connection.offline = it },
        )
      }
    }
  }
}
