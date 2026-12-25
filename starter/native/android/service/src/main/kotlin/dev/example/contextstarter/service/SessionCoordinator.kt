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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private object EnvironmentCodec : ConfigurationCodec<String> {
  override fun encode(configuration: String) = configuration.encodeToByteArray()
  override fun decode(bytes: ByteArray) = bytes.decodeToString(throwOnInvalidSequence = true)
}

private class EnvironmentContainer(context: ContainerContext<String>) : ContainerInstance {
  val session = SessionContext(context)
}

class SessionCoordinator(context: Context, root: File = context.filesDir.resolve("Sessions")) {
  sealed interface Phase {
    data object Idle : Phase
    data object Loading : Phase
    data class Active(val session: SessionContext) : Phase
    data object Failed : Phase
  }

  private val current = MutableStateFlow<Phase>(Phase.Idle)
  val phase = current.asStateFlow()
  private val runtime = ContainerRuntime(
    context, "dev.example.contextstarter", EnvironmentCodec, root, ::EnvironmentContainer,
  )
  private var retiring: UUID? = null

  suspend fun start() = withContext(Dispatchers.Main.immediate) {
    when (current.value) {
      Phase.Loading, is Phase.Active -> return@withContext
      Phase.Idle, Phase.Failed -> current.value = Phase.Loading
    }
    try {
      val report = runtime.bootstrap()
      if (report.unreadable.isNotEmpty() || report.removalFailures.isNotEmpty()) {
        current.value = Phase.Failed
        return@withContext
      }
      retiring?.let {
        runtime.retire(it)
        retiring = null
      }
      val entries = runtime.entries.value
      if (entries.size > 1 || entries.any { it.configuration != "local" }) {
        current.value = Phase.Failed
        return@withContext
      }
      val entry = entries.singleOrNull() ?: runtime.create("local")
      current.value = Phase.Active(runtime.instance(entry.id).session)
    } catch (e: CancellationException) {
      current.value = Phase.Failed
      throw e
    } catch (e: Exception) {
      current.value = Phase.Failed
    }
  }

  suspend fun replace(session: SessionContext) = withContext(Dispatchers.Main.immediate) {
    if ((current.value as? Phase.Active)?.session !== session) return@withContext
    session.invalidate()
    retiring = session.container.id
    current.value = Phase.Idle
    start()
  }
}
