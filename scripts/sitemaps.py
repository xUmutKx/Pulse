#!/usr/bin/env python3
"""The transit lines of Pulse Maps for the website (docs/site/desk/mods/maps-lines.json): İstanbul's metros, trams, funiculars, the metrobüs
(app/src/main/assets/map3d/lines.txt, as MapRail.kt reads them) and Marmaray (its stations in MapRail.kt). Run it after either changes."""
import json, math, os, re, sys
root = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
def dec(t):
    o, i, v, a = [], 0, [0, 0], 0
    while i < len(t):
        r = s = 0
        while True:
            b = ord(t[i]) - 63; i += 1; r |= (b & 31) << s; s += 5
            if b < 32 or i >= len(t): break
        v[a] += ~(r >> 1) if r & 1 else r >> 1; o.append(v[a] / 1e6); a = 1 - a
    return [(o[k], o[k + 1]) for k in range(0, len(o) - 1, 2)]
def m(a, b):
    R = 6371000; p1, p2 = math.radians(a[0]), math.radians(b[0]); dp = p2 - p1; dl = math.radians(b[1] - a[1])
    return 2 * R * math.asin(math.sqrt(math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2))
KIND = {'metro': 'subway', 'tram': 'tram', 'nostalgic': 'tram', 'funicular': 'funicular', 'metrobus': 'metrobus'}
def direction(stops, path):
    p = dec(path)
    if len(p) < 2: return None
    cum = [0.0]
    for k in range(1, len(p)): cum.append(cum[-1] + m(p[k - 1], p[k]))
    named = [(float(x.split(',', 1)[0]), x.split(',', 1)[1]) for x in stops.split(';') if ',' in x]
    if not named: return None
    sc = cum[-1] / max(named[-1][0], 1.0); st = []
    for d, n in named:
        at = d * sc; k = next((j for j in range(1, len(cum)) if cum[j] >= at), len(cum) - 1); t = min(1, max(0, (at - cum[k - 1]) / max(cum[k] - cum[k - 1], 1e-6)))
        st.append([n, round(p[k - 1][0] + (p[k][0] - p[k - 1][0]) * t, 6), round(p[k - 1][1] + (p[k][1] - p[k - 1][1]) * t, 6)])
    return {'s': st, 'p': path}
out = []
for l in open(os.path.join(root, 'app/src/main/assets/map3d/lines.txt'), encoding='utf-8'):
    f = l.rstrip('\n').split('\t')
    if len(f) < 7 or f[0] not in KIND or not f[1]: continue
    go = direction(f[4], f[5])
    if not go: continue
    if not all(40.75 < x[1] < 41.4 and 28.3 < x[2] < 29.7 for x in go['s']): continue  # İstanbul alone, as inArea in MapRail.kt
    back = direction(f[7], f[8]) if len(f) >= 10 else None
    out.append({'k': KIND[f[0]], 'r': f[1], 'n': f[2], 'c': '#' + f[3], 'd': [go] + ([back] if back else [])})
kt = open(os.path.join(root, 'app/src/main/java/com/umutk/pulse/extras/maps/MapRail.kt'), encoding='utf-8').read()
body = kt[kt.index('MARMARAY'):kt.index('MARMARAY_COLOR')]
st = [[n, float(a), float(b)] for n, a, b in re.findall(r'"([^"]+)" to doubleArrayOf\(([\d.]+), ([\d.]+)\)', body)]
out.append({'k': 'marmaray', 'r': 'Marmaray', 'n': 'Marmaray Halkalı – Gebze', 'c': '#2B6CB0', 'd': [{'s': st, 'q': [[s[1], s[2]] for s in st]}]})
dst = os.path.join(root, 'docs/site/desk/mods/maps-lines.json')
json.dump(out, open(dst, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print(len(out), 'lines', os.path.getsize(dst), 'bytes', sum(len(x['d'][0]['s']) for x in out), 'stops')
