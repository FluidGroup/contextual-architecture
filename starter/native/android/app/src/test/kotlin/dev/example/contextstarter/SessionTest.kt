package dev.example.contextstarter

import dev.example.contextstarter.service.ItemId
import dev.example.contextstarter.service.SessionCoordinator
import dev.example.contextstarter.service.operations.setCompleted
import kotlinx.coroutines.Dispatchers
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

  private fun coordinator() = SessionCoordinator(RuntimeEnvironment.getApplication(), folder.root)

  private fun SessionCoordinator.active() = (phase.value as SessionCoordinator.Phase.Active).session

  @Test fun sharedModelAndIsolatedNavigation() = runTest {
    val coordinator = coordinator()
    coordinator.start()
    val session = coordinator.active()
    val first = SessionUIContext(session)
    val second = SessionUIContext(session)
    val read = ItemId("read")
    val walk = ItemId("walk")
    val model = checkNotNull(session.state[read])
    assertSame(first.session.state[read], second.session.state[read])
    assertFalse(model.isCompleted.value)
    assertTrue(session.setCompleted(true, read))
    assertTrue(model.isCompleted.value)
    assertFalse(session.setCompleted(true, ItemId("unknown")))
    first.show(read)
    val previous = first.path.value
    first.send(UIIntent.OpenItem(walk))
    first.commitPop(previous)
    first.send(UIIntent.OpenItem(ItemId("unknown")))
    assertEquals(listOf(walk), first.path.value)
    assertTrue(second.path.value.isEmpty())
    first.commitPop(listOf(walk))
    assertTrue(first.path.value.isEmpty())
  }

  @Test fun retirementRejectsStaleActions() = runTest {
    val coordinator = coordinator()
    coordinator.start()
    val old = coordinator.active()
    val window = SessionUIContext(old)
    val read = ItemId("read")
    assertTrue(old.setCompleted(true, read))
    coordinator.replace(old)
    coordinator.replace(old)
    val fresh = coordinator.active()
    assertNotEquals(old.generation, fresh.generation)
    assertNotSame(old.state[read], fresh.state[read])
    assertFalse(old.setCompleted(false, read))
    assertEquals(true, old.state[read]?.isCompleted?.value)
    assertEquals(false, fresh.state[read]?.isCompleted?.value)
    window.send(UIIntent.OpenItem(read))
    assertTrue(window.path.value.isEmpty())
  }
}
