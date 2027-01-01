# Misprint / Dizgi Hatası: going on from here
- `rules.js` is the whole game without drawing; `levels.js` the sheets. After any change to either run `node _test/solve.js --write`: every sheet must print a way, it is kept as `sol` and used by "Show me the way" and the shortest-way mark.
- A new word: `rules.js` (NOUN or PROP, CODE), `words.js` (both languages), for a thing also `DRAW` in `art.js`.
- Pictures: `GD= node _test/pics.js <node_modules with @napi-rs/canvas>` writes cover.jpg and promo/.
- Save key `dizgi`: done {sheet: steps, 0 = was shown}, run {sheet: moves so far}. Sheet ids never change.
