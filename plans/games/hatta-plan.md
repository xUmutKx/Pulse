# Stay on the Line / Hatta Kalın (id: hatta): plan
Emergency operator on the map of a real city. Example games looked at: 911 Operator and 112 Operator (Jutsu Games) store pages only. Nothing of theirs is used: name, words, calls, look are our own.
Own look: a folded paper map under a desk lamp at night, painted steel console, torn call slips, wax pencil rings, enamel vehicles. All UI is drawn on one canvas.

## Stage 1 (done, main 01403669, 2027-01-01), marked "Under construction"
- extras/src/arcade/hatta: map.js (tiles, streets graph, A*), helsinki.js (offline district), art.js (all drawing), calls.js (12 calls + 10 radio reports, EN/TR), game.js (shift, UI, input), guide.js (first night lesson), fonts (OFL), cover.jpg, promo/1-5.
- Map: same source as Pulse Maps' CityTiles.kt: tiles.openfreemap.org/planet, level 14, 3x3 tiles round the city's middle, kept with the Cache API ("hatta-map-1"). Streets are cut where they cross; the largest connected piece is driven. Real hospitals, police and fire stations come from the map's poi layer; where there are none, own posts.
- Cities: Kadıköy, Beyoğlu, Kızılay, Konak (fetched once), Helsinki centre (in the game, from OpenStreetMap, ODbL). Attribution must stay on the map.
- Play: 3 lines ring; ask place / state, give advice (right buys time, wrong costs), send from 8 vehicles (2 ambulances, medic bike, 2 cars, police bike, engine, ladder). Events get worse, then are lost. Ambulance takes the patient to hospital. Report of 14 events, 5 stamps, best per city, 6 goals, 3 levels, save text (Plus).
- Save: localStorage 'hatta' {v:1,n,best{city},city,mute}, hatta.plus, hatta.guide. Keep these names.

## Added after stage 1 (deeper play)
- Switchboard: a caller can be put on hold (button or another line, key H) and loses patience there; second callers about an event already on the board (merge them, never promise a crew that has not set out).
- Crews tire and rest; weather per shift (rain, match night, storm) slows roads and brings three reports at once.
- Station garage: the night's pay buys a third ambulance, fourth patrol, second engine, fourth line, workshop, rest room, two courses. Save adds money and own{}.

## Next stages
2. 911 as a game of its own: US cities (grid streets), separate look of the desk and phone, separate services (city police, sheriff, fire with paramedics), own call list and rules; 112 keeps one number for all (add gendarmerie, coast guard, forest fire crew by city).
3. Fleet screen: 25+ vehicles with crews, equipment, buying, garages on the map, helicopters and boats where there is water.
4. Any city: search box, size choice, list of kept cities with delete; then hand over from Pulse Maps ("play here") in the app.
5. Career: weeks, a story told by calls that come back, chief's letters, districts that differ (harbour, old town, offices by hour), weather, traffic by hour, big events (flood, blackout, quake, match night).
6. Calls: 150+ with voices (own sounds), callers who do not know the address (landmarks), silent calls, several calls for one event, languages.
7. Shift saved in the middle; balance and speed on a weak phone; landscape and PC keys list.

## Known limits
- Tried in Node with jsdom (this container may start no browser) and on the live site; not on a real phone.
- openfreemap is blocked in this container; the reader was tried with tiles written by a tool, then on the live site.
- Medical advice in calls follows common public first aid advice; have each new one checked again.
Notes and rig: (only in the chat's own folder, not in the repo) 
## State at the stop (2027-01-01 05:00)
- Live page https://xumutkx.github.io/Pulse/hatta/ opened Kadıköy with real streets, hospitals, police and fire stations; first call, address and the lesson worked there. Beyoğlu, Kızılay, Konak not opened yet.
- To look at first: pale stripes in the sea where two map tiles meet. The fix (nonzero fill, shore drawn apart) is in main 01403669 and on the site's branch, but the last live look still showed them, probably the browser's ten minute copy of map.js. Look again.
- On the site the "All games / full screen / install" buttons lie over the open events list on a wide screen.
- Push only through tools/gate.sh (tests first): one push without it broke the start for about a minute.
- Turkish cover: briefs/soon/hatta-cover-tr.jpg.

## 2027-01-02: more calls, longer nights
Calls: 10 with talk + 2 with none became 18 + 4 (deep cut, bee sting, low sugar, basement flood, smoke in the corridor, baby coming, a man on the road, face drooping; a cat up a tree, a joke call). Radio: 10 became 16 (boat, parked car, shoplifter, cold man on a bench, water main, fireworks). First aid stays with common public advice. From the fourth night a shift holds 9 calls, 2 with none and 8 over the radio (was 7, 1, 6).
