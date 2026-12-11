#!/usr/bin/env python3
"""Builds extras/packs/voxelcraft.zip from extras/src/voxelcraft (the same bytes every run) and prints its size and SHA-256.
Put the two numbers in VoxelPack's fallback (extras/store/InlinePack.kt, "voxelcraft") after every change to VoxelCraft."""
import hashlib, os, sys, zipfile
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
src = os.path.join(root, 'extras', 'src', 'voxelcraft')
out = os.path.join(root, 'extras', 'packs', 'voxelcraft.zip')
files = []
for d, _, fs in os.walk(src):
    for f in fs:
        files.append(os.path.relpath(os.path.join(d, f), src).replace(os.sep, '/'))
files.sort()
with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
    for rel in files:
        info = zipfile.ZipInfo(rel, date_time=(2026, 1, 1, 0, 0, 0))
        info.compress_type = zipfile.ZIP_DEFLATED
        with open(os.path.join(src, rel), 'rb') as fh:
            z.writestr(info, fh.read())
data = open(out, 'rb').read()
print(len(data), hashlib.sha256(data).hexdigest())
