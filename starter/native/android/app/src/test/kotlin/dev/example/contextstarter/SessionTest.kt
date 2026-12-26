package dev.example.contextstarter

import dev.example.contextstarter.service.ItemId
import dev.example.contextstarter.service.ItemModel.SaveState
import dev.example.contextstarter.service.SaveItem
import dev.example.contextstarter.service.SessionCoordinator
import dev.example.contextstarter.service.SessionCoordinator.Phase
import dev.example.contextstarter.service.SessionCoordinator.Reason
import dev.example.contextstarter.service.operations.setCompleted
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SessionTest {
  @get:Rule val folder = TemporaryFolder()

  @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
  @After fun tearDown() = Dispatchers.resetMain()

  private val read = ItemId("read")
  private val walk = ItemId("walk")

  private fun coordinator(save: SaveItem = { _, _ -> }) =
    SessionCoordinator(RuntimeEnvironment.getApplication(), folder.root, save)

  private fun SessionCoordinator.active() = (phase.value as Phase.Active).session
  private fun SessionCoordinator.failure() = phase.value as Phase.Failed

  @Test fun windowOwnsPresentationAndRejectsLateBack() = runTest {
    val coordinator = coordinator()
    coordinator.start()
    val session = coordinator.active()
    val app = AppUIContext()
    val other = AppUIContext()
    app.bind(session)
    other.bind(session)
    val window = checkNotNull(app.current)
    window.show(read)
    val original = checkNotNull(window.detail.value)
    val back = window.backAction(original)
    assertSame(original.item, other.current?.session?.state?.get(read))
    assertNull(other.current?.detail?.value)
    app.bind(session)
    app.send(UIIntent.OpenItem(ItemId("unknown")), session.generation)
    assertSame(original, window.detail.value)
    app.send(UIIntent.OpenItem(walk), session.generation)
    assertEquals(walk, window.detail.value?.item?.id)
    window.show(read)
    val reopened = checkNotNull(window.detail.value)
    back()
    original.update(true)
    assertSame(reopened, window.detail.value)
    assertEquals(SaveState.Idle, reopened.item.saveState.value)
    window.backAction(reopened).invoke()
    assertNull(window.detail.value)
    reopened.update(true)
    assertFalse(reopened.item.isCompleted.value)
    assertEquals(SaveState.Idle, reopened.item.saveState.value)
  }

  @Test fun saveSurvivesPopAndSerializesPerItem() = runTest {
    val release = CompletableDeferred<Unit>()
    val coordinator = coordinator { id, _ -> if (id == read) release.await() }
    coordinator.start()
    val session = coordinator.active()
    val window = SessionUIContext(session)
    window.show(read)
    val child = checkNotNull(window.detail.value)
    child.update(true)
    window.backAction(child).invoke()
    assertEquals(SaveState.Saving, child.item.saveState.value)
    assertFalse(session.setCompleted(false, read))
    assertFalse(session.setCompleted(true, ItemId("unknown")))
    assertTrue(session.setCompleted(true, walk))
    runCurrent()
    assertEquals(true, session.state[walk]?.isCompleted?.value)
    assertFalse(child.item.isCompleted.value)
    release.complete(Unit)
    runCurrent()
    assertEquals(SaveState.Idle, child.item.saveState.value)
    assertTrue(child.item.isCompleted.value)
  }

  @Test fun retryAndCancellation() = runTest {
    var attempts = 0
    val coordinator = coordinator { _, _ ->
      attempts++
      if (attempts == 1) throw IOException()
      if (attempts == 3) throw CancellationException()
    }
    coordinator.start()
    val window = SessionUIContext(coordinator.active())
    window.show(read)
    val child = checkNotNull(window.detail.value)
    child.update(true)
    runCurrent()
    assertEquals(SaveState.Failed(true), child.item.saveState.value)
    assertFalse(child.item.isCompleted.value)
    child.retry()
    runCurrent()
    assertTrue(child.item.isCompleted.value)
    child.update(false)
    runCurrent()
    assertEquals(SaveState.Idle, child.item.saveState.value)
    assertTrue(child.item.isCompleted.value)
    assertEquals(3, attempts)
  }

  @Test fun retirementRejectsStaleActions() = runTest {
    for (throwsLate in listOf(false, true)) {
      var cancelled = false
      val coordinator = coordinator { _, _ ->
        try {
          awaitCancellation()
        } catch (_: CancellationException) {
          cancelled = true
          if (throwsLate) throw IOException()
        }
      }
      coordinator.start()
      val old = coordinator.active()
      val app = AppUIContext()
      app.bind(old)
      val window = checkNotNull(app.current)
      window.show(read)
      val child = checkNotNull(window.detail.value)
      child.update(true)
      runCurrent()
      coordinator.replace(old)
      coordinator.replace(old)
      val fresh = coordinator.active()
      app.bind(fresh)
      assertTrue(cancelled)
      assertNull(window.detail.value)
      assertNotEquals(old.generation, fresh.generation)
      assertNotSame(old.state[read], fresh.state[read])
      assertFalse(old.setCompleted(true, read))
      assertFalse(child.item.isCompleted.value)
      assertEquals(SaveState.Idle, child.item.saveState.value)
      assertEquals(false, fresh.state[read]?.isCompleted?.value)
      app.send(UIIntent.OpenItem(read), old.generation)
      assertNull(app.current?.detail?.value)
    }
  }

  @Test fun retryMustMatchCurrentAttempt() = runTest {
    val root = folder.newFile()
    val coordinator = SessionCoordinator(RuntimeEnvironment.getApplication(), root)
    coordinator.start()
    val first = coordinator.failure()
    assertEquals(Reason.Storage, first.reason)
    coordinator.retry(first)
    val second = coordinator.failure()
    assertNotSame(first, second)
    assertTrue(root.delete())
    coordinator.start()
    coordinator.retry(first)
    assertSame(second, coordinator.failure())
    coordinator.retry(second)
    assertTrue(coordinator.active().isActive)
  }

  @Test fun unreadableDataIsPreserved() = runTest {
    val file = folder.newFolder(UUID.randomUUID().toString()).resolve("metadata")
    file.writeText("invalid")
    val coordinator = coordinator()
    coordinator.start()
    val blocked = coordinator.failure()
    assertEquals(Reason.Unreadable, blocked.reason)
    assertFalse(blocked.reason.canRetry)
    coordinator.retry(blocked)
    assertSame(blocked, coordinator.failure())
    assertEquals("invalid", file.readText())
  }

  @Test fun retirementFailureDoesNotReactivateOldSession() = runTest {
    val coordinator = coordinator()
    coordinator.start()
    val old = coordinator.active()
    val dir = checkNotNull(folder.root.listFiles()).single()
    val moved = folder.root.resolve("moved")
    assertTrue(dir.renameTo(moved))
    coordinator.replace(old)
    val failure = coordinator.failure()
    assertEquals(Reason.Retirement, failure.reason)
    assertFalse(old.isActive)
    assertTrue(moved.renameTo(dir))
    coordinator.retry(failure)
    assertNotEquals(old.generation, coordinator.active().generation)
  }

  @Test fun offMainMutationsAreRejected() = runTest {
    val coordinator = coordinator()
    coordinator.start()
    val session = coordinator.active()
    val window = SessionUIContext(session)
    withContext(Dispatchers.Default) {
      assertTrue(runCatching { session.setCompleted(true, read) }.exceptionOrNull() is IllegalStateException)
      assertTrue(runCatching { window.show(read) }.exceptionOrNull() is IllegalStateException)
    }
    assertNull(window.detail.value)
    assertEquals(SaveState.Idle, session.state[read]?.saveState?.value)
  }

  @Test fun retirementDefersRemovalUntilRelaunch() = runTest {
    val first = coordinator()
    first.start()
    val original = checkNotNull(folder.root.listFiles()).single()
    first.replace(first.active())
    val replacement = first.active()
    assertTrue(original.exists())
    val reopened = coordinator()
    reopened.start()
    assertNotEquals(replacement.generation, reopened.active().generation)
    assertFalse(original.exists())
    assertEquals(1, folder.root.listFiles()?.size)
  }

  @Test fun ambiguousInventoryPreservesBothContainers() = runTest {
    val first = coordinator()
    first.start()
    val original = checkNotNull(folder.root.listFiles()).single()
    assertTrue(original.copyRecursively(folder.root.resolve(UUID.randomUUID().toString())))
    val reopened = coordinator()
    reopened.start()
    val blocked = reopened.failure()
    assertEquals(Reason.Multiple, blocked.reason)
    assertFalse(blocked.reason.canRetry)
    assertEquals(2, folder.root.listFiles()?.size)
  }
}
