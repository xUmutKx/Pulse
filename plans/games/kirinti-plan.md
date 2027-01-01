# Crumbs / Kırıntı (id kirinti): plan for whoever carries on
Forager's kind: gather, craft, buy land, grow. Own world: the sea holds the crumbs of a broken land; Nib, with a walnut-shell hat, raises them one by one. No name, art or words of the example.
Look: 16 px pixel art made in code (art.js: draw() with ball/box/poly/line, auto ink outline #2b1a38, 4-step ramps), land like the crust of a biscuit, turquoise sea with foam, plum panels, font Jersey 15 (OFL). Everything, UI too, is drawn on one canvas.

## Plays today (stage 1)
5 crumbs (Home, Needle, Dune, Frost, Rust), 15 things to gather, 17 items, 4 buildings (kiln, bench, mint, well), 11 recipes, 4 picks, 8 skills, 18 aims that teach it, levels, strength and food, save with export/import, TR/EN, touch/keys/mouse, portrait/landscape.
A bot finishes all 18 aims in 15 to 19 minutes of game time (a person: about 40, a guess).

## Files
data.js all numbers and words; world.js land, field of height, ways, bridges/signs; play.js rules; ui.js panels; main.js picture and input; save.js key kirinti.v1 (never rename).
Land grid is 3x3 plots of 13x11 tiles (GW, GH, LANDS gx/gy): the four corners are free; for more, widen the grid and shift saved tile positions.
Tests: kirinti-tools/ (h.js stands in for a page with npm @napi-rs/canvas; bot.js plays to the end; t3.js checks input, panels, saves; shots.js makes the pictures). t3/shots read saves that bot.js writes to /tmp.

## Next stage, in this order
1. Creatures: slimes and shell crabs that come at dusk, a sword line, hearts, drops; day and night with lanterns.
2. Four corner crumbs, each with a cave (dungeon of 6 to 8 rooms, a key, a puzzle, a guardian): moss temple, sunken bell, clockwork hive, ember maw. Each gives a relic that changes how one plays.
3. Automation: mining posts, fishing nets, a cart line between buildings, chests, a market that buys and sells.
4. Farming and cooking, beehive, aquarium and a museum of finds (sets give lasting gifts).
5. Skill board grows to 5x5 (48 skills in four branches), levels to 50; difficulty choice at the start.
6. People on the crumbs: a fisher, a clockmaker, a cook, each with a short story told in 5 to 6 errands; the story of why the land broke; an ending and endless play. Aim 15+ hours.
