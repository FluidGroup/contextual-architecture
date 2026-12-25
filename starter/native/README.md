# ContextStarter for iOS and Android

One offline checklist demonstrates a shared session, independent navigation and two native views of the same item. The application ID is `dev.example.contextstarter`. The separate catalog uses `dev.example.contextstarter.catalog`.

## Run locally

Use Python 3.9+, [mise](https://mise.jdx.dev/), and the platform tools. Run the commands from the **repository root**. Review `mise.toml` before trusting a fresh checkout.

| Platform | Requirements | Setup |
|---|---|---|
| iOS 18+ | macOS, Xcode with Swift 6.3+ and a simulator runtime | `mise install tuist swiftformat node` |
| Android 12+ | SDK 36, platform tools, an emulator on API 31+ and `ANDROID_HOME` | `mise install java ktlint node` |

On a development Mac with both SDKs, `mise install` prepares all the pinned tools. Xcode and the Android SDK require separate installation. The Android Gradle wrapper verifies its download. The iOS workspace is generated from Tuist and the committed Swift package pins.

```sh
mise trust
mise install
mise run generate:ios
mise run build:ios
mise run build:android
```

On a new Mac, run `mise run generate:ios` first. Open the workspace in Xcode and review the StateGraph package if Xcode asks to enable `StateGraphMacro` and `StateGraphNormalizationMacro`. Local commands leave your Xcode trust settings alone. The hosted CI runner uses [two explicit approvals](ios/ci-macros.json) for the reviewed StateGraph revision in `.package.resolved`. Review new macro code before updating these fingerprints.

To work in an IDE, open `native/ios/ContextStarter.xcworkspace` after generation or open `native/android` in Android Studio. The build commands compile the main app and its catalog. They don't install or launch either binary.

Start a simulator and an emulator. When several devices are online, use the same explicit selectors for launching and testing. Pick an iPhone UDID from `xcrun simctl list devices available` and a serial from `adb devices`.

```sh
export E2E_IOS_DEVICE="<simulator-udid>"
export E2E_ANDROID_DEVICE="<emulator-serial>"
mise run app:ios
mise run app:android
mise run catalog:ios
mise run catalog:android
```

The launch tasks build, install and open just the chosen target. If Device MCP CLI is installed, keep Device MCP running. Otherwise the tasks use the platform tools. The catalog is independent of the app and its session. It shows the open and completed rows in Storybook on iOS, and in a Compose activity and `@Preview` functions on Android.

## Verify

```sh
mise run test:ios
mise run test:android
mise run format:check
mise run e2e:check
mise run e2e
```

The iOS unit tests run in a simulator. Android uses Robolectric. The last two commands install locked npm dependencies and check test discovery, then run [one shared E2E scenario](../e2e/tests/checklist.e2e.ts) on the installed apps using [e2e](https://e2e.com). Run `mise run app:ios` and `mise run app:android` before the first device test. For a single target use `e2e:ios` or `e2e:android`. CI builds the two catalogs and apps, runs unit tests and checks E2E discovery. On-device E2E is separate.

## Where a feature lives

| Responsibility | Swift | Kotlin |
|---|---|---|
| Launch, presentation and navigation | [App](ios/App) | [:app](android/app/src/main/kotlin/dev/example/contextstarter) |
| State and operations | [Service](ios/Service) | [:service](android/service/src/main/kotlin/dev/example/contextstarter/service) |
| Reusable rendering | [UI](ios/UI) | [:ui](android/ui/src/main/kotlin/dev/example/contextstarter/ui) |
| Isolated examples | [Catalog](ios/Catalog) | [:catalog](android/catalog/src/main/kotlin/dev/example/contextstarter/catalog) |
| Session and navigation contracts | [Tests](ios/Tests) | [JUnit](android/app/src/test/kotlin/dev/example/contextstarter) |

The app depends on UI and Service. Catalog depends on UI alone. Put the meaning of a user action and its lifetime in the same layer on both platforms. Use native controls, system navigation and standard scrolling on each platform.

1. The process owns the `SessionCoordinator`. The container runtime opens a local environment before any login. It can recover the container directory after relaunch. Multiple entries, unreadable metadata or an unknown environment block startup. Retry never picks an arbitrary account.
2. A `SessionContext` has a fresh generation and owns `SessionState`. The checklist is in memory. Relaunch starts with both rows open. Account credentials, API access, storage of edits and production signing are left to the application.
3. The list stores ordered IDs. List and detail read the same strongly held `ItemModel`. Swift uses StateGraph 1.0.x and StateGraphNormalization. Kotlin uses a per-session map and StateFlow. The `setCompleted` operation rejects unknown items and expired sessions.
4. Each window owns a `SessionUIContext`. A local tap calls `show`. A future link adapter can deliver `UIIntent.openItem` once. It must validate external input first. A back gesture commits only against the path it began with. The sample registers no URL scheme.
5. Reset closes admission on the old session, retires the container and opens a new one. The new generation creates a fresh navigation tree. SDK callbacks added later must check the original generation again after awaiting work.

Use IDs for ordinary destinations. Introduce a child UI context when a flow needs independent lifetime, external controls or coordinated state across more than one view. The presenting parent retains the child until dismissal commits or the parent generation ends. Keep drafts, focus and scroll position local to a view.

## Replace the example

Start with the item and operation, then change the list and detail on both platforms. Update the catalog states, the two session test suites and the shared E2E scenario together. Use `mise run format:ios` and `mise run format:android` before committing. Change the project ID before distributing signed builds if the current value is provisional.

The starter was generated with [Contextual Architecture](https://github.com/FluidGroup/contextual-architecture). It has no runtime dependency on that checkout. To adopt a later version, generate a fresh project elsewhere and review the diff.
