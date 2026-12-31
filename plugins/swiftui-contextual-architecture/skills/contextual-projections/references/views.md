# Four views of one session

Use these IDs for compatibility with the offline exporter. Keep a type's
`kind` stable across views, especially `context` and `view`. The native palette
assigns colors. Describe each arrow with a verb or the actual source field.

## A · ownership

Trace retained objects from the application or scene through session and
feature owners. Include a container even if its UI context is separate.
Distinguish stored children from a computed selection, injected reference or
weak link. Mark mutually exclusive enum cases with their case names.
Ask what keeps a child alive after navigation away.

## B · context-view

Draw context → consuming screen and screen → presented child as separate
relationships. Follow initializer arguments, environment propagation and
controller factories. A closure capture does not imply that a screen receives
the whole context. Record unresolved dynamic injection separately.
Ask which screen can be replaced without recreating its state.

## D · intent

Start at a real URL handler, App Intent or in-app sender. Trace parsing, scope
selection and routing to the state mutation. Include guards, pending storage,
replay and discard where implemented. Branch on actual conditions, including
build flags. Ask what happens to queued work when the session changes.

## E · lifetime

Follow creation, authentication, replacement, cancellation and teardown.
Distinguish the start of retirement, completion of shutdown and release of
a reference. A state transition cannot establish a deallocation timestamp.
Label static order explicitly. Use measured durations only with trace evidence.

## F · comparison

Compare each view with the built-in comparator. Keep IDs independent of display
labels and line numbers. If the extractor loses a match after a rename, verify
the apparent removal in Swift before calling it a lifecycle change.
