#!/usr/bin/env python3
"""Bakes the people of Made to Measure into ../folk.bin.   python3 -I folk.py <makehuman clone> [out]
Bodies, faces and hands: MakeHuman base mesh, targets and default rig (CC0). Every garment and all hair is cut here, over those bodies."""
import sys, os, json, numpy as np
MH = os.path.join(sys.argv[1], 'makehuman/data'); OUT = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '../folk.bin')
TAU = 2*np.pi
# ---------- the base body
V, F, G = [], [], []; g = ''
for l in open(MH+'/3dobjs/base.obj'):
    if l.startswith('v '): V.append([float(x) for x in l.split()[1:4]])
    elif l.startswith('g '): g = l.split()[1]
    elif l.startswith('f '):
        q = [int(x.split('/')[0])-1 for x in l.split()[1:]]; F.append(q if len(q) == 4 else q+[q[-1]]); G.append(g)
V = np.array(V); F = np.array(F); G = np.array(G); N0 = len(V)
skel = json.load(open(MH+'/rigs/default.mhskel')); W0 = json.load(open(MH+'/rigs/default_weights.mhw'))['weights']
NAMES = ['hips','spine','chest','neck','head','armL','foreL','handL','armR','foreR','handR','thighL','shinL','footL','thighR','shinR','footR']
def own(b):
    s = b[-2:] if b[-2:] in ('.L', '.R') else ''; k = b[:-2] if s else b; S = s[1:] if s else ''
    while True:
        if k in ('root', 'pelvis', 'spine05'): return 'hips'
        if k in ('spine04', 'spine03'): return 'spine'
        if k in ('spine02', 'spine01', 'breast', 'clavicle', 'shoulder01'): return 'chest'
        if k in ('neck01', 'neck02'): return 'neck'
        if k in ('neck03', 'head'): return 'head'
        if k.startswith('upperarm'): return 'arm'+S
        if k.startswith('lowerarm'): return 'fore'+S
        if k == 'wrist': return 'hand'+S
        if k.startswith('upperleg'): return 'thigh'+S
        if k.startswith('lowerleg'): return 'shin'+S
        if k == 'foot': return 'foot'+S
        p = skel['bones'][k+(('.'+S) if S else '')]['parent']
        if p[-2:] in ('.L', '.R'): k, S = p[:-2], p[-1]
        else: k, S = p, ''
WB = np.zeros((N0, 17)); FW = {}
for b, l in W0.items():
    a = np.array(l); i = a[:, 0].astype(int); WB[i, NAMES.index(own(b))] += a[:, 1]
    if b.startswith('finger') or b.startswith('metacarpal'): FW[b] = (i, a[:, 1])
    if b.startswith('oris') : FW[b] = (i, a[:, 1])
WB /= np.maximum(WB.sum(1, keepdims=True), 1e-6)
def target(n):
    i, d = [], []
    for l in open(MH+'/targets/'+n+'.target'):
        if l[0] != '#' and l.strip(): p = l.split(); i.append(int(p[0])); d.append([float(x) for x in p[1:4]])
    return np.array(i, int), np.array(d, float).reshape(-1, 3)
def shaped(ts):
    v = V.copy()
    for n, k in ts:
        for m in ([n] if '|' not in n else [n.replace('|', 'l'), n.replace('|', 'r')]):
            i, d = target(m); v[i] += d*k
    return v
def rot(axis, a):
    x, y, z = np.array(axis)/np.linalg.norm(axis); c, s = np.cos(a), np.sin(a); C = 1-c
    return np.array([[x*x*C+c, x*y*C-z*s, x*z*C+y*s], [y*x*C+z*s, y*y*C+c, y*z*C-x*s], [z*x*C-y*s, z*y*C+x*s, z*z*C+c]])
def joint(v, b, e='head'): return v[skel['joints'][skel['bones'][b][e]]].mean(0)
def posed(v):
    """Fingers a little bent, arms let down beside the body."""
    v = v.copy()
    for S, s in (('L', 1), ('R', -1)):
        w = joint(v, 'wrist.'+S); k = joint(v, 'finger3-1.'+S); a = joint(v, 'finger2-1.'+S)-joint(v, 'finger5-1.'+S)   # across the palm
        for f, c in ((1, .25), (2, .34), (3, .42), (4, .5), (5, .55)):
            for q in (1, 2, 3):
                p = joint(v, f'finger{f}-{q}.{S}'); R = rot(a*s if f > 1 else np.cross(k-w, a*s), c*(1 if q > 1 else .55)*(1 if f > 1 else .6))
                m = np.zeros(N0)
                for r in range(q, 4):
                    b = f'finger{f}-{r}.{S}'
                    if b in FW: m[FW[b][0]] += FW[b][1]
                # the joints' own corners move with the bone they belong to
                for r in range(q, 4):
                    for e in ('head', 'tail'):
                        if r > q or e == 'tail': m[skel['joints'][skel['bones'][f'finger{f}-{r}.{S}'][e]]] = 1
                v += ((v-p)@R.T-(v-p))*np.clip(m, 0, 1)[:, None]
        for parts, j0, j1, want in ((('arm', 'fore', 'hand'), 'upperarm01.', 'lowerarm01.', [s*.27, -1, -.02]), (('fore', 'hand'), 'lowerarm01.', 'wrist.', [s*.1, -1, .2])):
            p = joint(v, j0+S); d = joint(v, j1+S)-p; d /= np.linalg.norm(d); t = np.array(want, float); t /= np.linalg.norm(t); ax = np.cross(d, t); R = rot(ax, np.arcsin(min(1, np.linalg.norm(ax))))
            m = sum(WB[:, NAMES.index(q+S)] for q in parts)
            for b in skel['bones']:
                if b.endswith('.'+S) and own(b)[:-1] in parts:
                    for e in ('head', 'tail'):
                        if b != j0+S or e == 'tail': m[skel['joints'][skel['bones'][b][e]]] = 1
            v += ((v-p)@R.T-(v-p))*m[:, None]
    return v
def joints(v):
    J = lambda b: joint(v, b); o = {'hips': J('spine05'), 'spine': J('spine04'), 'chest': J('spine02'), 'neck': J('neck01'), 'head': J('neck03')}
    for S in 'LR': o.update({'arm'+S: J('upperarm01.'+S), 'fore'+S: J('lowerarm01.'+S), 'hand'+S: J('wrist.'+S), 'thigh'+S: J('upperleg01.'+S), 'shin'+S: J('lowerleg01.'+S), 'foot'+S: J('foot.'+S)})
    return np.array([o[n] for n in NAMES])
BODY = G == 'body'
def smooth(r, k=1, close=True, ends=True):
    for _ in range(k):
        a = (np.roll(r, 1, 1)+np.roll(r, -1, 1)+2*r)/4 if close else r
        b = a.copy(); b[1:-1] = (a[:-2]+a[2:]+2*a[1:-1])/4; r = b
    return r
def cut(v, faces, o, n):
    """Where a plane meets the mesh: points."""
    t = np.concatenate([faces[:, [0, 1]], faces[:, [1, 2]], faces[:, [2, 3]], faces[:, [3, 0]]]); d = (v-o)@n+1.3e-5; a, b = d[t[:, 0]], d[t[:, 1]]; k = (a*b) < 0; t = t[k]; u = (a[k]/(a[k]-b[k]))[:, None]
    return v[t[:, 0]]*(1-u)+v[t[:, 1]]*u
def hull_r(P, th):
    """How far the tightest cloth round the points P stands off from 0, in every direction th."""
    from functools import reduce
    P = P[np.lexsort((P[:, 1], P[:, 0]))]
    def half(l):
        h = []
        for p in l:
            while len(h) > 1 and (h[-1][0]-h[-2][0])*(p[1]-h[-2][1])-(h[-1][1]-h[-2][1])*(p[0]-h[-2][0]) <= 0: h.pop()
            h.append(p)
        return h[:-1]
    H = np.array(half(P)+half(P[::-1])); a, b = H, np.roll(H, -1, 0); d = np.stack([np.cos(th), np.sin(th)], 1); r = np.zeros(len(th))
    for p, q in zip(a, b):
        e = q-p; den = d[:, 0]*e[1]-d[:, 1]*e[0]; ok = np.abs(den) > 1e-9; t = np.where(ok, (p[0]*e[1]-p[1]*e[0])/np.where(ok, den, 1), 0); u = np.where(ok, (p[0]*d[:, 1]-p[1]*d[:, 0])/np.where(ok, den, 1), -1); k = ok & (t > 0) & (u >= -1e-6) & (u <= 1+1e-6); r[k] = np.maximum(r[k], t[k])
    return r
class Mesh:
    def __init__(s): s.p, s.f, s.part, s.w, s.paint, s.n = [], [], [], [], [], 0
    def add(s, p, f, part, w, paint=None):
        p = np.asarray(p, float); s.p.append(p); s.f.append(np.asarray(f, int)+s.n); s.part.append(np.full(len(p), part) if np.isscalar(part) else part); s.w.append(w); s.paint.append(np.zeros((len(p), 3)) if paint is None else paint); s.n += len(p)
def grid(nr, nt, close=True):
    f = []
    for i in range(nr-1):
        for j in range(nt if close else nt-1): a, b = i*nt+j, i*nt+(j+1) % nt; f += [[a, b, b+nt], [a, b+nt, a+nt]]
    return np.array(f)
def near(v, ids, q, k=6, mask=None):
    """Weights for a point of cloth: those of the skin nearest to it."""
    P = v[ids]; out = np.zeros((len(q), 17))
    for i in range(0, len(q), 400):
        d = ((q[i:i+400, None]-P[None])**2).sum(2); j = np.argpartition(d, k, 1)[:, :k]; w = 1/(np.take_along_axis(d, j, 1)+.02); w /= w.sum(1, keepdims=True); out[i:i+400] = (WB[ids][j]*w[:, :, None]).sum(1)
    if mask is not None: out *= mask; out /= np.maximum(out.sum(1, keepdims=True), 1e-6)
    return out
I = NAMES.index
ARM = [I(q+s) for q in ('arm', 'fore', 'hand') for s in 'LR']; LEG = [I(q+s) for q in ('thigh', 'shin', 'foot') for s in 'LR']
bodyv = np.unique(F[BODY]); BF = F[BODY]
armw = WB[:, ARM].sum(1); headw = WB[:, I('head')]
TORSO = BF[(armw[BF].max(1) < .55) & (headw[BF].max(1) < .4)]
def ys(a, b, n): return np.linspace(a, b, n)
def shell(M, v, part, rings, off, n=44, shape=None, mask=None, src=TORSO, ids=bodyv, arc=None, fold=None, paint=None):
    """Cloth round the trunk, ring over ring. off(y): how far off the skin; shape(r,th,y) bends it; arc: only an angle of it (an apron)."""
    th = np.linspace(0, TAU, n, endpoint=False) if arc is None else np.linspace(np.pi/2-arc, np.pi/2+arc, n); R = []; C = []
    for y in rings:
        P = cut(v, src, np.array([0, max(y, 1.2), 0.]), np.array([0, 1., 0])); c = np.array([0, (P[:, 2].min()+P[:, 2].max())/2]); R.append(hull_r(P[:, [0, 2]]-c, th)); C.append(c)
    C = np.array(C); cz = C[:, 1].copy()
    for _ in range(3): cz[1:-1] = (cz[:-2]+2*cz[1:-1]+cz[2:])/4
    # seen from the smoothed middle
    R = np.array(R); R = smooth(R, 3, arc is None); R += np.array([off(y) for y in rings])[:, None]
    if shape is not None: R = np.array([shape(R[i], th, y, R) for i, y in enumerate(rings)])
    p = np.array([[R[i, j]*np.cos(t), y, cz[i]+R[i, j]*np.sin(t)] for i, y in enumerate(rings) for j, t in enumerate(th)])
    M.add(p, grid(len(rings), n, arc is None)[:, ::-1], part, near(v, ids, p, mask=mask), paint(p) if paint else None); return p
def tube(M, v, part, line, faces, off, ids, n=18, mask=None, shape=None, cap=False, smo=2):
    """Cloth round a limb along a bent line [(point, direction)]."""
    R = []; B = []; up = np.array([0, 0, 1.])
    for p, d in line:
        d = d/np.linalg.norm(d); x = np.cross(up, d); x /= np.linalg.norm(x); z = np.cross(d, x); q = cut(v, faces, p, d); q = q[((q-p)**2).sum(1) < 2.2]; a = np.stack([(q-p)@x, (q-p)@z], 1); th = np.linspace(0, TAU, n, endpoint=False)
        R.append(hull_r(a, th) if len(a) > 3 else None); B.append((p, x, z))
    have = [i for i, r in enumerate(R) if r is not None]; R = [r if r is not None else R[min(have, key=lambda q: abs(q-i))] for i, r in enumerate(R)]
    R = smooth(np.array(R), smo); k = len(line); R += np.array([off(i/(k-1)) for i in range(k)])[:, None]
    if shape is not None: R = np.array([shape(R[i], i/(k-1), th) for i in range(k)])
    P = [b[0]+R[i, j]*(np.cos(t)*b[1]+np.sin(t)*b[2]) for i, b in enumerate(B) for j, t in enumerate(th)]; f = grid(k, n).tolist()
    if cap: P.append(line[0][0]+(line[0][0]-line[1][0])*.5); f += [[len(P)-1, j, (j+1) % n][::-1] for j in range(n)]
    P = np.array(P); f = np.array(f)
    c = P.mean(0); M.add(P, f, part, near(v, ids, P, mask=mask)); return P
def path(pts, n):
    pts = np.array(pts); s = np.r_[0, np.cumsum(np.linalg.norm(np.diff(pts, axis=0), axis=1))]; t = np.linspace(0, s[-1], n); P = np.stack([np.interp(t, s, pts[:, i]) for i in range(3)], 1)
    for _ in range(2): P[1:-1] = (P[:-2]+2*P[1:-1]+P[2:])/4
    return [(P[i], P[min(n-1, i+1)]-P[max(0, i-1)]) for i in range(n)]
def submask(names): m = np.zeros(17); m[[I(n) for n in names]] = 1; return m
def skin(M, v, sel, part, paint=None):
    """A piece of the body itself."""
    f = BF[sel]; ids = np.unique(f); r = -np.ones(N0, int); r[ids] = np.arange(len(ids)); t = np.concatenate([f[:, [0, 1, 2]], f[:, [0, 2, 3]]]); t = t[(t[:, 0] != t[:, 1]) & (t[:, 1] != t[:, 2]) & (t[:, 0] != t[:, 2])]; M.add(v[ids], r[t], part, WB[ids], None if paint is None else paint[ids]); return ids
# parts, as the painter of the game knows them
SKIN, HAND, COAT, SLEEVE, TROUSER, SHOE, HAIR, COLLAR, TIE, GOWN, APRON, HAT, EYE, LACE, GLASS = range(15)
def dress(v, J, k):
    """One set of clothes over the body v."""
    M = Mesh(); j = lambda n: J[I(n)]; y0 = j('thighL')[1]; yw = j('spine')[1]; yc = j('chest')[1]; yn = j('neck')[1]; woman = k.get('woman')
    hipsmask = np.ones(17); hipsmask[ARM] = 0; hipsmask[I('head')] = 0
    ids = bodyv[armw[bodyv] < .5]
    if not woman:
        # trousers: seat, then two legs
        shell(M, v, TROUSER, ys(y0-.75, yw+.5, 9), lambda y: .12, 32, mask=hipsmask, ids=ids)
        for S, s in (('L', 1), ('R', -1)):
            lf = BF[(WB[:, [I(q+S) for q in ('thigh', 'shin', 'foot')]].sum(1)[BF].min(1) > .12)]; h, kn, an = j('thigh'+S), j('shin'+S), j('foot'+S)
            top = h+np.array([s*.02, .35, 0]); foot = an+np.array([0, -.42, -.02]); ln = [(p, np.array([0, -1., 0])) for p, _ in path([top, kn, foot], 19)]
            def sh(r, t, th, st=[None]):
                if t < .02: st[0] = None
                if t > .52: st[0] = r.copy() if st[0] is None else st[0]; w = k.get('leg', .9); r = np.maximum(r, st[0]*w*(1-.06*np.sin((t-.5)*6)))+.03*np.sin(th*2+t*40)*(t > .86)
                crease = .05*np.exp(-((th-np.pi/2)/.16)**2)*(t > .12); return r+crease+.02*np.sin(t*23+th*3)*(t > .4)
            tube(M, v, TROUSER, ln, lf, lambda t: .13, ids, 20, submask(['hips', 'thigh'+S, 'shin'+S, 'foot'+S]), sh)
            # shoes
            ff = BF[(WB[:, I('foot'+S)][BF].min(1) > .3)]; fv = v[np.unique(ff)]; z0, z1 = fv[:, 2].min()-.12, fv[:, 2].max()+.16; zs = np.r_[z0, np.linspace(z0+.05, z1-.06, 15), z1]; cx = an[0]; P = []; n = 16
            ax = np.polyfit(fv[:, 2], fv[:, 0], 1)
            for z in zs:
                q = cut(v, ff, np.array([0, 0, np.clip(z, z0+.2, z1-.3)]), np.array([0, 0, 1.])); x0 = np.polyval(ax, z); w = max(.2, (q[:, 0].max()-q[:, 0].min())/2)+.06; e = (z-z0)/(z1-z0); w *= min(1, .55+e*5)*np.sqrt(max(.02, 1-max(0, (e-.72)/.28)**2.6)); top = min(q[:, 1].max()+.06, an[1]+.05) if e < .5 else q[:, 1].max()+.1; top = max(.34, top*(1 if e < .8 else 1-.9*(e-.8)))
                if z in (zs[0], zs[-1]): w *= .55; top *= .7
                for i in range(n):
                    a = TAU*i/n; c, t_ = np.cos(a), np.sin(a); yy = .42*top+t_*(top*.58 if t_ > 0 else .42*top); P.append([x0+np.sign(c)*abs(c)**.75*w*(1.05 if t_ < -.4 else 1), max(.0, yy if t_ > -.55 else 0), z])
            M.add(np.array(P), np.r_[grid(len(zs), n), [[0, j_, j_+1] for j_ in range(1, n-1)], [[(len(zs)-1)*n, (len(zs)-1)*n+j_+1, (len(zs)-1)*n+j_] for j_ in range(1, n-1)]], SHOE, near(v, ids, np.array(P), mask=submask(['foot'+S])))
        hem = k.get('hem', -1.15); long = hem < 0
        def co(y): return .2+(.1 if y < yw else .0)+(.05 if y > yc+1 else 0)
        pad = k.get('pad', .1)
        def cs(r, th, y, R):
            s = np.abs(np.cos(th)); e = (y-yc)/(yn-yc); r = r+pad*np.exp(-((e-.72)/.22)**2)*s**3   # shoulders
            if long and y < yw: d = (yw-y)/(yw-(y0+hem)); r = np.maximum(r, r*.9+R.max(1)[len(R)//3]*.06)+.1*d*np.clip(-np.sin(th)*.4+.6, 0, 1)+.03*np.sin(th*6)*d; r = np.where(np.abs(th-np.pi/2) < .2, r+.05*(1-np.abs(th-np.pi/2)/.2), r)
            r = r+.025*np.sin(y*5+th*2)*np.exp(-((y-yw)/.8)**2); return r
        top = yn+.12; lo = y0+hem if long else yw-.35; rings = np.r_[ys(lo, yc+1.1, 20), ys(yc+1.25, top, 13)]
        shell(M, v, COAT, rings, co if long else (lambda y: .17), 48, cs, hipsmask, ids=ids)
        for S in 'LR':
            af = BF[(WB[:, [I(q+S) for q in ('arm', 'fore', 'hand')]].sum(1)[BF].min(1) > .3)]; a, e, w = j('arm'+S), j('fore'+S), j('hand'+S); d = (e-a)/np.linalg.norm(e-a)
            def ss(r, t, th): return np.maximum(r, .4)*(.62 if t == 0 else .9 if t < .05 else 1)+.022*np.sin(t*55+th)*np.exp(-((t-.52)/.1)**2)+.012*np.sin(t*40+th*2)
            tube(M, v, SLEEVE, path([a-d*.34, a+d*.2, e, w-(w-e)*.02], 22), af, lambda t: .17-.03*t, bodyv, 18, submask(['chest', 'arm'+S, 'fore'+S, 'hand'+S]), ss, True)
            # a hand's breadth of cuff
            dd = (w-e)/np.linalg.norm(w-e); tube(M, v, COLLAR, [(w-dd*.25, dd), (w-dd*.05, dd), (w+dd*.1, dd)], af, lambda t: .1, bodyv, 14, submask(['fore'+S, 'hand'+S]), smo=0)
        # shirt collar: two leaves that fall from the neck
        nk = BF[(WB[:, I('neck')][BF].max(1) > .2)]; n = 28; th = np.linspace(-np.pi*1.42, np.pi*.42, n); P = []; o = j('neck')+np.array([0, .18, .1]); tilt = np.array([0, 1, .36]); tilt /= np.linalg.norm(tilt); xa = np.array([1., 0, 0]); za = np.cross(xa, tilt)
        stand = not k.get('collar', True)
        for q, (h, off) in enumerate([(-.3, .1), (.38 if not stand else .3, .1), (.42 if not stand else .32, .16)]+([] if stand else [(.05, .27), (-.22, .36)])):
            c = o+tilt*h; z = cut(v, nk, c, tilt); r = hull_r(np.stack([(z-c)@xa, (z-c)@za], 1), th); r = smooth(np.tile(r, (3, 1)), 2)[1]+off
            for t, rr in zip(th, r):
                front = np.exp(-((((t-np.pi/2+np.pi) % TAU)-np.pi)/.55)**2); dz = -(front*.42 if h < 0 and q > 2 else front*.1*(q > 2)); P.append(c+rr*(np.cos(t)*xa+np.sin(t)*za)+np.array([0, dz-front*.16, front*.03]))
        M.add(P, grid(len(P)//n, n, False), COLLAR, near(v, ids, np.array(P), mask=submask(['neck', 'chest'])))
        if k.get('bow'):
            zf = cut(v, nk, o, np.array([0, 1., 0]))[:, 2].max()+.2; c = np.array([0, o[1]-.16, zf]); P = []; n = 10; xs = [-.62, -.58, -.3, -.1, 0, .1, .3, .58, .62]; hs = [.16, .22, .18, .09, .1, .09, .18, .22, .16]; ds = [.03, .05, .09, .07, .1, .07, .09, .05, .03]
            for x, h, d in zip(xs, hs, ds): P += [c+np.array([x, h*np.sin(TAU*i/n), d*np.cos(TAU*i/n)-abs(x)*.18]) for i in range(n)]
            M.add(P, grid(len(xs), n), TIE, near(v, ids, np.array(P), mask=submask(['neck', 'chest'])))
        if k.get('apron'):
            shell(M, v, APRON, ys(y0-2.6, yw+.15, 16), lambda y: .33, 26, lambda r, th, y, R: np.maximum(r, R[-4])+.05*np.sin(th*9)*min(1, (yw-y)/1.5)*.6+(.1*max(0, y0-y)*.3), hipsmask, ids=ids, arc=1.75, src=np.r_[TORSO, BF[WB[:, LEG].sum(1)[BF].min(1) > .5]])
    else:
        src = np.r_[TORSO, BF[WB[:, LEG].sum(1)[BF].min(1) > .5]]; bust = j('armL')[1]-.35; lo = .06
        def gs(r, th, y, R):
            if y < y0-.3: d = (y0-.3-y)/(y0-.3-lo); base = R[np.argmin(np.abs(ringsg-(y0+.2)))]; r = base*(1-.16*np.sin(min(1, d*1.6)*np.pi/2)+.62*d**2.2)+.13*d**1.3*np.sin(th*9+np.sin(th*2)*1.4+d)*(.5+.5*d)+.25*d**2*np.clip(-np.sin(th), 0, 1)
            return r
        ringsg = np.r_[ys(lo, y0-.3, 22), ys(y0-.1, bust+.05, 17)]
        M_ = submask(['hips', 'spine', 'chest', 'thighL', 'thighR', 'shinL', 'shinR']); shell(M, v, GOWN, ringsg, lambda y: .09 if y > yw else .12, 54, gs, M_, src=src, ids=ids)
        # the skirt goes with both legs, softly
        p = M.p[-1]; w = M.w[-1]; L = w[:, [I('thighL'), I('shinL')]].sum(1)+w[:, [I('thighR'), I('shinR')]].sum(1); side = np.clip(.5+p[:, 0]/2.6, 0, 1); d = np.clip((y0-p[:, 1])/(y0-j('shinL')[1]), 0, 1); d2 = np.clip((j('shinL')[1]+.6-p[:, 1])/3, 0, 1)*.55; m = p[:, 1] < y0+.3
        for a, b, s in (('thighL', 'shinL', side), ('thighR', 'shinR', 1-side)): w[m, I(a)] = (L*s*(1-d2))[m]; w[m, I(b)] = (L*s*d2)[m]
        # straps
        for s in (1, -1):
            n = 14; P = []
            for i in range(n):
                t = i/(n-1); x = s*(.95-.28*np.sin(t*np.pi)); z = cut(v, TORSO, np.array([x, 0, 0]), np.array([1., 0, 0])); ya = bust-.1+0*t; c = np.array([0, bust-.6]); a = np.pi*(.16+.68*t); r = hull_r(z[z[:, 1] > bust-1.8][:, [2, 1]]-np.array([z[:, 2].mean(), bust-.6]), np.array([a]))[0]+.05
                q = np.array([x, bust-.6+r*np.sin(a), z[:, 2].mean()+r*np.cos(a)]); P += [q-np.array([.09, 0, 0]), q+np.array([.09, 0, 0])]
            f = []; 
            for i in range(n-1): a = 2*i; f += [[a, a+1, a+3], [a, a+3, a+2]]
            M.add(P, f, GOWN, near(v, ids, np.array(P), mask=submask(['chest', 'neck'])))
        # bare shoulders, back, arms
        up = (v[:, 1] > bust-.35) | (armw > .35); skin(M, v, (headw[BF].max(1) < .6) & up[BF].all(1) & (WB[:, LEG].sum(1)[BF].max(1) < .1) & (neckcut(v, J)[BF].min(1) < 0), SKIN); return M
    for S in 'LR': skin(M, v, (WB[:, I('hand'+S)][BF].max(1) > .35) & (WB[:, I('fore'+S)][BF].min(1) < .8), HAND)
    return M
def neckcut(v, J): return v[:, 1]-(J[I('neck')][1]-.05)-.45*(v[:, 2]-J[I('neck')][2])*-1
# ---------- faces
MC = 'macrodetails/'
MALE = [(MC+'caucasian-male-young', 1), (MC+'universal-male-young-averagemuscle-averageweight', 1)]
FEM = [(MC+'caucasian-female-young', 1), (MC+'universal-female-young-averagemuscle-averageweight', 1)]
def ground(v): v = v.copy(); v[:, 1] += .14-v[bodyv, 1].min(); return v
NEU = posed(shaped(MALE)); SH = .14-NEU[bodyv, 1].min()     # the neutral man: where lips, brows and hair lie on everybody
def ss(a, b, x): t = np.clip((x-a)/(b-a), 0, 1); return t*t*(3-2*t)
def paints():
    x, y, z = np.abs(NEU[:, 0]), NEU[:, 1], NEU[:, 2]; face = z > 1.0
    up = .085*np.clip(1-(x/.235)**2, 0, 1)*(1-.22*np.exp(-(x/.035)**2))+.004; lo = .105*np.clip(1-(x/.215)**2, 0, 1)+.004; seam = 7.508-.012*np.exp(-((x-.1)/.08)**2)
    lip = np.where(y > seam, ss(up+.022, up-.012, y-seam), ss(lo+.022, lo-.014, seam-y))*(z > 1.38)*(x < .25)
    yb = 8.43+.055*np.sin(np.clip((x-.06)/.5, 0, 1)*np.pi*.8)-.05*ss(.4, .62, x); brow = ss(.075, .02, np.abs(y-yb))*ss(.03, .1, x)*ss(.62, .48, x)*face
    beard = face*ss(.0, .12, 7.86-y-.55*np.clip(x-.2, 0, 1)+.0)*(1-lip)*ss(6.7, 7.0, y)*(1-np.exp(-((x/.1)**2+((y-7.36)/.05)**2))*.5); side = (x > .55)*(y < 7.95)*(y > 7.0)*(z > .45); beard = np.clip(np.maximum(beard, side*.9), 0, 1); beard[(y > 7.63) & (x > .26) & (z > 1.1)] *= ss(7.95, 7.6, y+.5*(x-.26))[(y > 7.63) & (x > .26) & (z > 1.1)]
    red = .9*np.exp(-((x-.45)**2+(y-7.85)**2)/.035)*face+.8*np.exp(-(x**2+(y-7.8)**2)/.012)*(z > 1.55)+.7*(x > .74)*(y > 7.6)*(y < 8.5)+.55*np.exp(-((x-.29)**2+(y-8.16)**2)/.02)*face
    P = np.zeros((N0, 3)); P[:, 0] = lip; P[:, 1] = np.where(brow > .02, .5+brow*.5, beard*.45); P[:, 2] = np.clip(red, 0, 1); return P
PAINT = paints()
HC = np.array([0, 8.4, .32])
def hairline(az): return np.interp(az, [0, .5, .8, 1.05, 1.25, 1.4, 1.55, 1.75, 2.0, 2.2, 2.5, np.pi], [8.9, 8.88, 8.72, 8.42, 8.1, 7.92, 7.95, 8.4, 8.25, 7.8, 7.38, 7.25])
def face(base, ts, mix=()):
    """A face on the common body: only the head moves, the neck stays where the collar expects it."""
    v = base.copy(); w = np.clip(WB[:, I('head')]*1.3, 0, 1)
    for g_ in ('helper-l-eye', 'helper-r-eye'): w[np.unique(F[G == g_])] = 1
    d = shaped(list(ts)+list(mix))-V; return v+d*w[:, None]
def raycast(v, faces, o, D):
    t = np.concatenate([faces[:, [0, 1, 2]], faces[:, [0, 2, 3]]]); a, b, c = v[t[:, 0]]-o, v[t[:, 1]]-o, v[t[:, 2]]-o; e1, e2 = b-a, c-a; out = np.zeros(len(D))
    for i, d in enumerate(D):
        h = np.cross(d, e2); det = (e1*h).sum(1); ok = np.abs(det) > 1e-9; f = np.where(ok, 1/np.where(ok, det, 1), 0); u = f*(-a*h).sum(1); q = np.cross(-a, e1); w = f*(q@d); r = f*(e2*q).sum(1); k = ok & (u >= -1e-4) & (w >= -1e-4) & (u+w <= 1.0001) & (r > 0); out[i] = r[k].max() if k.any() else 0
    return out
def hair(M, v, style):
    """A cap of hair, grown from the skull outward; where no hair is it lies under the skin."""
    na, ne = 56, 30; off = v[I_TOP]-NEU[I_TOP]-np.array([0, SH, 0]); c = HC+np.array([0, SH, 0])+off*.8
    ear = (np.abs(NEU[:, 0]) > .735) & (NEU[:, 1] < 8.5) & (NEU[:, 1] > 7.5) & (NEU[:, 2] < .75); hf = BF[(headw[BF].min(1) > .05) & ~ear[BF].any(1)]
    az = np.linspace(-np.pi, np.pi, na, endpoint=False); el = np.linspace(-1.25, np.pi/2-.03, ne); D = np.array([[np.sin(a)*np.cos(e), np.sin(e), np.cos(a)*np.cos(e)] for e in el for a in az]); R = raycast(v, hf, c, D); q = c+D*R[:, None]
    R2 = smooth(R.reshape(ne, na), 2).reshape(-1); A = np.abs(np.tile(az, ne)); y = NEUY(q, v); line = y-hairline(A); E = np.repeat(el, na); sgn = np.sign(np.tile(az, ne)); top = ss(.25, 1.1, E); front = ss(1.5, .3, A)*ss(-.1, .5, E)
    st = np.sin(np.tile(az, ne)*23+E*3)*.5+np.sin(np.tile(az, ne)*41+1+E*5)*.5
    if style == 'short': h = .07+.16*top+.1*front+.02*st
    elif style == 'swept': h = .1+.24*top+.2*front+.03*st
    elif style == 'crop': h = .035+.035*top+.006*st
    elif style == 'slick': h = .06+.09*top+.05*front+.012*st; line = line-.16*np.exp(-(A/.55)**2)*-1-.0
    elif style == 'part': h = .08+.18*top+.1*front*(1+.9*np.tanh(D[:, 0]*6))+.02*st
    elif style == 'bun': h = .08+.1*top+.015*st
    elif style == 'long': h = .14+.16*top+.06*front+.03*st
    elif style == 'bob': h = .17+.15*top+.05*front+.03*st
    k = ss(-.05, .2, line); r = R2*(k > .5)+R*(k <= .5); r = R+(r-R)*k; r = r+h*k-.05*(1-ss(-.1, .02, line)); p = c+D*r[:, None]
    g_ = grid(ne, na); keep = (line[g_].max(1) > -.1); w = np.zeros((len(p), 17)); w[:, I('head')] = 1; pt = np.zeros((len(p), 3)); pt[:, 0] = np.clip(k, 0, 1); M.add(p, np.r_[g_[keep], [[(ne-1)*na+i, (ne-1)*na+(i+1) % na, (ne-1)*na+na//2] for i in range(na)]], HAIR, w, pt)
    if style == 'bun':
        b = c+np.array([0, .42, -1.02]); P = [b+np.array([np.sin(a)*np.cos(e)*.42, np.sin(e)*.4, np.cos(a)*np.cos(e)*.34])*(1+.05*np.sin(a*4+e*7)) for e in np.linspace(-1.55, 1.55, 12) for a in np.linspace(0, TAU, 18, endpoint=False)]; w = np.zeros((len(P), 17)); w[:, I('head')] = 1; M.add(P, grid(12, 18), HAIR, w, np.tile([1., 0, 0], (len(P), 1)))
    if style in ('long', 'bob'):
        end = 6.05 if style == 'long' else 7.05; n = 40; rr = 16; th = np.linspace(1.02, TAU-1.02, n); P = []; W = []   # 0 in front
        for i, y_ in enumerate(np.linspace(8.55, end, rr)):
            e = i/(rr-1)
            for j, t_ in enumerate(th):
                edge = ss(0, .18, j/(n-1))*ss(0, .18, 1-j/(n-1)); wide = .98+.03*np.sin(e*3)+(.1*e if style == 'bob' else .16*ss(.35, .8, e)-.1*e); deep = 1.02-(.06 if style == 'bob' else -.12*ss(.4, 1, e))*1; z = (.5+.38*np.clip(np.cos(t_), 0, 1)*(0 if style == 'bob' else e)+.12); wv = .035*np.sin(j*1.3+e*4)+.03*np.sin(e*9+j*.5)*e
                P.append(c+np.array([np.sin(t_)*(wide*.93+wv-.2*(1-edge)), y_-HC[1]+(.1*edge*-1+.05*np.sin(j*2.1))*(e > .95), np.cos(t_)*(deep*.96+wv) if np.cos(t_) < 0 else np.cos(t_)*z*1.1])); w = np.zeros(17); m = ss(.45, 1, e)*.6; w[I('head')] = 1-m; w[I('chest')] = m*(style == 'long'); w[I('neck')] = m*(style != 'long'); W.append(w)
        P = np.array(P); inner = c*np.array([0, 0, 1])+(P-c*np.array([0, 0, 1]))*np.array([.9, 1, .88]); nP = len(P); gg = grid(rr, n, False); pt = np.tile([1., 0, 0], (nP*2, 1)); M.add(np.r_[P, inner], np.r_[gg, gg[:, ::-1]+nP, [[(rr-1)*n+i, (rr-1)*n+i+1, (rr-1)*n+i+1+nP] for i in range(n-1)], [[(rr-1)*n+i, (rr-1)*n+i+1+nP, (rr-1)*n+i+nP] for i in range(n-1)]], HAIR, np.array(W+W), pt)
I_TOP = bodyv[NEU[bodyv, 1].argmax()]
def NEUY(q, v):
    """The height a point has on the neutral head."""
    ids = bodyv[headw[bodyv] > .5]; out = np.zeros(len(q))
    for i in range(0, len(q), 300): d = ((q[i:i+300, None]-v[ids][None])**2).sum(2); out[i:i+300] = NEU[ids, 1][d.argmin(1)]+q[i:i+300, 1]-v[ids, 1][d.argmin(1)]
    return out
def head(v, J, k):
    M = Mesh(); inside = np.isin(np.arange(N0), bodyv); cutv = neckcut(v, J)
    skin(M, v, (cutv[BF].max(1) > 0) & (v[:, 1][BF].min(1) > J[I('neck')][1]-.9) & (WB[:, ARM].sum(1)[BF].max(1) < .05), SKIN, PAINT)
    for g_, s in (('helper-l-eye', 1), ('helper-r-eye', -1)):
        f = F[G == g_]; ids = np.unique(f); r = -np.ones(N0, int); r[ids] = np.arange(len(ids)); w = np.zeros((len(ids), 17)); w[:, I('head')] = 1; c = (v[ids].max(0)+v[ids].min(0))/2; t = np.concatenate([f[:, [0, 1, 2]], f[:, [0, 2, 3]]]); t = t[(t[:, 0] != t[:, 2]) & (t[:, 0] != t[:, 1]) & (t[:, 1] != t[:, 2])]; M.add(v[ids], r[t], EYE, w, np.clip((v[ids]-c)/.34+.5, 0, 1))
    hair(M, v, k['hair']) if k.get('hair') else None; hd = lambda n: np.tile(np.eye(17)[I('head')], (n, 1)); e = v[np.unique(F[G == 'helper-l-eye'])].mean(0); hb = bodyv[headw[bodyv] > .5]; nose = v[hb[NEU[hb, 2].argmax()]]
    if k.get('glasses'):
        for s in (1, -1):
            P = []; f = []; n = 20
            for i in range(n): a = TAU*i/n; rr = .235; o = np.array([s*(e[0]+.02)+rr*1.08*np.cos(a), e[1]-.02+rr*.92*np.sin(a), e[2]+.33-.05*np.cos(a)*s*1.2-.02*abs(np.cos(a))]); P += [o+np.array([0, 0, .02]), o+np.array([np.cos(a), np.sin(a), 0])*.022, o-np.array([0, 0, .02]), o-np.array([np.cos(a), np.sin(a), 0])*.02]
            for i in range(n):
                for q in range(4): a, b, c_, d = i*4+q, i*4+(q+1) % 4, ((i+1) % n)*4+(q+1) % 4, ((i+1) % n)*4+q; f += [[a, b, c_], [a, c_, d]]
            M.add(P, f, GLASS, hd(len(P)))
            a = np.array([s*(e[0]+.27), e[1]+.03, e[2]+.26]); b = np.array([s*.8, e[1]+.06, .5]); u = np.array([0, .02, 0]); z = np.array([s*.02, 0, .0]); P = [a+u, a-u, b+u, b-u, a+u+z, a-u+z, b+u+z, b-u+z]; M.add(P, [[0, 1, 3], [0, 3, 2], [4, 7, 5], [4, 6, 7], [0, 2, 6], [0, 6, 4], [1, 5, 7], [1, 7, 3]], GLASS, hd(8))
        a = np.array([-.07, e[1]+.03, e[2]+.36]); P = [a+np.array([x, y, .03*(1-abs(x-.07)/.07)]) for x in (0, .07, .14) for y in (.02, -.02)]; M.add(P, [[0, 1, 3], [0, 3, 2], [2, 3, 5], [2, 5, 4], [0, 3, 1], [0, 2, 3], [2, 5, 3], [2, 4, 5]], GLASS, hd(6))
    if k.get('tash'):
        P = []; n = 10; xs = np.linspace(-.3, .3, 15)
        for x in xs:
            a = abs(x)/.3; z = cut(v, BF[headw[BF].min(1) > .5], np.array([x, 0, 0]), np.array([1., 0, 0])); yy = nose[1]-.165-.1*a**1.6; q = z[np.abs(z[:, 1]-yy) < .09][:, 2].max(); h = .062*(1-a**3)+.008; P += [[x, yy+h*np.sin(TAU*i/n), q+.045*(1-a**4)*np.cos(TAU*i/n)+.01] for i in range(n)]
        M.add(P, grid(15, n), HAIR, hd(len(P)), np.tile([1., 0, 0], (len(P), 1)))
    if k.get('toque'):
        c = np.array([0, HC[1]+SH, .28]); P = []; n = 36
        prof = [(.9, .33), (.93, .4), (.93, .95), (.97, 1.05), (1.12, 1.3), (1.2, 1.55), (1.1, 1.8), (.8, 1.95), (.4, 2.0), (.02, 2.0)]
        for i, (r, y_) in enumerate(prof): P += [c+np.array([np.sin(a)*r*(1+.05*np.sin(a*9)*(i > 3)), y_+.16*np.cos(a)*(1 if i < 4 else .6)*.5, np.cos(a)*r*1.12*(1+.05*np.sin(a*9+1)*(i > 3))]) for a in np.linspace(0, TAU, n, endpoint=False)]
        M.add(P, grid(len(prof), n), HAT, hd(len(P)))
    return M
def tape(v, J):
    """The tape measure round the tailor's neck."""
    M = Mesh(); yn = J[I('neck')][1]; yc = J[I('chest')][1]; pts = []; ids = bodyv[armw[bodyv] < .5]
    for s in (1, -1):
        l = []
        for t in np.linspace(0, 1, 12): y = yc+.0+(yn+.25-yc)*t-.5*(s < 0)*(1-t); x = s*(.8-.28*t); q = cut(v, TORSO, np.array([x, 0, 0]), np.array([1., 0, 0])); m = q[np.abs(q[:, 1]-y) < .7]; l.append([x, y, (m[:, 2].max() if len(m) else pts[-1][2] if pts else .9)+.33])
        pts += l if s > 0 else l[::-1]
        if s > 0: pts += [[.62*np.cos(a), yn+.42, .1-.95*np.sin(a)*.82] for a in np.linspace(.15, np.pi-.15, 9)]
    pts = np.array(pts)
    for _ in range(3): pts[1:-1] = (pts[:-2]+2*pts[1:-1]+pts[2:])/4
    P = []; f = []; n = len(pts); s_ = 0; pt = []
    for i, p in enumerate(pts):
        d = pts[min(n-1, i+1)]-pts[max(0, i-1)]; d /= np.linalg.norm(d); o = p-np.array([0, yc+1.4, 0]); w = np.cross(d, o); w /= np.linalg.norm(w)+1e-9; s_ += np.linalg.norm(p-pts[i-1]) if i else 0; P += [p+w*.1, p-w*.1]; pt += [[(s_*.5) % 1, 1, 0], [(s_*.5) % 1, 0, 0]]
    for i in range(n-1): a = 2*i; f += [[a, a+1, a+3], [a, a+3, a+2]]
    M.add(P, f, LACE, near(v, ids, np.array(P), mask=submask(['chest', 'neck'])), np.array(pt)); return M
# ---------- shade that lies between folds and limbs
def finish(M, other=()):
    p = np.concatenate(M.p); f = np.concatenate(M.f); n = np.zeros_like(p); fn = np.cross(p[f[:, 1]]-p[f[:, 0]], p[f[:, 2]]-p[f[:, 0]])
    for i in range(3): np.add.at(n, f[:, i], fn)
    n /= np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)
    s = .22; A = [p]+[np.concatenate(o.p) for o in other]; Fs = [f]+[np.concatenate(o.f) for o in other]; lo = np.min([a.min(0) for a in A], 0)-3; hi = np.max([a.max(0) for a in A], 0)+3; occ = np.zeros(((hi-lo)/s).astype(int)+1, bool)
    for a, b in zip(A, Fs):
        for u in np.linspace(0, 1, 6):
            for w in np.linspace(0, 1-u, max(1, int(6*(1-u)))): q = a[b[:, 0]]*(1-u-w)+a[b[:, 1]]*u+a[b[:, 2]]*w; occ[tuple(((q-lo)/s).astype(int).T)] = 1
    rn = np.random.RandomState(4); D = rn.normal(size=(40, 3)); D /= np.linalg.norm(D, axis=1, keepdims=True); tot = np.zeros(len(p)); hit = np.zeros(len(p))
    for d in D:
        c = n@d; k = c > .1; h = np.zeros(len(p), bool)
        for t in (.55, .8, 1.1, 1.5, 2.1, 2.9): q = ((p+n*.18+d*t-lo)/s).astype(int); q = np.clip(q, 0, np.array(occ.shape)-1); h |= occ[tuple(q.T)]
        tot += c*k; hit += c*k*h
    ao = 1-hit/np.maximum(tot, 1e-6); w = np.concatenate(M.w); o = np.argsort(-w, 1)[:, :4]; ww = np.take_along_axis(w, o, 1); ww /= np.maximum(ww.sum(1, keepdims=True), 1e-9); wq = np.round(ww*255); wq[:, 0] += 255-wq.sum(1)
    return dict(p=p/10, f=f, n=n, ao=ao, part=np.concatenate(M.part), b=o, w=wq, paint=np.concatenate(M.paint))
if __name__ == '__main__':
    import tempfile
    BIG = [(MC+'caucasian-male-young', .5), (MC+'caucasian-male-old', .5), (MC+'universal-male-young-averagemuscle-maxweight', .62)]
    B = {'m': ground(posed(shaped(MALE))), 'f': ground(posed(shaped(FEM))), 'x': ground(posed(shaped(BIG)))}; JJ = {k: joints(v) for k, v in B.items()}; O = {}
    S = dict(suit=('m', dict(bow=1)), vest=('m', dict(bow=1, hem=1, apron=1)), cook=('m', dict(hem=-.5, collar=0, apron=1, pad=.04)), lord=('x', dict(bow=1, pad=.06)), gown=('f', dict(woman=1)))
    half = [(MC+'caucasian-male-young', -.55), (MC+'caucasian-male-old', .55)]
    H = dict(usta=('m', dict(hair='swept', glasses=1), [*half, ('head/head-fat-decr', .7), ('cheek/|-cheek-bones-incr', .7), ('cheek/|-cheek-volume-decr', .6), ('nose/nose-hump-incr', .5), ('nose/nose-scale-depth-incr', .35), ('chin/chin-width-decr', .2), ('head/head-rectangular', .3)]),
      deniz=('m', dict(hair='short'), [('head/head-oval', .4), ('nose/nose-scale-horiz-incr', .3)]), kaya=('m', dict(hair='crop'), [('head/head-square', .8), ('chin/chin-width-incr', .7), ('chin/chin-prominent-incr', .5), ('neck/neck-scale-horiz-incr', .3), ('nose/nose-width2-incr', .6), ('head/head-fat-incr', .2)]),
      ilhan=('m', dict(hair='part'), [(MC+'asian-male-young', .35), ('head/head-triangular', .4), ('nose/nose-curve-convex', .6), ('cheek/|-cheek-bones-incr', .4)]), selim=('m', dict(hair='slick'), [(MC+'african-male-young', .3), ('head/head-round', .5), ('mouth/mouth-scale-horiz-incr', .4)]),
      asci=('m', dict(hair='crop', toque=1, tash=1), [('head/head-round', .7), ('head/head-fat-incr', .6), ('nose/nose-volume-incr', .5)]), lord=('x', dict(hair='slick', tash=1), [('head/head-fat-incr', .5), ('nose/nose-hump-incr', .6), ('nose/nose-volume-incr', .4), ('neck/neck-double-incr', .5), ('eyes/|-eye-bag-incr', .6)]),
      nur=('f', dict(hair='bun'), [('head/head-oval', .5), ('cheek/|-cheek-bones-incr', .5)]), leyla=('f', dict(hair='long'), [('head/head-invertedtriangular', .4), ('mouth/mouth-upperlip-volume-incr', .4), ('mouth/mouth-lowerlip-volume-incr', .4)]), suna=('f', dict(hair='bob'), [(MC+'caucasian-female-young', -.4), (MC+'caucasian-female-old', .4), ('head/head-rectangular', .3), ('nose/nose-scale-depth-incr', .3)]))
    meshes = {}; R = {}
    for n, (b, k) in S.items(): R[n] = dress(B[b], JJ[b], k)
    hs = {n: (b, head(face(B[b], ts), JJ[b], k), face(B[b], ts)) for n, (b, k, ts) in H.items()}
    dummy = {'m': hs['deniz'][1], 'f': hs['nur'][1], 'x': hs['lord'][1]}; body = {'m': R['suit'], 'f': R['gown'], 'x': R['lord']}
    for n, (b, k) in S.items(): meshes['b:'+n] = (finish(R[n], [dummy[b]]), b)
    for n, (b, M, v) in hs.items(): meshes['h:'+n] = (finish(M, [body[b]]), b)
    meshes['x:tape'] = (finish(tape(B['m'], JJ['m'])), 'm')
    tmp = OUT+'.tmp'; blob = b''; head_ = dict(bones=NAMES, joints={k: (v/10).round(4).tolist() for k, v in JJ.items()}, meshes={})
    for n, (m, b) in meshes.items():
        nv = len(m['p']); a = np.zeros(nv, dtype=[('p', '<i2', 4), ('n', 'i1', 3), ('ao', 'u1'), ('b', 'u1', 4), ('w', 'u1', 4), ('c', 'u1', 4)]); a['p'][:, :3] = np.round(m['p']*16000); a['p'][:, 3] = m['part']; a['n'] = np.round(m['n']*127); a['ao'] = np.round(np.clip(m['ao'], 0, 1)*255); a['b'] = m['b']; a['w'] = m['w']; a['c'][:, :3] = np.round(np.clip(m['paint'], 0, 1)*255); vb = a.tobytes(); ib = m['f'].astype('<u4').tobytes(); head_['meshes'][n] = dict(body=b, v=nv, i=m['f'].size, at=len(blob)); blob += vb+ib; print(n, nv, len(m['f']))
        if n[0] == 'h': v = hs[n[2:]][2]; e = v[np.unique(F[G == 'helper-l-eye'])]; head_['meshes'][n]['eye'] = [round(float(x)/10, 4) for x in (e.max(0)+e.min(0))/2]
    h = json.dumps(head_).encode(); open(tmp, 'wb').write(len(h).to_bytes(4, 'little')+h+blob)
