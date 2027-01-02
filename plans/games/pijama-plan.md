# Nobody's Pyjamas / Sahipsiz Pijama (id pijama): plan
The owner asked (garbled): a physics game in the manner of Human Fall Flat, with outfits, 15 maps and at least 8 hours, varied and not padded. Example looked at for how it plays only: floppy body, two hands held separately, open puzzles, falling loops back. Nothing of its name, figure or maps is used.

Idea: an empty pair of pyjamas with a floating nightcap, blown off a washing line, goes from place to place to find whoever wore them. Skins are whole outfits, since the hero IS an outfit. Look: real places at a given hour, patterned tiles, plaster, cloth; panels are care labels. Keep the print moons or the like, never stripes.

## Files (extras/src/arcade/pijama)
lib.js three.js + cannon-es bundled (MIT, licences at its head). tex.js surfaces painted in code. phys.js Yard (wall, post, thing, plate, shutter, line) + Figure (the physics, no drawing). look.js light, Build (static meshes), Tube/Sheet/Dress. map1.js MAP1(y,B) lays solids and looks in one pass, TOWN the far houses. game.js puts it together, camera, checkpoints. main.js page, touch, keys, gamepad, sound, save. tools/logo.js cuts the lettering.
Save: localStorage "pijama" (+ .plus goals). Never rename.

## Plays today (stage 1)
The Roofs, first part: jump the lane, climb a wall, carry a water can onto a plate that opens a shutter, ride a hanger over the street, end at the scaffolding marked under construction. 4 checkpoints, 3 lost socks, 4 goals, settings, save export/import. A bot crosses it in 27 s; a person will need some minutes (not measured).
Not checked: a real phone (speed, thumbs, sound).

## Physics notes
Hips hang on a spring over the ground (5 rays); hands have no joints, a force pulls toward where the eye looks; two arms lift more than the body, one does not. Objects to about 20 kg can be lifted, 40 kg only pushed slowly. Jump spans about 2.9 m and a 2.6 m wall can be climbed. World friction: w.frictionGravity is scaled by the step, or things stick like glue.

## Added: the washing lift and the last roof
A plate (leave a crate on it) works a basket hauled by a crane up to a higher roof; a second hanger line slides down to the scaffolding, which moved there. 7 checkpoints. A sleeping kinematic body kept a stale hit box (fixed in Yard.shutter). `node _test/walk.js` walks the new part. Not played by hand or on a phone.

## Next stages
2. Finish The Roofs (about 30 min): crane with a washing basket, see-saw plank, lift on a counterweight, a second way round; then a door to place 2. Map select.
3. Outfits: chest of drawers on the title page; 10 to start (raincoat, chef, astronaut, tuxedo, wool coat, football kit, diver, scarecrow, ghost sheet, work overalls), found with socks, each with a small physical difference (raincoat floats, wool gets heavy in water) that is never needed to win.
4. Places, each with its own new thing, 25 to 45 min each: launderette (water, drums that turn), night train (moving wagons), harbour (boats, cranes), theatre (flies, trapdoors, lights), mountain inn (snow, sledge, cable car), glasshouse (growing vines, panes that break), toy factory (belts, magnets), lighthouse (rope, storm), museum at night (balance, alarms), brickworks (kiln, ramps, catapult), windmill (gears, sails), flooded town (rafts, sluices), amusement park (wheels, swings), airship (weight and ballast), home (everything once more, and the wearer).
5. Two to four players by code with _net.js/_online.js, if the owner wants it (not clearly asked for this game).
6. Time to play: measure with people, not by making ways longer.
