import ContextStarterService
import ContextStarterUI
import SwiftUI

struct ChecklistView: View {
  @State private var context: SessionUIContext
  private let reset: () -> Void

  init(session: SessionContext, reset: @escaping () -> Void) {
    _context = State(initialValue: SessionUIContext(session: session))
    self.reset = reset
  }

  var body: some View {
    let path = context.path
    let session = context.session
    NavigationStack(path: Binding(
      get: { context.path },
      set: { updated in
        if updated.isEmpty {
          context.commitPop(from: path)
        } else if path.isEmpty, updated.count == 1, let id = updated.first {
          context.show(id)
        }
      }
    )) {
      List {
        let items = session.state.order.compactMap { session.state[$0] }
        let count = items.filter(\.isCompleted).count
        Section {
          ForEach(items, id: \.typedID) { item in
            NavigationLink(value: item.typedID) {
              ChecklistRow(title: item.title, completed: item.isCompleted)
            }
            .accessibilityIdentifier("items.row." + item.typedID.raw)
          }
        } header: {
          Text("\(count) of \(items.count) completed")
            .textCase(nil)
            .accessibilityIdentifier("items.progress")
        }
      }
      .navigationTitle("Checklist")
      .toolbar {
        Button("Reset", action: reset)
          .accessibilityIdentifier("items.reset")
      }
      .navigationDestination(for: ItemID.self) { id in
        if let item = session.state[id] {
          Form {
            Toggle("Completed", isOn: Binding(
              get: { item.isCompleted },
              set: { session.setCompleted($0, for: id) }
            ))
            .accessibilityIdentifier("item.completed")
          }
          .navigationTitle(item.title)
        }
      }
    }
  }
}
