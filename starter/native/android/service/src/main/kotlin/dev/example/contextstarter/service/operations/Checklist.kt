package dev.example.contextstarter.service.operations

import dev.example.contextstarter.service.ItemId
import dev.example.contextstarter.service.ItemModel.SaveState
import dev.example.contextstarter.service.SessionContext
import dev.example.contextstarter.service.requireMainThread
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive

fun SessionContext.setCompleted(completed: Boolean, id: ItemId): Boolean {
  requireMainThread()
  if (!isActive) return false
  val item = state[id] ?: return false
  if (item.saveState.value == SaveState.Saving) return false
  return container.ifActive {
    item.begin()
    container.task {
      try {
        save(id, completed)
        ensureActive()
        if (this@setCompleted.isActive) container.ifActive { item.finish(SaveState.Idle, completed) }
      } catch (e: CancellationException) {
        if (this@setCompleted.isActive) container.ifActive { item.finish(SaveState.Idle) }
        throw e
      } catch (e: Exception) {
        if (this@setCompleted.isActive) container.ifActive { item.finish(SaveState.Failed(completed)) }
      }
    }
    true
  } ?: false
}
