# Interchange / Aktarma (id `aktarma`): plan, stage 1 written 2027-01-01
Folder: extras/src/arcade/aktarma. Asked for (owner, garbled, as read): a mix of Mini Metro and Mini Motorways, many cities, its own look plus a mode with the looks of Pulse Maps. Our own name, art, words and sounds only.

## The idea
One town, two nets on the same paper map. Houses of a colour send people to big buildings of that colour. Streets (tiles, drawn cell by cell) carry cars, which jam. Metro lines (cords with stations) carry many and never jam, but one must get to a station: on foot within 2.45 cells, or by car where a street touches the station (yellow square = interchange). Each person takes what is quickest at that moment (send() in town.js), so good lines empty the streets.
Bridges and tunnels are ONE shared stock ("cross"). Over 6 waiting: a red ring fills; full = the town stops. Each week (64 s) a choice: a hand for streets or a hand for rails.

## Files
cities.js: CITY (shores, woods, names, title-page town), LOOK (paper + story, game, night; colours of the last three from MapThemes.kt), the lettering. town.js: the whole simulation, no picture in it (runs alone in Node for trials; demo() = title town, auto() = a hand that lays streets). draw.js: two big sheets (ground, nets) redrawn only on change, moving things over them; portrait turns the map a quarter. play.js: hand, bars, pages, save (`aktarma`, keep K.v and read old saves). guide.js: lesson. _plus.js: 3 levels, 8 goals, save carried as text.

## Ways to go (stage 1b, 2027-01-01, asked by the owner 04:35)
KIND in town.js; fixed line slots in SLOT (metro 0-4, bus 5-7, metrobus 8, Marmaray 9); MAY says who may stop where; GIFT says which comes new in which week.
- car: streets, jams; its time counts the way back and parking.
- metro (week 1): anywhere, needs a shared bridge/tunnel piece under water. 8 seats.
- bus (week 2): only needs a street, drives in the queue with the cars. 6 seats. Up to 3 lines.
- motorway (week 3): straight piece of 3 to 10 cells over everything, x1.9 speed, cars and buses.
- bicycle (week 4): own narrow paths, no jams, short ways (and to stations), through woods, over water only beside a street.
- metrobus (week 5): own lane on the street, no jams, each cell takes a street tile. 14 seats, one line.
- Marmaray (week 6): own tunnel, 24 seats, very fast, stations 4 cells apart, one line.
- walking: up to 2.45 cells to a stop, 2.75 to the building itself.
"New town with everything at once" on the title page gives all of it in week 1 (S.all).

## Simple start, rewards, opening and ending (stage 1d, asked 04:48)
Two houses, one building, streets only, on a small sheet (CITY.from); edge() opens it week by week (64 s a week) until the whole map in week 8; nothing can be built beyond it. New each week (GIFT): 2 metro, 3 bus, 4 bicycle, 5 motorway and two traffic lights, 6 metrobus, 7 Marmaray. Each week one reward to choose: hands for streets, rails, buses and bicycles, and in odd weeks one that stays (PERK: faster engines, longer metro trains, one more per house, waiting rooms, good shoes). Lights: lamp(), red(); two directions take turns. Speeds 1, 2.5, 5. Opening (intro()), ending with bars for each way (end()). Music (tune()) in layers, each way has its own sound on arrival.
Trial hand now lives 9 to 14 weeks (about 10 to 15 minutes).

## Looks while driving (stage 1e, 2027-01-01)
coach() in draw.js: metro two round-nosed cars, bus on wheels, metrobus with a bellows whose rear follows late (q.sb), Marmaray pointed in three coaches; glass and lamps in front (q.h is the way it goes), red behind, doors light up at a stop, beams in the dark looks. auto4(): four car bodies, chosen by the house, brake lights when standing. ROWS = where the seats are, JOIN = where the joints are. The ground's rim is stretched to the page edge, so the sea never ends in a line. Seen on the live site in a real browser: traffic light, reward page, ending.

## Plays today
Istanbul, endless run until the town stops; 5 building kinds, seven ways to go, rings, changing, stations put into a line, rubbing out, a gift and a choice each week, three levels, 10 goals, pinch/wheel zoom, touch, mouse and keyboard, portrait and landscape, EN/TR, save and go on.

## Next stages
1c. Ways to go, later: ferry (piers on the shore, no tunnel, slow), tram, teleferik over hills, taxi; bus garage, bus stop shelter, bicycle hire; two-deck train. A tap on a line to see who rides it.
1f. Still to deepen: a sound of its own for each way while it drives, not only on arrival; roundabout; a replay of the town's growth in the ending; longer music; rewards for reaching numbers in between.
2. Cities: Ankara (hills, tunnels), İzmir (gulf, ferries), London, Paris, New York, Tokyo, Cairo, Venice-like lagoon... each with ONE rule of its own (ferry, hill, tram, rush hour, snow). A map of the world to choose from, a city opens with a number of arrivals in the one before. Shores drawn by hand from real maps, or cut from Pulse Maps data (OpenStreetMap, credit needed).
3. More hands for the week: roundabout, traffic light, one-way, motorway over everything, second carriage, big station (longer queue), express train. Named town events (match day, bazaar, flood).
4. Modes: endless calm, a daily town (same seed for all), challenges per city, a free builder. Photo of the finished town, replay of its growth.
5. Look: day and night on the paper model, boats and gulls on the strait, weather; music that grows with the net.
6. Balance with people, not with the trial hand: that hand lives 9 to 14 weeks with streets alone, so later weeks should press harder and metro should matter more from week 5 on.
Not done: a real phone.

## Ferry, tram, cable car, seven cities (stage 2a, 2027-01-01)
Ferry (sail(): a search over open water from pier to pier), tram (rails in the street, no jams, cars 22 % slower there: railed()), cable car (one straight rope over everything). SLOT 10-15, always appended, so old saves load. Milestones (MILE) give something small at once. The ending replays the town's growth (replay(); S.lt holds when each street came). Every way hums while it drives (VOICE, hum()) and rings at a stop (chime()); music in three parts with a tune of its own.
cities2.js: Izmir (gulf: no bridges, boats in week 2), Ankara (hills: cars at 42 %, no houses), Erzurum (snow mid week: streets at half speed), Amsterdam (bicycles from day one, own bridges, no motorway), New York (no slanted streets, lights from day one), Tokyo (rush hour x3, longer trains). Each opens with 100 arrivals in the one before. Each has its own order of gifts.
Seen in a real browser in all seven, no errors; the trial hand lives 2.5 to 8.6 weeks with streets alone.

Left: London, Paris, Cairo, a lagoon city; roundabout, taxi, town events, calm and daily modes; balance with people. Not tried: a real phone; nobody has listened to the music.
