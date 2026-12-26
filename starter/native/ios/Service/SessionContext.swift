import Containerization
import Foundation

@MainActor
public final class SessionContext {
  public let generation = UUID()
  public let state = SessionState()
  public private(set) var isActive = true
  let container: ContainerContext<String>

  let save: SaveItem

  init(_ container: ContainerContext<String>, save: @escaping SaveItem) {
    self.save = save
    self.container = container
  }

  func invalidate() {
    isActive = false
    for id in state.order where state[id]?.saveState == .saving {
      state[id]?.saveState = .idle
    }
  }
}
