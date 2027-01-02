# yuzyil ("A Century Apart" / "Yüzyıl Arayla"): what is done, what is left
Owner's wish: like We Were Here, two players, 3D, present and future, varied puzzles, about 20 hours but variety before length, playable online from the website at once, phone and PC, push to main as far as it gets. Never force length. Original names, art and story only.

## State on main (2027-01-01 04:32, harbour 55ab472, then a line for browsers without 3D)
Folder `extras/src/arcade/yuzyil`. Two of ten places are live: Lighthouse (fuse seeds ships floor clocks) and Harbour (crane flags manifest ropes basins); ten rooms, three steps each. Rules test (`node _test/logic.js`) passed for all ten. Two browsers on one machine through a fake relay played the five Lighthouse rooms to the end; the Harbour was opened and solved alone, and the way from the first place to the second was checked alone (`cross.mjs`). `duo.mjs` stops at the end page of a place, since it does not press its button: add that, then run the Harbour with two. The site shows the "Under construction" mark.

## Files next to this plan: `yuzyil-wip/`
- `ch03.js`: third place, the Underground, NOT on main. Rules test: lines, grille, dark, chimes pass. **`points` hangs**: its make() searches breadth first over wagon orders up to 500 times; make it cheap by building the order backwards from a legal random play, or cut the search at a few thousand states with fewer wagons. Nobody has looked at any Metro room on screen yet: take pictures of both years, near views, and play it with two browsers before pushing. To add: copy to the game folder and put its script line after ch02.js in index.html.
- Test tools: `srv.sh` (serves the arcade folder on 8123), `relay.mjs` (fake relay 8124), `lib.mjs`, `shot.mjs` and `sh.sh 3 id:step:side:nK` (pictures into /tmp/a.jpg, n0 = first near view), `duo.mjs N` (two browsers through N rooms; SHORT=1 leaves out voice, reload, lost host), `touch.mjs`, `title.mjs`, `cover.mjs`, `promo.mjs`, `reg.py` (registration lines, safe to run again), `push.sh "message"` (own folder plus registration on newest main, no force). Paths inside point to /home/claude/t and /home/claude/pulse; they need npm playwright-core and @sparticuz/chromium.

## How it is built
- core.js t/tt, Rng, Keep; gfx.js renderer and surfaces; props.js `P.*` props, `K.*` controls, `Move.to`; glyph.js signs and papers; sound.js; room.js class Room and player; link.js puzzles registry (RID, CH), G journey state, Link, Voice; story.js ending stub; ui.js; main.js title and loop.
- Side 0 = 2027, side 1 = 2127. Host holds the state J; a guest's move is shown at once and corrected. Raise `WIRE` whenever rules or message format change.
- Puzzle: `RID(id,{name,room,brief,say,more,hint,make(r,step,level),start,act(s,d,who,a) false if refused,won,sol,now(R,d,send),then(R,d,send) -> {sync(s)}})`. Chapter: `CH.push({id,name,about,rooms,snd,room,decor,end})`. Copy the shape of ch01.js and ch02.js. Everything comes from the seed with whole numbers only, so both phones build the same room. Every room needs: information split so that neither side can solve alone, one answer only, a colour-blind way and a silent way.
- Near views: `R.near(g,w,h,{up,z,flat,name})`; for slanted groups give `eye` and `look` in room metres (as at the crane desk), since `up` goes wrong there.
- Talk: typed radio with phrases shown in each player's language, or their own phone call; voice in the game is a direct link only when both agree (then each can see the other's address, and the game says so). Host lets people in; moves go through sealed relays. Alone: one person plays both sides and swaps with Tab or the button.
- Save: localStorage `yuzyil.v1`, settings `yuzyil.set`, text starting `YUZYIL1:`. Never break or clear these.

## Added later: the Underground
Third place now in the game folder: the sorting yard no longer searches for a way (it walks one and asks for the order that came out), a side without a door counts as at the door once the lift is called, and a bare room no longer trips on the missing step lamps. `WIRE` is 2. All five rooms play through alone, pictures of both years look right. NOT tried with two browsers or two phones; near views mostly not looked at.

## Left to make (one mechanism each, no repeats)
3 Metro: in the game; try it with two.
4 Glasshouse: flower breeding by genes; watering pipes split like a chessboard; split minesweeper over beehives; light beam with mirrors; sowing calendar.
5 Museum: statue and its shadow; the one painting both have; mosaic from a turned description; scales with unknown weights; cipher wheel; safe seen cut open; spot the difference.
6 Dam: turbine phases; lights-out split in two; pressure machine; breaker cabinet with a rule book; doors and plates for two.
7 Cinema: film frames in order; coloured spotlights; duet from memory; figure seen from one spot only; semaphore.
8 Observatory: constellations; orrery; wave tuning; spectral lines; logic gates.
9 Deep station: sonar cross bearings; cable permutations; split Mastermind; drifting in a current; rolling cube.
10 Tower: things sent by time capsule; two-dial tuning; torn letters; split nonogram; balance; programming a robot; last machine, choice of endings, and the letters the players wrote to each other (story.js is only a stub).

## Small things seen in Harbour
Ropes 2027: the slip of paper stands half outside the first view on the left. Day floors are a little white. The spyglass view of the ship's flags was not looked at closely.

## Not tried
Two real phones, real public relays, the app's own web view, mobile data. Length is not measured: my guess for the ten rooms is one and a half to three hours for two new players, so 20 hours needs the other places. Measure it with people before writing any number on the site.
