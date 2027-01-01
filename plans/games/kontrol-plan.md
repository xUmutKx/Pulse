# Controller, keyboard, mouse in all games (Pulse) - state 2027-01-01 04:54 (paused for credit, all pushed, last commit 7590bbb)
On main: commits 2e562d4 and f718e32, extras/src/arcade/_pad.js (own shared file) and one script tag after _lang.js in 69 games.

## Who has what
- Mouse and touch: all games already had them (pointer events).
- Through _pad.js (controller): acikisik adres aktarma avuc bardak batak brinewell bughunt buyurun dama damdan deeplantern dikentepe dizgi dosyalar dusk dustrally emberpass fisek gecegunduz gridkeeper hane hatta heybe hokey hollowkeep hookline iksir ilmek kabukada kandil katmer kibrit kilim kirkgece kirkyama komurkemik koztac kurbaga kutualay langirt lastspoon leke lufer moloz mumpayi oba okey101 pisti reddome sahte salon satranc sayim skymarble sogutlu tapu tavla tenekeay tepsi tidelands tombala tuzbulteni understone yasak yirmibir yumurcak yuzyil zemheri 
- Read the controller on their own, so _pad.js is NOT in them: aksamcani cotacero dustwake erlik gecit hileli incehava karakoc kirinti koliler kovanalti maya nar nightrush ocak parsel patika pelte pijama ridgerun sisalti sonperde tabya tuzbiber yedikat 
- Arrow keys + Enter as a pointer, new with _pad.js (they had no keys): batak dama fisek kandil kurbaga lastspoon okey101 pisti satranc tapu tavla tepsi tombala yasak yirmibir yumurcak oba reddome emberpass dosyalar iksir  hokey langirt katmer
- No controller yet: kirinti (new, came in at 04:54; add the line and a map).
- Not looked at: the 358 mini games (megagames), VoxelCraft, Lost Path.

## How it works
Stick walks (p:1) or moves a pointer; in menus the cross jumps from button to button, A presses, B = Escape, Start = pause, View = page that lists the buttons (opens by itself the first time a controller is connected in a game), R3 = pointer on/off while walking. Buttons per game are in MAPS in _pad.js; format is in its opening comment.
Not driven twice: _pad.js watches navigator.getGamepads and stands still when the game itself asks.
With no controller and no arrow key it does nothing (no loop, nothing drawn).

## To add one
1. Put <script src="../_pad.js"></script> right after the _lang.js line of the game (kontrol-tools/add-line.py does it for all that have a map).
2. Add MAPS.<folder>={...} in _pad.js, or call Pad.map({...}) in the game. Nothing said = pointer only.
3. If the game reads the controller itself but its menus cannot be worked with it, add the line with {n:1}: only menus are helped.

## Checked / not checked
- kontrol-tools/pad-test.js (node, jsdom, made-up controller, made-up page): 13 checks pass. No browser was in this workspace, so the games themselves were NOT each played with a made-up controller.
- Seen live in a real browser: Katmer's menu with the arrow keys; Batak shows the pointer (that browser has no WebGL 2, so no 3D game could be seen).
- The quick-tap fix (7590bbb) is tested only with the made-up page.
- No real controller was tried, neither on a computer nor in the app on the phone.
## Next
1. Each game with a made-up controller in a real browser; look first at: acikisik, moloz, yuzyil, koztac (right stick look), hokey, langirt (pointer holds on by itself), kirkgece and avuc (walking part only by pointer), salon.
2. Those that read it themselves: do their menus work with it? (pelte, ridgerun, tuzbiber seemed to have play only; use n:1)
3. Mini games, if at all.
