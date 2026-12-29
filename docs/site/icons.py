"""Puts the icons docs/site/icons.js drew where they belong: the big games' into docs/site/icons (512 px, for the site), all of them small into the app's assets/gameicons (192 px; the
site takes the small games' from there, the app its pinned shortcuts').   python3 -I docs/site/icons.py <the folder icons.js wrote to>"""
import os, sys
from PIL import Image
here = os.path.dirname(os.path.abspath(__file__)); src = sys.argv[1]; to = os.path.join(here, 'icons'); app = os.path.join(here, '../../app/src/main/assets/gameicons')
os.makedirs(to, exist_ok=True); os.makedirs(app, exist_ok=True)
for d in ('', 'mini'):
    for f in sorted(os.listdir(os.path.join(src, d))):
        if not f.endswith('.png'): continue
        im = Image.open(os.path.join(src, d, f)).convert('RGB')
        if not d: im.quantize(256, dither=Image.Dither.FLOYDSTEINBERG).save(os.path.join(to, f), optimize=True)
        im.resize((192, 192), Image.LANCZOS).save(os.path.join(app, f[:-4] + '.webp'), quality=76, method=6)
