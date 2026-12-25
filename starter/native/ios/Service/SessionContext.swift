import Containerization
import Foundation

@MainActor
public final class SessionContext {
  public let generation = UUID()
  public let state = SessionState()
  public private(set) var isActive = true
  let container: ContainerContext<String>

  init(_ container: ContainerContext<String>) {
    self.container = container
  }

  func invalidate() {
    isActive = false
  }
}
