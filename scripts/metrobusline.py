#!/usr/bin/env python3
"""Puts İstanbul's metrobüs (the 34G, end to end, both ways) into app/src/main/assets/map3d/lines.txt beside the rails of streetlines.py. OpenStreetMap (ODbL).
    python3 -I scripts/metrobusline.py ANSWER.json     Overpass' answer: rel[type=route][route=bus][network~"^metrob",i](İstanbul);out geom;node(r);out body;"""
import json, os, re, sys
here = os.path.dirname(os.path.abspath(__file__))
src = open(os.path.join(here, "streetlines.py")).read().rsplit("\nmain()", 1)[0]
G = {"__name__": "lines", "__file__": os.path.join(here, "streetlines.py")}
exec(compile(src, "streetlines.py", "exec"), G)
el = json.load(open(sys.argv[1]))["elements"]
node = {e["id"]: e.get("tags", {}) for e in el if e["type"] == "node"}
got = {}
for r in el:
    if r["type"] != "relation" or r["tags"].get("ref") != "34G": continue
    ws = [(m["ref"], [(g["lat"], g["lon"]) for g in m["geometry"] if g]) for m in r["members"] if m["type"] == "way" and m["role"] in ("", "route", "forward", "backward") and "geometry" in m]
    stops = [(node.get(m["ref"], {}).get("name", ""), (m["lat"], m["lon"])) for m in r["members"] if m["type"] == "node" and m["role"].startswith("stop")]
    q = G["track"](G["join"](ws), [s for s in stops if s[0]], 2.5, set(), 160)
    print(r["tags"]["name"], len(stops), "stops,", len(q[0]), "on the track,", round(q[0][-1][1]), "m,", len(q[1]), "points", file=sys.stderr)
    got["go" if "Beylik" in q[0][0][0] else "back"] = q
out = os.path.join(os.path.dirname(here), "app/src/main/assets/map3d/lines.txt")
old = [l for l in open(out).read().splitlines() if not l.startswith("metrobus\t")]
name = got["go"][0][0][0] + " – " + got["go"][0][-1][0]
old.insert(len(old) - 1, "\t".join(["metrobus", "34G", name, "9B1C31", G["text"](got["go"]), G["text"](got["back"])]))
open(out, "w").write("\n".join(old) + "\n")
print(os.path.getsize(out), "bytes", file=sys.stderr)
