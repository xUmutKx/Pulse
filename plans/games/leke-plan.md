# Blot: The Spoiled Atlas / Leke: Bozulan Atlas (id: leke)
In the manner of a world map outbreak strategy game, with a world of its own: a drop of LIVING INK falls on an antique atlas and seeps through its pages. People get stained fingers, write in their sleep, fade into a grey sleep (never death, never a real illness, no medical detail). The world answers with the Blotting House and its powder. Look: engraved, hand-tinted atlas sheet; indigo and violet ink blots with veins; rust when people fade; paper slips and a swatch book; fonts Fondamento and Alegreya. No other game's names, art or text.
Own twist on the win: every land must be stained before the powder is ready. Fading is a tool with a price: sleepers pass nothing on, but make no powder either.

## Here now (stage 1, on main)
- extras/src/arcade/leke: core.js (rules, no page), view.js (canvas map), main.js (pages, clock, hands), icons.js, sound.js, guide.js, style.css, map.js + map.webp + blots.webp + paper.webp (baked).
- 57 lands from Natural Earth (public domain), 75 sea lanes and 37 air routes; weather, wealth and harbours matter; lands shut harbours, airships, borders by stage.
- One kind (Ink), 18 changes in three branches, 7 world events, drops and powder sacks to touch, three difficulties, 6 goals, save and carry, guide, Turkish and English, touch, mouse, keys.
- "Under construction" mark on the title page.
Save: localStorage `leke` (v:1), `leke.opt`, `leke.plus`, `leke.guide`. Never rename; give missing fields a default.

## Added
- Five kinds (ink, mould, rime, paper moths, rust), each with its own rule and stain colour; six atlases (scenarios) with a star for each pair won. Save adds k, sc.

## Next stages
2. More kinds, each with its own rule and its own stain on the map:
   Mould (slow, hides in wet lands until you wake it), Moths (fly in swarms you steer by hand, eat holes in the sheet), Frost (loves cold lands, moves with the seasons), Hum (a tune: spreads by big cities and theatres, silence stops it), Mirror (swaps two lands), Rust (spreads through rails and machines), Dream (only at night: day and night pass over the map), Vines (grow along borders, roots must stay joined), Clockwork (you wind up carriers and send them).
3. Crossbreeds: two changes together open a hidden third. Notebook of found ones.
4. The other side: play the Blotting House. Post clerks, quarantine lanes, keep the trust of the lands, find where the first drop fell.
5. Scenarios (20 or more): a world with no ships, one long winter, paperless world, two inks at war, an old map with other borders, the world already on guard, islands only, a year of fairs, and so on. Each with stars.
6. A story of 10 to 12 atlases with short letters between them; seals that change the start; daily atlas with the same seed for everyone.
7. Living answer: named lands' leaders with a habit each, news page one can open, chart of the spread at the end, research ships one can see and delay.
8. Two at one table: two inks on one map, one screen.
Polish: closer map pictures for big zoom (second, sharper sheet for Europe and Asia), moving fold light, more beasts at the margins, music.

## How to work on it
Tools are in (only in the chat's own folder, not in the repo) tools: geo.py, regions.py, bake.py, data.py, paper.py rebuild the map from Natural Earth ne_50m_admin_0_countries.geojson (needs shapely, scipy, pillow); bal.js <game folder> plays hundreds of games in a second for the balance; run.js + t1/t2/t3.js draw the real map code without a browser (npm jsdom, @napi-rs/canvas).
Balance today (bot, 12 games each): a careful plan wins 10 of 12 on Calm, 8 on Normal, 1 on Hard; buying the loud marks first always loses; buying nothing always loses. A game is 350 to 600 days: 5 to 7 minutes at normal speed.
