# Coal & Bone / Kömür ve Kemik (id komurkemik): where it stands and what is left
Folder: extras/src/arcade/komurkemik/ (main, first pushed as 93dfcdf88; Website and Games builds both succeeded for it, the page itself was not opened from here). Notes by the session that made it; claims to check, not orders.
The example was Digaway (looked at only; take none of its art, code, sounds or texts, and keep its package out of the repo).

## What is there and works
Mine below and camp above on screen at the same time, a divider that can be dragged; 64 elements, 13 lands, 156 things to make (56 weapons), 9 towers, 11 buildings, 14 foes with 11 land traits, 10 bosses, 14 cave creatures, 24 relics, 58 goals, two endings, a new shaft after the end, story lines, lessons, English and Turkish, touch + keyboard + mouse, upright + sideways, save as file or text. Light, glow and grading in WebGL (gl.js), with a plain 2D way when there is none.
Files: data.js (all content and numbers), world.js (the hill), camp.js, mine.js, battle.js (rules, no page needed), px.js + art.js (drawing), view.js (scene, light), gl.js (shaders), ui.js (pages), guide.js (lessons), _build/font.py (letters), _test/play.js (a bot that plays it all).

## Measured
- Bot, normal, seeds 77 / 5 / 9: night 50 after 149 / 260 / 166 minutes of game time, with 0 / 37 / 2 nights lost; all or nearly all 64 elements seen. A bot wastes no time in the pages, so a person needs longer (a guess).
- After the men were set further apart (battle.js post()), 45 s runs: seed 9 night 51 after 148 min, 0 lost; seed 5 night 51 after 165 min, 1 lost; seed 1 night 51 after 179 min, 2 lost; seed 4 night 48 after 151 min, 0 lost; seed 2 night 48 after 276 min, 54 lost (stood still at forge 7, pick 6 with 50,000 coins).
- SEED 77 STALLS in _test/play.js: pick 1, depth 107, 15 elements, over 200 nights lost. Not explained yet. Twice it ran to night 50 or did not stall, twice it did. Known so far: the bot steps at 1/30 s and the lift then carries it past the row it aims for, so it swings up and down; the game itself steps at 1/60 s. Whether a person could get stuck at copper, tin and iron with the first pick on that hill is NOT shown either way: look at it first.
- Browser (Chromium, software drawing): upright, sideways and 1440x810; lessons, save and reload, text out and in, divider, both endings, new shaft, Turkish, WebGL switched off. No page errors after the last fixes.

## Not tried
A real phone (speed, heat, touch feel, Brave), real sound, easy and hard to the end, nights past 50, the second shaft to the end, the file button for the save.

## Left to do, in order
1. Find out why seed 77 stalls and seed 2 stands still at forge 7 (above): a fault of the bot or of the hill. Let the bot step at 1/60 near the lift. Then difficulty 0 and 2. Coins pile up late (up to 50,000): give them a use.
2. Look at an upright night once more after the last changes (bigger spacing, merged damage numbers, notes at the right); sideways was looked at and is fine.
3. First ending: the old shift should be seen walking through the camp at dusk. The sky is day now (ui.js parade()), and in the upright test no walkers were in view yet when the picture was taken.
4. Frame time on a real phone; OPT.low is switched on by itself when it is slow (main.js frame()).
5. When 1 to 4 hold: take the "Under construction" line out of main.js showTitle() and out of style.css (.soon), and "wip" out of the lists.
6. Ideas not in: a deeper use for the kitchen (the bot never cooked), more cave rooms made by hand, online is not planned.

## Rules to keep
Save keys komurkemik.save, .old, .before, .opt, .guide never change. GENV=1 in world.js: old saves are seed + changes, so do not change what the generator makes for 1; a new generator gets 2. No canvas readback. Shared files with _ in front stay as they are; _guide.js must stand before main.js.

## Tools (briefs/soon/komurkemik-tools, paths inside are /home/claude/w and /home/claude/pulse)
srv.js serves the arcade folder on 8765; `STEPS=./s2.js node play2.js v|h|d name` plays steps and takes pictures (TR=1 Turkish, NOGL=1 no WebGL); promo.js cover|1..5 makes the cover and the promo pictures; needs playwright and a Chromium at /tmp/chromium.
