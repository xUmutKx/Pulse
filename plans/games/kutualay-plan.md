# Shoebox Brigade / Kutu Alayı (id kutualay): plan after the first stage, 2027-01-01
The "left gate or right gate" runner from the ads, made into a game where the choice matters. Queue no. 7, task (id).
Was pushed for a few minutes as "Tin March / Teneke Alay" (folder teneke); renamed because another new game is Teneke Ay (tenekeay).

## Idea and look (keep)
Wind-up tin soldiers march out of a shoebox, under the bed, towards the door that stands ajar. Gates are school flash cards pegged on a string between pencils. Enemies are dust. Warm boards, navy blanket, red and blue enamel, brass; letters drawn by our own strokes (INK in toys.js, also used for the logo). Not a blob crowd: soldiers stand in ranks.
## What plays now
- Three marches (Under the Bed, The Long Rug, Grandfather Dust), stars, three difficulties, 6 goals, save export/import, guide, EN/TR.
- Cards: +n, -n, x2, drum (faster fire), cannon, glue (fallen stand up). Corks that hit a card raise it; a minus can be beaten into a plus. Only one card of a pair.
- Close ranks (button, Space): thin column, no shooting. Puffs, lumps, drawing pins with one gap, marbles, boss with 5 moves who keeps coming nearer.
- Above 40, ten privates become one sergeant (so 600 soldiers stay drawable).
## Files
rules.js = rules and march data, no drawing (March.step). toys.js = all models. index.html = drawing, sound, pages. guide.js = lessons. New marches are one line of rows in MARCHES plus a line in NAMES (index.html), and the modes/ticket layout for more than three.
## Tools (Node, no browser): .task-notes/(id)/tools
sim.js plays every march with a good, a still and a random bot (good should win on Normal, still and random should lose). look.js draws a frame of the game in software to PNG. art.js + cover.py make cover, promo, icon. They expect the repo at /home/claude/pulse and themselves in /home/claude/w.
## 2027-01-02: the desk top, second floor
Five marches (Homework, The Inkwell, The Ruler, Rubber Crumbs, The Pencil Pot with a boss of 2600), built from the same pieces with divide cards (/2, /3) as traps. The title page has floor tabs; five tickets sit in one row. A greedy bot (kept in the task notes as ka/sim.js) wins every march on all three levels, a still one loses; stars were set from its counts. The desk has no ground of its own yet (it borrows the boards and the rug).

## Next stage, in this order
1. Floors of the house, 8 marches each: under the bed, desk top, kitchen, bath edge, stairs, attic. Each with its own ground, hazard and boss (desk lamp moth, kettle steam, the cat's paw over the edge, vacuum cleaner). A map page like the lid of the box.
2. Between marches: the shoebox. Buttons found on the way buy lasting upgrades (starting men, cork size, second key turn), and a choice of one of three officers.
3. More cards: pikes, medic, ladder (skip a hazard), trade cards ("x2 but lose the drum"), sealed cards, three cards at once, cards that swap sides.
4. More enemies: moths that fly over the ranks, clothes-pegs that bite a file, a silverfish that steals a card.
5. Endless march with a daily layout; best list kept on the phone.
## Not checked yet
On a real phone: feel of the drag, heat with 100+ figures, sound level.
## Added later the same hour
flat.js draws the march flat where a browser has no WebGL 2. Chrome check on the repo's runner: Actions, Website test, games = kutualay (pictures on branch site-shots).
