import os
import json
import sys

# The release notes are written in English, one short file per version (.github/notes/<version>.md); a release shows its own file only,
# then the table of Pulse's apps on their own (icon, name, APK). Nothing else goes into the release body.
# YAPILACAKLAR.md is the author's own work log (Turkish) and never goes into a release.
cur_s, prev_s = sys.argv[1], sys.argv[2]
app_ver = sys.argv[4] if len(sys.argv) > 4 else cur_s
app_ids = set(json.loads(sys.argv[5])) if len(sys.argv) > 5 else set()
cur = tuple(int(x) for x in cur_s.split('.'))
prev = tuple(int(x) for x in prev_s.split('.')) if prev_s and all(x.isdigit() for x in prev_s.split('.')) else (0, 0, 0)
entries = []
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
import re
latest_apk = {}
if os.path.isfile('last_apps.tsv'):
    for row in open('last_apps.tsv', encoding='utf-8'):
        cols = row.rstrip('\n').split('\t')
        if len(cols) < 3:
            continue
        m = re.fullmatch(r'Pulse-([a-z0-9]+)-[0-9.]+\.apk', cols[0])
        if not m:
            continue
        if m.group(1) not in latest_apk or cols[2] > latest_apk[m.group(1)][2]:
            latest_apk[m.group(1)] = (cols[0], cols[1], cols[2])
# each app's launcher icon (.github/release-icons/<id>.png, made by scripts/gen_release_icons.py), from this very commit
ICON_REF = os.environ.get('GITHUB_SHA') or 'main'
def icon_cell(i, name):
    if not os.path.isfile(f'.github/release-icons/{i}.png'):
        return ''
    return f'<img src="https://raw.githubusercontent.com/xUmutKx/Pulse/{ICON_REF}/.github/release-icons/{i}.png" width="112" height="112" alt="{name}">'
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
            # not built this time: the newest file of this app among the earlier releases (its name carries the run number)
            last = latest_apk.get(i)
            file_cell = f"[`{last[0]}`]({last[1]})" if last else "—"
        # the icon big, the name under it (plain: the apps have no repositories of their own to link to)
        apps.append(f"| {icon_cell(i, name)}<br>**{name}** | {file_cell} |")
print("\n### Pulse's apps on their own\n")
print("| App | APK |\n|:---:|---|")
print("\n".join(apps))
