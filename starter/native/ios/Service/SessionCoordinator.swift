import Containerization
import Foundation
import Observation

@MainActor
private final class EnvironmentContainer: ContainerInstance {
  typealias Configuration = String
  let session: SessionContext

  init(_ context: ContainerContext<String>) {
    session = SessionContext(context)
  }
}

@MainActor @Observable
public final class SessionCoordinator {
  public enum Phase {
    case idle, loading, active(SessionContext), failed
  }

  public private(set) var phase: Phase = .idle
  private let runtime: ContainerRuntime<EnvironmentContainer>
  private var retiring: ContainerID?

  public init(root: URL = URL.applicationSupportDirectory.appending(path: "Sessions")) {
    runtime = ContainerRuntime(
      rootDirectory: .init(url: root), namespace: "dev.example.contextstarter",
      makeInstance: EnvironmentContainer.init
    )
  }

  public func start() async {
    switch phase {
    case .loading, .active:
      return
    case .idle, .failed:
      phase = .loading
    }
    do {
      let report = try await runtime.bootstrap()
      guard report.unreadable.isEmpty, report.removalFailures.isEmpty else {
        phase = .failed
        return
      }
      if let retiring {
        try await runtime.retire(retiring)
        self.retiring = nil
      }
      guard runtime.entries.count <= 1, runtime.entries.allSatisfy({ $0.configuration == "local" }) else {
        phase = .failed
        return
      }
      let entry: ContainerRuntime<EnvironmentContainer>.Entry
      if let existing = runtime.entries.first {
        entry = existing
      } else {
        entry = try await runtime.create("local")
      }
      let container = try await runtime.instance(for: entry.id)
      phase = .active(container.session)
    } catch {
      phase = .failed
    }
  }

  public func replace(_ session: SessionContext) async {
    guard case .active(let current) = phase, current === session else {
      return
    }
    session.invalidate()
    retiring = session.container.id
    phase = .idle
    await start()
  }
}
