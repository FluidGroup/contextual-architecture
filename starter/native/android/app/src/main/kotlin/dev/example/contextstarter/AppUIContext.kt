package dev.example.contextstarter

import android.os.Looper
import dev.example.contextstarter.service.ItemId
import dev.example.contextstarter.service.SessionContext
import java.util.UUID

internal fun requireMainThread() {
  check(Looper.myLooper() === Looper.getMainLooper()) { "Expected main thread, got ${Thread.currentThread().name}" }
}

internal sealed interface UIIntent {
  data class OpenItem(val id: ItemId) : UIIntent
}

internal class AppUIContext {
  var current: SessionUIContext? = null
    private set

  fun bind(session: SessionContext?) {
    requireMainThread()
    if (current?.session === session) return
    current?.close()
    current = session?.takeIf { it.isActive }?.let(::SessionUIContext)
  }

  fun send(intent: UIIntent, generation: UUID) {
    requireMainThread()
    val target = current?.takeIf { it.session.generation == generation } ?: return
    when (intent) {
      is UIIntent.OpenItem -> target.show(intent.id)
    }
  }
}
