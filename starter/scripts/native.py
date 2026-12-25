"""Build, test or open the app and its standalone catalog."""

import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1] / "native"
PROJECT = "ContextStarter"
APPLICATION = "dev.example.contextstarter"


def run(*args, cwd=None):
    subprocess.run(args, cwd=cwd, check=True)


def output(*args):
    return subprocess.check_output(args, text=True).strip()


def ios_device(testing):
    selected = os.getenv("E2E_IOS_DEVICE")
    devices = json.loads(output("xcrun", "simctl", "list", "devices", "available", "-j"))["devices"]
    phones = [device for runtime, entries in devices.items() if ".iOS-" in runtime and int(runtime.split(".iOS-")[1].split("-")[0]) >= 18
              for device in entries if "iPhone" in device.get("deviceTypeIdentifier", "")]
    if selected:
        matches = [phone for phone in phones if selected in (phone["name"], phone["udid"])]
        if len(matches) == 1:
            return matches[0]["udid"]
    else:
        running = [phone for phone in phones if phone["state"] == "Booted"]
        if len(running) == 1:
            return running[0]["udid"]
        if testing and not running and phones:
            return phones[-1]["udid"]
    raise SystemExit("Set E2E_IOS_DEVICE to a simulator UDID (xcrun simctl list devices available).")


def adb_path():
    path = shutil.which("adb")
    if path:
        return path
    home = os.environ.get("ANDROID_HOME", Path.home() / "Library/Android/sdk")
    return str(Path(home) / "platform-tools/adb")


def android_device():
    connected = [line.split()[0] for line in output(adb_path(), "devices").splitlines()
                 if line.startswith("emulator-") and line.split()[-1] == "device"]
    selected = os.getenv("E2E_ANDROID_DEVICE")
    if selected in connected:
        return selected
    if not selected and len(connected) == 1:
        return connected[0]
    raise SystemExit("Start an emulator and set E2E_ANDROID_DEVICE to its serial (adb devices).")


def launch(platform, device, binary, identifier):
    cli = shutil.which("device-mcp-cli") or "/Applications/Device MCP.app/Contents/MacOS/device-mcp-cli"
    if Path(cli).is_file():
        if platform == "android":
            device = output(adb_path(), "-s", device, "emu", "avd", "name").splitlines()[0]
        run(cli, "apps", "install", binary, "--device", device)
        run(cli, "apps", "launch", identifier, "--relaunch", "--device", device)
    elif platform == "ios":
        run("xcrun", "simctl", "bootstatus", device, "-b")
        run("xcrun", "simctl", "install", device, binary)
        run("xcrun", "simctl", "launch", "--terminate-running-process", device, identifier)
    else:
        run(adb_path(), "-s", device, "install", "-r", binary)
        run(adb_path(), "-s", device, "shell", "am", "start", "-S", "-a", "android.intent.action.MAIN",
            "-c", "android.intent.category.LAUNCHER", "-p", identifier)


def ios(action):
    folder = ROOT / "ios"
    run("tuist", "generate", "--no-open", cwd=folder)
    device = ios_device(action == "test") if action != "build" else None
    destination = f"platform=iOS Simulator,id={device}" if device else "generic/platform=iOS Simulator"
    for target in (["app", "catalog"] if action == "build" else [action]):
        scheme = PROJECT + ("Catalog" if target == "catalog" else "")
        run("xcodebuild", "-workspace", PROJECT + ".xcworkspace", "-scheme", scheme,
            "-configuration", "Debug", "-derivedDataPath", "build", "-destination", destination,
            "-onlyUsePackageVersionsFromResolvedFile", "-parallel-testing-enabled", "NO",
            "test" if action == "test" else "build", cwd=folder)
        if action in ("app", "catalog"):
            binary = folder / "build/Build/Products/Debug-iphonesimulator" / (scheme + ".app")
            launch("ios", device, binary, APPLICATION + (".catalog" if target == "catalog" else ""))


def android(action):
    folder = ROOT / "android"
    if "ANDROID_HOME" not in os.environ and (Path.home() / "Library/Android/sdk").is_dir():
        os.environ["ANDROID_HOME"] = str(Path.home() / "Library/Android/sdk")
    tasks = {"test": [":app:testDebugUnitTest"], "build": [":app:assembleDebug", ":catalog:assembleDebug"]}
    run("./gradlew", *tasks.get(action, [f":{action}:assembleDebug"]), cwd=folder)
    if action in ("app", "catalog"):
        binary = folder / action / "build/outputs/apk/debug" / (action + "-debug.apk")
        launch("android", android_device(), binary, APPLICATION + (".catalog" if action == "catalog" else ""))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["app", "catalog", "build", "test"])
    parser.add_argument("platform", choices=["ios", "android"])
    args = parser.parse_args()
    (ios if args.platform == "ios" else android)(args.action)
