# The Forgery / Sahte Eser (id `sahte`) - plan
Asked (very garbled, read by the coordinator): a hidden traitor game in the manner of Among Us, online and also offline with bots. Name, characters, place, art and text are our own.

**World.** An Anatolian museum at night. The players are exhibits: amphora, clay tablet, bronze stag, marble bust, glazed tile, oil lamp, mosaic, theatre mask, clock, helmet. They do the museum's small jobs before morning. One is a forgery: it smashes others to shards (no blood) and goes in and out through the large paintings. Shards = alarm; gong in the Great Hall = one call a night each. Vote puts one into a crate, a violet lamp shows whether it was real.
**Look.** Painted flat with a dark ink line; real materials (marble, herringbone, Iznik tile, tesserae); brass medals and museum labels as buttons; Cinzel + Alegreya Sans (OFL, in the folder).

## Stage 1 (done, 2027-01-01)
One museum of 9 rooms, 1 forgery, 6/8/10 exhibits, 3 levels of bots, 6 kinds of jobs at 20 places, 2 sabotages (lights, damp air with a 45 s limit), 8 paintings in 3 groups, talk with six things to say, vote, crate. Both sides playable. Spirits finish jobs or skip to the end. EN + TR, touch + mouse + keys, portrait + landscape, goals and save export through `_plus.js`. Bots only tell what they saw (seen/hist/sure in sim.js); they weigh words by trust, catch a wrong room, and the forgery lies. Balance of bot-only nights, exhibits win about: calm 80-90 %, normal 55-75 %, sharp about 50 % (`_test/bal.js`).
Checked: on a software canvas stand-in (`_test/run.js`) whole nights, each job, random presses, both languages; in a real desktop browser on the live site the first pages and walking. NOT tried on a phone yet.

## Stage 2: online
- sim.js holds all rules and no drawing, made for this: the host runs Sim, others send {dir, deed} and get what THEY may see only (never send the role or hidden places of others to a client).
- Use `_net.js` / `_online.js`: room code, host accepts who joins, no IP shown to people who guess codes, no player data kept. Bots fill empty seats.
- Needs a talk timer and a vote timer, quick phrases instead of free chat, a host that leaves, and a rejoin.
## Stage 3: more of it
- Maps: excavation camp, museum ship, palace storerooms, glasshouse. Each with its own jobs and sabotage.
- 2 forgeries at 9+; roles: restorer (mends one), night watch (lantern, longer sight), appraiser (one test), apprentice forger; forger kinds: copyist (takes another's look), mute.
- 20+ kinds of jobs, long jobs in two rooms, cameras in the Clock Room, doors that lock.
- A story run of nights with a case file (single player), dress-up for exhibits, house rules, replay map after the night, music per map.
- Bots with characters (the liar, the quiet one, the accuser), lines that depend on who speaks.
## Files
sim.js rules and bots; art.js all drawing; jobs.js the hand jobs; sound.js; game.js pages, controls, light, talk; _test/. Save key `sahte` (+ `sahte.plus`).

## 2027-01-02: three new jobs
Fill the oil lamp (hold the jug, let go between two marks; over the top it spills and starts again), Turn the tiles (3x3 Iznik tiles, tap to turn until the pattern meets), Polish the helmet (rub until the bar is full). Six new places: Great Hall (lamp, helmet), Tile Room, Picture Gallery, Stone Court, Workshop; the Great Hall had no job before. SPOTS only grew at the end, old indices kept. _test/jobs.js plays lamp and tiles; the page stand-in grows about 45 MB a frame, so run parts of it alone.
