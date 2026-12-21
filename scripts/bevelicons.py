#!/usr/bin/env python3
"""
Adds Bevel95's pictures (GPL-3.0, https://github.com/bevel95/bevel95, art/assets and art/src) to the Windows 95 and XP icon packs.

Only keys a pack does not have yet are added: the pictures already in a pack are never replaced or removed.
Usage: python3 -I scripts/bevelicons.py <bevel95 checkout> <dir with icons-win95/ and icons-xp/ unpacked>
"""
import os
import re
import sys

from PIL import Image

bevel, out = sys.argv[1], sys.argv[2]
art = os.path.join(bevel, "art")


def rows_pictures():
    """The desktop pictures that art/src/desktop.rs keeps as rows of letters, by constant name."""
    src = open(os.path.join(art, "src", "desktop.rs"), encoding="utf-8").read()
    pics = {}
    for m in re.finditer(r"const (\w+): Rows = Rows \{\s*w: (\d+),\s*h: (\d+),\s*palette: &\[(.*?)\],\s*rows: &\[(.*?)\]", src, re.S):
        name, w, h, pal, rows = m.group(1), int(m.group(2)), int(m.group(3)), m.group(4), m.group(5)
        colours = {a: int(c, 16) for a, c in re.findall(r"\(b'(.)', 0x([0-9A-Fa-f]{6})\)", pal)}
        lines = re.findall(r'"([^"]*)"', rows)
        if not colours or len(lines) != h:
            continue
        im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for y, line in enumerate(lines):
            for x, ch in enumerate(line[:w]):
                c = colours.get(ch)
                if c is not None:
                    im.putpixel((x, y), (c >> 16 & 255, c >> 8 & 255, c & 255, 255))
        pics[name] = im
    return pics


def sheet_95():
    """Windows 95's file-type pictures: art/assets/file-icons/win95.icons, places from art/src/file_icons.rs (decoded as core/src/file_kinds.rs does)."""
    src = open(os.path.join(art, "src", "file_icons.rs"), encoding="utf-8").read()
    table = src[src.index("const TRUE_95"):src.index("const TRUE_98")]
    data = open(os.path.join(art, "assets", "file-icons", "win95.icons"), "rb").read()
    pics = {}
    for name, at, w, h in re.findall(r'\("([^"/]+)/32", (\d+), (\d+), (\d+)\)', table):
        at, w, h = int(at), int(w), int(h)
        n = data[at]
        colours = data[at + 1:at + 1 + 3 * n]
        px = data[at + 1 + 3 * n:]
        im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for k in range(w * h):
            i = (px[k // 2] >> 4 if k % 2 == 0 else px[k // 2] & 15) if n <= 15 else px[k]
            if i:
                r, g, b = colours[3 * (i - 1):3 * i]
                im.putpixel((k % w, k // w), (r, g, b, 255))
        pics[name] = im
    return pics


def raw(path, w, h, offset=0):
    """A straight-alpha RGBA file (the program icons hold the 16×16 picture first, then the 32×32 one)."""
    d = open(os.path.join(art, "assets", path), "rb").read()[offset:offset + w * h * 4]
    return Image.frombytes("RGBA", (w, h), d)


def put(pack, key, im, pixel):
    """Saves [im] as <pack>/<key>.webp (lossless) unless the pack has that key; pixel art is enlarged 3× without smoothing."""
    d = os.path.join(out, pack)
    if any(os.path.isfile(os.path.join(d, key + e)) for e in (".webp", ".png")):
        return False
    if pixel:
        im = im.resize((im.width * 3, im.height * 3), Image.NEAREST)
    im.save(os.path.join(d, key + ".webp"), "WEBP", lossless=True, quality=100, method=6)
    return True


added = {"icons-win95": [], "icons-xp": []}

# Windows 95
rows = rows_pictures()
sheet = sheet_95()
p95 = {
    "l_pc": rows.get("W95_MY_COMPUTER"), "computer": rows.get("W95_MY_COMPUTER"), "l_recycle": rows.get("W95_RECYCLE_EMPTY"), "recycleFull": rows.get("W95_RECYCLE_FULL"),
    "l_files": rows.get("W95_EXPLORER_32"), "openFolder": rows.get("W95_FOLDER"), "emptyFolder": rows.get("W95_FOLDER"),
    "l_notepad": raw("notepad/program-95.rgba", 32, 32, 1024), "notepad": raw("notepad/program-95.rgba", 32, 32, 1024),
    "l_paint": raw("paint/program-95.rgba", 32, 32, 1024), "paint_brush": raw("paint/program-95.rgba", 32, 32, 1024),
    "l_mines": raw("minefield/win95-icons.rgba", 32, 32, 1024), "l_solitaire": raw("solitaire/icons.rgba", 32, 32, 1024), "l_games": raw("solitaire/icons.rgba", 32, 32, 1024),
    "ft_text": sheet.get("shell32-152"), "document": sheet.get("shell32-152"), "newfile": sheet.get("shell32-1"), "ft_apk": sheet.get("shell32-3"),
    "ft_image": sheet.get("mspaint-3"), "image": sheet.get("mspaint-3"), "ft_audio": sheet.get("cdplayer-110"), "music": sheet.get("mplayer-15"),
    "ft_video": sheet.get("quartz-100"), "video": sheet.get("quartz-100"), "ft_doc": sheet.get("wordpad-155"), "help": sheet.get("winhlp32-4001"),
    "globe": sheet.get("url-102"), "mail": sheet.get("sendmail-2001"), "ft_archive": sheet.get("shell32-154"), "l_cmd": sheet.get("shell32-3"),
    "l_control": sheet.get("shell32-151"), "l_cp": sheet.get("shell32-151"),
}
for k, im in p95.items():
    if im is not None and put("icons-win95", k, im, True):
        added["icons-win95"].append(k)

# Windows XP: art/assets/xp4/icons/<name>-48.rgba
def xp(name):
    f = os.path.join(art, "assets", "xp4", "icons", name + "-48.rgba")
    return raw(os.path.relpath(f, os.path.join(art, "assets")), 48, 48) if os.path.isfile(f) else None

pxp = {
    "l_pc": "my-computer", "computer": "my-computer", "l_recycle": "recycle-bin-empty", "recycleFull": "recycle-bin-full", "l_files": "windows-explorer",
    "l_control": "control-panel", "l_cp": "control-panel", "l_settings": "control-panel", "l_mines": "minesweeper", "l_solitaire": "solitaire",
    "l_paint": "paint", "paint_brush": "paint", "l_notepad": "notepad", "notepad": "notepad", "l_calc": "calculator",
    "l_music": "windows-media-player", "l_video": "windows-media-player", "music": "my-music", "video": "windows-media-player", "play": "windows-media-player",
    "l_messages": "windows-messenger", "chat": "windows-messenger", "mail": "e-mail", "globe": "internet", "help": "help-and-support",
    "openFolder": "folder-open", "emptyFolder": "folder", "ft_text": "file-text", "document": "my-documents", "ft_apk": "file-program", "newfile": "file-unknown",
    "newfolder": "task-new-folder", "print": "printers", "image": "my-pictures", "photos": "my-pictures", "fd_pictures": "my-pictures", "fd_music": "my-music",
    "fd_docs": "my-documents", "dv_internal": "drive-fixed", "dv_system": "drive-fixed", "dv_sd": "drive-removable", "dv_usb": "drive-removable",
    "desktop": "show-desktop", "restore": "task-restore", "recent": "my-recent-documents", "l_cmd": "run", "l_taskmgr": "task-system-information",
    "l_games": "folder-programs", "paste": "task-copy", "cut": "task-move", "home": "my-computer",
}
for k, n in pxp.items():
    im = xp(n)
    if im is not None and put("icons-xp", k, im, False):
        added["icons-xp"].append(k)

for p, ks in added.items():
    print(p, len(ks), " ".join(ks))
