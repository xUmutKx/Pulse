# Handful of World / Bir Avuç Dünya (id avuc): where it stands, what is left
Folder: extras/src/arcade/avuc (pushed to main, last 52f921b79, 2027-01-01 05:12). Save key `pulse.avuc*`, IndexedDB `avuc`: never change them. Kinds are saved by name (head.kk), so new kinds may be added anywhere.
Files: core (words, names, options) data (ground, kinds, peoples, KINDRED, SPELL, WAKE, traits, tech, ages, laws) world (ground, paths, making worlds) life (the living, fights, spellOf) realm (villages, realms, war, leagues, boats, prayers) acts (all powers PW, disasters, tickWorld, draughts) art (sprite painter) icon gl (WebGL1 renderer, houses, hand) walk (third person) save audio meta (feats, trials, startWorld) ui main guide. One tick = 1/10 s, one year = 200 ticks.

## Plays today
- 4 first peoples (human, elf, dwarf, orc) + 20 others, in 4 kindreds; each has gifts, a lack, its own magic, a friend and a foe people (KINDRED table in data.js). 30 or so more peoples appear only when beasts or creatures drink the Waking draught (skeletons become Bonefolk). Also draughts of forgetting, growing, shrinking.
- 213 powers on 9 shelves, 10 ages, 22 laws, 18 steps of knowledge, 12 trials, 47 or so feats, 12 world shapes, 4 sizes, saving (last + 8 shelves + text out/in), two languages, lesson.
- View: 2.5D by default, a tilt button, map modes, and walking as any living thing in third person with quests, bag, followers, riding, magic.

## The owner's wishes (read from garbled words)
- "4 temel, 20 ekstra" peoples; skeletons and animals become peoples by a potion; balance matters a lot; depth like WorldBox; perhaps worlds that run for 2499 years ("2499 yıl", not sure); 2.5D view besides the walking camera.

## What is left, in order
0. The cloud browser has no WebGL (other 3D games fail there too), so the picture was never seen in a real browser. https://xumutkx.github.io/Pulse/avuc/#dry shows the page's buttons without the picture, for layout checks.
1. Look at the live page with a real browser (phone and big screen): fonts, title lettering, touch, pointer lock, frame time. Only tested headless so far; never on a real phone.
2. Balance: `_test/bals.sh 80 224 1 2 3 4` (4 worlds, 80 years, all 24 peoples). Last measured (before the last small change to frogf, goblin, elf, pearl, crystf, emberk, shade): every people alive in most worlds, averages 18 to 154. Wanted: nobody under about 35 or over about 130 at year 80. Main causes of death: war, hunger, old age for short-lived ones.
3. Long runs: `node _test/bal.js 3 2500 96 8 isle` (2500 years) and 320 years at 160: does the world stay alive, does knowledge (cost factor in realm.js, 1+.35*tech^1.9) spread over centuries and not over 60 years? 600 years at size 96 ran: 431 alive, 6 villages, 4 realms, 78 wars, 0.5 ms a tick. 2500 years not measured. Perhaps later ages of knowledge after the 18th step.
4. Full world timing: size 320 with about 2200 units; 3 ms a tick on a desktop under load. Speed 20 is limited by a 9 to 13 ms budget a frame.
5. Walker stands facing the eye in the first moment of a walk until the first step (WALK.enter sets dir 2, something turns it back); flags of soldiers close to the eye fill the picture in walk view: fade them like houses.
6. Polish: woken beasts wear nothing of their realm's colour (a scarf); house styles for goblin, catf, bird, tree, mer; more music; more potions; names of villages in Turkish.
7. Test rig: `_test/` needs node packages jsdom, gl, pngjs and xvfb-run; t1 to t4 drive the whole page (powers, saves, walk, trials), scene.js draws pictures out of a saved world.

## Checked
Headless, whole page: every power, window, trial, save and load (units equal), export/import, refused bad text, walking with each people's magic, both start paths. 15 worlds for balance; last run (3 worlds, 50 years): every people 19 to 67, then Nightfolk and Pearlkin were strengthened a little.

## The owner played it on the phone (04:47) and asked; the 3D draws there
Done and on main (171b60e55):
- Eye under the ground or inside the hand while walking: `clearEye`/`freeWay` in gl.js, checked by `_test/cam.js` (300 looks, none bad). Those who cannot swim stay out of deep water. Nights are lighter for the walker.
- Feats: rare (NEED in acts.js, higher numbers in meta.js), no pop-up in the middle, at most one small line in five minutes, none while walking, a switch in the settings.
- Every people and animal has its own face in the shelves; 24 spells and 47 moves each have their own sign (moves.js, `_test/ms.js` draws them all). Animals graze, root, follow a scent, call their kind; they do not fell trees.
- Houses can be entered (room.js): furniture with a use, people who live there. Building by hand: 15 houses, 8 kinds of ground, founding a village. Bodies move while they work (`pose` in room.js). `_test/t5.js` tries all of it.
- A new world starts bare; name, land, size and peoples are on the making screen.
- Making screen (make.js): the real land lies in the hand beside the choices and is made again with each of them (12 shapes, 4 sizes, mountains, warmth, wonders, ore, peoples, animals, name, a die for another land). What is seen is what is played (same seed). `_test/t6.js`.
- Five short stories (story.js): the bell under the water, the lamb Cloud, the ring of the last king, the one who sings at night, a seed from the sky. Some villagers know one (every village its own); a star stands over the next place, three of them fork, the world keeps the outcome. One at a time, each once in a world; told state is in the save (WD.story). `_test/t7.js` walks all of them and every fork.
Left of those wishes:
1. See the making screen and the story pages on a real phone: size of the panel (54 % of the height upright, 46 % of the width lying), time to redraw the XL land.
2. More stories and small things to do; stories found in houses and in old things on the ground, not only told.
3. Trees close to the eye still fill the picture in woods when walking: let freeWay see trees, or fade them more.
4. In small houses people stand in each other's way; more furniture per people; doors that open.
5. Building: turn houses, more kinds (fence, lamp, garden), take down one's own house.
6. AI beasts do not use their moves yet (useMove_ works for anyone; call it from strike for some).
