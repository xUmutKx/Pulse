#!/usr/bin/env python3
"""Copies Punk Store (github.com/xUmutKx/PunkStore, GPL-3.0) into Pulse as an extra app.

    python3 -I tools/port_punkstore.py <PunkStore checkout>

What it does, every time from scratch (the port is generated, do not edit it by hand; fix the rules here instead):
- the Kotlin/Java sources go to app/src/main/java/com/umutk/pulse/extras/punk (package com.umutk.pulse.extras.punk);
  its MainActivity becomes PunkActivity, R and the version come from Pulse;
- every resource gets the prefix punk_ (drawable, layout, xml, font, colour, id), its theme is Theme.PulsePunk;
  the store's own launcher icon is replaced by Pulse's AMOLED one (drawable/launch_punk.xml, kept by hand);
- its assets go to assets/punk/, except the screenshots of my own apps (assets/umutk, 4 MB): the store loads those from
  PunkStore's repository at the commit it was ported from (UMUTK_SHOTS), so they are not in every APK of Pulse;
- Pulse's Windows looks (extras/punklooks/PunkLooks.kt, kept by hand) are added to its designs: Microsoft Store (Windows 11),
  Windows 10 Store, Windows 7, Windows XP and Windows 95, beside its Steam looks, Material You and AMOLED black;
- a few lines are changed so it can live inside another app (the PATCHES list): no self update (Pulse updates itself),
  its own notification channels, ids and file provider, and the crash screen only reads its own process.
"""
import os, re, shutil, sys

if len(sys.argv) != 2: sys.exit(__doc__)
SRC = os.path.abspath(sys.argv[1])
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
S_MAIN = os.path.join(SRC, "app/src/main")
S_JAVA = os.path.join(S_MAIN, "java/com/punkstore")
D_JAVA = os.path.join(ROOT, "app/src/main/java/com/umutk/pulse/extras/punk")
D_RES = os.path.join(ROOT, "app/src/main/res")
D_ASSETS = os.path.join(ROOT, "app/src/main/assets/punk")
PKG = "com.umutk.pulse.extras.punk"
PREFIX = "punk_"

ver = re.search(r'versionName\s*=\s*"([^"]+)"', open(os.path.join(SRC, "app/build.gradle.kts")).read()).group(1)
# the commit of the PunkStore checkout: the screenshots of my own apps are read from it (raw.githubusercontent.com)
SHA = os.popen(f"git -C '{SRC}' rev-parse HEAD").read().strip()
if not re.fullmatch(r"[0-9a-f]{40}", SHA): sys.exit("port_punkstore: the PunkStore checkout has no git commit (its screenshots are linked by commit)")
UMUTK_SHOTS = f"https://raw.githubusercontent.com/xUmutKx/PunkStore/{SHA}/app/src/main/assets/umutk/"

# ---- resources ------------------------------------------------------------------------------------------------------------------------------------------------
# the store's own launcher icon (adaptive, blue) is not copied: Pulse's AMOLED icon stands in for it everywhere
SKIP_RES = {"mipmap-anydpi-v26/ic_launcher.xml", "mipmap-anydpi-v26/ic_launcher_round.xml", "drawable/ic_launcher_background.xml", "drawable/ic_launcher_foreground.xml"}
ICON_REF = "@drawable/launch_punk"
names = {}  # type -> {old name}
for d, _, fs in os.walk(os.path.join(S_MAIN, "res")):
    for f in fs:
        rel = os.path.relpath(os.path.join(d, f), os.path.join(S_MAIN, "res"))
        if rel in SKIP_RES: continue
        typ = rel.split("/")[0].split("-")[0]
        if typ == "values":
            for m in re.finditer(r'<(color|style|string|dimen)\s+name="([^"]+)"', open(os.path.join(d, f)).read()):
                names.setdefault(m.group(1), set()).add(m.group(2))
        else:
            names.setdefault(typ, set()).add(os.path.splitext(f)[0])
ids = set()
for d, _, fs in os.walk(os.path.join(S_MAIN, "res/layout")):
    for f in fs: ids |= set(re.findall(r'@\+id/(\w+)', open(os.path.join(d, f)).read()))
names["id"] = ids

def rn(typ, n):
    if typ == "style": return "Theme.PulsePunk" if n == "Theme.Punk" else PREFIX + n
    return PREFIX + n

def fix_xml(t):
    t = re.sub(r'@mipmap/ic_launcher(_round)?\b', ICON_REF, t)
    def sub(m):
        plus, typ, n = m.group(1) or "", m.group(2), m.group(3)
        return f"@{plus}{typ}/{rn(typ, n)}" if n in names.get(typ, ()) else m.group(0)
    t = re.sub(r'@(\+)?(drawable|layout|xml|font|color|id|style|mipmap|string|dimen)/([\w.]+)', sub, t)
    t = re.sub(r'<(color|style|string|dimen)\s+name="([^"]+)"', lambda m: f'<{m.group(1)} name="{rn(m.group(1), m.group(2))}"' if m.group(2) in names.get(m.group(1), ()) else m.group(0), t)
    return t

# remove what an earlier run put in Pulse's res
for d, _, fs in os.walk(D_RES):
    for f in fs:
        if f.startswith(PREFIX): os.remove(os.path.join(d, f))
for d, _, fs in os.walk(os.path.join(S_MAIN, "res")):
    for f in fs:
        rel = os.path.relpath(os.path.join(d, f), os.path.join(S_MAIN, "res"))
        if rel in SKIP_RES: continue
        out = os.path.join(D_RES, os.path.dirname(rel), PREFIX + f)
        os.makedirs(os.path.dirname(out), exist_ok=True)
        if f.endswith(".xml"): open(out, "w").write(fix_xml(open(os.path.join(d, f)).read()))
        else: shutil.copyfile(os.path.join(d, f), out)

# ---- assets ----------------------------------------------------------------------------------------------------------------------------------------------------
shutil.rmtree(D_ASSETS, ignore_errors=True)
if os.path.isdir(os.path.join(S_MAIN, "assets")): shutil.copytree(os.path.join(S_MAIN, "assets"), D_ASSETS, ignore=lambda d, fs: ["umutk"] if os.path.samefile(d, os.path.join(S_MAIN, "assets")) else [])

# ---- code ------------------------------------------------------------------------------------------------------------------------------------------------------
# (file, old, new): every one has to match, so a change upstream that moves the line stops the port instead of leaving the store half adapted
PATCHES = [
    # Pulse updates itself: the store never offers its own APK inside Pulse
    ("Updater.kt", "suspend fun checkSelf(c: Context, installedCode: Long): AppItem? = withContext(Dispatchers.IO) {",
     "suspend fun checkSelf(c: Context, installedCode: Long): AppItem? = if (PunkInfo.EMBEDDED) null else withContext(Dispatchers.IO) {"),
    ("Updater.kt", "val cur = c.packageManager.getPackageInfo(c.packageName, 0).versionName.orEmpty()", "val cur = PunkInfo.VERSION"),
    ("Updater.kt", "nm.notify(1, ", "nm.notify(PunkInfo.NOTE_UPDATES, "),
    ("SteamSettings.kt", "runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty()", "PunkInfo.VERSION"),
    ("CrashReportActivity.kt", "runCatching { packageManager.getPackageInfo(packageName, 0).versionName.orEmpty() }.getOrDefault(\"?\")", "PunkInfo.VERSION"),
    # the system's ANR list is the whole app's (Pulse too): only the store's own process counts
    ("CrashLog.kt", ".filter { it.reason == android.app.ApplicationExitInfo.REASON_ANR && it.timestamp > seen }",
     ".filter { it.reason == android.app.ApplicationExitInfo.REASON_ANR && it.timestamp > seen && it.processName.endsWith(PunkInfo.PROCESS) }"),
    ("Installer.kt", '"com.punkstore.app.files"', '"${c.packageName}.punkfiles"'),
    ("AutoUpdate.kt", "private const val JOB = 4201", "private const val JOB = PunkInfo.JOB_UPDATES"),
    # Pulse's own notifications use small ids: the store's running download gets one of its own
    ("DownloadService.kt", "startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(2, n)",
     "startForeground(PunkInfo.NOTE_DOWNLOADS, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(PunkInfo.NOTE_DOWNLOADS, n)"),
    ("DownloadService.kt", "if (fgPkg == pkg) 2 else pkg.hashCode()", "if (fgPkg == pkg) PunkInfo.NOTE_DOWNLOADS else pkg.hashCode()"),
    ("DownloadService.kt", ".notify(2, build(", ".notify(PunkInfo.NOTE_DOWNLOADS, build("),
    ("SteamDbWeb.kt", 'assets.open("steamdb.js")', 'assets.open("punk/steamdb.js")'),
    ("Extras101.kt", "val ai = pi.applicationInfo\n", "val ai = pi.appInfo\n"),
    ("GitHubRepo.kt", '"file:///android_asset/umutk/$f"', '"' + UMUTK_SHOTS + '$f"'),
    # Pulse's Windows looks (extras/punklooks): new designs, their palettes, the raised edge of Windows 95 and their names in both design lists
    ("Store.kt", "enum class Design(val steam: Boolean) { STEAM(true), STEAM2013(true), STEAM2006(true), MATERIAL(false) }",
     "enum class Design(val steam: Boolean) { STEAM(true), STEAM2013(true), STEAM2006(true), WIN11(true), WIN10(true), WIN7(true), WINXP(true), WIN95(true), MATERIAL(false) }"),
    ("Theme.kt", "Design.STEAM, Design.STEAM2013, Design.STEAM2006 -> steamScheme()",
     "Design.STEAM, Design.STEAM2013, Design.STEAM2006, Design.WIN11, Design.WIN10, Design.WIN7, Design.WINXP, Design.WIN95 -> steamScheme()"),
    ("Theme.kt", "fun palFor(d: Design) = when (d) { Design.STEAM2013 -> PAL_2013; Design.STEAM2006 -> PAL_2006; else -> PAL_MODERN }",
     "fun palFor(d: Design) = when (d) { Design.STEAM2013 -> PAL_2013; Design.STEAM2006 -> PAL_2006; else -> com.umutk.pulse.extras.punklooks.winPal(d) ?: PAL_MODERN }"),
    ("Theme.kt", "val bevel get() = pal === PAL_2006", "val bevel get() = pal === PAL_2006 || com.umutk.pulse.extras.punklooks.winBevel(pal)"),
    ("Screens.kt", 'Design.STEAM2006 -> t("Steam 2006 (zeytin yeşili)", "Steam 2006 (olive)"); else -> "Material You" }',
     'Design.STEAM2006 -> t("Steam 2006 (zeytin yeşili)", "Steam 2006 (olive)"); Design.MATERIAL -> "Material You"; else -> com.umutk.pulse.extras.punklooks.winTitle(d).first }'),
    ("SteamSettings.kt", 'else -> "Material You" to t("Android\'in kendi renkleri", "Android\'s own colors")',
     'Design.MATERIAL -> "Material You" to t("Android\'in kendi renkleri", "Android\'s own colors")\n                    else -> com.umutk.pulse.extras.punklooks.winTitle(d)'),
]
# notification channels: the app's channels are shared by all of Pulse, so the store's get names of their own
CHANNELS = ["downloads", "confirm", "sales", "updates"]

shutil.rmtree(D_JAVA, ignore_errors=True)
os.makedirs(D_JAVA)
done = set()
for f in sorted(os.listdir(S_JAVA)):
    if not f.endswith((".kt", ".java")): continue
    t = open(os.path.join(S_JAVA, f)).read()
    t = re.sub(r'^package com\.punkstore\b', "package " + PKG, t, flags=re.M)
    t = re.sub(r'\bimport com\.punkstore\.', "import " + PKG + ".", t)
    t = re.sub(r'\bcom\.punkstore\.(?=[A-Z])', PKG + ".", t)
    t = re.sub(r'\bMainActivity\b', "PunkActivity", t)
    t = t.replace("BuildConfig.VERSION_NAME", "PunkInfo.VERSION")
    # Pulse compiles against a newer SDK, where PackageInfo.applicationInfo may be null
    t = re.sub(r'\.applicationInfo\.(?=(flags|enabled)\b)', ".appInfo.", t)
    for i, (pf, old, new) in enumerate(PATCHES):
        if pf == f:
            if old not in t: sys.exit(f"port_punkstore: {f} no longer has: {old}")
            t = t.replace(old, new); done.add(i)
    for ch in CHANNELS:
        t = re.sub(r'NotificationChannel\("' + ch + '"', 'NotificationChannel("punk_' + ch + '"', t)
        t = re.sub(r'NotificationCompat\.Builder\((\w+), "' + ch + r'"\)', r'NotificationCompat.Builder(\1, "punk_' + ch + '")', t)
    def rsub(m):
        typ, n = m.group(1), m.group(2)
        if typ == "mipmap" and n.startswith("ic_launcher"): return "R.drawable.launch_punk"
        return f"R.{typ}.{rn(typ, n).replace('.', '_')}" if n in names.get(typ, ()) or (typ == "style" and n.replace("_", ".") in names.get("style", ())) else m.group(0)
    t2 = re.sub(r'(?<![\w.])R\.(drawable|layout|xml|font|color|id|style|mipmap|string|dimen)\.(\w+)', rsub, t)
    uses_r = t2 != t or re.search(r'(?<![\w.])R\.\w+\.', t2)
    t = t2
    if uses_r and not re.search(r'^import com\.umutk\.pulse\.R$', t, re.M):
        t = re.sub(r'^(package [\w.]+;?)\n', r'\1\n\nimport com.umutk.pulse.R' + (";" if f.endswith(".java") else "") + "\n", t, count=1, flags=re.M)
    name = "PunkActivity.kt" if f == "MainActivity.kt" else f
    head = "// Punk Store " + ver + " (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.\n"
    open(os.path.join(D_JAVA, name), "w").write(head + t)
missing = [PATCHES[i] for i in range(len(PATCHES)) if i not in done]
if missing: sys.exit("port_punkstore: these files are gone: " + ", ".join(p[0] for p in missing))

open(os.path.join(D_JAVA, "PunkInfo.kt"), "w").write(f'''// Made by tools/port_punkstore.py: do not edit by hand.
package {PKG}

/** Punk Store inside Pulse: its version, and the names it uses so it does not clash with the rest of Pulse. */
object PunkInfo {{
    const val VERSION = "{ver}"
    /** Inside Pulse: no self update (Pulse updates itself). */
    const val EMBEDDED = true
    /** The process the store runs in (see the manifest). */
    const val PROCESS = ":punk"
    const val JOB_UPDATES = 74201
    const val NOTE_UPDATES = 74202
    const val NOTE_DOWNLOADS = 74203
}}

/** PackageInfo.applicationInfo, never null (Pulse's SDK marks it nullable; an empty one has no flags and is enabled). */
val android.content.pm.PackageInfo.appInfo: android.content.pm.ApplicationInfo
    get() = applicationInfo ?: android.content.pm.ApplicationInfo()

/** The store's own file provider (Pulse's FileProvider entry is another one; two entries of one class cannot share a manifest). */
class PunkFileProvider : androidx.core.content.FileProvider()
''')
print(f"Punk Store {ver} ported: {len(os.listdir(D_JAVA))} source files")
