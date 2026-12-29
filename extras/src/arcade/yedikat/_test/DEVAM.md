# Seven Deep / Yedi Kat: state of the work
Playable: title, hero, world, digging, making, bag, map, folk, shops, saving, text out and in, guide, cover.jpg, _art/scene.jpg.
Tests: gen.js, prog.js (reach only), ores.js (ore enough), fight.js (nine fights), save.js, rest.js (water on lava, a neighbour moves in, raid, fishing, wiring: all pass), nan.js (all beasts), hand.js (real touches, close and open again), play.js (a whole life in the real beat), art.js (cover and scene), ui.js/shot.js/art.html (helpers).
Whole life: TRIES=6 node _test/play.js life 0 1 runs to the end (~80 s). The wood stop was the bot's full bag, not the game; it now has a store.
The bot wins tepegoz, karakurt, karakoncolos by itself. suiyesi, kemikhan, alkarisi, evren, oksoko, yelbegen are FORCED (flag and drops given): it wears no chosen charms and fights poorly.
fight.js (bow) wins them: suiyesi 3/4, kemikhan, alkarisi, evren, oksoko 3/3. yelbegen: 0/8 with the fight.js kit, 6/8 by bow with eaglewings, khanshield, quiver, regenband, skyboots and feast, might, swift, iron, regen; 0/8 by sword.
Left:
- No single run from new to end without forced fights.
- yelbegen is very hard; no person has judged it. kemikhan, alkarisi by sword 0/3.
- No phone has run it.
