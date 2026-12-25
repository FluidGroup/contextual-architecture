package dev.example.contextstarter.service

import io.vergegroup.containerization.ContainerContext
import java.util.UUID

class SessionContext internal constructor(internal val container: ContainerContext<String>) {
  val generation: UUID = UUID.randomUUID()
  val state = SessionState()
  var isActive = true
    private set

  internal fun invalidate() {
    isActive = false
  }
}
