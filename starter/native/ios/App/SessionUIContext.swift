import ContextStarterService
import Observation

@MainActor @Observable
final class SessionUIContext {
  let session: SessionContext
  private(set) var detail: ItemUIContext?
  private var closed = false

  init(session: SessionContext) {
    self.session = session
  }

  func show(_ id: ItemID) {
    guard !closed, session.isActive, let item = session.state[id], detail?.item !== item else {
      return
    }
    detail?.close()
    detail = ItemUIContext(session: session, item: item)
  }

  func commitPop(from previous: ItemUIContext) {
    guard session.isActive, detail === previous else {
      return
    }
    previous.close()
    detail = nil
  }

  func close() {
    closed = true
    detail?.close()
    detail = nil
  }
}

@MainActor
final class ItemUIContext {
  let item: ItemModel
  private let session: SessionContext
  private var closed = false

  fileprivate init(session: SessionContext, item: ItemModel) {
    self.session = session
    self.item = item
  }

  fileprivate func close() {
    closed = true
  }

  func update(_ completed: Bool) {
    guard !closed else {
      return
    }
    session.setCompleted(completed, for: item.typedID)
  }

  func retry() {
    guard case .failed(let requested) = item.saveState else {
      return
    }
    update(requested)
  }
}
