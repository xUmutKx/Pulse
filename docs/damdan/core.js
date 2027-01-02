/* Off the Roof: what is true in the world. Everything that moves is worked out from the tick alone, so two pages that hold the same course and the same tick see the same
   thing; only the players themselves have to be told. Nothing here draws or makes a sound (W.on hears what happened). Lengths are tiles, y grows downwards, 60 ticks a second. */
const GW=34,GH=18,PW=.62,PH=.86,DT=1/60,GR=44,JV=16;
/* w h: cells it covers. rot: 1 turns four ways, 2 two ways. flip: has a left and a right. cat: help, move, trap, odd. */
const ITEMS={
  plank:{w:4,h:1,rot:2,cat:'help',t:['Plank','Kalas'],d:['Somewhere to stand.','Basacak bir yer.']},
  crate:{w:1,h:1,cat:'help',t:['Fruit crate','Meyve kasası'],d:['Small, but it is a step.','Küçük, ama bir basamak.']},
  barrel:{w:2,h:2,cat:'help',t:['Water barrel','Su bidonu'],d:['Stops slippers as well.','Terlikleri de durdurur.']},
  corner:{w:3,h:3,rot:1,cells:[[0,0],[0,1],[0,2],[1,2],[2,2]],cat:'help',t:['Scaffold corner','İskele köşesi'],d:['A wall and a floor in one.','Hem duvar hem zemin.']},
  tiles:{w:3,h:1,cat:'help',t:['Loose tiles','Oynak kiremit'],d:['They give way half a second after you step on.','Bastıktan yarım saniye sonra çöker.']},
  basket:{w:2,h:1,rot:2,cat:'move',t:['Shopping basket','Sarkıtma sepeti'],d:['Goes up and down on its rope. Turned, it goes sideways.','İpinde inip çıkar. Çevirirsen yana gider.']},
  trays:{w:1,h:1,flip:1,cat:'move',t:['Tea trays','Çay tepsileri'],d:['Four trays going round. Mind your step.','Dönen dört tepsi. Ayağını denk al.']},
  belt:{w:4,h:1,flip:1,cat:'move',t:['Treadmill','Koşu bandı'],d:['Nobody runs on it. It runs you.','Üstünde kimse koşmuyordu. Şimdi o seni koşturur.']},
  bed:{w:2,h:1,rot:1,cat:'move',t:['Old mattress','Yaylı yatak'],d:['Throws you the way it faces.','Baktığı yöne fırlatır.']},
  fan:{w:1,h:1,rot:1,cat:'move',t:['Fan','Vantilatör'],d:['Blows six tiles far. Facing up, it carries you.','Altı kare öteye üfler. Yukarı bakarsa taşır.']},
  soap:{w:3,h:1,cat:'odd',t:['Carpet washing day','Halı yıkama günü'],d:['Soap. You will not stop where you want.','Sabun. İstediğin yerde duramazsın.']},
  tar:{w:3,h:1,cat:'odd',t:['Fresh tar','Taze zift'],d:['Slow feet, short jumps.','Ayak yavaş, sıçrayış kısa.']},
  flap:{w:1,h:1,rot:1,pair:7,cat:'odd',t:['Cat flaps','Kedi kapıları'],d:['In through one, out of the other.','Birinden gir, öbüründen çık.']},
  magnet:{w:1,h:1,cat:'odd',t:['Scrap magnet','Hurda mıknatısı'],d:['Pulls everyone close. Its middle is sharp.','Herkesi çeker. Ortası sivri.']},
  cactus:{w:1,h:1,cat:'trap',t:['Cactus','Kaktüs'],d:['Do not touch.','Dokunma.']},
  aerial:{w:3,h:1,rot:2,cat:'trap',t:['Broken aerials','Kırık antenler'],d:['Three tiles of sharp ends.','Üç kare sivri uç.']},
  slipper:{w:1,h:1,rot:1,cat:'trap',t:["Auntie's slipper",'Teyzenin terliği'],d:['It never misses by much.','Pek ıskalamaz.']},
  melon:{w:1,h:1,flip:1,cat:'trap',t:['Melon thrower','Karpuz mancınığı'],d:['Lobs a melon high over the roofs.','Karpuzu damların üstünden aşırır.']},
  gas:{w:1,h:1,cat:'trap',t:['Gas bottle','Tüp'],d:['Swings on four tiles of chain.','Dört karelik zincirde sallanır.']},
  blades:{w:1,h:1,flip:1,cat:'trap',t:['Ceiling fan','Tavan pervanesi'],d:['No ceiling any more. Still turning.','Tavan kalmadı, o hâlâ dönüyor.']},
  robot:{w:5,h:1,rot:2,cat:'trap',t:['Robot vacuum','Robot süpürge'],d:['Patrols five tiles with a knife taped on.','Bıçak bantlanmış, beş karede devriye gezer.']},
  trap:{w:2,h:1,cat:'trap',t:['Mousetrap','Fare kapanı'],d:['Looks like a floor for a quarter of a second.','Çeyrek saniye zemin gibi durur.']},
  cooker:{w:1,h:1,cat:'trap',t:['Pressure cooker','Düdüklü tencere'],d:['When it whistles, be two tiles away.','Düdük çalınca iki kare uzakta ol.']},
  bead:{w:1,h:1,cat:'gift',t:['Evil eye bead','Nazar boncuğu'],d:['Two socks for whoever carries it to the tea.','Çaya kadar taşıyana iki çorap.']},
  hammer:{w:1,h:1,cat:'gone',t:['Hammer','Çekiç'],d:['Takes one thing off the course.','Parkurdan bir şeyi kaldırır.']},
  sledge:{w:3,h:3,cat:'gone',t:['Wrecking day','Yıkım günü'],d:['Clears three by three tiles.','Üçe üç kareyi temizler.']}};
/* things with a rule of their own */
Object.assign(ITEMS,{awning:{w:3,h:1,cat:'move',t:['Shop awning','Dükkân tentesi'],d:['Jump up through it, stand on top.','Alttan içinden geç, üstüne bas.']},
  blink:{w:3,h:1,cat:'move',t:['Neon sign','Neon tabela'],d:['A floor that switches off and on.','Yanıp söner. Sönükken yoktur.']},
  coffee:{w:1,h:1,cat:'move',t:['Turkish coffee','Türk kahvesi'],d:['Touch it and you run much faster for a while.','Dokunan bir süre çok hızlı koşar.']},
  lokum:{w:1,h:1,cat:'move',t:['Turkish delight','Lokum'],d:['Gives one extra jump in the air.','Havada bir sıçrama daha verir.']},
  balloon:{w:1,h:1,cat:'move',t:['Balloon seller','Baloncu'],d:['Makes you light for a while. Long floating jumps.','Bir süre hafifletir. Uzun, süzülen sıçrayış.']},
  brolly:{w:1,h:1,cat:'move',t:['Old umbrella','Eski şemsiye'],d:['Whoever takes it falls slowly for a while.','Alan bir süre yavaş düşer.']},
  net:{w:1,h:4,cat:'move',t:['Fishing net','Balık ağı'],d:['Hold jump to climb it.','Sıçramayı basılı tut, tırman.']},
  lodos:{w:6,h:2,cat:'move',t:['South-west wind','Lodos'],d:['Gusts shove everybody sideways now and then.','Ara ara esip herkesi yana iter.']},
  honey:{w:1,h:3,cat:'help',t:['Molasses wall','Pekmez duvarı'],d:['Cling to it without sliding.','Yapışırsın, kaymazsın.']},
  drum:{w:2,h:2,cat:'trap',t:['Ramadan drum','Davul'],d:['Booms you far away. Does not kill.','Uzağa savurur. Öldürmez.']},
  speaker:{w:1,h:1,cat:'trap',t:['Wedding speaker','Düğün hoparlörü'],d:['Every beat pushes everybody away.','Her vuruşta yakındakileri iter.']},
  ayran:{w:1,h:1,cat:'trap',t:['Heavy ayran','Koyu ayran'],d:['Makes you sleepy. Slow run, low jump.','Uyku basar. Yavaş koşu, alçak sıçrayış.']},
  mirror:{w:1,h:2,cat:'trap',t:['Wardrobe mirror','Dolap aynası'],d:['Left and right swap for a while.','Bir süre sağ sol yer değiştirir.']},
  icecream:{w:1,h:1,cat:'trap',t:['Maras ice cream','Maraş dondurması'],d:['You stop to watch the trick. Frozen for a second.','Numarayı izlersin. Bir saniye donarsın.']},
  sign:{w:1,h:2,cat:'trap',t:['Detour sign','Yol çalışması tabelası'],d:['Sends you back to where you started.','Seni başa gönderir.']}});
Object.assign(ITEMS,{pepper:{w:1,h:1,cat:'trap',t:['Urfa pepper','İsot'],d:['Your mouth burns. You cannot stop running for a while.','Ağzın yanar. Bir süre duramazsın.']},
  hiccup:{w:1,h:1,cat:'trap',t:['Roasted chickpeas','Leblebi'],d:['Gives hiccups. You hop whether you like or not.','Hıçkırık tutar. İstesen de istemesen de zıplarsın.']},
  skates:{w:1,h:1,cat:'trap',t:['Roller skates','Paten'],d:['Fast, and no brakes.','Hızlısın ama fren yok.']},
  sack:{w:1,h:1,cat:'trap',t:['Porter\'s basket','Hamal küfesi'],d:['Heavy. Falls fast and cannot wall jump.','Ağırdır. Hızlı düşersin, duvardan sıçrayamazsın.']},
  hourglass:{w:1,h:1,cat:'trap',t:['Egg timer','Kum saati'],d:['Two seconds later you are back where you touched it.','İki saniye sonra dokunduğun yere dönersin.']},
  boots:{w:1,h:1,cat:'move',t:['Rubber boots','Lastik çizme'],d:['Much higher jumps for a while.','Bir süre çok daha yükseğe sıçrarsın.']},
  charm:{w:1,h:1,cat:'move',t:['Lucky charm','Muska'],d:['Saves you from the next hit.','Seni bir kazadan korur.']},
  cart:{w:1,h:1,cat:'move',t:['Chestnut cart','Kestane arabası'],d:['Fires you up and forward. Flip it to aim.','Yukarı ve ileri fırlatır. Çevirip yönünü seç.']},
  cable:{w:2,h:1,cat:'move',t:['Cable car','Teleferik'],d:['Carries you one way, then starts again.','Tek yöne taşır, sonra baştan gelir.']},
  hammock:{w:3,h:1,cat:'move',t:['Hammock','Hamak'],d:['Sink slowly, jump again from it.','Yavaşça gömülürsün, içinden yine sıçrarsın.']},
  bubble:{w:2,h:3,cat:'move',t:['Washtub bubbles','Köpük bulutu'],d:['Inside, you float upwards.','İçinde yukarı süzülürsün.']},
  smoke:{w:1,h:5,cat:'move',t:['Stove chimney','Soba bacası'],d:['Puffs now and then and lifts you high.','Ara ara tüter ve seni yukarı kaldırır.']},
  mud:{w:3,h:1,cat:'help',t:['Potter\'s clay','Çömlekçi çamuru'],d:['You can walk on it but not jump from it.','Yürünür ama üstünden sıçranmaz.']},
  ice:{w:3,h:1,cat:'help',t:['Ice block','Buz kalıbı'],d:['Melts away after seven seconds.','Yedi saniye sonra erir gider.']},
  shutter:{w:1,h:3,cat:'help',t:['Shop shutter','Kepenk'],d:['Comes down five seconds into the run.','Koşu başladıktan beş saniye sonra iner.']},
  thorn:{w:1,h:1,cat:'trap',t:['Prickly box','Dikenli kutu'],d:['Safe to stand on, sharp on the sides.','Üstü güvenli, yanları batar.']},
  bees:{w:1,h:1,cat:'trap',t:['Beehive','Arı kovanı'],d:['The bees circle wider, then closer.','Arılar açılır, sonra yaklaşır.']},
  steam:{w:1,h:4,cat:'trap',t:['Bathhouse steam','Hamam buharı'],d:['Scalds in bursts. Wait for the gap.','Fışkırınca haşlar. Arasını bekle.']},
  ball:{w:1,h:3,cat:'trap',t:['Street football','Mahalle topu'],d:['Bounces and knocks you off your feet.','Seker ve seni devirir.']}});
/* [ticks it lasts] of what a touch gives */
const TOUCH={coffee:240,ayran:180,mirror:200,balloon:220,brolly:300,lokum:400,icecream:60,sign:1,drum:1,pepper:150,hiccup:180,skates:220,sack:200,hourglass:120,boots:260,charm:900,cart:1};
const MAPS={
  laundry:{t:['Laundry day','Çamaşır günü'],land:[[0,12,6,6],[11,13,3,5],[18,12,3,6],[27,11,7,7],[13,11,1,2]],start:[1.2,12],goal:[30,11],
    /* nothing may be put here, so that everybody can set off and arrive */keep:[[0,7,6,5],[28,6,6,5]]},
ferry:{rule:'rock',t:['Ferry pier','Vapur iskelesi'],land:[[0,13,6,5],[9,14,3,1],[15,13,4,1],[22,14,3,1],[27,13,7,5]],start:[1.2,13],goal:[30,13],keep:[[0,8,6,5],[28,8,6,5]]},
market:{rule:'bounce',t:['Night market','Gece pazarı'],land:[[0,14,6,4],[8,12,3,6],[13,14,4,4],[19,12,3,6],[24,14,1,4],[27,14,7,4]],start:[1.2,14],goal:[30,14],keep:[[0,9,6,5],[28,9,6,5]]},
stairs:{t:['Galata stairs','Galata merdivenleri'],land:[[0,15,6,3],[8,14,4,4],[13,12,4,6],[18,11,4,6],[23,9,3,9],[27,8,7,10]],start:[1.2,15],goal:[30,8],keep:[[0,10,6,5],[28,3,6,5]]},
down:{rule:'fast',t:['Downhill street','Yokuş aşağı'],land:[[0,7,6,11],[8,9,4,9],[14,11,4,7],[21,13,4,5],[27,14,7,4]],start:[1.2,7],goal:[30,14],keep:[[0,2,6,5],[28,9,6,5]]},
chimneys:{t:['Chimney row','Bacalar'],land:[[0,12,6,6],[8,11,2,7],[12,13,2,5],[16,11,2,7],[20,13,2,5],[23,11,2,7],[27,12,7,6]],start:[1.2,12],goal:[30,12],keep:[[0,7,6,5],[28,7,6,5]]},
bridge:{rule:'wind2',t:['Washing bridge','Çamaşır köprüsü'],land:[[0,11,6,7],[10,12,14,1],[27,11,7,7]],start:[1.2,11],goal:[30,11],keep:[[0,6,6,5],[28,6,6,5]]},
well:{t:['The courtyard','Avlu'],land:[[0,11,6,7],[8,13,4,5],[14,13,5,5],[21,13,4,5],[27,11,7,7]],start:[1.2,11],goal:[30,11],keep:[[0,6,6,5],[28,6,6,5]]},
site:{t:['Building site','İnşaat'],land:[[0,14,6,4],[8,13,5,1],[15,11,4,1],[21,13,3,1],[24,10,2,1],[27,9,7,9]],start:[1.2,14],goal:[30,9],keep:[[0,9,6,5],[28,4,6,5]]},
cave:{rule:'wind',t:['Cave hotel','Mağara oteli'],land:[[0,12,6,6],[8,13,18,5],[11,6,5,1],[19,6,5,1],[27,12,7,6]],start:[1.2,12],goal:[30,12],keep:[[0,7,6,5],[28,7,6,5]]},
snow:{rule:'ice',t:['Snowed village','Karlı köy'],land:[[0,13,6,5],[8,14,5,4],[15,12,4,6],[22,11,3,7],[27,10,7,8]],start:[1.2,13],goal:[30,10],keep:[[0,8,6,5],[28,5,6,5]]},
train:{rule:'belt',t:['Train roofs','Tren damları'],land:[[0,12,6,6],[7,12,5,2],[14,12,5,2],[21,12,5,2],[27,12,7,6]],start:[1.2,12],goal:[30,12],keep:[[0,7,6,5],[28,7,6,5]]},
fair:{rule:'light',t:['Funfair','Lunapark'],land:[[0,13,6,5],[9,11,3,1],[13,14,3,1],[18,10,3,1],[23,14,3,1],[27,13,7,5]],start:[1.2,13],goal:[30,13],keep:[[0,8,6,5],[28,8,6,5]]},
towers:{rule:'spring',t:['Two towers','İki kule'],land:[[0,8,6,10],[8,10,4,8],[15,12,4,6],[21,10,4,8],[27,8,7,10]],start:[1.2,8],goal:[30,8],keep:[[0,3,6,5],[28,3,6,5]]}};

const turned=(d,r)=>{const o=r&1;if(!d.cells){const w=o?d.h:d.w,h=o?d.w:d.h,l=[];for(let y=0;y<h;y++)for(let x=0;x<w;x++)l.push([x,y]);return{w,h,l}}let l=d.cells,w=d.w,h=d.h;for(let i=0;i<r;i++){l=l.map(([x,y])=>[h-1-y,x]);[w,h]=[h,w]}return{w,h,l}};
const DIR=[[1,0],[0,1],[-1,0],[0,-1]];
/** the cells an item covers, its second end too */
function cellsOf(o){const d=ITEMS[o.k],s=turned(d,o.r||0),l=s.l.map(([x,y])=>[x+o.x,y+o.y]);if(d.pair){const[a,b]=DIR[o.r||0];l.push([o.x+a*d.pair,o.y+b*d.pair])}return l}
function canPut(map,items,o){const d=ITEMS[o.k],c=cellsOf(o);if(d.cat==='gone')return o.x>=0&&o.y>=0&&o.x+d.w<=GW&&o.y+d.h<=GH;
  for(const[x,y]of c){if(x<0||y<1||x>=GW||y>=GH)return false;for(const[a,b,w,h]of map.land)if(x>=a&&x<a+w&&y>=b&&y<b+h)return false;for(const[a,b,w,h]of map.keep)if(x>=a&&x<a+w&&y>=b&&y<b+h)return false}
  for(const i of items)for(const[x,y]of cellsOf(i))for(const q of c)if(q[0]===x&&q[1]===y)return false;return true}
const hitBy=(items,o)=>{const d=ITEMS[o.k];return items.filter(i=>cellsOf(i).some(([x,y])=>x>=o.x&&x<o.x+d.w&&y>=o.y&&y<o.y+d.h))};

const SOLID={mud:1,ice:1,shutter:1,thorn:1,honey:1,plank:1,crate:1,barrel:1,corner:1,tiles:1,belt:1,bed:1,fan:1,soap:1,tar:1,slipper:1,melon:1,trap:1,cooker:1};
/** The course as the players meet it. cell: 0 air, 1 roof, id+2 an item. */
function build(map,items){const W={map,items,cell:new Int16Array(GW*GH),by:{},mov:[],haz:[],fld:[],gate:[],bead:[],gone:{},tch:[],on:null,live:1,ign:null},put=(x,y,v)=>{if(x>=0&&y>=0&&x<GW&&y<GH)W.cell[y*GW+x]=v};
  for(const[a,b,w,h]of map.land)for(let y=b;y<b+h;y++)for(let x=a;x<a+w;x++)put(x,y,1);
  for(const o of items){W.by[o.id]=o;if(SOLID[o.k])for(const[x,y]of cellsOf(o))put(x,y,o.id+2)}
  const wall=(x,y)=>x<0||x>=GW||y>=GH?1:y<0?0:W.cell[y*GW+x];
  for(const o of items){const r=o.r||0,f=o.f?-1:1,cx=o.x+.5,cy=o.y+.5,ph=(o.id*53)%97,z=(k,R,m)=>{const q={k,o,id:o.id,x:cx,y:cy,ph,...m};q.b=[cx-R,cy-R,cx+R,cy+R];W.haz.push(q);return q};
    const d=ITEMS[o.k];
    if(TOUCH[o.k])W.tch.push({o,x0:o.x,y0:o.y,x1:o.x+d.w,y1:o.y+d.h});
    else if(o.k==='awning'||o.k==='blink')W.mov.push({k:o.k==='blink'?'blink':'line',o,x:o.x,y:o.y,w:d.w,ax:0,ay:0,R:0,s:0,ph});
    else if(o.k==='net')W.fld.push({k:'net',o,x0:o.x,y0:o.y,x1:o.x+1,y1:o.y+d.h});
    else if(o.k==='lodos')W.fld.push({k:'gust',o,f,x0:o.x,y0:o.y,x1:o.x+d.w,y1:o.y+d.h});
    else if(o.k==='speaker')W.fld.push({k:'beat',o,cx,cy,x0:cx-3,y0:cy-3,x1:cx+3,y1:cy+3});
    else if(o.k==='cable')W.mov.push({k:'cable',o,x:o.x,y:o.y,w:2,ph});
    else if(o.k==='hammock'||o.k==='bubble'||o.k==='smoke')W.fld.push({k:o.k,o,x0:o.x,y0:o.y,x1:o.x+d.w,y1:o.y+d.h});
    else if(o.k==='ball')W.fld.push({k:'ball',o,ph,x0:o.x-1,y0:o.y-1,x1:o.x+2,y1:o.y+4});
    else if(o.k==='thorn'){for(const e of[0,1]){const q=z('box',2,{w:.3,h:.5});q.x=o.x+e;q.y=o.y+.6;q.b=[o.x-2,o.y-2,o.x+3,o.y+3]}}
    else if(o.k==='bees')z('bees',2.6,{});
    else if(o.k==='steam'){const q=z('steam',1,{});q.y=o.y;q.b=[o.x-1,o.y-1,o.x+2,o.y+5]}
    else if(o.k==='basket')W.mov.push({k:'line',o,x:o.x,y:o.y+.55,w:r&1?2:2,ax:r&1?1:0,ay:r&1?0:1,R:2.6,s:.026,ph});
    else if(o.k==='trays')for(let i=0;i<4;i++)W.mov.push({k:'ring',o,x:cx-.85,y:cy,w:1.7,R:2.4,s:.014*f,ph:i*Math.PI/2});
    else if(o.k==='fan'){const[a,b]=DIR[(r+3)%4];let n=0;while(n<6&&!wall(o.x+a*(n+1),o.y+b*(n+1)))n++;const x0=o.x+(a>0?1:a<0?-n:0),y0=o.y+(b>0?1:b<0?-n:0);W.fld.push({k:'fan',o,a,b,n,x0,y0,x1:x0+(a?n:1),y1:y0+(b?n:1)})}
    else if(o.k==='magnet'){W.fld.push({k:'mag',o,cx,cy,x0:cx-4.5,y0:cy-4.5,x1:cx+4.5,y1:cy+4.5});z('core',1,{R:.42})}
    else if(o.k==='flap'){const[a,b]=DIR[r];W.gate.push([cx,cy,cx+a*7,cy+b*7,o.id])}
    else if(o.k==='bead')W.bead.push({x:cx,y:cy,o});
    else if(o.k==='cactus')z('box',1,{w:.76,h:.84});
    else if(o.k==='aerial'){const q=z('box',3,{w:r&1?.7:2.8,h:r&1?2.8:.7});q.x=o.x+(r&1?.5:1.5);q.y=o.y+(r&1?1.5:.5);q.b=[q.x-2,q.y-2,q.x+2,q.y+2]}
    else if(o.k==='gas')z('gas',5,{R:3.9});
    else if(o.k==='blades')z('blades',2.6,{s:.055*f});
    else if(o.k==='robot'){const q=z('robot',6,{ax:r&1?0:1,ay:r&1?1:0});q.x=o.x+(r&1?.5:2.5);q.y=o.y+(r&1?2.5:.5);q.b=[q.x-3,q.y-3,q.x+3,q.y+3]}
    else if(o.k==='cooker')z('cook',2.6,{});
    else if(o.k==='slipper'){const[a,b]=DIR[r];let n=0;while(n<36&&!wall(o.x+a*(n+1),o.y+b*(n+1)))n++;const q=z('shot',1,{a,b,n:n+.2,T:112,v:.16});q.b=[Math.min(cx,cx+a*n)-1,Math.min(cy,cy+b*n)-1,Math.max(cx,cx+a*n)+1,Math.max(cy,cy+b*n)+1]}
    else if(o.k==='melon'){const q=z('lob',1,{vx:f*7.2/60,T:170});let a=8;for(;a<400;a++){const[x,y]=lobAt(q,a);if(wall(Math.floor(x),Math.floor(y)))break}q.n=a;q.b=[f>0?cx-1:cx-7.2*a/60-1,-6,f>0?cx+7.2*a/60+1:cx+1,GH+1]}}
  return W}
const lobAt=(q,a)=>[q.x+q.vx*a,q.y-.6-.235*a+.0029*a*a];
const ballAt=(o,ph,t)=>[o.x+.5,o.y+2.6-Math.abs(Math.sin((t+ph)*.045))*2.2];
const beesAt=(q,t)=>{const R=.5+1.5*Math.abs(Math.sin((t+q.ph)*.018));return[0,1,2].map(i=>[q.x+Math.cos(t*.07+i*2.09)*R,q.y+Math.sin(t*.07+i*2.09)*R])};
const movAt=(m,t)=>m.k==='cable'?[m.x+((t*.045+m.ph)%10),(t*.045+m.ph)%10<7?m.y:999]:m.k==='blink'?[m.x,(t+m.ph)%230<140?m.y:999]:m.k==='line'?[m.x+m.ax*m.R*Math.sin(t*m.s+m.ph),m.y+m.ay*m.R*Math.sin(t*m.s+m.ph)]:[m.x+m.R*Math.cos(t*m.s+m.ph),m.y+m.R*Math.sin(t*m.s+m.ph)-.15];
const gasAt=(q,t)=>{const a=1.22*Math.sin(t*.034+q.ph);return[q.x+Math.sin(a)*q.R,q.y+Math.cos(a)*q.R,a]};
const robotAt=(q,t)=>{const s=(t*.05+q.ph)%8,u=s<4?s-2:6-s;return[q.x+q.ax*u,q.y+q.ay*u,s<4?1:-1]};
/** 0..1 while it whistles, 2 while it bursts */
const cookAt=(q,t)=>{const s=(t+q.ph*3)%290;return s>264?2:s>190?(s-190)/74:0};
/** calls f(x, y, age, n) for every shot in the air */
function shots(q,t,f){let n=Math.floor((t-q.ph)/q.T);for(;n>=0;n--){const a=t-q.ph-n*q.T;if(q.k==='shot'?a*q.v>q.n:a>q.n)return;const p=q.k==='shot'?[q.x+q.a*(.3+a*q.v),q.y+q.b*(.3+a*q.v)]:lobAt(q,a);if(f(p[0],p[1],a,n))return true}}
const circ=(x,y,r,p)=>{const a=Math.max(p.x+.1,Math.min(x,p.x+PW-.1))-x,b=Math.max(p.y+.1,Math.min(y,p.y+PH-.06))-y;return a*a+b*b<r*r};
function hurts(q,p,t){const cx=p.x+PW/2,cy=p.y+PH/2,b=q.b;if(cx<b[0]||cx>b[2]||cy<b[1]||cy>b[3])return false;
  switch(q.k){case'box':return Math.abs(cx-q.x)<q.w/2+PW/2-.12&&Math.abs(cy-q.y)<q.h/2+PH/2-.1;case'core':return circ(q.x,q.y,q.R,p);case'gas':{const g=gasAt(q,t);return circ(g[0],g[1],.6,p)}case'robot':{const g=robotAt(q,t);return circ(g[0],g[1],.46,p)}
    case'blades':{const a=t*q.s+q.ph,x=cx-q.x,y=cy-q.y,u=Math.abs(x*Math.cos(a)+y*Math.sin(a)),v=Math.abs(-x*Math.sin(a)+y*Math.cos(a));return u<2.15&&v<.36}
    case'bees':return beesAt(q,t).some(([x,y])=>circ(x,y,.18,p));case'steam':return(t+q.ph*2)%210>140&&Math.abs(cx-q.x)<.4+PW/2-.12&&cy>q.y&&cy<q.y+4;case'cook':return cookAt(q,t)===2&&circ(q.x,q.y,2.1,p);case'shot':return!!shots(q,t,(x,y)=>circ(x,y,.27,p));case'lob':return!!shots(q,t,(x,y)=>circ(x,y,.42,p))}return false}

/* s: 0 running, 1 out, 2 at the table. g on the ground, m the mover stood on, w the wall touched, b c: jump asked a moment ago, ground left a moment ago */
const body=(x,y)=>({x,y:y-PH,vx:0,vy:0,g:1,m:-1,w:0,wt:0,b:0,c:0,j:0,up:0,lk:0,sf:0,on:0,ot:0,th:0,tt:0,cd:0,co:0,s:0,f:1,kb:-1,kk:'',t:0,fx:'',ft:0,aj:0,tc:0,hn:0,rx:0,ry:0});
const twin=p=>({x:p.x,y:p.y,vx:p.vx,vy:p.vy,g:p.g,m:p.m,w:p.w,wt:p.wt,b:p.b,c:p.c,j:p.j,up:p.up,lk:p.lk,sf:p.sf,on:p.on,ot:p.ot,th:p.th,tt:p.tt,cd:p.cd,co:p.co,s:p.s,f:p.f,kb:p.kb,kk:p.kk,t:p.t,fx:p.fx,ft:p.ft,aj:p.aj,tc:p.tc,hn:p.hn,rx:p.rx,ry:p.ry});
function solid(W,cx,cy,p,t){if(cx<0||cx>=GW)return 1;if(cy<0||cy>=GH)return 0;const c=W.cell[cy*GW+cx];if(c>1&&W.by[c-2].k==='tiles'&&(p.th===c-1||W.gone[c-2]>t))return 0;if(c>1){const k=W.by[c-2].k;if(k==='ice'&&t>420||k==='shutter'&&t<300)return 0}return c}
const SURF={mud:5,soap:1,tar:2,belt:3};
function step(p,d,j,t,W){if(p.s)return;const on=W.on,RL=W.map.rule;p.t=t;
  if(p.m>=0){const m=W.mov[p.m],a=movAt(m,t-1),b=movAt(m,t);if(b[1]>900){p.m=-1;p.g=0}else{slide(p,b[0]-a[0],t,W);p.y=b[1]-PH}}
  if(p.ft>0&&--p.ft===0){if(p.fx==='hourglass'){p.x=p.rx;p.y=p.ry;p.vx=p.vy=0;p.m=-1}p.fx='';p.aj=0}const e_=p.fx;if(e_==='icecream'){d=0;j=0}else if(e_==='mirror')d=-d;else if(e_==='pepper'&&!d)d=p.f;else if(e_==='hiccup')j=t%42<9?1:0;
  const sf=p.sf,mx=(sf===2?3:8.2)*(RL==='fast'&&d>0?1.18:1)*(e_==='coffee'?1.55:e_==='ayran'?.5:e_==='skates'?1.35:sf===5?.7:1),ac=p.lk>0?6:p.g?(sf===1?8:72):46,de=p.lk>0||e_==='skates'?0:p.g?(sf===1?2.5:80):20;if(p.lk>0)p.lk--;
  if(d){p.f=d;const over=p.vx*d>mx;if(!over)p.vx=d>0?Math.min(mx,p.vx+ac*DT):Math.max(-mx,p.vx-ac*DT);else p.vx-=d*10*DT}else p.vx=p.vx>0?Math.max(0,p.vx-de*DT):Math.min(0,p.vx+de*DT);
  if(p.tt>0&&--p.tt===0)p.th=0;if(p.cd>0)p.cd--;
  const cx=p.x+PW/2,cy=p.y+PH/2;
  let net_=0;for(const q of W.fld)if(cx>q.x0&&cx<q.x1&&cy>q.y0&&cy<q.y1){if(q.k==='net')net_=1;else if(q.k==='hammock'){if(p.vy>.8)p.vy=.8;p.vx*=.86;p.c=6}else if(q.k==='bubble'){p.vy=Math.max(-6,p.vy-1.8*GR*DT);p.g=0;p.m=-1}else if(q.k==='smoke'){if(t%180<80){p.vy=Math.max(-10,p.vy-(GR+34)*DT);p.g=0;p.m=-1}}else if(q.k==='ball'){const[x,y]=ballAt(q.o,q.ph,t);if(p.lk<=0&&circ(x,y,.4,p)){p.vx=(cx<x?-1:1)*12;p.vy=-11;p.lk=14;p.g=0;p.m=-1;on&&on('gate',p)}}else if(q.k==='gust'){if(t%200<110)p.vx+=q.f*52*DT}else if(q.k==='beat'){if(t%90===0){const x=cx-q.cx,y=cy-q.cy,l=Math.hypot(x,y)||1;if(l<3){p.vx=x/l*13;p.vy=y/l*10-5;p.lk=10;p.g=0;p.m=-1}}}else if(q.k==='fan'){const e=q.a?Math.abs(cx-q.o.x-.5):Math.abs(cy-q.o.y-.5),k=1-e/8;if(q.b){p.vy+=q.b*(GR+46*k)*DT;if(q.b<0&&p.vy<-10)p.vy=-10;if(q.b<0)p.g=0}else p.vx+=q.a*(70*k)*DT}else{const x=q.cx-cx,y=q.cy-cy,l=Math.hypot(x,y)||1;if(l<4.5){const k=(4+34*(1-l/4.5))*DT/l;p.vx+=x*k;p.vy+=y*k}}}
  if(j&&!p.j)p.b=7;else if(p.b>0)p.b--;if(sf===5)p.c=0;else if(p.g)p.c=6;else if(p.c>0)p.c--;if(e_==='sack')p.wt=0;if(p.wt>0)p.wt--;
  if(p.b>0&&!p.c&&!p.wt&&p.aj){p.vy=-JV*.9;p.b=p.aj=0;p.up=1;on&&on('jump',p)}
  if(p.b>0){if(p.c>0){p.vy=-JV*(sf===2||e_==='ayran'?.72:e_==='boots'?1.3:1)*(RL==='spring'?1.12:1);p.b=p.c=0;p.g=0;p.up=1;if(p.m>=0){const m=W.mov[p.m],a=movAt(m,t-1),b=movAt(m,t);p.vx+=(b[0]-a[0])*30}p.m=-1;on&&on('jump',p)}else if(p.wt>0){p.vy=-14.2;p.vx=-p.w*8.8;p.b=p.wt=0;p.lk=9;p.up=1;on&&on('jump',p)}}
  p.j=j?1:0;if(RL==='wind'&&t%240<100)p.vx-=30*DT;else if(RL==='wind2'&&t%240<100)p.vx+=(((t/240)|0)%2?-30:30)*DT;p.vy+=GR*DT*(RL==='light'?.82:1)*(p.up&&!j&&p.vy<0?2.1:1)*(e_==='balloon'?.55:e_==='sack'?1.5:1);if(e_==='brolly'&&p.vy>2.6)p.vy=2.6;if(net_){if(j)p.vy=-5;else if(p.vy>1.5)p.vy=1.5}if(p.hn>0){p.hn--;if(d===p.w&&p.vy>0)p.vy=0}if(p.vy>=0)p.up=0;if(p.wt>3&&d===p.w&&p.vy>3.4)p.vy=3.4;if(p.vy>19)p.vy=19;
  let mx2=p.vx*DT;if(p.g&&sf>=3)mx2+=(sf===3?5:-5)*DT;if(p.g&&p.on===0&&p.m<0){if(RL==='rock')mx2+=Math.sin(t*.025)*2.2*DT;else if(RL==='belt'&&p.x>6&&p.x<26)mx2-=2.6*DT}slide(p,mx2,t,W,1);
  // up and down
  const was=p.y+PH;p.y+=p.vy*DT;const wasOn=p.on;p.g=0;p.sf=0;let land=0;const x0=Math.floor(p.x+.03),x1=Math.floor(p.x+PW-.03);
  if(p.vy>=0){const r=Math.floor(p.y+PH);if(r>Math.floor(was-.001))for(let x=x0;x<=x1;x++){const c=solid(W,x,r,p,t);if(c&&(!land||x===Math.floor(p.x+PW/2)))land=c}
    if(land){p.y=r-PH;const o=land>1?W.by[land-2]:null;if(o&&o.k==='bed'&&!(o.r||0)){p.vy=-22.5;p.up=0;p.on=0;on&&on('bed',p,o)}else if(!o&&RL==='bounce'&&p.vy>8.5){p.vy=-11;p.up=0;p.on=0;on&&on('jump',p)}else{if(p.vy>9)on&&on('land',p);p.vy=0;p.g=1;p.m=-1;p.on=land-1;if(o){p.sf=SURF[o.k]||0;if(p.sf===3&&o.f)p.sf=4}else if(RL==='ice')p.sf=1}}
    else{let hit=-1;for(let i=0;i<W.mov.length;i++){const m=W.mov[i];if(Math.abs(m.x-p.x)>9)continue;const a=movAt(m,t),b=movAt(m,t-1);if(a[1]<900&&b[1]<900&&p.x+PW>a[0]+.05&&p.x<a[0]+m.w-.05&&p.y+PH>=a[1]-(p.m===i?.1:0)&&was<=b[1]+.14){hit=i;p.y=a[1]-PH;break}}if(hit>=0){if(p.vy>9)on&&on('land',p);p.vy=0;p.g=1;p.on=0}p.m=hit}}
  else{p.m=-1;const r=Math.floor(p.y);for(let x=x0;x<=x1;x++){const c=solid(W,x,r,p,t);if(c){p.y=r+1;const o=c>1?W.by[c-2]:null;p.vy=o&&o.k==='bed'&&o.r===2?14:0;break}}}
  if(!p.g)p.on=0;if(p.on&&p.on===wasOn)p.ot++;else p.ot=0;
  if(p.on>1){const o=W.by[p.on-1];if(o.k==='tiles'&&p.ot>30){p.th=p.on;p.tt=150;if(W.live){W.gone[o.id]=t+190;on&&on('fall',p,o)}}else if(o.k==='trap'&&p.ot>15){out(p,o,W);return}}
  if(p.y>GH+.6){out(p,null,W);return}if(p.y<-4){p.y=-4;if(p.vy<0)p.vy=0}
  if(p.cd<=0)for(const g of W.gate){const a=Math.abs(p.x+PW/2-g[0])<.45&&Math.abs(p.y+PH/2-g[1])<.5,b=Math.abs(p.x+PW/2-g[2])<.45&&Math.abs(p.y+PH/2-g[3])<.5;if(a||b){p.x=(a?g[2]:g[0])-PW/2;p.y=(a?g[3]:g[1])-PH/2;p.cd=45;p.m=-1;on&&on('gate',p);break}}
  let in_=0;for(const q of W.tch)if(p.x+PW>q.x0&&p.x<q.x1&&p.y+PH>q.y0&&p.y<q.y1){const o=q.o,k=o.k;in_=o.id+1;if(p.tc===in_)break;on&&on('gate',p);
      if(k==='drum'){const s=p.x+PW/2<o.x+1?-1:1;p.vx=s*15;p.vy=-13;p.lk=16;p.g=0;p.m=-1}else if(k==='sign'){const S=W.map.start;p.x=S[0];p.y=S[1]-PH;p.vx=p.vy=0;p.m=-1}else if(k==='cart'){p.vx=(o.f?-1:1)*17;p.vy=-18;p.lk=18;p.g=0;p.m=-1}else{p.rx=p.x;p.ry=p.y;p.fx=k;p.ft=TOUCH[k];p.aj=k==='lokum'?1:0;if(k==='icecream')p.vx=0}break}p.tc=in_;
  for(const b of W.bead)if(!p.co&&Math.abs(p.x+PW/2-b.x)<.75&&Math.abs(p.y+PH/2-b.y)<.85&&!(W.live&&b.by)){p.co=b.o.id+1;if(W.live){b.by=p;on&&on('bead',p)}}
  for(const q of W.haz)if(!(W.ign&&W.ign.has(q.id))&&hurts(q,p,t)){if(p.fx==='safe')continue;if(p.fx==='charm'){p.fx='safe';p.ft=70;continue}out(p,q.o,W);return}
  const G=W.map.goal;if(p.x+PW>G[0]&&p.x<G[0]+2&&p.y+PH>G[1]-2.2&&p.y<G[1]){p.s=2;on&&on('tea',p)}}
function out(p,o,W){p.s=1;p.kb=o?o.by:-1;p.kk=o?o.k:'fall';if(W.live)for(const b of W.bead)if(b.by===p)b.by=null;W.on&&W.on('out',p,o)}
function slide(p,dx,t,W,own){if(!dx&&!own)return;p.x+=dx;const y0=Math.floor(p.y+.02),y1=Math.floor(p.y+PH-.02),s=dx>0?1:-1;if(dx){const c=Math.floor(s>0?p.x+PW:p.x);for(let y=y0;y<=y1;y++){const v=solid(W,c,y,p,t);if(v){p.x=s>0?c-PW-.001:c+1.001;const o=v>1?W.by[v-2]:null;if(o&&o.k==='honey')p.hn=5;if(own){if(o&&o.k==='bed'&&(s>0?o.r===3:o.r===1)){p.vx=-s*17;p.vy=Math.min(p.vy,-6);p.lk=14;W.on&&W.on('bed',p,o)}else p.vx=0;if(!p.g){p.w=s;p.wt=6}}return}}}
  if(own&&!p.g&&!p.wt){for(const s of[1,-1]){const c=Math.floor(s>0?p.x+PW+.06:p.x-.06);const v=c>=0&&c<GW&&solid(W,c,Math.floor(p.y+PH/2),p,t);if(v){p.w=s;p.wt=3;if(v>1&&W.by[v-2].k==='honey')p.hn=3}}}}

/* ---------------------------------------------------------------- how a bot finds its way
   It tries out the real world: from where it stands, six things it could do for a tenth of a second, and on from the most hopeful of those. A generator, so that the page can
   give it a few milliseconds of each frame. Gives {a: what to do, each for STEP ticks, at: where that leads, ok}. */
const STEP=6,ACT=[[1,0],[1,1],[0,0],[-1,1],[-1,0],[0,1]];
function*seek(W0,from,t0,o={}){const W=Object.create(W0);W.on=null;W.live=0;W.ign=o.ign||null;W.by=W0.by;const G=W.map.goal,gx=G[0]+1,gy=G[1]-.6,max=o.max||26000,wild=o.wild||0,seen=new Set(),heap=[],N=[];
  const push=n=>{let i=heap.length;heap.push(n);while(i){const q=(i-1)>>1;if(heap[q].e<=n.e)break;heap[i]=heap[q];i=q}heap[i]=n},pop=()=>{const r=heap[0],n=heap.pop();if(heap.length){let i=0;for(;;){let c=2*i+1;if(c>=heap.length)break;if(c+1<heap.length&&heap[c+1].e<heap[c].e)c++;if(heap[c].e>=n.e)break;heap[i]=heap[c];i=c}heap[i]=n}return r};
  const h=p=>{const x=p.x+PW/2-gx,y=p.y+PH/2-gy;return Math.hypot(x,y*.8)/8.2*60*1.55+(p.y>14&&p.vy>0?40:0)};
  const key=(p,t)=>(((p.x*2.5)|0)+100*((p.y*2.5+12)|0)+10000*(p.vx>3?2:p.vx<-3?0:1)+30000*(p.vy<-7?0:p.vy<0?1:p.vy<7?2:3)+120000*(p.g?1:0)+240000*p.j)+480000*((t/18|0)%40);
  let best=null,bh=1e9,end=null,k=0;push({p:twin(from),t:t0,u:null,a:-1,e:h(from)});
  while(heap.length&&k<max){const n=pop();k++;if(k%120===0)yield k;for(let a=0;a<6;a++){const p=twin(n.p);let t=n.t;const[d,j]=ACT[a];for(let i=0;i<STEP&&!p.s;i++)step(p,d,j,++t,W);if(p.s===1)continue;const m={p,t,u:n,a,e:0};if(p.s===2){end=m;break}const q=key(p,t);if(seen.has(q))continue;seen.add(q);const l=h(p);if(p.g&&l<bh){bh=l;best=m}m.e=t-t0+l+(a===2?2:0)+(wild?wild*(((q*2654435761)>>>0)%100)/100:0);push(m)}if(end)break}
  const g=end||best,a=[],at=[];for(let n=g;n&&n.u;n=n.u){a.push(n.a);at.push(n.p)}return{a:a.reverse(),at:at.reverse(),ok:!!end,k}}
const finish=g=>{let r;do r=g.next();while(!r.done);return r.value};
if(typeof module!=='undefined')module.exports={beesAt,ballAt,GW,GH,PW,PH,ITEMS,MAPS,build,canPut,cellsOf,seek,finish,body,step,twin,ACT,STEP,turned,hitBy};
