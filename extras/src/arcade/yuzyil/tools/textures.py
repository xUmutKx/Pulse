#!/usr/bin/env python3
"""Draws the surfaces of the game, every one tileable: tex/<name>.webp (colour) and tex/<name>_n.webp (red and green: the slope, blue: how rough). python3 -I tools/textures.py [name ...]"""
import os, sys
import numpy as np
from PIL import Image
N = 512; here = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(here, '..', 'tex'); os.makedirs(OUT, exist_ok=True)
Y, X = np.mgrid[0:N, 0:N] / N
def sm(a, b, v): t = np.clip((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def noise(seed, lo=2, hi=40, slope=1.6, sx=1, sy=1):
    """cloudy noise, 0..1"""
    r = np.random.default_rng(seed); f = np.fft.fft2(r.normal(size=(N, N))); k = np.fft.fftfreq(N) * N; kx, ky = np.meshgrid(k * sx, k * sy); q = np.hypot(kx, ky); q[0, 0] = 1
    a = np.where((q >= lo) & (q <= hi), q ** -slope, 0); v = np.real(np.fft.ifft2(f * a)); v -= v.mean(); v /= v.std() + 1e-9; return np.clip(v * .18 + .5, 0, 1)
def cells(seed, n, jit=1.):
    """nearest and second nearest of scattered points, and which one"""
    r = np.random.default_rng(seed); gx, gy = np.meshgrid(np.arange(n), np.arange(n)); px = (gx + .5 + jit * (r.random((n, n)) - .5)) / n; py = (gy + .5 + jit * (r.random((n, n)) - .5)) / n
    P = np.stack([px.ravel(), py.ravel()], 1); d1 = np.full((N, N), 9.); d2 = d1.copy(); w = np.zeros((N, N), int)
    for i, (a, b) in enumerate(P):
        dx = np.abs(X - a); dx = np.minimum(dx, 1 - dx); dy = np.abs(Y - b); dy = np.minimum(dy, 1 - dy); d = np.hypot(dx, dy); c = d < d1
        d2 = np.where(c, d1, np.minimum(d2, d)); w = np.where(c, i, w); d1 = np.where(c, d, d1)
    return d1 * n, d2 * n, w
def cracks(seed, n=5, wd=.03):
    a, b, _ = cells(seed, n); e = b - a + (noise(seed + 1, 4, 60, 1.2) - .5) * .5; m = noise(seed + 2, 1, 5, 1); return (1 - sm(0, wd * 2, np.abs(e))) * sm(.5, .62, m)
def col(*c): return np.array(c, float) / 255
def mix(a, b, t): t = t[..., None] if np.ndim(t) == 2 else t; return a * (1 - t) + b * t
def flat(c): return np.ones((N, N, 3)) * col(*c)
def warp(v, seed, amt):
    a = ((noise(seed, 2, 14) - .5) * amt * N).astype(int); b = ((noise(seed + 9, 2, 14) - .5) * amt * N).astype(int); iy, ix = np.mgrid[0:N, 0:N]; return v[(iy + a) % N, (ix + b) % N]
def save(name, rgb, h, rough, bump=6.):
    gx = (np.roll(h, -1, 1) - np.roll(h, 1, 1)) * bump; gy = (np.roll(h, -1, 0) - np.roll(h, 1, 0)) * bump; l = np.sqrt(gx * gx + gy * gy + 1)
    Image.fromarray((np.clip(rgb, 0, 1) * 255).astype('uint8')).save(os.path.join(OUT, name + '.webp'), quality=80, method=6)
    n = np.stack([-gx / l * .5 + .5, gy / l * .5 + .5, np.clip(rough * np.ones((N, N)), .04, 1)], -1); Image.fromarray((n * 255).astype('uint8')).save(os.path.join(OUT, name + '_n.webp'), quality=82, method=6)
def grid(nx, ny, gap, off=0., seed=0, jit=0.):
    """bricks or tiles: edge 0..1 (1 on the face), number of the tile"""
    y = Y * ny; r = np.floor(y); x = X * nx + off * (r % 2); c = np.floor(x) % nx; fx = x % 1; fy = y % 1; q = np.minimum(np.minimum(fx, 1 - fx) * ny / ny * (N / nx), np.minimum(fy, 1 - fy) * (N / ny)); g = np.random.default_rng(seed).random((ny, nx))[r.astype(int) % ny, c.astype(int)]
    return sm(gap * .5, gap * .5 + 3.5, q), g, fx, fy
fine = lambda s: noise(s, 30, 200, .6)

def plaster(old):
    a = noise(1, 2, 30); f = fine(2); base = mix(flat((206, 196, 172)), flat((188, 176, 150)), sm(.3, .7, a)); h = f * .25 + a * .3; r = .86 + .1 * f
    if old:
        p = sm(.47, .5, warp(noise(3, 2, 26, 1.5), 4, .06)); edge = np.clip(p - np.roll(np.roll(p, 3, 0), 2, 1), 0, 1); under = mix(flat((132, 122, 106)), flat((98, 92, 82)), noise(5, 3, 60, 1)); base = mix(mix(flat((168, 168, 146)), flat((138, 146, 124)), a), under, 1 - p); base *= (1 - edge * .45)[..., None]; h = h * .5 + p * .9; c = cracks(6, 4); base *= (1 - c * .6)[..., None]; h -= c * .6
        s = sm(.5, .8, noise(7, 1, 30, 1.3, 1, .12)); base = mix(base, base * col(150, 120, 84), s * .6)
    save('plaster_old' if old else 'plaster', base, h, r, 5)
def brick(old):
    e, g, _, _ = grid(8, 16, 4, .5, 11); f = fine(12); a = noise(13, 3, 50, 1.1); c = mix(flat((142, 74, 54)), flat((176, 104, 74)), g); c = mix(c, flat((92, 52, 46)), sm(.72, .95, g) * .7); c *= (.78 + .4 * a)[..., None]; m = mix(flat((172, 162, 146)), flat((140, 132, 120)), f); rgb = mix(m, c, e); h = e * (.75 + .25 * a) + f * .18
    if old: w = sm(.5, .7, noise(14, 1, 18)); rgb = mix(rgb * .78, flat((70, 86, 48)) * (.6 + .7 * f)[..., None], w * .75); rgb = mix(rgb, flat((206, 204, 192)), sm(.66, .8, noise(15, 2, 24)) * .5); h = h * (.8) + w * f * .6
    save('brick_old' if old else 'brick', rgb, h, .84 + .12 * f, 7)
def concrete(old):
    a = noise(21, 1, 24); f = fine(22); hole = sm(.74, .82, noise(23, 40, 110, .3)); rgb = mix(flat((146, 145, 140)), flat((116, 117, 115)), a) * (.9 + .2 * f)[..., None]; rgb *= (1 - hole * .45)[..., None]; h = f * .2 - hole * .6 + a * .2
    if old:
        c = cracks(24, 4, .035); s = sm(.5, .78, noise(25, 1, 24, 1.4, 1, .14)); rgb = mix(rgb * .84, flat((66, 62, 50)), s * .55); g = sm(.58, .74, noise(26, 2, 30)); rgb = mix(rgb, flat((84, 98, 58)) * (.6 + .8 * f)[..., None], g * .8); rgb *= (1 - c * .75)[..., None]; h = h - c * 1.1 + g * f * .5
    save('concrete_old' if old else 'concrete', rgb, h, .88 + .1 * f - .0 * a, 6)
def planks(old):
    n = 6; i = np.floor(X * n).astype(int); fx = X * n % 1; r = np.random.default_rng(31); sh = r.random(n)[i]; br = r.random(n)[i]; yy = (Y + br) % 1; end = sm(0, .004, np.minimum(yy, 1 - yy)); g = noise(32, 2, 200, .9, 1, .05); ring = .5 + .5 * np.sin((X * n * 7 + sh * 40 + noise(33, 1, 12, 1.5, 1, .3) * 16))
    e = sm(.0, .035, np.minimum(fx, 1 - fx)) * end; rgb = mix(flat((122, 92, 64)), flat((154, 120, 86)), sh); rgb *= (.66 + .36 * g + .2 * ring)[..., None]; h = e + g * .3 + ring * .08
    if old: a = noise(34, 1, 20); rgb = mix(rgb, flat((116, 110, 98)) * (.55 + .6 * g)[..., None], .62); rgb = mix(rgb, flat((58, 72, 42)), sm(.56, .74, a) * .6); cr = sm(.7, .84, noise(35, 6, 200, .7, 1, .03)); rgb *= (1 - cr * .6)[..., None]; h = e * 1.2 + g * .5 - cr * .6
    rgb *= (.25 + .75 * e)[..., None]; save('planks_old' if old else 'planks', rgb, h, (.84 if old else .52) + .2 * (1 - g), 6)
def tile(old):
    e, g, _, _ = grid(8, 8, 5, 0, 41); f = fine(42); a = noise(43, 2, 20); rgb = mix(flat((176, 170, 156)), mix(flat((214, 222, 214)), flat((196, 210, 204)), g), e); h = e * 1. + a * .1; r = .18 + .6 * (1 - e) + .1 * f
    if old:
        gone = (g > .86).astype(float) * e; c = cracks(44, 6, .03); rgb = mix(rgb * mix(flat((230, 214, 180)), flat((180, 190, 160)), a), flat((92, 86, 76)) * (.7 + .5 * f)[..., None], gone); rgb = mix(rgb, flat((74, 62, 44)), sm(.5, .75, a) * .55 + (1 - e) * .3); rgb *= (1 - c * .6)[..., None]; h = e * (1 - gone * .9) + a * .2 - c * .5; r = .36 + .4 * a + .3 * gone
    save('tile_old' if old else 'tile', rgb, h, r, 6)
def metal(old):
    f = fine(51); br = noise(52, 8, 250, .5, .06, 1); rgb = flat((150, 156, 158)) * (.84 + .28 * br)[..., None]; h = br * .18 + f * .05; r = .34 + .2 * br
    if old:
        a = warp(noise(53, 2, 50, 1.4), 54, .05); w = sm(.44, .56, a); rust = mix(mix(flat((118, 62, 32)), flat((160, 88, 42)), f), flat((66, 40, 30)), sm(.5, .8, noise(55, 4, 60, 1))); rgb = mix(rgb * .7, rust, w); h = h * .5 + w * (.5 + .7 * f); r = .45 + .5 * w
    save('rust' if old else 'metal', rgb, h, r, 5 if old else 1.4)
def paint():
    """painted steel with chips; the colour is given by the game"""
    f = fine(61); a = warp(noise(62, 3, 60, 1.3), 63, .05); chip = sm(.79, .805, a); e = np.clip(chip - np.roll(np.roll(chip, 2, 0), 2, 1), 0, 1); rgb = mix(flat((226, 226, 222)) * (.9 + .16 * noise(64, 2, 20))[..., None], mix(flat((110, 66, 40)), flat((72, 58, 52)), f), chip); save('paint', rgb, (1 - chip) * .7 + f * .1, .46 + .35 * chip + .1 * f, 5)
def terrazzo():
    a, b, w = cells(71, 26); r = np.random.default_rng(72); pal = np.array([(196, 120, 92), (88, 102, 96), (226, 214, 190), (60, 58, 62), (160, 150, 130)]) / 255; c = pal[r.integers(0, 5, w.max() + 1)][w]; size = r.random(w.max() + 1)[w] * .42 + .1; m = (1 - sm(size - .04, size, a)) * sm(.05, .12, b - a); rgb = mix(flat((198, 190, 174)) * (.93 + .12 * fine(73))[..., None], c, m); save('terrazzo', rgb, fine(74) * .05, .22 + .12 * noise(75, 2, 20), 3)
def parquet():
    n = 4; gx = np.floor(X * n).astype(int); gy = np.floor(Y * n).astype(int); v = (gx + gy) % 2 == 0; u = np.where(v, X * n % 1, Y * n % 1); t = np.where(v, Y * n % 1, X * n % 1); k = np.floor(u * 5); fu = u * 5 % 1; g = np.random.default_rng(81).random((n, n, 5))[gy, gx, k.astype(int)]; a1 = noise(82, 2, 200, .9, 1, .06); a = np.where(v, a1, a1.T); e = sm(0, .06, np.minimum(fu, 1 - fu)) * sm(0, .012, np.minimum(t, 1 - t)); rgb = mix(flat((112, 78, 52)), flat((160, 118, 80)), g) * (.64 + .6 * a)[..., None]; rgb *= (.35 + .65 * e)[..., None]; save('parquet', rgb, e * .7 + a * .2, .34 + .2 * (1 - a), 5)
def soil():
    a, b, _ = cells(91, 22); f = fine(92); n = noise(93, 2, 40); rgb = mix(flat((74, 54, 38)), flat((112, 86, 60)), n) * (.6 + .7 * f)[..., None]; st = 1 - sm(.2, .32, a); rgb = mix(rgb, flat((134, 124, 108)) * (.7 + .4 * f)[..., None], st * .6); save('soil', rgb, f * .5 + n * .5 + st * .5, .95, 7)
def grass():
    a = noise(101, 24, 250, .5, 1, .45); b = noise(102, 24, 250, .5, .45, 1); n = noise(103, 1, 14); v = np.maximum(a, b); rgb = mix(flat((46, 62, 26)), flat((104, 124, 52)), sm(.45, .75, v)); rgb = mix(rgb, flat((126, 118, 62)), sm(.55, .75, n) * .5); save('grass', rgb, v * .9, .94, 8)
def moss():
    a, b, _ = cells(111, 34); f = fine(112); n = noise(113, 2, 24); rgb = mix(flat((38, 56, 24)), flat((98, 122, 44)), sm(.1, .7, 1 - a) * (.5 + .6 * n)) * (.7 + .5 * f)[..., None]; save('moss', rgb, (1 - a) * .7 + f * .3, .96, 7)
def rock():
    a, b, w = cells(121, 5); n = warp(noise(122, 2, 90, 1.3), 123, .1); g = np.random.default_rng(124).random(w.max() + 1)[w]; e = sm(0, .1, b - a + (n - .5) * .2); rgb = mix(flat((104, 100, 94)), flat((142, 134, 122)), g * .5 + n * .5) * (.55 + .7 * n)[..., None]; rgb *= (.5 + .5 * e)[..., None]; save('rock', rgb, e * .7 + n * 1.3, .9, 9)
def sand():
    f = fine(131); w = .5 + .5 * np.sin((Y * 14 + noise(132, 1, 6, 1.5) * 3) * 2 * np.pi); rgb = mix(flat((158, 138, 104)), flat((186, 166, 128)), w) * (.84 + .28 * f)[..., None]; save('sand', rgb, w * .6 + f * .2, .95, 4)
def marble():
    n = noise(141, 1, 40, 1.5); v = 1 - np.abs(np.sin((X * 2 + Y * 1 + n * 3.4) * 2 * np.pi)) ** .35; rgb = mix(flat((226, 222, 214)), flat((120, 118, 122)), v * .8 * sm(.35, .7, noise(142, 1, 9))) * (.95 + .1 * noise(143, 2, 20))[..., None]; save('marble', rgb, n * .03, .14 + .08 * n, 2)
def fabric():
    k = 64; a = .5 + .5 * np.sin(X * k * 2 * np.pi); b = .5 + .5 * np.sin(Y * k * 2 * np.pi); c = ((np.floor(X * k) + np.floor(Y * k)) % 2); h = np.where(c > 0, a, b); rgb = flat((224, 222, 218)) * (.62 + .34 * h + .1 * noise(151, 2, 30))[..., None]; save('fabric', rgb, h * .7, .95, 4)
def panels():
    """wall panels of the days to come: big soft plates with a seam and small marks"""
    e, g, fx, fy = grid(2, 2, 4, 0, 161); f = fine(162); br = noise(163, 3, 60, 1); rgb = mix(flat((40, 44, 48)), mix(flat((168, 176, 180)), flat((182, 188, 188)), g) * (.93 + .1 * br)[..., None], e); d = np.hypot(np.minimum(fx, 1 - fx) - .06, np.minimum(fy, 1 - fy) - .06); s = 1 - sm(.014, .018, d); rgb = mix(rgb, flat((70, 76, 80)), s * .8); save('panels', rgb, e * .8 - s * .5 + f * .05, .4 + .2 * br, 5)
def corr():
    w = .5 + .5 * np.sin(X * 16 * 2 * np.pi); f = fine(171); a = noise(172, 2, 40); rgb = flat((196, 198, 196)) * (.72 + .3 * w)[..., None]; rgb = mix(rgb, flat((126, 72, 40)) * (.7 + .5 * f)[..., None], sm(.56, .7, a)); save('corr', rgb, w * 2.4, .5 + .3 * sm(.56, .7, a), 5)
def stone():
    r = np.random.default_rng(181); e, g, _, _ = grid(4, 8, 5, .5, 182); n = warp(noise(183, 2, 90, 1.2), 184, .05); rgb = mix(flat((150, 142, 124)), flat((186, 176, 152)), g) * (.66 + .5 * n)[..., None]; rgb = mix(flat((110, 104, 92)), rgb, e); save('stone', rgb, e * .9 + n * .7, .9, 7)
def asphalt():
    a, b, _ = cells(191, 48); f = fine(192); rgb = mix(flat((54, 54, 56)), flat((104, 102, 98)), sm(.5, 0, a) * f) * (.85 + .3 * noise(193, 1, 14))[..., None]; save('asphalt', rgb, (1 - a) * .6, .9, 6)
def leaf():
    """one leaf with its own outline, for plants"""
    x = (X - .5) * 2; y = 1 - Y; w = .62 * np.sin(np.clip(y, 0, 1) * np.pi) ** .8 * (1 - .25 * y); m = np.abs(x) < w; vein = np.minimum(np.abs(x) * 9, np.abs(((y * 7 - np.abs(x) * 3.2) % 1) - .5) * 5 + .25); rgb = mix(flat((150, 178, 92)), mix(flat((56, 92, 36)), flat((86, 126, 48)), noise(201, 2, 30)), sm(0, .7, vein)) * (.85 + .2 * y)[..., None]
    im = np.dstack([np.clip(rgb, 0, 1), m.astype(float)]); Image.fromarray((im * 255).astype('uint8')).resize((128, 128), Image.LANCZOS).save(os.path.join(OUT, 'leaf.webp'), quality=86, method=6)
def grime():
    """one picture of noise the game lays over everything in the later time: red clouds, green streaks, blue fine"""
    im = np.stack([noise(211, 2, 40, 1.4), noise(212, 1, 60, 1.2, 1, .1), fine(213)], -1); Image.fromarray((im * 255).astype('uint8')).resize((256, 256), Image.LANCZOS).save(os.path.join(OUT, 'grime.webp'), quality=84, method=6)
ALL = {'plaster': lambda: (plaster(0), plaster(1)), 'brick': lambda: (brick(0), brick(1)), 'concrete': lambda: (concrete(0), concrete(1)), 'planks': lambda: (planks(0), planks(1)), 'tile': lambda: (tile(0), tile(1)), 'metal': lambda: (metal(0), metal(1)), 'paint': paint, 'terrazzo': terrazzo, 'parquet': parquet, 'soil': soil, 'grass': grass, 'moss': moss, 'rock': rock, 'sand': sand, 'marble': marble, 'fabric': fabric, 'panels': panels, 'corr': corr, 'stone': stone, 'asphalt': asphalt, 'leaf': leaf, 'grime': grime}
for k in sys.argv[1:] or ALL: ALL[k]()
