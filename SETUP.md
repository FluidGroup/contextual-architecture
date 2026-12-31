# Review a Swift app with Contextual Architecture Projections

Give a coding agent this prompt from the app you want to review.

> Follow https://github.com/FluidGroup/contextual-architecture/blob/main/SETUP.md to map this app's context ownership, screen bindings, intent routing and lifetime. Show me the result in Projections and compare a relevant change.

## For the agent

1. Keep the target app as the working directory. Use the installed
   [contextual-projections skill](plugins/swiftui-contextual-architecture/skills/contextual-projections/SKILL.md)
   or clone this repository to a separate temporary directory and read the skill there.
   Keep its assets and scripts together.
2. Follow [GitHub Next's setup](https://github.com/githubnext/projections/blob/main/SETUP.md)
   for CLI installation, verification and exploration. Inspect existing projections first.
   The four demo definitions in this repository read only ModelArchitecture.
3. Follow the skill to create or reuse projections in the **target app**. Check
   what will run and get approval for repository code before using `--trust`.
   Leave CI and publishing alone unless requested.
4. Open the native viewer. For a single offline file, use the skill's optional
   [export instructions](plugins/swiftui-contextual-architecture/skills/contextual-projections/SKILL.md#offline-review).

## Try the included demo

From this repository's root, with Python 3 and the Projections CLI (tested with
0.4.0), review [.github/projections/demo.py](.github/projections/demo.py) first.

```sh
projections show --all --trust
projections view show -p context-view --trust --open
projections check --trust
python3 Tests/test_projections.py
```

The demo reads Swift files directly. It needs no Xcode build. To see the
Session tree introduced by PR #4, use the same extractor on both revisions.

```sh
projections compare 846fb00..761c69e -p context-view --definition-revision working-tree --trust
```

The older demo had no `SessionUIContext.swift`, so this particular comparison
starts from an empty slice. It does not measure the removal of earlier designs.
The sample matches specific declarations, switch branches and method calls.
It omits unrelated screens, dynamic dispatch and runtime allocation timing.

For a single HTML preview in GitHub’s PR Artifacts tab, follow the [PR artifact instructions](plugins/swiftui-contextual-architecture/skills/contextual-projections/SKILL.md#pull-request-artifact).
