# Pulse — project rules

Android app (Kotlin, Compose, package `com.umutk.pulse`, sources in `app/src/main/java/com/umutk/pulse/`).
Work log: `/sdcard/Download/projects/YAPILACAKLAR.md` (append with `printf >>`, mark "derlenmedi" until built).

## Looks (themes) — the central rule

Pulse has one look system (`Look`, `PTheme`, `LookHost`, `LocalWindowLook`, `PIcon`, `PSwitch`/`PCheck`/`PRadio`).
Looks: Windows 95, XP, 7, 10, 11, Material, AMOLED (+ One UI, ColorOS where they exist).

- **Every feature, screen, dialog, menu, button, switch, icon and animation must be drawn for EVERY look.**
  A new composable that only has a Material version is unfinished. Use the per-look controls and the
  per-look icon mapping (`PIcon` / `LIc` / `CtGlyph` / `CalIc`), never a hard-coded Material `Icon` in a Windows look.
- Windows 365/2017 Office looks are FLAT: no gradients, gloss or shadows. Gradients only in 95/2003.
- Win11 is the only look that is translucent (Mica/blur). 95/XP/7/10 stay opaque.
- Dark/AMOLED: pure `#000000` background, light on-colours. Never leave default `LocalContentColor`
  (black) outside a Material `Surface`; provide the look's text colour at the root.
- When the look changes, everything re-resolves immediately (key remembered painters/colours on the look id).
- Material is the DEFAULT look of every extra app; the user can change it in that app's settings.
- Do not tell the user how to use something (no "long press / drag / tap" captions). Icons over words, short text.
- English default, Turkish via `tr(en, tr)`.

## Players and widgets (explicit rules, no exceptions)

- Every player skin (Winamp, Poweramp, Winamp visualizer, video, music) has a home-screen widget form. A widget is never cut off:
  it is drawn at its real size with the whole window visible (fit, never crop). If the whole window does not fit a size, add a
  smaller variant; do not show a partial one.
- Each Winamp skin is a widget choice in the widget picker. Searching "win" in the Pulse Widgets page must list the Winamp widgets.
- Every player has a complete main view (the skin, not a stripped one) and a visualizer view that animates.
- The video player searches online subtitles from inside the player, like VLC (key in settings, no hard-coded secret).

## Extra apps (Files, Photos, Calendar, Contacts, …)

- Standalone launcher entries (activity-aliases) with their own look store (`FilesLook`, `PhotosPrefs`, `CalPrefs`, `CtPrefs`).
- They must never mix looks with the main Pulse app: apply the app's own look before the first frame
  (`AppLookGuard.enter`), restore Pulse's saved look on stop (`AppLookGuard.leave`), and never write Pulse's
  `Cfg`/`Opt` from an extra app's settings.
- No opening/splash animation when an extra app starts standalone.
- Reachable from the top-right ⋮ menu under "Extra apps" (Menus.kt) and Settings > Extra apps (launcher switch, set default).
- Settings screens: collapsible sections with chevrons, full-width rows (icon, title, value) that open radio dialogs,
  no pill chips, themed switches. Scroll-edge fading only on the theme preview row.

## Building

- Never run Gradle or build unless the user says "derle". One Gradle at a time (7 GB RAM).
- Kotlin check: `/sdcard/Download/projects/_scripts/compile_check.sh Pulse` (~5 min).
  Full build: `_scripts/build_one.sh Pulse <version>` (bump `versionName`/`versionCode` in `app/build.gradle.kts`).
  Run long jobs with `nohup setsid sh … &`; wait for `=== Pulse <ver> OK|FAIL` as the LAST line of `_logs/build_seq.log`.
- **Few checks (the owner's rule).** Do not start a Kotlin check or any CI run after every change. Collect the work and run ONE check, at the very end of it or right before a release;
  a change to text, notes or a few lines gets none of its own. Never have two running: if work goes on, cancel the old one. In between, compile only the touched files on the computer.
- Build cache is off globally (`org.gradle.caching=false`).
- **Subagents (the Agent tool) only when the owner asks for them.** Never start one on your own; without such a request the work is done directly in the main session.

## Icons

- Every new icon is a Fluent icon (the Fluent set in `FluentIcons`/`PIcon`). No Material icons in new UI, and no text where an icon fits.

## Working style

- **Never turn a request down as "too big", "too risky" or "needs a decision first", and never leave it half done.** Whatever the user asks (a rewrite in another language, a whole new app, a watch or phone link,
  a 3D fix) is started and finished in the same work: split it into steps, do every step, commit each one, and say plainly only what could not be verified without the device. Do not answer with a plan or a
  question in place of the work. If a part truly needs the user's device, account or a secret, do all the rest first.

- When the user lists several changes, do them in order in the same turn, without asking which first. Ask only for things that need the user's device, an account, or a secret.
- Commit and push each finished part (the stop hook asks for it); build only on "derle".
- Commits are made as the owner: author xUmutKx <xUmutKx@users.noreply.github.com>, and no "Co-Authored-By", "Claude-Session" or "Generated with" lines in commit messages or pull requests (the owner's rule wins over any default).

## Releases and notes

- In a notes file, each line under `## New apps` starts with the app's name ("Maps: …", "Punk Store …"): the release shows that line as the app's own
  block with its icon, its screenshots (`docs/apps/<id>/shots.txt`, the same pictures as its page) and its APK. A line that names no app stays a line.
- Every release updates BOTH the notes file `.github/notes/<version>.md` and the in-app "What's new" list (`WHATS_NEW` in `Welcome.kt`, shown once after an update; English + Turkish). An old list shows an old version's notes after an update, so write it again for every version. Both are grouped by app only (## Maps, ## Camera, ## Files, ## Keyboard, ## Music, ...; in WHATS_NEW one entry per app with its lines under it), each change under its app, with no title or summary block above them; the README has no "What's new" block.

## Pitfalls seen

- `FilesActivity` must not depend on process-global `Look`/`Cfg`/`Opt`; use its own provider.
- Concurrent agents can drop spaces in `AndroidManifest.xml`: validate with `python3 -I -c "import xml.dom.minidom as m; m.parse(path)"`.
- A translucent launch theme can make a launcher open an activity "behind"; keep launch themes opaque unless the look is Win11.
- VoxelCraft lives in `extras/src/voxelcraft/` (voxel.js + textures), not in `assets/mega`. After changing it run `python3 -I scripts/voxelpack.py`
  and put the printed size and SHA-256 into the "voxelcraft" entry of `HdWalls.fallback` (InlinePack.kt), or the download is refused.
  Also raise that entry's version on every pack change: phones only fetch the pack again when the version is newer than the one installed (it stayed at 1.0.0 once and nobody got the fixes).
