#!/usr/bin/env python3
"""Draws every picture of Block & Parcel: small models of blocks, 16 to a plot, looked at from the corner with the sun on the left.
   python3 -I bake.py   writes ../city.png (day), ../night.png (the same with the lamps on) and ../atlas.js (where each picture lies). Needs numpy and Pillow."""
import os, sys, math, json
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..')
def rgb(h): h = h.lstrip('#'); return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
def mix(a, b, t): a, b = rgb(a) if isinstance(a, str) else a, rgb(b) if isinstance(b, str) else b; return tuple(a[i]*(1-t)+b[i]*t for i in range(3))
WARM = [(255, 214, 128), (255, 196, 104), (255, 232, 176), (214, 232, 255)]

class V:
    """A model: n plots wide, h high. x runs down to the right, y down to the left, z up."""
    def __init__(s, n=1, h=70, seed=1, ground=None):
        s.n = n; s.w = 16*n; s.h = h; s.R = np.random.default_rng(seed)
        s.c = np.zeros((s.w, s.w, h, 3), np.float32); s.o = np.zeros((s.w, s.w, h), bool); s.e = np.zeros((s.w, s.w, h, 3), np.float32)
        if ground: s.lay(ground)
    def lay(s, col, x0=0, y0=0, x1=None, y1=None, j=.05): s.box(x0, y0, 0, x1 or s.w, y1 or s.w, 1, col, j)
    def box(s, x0, y0, z0, x1, y1, z1, col, j=.03):
        x0, y0, z0 = max(0, int(x0)), max(0, int(y0)), max(0, int(z0)); x1, y1, z1 = min(s.w, int(x1)), min(s.w, int(y1)), min(s.h, int(z1))
        if x1 <= x0 or y1 <= y0 or z1 <= z0: return
        col = np.array(rgb(col) if isinstance(col, str) else col, np.float32); sh = (x1-x0, y1-y0, z1-z0)
        s.o[x0:x1, y0:y1, z0:z1] = True; s.c[x0:x1, y0:y1, z0:z1] = col*(1+(s.R.random(sh)[..., None]-.5)*2*j); s.e[x0:x1, y0:y1, z0:z1] = 0
    def put(s, x, y, z, col, e=None):
        x, y, z = int(x), int(y), int(z)
        if 0 <= x < s.w and 0 <= y < s.w and 0 <= z < s.h: s.o[x, y, z] = True; s.c[x, y, z] = rgb(col) if isinstance(col, str) else col; s.e[x, y, z] = e if e is not None else 0
    def cut(s, x0, y0, z0, x1, y1, z1): s.o[x0:x1, y0:y1, z0:z1] = False
    def rows(s, x0, y0, z0, x1, y1, z1, col, every=2, axis='z'):
        """Darker courses: planks, bricks, sheet iron."""
        c = np.array(rgb(col), np.float32)
        for z in range(z0, z1):
            for x in range(x0, x1):
                for y in range(y0, y1):
                    if s.o[x, y, z] and ((z if axis == 'z' else x+y) % every == 0): s.c[x, y, z] = s.c[x, y, z]*.5+c*.5
    def win(s, face, a0, a1, z0, z1, at, glass='#5b7f98', w=1, h=2, gap=3, floor=5, lit=.45, frame=None, off=1):
        """Windows along a wall: face 'l' is the one on the left (y = at-1), 'r' on the right (x = at-1)."""
        for z in range(z0, z1-h+1, floor):
            for a in range(a0+off, a1-w+1, gap):
                on = s.R.random() < lit; em = np.array(WARM[s.R.integers(0, 4)], np.float32) if on else None; g = mix(glass, '#dcefff', s.R.random()*.28)
                for q in range(w):
                    for k in range(h):
                        p = (a+q, at-1) if face == 'l' else (at-1, a+q); s.put(p[0], p[1], z+k, mix(g, '#ffffff', .18 if k == h-1 else 0), em)
                if frame:
                    for q in range(w): p = (a+q, at-1) if face == 'l' else (at-1, a+q); s.put(p[0], p[1], z-1, frame)
    def gable(s, x0, y0, x1, y1, z, col, axis='x', wall=None, over=1, step=1):
        """A roof with two slopes; the ridge runs along axis."""
        a0, a1 = (y0, y1) if axis == 'x' else (x0, x1); n = (a1-a0+1)//2+over
        for i in range(n):
            lo, hi, zz = a0-over+i, a1+over-i, z+i*step
            if hi <= lo: break
            for k in range(step):
                if axis == 'x': s.box(x0-over, lo, zz+k, x1+over, hi, zz+k+1, col, .07)
                else: s.box(lo, y0-over, zz+k, hi, y1+over, zz+k+1, col, .07)
                if wall and hi-lo > 3:
                    if axis == 'x': s.box(x1-1, lo+1, zz+k, x1, hi-1, zz+k+1, wall); s.cut(x1, lo+2, zz+k, min(s.w, x1+over), hi-2, zz+k+1)
                    else: s.box(lo+1, y1-1, zz+k, hi-1, y1, zz+k+1, wall); s.cut(lo+2, y1, zz+k, hi-2, min(s.w, y1+over), zz+k+1)
    def hip(s, x0, y0, x1, y1, z, col, over=1):
        i = 0
        while x1+over-i > x0-over+i and y1+over-i > y0-over+i: s.box(x0-over+i, y0-over+i, z+i, x1+over-i, y1+over-i, z+i+1, col, .07); i += 1
    def cyl(s, cx, cy, r, z0, z1, col, j=.03, r2=None):
        for z in range(z0, z1):
            q = r if r2 is None else r+(r2-r)*(z-z0)/max(1, z1-z0-1)
            for x in range(int(cx-r-1), int(cx+r+2)):
                for y in range(int(cy-r-1), int(cy+r+2)):
                    if (x+.5-cx)**2+(y+.5-cy)**2 <= q*q: s.put(x, y, z, tuple(np.array(rgb(col) if isinstance(col, str) else col)*(1+(s.R.random()-.5)*2*j)))
    def ball(s, cx, cy, cz, r, col, j=.14, sz=1.):
        c = np.array(rgb(col), np.float32)
        for x in range(int(cx-r-1), int(cx+r+2)):
            for y in range(int(cy-r-1), int(cy+r+2)):
                for z in range(int(cz-r*sz-1), int(cz+r*sz+2)):
                    d = ((x+.5-cx)/r)**2+((y+.5-cy)/r)**2+((z+.5-cz)/(r*sz))**2
                    if d <= 1-(s.R.random()*.22): s.put(x, y, z, tuple(c*(1+(s.R.random()-.5)*2*j+(z-cz)/r*.1)))
    def tree(s, x, y, k='round', z=1, g=1.):
        if k == 'round': s.box(x, y, z, x+1, y+1, z+3, '#6b4a30'); s.ball(x+.5, y+.5, z+5*g, 2.7*g, ['#4f8a3c', '#5d9a41', '#478046'][s.R.integers(0, 3)])
        elif k == 'pine':
            s.box(x, y, z, x+1, y+1, z+2, '#5c412c')
            for i in range(int(9*g)): r = (1-i/(9*g))*2.7*(1 if i % 3 else 1.15)+.3; s.cyl(x+.5, y+.5, r, z+2+i, z+3+i, '#2f6a48' if i % 3 else '#28593f', .1)
        elif k == 'poplar': s.box(x, y, z, x+1, y+1, z+2, '#6b5236'); s.ball(x+.5, y+.5, z+8, 1.7, '#6f9f45', .15, 3.6)
        elif k == 'pink': s.box(x, y, z, x+1, y+1, z+3, '#5d4036'); s.ball(x+.5, y+.5, z+5, 2.5, '#e79ab2', .1)
        elif k == 'olive': s.box(x, y, z, x+1, y+1, z+2, '#6d5a46'); s.ball(x+.5, y+.5, z+3.6, 2.1, '#8a9c6a', .12, .8)
        elif k == 'bush': s.ball(x+.5, y+.5, z+.4, 1.5, '#4b8440', .14)
    def draw(s, glow=True, flat=False):
        """The picture by day and by night."""
        W, H = 2*s.w, s.w+s.h; X, Y, Z = np.nonzero(s.o)
        pad = lambda a, b, c: np.where((a < s.w) & (b < s.w) & (c < s.h), s.o[np.minimum(a, s.w-1), np.minimum(b, s.w-1), np.minimum(c, s.h-1)], False)
        t, l, r = ~pad(X, Y, Z+1), ~pad(X, Y+1, Z), ~pad(X+1, Y, Z); k = t | l | r; X, Y, Z, t, l, r = (q[k] for q in (X, Y, Z, t, l, r))
        o = np.argsort(X+Y+Z, kind='stable'); X, Y, Z, t, l, r = (q[o] for q in (X, Y, Z, t, l, r))
        def sun(x, y, z):
            """Is the sun hidden here?"""
            hid = np.zeros(len(x), bool); fx, fy, fz = x+.5, y+.5, z+.5
            for i in range(1, 46):
                a, b, c = np.floor(fx-.42*i).astype(int), np.floor(fy+.34*i).astype(int), np.floor(fz+.72*i).astype(int); ok = (a >= 0) & (a < s.w) & (b >= 0) & (b < s.w) & (c < s.h)
                hid |= np.where(ok, s.o[np.clip(a, 0, s.w-1), np.clip(b, 0, s.w-1), np.clip(c, 0, s.h-1)], False)
            return hid
        st, sl = sun(X, Y, Z+.6), sun(X, Y+.6, Z); C = s.c[X, Y, Z]; E = s.e[X, Y, Z]
        # a corner that is shut in is darker
        nb = lambda dx, dy, dz: pad(np.maximum(X+dx, 0), np.maximum(Y+dy, 0), np.maximum(Z+dz, 0)) & (X+dx >= 0) & (Y+dy >= 0)
        aot = 1-.07*(nb(-1, 0, 1)*1.+nb(0, -1, 1)+nb(1, 0, 1)*.6+nb(0, 1, 1)*.6); aol = 1-.11*(nb(0, 1, -1)*1.)-.05*(nb(1, 1, 0)*1.); aor = 1-.11*(nb(1, 0, -1)*1.)-.05*(nb(1, 1, 0)*1.)
        cool, warm = np.array([.66, .72, .90]), np.array([1.04, 1.02, .97])
        T = C*np.where(st[:, None], cool, warm*1.02)*aot[:, None]; L = C*np.where(sl[:, None], cool*.92, warm*.93)*aol[:, None]; Rr = C*np.array([.62, .65, .78])*aor[:, None]
        day = np.zeros((H, W, 4), np.float32); em = np.zeros((H, W, 3), np.float32); u = X-Y+s.w-1; v = (X+Y)//2-Z+s.h-1
        lay = []
        seq = [(t, u, v, T), (t, u+1, v, T), (l & (Z > 0), u, v+1, L), (r & (Z > 0), u+1, v+1, Rr)]
        # one after another from the back to the front
        idx = np.concatenate([np.nonzero(m)[0] for m, *_ in seq]); px = np.concatenate([a[m] for m, a, _, _ in seq]); py = np.concatenate([b[m] for m, _, b, _ in seq]); co = np.concatenate([c[m] for m, _, _, c in seq])
        # sides are drawn by their own block only where nothing stands before them
        q = np.argsort(idx, kind='stable'); idx, px, py, co = idx[q], px[q], py[q], co[q]
        flat_ = py*W+px; last = np.full(H*W, -1); last[flat_] = np.arange(len(flat_)); hit = last >= 0; w_ = last[hit]
        day.reshape(-1, 4)[hit, :3] = co[w_]; day.reshape(-1, 4)[hit, 3] = 255; em.reshape(-1, 3)[hit] = E[idx[w_]]
        night = day.copy(); lum = day[..., :3].mean(-1, keepdims=True); night[..., :3] = (day[..., :3]*.72+lum*.28)*np.array([.42, .47, .70])+np.array([6, 9, 22])*(day[..., 3:] > 0)
        on = em.sum(-1) > 0
        if glow:
            g = np.zeros_like(em)
            for dx, dy, f in ((1, 0, .2), (-1, 0, .2), (0, 1, .22), (0, -1, .12), (2, 0, .08), (-2, 0, .08), (0, 2, .12), (1, 1, .12), (-1, 1, .12)): g += np.roll(np.roll(em, dy, 0), dx, 1)*f
            night[..., :3] += g*.55*(night[..., 3:] > 0)
        night[on, :3] = em[on]
        clip = lambda a: np.clip(a+.5, 0, 255).astype(np.uint8)
        day, night = clip(day), clip(night); top = int(np.nonzero(day[..., 3].any(1))[0][0])
        return day[top:], night[top:]

def tile(f):
    """A flat plot from a colour for each of its 16 by 16 squares."""
    v = V(1, 1); v.o[:, :, 0] = True
    for x in range(16):
        for y in range(16): v.c[x, y, 0] = f(x, y)
    return v
S = {}
def add(name, v, **k): S[name] = (v.n, *v.draw(**k))
exec(open(os.path.join(HERE, 'models.py'), encoding='utf-8').read())

# pack: tallest first, on shelves
W = 1024; x = y = rh = 0; at = {}; order = sorted(S, key=lambda k: -S[k][1].shape[0])
for k in order:
    n, d, _ = S[k]; h, w = d.shape[:2]
    if x+w > W: x = 0; y += rh+1; rh = 0
    at[k] = [x, y, w, h, n]; x += w+1; rh = max(rh, h)
H = y+rh; A = np.zeros((H, W, 4), np.uint8); B = A.copy()
for k in order: x, y, w, h, n = at[k]; A[y:y+h, x:x+w] = S[k][1]; B[y:y+h, x:x+w] = S[k][2]
def keep(a, f):
    im = Image.fromarray(a); q = im.quantize(255, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE) if '--small' in sys.argv else im; q.save(os.path.join(OUT, f), optimize=True); print(f, im.size, os.path.getsize(os.path.join(OUT, f)))
keep(A, 'city.png'); keep(B, 'night.png')
open(os.path.join(OUT, 'atlas.js'), 'w').write('/* made by _build/bake.py: x, y, width, height, plots across */\nconst AT='+json.dumps(at, separators=(',', ':'))+';\n'); print(len(at), 'pictures')
