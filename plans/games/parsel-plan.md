# Block & Parcel / Ada Parsel (id `parsel`): plan
City builder between SimCity and TheoTown, with its own look: the city is also its planner's drawing (blueprint paper, title block, zoning colours, ISO lettering, red pencil notes). One button turns city into plan. Keep that: it is what makes it ours.
## Stands today (first stage, 2027-01-01)
- 48x48 map (river, lake, woods, road from the next town), touch / mouse / keys, portrait and landscape, TR/EN, guide, controller (pad.js), 10 goals, save with export and import, day and night.
- Roads and bridges, three zones (homes 3 levels, shops 3, works 2), power, water, land value, air, demand, mood, three taxes, upkeep, ranks and unlocks, 6 sheets (city, zoning, value, power, water, air).
- Plugin shelf reads TheoTown packs as they are (JSON + PNG, zip): 8 things by Kingtut 101 (GPL-3.0) come along; a player can open own packs (kept in IndexedDB on the device). Passed over: Lua, sounds, roads, `steal` frames, plots that are not square.
- Not tried: a real phone, and the file picker inside the Pulse app.
## Owner's feedback 2027-01-01: "buildings too big, unbalanced, too easy to win, map too small, no variety" (done)
- New cities are 80x80 (old saves keep 48: `G.N`, Sim.size(), Draw.fit()).
- Five kinds of sheet by seed (`G.seed%5`): river and lake, coast with a bay, two rivers meeting, lake district with more woods, river across with a bay in the corner.
- Starting view further out (zoom 1.5 on a phone, 2 on a computer), so buildings read smaller.
- Money tighter: start 30,000/18,000/11,000; taxes bring about a third less; roads cost 0.7 a plot; every zone building costs upkeep (level squared times size, x0.6 calm, x1.4 hard); town hall things 1.4x. An empty purse warns each month, and six months in the red ends with "the province stepped in".
- The lazy test mayor (_test/mayor.js) got 93,000 in 2400 days before; now it stays near zero with 350-570 people, so the city has to be planned. Balance by a real player still to check.

## Stage 2, done 2027-01-01 (owner: "like a TheoTown-kind builder, deep, not on the surface"; our own game)
- Two more networks beside power and water, carried the same way along roads: sewers (Sewage works, 140) and gas (Gas works, 160). Apartments, shops of level 2 and all works use the drains; tower blocks, business towers and factories use gas. Without them: no level up, emptier buildings, unhappier people. Sheets 6 Sewers and 7 Gas; advice says which is short.
- Services with reach: fire station, police post, clinic, school (new tool "Services", sheet 8 shows their reach). Where no station reaches, buildings can burn down (smoke and glow stay a while, the plot goes back to zoned land); without police shops do worse once the town is past 250; tower blocks want a clinic and a school near, business towers police and a school.
- 25 new pictures baked (_build/models.py, bake.py): 7 more houses (15), 5 more apartments (12), 4 more shops (10), 3 more office blocks (8), and the six new buildings.
- _test/mayor.js knows the new advice. Pictures taken without a browser (node stand-in page): city, sewer sheet, services sheet, phone and computer size.
- For variety (owner's reference picture of a dense pixel town): people walking on the pavements (as many as the town is big), crop fields on the empty edge of the sheet, a Town square (paving, fountain, benches) and a Pier on water with a moored boat.
- Seasons and weather: a month counter (30 days), winter in Dec-Feb draws the town paler; each day rolls clear, rain or snow (snow mostly in winter, rain in spring and autumn) and it falls over the screen. Snow clearing costs 35 % of road upkeep in winter; homes without gas are a little less happy in winter.
- Loans: the purse page has Loan +10.000 / -10.000, up to 60.000; 1 % of what is owed each month as interest, shown as its own row, with road and service rows.
Left, in order: ring and wide roads (avenue road kind), walking in 3D through one's own city, a yearly budget page, a season line on the top bar.

## Files
data.js (what can be built, words), sim.js (the city, no drawing), plug.js + shelf.js + plug/ (plugins), draw.js, main.js (page, hand, clock), guide.js, audio.js, look.css, demo.js (title city).
Pictures: `_build/bake.py` + `_build/models.py` (voxel models -> city.png, night.png, atlas.js; numpy and Pillow). `_build/shelf.py <folder plugins>`, `_build/demo.js`. Test without a page: `node _test/mayor.js [seed] [level] [days]`.
## Next stages
1. Services with reach: fire, police, clinic, school, waste; what happens without them (fire, crime, illness). Money tighter: a lazy mayor now gets rich; loans, a yearly budget.
2. Traffic that matters: wide roads, one-way, bus stops and lines, then rail; cars that drive from home to work.
3. Disasters (fire, flood, quake, storm), switchable, with repair; weather and seasons.
4. Bigger maps (96, 128) with hills, more than one city on a region sheet; ground kept in pieces instead of one picture; check speed there.
5. Plugins further: roads, animations, `frames winter`, non-square plots, `influence` by kind, levels for zone buildings; a page to browse; more authors, only with a licence or their yes. Our own format = the same JSON.
6. Story layer: mayor's letters, scenarios (a flooded town, a mining town, an island), 3-4 hours of aims.
7. More buildings (each level at least 15 pictures), people on pavements, music.
