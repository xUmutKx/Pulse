# All Hours / Gece Gündüz (id `gecegunduz`) - plan
Asked: a tower management game in the manner of Project Highrise. Name, rules, tenants, art and text are our own.

**Idea.** One lift, one cellar, 24 hours. By day offices use everything, at night flats do. A house that is let well has somebody awake at every hour. So the choice is never only "what to build" but "who beside whom, and when are they in".
**Look.** A mid-century screen print: flat inks (brick, mustard, teal, cream, ink blue), black plate a hair off, dotted sky, paper grain, rooms cut open like a doll's house. Lettering: Jost (OFL, in the folder). Windows are real holes: the sky and city behind are seen through them.

## Rules in stage 1
1. Tower 12 cells wide, lift and stairs in the middle, 5 cells on each side (rooms of 2, 3 and 5), three cellars. Each floor is bought and lowered by the crane. Permit: 4, 7, 10, then 14 floors, from the landlady's wishes.
2. 13 kinds of room (3 offices, 3 flats, tea house, grocer, barber, cleaners, transformer, pump, lift motor).
3. 34 tenants, each with hours in, loud hours, rent, wants. An empty room gets three applicants, new ones every morning. Shown as a 24-hour dial.
4. Noise counts only when the neighbour (wall, floor, ceiling) is in. Flats mind it more at night.
5. Power and water per hour against what the cellar gives; the ribbon at the bottom shows the whole day. Over the line: lights or taps fail, moods fall.
6. People really walk, take the stairs up to 2 floors, else queue for the one lift. Long waits lower the mood. Mood moves rent; very low for 20 hours and they leave.
7. Six wishes of the landlady (Madame Nezihe) end with the fir on the roof at 10 floors and 16 tenants. Three difficulties, 6 goals, export and import of the save, lesson at the start.

## Known limits of stage 1
No music. Past about 35 tenants one lift and the cellar get tight, and nothing but more motors answers it. One scenario. Not tried on a real phone. Clean/late game balance only tried with the bot.

## Stage 2
- A second lift shaft and express stops; floors that only residents may use; a doorman.
- Rent per tenant (fair, high, favour), leases that end, tenants who ask to move or to grow into the room next door.
- More kinds: clinic, cinema, hotel floor, print shop, rooftop garden, laundry, post room, school, bar that is open at night. 100+ tenants, half of them tied by small stories (the sisters who do not speak, the detective and the lost letters, the consul).
- Events: a lift stuck between floors, a strike, snow, a film crew, a census night.
## Stage 3
- 8 plots, each bending a rule: narrow plot, harbour with fog, a listed front, a building that never closes, a tower over a station. 20+ hours in all.
- Decor and facade choices, weather, seasons, music by time of day, sandbox with its own rules.

## Files (extras/src/arcade/gecegunduz/)
data.js rooms, tenants, wishes, goals; sim.js the house (no drawing, runs in node); art.js inks, rooms, props, people, sky; view.js camera and the sheet; ui.js bar, trays, slips, input, loop; guide.js lesson; sound.js; _test/bot.js plays without a screen: `node _test/bot.js <level> <days> [dumb]`. Saves: `gecegunduz` (also .guide .plus .mute .old); fields missing in an old save must get defaults in Sim.read.
