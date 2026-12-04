#!/usr/bin/env python3
"""Print standalone app IDs affected since a Git ref; shared code changes select all apps."""

import argparse
import json
import re
import subprocess
from pathlib import PurePosixPath

APP_OWNED_ROOT_FILES = {
    "app/src/main/java/com/umutk/pulse/Messages.kt": "messages",
    "app/src/main/java/com/umutk/pulse/MessageThemes.kt": "messages",
    "app/src/main/java/com/umutk/pulse/MonitorService.kt": "core",
    "app/src/main/java/com/umutk/pulse/MoreSettings.kt": "core",
    "app/src/main/java/com/umutk/pulse/features/FileJobs.kt": "files",
    "app/src/main/java/com/umutk/pulse/features/Thumbs.kt": "files",
}

SHARED_PATHS = {
    "build.gradle.kts",
    "settings.gradle.kts",
    "gradle.properties",
    "app/src/main/java/com/umutk/pulse/MainActivity.kt",
    "app/src/main/java/com/umutk/pulse/Ui.kt",
    "app/src/main/java/com/umutk/pulse/Controls.kt",
    "app/src/main/java/com/umutk/pulse/PTheme.kt",
}

BUILD_PATHS = {"build.gradle.kts", "settings.gradle.kts", "gradle.properties", "app/build.gradle.kts", "lean/build.gradle.kts"}

VERSION_ONLY_PATTERNS = {
    "app/build.gradle.kts": (
        r"val standaloneVersionName = .*",
        r"\?\.trim\(\)\?\.takeIf \{ it\.isNotEmpty\(\) \}",
        r"val standaloneVersionCode = .*",
        r"\?\.toIntOrNull\(\)",
        r"versionCode = \d+",
        r'versionName = "[^"]+"',
        r"versionCode = standaloneVersionCode \?: \d+",
        r'versionName = standaloneVersionName \?: "[^"]+"',
    ),
    "lean/build.gradle.kts": (
        r"val appVersion = .*",
        r"val appCode = .*",
        r"val standaloneVersionName = .*",
        r"val standaloneVersionCode = .*",
        r"versionCode = (?:appCode|standaloneVersionCode)",
        r"versionName = (?:appVersion|standaloneVersionName)",
    ),
}


def read_apps():
    apps = {}
    with open("scripts/standalone_apps.txt", encoding="utf-8") as source:
        for line in source:
            if line.startswith("#") or "|" not in line:
                continue
            app_id, _, _, _, sources = line.rstrip("\n").split("|")
            apps[app_id] = sources.split(",")
    return apps


def path_matches(path, pattern):
    if not any(char in pattern for char in "*?["):
        return path == pattern or path.startswith(pattern.rstrip("/") + "/")
    return PurePosixPath(path).match(pattern)


def ignored(path):
    return (
        path.startswith((".github/", "docs/", "ci/"))
        or path in {
            "README.md", "LICENSE", "THIRD_PARTY.md", "YAPILACAKLAR.md",
            "scripts/changed_standalone_apps.py",
        }
        or (
            not path.startswith(("app/src/main/res/", "app/src/main/assets/"))
            and path.endswith((".md", ".png", ".jpg", ".jpeg", ".webp"))
        )
    )


def changed_lines(base, head, path):
    result = subprocess.run(
        ["git", "diff", "--unified=0", f"{base}...{head}", "--", path],
        check=True,
        capture_output=True,
        text=True,
    )
    lines = []
    for line in result.stdout.splitlines():
        if line.startswith(("+", "-")) and not line.startswith(("+++", "---")):
            content = line[1:].strip()
            if content:
                lines.append(content)
    return lines


def is_version_only_change(path, base, head):
    patterns = VERSION_ONLY_PATTERNS.get(path)
    if not patterns:
        return False
    lines = changed_lines(base, head, path)
    return bool(lines) and all(
        any(re.fullmatch(pattern, line) for pattern in patterns)
        for line in lines
    )


def manifest_apps(base, head, app_ids):
    lines = changed_lines(base, head, "app/src/main/AndroidManifest.xml")
    if not lines:
        return None
    affected = set()
    for line in lines:
        match = re.search(r'android:name="\.?([^"]+)"', line)
        if not match:
            return None
        name = match.group(1).lower()
        if "music" in name:
            affected.add("music")
        elif "video" in name:
            affected.add("video")
        elif "office" in name:
            affected.add("office")
        else:
            return None
    return affected if affected and affected <= app_ids else None


def affected_apps(paths, apps):
    app_ids = set(apps)
    affected = set()
    shared_change = False

    for path in paths:
        if ignored(path):
            continue
        # only the build itself and the standalone apps' own shared library rebuild every app; Pulse's shared UI,
        # resources and assets do not (an app none of whose own files changed is not built again)
        if path in BUILD_PATHS or path.startswith(("app/src/main/java/com/umutk/pulse/leanshared/", "gradle/", "lean/src/main/")):
            shared_change = True
            continue
        if path in SHARED_PATHS or path.startswith(("app/src/main/res/", "app/src/main/assets/", "app/src/main/jniLibs/")):
            continue
        owned_app = APP_OWNED_ROOT_FILES.get(path)
        if owned_app in app_ids:
            affected.add(owned_app)
            continue
        if path.startswith("lean/src/apps/"):
            app_id = path.removeprefix("lean/src/apps/").split("/", 1)[0]
            if app_id in app_ids:
                affected.add(app_id)
                continue

        matches = {
            app_id
            for app_id, patterns in apps.items()
            if any(path_matches(path, pattern) for pattern in patterns)
        }
        if matches:
            affected.update(matches)
        elif path.startswith("lean/") and path.endswith(".gradle.kts"):
            shared_change = True

    return sorted(app_ids if shared_change else affected)


def affected_apps_since(paths, apps, base, head):
    direct = set()
    remaining = []
    for path in paths:
        if path in VERSION_ONLY_PATTERNS and is_version_only_change(path, base, head):
            continue
        if path == "app/src/main/AndroidManifest.xml":
            app_ids = manifest_apps(base, head, set(apps))
            if app_ids is not None:
                direct.update(app_ids)
                continue
        remaining.append(path)
    return sorted(set(affected_apps(remaining, apps)) | direct)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("base", help="Base Git ref; use the last published release tag")
    parser.add_argument("head", nargs="?", default="HEAD")
    parser.add_argument("--paths", nargs="*", help="Classify explicit paths instead of reading Git")
    args = parser.parse_args()

    if args.paths is not None:
        paths = args.paths
        selected = affected_apps(paths, read_apps())
    else:
        result = subprocess.run(
            ["git", "diff", "--name-only", f"{args.base}...{args.head}"],
            check=True,
            capture_output=True,
            text=True,
        )
        paths = result.stdout.splitlines()
        selected = affected_apps_since(paths, read_apps(), args.base, args.head)
    print(json.dumps(selected))


if __name__ == "__main__":
    main()
