package dev.example.contextstarter.service

import android.content.Context
import io.vergegroup.containerization.ConfigurationCodec
import io.vergegroup.containerization.ContainerContext
import io.vergegroup.containerization.ContainerInstance
import io.vergegroup.containerization.ContainerRuntime
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private object EnvironmentCodec : ConfigurationCodec<String> {
  override fun encode(configuration: String) = configuration.encodeToByteArray()
  override fun decode(bytes: ByteArray) = bytes.decodeToString(throwOnInvalidSequence = true)
}

typealias SaveItem = suspend (ItemId, Boolean) -> Unit

private class EnvironmentContainer(context: ContainerContext<String>, save: SaveItem) : ContainerInstance {
  val session = SessionContext(context, save)
}

class SessionCoordinator(
  context: Context,
  root: File = context.filesDir.resolve("Sessions"),
  save: SaveItem = { _, _ -> yield() },
) {
  enum class Reason(val canRetry: Boolean) {
    Unreadable(false), Multiple(false), Unsupported(false), Cleanup(true), Retirement(true), Storage(true)
  }

  sealed interface Phase {
    data object Idle : Phase
    data object Loading : Phase
    data class Active(val session: SessionContext) : Phase
    class Failed(val reason: Reason) : Phase
  }

  private val current = MutableStateFlow<Phase>(Phase.Idle)
  val phase = current.asStateFlow()
  private val runtime = ContainerRuntime(
    context, "dev.example.contextstarter", EnvironmentCodec, root, { EnvironmentContainer(it, save) },
  )
  private var retiring: UUID? = null

  suspend fun start() = withContext(Dispatchers.Main.immediate) {
    if (current.value == Phase.Idle) open()
  }

  suspend fun retry(failure: Phase.Failed) = withContext(Dispatchers.Main.immediate) {
    if (current.value === failure && failure.reason.canRetry) open()
  }

  suspend fun replace(session: SessionContext) = withContext(Dispatchers.Main.immediate) {
    if ((current.value as? Phase.Active)?.session !== session) return@withContext
    session.invalidate()
    retiring = session.container.id
    open()
  }

  private suspend fun open() {
    current.value = Phase.Loading
    try {
      retiring?.let {
        runtime.retire(it)
        retiring = null
      }
      val report = runtime.bootstrap()
      if (report.unreadable.isNotEmpty()) return fail(Reason.Unreadable)
      if (report.removalFailures.isNotEmpty()) return fail(Reason.Cleanup)
      val entries = runtime.entries.value
      if (entries.size > 1) return fail(Reason.Multiple)
      val entry = entries.singleOrNull() ?: runtime.create("local")
      if (entry.configuration != "local") return fail(Reason.Unsupported)
      current.value = Phase.Active(runtime.instance(entry.id).session)
    } catch (e: CancellationException) {
      fail(if (retiring == null) Reason.Storage else Reason.Retirement)
      throw e
    } catch (e: Exception) {
      fail(if (retiring == null) Reason.Storage else Reason.Retirement)
    }
  }

  private fun fail(reason: Reason) {
    current.value = Phase.Failed(reason)
  }
}
