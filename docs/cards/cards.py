#!/usr/bin/env python3
"""Draws the number cards at the top of the README (version, downloads, stars, APK size, last change, language, licence) as SVG tickets.
  docs/cards/cards.py <out dir>      reads the numbers from GitHub (GH_TOKEN / GITHUB_TOKEN) and writes one .svg per card
They replace the shields.io badges: those shared one GitHub quota with the whole world (now and then they showed an error in place of the number),
and their download count stopped at the newest hundred releases. .github/workflows/cards.yml runs this every few hours and puts the pictures on the
branch "readme-cards". A number that cannot be read leaves the card that is there as it is: a card never shows an error.
The letters are outlines (glyphs.json: Shrikhand and Alegreya Sans SC, both OFL 1.1), so no font has to load."""
import datetime, json, os, sys, urllib.request
here = os.path.dirname(os.path.abspath(__file__))
REPO = os.environ.get('GITHUB_REPOSITORY', 'xUmutKx/Pulse')
API = os.environ.get('GITHUB_API_URL', 'https://api.github.com') + '/repos/' + REPO
GLYPHS = json.load(open(os.path.join(here, 'glyphs.json')))

def get(path):
    h = {'Accept': 'application/vnd.github+json', 'User-Agent': 'pulse-readme-cards'}
    t = os.environ.get('GH_TOKEN') or os.environ.get('GITHUB_TOKEN')
    if t: h['Authorization'] = 'Bearer ' + t
    for n in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(API + path, headers=h), timeout=40) as r: return json.load(r)
        except Exception as e: err = e
    raise err

def day(iso): d = datetime.date.fromisoformat(iso[:10]); return f"{d.day} {d:%b} {d.year}"

def releases():
    out = []; page = 1
    while True:
        l = get(f'/releases?per_page=100&page={page}')
        out += l; page += 1
        if len(l) < 100: return [r for r in out if not r['draft']]

def text(font, s, size, x, y, anchor=0.0, squeeze=None):
    """The outlines of a line of text; anchor 0 left, .5 middle; made narrower when it is wider than squeeze."""
    g = GLYPHS[font]; w = sum(g.get(c, g[' '])[0] for c in s) * size / 1000
    if squeeze and w > squeeze: size *= squeeze / w; w = squeeze
    k = size / 1000; at = x - w * anchor; d = []
    for c in s:
        a, p = g.get(c, g[' '])
        if p: d.append(f'<path transform="translate({at:.1f} {y}) scale({k:.4f})" d="{p}"/>')
        at += a * k
    return ''.join(d)

W, H = 216, 92
def ticket(label, value, under, paper, ink, seed):
    """A paper ticket: bitten edges, a punched line before the stub, grain and a worn fold."""
    edge = [f'M8 0H{W - 8}']
    n = 8; s = H / n
    edge.append(''.join(f'q-7 {s / 2:.2f} 0 {s:.2f}' for _ in range(n)))
    edge.append(f'H8'); edge.append(''.join(f'q7 {-s / 2:.2f} 0 {-s:.2f}' for _ in range(n)) + 'Z')
    shape = ''.join(edge)
    holes = ''.join(f'<circle cx="{W - 40}" cy="{6 + i * 8}" r="1.7"/>' for i in range(11))
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}" role="img" aria-label="{label}: {value}"><title>{label}: {value}</title>
<defs><clipPath id="c"><path d="{shape}"/></clipPath>
<filter id="g" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".9" numOctaves="3" seed="{seed}"/><feColorMatrix values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 -1.1 .72"/></filter>
<filter id="b" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".018 .05" numOctaves="4" seed="{seed + 7}"/><feColorMatrix values="0 0 0 0 1  0 0 0 0 .97  0 0 0 0 .86  0 0 0 2.2 -1"/></filter>
<filter id="i" x="-5%" y="-10%" width="110%" height="120%"><feTurbulence type="fractalNoise" baseFrequency=".55" numOctaves="2" seed="{seed + 3}" result="n"/><feColorMatrix in="n" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 -7 5.3" result="m"/><feComposite in="SourceGraphic" in2="m" operator="in"/></filter></defs>
<g clip-path="url(#c)"><rect width="{W}" height="{H}" fill="{paper}"/><rect width="{W}" height="{H}" filter="url(#b)" opacity=".34"/>
<rect x="{W - 40}" width="40" height="{H}" fill="{ink}" opacity=".12"/>
<path d="M0 {H * .52}L{W} {H * .49}" stroke="#fff" stroke-opacity=".28" stroke-width="1.2"/><path d="M0 {H * .53}L{W} {H * .5}" stroke="#000" stroke-opacity=".12"/>
<g filter="url(#i)" fill="{ink}"><path d="M14 9H{W - 49}M14 {H - 9}H{W - 49}" stroke="{ink}" stroke-width="1.6"/>
{text('small', label, 17, 16, 27)}
{text('big', value, 34, 15, 59, squeeze=W - 68)}
{text('small', under, 14, 16, 77, squeeze=W - 68)}
<g transform="rotate(-90 {W - 20} {H / 2})">{text('small', 'Pulse', 19, W - 20, H / 2 + 6, .5)}</g></g>
<rect width="{W}" height="{H}" filter="url(#g)" opacity=".3"/></g>
<g fill="#000" opacity=".38">{holes}</g></svg>
'''

def main(out):
    os.makedirs(out, exist_ok=True); failed = []
    def card(name, make):
        try: svg = make()
        except Exception as e: failed.append(name); print(f'::warning::{name}: {e}; the old card stays'); return
        open(os.path.join(out, name + '.svg'), 'w', encoding='utf-8').write(svg); print(name)
    memo = {}
    def once(key, f):
        if key not in memo: memo[key] = f()
        return memo[key]
    rel = lambda: once('rel', releases)
    # the app's own releases (v2.8.50): Pulse Watch and the packs have tags of their own
    app = lambda: next(r for r in rel() if r['tag_name'][:1] == 'v' and r['tag_name'][1:2].isdigit() and not r['prerelease'])
    repo = lambda: once('repo', lambda: get(''))
    def apk():
        a = next(a for a in app()['assets'] if a['name'] == f"Pulse-{app()['tag_name'][1:]}.apk")
        return ticket('Full app', f"{a['size'] / 1048576:.0f} MB", 'APK for Android', '#d9573b', '#2a0f0a', 41)
    def langs():
        l = get('/languages'); top = max(l, key=l.get)
        return ticket('Written in', top, f'{100 * l[top] / sum(l.values()):.0f}% of the code', '#e9ddbd', '#24405c', 53)
    card('release', lambda: ticket('Latest release', app()['tag_name'], day(app()['published_at']), '#eeb23a', '#4a1710', 11))
    card('downloads', lambda: ticket('Downloads', f"{sum(a['download_count'] for r in rel() for a in r['assets']):,}", f'in {len(rel())} releases', '#7fb6a4', '#12322f', 23))
    card('stars', lambda: ticket('Stars', f"{repo()['stargazers_count']:,}", 'thank you', '#e9ddbd', '#8c2a1c', 31))
    card('apk', apk)
    card('updated', lambda: ticket('Last change', day(get('/commits/main')['commit']['committer']['date']), 'on main', '#8fb0cf', '#142a45', 47))
    card('language', langs)
    card('licence', lambda: ticket('Licence', repo()['license']['spdx_id'], 'free and open source', '#c9c98a', '#2f3413', 59))
    # nothing at all could be read: say so to the workflow
    sys.exit(1 if len(failed) == 7 else 0)

if __name__ == '__main__': main(sys.argv[1])
