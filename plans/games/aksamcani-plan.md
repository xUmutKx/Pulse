# Evenbell / Akşam Çanı (aksamcani): what is there, what is left (2027-01-01 04:33)
Task: "Kingdom Two Crowns tarzı piksel krallık oyunu yap". On main in extras/src/arcade/aksamcani/. Owner's wish: pixel + shader look, also a modern and a future version, far more variety than the genre (it "repeats", ends in 2 h, building turns dull), good on PC and phone. Own name, art and story only.

## Works today (tried by a bot through the real page in a DOM stand-in; the first minute also in a real browser; NOT on a phone)
- Title, heir choice, land 1 from start to win through the page's own buttons, edicts, travellers, stones, dawn saves. 17 to 28 min.
- 9 lands x 3 ages (old, modern, future), 63 buildings, 20 foes, 9 leaders, 9 mounts, 9 companions, 41 edicts, seals, heirs, endings, the endless Long Road with age step: all in the code, art drawn.
- Shader light, water, weather; plain drawing without WebGL.

## Files
data.js lists; tales.js texts; sim.js rules (plain state, no screen); px/builds/figs/land.js drawn art; gl.js shader; view.js picture; audio.js sounds; core.js language, saves, icons; ui.js plates and pages; main.js input, loop, saving; guide.js lessons; _build/font.py makes bell.woff2; _test/bot.js plays without a screen: node _test/bot.js [0-8|all|end] [diff] [seed] [v].

## Left, in order
1. Seen in a real browser at https://xumutkx.github.io/Pulse/aksamcani/ (1440x813 and 500x900, mouse and keys): title, heir page, first steps, plates and buttons sit well. That browser has no WebGL, so the plain drawing ran: it has no far hills and no reflections; give plain() in view.js the backdrop layers. STILL to see: the shader in a real browser, touch, sound, the later pages, a real phone. The lesson bubble covered the rider on a wide screen; guide.js now keeps off the rider and does not darken (not seen yet).
2. Balance: after raising income in earn() (x1.75 modern, x1.8 future) the bot wins every land, no seals, difficulty 1, seed 4: 25, 23, 37, 33, 37, 32, 29, 83, 47 min, about 5.8 hours. Land 8 (sky, id 7) is still the slow one (83 and 158 min with two seeds: bridges hold the ground back, then the wait for people and the last walls). Land 2 was lost once on day 6 with seed 9. Hard (2) won on lands 1 and 5. Aim: 25 to 50 min a land.
3. Run `all` (with seals), `end`, difficulties 0 and 2; measure the whole length.
4. Look at the win page, seals, age change, heir for age 2 and 3, endings, Long Road, save export and import in the page.
5. Light check of every land in portrait (only meadow, copper, neon were rendered).
6. icons.js svg for the site, GameTexts, WebRacks, README, _GELISTIRME row (shelf task does the lists).
7. Take the "Under construction" mark (.wip in ui.js and look.css) off when 1 to 4 are done.

## Traps
- r.down goes a little below 0: test r.down>0, never !r.down.
- camps and marks must not share ground (make() spreads them; only land 6 dust can still put a camp 7 dots from a drum).
- No toDataURL/getImageData/toBlob. Folders with _ are not packed.
- Commits as xUmutKx, no generated lines, fetch and rebase before a push, never force.
- Commit author: set git config user.name xUmutKx and user.email xUmutKx@users.noreply.github.com first; commit d89eeb649 slipped out without it.
