#!/usr/bin/env python3
"""The street game's surfaces in one atlas of four by four (extras/src/streetart/surface.jpg and relief.jpg): the first eight are kept as they are, the others come from ambientCG (CC0).
   python3 -I scripts/surfaces.py <folder with <name>_c.jpg and <name>_n.jpg>"""
import os, sys
from PIL import Image
NAMES = ['WoodFloor051', 'Metal046B', 'CorrugatedSteel005', 'OfficeCeiling001', 'RoofingTiles006', 'Terrazzo005', 'Tiles132A', 'Wood026']
src = sys.argv[1]; out = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'extras', 'src', 'streetart')
for old, new, tail, q in (('albedo.jpg', 'surface.jpg', '_c.jpg', 84), ('normal.jpg', 'relief.jpg', '_n.jpg', 84)):
    a = Image.new('RGB', (2048, 2048)); p = os.path.join(out, new)
    a.paste(Image.open(p if os.path.exists(p) else os.path.join(out, old)).convert('RGB').crop((0, 0, 2048, 1024)), (0, 0))
    for i, n in enumerate(NAMES):
        t = Image.open(os.path.join(src, n + tail)).convert('RGB').resize((504, 504), Image.LANCZOS); m = t.resize((1, 1), Image.BOX).getpixel((0, 0)); x = i % 4 * 512; y = 1024 + i // 4 * 512
        w = Image.new('RGB', (512, 512))
        for dx in (-504, 0, 504):
            for dy in (-504, 0, 504): w.paste(t, (4 + dx, 4 + dy))
        a.paste(w, (x, y)); print(new, 8 + i, n, [round(v / 255, 3) for v in m])
    a.save(p, quality=q, optimize=True, progressive=True)
