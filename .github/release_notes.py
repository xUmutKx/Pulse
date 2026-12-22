import os
import json
import sys

# The release notes are written in English, one short file per version (.github/notes/<version>.md); a release shows its own file only,
# with its "## New apps" lines drawn as app blocks (icon, line, screenshots, APK; see new_apps below),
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
import re
notes_text = '\n'.join(entries) if entries else 'Fixes and small changes.'
# the heading is printed below (## Pulse <version>), so a title line at the top of the notes file is left out
notes_text = re.sub(r'\A# [^\n]*\n+', '', notes_text.strip())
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
def file_cell(i):
    apk = f"Pulse-{i}-{app_ver}.apk"
    if i in app_ids:
        return f"[`{apk}`](https://github.com/xUmutKx/Pulse/releases/download/v{cur_s}/{apk})"
    # not built this time: the newest file of this app among the earlier releases (its name carries the run number)
    last = latest_apk.get(i)
    return f"[`{last[0]}`]({last[1]})" if last else "—"
standalone = []  # (id, name) of every app on its own
if os.path.isfile('scripts/standalone_apps.txt'):
    for line in open('scripts/standalone_apps.txt', encoding='utf-8'):
        if line.startswith('#') or '|' not in line:
            continue
        i, alias, name, repo, src = line.rstrip('\n').split('|')
        standalone.append((i, name))

# "## New apps": every line that names one of Pulse's apps (or Punk Store) becomes that app's own block: its icon and name,
# the line, its screenshots and its APK, so a new app reads as an app of its own. The pictures come from docs/apps/<id>/shots.txt,
# the features map and the list in scripts/showcase_readme.py (the same ones its page shows); a line that names no app stays a line.
RAW = f"https://raw.githubusercontent.com/xUmutKx/Pulse/{ICON_REF}/"
OUTSIDE = {  # apps that live in their own repository and come inside Pulse
    "Punk Store": {"icon": "punk", "shots": [("Store", "store.png"), ("App page", "app-page.png"), ("Search", "search.png"), ("Profile", "profile.png")],
                   "base": "https://raw.githubusercontent.com/xUmutKx/PunkStore/main/docs/screenshots/",
                   "get": "Inside Pulse (⋮ > Extra apps). On its own: [Punk Store releases](https://github.com/xUmutKx/PunkStore/releases/latest)"},
}
try:
    sys.path.insert(0, 'scripts')
    import showcase_readme as sr
    catalog = sr.catalog()
except Exception:
    sr, catalog = None, {}
def app_shots(i):
    if sr is None or i not in catalog:
        return []
    try:
        sr.PARENT_SHOTS.clear()
        return [(sr.caption(p), RAW + p) for p in sr.shots(catalog[i], sr.features(catalog[i], catalog))][:4]
    except Exception:
        return []
def short(name):
    return name[len('Pulse '):] if name.startswith('Pulse ') else name
def find_app(line):
    names = [(n, ('in', i, n)) for i, n in standalone] + [(short(n), ('in', i, n)) for i, n in standalone if short(n) != n] + [(n, ('out', n, n)) for n in OUTSIDE]
    for n, a in sorted(names, key=lambda x: -len(x[0])):
        if line == n or line.startswith(n + ':') or line.startswith(n + ' '):
            rest = line[len(n):].lstrip(':').strip()
            return a, rest
    return None, line
def app_block(a, text):
    kind, key, name = a
    if kind == 'in':
        icon, shots, get = icon_cell(key, name).replace('width="112" height="112"', 'width="40" height="40"'), app_shots(key), f"**APK:** {file_cell(key)}" if file_cell(key) != "—" else ""
    else:
        o = OUTSIDE[key]
        icon = icon_cell(o['icon'], name).replace('width="112" height="112"', 'width="40" height="40"')
        shots, get = [(c, o['base'] + f) for c, f in o['shots']], o['get']
    out = [f"### {icon} {name}\n" if icon else f"### {name}\n", text[:1].upper() + text[1:] if text else "", ""]
    if shots:
        out.append("| " + " | ".join(c for c, _ in shots) + " |")
        out.append("|" + ":---:|" * len(shots))
        out.append("| " + " | ".join(f'<img src="{u}" width="200" alt="{c}">' for c, u in shots) + " |")
        out.append("")
    out += [get, ""]
    return "\n".join(x for x in out if x is not None)
def new_apps(md):
    lines, out, i = md.split('\n'), [], 0
    while i < len(lines):
        out.append(lines[i])
        if lines[i].strip().lower() != '## new apps':
            i += 1
            continue
        i += 1
        blocks, rest = [], []
        while i < len(lines) and not lines[i].startswith('## '):
            l = lines[i]
            if l.startswith('- '):
                a, text = find_app(l[2:].strip())
                named = re.match(r'([^:]{1,30}): (.+)', l[2:].strip())
                if a: blocks.append(app_block(a, text))
                elif named: blocks.append(f"### {named[1]}\n{named[2][:1].upper() + named[2][1:]}\n")  # a new app that lives inside Pulse only
                else: rest.append(l)
            elif l.strip():
                rest.append(l)
            i += 1
        out.append('')
        out += blocks
        if rest: out += (['### Also new', ''] if blocks else []) + rest
        out.append('')
    return '\n'.join(out)
print(f'## Pulse {cur_s}\n')
print(new_apps(notes_text))

apps = []
for i, name in standalone:
    if file_cell(i) == "—":
        continue  # no APK of it anywhere yet
    # the icon big, the name under it (plain: the apps have no repositories of their own to link to)
    apps.append(f"| {icon_cell(i, name)}<br>**{name}** | {file_cell(i)} |")
print("\n### Pulse's apps on their own\n")
print("| App | APK |\n|:---:|---|")
print("\n".join(apps))
