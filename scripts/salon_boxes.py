"""Lays the covers of the table games side by side into extras/src/arcade/salon/boxes.jpg, in the order GAMES of the games room lists them."""
import os, re
from PIL import Image
A = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'extras', 'src', 'arcade')
ids = re.findall(r"\['(\w+)','[^']+','[^']+',[\"']", open(os.path.join(A, 'salon', 'index.html'), encoding='utf-8').read().split('const TABLES')[0])
o = Image.new('RGB', (2400, 1120))
for i, d in enumerate(ids): o.paste(Image.open(os.path.join(A, d, 'cover.jpg')).convert('RGB').resize((400, 280), Image.LANCZOS), (i % 6 * 400, i // 6 * 280))
o.save(os.path.join(A, 'salon', 'boxes.jpg'), quality=84); print(len(ids))
