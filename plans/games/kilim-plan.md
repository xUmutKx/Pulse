# Woven Road / Kilim Yolu (id `kilim`): plan
Asked as: a loop game in the manner of Loop Hero, with a village that grows between walks. Own name, own world, own art.

## What it is
The world is a carpet that came undone. One closed loop of road is left and a walker goes round it alone, fighting alone. The player weaves kilim motifs (cards) round the road. Everything is drawn stitch by stitch in code (`art.js`: Grid -> bake), no pictures from elsewhere. Own twist: the map is the same left and right like a carpet; a motif whose twin stands across the middle works half as much again ("pair").

## Files (extras/src/arcade/kilim)
core.js rules without a page (also runs in node), art.js drawings, game.js page, guide.js lesson, a/b.woff2 Alegreya (OFL), cover.jpg, promo/1-5.jpg. Save key `kilim` (v:1): res, b (village levels), best, runs, wins, run. Never rename.

## Stage 1, done
One walker (needle and cloak), random mirrored loops, 11 cards (6 at the start, 5 from village houses), pairs, High Peak from four peaks, running water, day and night, 6 foes and the Great Moth, 4 gear slots in 4 grades, 8 things to learn, leaving at the Knot / early / falling (100 / 60 / 30%), village with 5 houses (13 steps), 10 goals, three difficulties, save export/import, guide, touch + mouse + keys, portrait + landscape, EN/TR.
Measured with a simple bot on Normal: first walk about 5-7 minutes, beats the Great Moth 2 in 5; with a village 1 in 2 to 2 in 3 (its laying is careless). Calm nearly always, Hard nearly never without skill.

## Next stages, in order
2. Two more walkers, each a different game: Scissors (fast, no coat; collects scraps and trades them at the Knot) and Spindle (fights through small wool dolls it winds). Choosing one's own set of cards before setting out (min/max per kind), since a full set thins itself.
3. Three more cloths, each with its own road, palette, foes and queen: indigo sea (the Ink), burnt border (the Ember), unfinished edge (the Shears). Story told at the tent between walks.
4. More motifs: ladder, hands on hips, scorpion, star, dragon; motifs that change one another (hamlet by nests is eaten and can be mended; water by burdock makes reeds), and patterns of 3 to 5 cells that give a boon once.
5. Village: more houses, placing them by hand, villagers with names and asks, crafted keepsakes, a wall where finished carpets hang (each walk's final map kept as a picture from its data).
6. Art and sound: attack poses drawn per figure, more backdrops by nearby motif, real saz-like tunes per cloth, weather.
Target: about 10 hours to the last queen.

## Notes
- Balance: HARD, foe(), FOES in core.js. Test bot idea: run core.js in node, play 40 walks per village level.
- Not tried yet: a real phone.

## State on 2027-01-01 05:00 (Istanbul)
Stage 1 is on main and live at the site's /Pulse/kilim/. Seen in a browser upright and wide: title, lesson, cards, fight by day and night, menu, village. Seen only in the node rig: the Great Moth's fight, the pages for learning and for the end of a walk. Nothing half done; stage 2 above is next. Small things left: the site's own round buttons lie over the lower right corner of the panel for a few seconds after coming back to the road.
Not seen in a browser yet (the old script was still in its store): on screens at least 640 high and wide, the bag and the numbers should stand open in the right panel. Look at this first.
The task's card could not be set (hourly limit): it should say that stage 1 is live and stage 2 waits its turn.

## 2027-01-02: Stitch house and three new motifs
Village has a sixth house, the Stitch house (Nakış evi, 3 steps), drawn on the hill in the middle. Each step opens a land motif: Star (+3 dodge), Hands on hips (+0.5 guard), Scorpion (+4 strike back). They take running water and twins like the other land motifs. Bot with every house full: Normal wins 34 in 40 (was 26), Hard 12 in 40 (was 2). Save key unchanged (b.stitch).
