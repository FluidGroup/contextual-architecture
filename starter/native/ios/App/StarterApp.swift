import ContextStarterService
import SwiftUI

@MainActor @Observable
final class DemoConnection {
  var offline = false

  func save(_: ItemID, _: Bool) async throws {
    await Task.yield()
    if offline {
      throw URLError(.notConnectedToInternet)
    }
  }
}

@main
struct StarterApp: App {
  private let connection: DemoConnection
  private let coordinator: SessionCoordinator

  init() {
    let demo = DemoConnection()
    connection = demo
    coordinator = SessionCoordinator(save: demo.save)
  }

  var body: some Scene {
    WindowGroup {
      WindowRoot(coordinator: coordinator, connection: connection)
    }
  }
}

private struct WindowRoot: View {
  let coordinator: SessionCoordinator
  let connection: DemoConnection
  @State private var app = AppUIContext()

  private var active: SessionContext? {
    guard case .active(let session) = coordinator.phase else {
      return nil
    }
    return session
  }

  var body: some View {
    Group {
      if case .failed(let failure) = coordinator.phase {
        ContentUnavailableView {
          Label("Couldn’t open the session", systemImage: "exclamationmark.triangle")
        } description: {
          Text(failure.reason.message)
        } actions: {
          if failure.canRetry {
            Button("Retry") { Task { await coordinator.retry(failure) } }
          }
        }
      } else if let context = app.current, context.session === active {
        ChecklistView(context: context, connection: connection) {
          Task { await coordinator.replace(context.session) }
        }
        .id(context.session.generation)
      } else {
        ProgressView()
      }
    }
    .onChange(of: active?.generation, initial: true) { app.bind(active) }
    .task { await coordinator.start() }
  }
}

private extension SessionCoordinator.Failure.Reason {
  var message: String {
    switch self {
    case .unreadable: "Session metadata is unreadable. Contact support before changing local data."
    case .multiple: "Multiple sessions found. Contact support to identify the right one."
    case .unsupported: "Unknown environment. Check the app version or contact support."
    case .cleanup: "Couldn’t clean up a retired session. Check available storage."
    case .retirement: "Couldn’t finish closing the previous session."
    case .storage: "Couldn’t access session storage. Check available storage."
    }
  }
}
