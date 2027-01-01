# The models. Read by bake.py; every one is our own.
R0 = np.random.default_rng(7)
def jit(c, a): return tuple(np.array(rgb(c) if isinstance(c, str) else c, float)*(1+(R0.random()-.5)*2*a))
# ---- the ground
for tone, (base, dark, light) in enumerate([('#86ab57', '#769c4b', '#98ba64'), ('#7aa452', '#6a9346', '#8bb35c'), ('#93ad5e', '#839e50', '#a8bd6c')]):
    for i in range(4):
        R0 = np.random.default_rng(40+tone*10+i); M = R0.random((16, 16)); add(f'grass{tone}{i}', tile(lambda x, y: jit(dark if M[x, y] < .1 else light if M[x, y] > .9 else base, .028)))
for i in range(2): add(f'sand{i}', tile(lambda x, y: jit('#dcc792' if R0.random() > .1 else '#cbb47e', .03)))
for d, c in enumerate(['#5fa6b8', '#4a90ad', '#3b7c9f']):
    for i in range(2):
        M = np.random.default_rng(d*5+i).random((16, 16)); add(f'water{d}{i}', tile(lambda x, y: jit(mix(c, '#a8dce0', .22) if M[x, y] > .965 else mix(c, '#1d4f78', .09) if M[x, y] < .07 else c, .014)))
# the bank where water lies lower than the land behind it
for name, fx, fy in (('bankx', 1, 0), ('banky', 0, 1), ('bankxy', 1, 1)):
    v = V(1, 1); 
    for x in range(16):
        for y in range(16):
            k = min(x if fx else 99, y if fy else 99)
            if k < 5: v.o[x, y, 0] = True; v.c[x, y, 0] = jit(['#7d6a45', '#6b583a', '#8b7a55', '#c9e3dd', '#86bcc4'][k], .05)
    add(name, v)
for i in range(3):
    v = V(1, 1); R0 = np.random.default_rng(90+i)
    for _ in range(3):
        x, y = R0.integers(1, 13), R0.integers(2, 14)
        for q in range(R0.integers(2, 4)): v.o[x+q, y-(q if q < 2 else 1) % 16, 0] = True; v.c[x+q, y-(q if q < 2 else 1) % 16, 0] = rgb('#d3f0ee')
    add(f'glint{i}', v)
# ---- roads: one picture for each way the neighbours lie. 1 up right (y-1), 2 down right (x+1), 4 down left (y+1), 8 up left (x-1)
def road(m, bridge=False):
    v = V(1, 6, 11+m); n, e, s_, w = m & 1, m & 2, m & 4, m & 8; lo, hi = 3, 13
    for x in range(16):
        for y in range(16):
            inn = (lo <= x < hi and lo <= y < hi) or (n and y < lo and lo <= x < hi) or (s_ and y >= hi and lo <= x < hi) or (w and x < lo and lo <= y < hi) or (e and x >= hi and lo <= y < hi)
            if m == 0: inn = lo <= x < hi and lo <= y < hi
            if inn: v.box(x, y, 0, x+1, y+1, 1, '#5a5f6b', .045)
            else: v.box(x, y, 0, x+1, y+1, 2, '#bdb9ae' if (x % 4 and y % 4) else '#a9a59b', .03)
    k = bin(m).count('1'); white = '#e9e6d6'
    def dot(x, y, c=white): v.c[x, y, 0] = rgb(c)
    if m in (5, 1, 4):
        for y in range(16):
            if y % 8 in (2, 3, 4, 5) and ((y >= 3 or n) and (y < 13 or s_)): dot(7, y, '#e6c766'); dot(8, y, '#e6c766')
    elif m in (10, 2, 8):
        for x in range(16):
            if x % 8 in (2, 3, 4, 5) and ((x >= 3 or w) and (x < 13 or e)): dot(x, 7, '#e6c766'); dot(x, 8, '#e6c766')
    elif k >= 3:
        for a in range(lo, hi, 2):
            if n: dot(a, 0); dot(a, 1)
            if s_: dot(a, 14); dot(a, 15)
            if w: dot(0, a); dot(1, a)
            if e: dot(14, a); dot(15, a)
    if bridge:
        for a in range(16):
            for on, p in ((not n, (a, 0)), (not s_, (a, 15)), (not w, (0, a)), (not e, (15, a))):
                if on: v.box(p[0], p[1], 2, p[0]+1, p[1]+1, 5 if a % 5 == 0 else 3, '#cfd4d6'); v.put(p[0], p[1], 4, '#8d99a3')
    return v
for m in range(16): add(f'road{m}', road(m)); add(f'bridge{m}', road(m, True))
# ---- zones as a planner colours them, before anything is built
def zone(c, d, k):
    v = V(1, 3, 5)
    for x in range(16):
        for y in range(16):
            edge = x in (0, 15) or y in (0, 15); h = (x+y) % 5 == 0 if k == 0 else (x % 4 == 0 or y % 4 == 0) if k == 1 else (x-y) % 5 == 0
            v.box(x, y, 0, x+1, y+1, 1, d if edge else mix(c, d, .5) if h else c, .03)
    for p in ((1, 1), (14, 1), (1, 14), (14, 14)): v.box(p[0], p[1], 1, p[0]+1, p[1]+1, 3, '#f2efe4')
    return v
ZC = {'r': ('#ecc65c', '#a9782a'), 'c': ('#dd7467', '#9a2f2c'), 'i': ('#a58bc4', '#644a8c')}
for i, k in enumerate('rci'): add('zone'+k, zone(*ZC[k], i))
# ---- houses
GR = '#7da652'; PAVE = '#c9c2b2'
def fence(v, c='#efe9da'):
    for a in range(0, 16):
        if a % 2 == 0: v.box(a, 15, 1, a+1, 16, 3, c); v.box(15, a, 1, 16, a+1, 3, c)
def house(i, wall, roof, kind, seed):
    v = V(1, 34, seed, GR); v.lay(PAVE, 9, 11, 11, 16)
    if kind == 'gable':
        v.box(3, 3, 1, 13, 11, 8, wall); v.gable(3, 3, 13, 11, 8, roof, 'x', wall); v.win('l', 3, 13, 3, 7, 11, gap=3, off=1); v.win('r', 3, 11, 3, 7, 13, gap=3, off=1); v.box(9, 10, 1, 11, 11, 5, '#6b3f2a'); v.box(5, 5, 11, 7, 7, 16, '#9b5a45')
    elif kind == 'hip':
        v.box(3, 2, 1, 13, 12, 12, wall); v.hip(3, 2, 13, 12, 12, roof); v.win('l', 3, 13, 3, 11, 12, floor=5); v.win('r', 2, 12, 3, 11, 13, floor=5); v.box(9, 11, 1, 11, 12, 5, '#4a5a4a'); v.box(8, 12, 6, 12, 14, 7, '#d9d3c3')
    elif kind == 'bay':
        v.box(4, 3, 1, 12, 11, 7, '#d8cdb6'); v.box(3, 2, 7, 13, 13, 13, wall); v.rows(3, 2, 7, 13, 13, 13, '#00000a' if False else '#6b4a30', 3); v.hip(3, 2, 13, 13, 13, roof, 1); v.win('l', 3, 13, 9, 12, 13, gap=2, h=3, frame='#f4efe2'); v.win('r', 2, 13, 9, 12, 13, gap=2, h=3, frame='#f4efe2'); v.win('l', 4, 12, 3, 6, 11, gap=3); v.box(7, 10, 1, 9, 11, 5, '#5a3524')
    elif kind == 'flat':
        v.box(2, 2, 1, 13, 10, 6, wall); v.box(2, 2, 6, 9, 10, 11, '#f5f2ea'); v.box(2, 2, 11, 9, 10, 12, '#b9b4a6'); v.box(9, 2, 6, 13, 10, 7, '#a9825a'); v.win('l', 2, 13, 2, 5, 10, w=3, gap=4, h=3); v.win('r', 2, 10, 2, 5, 13, w=2, gap=3, h=3); v.win('l', 2, 9, 7, 10, 10, w=4, gap=5, h=3); v.lay('#e8e2d2', 2, 11, 9, 16); v.lay('#4fb3cf', 3, 12, 8, 15)
    elif kind == 'row':
        for q, c in enumerate((wall, roof)):
            v.box(1+q*7, 3, 1, 8+q*7, 12, 12, c); v.gable(1+q*7, 3, 8+q*7, 12, 12, '#8f4a3a' if q else '#a95b43', 'y', c, over=0); v.win('l', 1+q*7, 8+q*7, 3, 11, 12, floor=5, gap=3, frame='#f4efe2')
        v.win('r', 3, 12, 3, 11, 15, floor=5); v.box(5, 11, 1, 7, 12, 5, '#3d5a73'); v.box(12, 11, 1, 14, 12, 5, '#7a3b2c')
    if kind != 'flat': v.tree(1, 13, ['round', 'pine', 'pink', 'olive', 'poplar'][seed % 5], g=.85)
    v.tree(13, 1, 'bush'); v.tree(5, 14, 'bush')
    if seed % 2: fence(v)
    add(f'r1{i}', v)
for i, a in enumerate([('#f0e6cf', '#b5553d', 'gable'), ('#e3c9a0', '#9a4a38', 'hip'), ('#b87f55', '#7f3f30', 'bay'), ('#efece4', '#888888', 'flat'), ('#e8b95e', '#7fb0a8', 'row'), ('#a9c3cc', '#4f5f72', 'gable'), ('#d99a86', '#5c6470', 'hip'), ('#7f9f95', '#8f4636', 'bay'), ('#f2dcc2', '#3f6f8a', 'gable'), ('#cfd6c4', '#7a4a38', 'hip'), ('#e6e0f0', '#5a4a78', 'flat'), ('#c9a27a', '#4f5f72', 'row'), ('#f0f0ea', '#c25a3a', 'bay'), ('#b8c9d9', '#8f4636', 'gable'), ('#e9d29a', '#58705f', 'hip')]): house(i, a[0], a[1], a[2], 100+i)
def flats(i, floors, wall, trim, style, seed):
    v = V(1, 70, seed, '#b9b3a3'); z1 = 2+floors*5; x0, y0, x1, y1 = 2, 2, 14, 14; v.lay(GR, 0, 15, 16, 16); v.lay(GR, 15, 0, 16, 16)
    v.box(x0, y0, 1, x1, y1, z1, wall); v.box(x0, y0, 1, x1, y1, 6, trim); v.win('l', x0, x1, 2, 5, y1, w=3, gap=4, h=3, lit=.8, glass='#6f8fa0'); v.win('r', y0, y1, 2, 5, x1, w=3, gap=4, h=3, lit=.6, glass='#6f8fa0')
    for f in range(1, floors):
        z = 2+f*5
        if style == 0:   # balconies on the sunny side
            v.win('l', x0, x1, z, z+4, y1, w=2, gap=4, h=3); v.win('r', y0, y1, z, z+4, x1, gap=3, h=3)
            for a in (3, 9): v.box(a, y1, z-1, a+4, y1+2, z, '#d8d4c8'); v.box(a, y1+1, z, a+4, y1+2, z+2, trim)
        elif style == 1: v.box(x0, y0, z-1, x1, y1, z, trim); v.win('l', x0, x1, z, z+4, y1, w=1, gap=2, h=3); v.win('r', y0, y1, z, z+4, x1, w=1, gap=2, h=3)
        elif style == 2:
            v.win('l', x0, x1, z, z+4, y1, w=2, gap=3, h=3, frame='#f1ecdf'); v.win('r', y0, y1, z, z+4, x1, w=2, gap=3, h=3, frame='#f1ecdf')
            if f % 2: v.box(x1, 6, z-1, x1+1, 11, z+1, trim)
        else:            # a corner of glass
            v.win('l', x0, x1-5, z, z+4, y1, gap=3, h=3); v.win('r', y0, y1-5, z, z+4, x1, gap=3, h=3)
            for a in range(5): 
                for k in range(4): e = (255, 226, 160) if (f*7+seed) % 3 else None; v.put(x1-5+a, y1-1, z+k, '#7fb0c6' if k < 3 else '#e9e6dc', e if k < 3 else None); v.put(x1-1, y1-5+a, z+k, '#7fb0c6' if k < 3 else '#e9e6dc', e if k < 3 else None)
    v.box(x0, y0, z1, x1, y1, z1+1, '#a29c8e'); 
    for a, b in ((0, 1),): v.box(x0, y0, z1+1, x1, y0+1, z1+2, trim); v.box(x0, y0, z1+1, x0+1, y1, z1+2, trim); v.box(x1-1, y0, z1+1, x1, y1, z1+2, trim); v.box(x0, y1-1, z1+1, x1, y1, z1+2, trim)
    v.box(4, 4, z1+1, 8, 8, z1+5, mix(wall, '#888888', .3))
    # what stands on every roof in the quarter: tanks, panels, a dish
    for q in range(1+seed % 3): v.box(9, 4+q*3, z1+1, 11, 6+q*3, z1+2, '#3c5878'); v.cyl(12, 5+q*3, 1, z1+1, z1+4, '#dfe5e8')
    v.put(5, 10, z1+1, '#888888'); v.box(5, 9, z1+2, 6, 12, z1+4, '#eeeeee')
    if style == 0: v.tree(0, 14, 'bush')
    add(f'r2{i}', v)
for i, a in enumerate([(4, '#ead9b5', '#b46a4a', 0), (5, '#d7dfe0', '#5d8299', 1), (4, '#d98f6c', '#8c4b3a', 2), (6, '#e6e1d4', '#7b8a6a', 3), (5, '#e9c884', '#8a6a46', 0), (6, '#b9c9b8', '#58705f', 2), (5, '#dcb7ab', '#8b5a66', 1), (4, '#c9d2dc', '#44607a', 3), (6, '#efe0c4', '#9a5a3a', 1), (5, '#a9b8a0', '#4f6248', 0), (6, '#e2c2b8', '#6a4a5a', 2), (4, '#f0ece0', '#c25a3a', 3)]): flats(i, *a, 200+i)
def big(i, kind, seed):
    v = V(2, 120, seed, '#bab4a5'); v.lay(GR, 0, 0, 32, 4); v.lay(GR, 0, 0, 4, 32); v.lay(GR, 0, 28, 32, 32, ); v.lay(PAVE, 12, 26, 20, 32)
    if kind == 'twin':
        for q, (x, y, h, c) in enumerate(((4, 5, 72, '#e8e0cf'), (17, 13, 56, '#d9b28e'))):
            v.box(x, y, 1, x+12, y+13, h, c); v.box(x+4, y, 1, x+8, y+13, h+3, '#8d9aa5' if not q else '#8b5a48')
            v.win('l', x, x+4, 4, h-1, y+13, w=2, gap=3, h=3, floor=4); v.win('l', x+8, x+12, 4, h-1, y+13, w=2, gap=3, h=3, floor=4); v.win('l', x+4, x+8, 4, h-1, y+13, w=2, gap=3, h=3, floor=4, glass='#3f6076'); v.win('r', y, y+13, 4, h-1, x+12, w=2, gap=3, h=3, floor=4)
            for z in range(7, h-3, 4): v.box(x, y+13, z-1, x+4, y+14, z+1, '#f4f0e6'); v.box(x+8, y+13, z-1, x+12, y+14, z+1, '#f4f0e6')
            v.box(x, y, h, x+12, y+13, h+1, '#a49d8e'); v.cyl(x+10, y+3, 1.5, h+1, h+5, '#dfe5e8'); v.box(x+6, y+5, h+3, x+7, y+6, h+10, '#b8434a')
    elif kind == 'terrace':
        for q, (a, h) in enumerate(((5, 30), (8, 52), (11, 74))):
            v.box(a, a, 1, 28, 28, h, '#f0ede4' if q % 2 == 0 else '#dfe6e6'); 
            v.win('l', a, 28, 4, h, 28, w=3, gap=4, h=3, floor=5, glass='#557f92'); v.win('r', a, 28, 4, h, 28, w=3, gap=4, h=3, floor=5, glass='#557f92')
        v.cut(5, 22, 52, 32, 32, 120); v.cut(22, 5, 52, 32, 32, 120); v.cut(5, 25, 30, 32, 32, 120); v.cut(25, 5, 30, 32, 32, 120)
        for h, e in ((52, 22), (74, 22)): v.win('l', 11, e, 32 if h == 52 else 54, h, e+(3 if h == 52 else 0), w=3, gap=4, h=3, floor=5, glass='#557f92'); v.win('r', 11, e, 32 if h == 52 else 54, h, e+(3 if h == 52 else 0), w=3, gap=4, h=3, floor=5, glass='#557f92')
        for q in range(5): v.tree(8+q*4, 26, 'bush', 30); v.tree(26, 8+q*4, 'bush', 30)
        for q in range(3): v.tree(13+q*4, 23, 'bush', 52)
        v.box(14, 14, 74, 19, 19, 80, '#c9d3d6')
    else:
        v.box(5, 6, 1, 27, 17, 60, '#c98f6b'); v.box(5, 17, 1, 16, 28, 44, '#d9a884')
        v.win('l', 16, 27, 4, 59, 17, w=2, gap=3, h=3, floor=5, frame='#f3ead8'); v.win('r', 6, 17, 4, 59, 27, w=2, gap=3, h=3, floor=5, frame='#f3ead8'); v.win('l', 5, 16, 4, 43, 28, w=2, gap=3, h=3, floor=5, frame='#f3ead8'); v.win('r', 17, 28, 4, 43, 16, w=2, gap=3, h=3, floor=5, frame='#f3ead8')
        v.hip(5, 6, 27, 17, 60, '#6f4a44'); v.box(5, 17, 44, 16, 28, 45, '#a49d8e'); v.tree(8, 21, 'round', 45); v.tree(12, 24, 'round', 45, .8); v.lay('#4fb3cf', 19, 20, 28, 26)
    for p in ((1, 1), (1, 9), (1, 18), (29, 2), (21, 1), (2, 29), (27, 29)): v.tree(*p, ['round', 'poplar'][sum(p) % 2])
    add(f'r3{i}', v)
for i, k in enumerate(('twin', 'terrace', 'court')): big(i, k, 300+i)
# ---- shops
def awning(v, x0, x1, y, z, a, b='#f4efe2'):
    for x in range(x0, x1): v.box(x, y, z, x+1, y+2, z+1, a if (x//1) % 2 else b); v.box(x, y+2, z-1, x+1, y+3, z, a if x % 2 else b)
def shop(i, wall, col, kind, seed):
    v = V(1, 40, seed, PAVE)
    if kind == 'grocer':
        v.box(2, 2, 1, 14, 11, 12, wall); v.win('l', 2, 14, 2, 6, 11, w=3, gap=4, h=4, lit=1, glass='#9cc3cc'); v.win('l', 2, 14, 8, 11, 11, gap=3, h=3); v.win('r', 2, 11, 2, 11, 14, gap=3, floor=6, h=3); awning(v, 2, 14, 11, 7, col); v.box(2, 2, 12, 14, 11, 13, col)
        for q, c in enumerate(('#d2452f', '#e9a13b', '#6fa83e', '#8f4a86')): v.box(3+q*3, 13, 1, 5+q*3, 15, 2, '#9a7146'); v.box(3+q*3, 13, 2, 5+q*3, 15, 3, c, .15)
    elif kind == 'tea':
        v.box(2, 2, 1, 9, 9, 8, wall); v.hip(2, 2, 9, 9, 8, col); v.win('l', 2, 9, 2, 7, 9, w=2, gap=3, h=4, lit=1); v.win('r', 2, 9, 2, 7, 9, w=2, gap=3, h=4, lit=1); v.lay(GR, 9, 0, 16, 9); v.tree(12, 3, 'round', g=1.2)
        for p, c in (((3, 12), col), ((9, 12), '#e9dfc6'), ((13, 9), col)): v.box(p[0], p[1], 1, p[0]+1, p[1]+1, 5, '#8a8a8a'); v.cyl(p[0]+.5, p[1]+.5, 2.6, 5, 6, c); v.put(p[0], p[1], 6, c); v.put(p[0]+2, p[1]+1, 1, '#f4efe2'); v.put(p[0]-1, p[1]+1, 1, '#7a4a30')
    elif kind == 'corner':
        v.box(2, 2, 1, 13, 13, 9, wall); v.box(2, 2, 9, 13, 13, 10, col); v.win('l', 2, 13, 2, 7, 13, w=4, gap=5, h=5, lit=1, glass='#9cc3cc'); v.win('r', 2, 13, 2, 7, 13, w=4, gap=5, h=5, lit=1, glass='#9cc3cc'); v.box(4, 12, 10, 11, 13, 14, '#2f3650')
        for q in range(5, 10): v.put(q, 12, 12, '#ffd36a', (255, 211, 106)); v.put(q, 12, 11, '#2f3650')
        v.box(4, 4, 10, 7, 7, 12, '#a7adb2')
    elif kind == 'fuel':
        v.lay('#6a6e78'); v.box(1, 1, 1, 8, 7, 7, wall); v.win('l', 1, 8, 2, 6, 7, w=5, gap=6, h=3, lit=1); v.box(4, 9, 8, 15, 15, 10, col); v.box(4, 9, 8, 15, 15, 9, '#f4efe2')
        for p in ((6, 11), (13, 11), (6, 14), (13, 14)): v.box(p[0], p[1], 1, p[0]+1, p[1]+1, 8, '#dddddd')
        v.box(8, 12, 1, 9, 14, 4, '#d2452f'); v.box(11, 12, 1, 12, 14, 4, '#3f6fa8')
    elif kind == 'market':
        for q, c in enumerate(('#d2452f', '#3f7fa8', '#e2a53c', '#5d9a55')):
            x, y = 1+(q % 2)*8, 1+(q//2)*8; v.box(x, y, 1, x+6, y+3, 3, '#a87c4e'); v.box(x, y, 3, x+6, y+3, 4, ('#c8552f', '#7fae43', '#e0b13c', '#a54a72')[q], .25)
            for p in ((x, y), (x+5, y), (x, y+4), (x+5, y+4)): v.box(p[0], p[1], 1, p[0]+1, p[1]+1, 7, '#dddddd')
            for a in range(6): v.box(x+a, y, 7, x+a+1, y+5, 8, c if a % 2 else '#f4efe2')
    add(f'c1{i}', v)
for i, a in enumerate([('#eadfc8', '#3f8f63', 'grocer'), ('#d9b98f', '#b5483a', 'tea'), ('#e7e4da', '#35507c', 'corner'), ('#e9e4d8', '#d9542f', 'fuel'), ('#eadfc8', '#b5483a', 'market'), ('#c98a72', '#7a2f4a', 'grocer'), ('#dfe7e0', '#2f7f7a', 'tea'), ('#f0e2c0', '#8a4a9a', 'corner'), ('#c9d2dc', '#c25a3a', 'market'), ('#e8d0b0', '#3f6f3a', 'grocer')]): shop(i, *a, 400+i)
def office(i, floors, wall, glass, style, seed):
    v = V(1, 70, seed, PAVE); z1 = 2+floors*5; v.box(1, 1, 1, 14, 14, z1, wall)
    v.win('l', 1, 14, 2, 6, 14, w=5, gap=6, h=4, lit=1, glass='#9cc3cc'); v.win('r', 1, 14, 2, 6, 14, w=5, gap=6, h=4, lit=1, glass='#9cc3cc')
    for f in range(1, floors):
        z = 2+f*5
        if style == 0: v.win('l', 1, 14, z, z+4, 14, w=11, gap=12, h=3, glass=glass, lit=.5); v.win('r', 1, 14, z, z+4, 14, w=11, gap=12, h=3, glass=glass, lit=.5)
        elif style == 1: v.win('l', 1, 14, z, z+4, 14, w=2, gap=3, h=4, glass=glass, lit=.55); v.win('r', 1, 14, z, z+4, 14, w=2, gap=3, h=4, glass=glass, lit=.55)
        else: v.win('l', 1, 14, z, z+4, 14, w=1, gap=2, h=4, glass=glass, lit=.5); v.win('r', 1, 14, z, z+4, 14, w=1, gap=2, h=4, glass=glass, lit=.5)
    v.box(1, 1, z1, 14, 14, z1+1, '#9a9a98'); v.box(3, 3, z1+1, 8, 7, z1+4, '#b8bcbd'); v.box(9, 3, z1+1, 12, 6, z1+3, '#7f888e')
    if style == 1:
        v.box(13, 5, 10, 15, 8, z1-3, '#b5304a')
        for z in range(12, z1-4, 3): v.put(14, 6, z, '#ffe6b0', (255, 230, 176)); v.put(14, 6, z+1, '#ffe6b0', (255, 230, 176))
    if style == 2: v.box(6, 10, z1+1, 7, 11, z1+10, '#c9c9c9'); v.put(6, 10, z1+10, '#ff5a4a', (255, 90, 74))
    add(f'c2{i}', v)
for i, a in enumerate([(5, '#dcd8cc', '#5b8ea8', 0), (6, '#ead6b0', '#4a6f86', 1), (7, '#8fa3ad', '#6fb0c4', 2), (4, '#b56a52', '#567f8f', 1), (6, '#f0eee8', '#3f6f8a', 0), (7, '#c9c2b2', '#4f8f9f', 2), (5, '#e6d2c0', '#5b7f98', 1), (8, '#9aa8b2', '#8fc0d0', 0)]): office(i, *a, 450+i)
def tower(i, kind, seed):
    v = V(2, 136, seed, PAVE)
    if kind == 'glass':
        v.box(4, 4, 1, 28, 28, 10, '#d8d4c8'); v.win('l', 4, 28, 2, 9, 28, w=5, gap=6, h=6, lit=1, glass='#a9ccd2'); v.win('r', 4, 28, 2, 9, 28, w=5, gap=6, h=6, lit=1, glass='#a9ccd2')
        v.box(6, 6, 10, 26, 26, 92, '#5f93ad'); v.win('l', 6, 26, 11, 92, 26, w=2, gap=3, h=3, floor=4, glass='#74b4cc', off=0, lit=.45); v.win('r', 6, 26, 11, 92, 26, w=2, gap=3, h=3, floor=4, glass='#74b4cc', off=0, lit=.45)
        for q in range(11): v.box(6+q, 6, 92+q, 26, 26, 93+q, '#5f93ad'); v.win('l', 6+q, 26, 92+q, 93+q, 26, w=2, gap=3, h=1, glass='#74b4cc', off=0, lit=0)
        v.box(23, 9, 103, 24, 10, 120, '#d8dde0'); v.put(23, 9, 120, '#ff5a4a', (255, 90, 74))
    elif kind == 'mall':
        v.box(2, 2, 1, 30, 27, 14, '#e6dcc8'); v.box(2, 2, 14, 30, 27, 15, '#b9b2a2'); v.win('l', 2, 30, 2, 8, 27, w=5, gap=7, h=6, lit=1, glass='#a9ccd2'); v.win('r', 2, 27, 2, 8, 30, w=5, gap=7, h=6, lit=1, glass='#a9ccd2')
        for x in range(2, 30): v.box(x, 27, 9, x+1, 29, 10, '#c0483a' if x//2 % 2 else '#f4efe2')
        for q in range(9): h = int(8*math.sin((q+1)/10*math.pi))+15; v.box(10+q, 5, 15, 11+q, 24, h, '#8fc4d2', .05); v.rows(10+q, 5, 15, 11+q, 24, h, '#e9f4f5', 4, 'x')
        v.box(22, 4, 15, 27, 9, 30, '#2f3e66'); 
        for z in range(18, 28, 2):
            for a in range(23, 26): v.put(a, 8, z, '#ffd36a', (255, 211, 106)); v.put(26, a-18, z, '#ffd36a', (255, 211, 106))
        v.tree(3, 29, 'round'); v.tree(26, 29, 'round')
    else:
        v.box(3, 3, 1, 29, 29, 34, '#d9c7a6'); v.win('l', 3, 29, 3, 33, 29, w=2, gap=4, h=4, floor=6, frame='#f5eedc'); v.win('r', 3, 29, 3, 33, 29, w=2, gap=4, h=4, floor=6, frame='#f5eedc'); v.box(3, 3, 34, 29, 29, 35, '#a39a86')
        v.box(8, 8, 35, 24, 24, 78, '#cdb68f'); v.win('l', 8, 24, 37, 77, 24, w=2, gap=4, h=4, floor=6, frame='#f5eedc'); v.win('r', 8, 24, 37, 77, 24, w=2, gap=4, h=4, floor=6, frame='#f5eedc'); v.hip(8, 8, 24, 24, 78, '#4f7f78'); v.box(15, 15, 86, 17, 17, 98, '#e7d9a8'); v.put(16, 16, 98, '#ffe6a0', (255, 230, 160))
    add(f'c3{i}', v)
for i, k in enumerate(('glass', 'mall', 'stone')): tower(i, k, 480+i)
# ---- work
DIRT = '#a39a86'
def works(i, kind, seed):
    v = V(1, 50, seed, DIRT)
    if kind == 'saw':
        v.box(1, 2, 1, 14, 13, 8, '#b06a50'); v.rows(1, 2, 1, 14, 13, 8, '#8c4f3c', 2)
        for q in range(3):
            for k in range(4): v.box(1+q*4+(k), 2, 8+k, 5+q*4+(1 if q == 2 else 0), 13, 9+k, '#8b959c' if k < 3 else '#a9b2b8'); 
        v.win('l', 1, 14, 3, 7, 13, w=2, gap=4, h=3, lit=.6); v.win('r', 2, 13, 2, 7, 14, w=3, gap=5, h=4, glass='#4d5963', lit=.2)
    elif kind == 'shed':
        v.box(1, 1, 1, 15, 11, 8, '#8fa6ae'); v.rows(1, 1, 1, 15, 11, 8, '#748c95', 2, 'x'); v.gable(1, 1, 15, 11, 8, '#c8643c', 'x', '#8fa6ae', 0); v.box(3, 10, 1, 7, 11, 6, '#5a646b'); v.box(9, 10, 1, 13, 11, 6, '#5a646b')
        for p in ((2, 13), (4, 13), (9, 13)): v.box(p[0], p[1], 1, p[0]+2, p[1]+2, 3, '#b58a55', .1)
    elif kind == 'silo':
        for p in ((4, 4), (4, 11), (11, 4)): v.cyl(p[0], p[1], 3, 1, 18, '#d9dcd6'); v.cyl(p[0], p[1], 3, 18, 21, '#b9bdb8', r2=.5)
        v.box(8, 8, 1, 14, 14, 9, '#c9a46a'); v.hip(8, 8, 14, 14, 9, '#7f5a3c'); v.win('l', 8, 14, 3, 7, 14); v.box(4, 4, 19, 12, 5, 20, '#8a8f8d')
    else:
        v.box(1, 1, 1, 9, 15, 7, '#d3cdbf'); v.box(1, 1, 7, 9, 15, 8, '#77818a'); v.win('r', 1, 15, 2, 6, 9, w=3, gap=5, h=3, glass='#54616b', lit=.4)
        for q, c in enumerate(('#c25a3a', '#3f6f9a', '#d9a441', '#4f8a63')): v.box(11, 1+q*4, 1, 15, 4+q*4, 4, c); v.rows(11, 1+q*4, 1, 15, 4+q*4, 4, '#2a2a2a', 9, 'x')
        v.box(11, 1, 4, 15, 4, 7, '#3f6f9a'); v.box(11, 9, 4, 15, 12, 7, '#c25a3a')
    add(f'i1{i}', v)
for i, k in enumerate(('saw', 'shed', 'silo', 'yard')): works(i, k, 500+i)
def plant(i, kind, seed):
    v = V(2, 84, seed, DIRT); v.lay('#77777a', 0, 27, 32, 32)
    if kind == 'mill':
        v.box(3, 3, 1, 27, 17, 20, '#a95c47'); v.rows(3, 3, 1, 27, 17, 20, '#86463a', 2); v.win('l', 3, 27, 4, 19, 17, w=2, gap=4, h=5, floor=8, frame='#e8d9bb', lit=.5); v.win('r', 3, 17, 4, 19, 27, w=2, gap=4, h=5, floor=8, frame='#e8d9bb', lit=.5); v.gable(3, 3, 27, 17, 20, '#6b7378', 'x', '#a95c47', 0)
        v.cyl(7, 22, 2.6, 1, 52, '#b26a52', r2=1.8); v.cyl(7, 22, 2, 46, 48, '#f0eadb'); v.cyl(7, 22, 2, 50, 53, '#5c3a33'); v.box(13, 19, 1, 27, 26, 9, '#c9bfa8'); v.box(13, 19, 9, 27, 26, 10, '#77818a'); v.win('l', 13, 27, 2, 8, 26, w=3, gap=5, h=5, glass='#54616b', lit=.5)
    elif kind == 'tanks':
        for p, c in (((8, 8), '#e5e3da'), ((22, 8), '#e5e3da'), ((8, 21), '#c9d7d8')): v.cyl(p[0], p[1], 6, 1, 14, c); v.cyl(p[0], p[1], 6, 14, 17, '#c3c6c2', r2=2); v.cyl(p[0], p[1], 6, 5, 6, '#c25a3a')
        v.box(17, 17, 1, 28, 25, 11, '#8fa6ae'); v.win('l', 17, 28, 3, 10, 25, w=2, gap=3, h=3, lit=.7); v.box(20, 18, 11, 23, 21, 40, '#9aa3a8'); v.rows(20, 18, 11, 23, 21, 40, '#c25a3a', 8); v.put(21, 19, 40, '#ff8a4a', (255, 150, 80)); v.box(14, 8, 9, 17, 9, 10, '#d9a441'); v.box(8, 13, 9, 9, 16, 10, '#d9a441')
    else:
        v.box(3, 3, 1, 29, 25, 13, '#dfe2df'); v.box(3, 3, 10, 29, 25, 13, '#2f6f8f'); v.win('l', 3, 29, 3, 9, 25, w=6, gap=8, h=5, glass='#7fa9b8', lit=.9); v.win('r', 3, 25, 3, 9, 29, w=6, gap=8, h=5, glass='#7fa9b8', lit=.9); v.box(3, 3, 13, 29, 25, 14, '#aab0b0')
        for a in range(5, 27, 5):
            for b in range(5, 22, 5): v.box(a, b, 14, a+3, b+3, 15, '#2f4f78'); v.box(a, b, 15, a+3, b+1, 16, '#3f6a9a')
    add(f'i2{i}', v)
for i, k in enumerate(('mill', 'tanks', 'lab')): plant(i, k, 530+i)
# ---- what the town hall builds
def wind(f):
    v = V(1, 74, 600, GR); v.cyl(8, 8, 2.2, 1, 3, '#b9b3a3'); v.cyl(8, 8, 1.3, 3, 46, '#f1f2ee', r2=.9); v.box(7, 7, 46, 9, 11, 49, '#dfe3e4')
    for k in range(3):
        a = math.radians(f*30+k*120)
        for r in range(1, 19):
            for q in range(2 if r < 9 else 1): v.put(8+math.cos(a)*r+(q if abs(math.sin(a)) > .5 else 0), 11, 47.5+math.sin(a)*r+(q if abs(math.sin(a)) <= .5 else 0), '#fbfbf7' if r < 16 else '#d2452f')
    v.put(8, 11, 47, '#9aa3a8'); v.tree(2, 12, 'bush'); v.tree(13, 3, 'bush'); add(f'wind{f}', v)
for f in range(4): wind(f)
v = V(2, 90, 610, '#8a8478'); v.box(2, 2, 1, 20, 18, 24, '#a3adb0'); v.rows(2, 2, 1, 20, 18, 24, '#8b979b', 3); v.win('l', 2, 20, 4, 22, 18, w=2, gap=4, h=3, floor=7, lit=.8); v.win('r', 2, 18, 4, 22, 20, w=2, gap=4, h=3, floor=7, lit=.8); v.box(2, 2, 24, 20, 18, 25, '#5f6a6f')
for q in (5, 13):
    v.cyl(q, 7, 2.6, 24, 66, '#d9d5ca', r2=2)
    for z in (58, 62): v.cyl(q, 7, 2.1, z, z+2, '#c0483a')
    v.cyl(q, 7, 2, 66, 67, '#3a3a3a'); v.put(q+1, 8, 66, '#ff5a4a', (255, 90, 74))
v.cyl(25, 9, 5.6, 1, 30, '#cfcabd', r2=4); v.cyl(25, 9, 3.4, 29, 30, '#6a6a68')
for q in range(8): v.box(3+q//2, 22+q//2, 1+q//2, 17-q//2, 30-q//2, 2+q//2, '#33322f', .2)
v.box(20, 20, 1, 30, 29, 8, '#b06a50'); v.win('l', 20, 30, 3, 7, 29, w=2, gap=3, h=3, lit=.9); v.box(20, 20, 8, 30, 29, 9, '#77818a'); add('coal', v)
v = V(1, 20, 620, '#9fb0a0'); v.box(2, 2, 1, 10, 9, 8, '#e0d8c2'); v.hip(2, 2, 10, 9, 8, '#3f7f9a'); v.win('l', 2, 10, 2, 7, 9, w=2, gap=3, h=3, lit=.7)
for q in (4, 8): v.box(q, 11, 1, q+2, 16, 3, '#4f8fb0'); v.box(q, 11, 3, q+2, 12, 5, '#4f8fb0')
v.cyl(12, 5, 2, 1, 7, '#4f8fb0'); v.cyl(12, 5, 2, 7, 8, '#dfe9ec'); add('pump', v)
v = V(1, 50, 630, GR)
for p in ((4, 4), (11, 4), (4, 11), (11, 11)): v.box(p[0], p[1], 1, p[0]+1, p[1]+1, 24, '#8c979c')
for z in (8, 16): v.box(4, 11, z, 12, 12, z+1, '#8c979c'); v.box(11, 4, z, 12, 12, z+1, '#8c979c')
v.cyl(8, 8, 6, 24, 34, '#d8e6ea'); v.cyl(8, 8, 6, 28, 30, '#3f7f9a'); v.cyl(8, 8, 6, 34, 39, '#3f7f9a', r2=1); v.box(7, 7, 1, 9, 9, 24, '#a8b2b6'); add('tank', v)
v = V(1, 22, 640, GR); v.lay('#d9cfb2', 7, 0, 9, 16); v.lay('#d9cfb2', 0, 7, 16, 9); v.cyl(8, 8, 3, 1, 2, '#cfcabd'); v.cyl(8, 8, 2, 1, 2, '#58b2cb'); v.box(8, 8, 2, 9, 9, 5, '#bfe6ee')
for p, k in (((2, 2), 'round'), ((12, 2), 'pink'), ((2, 12), 'pink'), ((12, 12), 'round')): v.tree(*p, k)
add('park0', v)
v = V(1, 22, 641, GR); v.lay('#dcc792', 2, 7, 9, 14); v.box(3, 8, 1, 4, 9, 6, '#c0483a'); v.box(7, 8, 1, 8, 9, 6, '#c0483a'); v.box(3, 8, 6, 8, 9, 7, '#c0483a'); v.box(5, 8, 3, 6, 9, 4, '#3f6fa8')
for q in range(5): v.box(11, 6+q, 1, 13, 7+q, 7-q, '#e2a53c')
v.tree(3, 2, 'round'); v.tree(12, 2, 'pine'); v.tree(13, 13, 'bush'); add('park1', v)
v = V(1, 24, 642, GR)
for p, k in (((2, 3), 'pine'), ((7, 2), 'round'), ((12, 4), 'poplar'), ((3, 9), 'poplar'), ((11, 11), 'round')): v.tree(*p, k)
v.box(6, 12, 1, 9, 13, 2, '#8a5f3c'); add('park2', v)
v = V(2, 30, 650, GR); v.cyl(21, 20, 8, 0, 1, '#d9cfb2'); v.cyl(21, 20, 7, 0, 1, '#58aec6', .04); v.lay('#d9cfb2', 0, 8, 32, 10); v.lay('#d9cfb2', 8, 0, 10, 32); v.cyl(9, 9, 5, 0, 1, '#d9cfb2'); v.cyl(9, 9, 4, 1, 2, '#efe9da')
for a in range(6): v.box(9+3.4*math.cos(a*1.047), 9+3.4*math.sin(a*1.047), 2, 10+3.4*math.cos(a*1.047), 10+3.4*math.sin(a*1.047), 8, '#f4f0e4')
v.cyl(9.5, 9.5, 4.4, 8, 12, '#4f7f78', r2=.8)
for p, k in (((2, 2), 'round'), ((15, 2), 'pink'), ((22, 3), 'round'), ((28, 4), 'pine'), ((3, 15), 'round'), ((2, 21), 'poplar'), ((4, 27), 'pink'), ((12, 28), 'round'), ((29, 13), 'poplar'), ((28, 27), 'round')): v.tree(*p, k)
v.box(19, 19, 1, 22, 20, 2, '#a9703c'); add('bigpark', v)
v = V(1, 12, 660, GR)
for q in range(3): 
    for k in range(3): v.box(1, 2+q*5+k, 2+(2-k), 15, 3+q*5+k, 3+(2-k), '#2f4f86' if k else '#4a74ad', .06)
    for x in (4, 8, 12): v.box(x, 2+q*5, 4, x+1, 3+q*5, 5, '#a9c0d8')
add('solar', v)
v = V(2, 50, 670, PAVE); v.lay(GR, 0, 0, 32, 5); v.lay(GR, 0, 0, 5, 32); v.box(5, 5, 1, 27, 22, 16, '#efe3c8'); v.win('l', 5, 27, 3, 15, 22, w=2, gap=4, h=4, floor=6, frame='#c9b68c', lit=.6); v.win('r', 5, 22, 3, 15, 27, w=2, gap=4, h=4, floor=6, frame='#c9b68c', lit=.6); v.hip(5, 5, 27, 22, 16, '#a24f3b')
v.box(12, 20, 1, 20, 26, 14, '#f5edda'); v.gable(12, 20, 20, 26, 14, '#a24f3b', 'y', '#f5edda', 0)
for x in (12, 14, 17, 19): v.box(x, 25, 1, x+1, 26, 12, '#ffffff')
v.box(15, 25, 1, 17, 26, 8, '#6b3f2a'); v.box(14, 10, 20, 18, 14, 34, '#f5edda'); v.box(15, 13, 28, 17, 14, 31, '#ffe6a0'); v.put(15, 13, 29, '#ffe6a0', (255, 230, 160)); v.put(16, 13, 29, '#ffe6a0', (255, 230, 160)); v.hip(14, 10, 18, 14, 34, '#4f7f78'); v.box(16, 12, 37, 17, 13, 44, '#8a8a8a'); v.box(17, 12, 41, 20, 13, 44, '#c8303a')
for p in ((4, 27), (26, 27), (1, 10), (1, 20), (12, 1), (22, 1)): v.tree(*p, 'round')
add('hall', v)
# ---- being built
for n in (1, 2):
    v = V(n, 30*n, 700+n, '#a98f66'); w = 16*n
    v.box(3, 3, 1, w-3, w-3, 3, '#b9b3a3')
    for a in range(3, w-3, 4):
        for z in range(3, 12*n+2): v.put(a, w-3, z, '#d9a441'); v.put(w-3, a, z, '#d9a441'); v.put(a, 3, z, '#c08f38')
    for z in range(6, 12*n+2, 5): v.box(3, w-3, z, w-2, w-2, z+1, '#8a6a3c'); v.box(w-3, 3, z, w-2, w-2, z+1, '#8a6a3c')
    v.box(5, 5, 3, w-5, w-5, 5+5*n, '#c7bfae'); v.box(1, w-3, 1, 3, w-1, 3, '#c25a3a'); add(f'build{n}', v)
# ---- trees that stand wild, a lamp
for i, l in enumerate((((3, 3, 'pine'), (9, 5, 'pine'), (5, 11, 'pine')), ((4, 4, 'round'), (11, 8, 'round')), ((3, 9, 'poplar'), (7, 4, 'round'), (12, 11, 'bush')), ((8, 8, 'round'),), ((3, 4, 'olive'), (10, 4, 'olive'), (6, 11, 'olive')), ((8, 6, 'pine'), (4, 12, 'bush')))):
    v = V(1, 24, 720+i)
    for x, y, k in l: v.tree(x, y, k, 0)
    add(f'tree{i}', v)
v = V(1, 16, 740); v.box(14, 14, 1, 15, 15, 11, '#4a5060'); v.box(13, 14, 11, 15, 15, 12, '#4a5060'); v.put(13, 14, 11, '#fff2c8', (255, 236, 180)); v.put(12, 14, 11, '#fff2c8', (255, 236, 180)); add('lamp', v)
# ---- what drives: toward 0 down right (x+), 1 down left (y+), 2 up left (x-), 3 up right (y-)
def car(name, col, L, H, roof=None, wd=3):
    for d in range(4):
        v = V(1, 12, 800); lx = d in (0, 2); a, b = 8-L//2, 8-L//2+L; c, e = 7, 7+wd
        def B(p0, q0, z0, p1, q1, z1, k): v.box(*((p0, q0) if lx else (q0, p0)), z0, *((p1, q1) if lx else (q1, p1)), z1, k, .02)
        B(a, c, 0, b, e, 1, '#2a2c33'); B(a, c, 1, b, e, H-1 if roof else H, col)
        f = d in (0, 1); 
        if roof: B(a+1 if f else a+2, c, H-1, b-2 if f else b-1, e, H, '#9cc8d8'); B(a+1 if f else a+2, c, H, b-2 if f else b-1, e, H+1, roof)
        fr = b-1 if f else a; bk = a if f else b-1
        for q in (c, e-1): p = (fr, q) if lx else (q, fr); v.put(p[0], p[1], 1, '#fff6d8', (255, 244, 200)); p = (bk, q) if lx else (q, bk); v.put(p[0], p[1], 1, '#c8303a', (255, 70, 60))
        if L > 8:
            for t_ in range(a+1, b-1, 2):
                for q in (c, e-1): p = (t_, q) if lx else (q, t_); v.put(p[0], p[1], H-2, '#a8d4e0', (255, 230, 170))
        day, night = v.draw(); S[f'{name}{d}'] = (1, day, night)
for i, c in enumerate(('#c8402f', '#3f6fae', '#e9e6dc', '#4a4f58', '#e2b33c', '#5f9a72')): car(f'car{i}_', c, 6, 3, c)
car('van_', '#f2efe6', 7, 5); car('bus_', '#2f7fa8', 12, 6)

# ---- sewers, gas and the services (stage 2)
v = V(2, 40, 810, DIRT); v.lay(PAVE, 0, 24, 32, 32)
for cx, cy in ((9, 9), (23, 9)): v.cyl(cx, cy, 7, 1, 5, '#8a9094'); v.cyl(cx, cy, 6, 4, 5, '#5f8a6a'); v.box(cx-6, cy, 5, cx+6, cy+1, 6, '#c9c2b2')
v.box(4, 18, 1, 16, 27, 10, '#b7ad9a'); v.gable(4, 18, 16, 27, 10, '#6b7378', 'x', '#b7ad9a'); v.win('l', 4, 16, 3, 8, 27, w=2, gap=3, h=3, lit=.5); v.box(20, 19, 1, 29, 27, 6, '#9aa3a8'); v.cyl(25, 23, 2, 6, 14, '#c9c2b2')
v.tree(30, 2, 'bush'); v.tree(1, 30, 'round'); add('sewage', v)
v = V(2, 60, 820, DIRT); v.lay(PAVE, 0, 26, 32, 32)
v.cyl(11, 11, 9, 1, 30, '#7f8f9a'); v.rows(2, 2, 1, 20, 20, 30, '#5f6f7a', 6); v.cyl(11, 11, 9, 30, 32, '#c9d2d8', r2=6); v.box(10, 1, 1, 12, 2, 32, '#5f6a72')
v.box(22, 16, 1, 30, 26, 9, '#dfe2df'); v.box(22, 16, 9, 30, 26, 10, '#c25a3a'); v.win('l', 22, 30, 3, 7, 26, w=2, gap=3, h=3, lit=.6); v.cyl(26, 8, 2, 1, 22, '#9aa3a8'); v.put(26, 8, 22, '#4fa8ff', (120, 180, 255)); add('gasw', v)
v = V(2, 44, 830, PAVE); v.lay(GR, 0, 0, 32, 4)
v.box(4, 6, 1, 28, 24, 13, '#b5483a'); v.rows(4, 6, 1, 28, 24, 13, '#8e3a2e', 3); v.box(4, 6, 13, 28, 24, 14, '#e8e0cf')
for x in (6, 14, 22): v.box(x, 23, 1, x+6, 24, 9, '#e8e0cf'); v.box(x+1, 23, 1, x+5, 24, 8, '#c8303a')
v.box(20, 8, 14, 26, 14, 30, '#b5483a'); v.box(20, 8, 30, 26, 14, 31, '#e8e0cf'); v.put(23, 14, 24, '#ffe08a', (255, 220, 140)); v.box(6, 27, 1, 13, 30, 5, '#c8303a'); add('fire', v)
v = V(1, 36, 840, PAVE); v.lay(GR, 0, 0, 16, 3)
v.box(2, 3, 1, 14, 13, 14, '#3f5f8a'); v.box(2, 3, 14, 14, 13, 15, '#e8e6e0'); v.win('l', 2, 14, 3, 13, 13, w=2, gap=3, h=3, glass='#cfe3f0', lit=.7); v.win('r', 3, 13, 3, 13, 14, w=2, gap=3, h=3, glass='#cfe3f0', lit=.7)
v.box(7, 12, 1, 9, 13, 6, '#22324a'); v.box(7, 7, 15, 9, 9, 18, '#e8e6e0'); v.put(8, 8, 18, '#5fa8ff', (90, 160, 255)); add('police', v)
v = V(2, 44, 850, PAVE); v.lay(GR, 0, 0, 32, 5); v.lay(GR, 0, 0, 5, 32)
v.box(5, 5, 1, 28, 20, 18, '#f4f4f0'); v.win('l', 5, 28, 3, 17, 20, w=3, gap=4, h=3, floor=5, glass='#8fc0d0', lit=.8); v.win('r', 5, 20, 3, 17, 28, w=3, gap=4, h=3, floor=5, glass='#8fc0d0', lit=.8); v.box(5, 5, 18, 28, 20, 19, '#c9d2d8')
v.box(13, 9, 19, 19, 11, 25, '#c8303a'); v.box(15, 7, 19, 17, 13, 25, '#c8303a'); v.box(10, 20, 1, 22, 27, 6, '#e0e4e0'); v.box(14, 26, 1, 18, 27, 5, '#8fc0d0'); v.tree(28, 28, 'round'); add('clinic', v)
v = V(2, 44, 860, GR); v.lay('#c9a27a', 18, 4, 30, 28)
v.box(3, 4, 1, 16, 28, 12, '#e6c58a'); v.rows(3, 4, 1, 16, 28, 12, '#c9a06a', 4); v.gable(3, 4, 16, 28, 12, '#a24f3b', 'y', '#e6c58a'); v.win('l', 3, 16, 3, 10, 28, w=2, gap=3, h=3, frame='#f4efe2', lit=.6); v.win('r', 4, 28, 3, 10, 16, w=2, gap=3, h=3, frame='#f4efe2', lit=.6)
v.box(8, 14, 12, 11, 17, 20, '#e6c58a'); v.put(9, 17, 18, '#ffe08a', (255, 220, 140)); v.box(24, 14, 1, 25, 15, 8, '#f4efe2'); v.box(24, 18, 1, 25, 19, 8, '#f4efe2'); v.box(24, 14, 8, 25, 19, 9, '#f4efe2'); v.tree(30, 2, 'round'); v.tree(30, 30, 'pine'); add('school', v)
# ---- fields at the edge of town, a paved square, a pier with a boat (stage 2, for variety)
for i, (a, b) in enumerate((('#c9b45a', '#a8943f'), ('#8fae4f', '#6f8f3a'), ('#b8864f', '#8a6438'))):
    v = V(1, 6, 900+i)
    for x in range(16):
        for y in range(16): v.box(x, y, 0, x+1, y+1, 1 + (1 if (x+i) % 3 == 0 and 1 < y < 15 else 0), a if (x+i) % 3 else b, .06)
    add(f'field{i}', v)
v = V(2, 30, 930, '#d8cfbd')
for x in range(0, 32, 4):
    for y in range(0, 32, 4): v.box(x, y, 0, x+2, y+2, 1, '#c9bfa8')
v.cyl(16, 16, 5, 1, 3, '#a9b2b6'); v.cyl(16, 16, 4, 2, 3, '#5fa6c8'); v.cyl(16, 16, 1, 3, 9, '#e8e6e0'); v.put(16, 16, 9, '#bfe3f0')
for p in ((4, 4), (27, 4), (4, 27), (27, 27)): v.tree(*p, 'round')
for x, y in ((9, 6), (22, 24), (6, 20), (24, 9)): v.box(x, y, 1, x+3, y+1, 2, '#8a5f3c')
add('plaza', v)
v = V(1, 20, 940)
v.box(2, 0, 2, 9, 16, 3, '#a9773f'); 
for y in (1, 7, 13): v.box(2, y, 0, 3, y+1, 3, '#6b4a2a'); v.box(8, y, 0, 9, y+1, 3, '#6b4a2a')
v.box(10, 4, 1, 15, 13, 3, '#f0ece0'); v.box(11, 5, 3, 14, 12, 4, '#c25a3a'); v.box(12, 7, 4, 13, 8, 12, '#8a5f3c'); v.box(12, 8, 6, 13, 12, 11, '#f4f1e6')
add('pier', v)
