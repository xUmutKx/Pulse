# The icons of Pulse's apps on the release page: .github/release-icons/<id>.png (192 px, white drawing on black: AMOLED), one per app of scripts/standalone_apps.txt.
# Made from each app's launcher icon in the main manifest (a picture, a vector or an adaptive icon). Run from the repository root:
#   pip install cairosvg pillow && python3 -I scripts/gen_release_icons.py
import io
import os
import re
import sys
import xml.dom.minidom as minidom

from PIL import Image

A = "http://schemas.android.com/apk/res/android"
RES = "app/src/main/res"
OUT = ".github/release-icons"
SIZE = 192


def find(kind, name):
    """The file of @kind/name: the largest picture, else the XML (anydpi first)."""
    dirs = sorted((d for d in os.listdir(RES) if d == kind or d.startswith(kind + "-")),
                  key=lambda d: ("anydpi" not in d, "nodpi" not in d, ["xxxhdpi", "xxhdpi", "xhdpi", "hdpi", "mdpi", ""].index(next((x for x in ["xxxhdpi", "xxhdpi", "xhdpi", "hdpi", "mdpi"] if x in d), ""))))
    pics, xmls = [], []
    for d in dirs:
        for ext in (".webp", ".png"):
            if os.path.isfile(f"{RES}/{d}/{name}{ext}"): pics.append(f"{RES}/{d}/{name}{ext}")
        if os.path.isfile(f"{RES}/{d}/{name}.xml"): xmls.append(f"{RES}/{d}/{name}.xml")
    return xmls[0] if xmls else (pics[0] if pics else None)


def colour(ref):
    if ref.startswith("#"): return ref
    m = re.match(r"@color/(\w+)", ref)
    if m:
        for f in os.listdir(f"{RES}/values"):
            if f.endswith(".xml"):
                t = open(f"{RES}/values/{f}", encoding="utf-8").read()
                c = re.search(r'<color name="' + m.group(1) + r'">([^<]+)<', t)
                if c: return c.group(1).strip()
    return None


def svg_colour(c):
    c = c.lstrip("#")
    if len(c) == 8: return f"#{c[2:]}", int(c[:2], 16) / 255
    if len(c) == 6: return f"#{c}", 1.0
    if len(c) == 4: return "#" + "".join(ch * 2 for ch in c[1:]), int(c[0] * 2, 16) / 255
    return "#" + "".join(ch * 2 for ch in c), 1.0


def vector_svg_body(path):
    """The paths of a <vector> as SVG elements in its own viewport, and that viewport (w, h)."""
    v = minidom.parse(path).documentElement
    if v.tagName != "vector": return None, None
    w, h = float(v.getAttributeNS(A, "viewportWidth")), float(v.getAttributeNS(A, "viewportHeight"))
    out = []
    for p in v.getElementsByTagName("path"):
        d = p.getAttributeNS(A, "pathData")
        fill, fo = ("none", 1.0)
        if p.getAttributeNS(A, "fillColor"):
            fc = colour(p.getAttributeNS(A, "fillColor"))
            if fc: fill, fo = svg_colour(fc)
        st = ""
        if p.getAttributeNS(A, "strokeColor"):
            sc = colour(p.getAttributeNS(A, "strokeColor"))
            if sc:
                s, so = svg_colour(sc)
                st = (f' stroke="{s}" stroke-opacity="{so}" stroke-width="{p.getAttributeNS(A, "strokeWidth") or 1}"'
                      f' stroke-linecap="{p.getAttributeNS(A, "strokeLineCap") or "butt"}" stroke-linejoin="{p.getAttributeNS(A, "strokeLineJoin") or "miter"}"')
        rule = "evenodd" if p.getAttributeNS(A, "fillType") == "evenOdd" else "nonzero"
        out.append(f'<path d="{d}" fill="{fill}" fill-opacity="{fo}" fill-rule="{rule}"{st}/>')
    return "".join(out), (w, h)


def render(svg):
    import cairosvg
    return Image.open(io.BytesIO(cairosvg.svg2png(bytestring=svg.encode(), output_width=SIZE, output_height=SIZE))).convert("RGBA")


def icon(ref):
    kind, name = ref.lstrip("@").split("/")
    f = find(kind, name)
    if f is None: return None
    if not f.endswith(".xml"):
        return Image.open(f).convert("RGBA").resize((SIZE, SIZE), Image.LANCZOS)
    root = minidom.parse(f).documentElement
    if root.tagName == "vector":
        body, (w, h) = vector_svg_body(f)
        return render(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}">{body}</svg>')
    if root.tagName == "adaptive-icon":
        # an adaptive icon as a rounded square: the background colour, the foreground (with its inset) on the 108 x 108 canvas, the outer 18 cut off as a launcher does
        parts = ['<clipPath id="r"><rect x="18" y="18" width="72" height="72" rx="16"/></clipPath><g clip-path="url(#r)">']
        bg = root.getElementsByTagName("background")[0].getAttributeNS(A, "drawable")
        bc = colour(bg)
        if bc:
            c, o = svg_colour(bc)
            parts.append(f'<rect width="108" height="108" fill="{c}" fill-opacity="{o}"/>')
        fg = root.getElementsByTagName("foreground")[0]
        ins = fg.getElementsByTagName("inset")
        ref2, inset = (ins[0].getAttributeNS(A, "drawable"), ins[0].getAttributeNS(A, "inset")) if ins else (fg.getAttributeNS(A, "drawable"), "0%")
        k2, n2 = ref2.lstrip("@").split("/")
        body, (w, h) = vector_svg_body(find(k2, n2))
        frac = float(inset.rstrip("%")) / 100 if inset.endswith("%") else 0.0
        side = 108 * (1 - 2 * frac)
        parts.append(f'<g transform="translate({108 * frac},{108 * frac}) scale({side / w},{side / h})">{body}</g></g>')
        return render(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72">{"".join(parts)}</svg>')
    return None


def amoled(im, shape):
    """Every icon in the AMOLED look: the drawing in white on the black rounded square of the core icon, whatever colours its own icon has.
    The drawing is what differs from the icon's own background colour (the most common colour inside it)."""
    im = im.convert("RGBA").resize((SIZE, SIZE), Image.LANCZOS)
    px = im.load()
    from collections import Counter
    sp = shape.resize((SIZE, SIZE)).load()
    # the plates: every colour that covers a large part of the icon (the background, an inner window, a coloured square)
    q = lambda p: (p[0] // 24, p[1] // 24, p[2] // 24)
    inside = [px[x, y] for y in range(SIZE) for x in range(SIZE) if sp[x, y] > 40 and px[x, y][3] > 40]
    cnt = Counter(q(p) for p in inside)
    lum = lambda k: (k[0] * 24 * .3 + k[1] * 24 * .59 + k[2] * 24 * .11)
    # a bright colour is the drawing (white lines) unless it covers half the icon
    plates = [k for k, n in cnt.items() if (n > len(inside) * .12 and lum(k) < 150) or n > len(inside) * .5] or [cnt.most_common(1)[0][0]]
    plates = [tuple(v * 24 + 12 for v in k) for k in plates]
    mask = Image.new("L", (SIZE, SIZE), 0)
    mp = mask.load()
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, a = px[x, y]
            if a < 40 or sp[x, y] < 40: continue
            d = min(abs(r - c[0]) + abs(g - c[1]) + abs(b - c[2]) for c in plates)
            if d > 80: mp[x, y] = min(255, int(a * min(1, (d - 80) / 110 + .35)))
    out = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    plate = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 255))
    out.paste(plate, (0, 0), shape.resize((SIZE, SIZE)))
    out.paste(Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 255)), (0, 0), mask)
    return out


def main():
    os.makedirs(OUT, exist_ok=True)
    doc = minidom.parse("app/src/main/AndroidManifest.xml")
    icons = {}
    for e in doc.getElementsByTagName("activity-alias"):
        icons[e.getAttributeNS(A, "name").split(".")[-1]] = e.getAttributeNS(A, "icon")
    # the launcher app's own entry is made in its standalone manifest (scripts/gen_standalone.py)
    icons["PulseLauncherIcon"] = icons.get("PulseLauncherIcon") or "@mipmap/ic_ti_11"
    icons["IconDefault"] = "@mipmap/ic_pulse_logo"
    missing = []
    # the shape every icon is cut to (the AMOLED rounded square of the core app's icon)
    shape = (icon(icons["IconDefault"]) or Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 255))).getchannel("A")
    for line in open("scripts/standalone_apps.txt", encoding="utf-8"):
        if line.startswith("#") or "|" not in line: continue
        i, alias = line.split("|")[:2]
        im = icon(icons.get(alias) or "") if icons.get(alias) else None
        if im is None:
            missing.append(i)
            continue
        amoled(im, shape).save(f"{OUT}/{i}.png", optimize=True)
    if missing: print("no icon:", ", ".join(missing), file=sys.stderr)


if __name__ == "__main__":
    main()
