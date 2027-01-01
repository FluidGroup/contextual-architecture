# Session runtimes in Swift and Android

For a new app, prefer [swift-containerization](https://github.com/FluidGroup/swift-containerization) on Apple platforms or [kotlin-containerization](https://github.com/FluidGroup/kotlin-containerization) on Android when the app needs persistent, isolated Sessions. The [Session contract](../SKILL.md#session-contract) applies equally to an in-memory implementation.

## Choose the owner

Keep the runtime at the app root. It manages container identities, storage and instance lifetimes. The app chooses which Session to display, authenticates the user and routes UI requests. A runtime entry can exist before its instance starts. Listing entries should not open every user's stores.

The app supplies a factory that builds a `ContainerInstance` from the runtime's `ContainerContext`. Choose the instance type by asking what must survive when a screen or window goes away.

| Lifetime | Instance |
| --- | --- |
| One root UIContext lives for the entire Session and all its windows share it | `SessionUIContext` can implement `ContainerInstance` directly. |
| Services outlive a UI tree, or windows need independent navigation | A separate `Session` can implement `ContainerInstance`, own shared services and supply a UIContext for each window. |

Use `ContainerContext` for the container ID, configuration and storage. Keep navigation, presentation and pending UI requests in the app's `UIContext`. Bind the environment before login. Successful login adds an authenticated child without changing the container ID.

## Map the lifecycle

| Operation | [Swift usage](https://github.com/FluidGroup/swift-containerization#usage) | [Android usage](https://github.com/FluidGroup/kotlin-containerization#usage) |
| --- | --- | --- |
| Start the app | Share a `ContainerRuntime` across scenes. Call `bootstrap()` before resolving retained entries. | Keep one `ContainerRuntime` per namespace and storage root in one app process. Call `bootstrap()` before choosing an entry. |
| Create a Session before login | Pass a configuration containing the environment to `runtime.create(_:)`. | Supply a `ConfigurationCodec` to the runtime. Pass the environment in `runtime.create(configuration)`. |
| Open a retained Session | Resolve `runtime.instance(for: entry.id)` from each scene. | Resolve `runtime.instance(entry.id)` again after Activity recreation. |
| Bind Session storage | Use `context.directory` and `context.defaults`. | Use `context.directory` and `context.preferences`. |
| End work | The app tracks its tasks. Cancel and await them in `shutdown()` before closing their stores. | Retirement cancels and joins jobs admitted through `ContainerContext.task` before `shutdown()`. The app drains work it started elsewhere. |

On Android, keep the runtime outside Activities and composables. After an [Activity recreation](https://developer.android.com/guide/components/activities/state-changes) in the same process, reconnect to the existing owner. After process death, bootstrap the new runtime and validate restored credentials before exposing authenticated state.

If a failed save must stop logout, save before calling `replace` or `retire`. Call them from outside the work being drained. Use `replace` for a fresh ID with the same configuration, or `retire` when no successor is needed. Keep credentials out of the configuration and start the replacement signed out.

Both runtimes can remove retired files and preferences during a later `bootstrap()`. Plan [retention and cleanup](storage.md) for anything that must survive logout and for external credentials. Handle unreadable entries and cleanup failures explicitly.

## Check the boundary with a deep link

1. Deliver a link to a conversation while Session A is signed out. Translate the URL or Android `Intent` into an app-defined `UIIntent` for A. Let A's UIContext defer it until ready.
2. Recreate the screen or Activity in the same process, then sign in to A. Once access is verified and the UI is ready, check that A opens the conversation exactly once.
3. Repeat with a pending request, but replace A before delivery. Verify that Session B has a fresh ID and never opens A's conversation, even if the same account signs in.

## Assess an existing implementation

Trace creation, selection, restoration and retirement through the current owner. Check [late callbacks and interrupted shutdown](verification.md) against that implementation. If it meets the contract, keep it. If two windows open duplicate stores, for example, first check whether both can resolve the same owner through the existing registry.

Before adopting a runtime, decide how to map existing Session IDs, move or retain stored data and recover from an interrupted migration. Give one owner authority to create and retire each Session throughout the transition.
