package dev.example.contextstarter.service

import android.os.Looper
import io.vergegroup.containerization.ContainerContext
import java.util.UUID

internal fun requireMainThread() {
  check(Looper.myLooper() === Looper.getMainLooper()) { "Expected main thread, got ${Thread.currentThread().name}" }
}

class SessionContext internal constructor(
  internal val container: ContainerContext<String>,
  internal val save: SaveItem,
) {
  val generation: UUID = UUID.randomUUID()
  val state = SessionState()
  var isActive = true
    private set

  internal fun invalidate() {
    requireMainThread()
    isActive = false
    for (id in state.order) {
      val item = state[id] ?: continue
      if (item.saveState.value == ItemModel.SaveState.Saving) item.finish(ItemModel.SaveState.Idle)
    }
  }
}
