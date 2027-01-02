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
