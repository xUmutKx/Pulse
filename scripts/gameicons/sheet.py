"""python3 -I sheet.py <dir of shoot.js>: cuts the icons out (black against white) and lays them in a row, extras/src/arcade/<id>/icons.webp, eight places of 120 px."""
import os, sys, glob
import numpy as np
from PIL import Image
D = sys.argv[1]; A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'extras', 'src', 'arcade'); Z = 120
for g in sorted({os.path.basename(f).split('_')[0] for f in glob.glob(D + '/*_0.png')}):
    o = Image.new('RGBA', (Z * 8, Z))
    for i in range(8):
        f = f'{D}/{g}_{i}_'
        if not os.path.exists(f + '0.png'): continue
        k, w = (np.asarray(Image.open(f + c + '.png').convert('RGB')).astype(float) for c in '01')
        a = np.clip(1 - (w - k).mean(2) / max(1, (w - k).mean(2).max()), 0, 1)
        im = Image.fromarray(np.dstack([np.clip(k / np.maximum(a, .004)[..., None], 0, 255), a * 255]).astype('uint8'), 'RGBA')
        box = Image.fromarray((a * 255 > 20).astype('uint8') * 255).getbbox(); im = im.crop(box); s = min(112 / im.width, 112 / im.height); im = im.resize((round(im.width * s), round(im.height * s)), Image.LANCZOS)
        o.paste(im, (i * Z + (Z - im.width) // 2, (Z - im.height) // 2))
    o.save(f'{A}/{g}/icons.webp', quality=86, method=6); print(g, os.path.getsize(f'{A}/{g}/icons.webp'))
