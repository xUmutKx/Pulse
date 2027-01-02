# kirkyama: Patchwork War / Kırkyama Savaşı (plan, stage 1 done 2027-01-01)
Example: TABS (physics battles, budget campaign, free sandbox, unit control, creators). Ours shares the genre only: no name, unit, art or text of it.
Own idea: two armies of stuffed rag dolls on a patchwork bed quilt, red cloth against blue, a brass zip as the border. Armed from a sewing box. They tear, stuffing flies, the Tailor sews the fallen back.

## What is there (stage 1)
8 dolls (Mitten, Needler, Button guard, Shears, Slinger, Cushioneer, Tailor, Bolster), one place, free fight for both sides (40 a side), random armies, 3 set fights with a button budget and a star each, slow motion, orbit/pinch/pan, first-game hints, EN/TR, sound, save and carry the save.

## Files (extras/src/arcade/kirkyama/)
units.js the dolls as numbers + set fights; sim.js twelve points a doll, muscles, blows, shots (no drawing, runs in node); view.js meshes, quilt and cloth shaders put into _g3.js's main shader, scene; flat.js the map from above without WebGL 2; flat.js the map from above where there is no WebGL 2; main.js page, camera, placing, fight; art/ cloth, logos, portraits; promo/, cover.jpg, cover.tr.jpg.
Keep: save key `kirkyama`, unit ids and their ORDER in UNITS (saved armies store the index: add new ones at the end).
Cost in node: about 0.5 ms a step with 80 dolls.

## Next stages
2. Be a doll: tap one in a fight, stick + hit button, third person camera. Body language per doll. Win kinds: tear the leader, hold the zip, last a minute.
3. Sets of 6 to 8 dolls each: Kitchen (oven glove, whisk, pepper pot), Bath, Toy box, Garden, Christmas box, Night (moth swarm, sock snake). Target 60+ dolls, with flyers, riders, builders, two giants.
4. Places: under the bed, kitchen table, washing line in wind, bathtub with sinking, toy train, snowed window sill, attic. Things that break and roll.
5. Story "The Mending": 50+ set fights in 7 rooms, a button-eyed narrator, bosses (the Moth, the Vacuum), finds hidden in places.
6. Doll maker (body, cloth, hat, held thing, habits), fight maker, sharing by a text code; then two players on one phone and by code.
7. Music, medals, records, larger armies with plainer far dolls.

## 2027-01-02: fifteen set fights
Set fights went from 3 to 15, easy to hard (units.js FIGHTS, order kept: the first three are the old ones, stars are saved by index). From the fourth on, each opens when the one before it has its star. The title shows them three at a time with arrows and a count of stars. Each was checked in node (sim.js without drawing) with random armies within the budget: every fight has armies that win; the hardest (Everything in the box, The giant's court) win about half the time with random armies.

## 2027-01-02 (later): groups and modes
Asked by Roket: groups of dolls by age and kind, a campaign, a roguelike mode, a quick match.
- Groups (UNITS[].g, GROUPS): Sewing box (the old 8), Knights, Angels, Devils, Ancient Egypt, Samurai, The North, Rome and Rhodes. 36 dolls. New ones were added at the END of UNITS (saved armies keep their index).
- New abilities in sim.js: dodge (a chance to let a blow pass), burn (cloth smoulders 3 s), rise (a mummy stands up once), aura (the guardian angel mends friends near it), rage (the berserker hits harder as it tears), Sim.buff per side (the adventure's boons). Shot 'bolt' for arrows, bolts, axes and javelins.
- Looks (view.js): each new doll has a body, a hat (HW: not tinted by the side), a weapon, and some an extra on the body (E: wings, tails, bandages, collars, fur, cloaks) or a shield (S). Card pictures for the new dolls are drawn in code (main.js pic), the old ones keep their painted webp.
- Cards have a row of group tabs.
- Campaign: 36 fights, the 15 of the sewing box, then 3 for each group (ch). The first fight of each group opens once the third fight has its star. Checked in node with random armies: every fight can be won; budgets set near the foe's own cost.
- Quick match: two groups by chance, armies laid and the fight starts at once; New match on the end page.
- Adventure: 10 steps, 3 lives, 800 buttons and four dolls at the start (+230 buttons a step); each foe is one group, step 10 has a giant. After a win: pick one of two new dolls or a boon (stuffing +15% health, needles +12% hit, +250 buttons). A loss costs a life and the same foe waits. Saved as keep.run.
Not seen yet: the new dolls in a real browser (headless gl has no WebGL 2). Look at the title's demo fight first.
