#!/usr/bin/env python3
"""Draws the logo of every game that uses the shared title page: letters of a free display font (OFL / Apache, only as outlines) bent, thickened and
coloured for that game alone, with a small picture drawn by hand here. English and Turkish.
  python3 scripts/gamelogos.py <folder with the unpacked @fontsource packages> [only these ids]
writes extras/src/arcade/<id>/logo.svg and, where the name differs, logo.tr.svg."""
import math, os, sys, glob, random
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen
FONTS = sys.argv[1]; OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../extras/src/arcade')
_f = {}
def font(n, w):
    if (n, w) not in _f:
        l = [TTFont(p) for k in ('latin', 'latin-ext', 'extra') for p in glob.glob(f'{FONTS}/{n}/package/files/{n}-{k}-{w}-normal.woff2')]
        assert l, n; _f[n, w] = l
    return _f[n, w]
BASE = {'ş': 's', 'Ş': 'S', 'ç': 'c', 'Ç': 'C', 'ğ': 'g', 'Ğ': 'G', 'ü': 'u', 'Ü': 'U', 'ı': 'i', 'İ': 'I', 'ö': 'o', 'Ö': 'O'}
def glyph(n, w, ch):
    for c in (ch, BASE.get(ch, ch)):
        for f in font(n, w):
            m = f.getBestCmap()
            if ord(c) in m: return f, m[ord(c)], c != ch
    raise KeyError(ch)
def word(s, n, w=400, size=120, arc=0, jig=0, track=0, wave=0, seed=1, step=None):
    """The outline of a word, its foot on y=0 and its middle at x=0. arc bends it (a smile when below nought), jig shakes its letters."""
    r = random.Random(seed); g = []; x = 0
    for ch in s:
        if ch == ' ': x += size * .3; continue
        f, name, miss = glyph(n, w, ch); k = size / f['head'].unitsPerEm; gs = f.getGlyphSet(); adv = gs[name].width * k; g.append((gs, name, k, x, adv, ch if miss else '')); x += adv + track
    tot = x - track; d = []; box = [1e9, 1e9, -1e9, -1e9]
    for i, (gs, name, k, gx, adv, miss) in enumerate(g):
        m = gx + adv / 2 - tot / 2; u = m / (tot / 2 or 1); a = math.radians(arc * u + r.uniform(-jig, jig)); dy = tot * .5 * math.radians(arc) * u * u * .5 + (math.sin(i * 1.7) * wave) + (step(i, len(g)) if step else 0)
        ca, sa = math.cos(a), math.sin(a); h = size * .36
        # turned round the middle of the letter
        t = (k * ca, k * sa, k * sa, -k * ca, m - ca * adv / 2 - sa * h, dy - sa * adv / 2 + ca * h - h)
        p = SVGPathPen(gs, lambda v: ('%.1f' % v).rstrip('0').rstrip('.')); gs[name].draw(TransformPen(p, t)); d.append(p.getCommands())
        b = BoundsPen(gs); gs[name].draw(TransformPen(b, t)); B = b.bounds or (m, dy, m, dy)
        if miss in 'şŞçÇ' and miss: d.append(f'M{m-5:.1f} {dy-3:.1f}l12 0-2 9q12 3 8 13-5 9-22 6l1-7q10 1 11-4 0-4-11-4z'); B = (B[0], B[1], B[2], dy + 26)
        if miss == 'İ': d.append(f'M{m-9:.1f} {dy-size*.86:.1f}h18v16h-18z'); B = (B[0], B[1] - 22, B[2], B[3])
        if miss in 'üÜöÖ' and miss: d.append(f'M{m-22:.1f} {B[1]-20:.1f}h16v14h-16zM{m+6:.1f} {B[1]-20:.1f}h16v14h-16z'); B = (B[0], B[1] - 20, B[2], B[3])
        if miss in 'ğĞ' and miss: d.append(f'M{m-24:.1f} {B[1]-20:.1f}q24 20 48 0l-3 11q-21 14-42 0z'); B = (B[0], B[1] - 20, B[2], B[3])
        box = [min(box[0], B[0]), min(box[1], B[1]), max(box[2], B[2]), max(box[3], B[3])]
    return ''.join(d), box
_id = [0]
def grad(*c, x=0):
    _id[0] += 1; i = f'g{_id[0]}'; n = len(c) - 1
    return f'url(#{i})', f'<linearGradient id="{i}" x2="{x}" y2="{1-x}">' + ''.join(f'<stop offset="{j/n:.2f}" stop-color="{q}"/>' for j, q in enumerate(c)) + '</linearGradient>'
def lay(w, x=0, y=0, fill=('#fff', '#ddd'), line='#201008', lw=14, deep=10, side=None, edge=None, ew=4, shine=0, sx=1, sy=1):
    """A word as a thick sign: its depth, its dark line, a light edge, the face, and a light along its top."""
    d, b = w; f, df = grad(*fill) if len(fill) > 1 else (fill[0], ''); _id[0] += 1; i = f'w{_id[0]}'; side = side or line
    o = f'<defs>{df}<path id="{i}" d="{d}"/></defs><g transform="translate({x} {y}) scale({sx} {sy})" stroke-linejoin="round">'
    o += f'<use href="#{i}" y="{deep+4}" fill="#000" stroke="#000" stroke-width="{lw+4}" opacity=".32"/>'
    for q in range(deep, 0, -2): o += f'<use href="#{i}" y="{q}" fill="{side}" stroke="{side}" stroke-width="{lw}"/>'
    o += f'<use href="#{i}" fill="{line}" stroke="{line}" stroke-width="{lw}"/>'
    if edge: o += f'<use href="#{i}" fill="{edge}" stroke="{edge}" stroke-width="{ew}"/>'
    o += f'<use href="#{i}" fill="{f}"/>'
    if shine: o += f'<clipPath id="{i}c"><use href="#{i}"/></clipPath><path clip-path="url(#{i}c)" d="M{b[0]} {b[1]}H{b[2]}V{b[1]+(b[3]-b[1])*.42:.1f}Q0 {b[1]+(b[3]-b[1])*.56:.1f} {b[0]} {b[1]+(b[3]-b[1])*.42:.1f}z" fill="#fff" opacity="{shine}"/>'
    m = lw / 2 + 3
    return o + '</g>', [x + (b[0] - m) * sx, y + (b[1] - m) * sy, x + (b[2] + m) * sx, y + (b[3] + m + deep) * sy]
def at(x, y, s, k=1, r=0): return f'<g transform="translate({x} {y}) rotate({r}) scale({k})">{s}</g>'
def svg(parts, more=()):
    B = [p[1] for p in parts if p[1]] + list(more); x0 = min(b[0] for b in B); y0 = min(b[1] for b in B); x1 = max(b[2] for b in B); y1 = max(b[3] for b in B)
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{x0:.0f} {y0:.0f} {x1-x0:.0f} {y1-y0:.0f}">' + ''.join(p[0] for p in parts) + '</svg>'
P = lambda d, f='none', s='none', w=0, x='': f'<path d="{d}" fill="{f}" stroke="{s}" stroke-width="{w}" stroke-linejoin="round" stroke-linecap="round" {x}/>'
C = lambda x, y, r, f='none', s='none', w=0, x_='': f'<circle cx="{x}" cy="{y}" r="{r}" fill="{f}" stroke="{s}" stroke-width="{w}" {x_}/>'
R = lambda x, y, w, h, r, f='none', s='none', k=0, x_='': f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{f}" stroke="{s}" stroke-width="{k}" {x_}/>'

def star(x, y, r, f, n=5, q=.42, s='none', w=0):
    return P('M' + 'L'.join(f'{x+math.sin(i*math.pi/n)*(r if i%2==0 else r*q):.1f} {y-math.cos(i*math.pi/n)*(r if i%2==0 else r*q):.1f}' for i in range(2*n)) + 'z', f, s, w)

# ---------------------------------------------------------------- the pictures
def knight():
    a, da = grad('#fff3d8', '#d9a85c', '#8a5420', x=.35)
    return f'<defs>{da}</defs>' + P('M-46 64C-44 30-14 22-18-6-30 4-44 10-54 4-62-2-58-14-50-22-36-38-28-58-10-66L-8-86 8-72C44-64 58-20 46 64z', a, '#2a1408', 9) + P('M8-72C30-50 34-6 24 60M-10-66C2-60 10-52 12-42', 'none', '#5a3010', 5) + C(-14, -38, 5.5, '#2a1408') + P('M-50-4l10-4', 'none', '#2a1408', 4) + P('M-58 64H58V82H-58z', '#7a4418', '#2a1408', 8) + P('M22-62q14 4 20 16M34-38q10 8 12 20M38-8q10 6 11 18', 'none', '#fff3d8', 4)
def checker(c1, c2, line, y=0):
    return f'<ellipse cx="0" cy="{y+12}" rx="62" ry="27" fill="{c2}" stroke="{line}" stroke-width="8"/><rect x="-62" y="{y}" width="124" height="12" fill="{c2}"/><path d="M-62 {y}v12M62 {y}v12" stroke="{line}" stroke-width="8"/><ellipse cx="0" cy="{y}" rx="62" ry="27" fill="{c1}" stroke="{line}" stroke-width="8"/><ellipse cx="0" cy="{y}" rx="42" ry="17" fill="none" stroke="{c2}" stroke-width="5"/>'
def crown(c='#f4f0e8', l='#3a1c06', g='#e0483e'):
    return P('M-44 26L-52-22-24-2 0-36 24-2 52-22 44 26z', c, l, 8) + P('M-40 14H40', 'none', '#b87818', 5) + C(-52, -24, 7, g, l, 4) + C(0, -40, 8, g, l, 4) + C(52, -24, 7, g, l, 4)
def die(n, k=1):
    dots = {1: [(0, 0)], 2: [(-15, -15), (15, 15)], 3: [(-16, -16), (0, 0), (16, 16)], 5: [(-16, -16), (16, -16), (0, 0), (-16, 16), (16, 16)], 6: [(-15, -17), (15, -17), (-15, 0), (15, 0), (-15, 17), (15, 17)]}[n]
    return R(-32, -28, 64, 64, 14, '#c9b48c', '#2a1208', 7) + R(-32, -34, 64, 64, 14, '#fff8e6', '#2a1208', 7) + ''.join(C(x, y - 2, 6.5, '#8a1c1c') for x, y in dots)
def footman(c, d):
    return R(-9, -96, 18, 170, 5, '#cfd6dc', '#0e1a12', 6) + P('M-24-40h48l6 58-12 0-3 44h-30l-3-44-12 0z', c, '#0e1a12', 7) + P('M-20-36h12v52h-14z', d, x='opacity=".6"') + C(0, -58, 20, '#f0c494', '#0e1a12', 7) + P('M-20-62a20 20 0 0 1 40 0q-20-10-40 0z', '#3a2010', '#0e1a12', 5)
def ball(r=30):
    return C(0, 0, r, '#fff', '#0e1a12', 7) + P(f'M0-{r*.42}l{r*.4} {r*.3}-{r*.15} {r*.46}h-{r*.5}l-{r*.15}-{r*.46}z', '#16201a') + ''.join(P(f'M{math.sin(a)*r*.44:.1f}{-math.cos(a)*r*.44:.1f}L{math.sin(a)*r*.86:.1f} {-math.cos(a)*r*.86:.1f}'.replace('M', 'M', 1).replace('--', '-') if -math.cos(a) * r * .44 < 0 else f'M{math.sin(a)*r*.44:.1f} {-math.cos(a)*r*.44:.1f}L{math.sin(a)*r*.86:.1f} {-math.cos(a)*r*.86:.1f}', 'none', '#16201a', 5) for a in [i * 2 * math.pi / 5 for i in range(5)])
def puck():
    a, da = grad('#ff7a94', '#d01c4a')
    return f'<defs>{da}</defs><ellipse cx="0" cy="20" rx="66" ry="28" fill="#8a0e30" stroke="#fff" stroke-width="5"/><ellipse cx="0" cy="6" rx="66" ry="28" fill="{a}" stroke="#fff" stroke-width="5"/><ellipse cx="0" cy="2" rx="40" ry="15" fill="none" stroke="#ffd0da" stroke-width="5"/><path d="M-20 0V-34a20 20 0 0 1 40 0V0q-20 10-40 0z" fill="{a}" stroke="#fff" stroke-width="5"/>'
SPADE = 'M0-70C26-36 64-16 64 18 64 44 42 56 22 50 16 48 10 44 8 38 8 56 14 66 26 74H-26C-14 66-8 56-8 38-10 44-16 48-22 50-42 56-64 44-64 18-64-16-26-36 0-70z'
HEART = 'M0 66C-50 28-66 4-62-26-58-54-16-60 0-24 16-60 58-54 62-26 66 4 50 28 0 66z'; CLUB = 'M0-68a28 28 0 0 1 24 42 30 30 0 1 1-16 48C10 44 16 58 28 66H-28C-16 58-10 44-8 22A30 30 0 1 1-24-26 28 28 0 0 1 0-68z'; DIA = 'M0-74L50 0 0 74-50 0z'
def card(suit, col, r=0, k=.42, line='#0a1626'):
    return f'<g transform="rotate({r})">' + R(-44, -64, 88, 128, 12, '#fffaf0', line, 7) + f'<g transform="scale({k})">' + P(suit, col) + '</g>' + f'<g transform="translate(-28 -44) scale(.13)">' + P(suit, col) + '</g><g transform="translate(28 44) rotate(180) scale(.13)">' + P(suit, col) + '</g></g>'
def spoon():
    a, da = grad('#fff6e0', '#e0a860', '#9a5a1c', x=.4)
    return f'<defs>{da}</defs>' + P('M-9 30L-7 130Q0 142 7 130L9 30z', a, '#4a1a06', 9) + f'<ellipse cx="0" cy="-14" rx="42" ry="56" fill="{a}" stroke="#4a1a06" stroke-width="9"/><ellipse cx="0" cy="-12" rx="28" ry="40" fill="#a8641e" opacity=".55"/><path d="M-20-34q4-24 22-28" fill="none" stroke="#fff" stroke-width="7" stroke-linecap="round" opacity=".9"/>'
def houses():
    o = ''
    for x, w, h, c, r in ((-120, 52, 66, '#e87a4a', 0), (-62, 46, 96, '#4aa8a0', 1), (-10, 58, 76, '#f0c04a', 0), (54, 44, 112, '#d8506a', 1), (104, 50, 60, '#6a8ae0', 0)):
        o += R(x, -h, w, h, 2, c, '#1c1408', 6) + (P(f'M{x-7} {-h}L{x+w/2} {-h-28}L{x+w+7} {-h}z', '#8a2c1c', '#1c1408', 6) if not r else R(x - 5, -h - 10, w + 10, 12, 3, '#fff2d0', '#1c1408', 6))
        for j in range(int(h // 30)): o += ''.join(R(x + 9 + q * (w - 29), -h + 14 + j * 28, 11, 13, 1, '#fff2b0') for q in (0, 1))
    return o
def tray():
    glass = lambda x, l, r: at(x, 0, P('M-15-62h30q-3 16-8 24t8 34q0 4-4 4h-22q-4 0-4-4 14-24 8-34t-8-24z', '#ffffff50', '#3a1806', 5) + P('M-9-46q-2 8 2 14-9 14-7 24h28q2-10-7-24 4-6 2-14z', l) + P('M-8-54v8', 'none', '#fff', 4), 1, r)
    a, da = grad('#fff0c0', '#d89a34', '#8a5410')
    return f'<defs>{da}</defs>' + glass(-66, '#c8401c', -7) + glass(0, '#e06a20', 5) + glass(66, '#c8401c', -4) + f'<ellipse cx="0" cy="8" rx="136" ry="18" fill="{a}" stroke="#3a1806" stroke-width="8"/><ellipse cx="0" cy="4" rx="104" ry="8" fill="none" stroke="#8a5410" stroke-width="4"/>' + P('M0 28L-16 62H16z', '#a83a24', '#3a1806', 7)
def barrel(ch, c='#ffcf66', col='#a01c2c', r=0):
    d, b = word(ch, 'bowlby-one', 400, 74); return f'<g transform="rotate({r})">' + C(0, 9, 46, '#7a3a10', '#2a0a08', 8) + C(0, 0, 46, c, '#2a0a08', 8) + C(0, 0, 36, '#fff6dc', '#c88a30', 3) + f'<path transform="translate({-(b[0]+b[2])/2:.1f} {-(b[1]+b[3])/2:.1f})" d="{d}" fill="{col}"/>' + '</g>'
def chip():
    o = C(0, 8, 74, '#4a0a10', '#160406', 8) + C(0, 0, 74, '#c8202e', '#160406', 8)
    for i in range(8): o += f'<rect x="-12" y="-72" width="24" height="20" fill="#fff4dc" transform="rotate({i*45})"/>'
    d, b = word('21', 'limelight', 400, 74); return o + C(0, 0, 49, '#fff4dc', '#160406', 5) + C(0, 0, 41, 'none', '#d8a840', 4) + f'<path transform="translate({-(b[0]+b[2])/2:.1f} {-(b[1]+b[3])/2:.1f})" d="{d}" fill="#160406"/>'
def shell(c, r=0):
    a, da = grad(c[0], c[1], c[2], x=1); m, dm = grad('#fff0b0', '#c89030', '#7a4a10', x=1)
    return f'<defs>{da}{dm}</defs><g transform="rotate({r})">' + R(-24, -66, 48, 100, 7, a, '#160606', 8) + P('M-24-50H24M-24-38H24', 'none', '#160606', 3, 'opacity=".5"') + R(-26, 30, 52, 34, 4, m, '#160606', 8) + R(-31, 58, 62, 11, 4, m, '#160606', 6) + '</g>'
def lamp():
    a, da = grad('#ffe08a', '#c8802a', '#6a3408'); f, df = grad('#ffd040', '#ff7a1c')
    return f'<defs>{da}{df}<radialGradient id="lg"><stop stop-color="#ffc040" stop-opacity=".75"/><stop offset="1" stop-color="#ff9020" stop-opacity="0"/></radialGradient></defs><circle cx="-92" cy="-52" r="92" fill="url(#lg)"/>' + P('M-92-22C-116-44-100-66-90-96-76-70-66-46-92-22z', f, '#4a1604', 6) + P('M-92-30c-8-10-2-20 1-30 6 10 9 20-1 30z', '#fff6c0') + P('M-104-22q26 6 44-2 28-20 60-20 44 0 62 28 46-34 60-4 8 22-26 40-22 12-36 10-22 24-56 24-46 0-60-30-32-8-48-46z', a, '#2a1002', 9) + P('M-40-34q36 14 88-4', 'none', '#fff2c0', 6) + P('M-28 50h64l14 24H-42z', a, '#2a1002', 8) + P('M-14-44q22-26 44 0z', a, '#2a1002', 8) + C(8, -64, 9, '#e0482c', '#2a1002', 6) + P('M88-2q18-10 22 0t-26 22', 'none', '#2a1002', 7)
def frog():
    a, da = grad('#c8f06a', '#5cb02c', '#2a7018')
    return f'<defs>{da}</defs>' + P('M-84 60Q-118 30-84 6-60-34 0-34T84 6Q118 30 84 60 40 80 0 80T-84 60z', a, '#10300c', 9) + C(-46, -36, 30, a, '#10300c', 9) + C(46, -36, 30, a, '#10300c', 9) + C(-46, -38, 17, '#fffbe0') + C(46, -38, 17, '#fffbe0') + C(-42, -36, 9, '#10300c') + C(42, -36, 9, '#10300c') + C(-45, -40, 3, '#fff') + C(39, -40, 3, '#fff') + P('M-56 20Q0 62 56 20', 'none', '#10300c', 8) + C(-66, 22, 9, '#ff9a8a', x_='opacity=".7"') + C(66, 22, 9, '#ff9a8a', x_='opacity=".7"')
def yurt():
    a, da = grad('#fffaf0', '#e0c898'); 
    return f'<defs>{da}</defs>' + P('M0-70V-132', 'none', '#2a1608', 8) + P('M4-130q34-14 58 4-20 6-26 20-16-8-32 0z', '#d83a2c', '#2a1608', 6) + P('M-102 6Q-70-56 0-72 70-56 102 6z', a, '#2a1608', 9) + P('M-94 6H94V62H-94z', '#c8402c', '#2a1608', 9) + P('M-94 34' + ''.join('l11.750-16 11.750 16' for _ in range(8)), 'none', '#ffd66a', 5) + P('M-22 62V10Q0-14 22 10V62z', '#5a2c14', '#2a1608', 7) + P('M-60-30Q0-10 60-30M0-70V-22', 'none', '#b89058', 5) + P('M-26-68Q0-88 26-68 0-58-26-68z', '#8a4a20', '#2a1608', 6)
def imp():
    a, da = grad('#d88aff', '#8a3ae0', '#4a1a9a')
    return f'<defs>{da}</defs>' + P('M-52-34Q-92-60-84-104-52-92-30-60zM52-34Q92-60 84-104 52-92 30-60z', '#ffd66a', '#22083e', 9) + P('M-70 6Q-104-6-116-30-92-34-66-22zM70 6Q104-6 116-30 92-34 66-22z', a, '#22083e', 8) + P('M-74 10Q-74-62 0-62T74 10Q70 70 0 70T-74 10z', a, '#22083e', 9) + P('M-52-12Q-34-28-12-6-20 16-36 14-52 10-52-12zM52-12Q34-28 12-6 20 16 36 14 52 10 52-12z', '#fffbe0', '#22083e', 5) + C(-28, 0, 8, '#22083e') + C(28, 0, 8, '#22083e') + P('M-38 30Q0 62 38 30 24 38 0 38T-38 30z', '#3a0a2a', '#22083e', 6) + P('M-22 36l6 12 6-10zM22 36l-6 12-6-10z', '#fff')
def hush():
    a, da = grad('#ff6ad0', '#c81a8a')
    return f'<defs>{da}</defs>' + P('M-96-58H96Q112-58 112-42V30Q112 46 96 46H10L-24 82V46H-96Q-112 46-112 30V-42Q-112-58-96-58z', '#fff', '#2a0838', 9) + P('M-62-8Q-30-38 0-20 30-38 62-8 34 26 0 26T-62-8z', a, '#2a0838', 7) + P('M-62-8Q0 6 62-8', 'none', '#2a0838', 6) + P('M8-50q14-6 18 6v54q18-2 18 14 4 34-24 38-26 2-28-22V-42q2-8 16-8z', '#ffd8b0', '#2a0838', 7) + P('M10-44h10v14H9z', '#ff8ad8', '#2a0838', 4)
def tile(ch, col, r=0):
    d, b = word(ch, 'righteous', 400, 112); return f'<g transform="rotate({r})">' + R(-46, -56, 92, 130, 13, '#b89a5c', '#1e0f04', 8) + R(-46, -66, 92, 130, 13, '#fffaea', '#1e0f04', 8) + f'<path transform="translate({-(b[0]+b[2])/2:.1f} {-(b[1]+b[3])/2-10:.1f})" d="{d}" fill="{col}"/>' + C(0, 46, 8, 'none', col, 4) + '</g>'

# ---------------------------------------------------------------- the logos: (en, tr) -> svg
def L_satranc(tr):
    s = 'Satranç' if tr else 'Chess'; w = lay(word(s, 'cinzel-decorative', 900, 150 if tr else 170), 0, 130, ('#ffffff', '#dde4ea', '#7a8894'), '#12161a', 13, 12, '#3a444e', shine=.25)
    b = w[1]; n = 10; strip = ''.join(R(-150 + i * 30, 186 + j * 15, 30, 15, 0, ('#f4dcae', '#3a1c0c')[(i + j) % 2]) for i in range(n) for j in (0, 1)) + R(-150, 186, 300, 30, 0, 'none', '#241006', 6)
    return svg([w, (at(0, -86, knight(), .95), [-70, -190, 70, 0]), (strip, [-154, 180, 154, 220])])
def L_dama(tr): return svg([(at(0, -22, checker('#e8503c', '#8a1c1c', '#26080a', 26) + checker('#fff4dc', '#c8a468', '#26080a', -8) + at(0, -52, crown(), .8)), [-70, -110, 70, 50]), lay(word('DAMA', 'limelight', 400, 170, track=6), 0, 178, ('#fff0f8', '#ff8ac0', '#c82a78'), '#2c0418', 13, 12, '#7a0e48', shine=.22)])
def L_tavla(tr):
    pts = ''.join(P(f'M{-210+i*42} 26h42L{-189+i*42}-104z', ('#d8a050', '#7a2418')[i % 2], '#2a1208', 6) for i in range(10))
    return svg([(pts + at(-44, -42, die(5), 1, -14) + at(46, -30, die(6), 1, 12), [-216, -112, 216, 32]), lay(word('Tavla', 'shrikhand', 400, 190), 0, 160, ('#fff6ee', '#f49a9a', '#b81c3a'), '#2a0810', 14, 13, '#6a0e20', shine=.25)])
def L_langirt(tr):
    rod = R(-250, -72, 500, 12, 6, '#dfe6ea', '#0e1a12', 5); f = rod + ''.join(at(x, -30, footman(*c), .8) for x, c in ((-150, ('#e03a3a', '#ff8a7a')), (0, ('#e03a3a', '#ff8a7a')), (150, ('#e03a3a', '#ff8a7a')))) + at(74, 24, ball(24))
    t = [lay(word('LANGIRT', 'bungee', 400, 118), 0, 160, ('#fff', '#8af09a', '#1fa84a'), '#0e1a12', 14, 12, '#0c5a28', shine=.3)] if tr else [lay(word('TABLE', 'bungee', 400, 92), 0, 130, ('#fff', '#e8ffe8'), '#0e1a12', 12, 8, '#0c5a28'), lay(word('FOOTBALL', 'bungee', 400, 108), 0, 236, ('#fff', '#8af09a', '#1fa84a'), '#0e1a12', 14, 12, '#0c5a28', shine=.3)]
    return svg([(f, [-256, -108, 256, 40])] + t)
def L_hokey(tr):
    a, b = ('HAVA', 'HOKEYİ') if tr else ('AIR', 'HOCKEY')
    line = P('M-250 80H250', 'none', '#ff3a6a', 7) + C(0, 80, 46, 'none', '#3ac8ff', 7) + C(0, 80, 9, '#3ac8ff')
    return svg([(line, [-254, 30, 254, 130]), lay(word(a, 'faster-one', 400, 118), -30, 60, ('#fff', '#a8ecff'), '#06182e', 12, 8, '#0a4a7a'), (at(218 if tr else 168, 0, puck(), .9, 10), [100, -60, 290, 60]), lay(word(b, 'faster-one', 400, 150), 0, 210, ('#d8f8ff', '#3ac8ff', '#1060d8'), '#06182e', 14, 12, '#0a3a8a', edge='#fff', ew=5)])
def L_batak(tr):
    fan = at(-84, 14, card(DIA, '#d02a3a', -26), .95) + at(84, 14, card(CLUB, '#142a44', 26), .95) + at(0, -8, card(SPADE, '#142a44', 0, .5), 1.1)
    return svg([(fan + at(0, -100, crown(), .7), [-150, -136, 150, 76]), lay(word('BATAK', 'abril-fatface', 400, 170, arc=-10), 0, 190, ('#f4fbff', '#7fd0ff', '#1f6cb8'), '#071a2c', 14, 13, '#0e3e6e', shine=.25)])
def L_pisti(tr):
    fan = at(-58, 0, card(HEART, '#d8203a', -14), 1.08) + at(58, 0, card(SPADE, '#241018', 14), 1.08) + star(0, -62, 30, '#ffd257', 8, .5, '#3a0a10', 6)
    return svg([(fan, [-126, -96, 126, 80]), lay(word('Pişti', 'lobster', 400, 210), 0, 206, ('#ffffff', '#ff8a7a', '#d01c30'), '#3a0a10', 15, 13, '#8a1020', shine=.25)])
def L_okey(tr):
    return svg([(at(-104, 0, tile('1', '#d02a2a', -9)) + at(0, -14, tile('0', '#1c6ab0')) + at(104, 0, tile('1', '#d8901c', 9)), [-168, -90, 168, 84]), lay(word('OKEY', 'righteous', 400, 160, track=8), 0, 206, ('#f4fff8', '#6ae8ac', '#14925c'), '#04241a', 14, 13, '#0c5a3a', shine=.25)])
def L_plain_okey(tr):
    def one(ch, col, x, y, r):
        d, b = word(ch, 'abril-fatface', 400, 128); return at(x, y, R(-58, -78, 116, 172, 16, '#a8794a', '#240a0c', 9) + R(-58, -92, 116, 172, 16, '#fffaf0', '#240a0c', 9) + f'<path transform="translate({-(b[0]+b[2])/2:.1f} {-(b[1]+b[3])/2-26:.1f})" d="{d}" fill="{col}"/>' + C(0, 50, 13, 'none', col, 6) + C(0, 50, 4, col), 1, r)
    top = at(0, -136, star(0, 0, 40, '#ffb85a', 8, .765, '#240a0c', 9) + star(0, 0, 21, '#c9242c', 8, .765))
    rack = R(-282, 74, 564, 54, 14, '#6a2c1c', '#240a0c', 10) + R(-270, 80, 540, 12, 6, '#a45438')
    return svg([(top, [-46, -182, 46, -96]), (''.join(one(c, k, x, y, r) for c, k, x, y, r in (('O', '#c9242c', -192, 8, -6), ('K', '#1c1f26', -64, -6, -2), ('E', '#1a5cb8', 64, -6, 2), ('Y', '#d08a00', 192, 8, 6))) + rack, [-292, -106, 292, 134])])
def L_spoon(tr):
    a, b = ('Son', 'Kaşık') if tr else ('Last', 'Spoon'); col = ('#e8443a', '#f2b32a', '#3aa85a', '#3a7ad8')
    cards = ''.join(at(x, y, R(-30, -44, 60, 88, 10, c, '#fff8ea', 7) + R(-34, -48, 68, 96, 13, 'none', '#3a1206', 5) + f'<ellipse rx="17" ry="28" fill="#fff8ea" transform="rotate(24)"/>', 1, r) for x, y, c, r in ((-138, 24, col[0], -30), (-70, -12, col[1], -14), (70, -12, col[2], 14), (138, 24, col[3], 30)))
    return svg([(cards, [-190, -70, 190, 80]), lay(word(a, 'chango', 400, 104, arc=-6), 0, 86, ('#fff', '#ffe6b8'), '#3a1206', 14, 10, '#a83a10'), lay(word(b, 'chango', 400, 132, jig=3), 0, 210, ('#fff0e0', '#ff9a4a', '#e0481c'), '#3a1206', 15, 13, '#8a2408', shine=.28), (at(0, 238, spoon(), .8, 90), [-130, 200, 60, 276])])
def L_tapu(tr):
    s = 'TAPU' if tr else 'DEEDS'; seal = at(150, 176, star(0, 0, 40, '#d02a2a', 14, .84, '#4a0a0a', 6) + star(0, 0, 20, '#ffe08a'), 1, 12)
    return svg([(houses(), [-134, -146, 160, 2]), (R(-160, 0, 320, 12, 4, '#3aa85a', '#1c1408', 6), [-164, -4, 164, 16]), lay(word(s, 'alfa-slab-one', 400, 150, track=3), 0, 150, ('#ffffff', '#7af0ea', '#1692a0'), '#06262c', 14, 13, '#0a5660', shine=.25), (seal, [100, 130, 196, 222])])
def L_tepsi(tr):
    a, b = ('Denge', 'Tepsisi') if tr else ('Steady', 'Tray')
    return svg([(at(0, 0, tray(), 1, -5), [-146, -80, 146, 70]), lay(word(a, 'playfair-display-sc', 900, 96), 0, 146, ('#fff', '#ffe8c0'), '#3a1806', 12, 8, '#8a4a10'), lay(word(b, 'playfair-display-sc', 900, 138), 0, 256, ('#fff0e8', '#ffa284', '#c84c2c'), '#3a1006', 14, 12, '#7a240e', shine=.25)])
def L_tombala(tr):
    o = ''.join(at((i - 3) * 86, abs(i - 3) ** 1.6 * 9 + (i % 2) * 8, barrel(c, ('#ffcf66', '#ff9a7a', '#8ad8c8')[i % 3], ('#a01c2c', '#5a1c6a', '#0c5a4a')[i % 3], (-10, 8, -5, 0, 7, -8, 10)[i])) for i, c in enumerate('TOMBALA'))
    num = at(0, -92, R(-96, -34, 192, 68, 10, '#fff6dc', '#2a0a08', 7) + ''.join(P(f'M{x} -34v68', 'none', '#c88a30', 4) for x in (-58, -19, 19, 58)) + P('M-96 0H96', 'none', '#c88a30', 4) + ''.join(C(x, y, 11, '#d02a3a') for x, y in ((-77, -17), (0, 17), (39, -17), (77, 17), (-38, 17))), 1, -3)
    return svg([(num + o, [-310, -136, 310, 116])])
def L_21(tr):
    a, b = ('Yirmi', 'Bir') if tr else ('Twenty', 'One')
    return svg([(at(-90, -6, card(SPADE, '#160406', -18), 1) + at(90, -6, card(HEART, '#c8202e', 18), 1) + chip(), [-150, -84, 150, 84]), lay(word(a, 'rye', 400, 112, arc=-6), 0, 170, ('#fffaf0', '#ffe0a0'), '#160406', 13, 9, '#8a1420'), lay(word(b, 'rye', 400, 142), 0, 296, ('#f0fff4', '#5ae08a', '#128042'), '#041408', 14, 12, '#0a4a26', shine=.25)])
def L_fisek(tr):
    a, b = ('SON', 'FİŞEK') if tr else ('LAST', 'SHELL')
    sh = at(-62, 0, shell(('#ff7a5a', '#d8281c', '#7a0c0c')), 1, -22) + at(62, 0, shell(('#8ad0ff', '#2a6ac8', '#102a6a')), 1, 22) + at(0, -14, shell(('#ff7a5a', '#d8281c', '#7a0c0c')), 1.08)
    return svg([(sh, [-120, -92, 120, 76]), lay(word(a, 'black-ops-one', 400, 104, track=10), 0, 156, ('#fff', '#ffd0b0'), '#160606', 13, 8, '#5a0c0c'), lay(word(b, 'black-ops-one', 400, 148, track=4), 0, 280, ('#ffe0d0', '#ff5a3a', '#a81414'), '#160606', 14, 13, '#5a0c0c', shine=.2)])
def L_kandil(tr): return svg([(at(6, -20, lamp(), .95), [-170, -132, 124, 56]), lay(word('Kandil', 'uncial-antiqua', 400, 176), 0, 170, ('#ffffff', '#a8b8ff', '#4a58d8'), '#0c0c30', 14, 13, '#262a80', shine=.2)])
def L_kurbaga(tr):
    a, b = ('Söğüt', 'Kurbağaları') if tr else ('Willow', 'Frogs')
    leaf = ''.join(at(x, y, P('M0 0Q22-14 48 0 22 14 0 0z', c, '#10300c', 5), 1, r) for x, y, c, r in ((-96, -10, '#7ac83a', 200), (96, -10, '#a8e04a', -20), (-90, 34, '#a8e04a', 170), (90, 34, '#7ac83a', 10)))
    return svg([(leaf + frog(), [-146, -72, 146, 84]), lay(word(a, 'titan-one', 400, 104, arc=-8), 0, 168, ('#fff', '#eaffc0'), '#10300c', 13, 9, '#2a7018'), lay(word(b, 'titan-one', 400, 100 if tr else 144, wave=5), 0, 278 if tr else 296, ('#f4ff9a', '#a8e02c', '#3a9a1c'), '#10300c', 14, 12, '#1e5a10', shine=.28)])
def L_oba(tr):
    s = 'Çadırdan Tahta' if tr else 'From Tent to Throne'
    return svg([(yurt(), [-112, -150, 112, 70]), lay(word('OBA', 'metamorphous', 400, 180, track=16), 0, 214, ('#ffffff', '#7ae2f4', '#1a86b4'), '#04222e', 14, 13, '#0c5474', shine=.2), lay(word(s, 'metamorphous', 400, 38), 0, 276, ('#fff6d8',), '#2a1608', 9, 3)])
def L_imp(tr):
    a, b = ('Yumurcak', 'Avı') if tr else ('Imp', 'Hunt')
    if tr: return svg([(at(0, 0, imp(), .95), [-116, -106, 116, 72]), lay(word(a, 'lilita-one', 400, 122, jig=4), 0, 168, ('#ffffff', '#e8b4ff', '#8a34e0'), '#22083e', 15, 12, '#4a1290', shine=.3), lay(word(b, 'lilita-one', 400, 130, jig=4), 0, 288, ('#e8ffb0', '#a8f04a', '#3aa82a'), '#22083e', 15, 12, '#1c6a1c', shine=.3)])
    return svg([(at(0, 0, imp(), .95), [-116, -106, 116, 72]), lay(word(a + ' ' + b, 'lilita-one', 400, 146, jig=4), 0, 190, ('#ffffff', '#e8b4ff', '#8a34e0'), '#22083e', 15, 13, '#4a1290', shine=.3)])
def L_yasak(tr):
    a, b = ('YASAK', 'KELİME') if tr else ('HUSH', 'WORD')
    return svg([(at(0, -10, hush()), [-122, -78, 122, 82]), lay(word(a, 'rubik-mono-one', 400, 112), 0, 178, ('#fff', '#ffd0f0'), '#2a0838', 14, 10, '#b81a8a'), lay(word(b, 'rubik-mono-one', 400, 112), 0, 288, ('#ffe07a', '#ff8a3a', '#f0408a'), '#2a0838', 14, 12, '#7a0e5a', shine=.25)])
def L_bilardo(tr):
    b8 = C(0, 0, 62, '#16161c', '#04140e', 10) + C(-18, -22, 15, '#ffffff38') + C(0, -2, 30, '#fbf6ea')
    d, q = word('8', 'abril-fatface', 400, 54); b8 += f'<path transform="translate({-(q[0]+q[2])/2:.1f} {-(q[1]+q[3])/2-2:.1f})" d="{d}" fill="#16161c"/>'
    cue = R(-250, -9, 400, 15, 6, '#e6c184', '#04140e', 7) + R(-250, -11, 120, 19, 6, '#7a2a24', '#04140e', 7) + R(150, -7, 16, 11, 3, '#5aa0e0', '#04140e', 6)
    return svg([(at(-20, -52, cue, 1, -12) + at(186, -92, b8), [-262, -160, 254, 6]), lay(word('8 TOP' if tr else 'EIGHT-BALL', 'abril-fatface', 400, 170 if tr else 104), 0, 132, ('#ffffff', '#b8ffe0', '#2ab88a'), '#04140e', 14, 12, '#0a5a44', shine=.25)] + ([lay(word('BİLARDO', 'abril-fatface', 400, 84, track=8), 0, 226, ('#fff2b0', '#e0a038'), '#04140e', 11, 8, '#6a4010')] if tr else []))
def L_minigolf(tr):
    f = R(-5, -150, 10, 176, 4, '#fffaf0', '#0c2a12', 8) + P('M6 -148L104 -112L6 -76Z', '#ff4a3a', '#0c2a12', 8) + f'<ellipse cx="0" cy="28" rx="44" ry="11" fill="#0c2a12"/>'
    return svg([(at(150, -30, f) + C(-150, -22, 24, '#ffffff', '#0c2a12', 8) + P('M-112 -22Q-40 -60 90 -8', 'none', '#ffffff90', 6), [-184, -184, 262, 12]), lay(word('Mini Golf', 'lobster', 400, 176), 0, 164, ('#ffffff', '#d8ff9a', '#5ac83a'), '#0c2a12', 15, 13, '#1c6a2c', shine=.25)])
def L_pasyans(tr):
    fan = at(-96, 10, card(DIA, '#d02a3a', -22), .9) + at(-32, -6, card(SPADE, '#142a24', -7), .95) + at(32, -6, card(DIA, '#d02a3a', 7), .95) + at(96, 10, card(CLUB, '#142a24', 22), .9)
    return svg([(fan, [-170, -110, 170, 76]), lay(word('Pasyans' if tr else 'Solitaire', 'lobster', 400, 176), 0, 176, ('#fbfff4', '#a8f0b4', '#2a9a64'), '#06200f', 15, 13, '#0e4a2c', shine=.25)])
G = dict(pasyans=L_pasyans, bilardo=L_bilardo, minigolf=L_minigolf, satranc=L_satranc, dama=L_dama, tavla=L_tavla, langirt=L_langirt, hokey=L_hokey, batak=L_batak, pisti=L_pisti, okey=L_plain_okey, okey101=L_okey, lastspoon=L_spoon, tapu=L_tapu, tepsi=L_tepsi, tombala=L_tombala, yirmibir=L_21, fisek=L_fisek, kandil=L_kandil, kurbaga=L_kurbaga, oba=L_oba, yumurcak=L_imp, yasak=L_yasak)
for g, f in G.items():
    if len(sys.argv) > 2 and g not in sys.argv[2:]: continue
    for tr in (0, 1):
        _id[0] = 0; s = f(tr); p = os.path.join(OUT, g, 'logo.tr.svg' if tr else 'logo.svg')
        if tr and s == en: continue
        en = s; open(p, 'w').write(s)
