# Shellwreck / Kabuk Adası (id: kabukada) — plan
Example looked at: The Survivalists (store page, guides, reviews). Nothing of its art, names or text is used. Its helpers are monkeys; ours are hermit crabs, and the shell a crab wears is its trade.

## Look
Wood block print: flat colours laid a little beside the ink line, tapered cuts for shade, board grain over all, red sun, sea in rows of arches. All drawn by code in art.js (Art.sh shape, Art.cut stroke, Art.spr kept picture). Night = a second block multiplied over the first, light cut out in rings. Font Alegreya (OFL). Title letters are our own (Title).

## Files
art.js pictures and poster(); game.js world, rules, crabs, night, drawing; ui.js HUD, lists, pages, input; guide.js teaching (_guide.js); _plus.js gives levels, aims, save export. Save key `kabukada` (one JSON, v:1; missing fields fall back to fresh()). Never rename it.

## Stage 1 (on main 2027-01-01): "Under construction", one island
Gather (driftwood, reeds, flint, stones, berries, coconuts), fell palms, break rocks, crates; axe, hammer, spear, rope; mark a building, put materials in, finish with the hammer: campfire, basket, fence, hut, beacon. 3 crabs (net, two wild that want a coconut). Show + do = the crab learns: gatherer, woodcutter, miner, builder, guard; 4 levels of skill. Day 300 s, the tide (sea creatures) lands at night and goes for fires and fences. Hunger, fainting, sleep. Ends when the beacon is lit. A test player that never dawdles needs about 5 minutes; a person probably 10 to 20 (guess, nobody has played it yet).

## What the example has and we still lack (the list asked for: nothing missing)
1. Helpers: many more of them, caged and wild ones, each bribed with its own dish; two more trades (cook/crafter, pack crab that carries a chest along); group orders, several crabs taught at once; tools that wear out and a store they take new ones from; clear sign over a crab that is stuck and why (reviews complain about this in the example).
2. Crafting: tiers wood > stone > iron > gold; stations: workbench, kitchen fire, forge, loom; recipes opened by making things; durability; food with effects (speed, strength, healing); clothes and armour; bow, blowpipe, club, sword, bombs, traps.
3. Base: walls, doors, floors, roofs, beds, lamps, chests, spike traps, stations, decorations, moving and taking down.
4. World: several islands with their own ground (jungle, desert, swamp, snow, volcano), made anew for each game; fog of the map, map page with marks; raft, then a boat, sailing by hand with weather; bottles washed ashore with tasks.
5. Creatures: animals to hunt (boar, gull, big crab, tiger-like cat), camps of a people of our own (the Barnacle folk), raids on the base by day with a warning, bigger with one's fame; a boss on every island.
6. Caves/temples: locked doors with keys, rooms made by pieces, traps, guardians, treasure and rare shells.
7. Trader: a stranger with a changing stall, tasks, gold and gems.
8. The story: mend a great ship with parts from each temple, leave or stay; several endings.
9. Two to four players online with _net.js (code rooms, moves through relays), trading.
10. Long play: 20+ hours without padding, difficulty levels, a calm mode, aims.
Better than the example: the night tide as a real threat, raids that announce themselves, guards that can be knocked out and must be carried home, so crabs don't win every fight alone.

## Stage 2a (2027-01-02, done)
Workbench (wood 6, stone 3): stone axe, stone hammer, flint spear in the Make list (twice the strength, 90 strokes instead of 40). Tools wear out by the castaway's strokes and break with a message; make them again. Kitchen fire (stone 4, wood 3): 2 berries + a coconut = stew; eating a stew gives +45 food, +2 hearts and a minute of quick feet; it lights the night a little. Two new aims (Hot meal, Stone age). Save gets bag.stew and wear (old saves fill in).

## Next stage, in this order
b) second island with a raft, c) first cave with a key and a guardian, d) trader and bottle tasks, e) tier 2 tools and walls, doors, bed.
Keep: portrait and landscape, touch, keyboard, mouse; no toDataURL/getImageData/toBlob; English first and Turkish.
