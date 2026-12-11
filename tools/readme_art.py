#!/usr/bin/env python3
"""Draws the README's pictures: black panels with a field of white dots.

GitHub shows a README without its own CSS, so the look lives in these SVG files.
Run `python3 -I tools/readme_art.py` from the repository root; it writes docs/media/readme/*.svg.
"""
import math
import os
import random

OUT = os.path.join("docs", "media", "readme")
SANS = "'Segoe UI Variable Display','Segoe UI',Inter,'Helvetica Neue',Arial,sans-serif"
MONO = "'Cascadia Code',Consolas,'SFMono-Regular',Menlo,monospace"


def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def defs(uid, gap=22, r=1.15, op=0.22):
    return f"""<defs>
  <pattern id="d{uid}" width="{gap}" height="{gap}" patternUnits="userSpaceOnUse">
    <circle cx="{gap/2}" cy="{gap/2}" r="{r}" fill="#fff" fill-opacity="{op}"/>
  </pattern>
  <radialGradient id="g{uid}" cx="50%" cy="45%" r="70%">
    <stop offset="0" stop-color="#fff" stop-opacity="1"/>
    <stop offset="1" stop-color="#fff" stop-opacity="0"/>
  </radialGradient>
  <mask id="m{uid}"><rect width="100%" height="100%" fill="url(#g{uid})"/></mask>
</defs>"""


def hero():
    w, h = 1200, 440
    rnd = random.Random(7)
    # a heartbeat line of dots across the panel
    beat = []
    mid, half, base = 860, 130, 330
    x = 40
    while x < w - 40:
        d = abs(x - mid)
        y = base
        if d < half:
            k = (x - (mid - half)) / (2.0 * half)
            y = base - 70 * math.sin(k * math.pi * 3) * math.exp(-((k - 0.5) ** 2) * 10)
        beat.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{2.2 if d < half else 1.4}" fill="#fff" fill-opacity="{0.95 if d < half else 0.35}"/>')
        x += 8 if d < half else 14
    stars = "".join(
        f'<circle cx="{rnd.uniform(0, w):.0f}" cy="{rnd.uniform(0, h):.0f}" r="{rnd.choice([0.8, 1, 1.4])}" fill="#fff" fill-opacity="{rnd.uniform(.25, .8):.2f}"/>'
        for _ in range(70))
    rings = "".join(
        f'<circle cx="1010" cy="120" r="{r}" fill="none" stroke="#fff" stroke-opacity="{op}" stroke-width="1.2" stroke-dasharray="1.5 7" stroke-linecap="round"/>'
        for r, op in ((38, .9), (64, .6), (92, .4), (124, .22), (160, .12)))
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}" role="img" aria-label="Pulse">
{defs('h', 24, 1.2, .26)}
<rect width="{w}" height="{h}" rx="28" fill="#000"/>
<rect width="{w}" height="{h}" rx="28" fill="url(#dh)" mask="url(#mh)"/>
{stars}
{rings}
<circle cx="1010" cy="120" r="9" fill="#fff"/>
{''.join(beat)}
<text x="70" y="150" fill="#fff" font-family="{SANS}" font-size="112" font-weight="700" letter-spacing="18">PULSE</text>
<text x="74" y="200" fill="#fff" fill-opacity=".78" font-family="{SANS}" font-size="26" letter-spacing="1">One app. Every look. Every tool.</text>
<text x="74" y="236" fill="#fff" fill-opacity=".45" font-family="{MONO}" font-size="15" letter-spacing="3">ANDROID · KOTLIN · JETPACK COMPOSE · RUST · GPL-3.0</text>
<text x="74" y="410" fill="#fff" fill-opacity=".55" font-family="{MONO}" font-size="14" letter-spacing="2">WINDOWS 95 · XP · 7 · 10 · 11 · MATERIAL · AMOLED · ONE UI · COLOROS</text>
<rect x="0.5" y="0.5" width="{w-1}" height="{h-1}" rx="28" fill="none" stroke="#fff" stroke-opacity=".14"/>
</svg>
"""


HIGHLIGHTS = [
    ("Every Windows", ["Windows 95, XP, 7, 10 and 11, Material,", "AMOLED: every screen drawn for each."]),
    ("Windows desktop", ["A real desktop launcher: windows, snap,", "Alt+Tab, Start, Task Manager, Regedit."]),
    ("33 apps in one", ["Files, Music, Video, Office, Notes, Code,", "Books, Clock… each also an app of its own."]),
    ("Circle to Search", ["Circle anything: Google + 4 engines,", "AI answers, OCR, QR, live translation."]),
    ("A keyboard that learns", ["Turkish-aware autocorrect, swipe typing,", "clipboard, effects, Ring and T9 pads."]),
    ("Music, your way", ["Poweramp, Winamp, WMP, BitChord, Spotify", "looks; lyrics, canvas, recap, widgets."]),
    ("YTXTube", ["YouTube without ads: background play,", "downloads, YouTube Music, PiP subtitles."]),
    ("Game Hub", ["3D box shelf and CD rack; VoxelCraft,", "Calradia, CyberDrift and 240+ mini games."]),
    ("A toolkit of 50+", ["Altimeter, tides, GNSS sky, screen test,", "song search, auto clicker, edge panel…"]),
    ("Studio", ["PhotoCraft, FilmCraft and SoundCraft:", "layers, timeline, four-track audio."]),
    ("Your phone, measured", ["Task manager, battery health, NetLab,", "debloater, installer, 20+ widgets."]),
    ("On-device AI", ["llama.cpp chat and Whisper speech;", "nothing leaves the phone."]),
]


ACCENTS = ["#ff5ea8", "#8b7bff", "#4da3ff", "#22d3ee", "#ffb020", "#34d399",
           "#ff4d5e", "#a3e635", "#ff7a2f", "#f472b6", "#38bdf8", "#c084fc"]


def highlights():
    cols, cw, ch, gx, gy, pad = 3, 372, 150, 22, 22, 26
    rows = math.ceil(len(HIGHLIGHTS) / cols)
    w = pad * 2 + cols * cw + (cols - 1) * gx
    h = pad * 2 + rows * ch + (rows - 1) * gy
    grads, cards = [], []
    for i, (title, lines) in enumerate(HIGHLIGHTS):
        c, r = i % cols, i // cols
        x, y = pad + c * (cw + gx), pad + r * (ch + gy)
        col = ACCENTS[i % len(ACCENTS)]
        grads.append(f"""<radialGradient id="glow{i}" cx="{x + cw - 30}" cy="{y + 20}" r="240" gradientUnits="userSpaceOnUse">
    <stop offset="0" stop-color="{col}" stop-opacity=".55"/><stop offset=".45" stop-color="{col}" stop-opacity=".14"/><stop offset="1" stop-color="{col}" stop-opacity="0"/>
  </radialGradient>
  <linearGradient id="edge{i}" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="{col}" stop-opacity=".9"/><stop offset=".55" stop-color="#fff" stop-opacity=".08"/><stop offset="1" stop-color="#fff" stop-opacity=".05"/>
  </linearGradient>""")
        corner = "".join(f'<circle cx="{x + cw - 24 - j*13}" cy="{y + 26}" r="{3.2 - j*.6:.1f}" fill="{col}" fill-opacity="{1 - j*.3:.2f}"/>' for j in range(3))
        body = "".join(
            f'<text x="{x + 24}" y="{y + 100 + k*23}" fill="#fff" fill-opacity=".68" font-family="{SANS}" font-size="16">{esc(t)}</text>' for k, t in enumerate(lines))
        cards.append(f"""<g>
  <rect x="{x}" y="{y}" width="{cw}" height="{ch}" rx="18" fill="#08080a"/>
  <rect x="{x}" y="{y}" width="{cw}" height="{ch}" rx="18" fill="url(#glow{i})"/>
  <rect x="{x}" y="{y}" width="{cw}" height="{ch}" rx="18" fill="url(#dc)" fill-opacity=".55"/>
  <rect x="{x + .75}" y="{y + .75}" width="{cw - 1.5}" height="{ch - 1.5}" rx="17.5" fill="none" stroke="url(#edge{i})" stroke-width="1.5"/>
  <text x="{x + 24}" y="{y + 34}" fill="{col}" font-family="{MONO}" font-size="13" font-weight="700" letter-spacing="2">{i + 1:02d}</text>
  {corner}
  <text x="{x + 24}" y="{y + 66}" fill="#fff" font-family="{SANS}" font-size="23" font-weight="700">{esc(title)}</text>
  <rect x="{x + 24}" y="{y + 76}" width="34" height="3" rx="1.5" fill="{col}"/>
  {body}
</g>""")
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}" role="img" aria-label="Highlights of Pulse">
{defs('c', 16, .9, .16)}
<defs>
  {''.join(grads)}
</defs>
<rect width="{w}" height="{h}" rx="26" fill="#000"/>
{''.join(cards)}
</svg>
"""


def main():
    os.makedirs(OUT, exist_ok=True)
    files = {"hero.svg": hero(), "highlights.svg": highlights()}
    for name, text in files.items():
        with open(os.path.join(OUT, name), "w", encoding="utf-8") as f:
            f.write(text)
    print("wrote", len(files), "files to", OUT)


if __name__ == "__main__":
    main()
