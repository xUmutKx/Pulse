#!/usr/bin/env python3
"""The game's letters. They start from the rows our own Every Box drew (../koliler/_build/font.py), are doubled with their slopes smoothed,
and get a heavier stem, so that they read as cast iron plates and not as pen strokes.  python3 font.py out.woff2"""
import os, sys
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../koliler/_build/font.py'), encoding='utf-8').read()
src = src[:src.index('PX=100')]
ns = {}; exec(compile(src, 'base', 'exec'), ns); G, UPS = ns['G'], ns['UPS']
def twice(rows):
    w = max(map(len, rows)); R = [r.ljust(w, '.') for r in rows]; H = len(R)
    at = lambda x, y: R[y][x] == '#' if 0 <= x < w and 0 <= y < H else False
    out = [[False] * (2 * w + 1) for _ in range(2 * H)]
    for y in range(H):
        for x in range(w):
            p, a, b, c, d = at(x, y), at(x, y - 1), at(x + 1, y), at(x - 1, y), at(x, y + 1)
            e = [p, p, p, p]
            if c == a and c != d and a != b: e[0] = a
            if a == b and a != c and b != d: e[1] = b
            if d == c and d != b and c != a: e[2] = c
            if b == d and b != a and d != c: e[3] = d
            for k, v in enumerate(e):
                if v: out[2 * y + k // 2][2 * x + k % 2] = True
    bold = [[r[x] or (x > 0 and r[x - 1]) for x in range(2 * w + 1)] for r in out]
    return [''.join('#' if v else '.' for v in r) for r in bold]
PX, UPM = 50, 1000
glyphs = {'.notdef': TTGlyphPen(None).glyph(), 'space': TTGlyphPen(None).glyph()}; adv = {'.notdef': (400, 0), 'space': (250, 0)}; cmap = {32: 'space', 160: 'space'}
def draw(rows, dy):
    """One closed line round each shape, so that no seam shows between two rows at odd sizes."""
    H = len(rows); on = {(x, H - 1 - i - dy) for i, r in enumerate(rows) for x, c in enumerate(r) if c == '#'}; go = {}
    for x, y in on:
        for dx, dy_, p, q in ((-1, 0, (x, y), (x, y + 1)), (0, 1, (x, y + 1), (x + 1, y + 1)), (1, 0, (x + 1, y + 1), (x + 1, y)), (0, -1, (x + 1, y), (x, y))):
            if (x + dx, y + dy_) not in on: go.setdefault(p, []).append(q)
    pen = TTGlyphPen(None)
    while go:
        s0 = p = min(go); d = None; line = []
        while True:
            L = go[p]; q = L[0]
            if len(L) > 1 and d: q = next((v for v in L if (v[0] - p[0], v[1] - p[1]) == (d[1], -d[0])), L[0])
            L.remove(q)
            if not L: del go[p]
            e = (q[0] - p[0], q[1] - p[1])
            if e != d: line.append(p)
            d = e; p = q
            if p == s0: break
        pen.moveTo((line[0][0] * PX, line[0][1] * PX))
        for v in line[1:]: pen.lineTo((v[0] * PX, v[1] * PX))
        pen.closePath()
    return pen.glyph()
items = [(c, v[0], v[1]) for c, v in G.items()] + [(c, r.split('/'), -h) for c, (r, h) in UPS.items()]
for ch, rows, dy in items:
    n = 'u%04X' % ord(ch); q = twice([r for r in rows]); glyphs[n] = draw(q, dy * 2); adv[n] = ((len(q[0]) + 1) * PX, 0); cmap[ord(ch)] = n
fb = FontBuilder(UPM, isTTF=True); fb.setupGlyphOrder(list(glyphs)); fb.setupCharacterMap(cmap); fb.setupGlyf(glyphs); fb.setupHorizontalMetrics(adv)
fb.setupHorizontalHeader(ascent=900, descent=-250); fb.setupNameTable({'familyName': 'Komur', 'styleName': 'Regular'}); fb.setupOS2(sTypoAscender=900, sTypoDescender=-250, usWinAscent=1000, usWinDescent=300); fb.setupPost()
fb.font.flavor = 'woff2'; fb.save(sys.argv[1])
