import json
import os
import subprocess
import sys
# The notes of a release of Pulse's standalone apps: what each file is, and where each app has its own page.
ver = sys.argv[1]
baseline = sys.argv[2] if len(sys.argv) > 2 else ""
app_ids = set(json.loads(sys.argv[3])) if len(sys.argv) > 3 else set()
rows = []
for line in open("scripts/standalone_apps.txt", encoding="utf-8"):
    if line.startswith("#") or "|" not in line:
        continue
    i, alias, name, repo, src = line.rstrip("\n").split("|")
    if i in app_ids:
        apk = f"Pulse-{i}-{ver}.apk"
        download = f"https://github.com/xUmutKx/{repo}/releases/download/v{ver}/{apk}"
        rows.append(f"| {name} | [`{apk}`]({download}) | [{repo}](https://github.com/xUmutKx/{repo}) |")

changed = []
if baseline:
    result = subprocess.run(
        ["git", "diff", "--name-status", "--find-renames", f"{baseline}...HEAD"],
        check=True, capture_output=True, text=True,
    )
    for line in result.stdout.splitlines():
        status, path = line.split("\t", 1)
        changed.append(f"| {status} | `{path}` |")
print(f"""## Pulse's apps on their own ({ver})

Every app of Pulse is also an app of its own: it installs beside Pulse (its own package, `com.umutk.pulse.<name>`), has its own icon and opens straight into that app, with no launcher and no other apps. The looks are all there (Material by default; Windows 95, XP, 7, 10, 11, AMOLED and the others in its settings).

Want everything in one app? Pulse itself (full, lite or mini) has all of them: see the [latest Pulse release](https://github.com/xUmutKx/Pulse/releases/latest).

| App | File | Its own page |
|---|---|---|
""" + ("\n".join(rows) if rows else "| — | No standalone apps were rebuilt | — |") + """

**Pulse Launcher** is the home screen (set it as the home app after installing). **Pulse Core** is Pulse's main app: the task manager, the settings and the toolkit, with no extra apps.

These are built from the same code as Pulse; they ask only for the rights their own app needs, through the same screens as in Pulse. Apps unchanged in this run were not rebuilt; their existing latest releases stay in place. Not every phone has been tested.

### Files changed since the previous release
| State | File |
|---|---|
""" + ("\n".join(changed) if changed else "| — | No tracked files changed. |"))

theme_file = "app/src/main/java/com/umutk/pulse/MessageThemes.kt"
if "messages" in app_ids and os.path.isfile(theme_file):
    print(f"\n### SMS theme source size\n`MessageThemes.kt` is {os.path.getsize(theme_file):,} bytes of source; APK size is measured separately from the release artifact.")
