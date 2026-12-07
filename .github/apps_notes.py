import json
import os
import sys
# The notes of a release of Pulse's standalone apps: this version's notes (.github/notes/<Pulse version>.md) and a table of the apps (icon, name, APK). Nothing else.
ver = sys.argv[1]
baseline = sys.argv[2] if len(sys.argv) > 2 else ""  # (kept for the workflow's call; the body no longer lists changed files)
app_ids = set(json.loads(sys.argv[3])) if len(sys.argv) > 3 else set()
# each app's launcher icon (.github/release-icons/<id>.png, made by scripts/gen_release_icons.py), from this very commit
ICON_REF = os.environ.get("GITHUB_SHA") or "main"


def icon_cell(i, name):
    if not os.path.isfile(f".github/release-icons/{i}.png"):
        return ""
    return f'<img src="https://raw.githubusercontent.com/xUmutKx/Pulse/{ICON_REF}/.github/release-icons/{i}.png" width="72" height="72" alt="{name}">'


rows = []
for line in open("scripts/standalone_apps.txt", encoding="utf-8"):
    if line.startswith("#") or "|" not in line:
        continue
    i, alias, name, repo, src = line.rstrip("\n").split("|")
    if i in app_ids:
        apk = f"Pulse-{i}-{ver}.apk"
        download = f"https://github.com/xUmutKx/{repo}/releases/download/v{ver}/{apk}"
        rows.append(f"| {icon_cell(i, name)} | [{name}](https://github.com/xUmutKx/{repo}) | [`{apk}`]({download}) |")

# the notes of the Pulse version these apps are built from (the app version is <Pulse version>.<run number>)
pulse_ver = ver.rsplit(".", 1)[0]
notes = f".github/notes/{pulse_ver}.md"
print(f"## Pulse's apps on their own ({ver})\n")
if os.path.isfile(notes):
    print(open(notes, encoding="utf-8").read().strip() + "\n")
print("| | App | APK |\n|---|---|---|")
print("\n".join(rows) if rows else "| | — | — |")
