# Do Come In / Buyurun (id `buyurun`): plan
Task (id). Owner's wish (garbled, as read): one developed management game in the manner of Two Point Hospital, Campus and Museum, plus a ship mode and a hotel mode.

## What it is
An architect's desk. Each house is a model of card and balsa on a green cutting mat, the people are turned wooden pegs, the page is label tape, corrugated card and a steel rule. Humour: sayings taken at their word (butterflies in the stomach, head in the clouds, tongue-tied, trousers on fire), chosen so that they work in both languages. Nothing from Two Point: no names, rooms, illnesses, radio, art.

## What the user asked for, in order (2027-01-01, all very garbled, as read)
1. 04:35: more decoration and variety in everything, placing made easy (drag and drop). DONE, stage 2a.
2. 04:37: NOT one bigger hospital but several hospitals in different regions. DONE, stage 2a.
3. 04:37: a complete pixel art look to choose beside the 3D one. DONE, stage 2b.
4. 04:37: hotel, cruise ship, museum and campus are all to be in it. NOT STARTED, campus first.

## What stands today (stage 2a, pushed 2027-01-01 04:52)
- Five hospitals (REGS in data.js): Old Town, Harbour (people come in waves), Snow Plateau (cold, stoves), Film Lot (looks pay), Desert Fair (heat, water). Each has its own floor shape, complaints, 3 stars, scenery, colour and its own save. Stars of all of them open the next (0, 1, 3, 5, 8) and open rooms and decorations.
- 18 rooms (11 cures, desk, look, listen, tea, toilets, shop, study), 11 complaints, 44 things: 42 in the DECO/ROOMS lists with calm and beauty, on floor, as rug, on walls. Beauty of the whole raises patience and pay; decorations inside a room raise its quality.
- Placing: a strip of cards with pictures (thumbs.webp, made by th.js); pull a card up onto the floor, or tap. It looks for the nearest place that will do and turns by itself. Mouse: follows the pointer, click puts, right button turns. Rooms grow by the corner handle or Wider/Deeper; Move (takes what is inside along), Undo, Sell.
- Save `buyurun` is v2: {at, r:{town:{...}}}; the v1 save is read as Old Town and its rooms shifted to the larger grid (tested).
- Pixel look (px.js, switch on the title, in the menu, key P; kept as `buyurun.px`): a 2D canvas over the 3D one. Every mesh is cut once, at run time, into a sprite (3 tones, 57-colour palette, dark edge; 8 ways for people, 16 for things) and cached; new models need nothing extra. Wide things are sliced by depth so that people pass before and behind them. Walls towards the eye use wallLow/doorLow/outLow. About 1 ms a frame, 0.3 s for the first picture (desktop).
- life.js: 12 questions at the door (EVENTS), pay wishes, worn machines mended by the caretaker, an inspector with grades A-D, a prize every ten days, the till (ledger, loan, upkeep from the first star), a cat, gifts that are put down free, second complaints from star 2, a worker kept in one room, training paid for.
- tune.js: a written tune per country, made with WebAudio (never listened to by a person yet).
- Not there: the other four houses, several floors.

## How it is built
data.js (rooms as letter plans, DECO, REGS, complaints, roles) - sim.js (floor, ways, queues, people; draws nothing) - models.js, models2.js (all meshes, _g3.js) - thumbs.js/webp (pictures of the strip; run th.js again after adding a thing, the order is Object.keys(ROOMS)) - main.js (camera, drawing, page, hands). Visitors follow nextWant().

## Next stages
2d. Hospital, left over: things inside by need, warmth shown, picking a worker up with the finger. Snow is still hard for a bot (59 cured in 16 days, good name 29).
3. Campus: a school year in three terms; courses, lecture rooms by level, pupils with needs (friends, sleep, love, clubs), dormitories, marks, exam week, a feast, open-air grounds.
4. Museum: expeditions from a map bring pieces in crates, pieces want air, damp, light; buzz by neighbours and decoration, guided tours, gift shop, donation boxes, thieves at night, analysis room.
5. Cruise ship: decks, a route with ports and weather, trim, coal and stores, cabins by class, captain's dinner, lifeboat drill; things slide in a storm.
6. Hotel: floors, a lift with its queue, guests who judge by taste, keys, cleaning rounds, breakfast rush, seasons, one odd guest a week.
Before 3: put ROOMS, ROLES, ILLS and nextWant() behind one entry per kind of house; REGS already carries the rest.
7. The town: money and people move between houses; a shared star map; sandbox.
8. Music of our own, sounds per room, speed on a weak phone, both languages read once more.
Promo pictures are of stage 2c; the cover still shows stage 1.

## Testing
A real Chromium with Playwright works (software drawing): serve `extras/src/arcade` and open buyurun/index.html. Tried that way on 2027-01-01: both looks, all four turns, tapping, placing, 16 days by a bot in three countries without an error. Never tried on a real phone: speed, touch feel, sound.
