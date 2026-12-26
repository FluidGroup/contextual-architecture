import ContextStarterService
import ContextStarterUI
import SwiftUI

struct ChecklistView: View {
  let context: SessionUIContext
  @Bindable var connection: DemoConnection
  let reset: () -> Void

  var body: some View {
    let detail = context.detail
    let session = context.session
    NavigationStack(path: Binding<[ItemID]>(
      get: { context.detail.map { [$0.item.typedID] } ?? [] },
      set: { updated in
        if let detail, updated.isEmpty {
          context.commitPop(from: detail)
        } else if detail == nil, context.detail == nil, updated.count == 1, let id = updated.first {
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
        if let current = context.detail, current.item.typedID == id {
          ItemDetail(detail: current, connection: connection)
        }
      }
    }
  }
}

private struct ItemDetail: View {
  let detail: ItemUIContext
  @Bindable var connection: DemoConnection

  var body: some View {
    let item = detail.item
    Form {
      Toggle("Completed", isOn: Binding(get: { item.isCompleted }, set: detail.update))
        .disabled(item.saveState == .saving)
        .accessibilityIdentifier("item.completed")
      switch item.saveState {
      case .saving:
        ProgressView("Saving")
      case .failed:
        Button("Couldn’t save. Retry", action: detail.retry)
          .accessibilityIdentifier("item.retry")
      case .idle:
        EmptyView()
      }
      Section("Demo connection") {
        Toggle("Simulate offline", isOn: $connection.offline)
          .accessibilityIdentifier("item.offline")
      }
    }
    .navigationTitle(item.title)
  }
}
