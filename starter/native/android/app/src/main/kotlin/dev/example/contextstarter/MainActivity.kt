package dev.example.contextstarter

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.example.contextstarter.service.SessionContext
import dev.example.contextstarter.service.SessionCoordinator
import dev.example.contextstarter.service.SessionCoordinator.Phase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StarterApplication : Application() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  val sessions by lazy { SessionCoordinator(this) }

  fun start() = scope.launch { sessions.start() }
  fun reset(session: SessionContext) = scope.launch { sessions.replace(session) }
}

internal class WindowModel(app: Application) : AndroidViewModel(app) {
  private val runtime = app as StarterApplication

  sealed interface Screen {
    data object Loading : Screen
    data object Failed : Screen
    class Ready(val context: SessionUIContext) : Screen
  }

  val screen = runtime.sessions.phase.map {
    when (it) {
      Phase.Idle, Phase.Loading -> Screen.Loading
      Phase.Failed -> Screen.Failed
      is Phase.Active -> Screen.Ready(SessionUIContext(it.session))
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
              WindowModel.Screen.Failed -> Button(
                onClick = { runtime.start() }, modifier = Modifier.safeDrawingPadding(),
              ) { Text("Couldn’t open the session. Retry") }
              is WindowModel.Screen.Ready -> key(current.context.session.generation) {
                ChecklistScreen(current.context) { runtime.reset(current.context.session) }
              }
            }
          }
        }
      }
    }
  }
}
