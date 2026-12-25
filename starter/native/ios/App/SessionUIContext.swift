import ContextStarterService
import Observation

enum UIIntent {
  case openItem(ItemID)
}

@MainActor @Observable
final class SessionUIContext {
  let session: SessionContext
  private(set) var path: [ItemID] = []

  init(session: SessionContext) {
    self.session = session
  }

  func show(_ id: ItemID) {
    guard session.isActive, session.state[id] != nil else {
      return
    }
    path = [id]
  }

  func send(_ intent: UIIntent) {
    switch intent {
    case .openItem(let id):
      show(id)
    }
  }

  func commitPop(from previous: [ItemID]) {
    guard session.isActive, path == previous, !path.isEmpty else {
      return
    }
    path.removeLast()
  }
}
