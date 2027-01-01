# Thin Air (İnce Hava): what is done and what is left (2027-01-01, 04:35 Istanbul)

Game: `extras/src/arcade/incehava` in github.com/xUmutKx/Pulse. Owner's asks: first stage was impossible to pass; bosses; more varied places. Straight to main, commits as xUmutKx with no co-author or "Generated with" lines, no release/APK. Only this folder is ours; do not touch shared `_*.js`, the folder name or the save id `incehava`.

## Done, on main
- Phase 1 (d9a6f9751): first 9 rooms made by hand, 27 hard rooms rebuilt, rests inside rooms, three ways up (gentle, usual, steep), "Show the way", leaving a room behind, lessons for each early room.
- Phase 2 (cee879207): eight guardians, one per chapter, room index 40 (the last calm room moved to 41). `boss.js` (movement, shared by game and prover), `bossart.js` (drawing, talk, name bar, sounds hooked from `audio.js`), hooks in `phys.js`, `game.js`, `way.js`, `ui.js`, lesson 'heart' in `guide.js`. Hits are kept after a fall in gentle and usual, and in the save (`SAVE.cur.bh`). `D.boss=1` once beaten.
- Checked in a node stand-in, not in a real browser after phase 2 and never on a real phone: every chapter A and B and H played through by proof keys with 0 falls, rests/demo/skip/old save, boss demo + fall + resume + skip in chapters 1, 5, 7, portrait, landscape and 1600x900 with keys.

## Left
1. Open the live page https://xumutkx.github.io/Pulse/incehava/ in a real browser after the site has rebuilt: title, one boss (Settings > assist > all open, chapter map, last room but one), no console errors. Once, right after an earlier deploy, the page was black and a reload cured it: look again.
2. Backdrops for the eight arenas, so that they look less bare: one painted picture per guardian (standing stones, bell frame, nests and ribs, ice pillars with the worm's hole, old kettles, mast and sails, ice spikes with flags, reed joints), cached with `eC`, drawn in `drawRoom` right after `p.back` when `r.bs`. Use the theme's W and R ramps, darker than the rock.
3. New places, "side trails" (Yan yollar), none started. Four with a look of their own: Salt Cave (pink and white crystal, brine pools), Walnut Forest in mist, Sunken Village in a lake, Star Garden. About 10 to 12 rooms each, opening as main chapters are finished.
   - Each needs: theme in `TH` (art.js: rock, coat, tex, thorn, 2 to 4 skies), a sight in `SEE` and flora (sky.js), a scale in `SONG` (audio.js), stretches like `CHAP` (data.js), 2 calm rooms with talk (`TALES`, `PLACE` in story.js), perhaps one new thing (phys.js + `EDRAW`), and a page from the mountain map.
   - Saves: main chapters are 0 to 7. Put trails at new indices from 8 on or under a new key; never shift old ones. Look for every `8` or `c<7` in ui.js (`mapPage`, `finish`, `total`), `paintSky`, `endlessSpec`, `rests.js`, `pack.js`.
4. Nice to have: page of beaten guardians to fight again with a best time; harder guardian on the other side (B).

## Tools (`_test/`)
- Bake order: `bake.js <c>` or `kind.js` > `pack.js` (also puts in the arenas; fights that were won are kept in `baked/g.json`) > `rests.js <c>` for changed chapters > `rests.js all` (writes ways.js and the boss keys).
- `arena.js` the eight arenas, `duel.js <c> [seeds] [tries] [every] [late]` fights them; a slow hand (24 tries, every 8, late 9) should still win. After a change in boss.js or arena.js run `pack.js` and `rests.js all` again: old keys no longer fit.
- `hand.js` chance of each hop for a thumb, `first.js` the nine hand-made rooms.
- No browser in the container: the node stand-in is in `(only in the chat's own folder, not in the repo) ` (copy to a folder, install jsdom and @napi-rs/canvas): `play.js 0,1 A,B,H` whole chapters, `help.js w h touch out`, `thumb.js` plays by touch with errors, `bossv.js c out frames`, `bossd.js c w h out touch`.
