package dev.example.contextstarter.service.operations

import dev.example.contextstarter.service.ItemId
import dev.example.contextstarter.service.SessionContext

fun SessionContext.setCompleted(completed: Boolean, id: ItemId): Boolean {
  if (!isActive) return false
  val item = state[id] ?: return false
  return container.ifActive {
    item.update(completed)
    true
  } ?: false
}
