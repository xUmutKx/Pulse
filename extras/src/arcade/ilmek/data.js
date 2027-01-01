/* What lies on the cloth, what makes what, and what the bundles hold. */
const t=K.t,CARD={
  soul:{kind:'soul',t:t('Stitcher','Nakışçı'),d:t('Works on whatever you lay them on. Eats 2 each dusk.','Neyin üstüne koyarsan onda çalışır. Her akşam 2 yemek yer.')},
  bush:{kind:'plant',t:t('Berry bush','Böğürtlen'),u:4,sell:1,d:t('Four berries for a pair of hands.','Bir çift ele dört böğürtlen verir.')},
  tree:{kind:'plant',t:t('Tree','Ağaç'),u:3,sell:1,d:t('A Stitcher gets wood here.','Nakışçı buradan odun alır.')},
  rock:{kind:'plant',t:t('Rock','Kaya'),u:3,sell:1,d:t('A Stitcher gets stone here.','Nakışçı buradan taş alır.')},
  flax:{kind:'plant',t:t('Flax','Keten'),u:3,sell:1,d:t('Blue flowers, strong fibre.','Mavi çiçek, sağlam lif.')},
  berry:{kind:'food',t:t('Berries','Meyve'),f:1,sell:1,d:t('Food: 1.','Yemek: 1.')},
  jam:{kind:'food',t:t('Jam','Reçel'),f:5,sell:3,d:t('Food: 5.','Yemek: 5.')},
  wood:{kind:'thing',t:t('Wood','Odun'),sell:1,d:t('For fires, looms and houses.','Ocak, tezgâh ve ev için.')},
  stone:{kind:'thing',t:t('Stone','Taş'),sell:1,d:t('For fires, needles and houses.','Ocak, iğne ve ev için.')},
  fibre:{kind:'thing',t:t('Fibre','Lif'),sell:1,d:t('A Stitcher spins it into thread.','Nakışçı bunu eğirip iplik yapar.')},
  wool:{kind:'thing',t:t('Wool','Yün'),sell:2,d:t('Spins into two threads.','Eğrilince iki iplik olur.')},
  thread:{kind:'thing',t:t('Thread','İplik'),sell:2,d:t('The world is held together by this.','Dünyayı bir arada tutan şey.')},
  cloth:{kind:'thing',t:t('Cloth','Kumaş'),sell:5,d:t('The quilt needs it. So do moths.','Yorgana lazım. Güvelere de.')},
  soil:{kind:'home',t:t('Garden bed','Tarh'),sell:3,d:t('Lay a berry on it and wait.','Üstüne bir meyve koy, bekle.')},
  sheep:{kind:'beast',t:t('Sheep','Koyun'),sell:4,d:t('Gives wool all by herself.','Kendi kendine yün verir.')},
  fire:{kind:'home',t:t('Cookfire','Ocak'),sell:3,d:t('Two berries and a Stitcher make jam.','İki meyve ve bir nakışçı reçel yapar.')},
  loom:{kind:'home',t:t('Loom','Tezgâh'),sell:5,d:t('Two threads and a Stitcher make cloth.','İki iplik ve bir nakışçı kumaş dokur.')},
  house:{kind:'home',t:t('House','Ev'),sell:8,d:t('Two Stitchers inside, and soon a third.','İçeri iki nakışçı girer, yakında üç olurlar.')},
  button:{kind:'coin',t:t('Button','Düğme'),d:t('Money, here. Lay it on a pocket to buy.','Burada para bu. Almak için cebe bırak.')},
  moth:{kind:'foe',t:t('Moth','Güve'),hp:6,d:t('Eats cloth, bites people. Lay a Stitcher beside it.','Kumaş yer, insan ısırır. Yanına bir nakışçı koy.')},
  square:{kind:'gold',t:t('First square','İlk kare'),d:t('3 cloth, 2 thread and a Stitcher finish it.','3 kumaş, 2 iplik ve bir nakışçı bitirir.')},
  spool:{kind:'home',t:t('Spool','Makara'),sell:2,d:t('Lay one on a working pile and one on another: what the first makes runs down the thread to the second.','Birini çalışan bir yığına, birini başka bir yığına koy: ilkinin yaptığı iplikten ikinciye akar.')},
  sea:{kind:'plant',t:t('Shallows','Sığlık'),u:5,sell:1,d:t('Fish for a pair of hands. With a pan: salt.','Bir çift ele balık. Tavayla: tuz.')},
  fish:{kind:'food',t:t('Fish','Balık'),f:2,sell:2,d:t('Food: 2.','Yemek: 2.')},
  smoked:{kind:'food',t:t('Smoked fish','Tütsü balık'),f:6,sell:5,d:t('Food: 6.','Yemek: 6.')},
  net:{kind:'home',t:t('Net','Ağ'),sell:4,d:t('Net, Shallows and a Stitcher bring two fish.','Ağ, sığlık ve nakışçı iki balık getirir.')},
  pan:{kind:'home',t:t('Salt pan','Tuz tavası'),sell:3,d:t('Pan, Shallows and a Stitcher: salt.','Tava, sığlık ve nakışçı: tuz.')},
  salt:{kind:'thing',t:t('Salt','Tuz'),sell:3,d:t('The harbour trades in it.','Liman bununla ticaret yapar.')},
  boat:{kind:'home',t:t('Boat','Kayık'),sell:12,d:t('The harbour square wants one.','Liman karesi bir tane ister.')},
  harbour:{kind:'gold',t:t('Harbour square','Liman karesi'),d:t('A boat, 2 salt, 2 cloth and a Stitcher finish it.','Bir kayık, 2 tuz, 2 kumaş ve bir nakışçı bitirir.')},
  bundle:{kind:'gold',t:t('Bundle','Bohça'),d:t('Tap it to take things out.','Dokun, içinden bir şey çıkar.')}};
const NAMES=['Elif','Nuri','Zehra','Kaya','Defne','Ozan','Suna','Yaman','Ipek','Cemre','Duru','Tuna'];
/* '@' is any Stitcher. keep: what stays; out: what comes. */
const MAKE=[
  {id:'pick',n:{'@':1,bush:1},use:'bush',out:['berry'],s:5},{id:'chop',n:{'@':1,tree:1},use:'tree',out:['wood'],s:6},{id:'mine',n:{'@':1,rock:1},use:'rock',out:['stone'],s:7},{id:'pull',n:{'@':1,flax:1},use:'flax',out:['fibre'],s:5},
  {id:'spin',n:{'@':1,fibre:1},out:['thread'],s:5},{id:'card',n:{'@':1,wool:1},out:['thread','thread'],s:7},{id:'fire',n:{'@':1,wood:2,stone:1},out:['fire'],s:8},{id:'jam',n:{'@':1,fire:1,berry:2},keep:['fire'],out:['jam'],s:8},
  {id:'loom',n:{'@':1,wood:3,thread:1},out:['loom'],s:12},{id:'weave',n:{'@':1,loom:1,thread:2},keep:['loom'],out:['cloth'],s:10},{id:'needle',n:{'@':1,wood:1,stone:1},arm:1,out:[],s:8},{id:'house',n:{'@':1,wood:2,stone:2,cloth:1},out:['house'],s:14},
  {id:'child',n:{'@':2,house:1},keep:['house'],out:['soul'],s:26},{id:'bed',n:{soil:1,berry:1},keep:['soil'],out:['berry','berry','berry'],s:28},{id:'shear',n:{sheep:1},keep:['sheep'],out:['wool'],s:28},{id:'sew',n:{'@':1,square:1,cloth:3,thread:2},end:1,out:[],s:15},
  {id:'spool',n:{'@':1,thread:2,wood:1},out:['spool'],s:8},{id:'fish',n:{'@':1,sea:1},use:'sea',out:['fish'],s:6},{id:'netfish',n:{'@':1,net:1,sea:1},keep:['net'],use:'sea',out:['fish','fish'],s:8},{id:'smoke',n:{'@':1,fire:1,fish:2},keep:['fire'],out:['smoked'],s:9},
  {id:'net',n:{'@':1,thread:3,wood:1},out:['net'],s:10},{id:'pan',n:{'@':1,stone:3},out:['pan'],s:8},{id:'salt',n:{'@':1,pan:1,sea:1},keep:['pan'],use:'sea',out:['salt'],s:9},{id:'boat',n:{'@':1,wood:4,cloth:1,net:1},out:['boat'],s:16},
  {id:'sew2',n:{'@':1,harbour:1,boat:1,salt:2,cloth:2},end:2,out:[],s:16}];
const PACK=[{t:t('Meadow','Çayır'),c:3,n:5,col:'#7f9a55',l:['bush','bush','tree','tree','rock','flax','flax','berry','wood','stone']},{t:t('Pasture','Otlak'),c:6,n:3,col:'#9a7fa8',l:['sheep','sheep','soil','soil','bush','flax','wool']},{t:t('Workshop','Atölye'),c:9,n:4,col:'#4f7f8b',l:['thread','thread','wool','wood','stone','cloth','fibre','wood']},{t:t('Harbour','Liman'),c:12,n:4,col:'#3f6f9a',l:['sea','sea','sea','fish','fish','salt','wood','stone','thread'],late:1}];
/* The first hour explains itself: one wish at a time, with a ring of thread round what it speaks of. */
const WISH=[
  {t:t('Tap the bundle until it is empty.','Bohçaya boşalana kadar dokun.'),at:['bundle'],ok:S=>S.f.open},
  {t:t('Lay the Stitcher on the berry bush.','Nakışçıyı böğürtlenin üstüne koy.'),at:['soul','bush'],ok:S=>S.f.pick},
  {t:t('Everyone eats 2 at dusk. Pick 2 more berries.','Akşam herkes 2 yemek yer. 2 meyve daha topla.'),at:['bush','berry'],ok:(S,n)=>n('berry')+n('jam')*3>=2},
  {t:t('Get wood from the tree.','Ağaçtan odun al.'),at:['tree'],ok:S=>S.f.chop},
  {t:t('Lay something you can spare on the button box.','Fazla bir şeyi düğme kutusuna bırak.'),at:['sell'],ok:S=>S.f.sold},
  {t:t('Lay 3 buttons on the Meadow pocket.','Çayır cebine 3 düğme bırak.'),at:['button','p0'],ok:S=>S.f.bought},
  {t:t('Flax gives fibre. Fibre and a Stitcher give thread.','Keten lif verir. Lif ve nakışçı iplik yapar.'),at:['flax','fibre'],ok:S=>S.f.spin||S.f.card},
  {t:t('Stitcher, 2 wood, 1 stone: a cookfire.','Nakışçı, 2 odun, 1 taş: ocak.'),at:['wood','stone'],ok:S=>S.f.fire},
  {t:t('Cookfire, 2 berries and a Stitcher: jam feeds five.','Ocak, 2 meyve ve nakışçı: reçel beş yemek eder.'),at:['fire','berry'],ok:S=>S.f.jam},
  {t:t('Stitcher, 3 wood, 1 thread: a loom.','Nakışçı, 3 odun, 1 iplik: tezgâh.'),at:['wood','thread'],ok:S=>S.f.loom},
  {t:t('Loom, 2 threads and a Stitcher: cloth.','Tezgâh, 2 iplik ve nakışçı: kumaş.'),at:['loom','thread'],ok:S=>S.f.weave},
  {t:t('3 cloth, 2 thread and a Stitcher on the first square.','İlk kareye 3 kumaş, 2 iplik ve bir nakışçı.'),at:['square'],ok:S=>S.f.sew},
  {t:t('The first square is sewn. Keep the village as long as you like.','İlk kare dikildi. Köyü dilediğin kadar sürdür.'),at:[],ok:()=>false}];
