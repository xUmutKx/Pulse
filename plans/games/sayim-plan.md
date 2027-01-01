# Headcount / Sayım (id `sayim`) - plan
Asked (the owner, 2027-01-01 03:53, garbled, read by the chat): a prison escape game with everything The Escapists 1 and 2 do, nothing missing. All names, art, text and maps are our own.

**World.** Inmate 031, red scarf, in a chain of old camps that live by numbers. First one: a brickyard camp.
**Our own idea.** The head count is the clock of the game. Nobody cares what you do until the count is one short. The plate top left always says how long until you are missed; every way out is planned between two counts.
**Look.** Block print: a few inks (ink blue, brick red, ochre, teal) on rough paper, gouge marks, misprinted colour, letters cut from straight strokes (art.js `word`, `sign`). Seen from above at a slant, walls with height. No other Pulse game looks like this.

## Plays today (stage 1)
One camp, 46 x 32, six cells. Full day by the bell (3 counts, 3 meals, work, yard, washing, free time, lights out) and two bed counts at night (00:30, 03:30). 5 guards with a day and a night beat, seen sight cones, suspicion, hunt, being caught (things taken, walls mended, next morning). 4 tower lights at night. 5 inmates with the routine, a shop of two things a day and a favour each. Searching desks and boxes, own desk, morning search of two cells. 10 things, 4 made things (sharpened spoon, hinge snips, bed dummy, painted card). Brick job (clay, press, stack). Energy, strength, coins. ONE way out: through the brick wall, then the wire (any outer wall and any wire, day or night). Three levels, 8 goals, save with export and import, lesson, EN + TR, touch, mouse, keys.

## Everything the two games do, and where it goes here
Stage 2 = first camp whole. Stage 3 = more camps. Stage 4 = together and the rest. [x] is in.
**Day:** [x] bell plan, [x] roll call, [x] meals, [x] exercise, [x] showers, [x] free time, [x] lights out. Stage 2: evening talk on the yard, visitors and post, day plan that differs per camp (3).
**You:** [x] energy, [x] strength. Stage 2: health, speed (running machine), wits (reading, needed for harder recipes), skills that fade when not used, infirmary bed, first aid. Stage 3: make your own inmate (face, hair, number, clothes).
**Jobs:** [x] bricks. Stage 2: job board, one holder per job, quota, being fired: laundry, kitchen, wood, metal, garden, cleaning, post, library. Each opens a room and its own things.
**Things:** [x] pockets, [x] desk, [x] forbidden things, [x] searching. Stage 2: hidden places (behind the pot, in the yard soil), pouch that hides from the gate that beeps, things that wear out and can be mended, clothes worn, about 120 things. 
**Making:** [x] binding. Stage 2: recipes found by trying, by notes and by talk; three skill steps; about 70 recipes: tools (light and strong pick, shovel, cutters, file, screwdriver, crowbar), weapons, guard and infirmary clothes, rope and hook, soap key print and cast key, paper vent cover, fence cover, tunnel props, raft, parts of the special ways out.
**People:** [x] shops, [x] one favour a day. Stage 2: what each one thinks of you (0 to 100), gifts, favours of 8 kinds (bring, steal, beat, distract, deliver, hide), friends who help (stand watch, start a fight, carry), enemies, gangs.
**Guards:** [x] beat, sight, suspicion, hunt, [x] searches. Stage 2: opinion, orders, bribes, batons, being tied and hidden in a locker, keys on their belt with coloured doors, cameras and the switch room, gates that beep, dogs that smell, stars of watchfulness that add guards, whole lockdown, marksmen on the towers at high suspicion, lights out by breaking the fuse box, generator.
**Fighting:** Stage 2: lock on, light and heavy blow, guard, stamina, weapons, knocked out, bodies carried and hidden.
**The camp as a place:** [x] brick and wire can be opened and covered. Stage 2: layers: tunnel under the floor (soil to get rid of, props, cave-in), vents above, roof, upper floors with stairs; tables to climb; mending crews by day.
**The hole:** [x] simple. Stage 2: playable solitary with a potato task that shortens it, and its own way out.
**Ways out of camp one (stage 2):** wall and wire [x]; tunnel; roof with rope and hook; gate with cast key; dressed as a guard through the gatehouse; brick lorry (hide on the pallet, be there when it is loaded); riot; two people together at the double gate.
**Stage 3, camps (own ones, each with its own look of print, plan, rules and 2 ways only it has):** 1 brickyard, 2 salt mine in the desert, 3 island fort with tide, 4 mountain snow camp, 5 old castle with moat, 6 forest war camp, 7 city tower with lifts, 8 secret laboratory, 9 oil rig, 10 station in space; on the move, timed: 11 night train, 12 prison ship, 13 plane; holidays and odd ones: 14 winter workshop, 15 travelling circus, 16 dungeon, 17 haunted ward. Opening later ones by different ways out (keys earned).
**Stage 4:** together for 2 to 4 online (`_net.js`, host accepts), against each other (who is out first), camp editor with sharing as a text, rating of each escape, photo of the day, gamepad, music, records.

## For the next session
Files in extras/src/arcade/sayim/: data.js camp, day, things, people (M, DOORS, THINGS, DAY, RECIPES, FOLK, BEAT, LAMPS); world.js all rules, draws nothing, talks through ON; art.js all pictures (sheets cut at AS times, `thing`, `man`, `wall`, `icon`, `poster`); view.js one frame; ui.js hand, pages, sounds; guide.js lesson. Save key `sayim`, v 1 (new fields get defaults in load()).
Before stage 2 the camp in data.js should become one entry of CAMPS, and M a stack of layers (under, floor, upper, roof).
Pictures: `node _art/make.js <folder with @napi-rs/canvas>`. Tests: copies of the bot and of the page walk in plans/games/sayim-tools/.
