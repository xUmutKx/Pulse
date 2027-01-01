#!/usr/bin/env python3
"""Builds the website that GitHub Pages serves: the Pulse page, the games' page at games/, and every game at an address of its own (/koztac/, /voxelcraft/), taken from the repository as they are now.
  docs/site/build.py <out dir> [--src <extras/src folder>]
Needs nothing but Python. .github/workflows/site.yml runs it and puts the result on the branch Pages serves; nothing here is copied by hand:
- every folder of extras/src/arcade with an index.html is a game (games.json only gives it its place, its Turkish name and its line);
- the built-in games (extras/src/megagames, VoxelCraft) are one page, mega/, opened on one game with ?g=<id>; the big ones have a short address that leads there; their list comes from MegaGames.kt;
- each page gets shim.js in front, so that every game keeps a storage of its own.
Left out: extras/packs/arcade.zip's games by others (their site allows playing them, not handing them out), and VoxelCraft's texture pack (voxel/ has our own)."""
import hashlib, html, importlib.util, json, os, re, shutil, sys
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
SMALL = os.path.join(root, 'app/src/main/assets/gameicons')
def icon(n):
    """the picture of a game for the tab and the home screen (docs/site/icons.js)"""
    return f'_site/icons/{n}.png' if os.path.isfile(os.path.join(here, 'icons', n + '.png')) else f'_site/icons/{n}.webp' if os.path.isfile(os.path.join(SMALL, n + '.webp')) else '_site/icon.png'
def page(text, game):
    """our script before anything of the game's own, still inside <head> so that the page stays in standards mode"""
    tag = f'<meta name="darkreader-lock"><meta name="color-scheme" content="only light"><script data-game="{game}">{SHIM}</script><link rel="icon" href="../{icon(game)}">'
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
write(os.path.join(G, 'lostpath', 'index.html'), re.sub(r'<link rel="stylesheet" href="https://fonts\.googleapis\.com/[^"]*">', '<link rel="stylesheet" href="../_site/fonts/lostpath.css">', s).replace('src="three.min.js"', 'src="../_site/engine/three.min.js"')); found['lostpath'] = ('The Lost Path', '')

# ---- the built-in games and VoxelCraft: they come from one file of the app, here each is a page of its own on a shared engine (_site/engine/)
kt = read(root, 'app/src/main/java/com/umutk/pulse/extras/gamehub/MegaGames.kt')
items = [(m[1], m[2], bool(m[3])) for m in re.finditer(r'Item\("([^"]+)", "([^"]+)"(, true)?', kt)]
M = os.path.join(out, '_site', 'engine'); mega = read(src, 'megagames', 'mega.html'); big = [i for i, _, b in items if b]
for a, b in LIST['rename'].items(): mega = re.sub(r'(["\'])' + re.escape(a) + r'\1', lambda m: m[1] + b + m[1], mega)
def swap(text, a, b):
    if text.count(a) != 1: warn(f'mega.html: {a[:50]!r} is there {text.count(a)} times, docs/site/build.py wants looking at')
    return text.replace(a, b)
mega = swap(mega, 'function renderHub(){', 'function renderHub(){return;')  # no list
mega = swap(mega, 'out[t[0]]=r.domElement.toDataURL("image/jpeg",.8)}', 'const q=out[t[0]]=document.createElement("canvas");q.width=q.height=220;q.getContext("2d").drawImage(r.domElement,0,0,220,220)}')  # no canvas is read back
mega = swap(mega, '"><img src="\'+th[t[0]]+\'" style="border-radius:50%;clip-path:circle(46%)"></button>\'', '"><b data-th="\'+t[0]+\'"></b></button>\'')
mega = swap(mega, 'L.innerHTML=html;L.classList.add("on");this.shelfOn=true;', 'L.innerHTML=html;L.querySelectorAll("[data-th]").forEach(e=>{const q=th[e.dataset.th];q.style.cssText="width:100%;height:100%;display:block;border-radius:50%;clip-path:circle(46%)";e.replaceWith(q)});L.classList.add("on");this.shelfOn=true;')
css = []; js = []; i = mega.index('>', mega.index('<body')) + 1
def cut(text):
    """takes the scripts and styles out, gives what is left"""
    left = ''; j = 0
    while (m := re.compile(r'<(script|style)\b([^>]*)>').search(text, j)):
        e = text.index('</' + m[1] + '>', m.end()); left += text[j:m.start()]; j = e + len(m[1]) + 3
        if 'src=' not in m[2]: (js if m[1] == 'script' else css).append(text[m.end():e])
    return left + text[j:]
cut(mega[:i]); markup = cut(mega[i:mega.rindex('</body>')])
h0 = markup.index('<div id="hubScreen">'); h1 = markup.index('<div id="gameScreen"')
ids = re.findall(r'<(\w+)[^>]*\bid="([^"]+)"', markup[h0:h1])[1:]
markup = markup[:h0] + '<div id="hubScreen" style="display:none">' + ''.join(f'<{t} id="{n}"></{t}>' for t, n in ids) + '</div>' + markup[h1:]
markup = re.sub(r'<!--.*?-->', '', markup, flags=re.S)
css.append('#pload{position:fixed;inset:0;z-index:99999;background:#000;color:#fff;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:24px;padding:24px;text-align:center;font:600 22px/1.4 system-ui,sans-serif}#pload p{max-width:22em;margin:0}#pload button{min-height:56px;padding:0 28px;border:0;border-radius:14px;background:#e5202b;color:#fff;font:700 19px system-ui,sans-serif}#pload i{width:44px;height:44px;border-radius:50%;border:5px solid #3a3a40;border-top-color:#fff;animation:pld 1s linear infinite}@keyframes pld{to{transform:rotate(1turn)}}')
write(os.path.join(M, 'games.css'), '\n'.join(css)); vers = lambda t: hashlib.sha1(t.encode()).hexdigest()[:8]
write(os.path.join(M, 'body.js'), 'document.body.insertAdjacentHTML("afterbegin",' + json.dumps(markup, ensure_ascii=False) + ');\nif(!window.tr)window.tr=function(e,t){return /^tr/i.test(navigator.language||"")?t:e};')
first, rest = js[0], js[1:]
write(os.path.join(M, 'save.js'), first)
for n, t in enumerate(rest): write(os.path.join(M, f'g{n}.js'), t)
shutil.copy(os.path.join(root, 'app/src/main/assets/mega/three.min.js'), M)
V = os.path.join(src, 'voxelcraft'); vox = os.path.join(here, 'voxel')
spec = importlib.util.spec_from_file_location('vpatch', os.path.join(vox, 'patch.py')); vp = importlib.util.module_from_spec(spec); sys.dont_write_bytecode = True; spec.loader.exec_module(vp)
for f in os.listdir(V):
    if f.endswith('.js'):
        code = read(V, f)
        for a, b in LIST['words'].items(): code = code.replace(a, b)
        if f == 'voxel.js': code = vp.patch(code, read(vox, 'baked', 'bake.json'), warn)
        write(os.path.join(M, 'voxel', f), code)
shutil.copytree(os.path.join(vox, 'baked'), os.path.join(M, 'voxel', 'baked'), ignore=shutil.ignore_patterns('*.json'))
write(os.path.join(M, 'voxel', 'menu.css'), read(here, 'voxel', 'menu.css'))
VER = vers(mega + read(here, 'mega.js') + read(V, 'voxel.js') + read(vox, 'patch.py')); URLS = {}
def single(gid, title, desc, url, pic=''):
    up = '../' * url.count('/'); e = html.escape
    tags = ''.join(f'<script src="{f}?{VER}"></script>' for f in ['three.min.js', 'save.js', 'body.js'] + [f'g{n}.js' for n in range(len(rest))] + ['start.js'])
    write(os.path.join(out, url, 'index.html'), f'<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="darkreader-lock"><meta name="color-scheme" content="only light"><base href="{up}_site/engine/"><script data-game="mega">{SHIM}</script><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no,viewport-fit=cover"><title>{e(title)}</title><meta name="description" content="{e(desc)}"><meta property="og:title" content="{e(title)}"><meta property="og:description" content="{e(desc)}">' + (f'<meta property="og:image" content="https://xumutkx.github.io/Pulse/{pic}">' if pic else '') + f'<link rel="canonical" href="https://xumutkx.github.io/Pulse/{url}"><link rel="icon" href="../{icon(gid)[6:]}"><link rel="stylesheet" href="games.css?{VER}"><script>window.GAME={json.dumps(gid)}</script></head><body><div id="pload"><i></i><p>{e(title)}</p></div>{tags}{'<link rel="stylesheet" href="voxel/menu.css?' + VER + '"><script>(function(){var D=document.documentElement,n=0,t=setInterval(function(){n++;if(n>40){D.classList.add("vxf");clearInterval(t);return}if(!document.getElementById("vxHud")||!document.fonts)return;clearInterval(t);document.fonts.load("20px VxPixel","VOXELCRAFT").then(function(){D.classList.add("vxf")},function(){D.classList.add("vxf")})},100)})()</script>' if gid == 'voxel' else ''}</body></html>')
    URLS[gid] = url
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
for d in ('games', 'app', 'desk', 'fonts', 'covers', 'art', 'clips'):
    if os.path.isdir(os.path.join(here, d)): shutil.copytree(os.path.join(here, d), os.path.join(site, d), ignore=shutil.ignore_patterns('index.html', '*.md', 'tools', 'order.json'))
shutil.copy(os.path.join(here, 'console.css'), site); shutil.copy(os.path.join(root, 'app/src/main/res/mipmap-xxxhdpi/ic_launcher.png'), os.path.join(site, 'icon.png'))
cards = []; seen = set(); has = lambda *p: os.path.isfile(os.path.join(here, *p))
def add(key, meta, url):
    """v: the cover the game has in the app, or the one lettered for the page's language ([en, tr]; none: a cover made from its scene, art/<id>-s.jpg); s: it has a scene; f: a film"""
    n = key.split('/')[-1]; own = f'{key}/cover.jpg' if os.path.isfile(os.path.join(out, key, 'cover.jpg')) else ''
    v = [f'_site/covers/{l}/{n}.jpg' if has('covers', l, n + '.jpg') else own for l in ('en', 'tr')]
    if not v[0] and not has('art', n + '-s.jpg'): warn(f'{key} has no picture (docs/site/art/{n}-s.jpg)')
    c = {**meta, 'id': n, 'u': url, 'v': v if v[0] else 0, 's': int(has('art', n + '.jpg')), 'f': int(has('clips', n + '.mp4'))}
    if 'wip' in c: c['w'] = c.pop('wip')
    if c.pop('soon', 0): c['w'] = c['z'] = 1
    # its promo pictures, in the game's own folder: promo/1.jpg, 2.jpg ...
    pro = os.path.join(out, key, 'promo'); m = sorted((f for f in os.listdir(pro) if re.fullmatch(r'\d+\.(jpg|webp|png)', f)), key=lambda f: int(f.split('.')[0])) if os.path.isdir(pro) else []
    if m: c['m'] = [f'{key}/promo/{f}' for f in m]
    cards.append(c); seen.add(key)
for key, meta in LIST['games'].items():
    if key.startswith('mega/'):
        i = key[5:]; slug = re.sub(r'[^a-z0-9]+', '-', meta['t'][0].lower()).strip('-')
        if i not in [x[0] for x in items]: warn(f'{key} is not in MegaGames.kt any more'); continue
        add(key, meta, slug + '/')
        if os.path.exists(os.path.join(out, slug)): raise SystemExit(slug + ': the address is taken')
        single(i, meta['t'][0], meta['d'][0], slug + '/', f'_site/art/{i}.jpg')
    elif key in found: add(key, meta, key + '/')
for f, (t, d) in found.items():
    if f not in seen: line = re.sub(r'^[^:]{1,40}: ', '', d).split('. ')[0][:140]; add(f, {'g': 'short', 'k': 'act', 'c': '#2e6bd8', 'd2': '#0c1a3a', 't': [t, t], 'd': [line, line]}, f + '/'); warn(f'{f} has no entry in docs/site/games.json (it is on the page with its own title)')
names = LIST['rename']; minis = sorted([[i, names.get(n, n)] for i, n, *_ in json.loads(read(here, 'minis.json')) if 'mega/' + i not in seen], key=lambda m: m[1].lower()); same = {}
for m in minis: same[m[1]] = same.get(m[1], 0) + 1; m[1] += f' {same[m[1]]}' if same[m[1]] > 1 else ''
for i, n, b in items:
    if not b and i not in [m[0] for m in minis] and i not in found and 'mega/' + i not in seen: warn(f'the mini game {i} has no entry in docs/site/minis.json')
kinds = {i: k for i, _, k, *_ in json.loads(read(here, 'minis.json'))}; shelf = []
taken = set(); SLUG = {}
for m in minis:
    slug = re.sub(r'[^a-z0-9]+', '-', m[1].lower()).strip('-') or m[0]
    while slug in taken: slug += '-2'
    taken.add(slug); single(m[0], m[1], f'{m[1]}, a small game to play in the browser.', f'mini/{slug}/'); shelf.append([slug, m[1], kinds.get(m[0], '')]); SLUG[slug] = m[0]; m[0] = slug
write(os.path.join(M, 'start.js'), read(here, 'mega.js').replace('/*URLS*/{}', json.dumps(URLS)).replace('/*BIG*/[]', json.dumps(big)))
# the old addresses (mega/?g=voxel) lead to the new ones
write(os.path.join(G, 'mega', 'index.html'), '<!doctype html><meta charset="utf-8"><title>Pulse</title><style>html{background:#000}</style><script>var u=' + json.dumps(URLS) + '[new URLSearchParams(location.search).get("g")];location.replace("../"+(u||"games/"))</script><noscript><a href="../games/">Games</a></noscript>')
def fresh_fill(page, parts): return fresh(fill(page, parts))
def fill(page, parts):
    for k, v in parts.items(): page = page.replace(f'/*{k}*/null', v).replace(f'/*{k}*/', v)
    return page
# three decks of Last Spoon stand on the shelf as games of their own (they open the same page with ?deck=)
DECKS = ((2, 'Two Piles', 'Çift Yığın', 'Make the sum, drop two.', 'Toplamı tuttur, ikisini at.', '#1f78d8'), (3, 'Two Sides', 'Ters Yüz', 'Everything turns over.', 'Her şey tersine döner.', '#6a2ad0'), (4, 'Bend', 'Esnek', 'One number, two colours.', 'Bir sayı, iki renk.', '#12986a'))
shown = []
for c in cards:
    shown.append(c)
    if c['id'] == 'lastspoon': shown += [{**c, 'id': f'lastspoon{k}', 'u': f'{c["u"]}?deck={k}', 't': [e, t], 'd': [x, y], 'c': col, 'v': [f'salon/deck{k}.jpg', f'salon/deck{k}.tr.jpg'], 's': 0, 'f': 0} for k, e, t, x, y, col in DECKS]
data = json.dumps({'games': shown, 'minis': minis}, ensure_ascii=False, separators=(',', ':')).replace('</', '<\\/')
# the same list as a file, for the library in the Games Room
write(os.path.join(out, 'games', 'list.json'), json.dumps({'games': shown, 'minis': shelf}, ensure_ascii=False, separators=(',', ':')))
write(os.path.join(out, 'games', 'index.html'), fill(read(here, 'games', 'index.html'), {'DATA': data, 'NMINI': str(len(minis)), 'LIST': ''.join(f'<li><a href="../{c["u"]}">{esc(c["t"][0])}</a></li>' for c in cards)}))
byid = {c['id']: c for c in cards}
# every file of the desktop gets the hash of its content in its address: a phone's browser kept the old scripts for hours after a new site went out
def fresh(page):
    def h(m):
        f = os.path.join(here, 'desk', m.group(2))
        return m.group(1) + m.group(2) + ('?v=' + hashlib.sha1(open(f, 'rb').read()).hexdigest()[:10] if os.path.isfile(f) else '') + m.group(3)
    return re.sub(r'((?:src|href)="_site/desk/)([a-z0-9_-]+\.(?:js|css))(")', h, page)
if has('desk', 'index.html'): write(os.path.join(out, 'index.html'), fresh_fill(read(here, 'desk', 'index.html'), {'DATA': json.dumps({'games': [{k: c.get(k) for k in ('id', 'u', 'v', 't', 'd', 'c', 'g', 'k')} for c in shown], 'minis': minis}, ensure_ascii=False, separators=(',', ':')).replace('</', '<\\/'), 'NALL': str(len(cards) + len(minis))}))
else: shutil.copy(os.path.join(root, 'docs', 'index.html'), out)
# ---- every game as an app of its own: a manifest, an icon and a service worker with the list of the game's files (docs/site/app.js, sw.js)
shutil.copytree(os.path.join(here, 'icons'), os.path.join(site, 'icons'))
for f in os.listdir(SMALL):
    if not has('icons', f[:-5] + '.png'): shutil.copy(os.path.join(SMALL, f), os.path.join(site, 'icons', f))
KEYS = {c['id'] for c in cards}
write(os.path.join(out, 'games', 'app.webmanifest'), json.dumps({'name': 'Pulse Game Hub', 'short_name': 'Game Hub', 'start_url': './', 'scope': '../', 'display': 'standalone', 'background_color': '#0b0d14', 'theme_color': '#0b0d14', 'categories': ['games'], 'icons': [{'src': '../_site/icons/hub.png', 'sizes': '512x512', 'type': 'image/png', 'purpose': p} for p in ('any', 'maskable')]}))
shutil.copy(os.path.join(here, 'app.js'), os.path.join(site, 'app.js'))
SW = read(here, 'sw.js'); sums = {}
def mark(rel):
    if rel not in sums: b = open(os.path.join(out, rel), 'rb').read(); sums[rel] = (hashlib.sha1(b).hexdigest()[:10], len(b))
    return sums[rel]
def refs(rel, folder):
    """the files of the site a page or script names, as the page in <folder> sees them"""
    t = read(out, rel); r = set()
    for u in re.findall(r"""["'`(=]((?:\.\./)*[\w./-]+\.(?:js|css|bin|json|webp|png|jpg|jpeg|mp3|ogg|wav|woff2|glb|wasm|html))\b""", t):
        for d in {folder, os.path.dirname(rel)}:
            p = os.path.normpath(os.path.join(d, u))
            if not p.startswith('..') and os.path.isfile(os.path.join(out, p)): r.add(p)
    return r
def app(folder, names, n, base=''):
    d = os.path.join(out, folder); lang = lambda i: names[i] if len(names) > i else names[0]; todo = [os.path.join(os.path.relpath(q, out), f) for q, _, fs in os.walk(d) for f in fs]; seen_ = set()
    up = '../' * (folder.strip('/').count('/') + 1); pic = icon(n if n in KEYS or has('icons', n + '.png') else SLUG.get(n, n)); todo += [pic, '_site/app.js', '_site/icon.png']
    while todo:
        p = todo.pop()
        if p in seen_ or p.endswith(('cover.jpg', 'icon-full.png')) or '/promo/' in p: continue
        seen_.add(p)
        if p.endswith(('.html', '.js', '.css')) and 'three.min' not in p: todo += refs(p, base or folder.strip('/'))
    if n == 'voxel': seen_ |= {os.path.relpath(os.path.join(q, f), out) for q, _, fs in os.walk(M) for f in fs if 'voxel' in q or f.endswith('.png')}
    idx = os.path.join(folder, 'index.html'); mb = sum(mark(p)[1] for p in seen_) / 1048576; mb = f'{mb:.1f}' if mb >= .1 else '0.1'
    t = read(out, idx); to = '../../' if base else up; at = '../../' + folder if base else './'
    tag = f'<script src="{to}_site/app.js" data-id="{n}" data-at="{at}" data-mb="{mb}" data-icon="{to}{pic}" data-name="{html.escape(json.dumps([lang(0), lang(1)], ensure_ascii=False))}"></script>'
    # after shim.js, which draws the button and says the language
    k = t.index('</script>', t.index('<script data-game=')) + 9; write(os.path.join(out, idx), t[:k] + tag + t[k:]); sums.pop(idx, None)
    for i, f in ((0, 'app'), (1, 'app-tr')):
        write(os.path.join(d, f + '.webmanifest'), json.dumps({'name': lang(i), 'short_name': lang(i)[:24], 'lang': ('en', 'tr')[i], 'start_url': './?app', 'scope': './', 'display': 'fullscreen', 'display_override': ['fullscreen', 'standalone'], 'orientation': 'any', 'background_color': '#0b0d14', 'theme_color': '#0b0d14', 'categories': ['games'],
            'icons': [{'src': up + pic, 'sizes': '512x512' if 'icons/' in pic and pic.endswith('png') else '192x192', 'type': 'image/webp' if pic.endswith('webp') else 'image/png', 'purpose': p} for p in ('any', 'maskable')]}, ensure_ascii=False)); seen_.add(os.path.join(folder, f + '.webmanifest'))
    files = {os.path.relpath(p, folder): mark(os.path.normpath(p))[0] for p in sorted(seen_)}
    write(os.path.join(d, 'sw.js'), SW.replace('/*ID*/', n).replace('/*VER*/', hashlib.sha1(json.dumps(files).encode()).hexdigest()[:10]).replace('/*LIST*/{}', json.dumps(files, separators=(',', ':'))))
    return mb
sizes = {}
for c in cards: sizes[c['id']] = app(c['u'], c['t'], c['id'], '_site/engine' if c['u'].strip('/') not in found else '')
for s, t, *_ in shelf: app(f'mini/{s}/', [t], s, '_site/engine')
for d, _, fs in os.walk(out):
    if 'index.html' not in fs or d.startswith(os.path.join(out, 'mini')): continue
    t = read(d, 'index.html'); base = re.search(r'<base href="([^"]+)"', t); t = re.sub(r'(<script\b[^>]*>).*?</script>', r'\1', t, flags=re.S)
    for u in set(re.findall(r'<(?:script|link|img)\b[^>]*?(?:src|href)="([^":{}+]+?)(?:\?[^"]*)?"', t)):
        if not os.path.exists(os.path.join(d, base[1] if base else '', u)): warn(f'{os.path.relpath(d, out)}: {u} is not there')
total = sum(os.path.getsize(os.path.join(d, f)) for d, _, fs in os.walk(out) for f in fs)
print(f'{len(cards)} games, {len(minis)} mini games, {total / 1e6:.1f} MB in {out}')
