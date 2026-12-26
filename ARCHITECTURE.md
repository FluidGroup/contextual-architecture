# Ownership in the native starter

Two screens can display one item. They should agree on whether it is complete, even when they have different histories and scroll positions. This gives us a practical rule. **Put each fact in the narrowest scope that outlives every consumer.**

## Module boundaries

```text
App ─────────► Service ──► Container runtime and state storage
 │
 └───────────► UI ◄────── Catalog

E2E ─────────► installed App through accessibility
```

The app composes both libraries. Service accepts IDs, validates the session, performs operations and owns shared facts. UI renders values and accepts callbacks. Catalog can render every UI state without launching the runtime. Neither platform needs a second framework for the same business logic.

## Lifetime and identity

| Owner | Starts | Ends | Contents |
|---|---|---|---|
| Process | Launch | Process exit | SessionCoordinator, the runtime and environment selection |
| Environment container | Before login, or recovered by its stored ID | Explicit retirement | Immutable configuration, private directory, task scope |
| SessionContext | When the runtime builds the instance | Invalidation or process exit | Generation, normalized models, operations |
| AppUIContext | Window creation | Window closes | Current UI tree and generation-checked intent delivery |
| SessionUIContext | One per active window and generation | Window closes or generation changes | Retained navigation and presentation |
| ItemUIContext | Parent opens a detail | Parent commits dismissal, replaces the selection or ends | One presentation and its actions |
| View | Presentation | Removal from the hierarchy | Drafts, focus, scroll position and temporary errors |

A container ID can survive process restart. A generation identifies the **current in-memory** service graph. The starter reopens the local container and constructs fresh checklist models after restart. Reset invalidates the old generation, cancels and drains its container tasks, then waits for retirement to commit before admitting a replacement. The runtime marks the old directory for deletion. The next launch cleans up that directory. A failed retirement keeps its pending ID so a retry finishes closing the old session first.

### Recovery policy

| Condition | Behavior |
|---|---|
| Unreadable metadata, several retained containers or an unsupported environment | Block startup and show the reason. Preserve the affected data for explicit recovery. |
| Storage access, cleanup or retirement failure | Show the failed step and allow retry. Only the currently displayed attempt may retry. |
| Another window starts while loading, active or failed | Keep the current phase. Only the initial idle state accepts start. |

Swift uses an attempt UUID and Kotlin compares the failure instance by identity. Neither app silently selects an account, deletes an unreadable directory or reactivates an invalidated session.

The [SwiftUI lifecycle demo](SWIFTUI-DEMO.md) adds an environment registry, login attempts, authenticated children and multiple retained sessions. Keep that distinction when adding credentials. A login can establish a new account-scoped child inside an existing environment. When identity changes, revoke old operations and recreate the affected service and window scopes. A token refresh for the same identity can keep them. Credential storage, retention across sign-out and cleanup failures need explicit app policies.

## Follow one edit

1. The session owns two strongly retained models. An ordered list of IDs controls presentation. A model's identity stays stable for the generation.
2. The window selects an item by ID. The destination resolves it from the same session. A second window can show another item.
3. The detail switch calls `setCompleted`. The operation returns whether it admitted a save. It rejects an unknown ID, an inactive session or another write to the same busy item. The committed value stays visible until success.
4. The list reads those same observable fields when it renders. The total is derived from the models. The detail view has no list snapshot to reconcile on return.

| Contract | Swift | Kotlin |
|---|---|---|
| Container selection and replacement | [SessionCoordinator](starter/native/ios/Service/SessionCoordinator.swift) | [SessionCoordinator](starter/native/android/service/src/main/kotlin/dev/example/contextstarter/service/SessionCoordinator.kt) |
| State and model identity | [EntityStore and GraphStored](starter/native/ios/Service/SessionState.swift) | [Map and StateFlow](starter/native/android/service/src/main/kotlin/dev/example/contextstarter/service/SessionState.kt) |
| Operation | [SessionContext extension](starter/native/ios/Service/Operations/Checklist.swift) | [SessionContext extension](starter/native/android/service/src/main/kotlin/dev/example/contextstarter/service/operations/Checklist.kt) |
| Window and intents | [AppUIContext](starter/native/ios/App/AppUIContext.swift) | [AppUIContext](starter/native/android/app/src/main/kotlin/dev/example/contextstarter/AppUIContext.kt) |
| Routing | [SessionUIContext](starter/native/ios/App/SessionUIContext.swift) | [SessionUIContext](starter/native/android/app/src/main/kotlin/dev/example/contextstarter/SessionUIContext.kt) |
| Rendering | [ChecklistView](starter/native/ios/App/ChecklistView.swift) | [ChecklistScreen](starter/native/android/app/src/main/kotlin/dev/example/contextstarter/ChecklistScreen.kt) |

### Asynchronous writes

The app injects a local `DemoConnection` at construction. The **Simulate offline** switch makes writes fail without network access or artificial delays. Replace its save function with the application's transport. Keep decoding and model updates in Service.

Admission and commit happen on Swift's main actor or Android's main thread. The item moves from idle to saving before the first suspension. Other items can save independently. The container owns the work, so closing the detail leaves it running. After suspension, check the originating session, cancellation and container before committing. Success updates the normalized item and returns to idle. Failure records the requested value for retry, even if the user reopens the detail. Cancellation clears the busy state without offering retry. Reset rejects late results, including errors from writers that ignore cancellation.

## Navigation

Each window owns an `AppUIContext`. It keeps the same `SessionUIContext` while the generation is unchanged. SwiftUI stores the root in window state and Android retains it in a window ViewModel. A local action calls the nearest owner directly. A request arriving from outside that owner becomes a one-shot `UIIntent`. Resolve external identifiers against the active session before changing presentation. If startup requires deferral, bind the pending request to its intended session and consume it once. The sample tests the intent entry point without registering a deep-link scheme.

Use a value route when a destination can be recreated from its ID and current shared state. Introduce a nested UI context when another surface must control the flow, a draft spans multiple steps, or an external resource has its own lifetime. The parent creates and retains the child. Commit a removal only after the platform confirms dismissal. A cancelled gesture keeps the same child. Keep ongoing resources in a longer-lived context if dismissing one presentation must leave them running.

SwiftUI owns stack gestures. Navigation 3 owns Android back behavior. Both capture the displayed child when wiring back actions. A callback can remove only that exact child. Reopening the same item gives it a new presentation identity. SwiftUI keeps the item ID in the path. Navigation 3 keeps the child in its in-memory detail entry for the duration of the transition. A closed child cannot start a save. Keep standard system scrolling, transitions and platform accessibility. Describe limitations and agree on any nonstandard animation before building it.

## Keeping the platforms aligned

Start with the same input and expected state transitions. Test model identity, independent paths, delayed back events, invalid IDs and expired generations with [Swift Testing](starter/native/ios/Tests/SessionTests.swift) and [Robolectric](starter/native/android/app/src/test/kotlin/dev/example/contextstarter/SessionTest.kt). Test user-visible outcomes with [one E2E file](starter/e2e/tests/checklist.e2e.ts). Keep platform-specific layout and motion decisions in the native app or UI module.
