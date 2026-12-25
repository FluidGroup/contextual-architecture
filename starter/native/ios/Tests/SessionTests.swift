@testable import ContextStarter
import ContextStarterService
import Foundation
import Testing

@MainActor
struct SessionTests {
  @Test func sharedModelAndIsolatedNavigation() async throws {
    let root = URL.temporaryDirectory.appending(path: UUID().uuidString)
    defer { try? FileManager.default.removeItem(at: root) }
    let coordinator = SessionCoordinator(root: root)
    await coordinator.start()
    guard case .active(let session) = coordinator.phase else {
      Issue.record("Expected an active session")
      return
    }
    let first = SessionUIContext(session: session)
    let second = SessionUIContext(session: session)
    let read = ItemID("read")
    let walk = ItemID("walk")
    let model = try #require(session.state[read])
    #expect(first.session.state[read] === second.session.state[read])
    #expect(!model.isCompleted)
    #expect(session.setCompleted(true, for: read))
    #expect(model.isCompleted)
    #expect(!session.setCompleted(true, for: ItemID("unknown")))
    first.show(read)
    let previous = first.path
    first.send(.openItem(walk))
    first.commitPop(from: previous)
    first.send(.openItem(ItemID("unknown")))
    #expect(first.path == [walk])
    #expect(second.path.isEmpty)
    first.commitPop(from: [walk])
    #expect(first.path.isEmpty)
  }

  @Test func retirementRejectsStaleActions() async throws {
    let root = URL.temporaryDirectory.appending(path: UUID().uuidString)
    defer { try? FileManager.default.removeItem(at: root) }
    let coordinator = SessionCoordinator(root: root)
    await coordinator.start()
    guard case .active(let old) = coordinator.phase else {
      Issue.record("Expected an active session")
      return
    }
    let window = SessionUIContext(session: old)
    let read = ItemID("read")
    #expect(old.setCompleted(true, for: read))
    await coordinator.replace(old)
    await coordinator.replace(old)
    guard case .active(let fresh) = coordinator.phase else {
      Issue.record("Expected a new session")
      return
    }
    #expect(old.generation != fresh.generation)
    #expect(old.state[read] !== fresh.state[read])
    #expect(!old.setCompleted(false, for: read))
    #expect(old.state[read]?.isCompleted == true)
    #expect(fresh.state[read]?.isCompleted == false)
    window.send(.openItem(read))
    #expect(window.path.isEmpty)
  }
}
