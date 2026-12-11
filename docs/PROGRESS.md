# PROGRESS — TASKS.md (2026-12-10)

Source list: docs/TASKS.md (the owner's original requests, verbatim). Another agent continues from the first TODO row below, in order: A tasks, then V (VoxelCraft, assets/mega/mega.html), then D (Drift 3D). Mark each row DONE/PARTIAL/BLOCKED with how it was checked.


Order: app fixes (A) → VoxelCraft (V) → CyberDrift/Drift 3D (D).
Status: TODO · WIP · DONE (verified how) · BLOCKED (why) · UNVERIFIED (needs device)

## A — App tasks
| # | Task | Status |
|---|------|--------|
| A1 | Toolkit: Quick Settings tiles for the new toolkit items; weather "waiting for location": when location turns on wait 5 s, then use the chosen location if any, else keep waiting | DONE (code; compile via CI) |
| A2 | Files landscape (phone): cramped, only the 3-dot row at top, stray item at top-left; no previews in landscape | DONE (code: phones keep the list with previews in landscape; columns only on tablets unless "Column view everywhere") — stray top-left item not identified without a screenshot |
| A3 | Floating keyboard: keys must reach the app behind (WASD in PC games etc.) | DONE (code: no field focused → key presses via Shizuku/root persistent shell; setting "Keys to the app in front"). UNVERIFIED on device; without Shizuku/root Android does not allow it; held keys send one press |
| A4 | Search from the quick panel: open floating search, results shown then fade; quick-panel search finds nothing now; add toolkit items (satellites, measurements, altitude…) to search; world map zoomable | DONE (code: Song search tile listens in a floating pill + notification without opening Pulse; GNSS tile shows satellites seen/used, Sun path tile sunrise–sunset and sun height; Earth globe pinch/double-tap zoom). UNVERIFIED on device |
| A5 | CTS: long-press opened text auto-translates languages other than EN/TR live, text stays selectable/searchable; local language packs (download) + online option, in settings | DONE (code: text in other languages than EN/TR is translated as soon as CTS opens, painted over in place and read again so the translated words are picked/copied/searched; pill to see the original; settings: auto on/off, Online or On the phone with downloadable ML Kit language packs (fossFull + play builds; others online)). UNVERIFIED |
| A6 | CTS: double-tap-and-drag scrolls (also in translation) | DONE (code: double tap + drag up/down closes CTS, scrolls the app behind via the accessibility service and opens CTS again on the new view (translated again)). UNVERIFIED |
| A7 | CTS: uploaded photo zoomable (pinch, double tap), OCR kept | DONE (code: opened photo pinch-zoom/pan and double-tap zoom; picture, circling and word layer share the zoom so OCR picking keeps working). UNVERIFIED |
| A8 | CTS: AI system prompt for good formatting (bold headings, quizzes…) rendered by our view | DONE (code: headings/bold kept from Google's page as ##/**, drawn as sized headings and bold; format note sent with every question; own-AI prompt asks the same). UNVERIFIED on device |
| A9 | Files: lone 3rd-row icon moves to row 1; held icon shows its name in orange; folder Copy held opens choices in the same menu; copy tree with real paths | DONE (code) |
| A10 | Tablet landscape keyboard: notes panel (instead of calculator) opened directly, S Pen drawing, scrolling; side numpad; top gaps fixed; side items switchable in settings with preview; toolkit items (dice, compass…) in keyboard 3-dot menu | DONE (code: wide keyboard side tool 'Notes and drawing' (default left): keys type into the note, pen/S Pen drawing with pressure, eraser, scroll with pen off, insert into field, save to Notes; 'Toolkit' side tool (dice, coin, counter, 8-ball); Toolkit in the ⋮ menu; settings list with a layout preview). Top gaps not identified without a screenshot. UNVERIFIED |
| A11 | Launcher: swipe settings in the drawer pencil menu; long-press menu too long → move to settings; long-press on a setting shows what it is | DONE (code: drawer app swipes moved from the long-press menu into the pencil (Edit) sheet; a long press on any Supernova setting explains it). UNVERIFIED |
| A12 | Supernova: default icon shape = Samsung's rounder squircle | DONE (code; new One UI superellipse shape, default for new setups) |
| A13 | Files: deleting many files is slow → batch delete | DONE (code; deletes run 6 side by side, bin records written once) |
| A14 | YTX, CTS, Good Lock-style device manager, browser: round icons with 2–3 colours | DONE (code: round 2–3 colour icons for YTX, Circle to Search, Browser (launcher entries) and Good Lock/device manager + the in-app colour pictures of YTX/CTS/Good Lock). UNVERIFIED look |
| A15 | YTX: partial download (rest of the video, or a custom range) | DONE (code, UNVERIFIED): download sheet Whole / From current position / Range (RangeSlider); file cut after download with MediaExtractor+MediaMuxer (key-frame start), clip saved in prefs |
| A16 | YTX: lyrics of YT songs are kept after closing → delete them | DONE (code: stream lyrics stay in memory only; the old unlinked saved copies are cleared once) |
| A17 | Music: "Audio" album shown → no "Audio" default; YT-watched songs in recap | DONE (code; folder-name albums like "Audio" dropped; YT plays already counted in recap since 2.2) |
| A18 | Files column view: top back button, long-press select, 3-dot menu; column view restorable everywhere; setting | DONE (code: back + ⋮ in column bar, long-press selects, Columns in menu on every screen, setting "Column view everywhere") |
| A19 | Launcher blur in Pulse apps (dark frosted); frosted-glass toggle in Functions works; Win11 theme settings: frosted/mica/acrylic, wallpaper-aware | PARTIAL (code, UNVERIFIED): new dark 'Frosted' Win11 material (blurred wallpaper under a smoked veil); Themes > Windows 11 gets Frosted glass, Follow the wallpaper, blur and see-through; the Functions switch now also turns the frosted backdrop on. Launcher-side blur unchanged |
| A20 | Win11 launcher desktop/Files: Fluent line icons default (setting), task manager unchanged | DONE (code, UNVERIFIED): launcher setting 'Desktop and Explorer icons' (Fluent colour default / Line), applied to desktop icons and Win11 Explorer through LocalIconStyleOverride; Task Manager untouched |
| A21 | Launcher (Windows): settings/context windows open windowed + translucent; "Remove from home" → delete; no bin at the bottom on long-press | DONE (code, UNVERIFIED): every launcher settings entry (desktop menu Settings/Display/Taskbar, top chip, app menu) opens as a desktop window in the Windows looks via openLauncherSettings; 'Remove from home' reads 'Delete' on Windows desktops; the bin that popped up at the bottom while holding an icon is gone |
| A22 | Right-click windows translucent (not black), even maximised; − □ × at top-right everywhere | PARTIAL (code, UNVERIFIED): settings from the right-click menu now open in desktop windows, which already have − □ × and the Win11 dark glass body (also maximised). Other looks keep their opaque body |
| A23 | Pulse file picker for every picker intent (browser too) | DONE (code, UNVERIFIED): Pulse browser page upload buttons open Pulse Files (accept types, multiple); Files picker also answers GET_CONTENT with no type. Android sends OPEN_DOCUMENT only to its own picker, so apps using that still get the system one |
| A24 | Launcher right-click: no icon shrink; Properties last; shortcut files: icon row cut/copy/paste/rename at top; Properties can change the icon | DONE (code, UNVERIFIED): desktop icons shrink only once they move (not on the long press); Properties is last in both menus; file shortcuts get a cut/copy/paste/rename icon row on top (DeskClip); Change icon in the shortcut menu and by tapping the picture in Properties |
| A25 | "Htz" video playback too heavy → lighter playback path | DONE (code, UNVERIFIED): YTX setting 'Light playback' (Player & downloads): plays H.264 only, up to 1080p30, no HDR; falls back when a video has no H.264. Whether it is lighter on the device is not measured |
| A26 | Keyboard landscape: camera-cutout side black and both sides equal | DONE (code; side strips painted black, equal both sides) |
| A27 | Keyboard suggestions landscape: by width (tablet 8, phone ≥4); side panels have a hide/show button | DONE (code; bar shows extra words by width, side tools fold to a chevron edge) |
| A28 | Music player YouTube: top text "YouTube Music"; theme/top buttons don't open their pages | DONE (code; title "YouTube Music", top tiles open their own page with Back) |
| A29 | Bug reporter build opens Files: bottom-right + blocks; 3-dot icon at top-right; AMOLED black | TODO |
| A30 | Tablet portrait keyboard: just the keyboard; landscape side panels slide; numpad arrow row; portrait qwerty fixed; number keys; "floating keyboard" in 3-dot | PARTIAL (code: side tools only in landscape, foldable; Floating keyboard in ⋮ menu. Portrait qwerty and numpad arrow row need the device to see) |
| A31 | Toolkit: hide/show hidden items; fewer items by merging (System overview: CPU, battery…); QS tiles separate | DONE (code, UNVERIFIED): long-press a Toolkit tile → Hide/Show; an eye button shows the hidden ones (dimmed); Battery+Memory+Temperature merged into System overview, the chance games into Chance games (old tiles still open from search and the Quick Settings tiles) |
| A32 | CTS: selecting text shows copy directly (also on photos) | DONE (code: the copy bar was held back while a photo's search ran; it now shows for every pick). UNVERIFIED |
| A33 | CTS: phone numbers no special popup; selection menu instead | DONE (code: no phone chips by default; Call item in the text bar when a number is picked). UNVERIFIED |
| A34 | Captive-portal Wi-Fi auto login (KYK), in Network tab, saved credentials, logout-then-login | DONE (code, UNVERIFIED): Network page card 'Wi-Fi sign-in (KYK…)': saved ID/password, portal address (auto-found by the 204 probe), optional log-out address called first; an unseen WebView on the Wi-Fi fills and sends the form, then checks the internet. Pulse also answers Android's 'Sign in to network' (CAPTIVE_PORTAL) and signs in by itself. Not tried on a real KYK portal |
| A35 | Music: fade in/out transition animation with colours shifting | DONE (code, UNVERIFIED): play fades the volume in (320 ms) and pause fades it out (260 ms) then pauses, switch in Player settings > Sound (on by default); the crossfade between songs and the 700 ms colour shift of the player were already there |
| A36 | Food menu: image search only food/drink; university logo in the notification | DONE (code, UNVERIFIED): dish pictures searched as a plate/glass with logos and drawings excluded and non-food results (logo, icon, vector, clipart, cartoon…) skipped; the school's own logo (touch icon/favicon of the menu site) is kept and shown as the notification's large icon |
| A37 | Music player and browser use Thorium WebView when installed | DONE with a limit (code, UNVERIFIED): Android gives every app the phone's one WebView, so a 'Web engine' row (browser menu, music Library settings) makes an installed Thorium WebView the phone's WebView with Shizuku/root (cmd webviewupdate), else opens Developer options to pick it |
| A38 | App drawer: no + button; drag to home/folder works without searching; home long-press remove → uninstall prompt | PARTIAL (code, UNVERIFIED): Supernova drawer menu has no '+ Add to home' row any more; on the home screen holding Remove on an app opens the uninstall prompt (a tap only removes the icon). The drag from the plain drawer list already arms the same drag as search in code; why it fails on the device could not be seen without it |
| A39 | "Pulse displaying over other apps" + rotation lock bug; normal rotation; long-press = auto | DONE (code; fixed angle is a plain system lock, no overlay; holding the tile = auto) |
| A40 | Keyboard: "28 °" → "28°" (no space before °) | DONE (code) |
| A41 | Settings: screen rotation not forced | DONE (code; same fix: Pulse no longer forces the angle on apps) |
| A42 | Files: storage size computed in the background when closed | DONE (code; folder sizes measured in the background at Pulse start and kept on disk; Files reads them on open) |
| A43 | Office: the whole collapsed row opens it, not only the arrow | DONE (code; the whole top strip and a pull-down bring the hidden bar back) |
| A44 | Supernova: hidden apps also hidden from search | DONE (code; holding Hide also hides the app from search) |
| A45 | Messages: Redmi "B001" reply "sending unavailable"; long-press = text selection; small copy-all button at a message's bottom-right | DONE (code, UNVERIFIED): a sender with letters (B001, banks) shows 'Sending unavailable' instead of the reply bar; a long press on a message makes its text selectable; a small copy button (and the code, when there is one) sits at each message's bottom right |
| A46 | CTS photo: no suggestions under AI answer; OCR whole photo or vision model; Gemini login; ChatGPT/DeepSeek export popup; sign-in in settings | DONE (code: photo answer uses all OCR text, no 'looks like' titles or follow-ups under it; Send to ChatGPT/DeepSeek/Gemini in the answer-source menu (app or web, picture shared); sign-in rows in CTS settings). UNVERIFIED |
| A47 | CTS: no big shrink animation at open; selection doesn't vanish | DONE (code: opened photo gives way to the sheet only down to 58% of the screen instead of 22%, so words stay readable/selected). UNVERIFIED |
| A48 | Food menu weekly: collapsed by default, only today's row | DONE (code; calendar folds to the current week, chevron opens the month) |
| A49 | Files (user request): animations; nav-bar customisation (add/remove, e.g. Browse, Bin, More); Recycle Bin black screen; home black tint in One UI/AMOLED/Material You; browser 3-dot show/hide hidden files; theme picker colours | DONE (code, UNVERIFIED; see TODO_PROGRESS.md section 1) |
| A50 | CTS image from another app: no Android copy menu; bottom menu; wait 3 s while uploading | DONE (code: a shared photo stays whole for 3 s before its search opens, not at all once words are picked; copy bar shows on photo text). UNVERIFIED |
| A51 | Blackout settings opens Pulse home instead of Blackout | DONE (code; MODULE_SETTINGS entry opens BlackOut) |
| A53 | Keyboard: per-key touch area narrowing (edge share goes to the neighbour), default 30% for ğ (to p / ü), adjustable per key in settings | DONE (code: Settings > Key touch areas, ğ 30% default; edge touches type the neighbour) |
| A55 | Keyboard key touch areas: preview in the settings | DONE (code; key between its neighbours, borrowed edges coloured) |
| A54 | Supernova (Android launcher): long-press menu items reorderable/toggled in settings | DONE (code; long-press menu rows follow a saved order, editable under Popup menu items > Order) |
| A52 | CTS AI answers sometimes nonsense → fix settings/prompt | DONE (code: firmer prompts, trailing 'visual matches / people also ask / related' cut, instruction echo lines dropped). UNVERIFIED |

## V — VoxelCraft
| # | Task | Status |
|---|------|--------|
| V1 | Village: closer buildings, main street + side streets at 90°, no grass pads in deserts (sand), car textures | TODO |
| V2 | Biomes ≥ 50 chunks; no glacier beside desert | TODO |
| V3 | Lamp post block (black) instead of white wool | TODO |
| V4 | Cactus: old darker texture, no gap between blocks (UV inset) | TODO |
| V5 | Roadmap Part 1 (repairs 1–10) | TODO |
| V6 | Roadmap Parts 2–5 (items 01–91) | TODO |

## D — CyberDrift (Drift 3D)
| # | Task | Status |
|---|------|--------|
| D1 | Endless city generated while driving, random blocks (old buildings, parks, drift zones) | TODO |
| D2 | Better graphics: textured trees, buildings | TODO |
| D3 | Enterable races: go to a spot, stop, countdown, race with rivals; many races | TODO |
| D4 | No hub top-left buttons; MW-style HUD and pause menu | TODO |

## Build
| Build | Status |
|---|---|
| 2.4.3 release (run 48326181701) | DONE success |
| check build 48635843289 | cancelled on request |
