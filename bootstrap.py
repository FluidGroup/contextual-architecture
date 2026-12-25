#!/usr/bin/env python3
"""Instantiate both native projects. Requires Python 3.9+ and no packages."""

import argparse
import re
from pathlib import Path

STARTER = Path(__file__).resolve().parent / "starter"
PROJECT = "ContextStarter"
APPLICATION = "dev.example.contextstarter"
RESERVED = set("""
abstract actual as assert boolean break byte case catch char class const continue
default do double else enum extends false final finally float for fun goto if
implements import in instanceof int interface is long native new null object
package private protected public return short static strictfp super switch
synchronized this throw throws transient true try typeof val var void volatile
when while
""".split())


def validate(name, identifier):
    if not re.fullmatch(r"[A-Z][A-Za-z0-9]{0,47}", name):
        raise ValueError("--name needs a Swift module name, for example FieldNotes")
    if name in {"Swift", "SwiftUI", "Foundation", "Observation", "Testing", "XCTest",
                "Containerization", "StateGraph", "StateGraphNormalization", "StorybookKit",
                "CoreFoundation", "UIKit", "Combine", "Self", "Any", "Type", "Protocol"}:
        raise ValueError(f"{name} conflicts with a Swift type or module")
    if (len(identifier) > 160 or not re.fullmatch(r"[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)+", identifier)
            or RESERVED.intersection(identifier.split("."))):
        raise ValueError("--id needs lowercase reverse-DNS segments valid on both platforms")


def render(value, name, identifier):
    return (value.replace(PROJECT, name)
            .replace(APPLICATION, identifier)
            .replace(APPLICATION.replace(".", "/"), identifier.replace(".", "/")))


def files():
    # Keep local build outputs, credentials and untracked files out of new apps.
    for entry in (STARTER.parent / "starter-files.txt").read_text(encoding="utf-8").splitlines():
        source = STARTER / entry
        if not entry or source.resolve() != source or STARTER not in source.parents or ".." in source.parts:
            raise ValueError(f"Invalid template path: {entry}")
        yield source


def bootstrap(destination, name, identifier):
    validate(name, identifier)
    if destination.is_symlink():
        raise ValueError("Choose a directory, not a symlink")
    root = destination.resolve()
    if root == STARTER or STARTER in root.parents:
        raise ValueError("Choose a destination outside starter/")
    if root.exists():
        if not root.is_dir():
            raise ValueError(f"Not a directory: {root}")
        for child in root.iterdir():
            if child.name not in {".git", "README.md", "LICENSE"}:
                raise ValueError(f"Use an empty directory or a fresh repository. Found {child}")
    plan = {}
    for source in files():
        path = root / render(source.relative_to(STARTER).as_posix(), name, identifier)
        if path == root / "README.md" and path.is_file() and not path.is_symlink():
            continue
        if path in plan or path.exists() or path.is_symlink():
            raise ValueError(f"Refusing to overwrite {path}")
        data = source.read_bytes()
        if source.suffix != ".jar":
            data = render(data.decode("utf-8"), name, identifier).encode("utf-8")
        plan[path] = data
    for path, data in plan.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        with path.open("xb") as file:
            file.write(data)
        if path.name == "gradlew":
            path.chmod(0o755)
    return root


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--name", required=True, help="Project and Swift module name (e.g. FieldNotes)")
    parser.add_argument("--id", required=True, help="Shared application ID (e.g. org.example.fieldnotes)")
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    try:
        root = bootstrap(args.destination, args.name, args.id)
    except (OSError, ValueError) as error:
        parser.error(str(error))
    print(f"Created {args.name} ({args.id}) in {root}")
    print(f"Start with {root / 'native/README.md'}")


if __name__ == "__main__":
    main()
