#!/usr/bin/env python3
"""Small copies of Pulse's big pictures for the apps on their own (app/src/standalone_slim/<group>/res).

An app on its own (-PpulseApp=<id>) has no home-screen widgets, no launcher, no login screen and no screen covers, but the
resource shrinker keeps their pictures (res/raw/keep.xml and the names looked up at runtime). Each group below gets a copy of
its pictures at a small size, under the same file name and folder, so it replaces the big one in that app's APK; the full-size
pictures come with the packs downloaded on first use. The app that owns a group keeps the originals (app/build.gradle.kts).

Run again after adding pictures:  python3 -I scripts/gen_slim_res.py
"""
import os, re, shutil, sys
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MAIN = os.path.join(ROOT, "app/src/main/res")
OUT = os.path.join(ROOT, "app/src/standalone_slim")
# the copies that already exist elsewhere for every app on its own (never two copies of one resource in one build)
TAKEN = [os.path.join(ROOT, "app/src/standalone_walls/res")]

# group -> (file name pattern, longest side in px)
GROUPS = {
    "widgets": (r"^(preview_|gadget_|face_)", 48),
    "walls": (r"^(wall_|mw10_|mw11_|mwx_|win11_wall_|splash_|win11_splash_bg)", 720),
    "launch": (r"^launch_", 128),
    "clock": (r"^clk_", 64),
    "skins": (r"^wms_", 48),
    "cts": (r"^cts_", 160),
}


def taken():
    names = set()
    for t in TAKEN:
        for d, _, fs in os.walk(t):
            for f in fs:
                names.add((os.path.basename(d), os.path.splitext(f)[0]))
    return names


def shrink(src, dst, side):
    im = Image.open(src)
    im.load()
    w, h = im.size
    k = min(1.0, side / max(w, h))
    if k < 1.0:
        im = im.resize((max(1, round(w * k)), max(1, round(h * k))), Image.LANCZOS)
    ext = os.path.splitext(dst)[1].lower()
    if ext == ".webp":
        im.save(dst, "WEBP", quality=55, method=6)
    elif ext in (".jpg", ".jpeg"):
        im.convert("RGB").save(dst, "JPEG", quality=55, optimize=True)
    else:
        im.save(dst, "PNG", optimize=True)
    # never bigger than the original
    if os.path.getsize(dst) >= os.path.getsize(src):
        shutil.copyfile(src, dst)


def main():
    skip = taken()
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    total = [0, 0]
    for group, (pat, side) in GROUPS.items():
        rx = re.compile(pat)
        for folder in sorted(os.listdir(MAIN)):
            if not folder.startswith(("drawable", "mipmap")):
                continue
            for f in sorted(os.listdir(os.path.join(MAIN, folder))):
                name, ext = os.path.splitext(f)
                if ext.lower() not in (".webp", ".png", ".jpg", ".jpeg") or f.endswith(".9.png") or not rx.search(name):
                    continue
                if (folder, name) in skip:
                    continue
                out_dir = os.path.join(OUT, group, "res", folder)
                os.makedirs(out_dir, exist_ok=True)
                src, dst = os.path.join(MAIN, folder, f), os.path.join(out_dir, f)
                shrink(src, dst, side)
                skip.add((folder, name))
                total[0] += os.path.getsize(src)
                total[1] += os.path.getsize(dst)
    print(f"{total[0] / 1048576:.1f} MB -> {total[1] / 1048576:.2f} MB")


if __name__ == "__main__":
    sys.exit(main())
