# What If It Rises / Ya Tutarsa (id `maya`) - plan
Asked: start tiny, swallow what is around you, grow, from a room to a city and beyond. Own names, art, text, sounds.

**World.** Friday. Grandmother kneads; one pinch of sourdough falls under the cupboard and is hungry. The name is the punch line of the old joke about leavening a lake: that lake is the last place.
**Look.** Everything is salt dough: pressed by thumbs (whorls in the surface), painted by hand, chipped, a little varnish. The player alone is raw dough, with two black cumin seeds for eyes. Page parts are tags cut from flour sacks. The name is laid out in rolls of dough in the 3D room. No other Pulse game looks like this.

## Rules
1. Anything 1.1 times smaller is swallowed; bigger things stand in the way and give way a little when pushed.
2. Our own rule: what is swallowed waits in the belly. In a warm ring or in the sun (the patch moves over the floor) it turns into size fast and half as much again; elsewhere slowly; in the fridge's draught hardly at all.
3. Stretch: a lunge every 1.25 s, shakes off biters.
4. Roles turn round: ants nip until you outgrow them; mouse and cat end up as passengers; the robot vacuum is swallowed.

## Stage 1 (done, on main)
The kitchen, from 1.2 cm to 84 cm across: 56 kinds, about 1270 things, 7 warm places, ants, mouse, cat, robot; three difficulties, lesson, 11 goals, list of what was eaten, best times, run saved and carried out and in, EN + TR, touch, mouse, keys, pad. The test bot needs about 3 minutes; a person should need longer (a guess, not measured).

**Not checked yet:** how the page (menu, sack tag, stretch button, lesson box) looks in a real browser and on a phone, sound, speed on a phone. The pictures of the 3D room and every button were tested without a browser. The cloud browser has no WebGL 2: it shows flat.js, the plain view, once its 10 minute cache of ui.js is over (open https://xumutkx.github.io/Pulse/maya/). Do this first.

## Stage 2
- The other places, each with a rule of its own: stairwell and flats (doors open by weight, neighbours' mats), street and bakery (oven heat bakes a crust: armour, but slower), bazaar (rain makes you runny: fits through gaps), the town (trams, minarets, pigeons as passengers), the country (weather, rivers), the lake (ending).
- One scale step must carry over: the kitchen is seen again, tiny, from the street.
- Rivals: starters from other kitchens (rye, chickpea yeast, cornbread) who eat the same things; the bigger one takes a bite.
- Toppings as growth choices, one of three at each tier: sesame (armour), cheese (pulls small things in), olive (heavier push), sugar (faster rising).
- Yeast orders: optional tasks (eat a whole breakfast, 12 glasses without breaking the line).
## Stage 3
- Time trial and endless, a daily kitchen laid out anew, pictures in the list of what was eaten, music per place, two dough on one screen.

## Files (extras/src/arcade/maya/)
flat.js plain 2D view where there is no WebGL 2; gl.js painter (one light with shadows, window light, warm rings, dough shader); mesh.js shapes (Clay, SHAPES, ROOM, ropeWords); house.js kinds, layout, walls, warm places; game.js rules and what is shown; audio.js; ui.js page, hands, lesson, save; _test/ runs without a browser (DEVAM.md).
Save key `maya` (+ `.plus`, `.guide`). A run keeps the layout's length: if KINDS or the layout changes, an old run keeps its size but the eaten things come back.
