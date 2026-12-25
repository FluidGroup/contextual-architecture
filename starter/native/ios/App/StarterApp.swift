import ContextStarterService
import SwiftUI

@main
struct StarterApp: App {
  @State private var coordinator = SessionCoordinator()

  var body: some Scene {
    WindowGroup {
      Group {
        switch coordinator.phase {
        case .idle, .loading:
          ProgressView()
        case .failed:
          ContentUnavailableView {
            Label("Couldn’t open the session", systemImage: "exclamationmark.triangle")
          } actions: {
            Button("Retry") { Task { await coordinator.start() } }
          }
        case .active(let session):
          ChecklistView(session: session) {
            Task { await coordinator.replace(session) }
          }
          .id(session.generation)
        }
      }
      .task { await coordinator.start() }
    }
  }
}
