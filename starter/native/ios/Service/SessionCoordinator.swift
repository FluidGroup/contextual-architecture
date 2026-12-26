import Containerization
import Foundation
import Observation

public typealias SaveItem = @MainActor (ItemID, Bool) async throws -> Void

@MainActor
private final class EnvironmentContainer: ContainerInstance {
  typealias Configuration = String
  let session: SessionContext

  init(_ context: ContainerContext<String>, save: @escaping SaveItem) {
    session = SessionContext(context, save: save)
  }
}

@MainActor @Observable
public final class SessionCoordinator {
  public struct Failure {
    public enum Reason {
      case unreadable, multiple, unsupported, cleanup, retirement, storage
    }

    public let attempt = UUID()
    public let reason: Reason

    public var canRetry: Bool {
      switch reason {
      case .cleanup, .retirement, .storage: true
      case .unreadable, .multiple, .unsupported: false
      }
    }
  }

  public enum Phase {
    case idle, loading, active(SessionContext), failed(Failure)
  }

  public private(set) var phase: Phase = .idle
  private let runtime: ContainerRuntime<EnvironmentContainer>
  private var retiring: ContainerID?

  public init(root: URL = URL.applicationSupportDirectory.appending(path: "Sessions"),
              save: @escaping SaveItem = { _, _ in await Task.yield() }) {
    runtime = ContainerRuntime(
      rootDirectory: .init(url: root), namespace: "dev.example.contextstarter",
      makeInstance: { EnvironmentContainer($0, save: save) }
    )
  }

  public func start() async {
    guard case .idle = phase else {
      return
    }
    await open()
  }

  public func retry(_ failure: Failure) async {
    guard case .failed(let current) = phase, current.attempt == failure.attempt, current.canRetry else {
      return
    }
    await open()
  }

  public func replace(_ session: SessionContext) async {
    guard case .active(let current) = phase, current === session else {
      return
    }
    session.invalidate()
    retiring = session.container.id
    await open()
  }

  private func open() async {
    phase = .loading
    do {
      if let retiring {
        try await runtime.retire(retiring)
        self.retiring = nil
      }
      let report = try await runtime.bootstrap()
      guard report.unreadable.isEmpty else {
        return fail(.unreadable)
      }
      guard report.removalFailures.isEmpty else {
        return fail(.cleanup)
      }
      guard runtime.entries.count <= 1 else {
        return fail(.multiple)
      }
      let entry: ContainerRuntime<EnvironmentContainer>.Entry
      if let existing = runtime.entries.first {
        guard existing.configuration == "local" else {
          return fail(.unsupported)
        }
        entry = existing
      } else {
        entry = try await runtime.create("local")
      }
      let container = try await runtime.instance(for: entry.id)
      phase = .active(container.session)
    } catch {
      fail(retiring == nil ? .storage : .retirement)
    }
  }

  private func fail(_ reason: Failure.Reason) {
    phase = .failed(Failure(reason: reason))
  }
}
