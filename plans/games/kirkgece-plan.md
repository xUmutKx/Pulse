# Kırk Gece / Forty Nights (id `kirkgece`): plan for whoever carries on

Folder: `extras/src/arcade/kirkgece/` on main. Page: https://xumutkx.github.io/Pulse/kirkgece/ . First stage, marked "Under construction".
Never change: folder id `kirkgece`, localStorage key `kirkgece.save` (saves are kept, new fields get defaults).

## What the owner asked (my reading of garbled Turkish)
A Roblox style 3D tower defence with soldier-like towers (scout, laser, railgunner), ideas from two known games (own names, art, code only), much more detailed characters, character choice, manual control of a soldier, lively animation, website and PC too. 5 sieges of 40 nights each, at least 5 bosses in each, 250 zombies: read as 250 KINDS (50 a siege), and also aim at 250 on screen.

## Plays today
One siege, "Hasat Yolu": 40 nights, 50 kinds of dead, 7 of them bosses (nights 8, 16, 24, 32, 36, 40). 26 crews written with branching training, 14 in the bar. 6 heroes, hero can be led in third person, crews can be aimed by hand. 4 grades, speed 1-3x, autosave after each night. Turkish and English, touch, mouse, keyboard.

## Files
- `gl.js` own WebGL2 engine (skinned crowds, shadows, lamps, bloom; quality in GX.Q). `tex.js` textures painted in code. `sculpt.js` mesh builder.
- `rig.js` skeletons and clips, `body.js` `arms.js` `men.js` the crews and heroes, `dead.js` the zombies, `props.js` `land.js` `yard.js` the world, machines and shots.
- `data.js` crews, heroes, grades, prices. `sim.js` rules, 30 steps a second, no drawing in it; events go out through `sim.out`.
- `kinds1.js` + `map1.js` the first siege. The next are `kinds2..5.js` + `map2..5.js`, same shape; add them to index.html (the node loader already looks for them).
- `stage.js` draws a siege and makes the sounds. `main.js` + `index.html` screens and input.
- `fonts/` with their licences. `cover.jpg`, `promo1..4.jpg`. `_test/` is not shipped.

## Tests
- `node _test/bot.js harvest normal 2 v` plays a siege without drawing. Seed 1 fell at night 28, seed 2 at 24. The bot is weak, so this does not show whether normal can be won. Nobody has played all 40 nights through yet.
- `node _test/play.js out 1280 720 tr-TR` opens the real page and takes three shots. `_test/view.js` shows one model. Both need a headless Chromium with WebGL2; the path to it at the top of each file (`/tmp/chr/open.js`) was local to my machine: put your own there (an async function that returns a playwright browser).
- Last run: 24 dead on screen, 58 draw calls, 483k triangles, no errors.
- NOT tried: a real phone, portrait, touch controls, going on from a save, English screens, the real frame rate.

## Left, in this order
1. Phones: too many triangles for a mid phone. Cheaper far models, fewer shadow casters, quality levels in settings. Then portrait and touch. A cypress blocks the view of the centre plateau from above.
2. The "place crews" line covers the map for long on slow machines; card pictures have a black background. Loading a crew picture redraws the scene once per card.
3. Balance with a better bot: easy and normal winnable with sense, hard not a walk.
4. Guide at the start with `../_guide.js`, settings (sound, quality), save export and import, drawn icons, textured panels, music.
5. Crew unlocks with medals, choosing the 14 crews to take, hero dresses, book of the dead, boss entrances, next night preview. Mill sails stand still.
6. Sieges 2 to 5: Sunken Harbour, Frost Line, Furnace City, The Hollow Sky. Each its own map, rule twist, 50 kinds, at least 5 bosses.
7. Endless and daily mode. Play all 5 x 40 nights.
8. Shared lists (WebRacks.kt, GameTexts.kt, both games.json, icons.js) belong to the shelf thread; facts for them are in `kirkgece.json` beside this file.

## Rules
Owner's: straight to main, fetch and rebase first, never force push, commits as xUmutKx with no extra lines (repo CLAUDE.md), no release build unless asked, no emoji, no toDataURL/getImageData/toBlob, nothing personal in the repo, nothing taken from other games.

## Added 2027-01-01
- Starts on foot: the hero led in third person (`go('foot')`), crews chosen from the bar and set down where one looks (or where one taps), a crew beside the hero opens its card. From above is still there (button, F). Small map, health line.
- Plain block bodies are the default (`BODY.blk`, `BLOCK`, `BHAIR` in body.js; `Sculpt.blk` turns every loft and ball of clothes, hats and beasts into blocks). Title button goes back to the detailed bodies (`SAVE.body`). Triangles fall to about a third.
- All 27 crews in the bar. New crew Barracks / Kışla (`f:'squad'`, `troopStep`, `TROOP`): riflemen, rocket soldiers, shield bearers and a medic march out on the road, hold and fire. Balance looked at in the rig beside pickets and rocketeers: a little better for the money, at most 5.
- The same crew is never the same man: six faces (`KIN`), the dead in six tones (`HUES`).
- Card pictures are drawn one a frame and have a ground colour. Buttons are only made again when they change, so a press is not lost.
- Looked at in headless Chromium 860x400 and 390x800, touch. Not on a phone.
