#!/usr/bin/env python3
"""The covers of the README's game shelf (docs/media/games/c): each game's own cover as the app shows it, whole, never cut. python3 scripts/readme_covers.py"""
import os, re
from PIL import Image, ImageDraw, ImageFilter, ImageFont
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'); OUT = os.path.join(R, 'docs/media/games/c'); os.makedirs(OUT, exist_ok=True)
F = '/usr/share/fonts/truetype/liberation/LiberationSerif-Regular.ttf'


def titled(im, w, h, name, y):
    """a picture without a name of its own gets it over a soft shade"""
    k = max(w / im.width, h / im.height); im = im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS); x = (im.width - w) // 2; im = im.crop((x, im.height - h, x + w, im.height)); s = Image.new('L', (w, h), 0); d = ImageDraw.Draw(s); f = ImageFont.truetype(F, 200); f = ImageFont.truetype(F, int(200 * w * .82 / f.getlength(name)))
    for t in (1, 0): d.text((w / 2, y * h), name, 255, font=f, anchor='mm', stroke_width=6 * t); s = s.filter(ImageFilter.GaussianBlur(9)) if t else s; im.paste((0, 0, 0) if t else (255, 255, 255), (0, 0, w, h), s); s = Image.new('L', (w, h), 0); d = ImageDraw.Draw(s)
    return im


t = open(os.path.join(R, 'README.md'), encoding='utf-8').read()
for i in sorted(set(re.findall(r'games/[ic]/(\w+)\.webp', t))):
    own, up = (os.path.join(R, p) for p in (f'extras/src/arcade/{i}/cover.jpg', f'app/src/main/assets/megacovers/{i}.webp'))
    if i == 'stress': im = titled(Image.open(os.path.join(R, 'docs/site/art/stress-s.jpg')).convert('RGB'), 400, 600, 'Stress Toys', .17)
    elif i == 'calradia': im = titled(Image.open(up).convert('RGB').crop((0, 215, 400, 600)), 400, 600, 'Steppe Warband', .12)
    elif i == 'tetris': im = titled(Image.open(up).convert('RGB').crop((100, 210, 300, 500)), 400, 600, 'Falling Blocks', .10)
    elif i == 'voxelcraft': im = Image.open(os.path.join(R, 'docs/media/games/voxelcraft.jpg')).convert('RGB')
    else: im = Image.open(own if os.path.exists(own) else up).convert('RGB')
    im.save(os.path.join(OUT, i + '.webp'), quality=84, method=6)
