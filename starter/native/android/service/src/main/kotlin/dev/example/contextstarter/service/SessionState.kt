package dev.example.contextstarter.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@JvmInline
value class ItemId(val raw: String)

class ItemModel internal constructor(val id: ItemId, val title: String) {
  sealed interface SaveState {
    data object Idle : SaveState
    data object Saving : SaveState
    data class Failed(val requested: Boolean) : SaveState
  }

  private val status = MutableStateFlow<SaveState>(SaveState.Idle)
  val saveState = status.asStateFlow()
  private val completed = MutableStateFlow(false)
  val isCompleted = completed.asStateFlow()

  internal fun begin() {
    status.value = SaveState.Saving
  }

  internal fun finish(result: SaveState, value: Boolean? = null) {
    if (value != null) completed.value = value
    status.value = result
  }
}

class SessionState internal constructor() {
  private val items = listOf(
    ItemModel(ItemId("read"), "Read a chapter"),
    ItemModel(ItemId("walk"), "Take a walk"),
  ).associateBy { it.id }

  val order = items.keys.toList()

  operator fun get(id: ItemId): ItemModel? = items[id]
}
