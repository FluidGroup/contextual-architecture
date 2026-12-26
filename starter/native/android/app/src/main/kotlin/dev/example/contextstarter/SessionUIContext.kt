package dev.example.contextstarter

import dev.example.contextstarter.service.ItemId
import dev.example.contextstarter.service.ItemModel
import dev.example.contextstarter.service.SessionContext
import dev.example.contextstarter.service.operations.setCompleted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class SessionUIContext(val session: SessionContext) {
  private val selection = MutableStateFlow<ItemUIContext?>(null)
  val detail = selection.asStateFlow()
  private var closed = false

  fun show(id: ItemId) {
    requireMainThread()
    if (closed || !session.isActive) return
    val item = session.state[id] ?: return
    if (selection.value?.item === item) return
    selection.value?.close()
    selection.value = ItemUIContext(session, item)
  }

  // Bind to this presentation even if the same item is opened again.
  fun backAction(previous: ItemUIContext?): () -> Unit = {
    requireMainThread()
    if (session.isActive && previous != null && selection.value === previous) {
      previous.close()
      selection.value = null
    }
  }

  fun close() {
    requireMainThread()
    closed = true
    selection.value?.close()
    selection.value = null
  }
}

internal class ItemUIContext(private val session: SessionContext, val item: ItemModel) {
  private var closed = false

  fun close() {
    requireMainThread()
    closed = true
  }

  fun update(completed: Boolean) {
    requireMainThread()
    if (!closed) session.setCompleted(completed, item.id)
  }

  fun retry() {
    requireMainThread()
    val failure = item.saveState.value as? ItemModel.SaveState.Failed ?: return
    update(failure.requested)
  }
}
