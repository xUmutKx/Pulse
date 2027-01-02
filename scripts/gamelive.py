#!/usr/bin/env python3
"""The games one by one, as Game Hub reads them to say that there is an update: gamelive.py <folder>
Every game of extras/src/arcade becomes <id>.zip, the built-in ones and VoxelCraft's scripts too, and games.json says what is in each (file: SHA-256).
.github/workflows/games.yml puts the folder on the branch "games" whenever a game changes on main, so a game is brought up to date without a new Pulse. Saves live in the page's own store and are not touched."""
import hashlib, io, json, os, re, sys, tempfile, zipfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arcadepack as ap
src = os.path.join(ap.root, 'extras', 'src'); out = sys.argv[1]; os.makedirs(out, exist_ok=True)

def read(d, keep):
    r = {}
    for p, ds, fs in os.walk(d):
        ds[:] = sorted(x for x in ds if not x.startswith('_') and x != 'tools')
        for f in sorted(fs):
            rel = os.path.relpath(os.path.join(p, f), d).replace(os.sep, '/')
            if not f.startswith('_') and keep(rel): r[rel] = open(os.path.join(p, f), 'rb').read()
    return r

def game(d):
    r = read(d, lambda f: True)
    if os.path.basename(d) == 'kose':
        with tempfile.TemporaryDirectory() as t:
            ap.nest(os.path.dirname(d), t); r.update(read(t, lambda f: True))
    for f in r:
        if f.endswith(('.html', '.js')):
            t = r[f].decode('utf-8', 'surrogateescape')
            if f.endswith('.html') and '/' not in f: t = ap.whole(t, os.path.dirname(d))
            r[f] = ap.relabel(t).encode('utf-8', 'surrogateescape')
    return r

def name(r, i):
    m = re.search(rb'<title[^>]*>([^<]{1,80})</title>', r.get('index.html', b'')); return m.group(1).decode('utf-8', 'replace').strip() if m else i

old = {}
if os.path.isfile(os.path.join(out, 'games.json')): old = json.load(open(os.path.join(out, 'games.json'), encoding='utf-8')).get('games', {})
l = {}
def add(i, r, kind, n):
    b = io.BytesIO()
    with zipfile.ZipFile(b, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for f in sorted(r):
            q = zipfile.ZipInfo(f, date_time=(2026, 1, 1, 0, 0, 0)); q.compress_type = zipfile.ZIP_DEFLATED; z.writestr(q, r[f])
    f = {k: hashlib.sha256(v).hexdigest() for k, v in sorted(r.items())}
    if old.get(i, {}).get('f') == f and os.path.isfile(os.path.join(out, i + '.zip')): l[i] = old[i]; return
    b = b.getvalue(); open(os.path.join(out, i + '.zip'), 'wb').write(b); l[i] = {'n': n, 'k': kind, 'size': len(b), 'sha': hashlib.sha256(b).hexdigest(), 'f': f}; print('new', i, len(b))

arc = os.path.join(src, 'arcade')
for i in sorted(os.listdir(arc)):
    d = os.path.join(arc, i)
    if not re.fullmatch(r'[a-z0-9]{1,40}', i) or not os.path.isfile(os.path.join(d, 'index.html')): continue
    r = game(d)
    # only our own ones: a page that names another shelf is not ours to hand out
    if any(re.search(rb'(?i)arcade ?shelf', v) for f, v in r.items() if f.endswith(('.html', '.js'))): continue
    add(i, r, 'table' if i in ap.TABLES else 'arcade', name(r, i))
# the same games as one works on them elsewhere: dev/<id>.zip has the folder as it is, the shared files beside it and the guide
dev = os.path.join(out, 'dev'); os.makedirs(dev, exist_ok=True)
for f in os.listdir(dev):
    if f[:-4] not in l: os.remove(os.path.join(dev, f))
for i in list(l):
    d = os.path.join(arc, i); page = open(os.path.join(d, 'index.html'), encoding='utf-8').read()
    r = {f'{i}/{k}': v for k, v in read(d, lambda f: True).items()}
    for f in ['_GELISTIRME.md'] + sorted(set(re.findall(r'src="\.\./(_\w+\.js|[a-z0-9]+/\w+\.js)"', page))): r[f] = open(os.path.join(arc, f), 'rb').read()
    if '_table.js' in r: r['salon/people.bin'] = open(os.path.join(arc, 'salon', 'people.bin'), 'rb').read()   # the faces round the table
    with zipfile.ZipFile(os.path.join(dev, i + '.zip'), 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for f in sorted(r):
            q = zipfile.ZipInfo(f, date_time=(2026, 1, 1, 0, 0, 0)); q.compress_type = zipfile.ZIP_DEFLATED; z.writestr(q, r[f])
# what the site says of each (docs/site/games.json): the names in both languages, the shelf, the colours and whether it is still being made, so that Game Hub knows a game that is newer than the APK
say = json.load(open(os.path.join(ap.root, 'docs', 'site', 'games.json'), encoding='utf-8'))['games']
for i in l:
    l[i].pop('a', None)
    if i in say: l[i]['a'] = say[i]
add('megagames', read(os.path.join(src, 'megagames'), lambda f: True), 'pack', 'Built-in games')
add('voxelcraft', read(os.path.join(src, 'voxelcraft'), lambda f: f.endswith('.js')), 'pack', 'VoxelCraft')
for f in os.listdir(out):
    if f.endswith('.zip') and f[:-4] not in l: os.remove(os.path.join(out, f))
json.dump({'games': l}, open(os.path.join(out, 'games.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=0, sort_keys=True)
print(len(l), 'games')
