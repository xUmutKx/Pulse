# Bike + car racing games: where they stand, what is left (2027-01-01 04:31; notes, check before relying on them)
ON MAIN AND ON THE SITE, nothing half done, nothing uncommitted:
- patika (our own, extras/src/arcade/patika): complete. 7 mountains x 8 = 56 trails, 5 bikes, medals, bells, night rides, shadow rider, logbook, lessons, save code, EN+TR, touch/keyboard/gamepad. Registered everywhere.
- dustwake, cotacero, ridgerun (open source bike games), nightrush (open source 3D car racing, 9 cars, 5 tracks, cockpit). MIT, licences in the folders and in THIRD_PARTY.md. EN+TR. Entries: soon/<id>.json, icon lines: soon/racing-icons.txt; the shelf thread puts them on the lists (nightrush was not on docs/site/games.json yet at 04:30).
CHECKED: every trail ridden by a computer rider with every bike (about 1.3 falls a ride on Normal), pause/fall/leave flow, and the repo's Website test opened patika in real Chrome at phone and PC size without errors.
NOT CHECKED: riding in a real browser or on a real phone (speed, steering feel, sound); the four ready-made games were never played by us. A safety check stopped this session's own page tester for whole foreign pages.
LEFT, in this order:
1. After the owner's first try on a phone: steering feel (ride.js: keyed, help; main.js: #pad), camera distance (cam.js), speed (main.js: size, View.scale; gl.js: q).
2. Trail 54 (id 53, white mountain) is the hardest: gate at 581 m, hard landing near 608 m. A fairer seed: node _test/bake.js 53 54 out.json 140 240, then node _test/all.js 53 54.
3. In NightRush a few rarely seen lines fall back to English in Turkish (rooms over the net, which are hidden). Tools for the Turkish were on the session's disk only.
4. Two more good MIT racing games exist as source only: DastanSonni/nightshift, devtechedge/streetline. Building them installs their package lists: ask the owner first.
5. The app shows the new games only with a new APK: no release unless the owner asks.
Tests: node _test/play.js <trail> <w> <h> <out> [secs] [bike] [night] [en|tr] [flow]; needs npm gl@next and @napi-rs/canvas in TOOLS.
FOUND BUT NOT ADDED: Downhill Mayhem (Apache, tribute to a Sony game), Inverted Downhill (Apache, needs build), Cedar Drop (MIT, no touch), Trail Rider (MIT, endless only), Black Snake (387 MB), Horizon Open Road (rough), Gale Force and Apex Overdrive (real car brands), mostwanted-web (tribute to NFS), downhill-open, Rainline, Overtown, Treeline (no open licence).

2027-01-01 04:40, after the owner looked at it (their message is garbled; readings are the coordinator's, unsure):
- DONE: keys 1 to 5 change the bike, while riding too (also five buttons on the pause page); a map of the trail on screen (N or Settings hides it).
- NOT DONE, ask or wait for their answer first: an eighth mountain or trails in Istanbul; riskier lines: a second, shorter way with bigger jumps beside the trail (world.js: a branch from i to j off the trail, decks over it; bake.js must ride it too; maybe its own medal or time bonus).

2027-01-01 04:50, the owner's 04:38 message (touch based on a joystick; keyboard, mouse and controller):
- DONE and on main: on-screen joystick is the default (sideways steers, up pedals, down brakes; Slide and Arrows stay in Settings), mouse (left button pedals, right brakes, moving steers, wheel hops, its press sprints), controller in the ride and on the pages (RT/LT, A hop, X sprint, Y last gate, LB/RB bike, Start pause), rumble.
- Tried in real Chrome by the Website test (part "games" = patika runs patika/_test/page.mjs): joystick, mouse, keys, a made-up controller. A real phone and a real controller: NOT tried.
- STILL OPEN from the owner: riskier lines with jumps; "harita ... Istanbul" (meaning unsure, the coordinator asked); their feel for the joystick.
