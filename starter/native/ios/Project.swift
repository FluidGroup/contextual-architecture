import ProjectDescription

let name = "ContextStarter"
let identifier = "dev.example.contextstarter"
let platforms: DeploymentTargets = .iOS("18.0")
let appInfo: InfoPlist = .extendingDefault(with: [
  "UILaunchScreen": [:],
  "UIApplicationSceneManifest": ["UIApplicationSupportsMultipleScenes": false],
])

let project = Project(
  name: name,
  options: .options(automaticSchemesOptions: .disabled),
  packages: [
    .package(url: "https://github.com/FluidGroup/swift-containerization.git", exact: "0.1.2"),
    .package(url: "https://github.com/VergeGroup/swift-state-graph.git", "1.0.0"..<"1.1.0"),
    .package(url: "https://github.com/eure/swift-storybook.git", exact: "3.5.0"),
  ],
  settings: .settings(base: [
    "SWIFT_VERSION": "6.0",
    "CURRENT_PROJECT_VERSION": "1",
    "MARKETING_VERSION": "0.1.0",
  ]),
  targets: [
    .target(
      name: name, destinations: .iOS, product: .app, bundleId: identifier,
      deploymentTargets: platforms, infoPlist: appInfo, buildableFolders: ["App"],
      dependencies: [
        .target(name: name + "Service"), .target(name: name + "UI"),
        .package(product: "StateGraph", type: .runtimeDynamicEmbedded),
        .package(product: "StateGraphNormalization", type: .runtimeDynamicEmbedded),
      ]
    ),
    .target(
      name: name + "Service", destinations: .iOS, product: .framework, bundleId: identifier + ".service",
      deploymentTargets: platforms, buildableFolders: ["Service"],
      dependencies: [
        .package(product: "Containerization"),
        .package(product: "StateGraph", type: .runtimeDynamic),
        .package(product: "StateGraphNormalization", type: .runtimeDynamic),
      ]
    ),
    .target(
      name: name + "UI", destinations: .iOS, product: .framework, bundleId: identifier + ".ui",
      deploymentTargets: platforms, buildableFolders: ["UI"]
    ),
    .target(
      name: name + "Catalog", destinations: .iOS, product: .app, bundleId: identifier + ".catalog",
      deploymentTargets: platforms, infoPlist: appInfo, buildableFolders: ["Catalog"],
      dependencies: [.target(name: name + "UI"), .package(product: "StorybookKit")]
    ),
    .target(
      name: name + "Tests", destinations: .iOS, product: .unitTests, bundleId: identifier + ".tests",
      deploymentTargets: platforms, buildableFolders: ["Tests"],
      dependencies: [
        .target(name: name), .target(name: name + "Service"),
        .package(product: "StateGraphNormalization", type: .runtimeDynamic),
      ]
    ),
  ],
  schemes: [
    .scheme(
      name: name, buildAction: .buildAction(targets: [.target(name)]),
      testAction: .targets([.testableTarget(target: .target(name + "Tests"))]),
      runAction: .runAction(executable: .target(name))
    ),
    .scheme(
      name: name + "Catalog", buildAction: .buildAction(targets: [.target(name + "Catalog")]),
      runAction: .runAction(executable: .target(name + "Catalog"))
    ),
  ]
)
