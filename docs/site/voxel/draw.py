#!/usr/bin/env python3
"""VoxelCraft's own pictures for the web: every block tile, item, creature skin, sky and bar picture, drawn here from nothing.
  docs/site/voxel/draw.py        writes the .png files next to it (needs Pillow and numpy; the site's build only copies them)
The pack in the app (extras/src/voxelcraft) carries pictures of a texture pack that may not be handed out on a web page. This file knows only what each
tile is called in the game and one average colour of it (names.json); shapes, grain, faces and icons are its own. A tile the game gains later is not in
names.json: the build then says so."""
import colorsys, json, math, os
import numpy as np
from PIL import Image
here = os.path.dirname(os.path.abspath(__file__)); D = json.load(open(os.path.join(here, 'names.json'), encoding='utf-8'))
S = 16
hexc = lambda h: np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)
def sat(c, s=1.0, v=1.0):
    h, a, b = colorsys.rgb_to_hsv(*np.clip(np.array(c) / 255, 0, 1)); return np.array(colorsys.hsv_to_rgb(h, min(1, a * s), min(1, b * v))) * 255
def shade(c, k): return np.clip(np.array(c, float) * k if k <= 1 else np.array(c, float) + (255 - np.array(c, float)) * (k - 1), 0, 255)
class T:
    """A tile being painted: rgb and alpha planes, a random hand of its own."""
    def __init__(s, seed, w=S, h=S): s.r = np.random.default_rng(seed + 977); s.w, s.h = w, h; s.p = np.zeros((h, w, 3)); s.a = np.zeros((h, w))
    def fill(s, c): s.p[:] = c; s.a[:] = 255; return s
    def px(s, x, y, c, a=255):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < s.w and 0 <= y < s.h: s.p[y, x] = np.clip(c, 0, 255); s.a[y, x] = a
    def rect(s, x, y, w, h, c, a=255):
        for j in range(y, y + h):
            for i in range(x, x + w): s.px(i, j, c, a)
    def line(s, x0, y0, x1, y1, c):
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(int(n) + 1): s.px(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, c)
    def mul(s, m): s.p = np.clip(s.p * m[..., None], 0, 255); return s
    def art(s, rows, pal, ox=0, oy=0):
        for y, l in enumerate(rows):
            for x, ch in enumerate(l):
                if ch in pal: s.px(x + ox, y + oy, pal[ch])
    def noise(s, cells, amp):
        """soft blotches that meet at the edges"""
        g = s.r.random((cells, cells)); y, x = np.mgrid[0:s.h, 0:s.w]; fx = x * cells / s.w; fy = y * cells / s.h
        x0, y0 = fx.astype(int), fy.astype(int); u, v = fx - x0, fy - y0; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); q = lambda a, b: g[b % cells, a % cells]
        return 1 + amp * 2 * ((q(x0, y0) * (1 - u) + q(x0 + 1, y0) * u) * (1 - v) + (q(x0, y0 + 1) * (1 - u) + q(x0 + 1, y0 + 1) * u) * v - .5)
    def grain(s, amp): return 1 + amp * (s.r.random((s.h, s.w)) * 2 - 1)
    def cells(s, n, jitter=.9):
        """a field of n points that repeats: for each pixel the nearest point, how near, and how near the second"""
        k = max(1, round(math.sqrt(n))); P = [((i + .5 + (s.r.random() - .5) * jitter) * s.w / k, (j + .5 + (s.r.random() - .5) * jitter) * s.h / k) for j in range(k) for i in range(k)]
        y, x = np.mgrid[0:s.h, 0:s.w] + .5; d = []
        for a, b in P: dx = np.abs(x - a); dy = np.abs(y - b); d.append(np.hypot(np.minimum(dx, s.w - dx), np.minimum(dy, s.h - dy)))
        d = np.array(d); o = np.sort(d, 0); i = d.argmin(0); return i, o[0], o[1] - o[0], P

# ---- grounds
def earth(t, c, coarse=.16, fine=.1):
    t.fill(c).mul(t.noise(4, coarse)).mul(t.noise(8, fine)).mul(t.grain(.05))
    for _ in range(7):
        x, y = t.r.integers(0, 16, 2); t.px(x, y, shade(t.p[y, x], .74)); t.px((x + 1) % 16, y, shade(t.p[y, (x + 1) % 16], 1.12))
def stone(t, c):
    t.fill(c).mul(t.noise(3, .09)).mul(t.grain(.025))
    for _ in range(5):
        x, y = t.r.integers(0, 16, 2); n = int(t.r.integers(2, 5)); up = t.r.random() < .5
        for i in range(n): q = (x + i) % 16, (y - (i // 2 if up else -(i // 2))) % 16; t.px(*q, shade(c, .78)); t.px(q[0], (q[1] + 1) % 16, shade(c, 1.12))
def cobble(t, c, n=16, joint=.5):
    i, d, e, P = t.cells(n); t.fill(c); tone = .84 + t.r.random(len(P)) * .32; t.mul(tone[i])
    y, x = np.mgrid[0:16, 0:16] + .5; px = np.array([p[0] for p in P])[i]; py = np.array([p[1] for p in P])[i]
    lit = np.clip(((px - x + 8) % 16 - 8) + ((py - y + 8) % 16 - 8), -4, 4) / 4; t.mul(1 + .18 * lit).mul(np.where(e < 1.05, joint, 1)).mul(t.grain(.04))
def bricks(t, c, h=4, w=8, mortar=None, tone=.16):
    m = shade(c, .55) if mortar is None else mortar; t.fill(m)
    for r in range(16 // h):
        for k in range(-1, 16 // w + 1):
            x0 = k * w + (w // 2 if r % 2 else 0); b = shade(c, 1 - tone + t.r.random() * tone * 1.6)
            for y in range(r * h, r * h + h - 1):
                for x in range(x0, x0 + w - 1): t.px(x % 16 if 0 <= x < 16 or x0 < 0 or x >= 16 else x, y, shade(b, 1.14 if y == r * h else .84 if y == r * h + h - 2 else 1))
    t.mul(t.grain(.05))
def planks(t, c, up=False):
    t.fill(c)
    for b in range(4):
        k = .92 + t.r.random() * .16; y = b * 4; t.p[y:y + 4] *= k; ph = t.r.random() * 6
        for x in range(16):
            if math.sin(x * .55 + ph) > .35: t.p[y + 1, x] *= .9
            if math.sin(x * .4 + ph * 2) > .6: t.p[y + 2, x] *= .93
        t.p[y] = np.clip(t.p[y] * 1.1, 0, 255); t.p[y + 3] *= .66; j = int(t.r.integers(2, 14)); t.p[y:y + 3, j] *= .7
        if j + 2 < 16: t.p[y + 1, j + 2] *= .6
    t.p = np.clip(t.p, 0, 255)
    if up: t.p = t.p.transpose(1, 0, 2)
def bark(t, c):
    t.fill(c); k = 1 + (t.r.random(16) - .5) * .5
    for x in range(16):
        w = x
        for y in range(16):
            if t.r.random() < .12: w = (w + int(t.r.integers(-1, 2))) % 16
            t.p[y, x] *= k[w]
    for _ in range(3): x, y = t.r.integers(1, 14, 2); t.p[y:y + 2, x:x + 2] *= .6
    t.p = np.clip(t.p, 0, 255)
def rings(t, c):
    y, x = np.mgrid[0:16, 0:16] - 7.5; d = np.maximum(np.abs(x), np.abs(y)) * .55 + np.hypot(x, y) * .5; w = np.sin(d * 2.1 + t.noise(3, 1.2) * 1.5)
    t.fill(sat(c, .85, 1.12)).mul(1 + .13 * w); e = np.maximum(np.abs(x), np.abs(y)) > 6.6; t.p[e] = shade(c, .55); t.mul(t.grain(.05)); t.px(7, 7, shade(c, .6)); t.px(8, 8, shade(c, .7))
def leaves(t, c, dots=None, holes=.16):
    c = sat(c, 1.1, 1.08); i, d, e, P = t.cells(25); t.fill(c); t.mul((.72 + t.r.random(len(P)) * .52)[i]).mul(np.where(d < 1.1, 1.15, 1)).mul(np.where(e < .8, .68, 1))
    out = (e < .75) & (t.r.random((16, 16)) < holes * 3.4); t.a[out] = 0
    if dots is not None:
        for _ in range(9): x, y = t.r.integers(0, 15, 2); t.px(x, y, dots); t.px(x + 1, y, shade(dots, .82)); t.px(x, y + 1, shade(dots, 1.25))
def ore(t, base, gem):
    stone(t, base)
    for cx, cy in ((4, 4), (11, 3), (8, 8), (3, 12), (12, 12)):
        x, y = cx + int(t.r.integers(-1, 2)), cy + int(t.r.integers(-1, 2)); t.art([' dd ', 'dlcd', 'dccd', ' dd '], {'d': shade(gem, .5), 'c': gem, 'l': shade(gem, 1.6)}, x - 2, y - 2)
def metal(t, c):
    t.fill(c); y, x = np.mgrid[0:16, 0:16]; t.mul(1.06 - .012 * (x + y) + .05 * (((x - y) % 16) < 3)).mul(t.grain(.02))
    t.p[0] = t.p[:, 0] = shade(c, 1.45); t.p[15] = t.p[:, 15] = shade(c, .55); t.p[2, 2:14] = shade(c, .74); t.p[13, 2:14] = shade(c, 1.3); t.p[2:14, 2] = shade(c, .74); t.p[2:14, 13] = shade(c, 1.3)
    for q in ((1, 1), (14, 1), (1, 14), (14, 14)): t.px(*q, shade(c, .45))
def woven(t, c):
    t.fill(c); y, x = np.mgrid[0:16, 0:16]; t.mul(np.where(((x // 2 + y // 2) % 2) == 0, 1.06, .94)).mul(np.where((x + y) % 4 == 0, .93, 1)).mul(t.noise(4, .07))
def plain(t, c): t.fill(c).mul(t.noise(4, .035)).mul(t.grain(.02))
def tileset(t, c):
    """a glazed tile: a kilim motif of its own colour, the same in all four corners"""
    t.fill(c); L, K, W = sat(c, .5, 1.5), shade(c, .5), np.array([244, 236, 214.]); M = [['K' if t.r.random() < .3 else ' ' for _ in range(8)] for _ in range(8)]; n = int(t.r.integers(3, 6)); m = int(t.r.integers(0, 3))
    for y in range(8):
        for x in range(8):
            q = x + y if m == 0 else abs(x - y) * 2 if m == 1 else max(x, y) + min(x, y) // 2; col = W if q % n == 0 else L if q % n == 1 else K if q % n == 2 and (x * y) % 2 == 0 else c
            for a, b in ((x, y), (15 - x, y), (x, 15 - y), (15 - x, 15 - y)): t.px(a, b, col)
    t.p[0] = np.clip(t.p[0] * 1.15, 0, 255); t.p[15] *= .8
def glass(t, c, alpha=0):
    t.a[:] = alpha; t.p[:] = c; e = shade(c, .75) if alpha else shade(c, 1.1)
    for i in range(16):
        for q in ((i, 0), (0, i), (i, 15), (15, i)): t.px(*q, e, 235)
    for a, b, n in ((3, 8, 5), (4, 9, 5), (10, 13, 3), (3, 4, 1)):
        for i in range(n): t.px(a + i, b - i, shade(c, 1.75), 210)
def glow(t, c):
    c = sat(c, 1.1, 1.2); i, d, e, P = t.cells(12); t.fill(c); t.mul((.75 + t.r.random(len(P)) * .4)[i]); t.p[d < 1.3] = shade(c, 1.65); t.p[e < .7] = shade(c, .5)
def crystal(t, c):
    i, d, e, P = t.cells(10); t.fill(c); a = t.r.random(len(P)); y, x = np.mgrid[0:16, 0:16]; t.mul((.7 + a * .5)[i] + .08 * np.sin((x + y) * 1.2)); t.p[e < .6] = shade(c, 1.5)
def liquid(t, c, hot=False):
    y, x = np.mgrid[0:16, 0:16] * (2 * math.pi / 16); w = np.sin(x + 1.7 * np.sin(y)) + np.sin(2 * y + np.sin(x) * 1.3); t.fill(c).mul(1 + .1 * w)
    if hot: t.p[w > .9] = (255, 214, 90); t.p[w < -1.2] = shade(c, .55)
    else: t.p[w > 1.45] = shade(c, 1.45)
def swirl(t, c):
    y, x = np.mgrid[0:16, 0:16] - 7.5; w = np.sin(np.arctan2(y, x) * 3 + np.hypot(x, y) * 1.1); t.fill(c).mul(1 + .35 * w); t.p[w > .85] = shade(c, 1.6); t.a[:] = 225
def frame(t, c, dark=.6):
    for i in range(16):
        for q in ((i, 0), (0, i), (i, 15), (15, i)): t.px(*q, shade(c, dark))
    for i in range(1, 15): t.px(i, 1, shade(c, 1.2)); t.px(1, i, shade(c, 1.12))
def crate(t, c, wood=None):
    w = np.array([150, 112, 66.]) if wood is None else wood; planks(t, sat(c, .8, .95)); 
    for i in range(16):
        for k in (0, 1): 
            for q in ((i, k), (i, 15 - k), (k, i), (15 - k, i)): t.px(*q, shade(c if wood is None else w, 1.2 if k == 0 else .85))
    for i in range(2, 14):
        t.px(i, 15 - i, shade(c, 1.35)); t.px(i, 14 - i, shade(c, .6)) if i < 13 else None
    for q in ((1, 1), (14, 1), (1, 14), (14, 14)): t.px(*q, (60, 48, 40))
def side_cap(t, body, cap, drip=True):
    """a side with something grown over its top edge"""
    earth(t, body)
    for x in range(16):
        n = 3 + int(t.r.integers(0, 3)) if drip else 4
        for y in range(n): t.px(x, y, shade(cap, (1.12 if y == 0 else .82 if y == n - 1 else 1) * (.93 + t.r.random() * .14)))

# ---- things that stand
G = np.array([78, 142, 58.])
def stem(t, x=8, y0=6, c=G):
    for y in range(y0, 16): t.px(x, y, shade(c, .8 if y % 3 else .95))
    t.px(x - 1, 12, c); t.px(x - 2, 11, shade(c, 1.15)); t.px(x + 1, 13, c); t.px(x + 2, 12, shade(c, 1.1))
BLOOMS = [([' cc ', 'clyc', 'cyyc', ' cc '], 2), (['c c c', ' ccc ', 'ccycc', ' ccc '], 2), ([' cc ', 'clcc', 'cccd', 'dcd '], 2), (['cc cc', 'lcccl', ' cdc ', ' ddd '], 2), ([' ccc ', 'clclc', 'ccccc', 'dcdcd', ' ddd '], 2)]
def flower(t, c, kind=None):
    k = int(t.r.integers(0, 5)) if kind is None else kind; stem(t); m, o = BLOOMS[k]; t.art(m, {'c': c, 'l': shade(c, 1.4), 'd': shade(c, .68), 'y': (250, 206, 74) if c[0] < 235 or c[1] < 150 else (150, 84, 34)}, 8 - o, 3)
def spray(t, c):
    for x, y in ((5, 6), (10, 4), (8, 2), (12, 8), (3, 9)):
        t.line(8, 15, x, y + 2, shade(G, .85)); t.art([' c ', 'clc', ' d '], {'c': c, 'l': shade(c, 1.45), 'd': shade(c, .7)}, x - 1, y - 1)
def grass(t, c, n=9, tall=11, tip=None):
    for i in range(n):
        x = 1 + i * 14 / max(1, n - 1); h = tall * (.55 + t.r.random() * .45); lean = (t.r.random() - .5) * 5
        for k in range(int(h)): q = k / h; t.px(x + lean * q * q, 15 - k, shade(c, .68 + .5 * q)) 
        if tip is not None and t.r.random() < .7: t.px(x + lean, 15 - int(h), tip); t.px(x + lean, 16 - int(h), shade(tip, .8))
def fern(t, c):
    for y in range(3, 16): t.px(8, y, shade(c, .7))
    for k, y in enumerate(range(4, 15, 2)):
        w = 2 + k if k < 4 else 6 - (k - 4) * 2
        for i in range(1, w + 1): t.px(8 - i, y + i // 3, shade(c, 1.15 - i * .04)); t.px(8 + i, y + i // 3 + 1, shade(c, .95 - i * .03))
def bush(t, c, dots=None):
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - 7.5) / 7.2, (y - 9.5) / 6.4)
            if d < 1 - t.r.random() * .22: t.px(x, y, shade(c, .68 + .5 * (1 - y / 16) + (t.r.random() - .5) * .28))
    if dots is not None:
        for _ in range(8): x, y = t.r.integers(3, 12, 2); t.px(x, y + 2, dots); t.px(x + 1, y + 2, shade(dots, .75))
def sapling(t, c):
    for y in range(8, 16): t.px(8, y, (112, 78, 46)); 
    t.px(7, 15, (90, 62, 36)); t.px(9, 11, (112, 78, 46))
    for cx, cy, r in ((8, 4, 3.4), (5, 7, 2.3), (11, 7, 2.5)):
        for y in range(16):
            for x in range(16):
                if math.hypot(x - cx, y - cy) < r - t.r.random() * .5: t.px(x, y, shade(c, .75 + .5 * t.r.random() * (1.2 - y / 14)))
def mushroom(t, c): t.art(['   cccc   ', '  clcccc  ', ' cclccwcc ', ' cwcccccc ', ' dddddddd ', '    ss    ', '    sS    ', '    sS    ', '   gsSg   '], {'c': c, 'l': shade(c, 1.35), 'w': (244, 236, 220), 'd': shade(c, .6), 's': (232, 220, 194), 'S': (190, 176, 148), 'g': G}, 3, 7)
def coral(t, c):
    for x0, l in ((4, -1), (8, 0), (12, 1)):
        x = x0
        for y in range(15, 2 + abs(l) * 3, -1):
            t.px(x, y, c); t.px(x + 1, y, shade(c, .7))
            if y % 4 == 0: s = 1 if t.r.random() < .5 else -1; t.line(x, y, x + s * 2, y - 2, shade(c, 1.2)); x += int(t.r.integers(-1, 2))
        t.px(x, 2 + abs(l) * 3, shade(c, 1.6))
def hang(t, c, light=None):
    for x in range(1, 15, 2):
        n = int(t.r.integers(5, 15))
        for y in range(n): t.px(x + (1 if y % 5 > 2 else 0), y, shade(c, 1.05 - y * .03))
        if light is not None and n > 8: t.px(x, n, light); t.px(x + 1, n, shade(light, .8)); t.px(x, n + 1, shade(light, 1.3))
def crop(t, stage, c, fruit):
    n = [3, 6, 10, 14][stage]
    for x in (2, 5, 8, 11, 14):
        for k in range(n): t.px(x + (k // 5) * (1 if x % 2 else -1), 15 - k, shade(c, .75 + k * .03))
        if stage: t.px(x - 1, 15 - n // 2, c); t.px(x + 1, 15 - n // 2 - 1, shade(c, 1.15))
        if fruit is not None and stage >= 2: t.px(x, 15 - n // 2, fruit); t.px(x, 16 - n, shade(fruit, 1.2)); t.px(x + 1, 15 - n // 2, shade(fruit, .75))
def torch(t, flame=(255, 196, 64)):
    f = np.array(flame, float); t.art(['ff', 'ff', 'FF', 'ww', 'wW', 'ww', 'wW', 'ww', 'wW', 'ww'], {'f': shade(f, 1.45), 'F': f, 'w': (138, 98, 58), 'W': (106, 72, 42)}, 7, 6); t.px(7, 5, f); t.px(8, 4, f)
def candle(t, c): t.art(['  f ', '  F ', ' wd ', ' ww ', ' cc ', 'ccc ', 'cclC', 'cclC', 'cccC'], {'f': (255, 236, 150), 'F': (255, 170, 50), 'w': (70, 60, 50), 'd': (70, 60, 50), 'c': c, 'l': shade(c, 1.4), 'C': shade(c, .7)}, 6, 7)
def lantern(t, c, lit=(255, 206, 96)): t.art(['   cc   ', '  c  c  ', '   cc   ', ' cccccc ', ' cLLLLd ', ' cLWWLd ', ' cLWWLd ', ' cLLLLd ', ' dddddd ', '  dddd  '], {'c': c, 'd': shade(c, .6), 'L': lit, 'W': (255, 246, 214)}, 4, 3)
def door(t, c, hi, cut):
    planks(t, c, True); t.p[:, 0] = t.p[:, 15] = shade(c, .5); t.p[:, 1] = shade(c, 1.2); t.p[0 if hi else 15] = shade(c, .5)
    if hi:
        for y in range(3, 12):
            for x in range(3, 13):
                if x in (3, 12) or y in (3, 11) or x == 8: t.px(x, y, shade(c, .55))
                elif cut: t.a[y, x] = 0
                else: t.px(x, y, (150, 190, 205))
    else: t.p[4, 3:13] = shade(c, .6); t.p[11, 3:13] = shade(c, .6); t.p[4:12, 3] = shade(c, .6); t.p[4:12, 12] = shade(c, 1.2); t.rect(12, 1, 2, 2, (232, 196, 92))
def gear(t, c):
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5; r = math.hypot(dx, dy); q = math.atan2(dy, dx) * 8 / (2 * math.pi)
            if 1.6 < r < (7.4 if (q % 1) < .5 else 5.6): t.px(x, y, shade(c, 1.2 if dx + dy < -2 else .72 if dx + dy > 4 or r < 2.4 or 4.6 < r < 5.4 else 1))
def machine(t, c, kind):
    metal(t, c)
    if kind == 'gear': gear(t, shade(c, .75))
    elif kind == 'mouth': t.rect(4, 7, 8, 6, (30, 24, 24)); t.rect(5, 10, 6, 3, (240, 120, 40)); t.rect(6, 9, 2, 1, (255, 206, 90)); t.rect(9, 9, 1, 1, (255, 206, 90)); t.rect(4, 3, 8, 2, shade(c, .5))
    elif kind == 'screen': t.rect(3, 3, 10, 7, (20, 30, 44)); [t.rect(4, 4 + i * 2, int(t.r.integers(3, 8)), 1, (110, 220, 230)) for i in range(3)]; t.rect(4, 12, 2, 1, (240, 90, 70)); t.rect(8, 12, 4, 1, shade(c, .5))
    elif kind == 'slots': [t.rect(3 + 6 * (i % 2), 3 + 4 * (i // 2), 4, 2, (24, 26, 34)) or t.px(4 + 6 * (i % 2), 3 + 4 * (i // 2), (120, 240, 180)) for i in range(6)]
    elif kind == 'panel': t.rect(1, 1, 14, 14, (28, 48, 96)); [t.line(i, 1, i, 14, (110, 140, 190)) or t.line(1, i, 14, i, (110, 140, 190)) for i in (5, 10)]; t.line(2, 4, 4, 2, (200, 220, 255))
    elif kind == 'ring': [t.px(7.5 + math.cos(a / 9) * 4.4, 7.5 + math.sin(a / 9) * 4.4, shade(c, .4)) for a in range(57)]; t.rect(6, 6, 4, 4, shade(c, 1.5))
def bench(t, wood, face):
    planks(t, wood)
    if face == 'top':
        frame(t, wood, .5)
        for i in (5, 10): t.line(2, i, 13, i, shade(wood, .5)); t.line(i, 2, i, 13, shade(wood, .5))
        for i in (2, 7, 12): t.px(i + 1, 3, shade(wood, 1.4)); 
    else:
        t.p[0:2] = shade(wood, 1.3); t.p[2] = shade(wood, .45)
        if face == 'front': t.line(3, 13, 3, 6, (92, 62, 36)); t.rect(2, 5, 4, 2, (170, 176, 184)); t.line(9, 6, 12, 12, (170, 176, 184)); t.line(10, 6, 13, 12, (120, 126, 134)); t.rect(8, 4, 2, 2, (150, 60, 44))
        else: t.rect(3, 5, 10, 8, shade(wood, .5)); t.rect(4, 6, 8, 6, shade(wood, .8)); t.rect(7, 8, 2, 2, (232, 196, 92))
def cake(t, c, top, face, bits):
    if face == 'top': 
        t.rect(1, 1, 14, 14, top); [t.px(*t.r.integers(2, 14, 2), b) for b in bits for _ in range(8)]; [t.px(i, q, shade(top, .8)) for i in range(1, 15) for q in (1, 14)]
    elif face == 'side':
        t.rect(1, 8, 14, 8, c); t.rect(1, 8, 14, 2, top); [t.px(x, 10, top) for x in range(1, 15, 3)]; t.rect(1, 12, 14, 1, shade(c, 1.35)); t.rect(1, 15, 14, 1, shade(c, .7))
    else: t.rect(1, 1, 14, 14, shade(c, .85)); t.mul(t.grain(.06))

COL = {'white': 'e9e6da', 'orange': 'e0812c', 'magenta': 'bd4fb0', 'light blue': '6cb1dd', 'yellow': 'edc23c', 'lime': '86c43a', 'pink': 'e896ac', 'light gray': 'a5a39b', 'gray': '55585c', 'cyan': '2f8f98', 'purple': '7f45ad', 'blue': '3c56b4', 'brown': '7b5033', 'green': '5c7a34', 'red': 'b23a32', 'black': '26262c'}
GEM = {'gold': 'f2c43e', 'iron': 'd9a988', 'coal': '2a2a2e', 'diamond': '66dfe0', 'redstone': 'd82a24', 'lapis': '2f55c4', 'copper': 'd97b4c', 'quartz': 'efe6da', 'ambrosium': 'f6d95a', 'zanite': '9a54d8', 'gravitite': 'd850a8', 'mithril': '9fd8e6', 'palladium': 'e8a85c', 'cinnabar': 'e0402c', 'jurassoline': '7ec850', 'nebular': '8f62f0', 'heliorite': 'ffd45a', 'endurium': '5a4ac8', 'cobalt': '2f6fe0', 'ardite': 'e8862c', 'certus': 'b8dcec'}
WOOD = {'spruce': '7a5a36', 'birch': 'd4c08a', 'skyroot': 'b0a070', 'crimson': '84405c', 'warped': '3a8480', 'oak': 'b08a52', 'cherry': 'e2b0a8', 'dark oak': '4e3420', 'greatwood': '6e4c34', 'silverwood': 'd8d8c4'}
def colour(n):
    for k in ('light blue', 'light gray'): 
        if k in n: return hexc(COL[k])
    for k in COL:
        if n.startswith(k + ' ') or f' {k} ' in f' {n} ': return hexc(COL[k])
def tile(i, name, face, cross, cut, c):
    n = name.lower(); c = hexc(c); t = T(i); has = lambda *w: any(q in n for q in w); dye = colour(n); gem = next((hexc(v) for k, v in GEM.items() if k in n), None); wood = next((hexc(v) for k, v in WOOD.items() if k in n), None)
    if 240 <= i <= 249:
        for k in range(2 + (i - 240) * 2):
            a = k * 2.4; x, y = 8., 8.
            for s in range(3 + (i - 240)): x += math.cos(a) * 1.1; y += math.sin(a) * 1.1; a += (t.r.random() - .5) * 1.3; t.px(x, y, (20, 20, 22), 190)
    elif i == 250: t.a[:] = 0
    elif n == '?' : (earth if i not in (14, 206, 207, 222, 223) else plain)(t, c)
    elif has('door') and not has('dungeon'): door(t, wood if wood is not None else sat(c, 1, 1.1), i in D['hi'], True)
    elif has('crafting table'): bench(t, wood if wood is not None else sat(dye, .7, .95) if dye is not None else hexc(WOOD['oak']), 'front' if i == 60 else face) if face != 'bottom' else planks(t, c)
    elif has('crafting station', 'arcane workbench', 'cutting board'): bench(t, c, face if face != 'bottom' else 'side')
    elif has('crate') and not has('fd '): crate(t, dye if dye is not None else hexc('b98d55'), hexc('8a6238') if dye is None else None)
    elif has('fd '):
        if has('crate'): crate(t, c, hexc('8a6238'))
        else: spray(t, c)
    elif has('ore') and not has('core', 'forge'): ore(t, hexc('6e3a38') if has('nether') else hexc('d8cfae') if has('ambros', 'zanite', 'gravit') else hexc('7f8184'), gem if gem is not None else sat(c, 1.6, 1.3))
    elif has('glazed'): tileset(t, dye)
    elif has('stained glass'): glass(t, dye, 120)
    elif has('paper wall'): t.fill(sat(c, .7, 1.2)); [t.line(k, 0, k, 15, (92, 62, 40)) or t.line(0, k, 15, k, (92, 62, 40)) for k in (0, 7, 15)]; t.a[:] = 240
    elif has('mesh', 'girder', 'spawner'):
        [t.line(k, 0, k, 15, shade(c, .9)) or t.line(0, k, 15, k, shade(c, 1.15)) for k in (0, 5, 10, 15)]
    elif has('glass') or n in ('ice',): glass(t, sat(c, 1, 1.15), 0 if n == 'glass' else 170)
    elif has('packed ice', 'icestone'): crystal(t, c)
    elif has('concrete'): plain(t, dye)
    elif has('wool', 'cloth', 'tatami', 'leather'): woven(t, dye if dye is not None else hexc('232329') if has('black') else c)
    elif has('leaves', 'azalea') and not has('log', 'wreath'): leaves(t, hexc('5f9a45') if has('flowering', 'azalea') and not has('jac') else c, dye if dye is not None else hexc('e58ac0') if has('flowering', 'azalea') else hexc('f4f8ff') if has('snowy') else hexc('f2c43e') if has('golden') else None)
    elif has('sapling'): sapling(t, c if c[1] > c[2] else sat(c, 1.1, 1.1))
    elif has('log', 'stem') and not has('mushroom'):
        if face in ('top', 'bottom'): rings(t, c)
        elif has('birch', 'silverwood'):
            plain(t, hexc('e4e0d2')); [t.rect(int(t.r.integers(0, 13)), int(y), int(t.r.integers(2, 5)), 1, (62, 58, 54)) for y in t.r.integers(0, 16, 8)]
        else: bark(t, c)
    elif has('planks', 'towerwood', 'greatwood', 'slab') and not has('stone', 'brick'): planks(t, c)
    elif has('bookshelf'):
        planks(t, c)
        if face == 'side':
            for y0 in (1, 9):
                t.rect(0, y0, 16, 6, (52, 34, 22)); x = 0
                while x < 16: w = int(t.r.integers(1, 3)); h = int(t.r.integers(4, 7)); q = sat(hexc(list(COL.values())[int(t.r.integers(0, 16))]), .8, .9); t.rect(x, y0 + 6 - h, w, h, q); t.px(x, y0 + 7 - h, (236, 206, 120)); x += w + (t.r.random() < .15)
    elif has('ladder', 'rail') and cross: [t.rect(1, y, 14, 2, (122, 84, 50)) for y in (1, 6, 11)]; [t.rect(x, 0, 2, 16, (168, 174, 182)) for x in (3, 11)]
    elif has('tnt'):
        plain(t, hexc('c2402e'))
        if face == 'side': t.rect(0, 5, 16, 6, (236, 226, 200)); [t.art([' ff', 'bb ', 'bb '], {'f': (230, 150, 40), 'b': (40, 34, 34)}, x, 6) for x in (2, 7, 12)]
        else: [t.rect(x, y, 3, 3, (146, 38, 28)) or t.px(x + 1, y + 1, (240, 214, 150) if face == 'top' else (90, 20, 16)) for x in (1, 6, 11) for y in (1, 6, 11)]
    elif has('furnace', 'stove', 'forge', 'smeltery', 'oven') and face == 'front' or i == 61: cobble(t, c, 9, .6); frame(t, c); t.rect(3, 6, 10, 8, (28, 22, 22)); t.rect(4, 10, 8, 4, (226, 96, 32)); [t.px(x, 9 - x % 2, (255, 196, 70)) for x in range(4, 12)]; t.rect(3, 3, 10, 1, shade(c, .4))
    elif has('furnace', 'stove', 'forge') and not has('electric'): cobble(t, c, 9, .62); frame(t, c)
    elif has('macerator', 'electric', 'generator', 'solar', 'batbox', 'me controller', 'me drive', 'me terminal', 'quarry', 'fan', 'millstone', 'crank', 'casing', 'water wheel', 'cogwheel', 'piston', 'note block', 'jukebox', 'dispenser', 'cooking pot', 'crucible', 'transmut'):
        k = 'panel' if has('solar') and face == 'top' else 'screen' if has('terminal') and face == 'front' else 'slots' if has('drive') and face == 'front' else 'mouth' if face == 'front' else 'gear' if has('wheel', 'crank', 'fan', 'mill', 'macer') and face in ('top', 'all', 'side') else 'ring' if has('controller', 'batbox', 'note', 'juke', 'pot', 'crucible', 'trans') and face in ('top', 'all') else ''
        machine(t, c, k)
    elif has('belt'): t.fill((58, 54, 54)); [t.line(0, (y + i % 4) % 16, 15, (y + i % 4) % 16, (90, 86, 84)) for y in range(0, 16, 4)]; t.p[:, 0] = t.p[:, 15] = (150, 120, 70)
    elif has('cable', 'shaft', 'pipe'): metal(t, c)
    elif has('coral'): coral(t, dye if dye is not None else c)
    elif has('sea grass', 'tall grass', 'sugar cane', 'rice top'): grass(t, sat(c, 1.1, 1.15), 9, 14 if has('sea', 'cane', 'top') else 12, hexc('d8c070') if has('dry') else None)
    elif has('fern', 'dripleaf') or i == 56: fern(t, sat(c, 1.1, 1.2))
    elif has('dead bush'): [t.line(8, 15, x, y, (132, 98, 60)) for x, y in ((3, 6), (6, 3), (11, 4), (13, 8), (9, 7))]
    elif has('wheat', 'carrots', 'potatoes', 'tomatoes') and cross: b = {'w': 719, 'c': 723, 'p': 726, 't': 729}[n[0]]; crop(t, min(3, i - b + (n[0] != 'w' and i > b)), hexc('7aa83e') if n[0] != 'w' or i < 721 else hexc('d8b84a'), {'w': None, 'c': hexc('e8802c'), 'p': hexc('d8b070'), 't': hexc('d83a2c')}[n[0]] if i > b + 1 else None)
    elif has('vines', 'hanging roots', 'chimes', 'lichen', 'petals', 'lily pad', 'cobweb'):
        if has('lichen', 'petals', 'lily pad'): [t.art([' cc ', 'clcc', 'cccd', ' dd '], {'c': c, 'l': shade(c, 1.35), 'd': shade(c, .7)}, int(x), int(y)) for x, y in ((1, 1), (9, 2), (4, 7), (10, 10), (0, 11))]
        elif has('cobweb'): [t.line(8, 8, 8 + math.cos(a) * 9, 8 + math.sin(a) * 9, (226, 228, 232)) for a in np.arange(0, 6.3, .785)]; [t.px(8 + math.cos(a / 8) * r, 8 + math.sin(a / 8) * r, (206, 208, 214)) for r in (3, 6) for a in range(51)]
        else: hang(t, c, (255, 200, 80) if has('cave') else None)
    elif has('red mushroom', 'brown mushroom', 'gray mushroom', 'mushgloom') and (cross or 'block' not in n): mushroom(t, dye if dye is not None else c)
    elif has('mushroom', 'shroom', 'wart') and not has('shroomlight'):
        plain(t, c) if has('stem') else (plain(t, dye if dye is not None else c), [t.art([' ww ', 'wwww', ' ww '], {'w': shade(c, 1.55 if has('red') else 1.18)}, x, y) for x, y in ((1, 2), (9, 1), (5, 8), (11, 10))])
    elif has('torch'): torch(t, (255, 80, 60) if has('redstone') else (255, 196, 64))
    elif has('candelabra', 'chandelier'): t.line(8, 2, 8, 14, c); t.line(3, 8, 13, 8, c); [candle_ for candle_ in [t.art(['f', 'F', 'w', 'w'], {'f': (255, 236, 150), 'F': (255, 170, 50), 'w': (240, 232, 210)}, x, 4) for x in (3, 8, 13)]]; t.rect(5, 14, 7, 1, shade(c, .7))
    elif has('candle'): candle(t, hexc('e8d8a8') if not has('soul') else hexc('7ab8c0'))
    elif has('lantern') and cross or i == 764: lantern(t, sat(c, .6, .9))
    elif has('vase'): t.art(['  cccc  ', '   cd   ', '  cccd  ', ' clcccd ', ' clcccd ', ' ccccdd ', '  cccd  ', '   cd   ', '  cccc  '], {'c': c, 'l': shade(c, 1.5), 'd': shade(c, .65)}, 4, 7)
    elif has('lever'): t.rect(5, 12, 6, 4, (120, 118, 114)); t.line(8, 12, 11 if i % 2 else 5, 4, (138, 98, 58)); t.rect((11 if i % 2 else 4), 3, 2, 2, (200, 60, 44))
    elif has('redstone dust'): [t.px(x, y, shade((216, 42, 36), .7 + t.r.random() * .5)) for x in range(16) for y in range(16) if abs(x - 7.5) < 1.6 + t.r.random() * 1.4 or abs(y - 7.5) < 1.6 + t.r.random() * 1.4]
    elif has('pressure plate'): t.rect(1, 1, 14, 14, c); frame(t, c)
    elif has('campfire'): t.line(2, 14, 13, 11, (106, 72, 42)); t.line(2, 11, 13, 14, (138, 98, 58)); [t.line(x, 11, 8 + (x - 8) * .4, y, q) for x, y, q in ((5, 4, (240, 110, 36)), (8, 1, (255, 196, 70)), (11, 5, (240, 110, 36)), (7, 5, (255, 236, 150)))]
    elif has('cluster', 'vis crystal'): [t.line(8 + d, 15, 8 + d * 2.2, y, shade(c, k)) or t.line(9 + d, 15, 9 + d * 2.2, y + 1, shade(c, k * .75)) for d, y, k in ((-2, 6, 1.1), (0, 2, 1.35), (2, 5, 1), (3, 9, .85))]
    elif has('firefly'): [t.px(*t.r.integers(1, 15, 2), (240, 255, 140)) for _ in range(9)]; grass(t, hexc('4e7a3a'), 6, 8)
    elif has('portal') and not has('frame'): swirl(t, sat(c, 1.3, 1.5))
    elif has('dungeon gate'): swirl(t, hexc('5a2a6a'))
    elif has('berry bush', 'flowering bush'): bush(t, hexc('5a8a40'), hexc('c83a3a') if has('berry') else hexc('e58ac0'))
    elif has('spore blossom', 'poppies', 'hydrangea', 'lily of', 'allium', 'lavender'): spray(t, dye if dye is not None else {'p': hexc('d8402c'), 'h': hexc('7a8ce0'), 'l': hexc('a886d8') if has('lav') else hexc('f4f2e6'), 'a': hexc('b878d0'), 's': hexc('ee86b4')}[n[0]])
    elif cross: flower(t, {'rose': hexc('d23a34'), 'dandelion': hexc('f2c83a'), 'sunflower': hexc('f4bc2e'), 'cornflower': hexc('5478dc'), 'peony': hexc('e89ac8')}.get(n, dye if dye is not None else c), {'rose': 2, 'dandelion': 4, 'sunflower': 0, 'cornflower': 1, 'peony': 4}.get(n))
    elif has('water') and not has('melon'): liquid(t, hexc('3f76d8'))
    elif has('lava'): liquid(t, hexc('e0641c'), True)
    elif has('magma', 'brimstone', 'scorched'): cobble(t, shade(c, .75), 9, .7); i2, d, e, P = t.cells(9); t.p[e < .9] = (244, 130, 40)
    elif has('glowstone', 'shroomlight', 'sea lantern', 'light bulb', 'redstone lamp'): glow(t, dye if dye is not None else c); frame(t, c) if has('lamp', 'bulb', 'lantern') else None
    elif has('grass', 'nylium', 'mycelium', 'podzol', 'dirt path') and i != 2:
        if face == 'side': side_cap(t, hexc('86603c') if not has('nyl') else hexc('6e3a38'), hexc('f2f6fb') if has('snowy') else hexc('6fae46') if n in ('grass',) else c)
        else: earth(t, hexc('6fae46') if n == 'grass' else c, .12, .1); [t.px(x, y, shade(t.p[y, x], 1.18)) or t.px(x, (y + 1) % 16, shade(t.p[(y + 1) % 16, x], .82)) for x, y in t.r.integers(0, 16, (12, 2))]
    elif has('farmland') and face == 'top': earth(t, c); [t.p.__setitem__(slice(y, y + 1), t.p[y] * .66) for y in range(1, 16, 4)]
    elif has('dirt', 'soil', 'soul sand', 'moss', 'gravel', 'mud') and not has('mossy', 'brick'): earth(t, c); cobble(t, c, 25, .72) if has('gravel') else [t.line(x, y, x + 3, y + 2, shade(c, 1.4)) for x, y in t.r.integers(0, 12, (3, 2))] if has('rooted') else None
    elif has('sand') and not has('stone'): t.fill(c).mul(t.noise(4, .05)).mul(t.grain(.055)); [t.px(*q, shade(c, .86)) for q in t.r.integers(0, 16, (8, 2))]
    elif has('snow', 'powder', 'sugar', 'aercloud', 'calcite', 'bone', 'slime', 'honey block', 'mushroom stem'):
        t.fill(c).mul(t.noise(3, .06)).mul(t.grain(.015)); [t.px(*q, shade(c, 1.5)) for q in t.r.integers(0, 16, (6, 2))]
        if has('slime', 'honey'): frame(t, c, .75); t.rect(4, 4, 8, 8, shade(c, .86)); t.rect(5, 5, 2, 2, shade(c, 1.5))
        if has('bone'): [t.line(0, y, 15, y, shade(c, .8)) for y in (3, 8, 13)] if face == 'side' else frame(t, c, .8)
    elif has('sandstone'): 
        t.fill(c).mul(t.noise(4, .05)).mul(t.grain(.03))
        if face == 'side': [t.p.__setitem__(y, t.p[y] * k) for y, k in ((0, 1.08), (3, .84), (4, 1.06), (9, .88), (12, .84), (15, .78))]
        else: frame(t, c, .85)
        if has('chiseled') and face == 'side': t.art(['  dddd  ', ' d    d ', 'd  dd  d', 'd d  d d', 'd  dd  d', ' d    d ', '  dddd  '], {'d': shade(c, .62)}, 4, 5)
    elif has('pumpkin', 'melon', 'cactus', 'hay', 'bale', 'thatch'):
        if has('water'): plain(t, hexc('3f8a34'))
        else: plain(t, c)
        if has('hay', 'bale', 'thatch'):
            [t.line(int(x), int(y), int(x) + int(t.r.integers(-1, 2)), int(y) + 4, shade(c, float(k))) for x, y, k in zip(t.r.integers(0, 16, 30), t.r.integers(-2, 15, 30), t.r.random(30) * .6 + .7)]
            if face == 'side' and not has('thatch'): t.rect(0, 3, 16, 2, (150, 52, 40)); t.rect(0, 11, 16, 2, (150, 52, 40))
        elif face == 'side': [t.p.__setitem__((slice(None), x), np.clip(t.p[:, x] * (.74 if x % 4 == 0 else 1.1 if x % 4 == 2 else 1), 0, 255)) for x in range(16)]; [t.px(x, y, (240, 236, 210)) for x in (2, 6, 10, 14) for y in (3, 8, 13)] if has('cactus') else None
        else: rings(t, c) if has('cactus') else [t.line(8, 8, 8 + math.cos(a) * 8, 8 + math.sin(a) * 8, shade(c, .78)) for a in np.arange(0, 6.2, .785)] + [t.rect(7, 7, 2, 2, (96, 110, 50))]
        if has('cactus'): frame(t, c, .7)
    elif has('pie', 'cake', 'pizza'): cake(t, hexc('7a4a30') if has('choc') else hexc('d89c50'), hexc('4a2a1e') if has('choc') else hexc('e8b848') if has('pizza') else hexc('dca050'), face, [hexc('d2402c'), hexc('5a9a3c')] if has('pizza') else [hexc('8a5a30')] if has('pie') else [hexc('f0e2c8')])
    elif has('skull') and face == 'front': plain(t, c); [t.rect(x, 5, 4, 4, (60, 90, 92)) or t.rect(x + 1, 6, 2, 2, (120, 220, 210)) for x in (2, 10)]; t.rect(7, 9, 2, 2, shade(c, .5)); [t.rect(x, 12, 1, 3, shade(c, .5)) for x in range(3, 14, 2)]
    elif has('chest', 'cupboard', 'beehive', 'box', 'barrel'):
        planks(t, c); frame(t, c)
        if face == 'front': t.rect(0, 6, 16, 1, shade(c, .4)); t.rect(6, 5, 4, 5, (232, 196, 92)); t.rect(7, 7, 2, 2, (60, 44, 30))
    elif has('enchanting', 'dragon egg', 'waystone', 'runic', 'obsidian', 'end portal frame', 'portal frame'):
        cobble(t, c, 12, .7) if has('obsidian', 'dragon') else bricks(t, c, 8, 8)
        g = {'e': (120, 232, 220), 'd': (190, 90, 230), 'w': (110, 220, 230), 'r': (150, 170, 250)}.get(n[0], (120, 220, 190))
        if not n == 'obsidian' and not has('end stone'): t.art(['  gg  ', ' g  g ', 'g gg g', 'g gg g', ' g  g ', '  gg  '], {'g': g}, 5, 5) if face in ('top', 'all', 'side') else None
    elif has('bookcase'): planks(t, c)
    elif has('seared', 'brick', 'tile') : bricks(t, c, 4, 8, (206, 198, 184) if n in ('bricks', 'brick slab') else None)
    elif has('cobble', 'raw ', 'basalt', 'dripstone', 'mossy', 'netherrack', 'end stone', 'fossil', 'pumice', 'tuff', 'flint', 'sulphur', 'prismarine', 'holystone', 'mazestone', 'dungeon', 'arcane stone', 'slate', 'deepslate', 'deep stone', 'bedrock'):
        cobble(t, c, 9 if has('raw', 'prism', 'maze') else 16, .62 if not has('bedrock') else .4)
        if has('mossy'): [t.px(x, y, shade((92, 134, 62), .8 + t.r.random() * .4)) for x in range(16) for y in range(16) if t.noise(1, 0)[0, 0] and t.r.random() < .28]
        if has('fossil'): t.art([' ww  ', 'w  w ', '  w w', 'w ww ', ' w   '], {'w': (236, 228, 204)}, 5, 5)
        if has('dripstone') and face == 'side': t.p = np.clip(t.p * (1 + .2 * np.sin(np.arange(16) * 1.6))[None, :, None], 0, 255)
    elif has('amethyst', 'peridot', 'lazurite', 'lapis', 'emerald'): crystal(t, sat(c, 1.1, 1.05))
    elif has('block', 'copper', 'silver', 'steel', 'smooth stone', 'quartz', 'marble', 'pillar') and not has('sponge'):
        if has('quartz', 'marble', 'pillar', 'smooth'):
            plain(t, c); frame(t, c, .82)
            if has('pillar') and face == 'side': [t.p.__setitem__((slice(None), x), t.p[:, x] * .82) for x in (3, 6, 9, 12)]
        else: metal(t, gem if gem is not None and has('gold', 'diamond', 'copper block') else c)
    elif has('sponge'): plain(t, c); [t.rect(int(x), int(y), 2, 2, shade(c, .6)) for x, y in t.r.integers(0, 15, (12, 2))]
    elif has('terracotta', 'clay', 'nether brick'): plain(t, c)
    else: stone(t, c)
    return t

# ---- items: outlines of our own, filled by what the thing is made of
A = {
 'pick': ['      oooo      ', '    oolhhhoo    ', '   olhoooohhoo  ', '   oo    owoho  ', '         owWoho ', '        owWo oho', '       owWo  oho', '      owWo   oho', '     owWo    oo ', '    owWo        ', '   owWo         ', '  owWo          ', ' owWo           ', ' oWo            ', '  o             ', '                '],
 'sword': ['            oooo', '           olhho', '          olhhdo', '         olhhdo ', '        olhhdo  ', '       olhhdo   ', '      olhhdo    ', ' oo  olhhdo     ', ' oGoolhhdo      ', '  oGGhhdo       ', '   oGGdo        ', '  owoGGo        ', ' owWo oGo       ', 'oWwo   oo       ', 'oGo             ', ' o              '],
 'hammer': ['     ooooo      ', '    olhhhho     ', '   olhhhhhho    ', '   ohhhhhhhdo   ', '   ohhhhhhddo   ', '    ohhhhdwo    ', '     oddwWo     ', '      owWo      ', '     owWo       ', '    owWo        ', '   owWo         ', '  owWo          ', ' owWo           ', ' oWo            ', '  o             ', '                '],
 'axe': ['      ooo       ', '     olhhoo     ', '    olhhhwo     ', '    ohhhwWoo    ', '    ohhwWhho    ', '    ohwWohdo    ', '     owo odo    ', '    owWo  o     ', '   owWo         ', '  owWo          ', '  oWo           ', ' owWo           ', ' oWo            ', '  o             ', '                ', '                '],
 'stick': ['                ', '            oo  ', '           owWo ', '          owWo  ', '         owWo   ', '        owWo    ', '       owWo     ', '      owWo      ', '     owWo       ', '    owWo        ', '   owWo         ', '  owWo          ', '  oWo           ', '   o            '],
 'ingot': ['                ', '                ', '                ', '                ', '      ooooooo   ', '    oollllllho  ', '   ollllllhhdo  ', '  ooooooohhddo  ', '  ohhhhhoddddo  ', '  ohhhhhodddo   ', '  ohhddhoddo    ', '  oddddddoo     ', '   ooooooo      '],
 'gem': ['                ', '                ', '     ooooo      ', '    ollhhho     ', '   ollhhhhdo    ', '  ollhhhhhddo   ', '  oooooooooo    ', '  olhhhhhddo    ', '   olhhhddo     ', '    olhddo      ', '     olddo      ', '      odo       ', '       o        '],
 'shard': ['                ', '          oo    ', '         olho   ', '        olhho   ', '   o    olhdo   ', '  olo  olhhdo   ', '  olhooolhdo    ', '   olhholhdo    ', '   olhdohhdo    ', '    olhhhdo     ', '    ohhhddo     ', '     oddoo      ', '      oo        '],
 'bottle': ['                ', '      oooo      ', '      owwo      ', '      oggo      ', '      oggo      ', '     og  go     ', '    ogg   go    ', '   oglhhhhhgo   ', '   oglhhhhdgo   ', '   oghhhhhdgo   ', '   oghhhhddgo   ', '    oghhddgo    ', '     oggggo     ', '      oooo      '],
 'bowl': ['                ', '                ', '      s  s      ', '       s  s     ', '      s  s      ', '    oooooooo    ', '  oohlhxhhxhoo  ', ' ohxhhhhlhhhxho ', ' owoohhxhhhoowo ', ' owwwoooooowwWo ', '  owwwwwwwwWWo  ', '   owwwwwwWWo   ', '    oowwWWoo    ', '      oooo      '],
 'round': ['                ', '        oo      ', '       oGo      ', '    oooGoooo    ', '   ohhhGhhhdo   ', '  olhhhhhhhhdo  ', '  ollhhhhhhhdo  ', '  olhhhhhhhhdo  ', '  ohhhhhhhhddo  ', '  ohhhhhhhhddo  ', '   ohhhhhhddo   ', '   ohhhhhdddo   ', '    ooddddoo    ', '      oooo      '],
 'meat': ['                ', '                ', '     ooooo      ', '   oohhhhhoo    ', '  olhhhhhhhho   ', ' olhhxxhhhhhdo  ', ' ohhxwxhhhhhdo  ', ' ohhhxhhhhhhdo  ', ' ohhhhhhhhhddo  ', '  ohhhhhhhddoo  ', '   oohhhdddowwo ', '     ooooooowwo ', '            oo  '],
 'fish': ['                ', '                ', '      oooo      ', '    oohhhhoo  o ', '   olhhhhhhhooho', '  olhhhhhhhhhhdo', '  ohkhhhxhxhhddo', '  ohhhhxhxhhohdo', '   olllhhhhdo oo', '    oollldoo  o ', '      oooo      '],
 'loaf': ['                ', '                ', '          oooo  ', '        oohhhho ', '      oohxhhhdo ', '    oohhhxhhdo  ', '   ohxhhhhhdo   ', '  olhhxhhhdo    ', '  olhhhhddo     ', '  ohhhdddo      ', '   oooooo       '],
 'orb': ['                ', '                ', '     oooooo     ', '   oohhhhhhoo   ', '   ohllhhhhdo   ', '  ohllhhhhhhdo  ', '  ohlhhxxhhhdo  ', '  ohhhxxxxhhdo  ', '  ohhhxxxxhddo  ', '  ohhhhxxhhddo  ', '   ohhhhhhddo   ', '   oohhhdddoo   ', '     oooooo     '],
 'egg': ['                ', '                ', '      oooo      ', '     ohhhho     ', '    olhhxhho    ', '    olhhhhho    ', '   olhxhhhhdo   ', '   ohhhhhxhdo   ', '   ohhhhhhhdo   ', '   ohxhhhhddo   ', '   ohhhhxhddo   ', '    ohhhhddo    ', '     oddddo     ', '      oooo      '],
 'pack': ['                ', '     oooooo     ', '    oh    ho    ', '   oooooooooo   ', '  olhhhhhhhhdo  ', '  ohhhhhhhhhdo  ', '  oooooGGooooo  ', '  ohhhhGGhhhdo  ', '  ohooooooohdo  ', '  ohohhhhhohdo  ', '  ohohhhhdohdo  ', '  ohoooooooddo  ', '  oddddddddddo  ', '   oooooooooo   '],
 'helm': ['                ', '                ', '                ', '    oooooooo    ', '   olhhhhhhdo   ', '  olhhhhhhhhdo  ', '  ohhhhhhhhhdo  ', '  ohhooooooddo  ', '  ohho    oddo  ', '  ohho    oddo  ', '  oooo    oooo  '],
 'chest': ['                ', '  oooo    oooo  ', ' olhhho  ohhhdo ', ' ohhhhhoohhhhdo ', ' ohhhhhhhhhhhdo ', ' ooohhhhhhhhooo ', '   ohlhhhhhdo   ', '   ohhhhhhhdo   ', '   ohhhhhhhdo   ', '   ohhhhhhddo   ', '   ohhhhhhddo   ', '   odddddddo    ', '    ooooooo     '],
 'legs': ['                ', '   oooooooooo   ', '   olhhhhhhdo   ', '   ohhhhhhhdo   ', '   ohhhoohhdo   ', '   ohhdoohhdo   ', '   ohhdoohhdo   ', '   ohhdoohhdo   ', '   ohhdoohhdo   ', '   ohhdoohhdo   ', '   ohddoohddo   ', '   oooo  oooo   '],
 'boots': ['                ', '                ', '                ', '                ', '   oooo  oooo   ', '   ohho  ohho   ', '   ohho  ohho   ', '   ohho  ohho   ', '  olhho  ohhdo  ', ' olhhho  ohhhdo ', ' ohhhdo  ohhddo ', ' oooooo  oooooo '],
 'lump': ['                ', '                ', '      oooo      ', '    oolhhhoo    ', '   olhhhohhho   ', '   ohhhohhhhdo  ', '  olhhhhhhohdo  ', '  ohhohhhohhdo  ', '  ohohhhhhhddo  ', '   ohhhhohhdo   ', '   oohhhdddo    ', '     ooooo      '],
 'cell': ['                ', '   oooooooooo   ', '   oggggggggo   ', '   ogoooooogo   ', '   ogolhhhogo   ', '   ogohhhhogo   ', '   ogohhhdogo   ', '   ogohhddogo   ', '   ogoooooogo   ', '   ogxxggxxgo   ', '   oggggggggo   ', '   oooooooooo   '],
 'boat': ['                ', '                ', '                ', '                ', ' oo          oo ', ' ohoo      oodo ', ' ohhhooooooddo  ', '  ohlhhhhhddo   ', '  ohhhhhhhddo   ', '   ohhhhdddo    ', '    oooooooo    '],
 'bed': ['                ', '                ', '                ', ' oo             ', ' owooooooo      ', ' owllllhhhooooo ', ' owllllhhhhhhdo ', ' owwwwwwwwwwwwo ', ' ooooooooooooWo ', ' oWo        oWo ', ' ooo        ooo '],
 'burger': ['                ', '                ', '     oooooo     ', '   oohhlhhhoo   ', '  ohlhhhhlhhdo  ', '  ohhhhhhhhhdo  ', '  oGGGGGGGGGGo  ', '  orrrrrrrrrro  ', '  oxxxxxxxxxxo  ', '  ohhhhhhhhhdo  ', '   odddddddddo  ', '    oooooooo    '],
}
def item(i, name, c):
    n = name.lower(); c = sat(hexc(c), 1.12, 1.08); t = T(5000 + i); has = lambda *w: any(q in n for q in w); m = next((hexc(v) for k, v in GEM.items() if k in n), None)
    if m is None: m = next((hexc(v) for k, v in {'wooden': 'a87c48', 'stone': '9a9a98', 'manyullyn': '9a4ad0', 'thaumium': '6a5aa8', 'emerald': '3ec86a', 'fluix': '7a4ab8', 'andúril': 'dfeaf4', 'narsil': 'b8c0c8', 'broad': 'c8d0d8', 'cleaver': 'b8bec6', 'lumber': 'b8bec6', 'excav': 'b8bec6', 'dragon': 'a83ac0', 'fire': 'f0702c', 'frost': '7ad0f0', 'nether quartz': 'efe6da'}.items() if k in n), c)
    if 'iron' in n: m = hexc('d4d8dc')
    P = lambda q: {'o': shade(q, .28), 'l': shade(q, 1.55), 'h': q, 'd': shade(q, .68), 'w': hexc('a3743f'), 'W': hexc('74502c'), 'G': hexc('6aa04a'), 'g': hexc('c4d8e0'), 's': hexc('e8e8e8'), 'x': sat(q, 1.2, .6), 'k': np.array([20, 20, 24.]), 'r': hexc('8a4a30')}
    k = ('pick' if has('pickaxe') else 'hammer' if has('hammer') else 'axe' if has('axe', 'excavator') else 'sword' if has('sword', 'cleaver', 'andúril', 'narsil') else 'stick' if has('stick', 'rod', 'wand') else 'ingot' if has('ingot', 'plate', 'alloy') else 'pack' if has('backpack', 'thaumonomicon', 'thaumometer', 'totem') else
         'bottle' if has('bottle', 'potion', 'juice', 'cider', 'cocoa', 'sauce') else 'bowl' if has('soup', 'stew', 'rice', 'pasta', 'noodle', 'salad', 'ratatouille', 'custard', 'dumplings', 'pie', 'dough', 'rolls', 'stuffed') else 'burger' if has('hamburger') else 'loaf' if has('bread', 'toast', 'flint') else
         'fish' if has('fish', 'cod', 'salmon') else 'egg' if n.endswith(' egg') else 'meat' if has('meat', 'steak', 'beef', 'schnitzel', 'ham', 'barbecue', 'bone', 'horn', 'patty') else 'round' if has('apple', 'tomato', 'onion', 'cabbage', 'potato', 'melon', 'berries', 'mushroom') else 'orb' if has('pearl', 'eye') else
         'helm' if has('helmet') else 'chest' if has('chestplate') else 'legs' if has('leggings') else 'boots' if has('boots') else 'cell' if has('cell') else 'boat' if n == 'boat' else 'bed' if n == 'bed' else 'gem' if has('diamond', 'emerald', 'gemstone', 'fluix') else 'shard' if has('shard', 'crystal', 'quartz', 'scale', 'totem') else 'lump')
    p = P(c if k in ('round', 'meat', 'fish', 'bowl', 'egg', 'orb', 'loaf', 'pack', 'boat') and 'golden' not in n else m); 
    if k == 'bed': p.update(l=hexc('f0ece0'), h=hexc('c03a34'), d=hexc('8a2420'), o=hexc('3a2416'))
    if k == 'boat': p = P(hexc('a3743f'))
    if k == 'sword': p['G'] = hexc('8a6a3a') if 'wood' in n or 'stone' in n else hexc('d8a83c')
    if k == 'burger': p = P(hexc('d89a4c')); p['G'] = hexc('6aa84a')
    if n == 'glass bottle': p.update(l=hexc('dcecf2'), h=hexc('c8dee8'), d=hexc('a8c4d0'))
    t.art(A[k], p); return t

# ---- creatures: patches and faces on the skins the game's boxes ask for
def skin(name, w, h, body):
    t = T(sum(map(ord, name)) * 7, w, h); t.fill(body).mul(1 + .0 * t.a); g = t.r.random((h, w)); t.mul(.92 + g * .16); return t
def faces(u, v, w, h, d): return {'top': (u + d, v, w, d), 'under': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
def box(t, u, v, w, h, d, c, only=None):
    for f, (x, y, a, b) in faces(u, v, w, h, d).items():
        if only is None or f in only:
            k = {'top': 1.12, 'under': .74, 'front': 1, 'back': .92, 'left': .96, 'right': .96}[f]
            for j in range(b):
                for i in range(a): t.px(x + i, y + j, shade(c, k * (1.04 - .16 * j / max(1, b)) * (.95 + t.r.random() * .1)))
    return faces(u, v, w, h, d)
def spots(t, r, c, n, s=3):
    x, y, a, b = r
    for _ in range(n):
        q, k = x + int(t.r.integers(0, a)), y + int(t.r.integers(0, b))
        for j in range(s):
            for i in range(s):
                if t.r.random() < .8 and x <= q + i < x + a and y <= k + j < y + b: t.px(q + i, k + j, shade(c, .92 + t.r.random() * .14))
def eyes(t, r, y, gap, white=(250, 248, 240), iris=(40, 34, 40)):
    x, y0, a, b = r; m = x + a // 2
    for s in (-1, 1): q = m + (gap if s > 0 else -gap - 1); t.px(q, y0 + y, iris); t.px(q + s, y0 + y, white)
def creatures():
    out = {}; h = hexc
    t = T(1, 64, 32); f = box(t, 0, 0, 8, 8, 8, h('eda08c')); eyes(t, f['front'], 3, 2); box(t, 16, 16, 4, 3, 1, h('d87c70')); [t.px(x, 18, (110, 44, 44)) for x in (18, 19)]; b = box(t, 28, 8, 10, 16, 8, h('eda08c')); spots(t, b['back'], h('d88474'), 5); spots(t, b['left'], h('d88474'), 3); l = box(t, 0, 16, 4, 6, 4, h('e0937f')); [t.rect(l[k][0], l[k][1] + 5, 4, 1, (96, 62, 54)) for k in ('front', 'left', 'right', 'back')]; out['pig'] = t
    t = T(2, 64, 32); f = box(t, 0, 0, 8, 8, 6, h('a8623a')); x, y, a, b = f['front']; t.rect(x + 3, y, 2, 5, (240, 230, 212)); t.rect(x + 1, y + 5, 6, 3, h('e8c0a8')); t.px(x + 2, y + 6, (90, 50, 44)); t.px(x + 5, y + 6, (90, 50, 44)); eyes(t, f['front'], 3, 2); box(t, 22, 0, 1, 3, 1, h('ece0c4')); b = box(t, 18, 4, 12, 18, 10, h('a8623a')); [spots(t, b[k], h('f0e6d4'), 4, 5) for k in b]; l = box(t, 0, 16, 4, 12, 4, h('9a5834')); [t.rect(l[k][0], l[k][1] + 10, 4, 2, (62, 44, 40)) for k in ('front', 'left', 'right', 'back')]; out['cow'] = t
    t = T(3, 64, 32); f = box(t, 0, 0, 6, 6, 8, h('5a4a44')); eyes(t, f['front'], 2, 1); x, y, a, b = f['front']; t.rect(x + 2, y + 4, 2, 1, (214, 150, 140)); box(t, 28, 8, 8, 16, 6, h('e6dcc8')); box(t, 0, 16, 4, 12, 4, h('5a4a44')); out['sheep'] = t
    t = T(4, 64, 32); [box(t, *q, h('f2ebdb')) for q in ((28, 8, 8, 16, 6), (0, 0, 6, 6, 6))]; m = t.a > 0; i, d, e, P = t.cells(200); t.p[m & (e < 1)] *= .84; t.p[m & (d < 1)] = (255, 252, 244); x, y, a, b = faces(0, 0, 6, 6, 6)['front']; t.a[y + 1:y + b, x + 1:x + a - 1] = 0; out['sheep_fur'] = t
    t = T(5, 64, 32); b = box(t, 0, 9, 6, 8, 6, h('c8713a')); [spots(t, b[k], h('e89a54'), 4, 2) for k in b]; f = box(t, 0, 0, 4, 6, 3, h('d8854a')); x, y, a, c = f['front']; t.px(x, y + 2, (30, 26, 30)); t.px(x + 3, y + 2, (30, 26, 30)); t.rect(x, y, 4, 1, (206, 48, 40)); box(t, 14, 0, 4, 2, 2, h('f0b83c')); box(t, 14, 4, 2, 2, 2, h('d23a30')); box(t, 24, 13, 1, 4, 6, h('8a4a2c')); box(t, 26, 0, 3, 5, 3, h('eeb440')); out['chicken'] = t
    def person(seed, skin_, hair, shirt, trousers, shoes, eye, belt=None, scarf=None, worn=False):
        t = T(seed, 64, 64); f = box(t, 0, 0, 8, 8, 8, h(skin_)); x, y, a, b = f['front']; H = h(hair)
        for k in ('top', 'back', 'left', 'right'): r = f[k]; t.rect(r[0], r[1], r[2], r[3] if k in ('top', 'back') else 4, H); spots(t, (r[0], r[1], r[2], 4 if k in ('left', 'right') else r[3]), shade(H, 1.25), 4, 2)
        t.rect(x, y, 8, 2, H); t.px(x, y + 2, H); t.px(x + 7, y + 2, H); eyes(t, f['front'], 4, 1, iris=eye); t.rect(x + 2, y + 3, 1, 1, shade(H, .8)); t.rect(x + 5, y + 3, 1, 1, shade(H, .8)); t.rect(x + 3, y + 6, 2, 1, shade(h(skin_), .66))
        b2 = box(t, 16, 16, 8, 12, 4, h(shirt)); r = b2['front']; t.rect(r[0] + 3, r[1], 2, 12, shade(h(shirt), .8)); [t.px(r[0] + 4, r[1] + k, (238, 214, 140)) for k in (3, 6, 9)]
        for k in ('front', 'left', 'right', 'back'):
            q = b2[k]
            if belt: t.rect(q[0], q[1] + 9, q[2], 2, h(belt))
            if scarf: t.rect(q[0], q[1], q[2], 2, h(scarf))
        for u, v in ((40, 16), (32, 48)): q = box(t, u, v, 4, 12, 4, h(shirt)); [t.rect(q[k][0], q[k][1] + 8, 4, 4, shade(h(skin_), .98)) for k in ('front', 'left', 'right', 'back')]; t.rect(*q['under'], h(skin_))
        for u, v in ((0, 16), (16, 48)): q = box(t, u, v, 4, 12, 4, h(trousers)); [t.rect(q[k][0], q[k][1] + 9, 4, 3, h(shoes)) for k in ('front', 'left', 'right', 'back')]; t.rect(*q['under'], h(shoes))
        if worn: [spots(t, (q[0], q[1], q[2], q[3]), shade(h(skin_), .7), 3, 2) for q in list(b2.values())[2:]]
        return t
    out['steve'] = person(6, 'dca678', '3c2a20', '8e3a34', '4c5a3c', '3a2c24', (58, 96, 70), belt='d2a24a', scarf='e8d8b0')
    out['zombie'] = person(7, '8aa0a4', '2c3438', '4e4668', '3c3a4a', '26242c', (240, 210, 90), scarf='7a6a8a', worn=True)
    out['herobrine'] = person(8, 'c8c4bc', '1e1c22', '2e3a4a', '2a2a34', '18181c', (240, 250, 255), belt='8a8a96')
    t = T(9, 64, 64); f = box(t, 0, 0, 8, 10, 8, h('d8a07a')); x, y, a, b = f['front']; [t.rect(*(q := f[k])[:3], 3 if k != 'top' else q[3], h('b8433a')) for k in ('top', 'front', 'left', 'right', 'back')]; [t.rect(f[k][0], f[k][1] + 3, 8, 1, (236, 204, 110)) for k in ('front', 'left', 'right', 'back')]; eyes(t, f['front'], 5, 1, iris=(50, 60, 40)); t.rect(x + 1, y + 7, 6, 2, h('6a4a34')); t.rect(x + 3, y + 9, 2, 1, h('b86a5a')); box(t, 24, 0, 2, 4, 2, h('c88c68')); box(t, 16, 20, 8, 12, 6, h('3a6a72')); r = box(t, 0, 38, 8, 18, 6, h('3a6a72')); [t.rect(r[k][0], r[k][1] + 9, r[k][2], 2, h('d2a24a')) or t.rect(r[k][0], r[k][1] + 16, r[k][2], 1, h('e8d8b0')) for k in ('front', 'left', 'right', 'back')]; box(t, 40, 38, 8, 4, 4, h('4a7c84')); box(t, 0, 22, 4, 12, 4, h('5a4634')); out['villager'] = t
    t = T(10, 64, 32); f = box(t, 0, 0, 6, 6, 6, h('3a2e4a')); f = box(t, 32, 4, 8, 8, 8, h('3a2e4a')); x, y, a, b = f['front']; [t.px(x + q, y + k, (120, 240, 190)) for q, k in ((1, 3), (3, 4), (4, 4), (6, 3), (2, 2), (5, 2))]; t.rect(x + 2, y + 7, 1, 1, (230, 226, 210)); t.rect(x + 5, y + 7, 1, 1, (230, 226, 210)); r = box(t, 0, 12, 10, 8, 12, h('44355a')); t.art(['  gg  ', ' g  g ', 'g gg g', ' g  g ', '  gg  '], {'g': (150, 92, 190)}, r['top'][0] + 2, r['top'][1] + 3); q = box(t, 18, 0, 16, 2, 2, h('2c2238')); out['spider'] = t
    t = T(11, 128, 128); S_ = h('9c8f7c'); f = box(t, 0, 0, 8, 10, 8, S_); x, y, a, b = f['front']; t.rect(x + 1, y + 4, 2, 2, (110, 230, 220)); t.rect(x + 5, y + 4, 2, 2, (110, 230, 220)); t.rect(x + 1, y + 3, 6, 1, shade(S_, .5)); box(t, 24, 0, 2, 4, 2, shade(S_, .9)); r = box(t, 0, 40, 18, 12, 11, S_); t.art(['   gg   ', '  g  g  ', ' g gg g ', '  g  g  ', '   gg   '], {'g': (110, 230, 220)}, r['front'][0] + 5, r['front'][1] + 3); [box(t, *q, shade(S_, .94)) for q in ((0, 70, 9, 5, 6), (60, 21, 4, 30, 6), (60, 58, 4, 30, 6), (37, 0, 6, 16, 5), (60, 0, 6, 16, 5))]
    m = t.a > 0; i, d, e, P = t.cells(420); t.p[m & (e < .7)] *= .66; [t.px(x, y, (104, 142, 78)) for x, y in t.r.integers(0, 128, (420, 2)) if m[y, x]]; out['iron_golem'] = t
    return out

def sky():
    out = {}; t = T(21, 256, 256); n = sum(t.noise(k, a) - 1 for k, a in ((5, .5), (11, .35), (23, .2), (47, .1))); q = np.repeat(np.repeat(n[::4, ::4], 4, 0), 4, 1); t.p[:] = 255; t.a[q > .13] = 235; t.a[(q > .06) & (q <= .13)] = 120; out['clouds'] = t
    t = T(22, 32, 32); y, x = np.mgrid[0:32, 0:32] - 15.5; d = np.maximum(np.abs(x), np.abs(y)) * .4 + np.hypot(x, y) * .6; t.a[:] = 255; t.p[d < 9.5] = (255, 214, 110); t.p[d < 7.5] = (255, 240, 180); a = np.arctan2(y, x) * 8 / math.pi; t.p[(d > 11) & (d < 14) & (np.abs(a - np.round(a)) < .22)] = (150, 104, 40); out['sun'] = t
    t = T(23, 128, 64); t.a[:] = 255
    for k in range(8):
        ox, oy = k % 4 * 32, k // 4 * 32; f = math.cos(k * math.pi / 4)
        for j in range(32):
            for i in range(32):
                u, v = (i - 15.5) / 8, (j - 15.5) / 8
                if u * u + v * v < 1:
                    e = math.sqrt(1 - v * v); lit = u > -e * f if k < 4 else u < e * f
                    c = (226, 230, 214) if lit else (26, 30, 44); t.px(ox + i, oy + j, shade(c, .82 if lit and math.sin(i * .9 + 1) * math.cos(j * .7) > .45 else 1))
    out['moon_phases'] = t
    t = T(24, 64, 256); [t.line(int(x), int(y), int(x), int(y) + int(l), (150, 186, 226)) for x, y, l in zip(t.r.integers(0, 64, 260), t.r.integers(0, 250, 260), t.r.integers(4, 11, 260))]; t.a[t.a > 0] = 150; out['rain'] = t
    t = T(25, 64, 256); [t.px(int(x), int(y), (250, 252, 255), 230) or (t.px(int(x) + 1, int(y), (226, 234, 246), 170) if k % 3 else None) for k, (x, y) in enumerate(t.r.integers(0, 256, (420, 2)) % [64, 256])]; out['snow'] = t
    return out
def gui():
    w = T(31, 256, 256); W = hexc('8a5f38'); L = hexc('d9b27a')
    w.rect(0, 0, 182, 22, shade(W, .35)); w.rect(1, 1, 180, 20, W)
    for k in range(9): x = 2 + k * 20; w.rect(x, 2, 18, 18, shade(W, .5), 225); w.rect(x + 1, 3, 17, 17, shade(W, .66), 215); w.px(x, 2, L); w.px(x + 17, 19, L)
    for x in range(1, 181): w.px(x, 1, shade(W, 1.35)); w.px(x, 20, shade(W, .7))
    for i in range(24):
        for k in range(3): c = [shade(L, .4), L, shade(L, 1.5)][k]; [w.px(*q, c) for q in ((i, 22 + k), (i, 45 - k), (k, 22 + i), (23 - k, 22 + i)) if k <= i <= 23 - k]
    for k, c in ((0, '6f6f72'), (1, '9a7448'), (2, 'b98a4c')): y = 46 + k * 20; q = hexc(c); w.rect(0, y, 200, 20, shade(q, .3)); w.rect(1, y + 1, 198, 18, q); w.rect(1, y + 1, 198, 1, shade(q, 1.4)); w.rect(1, y + 17, 198, 2, shade(q, .65))
    n = T(32, 256, 256); H = [' oo   oo ', 'ohho ohho', 'olhhohhdo', 'olhhhhhdo', ' ohhhhdo ', '  ohhdo  ', '   odo   ', '    o    ', '         ']; F = ['      oo ', '  ooooGo ', ' ohhhhoo ', 'olhhhhho ', 'olhhhhdo ', 'ohhhhhdo ', ' ohhhdo  ', '  ooooo  ', '         ']; S2 = ['ooooooooo', 'ohhhGhhdo', 'olhhGhhdo', 'ohGGGGGdo', 'ohhhGhhdo', ' ohhGhdo ', '  ohGdo  ', '   odo   ', '    o    ']; B = ['  oooo   ', ' ohhhho  ', 'ohllhhho ', 'ohlhhhho ', 'ohhhhhho ', 'ohhhhhdo ', ' ohhhdo  ', '  oooo   ', '         ']
    dark = {'o': (18, 14, 16), 'h': (52, 42, 44), 'l': (66, 54, 56), 'd': (40, 32, 34), 'G': (60, 48, 48)}
    def put(m, x, y, c, half=False, right=False): p = {'o': shade(hexc(c), .25), 'h': hexc(c), 'l': shade(hexc(c), 1.6), 'd': shade(hexc(c), .68), 'G': hexc('6aa04a')}; n.art([(r[:5] if not right else '    ' + r[4:]) if half else r for r in m], p, x, y)
    n.art(H, dark, 16, 0); put(H, 52, 0, 'e04038'); put(H, 61, 0, 'e04038', True); put(H, 88, 0, '9ab83a'); put(H, 97, 0, '9ab83a', True)
    n.art(S2, dark, 16, 9); n.art(S2, dark, 25, 9); put(S2, 25, 9, 'c8b48a', True); put(S2, 34, 9, 'c8b48a')
    put(B, 16, 18, '8ad4f0'); put(['   o o   ', ' o     o ', '  o   o  ', 'o   o    ', '  o   o  ', ' o     o '], 25, 18, '8ad4f0')
    n.art(F, dark, 16, 27); put(F, 52, 27, 'e08a34'); put(F, 61, 27, 'e08a34', True, True)
    return {'widgets': w, 'icons': n}

def save(t, name): Image.fromarray(np.dstack([np.clip(t.p, 0, 255), t.a]).astype('uint8'), 'RGBA').save(os.path.join(here, name), optimize=True)
def main():
    sheets = {n: Image.new('RGBA', (256, 256)) for n in ('terrain', 'terrain2', 'terrain3')}
    for k, v in D['tiles'].items():
        k = int(k); t = tile(k, *v); im = Image.fromarray(np.dstack([np.clip(t.p, 0, 255), t.a]).astype('uint8'), 'RGBA'); sheets[('terrain', 'terrain2', 'terrain3')[k // 256]].paste(im, (k % 16 * 16, k % 256 // 16 * 16))
    for n, im in sheets.items(): im.save(os.path.join(here, n + '.png'), optimize=True)
    whole = Image.new('RGBA', (256, 768)); [whole.paste(sheets[n], (0, y)) for n, y in (('terrain', 0), ('terrain2', 256), ('terrain3', 512))]; whole.save(os.path.join(here, 'terrain_modern.png'), optimize=True)
    I = Image.new('RGBA', (144, 352))
    for k, (n, c) in D['items'].items(): k = int(k); t = item(k, n, c); I.paste(Image.fromarray(np.dstack([np.clip(t.p, 0, 255), t.a]).astype('uint8'), 'RGBA'), (k % 9 * 16, k // 9 * 16))
    I.save(os.path.join(here, 'items.png'), optimize=True)
    for d, f in (('mobs', creatures), ('env', sky), ('gui', gui)):
        os.makedirs(os.path.join(here, d), exist_ok=True)
        for n, t in f().items(): save(t, f'{d}/{n}.png')
if __name__ == '__main__': main()
