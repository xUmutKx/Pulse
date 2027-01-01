# Quill Hill / Dikentepe (id `dikentepe`) - plan
Asked: a balloon tower defence between Bloons TD 5 and 6, the good sides of both, with a helicopter and a village (reading of a garbled message). Keep it clearly apart from the 3D soldier tower defence. Names, creatures, art, text and sounds are our own; nothing of that series is used.

**World.** Balloons got loose from the fair and carry off the hedgehogs' winter apples. Lives = apples.
**Look.** Everything is modelling clay on a wooden board: lit side, dark side, fingerprints (clay.js `lump`, `ball`, `roll`, `cone`, `letters`). No other Pulse game looks like this (the bag game is felt).

## Stage 1 (pushed to main 2027-01-01)
One field, 6 crew (Quiller, Pinwheel, Jam Cauldron, Ice Cream Churn, Seedcopter, Village), three ways of two steps each and only two of the three may be walked (36 steps), 8 balloons incl. foil, veiled, basket and the Fair Airship on round 20, then endless rounds, 3 levels, speed x1-3, aims, run kept at the start of each round, lesson, EN + TR, touch/mouse/keyboard, upright and sideways (x and y change places). 8 goals. Save text in and out through _plus.js.

## Next stages
Taken from the older game's side: abilities pressed by hand, special helpers bought one at a time, a workshop per tower that makes one kind better and another dearer, special missions, tracks with lanes that move.
Taken from the newer game's side: a hero who levels up by itself, five steps per way with one top step each, rising map tiers, modes (only one kind of tower, half money, reverse road), bosses, knowledge tree, water and hills, lines of sight.
1. Ways to 5 steps, each step changing the figure; one ability per top step. 12 more crew: beekeeper (sticky honey), frog on the pond (water only), mole who digs under the road, owl with a long shot, fiddler, kite flyer, bellows smith, moth lamp, gardener (money), firework maker, snail wall, old grandmother who throws everything.
2. 12+ fields: moving fair rides that change the road, two roads, tunnels, night field with lamps, frozen pond, rooftop.
3. Bosses every 20 rounds (carousel horse, ferris wheel, brass band bus), each with its own rule.
4. Three heroes, workshops, a board of permanent lessons, missions, daily field, music, gamepad, two players online with _net.js.

## Files and tests
data.js what there is; clay.js all drawing; sim.js rules, no screen, steps of 1/60 s; ui.js screen, hand, sound; guide.js lesson. Save keys `dikentepe`, `dikentepe.set`, `.plus`, `.guide`.
Tools beside the notes of this task: env.js (runs the game without a browser on @napi-rs/canvas), bot.js (a simple player, for balance), tap.js (touch and key walk-through), promo.js (cover and pictures).
Balance now: a simple robot loses around round 16 on Normal and reaches round 24 on Calm; real players not measured.

## 2027-01-01: three fields
Title page picks the field: The Hill, Plane Trees (long S road, pond), Creekside (zigzag, two ponds). Saved games keep their field (map in the save). Things standing where a road runs are dropped by setMap.
