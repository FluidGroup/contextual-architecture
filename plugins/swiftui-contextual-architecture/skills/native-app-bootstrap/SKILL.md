---
name: native-app-bootstrap
description: Bootstrap a matched SwiftUI and Compose application from the Contextual Architecture starter. Use for a new iOS and Android project, session-scoped models and operations, paired UIContext navigation or cross-platform verification.
---

# Bootstrap a native app

Use a checkout of [FluidGroup/contextual-architecture](https://github.com/FluidGroup/contextual-architecture). The generator and template belong to the repository. The portable plugin contains this guide only.

1. Locate the requested destination and inspect its Git status and project instructions. Determine the Swift project name and the reverse-DNS identifier shared by both platforms. Keep provisional development identifiers explicit.
2. Read `ARCHITECTURE.md` and `starter/native/README.md` in the checkout. Use Python 3.9+ from the repository root.
3. Run `python3 bootstrap.py --name FieldNotes --id org.example.fieldnotes ../field-notes` with the requested values. A fresh checkout may already contain `.git`, `README.md` and `LICENSE`. For an existing application, generate in a separate empty directory and compare before porting changes.
4. Work inside the generated app. Inspect `mise.toml` and install the platform tools. Run `mise run build:ios`, `mise run build:android`, `mise run test:ios`, `mise run test:android` and `mise run format:check` where supported.
5. For UI verification, select a simulator and emulator explicitly. Launch the app or catalog with the corresponding mise task. Run `mise run e2e:check` and `mise run e2e` against the installed apps. Report the tests and targets actually verified.

## Keep the design aligned

- The app depends on UI and Service. Catalog depends on UI alone. Keep SDK setup, app credentials and signed builds outside the generic example.
- The process owns the session coordinator. A container exists before login. Scope shared facts and operations to the active generation. Normalize models by ID with strong identity for the generation.
- Let a session operation guard its own state changes. Validate identity again after suspension. Decide the failure, cancellation and ordering contract before introducing transport code.
- A window owns its UIContext. Local actions go straight to their owner. Consume an external UIIntent once, after validating its destination. Use value routes for ordinary IDs and parent-owned child contexts for independently controlled flows.
- Match semantics across platforms and use the standard controls, navigation, gestures and accessibility of each OS. Keep one shared E2E scenario for each observable behavior and corresponding native tests for lifetime and stale-event handling.

The generated local checklist keeps edits in memory. Treat authentication, persistence, API contracts, signing and deployment as explicit product integrations.
