"""The home screen icon of every game (docs/site/icons/<id>.png), cut from its cover or its scene. Run by hand when a cover changes:
python3 docs/site/build.py /tmp/site && python3 docs/site/icons.py /tmp/site. The numbers: middle x, middle y and side of the square, as parts of the width, height and shorter side."""
import json, os, sys
from PIL import Image
CUT = {'voxel': (.5, .8, .5), 'sisalti': (.5, .62, .6), 'yedikat': (.52, .45, .5), 'koliler': (.5, .6, .6), 'incehava': (.5, .42, .7), 'koztac': (.42, .5, .75), 'erlik': (.5, .5, .6), 'karakoc': (.5, .5, .8), 'mumpayi': (.42, .72, .5), 'sogutlu': (.36, .32, .5), 'iksir': (.36, .64, .6), 'kovanalti': (.72, .8, .42), 'oba': (.5, .45, .55), 'katmer': (.31, .3, .24), 'salon': (.5, .55, .5),
       'hookline': (.5, .35, .6), 'dusk': (.62, .62, .55), 'dustrally': (.55, .5, .6), 'deeplantern': (.5, .5, .5), 'bughunt': (.52, .4, .62), 'hollowkeep': (.5, .5, .66), 'emberpass': (.5, .3, .5), 'reddome': (.5, .4, .62), 'skymarble': (.5, .42, .6), 'gridkeeper': (.55, .4, .6), 'tidelands': (.55, .35, .6), 'understone': (.35, .38, .55)}
TABLE = 'kandil okey101 tavla batak pisti satranc dama tapu lastspoon fisek tombala yirmibir kurbaga tepsi yasak langirt hokey'.split()
site = sys.argv[1]; to = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'icons'); os.makedirs(to, exist_ok=True)
for c in json.load(open(os.path.join(site, 'games', 'list.json'), encoding='utf-8'))['games']:
    n = c['id']; p = next((q for q in (f'_site/art/{n}-s.jpg', f'_site/art/{n}.jpg', n + '/cover.jpg') if os.path.exists(os.path.join(site, q))), None)
    if not p: print('no picture:', n); continue
    im = Image.open(os.path.join(site, p)).convert('RGB'); w, h = im.size; x, y, k = CUT.get(n, (.5, .64, .6) if n in TABLE else (.5, .5, 1)); s = min(w, h) * k
    l = min(max(0, x * w - s / 2), w - s); t = min(max(0, y * h - s / 2), h - s)
    im.crop((int(l), int(t), int(l + s), int(t + s))).resize((512, 512), Image.LANCZOS).quantize(256, dither=Image.Dither.FLOYDSTEINBERG).save(os.path.join(to, n + '.png'), optimize=True)
