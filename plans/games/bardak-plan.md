# One More Glass / Bir Bardak Daha (id `bardak`) - plan
Asked: a clicker in the manner of Cookie Clicker with its own theme, producing while away, many upgrades and secrets. Names, art, text and sums are our own.

**World.** One tea glass on a copper tray. Each pour is a glass served; glasses buy helpers, and every helper shows up in the picture: spoons in a jar, teapots, tables under a plane tree, ferries, rows on a tea hill, a train on a viaduct, clouds through a wringer, lighthouses that are samovars.
**Look.** An old lithographed tea tin: few flat inks, a dark line that does not quite meet its colour, dots for shade, grain, sun rays; day turns to night. Lettering Besley (OFL, beside the game). No other Pulse game looks like this.

## Our own rules (what makes it not a copy)
1. The brew: pouring warms the tea. In the red middle (rabbit's blood / tavşan kanı) everything is made x1.5, growing to x3 the longer it is held; too much turns it dark. Idle play is x1.
2. Guests knock, wait for a glass, leave a line of a small running story and one of four gifts.
3. Spoon laid across the glass = no more guests (a real custom), to be undone the same way.

## Stage 1 (there today)
8 helpers, 51 upgrades (32 helper, 6 hand, 3 brew, 3 guest, 3 away, 4 links), 6 guests with 3 visits of lines each, 30 goals of which 5 secret, 27 newspaper lines, away production (8 h at half speed, upgrades to 48 h at full), lesson, EN + TR, touch, mouse, keyboard (space, 1-8, U, B, G, M, Esc), save export/import through _plus.js.
Measured with tools/sim.js (greedy buyer): helpers 1..8 first bought at about 0, 1, 3, 9, 18, 29, 49, 80 minutes of active play; 1 trillion glasses at about 4 h.

## Stage 2, done 2027-01-01 (off the "Under construction" shelf)
16 helpers, 90 upgrades, 10 guests, 45 goals, 39 newspaper lines. New tin (starting over): leaves = (glasses of this tin / 2e10)^0.4, each ever gathered +3% for good; 16 leaves that change rules (LEAF in data2.js). Guests ask for a colour of tea: right on the gauge = twice the gift. New files: data2.js, art2.js. Save fields run, tins, leaf, got, lf; an old save opens (its glasses count for the first tin).
sim.js, one tin, greedy buyer: library 2h13, yesterday's kettle 3h40, first leaf at 2e10 glasses (about 1h50). Later tins were not simulated.

## Ideas left
- Small games inside helpers from level 10: ferry timetable puzzle, picking order on the hill, switching yard for the trains, wringing clouds in rhythm.
- 12 more guests, stories of 8 to 10 visits that end somewhere (the letter for the hill, the second spoon, the station), guests who ask for a certain colour of tea.
- 150+ upgrades, 120+ goals, 20 secrets, seasons by the calendar, music.
## Stage 3
- The street: other shops that trade with the tea house, a market for leaves, a rival coffee house with an ending of its own; looks for glass and saucer; numbers and graphs page; balance pass for weeks of play.

## Files (extras/src/arcade/bardak/)
data.js all content and text; core.js the sums (runs without a page); art.js the print; room.js scene and motion; game.js save, shop, guests, paper, goals, pages; guide.js lesson; tools/sim.js how long things take. Save key `bardak` (v1; numbers() fills in what an older save lacks: add new fields there and in fresh()).
Stand-in for tests without a browser (jsdom + @napi-rs/canvas): plans/games/bardak-rig/ (play.js, t2.js pictures, t3.js whole walk, cover.js covers). Needs cay.ttf = the two woff2 halves merged at weight 900 with fonttools.
