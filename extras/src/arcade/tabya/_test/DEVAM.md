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
