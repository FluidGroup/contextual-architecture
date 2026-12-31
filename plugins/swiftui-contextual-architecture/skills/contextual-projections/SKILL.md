---
name: contextual-projections
description: Map Swift context ownership, UIKit or SwiftUI screen bindings, UIIntent routing and lifetime with GitHub Next Projections. Use for structural reviews, PR comparisons and offline review HTML.
---

# Contextual Projections

Start in the target Git repository. Keep this skill directory available as
`SKILL_DIR` (absolute path). No separate architecture CLI is needed.

## Discover and adapt

1. Check `projections --version`. Follow the [official setup](https://github.com/githubnext/projections/blob/main/SETUP.md)
   if missing. Read `projections list`, `projections help agents explore` and
   `projections help agents create-projection` for the installed version.
2. Identify one concrete flow and trace its owner, presentation, entry points
   and teardown in source and tests. Include UIKit controllers and coordinators
   when present. Treat this app's conventions as evidence. Legacy containers,
   shared windows and unauthenticated sessions are all possible.
3. Reuse existing definitions. For each missing ID in the [review guide](references/views.md),
   run `projections init <id> --language python --renderer graph-horizontal --no-skill`
   in the app. Check for ID conflicts before writing. Keep unrelated definitions.
   Replace the starter with a deterministic extractor for this app using the
   installed authoring guide. If no edits are wanted, use a disposable clone
   of the committed target and state which revision it covers.
4. Emit graph/v0. Read files through request.root for the examined revision.
   Include relative file evidence. Use stable IDs qualified by module and
   enclosing type when names collide. Use structural relationship IDs, never
   source offsets. Set `presentation.rendererOptions.colorBy` to `kind`.
   Use the built-in renderer and keep status and type labels visible.
5. Review the extractor and obtain authorization before executing repository
   code with `--trust`. Run `projections check -p <id> --trust` for each ID.
   Cross-check a retained child, an actual screen argument, a rejected or
   deferred intent and a shutdown path against code where available. If a
   pattern is absent, report the gap. Never manufacture an edge to fill a view.

## Review a change

Open `projections view show -p context-view --trust --open` and switch IDs
for the other views. Select a real base and head that affect the flow.
Run `projections compare BASE..HEAD -p <id> --definition-revision working-tree --trust`
to apply the same reviewed definitions to both revisions. Inspect unchanged
neighbors too. Distinguish changes in coverage from changes in behavior.
Report the revisions, evidence, omissions and any design question this raises.

## Offline review

For a single file, use Python 3.9+, Git, Projections and a local clone of
[mu-ui](https://github.com/muukii/mu-ui). The exporter reads its Web assets
and license notices directly from Git commit `87e730713148ef81f3d42b17759e70da1993b822`.
A full clone includes that revision. The exporter never downloads dependencies.

```sh
python3 "$SKILL_DIR/scripts/export.py" --mu-ui /path/to/mu-ui --trust --base HEAD review.html
```

Run from the target root with all four IDs. Default head is the working tree.
For a committed PR pass `--base BASE --head HEAD`. Omit `--base` for overview only.
Use a new output path. The [frame](assets/frame.html) loads each native export
locally, with mu-ui for switching views. Open the result in a browser with
DecompressionStream, check all four views and, when present, their diffs.
Treat the output as sensitive as the underlying project. Share only as authorized.

## Pull request artifact

With Projections v0.12.0, generate one GitHub preview from the same four IDs.
Omit --base for overview only. Choose a new output path.

```sh
python3 "$SKILL_DIR/scripts/export.py" --mu-ui /path/to/mu-ui --trust --pr-artifact --base BASE --head HEAD review.html
```

This uses the CLI's JavaScript PR viewer, shares repeated assets across pages
and fails before writing if the final HTML exceeds 16 MiB. The default offline
mode also shares assets and keeps the regular viewer. Neither mode publishes.
For an authorized integration, use the [pull request artifacts API](https://docs.github.com/en/rest/pulls/artifacts)
with type `embedded_html`, the HTML as `body` and the PR head as `commit_oid`.
Keep write permissions separate from extraction. Validate the workflow run
and PR head, and never execute downloaded artifacts in a privileged job.
