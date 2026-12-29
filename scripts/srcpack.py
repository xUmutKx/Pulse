#!/usr/bin/env python3
"""Builds extras/packs/<name>.zip from extras/src/<name> (the same bytes every run) and prints its size and SHA-256: megagames, streetart, linuxart, consoleart.
Put the numbers in HdWalls.fallback (extras/store/InlinePack.kt) after every change, and raise that entry's version."""
import hashlib, os, sys, zipfile
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
for name in sys.argv[1:] or ('megagames', 'streetart', 'linuxart', 'consoleart'):
    src = os.path.join(root, 'extras', 'src', name); out = os.path.join(root, 'extras', 'packs', name + '.zip')
    files = sorted(os.path.relpath(os.path.join(d, f), src).replace(os.sep, '/') for d, _, fs in os.walk(src) for f in fs)
    with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for rel in files:
            info = zipfile.ZipInfo(rel, date_time=(2026, 1, 1, 0, 0, 0)); info.compress_type = zipfile.ZIP_DEFLATED
            with open(os.path.join(src, rel), 'rb') as fh: z.writestr(info, fh.read())
    data = open(out, 'rb').read(); print(name, len(data), hashlib.sha256(data).hexdigest())
