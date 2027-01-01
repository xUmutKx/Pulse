# Table games: 2D really drawn - state and plan (2027-01-01 04:36)
Task (id). Commit "Table games: 2D is now really drawn in 2D..." is on main (author xUmutKx, no co-author lines).

## How it works
- `extras/src/arcade/_flat.js`: 2D canvas `#flat` over `#c`; WebGL idles in 2D. It catches `G3.raw` and `T.q.push` in `Flat.frame`, turns mesh name (`T.M`) into a painter `Flat.P[name]`. Camera is straight down, so game code, taps, drags, guide, rules are the same as in 3D.
- `<game>/flat.js`: that game's painters and `F.view` (framing), `F.tagAt` (opponent's name tag when sideways). batak and pisti need none.
- `_table.js`: `T.flat`, `T.flip()` (button), `heldFlat()` (opponents' fans). `_online.js` and its WIRE are untouched.
- Painter: `{w,h,d(x,colour)}` cached sprite, or `{live(x,colour,o)}`; `up`, `sh`, `on`, `v()` cache key, `cy`. In `d` the origin is the mesh's own.
- tapu: `Pen` in flat.js draws the same town builders as an outlined map, all 10 cities.

## Checked (headless Chromium, emulated touch)
- All 14 in 2D upright and sideways. Taps/drags that changed the game: satranc (tap), dama, batak, pisti, tavla, okey101, tepsi, hokey, langirt; tapu square tap and roll.
- 3D after the change: dama, fisek, tapu, kandil (no choice there). 2D to 3D and back: dama. Packed one-file page: tapu, pisti.

## Left
1. Online with two people in different views (rules and net code untouched, but not run). Node bench: handover/online-tests.
2. 3D look-over of the other 11; flip mid-game in batak and tapu timed out in software WebGL (slow machine, no error seen).
3. Lessons (satranc, okey101 courses) and coach arrows in 2D; lastspoon card tap, tombala bag tap, fisek item use, yirmibir buttons by touch.
4. Full tables: lastspoon 8, tombala 12, tapu 6, yirmibir 7. Rooms and cloth choices, okey101 "All black 2D" set.
5. kurbaga opens fine in 3D. salon was opened the wrong way by the test rig (same message with the old files), so open it once by hand.
6. Polish: okey101 side racks partly under name tags upright; fisek gun covers lamps upright.
7. A real phone: nothing was tried on one. The app gets this with its next games pack/APK.
8. Site: at 04:34 the Games/Website workflows were still running for later commits on main; look at https://xumutkx.github.io/Pulse/games/ once.
