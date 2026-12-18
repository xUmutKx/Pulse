#!/usr/bin/env python3
"""The page of one of Pulse's apps in its own repository (github.com/xUmutKx/<repo>).

Those repositories hold no code: a README, the app's icon, its screenshots and a release with the APK.
The code stays in Pulse. Run from the root of the Pulse repository:

    python3 -I scripts/showcase_readme.py <id> <out dir> [<version>]
    python3 -I scripts/showcase_readme.py <id> --about      (the repository's description)

It writes <out dir>/README.md and <out dir>/media/ (icon, the Get it on GitHub picture, screenshots).
What it says comes from the app's entry in PulseAppsCatalog.kt and its features in docs/features/features.json;
screenshots from docs/apps/<id>/shots.txt, the features map and the list below.
"""
import json
import os
import re
import shutil
import sys
from urllib.parse import quote

CATALOG = "app/src/main/java/com/umutk/pulse/extras/store/PulseAppsCatalog.kt"
FEATURES = "docs/features/features.json"
ICONS = ".github/release-icons"

# features.json groups that are the app as a whole (their title does not name the app)
GROUPS = {
    "launcher": ["Windows desktop launcher", "Supernova"],
    "island": ["Pulse Island"],
    "blackout": ["BlackOut"],
    "gamehub": ["Game Hub"],
    "palette": ["Palette"],
}
# single features.json items that are the app
ITEMS = {
    "panels": ["Edge panel in place of One UI Home's"],
    "terminal": ["Terminal"],
}
# apps that the features map does not hold yet (from their code: extras/camera, extras/maps)
EXTRA = {
    "camera": [
        {"t": "Modes", "d": "Photo, Video, Pro, Pro video, Night, Portrait, HDR, Unlimited, Expert RAW, Food, Panorama, Slow motion, Super slow-mo, Hyperlapse, Astro, Star trails, Light trails, Dual exposure, Single take and Director's view."},
        {"t": "Pro controls", "d": "focus peaking, a histogram, white balance presets (daylight, cloudy, shade, fluorescent), bulb exposure, and RAW saved beside the JPEG."},
        {"t": "Night, Unlimited and Astro stack many aligned frames on the phone; Astro measures the sky and keeps the stars sharp; Star trails makes a trails picture and a time-lapse."},
        {"t": "Portrait blur with Pulse's own edge finding around hair and shoulders (Blur, Studio, Color point, Low-key mono); a selfie screen flash."},
        {"t": "Motion photos on by default, HDR, 4K and 60 fps video, video stabilisation, grid lines, a level, filters and a watermark."},
        {"t": "An optional AI alignment (a separate download) lines the frames up."},
        {"t": "Can be the phone's default camera; laid out like Samsung's camera, with plain white line icons."},
    ],
    "maps": [
        {"t": "A 3D city: steep, hipped and pyramid roofs, flat roofs with air conditioners on malls, famous mosques as they stand, people walking, fish and birds, night lights."},
        {"t": "Light, dark, AMOLED black, white and Storybook styles, or a map source of your own; live rain and snow over the map where they are falling now."},
        {"t": "Places with photos, reviews, opening hours and menus without a Google key; Wikipedia pictures."},
        {"t": "Routes by car, bike, on foot or by transit, from another start point and with stops on the way, leaving now or later, avoiding tolls."},
        {"t": "Navigation", "d": "voice turn by turn (Samsung's voice when the phone has it) with a mute button, lane arrows, exit numbers at roundabouts and motorway exits, speed cameras with a spoken warning, rerouting, your own location marker."},
        {"t": "Istanbul transit: metro, tram, Marmaray and the metrobüs (Beylikdüzü Sondurak to Söğütlüçeşme) with their stations, lines being built (M12 ...) as opening soon; İETT, Tekirdağ and other cities' buses with each operator's mark."},
        {"t": "On-duty pharmacies, nearest first, with call and route."},
        {"t": "Save an area for offline use; search places, drop a pin, share a place; opens map links from other apps and can be the default maps app."},
    ],
}

# screenshots of docs/screenshots that show the app, besides the ones the features map names
SHOTS = {
    "launcher": ["win11-desktop.jpg", "win10-settings.jpg", "win7-desktop.jpg", "xp-desktop.jpg", "win95-programs.jpg",
                 "winphone-tiles.jpg", "win11-windows.jpg", "win11-flyout.jpg", "xp-taskmanager.jpg", "win7-gadgets.png", "xp-widgets.png"],
    "weather": ["weather.jpg", "weather-city.jpg"],
    "blackout": ["blackout.jpg"],
    "palette": ["wallpapers.jpg"],
    "health": ["gym.jpg"],
    "terminal": ["neofetch.jpg"],
}


def kstr(s):
    return s.replace('\\"', '"').replace("\\$", "$").replace("\\'", "'")


def catalog():
    apps = {}
    src = open(CATALOG, encoding="utf-8").read()
    for m in re.finditer(r'PulseApp\("([^"]+)", "([^"]+)", "([^"]*)", "([^"]*)", listOf\((.*?)\), "([^"]+)"\)', src):
        feats = re.findall(r'"([^"]*)" to "([^"]*)"', m.group(5))
        apps[m.group(1)] = {"id": m.group(1), "name": kstr(m.group(2)), "about": kstr(m.group(3)),
                            "features": [kstr(a) for a, _ in feats], "repo": m.group(6)}
    return apps


def walk(n):
    yield n
    for c in n.get("c", []):
        yield from walk(c)


def short(name):
    return name[len("Pulse "):] if name.startswith("Pulse ") else name


PARENT_SHOTS = []  # screenshots named on the item that holds the app's features


def features(app, apps):
    """The features.json items of the app (each {t, d, c, g})."""
    tree = json.load(open(FEATURES, encoding="utf-8"))
    nodes = list(walk(tree))
    aid = app["id"]
    if aid in GROUPS:
        out = []
        for g in GROUPS[aid]:
            n = next((x for x in nodes if x["t"] == g and x.get("c")), None)
            if n: out.append({"t": n["t"], "c": n["c"]} if len(GROUPS[aid]) > 1 else n)
        return out if len(out) > 1 else (out[0]["c"] if out else [])
    if aid in EXTRA:
        return EXTRA[aid]
    if aid in ITEMS:
        return [x for x in nodes if x["t"] in ITEMS[aid]]
    names = {a["name"]: a for a in apps.values()}
    for n in nodes:
        t = n["t"]
        if not n.get("c") or app["name"] not in t:
            continue
        # a title that names exactly this app, or several apps in one line ("Pulse Contacts and Pulse Calendar")
        others = [nm for nm in names if nm in t and nm != app["name"] and nm not in app["name"]]
        if t != app["name"] and not others and not t.startswith(app["name"]):
            continue
        if n.get("g"): PARENT_SHOTS.append(n["g"])
        if not others:
            return n["c"]
        mine, theirs = short(app["name"]).lower(), [short(o).lower() for o in others]
        return [c for c in n["c"] if c["t"].lower().startswith(mine) or not any(c["t"].lower().startswith(o) for o in theirs)]
    return []


def lines(items, depth=0):
    out = []
    for it in items:
        t, d = it["t"].strip(), (it.get("d") or "").strip()
        pad = "  " * depth
        if d:
            out.append(f"{pad}- **{t}**: {d}")
        elif it.get("c") and depth == 0:
            out.append(f"{pad}- **{t}**")
        else:
            out.append(f"{pad}- {t}")
        if it.get("c"):
            out += lines(it["c"], depth + 1)
    return out


def shots(app, items):
    found = []
    lst = f"docs/apps/{app['id']}/shots.txt"
    if os.path.isfile(lst):
        for name in open(lst, encoding="utf-8").read().split():
            p = f"docs/apps/{app['id']}/{name}"
            if os.path.isfile(p): found.append(p)
    gs = PARENT_SHOTS + [x.get("g", "") for it in items for x in walk(it)]
    found += ["docs/" + g for g in gs if g.startswith("screenshots/")]
    found += ["docs/screenshots/" + s for s in SHOTS.get(app["id"], [])]
    seen, out = set(), []
    for p in found:
        if p not in seen and os.path.isfile(p):
            seen.add(p); out.append(p)
    return out


def caption(path):
    b = os.path.splitext(os.path.basename(path))[0]
    words = {"win11": "Windows 11", "win10": "Windows 10", "win7": "Windows 7", "win95": "Windows 95", "xp": "Windows XP", "winphone": "Windows Phone"}
    parts = b.split("-")
    return " ".join(words.get(p, p.capitalize() if i == 0 else p) for i, p in enumerate(parts))


def badge(label, value, colour, logo=""):
    q = lambda s: quote(s.replace("-", "--").replace("_", "__"), safe="")
    extra = f"&logo={logo}&logoColor=white" if logo else ""
    return f'<img src="https://img.shields.io/badge/{q(label)}-{q(value)}-{colour}?style=for-the-badge&labelColor=000000{extra}" alt="{label}: {value}">'


def main():
    aid, out = sys.argv[1], sys.argv[2]
    if out == "--about":  # the repository's one-line description
        print(catalog()[aid]["about"]); return
    ver = sys.argv[3] if len(sys.argv) > 3 else ""
    apps = catalog()
    app = apps[aid]
    name, repo = app["name"], app["repo"]
    rel = f"https://github.com/xUmutKx/{repo}/releases/latest"
    os.makedirs(f"{out}/media", exist_ok=True)
    shutil.copy("docs/get-it-on-github.png", f"{out}/media/get-it-on-github.png")
    icon = f"{ICONS}/{aid}.png"
    has_icon = os.path.isfile(icon)
    if has_icon: shutil.copy(icon, f"{out}/media/icon.png")
    items = features(app, apps)
    pics = shots(app, items)
    for p in pics: shutil.copy(p, f"{out}/media/{os.path.basename(p)}")

    r = []
    if has_icon: r.append(f'<p align="center"><img src="media/icon.png" width="112" height="112" alt="{name}"></p>\n')
    r.append(f'<h1 align="center">{name}</h1>\n')
    r.append(f'<p align="center">{app["about"]}</p>\n')
    r.append(f'<p align="center"><a href="{rel}"><img src="media/get-it-on-github.png" height="60" alt="Get it on GitHub"></a></p>\n')
    b = []
    if ver: b.append(f'<a href="{rel}">{badge("release", ver, "ff5ea8", "android")}</a>')
    b.append(badge("android", "5.0+", "34d399", "android"))
    b.append(badge("made with", "Kotlin", "8b7bff", "kotlin"))
    b.append(f'<a href="https://github.com/xUmutKx/Pulse">{badge("part of", "Pulse", "4da3ff", "github")}</a>')
    b.append(f'<a href="https://github.com/xUmutKx/Pulse/blob/main/LICENSE">{badge("licence", "GPL-3.0", "ff7a2f")}</a>')
    r.append('<p align="center">\n  ' + "\n  ".join(b) + "\n</p>\n")

    if pics:
        r.append("### Screenshots\n")
        for i in range(0, len(pics), 4):
            row = pics[i:i + 4]
            r.append("| " + " | ".join(caption(p) for p in row) + " |")
            r.append("|" + "---|" * len(row))
            r.append("| " + " | ".join(f'<img src="media/{os.path.basename(p)}" width="200" alt="{caption(p)}">' for p in row) + " |\n")

    r.append("### Highlights\n")
    r += [f"- {f}" for f in app["features"]]
    r.append("")
    if items:
        r.append("### Features\n")
        r += lines(items)
        r.append("")
        if any("🧪" in x for x in r):
            r.append("Lines marked 🧪 are in the code but still need a test on a real device.\n")

    r.append("### Download\n")
    if ver:
        r.append(f"Get the APK from the [Releases]({rel}) page (`Pulse-{aid}-{ver}.apk`). "
                 f"It installs beside Pulse with its own package (`com.umutk.pulse.{aid}`) and opens straight into {short(name)}. "
                 "Material is its default look; Windows 95, XP, 7, 10, 11 and AMOLED are in its settings.\n")
    else:
        r.append(f"The first APK of {name} comes with the next Pulse release, on the [Releases]({rel}) page.\n")

    r.append("### Source\n")
    r.append(f"{name} is one of the apps of [Pulse](https://github.com/xUmutKx/Pulse). Its source code lives in "
             f"**[xUmutKx/Pulse](https://github.com/xUmutKx/Pulse)** and it is built from there; this repository only holds its page and its releases. "
             "Issues and pull requests go to Pulse.\n")
    open(f"{out}/README.md", "w", encoding="utf-8").write("\n".join(r))


if __name__ == "__main__":
    main()
