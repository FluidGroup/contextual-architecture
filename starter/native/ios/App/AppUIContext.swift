import ContextStarterService
import Foundation
import Observation

enum UIIntent {
  case openItem(ItemID)
}

@MainActor @Observable
final class AppUIContext {
  private(set) var current: SessionUIContext?

  func bind(_ session: SessionContext?) {
    guard current?.session !== session else {
      return
    }
    current?.close()
    current = session.flatMap { $0.isActive ? SessionUIContext(session: $0) : nil }
  }

  func send(_ intent: UIIntent, for generation: UUID) {
    guard let current, current.session.generation == generation else {
      return
    }
    switch intent {
    case .openItem(let id):
      current.show(id)
    }
  }
}
