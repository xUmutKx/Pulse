# Redoubt / Tabya: state of the work

Done
- rules.js (pure, deterministic), data.js, run.js, goals.js, puzzles.js (made by `_build/puzzles.js`), stage.js, battle.js, screens.js, main.js, guide.js, all pictures, font, sounds.
- cover.jpg and _art/scene.jpg from `_build/art.js`.

Tests (run from this folder)
- `node rules.js` rules, every weapon: preview equals result
- `node puzzles.js` the stored answers; run it after any change to data.js or rules.js. If something is wrong: `node ../_build/puzzles.js 48 1`
- `node balance.js 60 0123 4 2` whole runs by the looking-ahead player
- `node page.js 390 844 en-US 7 0 <folder> 2` a whole run through real taps
- `node pages.js 390 844 en-US <folder>` all other pages, save, export/import, puzzle, daily, replay, frame time
- `node goals.js 60` which goals the player reaches by itself

Last results: wins by grade (60 runs each) 50 / 28 / 9 / 2; rules 54 checks, 0 failed; puzzles 48, 0 wrong; whole runs by taps on 390x844 (EN and TR), 844x390, 1024x768, 1366x768: no odd order, no page error.

Left (only wishes)
- Not tried on a real phone: sound, music and the frame rate there.
- Goals the player did not reach by itself: i1 (since made easier), i2, a1, a3, n2, x6, x7.
