#!/usr/bin/env python3
"""Builds extras/packs/arcade.zip, the Arcade web games of Game Hub.
  arcadepack.py <games-folder>   one folder per game (its .html, art), covers in assets/arcade/<folder>.webp
  arcadepack.py --own            lays our own games (extras/src/arcade/<id>/) over the pack that is there
  arcadepack.py --tables         extras/packs/tables.zip: only our card and tile games (small, there at once); its size goes in the "tables" entry
  arcadepack.py --zip <built>    only zips an already built folder (<id>/index.html, cover.jpg)
Prints size and SHA-256: put them in the "arcade" entry of HdWalls.fallback (InlinePack.kt) and raise its version."""
import base64, hashlib, io, os, re, shutil, sys, tempfile, zipfile
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
out = os.path.join(root, 'extras', 'packs', 'arcade.zip')

def nest(src, kose):
    """Last Isle also lives inside 3 4 5 Player Games (its folder ada/): the same files, so nothing is written twice in the sources."""
    d = os.path.join(src, 'sonada'); os.makedirs(os.path.join(kose, 'ada'), exist_ok=True)
    for f in os.listdir(d):
        if f.startswith('cover'): continue
        b = open(os.path.join(d, f), 'rb').read()
        if f.endswith('.html'): b = whole(b.decode('utf-8'), src).encode('utf-8')
        open(os.path.join(kose, 'ada', f), 'wb').write(b)

def build(src, dst):
    from PIL import Image
    covers = os.path.join(src, 'assets', 'arcade'); cov = {}
    if os.path.isdir(covers):
        for f in os.listdir(covers): cov[f.split('.')[0]] = os.path.join(covers, f)
    def shrink(raw):
        im = Image.open(io.BytesIO(raw)); im.load()
        if max(im.size) > 1024: im.thumbnail((1024, 1024))
        o = io.BytesIO(); im.save(o, 'WEBP', quality=72, method=6); b = o.getvalue()
        return b if len(b) < len(raw) else raw
    def rep(m):
        try: return 'data:image/webp;base64,' + base64.b64encode(shrink(base64.b64decode(m.group(2)))).decode()
        except Exception: return m.group(0)
    n = 0
    for d in sorted(os.listdir(src)):
        p = os.path.join(src, d)
        if d in ('assets', 'guides', 'experiments') or not os.path.isdir(p): continue
        fs = os.listdir(p)
        main = d + '.html' if d + '.html' in fs else ('index.html' if 'index.html' in fs else next((f for f in fs if f.endswith('.html')), None))
        if not main: continue
        o = os.path.join(dst, re.sub(r'[^a-z0-9]', '', d.lower())); os.makedirs(o)
        for r, _, files in os.walk(p):
            for f in files:
                rel = os.path.relpath(os.path.join(r, f), p); b = open(os.path.join(r, f), 'rb').read()
                name = 'index.html' if rel == main else rel
                if name.endswith(('.html', '.js')):
                    t = b.decode('utf-8', 'surrogateescape')
                    if name.endswith('.html'): t = re.sub(r'^\s*<!--.*?-->\s*', '', t, count=1, flags=re.S)  # design notes, not the game
                    t = re.sub(r'data:(image/(?:webp|png|jpeg));base64,([A-Za-z0-9+/=]+)', rep, t)
                    # pages saved from the site have its address in front of pictures made in the page (a data: URL): the site answers 403, so it is taken off
                    t = re.sub(r'https://(?:www\.)?thearcadeshelf\.com/[^/"\'`$]+/(?=\$\{)', '', t)
                    b = t.encode('utf-8', 'surrogateescape')
                # the pictures of a game's page in Game Hub (promo/): a phone needs no more than 960 px of them; the folder keeps the originals
                elif name.startswith('promo/') and name.endswith('.jpg'):
                    im = Image.open(io.BytesIO(b)).convert('RGB'); im.thumbnail((960, 960)); q = io.BytesIO(); im.save(q, 'JPEG', quality=64, optimize=True, progressive=True)
                    if q.tell() < len(b): b = q.getvalue()
                os.makedirs(os.path.dirname(os.path.join(o, name)), exist_ok=True)
                open(os.path.join(o, name), 'wb').write(b)
        if d in cov:
            im = Image.open(cov[d]).convert('RGB'); im.thumbnail((600, 900)); im.save(os.path.join(o, 'cover.jpg'), quality=82)
        if d == 'kose': nest(src, o)
        n += 1
    print(n, 'games', file=sys.stderr)

def relabel(t):
    """The way out of a game says Exit (Pulse closes the game on it). Where a page names whose game it is, that stays."""
    for a, b in ((r'go back to the Arcade Shelf', 'go back to Game Hub'), (r'🏠\s*ARCADE(?: SHELF)?', 'EXIT'),
                 (r'🏠\s*(?:Back to [Tt]he )?(?:The )?Arcade(?: Shelf)?', 'Exit'), (r'(?:Back|Return) to (?:[Tt]he )?Arcade Shelf', 'Exit'),
                 (r'Hold for Arcade Shelf', 'Hold to exit'), (r'← The Arcade Shelf', 'Exit'), (r'⌂ Shelf', 'Exit'),
                 (r'ARCADE SHELF', 'EXIT'), (r"""(>|'|")(\s*)Arcade Shelf(\s*)(<|'|")""", r'\1\2Exit\3\4')):
        t = re.sub(a, b, t)
    # a way out that shows only a house says it too
    return re.sub(r'(data-arcade-home(?:[^<>"\']|"[^"]*"|\'[^\']*\')*>(?:\s*<span class="lbl-short">)?)🏠', r'\1Exit', t).replace('<span class="lbl-short">🏠</span>', '<span class="lbl-short">EXIT</span>')

TABLES = ('salon', 'bilardo', 'minigolf', 'pasyans', 'okey', 'okey101', 'batak', 'pisti', 'yirmibir', 'tombala', 'lastspoon', 'kurbaga', 'tepsi', 'tavla', 'dama', 'tapu', 'kandil', 'katmer', 'iksir', 'fisek', 'langirt', 'hokey', 'yasak', 'yumurcak', 'oba', 'satranc')

def whole(s, src):
    """A game is served from its own folder alone, so what it takes from outside it (_g3.js, the pool's ../bilardo/balls.js in the games room) is laid into its page."""
    return re.sub(r'<script src="\.\./(_\w+\.js|[a-z0-9]+/\w+\.js)"></script>', lambda m: '<script>\n' + open(os.path.join(src, m.group(1)), encoding='utf-8').read() + '</script>', s)

def pack(src, out=out):
    files = sorted(os.path.relpath(os.path.join(d, f), src).replace(os.sep, '/') for d, _, fs in os.walk(src) for f in fs)
    with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for rel in files:
            info = zipfile.ZipInfo(rel, date_time=(2026, 1, 1, 0, 0, 0)); info.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(info, open(os.path.join(src, rel), 'rb').read())
    data = open(out, 'rb').read(); print(len(data), hashlib.sha256(data).hexdigest())

if __name__ != '__main__': pass
elif sys.argv[1] == '--zip': pack(sys.argv[2])
elif sys.argv[1] in ('--own', '--tables'):
    src = os.path.join(root, 'extras', 'src', 'arcade'); few = sys.argv[1] == '--tables'
    t = tempfile.mkdtemp()
    if few:
        for d in TABLES: shutil.copytree(os.path.join(src, d), os.path.join(t, d), ignore=shutil.ignore_patterns('_*', 'tools'))
    else: zipfile.ZipFile(out).extractall(t); shutil.copytree(src, t, dirs_exist_ok=True, ignore=shutil.ignore_patterns('_*', 'tools'))
    if not few: nest(src, os.path.join(t, 'kose'))
    # a game is served from its own folder alone, so what they share (_g3.js) is laid into each page
    for p in [os.path.join(t, d, f) for d in os.listdir(src) if not d.startswith('_') and os.path.isdir(os.path.join(t, d)) for f in os.listdir(os.path.join(t, d)) if f.endswith('.html')]:
        s = open(p, encoding='utf-8').read()
        s = whole(s, src)
        open(p, 'w', encoding='utf-8').write(s)
    # the games that are not ours say on their page in Game Hub where they are from
    for d in [] if few else os.listdir(t):
        if os.path.isdir(os.path.join(t, d)) and not os.path.isdir(os.path.join(src, d)): open(os.path.join(t, d, 'source.txt'), 'w').write('The Arcade Shelf (thearcadeshelf.com)\n')
    for p in [os.path.join(d, f) for d, _, fs in os.walk(t) for f in fs if f.endswith(('.html', '.js'))]:
        s = open(p, 'rb').read().decode('utf-8', 'surrogateescape'); n = relabel(s)
        if n != s: open(p, 'wb').write(n.encode('utf-8', 'surrogateescape'))
    pack(t, os.path.join(root, 'extras', 'packs', 'tables.zip') if few else out); shutil.rmtree(t)
else:
    t = tempfile.mkdtemp(); build(sys.argv[1], t); pack(t); shutil.rmtree(t)
