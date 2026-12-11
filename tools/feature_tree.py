#!/usr/bin/env python3
"""Puts the feature list into the feature map page.

docs/features/features.json is the list: {"t": title, "d": detail, "c": [children], "k": section key}.
Edit it, then run `python3 -I tools/feature_tree.py` from the repository root; the data is written
inside docs/features/index.html so the page works as one file, with no server.
"""
import json
import os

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


if __name__ == "__main__":
    main()
