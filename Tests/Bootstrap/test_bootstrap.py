import json
from pathlib import Path
import subprocess
import tempfile
import unittest

import bootstrap


class BootstrapTests(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)

    def create(self, directory, name="FieldNotes", app_id="org.example.notes"):
        return bootstrap.bootstrap(directory, name, app_id)

    def test_manifest_tracks_the_starter(self):
        paths = [file.relative_to(bootstrap.STARTER).as_posix() for file in bootstrap.files()]
        tracked = subprocess.check_output(
            ["git", "ls-files", "-z", "--", "."], cwd=bootstrap.STARTER
        ).decode().split("\0")
        self.assertEqual(paths, sorted(filter(None, tracked)))
        self.assertEqual(len(paths), len(set(paths)))

    def test_one_invocation_renames_both_projects(self):
        output = self.create(self.root / "My App")
        project = (output / "native/ios/Project.swift").read_text()
        self.assertIn('let name = "FieldNotes"', project)
        self.assertIn('let identifier = "org.example.notes"', project)
        self.assertIn("import FieldNotesService", (output / "native/ios/App/ChecklistView.swift").read_text())
        android = output / "native/android"
        self.assertIn('applicationId = "org.example.notes"', (android / "app/build.gradle.kts").read_text())
        self.assertIn('applicationId = "org.example.notes.catalog"', (android / "catalog/build.gradle.kts").read_text())
        self.assertTrue((android / "app/src/main/kotlin/org/example/notes/MainActivity.kt").is_file())
        self.assertIn("org.example.notes", (output / "e2e/e2e.config.ts").read_text())
        self.assertTrue((android / "gradlew").stat().st_mode & 0o111)
        jar = "native/android/gradle/wrapper/gradle-wrapper.jar"
        self.assertEqual((output / jar).read_bytes(), (bootstrap.STARTER / jar).read_bytes())
        for file in output.rglob("*"):
            if file.is_file() and file.suffix != ".jar":
                text = file.read_text()
                self.assertNotIn(bootstrap.PROJECT, text)
                self.assertNotIn(bootstrap.APPLICATION, text)
                self.assertNotIn(bootstrap.APPLICATION.replace(".", "/"), str(file))

    def test_preserves_initial_repository_and_rejects_repeated_generation(self):
        (self.root / ".git").mkdir()
        readme = self.root / "README.md"
        readme.write_text("Existing documentation")
        self.create(self.root)
        self.assertEqual(readme.read_text(), "Existing documentation")
        with self.assertRaises(ValueError):
            self.create(self.root, "Another")
        self.assertIn("FieldNotes", (self.root / "native/ios/Project.swift").read_text())

    def test_ci_macro_approvals_are_tied_to_the_locked_package(self):
        ios = self.create(self.root) / "native/ios"
        pins = json.loads((ios / ".package.resolved").read_text())["pins"]
        package = next(pin for pin in pins if pin["identity"] == "swift-state-graph")
        self.assertEqual(package["location"], "https://github.com/VergeGroup/swift-state-graph.git")
        expected = [
            {"packageIdentity": package["identity"], "targetName": name,
             "fingerprint": package["state"]["revision"]}
            for name in ("StateGraphMacro", "StateGraphNormalizationMacro")
        ]
        self.assertEqual(json.loads((ios / "ci-macros.json").read_text()), expected)

    def test_bad_inputs_leave_no_output(self):
        for name, app_id in [
            ("../x", "com.example"), ("SwiftUI", "com.example"), ("9Lives", "com.example"),
            ("Notes", "local"), ("Notes", "io.class"), ("Notes", "io.some-app"),
            ("Notes", "org.Foo"), ("Notes", "../other"), ("Notes", "a..b"),
        ]:
            with self.subTest(name=name, app_id=app_id), self.assertRaises(ValueError):
                self.create(self.root / "output", name, app_id)
        self.assertFalse((self.root / "output").exists())

    def test_refuses_unrelated_files_and_symlinks(self):
        existing = self.root / "native"
        existing.mkdir()
        with self.assertRaises(ValueError):
            self.create(self.root)
        self.assertEqual(list(self.root.iterdir()), [existing])
        link = self.root / "alias"
        link.symlink_to(existing, target_is_directory=True)
        with self.assertRaises(ValueError):
            self.create(link)
        self.assertEqual(list(existing.iterdir()), [])
