import os
import json
import subprocess
import sys

# The release notes are written in English, one short file per version (.github/notes/<version>.md); a release shows its own file only.
# YAPILACAKLAR.md is the author's own work log (Turkish) and never goes into a release.
cur_s, prev_s = sys.argv[1], sys.argv[2]
baseline = sys.argv[3] if len(sys.argv) > 3 else ""
app_ver = sys.argv[4] if len(sys.argv) > 4 else cur_s
app_ids = set(json.loads(sys.argv[5])) if len(sys.argv) > 5 else set()
cur = tuple(int(x) for x in cur_s.split('.'))
prev = tuple(int(x) for x in prev_s.split('.')) if prev_s and all(x.isdigit() for x in prev_s.split('.')) else (0, 0, 0)
entries = []


def changed_files():
    if not baseline:
        return []
    result = subprocess.run(
        ["git", "diff", "--name-status", "--find-renames", f"{baseline}...HEAD"],
        check=True, capture_output=True, text=True,
    )
    return [line.split("\t", 1) for line in result.stdout.splitlines()]


files_changed = changed_files()
def _ver(n):
    # a file that is not <version>.md (e.g. play-whatsnew-1.0.400.md) sorts first and is skipped below
    try:
        return tuple(int(x) for x in n[:-3].split('.'))
    except ValueError:
        return (0,)
if os.path.isdir('.github/notes'):
    for name in sorted(os.listdir('.github/notes'), key=_ver):
        if not name.endswith('.md'):
            continue
        try:
            v = tuple(int(x) for x in name[:-3].split('.'))
        except ValueError:
            continue
        # only this version's own notes: older versions are not repeated in a release
        if v == cur:
            text = open(os.path.join('.github/notes', name), encoding='utf-8').read().strip()
            entries.append(text)
print(f'## Pulse {cur_s}\n')
print('\n'.join(entries) if entries else 'Fixes and small changes.')
apps = []
if os.path.isfile('scripts/standalone_apps.txt'):
    for line in open('scripts/standalone_apps.txt', encoding='utf-8'):
        if line.startswith('#') or '|' not in line:
            continue
        i, alias, name, repo, src = line.rstrip('\n').split('|')
        apk = f"Pulse-{i}-{app_ver}.apk"
        if i in app_ids:
            download = f"https://github.com/xUmutKx/Pulse/releases/download/v{cur_s}/{apk}"
            file_cell = f"[`{apk}`]({download})"
        else:
            existing_apk = f"Pulse-{i}-{prev_s}.apk"
            download = f"https://github.com/xUmutKx/Pulse/releases/download/v{prev_s}/{existing_apk}"
            file_cell = f"[`{existing_apk}`]({download})"
        apps.append(f"| {name} | {file_cell} | [{repo}](https://github.com/xUmutKx/{repo}) |")
print(f"""
### Which file: Pulse, all in one
| File | What it is |
|---|---|
| `Pulse-{cur_s}.apk` | **Full**: every app and tool, with Pulse AI (chat and speech to text on the phone). Most phones. |
| `Pulse-{cur_s}-lite.apk` | **Lite**: the full app without Pulse AI, smaller. Every other app and tool is in. |
| `Pulse-{cur_s}-mini.apk` | **Mini (safe)**: lite without the tools that need sensitive rights: no root or Shizuku, no SMS / MMS, no accessibility services (App lock, auto clicker, cache cleaner, keyboard helper), no APK installing (ArtCraft, in-app updates), no call log, no secure settings; its launcher names all start with Pulse. Pick this one if a virus scanner or ObtainX / Obtainium warns about Pulse. |
| `Pulse-{cur_s}-32bit.apk` | Lite for older 32-bit phones. |
| `PulseWatch.apk` | Pulse Watch, for Wear OS watches. |

### Which file: each app on its own
Every app of Pulse is also an app of its own: it installs beside Pulse (its own package, `com.umutk.pulse.<name>`), has its own icon and opens straight into that app, with no launcher and no other apps; all the looks are in it (Material by default). **Pulse Launcher** is the home screen (set it as the home app after installing); **Pulse Core** is Pulse's main app (the task manager, the settings and the toolkit) with no extra apps.

| App | File | Its own page |
|---|---|---|
""" + "\n".join(apps) + """

""")
print(f"""### Why a scanner may flag the full and lite apps
Pulse is an all-in-one app, so the full and lite APKs ask for rights that, taken together, look like what banking trojans ask for: it can be your **SMS app** (Messages), it has **accessibility services** (App lock, auto clicker, the cache cleaner that presses "Clear cache" in each app's settings), optional **root / Shizuku** tools, **APK installing**, the **call log** and **drawing over other apps**. A scanner sees only that list, not what the code does: Pulse sends none of your data anywhere and never touches other apps' data, and all the code is in this repository. If that worries you, use the **mini** APK: it has none of those rights.

Android 5 and newer (Pulse AI needs Android 9 and a 64-bit phone). Updating keeps your settings (mini, lite and full are the same app: one can replace another). Not every phone has been tested: a crash report can be made in Settings > Report > Create crash report.

[README and videos](https://github.com/xUmutKx/Pulse#readme)""")

print("\n### Changed files since the previous release")
print("| State | File |")
print("|---|---|")
for row in files_changed:
    status, path = row
    print(f"| {status} | `{path}` |")
if not files_changed:
    print("| — | No tracked files changed. |")

theme_source = "app/src/main/java/com/umutk/pulse/MessageThemes.kt"
current_messages_apk = f"files/Pulse-messages-{app_ver}.apk"
previous_messages_apks = [
    os.path.join("files/previous-messages", name)
    for name in os.listdir("files/previous-messages")
] if os.path.isdir("files/previous-messages") else []
if "messages" in app_ids and os.path.isfile(theme_source):
    source_size = os.path.getsize(theme_source)
    print(f"\n### SMS theme size\nThe theme source file is {source_size:,} bytes.")
    if os.path.isfile(current_messages_apk):
        current_size = os.path.getsize(current_messages_apk)
        if previous_messages_apks:
            previous_size = os.path.getsize(previous_messages_apks[0])
            delta = current_size - previous_size
            sign = "+" if delta >= 0 else ""
            print(f"Messages standalone APK: {current_size:,} bytes; previous APK: {previous_size:,} bytes; change: {sign}{delta:,} bytes.")
        else:
            print(f"Messages standalone APK: {current_size:,} bytes; a previous APK was unavailable for comparison.")
    print("The APK delta is for the complete Messages app, not an isolated measurement of theme code.")
