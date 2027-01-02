/* Crumbs: what there is. Every number that decides how the game goes stands here. */
'use strict';
const TILE=16,PW=13,PH=11,GW=PW*3,GH=PH*3;
/** The crumbs of land: where they lie, what they cost, what grows there and how often. */
const LANDS=[
 {k:'meadow',gx:1,gy:1,cost:0,n:['Home Crumb','Yuva'],d:['Trees, stone, copper and berries.','Ağaç, taş, bakır, böğürtlen.'],grow:{tree:7,rock:5,tuft:5,bush:3,copperrock:3},max:30,ground:['#5fae52','#7dc557','#93d160','#b4e06f'],dirt:['#e6b06a','#c98353','#9a5b4b','#6d3a49']},
 {k:'pines',gx:1,gy:0,cost:20,n:['Needle Crumb','İğne'],d:['Pines, coal and mushrooms.','Çam, kömür, mantar.'],grow:{pine:9,coalrock:5,mushroom:4,tuft:2,rock:2},max:32,ground:['#33796b','#3f9173','#52a57a','#74c088'],dirt:['#c9a070','#97705b','#6d4a50','#4a2f45']},
 {k:'dunes',gx:2,gy:1,cost:45,n:['Dune Crumb','Kumul'],d:['Palms, cacti, copper and sand for glass.','Palmiye, kaktüs, bakır, camlık kum.'],grow:{palm:5,cactus:4,heap:7,copperrock:6,rock:1},max:28,ground:['#e0a866','#efc27a','#f7d592','#fde7b0'],dirt:['#eba765','#cf7a50','#a1524b','#70354a']},
 {k:'frost',gx:0,gy:1,cost:80,n:['Frost Crumb','Ayaz'],d:['Ice, snowy pines and coal.','Buz, karlı çam, kömür.'],grow:{ice:8,snowpine:7,coalrock:4,rock:3},max:28,ground:['#a9c8e6','#c8e0f2','#dff0f8','#f6fdff'],dirt:['#a5b7d8','#7d88b3','#5c5f8e','#40406b']},
 {k:'rust',gx:1,gy:2,cost:140,n:['Rust Crumb','Pas'],d:['Gold at last, among dead trees.','Kuru ağaçların arasında, sonunda altın.'],grow:{goldrock:8,dead:5,coalrock:4,rock:3},max:28,ground:['#8d5063','#a9636a','#bd7671','#d69480'],dirt:['#b06a63','#844a57','#5d324c','#3f2340']}];
/** What can be gathered: [hp] how long it holds, [give] what falls out, [xp], [c] the colours of its splinters, [s] how it sounds. */
const THINGS={tree:{n:['Tree','Ağaç'],hp:5,give:{wood:3},xp:2,c:'leaf',s:'wood',r:5,kind:'wood'},pine:{n:['Pine','Çam'],hp:7,give:{wood:4},xp:3,c:'pine',s:'wood',r:5,kind:'wood'},snowpine:{n:['Snowy pine','Karlı çam'],hp:9,give:{wood:5},xp:4,c:'snow',s:'wood',r:5,kind:'wood'},palm:{n:['Palm','Palmiye'],hp:7,give:{wood:3,fibre:2},xp:3,c:'leaf',s:'wood',r:4,kind:'wood'},dead:{n:['Dead tree','Kuru ağaç'],hp:9,give:{wood:3,coal:1},xp:4,c:'rust',s:'wood',r:5,kind:'wood'},
 rock:{n:['Rock','Kaya'],hp:6,give:{stone:3},xp:2,c:'stone',s:'rock',r:7,kind:'rock'},coalrock:{n:['Coal rock','Kömürlü kaya'],hp:9,give:{stone:1,coal:3},xp:4,c:'coal',s:'rock',r:7,kind:'rock'},copperrock:{n:['Copper rock','Bakırlı kaya'],hp:9,give:{stone:1,copper:3},xp:4,c:'copper',s:'rock',r:7,kind:'rock'},goldrock:{n:['Gold rock','Altınlı kaya'],hp:22,give:{stone:2,goldore:3},xp:10,c:'gold',s:'rock',r:7,kind:'rock'},ice:{n:['Ice','Buz'],hp:12,give:{ice:3},xp:5,c:'ice',s:'ice',r:7,kind:'rock'},
 tuft:{n:['Fibre grass','Lif otu'],hp:1,give:{fibre:2},xp:1,c:'fibre',s:'leaf',r:0,kind:'plant'},bush:{n:['Berry bush','Böğürtlen'],hp:3,give:{berry:3},xp:2,c:'berry',s:'leaf',r:6,kind:'plant'},mushroom:{n:['Mushrooms','Mantar'],hp:2,give:{mushroom:2},xp:2,c:'mush',s:'leaf',r:0,kind:'plant'},cactus:{n:['Cactus','Kaktüs'],hp:5,give:{fibre:3,berry:1},xp:3,c:'cactus',s:'leaf',r:5,kind:'plant'},heap:{n:['Sand heap','Kum yığını'],hp:4,give:{sand:3},xp:2,c:'sand',s:'sand',r:6,kind:'rock'}};
const ITEMS={wood:['Wood','Odun'],stone:['Stone','Taş'],fibre:['Fibre','Lif'],berry:['Berries','Böğürtlen'],mushroom:['Mushroom','Mantar'],coal:['Coal','Kömür'],copper:['Copper ore','Bakır cevheri'],sand:['Sand','Kum'],ice:['Ice','Buz'],goldore:['Gold ore','Altın cevheri'],rope:['Rope','İp'],bar:['Copper bar','Bakır külçe'],brick:['Brick','Tuğla'],glass:['Glass','Cam'],goldbar:['Gold bar','Altın külçe'],jam:['Jam','Reçel'],coin:['Coin','Para']};
/** Food, and how much strength it gives back. */
const FOOD={berry:12,mushroom:16,jam:70};
/** What can be built: [cost], and what is made in it: what goes in [i], what comes out [o], how many seconds [s]; [pick] makes a better tool, once. */
const WORKS={kiln:{n:['Kiln','Fırın'],d:['Fires bars, bricks, glass and coal.','Külçe, tuğla, cam ve kömür pişirir.'],cost:{wood:6,stone:10},make:[{i:{wood:3},o:{coal:1},s:3},{i:{copper:2,coal:1},o:{bar:1},s:5},{i:{stone:3,coal:1},o:{brick:1},s:4},{i:{berry:5},o:{jam:1},s:6},{i:{sand:2,coal:1},o:{glass:1},s:5},{i:{goldore:2,coal:2},o:{goldbar:1},s:8}]},
 bench:{n:['Workbench','Tezgâh'],d:['Twists rope, makes better picks.','İp büker, daha iyi kazma yapar.'],cost:{wood:12,stone:4,fibre:6},make:[{i:{fibre:3},o:{rope:1},s:2},{i:{wood:8,stone:12,rope:2},pick:2,s:5},{i:{bar:8,rope:4},pick:3,s:8},{i:{goldbar:8,rope:6,glass:4},pick:4,s:12}]},
 mint:{n:['Mint','Darphane'],d:['Presses bars into coins.','Külçeden para basar.'],cost:{stone:12,brick:4,bar:3},make:[{i:{bar:1},o:{coin:4},s:4},{i:{goldbar:1},o:{coin:20},s:6}]},
 lamp:{n:['Lantern post','Fener direği'],d:['Keeps the glooms away at night.','Gece karaltıları uzak tutar.'],cost:{wood:5,stone:2,coal:2},make:[]},
 well:{n:['Old well','Kuyu'],d:['Its land grows back twice as fast.','Toprağında her şey iki kat hızlı çıkar.'],cost:{brick:10,glass:4,ice:6,rope:3},make:[]}};
const PICKS=[null,{n:['Wooden pick','Tahta kazma'],d:1},{n:['Stone pick','Taş kazma'],d:2},{n:['Copper pick','Bakır kazma'],d:3.500},{n:['Gold pick','Altın kazma'],d:6}];
/** The eight skills round the middle of a three by three board; the corners open once one beside them is known. */
const SKILLS={wood:{x:1,y:0,i:'axe',n:['Woodsman','Oduncu'],d:['+1 from every tree.','Her ağaçtan +1.']},stone:{x:2,y:1,i:'pick2',n:['Mason','Taşçı'],d:['+1 from every rock.','Her kayadan +1.']},plant:{x:1,y:2,i:'fibre',n:['Gardener','Bahçıvan'],d:['+1 from every plant.','Her bitkiden +1.']},feet:{x:0,y:1,i:'boot',n:['Light feet','Hafif ayak'],d:['Walks a quarter faster.','Dörtte bir hızlı yürür.']},arm:{x:2,y:0,i:'arm',n:['Strong arm','Güçlü kol'],d:['Hits half as hard again.','Yarı yarıya sert vurur.']},magnet:{x:2,y:2,i:'magnet',n:['Magnet','Mıknatıs'],d:['Pulls things from twice as far.','İki kat uzaktan çeker.']},belly:{x:0,y:2,i:'belly',n:['Full belly','Tok karın'],d:['Half as much strength again.','Yarı yarıya fazla güç.']},fire:{x:0,y:0,i:'fire',n:['Hot hands','Hızlı usta'],d:['Everything is made a third faster.','Her şey üçte bir hızlı yapılır.']}};
/** One aim after another; together they teach the game. [have] of [need], [at] what the arrow points to. */
const AIMS=[
 {n:['Gather wood','Odun topla'],h:['Tap a tree. Nib walks there and keeps hitting.','Bir ağaca dokun. Nib gidip vurmaya devam eder.'],need:6,have:s=>s.got.wood,at:'tree'},
 {n:['Gather stone','Taş topla'],h:['Drag anywhere to walk yourself.','Kendin yürümek için ekranda sürükle.'],need:10,have:s=>s.got.stone,at:'rock'},
 {n:['Build a kiln','Fırın kur'],h:['The hammer opens what you can build.','Çekiç, kurabileceklerini açar.'],need:1,have:s=>s.built.kiln,at:'@build'},
 {n:['Make coal in the kiln','Fırında kömür yap'],h:['Tap the kiln. Three wood make one coal.','Fırına dokun. Üç odundan bir kömür çıkar.'],need:2,have:s=>s.made.coal,at:'#kiln'},
 {n:['Pick and eat berries','Böğürtlen topla ve ye'],h:['Hitting tires Nib. Tap the berries below to eat.','Vurmak Nib\'i yorar. Yemek için alttaki böğürtlene dokun.'],need:1,have:s=>s.eaten,at:'bush'},
 {n:['Learn a skill','Bir yetenek öğren'],h:['Every level gives a star. Tap the star.','Her seviye bir yıldız verir. Yıldıza dokun.'],need:1,have:s=>Object.keys(s.skill).length,at:'@skill'},
 {n:['Gather fibre','Lif topla'],h:['The tall grass with yellow tips.','Sarı uçlu uzun otlar.'],need:12,have:s=>s.got.fibre,at:'tuft'},
 {n:['Build a workbench','Tezgâh kur'],h:['Tools are made there.','Aletler orada yapılır.'],need:1,have:s=>s.built.bench,at:'@build'},
 {n:['Make a stone pick','Taş kazma yap'],h:['It hits twice as hard.','İki kat sert vurur.'],need:2,have:s=>s.pick,at:'#bench'},
 {n:['Smelt copper bars','Bakır külçe dök'],h:['Two copper and one coal, in the kiln.','İki bakır, bir kömür; fırında.'],need:3,have:s=>s.made.bar,at:'copperrock'},
 {n:['Fire bricks','Tuğla pişir'],h:['Three stone and one coal.','Üç taş, bir kömür.'],need:4,have:s=>s.made.brick,at:'#kiln'},
 {n:['Build a mint','Darphane kur'],h:['Bars become coins, coins become land.','Külçe para olur, para toprak olur.'],need:1,have:s=>s.built.mint,at:'@build'},
 {n:['Raise a crumb from the sea','Denizden bir kırıntı kaldır'],h:['Tap a sign on the shore and pay its price.','Kıyıdaki bir tabelaya dokun, bedelini öde.'],need:1,have:s=>s.land.length-1,at:'!'},
 {n:['Make a copper pick','Bakır kazma yap'],h:['Eight bars, four ropes.','Sekiz külçe, dört ip.'],need:3,have:s=>s.pick,at:'#bench'},
 {n:['Raise two more','İki tane daha kaldır'],h:['Each crumb has what the others lack.','Her kırıntıda ötekilerde olmayan bir şey var.'],need:3,have:s=>s.land.length-1,at:'!'},
 {n:['Build the old well','Kuyuyu kur'],h:['Ice from Frost, glass from Dune sand.','Buz Ayaz\'dan, cam Kumul\'un kumundan.'],need:1,have:s=>s.built.well,at:'@build'},
 {n:['Raise the last crumb','Son kırıntıyı kaldır'],h:['Rust keeps the gold.','Altın, Pas\'ta.'],need:4,have:s=>s.land.length-1,at:'!'},
 {n:['Make the gold pick','Altın kazmayı yap'],h:['The last tool there is today.','Bugünkü son alet bu.'],need:4,have:s=>s.pick,at:'#bench'}];
const xpFor=l=>Math.round(10+l*9+l*l*2.500);
