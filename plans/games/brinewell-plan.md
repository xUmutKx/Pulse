# Brinewell / Tuzkuyu (id: brinewell), plan for the next stages
Owner's wish (garbled, read as): the oil part of their message. Like Turmoil but much deeper: ships, oil wells at sea, upgrades, long content. Turmoil's own critics call it simple and repetitive, so depth is the point.
Name, look: harbour town Brinewell (Tuzkuyu). Printed geology poster: ink outlines, flat inks, real rock signs (brick for limestone, dots for sandstone, dashes for shale). Fonts: Stint Ultra Expanded only for big titles, Zilla Slab for everything else (both OFL, fonts-OFL.txt). Plates: dark enamel #173431, brass #e7b455, rust #d2532f, bone #f6e9c9.

## What plays now (stage 1, one scene, one 5 minute season)
- rock.js: folded layers from a seed, traps (gas on top, oil, water below), the printed ground. Tiny marks are drawn on a processor canvas (willReadFrequently), 50 times quicker than on the chip.
- field.js: listening (two echoes over one fold show its fluids), derrick on land, rig on legs to 122 m, steered bit with wear and pipe cost, gas kick and valve, blowout, flow with three openings, rising water, truck, tankers (up to 4), two prices. Goal: sell $25,000.
- draw.js the picture, ui.js plates and hands, guide.js the lesson, sound.js. Save: localStorage pulse.brinewell (running season, best, seed). Never rename.
- Balance: a player who knows every trap sells 35 to 64 thousand on seeds 7 to 18, so 25 thousand leaves room for searching.

## Stage 1b (2027-01-01): gas and the workshop
- Natural gas is its own goods now. A hole that ends in a gas cap is a gas well: without a pipe its gas burns off in a flare and earns nothing; "Lay a gas pipe" ($900 land, $2,200 sea) sends it to town as it comes, at its own price (about $20, falls as you sell, wanders back). Gas empties the trap's cap.
- Workshop between seasons: each season leaves 10 % of its sales, plus $3,000 when the bank is paid, as company money. Nine tools, three levels each ($1,500 / $4,000 / $9,000): hard bits, cheap pipe, better ears (wider echo, one echo enough at level 2), big tanks, fast trucks, compressors (gas), heavy mud (slower kicks), credit line (+$2,000 start), water flood (old wells give more before water). Saved in K.funds, K.up.

## Next stages
2. The whole first region: map of a coast with 6 to 8 fields, each bought at a sealed bid against three rival companies with a face and a habit; money and upgrades carry over. Town that grows from what you sell (workshop, bit maker, shipyard, lab, harbour office). About 30 upgrades in 5 branches: bits, pipes, listening, trucks and rail, ships. Export and import of the save, difficulty choice, goals.
3. Deep sea: anchored floating rig to 400 m, drill ship beyond, pipes on the sea bed laid by hand, underwater valves, diving bell, storms with warning (pull the rig or stay), ice field, mooring. Ship kinds: coaster, tanker, big tanker, pipe layer, survey ship, supply boat, tug, fire boat. Routes set by the player, more ports.
4. Rock with more in it: salt domes, faults that leak or seal, high pressure, mud weight, sour gas, old wells of others, caves, fossils sent to the museum. Gas as goods (town lamps, later liquid gas ships). Refinery: petrol, lamp oil, tar; contracts.
5. Story over four decades in chapters, letters, a rival who cheats, a spill to clean up, the choice of what to leave behind; endless mode and a daily field. Measure the length by playing; wish is long, not padded.
Keep from stage 1: reading the rock is the heart. No dowser or mole, those belong to the example game.

## Tests
Look with a local server over extras/src/arcade and a headless browser; the lesson was played through with real presses at 390x700 and 640x400.
