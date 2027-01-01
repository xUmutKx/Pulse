# Zemheri (id zemheri): plan
Owner's wish, as read from garbled words: a town in snow and winter in the manner of Frostpunk, scenarios like its add-ons, a way to make one's own scenario, and picking one person to walk the streets as.
Name: "zemheri" is the Turkish word for the dead of winter. Ours: the heart of the town is a giant copper samovar; coloured woodblock print look, ink contours, hatching, kilim bands, paper tags. Font Vollkorn (OFL, in fonts/). No other game's names, text or art.

## What stage 1 has (really playable)
- sim.js: rules with no page, runs in Node. 54 plots in 3 rings, 6 avenues, coal pit, pines. Warmth by place, samovar with 4 steps, 7 buildings, jobs, food and soup, illness and healer, hope and unrest, 4 council questions with 2 answers each, 3 events (gate, thief, sky), great storm on the last day.
- WEEK (the first week) and winter(o) (own winter: 3-20 days, 12-60 people, cold, stores, storm, events).
- view.js/art.js: canvas 2D, 2.5D. Buildings are planes painted in metres (class Solid, BUILD), cached as sprites. Light is a small multiply picture (lm).
- Street walk: enter()/street()/leave() in game.js: stick or WASD, warmth of one's own, coal sacks to the samovar, talking (saying()), doors.
- Save, goals, difficulty, carry save (_plus.js), guide (guide.js), TR/EN, sound made in code.
- tools/play.js: `node tools/play.js 40 1` plays whole winters with three kinds of bots and checks the ways through the streets.

## Next stages, in order
2. Depth of the town: steel/parts and a workshop with a research tree, samovar pressure and bursting, stores with limits, steam hubs, scouts and a map of the pass (finds, people, ruins), longer main story (about 40 days) with a split into two ways of ruling, more laws with consequences later, 25+ events tied to named people.
3. Scenarios in the manner of the add-ons, each with its own rules and map, own stories: a building site before the cold where the samovar itself is cast and workers may strike; an outpost that lives by trade with a mother town; a broken ground with bridges; a town that must be left in time; a seed house to keep warm; refugees at the wall. Plus an endless winter (calm / hard / builder).
4. Scenario maker: days and temperatures drawn by hand, starting buildings placed on the map, events picked and written by the player, goals, share as text (no account, no server).
5. Street life: insides of houses, tea house, clinic and pit; small jobs by hand (chop, stoke, carry the sick, soup line), day routines, friends and families, quests of named people, snowball games of the children; choices made in the street change the town.
6. Look and sound: more buildings and decorations, people by trade, animals (dogs, sledges), aurora, avalanche; music of our own.
Rules that hold: keep the save name "zemheri" and its v:1 shape (missing fields get a default in Sim.load), no canvas read back, offline, shared `_` files untouched.
