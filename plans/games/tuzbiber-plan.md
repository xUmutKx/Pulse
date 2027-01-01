# Pinch & Dash / Tuz Biber (id `tuzbiber`) - plan
Asked: a kitchen rush game in the manner of Overcooked, looking as good as it, online with friends and alone offline. Names, art, text, music: our own.

**World.** Everybody in the galley came out of a kiln: the cooks are a salt shaker (Tuz / Salt, white and cobalt, silver cap) and a pepper shaker (Biber / Pepper, dark glaze, brass cap, moustache). Dash throws grains of salt or pepper. A gull in a bow tie waits at the hatch and flies every dish away.
**Look.** Sunny, round, glazed: tiled floor with flowers, teal cupboards, copper, wood, sea all round. 3D with the shared `_g3.js` and `_fig.js`, everything built in code (mesh.js). Page: clay tickets on a brass rail, Grandstander font (OFL, in the folder).
**Our own rule.** The place moves by a reason one can see. Ferry: a bell, then she leans and the trolley between the two halves rolls, so the passage changes ends; loose things slide too.

## Files
sim.js rules, no page, runs in Node (`Sim`, and `Helper` = a cook that knows its work) | mesh.js things | scene.js picture and camera | ui.js tickets, sheets, teacher, signs | icons.js, sound.js, save.js, main.js input and time | _test/bot.js plays rounds.
`?shot=seconds&ui=0&name=1&fire=1&cam=x,y,z,pitch,yaw&seed=&t=` holds a real scene still, for covers and promo pictures.
Save key `tuzbiber` (v 1): best and stars by difficulty, lesson, settings.

## Stage 1 (done, this is what plays today)
One kitchen (ferry), one player with two cooks (swap), 3 dishes (salad, fish in bread, tomato soup), chop, pot, pan, plates, washing, throw, dash, fire and bottle, order of service gives x2..x4, 3 minutes, 3 difficulties, 3 stars, lesson that follows what the player does, EN + TR, keys, touch, mouse (tap a counter: the cook walks there and does it), game pad, save out and in.

## Pictures and test
Copy _test/shots.mjs over scripts/gamestest.mjs on the branch `tuzbiber-shots`, start the workflow "Website test" on that branch with games=tuzbiber; the pictures come to the branch `site-shots` as tz-*.png (about 2.5 minutes). Arranged moments are in _test/stages.js. Not tried yet on a real phone: smoothness, sound and touch there are unknown.

## Stage 2
- Helper as a third choice beside swapping: "the other one cooks by itself" (Helper in sim.js already cooks whole rounds; give it slips and a level of skill).
- Two on one keyboard / two pads. Online 2 to 4 through `_net.js` and `_online.js`: host runs Sim, guests send way and presses, host sends state 15 times a second; seeds and ids are already in Sim. Two more cooks: Sumak (cruet, sumac red) and Kekik (jar, green).
- Kitchens as data (DECK, MODES.lean and a `mover` of their own), 6 crossings of 5 rounds each, map = a tray with the ports on it:
  1 Ferry (trolley). 2 Tram: two cars, the coupling opens in curves. 3 Hamam: steam hides, hot stone is the stove, floor slips. 4 Balloon picnic: two baskets that rise and sink, throw across. 5 Salt mine: the lamp goes round, belts carry. 6 Wedding in the street: guests dance through the kitchen in a line.
- 16 dishes, at most 4 a kitchen, each new kitchen teaches one new tool: oven (pide), mixer (ayran), grill (kebab), griddle with a flip (gözleme), fryer, mould (baklava in layers).
## Stage 3
Story in short scenes between crossings (why the big cauldron of the palace has no cook), a boss feast at each port, endless night shift, goals, hats and glazes for the cooks, daily kitchen from the date.
## Watch out
Same counter heights and U=2 everywhere; portrait turns the camera a quarter (Scene.fit), nothing tall on the near sides (+x, +z). Star limits come from _test/bot.js (two helpers about 650 on normal).

## First thing next time
The last run of "Website test" on `tuzbiber-shots` (started 04:58 local, 1 Jan) held the latest layout: tickets in a column on a low phone, teacher beside the ticket in portrait, "&" clear of "Dash", brighter caps. If its log says "all ok", look at the tz-*.png it made and put them over cover.jpg and promo/1..5.jpg: the ones there now are from the run before (a white square on a counter, site buttons in picture 2 and 5).
