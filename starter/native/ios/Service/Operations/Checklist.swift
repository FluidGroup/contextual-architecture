extension SessionContext {
  @discardableResult
  public func setCompleted(_ completed: Bool, for id: ItemID) -> Bool {
    guard isActive, let item = state[id] else {
      return false
    }
    return container.ifActive {
      item.isCompleted = completed
      return true
    } ?? false
  }
}
