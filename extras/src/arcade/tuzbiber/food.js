'use strict';
/* What can be cooked: the ingredients, the places and their fifty dishes. Runs in Node too (_test). */
/** [cut on a board, goes into the pan, colour, colour inside, shape, English, Turkish] */
const FOODS={};
for(const[k,cut,fry,c,c2,sh,en,tr]of[
 ['tomato',1,0,0xe23a22,0xff8a66,'ball','Tomato','Domates'],['cuke',1,0,0x3d8f3c,0xc9ec9a,'long','Cucumber','Salatalık'],['onion',1,0,0xb95a86,0xf6e4ee,'ball','Onion','Soğan'],['fish',1,1,0x4f86b8,0xf6b7a0,'long','Fish','Balık'],['bread',0,0,0xd6944a,0xefcf95,'long','Bread','Ekmek'],
 ['lemon',1,0,0xf6d02f,0xfff3a8,'ball','Lemon','Limon'],['shrimp',0,1,0xf08a6a,0xffc2ac,'curl','Shrimp','Karides'],['potato',1,1,0xc89a5a,0xf4e0a8,'ball','Potato','Patates'],['cheese',1,0,0xf2bc3c,0xffd86a,'block','Cheese','Peynir'],['egg',0,1,0xf6eede,0xffc928,'ball','Egg','Yumurta'],
 ['meat',1,1,0xb8433a,0xd8756a,'block','Meat','Et'],['lettuce',1,0,0x6cb54a,0xbfe07a,'leaf','Lettuce','Marul'],['carrot',1,0,0xf08020,0xffac50,'long','Carrot','Havuç'],['mushroom',1,1,0xc8a888,0xf0e4d0,'cap','Mushroom','Mantar'],['corn',1,1,0xf4c430,0xffe27a,'long','Corn','Mısır'],
 ['cocoa',0,0,0x6a3a24,0x8a5230,'pile','Cocoa','Kakao'],['banana',1,1,0xf6d848,0xfff0b8,'long','Banana','Muz'],['mango',1,0,0xf08a2a,0xffc040,'ball','Mango','Mango'],['pineapple',1,0,0xd8a02a,0xffe060,'leaf','Pineapple','Ananas'],['coconut',1,0,0x7a4c2c,0xfaf6ec,'ball','Coconut','Hindistan cevizi'],
 ['rice',0,0,0xf4f0e4,0xffffff,'pile','Rice','Pirinç'],['avocado',1,0,0x3c5c28,0xc8dc68,'ball','Avocado','Avokado'],['chili',1,0,0xd8201c,0xf05038,'long','Chili','Acı biber'],['pepper',1,1,0x2f9a3c,0x8fd060,'ball','Green pepper','Yeşil biber'],['strawberry',1,0,0xe8304a,0xff8090,'cap','Strawberry','Çilek'],['eggplant',1,1,0x5a2a72,0xece4c4,'long','Aubergine','Patlıcan'],['water',0,0,0x58c0e8,0xd8f4ff,'drop','Water','Su'],['flour',0,0,0xf6efdc,0xffffff,'pile','Flour','Un'],['sugar',0,0,0xf4f8ff,0xffb8d0,'pile','Sugar','Şeker']])
  FOODS[k]={cut,fry,c,c2,sh,n:[en,tr]};

/** id: a dish: [English, Turkish], what goes in ('*' fried), 'p' a plate, 's' a soup from the pot, 'd' a drink from the mixer, 'o' baked in the oven; [colour in the bowl or glass] */
const DISHES={};
function dish(id,en,tr,list,kind='p',c=0){const raw=list.split(' '),base=raw.map(x=>x.replace('*','')),fried=raw.filter(x=>x[0]==='*').length,ing=base.map(k=>k+(FOODS[k].cut?'.cut':'.raw'));
  const d={n:[en,tr],base,fried:raw.map(x=>x[0]==='*'),kind,c,need:raw.map((x,i)=>x[0]==='*'?base[i]+'.fried':ing[i]),pay:raw.length*10+fried*5+(kind==='s'?10:kind==='o'?15:0),wait:55+raw.length*11+fried*6+(kind==='s'?14:kind==='o'?20:0)};
  if(kind!=='p'){d[{s:'pot',d:'mix',o:'oven'}[kind]]=ing;d.need=[id+'.done'];if(kind==='d'){d.pay=8+raw.length*8;d.wait=45+raw.length*10}}
  DISHES[id]=d}
// the ferry
dish('salad','Galley salad','Kamara salatası','tomato cuke');dish('wrap','Fish in bread','Balık ekmek','bread *fish onion');dish('soup','Tomato soup','Domates çorbası','tomato tomato onion','s',0xe2582a);
dish('supper','Skipper’s plate','Kaptan tabağı','*fish onion');dish('prawns','Lemon prawns','Limonlu karides','*shrimp lemon');dish('chips','Fish and chips','Balık patates','*fish *potato');
dish('roll','Prawn roll','Karidesli ekmek','bread *shrimp tomato');dish('stew','Fisher’s stew','Balıkçı yahnisi','fish potato onion','s',0xd89448);dish('lemonade','Lemonade','Limonata','lemon water','d',0xf6e65a);dish('tomjuice','Tomato juice','Domates suyu','tomato','d',0xd8331f);
// the night train
dish('sandwich','Sleeper sandwich','Yataklı sandviçi','bread tomato cuke');dish('toast','Cheese toast','Peynirli tost','bread cheese');dish('burger','Dining-car burger','Vagon burgeri','bread *meat lettuce');dish('omelette','Cheese omelette','Peynirli omlet','*egg cheese');
dish('breakfast','Morning tray','Sabah tepsisi','*egg bread tomato');dish('steak','Conductor’s steak','Kondüktör bifteği','*meat onion');dish('greens','Green plate','Yeşil tabak','lettuce cuke onion');dish('onionsoup','Onion soup','Soğan çorbası','onion onion cheese','s',0xc8862c);
dish('club','Long-haul club','Uzun yol sandviçi','bread cheese tomato lettuce');dish('cooler','Green cooler','Yeşil serinlik','cuke lettuce','d',0x9ad04a);
// the snow camp
dish('roast','Camp roast','Kamp kızartması','*meat *potato');dish('skewer','Forest skewer','Orman şişi','*mushroom *meat');dish('raclette','Melted potatoes','Eritme patates','*potato cheese');dish('slaw','Winter slaw','Kış salatası','carrot onion');
dish('cornsoup','Corn soup','Mısır çorbası','corn corn onion','s',0xf2c848);dish('broth','Mountain broth','Dağ çorbası','carrot potato meat','s',0xb8702c);dish('mushsoup','Mushroom soup','Mantar çorbası','mushroom water onion','s',0xb49878);
dish('cornmelt','Cheesy corn','Peynirli mısır','*corn cheese');dish('hotcocoa','Hot cocoa','Sıcak kakao','cocoa','d',0x7a4428);dish('carrotjuice','Carrot juice','Havuç suyu','carrot carrot','d',0xf08a24);
// the tropic shore
dish('fruit','Beach fruit','Kumsal meyvesi','banana mango');dish('island','Island plate','Ada tabağı','pineapple coconut');dish('grill','Pineapple fish','Ananaslı balık','*fish pineapple');dish('poke','Palm bowl','Palmiye kâsesi','avocado shrimp mango');
dish('fritter','Fried banana','Muz kızartması','*banana coconut');dish('cocorice','Coconut rice','Hindistan cevizli pilav','rice coconut','s',0xf4ecd4);dish('curry','Shrimp curry','Karides körisi','rice shrimp mango','s',0xe8a030);
dish('smoothie','Banana mango shake','Muzlu mango','banana mango','d',0xf8b838);dish('cocomilk','Coconut cup','Cevizli içecek','coconut water','d',0xf8f4e8);dish('punch','Jungle punch','Orman pançı','pineapple mango banana','d',0xf07038);
// under the volcano
dish('taco','Ember plate','Kor tabağı','*meat chili tomato');dish('fajita','Sizzling strips','Cızbız şeritler','*pepper *meat');dish('salsa','Lava salsa','Lav sosu','tomato chili pepper');dish('elote','Fire corn','Ateş mısırı','*corn chili');
dish('lavarice','Lava rice','Lav pilavı','rice chili tomato','s',0xd8481c);dish('chilipot','Crater stew','Krater yahnisi','meat tomato chili','s',0x9a3018);dish('huevos','Red eggs','Kırmızı yumurta','*egg tomato chili');dish('embers','Charred pepper egg','Köz biberli yumurta','*egg *pepper');
dish('strawjuice','Strawberry juice','Çilek suyu','strawberry strawberry','d',0xe83858);dish('lavashake','Dragon shake','Ejder içeceği','strawberry chili','d',0xc81830);

// the aubergine
dish('imam','Stuffed aubergine','İmam bayıldı','*eggplant onion tomato');dish('moussaka','Musakka','Musakka','*eggplant *meat tomato');dish('smoked','Smoked aubergine','Közde patlıcan','*eggplant *pepper');dish('ashsoup','Aubergine soup','Patlıcan çorbası','eggplant water chili','s',0x9a6a8a);

// out of the oven: pizzas, cakes, pies and sweets
dish('pizza','Harbour pizza','Liman pizzası','flour tomato cheese','o',0xe8a040);dish('shroompizza','Mushroom pizza','Mantarlı pizza','flour mushroom cheese','o',0xd8a860);dish('hotpizza','Volcano pizza','Yanardağ pizzası','flour chili meat','o',0xc8481c);
dish('lemonpie','Lemon pie','Limonlu turta','flour sugar lemon','o',0xf2d850);dish('cocoacake','Cocoa cake','Kakaolu pasta','flour sugar cocoa','o',0x8a5232);dish('berrycake','Strawberry cake','Çilekli pasta','flour sugar strawberry','o',0xf08098);
dish('bananabread','Banana bread','Muzlu kek','flour sugar banana','o',0xd8a84a);dish('candy','Berry drops','Çilek şekeri','sugar strawberry','o',0xe83868);dish('toffee','Coconut toffee','Cevizli karamela','sugar coconut','o',0xc89050);dish('fudge','Cocoa fudge','Kakaolu lokum','sugar cocoa','o',0x7a4028);dish('drops','Lemon drops','Limon şekeri','sugar lemon','o',0xf6e050);dish('carrotcake','Carrot cake','Havuçlu kek','flour sugar carrot','o',0xe89038);

// the farm and the night market
dish('farmbake','Farm bake','Çiftlik böreği','flour cheese egg','o',0xe8b040);dish('jam','Strawberry jam','Çilek reçeli','strawberry sugar water','s',0xc8203c);dish('eggsalad','Farm salad','Çiftlik salatası','lettuce tomato *egg');dish('custard','Custard','Muhallebi','egg sugar water','s',0xf6dc80);
dish('friedrice','Market rice','Pazar pilavı','rice *shrimp carrot');dish('lettucewrap','Lettuce parcels','Marul dürümü','lettuce *meat chili');dish('dumpling','Steam buns','Etli çörek','flour meat mushroom','o',0xf4e4c0);dish('fireplate','Griddle greens','Saç kavurma','*pepper *mushroom');dish('mushbroth','Hot market broth','Acılı mantar çorbası','mushroom water chili','s',0xd86a28);dish('syrup','Sugar water','Şerbet','sugar water','d',0xf6a8c0);

/** Where a thing comes from. What grows (a bed, a tree, a nest, a pond) is picked and has to grow again. */
const SOURCE={};for(const[k,l]of Object.entries({bed:'tomato cuke onion potato carrot lettuce eggplant pepper chili strawberry corn',tree:'lemon banana mango pineapple coconut cocoa avocado',pond:'fish shrimp',nest:'egg',log:'mushroom',well:'water',sack:'bread rice flour sugar',shelf:'cheese meat'}))for(const f of l.split(' '))SOURCE[f]=k;
const GROWS=k=>['bed','tree','pond','nest','log'].includes(SOURCE[k]);

/** What each place keeps (up to twelve sources), its dishes, the easiest first. */
const KITCHENS={
  ferry:{n:['Ferry','Vapur'],pantry:['tomato','cuke','onion','fish','bread','lemon','shrimp','potato','water','eggplant','flour','sugar'],menu:['salad','wrap','soup','supper','prawns','chips','roll','stew','lemonade','tomjuice','imam','lemonpie','drops']},
  train:{n:['Night train','Gece treni'],pantry:['bread','tomato','cuke','onion','cheese','egg','meat','lettuce','eggplant','water','flour','sugar'],menu:['sandwich','toast','omelette','greens','steak','burger','breakfast','onionsoup','club','cooler','moussaka','pizza']},
  snow:{n:['Snow camp','Kar kampı'],pantry:['potato','carrot','onion','meat','mushroom','cheese','corn','cocoa','water','bread','flour','sugar'],menu:['slaw','hotcocoa','roast','raclette','skewer','cornmelt','cornsoup','carrotjuice','broth','mushsoup','shroompizza','cocoacake','fudge','carrotcake']},
  tropic:{n:['Tropic shore','Tropik kıyı'],pantry:['banana','mango','pineapple','coconut','fish','rice','shrimp','avocado','water','lemon','flour','sugar'],menu:['fruit','island','smoothie','grill','cocomilk','fritter','poke','cocorice','punch','curry','bananabread','toffee']},
  volcano:{n:['Volcano','Yanardağ'],pantry:['chili','tomato','meat','pepper','corn','rice','egg','strawberry','eggplant','water','flour','sugar'],menu:['elote','strawjuice','salsa','taco','fajita','embers','lavashake','huevos','lavarice','chilipot','smoked','ashsoup','hotpizza','berrycake','candy']},
  farm:{n:['Farm yard','Çiftlik'],pantry:['egg','lettuce','tomato','carrot','corn','cheese','strawberry','potato','water','onion','flour','sugar'],menu:['slaw','carrotjuice','omelette','eggsalad','strawjuice','cornmelt','raclette','cornsoup','farmbake','custard','jam','berrycake','carrotcake']},
  market:{n:['Night market','Gece pazarı'],pantry:['rice','shrimp','mushroom','meat','pepper','chili','eggplant','lettuce','water','carrot','flour','sugar'],menu:['syrup','carrotjuice','skewer','lettucewrap','fajita','friedrice','dumpling','mushbroth','smoked','fireplate','ashsoup']}};
/** The plan of every kitchen, a square of it per letter, thirteen across. '.' floor, 't' floor with the trolley's rails, '~' water, lava or ice (food flies over it), ' ' nothing.
    Counters: '#' bare, 0-9 a b the pantry's sources, K board, P pot, N pan, M mixer, V oven, S sink, R clean plates, D dirty ones come back, H hatch, X bin, E extinguisher. */
const MAPS={
  // one open deck, the trolley down the middle
  ferry:[' 7#KKM#VNNP8 ','0.....t.....#','1.....t.....H','2.....t.....H','#.....t.....D','X.....t.....4','3.....t.....#',' 5a6b9##SR#E '],
  // a carriage cut in two by a long counter: one door, everything else is thrown or handed over
  train:[' 8#NNP#VM#9# ','0.....#.....#','1.....K.....H','2.....#.....H','3.....K.....D','4.....#.....R','5...........S',' 67ab#X##E## '],
  // a round cabin with the stoves in the middle of it
  snow:['  #012345##  ',' #.........# ','6...........H','7...NNPV....H','8...#KK#....D','9...........R',' a.........S ','  b#M#X#E##  '],
  // two shores and a river with a bridge
  tropic:[' 01#KK#V234# ','5.....~.....#','#.....~.....H','6...........H','7...........D','8.....~.....R','9.....~.....S',' ab#NN#PMXE# '],
  // a ledge with a corner missing and cracks of lava
  volcano:[' 012KK#3#    ','4.....t.#5#  ','6..~~.t....# ','7..~~.t.~~..H','8.....t.~~..H','9.....t.....D','a...........R',' bSPNN#VMXE# '],
  // the kitchen, a door, and the garden it picks from
  farm:[' #KKMVNNP### ','S...........#','R...........H','#...........H','X...........D',' #E##..##### ',' #........#  ','0........5   ','1........6   ',' 234789ab#   '],
  // lanes between the stalls
  market:[' 01#NNPV#23# ','4...........5','#..#K##K#...H','6...........H','7...........D','8..#M##X#...R','9...........S',' ab#E####### ']};
if(typeof module!=='undefined'){Object.assign(globalThis,{FOODS,DISHES,KITCHENS,SOURCE,GROWS,MAPS});module.exports={FOODS,DISHES,KITCHENS}}
