"""Pulse's own dragon emblem (a dragon curled round, wing raised): white on nothing, tinted by the app. Writes drawable-nodpi/holo_dragon.webp."""
import os
from math import pi, cos, sin, atan2, hypot
from PIL import Image, ImageDraw

S = 1536; U = S / 100.0
m = Image.new('L', (S, S), 0); d = ImageDraw.Draw(m)
def P(p): return [(x * U, y * U) for x, y in p]
def bez(c, n=160):
    out = []
    for i in range(n + 1):
        t = i / n; q = list(c)
        while len(q) > 1: q = [((1 - t) * a[0] + t * b[0], (1 - t) * a[1] + t * b[1]) for a, b in zip(q, q[1:])]
        out.append(q[0])
    return out
def ring(a, r): return (50 + r * cos(a * pi / 180), 55 + r * sin(a * pi / 180))
# the body: one long curve from the neck (top right) round under to the tail that comes back up on the left
spine = [ring(a, 31 - max(0, a - 170) * .055) for a in range(-40, 276, 3)]
neck = bez([(58, 14), (72, 16), (80, 24), spine[0]], 60)
body = neck[:-1] + spine
n = len(body)
def width(i):
    t = i / (n - 1)
    return 2.4 + 3.6 * min(1, t / .25) if t < .25 else 6.0 * (1 - (t - .25) / .75) ** .8 + .35
left, right = [], []
for i, (x, y) in enumerate(body):
    ax, ay = body[max(0, i - 2)]; bx, by = body[min(n - 1, i + 2)]
    a = atan2(by - ay, bx - ax); w = width(i)
    left.append((x + sin(a) * w, y - cos(a) * w)); right.append((x - sin(a) * w, y + cos(a) * w))
d.polygon(P(left + right[::-1]), fill=255)
# spines down the back (the outer side)
for i in range(8, n - 14, 7):
    a, b = left[i - 3], left[i + 3]; c = body[i]; o = left[i]
    k = width(i) * .85 + .6; dx, dy = o[0] - c[0], o[1] - c[1]; l = hypot(dx, dy) or 1
    d.polygon(P([a, (o[0] + dx / l * k + (b[0] - a[0]) * .6, o[1] + dy / l * k + (b[1] - a[1]) * .6), b]), fill=255)
# belly plates: thin cuts across the inner half
for i in range(20, n - 20, 5):
    d.line(P([body[i], right[i + 4]]), fill=0, width=int(.55 * U))
# tail: a blade
tx, ty = body[-1]; ax, ay = body[-6]; a = atan2(ty - ay, tx - ax)
def rel(x, y): return (tx + x * cos(a) - y * sin(a), ty + x * sin(a) + y * cos(a))
d.polygon(P([rel(-1, -.5), rel(3, -4.2), rel(12, 0), rel(3, 4.2), rel(-1, .5)]), fill=255)
# the head, looking left: upper jaw, open mouth, lower jaw, two horns, a frill
d.polygon(P(bez([(62, 10), (52, 6), (45, 11), (33, 14.5)], 30) + [(34.5, 17.4), (38, 16.6), (39.4, 19), (41.6, 17.2), (52, 18.6)] + [(60, 20)] + [(64, 15)]), fill=255)
d.polygon(P([(52, 19.4), (38, 23.6), (36.4, 22.2), (38.6, 26), (50, 25.4), (62, 22), (62, 17)]), fill=255)
d.polygon(P([(43, 23), (44.6, 20.4), (46, 22.6)]), fill=255)
for c1, c2 in (([(59, 10), (68, 3), (78, 3), (87, 6)], [(87, 6), (76, 8), (69, 10), (65, 15)]), ([(62, 14), (72, 11), (80, 13), (86, 18)], [(86, 18), (77, 17), (70, 18), (65, 20)])):
    d.polygon(P(bez(c1, 30) + bez(c2, 30)), fill=255)
d.polygon(P([(55, 22), (57, 31), (60.5, 24.5), (65, 33), (66, 24), (73, 31), (70, 20)]), fill=255)
d.polygon(P([(48.5, 13.2), (55.5, 10.6), (54, 14.4), (50.6, 14.8)]), fill=0)   # the eye
d.polygon(P([(52.6, 11.9), (53.2, 11.7), (52.4, 13.9), (51.8, 14)]), fill=255)
# the wing, raised inside the curl: arm, three fingers, scalloped skin
root, elbow, claw = (72, 55), (54, 39), (28, 41)
skin = [root, elbow, claw] + bez([claw, (38, 46), (33, 59)], 20) + bez([(33, 59), (44, 55), (46, 70)], 20) + bez([(46, 70), (55, 61), (64, 70)], 20) + [root]
d.polygon(P(skin), fill=255)
for tip in ((33, 59), (46, 70), (64, 70)):
    d.line(P(bez([elbow, ((elbow[0] + tip[0]) / 2 + 3, (elbow[1] + tip[1]) / 2 - 3), tip], 30)), fill=0, width=int(1.1 * U))
d.polygon(P([(52, 39.6), (49, 32), (56.6, 37.6)]), fill=255)
out = Image.new('RGBA', (S, S), (255, 255, 255, 0)); out.putalpha(m)
dst = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res', 'drawable-nodpi', 'holo_dragon.webp')
out.resize((512, 512), Image.LANCZOS).save(dst, 'WEBP', quality=92, method=6)
