#!/usr/bin/env python3
"""Makes heads.bin, the heads and hands of the street game's people, from the MakeHuman base mesh and its targets (CC0; taken from the "anny" package on PyPI, folder anny/data/mpfb2).

    pip download --no-deps anny && unzip anny-*.whl -d anny && python3 scripts/people.py anny/anny/data/mpfb2 extras/src/streetart/heads.bin

The file: "PH1", then numbers little-endian. Head: vertices n, shapes s, three lists of triangles from fine to coarse, the lashes; positions of the man as shorts (1/20000 m), the woman's difference as
shorts, every other shape as a float scale and signed bytes; four bytes a vertex: lip, dark of the hollows, lid, ear. The last five vertices are the eyes' middles, the lobes of the ears and the chin.
Hand: vertices, two lists of triangles, positions, the dark of the hollows and the nails.
"""
import sys, gzip, struct, heapq, numpy as np
from PIL import Image
D, OUT = sys.argv[1] + '/', sys.argv[2]
V = []; G = {}; UV = []; FU = {}; g = ''
for l in open(D + '3dobjs/base.obj'):
    p = l.split()
    if not p: continue
    if p[0] == 'v': V.append([float(x) for x in p[1:4]])
    elif p[0] == 'vt': UV.append([float(x) for x in p[1:3]])
    elif p[0] == 'g': g = p[1]
    elif p[0] == 'f': G.setdefault(g, []).append([int(x.split('/')[0]) - 1 for x in p[1:]]); FU.setdefault(g, []).append([int(x.split('/')[1]) - 1 for x in p[1:]])
V = np.array(V); UV = np.array(UV)
def tg(n):
    d = np.zeros_like(V)
    for l in gzip.open(D + 'targets/' + n + '.target.gz', 'rt'):
        p = l.split()
        if len(p) == 4 and p[0][0] != '#': d[int(p[0])] = [float(x) for x in p[1:]]
    return d
def lr(n): a, b = n.split('/'); return tg(f'{a}/l-{b}') + tg(f'{a}/r-{b}')
def body(s, age='young', race='caucasian'): return V + tg(f'macrodetails/universal-{s}-{age}-averagemuscle-averageweight') + tg(f'macrodetails/{race}-{s}-{age}')
ids = lambda n: np.unique([i for f in G[n] for i in f])
def J(B, n): return B[ids('joint-' + n)].mean(0)
def st(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def place(B, eye, s):
    """Into the street's axes (x across, y forward, z up) before its people are shaped: the eyes at 1.644, the neck on the neck that is there."""
    g = .965 if s == 'female' else 1.; P = np.empty_like(B); P[:, 0] = -B[:, 0] * .1 / g; P[:, 1] = B[:, 2] * .1 / g - (.050 if s == 'female' else .056); P[:, 2] = 1.644 + (B[:, 1] - eye[1]) * .1 / (.915 * g)
    f = .86 if s == 'female' else 1.; w = 1 - st(1.478, 1.535, P[:, 2]); a = np.arctan2(P[:, 1] + .012, P[:, 0]); r = np.stack([np.cos(a) * .0478 * f, np.sin(a) * .0515 * f - .002], 1); P[:, :2] += (r - P[:, :2]) * w[:, None]; return P
M = body('male'); W = body('female'); em, ew = J(M, 'l-eye'), J(W, 'l-eye'); PM, PW = place(M, em, 'male'), place(W, ew, 'female'); ref = (PM + PW) / 2
mask = {k: np.asarray(Image.open(D + f'textures/mpfb_{k}.jpg').convert('L'), float) / 255 for k in ('lips', 'inside-mouth', 'ears', 'fingernails')}
val = {k: np.zeros(len(V)) for k in mask}
for f, u in zip(G['body'], FU['body']):
    for i, j in zip(f, u):
        x = int(np.clip(UV[j][0], 0, .9999) * 2048); y = int(np.clip(1 - UV[j][1], 0, .9999) * 2048)
        for k in mask: val[k][i] = max(val[k][i], mask[k][y, x])
def tris(sel): return [t for f in sel for t in ((f[0], f[1], f[2]), (f[0], f[2], f[3])) if len(set(t)) == 3]
def simplify(P, T, goals, weight):
    """Edges fall in on one of their own ends, the least missed first, so that every shape goes on fitting; one list of triangles for each goal."""
    T = [list(t) for t in T]; Q = np.zeros((len(P), 4, 4)); VT = {}; edge = {}
    for n, t in enumerate(T):
        a, b, c = P[t[0]], P[t[1]], P[t[2]]; m = np.cross(b - a, c - a); l = np.linalg.norm(m)
        for i in t: VT.setdefault(i, set()).add(n)
        for i in range(3): edge[tuple(sorted((t[i], t[(i + 1) % 3])))] = edge.get(tuple(sorted((t[i], t[(i + 1) % 3]))), 0) + 1
        if l < 1e-12: continue
        m = m / l; q = np.append(m, -m @ a); q = np.outer(q, q) * l
        for i in t: Q[i] += q
    rim = set()
    for (i, j), c in edge.items():
        if c == 1: rim |= {i, j}
    alive = [True] * len(T); left = len(T); out = []; heap = []; stamp = {}
    def cost(a, b): v = np.append(P[b], 1); q = Q[a] + Q[b]; d = P[a] - P[b]; return (v @ q @ v + 1e-9 * (d @ d)) * max(weight[a], weight[b]) + (d @ d) * 2e-9 * weight[a]
    def push(a):
        for n in VT[a]:
            for b in T[n]:
                if b != a: 
                    if a not in rim or (b in rim and edge.get(tuple(sorted((a, b)))) == 1): heapq.heappush(heap, (cost(a, b), a, b, stamp.get(a, 0), stamp.get(b, 0)))
    for a in list(VT): push(a)
    for goal in goals:
        while left > goal and heap:
            c, a, b, sa, sb = heapq.heappop(heap)
            if a not in VT or b not in VT or stamp.get(a, 0) != sa or stamp.get(b, 0) != sb: continue
            na = {x for n in VT[a] for x in T[n]} - {a}; nb = {x for n in VT[b] for x in T[n]} - {b}; both = [n for n in VT[a] if b in T[n]]
            if len(na & nb) != len(both): continue
            bad = False
            for n in VT[a]:
                if b in T[n]: continue
                o = [P[x] for x in T[n]]; k = [P[b] if x == a else P[x] for x in T[n]]; m0 = np.cross(o[1] - o[0], o[2] - o[0]); m1 = np.cross(k[1] - k[0], k[2] - k[0])
                if m0 @ m1 < .25 * np.linalg.norm(m0) * np.linalg.norm(m1): bad = True; break
            if bad: continue
            for n in both:
                alive[n] = False; left -= 1
                for x in T[n]: VT[x].discard(n)
            for n in list(VT[a]):
                T[n] = [b if x == a else x for x in T[n]]; VT[b].add(n)
            if a in rim:
                for x in na & rim: 
                    if edge.get(tuple(sorted((a, x)))) == 1: edge[tuple(sorted((b, x)))] = 1
            del VT[a]; Q[b] += Q[a]
            for x in (na | {b}):
                if x in VT: stamp[x] = stamp.get(x, 0) + 1
            for x in (na | {b}):
                if x in VT: push(x)
        out.append([tuple(t) for n, t in enumerate(T) if alive[n]])
    return out
def hollow(P, T, pts, N, far=.09, rays=96):
    """How much of the light from all round is kept from each point."""
    A = P[T[:, 0]]; E1 = P[T[:, 1]] - A; E2 = P[T[:, 2]] - A; k = np.arange(rays) + .5; ph = np.arccos(1 - 2 * k / rays); th = np.pi * (1 + 5 ** .5) * k; R = np.stack([np.cos(th) * np.sin(ph), np.sin(th) * np.sin(ph), np.cos(ph)], 1); o = np.zeros(len(pts))
    for i, (p, n) in enumerate(zip(pts, N)):
        c = R @ n; r = R[c > .05]; w = c[c > .05]; q = p + n * .0006; h = np.cross(r[:, None], E2[None]); a = (h * E1[None]).sum(2); a = np.where(abs(a) < 1e-12, 1e-12, a); s = q - A; u = (h * s[None]).sum(2) / a; qq = np.cross(s, E1); v = (r[:, None] * qq[None]).sum(2) / a; t = (E2 * qq).sum(1)[None] / a
        hit = (u >= 0) & (v >= 0) & (u + v <= 1) & (t > 1e-5) & (t < far); near = np.where(hit, 1 - t / far, 0).max(1); o[i] = (near * w).sum() / w.sum()
    return o
def normals(P, T): N = np.zeros_like(P); m = np.cross(P[T[:, 1]] - P[T[:, 0]], P[T[:, 2]] - P[T[:, 0]]); [np.add.at(N, T[:, i], m) for i in range(3)]; return N / np.maximum(np.linalg.norm(N, axis=1), 1e-12)[:, None]
# ---- the head
z = ref[:, 2]; sel = [f for f in G['body'] if min(z[i] for i in f) > 1.4635 and max(abs(ref[i][0]) for i in f) < .13 and np.mean([val['inside-mouth'][i] for i in f]) < .6]
T = tris(sel); eye = np.array([J(ref, 'l-eye'), J(ref, 'r-eye')]); mouth = ref[val['lips'] > .5].mean(0)
near = np.minimum(np.linalg.norm(ref - (eye[0] + [0, .012, 0]), axis=1), np.linalg.norm(ref - (eye[1] + [0, .012, 0]), axis=1)); wt = np.ones(len(V)) + 9 * np.exp(-(near / .022) ** 2) + 9 * np.exp(-(np.linalg.norm(ref - mouth, axis=1) / .026) ** 2) + 5 * np.exp(-(np.linalg.norm(ref - (mouth + [0, .012, .030]), axis=1) / .020) ** 2); wt[ref[:, 1] < -.01] *= .35
L = simplify(ref, T, (4600, 1500, 460), wt); used = np.unique(np.array(L[0]).ravel()); print('head', len(T), [len(x) for x in L], len(used))
lash = []
for e in ('l', 'r'):
    for r in ('1', '2'):
        for f in G[f'helper-{e}-eyelashes-{r}']: c = eye[0 if e == 'l' else 1] + np.array([0, 0, 0]); d = sorted(f, key=lambda i: np.linalg.norm(ref[i] - c)); a, b = d[0], d[1]; far = d[2:]; c0 = min(far, key=lambda i: np.linalg.norm(ref[i] - ref[a])); d0 = [i for i in far if i != c0][0]; lash.append((a, b, d0, c0))
lv = np.unique(np.array(lash).ravel()); print('lash', len(lash), len(lv))
allv = np.concatenate([used, lv]); back = {v: i for i, v in enumerate(allv)}
bi = ids('body'); lob = [bi[np.argmax(np.where((ref[bi, 2] < 1.618) & (ref[bi, 2] > 1.603) & (ref[bi, 1] < .03), ref[bi, 0] * k, -9))] for k in (-1, 1)]; chin = bi[np.argmax(np.where(abs(ref[bi, 0]) < .004, ref[bi, 1] - 3 * abs(ref[bi, 2] - 1.522), -9))]; print('lobe', ref[lob], 'chin', ref[chin])
def pick(P): return np.concatenate([P[allv], [J(P, 'l-eye'), J(P, 'r-eye')], P[lob], [P[chin]]])
BM = pick(PM); dW = pick(PW) - BM
def morph(f):
    """A target's difference in the street's axes, half as it does to the man and half to the woman, the eyes' height kept."""
    o = 0
    for B, e, s in ((M, em, 'male'), (W, ew, 'female')): X = B + f; o = o + (pick(place(X, J(X, 'l-eye'), s)) - pick(place(B, e, s))) / 2
    return o
def race(s, r, a='young'): X = body(s, a, r); return pick(place(X, J(X, 'l-eye'), s)) - pick(PM if s == 'male' else PW)
SH = [('old m', race('male', 'caucasian', 'old')), ('old f', race('female', 'caucasian', 'old')), ('african m', race('male', 'african')), ('african f', race('female', 'african')), ('asian m', race('male', 'asian')), ('asian f', race('female', 'asian')), ('child', race('male', 'caucasian', 'child'))]
for n, f in (('nose wide', tg('nose/nose-scale-horiz-incr')), ('nose narrow', tg('nose/nose-scale-horiz-decr')), ('nose long', tg('nose/nose-scale-vert-incr')), ('nose short', tg('nose/nose-scale-vert-decr') + tg('nose/nose-point-up') * .5), ('nose hump', tg('nose/nose-hump-incr')), ('nose curve', tg('nose/nose-curve-concave')),
             ('jaw square', tg('head/head-square')), ('face oval', tg('head/head-oval')), ('face round', tg('head/head-round')), ('face long', tg('head/head-rectangular')), ('chin out', tg('chin/chin-prominent-incr') + tg('chin/chin-width-incr') * .5), ('chin fine', tg('chin/chin-triangle')), ('jaw drop', tg('chin/chin-height-decr')),
             ('lips full', tg('mouth/mouth-lowerlip-volume-incr') + tg('mouth/mouth-upperlip-volume-incr') + tg('mouth/mouth-upperlip-height-incr') * .5), ('lips thin', tg('mouth/mouth-lowerlip-height-decr') + tg('mouth/mouth-upperlip-height-decr')), ('mouth wide', tg('mouth/mouth-scale-horiz-incr')), ('smile', tg('mouth/mouth-angles-up')),
             ('eyes large', lr('eyes/eye-scale-incr')), ('eyes up', lr('eyes/eye-corner2-up')), ('brow', tg('eyebrows/eyebrows-trans-forward') + tg('forehead/forehead-trans-backward') * .4), ('cheekbones', lr('cheek/cheek-bones-incr') + lr('cheek/cheek-volume-decr') * .6), ('cheeks full', lr('cheek/cheek-volume-incr') + tg('head/head-fat-incr') * .5), ('ears out', lr('ears/ear-wing-incr'))): SH.append((n, morph(f)))
TT = np.array(T); NN = normals(ref, TT); dark = hollow(ref, TT, ref[used], NN[used]); inner = [i for q in lash for i in q[:2]]; ld = np.array([np.linalg.norm(ref[inner] - p, axis=1).min() for p in ref[used]]); lid = np.exp(-(ld / .0016) ** 2)
at = np.zeros((len(BM), 4)); at[:len(used), 0] = val['lips'][used]; at[:len(used), 1] = dark; at[:len(used), 2] = lid; at[:len(used), 3] = val['ears'][used]
# ---- the hand: hanging, its palm to the thigh; the wrist at 0
def turn(p, c, ax, a):
    """Points [p] turned round [c] about [ax] by [a] each."""
    v = p - c; k = np.cos(a)[:, None]; n = np.sin(a)[:, None]; return c + v * k + np.cross(np.broadcast_to(ax, v.shape), v) * n + ax * (v @ ax)[:, None] * (1 - k)
def hand(B):
    w = J(B, 'l-hand'); el = J(B, 'l-elbow'); mid = J(B, 'l-finger-3-1'); d = (w - el) / np.linalg.norm(w - el); d2 = (mid - w) / np.linalg.norm(mid - w); d = d * .35 + d2 * .65; d /= np.linalg.norm(d); k = [J(B, f'l-finger-{i}-1') for i in (2, 5)]; across = k[0] - k[1]; across -= d * (across @ d); across /= np.linalg.norm(across); out = np.cross(across, d); R = np.stack([out, across, -d]); f = lambda q: (q - w) @ R.T * .1; P = f(B)
    # at rest: the fingers a little bent, the more the smaller, the thumb beside them
    ch = {i: [f(J(B, f'l-finger-{i}-{n}')) for n in (1, 2, 3, 4)] for i in range(1, 6)}; best = np.full(len(P), 9.); who = np.zeros(len(P), int); along = np.zeros(len(P))
    for i, c in ch.items():
        pts = [c[0] + (c[0] - c[1]) * .9] + c
        for n in range(4):
            u = pts[n + 1] - pts[n]; t = ((P - pts[n]) @ u) / (u @ u); tt = np.clip(t, 0, 1 if n < 3 else 9); q = np.linalg.norm(P - pts[n] - np.clip(t, 0, 1)[:, None] * u, axis=1); m = q < best; best[m] = q[m]; who[m] = i; along[m] = n - 1 + tt[m]
    for i, c in ch.items():
        m = who == i; p = P[m]; s0 = along[m]
        if i == 1:
            v = c[3] - c[0]; v /= np.linalg.norm(v); goal = np.array([-.30, .30, -.90]); goal /= np.linalg.norm(goal); ax = np.cross(v, goal); an = np.arcsin(np.clip(np.linalg.norm(ax), 0, 1)); ax /= np.linalg.norm(ax); p = turn(p, c[0], ax, an * .85 * st(-.9, .35, s0))
        else:
            ax = np.array([0, 1., 0]); lean = (3.4 - i) * .035
            for n, a in ((2, .30 + .03 * i), (1, .30 + .05 * i), (0, .16 + .05 * i)): p = turn(p, c[n], ax, a * st(n - .30, n + .30, s0))
            p = turn(p, c[0], np.array([1., 0, 0]), lean * st(-.3, .3, s0))
        P[m] = p
    return P
H = (hand(M) + hand(W) * 1.0) / 2
wr = J(M, 'l-hand'); el = J(M, 'l-elbow'); d = (wr - el) / np.linalg.norm(wr - el); s2 = [f for f in G['body'] if min(((M[i] - wr) @ d) for i in f) > -.42 and min(M[i][0] for i in f) > 3.6]; HT = [(a, c, b) for a, b, c in tris(s2)]
HL = simplify(H, HT, (1300, 420), np.ones(len(V))); hu = np.unique(np.array(HL[0]).ravel()); hb = {v: i for i, v in enumerate(hu)}; HN = normals(H, np.array(HT)); hd = hollow(H, np.array(HT), H[hu], HN[hu], .03); print('hand', len(HT), [len(x) for x in HL], len(hu), H[hu].min(0), H[hu].max(0))
o = bytearray(b'PH1'); o += struct.pack('<HB', len(BM), len(SH))
for t in L: o += struct.pack('<H', len(t)) + np.array([[back[i] for i in x] for x in t], '<u2').tobytes()
o += struct.pack('<H', len(lash)) + np.array([[back[i] for i in x] for x in lash], '<u2').tobytes()
org = np.array([0, 0, 1.6]); o += np.round((BM - org) * 20000).astype('<i2').tobytes(); o += np.round(dW * 20000).astype('<i2').tobytes()
for n, d in SH: m = abs(d).max() / 127; print(n, round(abs(d).max() * 1000, 1), 'mm'); o += struct.pack('<f', m) + np.round(d / m).astype('i1').tobytes()
o += np.round(np.clip(at, 0, 1) * 255).astype('u1').tobytes(); o += struct.pack('<H', len(hu))
for t in HL: o += struct.pack('<H', len(t)) + np.array([[hb[i] for i in x] for x in t], '<u2').tobytes()
o += np.round(H[hu] * 20000).astype('<i2').tobytes(); o += np.round(np.stack([hd, val['fingernails'][hu]], 1).clip(0, 1) * 255).astype('u1').tobytes(); open(OUT, 'wb').write(o); import zlib; print(len(o), len(zlib.compress(bytes(o), 9)))
