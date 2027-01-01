# Stitch by Stitch / İlmek İlmek (ilmek). Plan. Stage 1 is on main.
Kind: cards stacked on a cloth in real time (kin of Stacklands, nothing of it copied). What its players miss there is depth after a few hours and a way to automate; stages 2 and 3 answer that.
Look: felt patches, satin stitch, linen, pinking shears for living things, woven name tapes. All drawn in code (art.js, a list of [colour, outline, angle of thread] per picture). Font Baloo 2 (OFL).
Files: kit.js (canvas kit: text, buttons, sound, save), art.js, data.js (CARD, MAKE recipes, PACK bundles, WISH lessons), game.js. Save key `ilmek`, never rename; missing fields get defaults.
Today: 22 cards, 16 recipes, 3 bundles, sell pocket, days with dusk meals, moths every third night, needle for a fighter, houses and new people, wishes that teach, book of recipes, pause and double speed, drag, pinch, wheel, keyboard, save carry, one goal: the first square.
Stage 2: pull a thread from a working pile to another pile, so that what it makes goes there by itself; cellar, traps, four trades with their own faces; weather; second and third square (Harbour: fish, salt, boats; Forest: dyes, fox, charcoal). About 60 cards.
Stage 3: all nine squares joined as one quilt you can walk over; boss of each square (the Snipper: a pair of scissors that cuts piles in two); story told on the back of the cloth; goals, difficulty choice (calm: no moths), 150+ cards.
Known: balance was tried only with a bot (it finished the square on day 4 in one run of several, other runs starved or were still going); no play in a real browser or phone yet.
Tools: ilmek-tools/ (run.js runs a game without a browser on @napi-rs/canvas, needs the merged fonts made by mf.py; bot.js plays ilmek; kt.js weighs kibrit's cards; p1.js and p2.js make cover and promo pictures).
Note: the loop game is kilim (another thread), not this one.
