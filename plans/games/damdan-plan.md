# Off the Roof / Damdan Düşen (id `damdan`) - plan
Asked: everybody puts a piece on the course, then everybody runs it; very many different things; online with friends at once, and bots. Example looked at: Ultimate Chicken Horse (rules only). Name, town, people, things, words and art are ours.

**World.** Washing day on the roofs of an old neighbourhood. Street animals race from the stair door to a tea table under a parasol. Things come from the junk in the attic: auntie's slipper, gas bottle on a chain, pressure cooker, cat flaps, basket on a rope, carpet-washing soap. Points are socks pinned to a washing line.
**Look.** A cheap street poster printed with five inks that never quite meet (misprint, real halftone dots, paper grain, thick line, Antonio lettering). Everything is drawn in art.js, nothing is loaded but one font. Comic bursts (ŞAP! DAN! FISSS!). Do not drift to felt (heybe has it) or cut paper (karakoc).

## Files
core.js truth (things, maps, physics, hazards, path search), art.js look, sound.js, game.js flow, index.html page and CSS. Save key `damdan`, goals and carrying the save with _plus.js.
Tools without a browser: @napi-rs/canvas with a stub page renders every scene and plays whole matches with bots (kept in (chat folder)/.task-notes/<thread>/tools).

## Round
Box (players + 2 things, one each) -> put it down (50 s, turn, flip) -> run (45 s at most) -> socks. Tea 3 (none if everybody arrives), only one there +2, first +1, each one your thing catches +1, bead +2, last place pity +2. 10, 16 or 26 socks win.

## Stage 1 (done)
14 maps (start, roofs between, tea; each checked by the path search with an empty course), 60 things, 6 animals, 1 to 3 bots at three levels, touch, keyboard, mouse, portrait and landscape, EN + TR, 8 goals. Bots search the real physics for a way and never close the course; some traps they do not notice.

## Stage 2, online (next)
All hazards are a pure function of (course, tick), so only these travel: the offer, who took what, {k,x,y,r,f} of each thing, start tick, and each player's x, y, flags 10 times a second (shown 120 ms late), plus "out by thing n", "tiles n fell", "bead taken", "at the table". Each page decides its own player's fate, host counts socks and plays the bots.
Use _net.js alone (Net.open; _online.js is made for tables). Host lets each one in, names only, no address shown to those who guess codes, direct line only if both say yes, otherwise over relays (positions 5 a second). Nothing about players is kept. A WIRE number of its own.
Also: two on one keyboard, gamepads.

## Stage 3, more
Things up to 60: glue (honey jar) that ties things to baskets and trays, umbrella glide, balloon bunch, seesaw, pigeon flock, hose, washing machine, satellite dish that turns slippers back, clock, ladder, jet of steam, bees, lift, ice seller, firecracker, curtain that hides, banana skin...
Maps, each with its own rule and print colours: Night market (awnings that bounce), Ferry pier (the boat rocks), Cave hotel (wind), Snowed-in village (icy roofs), Building site (crane moves a roof), Carpet shop, Funfair, Bath house (steam hides), Train roofs (moving), Galata stairs (upwards).
Modes: cups of several maps, free play, draw your own course and share it as a text code, house rules (gravity, all slippers, lava wash water). Hats and coats won with socks. Replay of the funniest fall.

## 2027-01-02: maps with rules and inks of their own
Nine maps have a rule in core.js step() (map.rule, a pure function of the tick, so online stays in step): Ferry pier rocks (ground drifts), Night market awnings bounce (a high drop onto a roof throws you up), Downhill runs 18 % faster towards the tea, Washing bridge gusts both ways, Cave hotel wind pushes back, Snowed village roofs are ice, Train roofs move back towards the start, Funfair falls slower, Two towers jump 12 % higher. Each is said once (tip) on its first round and written under its name in the map list. The same nine print their sky with their own inks (SKYS in art.js). The path search still finds a way on every map with an empty course (checked with node).

## Known gaps
Online is in (net.js: host runs the evening, each phone its own animal, up to 5 people); tried with two browser pages through a mock room only. No gamepad, no replay. The new 13 maps share one look and have no rule of their own. Balance measured with bots only.
