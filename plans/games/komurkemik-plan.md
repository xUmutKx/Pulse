# Coal & Bone / Kömür ve Kemik (id komurkemik): where it stands and what is left
Folder: extras/src/arcade/komurkemik/ (main, first pushed as 93dfcdf88; Website and Games builds both succeeded for it, the page itself was not opened from here). Notes by the session that made it; claims to check, not orders.
The example was Digaway (looked at only; take none of its art, code, sounds or texts, and keep its package out of the repo).

## What is there and works
Mine below and camp above on screen at the same time, a divider that can be dragged; 64 elements, 13 lands, 156 things to make (56 weapons), 9 towers, 11 buildings, 14 foes with 11 land traits, 10 bosses, 14 cave creatures, 24 relics, 58 goals, two endings, a new shaft after the end, story lines, lessons, English and Turkish, touch + keyboard + mouse, upright + sideways, save as file or text. Light, glow and grading in WebGL (gl.js), with a plain 2D way when there is none.
Files: data.js (all content and numbers), world.js (the hill), camp.js, mine.js, battle.js (rules, no page needed), px.js + art.js (drawing), view.js (scene, light), gl.js (shaders), ui.js (pages), guide.js (lessons), _build/font.py (letters), _test/play.js (a bot that plays it all).

## Measured
- Bot, normal, seeds 77 / 5 / 9: night 50 after 149 / 260 / 166 minutes of game time, with 0 / 37 / 2 nights lost; all or nearly all 64 elements seen. A bot wastes no time in the pages, so a person needs longer (a guess).
- After the men were set further apart (battle.js post()), 45 s runs: seed 9 night 51 after 148 min, 0 lost; seed 5 night 51 after 165 min, 1 lost; seed 1 night 51 after 179 min, 2 lost; seed 4 night 48 after 151 min, 0 lost; seed 2 night 48 after 276 min, 54 lost (stood still at forge 7, pick 6 with 50,000 coins).
- The stall of seeds 77 and 2 is explained and fixed. Three causes, the first two in the game and not only in the bot: (1) loose stone that fell behind the digger was as hard as the land round it, so with the first pick he could be shut in for good (on seed 77 he was seen at 106 m in a closed pocket of four cells, all round it too hard for the first pick; that loose stone had closed it is inferred); loose stone without ore now goes with any pick. (2) At full lift speed one step was longer than a short way under the shaft, and he stood still there; a step is now at most four points. (3) The lift kept its speed when turned round, so the bot swung past its row for ever; turning round now starts slow. Also fixed: a rare error when a creature died in the same moment as the digger fainted.
- New in the pause page when he is away from the shaft: "Shut in? Be pulled up (half of the bag stays there)", for glass made by lava and water, which the first picks do not cut.
- After the fix, 48 s runs (cut off by the clock, all still going): normal seed 77 night 44 after 128 min, 0 nights lost; seed 2 night 41 after 116 min, 0 lost; seed 5 night 47 after 146 min, 1 lost; easy seed 11 night 45 after 127 min, 0 lost; hard seed 12 night 34 after 107 min, 1 lost. The bot asked to be pulled up once on seed 77 and once on seed 11 (counted as "rope").
- Browser (Chromium, software drawing): upright, sideways and 1440x810; lessons, save and reload, text out and in, divider, both endings, new shaft, Turkish, WebGL switched off. No page errors after the last fixes.

## Not tried
A real phone (speed, heat, touch feel, Brave), real sound, easy and hard to the end, nights past 50, the second shaft to the end, the file button for the save.

## Finished 2027-01-01 (off the "Under construction" shelf)
- Coins have a use: three works on the camp page (`FUND` in data.js, `G.fund`), ten steps each: lamp road, drill ground, second shift; all three stand in the camp picture.
- Bots after that, normal and hard, seeds 12, 3, 5: night 43 to 46 after 130 to 151 minutes, 0 or 1 night lost, at most 9,000 coins lying about (cut off by the clock). Easy seed 11 reached night 51 after 142 minutes, before the change.
- First ending: the sky stays at dusk while the old shift walks in; seen upright and sideways. The night cannot be called meanwhile.
What is left below is for the phone.

## Left to do, in order
1. Coins pile up late (up to 50,000): give them a use. Run easy and hard to night 50 (only to 45 and 34 so far).
2. Look at an upright night once more after the last changes (bigger spacing, merged damage numbers, notes at the right); sideways was looked at and is fine.
3. First ending: the old shift should be seen walking through the camp at dusk. The sky is day now (ui.js parade()), and in the upright test no walkers were in view yet when the picture was taken.
4. Frame time on a real phone; OPT.low is switched on by itself when it is slow (main.js frame()).
5. When 1 to 4 hold: take the "Under construction" line out of main.js showTitle() and out of style.css (.soon), and "wip" out of the lists.
6. Ideas not in: a deeper use for the kitchen (the bot never cooked), more cave rooms made by hand, online is not planned.

## Rules to keep
Save keys komurkemik.save, .old, .before, .opt, .guide never change. GENV=1 in world.js: old saves are seed + changes, so do not change what the generator makes for 1; a new generator gets 2. No canvas readback. Shared files with _ in front stay as they are; _guide.js must stand before main.js.

## Tools (briefs/soon/komurkemik-tools, paths inside are /home/claude/w and /home/claude/pulse)
srv.js serves the arcade folder on 8765; `STEPS=./s2.js node play2.js v|h|d name` plays steps and takes pictures (TR=1 Turkish, NOGL=1 no WebGL); promo.js cover|1..5 makes the cover and the promo pictures; needs playwright and a Chromium at /tmp/chromium.

## The plain picture is the default (2027-01-01, the owner asked again: "I want to go up and can't find it; the lower part should be pixels")
One continuous flat scene in big pixels (flat.js): the camp stands right on top of the mine, brick back wall, banners, a ladder and the lift rope in the shaft, darkness in whole squares round the digger; hills are 257 cells wide (GENV 2, old saves keep 129 through W.gen).
- Going up: the new up-arrow button in the action row (`#bH`) walks the digger to the shaft and up it to the camp; any push of one's own takes over. The camp card at the top (`#bC`, three bars: left wall, head frame, right wall) looks up at the camp from anywhere; key C does the same.
- The old two lit windows stay as a setting: "Two lit windows (old look)" in the settings page (OPT.two); switching reloads and goes straight back into the game (`komurkemik.back` in sessionStorage).
- Fixed on the way: flat.js's `grain` shadowed px.js's `grain` (renamed oreDot).
- Checked without a browser (node + @napi-rs/canvas stand-in page): title, start, deep in the mine, upright 390x800 and sideways 1280x720; the walk home from 22 m down reached the camp. Bot (_test/play.js) on the wide hill: night 21 after 51 min, 0 nights lost. Not yet seen: the HTML buttons themselves in a real browser, a real phone.
