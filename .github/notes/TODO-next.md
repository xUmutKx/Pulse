# Next (asked, not done yet)

- Windows 11 wallpapers: the landscape (tablet) wallpapers in the app are the low versions; add a downloadable wallpaper pack (windows11wallpapers-master.zip, 23 MB) and use it.
- (done, untested) Keyboard: hold Shift with one finger and tap a key with another to type its extra character, switch in keyboard settings, on by default. Still open: quick text like "selam" on Caps + C; a keyboard-side Notes page opened from the keyboard (not a normal note screen); an icon editor for the three-dot menu icons.
- YTX: on a tablet the video grid fills the whole screen (a phone shows 2 columns / 3 rows; landscape 4) (grid done: 2 upright / 4 lying down); remove the old YTX logo and use a Pulse-colour logo for Android (AMOLED by default, Material glass when chosen); the glass icon colours lost their see-through layer, bring back transparency and shadow.
- Game Hub CD shelf: hidden games are not shown; "Loading covers" stays; the search icon (bottom right) should open the normal library with a text cursor; the play-time text on top belongs to the CD view; the in-game screen-cover entry becomes a direct shortcut to the real Screen cover (not a separate cover).
- (done, untested) Toolkit page: QR reader and Floating keyboard have proper Fluent colour icons.
- Camera permission of the QR reader (done: opens the app page after a refusal) - check on the phone.
- Pulse AI: the folder picker is now Pulse's own; the model still does not run - needs a crash report.
- Settings > Look: the background (grey / black) turns grey by itself in the background and does not come back; check the background option logic (screenshot Settings page, 17:12).
- Launcher: app icons of Pulse's own apps are grey tiles in the AMOLED look; make them black by default.
- Launcher: right-click desktop menu (Settings, Display settings, Personalize, Gadgets, New) for XP and Windows 95 too. (done: the menu used the window text colour, unreadable on the XP/95 menu)
- Unclear request: 'pecteleden maydoroğ app çekmece açma falan taze ayarlar' - ask what was meant (app drawer opening settings?).

## Batch of 7 Dec (big list; work top to bottom, tick with (done) when pushed)

### Circle to Search
- (done) Text selection opens Google directly every time (not DuckDuckGo); other sources' mini strip off by default; the sheet top is black from the first frame (no white flash).
- (done) Hide Google's own header bar in the results (more room).
- (done) Handwriting: ONNX runtime native library downloadable too (APK must not grow).
- (done) File names like "Screenshot-player.png", "pulse-full.zip" are taken as links: ignore file extensions.
- (done) Volume-down presses sometimes open CTS: never; only the bottom-edge hold opens it.
- Picking picture + text by mistake opens two CTS sheets (picture one white): one sheet, AMOLED.
- Sometimes one text tap does nothing; search must open AMOLED.
- (done: live overlay) Translate: small bar at the bottom "Detect language -> English" (tap to choose Turkish etc.); translation drawn over the text in place (like Lens), no popup.
- Own results view (AMOLED) (done for text and picture: AI tab with Lens matches; question line, Google AI box in the question's language, images 1.5 rows expandable, Pulse-drawn web results; first layout of the merged tab, opens first): Google AI answer on top, image results below (expandable), the rest of Google results below; prompt line on top (ask about the picture / drawn region); answer language = query language; merged-results icon Fluent; source picker one collapsed row.
- Simple (reader) version of each website by default.
- Photo upload: pinch zoom; skew (document) correction when text found.
- Stale old CTS shows after being killed; force-stop of Pulse leaves CTS dead until reopen; the Windows-key/"put the phone back" toggle needed - fix.
- (done: thin drawn dots; objects fade in with the soft highlight) 3-dot top right thinner; underline flashes before highlight.
- Screenshot toolbar: Samsung-like, bar animation, Print button.
- Pulse setting: allow screenshots (drop FLAG_SECURE) for other apps (root/LSPosed?) - investigate.
- (done: Lens in viewer menu) Gallery tool: search the picture with Lens/CTS.

### Keyboard (top priority: "unusable now")
- (done: safeFix gate, no glue, splits 4+4, 1-3 letters untouched, back fixes 1-letter dictionary only, neural off, 70%) Revert correction behaviour to the version of 2 releases ago; never merge words (never delete a space) - remove auto-merge; auto-split only when both parts >= 4 letters.
- (done) Never correct 1-3 letter words; correction starts at 4 letters; previous 2-3 words corrected only if >=90% sure and in the dictionary; next word normal (~70%).
- (done) Words not in the dictionary (roots) are not corrected; local-AI correction off, manual review only.
- (done: keys type into the quick note) Keyboard Notes broken (keyboard does not open there).
- (done) Clipboard: the same text copied again overwrites the old entry (setting, on); long-press the icon for history.
- (done) Extra key rows / toolbar lists: drag to reorder (no up/down arrows), drag handle icon.
- (done) Performance setting moves from keyboard settings to Pulse settings.

### Music player
- (done) Remove "Your recap" from the top (keep in settings).
- Spotify view: no flash of the old view; songs load once and refresh in the background; background default AMOLED/blended; the "my YouTube playlists" row that does not move goes to the bottom; daily mixes longer than 7-8 songs; local songs matched to YT first; canvas off per song remembered.
- (done) Shuffle: tapping a song in a list plays that list, then shuffle-all continues.
- Covers: +50 kinds; Starry Night parody very rare (3-4 in 3000); famous paintings / landscapes parodies; mystic lights, 3D elements; a bit darker; same-album songs similar; regenerate after the new version; "London" text cover should blend.
- (done: word-by-word player line; player switch exists in Live lyrics) Lyrics: word-by-word lyrics on the player top lyrics; player lyrics can be turned off; lock-screen lyrics box must show while locked, faster.
- (done) YT progress: Nyan cat centred on the bar, 2% smaller.
- (done) Play by language (song language filter).
- Wrong album tags (folder name): look up online (YouTube/Musixmatch); per-song cover art.
- 3-dot Artist/Album/Genre: open the full artist/album page (shuffle, play), not a small popup. (done)
- (done: text colour forced readable) Search with text typed: keyboard opens but the text is not shown - fix.
- Blended view popups: frame + readable text.
- Live music notification broken / late; show in Pulse itself; keep it on top. Poweramp widget wider (left/right).

### Launcher (Supernova)
- Drawer: folders and apps same size/row, DPI setting for both; landscape mode (tiny now); top scroll.
- Drawer drag: rewrite with the home screen's drag code; long-press drag only from the icon; no drag while the 3-dot menu is open; drag to top/bottom 15% adds to home, cancel zone.
- (done) Drawer search at bottom: typing must not move apps/folders.
- (done: empty name kept) Drawer folder names: toggle; empty folder name on home stays empty; menu closes after Hide.
- (done) Shortcut in drawer: Remove removes the shortcut only; Hide works.
- (done) Hidden games not in drawer; add-to-folder menu shows only same-level folders.
- Multi-select + batch uninstall in the right-click menu (no per-app confirmation).
- (done) Long-press app -> info -> back opens the app (bug).
- (done: preview rows) Folder preview: <=4 2x2, 5 3+2, 6 3+3, more 3x3; bigger icons inside folders.
- Home screen video scroll lag: rewrite.
- Edit-icon HD picture too small. (done: 256 px, WebP before shrinking)
- Windows wallpaper: going back to Supernova loses it; Pulse wallpaper updates directly.
- (done) Windows launcher recycle bin items transparent background.
- (done) Weather notification: "Republic of Türkiye" -> "TR".

### Messages
- (done) Time under groups: messages within 15 min share one time at the bottom; swipe left reveals each time.
- (done: one menu) One 3-dot menu (merge the two, Block inside); AMOLED background.
- (done) Business/short numbers separated from people; top 3 most-contacted people pinned (switch).
- New contact from Messages opens keyboard (done); bubbles (AI + SMS) not working; bubble on the mascot.
- WhatsApp blackout like Dhangofa/WaDeepDark.

### Contacts
- (done: letter tiles black) Name chips AMOLED black; photo crop inner circle / outer square + background option.
- (jitter done) Suffix not shown in edit; list jitters sideways when scrolling.
- WhatsApp photo sync like com.lb.contacts_sync (number match); photo sync broken; fast loading.
- Google Drive backup: Pulse backup + contacts backup.
- (done) Save location: all Google accounts listed, choose default; "?" random saves fixed.
- (done: select all, delete, letter bubble, search above +) Select all, delete, export, duplicates merge; call history in contact (done); tap = mini row (call, message, ...) (done); fast-scroll letter bubble; top 3x3 favourites; search button above +; simple app name; vnd.sec.contact.phone intent.

### Gallery
- (done: top/bottom, detail) Tilt-shift: separate top and bottom, applies once, detailed contrast; thinner slider.
- Samsung Gallery-like: private album, random sort, AI enhance in info, Google Photos (cloud) view, Lens search.
- Object cut-out with downloadable model; landscape editor; take ideas/code from PhotoCraft / VideoCraft without growing the app.

### Files
- (done: recycle bin + confirm switch existed; hide without renaming + system-wide switch added) Built-in recycle bin; disable delete confirmation; hide files without renaming (app-only) + optional system-wide; single-pane mode (open).
- (already off by default) Recents: reopen at the start, off by default; Pulse as download manager in Bare browser; downloads start in the background at once.

### Game Hub / App manager / Debloat / Installer
- Game settings: custom resolution/DPI presets for performance.
- (momentum done) CD shelf: search title lower; drag momentum; hidden-app icons.
- (done) App manager: sizes not shown, refresh after uninstall, hidden app icons.
- (done: sort + hidden sizes) Debloat: sort/filter asc/desc like Files; hidden apps' sizes; remove the screenshot in the info; Samsung Contacts warning mention Pulse Contacts.
- (done) Installer: our own uninstall dialog ("Uninstaller", red), AMOLED default, white install text, uninstaller options.

### YTX
- (done: PiP, SponsorBlock, highlight in settings menu) Landscape fullscreen: swipe-up suggestions + channel name, subscribers, Subscribe; portrait subtitles at video bottom; PiP & quality into 3-dot; SponsorBlock + highlight in 3-dot; fullscreen swipe-up jump bug.
- Subtitle module downloadable.

### System / other
- Battery: Pulse uses more than Chrome; stop at night when unused (10 h), back in the morning. (done: night sleep 00-07, back in the morning)
- Super Windows theme: accent colour lost on cache clear.
- (done) Toolkit: Screen Test suite (dead pixel, touch, multi-touch, colour, uniformity, contrast, grid, response time, brightness, burn-in) under one menu.
- Dynamic island: use ideas from sameerasw/essentials. (done: peek line, sideways slide, clock/battery ring beside the camera, soft cover backdrop, away in landscape)
- Extra apps standalone (45 MB): Material only, no Windows looks; app shows 4-5 times in recents (black).
- Setup: extra apps step to choose what goes to home + per-app settings.
- (done) Calculator landscape: scientific keys without filling the whole screen.
- (done) Emoji presets: fewer weather, more variety; random.
- Unclear: "bispksee modülü" (file/photo picker replacement with Pulse?), "Android 2 support / watch rewrite".

## Batch of 7 Dec (afternoon)

### System / Pulse settings
- Port Samsung Good Lock-style features (only those that work without Pixel/Samsung internals): status-bar icon tuning, Samsung "battery icon only" toggle back, update rows moved under quick panel.
- Screen cover: usable instead of AOD; hold on screen -> draw a rectangle -> that area opens (see-through); double-tap inside closes the hole, double-tap outside closes the cover. (done)
- Neofetch Android ASCII: lines wrap/shift on the screen -> fix line width. (done)
- Display size (DPI) and animation scale settings; developer options in a simple, reversible way.
- SetEdit-like editor inside Pulse (not launcher): normalised names, search, description per key; refresh our GUI.
- iOS-like modes: choosing a mode changes theme, wallpaper, icons, widgets, widget photos (also from quick panel); per-mode widget picture picking; palette helper; more modes, lots of previews.
- Nothing-like (ndot) icons by default in the icon pack; icon size; simple app-icon generator.
- Notification LED.
- Wear OS integrations.
- Smart pixels.
- Advanced adjustment page in mode (wallpaper/photo editing from artcrsft repos).
- Battery/bug report screen: explain items, fix battery drain; services (CTS voice, CTS a11y, Supernova a11y, music, keyboard, Game menu) stay running 5 h -> stop when idle, restart on open.
- Crash: NameNotFoundException com.amaze.filemanager in features.E.g (getPackageInfo) -> catch. (done)
- App manager: hidden (Game Hub) app sizes show 0.0 MB -> read size like Files does. (done)

### CTS
- Landscape (while gaming): hold the bottom of the screen opens it; sheet only on the bottom-right side, full height; game blur off; floating keyboard in landscape by default (setting, off). (done)
- With normal keyboard open the search bar must stay visible.
- Search-with icons bigger; default black/white drawn icons (no letters).
- Remove Fluent icons from CTS: Material icons by default. (done)
- Image search: AI answer, then text results, images lower.
- Own AI box: no Google page at all ("Webpage not available" / Google AI Mode page shown) -> fully our own, scrollable; hide master prompt text ("Explain briefly"); remove "Ask anything" bar; optional device/app info prompt (off by default).
- Translate: all languages at once by default; bottom bar 10% higher; translate each detected block, skip frame artefacts.
- No internet: own view (pull bar + search bar), no "Webpage not available"; save it.
- Bookmark/notes saver shared by Pulse notes, keyboard, CTS and local AI. (done)
- Local AI: smaller but better models (uncensored and general). (done)

### Keyboard
- Clipboard: copying the same text again must update the one item (screenshot shows 3 copies). (done)
- White (light) theme for SwiftKey, Samsung, Google, Material looks. (done)
- Emoji page: space types the invisible char "ㅤ". (done)
- Learn/block popup on long-press of a suggestion: smaller touch area, block on the right, learn on the left. (done)
- Material look rework (key rules, AMOLED touch) for the separate apps. (done for the keyboard)

### Code editor / Game Hub
- Local AI in code editor: master prompt for code, long output, suggestions; sees my code; suggestion popup like VS Code while typing; dual pane in landscape; preview pane on the right as a slide-out popup.
- Choosing a language fixes the file extension; home shows "Code editor" banner (one wide row) for projects; long-press delete works.
- Game Hub in-game menu: one page; brightness/volume sliders like the Files size slider, container behind; hiding games works even with Game Hub notifications off.
- Game Hub original bookshelf view back from old versions (when WGPU is off).
- Windows 11 look: theme background translucent.

### Launcher (Supernova)
- Drawer folder vs app grid size mismatch (screenshot: folder rows misaligned). (done)
- Drawer drag: replace with home-screen drag code; up/down swipe gesture actions in drawer too.
- Long-press extra actions off by default; enable per app in edit; same in Windows looks' right-click menu; custom intent/action per app; also via gestures.
- Gesture picker: 8-direction preview, pick direction by drawing.

### Files / Music / Apps
- Files recents scrolls by itself: start at the beginning, only scroll when the user scrolls, reset on close. (done)
- Music: Apple Music animated artwork + Spotify Canvas (sp_dc login with cookie, WebView login), YT Music too; on by default when available; settings text as given.
- Separate apps became LSPosed modules -> fix (only needed metadata); each app's logo on the release page; release page cleanup (separate apps + notes only). (done)
- Separate apps keep only Material look, drop other look assets (13 MB) and state it.

## Next version: One UI X–style system switches (asked 7 Dec evening)
- Allow screenshots everywhere (drop FLAG_SECURE in other apps; needs LSPosed / root hook).
- Turn off screen rotation per app / keep a fixed angle (done for the quick tile: the angle is held).
- Hide chosen notification icons from the status bar (per app), hide the battery icon only (Samsung option back).
- Status bar: clock position and seconds, network speed, hide carrier/VoLTE/NFC/alarm icons.
- Volume panel: steps, per-app volume; disable the "high volume" warning.
- Power menu extras (restart to recovery/bootloader), screen-off / screen-on animation choice.
- Lock screen: hide shortcuts, double-tap to sleep, custom clock.
- Navigation: gesture hint height/hide, back gesture sensitivity, three-finger screenshot.
- Recents: memory bar, clear-all position.
- Notifications: max count per app, keep certain apps silent.
