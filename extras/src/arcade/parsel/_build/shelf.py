#!/usr/bin/env python3
"""Lays the plugins that come with the game on its shelf: python3 -I shelf.py <folder "plugins" of KINGTUT10101/TheoTownPlugins>
   The author's files stay as they are; only the named items of a file are taken. Writes ../plug/*.png and ../shelf.js."""
import glob, json, os, shutil, sys
src = sys.argv[1]; out = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'); os.makedirs(os.path.join(out, 'plug'), exist_ok=True)
TAKE = [('@NaturePack1-4/*/z_structure_village.json', ['wishing_well.kt101', 'village.kt101']), ('@NaturePack1-4/*/z_abandoned_castle_ruins.json', ['castle_ruins.kt101']), ('@NaturePack1-4/*/z_forestdeco_ponds.json', ['pond.kt101']),
        ('PicnicPavilions1-0/*/picnic.json', ['picnicsml.kt101']), ('Dams11/*/dam.json', ['dam.kt101']), ('Flowers/flowers.json', None), ('Horses/horses.json', None)]
items = []
for pat, ids in TAKE:
    f = glob.glob(os.path.join(src, pat))[0]
    for d in json.load(open(f, encoding='utf-8')):
        if ids and d.get('id') not in ids or d.get('type') == 'sound': continue
        assert d.get('author', '').strip() == 'Kingtut 101', d.get('author')
        items.append(d)
        for fr in d['frames']: shutil.copy(os.path.join(os.path.dirname(f), fr['bmp']), os.path.join(out, 'plug', fr['bmp']))
open(os.path.join(out, 'shelf.js'), 'w', encoding='utf-8').write('/* Plugins by Kingtut 101 in their own format, GPL-3.0: https://github.com/KINGTUT10101/TheoTownPlugins (see plug/CREDITS.txt). Made by _build/shelf.py */\nconst SHELF='+json.dumps(items, ensure_ascii=False, separators=(',', ':'))+';\n')
print(len(items), [d['id'] for d in items])
