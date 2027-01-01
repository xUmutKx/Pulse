# Left Burning / Açık Kalan Işık (id: acikisik): plan
A horror series. You are the night electrician; each **work order** sends you to an empty place where somebody left the lights on. Putting them out is the job, and every light you put out makes the place darker and its creature freer. One order = one place, one creature, one rule of its own. All names, creatures and art are ours.

**Look:** scratchboard. Black ground, bone-coloured scratches, only light has a colour (amber in order 1; each order gets its own light colour). First person 3D, own WebGL 2 renderer (`gfx.js`), no pictures loaded, all sound synthesised (`snd.js`).

## What is there now (first stage, 2027-01-01)
Order 1, the start: a closed pine camp, five lamps on one cable (barrier hut, caravan and tents, footbridge, swings, log cabin), then the headlights of your own van.
**The Moth (Pervane):** goes to light: lamps, your torch, the torch when it is put down. Shut it is a broken trunk with feathers, open it has eyes on its wings. Hears running within 9.5 m, walking within 3.4 m. After two lamps it waits at the lamp nearest you. Crickets stop when it is near and not at a lamp. Three levels, five goals, save at each lamp, save text to carry, touch / keys / mouse, English and Turkish.
Checked with a bot on all three levels to the end, drawn off screen. Not tried on a real phone (speed, touch, sound).

## Next stage: order 1 whole (aim 45 to 60 minutes)
1. Camp three times the size: lake shore and boathouse, mess hall one can walk through, generator shed, ranger tower. Insides of the hut, caravan and cabin.
2. Three nights in one order: the cable fault, the fuse hunt, the generator. Fuses, a lantern of one's own, matches, lamps that can be lit again as bait.
3. The last electrician's notes, in the places where they were put down; what became of them. Control's voice changes with what you find.
4. More of the Moth: cocoons in the trees, small moths that give you away, a burnt wing after the generator. Real shadows from the torch.
5. Gamepad, a map drawn by hand on the sheet, captions for sounds.

## The orders after it
2. **The corridor:** floor 4 of a block that has three floors; the same corridor again and again under tube lights. Creature: the Neighbour, who stands only where a tube flickers. Rule: find what is different, or go back.
3. **The supermarket:** after closing. Creature: the Stocktaker, among the cardboard figures, calls out over the speakers where it heard you. Rule: sound. Freezer hum hides you.
4. **The lake camp:** Creature: the Netman, who only ever walks, never stops, and sets nets. Rule: mend the boat while being followed.
5. **The swimming pool:** lights under water. Creature: seen only in reflections.
6. **The night bus:** you sit in it. Passengers change at every stop; put out the reading lamps.
7. **The power station:** the last switch. Every creature, and who has been leaving the lights on.
Each: own plan of the place, own way of hunting, 45 to 60 minutes, own light colour.

## For whoever carries on
Files: gfx.js (renderer, Mesh), world.js (order 1's place), moth.js (creature), snd.js, letter.js (title lettering), game.js (play, pages, saves). Save key `acikisik`, goals `acikisik.plus`; never rename.
Tests in `_test/` (need npm `gl@10.0.0-rc.4` and `@napi-rs/canvas` in /home/claude/tools, run under xvfb-run): shot.js draws views, play.js plays the order, cover.js letters the cover. When orders are added, move place and creature into one file per order and let game.js pick.
