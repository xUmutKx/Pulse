#!/usr/bin/env python3
"""Writes app/src/main/assets/map3d/models.txt, the 3D models Pulse Maps puts on the city.

One model a line:  kind|group|name|parts   and a part is  <shape letter> x y w d z h RRGGBB  (parts parted by ;).
Shapes: b box, c cylinder, o cone, p pyramid, d dome. Positions are fractions of the footprint, the front is y = 0; heights of buildings
are fractions of the building's height, of cars and people metres. The group keeps a neighbourhood in one style.

  python3 -I scripts/map3d_models.py                 the row buildings, small blocks and bodyguards are made again, the rest is kept
  python3 -I scripts/map3d_models.py DIR             also takes the models in DIR (*.json, one model or a list each) in place of those of their kinds
"""
import glob, json, os, random, sys

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app/src/main/assets/map3d/models.txt')
LET = {'box': 'b', 'cyl': 'c', 'cone': 'o', 'pyramid': 'p', 'dome': 'd'}
# the styles of the given models, by their number in the list of their kind (1..50)
GROUPS = {
    'block': {'city': [1, 2, 16, 18, 47, 49], 'estate': [4, 8, 24, 25, 27, 46], 'old': [6, 7, 9, 21, 22, 41, 50], 'modern': [12, 14, 26, 30, 43, 48],
              'brick': [5, 10, 17, 19, 20, 44, 45], 'sea': [3, 11, 13, 23, 28, 29, 42], 'shape': list(range(31, 41))},
    'house': {'south': [1, 2, 3, 4, 19, 20, 21, 32, 37, 48, 50], 'north': [5, 6, 7, 11, 12, 24, 26, 30, 31, 35, 47], 'country': [8, 9, 10, 13, 14, 22, 23, 25, 34, 40, 43],
              'villa': [15, 16, 17, 18, 27, 28, 29, 33, 36, 38, 39, 44, 45, 46], 'odd': [41, 42, 49]},
    'tower': {'glass': [1, 3, 8, 15, 16, 17, 21, 32, 39, 44, 48, 49], 'dark': [2, 4, 13, 30, 31, 36, 38, 42, 45], 'classic': [5, 6, 7, 33, 34, 35, 43, 47, 50],
              'home': [9, 18, 20, 22, 23, 24, 37, 40, 41, 46], 'icon': [10, 11, 12, 14, 19, 25, 26, 27, 28, 29]},
}

def num(v):
    s = ('%.3f' % v).rstrip('0').rstrip('.')
    return '0' if s in ('', '-0') else s.replace('0.', '.', 1) if s.startswith('0.') else s

def line(kind, group, name, parts):
    return '|'.join([kind, group, name.replace('|', ' '), ';'.join(' '.join([LET[p[0]]] + [num(v) for v in p[1:7]] + [p[7].lstrip('#').upper()]) for p in parts)])

class M:
    def __init__(self): self.p = []
    def add(self, s, x, y, w, d, z, h, c):
        if h > z and w > 0 and d > 0: self.p.append((s, x, y, w, d, z, h, c))
    def box(self, *a): self.add('box', *a)

def shade(c, k):
    c = c.lstrip('#'); return '#%02X%02X%02X' % tuple(max(0, min(255, int(int(c[i:i + 2], 16) * k))) for i in (0, 2, 4))

def body(m, floors, wall, trim, bays, glass='#4A6378', shop=None, sides=True, y0=.05, thick=.34, win=.6):
    """Glass inside, a slab at every floor and piers between the windows: windows on every side with few parts."""
    f = 1.0 / floors
    m.box(.012, y0 + .012, .976, .976 - y0, 0, .995, glass)
    for i in range(floors + 1):
        if i == 0 and shop: continue
        a = max(0, i * f - f * thick * .35); m.box(0, y0, 1, 1 - y0, a, min(1, i * f + f * thick * .65), wall)
    pw = (1 - win) / bays; first = f if shop else 0
    inner = range(1, bays) if sides else range(bays + 1)
    for i in inner:
        x = min(1 - pw, max(0, i / bays - pw / 2)); m.box(x, y0, pw, 1 - y0, first, .998, wall)
    if sides:                   # the corners alone, so that no pier lies along a whole front and shuts its windows
        n = max(2, bays - 1); d = .4 / n; cd = d / 2 + .03
        for i in range(1, n): m.box(0, y0 + (1 - y0) * i / n - d / 2, 1, d, first, .998, wall)
        for x in (0, 1 - pw * .75):
            for y in (y0, 1 - cd): m.box(x, y, pw * .75, cd, first, .998, wall)
    else:                       # a row building: blind walls towards the neighbours
        m.box(0, y0, .02, 1 - y0, 0, .999, wall); m.box(.98, y0, .02, 1 - y0, 0, .999, wall)
    if shop:
        for x in (0, .47, .94): m.box(x, y0 - .005, .06, 1 - y0, 0, f, trim)
        m.box(0, y0 - .02, 1, .05, f * .74, f * .98, shop)
    else:
        m.box(.42, y0 - .012, .16, .05, 0, f * .8, '#5A3B28')

def gable(m, c, rise, wall, steps=6, over=0.0):
    for i in range(steps):
        k = i / steps / 2; m.box(0, k, 1, 1 - 2 * k, 1 + rise * i / steps, 1 + rise * (i + 1) / steps, c if i % 2 == 0 else shade(c, .94))
    m.box(.012, .3, .976, .4, 1, 1 + rise * .38, wall)

def flat_roof(m, top, wall, unit, extra, rnd):
    """[unit] is one metre in the model's heights; the things on the roof are toy-sized but read from above."""
    r = .035
    m.box(0, .05, 1, .95, 1, 1 + .15 * unit, top)
    for a in ((0, .05, 1, r), (0, 1 - r, 1, r), (0, .05, r, .95), (1 - r, .05, r, .95)): m.box(*a, 1, 1 + 1.0 * unit, wall)
    z = 1 + .15 * unit
    def person(x, y, c):
        m.box(x, y, .03, .03, z, z + .8 * unit, '#2C3E50'); m.box(x - .005, y - .005, .04, .04, z + .8 * unit, z + 1.4 * unit, c); m.box(x, y, .03, .03, z + 1.4 * unit, z + 1.75 * unit, '#E0B48C')
    if extra != 'pitch' and extra != 'pool':
        m.box(.36, .58, .28, .24, z, 1 + 2.6 * unit, shade(wall, .96)); m.box(.345, .565, .31, .27, 1 + 2.6 * unit, 1 + 2.85 * unit, '#B4532F' if rnd.random() < .5 else '#8E8F94')
    if extra == 'solar':
        for x in (.1, .4, .7): m.box(x, .16, .2, .16, z, 1 + .8 * unit, '#22364F'); m.add('cyl', x + .03, .33, .14, .07, 1 + .8 * unit, 1 + 1.4 * unit, '#ECECEA')
    elif extra == 'tank':
        for x, c in ((.1, '#F1F1EE'), (.74, '#5B8FC9')): m.add('cyl', x, .14, .16, .16, z, 1 + 1.5 * unit, c)
        m.box(.2, .8, .02, .02, z, 1 + 3.6 * unit, '#6A6C70')
    elif extra == 'terrace':
        for x, c in ((.12, '#C8372D'), (.42, '#F2EDE4'), (.72, '#2F6B4A')):
            m.box(x + .06, .24, .02, .02, z, 1 + 2.1 * unit, '#DDDDDD'); m.add('cone', x - .02, .16, .18, .18, 1 + 2.0 * unit, 1 + 2.6 * unit, c); m.add('cyl', x + .02, .2, .1, .1, z + .5 * unit, z + .75 * unit, '#8B6A4A')
        person(.3, .42, '#2F80ED'); person(.62, .44, '#F2C94C')
    elif extra == 'garden':
        m.box(.06, .11, .88, .4, z, z + .12 * unit, '#6BA84F')
        for x, y in ((.12, .16), (.42, .3), (.74, .18)): m.add('dome', x, y, .16, .16, z, 1 + 1.7 * unit, '#3E7F3A')
        person(.3, .2, '#E5484D')
    elif extra == 'pitch':
        m.box(.07, .13, .86, .8, z, z + .1 * unit, '#3E9B4F'); m.box(.49, .13, .02, .8, z + .1 * unit, z + .16 * unit, '#FFFFFF'); m.add('cyl', .41, .45, .18, .18, z + .1 * unit, z + .15 * unit, '#FFFFFF'); m.add('cyl', .425, .465, .15, .15, z + .1 * unit, z + .18 * unit, '#3E9B4F')
        for x in (.09, .89): m.box(x, .42, .02, .24, z + 1.2 * unit, z + 1.4 * unit, '#FFFFFF'); m.box(x, .42, .02, .02, z, z + 1.4 * unit, '#FFFFFF'); m.box(x, .64, .02, .02, z, z + 1.4 * unit, '#FFFFFF')
        for x, y in ((.02, .06), (.95, .06), (.02, .95), (.95, .95)): m.box(x, y, .03, .03, z, z + 4 * unit, '#59606A')
        for x, y, c in ((.25, .3, '#E5484D'), (.35, .7, '#E5484D'), (.6, .35, '#2F80ED'), (.72, .66, '#2F80ED')): person(x, y, c)
    elif extra == 'pool':
        m.box(.1, .2, .5, .34, z, z + .3 * unit, '#EDE6DA'); m.box(.13, .23, .44, .28, z + .1 * unit, z + .36 * unit, '#35B5E0')
        for y in (.2, .36, .52): m.box(.68, y, .2, .07, z, z + .4 * unit, '#F7F3EA')
        m.box(.62, .7, .28, .22, z, 1 + 2.6 * unit, shade(wall, .96)); person(.62, .3, '#F2994A')

def rows(rnd):
    walls = ['#E9D8B4', '#D98E6B', '#A9C3D9', '#E3B5A4', '#C9D3B8', '#B4533A', '#F1EEE7', '#D9A65A', '#8FA9A2', '#C4B6D6', '#9A6A4C', '#E9CF7A', '#7F8E9E', '#CFC6B6', '#A24B42']
    groups = ['old', 'city', 'brick', 'modern', 'sea', 'estate']; signs = ['#B3262E', '#1F6E54', '#23508F', '#D07A1E', '#2B2F3A', '#7A2E4A']; out = []
    names = {'old': 'Old street house', 'city': 'City row block', 'brick': 'Brick row house', 'modern': 'New row block', 'sea': 'Seaside row house', 'estate': 'Plain row block'}
    pal = {'old': ['#E9D8B4', '#E3B5A4', '#C9D3B8', '#A9C3D9', '#D9A65A', '#F1EEE7'], 'city': ['#E6D9BE', '#D8B48C', '#CFC6B6', '#B9C7C9', '#E2C2A8', '#D6CE9E'], 'brick': ['#A24B42', '#B4533A', '#8A4030', '#9A6A4C', '#B06A44', '#7A3B34'],
           'modern': ['#F1EEE7', '#3A3F48', '#8E949B', '#D9D4C8', '#5B6470', '#C8A070'], 'sea': ['#7FC4C1', '#F0A58F', '#F3E3A2', '#8FB9E0', '#F4F1EA', '#C9B4DC'], 'estate': ['#CBC6BA', '#B8BEC2', '#D3C3A2', '#BFC9B8', '#C9B2A0', '#AEB4BE']}
    for g in groups:
        for i in range(6):
            m = M(); wall = pal[g][i]; floors = 4 + (i + len(g)) % 3; bays = 3 if i % 3 else 2; trim = '#F4EFE4' if g != 'modern' else '#22262D'
            shop = signs[(i * 5 + len(g)) % 6] if i % 3 != 2 else None
            glass = '#4A6378' if g != 'modern' else '#5E8AA6'
            body(m, floors, wall, trim, bays, glass, shop, sides=False, y0=.07, win=.58 if g != 'modern' else .8)
            f = 1.0 / floors
            if g in ('old', 'sea') and i % 2 == 0:          # a closed bay over the street, as on old İstanbul houses
                m.box(.3, 0, .4, .09, f * 1.0, 1 - f * .1, trim); m.box(.33, -.006, .34, .02, f * 1.25, 1 - f * .3, glass)
                for k in range(2, floors): m.box(.3, -.01, .4, .03, k * f - f * .1, k * f + f * .18, trim)
            elif g != 'modern' or i % 2:
                for k in range(1, floors): m.box(.12 if i % 2 else .3, .01, .76 if i % 2 else .4, .08, k * f + f * .02, k * f + f * .34, trim if g != 'brick' else '#2E3238')
            else:
                for k in range(1, floors): m.box(.06, .03, .88, .05, k * f + f * .0, k * f + f * .3, '#9CC4D6')
            u = 1 / (floors * 3.1)
            if g in ('old', 'sea') : (gable(m, ['#B4532F', '#9E4A33', '#5B6470'][i % 3], u * 2.6, wall) if i % 3 else flat_roof(m, '#A89F8F', trim, u, 'terrace', rnd)); m.box(.75, .5, .09, .1, 1, 1 + 3.6 * u, '#8A4B3C')
            elif g == 'brick':
                m.box(0, .04, 1, .96, .97, 1 + .4 * u, '#E3DACA'); flat_roof(m, '#8E8F94', '#7A3B34', u, ['tank', 'garden', 'solar'][i % 3], rnd)
            else: flat_roof(m, ['#A89F8F', '#8F969C', '#9C9A96'][i % 3], shade(wall, 1.05), u, ['solar', 'tank', 'terrace', 'garden', 'solar', 'pool'][(i + len(g)) % 6], rnd)
            out.append(line('row', g, '%s %d' % (names[g], i + 1), m.p))
    return out

def flats(rnd):
    """Small, squarish blocks of three to five floors, each with a real roof: what stands between the single houses and the big blocks."""
    pal = {'city': ['#E8D6A8', '#E2B48C', '#D8D2C4', '#C7D4C0', '#E9C9B6', '#BFD0DC'], 'old': ['#EADBB8', '#D9A08A', '#B9C9A8', '#D9BE7C', '#C9B4C4', '#B8C8D4'], 'brick': ['#A5533E', '#8E4636', '#B87850', '#7E4A3C', '#A86A4A', '#96584A'],
           'modern': ['#F4F2EC', '#4A5058', '#C9CDD0', '#DDC8A6', '#7E8A94', '#E8E2D6'], 'sea': ['#FFFFFF', '#F7C9B0', '#A8DAD6', '#F6E7A8', '#B8D4F0', '#F3B8C0'], 'estate': ['#D0C8B8', '#C2C8CC', '#DACBA8', '#C8D0BC', '#D2B8A4', '#BCC0CC']}
    names = {'city': 'Small city block', 'old': 'Small old block', 'brick': 'Small brick block', 'modern': 'Small new block', 'sea': 'Small seaside block', 'estate': 'Small plain block'}
    roofs = ['#B4532F', '#C0583C', '#9E4A33', '#5B6470', '#7A4B3A', '#6E7F5E']; out = []
    for g in pal:
        for i in range(7):
            m = M(); wall = pal[g][i % 6]; floors = 3 + (i * 2 + len(g)) % 3; trim = '#F6F3EB' if wall != '#FFFFFF' else '#5B9BD0'; bays = 3 + i % 2
            shop = ['#1F6E54', '#B3262E', '#23508F'][i % 3] if i in (1, 4) else None
            body(m, floors, wall, trim, bays, '#4A6378' if g != 'modern' else '#6C9AB4', shop, True, .06, win=.56 if g != 'modern' else .74)
            f = 1.0 / floors; u = 1 / (floors * 3.1)
            for k in range(1, floors):                                  # balconies on the front, and on some at the back
                if i % 3 == 0: m.box(.08, 0, .3, .1, k * f, k * f + f * .34, trim); m.box(.62, 0, .3, .1, k * f, k * f + f * .34, trim)
                elif i % 3 == 1: m.box(.3, 0, .4, .1, k * f, k * f + f * .34, trim)
                else: m.box(0, .01, .34, .3, k * f, k * f + f * .3, trim)
            kind = ['hip', 'gable', 'hip', 'flat', 'hip', 'gable', 'fun'][i] if g != 'modern' else ['flat', 'hip', 'fun', 'flat', 'shed', 'fun', 'flat'][i]
            c = roofs[(i + len(g)) % 6]
            if kind == 'hip':
                m.box(0, 0, 1, 1, 1, 1 + .3 * u, shade(c, .8)); m.add('pyramid', 0, 0, 1, 1, 1 + .3 * u, 1 + 3.4 * u, c); m.box(.62, .55, .08, .08, 1, 1 + 3.2 * u, '#8A4B3C')
                if i == 2: m.box(.4, .14, .2, .3, 1 + .3 * u, 1 + 1.9 * u, trim); m.box(.43, .13, .14, .03, 1 + .6 * u, 1 + 1.6 * u, '#4A6378')
            elif kind == 'gable': gable(m, c, 3.2 * u, wall); m.box(.18, .5, .08, .09, 1, 1 + 3.9 * u, '#8A4B3C')
            elif kind == 'shed':
                for k in range(6): m.box(0, k / 6, 1, 1 - k / 6, 1 + k * .4 * u, 1 + (k + 1) * .4 * u, '#4B5158')
            else: flat_roof(m, '#A89F8F' if i % 2 else '#9DA3A8', shade(wall, 1.04), u, ['terrace', 'garden', 'solar', 'pool', 'solar', 'tank', 'garden'][(i + len(g)) % 7] if kind == 'fun' else ['solar', 'tank'][i % 2], rnd)
            out.append(line('flat', g, '%s %d' % (names[g], i + 1), m.p))
    return out

# ---------------------------------------------------------------- architecture: eight styles, as rows, small blocks, big blocks and houses, most with a shop below

ARCH = {   # walls, trim, roofs, glass
    'stone': (['#C9B796', '#A9A397', '#D6C7A4', '#B79F7C', '#9C9C98'], '#8A8172', ['#5B6470', '#8C4A34', '#4B5158'], '#3F5468'),
    'baroque': (['#E8B84E', '#E39A7C', '#8FC0A0', '#F0DDA6', '#C9707A'], '#FFF8E8', ['#5E9C86', '#A8482F', '#4F8A78'], '#46607A'),
    'rococo': (['#F4B8CC', '#A6D3EE', '#BFE6CC', '#D8C2F0', '#FBE3A0'], '#FFFFFF', ['#7FB3A6', '#8C9CC4', '#C08A9C'], '#587A98'),
    'nouveau': (['#2F9C95', '#C7D36F', '#E8A24A', '#B58AD0', '#E77F73'], '#F6EBCF', ['#2F5D50', '#7A3F55', '#37566E'], '#3E8A7E'),
    'ottoman': (['#C8462F', '#2E86A8', '#E2A52E', '#4E9A5B', '#8C5A3A'], '#FFF6E4', ['#B4532F', '#9E4A33', '#C0683C'], '#41586C'),
    'classic': (['#F5F1E6', '#EAD9B8', '#DDE3E6', '#F0D9CC', '#D9E0CC'], '#FFFFFF', ['#7E8A94', '#9A9B9F', '#6E9484'], '#4A6A86'),
    'vivid': (['#F25F5C', '#2FB5C7', '#FFC83D', '#7BC950', '#A66CFF'], '#FFFFFF', ['#E07A2F', '#3D5A80', '#C8402E'], '#37506A'),
    'timber': (['#F6EEDC', '#F3D9A4', '#E9C4B0', '#DDE4D0', '#F4F4EE'], '#5B3A26', ['#8C4A34', '#5E4636', '#6A5A50'], '#4A6070'),
}
NAMES = {'stone': 'Stone', 'baroque': 'Baroque', 'rococo': 'Rococo', 'nouveau': 'Art Nouveau', 'ottoman': 'Ottoman', 'classic': 'Neoclassical', 'vivid': 'Painted', 'timber': 'Half-timbered'}
SHOPS = ['market', 'greengrocer', 'restaurant', 'bakery', 'café', 'florist', 'pharmacy', 'bookshop', 'butcher', 'barber']
FASCIA = {'market': ('#E03131', '#FFD43B'), 'greengrocer': ('#2F9E44', '#FFFFFF'), 'restaurant': ('#C2410C', '#FFE8CC'), 'bakery': ('#B7791F', '#FFF3D6'), 'café': ('#1F6F54', '#F4EBD9'),
          'florist': ('#D6336C', '#FFDEEB'), 'pharmacy': ('#F1F3F5', '#E03131'), 'bookshop': ('#1C4E9C', '#FFD43B'), 'butcher': ('#8B1E2D', '#FFFFFF'), 'barber': ('#1971C2', '#E03131')}

class A(M):
    """A model written in metres: the front is y = 0, the main roof at H."""
    def __init__(self, W, D, H): super().__init__(); self.W, self.D, self.H = W, D, H
    def m(self, s, x0, x1, y0, y1, z0, z1, c): self.add(s, x0 / self.W, y0 / self.D, (x1 - x0) / self.W, (y1 - y0) / self.D, z0 / self.H, z1 / self.H, c)
    def b(self, *a): self.m('box', *a)
    def c(self, x, y, r, z0, z1, c, s='cyl'): self.m(s, x - r, x + r, y - r, y + r, z0, z1, c)

def shop(a, kind, fy, x0, x1, rnd):
    f, g = FASCIA[kind]; w = x1 - x0
    a.b(x0, x1, fy - .18, fy + .1, 2.45, 3.05, f); a.b(x0 + w * .3, x1 - w * .3, fy - .24, fy - .1, 2.58, 2.92, g)
    if kind == 'pharmacy':
        a.b(x1 - .7, x1 - .5, fy - .95, fy - .15, 2.5, 3.5, '#E03131'); a.b(x0 + w * .47, x0 + w * .53, fy - .3, fy - .15, 2.5, 3.0, '#E03131'); return
    n = 5
    for i in range(n): a.b(x0 + w * i / n, x0 + w * (i + 1) / n, fy - 1.0, fy, 2.2 + (.02 if i % 2 else 0), 2.42, f if i % 2 == 0 else (g if g != f else '#FFFFFF'))
    y = fy - .95
    if kind == 'greengrocer':
        for i, c in enumerate(['#FF922B', '#E03131', '#74B816', '#FFD43B', '#7048A0']): u = x0 + w * (i + .1) / 5; a.b(u, u + w * .16, y, fy - .2, 0, .7, '#A8713A'); a.b(u + .08, u + w * .16 - .08, y + .06, fy - .26, .7, .92, c)
    elif kind == 'market':
        for i, c in enumerate(['#4DABF7', '#FFD43B', '#51CF66']): u = x0 + w * (i + .2) / 5; a.b(u, u + w * .15, y + .2, fy - .15, 0, 1.0, c)
        a.b(x1 - w * .22, x1 - w * .06, y, fy - .2, .3, .95, '#ADB5BD')
    elif kind in ('restaurant', 'café'):
        for i in (0, 1, 2):
            u = x0 + w * (.18 + .32 * i); a.c(u, y + .42, .38, .7, .8, '#FFFFFF' if kind == 'café' else '#D9480F'); a.c(u, y + .42, .06, 0, .7, '#6B4A2E')
            a.b(u - .75, u - .45, y + .25, y + .6, 0, .5, f); a.b(u + .45, u + .75, y + .25, y + .6, 0, .5, f)
    elif kind == 'bakery':
        for i in (0, 1): u = x0 + w * (.1 + .55 * i); a.b(u, u + w * .24, y + .2, fy - .15, 0, .8, '#8A5A2E'); a.m('dome', u + .05, u + w * .24 - .05, y + .24, fy - .2, .8, 1.15, '#E0A458')
    elif kind == 'florist':
        for i, c in enumerate(['#F06595', '#FFD43B', '#FF6B6B', '#CC5DE8', '#FF922B']): u = x0 + w * (i + .5) / 5; a.c(u, y + .4, .22, 0, .4, '#B5653A'); a.c(u, y + .4, .36, .4, .95, c if i % 2 == 0 else '#51A845', 'dome'); a.c(u, y + .4, .2, .8, 1.05, c)
    elif kind == 'bookshop':
        for i in (0, 1): u = x0 + w * (.08 + .5 * i); a.b(u, u + w * .3, y + .25, fy - .15, 0, .8, '#7A4B2A'); a.b(u + .1, u + w * .3 - .1, y + .3, fy - .2, .8, .98, ['#E8590C', '#2F9E44'][i])
    elif kind == 'butcher': a.b(x0 + w * .1, x0 + w * .5, y + .5, fy - .1, 0, 1.0, '#F1F3F5'); a.b(x0 + w * .14, x0 + w * .46, y + .52, fy - .14, 1.0, 1.12, '#E8505B')
    elif kind == 'barber':
        for i in range(4): a.c(x1 - .5, fy - .3, .14, .9 + i * .3, 1.2 + i * .3, ['#E03131', '#FFFFFF', '#1971C2', '#FFFFFF'][i])

def arch(kind, st, i, rnd):
    walls, trim, roofs, glass = ARCH[st]; wall = walls[i % 5]; roof = roofs[i % 3]; row = kind == 'row'
    W, D, fl = {'row': (8, 13, 3 + (i + 1) % 3), 'flat': (14, 13, 3 + i % 3), 'block': (25, 16, 5 + i % 3), 'house': (10.5, 9, 2)}[kind]
    k = list(ARCH).index(st); sh = SHOPS[(i * 3 + k * 7 + {'row': 0, 'flat': 4, 'block': 8, 'house': 2}[kind]) % 10] if (kind != 'house' and i != 3) or (kind == 'house' and i == 4) else None
    H = fl * 3.1; a = A(W, D, H); fy = 1.1; F = 3.1; bays = {'row': 3, 'flat': 4, 'block': 7, 'house': 3}[kind]
    y0 = fy / D; m = a
    # the walls with their windows
    m.box(.012, y0 + .012, .976, .976 - y0, 0, .995, glass)
    for f in range(fl + 1):
        z = f * F
        if f == 0:
            if not sh: a.b(0, W, fy, D, 0, .9, shade(wall, .8) if st != 'stone' else trim)
            continue
        c = wall if st != 'vivid' else shade(wall, 1 - .05 * (f % 2)); a.b(0, W, fy, D, z - .65 if f < fl else H - .7, min(H, z + .85), c)
    z0 = F if sh else 0; bw = W / bays; pw = bw * .46
    for b in range(0 if row else 1, bays + (1 if row else 0)): x = min(W - pw, max(0, b * bw - pw / 2)); a.b(x, x + pw, fy, D, z0, H * .998, wall)
    if row: a.b(0, .2, fy, D, 0, H * .999, wall); a.b(W - .2, W, fy, D, 0, H * .999, wall)
    else:
        sb = max(2, round((D - fy) / 3.4)); dw = (D - fy) / sb * .46
        for b in range(1, sb): y = fy + (D - fy) * b / sb; a.b(0, W, y - dw / 2, y + dw / 2, z0, H * .998, wall)
        for x in (0, W - pw * .6):
            for y in (fy, D - .9): a.b(x, x + pw * .6, y, y + .9, z0, H * .998, wall)
    dx = W * .5 - .7
    if sh:
        cut = [(.15, W - .15)] if W < 9 else [(.15, W * .48), (W * .54, W - .15)] if W < 20 else [(.15, W * .3), (W * .35, W * .64), (W * .7, W - .15)]
        for j, (u, v) in enumerate(cut): shop(a, SHOPS[(SHOPS.index(sh) + j * 3) % 10], fy, u, v, rnd) if j == 0 or len(cut) < 3 or j == 2 else a.b(u + 1, v - 1, fy - .1, fy + .1, 0, 2.6, '#6A4630')
        for u in {0, W - .22} | {c[1] for c in cut[:-1]}: a.b(u, u + .22 if len(cut) == 1 or u in (0, W - .22) else u + W * .05, fy - .05, D, 0, F, trim if st != 'timber' else wall)
    else:
        a.b(dx, dx + 1.4, fy - .08, fy + .1, 0, 2.3, '#6A4630'); a.b(dx - .3, dx + 1.7, fy - .7, fy, 0, .25, '#BDB6A8')
        if kind == 'house': a.b(dx - .5, dx + 1.9, fy - .8, fy, 2.5, 2.7, roof)
    piers = [min(W - .35, max(0, b * bw - .17)) for b in range(bays + 1)]
    over = 0 if row else .5
    def cornice(z, t=.3, out=.3, c=trim): a.b(0, W, fy - out, fy + .3, z, z + t, c); (None if row else a.b(-.0, W, fy, D, z + .02, z + t - .02, c))
    def hip(z, rise, c, e=over): a.b(-e, W + e, fy - .3 - e, D + e, z, z + .25, trim); a.m('pyramid', -e, W + e, fy - .3 - e, D + e, z + .25, z + rise, c)
    def saddle(z, rise, c, n=6):
        for j in range(n): q = (D - fy) * j / n / 2; a.b(-over, W + over, fy - .2 + q, D - q, z + rise * j / n, z + rise * (j + 1) / n, c if j % 2 == 0 else shade(c, .93))
    def mansard(z, c, h=2.6):
        for j, q in enumerate((0, .35, .7)): a.b(0 if row else q, W if row else W - q, fy + q, D - q, z + h * j / 3, z + h * (j + 1) / 3, c if j != 1 else shade(c, 1.06))
        a.b(0 if row else 1.2, W if row else W - 1.2, fy + 1.2, D - 1.2, z + h, z + h + .3, shade(c, .85))
        n = max(1, bays // 2)
        for j in range(n): x = W * (j + .5) / n; a.b(x - .75, x + .75, fy + .05, fy + 1.5, z + .3, z + 1.9, trim); a.b(x - .45, x + .45, fy, fy + .4, z + .5, z + 1.6, glass)
    def turret(x, y, r, z0, z1, c, top, gold=None):
        a.c(x, y, r, z0, z1, c); a.c(x, y, r + .15, z1, z1 + .25, trim)
        if top == 'cone': a.c(x, y, r + .2, z1 + .25, z1 + 3.6, roof, 'cone')
        else:
            a.c(x, y, r + .1, z1 + .25, z1 + 1.7, roof, 'dome')
            if top == 'onion': a.c(x, y, r * .45, z1 + 1.5, z1 + 2.7, roof, 'cone')
        a.c(x, y, .12, z1 + 1.6, z1 + (4.2 if top == 'cone' else 3.4), gold or '#D4AF5A')
    def balcony(x0, x1, f, c, out=.9): a.b(x0, x1, fy - out, fy, f * F - .15, f * F + .05, trim); a.b(x0, x1, fy - out, fy - out + .1, f * F, f * F + .9, c)
    def chimney(x, y, z): a.b(x, x + .7, y, y + .7, H, z, '#8A4B3C'); a.b(x - .08, x + .78, y - .08, y + .78, z, z + .2, '#5E4636')
    if st == 'stone':
        t = shade(wall, 1.12); u = shade(wall, .84)
        for j in range(9): x = rnd.uniform(.2, W - 1.1); f = rnd.randrange(1, fl + 1); a.b(x, x + rnd.uniform(.5, .9), fy - .05, fy + .1, f * F - .55, f * F - .15 + .3 * (j % 2), [t, u, trim][j % 3])
        for f in range(fl * 2):
            q = .55 if f % 2 else .35
            if f * F / 2 + 1.55 <= H and f > (1 if sh else -1): a.b(0, q, fy - .08, fy + .5, f * F / 2, f * F / 2 + F / 2 - .1, trim); a.b(W - q, W, fy - .08, fy + .5, f * F / 2, f * F / 2 + F / 2 - .1, trim)
        if i % 2 or row: saddle(H, 3.4, roof)
        else: hip(H, 3.6, roof)
        chimney(W * .2, D * .5, H + 4.2)
        if kind in ('block', 'house') and i in (0, 2): turret(W - 1.6, fy + 1.3, 1.6, 0, H + 1.2, wall, 'cone')
        if kind != 'house' and i % 2 == 0: balcony(W * .3, W * .7, 1, '#2B2F3A')
    elif st in ('baroque', 'rococo'):
        gold = '#D9AE4F'; r = st == 'rococo'
        for x in piers[::1 if W < 15 else 2]: a.b(x, x + .35, fy - .18, fy + .1, z0, H, trim); a.b(x - .08, x + .43, fy - .24, fy + .1, H - .55, H - .2, gold if r else trim)
        cornice(F * 1.0 - .05 if not sh else F + .02, .25, .25); cornice(H - .15, .5, .5)
        if r: a.b(0, W, fy - .54, fy - .44, H + .02, H + .2, gold)
        mansard(H + .35, roof)
        # the curved gable over the middle, in steps
        g = W * (.44 if W < 20 else .3); zz = H + .35
        for j, (q, h) in enumerate(((1, 1.0), (.86, .8), (.62, .6), (.34, .5))): a.b(W / 2 - g * q / 2, W / 2 + g * q / 2, fy - .3, fy + .4, zz, zz + h, wall if j % 2 == 0 else trim); zz += h
        a.c(W / 2, fy, .28, zz, zz + .9, gold, 'dome'); a.c(W / 2, fy - .28, .34, H + .8, H + 1.6, gold if r else trim)
        if not row and i % 2 == 0:
            for x in (1.3, W - 1.3): turret(x, fy + 1.0, 1.3, z0, H + 1.4, wall if not r else trim, 'onion' if r else 'dome')
        elif kind != 'house' and i != 1: turret(W / 2, D * .55, min(1.7, W * .2), H + 2.6, H + 5.0, trim, 'onion' if r else 'dome')
        else:
            for x in (.4, W - .4): a.c(x, fy, .25, H + .35, H + 1.4, '#EFE8D8'); a.c(x, fy, .2, H + 1.4, H + 1.8, '#EFE8D8', 'dome')
        for f in range(1, fl): balcony(W * .36, W * .64, f, gold if r else '#2B2F3A', .7)
    elif st == 'nouveau':
        cornice(H - .15, .35, .35)
        # a rounded glass bay up the front, a turret at the corner, tiles in colour
        for f in range(1, fl): a.m('cyl', W * .3, W * .7, fy - .9, fy + .9, f * F - .3, f * F + .8, trim); a.m('cyl', W * .32, W * .68, fy - .8, fy + .8, f * F + .8, f * F + 2.8, glass)
        a.m('dome', W * .28, W * .72, fy - 1.0, fy + 1.0, H - .3, H + 1.5, roof)
        for j in range(bays): x = bw * (j + .5); a.c(x, fy, .3, H - .62, H - .22, ['#E8590C', '#FFD43B', '#D6336C'][j % 3])
        if row: mansard(H + .2, roof)
        else: turret(W - 1.5, fy + 1.2, 1.5, z0, H + 1.6, shade(wall, 1.1), 'cone' if i % 2 else 'onion'); hip(H, 3.0, roof, .2)
        for x in piers[1:-1]: a.b(x, x + .2, fy - .12, fy + .1, z0, H, '#2F5D50')
    elif st == 'ottoman':
        # closed bays over the street on brackets, wide eaves, a tiled roof, shutters
        parts = [(.24, .76)] if W < 9 or i % 2 else [(.06, .38), (.62, .94)]
        for u, v in parts:
            a.b(W * u, W * v, .15, fy + .2, F + .1, H - .05, wall); a.b(W * u, W * v, .1, fy, F, F + .25, trim); n = 3 if W < 20 else 4
            for f in range(1, fl):
                for q in range(n): x = W * u + (W * (v - u)) * (q + .5) / n; e = W * (v - u) / n * .32; a.b(x - e, x + e, .08, .4, f * F + 1.0, f * F + 2.45, trim); a.b(x - e + .1, x + e - .1, .04, .4, f * F + 1.1, f * F + 2.35, glass)
            for q in (.08, .92): x = W * u + W * (v - u) * q; a.b(x - .1, x + .1, .5, fy, F - .5, F, trim)
        for f in range(2, fl + 1): a.b(0, W, fy - .06, fy + .1, f * F - .1, f * F + .05, trim) if f < fl else None
        a.b(0, .25, fy - .08, fy + .3, z0, H, trim); a.b(W - .25, W, fy - .08, fy + .3, z0, H, trim)
        e = 0 if row else .7; a.b(-e, W + e, 0, D + e, H, H + .2, '#7A5236')
        (saddle(H + .2, 2.6, roof) if row else a.m('pyramid', -e, W + e, 0, D + e, H + .2, H + 3.0, roof)); chimney(W * .7, D * .6, H + 3.4)
    elif st == 'classic':
        n = 4 if W < 20 else 6; u, v = (W * .12, W * .88) if W < 20 else (W * .26, W * .74)
        a.b(u - .4, v + .4, fy - 1.0, fy, z0 - .3 if sh else 0, z0 if sh else .4, '#D8D2C4')
        for q in range(n): x = u + (v - u) * q / (n - 1); a.c(x, fy - .55, .32, z0 + (0 if sh else .4), H - .5, trim); a.b(x - .42, x + .42, fy - .97, fy - .13, H - .75, H - .5, trim)
        a.b(u - .5, v + .5, fy - 1.05, fy + .1, H - .5, H + .2, trim)
        for j in range(5): q = (v - u + 1) * j / 10; a.b(u - .5 + q, v + .5 - q, fy - 1.05, fy + .6, H + .2 + j * .42, H + .2 + (j + 1) * .42, trim if j % 4 == 0 else shade(wall, .97))
        a.c((u + v) / 2, fy - 1.0, .3, H + .7, H + 1.3, '#D9AE4F'); cornice(H - .1, .4, .25)
        if kind in ('block', 'flat') and i % 2 == 0: a.c(W / 2, D * .58, 2.6, H, H + 1.8, trim); a.c(W / 2, D * .58, 2.7, H + 1.8, H + 4.0, roof, 'dome'); a.c(W / 2, D * .58, .4, H + 3.9, H + 5.0, '#D9AE4F')
        elif row: saddle(H + .3, 2.4, roof)
        else: hip(H + .2, 2.6, roof, .1)
    elif st == 'vivid':
        cs = [w for w in walls if w != wall]
        for f in range(1, fl):
            for b in range(bays):
                x = bw * (b + .5); c = cs[(b + f) % 4]
                if W < 20 or b % 2 == 0: a.b(x - bw * .42, x - bw * .27, fy - .1, fy + .1, f * F + .85, f * F + 2.4, c); a.b(x + bw * .27, x + bw * .42, fy - .1, fy + .1, f * F + .85, f * F + 2.4, c)
            balcony(W * .08, W * .4, f, cs[f % 4]) if (i + f) % 2 else balcony(W * .6, W * .92, f, cs[(f + 1) % 4])
        a.b(0, W, fy - .12, fy + .1, H - .3, H, trim)
        if i % 2 and not row: hip(H, 3.0, roof)
        elif i % 2: saddle(H, 2.8, roof)
        else:
            flat_roof(m, '#C98A5A', trim, 1 / H, ['terrace', 'garden', 'tank'][i // 2 % 3], rnd)
            for j in range(4): a.b(W * .2 + j * .9, W * .2 + j * .9 + .6, D * .92, D * .92 + .06, H + 1.1, H + 2.1, cs[j])
            a.b(W * .2 - .1, W * .2 + 3.8, D * .92, D * .92 + .04, H + 2.1, H + 2.2, '#555555')
    else:   # timber
        for f in range(1, fl + 1): a.b(0, W, fy - .1, fy + .1, f * F - .35, f * F - .1, trim)
        for x in piers: a.b(x, x + .25, fy - .08, fy + .1, z0, H, trim)
        for f in range(1 if sh else 0, fl):
            for b in range(0, bays, 1 if W < 20 else 2): x = bw * b + .2; a.b(x + bw * .2, x + bw * .75, fy - .12, fy + .1, f * F + .72, f * F + .86, trim); a.b(x + bw * .25, x + bw * .65, fy - .45, fy, f * F + .55, f * F + .85, ['#E03131', '#F06595', '#FFD43B'][(b + f) % 3])
        # the gable faces the street
        if W < 15:
            n = 7
            for j in range(n): q = (W + 2 * over) * j / n / 2; a.b(-over + q, W + over - q, fy - .35, D, H + 4.2 * j / n, H + 4.2 * (j + 1) / n, roof if j % 2 == 0 else shade(roof, .92)); e = q + .3; (a.b(-over + e, W + over - e, fy - .42, fy + .2, H + 4.2 * j / n, H + 4.2 * (j + 1) / n, wall if j % 3 else trim) if W + 2 * over - 2 * e > .4 else None)
        else: saddle(H, 4.0, roof)
        chimney(W * .72, D * .6, H + 4.4)
    name = '%s %s%s %d' % (NAMES[st], {'row': 'row house', 'flat': 'small block', 'block': 'block', 'house': 'house'}[kind], ' over a ' + sh if sh else '', i + 1)
    return line(kind, st, name, a.p)

def arches(rnd): return [arch(k, st, i, rnd) for k in ('block', 'flat', 'row', 'house') for st in ARCH for i in range(5)]

def rooftops(rnd):
    """Bigger blocks with something going on on the roof."""
    out = []
    for i, (n, ex, wall, g) in enumerate([('Rooftop football block', 'pitch', '#D9CBB0', 'city'), ('Rooftop pool block', 'pool', '#F1EEE7', 'sea'), ('Rooftop café block', 'terrace', '#B4654A', 'brick'), ('Rooftop garden block', 'garden', '#CFC9BD', 'modern'),
                                          ('Solar roof block', 'solar', '#8E9AA6', 'estate'), ('Terrace café block', 'terrace', '#E3CFA4', 'old')]):
        m = M(); fl = 6 + i % 2; body(m, fl, wall, '#F4F0E6', 6, '#4A6378', ['#B3262E', '#23508F', '#1F6E54'][i % 3], True, .05)
        for k in range(1, fl):
            for x in (.09, .42, .75): m.box(x, 0, .16, .08, k / fl, k / fl + .055, '#F4F0E6')
        flat_roof(m, '#9DA3A8', '#EDE7DA', 1 / (fl * 3.1), ex, rnd); out.append(line('block', g, n, m.p))
    return out

def guards():
    out = []
    for n, skin, hair, tie in (('Bodyguard', '#E3B08A', None, '#1A1A1C'), ('Bodyguard with earpiece', '#8A5A3C', '#17120F', '#7A1A20')):
        m = M(); suit = '#17181B'
        for x in (.2, .54):
            m.box(x, .06, .26, .74, 0, .1, '#0C0C0D'); m.add('cyl', x, .27, .26, .44, .09, .92, suit)
        m.box(.14, .18, .72, .64, .86, 1.32, suit); m.box(.1, .16, .8, .68, 1.28, 1.52, suit)
        for x in (0, .8): m.add('cyl', x, .32, .2, .36, .9, 1.48, suit); m.add('cyl', x + .02, .34, .16, .3, .78, .91, skin)
        m.box(.41, .14, .18, .05, 1.16, 1.5, '#F6F6F4'); m.box(.47, .12, .06, .04, 1.06, 1.49, tie)
        m.add('cyl', .38, .34, .24, .34, 1.5, 1.62, skin); m.add('cyl', .31, .22, .38, .56, 1.6, 1.8, skin)
        m.box(.33, .19, .34, .07, 1.7, 1.75, '#0B0B0C')                       # dark glasses
        m.add('dome', .31, .22, .38, .56, 1.79, 1.9 if hair else 1.85, hair or skin); m.box(.69, .46, .03, .06, 1.55, 1.72, '#F2F2F2')
        out.append(line('person', 'guard', n, m.p))
    return out

def given(d):
    out = []
    for f in sorted(glob.glob(os.path.join(d, '**', '*.json'), recursive=True)):
        j = json.load(open(f)); 
        if isinstance(j, list): continue                              # the "all" files repeat the single ones
        n = int(os.path.basename(f).split('_')[0]); k = j['kind']
        g = next((g for g, l in GROUPS.get(k, {}).items() if n in l), 'all')
        out.append((k, n, line(k, g, j['name'], [(p['s'], p['x'], p['y'], p['w'], p['d'], p['z'], p['h'], p['c']) for p in j['parts']])))
    out.sort(key=lambda t: (['tower', 'block', 'house', 'car', 'person'].index(t[0]), t[1])); return out

if __name__ == '__main__':
    rnd = random.Random(7); made = rooftops(rnd) + flats(rnd) + rows(rnd) + arches(rnd) + guards(); own = {tuple(l.split('|')[:3:2]) for l in made}
    old = [l for l in open(OUT, encoding='utf-8').read().split('\n') if l] if os.path.exists(OUT) else []
    keep = [l for l in old if tuple(l.split('|')[:3:2]) not in own and l.split('|')[0] not in ('flat', 'row') and not (l.split('|')[0] != 'tower' and l.split('|')[1] in ARCH)]
    for d in sys.argv[1:]:
        g = given(d); ks = {k for k, _, _ in g}; keep = [l for l in keep if l.split('|')[0] not in ks] + [t for _, _, t in g]
    os.makedirs(os.path.dirname(OUT), exist_ok=True); open(OUT, 'w', encoding='utf-8').write('\n'.join(keep + made) + '\n')
    print(len(keep), 'given,', len(made), 'made,', os.path.getsize(OUT), 'bytes')
