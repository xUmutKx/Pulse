# Load Bearing / Moloz (id moloz): what is there and what is left (2027-01-01 04:36)
Folder extras/src/arcade/moloz. Own WebGL2 voxel engine, no library. 1 unit = 1 voxel = 12.5 cm.
Owner's ask: like Teardown but detailed, lots of levels, weapons and maps, look at the community's maps (ideas only).

## Files
core (helpers) · mats (145 materials, each drawn by rule) · vox (world: holes, loose pieces, storey load, light) · mesh · phys (bodies, soft contacts, pins, ropes) · sim (what breaking does: fracture, blasts, fire, strain) · gl (shaders, shadow) · view (skins in step, a few per frame) · fx · build (map kit: house(), road(), tree(), furniture FUR, signs) · tools (38 tools/weapons, class Kit) · cars (11 vehicles incl. tank, crane with ball, heli, boat, forklift) · hero · bots (drone, rover, sentry, hunter) · game (jobs, alarm, modes) · maps (MAPS, JOBS) · app (screens, input, sound, save key "moloz").
Hook: World.calibrate() gives each building a strength; load()/strain()/crush() drop a storey when what carries it is mostly gone. The "Load scope" tool shows it.

## Works (node rig only: _test/, real WebGL2 in software)
2 maps (yard, street), 2 jobs (steal with alarm, raze), free mode, 60 s mayhem, hunted, save, save as text, TR/EN, touch and keyboard controls written. Load about 1 s, a beat about 1-2 ms on the test machine, a 7 storey collapse 10 ms average with peaks near 100 ms.

## Checked 04:50 (main 7decd9ef4)
In the rig (_test/k1.cjs core|tools|cars|bots, _test/k3.cjs near|see): both jobs can be won, all 38 tools run without an error, 11 vehicles drive (boat needs water, no map has any), four guards see the player, hunted and mayhem run. Opened on the site in the cloud browser: the page and the title screen come up; the 3D scene does not, because that browser has no WebGL2 (confirmed 04:57 by the page's own note).
Not tried: a real phone or PC browser with 3D, real touch, sound. Laser is weak against a wall (49 voxels in about a second).

## Next
1. Look at it on a real phone and PC; check that a great falling piece is never invisible while held; make the laser stronger.
2. Guide at the start (_guide.js), _pics not needed, tool shop with money (cost is in TOOLS), toolbox by job.
3. Maps, each with 2-3 jobs (kinds ready in game.js: steal raze break haul hunt race): villa, harbour with boats (water), mall, airport with airliner, liner, station with trains, prison, snowy blocks, viaduct, castle, desert village, power station, funfair, office maze (endless), little city where you are a giant, seeded random town. Ideas from the community's most used maps.
4. Story: a small wrecking firm finds that a builder sells houses with sand in the concrete (stuff "badconc"); the jobs collect the proof.
5. Quality settings page, phone measuring, music.
6. Registration in the lists is done by the shelf thread; _GELISTIRME.md table row still missing.
Tests: `node _test/g1.cjs street /tmp/out cores "<script>"` (needs npm gl@10.0.0-rc.4, pngjs, jsdom beside it; paths inside point to /home/claude). No browser may be started from the shell.

## Yapılan (son tur)
- Işık: ışın izlemeli yansıma, sıçrayan ışık, huzmeler (light.js); ayarda kapalı / yansıma / tam, yavaş cihazda kendi düşer.
- Hava: 13 gökyüzü, değişken hava, fırtınada gerçekten vuran yıldırım, kum, sis, kar (sky.js). Saha dışında zemin ve ufuk.
- 14 yeni saha ve 32 yeni iş (maps2.js), biri her girişte rastgele kurulan kasaba.
- Dolu iç mekân: 30 yeni eşya, perde, resim, süpürgelik, masa üstü; balkon, çatı eşyası (fill.js).
- 9 yeni silah (tools2.js), aletler gruplara ayrıldı.
- Yapay zekâ ile harita: istek yaz, komutu kopyala, cevabı yapıştır, oyna (ai.js). Metin program olarak çalıştırılmaz, sayılar denetlenir.
## Kalan
- Telefonda hız ve 34 işin zorluğu elle denenmedi.

## 2027-01-02: mouse like a finger, green edges
- Mouse (Settings > Mouse): "hold and drag" is the default now. The mouse works like a finger: hold and drag on the left part to walk (the stick shows), drag elsewhere to look, a short click fires, the right button fires while held; keys still walk. The old way (locked pointer, aim with the mouse) is the other choice.
- Build.green(): a belt of trees and bushes just inside the rim of every site with open ground, so the edge of the world is a wood; more bushes and trees on open grass. Never within 16 of the start, a vehicle or a thing. Maps with `bare:1` skip it. Planted 350-460 on the green sites, none on paved ones (harbour, mall, airport, city, desert).
- _test/page.mjs: the site test starts the yard and walks. It showed no turning by itself at the start (yaw steady). The door trouble Roket saw is not found yet; next look: the first door of the yard's blue shed, and the hero inside a narrow door.

## 2027-01-02
- Kapıya 3 vuruşta menteşe kopuyor, kapı düşüyor.
- Sis yarıya indi, uzaktakiler daha iyi görünüyor.
- Ormanda 4-6 geyik ve tavşan: otluyor, yaklaşınca kaçıyor, zararsız, skora sayılmıyor (kurt istenmedi, çıkarıldı).
- Sırada: yollar ve işler; ilk haritada kapıda dönme hatası görülemedi.
