package dev.example.contextstarter.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@JvmInline
value class ItemId(val raw: String)

class ItemModel internal constructor(val id: ItemId, val title: String) {
  private val completed = MutableStateFlow(false)
  val isCompleted = completed.asStateFlow()

  internal fun update(value: Boolean) {
    completed.value = value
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
