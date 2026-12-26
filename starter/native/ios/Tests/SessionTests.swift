@testable import ContextStarter
import ContextStarterService
import Foundation
import Testing

@MainActor
struct SessionTests {
  let root = URL.temporaryDirectory.appending(path: UUID().uuidString)
  let read = ItemID("read")
  let walk = ItemID("walk")

  private func active(_ coordinator: SessionCoordinator) throws -> SessionContext {
    guard case .active(let session) = coordinator.phase else {
      throw TestError.unexpectedPhase
    }
    return session
  }

  private func failure(_ coordinator: SessionCoordinator) throws -> SessionCoordinator.Failure {
    guard case .failed(let reason) = coordinator.phase else {
      throw TestError.unexpectedPhase
    }
    return reason
  }

  private enum TestError: Error { case unexpectedPhase, timeout }

  private func wait(until condition: () -> Bool) async throws {
    let deadline = ContinuousClock.now + .seconds(5)
    while !condition() {
      if ContinuousClock.now >= deadline {
        throw TestError.timeout
      }
      await Task.yield()
    }
  }

  @Test func windowOwnsPresentationAndRejectsLateBack() async throws {
    defer { try? FileManager.default.removeItem(at: root) }
    let coordinator = SessionCoordinator(root: root)
    await coordinator.start()
    let session = try active(coordinator)
    let app = AppUIContext()
    let other = AppUIContext()
    app.bind(session)
    other.bind(session)
    let window = try #require(app.current)
    window.show(read)
    let original = try #require(window.detail)
    #expect(original.item === other.current?.session.state[read])
    #expect(other.current?.detail == nil)
    app.bind(session)
    app.send(.openItem(ItemID("unknown")), for: session.generation)
    #expect(window.detail === original)
    app.send(.openItem(walk), for: session.generation)
    #expect(window.detail?.item.typedID == walk)
    window.show(read)
    let reopened = try #require(window.detail)
    window.commitPop(from: original)
    original.update(true)
    #expect(window.detail === reopened)
    #expect(reopened.item.saveState == .idle)
    window.commitPop(from: reopened)
    #expect(window.detail == nil)
    reopened.update(true)
    #expect(!reopened.item.isCompleted)
    #expect(reopened.item.saveState == .idle)
  }

  @Test func saveSurvivesPopAndSerializesPerItem() async throws {
    defer { try? FileManager.default.removeItem(at: root) }
    var release: CheckedContinuation<Void, Never>?
    let coordinator = SessionCoordinator(root: root) { id, _ in
      if id == read {
        await withCheckedContinuation { release = $0 }
      }
    }
    await coordinator.start()
    let session = try active(coordinator)
    let window = SessionUIContext(session: session)
    window.show(read)
    let child = try #require(window.detail)
    child.update(true)
    window.commitPop(from: child)
    #expect(child.item.saveState == .saving)
    #expect(!session.setCompleted(false, for: read))
    #expect(!session.setCompleted(true, for: ItemID("unknown")))
    #expect(session.setCompleted(true, for: walk))
    try await wait { release != nil && session.state[walk]?.isCompleted == true }
    #expect(!child.item.isCompleted)
    release?.resume()
    try await wait { child.item.saveState == .idle }
    #expect(child.item.isCompleted)
  }

  @Test func retryAndCancellation() async throws {
    defer { try? FileManager.default.removeItem(at: root) }
    var attempts = 0
    let coordinator = SessionCoordinator(root: root) { _, _ in
      attempts += 1
      if attempts == 1 {
        throw URLError(.notConnectedToInternet)
      }
      if attempts == 3 {
        throw CancellationError()
      }
    }
    await coordinator.start()
    let window = SessionUIContext(session: try active(coordinator))
    window.show(read)
    let child = try #require(window.detail)
    child.update(true)
    try await wait { child.item.saveState == .failed(true) }
    #expect(!child.item.isCompleted)
    child.retry()
    try await wait { child.item.isCompleted }
    child.update(false)
    try await wait { child.item.saveState == .idle }
    #expect(child.item.isCompleted)
    #expect(attempts == 3)
  }

  @Test(arguments: [false, true])
  func retirementRejectsStaleActions(throwsLate: Bool) async throws {
    defer { try? FileManager.default.removeItem(at: root) }
    var started = false
    var cancelled = false
    let coordinator = SessionCoordinator(root: root) { _, _ in
      started = true
      while !Task.isCancelled { await Task.yield() }
      cancelled = true
      if throwsLate {
        throw URLError(.timedOut)
      }
    }
    await coordinator.start()
    let old = try active(coordinator)
    let app = AppUIContext()
    app.bind(old)
    let window = try #require(app.current)
    window.show(read)
    let child = try #require(window.detail)
    child.update(true)
    try await wait { started }
    await coordinator.replace(old)
    await coordinator.replace(old)
    let fresh = try active(coordinator)
    app.bind(fresh)
    #expect(cancelled)
    #expect(window.detail == nil)
    #expect(old.generation != fresh.generation)
    #expect(old.state[read] !== fresh.state[read])
    #expect(!old.setCompleted(true, for: read))
    #expect(!child.item.isCompleted)
    #expect(child.item.saveState == .idle)
    #expect(fresh.state[read]?.isCompleted == false)
    app.send(.openItem(read), for: old.generation)
    #expect(app.current?.detail == nil)
  }

  @Test func retryMustMatchCurrentAttempt() async throws {
    defer { try? FileManager.default.removeItem(at: root) }
    try Data().write(to: root)
    let coordinator = SessionCoordinator(root: root)
    await coordinator.start()
    let first = try failure(coordinator)
    #expect(first.reason == .storage)
    await coordinator.retry(first)
    let second = try failure(coordinator)
    #expect(second.attempt != first.attempt)
    try FileManager.default.removeItem(at: root)
    await coordinator.start()
    await coordinator.retry(first)
    #expect(try failure(coordinator).attempt == second.attempt)
    await coordinator.retry(second)
    #expect(try active(coordinator).isActive)
  }

  @Test func unreadableDataIsPreserved() async throws {
    defer { try? FileManager.default.removeItem(at: root) }
    let dir = root.appending(path: UUID().uuidString)
    try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
    let file = dir.appending(path: "container.json")
    let bytes = Data("invalid".utf8)
    try bytes.write(to: file)
    let coordinator = SessionCoordinator(root: root)
    await coordinator.start()
    let blocked = try failure(coordinator)
    #expect(blocked.reason == .unreadable)
    #expect(!blocked.canRetry)
    await coordinator.retry(blocked)
    #expect(try failure(coordinator).attempt == blocked.attempt)
    #expect(try Data(contentsOf: file) == bytes)
  }

  @Test func retirementFailureDoesNotReactivateOldSession() async throws {
    defer { try? FileManager.default.removeItem(at: root) }
    let coordinator = SessionCoordinator(root: root)
    await coordinator.start()
    let old = try active(coordinator)
    let files = FileManager.default
    let dir = try #require(files.contentsOfDirectory(at: root, includingPropertiesForKeys: nil).first)
    let moved = root.appending(path: "moved")
    try files.moveItem(at: dir, to: moved)
    await coordinator.replace(old)
    let failed = try failure(coordinator)
    #expect(failed.reason == .retirement)
    #expect(!old.isActive)
    try files.moveItem(at: moved, to: dir)
    await coordinator.retry(failed)
    #expect(try active(coordinator).generation != old.generation)
  }

  @Test func retirementDefersRemovalUntilRelaunch() async throws {
    defer { try? FileManager.default.removeItem(at: root) }
    let coordinator = SessionCoordinator(root: root)
    await coordinator.start()
    let files = FileManager.default
    let original = try #require(files.contentsOfDirectory(at: root, includingPropertiesForKeys: nil).first)
    await coordinator.replace(try active(coordinator))
    let replacement = try active(coordinator)
    #expect(files.fileExists(atPath: original.path))
    let reopened = SessionCoordinator(root: root)
    await reopened.start()
    #expect(try active(reopened).generation != replacement.generation)
    #expect(!files.fileExists(atPath: original.path))
    #expect(try files.contentsOfDirectory(atPath: root.path).count == 1)
  }

  @Test func ambiguousInventoryPreservesBothContainers() async throws {
    defer { try? FileManager.default.removeItem(at: root) }
    let coordinator = SessionCoordinator(root: root)
    await coordinator.start()
    let files = FileManager.default
    let original = try #require(files.contentsOfDirectory(at: root, includingPropertiesForKeys: nil).first)
    let copy = root.appending(path: UUID().uuidString)
    try files.copyItem(at: original, to: copy)
    let reopened = SessionCoordinator(root: root)
    await reopened.start()
    let blocked = try failure(reopened)
    #expect(blocked.reason == .multiple)
    #expect(!blocked.canRetry)
    #expect(try files.contentsOfDirectory(atPath: root.path).count == 2)
  }
}
