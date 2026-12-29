# Thin Air / İnce Hava: state of the work
Bake a chapter: `node --max-old-space-size=4000 _test/bake.js 0` (0..7, about 5 min each), then `node _test/pack.js` (rooms.js, proofs.json).
Tests: `basic.js` (moves), `try.js each` (every move can be built), `play.js [chapters] [A,B,H]` (whole game in the browser by the solver's keys), `endless.js seeds rooms every` (endless rooms), `end.js n` (endless in the browser),
`touch.js prefix w h` (touch, guide, save, broken save, export), `keys.js` (keyboard, gamepad), `sound.js` (loudness), `hours.js` (length), `shot.js` (pictures).
Pictures: `node _art/cover.js cover cover.jpg`, `node _art/cover.js scene _art/scene.jpg 3,37,.25,.3`.
Done: all code, story, sound, pages, guide, cover, scene, 8 chapters baked.
Also: `flow.js prefix w h` (import, new beginning, golden breath, practice, one breath, hidden door, ending, layout), `sloppy.js every lag` (falls of a late hand), `speed.js` (frame time).
All of these passed. Left: play by a person on a real phone (feel, difficulty, sound).
