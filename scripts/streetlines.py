#!/usr/bin/env python3
"""Makes app/src/main/assets/map3d/lines.txt: Türkiye's metro, tram, city rail, funicular and ferry lines with their stops and tracks, and the
street entrances of the stations, for the street game (StreetLines.kt). All of it is OpenStreetMap (ODbL). Run by hand with -I:
    python3 -I scripts/streetlines.py DIR            asks Overpass and keeps the answers in DIR
A line of the file, parted by tabs: kind, ref, name, rrggbb, and for each way it runs: stops, track, tunnels; a stop is "metres,name", stops are parted by ';',
the track is a polyline of a millionth of a degree, tunnels are "from-to" in metres. "E" and a polyline are the entrances."""
import json, math, os, re, sys, urllib.parse, urllib.request

BOX = "(35.8,25.6,42.2,44.9)"
API = "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
RAILS = '[railway~"^(rail|light_rail|subway|tram|funicular|monorail)$"]'
ASK = {
    "rail": f'[out:json][timeout:100];rel[type=route][route~"^(subway|light_rail|tram|monorail|funicular)$"]{BOX}->.a;rel[type=route][route=train][name~"Marmaray|İZBAN|Başkentray|Gaziray",i]{BOX}->.b;(.a;.b;)->.r;.r out geom;node(r.r);out body;',
    "ferry": f"[out:json][timeout:100];(rel[type=route][route=ferry]{BOX};way[route=ferry]{BOX};);out geom;",
    "ent": f"[out:json][timeout:60];(node[railway=subway_entrance]{BOX};node[railway=train_station_entrance]{BOX};node[amenity=ferry_terminal]{BOX};way[amenity=ferry_terminal]{BOX};);out center;",
    "tun": f"[out:json][timeout:100];(way{RAILS}[tunnel]{BOX};way{RAILS}[covered=yes]{BOX};);out ids qt;",
}
COLORS = {"M1": "BF0E1C", "T1": "0072BC", "T2": "8E1B1F", "T3": "8B5E3C", "F1": "7C7358"}
NAMED = {"red": "D7263D", "blue": "1F5FAE", "orange": "F28C28", "green": "2E8B57", "yellow": "F2C230", "black": "2B2B2E", "deepskyblue": "00A8E1"}


def ask(folder, k):
    f = os.path.join(folder, k + ".json")
    if not os.path.exists(f):
        r = urllib.request.Request(API, urllib.parse.urlencode({"data": ASK[k]}).encode(), {"User-Agent": "street-lines"})
        with urllib.request.urlopen(r, timeout=120) as s:
            open(f, "wb").write(s.read())
    return json.load(open(f))["elements"]


def dist(a, b):
    k = math.cos(math.radians((a[0] + b[0]) / 2)) * 111320
    return math.hypot((a[1] - b[1]) * k, (a[0] - b[0]) * 110540)


def off(p, a, b):
    """Metres from p to the piece a-b, and how far along it."""
    k = math.cos(math.radians(p[0])) * 111320
    ax, ay = (a[1] - p[1]) * k, (a[0] - p[0]) * 110540
    bx, by = (b[1] - p[1]) * k, (b[0] - p[0]) * 110540
    dx, dy = bx - ax, by - ay
    q = dx * dx + dy * dy
    t = 0 if q == 0 else max(0, min(1, -(ax * dx + ay * dy) / q))
    return math.hypot(ax + dx * t, ay + dy * t), t


def thin(p, tol):
    """Fewer points, none of those left out further than tol metres from the line."""
    keep = {0, len(p) - 1}
    st = [(0, len(p) - 1)]
    while st:
        a, b = st.pop()
        w, at = 0, 0
        for i in range(a + 1, b):
            d = off(p[i], p[a], p[b])[0]
            if d > w: w, at = d, i
        if w > tol: keep.add(at); st += [(a, at), (at, b)]
    return [p[i] for i in sorted(keep)]


def pack(p):
    out, la, lo = [], 0, 0
    for a, b in p:
        a, b = round(a * 1e6), round(b * 1e6)
        for v in (a - la, b - lo):
            v = ~(v << 1) if v < 0 else v << 1
            while v >= 32: out.append(chr((32 | v & 31) + 63)); v >>= 5
            out.append(chr(v + 63))
        la, lo = a, b
    return "".join(out)


def join(ws):
    """The pieces of a route end to end; [(point, id of the piece it ends)]. A gap over 700 m ends it."""
    ws = [(i, w) for i, w in ws if len(w) > 1]
    if not ws: return []
    path = [(q, ws[0][0]) for q in ws[0][1]]
    if len(ws) > 1 and min(dist(path[0][0], ws[1][1][0]), dist(path[0][0], ws[1][1][-1])) < min(dist(path[-1][0], ws[1][1][0]), dist(path[-1][0], ws[1][1][-1])): path.reverse()
    for i, w in ws[1:]:
        e = path[-1][0]
        if dist(e, w[-1]) < dist(e, w[0]): w = w[::-1]
        if dist(e, w[0]) > 700: continue
        path += [(q, i) for q in (w[1:] if dist(e, w[0]) < 1 else w)]
    return path


def chain(ws):
    """The pieces of a route whose order is lost: always the nearest free end next, from both ends."""
    ws = [(i, w) for i, w in ws if len(w) > 1]
    path = [(q, ws[0][0]) for q in ws[0][1]]; rest = ws[1:]
    while rest:
        d, j, tail, flip = min((dist(path[-1 if tail else 0][0], w[-1 if flip else 0]), j, tail, flip) for j, (_, w) in enumerate(rest) for tail in (True, False) for flip in (True, False))
        if d > 400: break
        i, w = rest.pop(j); w = [(q, i) for q in (w[::-1] if flip else w)]
        path = path + w if tail else w[::-1] + path
    return path


def track(path, stops, tol, under, reach):
    """Cut to the first and last stop; the stops as metres along it, the tunnels as stretches of it."""
    pts = [q for q, _ in path]
    cum = [0]
    for a, b in zip(pts, pts[1:]): cum.append(cum[-1] + dist(a, b))
    at, low = [], 0.0
    for n, q in stops:
        best = None
        for i in range(len(pts) - 1):
            d, t = off(q, pts[i], pts[i + 1])
            s = cum[i] + t * (cum[i + 1] - cum[i])
            if d < reach and s > low - 30 and (best is None or d < best[0] - 5): best = (d, s)
        if best and (not at or best[1] > at[-1][1] + 60): at.append((n, best[1])); low = best[1]
    if len(at) < 2: return None
    a, b = at[0][1], at[-1][1]
    def spot(s):
        for i in range(len(pts) - 1):
            if cum[i + 1] >= s: t = (s - cum[i]) / max(1e-6, cum[i + 1] - cum[i]); return tuple(pts[i][j] + (pts[i + 1][j] - pts[i][j]) * t for j in (0, 1))
        return pts[-1]
    cut = [spot(a)] + [pts[i] for i in range(len(pts)) if a < cum[i] < b] + [spot(b)]
    tun = []
    for i in range(len(pts) - 1):
        if path[i + 1][1] in under and cum[i + 1] > a and cum[i] < b:
            f, t = max(a, cum[i]) - a, min(b, cum[i + 1]) - a
            if tun and f - tun[-1][1] < 60: tun[-1][1] = t
            else: tun.append([f, t])
    cut = thin(cut, tol)
    return [(n, s - a) for n, s in at], cut, tun


def text(t):
    st, p, tun = t
    return ";".join(f"{s:.0f},{n}" for n, s in st) + "\t" + pack(p) + "\t" + ",".join(f"{a:.0f}-{b:.0f}" for a, b in tun if b - a > 30)


def clean(n): return re.sub(r"\s+", " ", re.sub(r"[|;,\t\n]", " ", re.sub(r"\s*\b(İstasyonu|Istasyonu|Durağı|Metro|İskelesi|Iskelesi|iSKELESİ|vapur iskelesi|Vapur|Şehir Hatları|Motor|İDO|Gestaş|GESTAŞ|Negmar|TURYOL|Turyol|Feribot|Feribotu|Terminali|Gemi)\b", " ", n or ""))).strip(" -")


def main():
    folder = sys.argv[1]
    rail, ferry, ent, tun = (ask(folder, k) for k in ("rail", "ferry", "ent", "tun"))
    under = {e["id"] for e in tun}
    node = {e["id"]: e for e in rail if e["type"] == "node"}
    lines, seen = [], []
    for r in (e for e in rail if e["type"] == "relation"):
        t = r["tags"]; ms = r["members"]
        ws = [(m["ref"], [(g["lat"], g["lon"]) for g in m["geometry"] if g]) for m in ms if m["type"] == "way" and m["role"] in ("", "route", "forward", "backward") and "geometry" in m]
        if not ws or not (36 < ws[0][1][0][0] < 42.1 and 26 < ws[0][1][0][1] < 40.6): continue
        path = join(ws); ref = (t.get("ref") or "").strip(); kind = t["route"]
        if "Marmaray" in t.get("name", ""): ref = "Marmaray"; t = {**t, "colour": "#2B6CB0"}
        if t.get("name", "").startswith(("Marmaray: Ataköy", "Marmaray: Pendik")) or "Projesi" in t.get("name", ""): continue
        stops = [(clean(node.get(m["ref"], {}).get("tags", {}).get("name")), (m["lat"], m["lon"])) for m in ms if m["type"] == "node" and m["role"] != "platform"]
        if ref == "F1": stops = [("Taksim", path[0][0]), ("Kabataş", path[-1][0])] if dist(path[0][0], (41.0369, 28.985)) < 400 else [("Kabataş", path[0][0]), ("Taksim", path[-1][0])]
        k = {"train": "train", "subway": "metro", "light_rail": "metro", "monorail": "metro", "funicular": "funicular", "tram": "tram"}[kind]
        if ref in ("F2", "F3"): k = "funicular"
        q = track(path, [s for s in stops if s[0]], .8 if k == "tram" else 2.5, under, 160)
        if not q or len(q[0]) < len(stops) * .6:
            for p2 in (chain(ws), chain(ws)[::-1]):
                q2 = track(p2, [s for s in stops if s[0]], .8 if k == "tram" else 2.5, under, 160)
                if q2 and (not q or len(q2[0]) > len(q[0])): q = q2
        if not q: print("left out", t.get("name"), file=sys.stderr); continue
        c = (t.get("colour") or "").lstrip("#"); c = NAMED.get(c.lower(), c); c = c.upper() if re.fullmatch(r"[0-9A-Fa-f]{6}", c) else COLORS.get(ref, "8E44AD")
        if k == "tram" and "T2: " in t.get("name", "") and "Taksim" in t.get("name", ""): c = "9A1B1F"; k = "nostalgic"
        if "ostalji" in t.get("name", ""): k = "nostalgic"
        a, b = q[1][0], q[1][-1]
        # the other way of the same line
        o = next((l for l in seen if l["ref"] == ref and l["k"] == k and len(l["q"]) < 2 and dist(l["a"], b) < 1500 and dist(l["b"], a) < 1500), None)
        if o: o["q"].append(q); continue
        if any(l["ref"] == ref and l["k"] == k and (dist(l["a"], a) + dist(l["b"], b) < 2500 or dist(l["a"], b) + dist(l["b"], a) < 2500) for l in seen): continue
        seen.append(dict(ref=ref, k=k, c=c, a=a, b=b, q=[q], n=q[0][0][0] + " – " + q[0][-1][0]))
    for l in seen: lines.append("\t".join([l["k"], l["ref"], clean(l["n"]), l["c"]] + [text(q) for q in l["q"]]))
    # the sea: every ferry track between two piers with a name
    pier = []
    for e in ent:
        if e["tags"].get("amenity") != "ferry_terminal": continue
        q = (e.get("lat") or e["center"]["lat"], e.get("lon") or e["center"]["lon"]); n = clean(e["tags"].get("name"))
        if n and re.fullmatch(r"[\w\s.()\-/&'’]+", n) and not re.search(r"[\u0370-\u05ff\u10a0-\u10ff]", n): pier.append((n, q))
    # İstanbul's piers by the names people use (the nodes there are often named after where the boat goes)
    kt = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "app/src/main/java/com/umutk/pulse/extras/maps/MapFerry.kt")
    known = [(n, (float(a), float(b))) for n, a, b in re.findall(r'([^\d;\"]+?) (\d\d\.\d{4}) (\d\d\.\d{4})', open(kt).read())]
    print(len(known), "known piers", file=sys.stderr)
    def name(q):
        c = sorted((dist(q, k), n) for n, k in known)[0]
        if c[0] < 450: return c[1]
        c = sorted((dist(q, k), n) for n, k in pier)[0]
        return c[1] if c[0] < 380 else None
    used, sea = set(), []
    def piers(p): return [name(p[0]), name(p[-1])]
    for e in sorted(ferry, key=lambda e: e["type"]):
        t = e.get("tags", {})
        if e["type"] == "relation": ws = [(m["ref"], [(g["lat"], g["lon"]) for g in m["geometry"] if g]) for m in e["members"] if m["type"] == "way" and "geometry" in m]
        else: ws = [(e["id"], [(g["lat"], g["lon"]) for g in e["geometry"]])]
        if e["type"] == "way" and e["id"] in used: continue
        path = join(ws)
        if len(path) < 2 or "Tur" in t.get("name", "").split(): continue
        p = [q for q, _ in path]; long = sum(dist(a, b) for a, b in zip(p, p[1:])); ends = piers(p)
        if None in ends or "" in ends or re.search("Rhod|Rodh|Tilos|Halki|Schengen|Kos$|Kale Limanı", " ".join(ends)) or ends[0] == ends[1] or not 350 < long < 60000: continue
        if e["type"] == "relation": used |= {i for i, _ in ws}
        st = [(ends[0], p[0])]
        mid = []
        for n, q in pier:
            if n in ends: continue
            d, s = min((off(q, p[i], p[i + 1])[0], i) for i in range(len(p) - 1))
            if d < 130: mid.append((s, n, q))
        # a pier in the middle counts where the track really turns in to it
        for s, n, q in sorted(mid):
            i = min(range(len(p)), key=lambda i: dist(p[i], q))
            n = name(q) or n
            if dist(p[i], q) < 90 and min(dist(p[i], p[0]), dist(p[i], p[-1])) > 700 and n not in ends and n not in [x for x, _ in st]: st.append((n, p[i]))
        st.append((ends[1], p[-1]))
        key = tuple(sorted(n for n, _ in st))
        if any(k == key and dist(a, p[0]) + dist(b, p[-1]) < 900 or k == key and dist(b, p[0]) + dist(a, p[-1]) < 900 for k, a, b in sea): continue
        q = track(path, st, 9, set(), 200)
        if not q: continue
        sea.append((key, p[0], p[-1])); op = (t.get("operator") or "") + " " + (t.get("name") or "")
        k = "car ferry" if re.search(r"rabal|Harem|Eskihisar|Topçular|Çanakkale|Eceabat|Lapseki|Gelibolu|Kilitbahir|Çubuklu|İstinye|Geyikl|Pertek", op + "".join(ends)) else "motor" if re.search(r"Turyol|Dentur|Mavi|Prenstur", op) or long < 1500 else "ferry"
        lines.append("\t".join([k, t.get("ref", "") if re.fullmatch(r"[A-Za-z]{0,2}\d{1,3}", t.get("ref", "")) else "", clean(ends[0]) + " – " + clean(ends[1]), "1F5FAE", text(q)]))
    es = [(e["lat"], e["lon"]) for e in ent if "railway" in e["tags"] and e["type"] == "node" and 26 < e["lon"] < 40.6]
    es.sort()
    lines.append("E\t" + pack(es))
    out = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "app/src/main/assets/map3d/lines.txt")
    open(out, "w").write("\n".join(lines) + "\n")
    print(len(lines), "lines", os.path.getsize(out), "bytes")


main()
