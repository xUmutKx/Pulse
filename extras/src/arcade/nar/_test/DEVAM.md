# Nar: Two Nights / Nar: İki Gece: state of the work
Stage one of the work (2027-01-01): one stage plays from start to end, with a boss, in both nights. The title page says "Under construction".
- `pix.js` points, letters; `art.js` all pictures of both nights; `level.js` the map, things, hints, seeds; `game.js` the rules (no drawing); `draw.js` one frame of one night; `audio.js` tune and sounds; `main.js` window, hands, menus, talk, save.
- No canvas drawing and no reading back: the game paints into arrays, so every test and picture runs in node, without a browser.
- `node _test/walk.js 0|1|2` proves the stage can be finished (and writes /tmp/nar_keys.json, run it first), `node _test/seeds.js` every seed, `node _test/page.js /tmp/out tr 390 844 1` the whole page with pictures, `node _test/art.js /tmp/out` cover and promo pictures (png; turn into jpg).
- Save: `nar` in localStorage ({v:1}); goals under `nar.plus`. Keep both names.
- Not done: a person's hand on a real phone (feel, difficulty, sound).
