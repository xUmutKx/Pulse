
## Textures

The wood, steel, plastic and leather textures used by the cassette, turntable and iPod looks come from ambientCG (https://ambientcg.com), released under CC0 1.0 (public domain). No attribution is required; it is given here anyway.

## GymMane (gym log in Health)

The exercise catalogue (names, muscles, equipment, steps), the ready-made programs and the food table of Pulse's gym log come from
[GymMane](https://github.com/InlitX/GymMane) by InlitX, code under GPL-3.0. The exercise pictures (first 130 of the catalogue, two frames each, numbers rounded to one
decimal) come through GymMane from [Workout Guide](https://github.com/bryllim/workout-guide) by Bryl Lim and
[Everkinetic](https://github.com/everkinetic/data), licensed under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/); the copy in
`app/src/main/assets/gym/art/` stays under that license. `tools/gym_import.py` makes the files in `app/src/main/assets/gym/`.

## Atelier ASCII (inspiration for the ASCII art tool)

The ASCII art tool of the Toolkit follows the modes and the dithering of [Atelier ASCII](https://github.com/) by its author (MIT licence): tones, characters, text, 1-bit and Braille, Floyd–Steinberg, Atkinson and Bayer dithering. The code in Pulse is written from scratch for Android.

## Halftone QR (method)

The halftone QR tool uses the "submodule" method described at kloet.net/usr/halftone (a QR module is cut into 3x3 blocks, the middle block keeps the module's colour and the other eight carry the picture). The code is written from scratch; the QR itself is made with ZXing (Apache 2.0).

## Keyboard neural language model (assets/kb/lm_tr.bin, lm_en.bin)

Pulse's own character-level GRU models (capitals and punctuation included), trained by the Pulse author for this app. Training text: Leipzig Corpora Collection
(Universität Leipzig), corpora `tur_wikipedia_2021_300K`, `tur_news_2020_300K`, `tur-tr_web_2015_300K`, `tur-tr_web_2019_300K`, `eng_wikipedia_2016_300K`,
`eng-simple_wikipedia_2021_300K`, `eng_news_2020_300K`, `eng_newscrawl-public_2018_300K`, `eng-com_web-public_2018_300K`, licensed CC BY 4.0 (https://wortschatz.uni-leipzig.de/en/download). D. Goldhahn, T. Eckart, U. Quasthoff: Building Large Monolingual
Dictionaries at the Leipzig Corpora Collection: From 100 to 200 Languages. LREC 2012. Everyday sentences from Tatoeba (tatoeba.org), CC BY 2.0 FR. Only the trained weights ship; no corpus text is included.

## Pulse AI (aistt/)

speech to text: whisper.cpp (MIT, ggml authors), fetched at build time. Local chat runs on LiteRT-LM (see below).

## Sonic look of the music player

The Sonic look (extras/music/cassette/SonicPlayer.kt) follows the design of [Sonic](https://github.com/Abhiroop1122/Sonic) by Abhiroop1122 (MIT licence): the deck in glowing lines, the LED windows, the crate of sleeves. The code is written for Pulse in 2D; no file of Sonic is copied (its font and 3D model are not used).

- **Boxshelf** (GPL-3.0, sassiestrhihno/boxshelf-source v1.82.0-beta.10): the shelf screen of Game Hub is Boxshelf's own web screen (the `renderer/` folder and its Android touch extras), run in a WebView from `app/src/main/assets/boxshelf/`. Changes made for Pulse are listed in `assets/boxshelf/NOTICE.txt` (a new `pulse-api.js`, a few lines in `index.html` and `app.js`; the PDF reader, Wii U manual page, image tools, phone companion page and 3D-model optimiser were left out). It carries three.js (MIT) and Fontsource fonts (SIL OFL 1.1).

## Unexpected Keyboard (layout data)

The symbols on the corners of the letter keys (Settings > Keyboard > Corner swipes, `extras/keyboard/KeyboardCorners.kt`) are taken from the QWERTY (US) layout of
[Unexpected Keyboard](https://github.com/Julow/Unexpected-Keyboard) by Julow (`srcs/layouts/latn_qwerty_us.xml`). Its layout definitions are released under
CC0 1.0 (public domain); the rest of that project is GPL-3.0 and none of its code is used.

## Photo search (assets/photoai)

The gallery search names what is in a picture on the phone itself. It uses [TensorFlow Lite](https://www.tensorflow.org/lite) (Apache 2.0) and the EfficientNet-Lite0 image classifier
(Apache 2.0, from the [MediaPipe models](https://ai.google.dev/edge/mediapipe/solutions/vision/image_classifier), int8, 1000 ImageNet classes), fetched by the app the first time it is needed (it is not inside the APK). The English names of the classes are the ImageNet class list
(ILSVRC 2012); the Turkish words in `labels.tsv` were written for Pulse. Faces are found with Android's own `android.media.FaceDetector`. Nothing is sent anywhere.

## YTXTube (extras/ytx)

The YouTube extra app is [YTXTube](https://github.com/Koustubh12345/YTXTube) 2.2.0 by Koustubh12345, GPL-3.0, changed for Pulse (Pulse's own looks, AMOLED by default,
a light glass stand-in instead of the Kyant backdrop shaders, songs saved to Music with their tags and cover, no self-updater). It uses
[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) (GPL-3.0), [SponsorBlock](https://sponsor.ajay.app) data (CC BY-NC-SA 4.0),
[OkHttp](https://square.github.io/okhttp/) and [Coil](https://coil-kt.github.io/coil/) (Apache 2.0).


## Lucid Alarm (extras/lucid, the Clock)

The Clock (alarms, ring screen, timers, stopwatch, world clock, its home-screen widgets, texts in seven languages and icons) is [Lucid Alarm](https://github.com/DarkAspect1/Lucid-Alarm)
by DarkAspect1, licensed under GPL-3.0 like Pulse, copied into `app/src/main/java/com/umutk/pulse/extras/lucid/` and into the resources that start with `lucid_`; based on version 1.5.1.
Changed for Pulse by UmutK in 2026: other package and resource names, JSON files instead of a database, Pulse's own window, looks, fonts and clock faces, Android 5 and up. The changes are listed in `tools/foss/lucid-alarm.json`.

## Free Exercise DB (exercise photos)

The two-photo exercise loops of the gym (Extra store pack "gym-anim") come from the Free Exercise DB, github.com/yuhonas/free-exercise-db, released into the public domain (Unlicense).

- **Unexpected Keyboard icon font** (`app/src/main/res/font/kb_special.ttf`, `special_font.ttf` of https://github.com/Julow/Unexpected-Keyboard): GPL-3.0; its glyphs come from IcoMoon-Free and Font Awesome Free (CC BY 4.0), Material Design Icons (Apache 2.0 / OFL) and Roboto/DejaVu (Apache 2.0 / free). Used for the function symbols on the corners of the keyboard's keys.
- **libadb-android** 3.1.1 (https://github.com/MuntashirAkon/libadb-android): GPL-3.0-or-later OR Apache-2.0. The watch manager's ADB client.

## Code editor (Files and Notes, extras/code)
- Sora Editor (https://github.com/Rosemoe/sora-editor), LGPL-2.1, with its TextMate language module (tm4e, joni, jcodings, snakeyaml-engine).
- The TextMate grammars and the two editor themes in `app/src/main/assets/textmate` are taken from Xed-Editor (https://github.com/Xed-Editor/Xed-Editor, GPL-3.0); the grammars come from VS Code and its extensions (MIT and similar licences, see each folder).

## Game Hub
- **KMP Odd Scroll, CD Rack** by mejdi14 (https://github.com/mejdi14/KMPOddScroll), GPL-3.0. The CD shelf look of Game Hub (`app/src/main/java/com/umutk/pulse/extras/gamehub/cdshelf`) is that composable, moved into Pulse (the Kotlin Multiplatform expect/actual of its shader made one Android file). Its shaders are after Ann Nguyen's WebGL jewel case, as its own notes say. Game pictures on the cases are the games' own covers; none of the demo's disc labels or manuals is included.

## Flow (YouTube Music radio)
The steps of the music radio in `extras/ytx/MusicRadio.kt` (the automix playlist `RDAMVM<id>`, then the playlist the answer names, then the song alone) follow what Flow's `Media3MusicService.startRadio` does. Flow: https://github.com/Flow-Tube/Flow, GPL-3.0, read on 26 November 2026. The code is written for Pulse; the idea and the order of the steps are Flow's.

## WM Keyboard
- Source: https://github.com/wasi-master/wmkeyboard (MIT License, Copyright (c) 2026 Wasi Master)
- Used for: ideas and logic of the keyboard's tools (link trackers, open an app, flashlight, web search, alarm), ported to Pulse's keyboard.

## Circle to Search (extras/cts)

Ported from [AKS-Labs/CircleToSearch](https://github.com/AKS-Labs/CircleToSearch), Copyright (C) 2025 AKS-Labs, GNU General Public License v3.0 or later.
The source files under `app/src/main/java/com/umutk/pulse/extras/cts/` keep their original headers; the offline translator module (OCR-translation, its native library) is not included.

## Supernova Launcher (supernova/)

The home screen of the launcher's Material and AMOLED looks is [tanujnotes/Supernova](https://github.com/tanujnotes/Supernova),
Copyright (C) Tanuj, GNU Affero General Public License v3.0 (`supernova/LICENSE`). Its code is kept as a separate module with its
package (`com.supernova.launcher`); the changes for Pulse are: no Application class of its own (`SupernovaApp` is a holder started on
first use), no HOME filter or drawer icon (Pulse's launcher holds the home role and hands the screen over), its own FileProvider class,
three resource names prefixed `sn_`, an AMOLED-black dark palette and dark theme by default, and a Settings row back to Pulse's looks.
Under GPL-3.0 section 13 the combined work is distributed with the module's AGPL-3.0 terms intact; its source is this repository.
The copy is Supernova 0.3.0 (`tools/foss/supernova.json` names the exact upstream commit; 0.3.5 was taken back out); upstream's
translations are left out, as Pulse ships English and Turkish. Its menu and settings glyphs are Fluent UI System Icons (MIT). Updates are merged with `tools/foss_sync.py` (see `docs/FOSS.md`).

## TextGrab (Circle to Search text selection)

The text selection of Pulse's Circle to Search (`extras/cts/ocr/LineIndex.kt`, `WordSelection.kt`, the clean-up in `utils/InstantOcr.kt`) follows
[TextGrab](https://github.com/AhmetCanArslan/TextGrab): its line index, the reading-order builder and noise rules of `OcrEngine`, and the
selection model of `SelectableOcrView`. Ported under the MIT licence:

```
MIT License

Copyright (c) 2026 Noah (notune)
Copyright (c) 2026 AhmetCanArslan

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## WaDeepDark and CorePatch (ideas behind BlackOut's WhatsApp and installer tweaks)

- **WaDeepDark** by Dhangofa (MIT, github.com/Dhangofa/WaDeepDark): the WhatsApp "deep dark" switch follows its colour choices (pure black pages, #151515 bars and incoming bubbles, darker outgoing bubbles, alpha kept). No file of it is copied; Pulse does it with its own colour rules.
- **CorePatch** by LSPosed / coderstory (GPL-2.0, github.com/LSPosed/CorePatch): the "Ignore signature mismatch" and "Allow downgrade" switches of BlackOut's module, and the installer's root route that keeps an app's data while it replaces a differently signed or older one. The code is written for Pulse.

## ArtCraft Android (the ArtCraft page) and CalibRaw

- **ArtCraft Android** by MostafaXS1 and contributors (MIT, github.com/MostafaXS1/artcraft-android): unofficial Android builds of the ArtCraft apps. Pulse lists and downloads the APKs of its newest release; no code of it is in Pulse. The app icons in `app/src/main/assets/artcraft/` come from that repository's `launcher/assets`; the ArtCraft names and icons belong to the ArtCraft Team.
- **CalibRaw** by Duecki1 (github.com/Duecki1/CalibRaw): Pulse opens RAW photos in it when it is installed, and links its newest release otherwise.

## Punk Store (the built-in store)

- **Punk Store** by xUmutKx (GPL-3.0, github.com/xUmutKx/PunkStore): the store for F-Droid repositories, Google Play and Steam. Its 1.01 source is in `app/src/main/java/com/umutk/pulse/extras/punk/`, copied by `tools/port_punkstore.py`; every file keeps its header. It uses **gplayapi** by Aurora OSS (Apache-2.0, gitlab.com/AuroraOSS/gplayapi), **protobuf-javalite** by Google (BSD-3-Clause) and **jsoup** by Jonathan Hedley (MIT). The Russo One font (`res/font/punk_russo_one.ttf`) is by Jovanny Lemonad (SIL Open Font License 1.1).

## sdocx (reading Samsung Notes files)

- **sdocx** by twangodev (GPL-3.0, crates.io/crates/sdocx): the layout of Samsung Notes' `.sdocx` files (the note header, the page and layer records, the stroke points and pressures, the text and the media list) follows this crate. Pulse reads the files with its own Kotlin code (`extras/notes/SamsungNotesImport.kt`); nothing of Samsung Notes itself is copied.

## Expressive Cutout (the island's look rules, gestures and root / Shizuku features)

- **Expressive Cutout** by Evan Koehler (GPL-3.0, github.com/EvanKoe/expressive-cutout): the island's Material look follows its design rules (a near-black body with a soft shadow, 17 dp pill and 30 dp card corners, tonal 44 dp buttons, Material You colours, Material 3 Expressive springs), and its ideas for gestures, the resting pill's widgets, per-app and per-event rules, the quick reply, the privacy dots and the status bar flags (through Shizuku or root). No file of it is copied; the island is drawn and run by Pulse's own code (extras/island).

## DejaVu Sans Mono (Terminal and neofetch font)

`app/src/main/res/font/term_mono.ttf` and `term_mono_bold.ttf` are DejaVu Sans Mono (Book and Bold), cut to Latin, punctuation, arrows and box drawing. DejaVu fonts are free
(Bitstream Vera Fonts licence and the DejaVu changes in the public domain, https://dejavu-fonts.github.io/License.html). Used so the Terminal and the neofetch cards are monospace
on every phone, also where the phone's own "monospace" is a proportional font.

## Captivehotspot (the sign-in page on the phone's own hotspot)

- **Captivehotspot** by Onlineraider (GPL-3.0, github.com/Onlineraider/Captivehotspot): the layout of the hotspot sign-in page follows it (own iptables chains that send guests' DNS and port 80 to a small local server and drop the rest until a guest is let in, the hotspot interface picked as a private one without a default route, names read from `dumpsys tethering` and the dnsmasq leases). No file of it is copied; `features/HotspotPortal.kt` is Pulse's own code. The makers of network cards come from the IEEE's public MA-L list, fetched once.

## Google AI Edge Gallery / LiteRT-LM
- Pulse AI's LiteRT-LM runner (`app/src/full/java/com/umutk/pulse/extras/ai/Lrt.kt`) follows Google AI Edge Gallery's `LlmChatModelHelper` and `ImageUtils.encodeTga`; the model list (Gemma 4 E2B/E4B, Gemma 3n, Gemma 3 1B) comes from its `model_allowlist`. https://github.com/google-ai-edge/gallery — Copyright 2025 Google LLC, Apache License 2.0.
- LiteRT-LM (`com.google.ai.edge.litertlm:litertlm-android`), Google, Apache License 2.0.

## Flat Remix icon theme (the Linux looks)

`app/src/main/assets/flatremix/*.png` are icons of [Flat Remix](https://github.com/daniruiz/flat-remix) (Flat-Remix-Blue-Dark) by Daniel Ruiz de Alegría,
GPL-3.0, turned from SVG into 144 px PNG and renamed. The Linux launcher looks (Kali, Debian, Ubuntu, Linux Mint) and their Dolphin-style file manager draw their
items, folders, places and menu groups with them.

## Termux terminal (the terminal's engine)
The terminal runs on Termux's own terminal emulator and view, taken from [termux-app](https://github.com/termux/termux-app) v0.118.3: the `terminal-emulator` and
`terminal-view` libraries (`app/src/main/java/com/termux/terminal`, `app/src/main/java/com/termux/view`, Apache-2.0) and the pseudo terminal in
`native/termux/termux.c` (Apache-2.0), built as `libtermux.so`. Pulse's changes: a colour scheme per terminal (`TerminalColors.setBase`), Pulse's own
resources and translated menu labels. `native/termux/pulsecmd.c` (the bridge to Pulse's own commands) is Pulse's. Termux's packages are
downloaded on demand by `pkg` / `apt` from Termux's repositories (each package under its own licence); none of them is inside the APK.

## PRoot and talloc (the Linux environment)
- PRoot: https://github.com/termux/proot (GPL-2.0-or-later); talloc: https://talloc.samba.org (LGPL-3.0-or-later)

The binaries of Termux's `proot` and `libtalloc` packages (built by https://github.com/termux/termux-packages, whose build scripts and patches are the
corresponding source) are put in the APK at build time as `libproot.so`, `libproot_loader.so` and `libtalloc.so`, unchanged apart from their
library names and run path (patchelf). The Linux environment's bootstrap (bash, coreutils, apt, dpkg …) is Termux's own bootstrap release, downloaded
on the phone when the user sets the environment up; it is not inside the APK.

The Linux programs (TigerVNC's Xvnc, Xfwm4, Xfce, Mousepad, GIMP, Firefox …) are Termux's packages, installed into that environment from Termux's
repositories when the user asks for them; none of them is inside the APK. Pulse shows their screen with a VNC client of its own (RFB 3.8, written for Pulse).

## Kali Linux artwork (kali-themes, kali-menu)

- Source: https://gitlab.com/kalilinux/packages/kali-themes and https://gitlab.com/kalilinux/packages/kali-menu
- Licence: GPL-3.0+ (Copyright Offensive Security / Kali; the Flat Remix panel icons inside kali-themes by Daniel Ruiz de Alegría, GPL-3.0)

`app/src/main/assets/kali/` holds pictures copied unchanged or turned from SVG into PNG: `xfwm4/` the Kali-Dark window buttons and its themerc,
`plymouth/` the Kali boot splash (logo, container, fade, outline, password field), `panel-menu.png` the Whisker menu button, `panel/` the panel's status
icons (Flat-Remix-Blue-Dark), `menu/` the category icons of Kali's menu. The Kali panel layout, Whisker menu favourites, terminal colours and boot animation
follow Kali's own config files in those packages. "Kali Linux" and the Kali dragon are trademarks of OffSec Services Limited; Pulse uses them only to
draw the Kali look and is not made or endorsed by OffSec.

`tools.txt` and `tools.webp` are the whole menu of the kali-menu package (its groups, tools, commands and pictures, GPL-3.0+), put into one list and one sheet.
The window buttons and corners of the Plasma look follow Kali's kwin-style-kali. When the user sets it up, Pulse downloads Kali's own root file system
(NetHunter "minimal") from kali.download to the phone and runs it with PRoot; it is not part of the APK.

## Poly Haven scans (street view)

`app/src/main/assets/map3d/scans.bin` and `scans.jpg` are scanned furniture, food and plants from [Poly Haven](https://polyhaven.com), CC0 1.0, reduced to few
triangles and baked into one picture.

## Kite Maps (place details from Google Maps' web pages)

- Source: https://github.com/MatteoFX1/kite-maps
- License: GPL-3.0
- Used in: `app/src/main/java/com/umutk/pulse/extras/maps/MapGoogleFree.kt` (the keyless search template, the answer's paths for photos, stars, hours and status, and the reviews request, ported to Pulse's own code)

## Files' Connect (files/remote)
- JSch, the maintained fork by Matthias Wiedemann (github.com/mwiede/jsch): SFTP and the SSH terminal. BSD-3-Clause.
- smbj and asn-one by Jeroen van Erp / Hierynomus (github.com/hierynomus/smbj): Windows shares (SMB 2/3). Apache-2.0. Its event bus, mbassador (github.com/bennidi/mbassador), MIT.
- thecloud (github.com/ra-rear/thecloud), Apache-2.0: the Google Photos source follows its Lumen web client (the photos.google.com session tokens and the batchexecute calls for the library, albums and album items), rewritten in Pulse; the Telegram channel as storage is the idea of its TeleDrive, done here with a bot (Bot API) instead of TDLib.

## Bevel95 (Windows 95 / XP pictures)
- Bevel95 by its authors (github.com/bevel95/bevel95), GPL-3.0: Windows XP's Luna caption bar and caption buttons (assets/bevel), and the extra pictures of the Windows 95 and XP icon packs (extras/packs/icons-win95.zip, icons-xp.zip, small.zip: My Computer, Recycle Bin, Explorer, Notepad, Paint, Minesweeper, Solitaire, the file types, drives and folders). Converted from its art/assets and art/src with scripts/bevelicons.py; only keys a pack did not have were added. Bevel95 is an art project not affiliated with Microsoft.

- **WaDeepDark** (MIT, Dhangofa, https://github.com/Dhangofa/WaDeepDark): BlackOut's "WhatsApp: deep dark" sorts the colours WhatsApp draws by their RGB range the way WaDeepDark does (extras/blackout/WaDeep.kt, written again in Kotlin for BlackOut's hooks; the three target colours are chosen by the user instead of being fixed).

## Buddy (ideas for Pulse AI)

Online providers with the person's own key, the agent that reads and uses the phone's screen, its questions before anything is sent, paid or deleted, and working on
a hidden display follow the ideas of [Buddy](https://github.com/ghorbelhamdi/buddy-android) (Apache-2.0). The way the hidden display is made follows
[scrcpy](https://github.com/Genymobile/scrcpy) (Apache-2.0). The code is Pulse's own.

## Fonts of the Game Hub web games

All under the SIL Open Font License 1.1; the licence text lies beside the files (`extras/src/arcade/<game>/fonts/`).

- Köz Tacı: Almendra and Alegreya.
- Kara Koç: Grenze and Alegreya.
- Sis Altı: Grenze and Grenze Gotisch.
- Kapanmamış Dosyalar (Cold Files): Courier Prime, Caveat and Alegreya.
- Tuz Bülteni (The Salt Bulletin): League Gothic and Alegreya.

## A Share of the Candle (Mum Payı): the 3D heads and hands

Shaped from the base mesh, targets and rig weights of [MPFB2 / MakeHuman](https://github.com/makehumancommunity/mpfb2), given to everyone under CC0 1.0 (`extras/src/arcade/mumpayi/CREDITS.txt`).
- **Outfit** (`app/src/main/res/font/outfit_medium.ttf`, `outfit_heavy.ttf`): by the Outfit Project Authors (SIL Open Font License 1.1), two weights cut from the variable font; used on Game Hub's console page.

- **Space station photograph** (`app/src/main/assets/space/station.webp`): cut out of NASA photo S130E012188 (public domain; NASA does not endorse Pulse).
- **Rivet** (`app/src/main/assets/rivet`): Pulse's own model, made with Blender by `scripts/rivet_model.py`.

## Fonts and games in the web games

- **Jost** by The Jost Project Authors (https://github.com/indestructible-type), SIL Open Font License 1.1: the lettering of All Hours (Gece Gündüz); the licence lies beside it (`extras/src/arcade/gecegunduz/FONT-LICENSE.txt`).
- **TheoTown plugins by Kingtut 101** (https://github.com/KINGTUT10101/TheoTownPlugins), GPL-3.0: eight things on the plugin shelf of Block & Parcel, as the author made them (`extras/src/arcade/parsel/plug/CREDITS.txt`). Pulse is not connected with TheoTown or its makers.
- **osifont** (https://github.com/hikikomori82/osifont), GPL-3.0 with font exception: the lettering of Block & Parcel, a subset (`extras/src/arcade/parsel/FONT-LICENSE.txt`).
- **National Park** by The National Park Project Authors (https://github.com/benhoepner/National-Park), SIL Open Font License 1.1: the lettering of Patika; the licence lies beside it (`extras/src/arcade/patika/FONT-LICENSE.txt`).
- **Dustwake** and **Cota Cero** by ammosu (https://github.com/ammosu/dustwake, https://github.com/ammosu/cota-cero), MIT; the licences lie in `extras/src/arcade/dustwake/` and `extras/src/arcade/cotacero/`. three.js inside them: MIT. Cota Cero's streets and houses: © OpenStreetMap contributors (https://www.openstreetmap.org/copyright), ODbL; its heights: Mapzen/AWS Terrain Tiles. Changed for Pulse: Turkish in the place of Chinese, one language choice with our other games.
- **Ridge Run** by Tito Mitto (https://github.com/titomitto/ridge-run), MIT; the rider is based on "Man" by thejagstudio, CC BY 4.0, the textures are from Poly Haven, CC0 (`extras/src/arcade/ridgerun/CREDITS.txt`). Changed for Pulse: Turkish, km/h.
- **NightRush** by Stranger6699 (https://github.com/Stranger6699/NightRush), MIT; what it is built from (three.js, Vue and others) is in `extras/src/arcade/nightrush/NOTICES.txt`. Textures: Poly Haven, CC0, and the author's own pictures. Fonts: Exo 2, Barlow Condensed, JetBrains Mono, SIL Open Font License 1.1. Changed for Pulse: Turkish in the place of Chinese, one language choice with our other games, no rooms over the net.
- **three.js** 0.170.0 (https://threejs.org, MIT) and **cannon-es** 0.20.0 (https://github.com/pmndrs/cannon-es, MIT): bundled unchanged in `extras/src/arcade/pijama/lib.js` for the web game Nobody's Pyjamas; both licence texts stand at the head of that file.
