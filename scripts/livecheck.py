#!/usr/bin/env python3
"""Tries a small update out before it is published: the signature against the certificate of the APK, then the whole new code worked out from the APK as the phone does it
(app/.../Live.kt), and the SHA-256 of every file. Ends with an error when anything is not right.

  livecheck.py BASE.apk FILE.plp CERT.pem --base RUNID-VARIANT
"""
import argparse, hashlib, json, re, struct, subprocess, sys, tempfile, zipfile, zlib
import numpy as np


def join(old, size, ctrl, diff, extra):
    o = np.zeros(size, np.uint8); old = np.frombuffer(old, np.uint8); diff = np.frombuffer(diff, np.uint8); extra = np.frombuffer(extra, np.uint8); op = np_ = dp = ep = 0
    for x, y, sk in struct.iter_unpack('>3i', ctrl):
        s = np.zeros(x, np.uint8); a, b = max(op, 0), min(op + x, len(old))
        if b > a: s[a - op:b - op] = old[a:b]
        o[np_:np_ + x] = s + diff[dp:dp + x]; np_ += x; op += x; dp += x
        o[np_:np_ + y] = extra[ep:ep + y]; np_ += y; ep += y; op += sk
    assert np_ == size, 'size'
    return o.tobytes()


def main():
    a = argparse.ArgumentParser(); [a.add_argument(x) for x in ('apk', 'plp', 'cert')]; a.add_argument('--base', required=True); a = a.parse_args()
    b = open(a.plp, 'rb').read(); assert b[:4] == b'PLP1', 'not an update'
    n = struct.unpack('>i', b[4:8])[0]; sig, data = b[8:8 + n], b[8 + n:]
    with tempfile.NamedTemporaryFile() as k, tempfile.NamedTemporaryFile() as s, tempfile.NamedTemporaryFile() as d:
        k.write(subprocess.run(['openssl', 'x509', '-in', a.cert, '-pubkey', '-noout'], check=True, capture_output=True).stdout); s.write(sig); d.write(data)
        for f in (k, s, d): f.flush()
        subprocess.run(['openssl', 'dgst', '-sha256', '-verify', k.name, '-signature', s.name, d.name], check=True)
    h = struct.unpack('>i', data[:4])[0]; head = json.loads(data[4:4 + h]); assert head['base'] == a.base, 'made for another APK'
    body = zlib.decompress(data[4 + h:]); at = 0; apk = zipfile.ZipFile(a.apk)
    def take(k):
        nonlocal at
        r = body[at:at + k]; assert len(r) == k, 'cut off'; at += k; return r
    for p in head['parts']:
        assert re.fullmatch(r'classes\d*\.dex', p['name']) or p['name'].startswith('assets/') and '..' not in p['name'], p['name']
        new = join(apk.read(p['name']), p['size'], take(p['ctrl'] * 12), take(p['diff']), take(p['extra'])) if 'ctrl' in p else take(p['size'])
        assert hashlib.sha256(new).hexdigest() == p['sha'], p['name'] + ': sha'
        if p['name'].endswith('.dex'):
            assert new[:4] == b'dex\n' and struct.unpack('<I', new[32:36])[0] == len(new) and struct.unpack('<I', new[8:12])[0] == zlib.adler32(new[12:]), p['name'] + ': not whole'
    assert at == len(body), 'something is left over'
    # Android stops at the first missing classesN.dex: the numbers in a patch run on from classes.dex without a gap
    nums = sorted(int(re.fullmatch(r'classes(\d*)\.dex', p['name']).group(1) or 1) for p in head['parts'] if p['name'].endswith('.dex'))
    assert nums == list(range(1, len(nums) + 1)), 'classes*.dex with a gap: %s' % nums
    print('checked: %d files, %d bytes, all as signed' % (len(head['parts']), len(b)))


if __name__ == '__main__': main()
