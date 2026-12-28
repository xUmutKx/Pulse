#!/usr/bin/env python3
"""Builds the street game's places (extras/packs/street-*.zip) out of extras/src/places/*.py.

Each of those files describes one real place by its plans: outlines, storeys with their rooms, ways in, what stands about and who is there (see StreetPack.kt for how it is read).
This file holds what they share: a wing is a strip of rooms on either side of a corridor, and only the names and widths of its rooms have to be told.

    python3 scripts/streetplaces.py            all of them
    python3 scripts/streetplaces.py nku        one; prints its size and SHA-256 for InlinePack.kt
"""
import hashlib, importlib.util, io, json, math, os, sys, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def r1(v):
    return round(v + 0.0, 2)


class Floor:
    def __init__(self, short, tr, en, line, area, wall="EEF4F4", tile="D5DFE1", high=3.2, open_=None):
        self.o = dict(s=short, tr=tr, en=en, line=line, wall=wall, tile=tile, high=high, area=area, rooms=[], props=[], ways=[], lines=[], zones=[], folk=[], glass=[])
        if open_ is not None:
            self.o["open"] = open_

    def room(self, kind, x0, y0, x1, y1, side, name=""):
        self.o["rooms"].append([kind, r1(x0), r1(y0), r1(x1), r1(y1), side, name])

    def row(self, x0, y0, x1, y1, side, rooms):
        """Rooms side by side from (x0, y0) to (x1, y1), their doors all on [side]; each is (kind, weight, name)."""
        rooms = [q if isinstance(q, tuple) else tuple(q.split(":")) for q in rooms]
        along = side in "ns"
        total = sum(float(q[1]) for q in rooms)
        a, e = (x0, x1) if along else (y1, y0)
        cur = a
        for q in rooms:
            nxt = cur + (e - a) * float(q[1]) / total
            name = q[2] if len(q) > 2 else ""
            if along:
                self.room(q[0], cur, y0, nxt, y1, side, name)
            else:
                self.room(q[0], x0, nxt, x1, cur, side, name)
            cur = nxt

    def prop(self, kind, x, y, turn=0, text="", size=0):
        if "|" in text and "~" in text.split("|")[0]:  # lines of a board, each in both tongues: all of the one, then all of the other
            l = [q.split("~") for q in text.split("|")]
            text = "|".join(q[0] for q in l) + "~" + "|".join(q[-1] for q in l)
        self.o["props"].append([kind, r1(x), r1(y), turn, text, size])

    def way(self, *p):
        self.o["ways"].append([r1(v) for v in p])

    def line(self, colour, *p):
        self.o["lines"].append([colour, [r1(v) for v in p]])

    def zone(self, x0, y0, x1, y1, name):
        self.o["zones"].append([x0, y0, x1, y1, name])

    def folk(self, talk, job, pose, *p):
        self.o["folk"].append([[r1(v) for v in p], job, pose, talk])

    def glass(self, x0, y0, x1, y1):
        self.o["glass"].append([x0, y0, x1, y1])


def talk(tr, en, *says):
    """Somebody one can speak to: who they are, then turns of (question, answer, reply, answer, reply...), each text as "Turkish~English"."""
    def two(s):
        a, _, b = s.partition("~")
        return a, b or a
    out = []
    for s in says:
        a, b = two(s[0])
        out.append(dict(tr=a, en=b, a=[[s[i], s[i + 1]] for i in range(1, len(s), 2)]))
    return dict(tr=tr, en=en, says=out)


def build(name):
    path = os.path.join(ROOT, "extras", "src", "places", name + ".py")
    spec = importlib.util.spec_from_file_location("place_" + name, path)
    mod = importlib.util.module_from_spec(spec)
    sys.modules["streetplaces"] = sys.modules[__name__]
    spec.loader.exec_module(mod)
    place = mod.place()
    check(place)
    text = json.dumps(place, ensure_ascii=False, separators=(",", ":")).encode()
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        i = zipfile.ZipInfo("place.json", (2026, 1, 1, 0, 0, 0))
        i.compress_type = zipfile.ZIP_DEFLATED
        i.external_attr = 0o644 << 16
        z.writestr(i, text)
    out = os.path.join(ROOT, "extras", "packs", "street-%s.zip" % name)
    open(out, "wb").write(buf.getvalue())
    print("street-%s" % name, len(buf.getvalue()), hashlib.sha256(buf.getvalue()).hexdigest(), "json", len(text))
    return text


def check(p):
    """What would only show in the game: rooms that overlap or lie outside, things in walls, talks nobody has."""
    for h in p["houses"]:
        for i, f in enumerate(h["floors"]):
            rooms = f["rooms"]
            inside = lambda x, y: any(a[0] - .01 <= x <= a[2] + .01 and a[1] - .01 <= y <= a[3] + .01 for a in f["area"])
            for j, a in enumerate(rooms):
                if a[3] - a[1] < 1.9 or a[4] - a[2] < 1.9:
                    print("small room", h["id"], i, a)
                if not (inside(a[1], a[2]) and inside(a[3], a[4])):
                    print("room outside", h["id"], i, a)
                for b in rooms[j + 1:]:
                    if min(a[3], b[3]) - max(a[1], b[1]) > .05 and min(a[4], b[4]) - max(a[2], b[2]) > .05:
                        print("rooms overlap", h["id"], i, a, b)
            for q in f["props"]:
                if q[0] not in ("wall", "board") and any(a[1] + .1 < q[1] < a[3] - .1 and a[2] + .1 < q[2] < a[4] - .1 for a in rooms):
                    print("thing in a room", h["id"], i, q)
                if not inside(q[1], q[2]):
                    print("thing outside", h["id"], i, q)
            for q in f["folk"]:
                if q[3] not in p["talks"]:
                    print("no talk", q)
            names = {r[6] for r in rooms if r[6]} | {q[4] for q in f["props"] if q[4]}
            if len(names) > 58:
                print("many boards", h["id"], i, len(names))
    for q in p.get("people", []):
        if len(q) > 5 and q[5] and q[5] not in p["talks"]:
            print("no talk", q)


if __name__ == "__main__":
    which = sys.argv[1:] or sorted(f[:-3] for f in os.listdir(os.path.join(ROOT, "extras", "src", "places")) if f.endswith(".py"))
    for n in which:
        build(n)
