# Do Come In / Buyurun (id `buyurun`): plan
Task (id). Owner's wish (garbled, as read): one developed management game in the manner of Two Point Hospital, Campus and Museum, plus a ship mode and a hotel mode.

## What it is
An architect's desk. Each house is a model of card and balsa on a green cutting mat, the people are turned wooden pegs, the page is label tape, corrugated card and a steel rule. Humour: sayings taken at their word (butterflies in the stomach, head in the clouds, tongue-tied, trousers on fire), chosen so that they work in both languages. Nothing from Two Point: no names, rooms, illnesses, radio, art.

## What the user asked for, in order (2027-01-01, all very garbled, as read)
1. 04:35: more decoration and variety in everything, placing made easy (drag and drop). DONE, stage 2a.
2. 04:37: NOT one bigger hospital but several hospitals in different regions. DONE, stage 2a.
3. 04:37: a complete pixel art look to choose beside the 3D one. DONE, stage 2b.
4. 04:37: hotel, cruise ship, museum and campus are all to be in it. NOT STARTED, campus first.

## The other four houses (2027-01-02)
`houses.js` and `models6.js`: campus, museum, ship, hotel, one place each on the same floor engine; medical rooms and things are hidden there. Each has 2 first rooms, 6 to 9 rooms for wishes, its own staff names, events and jobs. Card pictures added to thumbs.webp. Still open: their own rules (term and marks, expeditions, route and ports, keys and cleaning rounds).

Since then (2027-01-02): five places (restaurant added); rooms drawn by finger; queues in lines; workers carried and dragged off the hiring list; ship with `decks` in REGS, stairs and engines placed by `welcome()`, hull drawn from the deck rects in land.js; pixel look is `pixel()` in main.js (coarse canvas), key `buyurun.px`.

## What stands today (stage 2a, pushed 2027-01-01 04:52)
- Five hospitals (REGS in data.js): Old Town, Harbour (people come in waves), Snow Plateau (cold, stoves), Film Lot (looks pay), Desert Fair (heat, water). Each has its own floor shape, complaints, 3 stars, scenery, colour and its own save. Stars of all of them open the next (0, 1, 3, 5, 8) and open rooms and decorations.
- 18 rooms (11 cures, desk, look, listen, tea, toilets, shop, study), 11 complaints, 44 things: 42 in the DECO/ROOMS lists with calm and beauty, on floor, as rug, on walls. Beauty of the whole raises patience and pay; decorations inside a room raise its quality.
- Placing: a strip of cards with pictures (thumbs.webp, made by th.js); pull a card up onto the floor, or tap. It looks for the nearest place that will do and turns by itself. Mouse: follows the pointer, click puts, right button turns. Rooms grow by the corner handle or Wider/Deeper; Move (takes what is inside along), Undo, Sell.
- Save `buyurun` is v2: {at, r:{town:{...}}}; the v1 save is read as Old Town and its rooms shifted to the larger grid (tested).
- Pixel look (px.js, switch on the title, in the menu, key P; kept as `buyurun.px`): a 2D canvas over the 3D one. Every mesh is cut once, at run time, into a sprite (3 tones, 57-colour palette, dark edge; 8 ways for people, 16 for things) and cached; new models need nothing extra. Wide things are sliced by depth so that people pass before and behind them. Walls towards the eye use wallLow/doorLow/outLow. About 1 ms a frame, 0.3 s for the first picture (desktop).
- life.js: 12 questions at the door (EVENTS), pay wishes, worn machines mended by the caretaker, an inspector with grades A-D, a prize every ten days, the till (ledger, loan, upkeep from the first star), a cat, gifts that are put down free, second complaints from star 2, a worker kept in one room, training paid for.
- tune.js: a written tune per country, made with WebAudio (never listened to by a person yet).
- Not there: the other four houses, several floors.

## Stage 3: what stands now (this part wins over anything older above)
- English name Front Desk; id, folder and save key stay `buyurun`. The pixel look is gone: everything is 3D.
- Rooms are drawn by the player: a rectangle pulled over the floor (least size `MINI`, at most 14), corner handle, door button. `HEART` holds the machine of a room and its must-have things; a room without them does not work (`r.lack`). Things give points, five stars (`STEP5`, `starR`). Walls: paint, glass, wood, tiles in ten colours; eight floors.
- Blocks (`BLK`, works.js): main, north, west, east, each up to five floors (`S.bf`), joined by passages (`LINK`). Blocks, floors and rooms take time to build (`S.bw`, `r.mk`). Lift with a moving cabin, stairs with two flights.
- Eight places, each with its own ground (land.js) and rules (`mech` in REGS, code in works.js): Old Town; Harbour: medicine, infection; Snow Plateau: power, storms; Film City: press, suites; Mine: blood, field team, power; Desert: sandstorm, medicine, blood; Festival: line-up, field team, infection; Coral Island: sun and batteries, medicine, storms, suites.
- Emergency room with an ambulance, calls from the country flown by hand (helicopter; seaplane on the island), pharmacy that serves through its front wall, upkeep board with service of machines.
- The interface is made of things from a ward, flat: wristband, clipboard, door plates, chart paper, lift panel. Each next house gets its own set (the hotel: keys and brass).

## How it is built
data.js (rooms, HEART, things, REGS) - sim.js (floor, ways, queues, people) - life.js (events, jobs, inspector) - works.js (blocks, power, stock, infection, weather, press, stages, team, walls) - models*.js - thumbs.js/webp (pictures of the strip, in the order of ROOMS; made again after adding a thing) - land.js (ground, flight) - scene.js (drawing) - main.js (page, hands).

## Next stages
2d. Hospital, left over: warmth shown, picking a worker up with the finger, skybridges with a look of their own. A bot reaches one to three stars in 16 days; Snow, Festival and Coral Island are the hard ones (good name near 0 to 50).
3. Campus: a school year in three terms; courses, lecture rooms by level, pupils with needs (friends, sleep, love, clubs), dormitories, marks, exam week, a feast, open-air grounds.
4. Museum: expeditions from a map bring pieces in crates, pieces want air, damp, light; buzz by neighbours and decoration, guided tours, gift shop, donation boxes, thieves at night, analysis room.
5. Cruise ship: decks, a route with ports and weather, trim, coal and stores, cabins by class, captain's dinner, lifeboat drill; things slide in a storm.
6. Hotel: floors, a lift with its queue, guests who judge by taste, keys, cleaning rounds, breakfast rush, seasons, one odd guest a week.
Before 3: put ROOMS, ROLES, ILLS and nextWant() behind one entry per kind of house; REGS already carries the rest.
7. The town: money and people move between houses; a shared star map; sandbox.
8. Music of our own, sounds per room, speed on a weak phone, both languages read once more.
Cover and promo pictures are of stage 3.

## Testing
Chromium with Playwright, software drawing: all eight places, 16 days by a bot in each without an error; drawing, furnishing, moving a room, flight, blocks, stairs, lift; screens 390x800, 800x360, 900x420, 1100x640. Never tried on a real phone (about 600 thousand triangles in a full view: speed must be looked at), with a gamepad, or by ear.
