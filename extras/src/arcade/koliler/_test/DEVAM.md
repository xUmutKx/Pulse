# Every Box / Koliler: where it stands
Playable from the first box to the last door; cover.jpg and _art/scene.jpg are made (`node _test/art.js`).
Files: r3.js (pixel renderer), furn.js, room.js (room + light), things1-3.js (556 things), homes.js (rooms, boxes, story), rules.js (places, solver), scene.js, audio.js, core.js (save, words, icons), play.js (hands, camera, drawing), acts.js (presses, stickers), back.js, ui.js (HUD, pages), modes.js (homes, daily box, own rooms, photos, replay), guide.js, main.js. _build/font.py makes koliler.woff.
Checks: `solve.js` (every home fits), `sound.js`, `okall.js`; browser: `bot.js` (all ten homes to the end, save the same after reopening; writes save.json that pages.js needs), `pages.js name w h dpr lang touch` (every page), `last.js` (guide, replay, saves).
`touch.js w h` (real touches in all 35 rooms, second finger, pinch), `extra.js` (tray, small box, own room).
## Not tested
A real phone or WebView; gamepad and keyboard; frame time on a slow phone; the sounds were checked as numbers, not by ear.
