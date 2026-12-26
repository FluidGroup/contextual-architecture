package dev.example.contextstarter

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.example.contextstarter.service.ItemId
import dev.example.contextstarter.service.SessionContext
import dev.example.contextstarter.service.SessionCoordinator
import dev.example.contextstarter.service.SessionCoordinator.Phase
import dev.example.contextstarter.service.SessionCoordinator.Reason
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

internal class DemoConnection {
  var offline by mutableStateOf(false)

  suspend fun save(id: ItemId, completed: Boolean) {
    yield()
    if (offline) throw IOException("Demo connection offline")
  }
}

private val Reason.message: String
  get() = when (this) {
    Reason.Unreadable -> "Session metadata is unreadable. Contact support before changing local data."
    Reason.Multiple -> "Multiple sessions found. Contact support to identify the right one."
    Reason.Unsupported -> "Unknown environment. Check the app version or contact support."
    Reason.Cleanup -> "Couldn’t clean up a retired session. Check available storage."
    Reason.Retirement -> "Couldn’t finish closing the previous session."
    Reason.Storage -> "Couldn’t access session storage. Check available storage."
  }

class StarterApplication : Application() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  internal val connection = DemoConnection()
  val sessions by lazy { SessionCoordinator(this, save = connection::save) }

  fun retry(failure: Phase.Failed) = scope.launch { sessions.retry(failure) }

  fun start() = scope.launch { sessions.start() }
  fun reset(session: SessionContext) = scope.launch { sessions.replace(session) }
}

internal class WindowModel(app: Application) : AndroidViewModel(app) {
  private val runtime = app as StarterApplication

  sealed interface Screen {
    data object Loading : Screen
    class Failed(val failure: Phase.Failed) : Screen
    class Ready(val context: SessionUIContext) : Screen
  }

  val appUI = AppUIContext()

  override fun onCleared() {
    appUI.bind(null)
  }

  val screen = runtime.sessions.phase.map {
    appUI.bind((it as? Phase.Active)?.session)
    when (it) {
      Phase.Idle, Phase.Loading -> Screen.Loading
      is Phase.Failed -> Screen.Failed(it)
      is Phase.Active -> Screen.Ready(checkNotNull(appUI.current))
    }
  }.stateIn(viewModelScope, SharingStarted.Eagerly, Screen.Loading)

  init {
    runtime.start()
  }
}

class MainActivity : ComponentActivity() {
  private val model by viewModels<WindowModel>()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val runtime = application as StarterApplication
    setContent {
      MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
          val screen by model.screen.collectAsStateWithLifecycle()
          Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (val current = screen) {
              WindowModel.Screen.Loading -> CircularProgressIndicator()
              is WindowModel.Screen.Failed -> Column(Modifier.safeDrawingPadding()) {
                val failure = current.failure
                Text("Couldn’t open the session")
                Text(failure.reason.message)
                if (failure.reason.canRetry) {
                  Button(onClick = { runtime.retry(failure) }) { Text("Retry") }
                }
              }
              is WindowModel.Screen.Ready -> key(current.context.session.generation) {
                ChecklistScreen(current.context, runtime.connection) { runtime.reset(current.context.session) }
              }
            }
          }
        }
      }
    }
  }
}
