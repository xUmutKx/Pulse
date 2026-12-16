# TODO_PROGRESS

Work continues from this file. `[x]` = done in code (not compiled or tried on the device unless it says so), `[~]` = partly done, `[ ]` = not started.
The older task list is in `docs/PROGRESS.md` (kept as it was).

Rule from the user: no build until the work is done. Then one build after VoxelCraft, then another build plus a Kotlin check.
Build 1 (48718635515) failed: Supernova homeClosed (fixed). Build 2 + Kotlin check dispatched; the check found 23 app errors (fixed in ca7c47016), then 1 more (fixed); Kotlin check 48720936383 PASSED. Build 3 (48722052478) dispatched on 201dd887f.

## 1. Files
- [x] Home: no black tint in light Material You / One UI / ColorOS (black only for dark Material or AMOLED)
- [x] Material dialogs (e.g. Look picker) opaque; only Win11 is see-through
- [x] Files settings page background follows the Files look (no white cards on black)
- [x] Bottom bar you can edit: add/remove tabs (Home, Browse, Share, Search, Bin, More)
- [x] Recycle Bin black screen: open it as a tab inside Files (drawer Trash row → tab "bin")
- [x] Browser ⋮ menu: Show/Hide hidden files
- [x] Animations (tab switch, folder open): tab switch, folder open, list items
- [x] Theme picker screen colours in every look
- [x] Landscape: no preview, and the empty row with only ⋮ at the top right
- [x] Column view: back arrow at the top, long-press selection, ⋮ menu; column view in settings
- [x] Deleting many files is slow → delete them together, fast
- [x] Copying the tree path does not copy (shows "eee")
- [x] Measure storage in the background while Files is closed
- [x] Select archive/APK/XAPK/ZIP → compress / split into parts
- [x] Folder sizes: keyboard closes when it opens
- [x] When several files arrive, a pill at the top shows them all (works for photos, not files)
- [x] ⋮ menu: Copy item first; long press shows the name; copy menu only as small as the ⋮ menu
- [x] Bug-report build in Files: the bottom-right + blocks things; ⋮ icon at the top right; AMOLED black pill
- [x] Special icons for Download / Photos / Music folders in the Pulse file picker; finger drag
- [x] APK files cannot be picked in some apps (picker filter); allow picking several XAPKs
- [x] "Files loading" never finishes → faster, open straight away
- [x] APK installer: the split-APK button crashes → fix or remove it

## 2. Mini games and VoxelCraft
- [x] Delete 294 mini games (shelf, descriptions, covers; a DELETED set keeps them out even where the page knows them)
- [x] Voxel fixes (ONARIM 1-10): drops, villager jobs + trade, doors, joystick lock, rcar crash, roads 90°, UV inset, seagrass water (no hanging water cubes, surface over plants; screenshot checked)
- [~] Nether / End / Aether, mobs, mods (91-point roadmap; full text in the session scratchpad voxel_roadmap.txt). Done so far:
  - [x] #20 Jade look box (block, tool, dig %, mob health)
  - [x] #25 inventory sort (id / name / count)
  - [x] #37 third-person camera behind / front, wall collision, player body (F5 or Settings)
  - [x] #43 eating crumbs · #45 wind sway on plants · #46 water waves · #47 death tip-over + smoke · #48 block pop-in
  - [x] #49 screen shake (explosions, falls) · #50 sprint + FOV kick · #51 corner AO (already there) · #52 dusk/dawn sky
  - [x] #53 crack stages (already there) · #54 turquoise underwater fog · #55 deep cave darkening · #57 glowing ores
  - [x] #22 seasons · #13 sharks + bears · #15 waystones · #19 combo attacks · #27 quarry · #29 EMC table · #30 rails + minecarts
  - [x] #36 isometric view · #41 sword guard · Nether floater (fireballs) + Hogman (neutral) · End shell box (homing shards, lift) · Boomer (burst mob)
  - [x] Mods (pack 1.2.0): Create-style rotation (water wheel, crank, shafts, cogs, millstone, fan, belts), IC2-style power (generator, solar, BatBox, cable, macerator, electric furnace), Thaumcraft-style magic (vis crystals, arcane workbench, crucible, wands, thaumometer, greatwood/silverwood), Tinkers-style smeltery (cobalt, ardite, manyullyn, hammer 3x3, excavator, lumber axe, broadsword, cleaver), AE-style ME storage (controller, drives, cells, terminal)
  - [x] Redstone (dust, lever, torch, block, plate, lamp, piston, doors), campfire cooking, enchanting table (sharpness, efficiency, fortune), fishing rod, minimap, eye of ender, stronghold corridors and rooms, Ender Dragon with End crystals
  - [x] 21 new creatures: stray, bogged, wither skeleton, husk, drowned, witch, pillager, vindicator, evoker, enderman, blaze, phantom, silverfish, ravager, 5 dinosaurs, fire drake, dragon
  - [x] Dungeons dimension: isometric walled arena, endless waves with elites, a fire drake every 5th wave and a dragon every 10th, emeralds and an emerald shop, artifact buttons
  - [x] Villages: watchtower, balcony house, windmill, fountain square, flower garden, market stalls; 14 flowers by biome; every plant tuft turned and sized differently
  - [x] Mods menu (in the game menu): mod kit, Dungeons, the End, creature spawner, guide; creative tab "Mods". Art: Tinkers' Construct MIT (CREDITS.txt), the rest drawn new
  - [ ] still open: smart moving (crawl/climb), chest lid animation, Millénaire, backpacks, carry-on, tropical dimension

## 3. Launcher
- [~] App drawer and moving apps inside folders do not work (drag code looks right; needs the device)
- [x] Win11: settings open as windows; Delete; no drag bin; no shrink on right-click; Properties last; Fluent desktop icons
- [x] Supernova: no "+ Add to home" row; hold Remove → uninstall
- [x] Hiding also hides from search (Supernova search, Game Hub games, keyboard app panel)
- [x] Samsung-style round icon frame as the default (One UI shape + plate; Supernova already One UI)
- [~] Every Win11 window see-through with x - □ (desktop windows already Mica/Aero with caption buttons; settings now open as windows)

## 4. Keyboard
- [x] Landscape/tablet layout; suggestion bar 4 on phones / 8 on tablets
- [x] Button to hide the side panels
- [x] Floating keyboard: keys really press, WASD for games (held keys via own key server over Shizuku/root; IME sends down/up)
- [x] ° removes the space before it (28°), also with the number still open and several spaces
- [x] Landscape camera cut-out black and even on both sides (also the iOS look, which had no strip)

## 5. CTS
- [x] Live translation + local language packs, two-finger scroll/zoom, copy menu, AI answer format, ChatGPT/DeepSeek handoff
- [x] Opening animation: no big shrink at the start, selection must not vanish (photo slides up instead of shrinking)
- [x] AI answer accuracy: own model reads the web text first and keeps to it, loops cut; follow-ups lead with the question, short context
- [x] Copying the same thing 3 times showed nothing: every copy shows its bar at once, the same paste is not started twice, an identical file already there is skipped

## 6. YTX / Music
- [x] YTX partial download
- [x] YTX lyrics deleted on close; old unlinked saved copies purged once
- [x] Music: "Audio" album gone (folder names are no album), recap with YT songs (done before), page transition, YouTube Music tabs (Home, Explore, Library)
- [x] Music fade in/out on play and pause

## 7. Other
- [x] Toolkit hide/show + merged groups; captive portal sign-in; SMS copy; meal menu picture filter; Thorium WebView row
- [x] Toolkit: Quick Settings tiles for the tools that had none (meal menu, performance, system overview, screen test, resolution, chance games), Fluent icons
- [x] Weather: "waiting for your location" → the chosen place after 5 s (Toolkit sky tools and the Weather app: last fix, else first saved city)
- [x] Screen rotation lock: hold → auto mode; taps go round 0→90→180→270→Auto, never stuck at 0°
- [x] Meal menu collapsed by default (today's row only), chevron opens address, days, notify
- [x] Office side menu (whole collapsed strip / pull-down brings the bar back, A43); LSPosed blackout opens BlackOut (MODULE_SETTINGS alias, A51)
- [x] Pulse functions to replace One UI Home: edge panel (handle on the accessibility helper, chosen apps, side; Toolkit > Edge panel)
- [x] GitHub issues: crashes 55-58, 60 fixed (Bluetooth/sync permissions, unique AI rows); 51/52/54/59/61 need the device or more detail
- [x] Icons: YTX / CTS / Good Lock / Device manager in 2-3 colours (A14)

## 8. Latest round (2.4.4)
- [x] Files landscape: menu + search moved into the path row, top row folded; real thumbnails in the preview pane; page rebuilt on orientation flip
- [x] Supernova: Samsung / Theme Park icon theme on every icon (disk cache keyed on the theme, redrawn on resume)
- [x] Supernova: turned phone recents in the dock row after a thin line; 2 rows sideways; tablets 7 rows; big mode 4/5 columns + own icon size
- [x] App manager: scrollbar, Keep filter (else reset), list starts at the top, Fluent icons
- [x] App page: links section open with See; foldable + searchable sections; activities/actions to home as shortcuts
- [ ] App manager "bottom app icon transparent": unclear which icon; needs a screenshot
- [x] Installer: Win11 window always blurred (Win7 opaque)
- [x] Notes: live styled writing field (marks hidden), Samsung Notes feel (no code copied)
- [~] One UI Home removal: Pulse has navbar, edge panel, launcher; removing the package itself is done on the device
- [ ] Games: terrain research (index.html + luanti), MC 3x3 crafting + recipe book, village foundations, textures for new blocks, infinite chunks in other dimensions, iso tap-to-move, hand rework, Drift3D world, stress toys, mini-game merge

## 9. Round 2.4.5
- [x] Two headphones: per-source output (music / video / YTX) or same on all, Device manager > Sound (needs device test)
- [x] Village lights: street lantern block (not wool)
- [x] Voxel isometric = dungeon fighting mode: steep close camera, zoom (setting + vertical drag), stick screen-relative, tap to walk/strike, roof cutaway, best sword to hand, foe packs, one-tap switch button
- [x] Block info box: hidden in isometric, setting to turn off; arm with items on by default
- [x] Recipe book: own panel left of the grid, red slots, ghost pieces
- [x] Villages: biome ground (no grass in desert), sandstone desert villages, roof per house, 1-wide side streets, trees cleared from plots; warm peaks keep biome
- [x] Hand further in + fail shake
- [x] Standalone Photos/Contacts/Calendar/YTX: LSPosed alias removed (2.4.4 build failure)
- [ ] Hand: more animations; Drift3D world; stress toys; mini-game consolidation; terrain research (uploaded index.html, luanti)

## Yapılacak (CTS + Pulse AI, 2026-12-16)
- Pulse AI LiteRT-LM (branch `ai-litert`): full flavour derlemesi denenmedi (litertlm 0.20.1 AGP 8.5.2 / compileSdk 36 / minSdk 21 ile uyumlu mu bakılacak); geçince main'e alınacak. Gerekirse `tools:overrideLibrary`.
- Modeller sayfası: hızlandırıcı seçimi (Otomatik GPU→CPU / GPU / CPU / NPU) için ayar satırı (Store.accel/setAccel hazır), modelin hangi donanımda çalıştığını göster (AiEngine.runsOn).
- Model silerken "X GB boşalacak, silinsin mi?" onay penceresi.
- Game Hub kapakları (filesDir/gamehub/cover_*) Download/Pulse/Covers'a taşınsın (.nomedia ile), taşırken boyut sorulsun.
- Gallery'nin medya arama modelleri (EmbeddingGemma-2: akıllı albüm, videoda an bulma) Fotoğraflar aramasına.
- Gemma 4 sansürsüz (abliterated) sürüm: açık lisanslı bir .litertlm ya da Pulse llama.cpp'nin Gemma 4 desteği varsa GGUF olarak eklenecek.
- NPU için çipe özel .litertlm modelleri (Gallery'deki NPU sürümleri).
