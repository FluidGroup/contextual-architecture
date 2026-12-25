# Native development

- Read [the ownership and build guide](native/README.md). Change iOS and Android together when behavior or ownership changes. Document platform-specific differences.
- The app depends on UI and Service. Catalog depends on UI. Keep service models and networking out of UI components.
- Keep shared entities in the current SessionState and update them through operations on the originating SessionContext. Reject stale work after suspension.
- UIContext owns externally controlled presentation. Keep value routes small. Use UIIntent only for one-shot requests from outside the receiving scope.
- Prefer system navigation, scrolling, gestures and animation. Discuss custom motion before implementation. Follow SwiftUI conventions and Material Design 3.
- Use Device MCP for manual device checks when available. Run builds, tests and launch commands separately with mise.
- Use two spaces for Swift and Kotlin. Format both targets and verify the corresponding tests and shared E2E. Update catalog examples for component changes.
