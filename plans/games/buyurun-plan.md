# Do Come In / Buyurun (id `buyurun`): plan
Task (id). Owner's wish (garbled, as read): one developed management game in the manner of Two Point Hospital, Campus and Museum, plus a ship mode and a hotel mode.

## What it is
An architect's desk. Each house is a model of card and balsa on a green cutting mat, the people are turned wooden pegs, the page is label tape, corrugated card and a steel rule. Humour: sayings taken at their word (butterflies in the stomach, head in the clouds, tongue-tied, trousers on fire), chosen so that they work in both languages. Nothing from Two Point: no names, rooms, illnesses, radio, art.

## What the user asked for, in order (2027-01-01, all very garbled, as read)
1. 04:35: more decoration and variety in everything, placing made easy (drag and drop). DONE, stage 2a.
2. 04:37: NOT one bigger hospital but several hospitals in different regions. DONE, stage 2a.
3. 04:37: a complete pixel art look to choose beside the 3D one. NOT STARTED.
4. 04:37: hotel, cruise ship, museum and campus are all to be in it. NOT STARTED, one by one after the pixel look.

## What stands today (stage 2a, pushed 2027-01-01 04:52)
- Five hospitals (REGS in data.js): Old Town, Harbour (people come in waves), Snow Plateau (cold, stoves), Film Lot (looks pay), Desert Fair (heat, water). Each has its own floor shape, complaints, 3 stars, scenery, colour and its own save. Stars of all of them open the next (0, 1, 3, 5, 8) and open rooms and decorations.
- 18 rooms (11 cures, desk, look, listen, tea, toilets, shop, study), 11 complaints, 44 things: 42 in the DECO/ROOMS lists with calm and beauty, on floor, as rug, on walls. Beauty of the whole raises patience and pay; decorations inside a room raise its quality.
- Placing: a strip of cards with pictures (thumbs.webp, made by th.js); pull a card up onto the floor, or tap. It looks for the nearest place that will do and turns by itself. Mouse: follows the pointer, click puts, right button turns. Rooms grow by the corner handle or Wider/Deeper; Move (takes what is inside along), Undo, Sell.
- Save `buyurun` is v2: {at, r:{town:{...}}}; the v1 save is read as Old Town and its rooms shifted to the larger grid (tested).
- Not there: pixel look, the other four houses, pay wishes, events, inspections, several floors, music.

## How it is built
data.js (rooms as letter plans, DECO, REGS, complaints, roles) - sim.js (floor, ways, queues, people; draws nothing) - models.js, models2.js (all meshes, _g3.js) - thumbs.js/webp (pictures of the strip; run th.js again after adding a thing, the order is Object.keys(ROOMS)) - main.js (camera, drawing, page, hands). Visitors follow nextWant().

## Next stages
2b. PIXEL LOOK. Real 2D, not another camera: a 2D canvas drawn from sprites. Cheapest good way: draw every model once from a fixed 2:1 angle in four turns in small size with the tools, cut to a shared palette of about 48 colours with a dark outline, save as one atlas png; then touch up the pegs by hand (walk 4 frames, 4 ways, one layer each for body, hair, hat, complaint). main.js needs a second drawHouse() that sorts by depth and uses drawImage; ground() and G3.spot() need 2D twins. Switch in the menu and on the title, kept with the save. No getImageData or toDataURL in the game.
2c. Hospital: things inside by need, warmth, two-step cures, training by choice, pay wishes and quitting, pick a worker up, inspections, a big sneeze day, loans, awards at the year's end. Balance each country by playing it (only run by a bot so far: Snow and Desert lose more people).
3. Campus: a school year in three terms; courses, lecture rooms by level, pupils with needs (friends, sleep, love, clubs), dormitories, marks, exam week, a feast, open-air grounds.
4. Museum: expeditions from a map bring pieces in crates, pieces want air, damp, light; buzz by neighbours and decoration, guided tours, gift shop, donation boxes, thieves at night, analysis room.
5. Cruise ship: decks, a route with ports and weather, trim, coal and stores, cabins by class, captain's dinner, lifeboat drill; things slide in a storm.
6. Hotel: floors, a lift with its queue, guests who judge by taste, keys, cleaning rounds, breakfast rush, seasons, one odd guest a week.
Before 3: put ROOMS, ROLES, ILLS and nextWant() behind one entry per kind of house; REGS already carries the rest.
7. The town: money and people move between houses; a shared star map; sandbox.
8. Music of our own, sounds per room, speed on a weak phone, both languages read once more.
Also: cover and promo pictures still show stage 1; take new ones with p.js (its floor coordinates need +6, +8).

## Testing
No real browser here: tools in (only in the chat's own folder, not in the repo) tools (h2.js + lay.py: jsdom, gl@9.0.0-rc.9, @napi-rs/canvas, pngjs, weasyprint; run with xvfb-run). v.js plays by pressing, c.js measures the economy, p.js makes the pictures, th.js the strip's cards, v2.js tries dragging, moving, sizes, old saves and all five countries. The painter (lay.py) hangs on a full strip on a tall page: cut it to six cards. Never tried on a real phone yet: speed, touch feel and sound are unknown.
