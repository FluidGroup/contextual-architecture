package dev.example.contextstarter

import dev.example.contextstarter.service.ItemId
import dev.example.contextstarter.service.SessionContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal sealed interface UIIntent {
  data class OpenItem(val id: ItemId) : UIIntent
}

internal class SessionUIContext(val session: SessionContext) {
  private val history = MutableStateFlow<List<ItemId>>(emptyList())
  val path = history.asStateFlow()

  fun show(id: ItemId) {
    if (!session.isActive || session.state[id] == null) return
    history.value = listOf(id)
  }

  fun send(intent: UIIntent) {
    when (intent) {
      is UIIntent.OpenItem -> show(intent.id)
    }
  }

  fun commitPop(previous: List<ItemId>) {
    if (session.isActive && previous.isNotEmpty()) {
      history.compareAndSet(previous, previous.dropLast(1))
    }
  }
}
