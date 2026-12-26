import StateGraph
import StateGraphNormalization

public typealias ItemID = ItemModel.TypedID

@MainActor
public final class ItemModel: TypedIdentifiable {
  public enum SaveState: Equatable, Sendable {
    case idle, saving, failed(Bool)
  }

  @GraphStored public internal(set) var saveState: SaveState = .idle
  public typealias TypedIdentifierRawValue = String
  public nonisolated let typedID: ItemID
  public let title: String
  @GraphStored public internal(set) var isCompleted = false

  init(_ id: String, _ title: String) {
    typedID = ItemID(id)
    self.title = title
  }
}

@MainActor
public final class SessionState {
  private var items = EntityStore<ItemModel>()
  public let order: [ItemID]

  init() {
    let seed = [ItemModel("read", "Read a chapter"), ItemModel("walk", "Take a walk")]
    order = seed.map(\.typedID)
    items.add(seed)
  }

  public subscript(_ id: ItemID) -> ItemModel? { items[id] }
}
