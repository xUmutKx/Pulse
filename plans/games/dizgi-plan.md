# Misprint / Dizgi Hatası (id `dizgi`) - plan
Asked: a puzzle where pushing words changes the rules. Example looked at from knowledge only (Baba Is You): nothing of it is taken, no name, art, level, text or sound. Order of sheets, words, ornaments, look and the solver are our own.

**World.** A print shop at night. The almanac was set wrong, the lino-cut hare walked off its page. Every level is a sheet on the press; when it is right it is stamped PRINTED.
**Look.** Lino cuts in few inks on cream paper, wooden type, lead slugs, iron furniture, our own slab letters (art.js `GL`). A word in a working line is inked: names black, the pointing hand ochre, properties red.

## Rules that are our own
1. The pointing hand stands for "is", so both languages have the same geometry.
2. Lead slugs: a line or half a line cast in lead cannot be pushed, wooden type can join on to it.
3. Type sinks and melts like things do, so words can be spent.
4. "In print" strip: always shows all that is true just now.
5. Words so far. Names: hare wall stone moon water thorn fire fox. Properties: me end loose solid deep sharp hot wax walks. Marks: hand, &.

## Stage 1 (done, on main 2027-01-01)
12 sheets, each solved by _test/solve.js (7 to 25 steps, kept as `sol`), unlimited undo, restart that can be undone, hint in words, "Show me the way", shortest-way mark, try kept between visits, save as text and file, EN + TR, touch (swipe, arrow pad), mouse, keys, portrait and landscape, sounds, lesson at the start.

## Stage 2: 120 sheets in 8 chapters, 15 each (the 12 of today move into the first ones, ids stay)
January the workshop (push, break, complete) / Flood (deep, spare words) / Hedge (sharp, turning things) / Kiln (hot, wax) / Night shift (walks, the fox, timing) / Twins (&, two bodies) / Erratum (new mark: the dagger = NOT) / Proof and counterproof (two sheets linked by mirror print).
New words: WORD as a name (type itself can be solid, deep, walks), KEY and LOCK, SLIPS, FALLS, FOLLOWS, BLOT (covers a word, silences it), BOTH SIDES (a thing crosses to the facing page).
Chapter map: a real almanac page whose picture fills in with every printed sheet. A short line of story after each; a boss sheet ends each chapter.
Every sheet needs: one idea, a way proven by the solver, a look at the solver's shortest way for short cuts past the idea, a hint. Speed the solver up first (bit boards; about 15 thousand states a second now).
## Stage 3
Sheet editor with codes to share, daily sheet made and proven by the solver, gamepad, music, 40 hard extra sheets, sheets where the picture itself is the lock.

## Files (extras/src/arcade/dizgi/)
rules.js engine; levels.js sheets; words.js both languages; art.js cuts and letters; view.js the sheet; game.js play, pages, save; sound.js; _test/solve.js, _test/pics.js, _test/DEVAM.md. Save key `dizgi`.
