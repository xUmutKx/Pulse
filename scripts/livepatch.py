#!/usr/bin/env python3
"""Makes one small update (app/.../Live.kt reads it): what is different between the code of an APK that is out and the code that was just built.

  DEXDIR holds what R8 wrote (and, in folders of its own, the dex of the desugared library): in the APK the numbers can be others, so they are matched here.

  livepatch.py BASE.apk DEXDIR ASSETSDIR|- KEY.pem OUT.plp --base RUNID-VARIANT --n NUMBER --v VERSION

Every classesN.dex that changed becomes a bsdiff against the one in the APK; files of assets that changed go in whole. The file is signed with the key the APK is signed with.
"""
import argparse, glob, hashlib, json, os, re, struct, subprocess, sys, tempfile, zipfile, zlib
import bsdiff4.core as core

MARKS = [rb'"pg-map-id":"([0-9a-f]+)"', rb'r8-map-id-([0-9a-f]+)', rb'"r8-?[a-z]*mapping[a-z-]*":"([0-9a-f]+)"']


def alike(old, new):
    """The number of the name map stands in every dex and is another one in every build: the old one is written back, so a dex whose code did not change is the same dex."""
    b = bytearray(new)
    for m in MARKS:
        o = re.search(m, old)
        if not o: continue
        for x in re.finditer(m, new):
            if len(x.group(1)) == len(o.group(1)): b[x.start(1):x.end(1)] = o.group(1)
    if bytes(b) != new:
        b[12:32] = hashlib.sha1(bytes(b[32:])).digest(); b[8:12] = struct.pack('<I', zlib.adler32(bytes(b[12:])) & 0xffffffff)
    return bytes(b)


def main():
    a = argparse.ArgumentParser(); [a.add_argument(x) for x in ('apk', 'dex', 'assets', 'key', 'out')]
    a.add_argument('--base', required=True); a.add_argument('--n', type=int, required=True); a.add_argument('--v', required=True); a = a.parse_args()
    apk = zipfile.ZipFile(a.apk); have = set(apk.namelist()); parts, body = [], []
    num = lambda n: int(re.search(r'(\d*)\.dex$', n).group(1) or 1)
    lib = lambda b: b'~~L8{' in b
    olds = sorted((n for n in have if re.fullmatch(r'classes\d*\.dex', n)), key=num); free = max(map(num, olds)) + 1
    slots = {k: [n for n in olds if lib(apk.read(n)) == k] for k in (True, False)}
    files = sorted(glob.glob(os.path.join(a.dex, '**', 'classes*.dex'), recursive=True), key=lambda f: (os.path.dirname(f), num(f)))
    if not files: sys.exit('no code was built')
    for f in files:
        new = open(f, 'rb').read(); k = lib(new)
        if slots[k]: name = slots[k].pop(0)
        else: name = 'classes%d.dex' % free; free += 1
        old = apk.read(name) if name in have else b''
        # alike() wrote the old name-map number into the new dex; that string sorts elsewhere, so the string and method ids went out of order and
        # Android refused the dex ("Out-of-order method_ids", small update 9). Every dex goes in as it was built: bsdiff keeps the parts that are the same small.
        if new == old: continue
        p = {'name': name, 'size': len(new), 'sha': hashlib.sha256(new).hexdigest()}
        if old:
            ctrl, diff, extra = core.diff(old, new)
            n = [(x & (1 << 63) - 1) * (-1 if x >> 63 else 1) for x in struct.unpack('<%dQ' % (len(ctrl) // 8), ctrl)] # sign and size, as bsdiff keeps them
            p.update(ctrl=len(n) // 3, diff=len(diff), extra=len(extra)); body += [struct.pack('>%di' % len(n), *n), diff, extra]
        else: body.append(new)
        parts.append(p)
    # Android reads classes.dex, classes2.dex, ... from a file and stops at the first number that is missing: a patch with classes.dex and classes3.dex alone
    # runs its classes.dex against the APK's old classes2.dex and up (2.8.55, small update 8, did not start). So every number up to the last one goes in, an unchanged one as an empty diff.
    if parts:
        have_n = {num(p['name']) for p in parts}
        for i in range(1, max(have_n) + 1):
            if i in have_n: continue
            name = 'classes.dex' if i == 1 else 'classes%d.dex' % i
            old = apk.read(name); q = {'name': name, 'size': len(old), 'sha': hashlib.sha256(old).hexdigest(), 'ctrl': 1, 'diff': len(old), 'extra': 0}
            body.append(struct.pack('>3i', len(old), 0, 0)); body.append(bytes(len(old)))
            parts.append(q)
    if a.assets != '-':
        for r, _, fs in os.walk(a.assets):
            for f in sorted(fs):
                path = os.path.join(r, f); name = 'assets/' + os.path.relpath(path, a.assets).replace(os.sep, '/'); new = open(path, 'rb').read()
                if name.startswith('assets/dexopt/') or name in have and apk.read(name) == new: continue
                parts.append({'name': name, 'size': len(new), 'sha': hashlib.sha256(new).hexdigest()}); body.append(new)
    if not parts: print('nothing changed'); return 3
    head = json.dumps({'base': a.base, 'n': a.n, 'v': a.v, 'parts': parts}, separators=(',', ':')).encode()
    data = struct.pack('>i', len(head)) + head + zlib.compress(b''.join(body), 9)
    with tempfile.NamedTemporaryFile() as t:
        t.write(data); t.flush(); sig = subprocess.run(['openssl', 'dgst', '-sha256', '-sign', a.key, t.name], check=True, capture_output=True).stdout
    open(a.out, 'wb').write(b'PLP1' + struct.pack('>i', len(sig)) + sig + data)
    print(json.dumps({'size': os.path.getsize(a.out), 'parts': [[p['name'], p['size']] for p in parts]}))


if __name__ == '__main__': sys.exit(main())
