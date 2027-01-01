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

## Owner's ask 2027-01-01 (next, not started): deeper like a TheoTown-kind city builder, our own game
Asked (voice, garbled, as read): roads with a ring road; utilities: sewers (canalization), solar and wind (there), power lines, street lights, natural gas, water; more building kinds (houses, apartments, parks and so on); and walking about inside one's own city in 3D, like the 3D street game made before.
Order to do it in: 1. ring and wide roads, street lights along roads (night view), 2. sewer and gas as two more networks beside power and water, with their own sheets, plants and needs for levels, 3. more buildings per level (at least 15 pictures each), 4. walking in 3D: a first-person view built from the sim's map (plots, roads, buildings as boxes with the atlas colours), entered from a button, on phone and computer.
Nothing of TheoTown is copied (no art, names, numbers); the plugin shelf stays as it is.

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
