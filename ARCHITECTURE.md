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
| SessionUIContext | One per active window and generation | Window closes or generation changes | Retained navigation and presentation |
| Feature UI context | Parent starts a flow that needs a distinct lifetime | Parent commits dismissal or ends | Coordinated steps and external controls |
| View | Presentation | Removal from the hierarchy | Drafts, focus, scroll position and temporary errors |

A container ID can survive process restart. A generation identifies the **current in-memory** service graph. The starter reopens the local container and constructs fresh checklist models after restart. Reset invalidates the old generation before retirement, waits for removal and creates a fresh environment container. The screen renders loading or retry during that boundary. A retry must resolve the old retirement before it can expose a replacement.

The [SwiftUI lifecycle demo](SWIFTUI-DEMO.md) adds an environment registry, login attempts, authenticated children and multiple retained sessions. Keep that distinction when adding credentials. A login can establish a new account-scoped child inside an existing environment. When identity changes, revoke old operations and recreate the affected service and window scopes. A token refresh for the same identity can keep them. Credential storage, retention across sign-out and cleanup failures need explicit app policies.

## Follow one edit

1. The session owns two strongly retained models. An ordered list of IDs controls presentation. A model's identity stays stable for the generation.
2. The window selects an item by ID. The destination resolves it from the same session. A second window can show another item.
3. The detail switch calls `setCompleted`. The operation validates the session, resolves the model, checks the active container and assigns the requested value. An unknown ID or retired context returns false and leaves state alone.
4. The list reads those same observable fields when it renders. The total is derived from the models. The detail view has no list snapshot to reconcile on return.

| Contract | Swift | Kotlin |
|---|---|---|
| Container selection and replacement | [SessionCoordinator](starter/native/ios/Service/SessionCoordinator.swift) | [SessionCoordinator](starter/native/android/service/src/main/kotlin/dev/example/contextstarter/service/SessionCoordinator.kt) |
| State and model identity | [EntityStore and GraphStored](starter/native/ios/Service/SessionState.swift) | [Map and StateFlow](starter/native/android/service/src/main/kotlin/dev/example/contextstarter/service/SessionState.kt) |
| Operation | [SessionContext extension](starter/native/ios/Service/Operations/Checklist.swift) | [SessionContext extension](starter/native/android/service/src/main/kotlin/dev/example/contextstarter/service/operations/Checklist.kt) |
| Routing | [SessionUIContext](starter/native/ios/App/SessionUIContext.swift) | [SessionUIContext](starter/native/android/app/src/main/kotlin/dev/example/contextstarter/SessionUIContext.kt) |
| Rendering | [ChecklistView](starter/native/ios/App/ChecklistView.swift) | [ChecklistScreen](starter/native/android/app/src/main/kotlin/dev/example/contextstarter/ChecklistScreen.kt) |

### When an operation becomes asynchronous

Keep the concrete operation on the originating SessionContext. Give the service its transport at construction. Translate transport DTOs into the session's models at this boundary. Retain the identity and generation that began the request. Recheck them after suspension and before committing. A cancelled request can still deliver a callback.

Choose a concurrency contract for each feature. A read may join an in-flight read for the same ID. A later write must take precedence over a stale read. For a mutation, specify how simultaneous calls behave, whether it outlives its caller, and what the UI sees on failure. Scope accepted work to the container when it must survive view dismissal. On retirement, close admission, cancel or drain that work and then release resources. Exercise delayed success, delayed failure and replacement in both test suites. The offline checklist has no simulated network or arbitrary delays.

## Navigation

A local action calls the nearest owner directly. A request arriving from outside that owner becomes a one-shot `UIIntent`. Resolve external identifiers against the active session before changing presentation. If startup requires deferral, bind the pending request to its intended session and consume it once. The sample tests the intent entry point without registering a deep-link scheme.

Use a value route when a destination can be recreated from its ID and current shared state. Introduce a nested UI context when another surface must control the flow, a draft spans multiple steps, or an external resource has its own lifetime. The parent creates and retains the child. Commit a removal only after the platform confirms dismissal. A cancelled gesture keeps the same child. Keep ongoing resources in a longer-lived context if dismissing one presentation must leave them running.

SwiftUI owns stack gestures. Navigation 3 owns Android back behavior. Both paths reject stale pops after a newer destination wins. Keep standard system scrolling, transitions and platform accessibility. Describe limitations and agree on any nonstandard animation before building it.

## Keeping the platforms aligned

Start with the same input and expected state transitions. Test model identity, independent paths, delayed back events, invalid IDs and expired generations with [Swift Testing](starter/native/ios/Tests/SessionTests.swift) and [Robolectric](starter/native/android/app/src/test/kotlin/dev/example/contextstarter/SessionTest.kt). Test user-visible outcomes with [one E2E file](starter/e2e/tests/checklist.e2e.ts). Keep platform-specific layout and motion decisions in the native app or UI module.
