# Saddlebag / Heybe (id `heybe`) - plan
Asked: short arena waves in the manner of Brotato, many weapons, laid out in a bag whose arrangement matters. Separate from Pulse's other survivors-like games. All names, art and text are our own.

**World.** A pedlar made of felt walks a giant kilim. Moths, larvae and carpet beetles eat the wool world; they drop buttons, the money. Everything in the bag is goods nobody bought: rolling pin, slingshot, scissors, pepper mill, blunderbuss.
**Look.** Everything is felt, yarn and stitches: fibres, a sewn edge, button eyes, kilim bands, a hand-stitched alphabet (art.js `say`). Bag screen is a real two-pouch saddlebag on indigo cloth. No other Pulse game looks like this.

## Rules that make the bag matter
1. Shapes: each item covers cells and turns (R, or a tap on it).
2. Touch: a charm (whetstone, oil, horseshoe, spool) helps only the weapons whose cells touch it; gold thread is drawn between them. Weapons of one family (point, blunt, powder) that touch each other help each other.
3. Balance: our own rule. Two pouches hang over one shoulder. Near equal weight = quick feet, lopsided = slow.
4. Two alike of the same grade put on each other become one of the next grade (4 grades).
5. Room is bought: "sew a row" makes both pouches longer.

## Stage 1 (this round)
One pedlar, 11 weapons, 6 charms, 5 pests, 8 waves with the Mother Moth on the 8th, shop between waves, run kept between waves, three difficulties, lesson at the start, EN + TR, touch + mouse + keyboard.

## Stage 2
- 10 pedlars, each bending a bag rule (one pouch only but deep; no merging; weightless charms; starts with a full bag of junk ...).
- 45+ weapons, 30+ charms, bags within the bag (a tin box that is fireproof, a wet sack that cools), cursed goods.
- After each wave a choice of 3 stitches (stats). Lock an offer. Elite pests.
- 5 rugs (kitchen rug, prayer-room hall, attic, ship's cabin, museum), 20 waves each, 12 pests per rug, 2 bosses per rug.
## Stage 3
- Village between runs: customers ask for a certain bag layout as orders (bag puzzles), permanent unlocks, story told by customers.
- Goals, endless rug, daily bag, gamepad, music, balance passes with the headless sim (tools noted below).

## Files (extras/src/arcade/heybe/)
index.html page and overlays; art.js felt painter, letters, sprites; data.js goods, pests, waves; bag.js grid, touch, balance, merge; game.js the fight; ui.js bag screen, HUD, input; guide.js lesson. Save key `heybe`.

## 2027-01-01: 10 new weapons and a charm
Ladle (arc), Copper tray (boomerang), Pins (fast shot), Skewer (lunge), Chili flakes (burning cloud), Sparkler rocket (lob), Hand mirror (beam), Broom (slow drill), Finger cymbals (ring), Spinning top (orbit); charm Thimble (+damage, a little speed). 21 weapons, 7 charms. Shots of the boomerang and drill kinds draw their own ware (sk), shot kinds their own ammo.

## 2027-01-02: sixteen waves
A run is now 16 waves: after the Mother Moth on wave 8 come seven heavier waves and then she is back from the attic (2.3x health, 20 dust shots, six holes). Foes after wave 8 grow more slowly (hp 2.2 + 0.14 a wave). Bot (heybe-tools/sim.js, 30 runs): Calm 29 wins, Normal 22, Hard 2; most losses are still at the first Mother Moth.
