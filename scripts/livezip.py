#!/usr/bin/env python3
"""Builds, from an APK and one small update (.plp), the same zip that the phone builds (app/.../Live.kt, put), for a test on an emulator (.github/workflows/livetest.yml).

  livezip.py BASE.apk FILE.plp OUT.zip   (prints the patch's number)
"""
import json, struct, sys, zipfile, zlib, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from livecheck import join

apk, plp, out = sys.argv[1:4]
b = open(plp, 'rb').read(); n = struct.unpack('>i', b[4:8])[0]; data = b[8 + n:]
h = struct.unpack('>i', data[:4])[0]; head = json.loads(data[4:4 + h]); body = zlib.decompress(data[4 + h:]); at = 0
z = zipfile.ZipFile(apk)
def take(k):
    global at
    r = body[at:at + k]; at += k; return r
with zipfile.ZipFile(out, 'w', zipfile.ZIP_STORED) as o:
    for p in head['parts']:
        new = join(z.read(p['name']), p['size'], take(p['ctrl'] * 12), take(p['diff']), take(p['extra'])) if 'ctrl' in p else take(p['size'])
        o.writestr(p['name'], new)
print(head['n'])
