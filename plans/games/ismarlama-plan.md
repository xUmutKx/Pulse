# Made to Measure / Ismarlama (id `ismarlama`) - plan
Asked: a Hitman-like 3D stealth game, look close to it in quality. All names, story, art are our own. Hero: a silver-haired tailor with round glasses and a yellow tape measure. Look: dusk on the Bosphorus; all writing sits on sewn cloth labels and pattern paper; suspicion is a thread that tightens.
## Stage 1 (on main)
One house (great room, hall, kitchen, service room, study, passage, dressing room, terrace, pier, gardens), about 30 people with routines, sight and hearing; outfits own/waiter/cook/guard (evening dress is defined but nobody gives it yet); 5 ways: fit (white coat, dressing room), lamp (winch), drink (rat drops), pier (push), tape (study, garden door); body dragging and hiding, buttons to throw, needle eye (see through walls), plan, leads from overheard talk, guide, 3 difficulties, save and carry code, EN+TR, touch + mouse + keyboard + gamepad.
Checked: each way finished by a scripted player (tools/sim.js); page run in Node with a stand-in, no errors. NOT checked: a real browser or phone (speed, touch feel, sound), gamepad.
## Known rough spots
Hands look stiff with spread fingers; hairlines are jagged close up; no weapons or fights, a guard's touch ends the evening; 400-700 thousand triangles a picture at the finest level, less below it; the crashed lamp's light stays in the room.
## Next
1. Try on a phone, tune speed (gl.js q, main.js LEVEL), hands, hairlines; doors that open and close; more ways in this house (heater, boat, auction hammer), evening dress from a guest, women's clothes for the tailor's disguises stay out unless wanted.
2. More houses, each its own place, light and clothes: a night train, a theatre's wardrobe, a spa hotel in snow, a film set, a shipyard; a target with two or three stories each; starting places and smuggled items.
3. Story between orders in the shop, ranks, contracts made by players as a code, a fast mode with random targets.
## Files (extras/src/arcade/ismarlama/)
core.js maths; gl.js picture; map.js house, walls, paths; folk.js bodies and poses; play.js rules and people; main.js page, camera, hands; sound.js, save.js, guide.js. tools/: folk.py + pack.js bake folk.bin (needs the MakeHuman repo, CC0), light.js bakes light.bin (run after ANY change to map.js walls or lamps), sim.js plays all ways, page.js + lay.py draw the page without a browser.
First thing next time: run tools/light.js again and push light.bin (the kitchen lamps were dimmed and a sofa moved after it was baked, so the kitchen is a little too bright). Task card still has to be set to waiting for its turn.
