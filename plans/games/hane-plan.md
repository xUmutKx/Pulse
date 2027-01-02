# Hane: Under One Roof / Hane: Bir Çatı Altında (id `hane`) - plan
Asked: a life game in the manner of The Sims, playable both as a pixel game and in a modern 3D look (reading of a garbled message). Name, people, art, text, sounds: all our own; no green diamond, no made-up babble, no known names.

**World.** "Hane" is Turkish for household. One street, one door plate per house. You lift the roof off and look after the life inside.
**Look.** Warm hand-painted surfaces, soft-edged furniture, mint fridge, kilim, terracotta and saffron; the page's own parts are enamel door plates and paper tags. Above whom you play flies a bird of folded paper, its colour is the mood.
**Two looks, one house.** `gl.js` draws the same scene two ways: modern 3D, and a pixel look (small picture, outlines, our own 40 colours, fixed slanted view, steps by whole dots). The life inside does not notice the change.
  The pixel look today is made live from the 3D scene, NOT hand-drawn sprites. If the owner wants it truly drawn (they said so about the table games' 2D), stage 2 paints sprites per thing and per pose in `pix.js` over the same `life.js`.

## Stage 1 (done 2027-01-01)
One furnished house and garden, Defne, 6 needs, 23 things to do (each in steps at their real places: fridge, counter, stove, table), a queue that can be taken back, she decides herself when idle, 4 skills, day and night with lamps per room, money from work and pictures, a small daily bill, wishes, clothes, save with export and import, lesson at the start, EN + TR, touch, mouse, keyboard.

## Stage 2a (2027-01-02, done): who she is and how she feels
Every new life draws 3 of 8 traits (Cheerful, Tidy, Night owl, Foodie, Artistic, Sociable, Bookworm, Hard-working) that change how fast needs run down and what some acts give. Feelings with a cause last a while: Well fed (after cooking), Fresh (shower), Had fun (film, dance, game), Well rested (a full night), Glad (a wish), Tired of work, and the bad ones when a need falls under 10 (Starving, Grubby, Lonely, Worn out). Each adds to or takes from the mood and some slow a need; they show under the wishes and are said when they come. Old saves get Cheerful, Artistic, Foodie. Checked with hane-tools/run.js (every action, a week alone).

## Stage 2: a family and a street
- Make a person: face, hair, body, clothes, 3 of 24 traits that change what they like and how they act. Up to 8 in a house; children, old people, cats and dogs.
- Relations: friendship, love, grudge; talks made of little drawn pictures, not babble. Guests, neighbours at the fence, parties. Marriage, birth, growing old (can be switched off).
- Moods with a cause (well fed, cold coffee, a fight), and what each mood makes better or worse.
## Stage 3: build and buy
- Walls, doors, windows, floors, two storeys and a cellar, roof shapes; 250+ things in 8 styles, colours per thing; move, turn, sell. Houses as text to share.
## Stage 4: work and town
- 12 jobs with 8 steps, half of them played (bakery, clinic, workshop, radio); school. 6 lots to visit: café, park, market, ferry, hamam, library. Seasons, holidays, weather, power cuts, leaks, burglars.
- Life goals, a family tree, an album the game fills with its own pictures, long stories over generations.
## Always
Check both looks in every stage; a new game and an old save must both open.

## Files (extras/src/arcade/hane/)
core maths and store · tex surfaces painted on canvases · mesh workbench (box with soft edges, lathe, loft) · stuff furniture and hand things · person body and poses · house walls, garden, `ITEMS` (what stands where), map and way-finding · gl drawing · life needs, `ACT` (everything one can do), the day · ui plates, tags, pages · main camera, hands, frame · guide lesson · sound.
New thing: add to `STUFF`, put it in `ITEMS`, give it an action in `ACT`. Nothing else.
Save key `hane` (v:1), `hane.px`, `hane.snd`, `hane.guide`. `?shot=0..6` shows still scenes for cover (0) and promo pictures.
The cloud browser has no WebGL 2. Pictures and checks come from the repo's own "Website test" run (Chrome in GitHub Actions, input games=hane).

## Left open at the end of stage 1 (2027-01-01 05:00)
- Never tried on a real phone; speed there is not known (two passes, 2048 shadow map, about 150 draws a frame). If slow: shadow 1024, pixel ratio 1.25.
- Tools in briefs/soon/hane-tools: run.js (plays every action and a week without a page, node + @napi-rs/canvas not needed), view.js (software preview, needs @napi-rs/canvas), hane-shots.mjs (picture run in the repo's Website test workflow on a working branch). In tests call Guide.mark('first'), the site keeps saves under its own prefix.
- The cover was taken before the last change of the window glow (now warmer): take `?shot=0` and `?shot=6` again.
- Small: nap is done sitting, one dining chair only is used, lamps have no switch sound.
