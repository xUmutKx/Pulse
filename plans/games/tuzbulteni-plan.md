# The Salt Bulletin / Tuz Bülteni (id tuzbulteni): plan
Example studied: Don't Escape: 4 Days to Survive (morning warning, 12 hours, places on a map, a night that adds up what was done, graded danger, branching people). Nothing of its name, people, text or pictures is used.

## What it is
Derya, a radio fitter, is sent to take down the mast of a closed salt works. A lorry fetches her on day 24. Each dawn the unplugged radio reads the bulletin of that evening's danger. Twelve hours to get ready; the evening adds it up.
Look: a five-ink print on paper (navy, coral, mustard, teal, pale pink): cut shapes, dots for tone, inks a little out of register. All drawn by art.js, no picture files. Fonts League Gothic and Alegreya (OFL).

## Done (stage 1, 2027-01-01)
- Days 1 and 2 of 24, four places (house, yard and pans, siding, pump house), 12 things, a 16 kg bag, things can be left behind, 5 jobs a night.
- Carry-over: jobs stay done; a fallen mast tears words out of the next bulletin, an open barrel costs time, a bad night costs the morning.
- Halil: brought home (one job a day, +10 each night) or sent on (handcar, siding in 15 min). Nazlı arrives on night 2.
- Notebook, three paces, save, export and import, restart the day, sound made in code, guide, Turkish and English, touch, mouse, keys.

## Done (stage 2)
- Days 3 to 6 (hard frost, static, the hollow under the yard, the early lorry), the dormitory as a fifth place, firewood, blankets and rags, Nazlı's choice (stay by the radio or carry each morning). Played through in a headless browser; not tried by hand or on a phone.

## Files
story.js: ITEMS, PLACES, ROAD, DAYS (jobs, night lines, bulletin), SPOTS (acts: m minutes, need, use, give, set, d days, if, after, once, note), NOTES. game.js: clock, panel, travel, night, cards. art.js: PL.<place>(F) draws a place from the flags in S.f; doll() draws people.
To add a day: DAYS[n], acts with d:[n], drawings for the new flags, a branch in morning(), LAST. Save key `tuzbulteni`, v 1; new fields need defaults.

## The long story (24 days, four acts of six)
1. Six days, "Who is speaking": wind, lake, then cold (burst pipes, one stove), static (sound that makes people forget a room; stop every loose metal), a sinkhole opening under the yard, and the lorry that comes too early with the wrong driver.
2. "Who is listening": the works' dormitory and the village across the lake open. People arrive because they heard the bulletin. More mouths, more hands, quarrels; one of them has been keeping the bulletins on tape.
3. "The evening without a bulletin": the radio is silent for three days; the player must read signs (birds, wires, water level) to guess the danger.
4. "On air": Derya finds the studio under the pump house. The voice is hers. The last days are played by writing the bulletins that she heard in act 1: what she says and leaves out changes what those evenings were. The crossed-out marks on the wheel are her own.
Six endings: who leaves with the lorry, whether the mast comes down, whether a last bulletin is read and by whom.
Keep: the voice pauses before r; "Keepers on watch: n" always counts who is in the house; 24 marks on the wheel.

## More developed than the example
Danger with degrees, not only live or die; jobs that last; information itself can be lost; people who take work off you; days 3 on: two dangers to choose between, and a different one of three on each new game; a workbench (joining things); a lantern for going out at night.

## Next stage, in order
1. (done) Days 3 to 6.
2. Random danger for days 3 and 5, workbench, lantern.
3. Act 2 map (village, dyke), six people with their own asks.
4. Acts 3 and 4, endings, aims.
Tests used: jsdom with @napi-rs/canvas (no browser on this machine): both Halil branches, a lost night, save moved out and in, Turkish and English.
