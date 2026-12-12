#!/usr/bin/env python3
"""Puts the feature list into the feature map page.

docs/features/features.json is the list: {"t": title, "d": detail, "c": [children], "k": section key, "i": icon,
"g": a picture under docs/}.
Edit it, then run `python3 -I tools/feature_tree.py` from the repository root; the data is written
inside docs/features/index.html so the page works as one file, with no server, and the still
picture of the map that the README shows is drawn again as docs/features/preview.svg.
"""
import json
import os
from xml.sax.saxutils import escape

ROOT = os.path.join("docs", "features")
OPEN = '<script id="data" type="application/json">'
CLOSE = "</script>"


def main():
    with open(os.path.join(ROOT, "features.json"), encoding="utf-8") as f:
        data = json.load(f)
    text = json.dumps(data, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
    page = os.path.join(ROOT, "index.html")
    with open(page, encoding="utf-8") as f:
        html = f.read()
    a = html.index(OPEN) + len(OPEN)
    b = html.index(CLOSE, a)
    html = html[:a] + "\n" + text + "\n" + html[b:]
    with open(page, "w", encoding="utf-8") as f:
        f.write(html)
    print("wrote", page)
    preview(data)


COLOURS = {"looks": "#ff5ea8", "apps": "#4da3ff", "launcher": "#8b7bff", "toolkit": "#ffb020",
           "extras": "#22d3ee", "games": "#34d399", "system": "#ff7a2f", "root": "#ff4d5e",
           "build": "#c8c8c8"}


def leaves(n):
    kids = n.get("c") or []
    return 1 if not kids else sum(leaves(k) for k in kids)


def short(t, n=30):
    if len(t) <= n:
        return t
    cut = t[:n].rsplit(" ", 1)[0].rstrip(".,;:")
    return cut + "…"


def preview(data):
    """A still picture of the map's first two levels, for the README (which cannot run the page)."""
    W, ROW, TOP, GAP = 760, 27, 96, 12
    sections = data["c"]
    rows = sum(len(s.get("c") or [1]) for s in sections) + GAP * 0
    H = TOP + rows * ROW + GAP * (len(sections) - 1) + 70
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}" '
           'font-family="Segoe UI, Roboto, Helvetica, Arial, sans-serif">',
           '<defs><pattern id="dots" width="22" height="22" patternUnits="userSpaceOnUse">'
           '<circle cx="11" cy="11" r="1.1" fill="#fff" fill-opacity=".13"/></pattern></defs>',
           f'<rect width="{W}" height="{H}" rx="18" fill="#000"/>',
           f'<rect width="{W}" height="{H}" rx="18" fill="url(#dots)"/>',
           f'<rect x=".5" y=".5" width="{W-1}" height="{H-1}" rx="18" fill="none" stroke="#fff" stroke-opacity=".14"/>',
           '<text x="30" y="48" fill="#fff" font-size="24" font-weight="700" letter-spacing="6">PULSE</text>',
           f'<text x="146" y="48" fill="#fff" fill-opacity=".55" font-size="15" letter-spacing="2">'
           f'{leaves(data)} FEATURES · THE MAP</text>']
    y = TOP
    rootx, rooty = 30, 0
    sec_x, sub_x = 70, 330
    marks = []
    for s in sections:
        col = COLOURS.get(s.get("k"), "#fff")
        kids = s.get("c") or [s]
        y0 = y
        for k in kids:
            cy = y + ROW / 2
            out.append(f'<path d="M{sec_x+214} {y0 + len(kids)*ROW/2:.1f} C{sec_x+250} {y0 + len(kids)*ROW/2:.1f} '
                       f'{sub_x-40} {cy:.1f} {sub_x-12} {cy:.1f}" fill="none" stroke="{col}" stroke-opacity=".45" stroke-width="1.4"/>')
            out.append(f'<circle cx="{sub_x-6}" cy="{cy:.1f}" r="3.2" fill="{col}"/>')
            out.append(f'<text x="{sub_x+6}" y="{cy+5:.1f}" fill="#fff" fill-opacity=".9" font-size="15">{escape((k.get("i", "") + "  " if k.get("i") else "") + short(k["t"]))}</text>')
            out.append(f'<text x="{W-30}" y="{cy+5:.1f}" fill="{col}" font-size="13" text-anchor="end">{leaves(k)}</text>')
            y += ROW
        cy = y0 + len(kids) * ROW / 2
        marks.append(cy)
        out.append(f'<rect x="{sec_x}" y="{cy-16:.1f}" width="214" height="32" rx="16" fill="{col}" fill-opacity=".16" stroke="{col}" stroke-opacity=".8"/>')
        out.append(f'<circle cx="{sec_x+14}" cy="{cy:.1f}" r="3.5" fill="{col}"/>')
        out.append(f'<text x="{sec_x+26}" y="{cy+5.5:.1f}" fill="#fff" font-size="16" font-weight="600">{escape((s.get("i", "") + " " if s.get("i") else "") + s["t"])}</text>')
        out.append(f'<text x="{sec_x+200}" y="{cy+5:.1f}" fill="#fff" fill-opacity=".6" font-size="13" text-anchor="end">{leaves(s)}</text>')
        y += GAP
    y -= GAP
    out.insert(5, f'<path d="M{rootx+8} {marks[0]:.1f} V{marks[-1]:.1f}" stroke="#fff" stroke-opacity=".3" stroke-width="1.4"/>')
    for m in marks:
        out.insert(5, f'<path d="M{rootx+8} {m:.1f} H{sec_x}" stroke="#fff" stroke-opacity=".3" stroke-width="1.4"/>')
    out.append(f'<circle cx="{rootx+8}" cy="{(marks[0]+marks[-1])/2:.1f}" r="6" fill="#fff">'
               '<animate attributeName="r" values="5;8;5" dur="2.4s" repeatCount="indefinite"/></circle>')
    fy = y + 44
    out.append(f'<text x="{W/2}" y="{fy}" fill="#fff" fill-opacity=".75" font-size="15" text-anchor="middle" letter-spacing="1">'
               'Tap to open the live map: drag, zoom, search, open every branch</text>')
    out.append("</svg>")
    path = os.path.join(ROOT, "preview.svg")
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(out) + "\n")
    print("wrote", path)


if __name__ == "__main__":
    main()
