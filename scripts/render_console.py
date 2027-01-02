#!/usr/bin/env python3
"""Renders the desktop disc player (our own upright console) into two pictures: the thing itself with its shadow, and the
light of its strips as a white mask the launcher tints with the desktop's colour. Needs numpy and Pillow: python3 render_console.py [outdir]"""
import sys, os
import numpy as np
from multiprocessing import Pool
from PIL import Image, ImageFilter

W, H, SS = 312, 682, 2
THIN = np.array([0.66, 1.0, 0.74])   # slim: narrower and shallower than the shapes are written
YAW, PITCH, DIST, FOV = np.radians(24), np.radians(15), 5.2, np.radians(18.6)
TARGET = np.array([0.0, 0.76, 0.0])
TOP = 1.44

def n3(v): return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-9)
cam = TARGET + DIST * np.array([np.sin(YAW) * np.cos(PITCH), np.sin(PITCH), np.cos(YAW) * np.cos(PITCH)])
FWD = n3(TARGET - cam); RIGHT = n3(np.cross(FWD, [0, 1, 0])); UP = np.cross(RIGHT, FWD)

def rbox(x, y, z, hx, hy, hz, r):
    qx, qy, qz = np.abs(x) - hx + r, np.abs(y) - hy + r, np.abs(z) - hz + r
    return np.sqrt(np.maximum(qx, 0) ** 2 + np.maximum(qy, 0) ** 2 + np.maximum(qz, 0) ** 2) + np.minimum(np.maximum(qx, np.maximum(qy, qz)), 0) - r

def parts(p):
    p = p / THIN
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    # the black middle, its slot in the top, the vents and ports of the front
    core = rbox(x, y - 0.77, z, 0.165, TOP - 0.77, 0.235, 0.045)
    core = np.maximum(core, -rbox(x, y - TOP, z - 0.02, 0.019, 0.08, 0.17, 0.016))
    g = ((y - 0.23) % 0.034) - 0.017
    grooves = np.maximum(np.maximum(np.abs(g) - 0.007, np.abs(x) - 0.105), np.maximum(np.abs(y - 0.40) - 0.17, 0.222 - z))
    core = np.maximum(core, -grooves)
    for px in (-0.035, 0.035):
        core = np.maximum(core, -rbox(x - px, y - 0.70, z - 0.235, 0.011, 0.028, 0.02, 0.01))
    button = rbox(x, y - 0.80, z - 0.232, 0.05, 0.013, 0.008, 0.007)
    # the two shells: they lean out towards the top, bulge a little, and their tops sweep up towards the back
    u = np.clip((y - 0.12) / 1.45, 0, 1.2)
    xc = 0.232 + 0.085 * u ** 2.2 - 0.022 * (z / 0.32) ** 2
    yy = y - 0.84 + 0.17 * z * np.clip((y - 0.84) / 0.7, 0, 1)
    hz = 0.285 + 0.035 * u
    rad = 0.17
    a, b = np.abs(z) - hz + rad, np.abs(yy) - 0.70 + rad
    d2 = np.sqrt(np.maximum(a, 0) ** 2 + np.maximum(b, 0) ** 2) + np.minimum(np.maximum(a, b), 0) - rad
    wx = np.abs(np.abs(x) - xc) - 0.036
    r = 0.026
    shell = (np.sqrt(np.maximum(wx + r, 0) ** 2 + np.maximum(d2 + r, 0) ** 2) + np.minimum(np.maximum(wx, d2) + r, 0) - r) * 0.85
    # the seam across each white cover, where its two plates meet
    shell = np.maximum(shell, -np.maximum(np.abs(y - 0.70 - 0.05 * z) - 0.009, -0.014 - wx))
    # the light strips in the gap behind the front edge
    strip = rbox(np.abs(x) - (0.180 + 0.085 * u ** 2.2), y - 0.86, z - 0.215, 0.007, 0.53, 0.007, 0.006)
    # the round foot: a dark disc with a metal ring, and a short neck
    q = np.sqrt(x * x + z * z)
    a, b = q - 0.34 + 0.02, np.abs(y - 0.032) - 0.03 + 0.02
    foot = np.sqrt(np.maximum(a, 0) ** 2 + np.maximum(b, 0) ** 2) + np.minimum(np.maximum(a, b), 0) - 0.02
    ring = np.sqrt((q - 0.318) ** 2 + (y - 0.062) ** 2) - 0.009
    neck = rbox(x, y - 0.10, z, 0.13, 0.06, 0.17, 0.03)
    return np.stack([core, shell, strip, foot, ring, neck, button], -1) * THIN.min()

def sdf(p): return parts(p).min(-1)

def normal(p):
    e = 0.0006
    k = np.array([[1, -1, -1], [-1, -1, 1], [-1, 1, -1], [1, 1, 1]], float)
    return n3(sum(ki * sdf(p + ki * e)[..., None] for ki in k))

def march(ro, rd, tmax=9.0, steps=240):
    t = np.full(rd.shape[0], 3.4); hit = np.zeros(rd.shape[0], bool); alive = np.arange(rd.shape[0])
    for _ in range(steps):
        d = sdf(ro + rd[alive] * t[alive, None])
        done = d < 0.0004
        hit[alive[done]] = True
        t[alive] += np.maximum(d, 0) * 0.95
        alive = alive[(~done) & (t[alive] < tmax)]
        if alive.size == 0: break
    return t, hit

def soft(p, l, k=9.0, steps=42):
    res = np.ones(p.shape[0]); t = np.full(p.shape[0], 0.012)
    for _ in range(steps):
        d = sdf(p + l * t[:, None])
        res = np.minimum(res, np.clip(k * d / t, 0, 1))
        t += np.clip(d, 0.012, 0.12)
    return res

def ao(p, n):
    occ = 0.0; s = 1.0
    for h in (0.01, 0.025, 0.05, 0.09, 0.15, 0.23):
        occ = occ + s * np.maximum(h - sdf(p + n * h), 0); s *= 0.72
    return np.clip(1 - 3.6 * occ, 0, 1)

KEY = n3(np.array([-0.55, 0.75, 0.62])); FILL = n3(np.array([0.85, 0.25, 0.5])); RIM = n3(np.array([0.5, 0.45, -0.75]))

def box_light(d, axis, wide, tall, sharp=0.04):
    """A softbox of the studio as seen in direction d."""
    a = n3(np.array(axis, float)); r = n3(np.cross(a, [0, 1, 0])); u = np.cross(r, a)
    f = d @ a; x = (d @ r) / np.maximum(f, 0.05); y = (d @ u) / np.maximum(f, 0.05)
    s = lambda v, e: np.clip((e - np.abs(v)) / sharp + 0.5, 0, 1)
    return s(x, wide) * s(y, tall) * (f > 0.05)

def env(d):
    y = d[:, 1]
    base = 0.10 + 0.22 * np.clip(y * 0.5 + 0.5, 0, 1) ** 2
    col = np.stack([base * 0.95, base * 0.98, base * 1.08], -1)
    col += box_light(d, [-0.75, 0.35, 0.55], 0.22, 0.85)[:, None] * np.array([2.6, 2.55, 2.5])
    col += box_light(d, [0.9, 0.2, 0.15], 0.10, 0.9)[:, None] * np.array([1.4, 1.5, 1.7])
    col += box_light(d, [0.0, 1.0, 0.15], 0.6, 0.6, 0.2)[:, None] * np.array([1.2, 1.2, 1.2])
    col += box_light(d, [0.35, 0.05, 1.0], 0.07, 0.7, 0.1)[:, None] * np.array([0.5, 0.52, 0.55])
    return col

def row(j):
    sw, sh = W * SS, H * SS
    ys = j + np.arange(1)
    i = np.arange(sw) + 0.5; tan = np.tan(FOV / 2)
    px = (i / sw * 2 - 1) * tan * (sw / sh); py = np.full(sw, (1 - (ys[0] + 0.5) / sh * 2) * tan)
    rd = n3(FWD[None] + px[:, None] * RIGHT[None] + py[:, None] * UP[None])
    t, hit = march(cam, rd)
    col = np.zeros((sw, 3)); alpha = np.zeros(sw); light = np.zeros(sw)
    if hit.any():
        p = cam + rd[hit] * t[hit, None]; v = -rd[hit]
        n = normal(p); m = parts(p).argmin(-1)
        albedo = np.zeros((p.shape[0], 3)); f0 = np.full(p.shape[0], 0.045); spec = np.full(p.shape[0], 60.0); mirror = np.ones(p.shape[0])
        for k, a, f, s, mi in ((0, (0.006, 0.007, 0.010), 0.05, 220, 0.75), (1, (0.78, 0.80, 0.84), 0.045, 90, 0.55), (2, (0.80, 0.83, 0.88), 0.04, 60, 0.3),
                               (3, (0.012, 0.013, 0.016), 0.06, 60, 0.5), (4, (0.05, 0.05, 0.06), 0.75, 120, 1.0), (5, (0.008, 0.009, 0.011), 0.04, 30, 0.3), (6, (0.30, 0.32, 0.35), 0.5, 90, 0.8)):
            w = m == k; albedo[w] = a; f0[w] = f; spec[w] = s; mirror[w] = mi
        occ = ao(p, n)
        shk = soft(p + n * 0.002, KEY)
        diff = (np.clip(n @ KEY, 0, 1) * shk)[:, None] * np.array([0.80, 0.77, 0.73]) + np.clip(n @ FILL, 0, 1)[:, None] * np.array([0.17, 0.19, 0.24]) \
             + (0.20 + 0.16 * n[:, 1])[:, None] * np.array([0.9, 0.95, 1.05]) + (np.clip(n @ RIM, 0, 1) ** 2)[:, None] * np.array([0.35, 0.38, 0.45])
        c = albedo * diff * occ[:, None]
        c[m == 2] = albedo[m == 2] * 0.55
        hv = n3(KEY + v)
        c += (f0 * np.clip((n * hv).sum(-1), 0, 1) ** spec * (spec + 8) / 30 * shk)[:, None]
        nv = np.clip((n * v).sum(-1), 0, 1)
        fres = f0 + (1 - f0) * (1 - nv) ** 5
        rf = n * (2 * (n * v).sum(-1))[:, None] - v
        # a second look along the reflection, so the shells are seen in the black middle
        seen = soft(p + n * 0.003, rf, 40.0, 26)
        c += env(rf) * (fres * mirror * (0.25 + 0.75 * seen) * occ)[:, None]
        col[hit] = c; alpha[hit] = 1
        q = parts(p)[:, 2]
        # the strips colour what faces them, not the outer side of a shell
        inner = np.clip((0.35 - n[:, 0] * np.sign(p[:, 0])) / 0.5, 0, 1)
        light[hit] = np.where(m == 2, 1.0, (0.55 * np.exp(-q / 0.028) + 0.18 * np.exp(-q / 0.09)) * inner)
    # the shadow it casts on the desktop
    miss = ~hit & (rd[:, 1] < -1e-3)
    if miss.any():
        tg = -cam[1] / rd[miss, 1]; g = cam + rd[miss] * tg[:, None]
        up = np.tile([0.0, 1.0, 0.0], (g.shape[0], 1))
        contact = 1 - ao(g + up * 0.001, up)
        cast = 1 - soft(g + up * 0.002, KEY, 5.0)
        far = np.sqrt((g[:, 0] / 0.72) ** 2 + (g[:, 2] / 0.8) ** 2)
        fade = np.clip((0.72 - far) / 0.34, 0, 1)
        alpha[miss] = np.clip(contact * 0.85 + cast * 0.42 + np.exp(-(far / 0.36) ** 2) * 0.38, 0, 0.82) * fade
        dl = np.sqrt((np.abs(g[:, 0]) - 0.13) ** 2 + (g[:, 2] - 0.17) ** 2)
        light[miss] = 0.22 * np.exp(-dl / 0.13) * fade
    return col, alpha, light

def project(p):
    d = np.array(p, float) - cam; z = d @ FWD; tan = np.tan(FOV / 2)
    return 0.5 + (d @ RIGHT) / z / tan / (W / H) / 2, 0.5 - (d @ UP) / z / tan / 2

if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "drawable-nodpi")
    with Pool() as pool: rows = pool.map(row, range(H * SS), chunksize=4)
    col = np.stack([r[0] for r in rows]); a = np.stack([r[1] for r in rows]); l = np.stack([r[2] for r in rows])
    col = (col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14)
    col = np.clip(col, 0, 1) ** (1 / 2.2)
    def down(v): return v.reshape((H, SS, W, SS) + v.shape[2:]).mean((1, 3))
    pm = down(col * a[..., None]); al = down(a); rgb = pm / np.maximum(al[..., None], 1e-4)
    img = Image.fromarray((np.clip(np.dstack([rgb, al]), 0, 1) * 255 + 0.5).astype(np.uint8), "RGBA")
    img.save(os.path.join(out, "desk_console.webp"), quality=90, method=6)
    li = Image.fromarray((np.clip(down(l), 0, 1) * 255).astype(np.uint8), "L")
    bloom = li.filter(ImageFilter.GaussianBlur(5))
    li = Image.fromarray(np.clip(np.array(li, float) + np.array(bloom, float) * 0.6, 0, 255).astype(np.uint8), "L")
    g = Image.new("RGBA", (W, H), (255, 255, 255, 0)); g.putalpha(li)
    g.save(os.path.join(out, "desk_console_glow.webp"), quality=90, method=6)
    print("slot", project((0, TOP, 0.02)), "led", project((0, 0.80, 0.242 * THIN[2])), "button", project((0, 0.9, 0.24 * THIN[2])))
