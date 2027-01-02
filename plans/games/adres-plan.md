# An Address / Bir Adres (id `adres`) - plan
Asked (garbled, as read): a game about living on the street and getting back on one's feet, in the manner of CHANGE: A Homeless Survival Experience, but longer. All names, art and text are our own. The people in it are treated with respect: no jokes about them, nobody dies on the pavement, no stealing or drinking as a "perk".

**Idea.** Deniz painted signs for twenty years; half of the door numbers on Shipyard Hill (Tersane Yokuşu) are in Deniz's hand, and none of them is Deniz's any more. Everything asks for an address: card, job, bed, post. The whole game is the way to a door with a number that Deniz paints.
Deniz is never called "he" or "she" in the English text.
**Look.** A street cut out of cardboard: flutes on the cut edges, tape, brads, coloured cellophane windows lit from behind, sun/moon/stars on strings, people as pinned paper puppets, letters as brush strokes. Night = multiply, then the light layer. Nothing is a picture file.

**Look, 2027-01-01 (owner's ask).** The street is drawn small and laid on the screen with hard pixels (PX in game.js), the camera stands further back, and the street is dark: a sheet of dark with holes burnt out only where light falls (lamps, lit windows, the barrel fire, the van, a little round Deniz; a pale moon wash over the roofs) (shade() in game.js).

## Our own rules
1. Cardboard is money AND bed: 3 kg kept back is a warmer night.
2. Being known: three regulars (Ece, Cemal the postman, Halil Bey) pass at their hours; a greeting a day opens something (gloves, a letter, work).
3. The brush: hold to draw a stroke, let go at the dot. Good boards bring the next job.
4. The sign one sits with is lettered by hand; the words chosen change who stops.
5. Bread on the hook (askıda ekmek): take one, and later hang one.

## Stage 1 (done, on main)
Three days (clear, rain, snow), 12 places, 5 needs, 3 sleeping places, 2 brush jobs, dog Somun, 11 characters, 8 goals, 3 difficulties, lesson, save and carry, EN + TR, touch/mouse/keyboard, portrait/landscape. Aim: a new identity card on day 3 before 17:00. Ends at the form with the address line empty (three answers). About 10-20 minutes (a bot that reads nothing needed 5 to 6).
## Stage 2: the winter (aim 6+ hours)
- Done so far: days 4 to 10 (card, library as postal address, account and 400 ₺ goal, bed list and night shelter, paid sorting at the depot, week summary). Checked by a script in a headless browser; not played by hand or on a phone.
- Days 4 to 40, weeks with a goal each: bank account, a bed on the list, a phone, first steady work, deposit.
- Second street: harbour (day labour, fish hall, ferry waiting room) and the hill (clinic, school wall to paint, flats). Map between them by tram.
- Jobs with their own hands-on play: lettering whole words in other alphabets of brush, dish room, harbour crates, night guard, snow clearing. Skills by doing and by library books.
- Yusuf, Hacer, Rıza, Nergis, Makbule, Cavit, Sevim each with a story of 5 to 7 meetings; the letters from Naz.
- 60+ small events by weather, hour and place; illness and a clinic that helps; clothing that wears; a locker.
- The bed shelter: rules, a list, neighbours. Winter storm week as the middle of the story.
## Stage 3: the door
- Five ways to a door (workshop of one's own, room over the tea house, the co-op Yusuf starts, Naz's town, staying and running the night kitchen), each with a last sign to paint: one's own number. 8+ endings in all.
- Four more people to play, each with another trade, another need and another beginning. A free winter mode without an end. Music, more sound.

## Files (extras/src/arcade/adres/)
art.js sheets, cuts, tape, brush alphabet (LET); people.js WHO, head/bust/puppet/dog; city.js FRONT, PLACES, BINS, props; town.js rules of needs, cards of every place, regulars, the night; game.js engine, sky, HUD, cards, brush play, form, title, input, sound; guide.js lesson. Save key `adres` ({s: the run, m: settings}), `adres.plus`, `adres.guide`. S.v = 1: read old saves with defaults (start()).
Fonts: Shantell Sans, OFL, licence in fonts/.
Test tools (Node, jsdom + @napi-rs/canvas; real pictures without a browser): .task-notes/(id)/tools/ (h.js opens the game, bot.js plays the three days, s3.js lesson/save/card fit, promo.js cover and promo).
