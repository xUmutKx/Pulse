# Jelly Pasture / Pelte Yaylası (id: pelte)
First person 3D slime farm on a mountain pasture (Slime Rancher is only the example: walk, pull in, feed, gather, sell, grow). Own name, creatures, words, art. Look: painted highland meadow, felt and kilim boards, jellies one can look into. Words: jelly = pelte, bead = boncuk, bellows = körük, pen = ağıl, bed = bostan, trader = çerçi, cross = kırma.

## Where it is: extras/src/arcade/pelte/ (own WebGL2 engine, no library)
core (sums, noise, save key `pelte.save`, options `pelte.opt`) · data (KIND, FOOD, COST, UPS, GOALS, prices) · world (height function, zones, what stands where, food spots) · models (all meshes) · gl (shaders, batches, shadow, day light) · play (ALL rules, no drawing, runs in node) · audio · ui (icons, boards) · guide · main (input, scene of each frame, `?scene=1..6` promo scenes, `?nogl` page without 3D).
Fonts: Grandstander, OFL. Tests in _test: bot.js (plays the loop in node), dom.js [en|tr] [scene] (whole page with a stand-in), shot.js (real pictures with npm gl@10.0.0-rc.4 + Xvfb), cover.js.

## Plays today (first stage)
One valley, five grounds (Fold, Bell Meadow, Bramble Wood, Ember Terrace, Glass Tarn), day and night. Six kinds (Honeydrop, Fernling, Thistlepuff, Cinder, Rime, Moonlet at night) and 15 two-kind crosses. Six foods that grow wild. Bellows with four sacks: pull, blow, gust. Six plots: pen (tall fence, feeder) or garden bed. Trader with daily prices that drop as you sell. House: three upgrades, sleep. Ten goals, book, guide, save, export and import. Touch, mouse and keyboard, gamepad. English and Turkish.

## Next stages, in order
2. Variety: 14 more kinds (each with its own behaviour, not only a colour: one that hides, one that floats, one that steals beads, one that only comes in rain), 8 foods plus hens-like small animals for meat eaters, favourite food shown by trying, golden jellies that run away. What happens when a cross eats a third kind's bead: a dark one that eats others; water or light drives it off.
3. Land: three more valleys behind gates (cave with glow moss, windy ridge, drowned village), opened by feeding sleeping giant jellies; keys, shortcuts, hidden chests, weather (rain, wind, snow).
4. Farm: net roof, bead tray, shade, pond pen, music box, barn for storage, hens' coop; a second farm corner; decorations and colours; neighbours with small orders and stories (at least 6 people, drawn and written).
5. Tools: water skin, lamp, glider cloak, workbench with recipes from beads and found things.
6. Long run: 40+ goals, story of who kept the pasture before, 15 hours without padding; levels Calm / Normal / Hard; photo mode; its own icon.

## Known gaps
Seen only as drawn pictures and in the page test, never on a real phone: frame rate there is unknown (it lowers its own sharpness and grass when slow). No gamepad test. Without WebGL 2 it only says so. Stumps of behaviour: all kinds hop alike, apart from height.

## 2027-01-02: costumes, dancing, the pasture run
- Costumes after animals (data.js SKINS, models.js c*): cat, dog, bunny, bear, fox (ears and tail), frog eyes, bee wings, firefly lantern. Bought in the House (120-300 coins); each one is put on a kind and then every jelly of that kind in a pen wears it (S.skins, S.wear).
- Dancing: a happy jelly in a pen dances now and then by itself; "Make them dance" on a pen's board makes all of them dance for about five seconds, with notes in the air.
- The pasture run (House > Run): seven gates round the valley on foot against the clock (GATES), timer and gate in the goal bar, 40 coins, 80 for a new best. Bot in node: all seven gates in 39 s from the Fold.
- Seen in the real renderer (_test/shot.js with a scene set in code): frog eyes, firefly lantern and cat ears on penned jellies.
Not done from Roket's list: "haritayı pixle" (not sure what is meant), and the things lying on top of each other (not found yet).

## 2027-01-02
- 8 hayvan kostümü, dans, yedi kapılı koşu.
- Elmalar ağacın tacının altına asıldı, havada duran kalmadı.
- Ayarlar'da "Pikselli görüntü": düşük çözünürlük ve keskin pikseller.
- Harita büyüdü: dağ halkası 40 m dışarı kaydı, arada yeni çayır (koru, elma ağaçları, kaya, çiçek, böğürtlen).
- Dış çayırda dört yeni bölge: Kum Tepeleri (kaktüs), Pembe Koru (pembe ağaçlar), Kırağı Tepesi (kar, buz), Taşlık (büyük kayalar). Her birinde iki tür yabani pelte.
