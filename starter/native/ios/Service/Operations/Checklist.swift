extension SessionContext {
  // Admission and completion both run on MainActor. Dismissing a detail does not cancel a save.
  @discardableResult
  public func setCompleted(_ completed: Bool, for id: ItemID) -> Bool {
    guard isActive, let item = state[id], item.saveState != .saving else {
      return false
    }
    return container.ifActive {
      item.saveState = .saving
      container.task { @MainActor [self] in
        do {
          try await save(id, completed)
          try Task.checkCancellation()
          guard isActive else {
            return
          }
          container.ifActive {
            item.isCompleted = completed
            item.saveState = .idle
          }
        } catch {
          guard isActive else {
            return
          }
          container.ifActive {
            item.saveState = error is CancellationError || Task.isCancelled ? .idle : .failed(completed)
          }
        }
      }
      return true
    } ?? false
  }
}
