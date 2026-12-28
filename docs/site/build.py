#!/usr/bin/env python3
"""Builds the website that GitHub Pages serves: the Pulse page, the games' page at games/, and every game at an address of its own (/koztac/, /voxelcraft/), taken from the repository as they are now.
  docs/site/build.py <out dir> [--src <extras/src folder>]
Needs nothing but Python. .github/workflows/site.yml runs it and puts the result on the branch Pages serves; nothing here is copied by hand:
- every folder of extras/src/arcade with an index.html is a game (games.json only gives it its place, its Turkish name and its line);
- the built-in games (extras/src/megagames, VoxelCraft) are one page, mega/, opened on one game with ?g=<id>; the big ones have a short address that leads there; their list comes from MegaGames.kt;
- each page gets shim.js in front, so that every game keeps a storage of its own.
Left out: extras/packs/arcade.zip's games by others (their site allows playing them, not handing them out), and VoxelCraft's texture pack (voxel/ has our own)."""
import html, json, os, re, shutil, sys
here = os.path.dirname(os.path.abspath(__file__)); root = os.path.normpath(os.path.join(here, '..', '..'))
out = os.path.abspath(sys.argv[1]); src = sys.argv[sys.argv.index('--src') + 1] if '--src' in sys.argv else os.path.join(root, 'extras', 'src')
read = lambda *p: open(os.path.join(*p), encoding='utf-8').read()
def write(p, s): os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'w', encoding='utf-8').write(s)
LIST = json.loads(read(here, 'games.json')); warn = lambda m: print('::warning::' + m)

if os.path.isdir(out): shutil.rmtree(out)
# the pages that are there already (privacy, media, screenshots, the feature map)
shutil.copytree(os.path.join(root, 'docs'), out, ignore=lambda d, fs: [f for f in fs if f.endswith('.md') or (os.path.samefile(d, os.path.join(root, 'docs')) and f in ('site', 'cards', 'devam', 'icons-svg', 'index.html'))])
write(os.path.join(out, '.nojekyll'), '')
G = out
SHIM = read(here, 'shim.js')
def page(text, game):
    """our script before anything of the game's own, still inside <head> so that the page stays in standards mode"""
    tag = f'<script data-game="{game}">{SHIM}</script><link rel="icon" href="../_site/icon.png">'
    m = re.search(r'<head[^>]*>', text, re.I) or re.search(r'<!doctype[^>]*>', text, re.I); at = m.end() if m else 0
    return text[:at] + tag + text[at:]

# ---- our web games
arc = os.path.join(src, 'arcade'); found = {}
for f in sorted(os.listdir(arc)):
    p = os.path.join(arc, f)
    if os.path.isfile(p):
        # (the people at the tables lie once, with the Games Room; the app asks the game's own folder first)
        if f.endswith('.js'): write(os.path.join(G, f), read(p).replace("['people.bin','../salon/people.bin']", "['../salon/people.bin']"))
        continue
    if f.startswith('_') or not os.path.isfile(os.path.join(p, 'index.html')) or f in LIST['leave_out']: continue
    if os.path.exists(os.path.join(G, f)): raise SystemExit(f'{f}: a folder of docs/ has the name of a game')
    shutil.copytree(p, os.path.join(G, f), ignore=shutil.ignore_patterns('_*', 'tools', 'test*', '*.md', '*.py'))
    for d, _, fs in os.walk(os.path.join(G, f)):
        for h in fs:
            if h.endswith('.html'): q = os.path.join(d, h); write(q, page(read(q), f))
    s = read(p, 'index.html'); t = re.search(r'<title[^>]*>([^<]+)', s, re.I); d = re.search(r'<meta[^>]+name="description"[^>]+content="([^"]+)', s, re.I)
    found[f] = (html.unescape(t[1]).strip() if t else f, html.unescape(d[1]).strip() if d else '')

# Lost Path lies with the app's own pages; its two fonts come from here and not from Google
s = page(read(root, 'app/src/main/assets/lostpath/index.html'), 'lostpath')
write(os.path.join(G, 'lostpath', 'index.html'), re.sub(r'<link rel="stylesheet" href="https://fonts\.googleapis\.com/[^"]*">', '<link rel="stylesheet" href="../_site/fonts/lostpath.css">', s)); found['lostpath'] = ('The Lost Path', '')

# ---- the built-in games and VoxelCraft
kt = read(root, 'app/src/main/java/com/umutk/pulse/extras/gamehub/MegaGames.kt')
items = [(m[1], m[2], bool(m[3])) for m in re.finditer(r'Item\("([^"]+)", "([^"]+)"(, true)?', kt)]
M = os.path.join(G, 'mega'); mega = read(src, 'megagames', 'mega.html')
for a, b in LIST['rename'].items(): mega = re.sub(r'(["\'])' + re.escape(a) + r'\1', lambda m: m[1] + b + m[1], mega)
big = [i for i, _, b in items if b]; boot = read(here, 'mega.js').replace('/*BIG*/[]', json.dumps(big))
tail = mega.rfind('</body>'); mega = mega[:tail] + '<style>' + read(here, 'voxel', 'menu.css') + '</style><script>' + boot + '</script>' + mega[tail:]
write(os.path.join(M, 'index.html'), page(mega, 'mega')); shutil.copy(os.path.join(root, 'app/src/main/assets/mega/three.min.js'), M)
V = os.path.join(src, 'voxelcraft'); vox = os.path.join(here, 'voxel')
for f in os.listdir(V):
    if f.endswith('.js'):
        code = read(V, f)
        for a, b in LIST['words'].items(): code = code.replace(a, b)
        write(os.path.join(M, 'voxel', f), code)
# only our own pictures go out; one the game has and we do not is told, never copied
for d, _, fs in os.walk(V):
    for f in fs:
        if not f.endswith('.png'): continue
        rel = os.path.relpath(os.path.join(d, f), V); q = os.path.join(vox, rel)
        if os.path.isfile(q): os.makedirs(os.path.dirname(os.path.join(M, rel)), exist_ok=True); shutil.copy(q, os.path.join(M, rel))
        else: warn(f'VoxelCraft: no picture of our own for {rel} (docs/site/voxel/draw.py)')
known = set(json.loads(read(vox, 'names.json'))['tiles'])
used = {n for t in re.findall(r'\bt:\[([\d,]+)\]', read(V, 'voxel.js') + read(V, 'biomes.js')) for n in t.split(',') if n}
if used - known: warn('VoxelCraft: tiles with no picture of our own: ' + ' '.join(sorted(used - known, key=int)))

# ---- the two pages
def webp(p):
    """[width, height] of a lossy WebP"""
    b = open(p, 'rb').read(30); return [int.from_bytes(b[26:28], 'little') & 0x3fff, int.from_bytes(b[28:30], 'little') & 0x3fff]
site = os.path.join(out, '_site'); esc = lambda t: html.escape(t, quote=True); BASE = 'https://xumutkx.github.io/Pulse/'
for d in ('games', 'app', 'fonts', 'covers', 'art', 'clips'):
    if os.path.isdir(os.path.join(here, d)): shutil.copytree(os.path.join(here, d), os.path.join(site, d), ignore=shutil.ignore_patterns('index.html', '*.md'))
shutil.copy(os.path.join(here, 'console.css'), site); shutil.copy(os.path.join(root, 'app/src/main/res/mipmap-xxxhdpi/ic_launcher.png'), os.path.join(site, 'icon.png'))
cards = []; seen = set(); has = lambda *p: os.path.isfile(os.path.join(here, *p))
def add(key, meta, url):
    """v: the cover the game has in the app, or the one lettered for the page's language ([en, tr]; none: a cover made from its scene, art/<id>-s.jpg); s: it has a scene; f: a film"""
    n = key.split('/')[-1]; own = f'{key}/cover.jpg' if os.path.isfile(os.path.join(out, key, 'cover.jpg')) else ''
    v = [f'_site/covers/{l}/{n}.jpg' if has('covers', l, n + '.jpg') else own for l in ('en', 'tr')]
    if not v[0] and not has('art', n + '-s.jpg'): warn(f'{key} has no picture (docs/site/art/{n}-s.jpg)')
    c = {**meta, 'id': n, 'u': url, 'v': v if v[0] else 0, 's': int(has('art', n + '.jpg')), 'f': int(has('clips', n + '.mp4'))}
    if 'wip' in c: c['w'] = c.pop('wip')
    cards.append(c); seen.add(key)
for key, meta in LIST['games'].items():
    if key.startswith('mega/'):
        i = key[5:]; slug = re.sub(r'[^a-z0-9]+', '-', meta['t'][0].lower()).strip('-')
        if i not in [x[0] for x in items]: warn(f'{key} is not in MegaGames.kt any more'); continue
        add(key, meta, slug + '/')
        if os.path.exists(os.path.join(out, slug)): raise SystemExit(slug + ': the address is taken')
        write(os.path.join(out, slug, 'index.html'), f'<!doctype html><html lang="en"><meta charset="utf-8"><title>{esc(meta["t"][0])}</title><meta property="og:title" content="{esc(meta["t"][0])}"><meta property="og:description" content="{esc(meta["d"][0])}"><meta property="og:image" content="{BASE}_site/art/{i}.jpg"><meta http-equiv="refresh" content="0;url=../mega/?g={i}"><script>location.replace("../mega/?g={i}")</script><a href="../mega/?g={i}">{esc(meta["t"][0])}</a></html>')
    elif key in found: add(key, meta, key + '/')
for f, (t, d) in found.items():
    if f not in seen: line = re.sub(r'^[^:]{1,40}: ', '', d).split('. ')[0][:140]; add(f, {'g': 'short', 'k': 'act', 'c': '#2e6bd8', 'd2': '#0c1a3a', 't': [t, t], 'd': [line, line]}, f + '/'); warn(f'{f} has no entry in docs/site/games.json (it is on the page with its own title)')
names = LIST['rename']; minis = sorted([[i, names.get(n, n)] for i, n, b in items if not b and 'mega/' + i not in seen], key=lambda m: m[1].lower()); same = {}
for m in minis: same[m[1]] = same.get(m[1], 0) + 1; m[1] += f' {same[m[1]]}' if same[m[1]] > 1 else ''
def fill(page, parts):
    for k, v in parts.items(): page = page.replace(f'/*{k}*/null', v).replace(f'/*{k}*/', v)
    return page
data = json.dumps({'games': cards, 'minis': minis}, ensure_ascii=False, separators=(',', ':')).replace('</', '<\\/')
write(os.path.join(out, 'games', 'index.html'), fill(read(here, 'games', 'index.html'), {'DATA': data, 'NMINI': str(len(minis)), 'LIST': ''.join(f'<li><a href="../{c["u"]}">{esc(c["t"][0])}</a></li>' for c in cards)}))
byid = {c['id']: c for c in cards}
if has('app', 'index.html'): write(os.path.join(out, 'index.html'), fill(read(here, 'app', 'index.html'), {'COVERS': json.dumps([{k: c[k] for k in ('u', 'v', 't', 'c')} for c in sorted(cards, key=lambda c: LIST['front'].index(c['id']) if c['id'] in LIST['front'] else 99) if c['v'] and c['id'] != 'erlik'][:34], ensure_ascii=False), 'SIZES': json.dumps({f[:-5]: webp(os.path.join(here, 'app', 'shots', f)) for f in sorted(os.listdir(os.path.join(here, 'app', 'shots')))})}))
else: shutil.copy(os.path.join(root, 'docs', 'index.html'), out)
total = sum(os.path.getsize(os.path.join(d, f)) for d, _, fs in os.walk(out) for f in fs)
print(f'{len(cards)} games, {len(minis)} mini games, {total / 1e6:.1f} MB in {out}')
