# Pulse: remaining work (prompt for the next session)

Read CLAUDE.md first; follow its rules (every look, Fluent icons, tr(en, tr), no Gradle unless "derle", commit as xUmutKx, push to the branch and main).
Done in the last session: Extra apps open standalone, gradient Fluent icons (Office/Studio/Code now 2 colours), Voxel held items / buttons / chunk-cut fix / pause top-right / snowy leaves,
Poweramp wide + tablet layout, recent-apps task icons from the picked icon set (vector icons were blank).

## 1. Keyboard quick paste (urgent)
- A photo just taken must show in quick paste at once (now it takes about a minute or never shows). Watch MediaStore (ContentObserver) and refresh on change.
- Show every file type (zip, pdf, apk, ...), not only pictures; scan the subfolders of Download, Pictures and DCIM; a setting to include all folders.

## 2. PhotoCraft / ArtCraft / Studio
- Layers panel at the right/bottom: add, delete, move up/down, hide; a popup menu on the layer button; layers must really delete and move (now broken).
- Undo limit 300 for ArtCraft and PhotoCraft.
- New file: the chosen size shows its real format (aspect preview), not a white page.
- Tap a text layer: a small floating number pad (size), font and item type set directly; works with our keyboard and a physical one.
- Keyboard shortcuts: Ctrl+C/V/X/Z/Y/A/S, Delete, arrows (Pulse keyboard and physical keyboards).
- Background removal (on-device segmentation).
- Many Photoshop-like adjustments (levels, curves, hue/sat, vibrance, exposure, shadows/highlights, colour balance, sharpen, blur kinds, noise, vignette, etc.), not only 3.
- Effects: transparent images show white; keep alpha.
- Gallery previews in the right panel are empty: fill them.
- Pen and eraser icons are the same: separate Fluent icons; preset brushes and erasers like an OS paint app.
- S Pen: holding the pen button turns the pen into the eraser.
- File > Open / New everywhere (PhotoCraft, FilmCraft, Studio) uses the Pulse file picker, not Android's; Video "New" creates an empty project directly (no picker);
  Open puts photos first in Photo and videos first in Video.

## 3. CyberDrift (assets/mega/mega.html, Drift3D)
- Neon pass on the city (signs, lit facades at night).
- Traffic obeys rules (lanes, lights, stops).
- Most Wanted style cars; police chase: police ram and push the car (not slow it down);
  speed 0 with police next to you for 10 s -> countdown -> BUSTED.
- Music while driving.
- Show the Ferrari attribution in game (CC BY 4.0, vicent091036).

## 4. VoxelCraft
- Check on device: held tool angle (no arm: rotation in refreshHand, group t.rotation(-.2,-1.35,0)); the user may want it turned further; arm setting is off by default.
- Classic/flat-looking textures on the device: find why the world looked untextured (pack mode or atlas load).
- Garage and drivable car; tree houses; bigger villages; Twilight portal; cooking; more biomes (older tasks).

## 5. Icons
- Gradient icons may use 2 colours; keep them calm (no 4-5 colour icons).
- If the user picks an icon set, Extra apps list icons follow that set too (Office, Studio, ...).

## 6. GameHub
- Ask the user what the "version/skins/eggs in background menus" request means.

## 7. Release
- When the user says "derle": bump version, write .github/notes/<version>.md and WHATS_NEW (Welcome.kt, EN+TR), build.
