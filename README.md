# Contextual Architecture

Build a native **iOS and Android** app from one working example. Each platform has its own UI, a session-scoped service layer, an independent component catalog and a shared set of behavioral expectations.

- [Generate an app](#generate-an-app) for a new repository.
- [Follow an edit through both apps](ARCHITECTURE.md) to understand state ownership, operations and navigation.
- [Run the original SwiftUI demo](SWIFTUI-DEMO.md) to explore multiple environments, login attempts, routing, task draining and disposal.
- [Use the agent plugin](plugins/swiftui-contextual-architecture/README.md) for the bootstrap and Swift lifecycle guides.

## Generate an app

Clone this repository. Python 3.9 or later is enough to generate both projects. From the repository root, run

```sh
python3 bootstrap.py --name FieldNotes --id org.example.fieldnotes ../field-notes
cd ../field-notes
```

Choose a project name beginning with an uppercase ASCII letter, followed by letters and digits. Use a lowercase reverse-DNS identifier suitable for both platforms. This single command sets the Swift module names, the Kotlin package names and paths, both application IDs, the two `.catalog` IDs, and the E2E configuration.

A new directory or a fresh Git checkout containing only `.git`, `README.md` and `LICENSE` is supported. Existing documentation stays in place. The command creates files locally and leaves Git history, credentials and signing to you. Generate a second directory to compare future updates.

### First run

With the [platform prerequisites](starter/native/README.md#run-locally) installed and your devices selected, run the commands for the desired platform from the new project.

```sh
mise trust
mise install
mise run app:ios
mise run app:android
```

Open **Read a chapter**, turn on **Completed**, and go back. Both the row and the total reflect the same change. Tap **Reset** to start a new local session. To explore failed writes, enable **Simulate offline** in the detail, change **Completed**, then disable the simulation and retry. No account or API is required.

| Task | iOS | Android |
|---|---|---|
| Build app and catalog | `mise run build:ios` | `mise run build:android` |
| Launch catalog | `mise run catalog:ios` | `mise run catalog:android` |
| Verify session and navigation | `mise run test:ios` | `mise run test:android` |
| Run on an installed app | `mise run e2e:ios` | `mise run e2e:android` |

Run `mise run e2e:check` first to install the locked test dependencies. `mise run e2e` exercises both installed apps with the [same scenario](starter/e2e/tests/checklist.e2e.ts). See the [generated project guide](starter/native/README.md) for IDEs, simulator selection and how to replace the example.

## What ships

| Layer | iOS 18+ | Android 12+ |
|---|---|---|
| App | SwiftUI, NavigationStack, Tuist | Compose, Material 3, Navigation 3, Gradle |
| Service | swift-containerization, StateGraph 1.0.x, StateGraphNormalization | kotlin-containerization, StateFlow, session-owned map |
| UI and catalog | SwiftUI, swift-storybook | Compose previews and standalone catalog |
| Tests | Swift Testing on a simulator | JUnit and Robolectric |

The starter covers a local container, one active generation and an in-memory checklist. Authentication, API transport, persistent user data, delivery and signing are product decisions. The [SwiftUI lifecycle demo](SWIFTUI-DEMO.md) is a separate example and is excluded from generated apps.

## Maintain the starter

[starter/](starter) is a real project. Run its mise tasks directly while editing. Keep the template name `ContextStarter` and ID `dev.example.contextstarter`. The [generator](bootstrap.py) reads an explicit file list so caches, machine settings and extra files stay local. After adding or removing files, stage the intended files and refresh the list.

```sh
git ls-files -- starter | sed 's|^starter/||' > starter-files.txt
python3 -m unittest discover -s Tests/Bootstrap -v
swift test
```

[CI](.github/workflows/bootstrap.yml) generates a project with a different name and ID, builds it with its own tools, and runs its tests. The generated repository carries [its own workflow](starter/.github/workflows/native.yml).
