'use strict';
/* The herd as people: what they think, whom they like, what they wear, who is ill, who is gone, who was sent out, and what the camp is dressed with. */
const Herd=(()=>{
const X=()=>{const x=More.X(),d={bond:{},hats:[],robes:[1,2],bodies:[],buried:[],away:[],horns:{},moon:0,orders:null,orderDay:0,nextKid:0,beaten:[0,0,0,0],dec:0,seenPl:{},charm:'',fert:0};for(const k in d)if(x[k]===undefined)x[k]=d[k];return x};
const nm=f=>Camp.nameOf(f),has=id=>Camp.has(id),tr=(f,k)=>f.tr.includes(k),find=id=>S.fol.find(f=>f.id===id),on=Doc.on;
const SPN={sheep:['sheep','koyun'],goat:['goat','keçi'],hare:['hare','tavşan'],fox:['fox','tilki'],hog:['hedgehog','kirpi'],bear:['bear','ayı'],cat:['cat','kedi'],owl:['owl','baykuş'],crow:['crow','karga'],badger:['badger','porsuk'],deer:['deer','geyik'],mole:['mole','köstebek'],wolf:['wolf','kurt'],frog:['frog','kurbağa'],squirrel:['squirrel','sincap'],turtle:['turtle','kaplumbağa'],boar:['boar','yaban domuzu'],duck:['duck','ördek']};
Object.assign(More.SK,{wolf:{n:['Pack hunter','Sürü avcısı'],d:['Leaps on the weakest','En zayıfa atlar'],cd:2.6,range:5,dmg:24},frog:{n:['Long tongue','Uzun dil'],d:['Pulls one close and holds it','Birini çekip tutar'],cd:3.4,range:6,dmg:13},squirrel:{n:['Acorns','Palamut'],d:['Throws three at once','Üçünü birden fırlatır'],cd:1.9,range:6,dmg:8},turtle:{n:['Old shell','Koca kabuk'],d:['Stands in the way of a blow','Bir darbenin önüne geçer'],cd:16,range:99},boar:{n:['Stampede','Paldır küldür'],d:['Runs down all in a line','Önüne geleni ezer'],cd:4.2,range:6,dmg:26},duck:{n:['Loud quack','Gür vak'],d:['Stuns everyone near','Yakındakileri sersemletir'],cd:5,range:2.8,dmg:8}});

// ---------------------------------------------------------------- what goes through their heads: each thought tugs at faith for a while
const TH={ate:[5,1,['Ate well.','İyi yedi.']],grass:[-6,1,['Still tastes the grass.','Otun tadı hâlâ damağında.']],rough:[-5,1,['Slept on the ground.','Yerde yattı.']],soft:[4,1,['Slept in a real bed.','Döşekte uyudu.']],friend:[5,2,['Has a friend here.','Burada dostu var.']],row:[-6,2,['Is not speaking to somebody.','Birine küs.']],grief:[-9,3,['Misses the one who is gone.','Gideni özlüyor.']],dirt:[-4,1,['The place smells.','Obanın kokusu fena.']],hat:[7,3,['Likes the new look.','Yeni halini beğeniyor.']],serm:[4,1,['Thinks about the sermon.','Vaazı düşünüyor.']],feast:[8,2,['Remembers the feast.','Toyu unutamıyor.']],pretty:[4,1,['Finds the camp beautiful.','Obayı güzel buluyor.']],tired:[-5,1,['Worked too long.','Fazla çalıştı.']],ill:[-5,1,['Feels poorly.','Hasta hissediyor.']],wed:[10,5,['Is newly tied together.','Yeni bağlandı.']],kid:[8,4,['There is a little one.','Obada bir küçük var.']],trip:[6,3,['Has seen the world.','Dünyayı gördü.']],won:[7,3,['Won the wrestling.','Güreşi aldı.']],lost:[-3,2,['Lost the wrestling.','Güreşi verdi.']],body:[-10,1,['There is somebody lying there.','Orada biri yatıyor.']],heard:[8,2,['Was listened to.','Dinlendi.']],paid:[4,1,['Has a bone in the pocket.','Cebinde kemiği var.']],back:[9,4,['Somebody came back.','Biri geri döndü.']],moved:[-4,1,['Did not want another trade.','İş değiştirmek istememişti.']],tea:[5,1,['Had tea.','Çay içti.']]};
function think(f,k){f.th=f.th||[];const o=f.th.find(q=>q[0]===k);if(o)o[1]=S.day+TH[k][1];else{f.th.push([k,S.day+TH[k][1]]);if(f.th.length>6)f.th.shift()}}
const all=k=>{for(const f of S.fol)think(f,k)};
const moodOf=f=>(f.th||[]).reduce((a,q)=>a+(TH[q[0]]?TH[q[0]][0]:0),0);
const thoughts=f=>(f.th||[]).filter(q=>TH[q[0]]).map(q=>`<span class="th ${TH[q[0]][0]>0?'up':'dn'}">${img(TH[q[0]][0]>0?'b_hrt':'b_grr')}${T(TH[q[0]][2])}</span>`).join('');

// ---------------------------------------------------------------- numbers the camp asks for
const speed=f=>(on('w1','a')?1.2:on('w1','b')?.9:1)*(on('h3','b')&&f.faith<30?1.5:1)*(X().zeal===S.day?1.25:1);
const tire=f=>(on('w1','a')?1.25:on('w1','b')?.67:1)*(f.ill==='uyur'?2:1);
const hunger=f=>(on('t1','a')?.67:on('t1','b')?1.2:1)*(f.kid?.6:1);
const fade=f=>Math.max(.25,1-moodOf(f)*.035)*(1+Math.max(0,S.fol.length-6)*.06)*(on('h2','b')?.67:1);
const grown=f=>on('w3','a')?2:on('w3','b')?.5:1;
const crops=()=>(on('t4','b')?1.5:1)*(on('d1','b')&&X().fert>0?1.5:1)*(1+Math.min(3,S.bld.filter(b=>b.type==='scare').length)*.1);
const stones=()=>Math.min(X().buried.length,S.bld.filter(b=>b.type==='mezar'&&b.built>=1).length*3);
const beauty=()=>S.bld.reduce((a,b)=>a+(b.built>=1&&DB.bld[b.type].be||0),0);

// ---------------------------------------------------------------- who likes whom
const key=(a,b)=>Math.min(a.id,b.id)+'-'+Math.max(a.id,b.id);
const bond=(a,b)=>X().bond[key(a,b)]||0;
function tie(a,b,v){if(on('h1','b'))return;if(on('h1','a'))v*=2;const x=X(),k=key(a,b),o=x.bond[k]||0,n=clamp(o+v,-100,100);x.bond[k]=Math.round(n);
  if(o<40&&n>=40){think(a,'friend');think(b,'friend');say(t(`${nm(a)} and ${nm(b)} are friends now.`,`${nm(a)} ile ${nm(b)} dost oldu.`),2.4)}if(o>-40&&n<=-40){think(a,'row');think(b,'row');say(t(`${nm(a)} and ${nm(b)} have fallen out.`,`${nm(a)} ile ${nm(b)} küstü.`),2.4)}}
const near=(f,r)=>S.fol.filter(o=>o!==f&&Math.hypot(o.x-f.x,o.z-f.z)<r);
const best=f=>{let b=null,v=0;for(const o of S.fol)if(o!==f&&bond(f,o)>v){v=bond(f,o);b=o}return b?[b,v]:null};
const worst=f=>{let b=null,v=0;for(const o of S.fol)if(o!==f&&bond(f,o)<v){v=bond(f,o);b=o}return b?[b,v]:null};
function bondLine(f){const a=best(f),b=worst(f),l=[];if(f.mate&&find(f.mate))l.push(t('tied to ','bağlı: ')+`<b>${nm(find(f.mate))}</b>`);else if(a&&a[1]>=40)l.push(t('friend: ','dostu: ')+`<b>${nm(a[0])}</b>`);if(b&&b[1]<=-40)l.push(t('not speaking to ','küs: ')+`<b>${nm(b[0])}</b>`);return l.length?`<p class="dim">${l.join(' · ')}</p>`:''}
/** Before anything ordinary: true when the herd's own affairs decide what a follower does. go(f,x,z,pose,dur,done,tool) */
function first(f,go){const x=X();
  if(f.kid){const a=rand(0,6.28);go(f,clamp(f.x+Math.cos(a)*3,-9,9),clamp(f.z+Math.sin(a)*2.4,-5,7),Math.random()<.5?'dance':'sit',rand(1,2.5));return true}
  if(f.job==='mezarci'&&x.bodies.length){const b=x.bodies[0];go(f,b.x,b.z+.4,'work',5,()=>bury(b),'tHoe');return true}
  if(f.job==='hekim'){const s=S.fol.find(o=>o.sick&&o!==f);if(s){go(f,s.x+.6,s.z+.1,'chat',4,()=>{if(!s.sick)return;if((S.res.papatya||0)>0){pay({papatya:1});cure(s)}else s.sickT=(s.sickT||0)+34;Camp.addFaith(s,3)});return true}
    if(Math.random()<.5&&has('sifa')){const h=S.bld.find(b=>b.type==='sifa');go(f,h.x+1,h.z+1,'work',9,()=>{if((S.res.papatya||0)<8)gain('papatya',1)},'tSpoon');return true}}
  return false}
/** Nothing to do: somebody to talk to, somebody to avoid. */
function idle(f,go){const n=near(f,7).filter(o=>o._st!=='do'||o._pose!=='sleep');if(!n.length||on('h1','b')||Math.random()<.45)return false;const tea=S.bld.find(b=>b.type==='cayevi'&&b.built>=1);
  if(tea&&Math.random()<.4){go(f,tea.x+rand(-1,1),tea.z+1.5,'sit',4,()=>{f.rest=clamp(f.rest+12,0,100);think(f,'tea');for(const o of near(f,1.8))tie(f,o,6)});return true}
  const o=choice(n),b=bond(f,o),sour=tr(f,'dedi')||tr(o,'dedi')?.45:tr(f,'nese')||tr(o,'nese')?.08:.2;
  go(f,o.x+(o.x>f.x?-.75:.75),o.z+.05,'chat',3.4,()=>{if(Math.hypot(o.x-f.x,o.z-f.z)>1.8)return;if(b>-40&&Math.random()>sour)tie(f,o,3+irand(4));else tie(f,o,b<=-40?(S.laws.homur==='k'?6:-2):-9)});return true}

// ---------------------------------------------------------------- illness
const ILL={oksur:[['Paper cough','Kâğıt öksürüğü'],['spreads to those nearby','yakındakine bulaşır']],ates:[['Glue fever','Tutkal ateşi'],['hungry all the time','durmadan acıkır']],uyur:[['Long nap','Uzun uyku'],['always tired','hep yorgun']],leke:[['Ink rash','Mürekkep döküntüsü'],['loses faith','inancı erir']]};
function sicken(f,k){if(f.sick&&f.ill)return;f.sick=1;f.sickT=0;f.ill=k||choice(Object.keys(ILL));think(f,'ill')}
function cure(f){f.sick=0;f.sickT=0;f.ill='';f.th=(f.th||[]).filter(q=>q[0]!=='ill');Camp.addFaith(f,10);SND.play('heart')}
function follow(f,dt){if(f.sick&&!f.ill)f.ill=choice(Object.keys(ILL));if(!f.sick&&f.ill)f.ill='';
  if(f.ill==='oksur'&&!on('t3','b')&&Math.random()<dt*.012*(on('t3','a')?2:1)){const o=choice(near(f,1.6));if(o&&!o.sick)sicken(o,'oksur')}
  if(f.ill==='ates')f.hun=clamp(f.hun-dt*.16,0,100);if(f.ill==='leke')Camp.addFaith(f,-dt*.05);
  if(X().bodies.length&&Math.random()<dt*.02)for(const b of X().bodies)if(Math.hypot(b.x-f.x,b.z-f.z)<3){think(f,'body');if(S.day-b.day>=2&&Math.random()<.12&&!f.sick)sicken(f)}}

// ---------------------------------------------------------------- the pot: what a bowl does besides filling
const FX={dinc:[['rested','dinç'],f=>f.rest=clamp(f.rest+30,0,100)],deva:[['cures','iyileştirir'],f=>{if(f.sick)cure(f)}],sevk:[['works faster today','bugün hızlı çalışır'],f=>f.pep=S.day],dost:[['makes friends','dost edindirir'],f=>{for(const o of near(f,2.4))tie(f,o,7)}],ruya:[['a dream: faith or dread','rüya: ya inanç ya korku'],f=>Camp.addFaith(f,Math.random()<.7?14:-10)]};
Object.assign(DB.rec,{cay:{n:['Chamomile tea','Papatya çayı'],c:{papatya:2},q:[12,4],k:3,s:0,d:['The room goes quiet','Ortalık durulur'],fx:'deva'},balli:{n:['Honey cake','Ballı çörek'],c:{basak:3,bal:2},q:[62,12],k:4,s:0,d:['Licked off the paper','Kâğıdı bile yalanır'],fx:'sevk'},kahvalti:{n:['Long breakfast','Uzun kahvaltı'],c:{basak:2,bal:1,yemis:2},q:[58,8],k:4,s:0,d:['Nobody gets up first','İlk kalkan olmaz'],fx:'dost'},turlu:{n:['Everything pot','Türlü'],c:{kok:2,mantar:1,basak:2,yemis:1},q:[68,7],k:5,s:0,d:['Best not to ask','Sormamak en iyisi'],fx:'dinc'}});
DB.rec.kavurma.fx='ruya';DB.rec.bugulama.fx='dinc';DB.rec.guvec.fx='dost';
const fxLine=r=>r.fx?` · <b>${T(FX[r.fx][0])}</b>`:'';
/** Faith out of a bowl. */
function ate(f,id,r){let q=r.q[1];if(id==='bulamac'){think(f,on('t2','a')?'ate':'grass');q=on('t2','a')?3:on('t2','b')?-9:q}else{if(r.q[0]>=50)think(f,'ate');q*=on('t2','a')?.6:on('t2','b')?1.6:1}if(q>0)q*=on('t1','a')?0:on('t1','b')?2:1;if(r.fx)FX[r.fx][1](f);return q}
const bowls=r=>Math.max(1,r.k*2+(on('t3','a')?2:on('t3','b')?-1:0));
const safe=id=>id==='bulamac'&&on('t2','a');

// ---------------------------------------------------------------- new things to build
Object.assign(DB.bld,{kuyu:{n:['Well','Kuyu'],d:['Fields near it water themselves','Çevresindeki tarla kendi sulanır'],c:{tas:10,odun:6},r:.95,t:'bereket',g:'is',max:2,pic:'well'},
 kovan:{n:['Beehives','Arı kovanı'],d:['Honey, if somebody minds it','Bakan olursa bal'],c:{odun:10,bez:1},r:.8,t:'tezgah',g:'is',max:2,job:'bal',w:1,pic:'hive'},
 misyon:{n:["Wayfarers' post",'Yolcu direği'],d:['Send them out, wait for news','Yola çıkar, haber bekle'],c:{odun:14,tas:4,bez:2},r:1,t:'odunluk',g:'soz',max:1,pic:'lodge'},
 ilan:{n:['Notice board','İlan tahtası'],d:['The valley wants things','Vadinin istekleri'],c:{odun:8},r:.8,t:'odunluk',g:'soz',max:1,pic:'board'},
 cayevi:{n:['Tea house','Çayevi'],d:['Friendships start here','Dostluk burada başlar'],c:{odun:20,tas:8,bez:3},r:1.4,t:'yurt',g:'uyku',max:1,pic:'teahouse',li:[.9,3]},
 besik:{n:['Cradle','Beşik'],d:['Two who are tied may find a basket','Bağlı iki can bir sepet bulabilir'],c:{odun:8,bez:3},r:.7,t:'yurt',g:'uyku',max:2,pic:'cradle'}});
const D=(k,n,d,c,be,r,o)=>DB.bld[k]={n,d,c,be,r,g:'dek',pic:k,...o};
D('flag',['Ram banner','Koç sancağı'],['Seen from afar','Uzaktan görünür'],{odun:2,bez:1},3,.35,{s:.85});D('candles',['Candles','Mumlar'],['Lit by nobody','Yakan belli değil'],{kemik:3},2,.35,{li:[.4,1.8]});D('skull',['Ram skull','Koç kafası'],['Nobody you knew','Tanıdığın değil'],{kemik:6},2,.45);D('column',['Old column','Eski sütun'],['It held something up once','Eskiden bir şey taşırmış'],{tas:7},3,.5);D('totem',['Three faces','Üç surat'],['One of them is asleep','Biri uyuyor'],{odun:8,kemik:2},4,.5);D('bonearch',['Bone arch','Kemik kemer'],['Everyone bows a little','Geçen azıcık eğilir'],{kemik:14,tas:4},6,1.1);D('topiary',['Horned bush','Boynuzlu çalı'],['Trimmed at night','Gece budanır'],{odun:4,yemis:3},3,.5);D('flowerbed',['Flower bed','Çiçeklik'],['Do not eat','Yenmez'],{odun:3,yemis:2},3,.7);D('sundial',['Sundial','Güneş saati'],['Right twice a day','Günde iki kere doğru'],{tas:9},3,.55);D('crate',['Fruit crate','Meyve kasası'],['Mostly for looks','Daha çok görüntü'],{odun:3},1,.5);D('barrel',['Barrel','Fıçı'],['Empty. Probably','Boş. Herhalde'],{odun:3},1,.4);D('hangbells',['Three bells','Üç çan'],['They ring in turn','Sırayla çalarlar'],{odun:5,kemik:5},4,.6);D('shroom',['Toadstools','Mantarlar'],['They came by themselves','Kendileri geldi'],{mantar:2},2,.4);D('fern',['Fern','Eğreltiotu'],['Green on purpose','Bilerek yeşil'],{kok:1},1,.35,{tint:[.42,.74,.5]});D('scare',['Scarecrow','Korkuluk'],['Fields grow a tenth faster','Tarla onda bir hızlanır'],{odun:5,bez:1},2,.45);D('path',['Stepping stones','Basma taşları'],['For small feet','Küçük ayaklar için'],{tas:1},1,.1,{flat:1});D('fence',['Fence','Çit'],['Keeps nothing in','İçeride bir şey tutmaz'],{odun:2},1,.55);D('crystalB',['Snow globe rock','Buzlu kaya'],['Cold to the horn','Boynuza soğuk'],{kiymik:1},7,.6,{pic:'blk2',s:.7});D('emberB',['Ember rock','Közlü kaya'],['Warm all winter','Bütün kış sıcak'],{kiymik:1},7,.6,{pic:'blk3',s:.7,li:[.6,2.4]});
DB.grp.dek=['Decorations','Süslemeler'];
Object.assign(DB.jobs,{hekim:{n:['Healer','Hekim'],i:'papatya',b:'sifa'},mezarci:{n:['Digger','Mezarcı'],i:'grave'},bal:{n:['Bees','Arı'],i:'bal',b:'kovan'}});

// ---------------------------------------------------------------- the day turns
function newDay(){const x=X(),n=S.fol.length;
  for(const f of S.fol){f.th=(f.th||[]).filter(q=>q[1]>S.day);if(f.kid&&f.age>=3){f.kid=0;f.job='';say(t('{a} is not small any more.','{a} artık küçük değil.').replace('{a}',nm(f)),3)}}
  if(on('w2','a')){gain('kemik',n>>1);Camp.faithAll(-2)}if(on('w2','b')){const c=Math.ceil(n/4);if((S.res.kemik||0)>=c){pay({kemik:c});Camp.faithAll(5);all('paid')}}
  if(on('w4','a'))for(const f of S.fol)if(f.id%3===0)think(f,'tired');if(on('w4','b')&&S.day%5===0){Camp.faithAll(15);say(t('Rest day.','Dinlenme günü.'),2)}
  if(on('d1','a'))Camp.faithAll(Math.min(8,stones()));if(x.fert>0)x.fert--;
  if(on('h2','a')&&S.day%3===0&&n<20){const f=Camp.makeFollower();f.faith=35;Camp.join(f);say(t('A stranger walked in.','Bir yabancı girdi.'),3)}
  if(x.toyDay===S.day-1&&on('t4','a'))for(const f of S.fol)f.rest=Math.min(f.rest,40);
  if(beauty()>=n*2.5&&n)all('pretty');if(S.mess.length>5)all('dirt');
  for(const m of x.away.slice())if(S.day>=m.back)welcome(m);
  if(x.orderDay!==S.day&&S.day%2===0&&has('ilan'))newOrder();
  // a basket by the cradle
  if(has('besik')&&n<20&&S.day>=x.nextKid){const f=S.fol.find(f=>f.mate&&find(f.mate)&&!f.old);if(f&&Math.random()<.5){const m=find(f.mate),k=Camp.makeFollower();k.sp=choice([f.sp,m.sp]);k.coat=choice([f.coat,m.coat]);k.tr=[choice(f.tr),choice(m.tr.filter(q=>q!==f.tr[0]).concat('nese'))];k.kid=1;k.faith=80;k.par=[f.id,m.id];Camp.join(k);const c=S.bld.find(b=>b.type==='besik');k.x=c.x;k.z=c.z+.7;think(f,'kid');think(m,'kid');x.nextKid=S.day+4;x.kids=(x.kids||0)+1;say(t(`A basket by the cradle. ${nm(k)} looks out.`,`Beşiğin yanında bir sepet. İçinden ${nm(k)} bakıyor.`),4);SND.play('win')}}
  for(const b of S.bld)if(b.type==='kuyu'&&b.built>=1)water(b)}
function water(b){for(const p of S.bld)if(p.type==='tarla'&&p.crop&&Math.hypot(p.x-b.x,p.z-b.z)<4.5)p.wet=1}

// ---------------------------------------------------------------- the last road
/** One who did not wake up lies where they slept. */
function die(f){const x=X();S.fol.splice(S.fol.indexOf(f),1);S.gone.push(f.n);x.bodies.push({n:f.n,sp:f.sp,coat:f.coat,lk:f.lk,rank:f.rank,tr:f.tr,lv:f.lv,x:f.x,z:f.z,day:S.day,age:f.age});
  if(!on('d2','b')){for(const o of S.fol)if(o.mate===f.id||bond(o,f)>=40)think(o,'grief');S.mourn++}for(const o of S.fol)if(o.mate===f.id)o.mate=0;
  if(on('d3','b')){Camp.faithAll(6);gain('soz',1)}for(const k in x.bond)if(k.split('-').includes(String(f.id)))delete x.bond[k];
  say(t('{a} did not wake up.','{a} bu sabah uyanmadı.').replace('{a}',nm(f)),3.5);SND.play('lose');hudDirty=true}
function bury(b){const x=X(),i=x.bodies.indexOf(b);if(i<0)return;x.bodies.splice(i,1);x.buried.push(b);x.lastB=S.day;if(on('d1','b')){x.fert=Math.min(9,x.fert+4)}if(has('mezar'))gain('kemik',2);Camp.faithAll(on('d2','b')?0:2);SND.play('bell',.16);say(t('{a} has a place now.','{a} artık bir yerde yatıyor.').replace('{a}',T(DB.names[b.n%DB.names.length])),2.6);save()}
function bodySheet(b){const n=T(DB.names[b.n%DB.names.length]);sheet(n,`<p><i>${t(`Folded once, for good. ${b.age} days in the camp.`,`Son kez katlanmış. Obada ${b.age} gün.`)}</i></p><p>${img('h_'+b.sp,'style="width:56px;margin:auto;filter:saturate(.3)"')}</p>`,{b:()=>{shut();bury(b)},s:()=>{X().bodies.splice(X().bodies.indexOf(b),1);gain('kemik',9);Camp.lean(-8);Camp.faithAll(-5);SND.play('curse');shut()}},`<button class="btn go" data-k="b">${t('Lay to rest','Toprağa ver')}</button><button class="btn" data-k="s">${t('Bones are bones','Kemik kemiktir')}<small>+9 ${T(DB.res.kemik)}</small></button><button class="btn" data-k="x">${t('Leave','Bırak')}</button>`)}

// ---------------------------------------------------------------- sent out
const TRIP=[{k:'yem',n:['To the villages','Köylere'],d:['Food and grain','Yiyecek, başak'],days:1,p:.86,i:'i_basak',g:()=>{for(const r of['yemis','kok','basak'])gain(r,4+irand(5))}},{k:'mal',n:['To the quarries','Ocaklara'],d:['Wood and stone','Odun, taş'],days:1,p:.82,i:'i_tas',g:()=>{gain('odun',10+irand(8));gain('tas',7+irand(6))}},{k:'soz',n:['To the old temples','Eski tapınaklara'],d:['Word shards, cloth','Söz kırığı, bez'],days:2,p:.68,i:'i_soz',g:()=>{gain('soz',1+irand(2));gain('bez',3);if(Math.random()<.4)gain('kumas',1)}},{k:'can',n:['To preach','Vaaza'],d:['Somebody may follow them home','Peşine biri takılabilir'],days:2,p:.62,i:'b_hrt',g:()=>{const f=Camp.makeFollower();f.faith=75;Camp.join(f)}}];
const odds=(f,q)=>clamp(q.p+((f.lv||1)-1)*.03+(f.rank||0)*.04-(f.sick?.3:0)+(on('d4','b')?.25:0),.1,.97);
function tripSheet(){const x=X(),l=S.fol.filter(f=>!f.kid&&!f.old).sort((a,b)=>(b.lv||1)-(a.lv||1));
  sheet(T(DB.bld.misyon.n),`${x.away.map(m=>`<div class="it">${img('h_'+m.f.sp)}<div><b>${nm(m.f)}</b><small>${T(TRIP[m.q].n)} · ${t(`back in ${Math.max(1,m.back-S.day)} d`,`${Math.max(1,m.back-S.day)} gün sonra`)}</small></div></div>`).join('')}${x.away.length>=2?`<p class="dim">${t('Two on the road is enough.','Yolda iki kişi yeter.')}</p>`:`<h2 class="sec">${t('Who goes?','Kim gitsin?')}</h2>`+l.map(f=>`<div class="it">${img('h_'+f.sp)}<div><b>${nm(f)} · ${t('lv','sv')} ${f.lv||1}</b><small>${t('faith','inanç')} ${f.faith|0}</small></div><button class="btn go" data-k="w" data-v="${f.id}">${t('This one','Bu')}</button></div>`).join('')}`,
   {w:id=>{const f=find(+id);sheet(nm(f),TRIP.map((q,i)=>`<div class="it">${img(q.i)}<div><b>${T(q.n)}</b><small>${T(q.d)} · ${q.days+(on('d4','a')?1:0)} ${t('days','gün')} · %${odds(f,q)*100|0}</small></div><button class="btn go" data-k="g" data-v="${i}">${t('Send','Yolla')}</button></div>`).join(''),{g:i=>{S.fol.splice(S.fol.indexOf(f),1);x.away.push({f,q:+i,back:S.day+TRIP[i].days+(on('d4','a')?1:0),p:odds(f,TRIP[i])});x.trips=(x.trips||0)+1;SND.play('card');shut();say(t(`${nm(f)} set out.`,`${nm(f)} yola çıktı.`),2.4);save()},b:tripSheet},`<button class="btn" data-k="b">${t('Back','Geri')}</button>`)}})}
function welcome(m){const x=X();x.away.splice(x.away.indexOf(m),1);const f=m.f;S.fol.push(f);f.x=rand(-1,1);f.z=-6.4;f._st='';if(Math.random()<m.p){TRIP[m.q].g();if(on('d4','a'))TRIP[m.q].g();think(f,'trip');More.grow(f,10);say(t(`${nm(f)} is back, and not with empty hands.`,`${nm(f)} döndü, eli de boş değil.`),3);SND.play('win')}else{f.rest=15;Camp.addFaith(f,-10);if(on('d4','b'))sicken(f);say(t(`${nm(f)} is back. It did not go well.`,`${nm(f)} döndü. İyi geçmemiş.`),3);SND.play('bad')}hudDirty=true}

// ---------------------------------------------------------------- the notice board
function newOrder(){const x=X(),k=choice(['odun','tas','yemis','kok','mantar','basak','bez','balik'].concat(S.res.bal?['bal']:[])),n=k==='bez'||k==='bal'||k==='balik'?3+irand(3):8+irand(9);x.orderDay=S.day;x.orders=(x.orders||[]).filter(o=>S.day-o.day<6).slice(-2);x.orders.push({k,n,day:S.day,r:choice(['kemik','kemik','soz','kumas']),who:irand(4)})}
const WHO=[['The miller\'s widow','Değirmencinin dulu'],['A school of nine','Dokuz kişilik bir mektep'],['Somebody, unsigned','İmzasız biri'],['The lower village','Aşağı köy']];
function orderSheet(){const x=X();if(!x.orders)newOrder();sheet(T(DB.bld.ilan.n),x.orders.map((o,i)=>`<div class="it">${img('i_'+o.k)}<div><b>${o.n} ${T(DB.res[o.k])}</b><small>${T(WHO[o.who])} · ${o.r==='kemik'?16+(o.n>>1):o.r==='soz'?1:2} ${T(DB.res[o.r])}</small></div><button class="btn go" data-k="g" data-v="${i}" ${(S.res[o.k]||0)>=o.n?'':'disabled'}>${t('Send','Yolla')}</button></div>`).join('')||`<p>${t('Nothing today.','Bugün bir şey yok.')}</p>`,{g:i=>{const o=x.orders[i];pay({[o.k]:o.n});gain(o.r,o.r==='kemik'?16+(o.n>>1):o.r==='soz'?1:2);x.orders.splice(i,1);x.sent=(x.sent||0)+1;SND.play('win');orderSheet()}})}

// ---------------------------------------------------------------- the wardrobe
const HN={hasir:['Straw hat','Hasır şapka'],cicek:['Flower crown','Çiçek tacı'],takke:['Night cap','Uyku takkesi'],kazan:['Pot','Tencere'],mum:['Three candles','Üç mum'],mantar:['Toadstool','Mantar'],boynuz:['Borrowed horns','Ödünç boynuz'],sarik:['Turban','Sarık'],bere:['Bobble hat','Ponponlu bere'],fener:['Lantern','Fener'],kus:['Bird in a nest','Yuvada kuş'],maske:['Bone mask','Kemik maske']};
const RN=['',['Garden apron','Bahçe önlüğü'],['Striped','Çizgili'],['Patchwork','Kırkyama'],['Long coat','Uzun palto'],['Night sky','Gece göğü'],['Leaves','Yaprak'],['Embroidered','İşlemeli'],['Bones','Kemikli']];
const M_=ART.more;
function gift(){const x=X(),l=[...M_.HATS.filter(h=>!x.hats.includes(h)).map(h=>['h',h]),...M_.ROBES.filter(r=>!x.robes.includes(r)).map(r=>['r',r])];if(!l.length)return'';const g=choice(l);(g[0]==='h'?x.hats:x.robes).push(g[1]);return T(g[0]==='h'?HN[g[1]]:RN[g[1]])}
function look(f,back,tab){const x=X(),lk=RIG.lookOf(f);tab=tab||'h';const e=Camp.eye;Camp.see(f);f._st='do';f._left=1;f._pose='cheer';
  const close=()=>{e.at=null;e.near=0;f._st='';save();back()},px='style="width:46px;height:46px;object-fit:contain"',css=c=>`rgb(${c.map(v=>Math.min(255,v*225|0)).join()})`;
  const opt_=(v,h,sel,own)=>`<button class="sw ${sel?'on':''} ${own?'':'lk'}" data-k="v" data-v="${v}">${h}${own?'':`<small>${img('i_kumas')}2</small>`}</button>`;
  const body={s:()=>SPEC.map(s=>opt_(s,img('h_'+s,px),f.sp===s,1)),c:()=>COAT.map((c,i)=>opt_(i,`<i style="background:${css(c)}"></i>`,f.coat===i,1)),m:()=>['',...M_.MARKS].map(m=>opt_(m,m?`<span class="mk">${img('k_'+m,px)}</span>`:img('@cross',px),lk.m===m,1)),r:()=>[0,...M_.ROBES].map(r=>opt_(r,img(r?'fR'+r:'fRobe',px),lk.r===r,!r||x.robes.includes(r))),h:()=>['',...M_.HATS].map(h=>opt_(h,h?img('hat_'+h,px):img('@cross',px),lk.h===h,!h||x.hats.includes(h)))}[tab]();
  panel(`<div class="card p look"><div class="row tabs">${[['h','hat_sarik'],['r','fR5'],['m','@face'],['c','@paint'],['s','h_fox']].map(([k,i])=>`<button class="btn ${tab===k?'on':''}" data-k="t" data-v="${k}">${img(i)}</button>`).join('')}<b class="nm" data-k="n">${nm(f)} ${img('@next')}</b><button class="btn go" data-k="x">${t('Done','Tamam')}</button></div><div class="sws">${body.join('')}</div></div>`,
   {t:v=>look(f,back,v),x:close,n:()=>{const used=new Set(S.fol.map(o=>o.n));do{f.n=(f.n+1)%DB.names.length}while(used.has(f.n)&&used.size<DB.names.length);look(f,back,tab)},v:v=>{
     if(tab==='h'||tab==='r'){const l=tab==='h'?x.hats:x.robes,k=tab==='h'?v:+v;if(k&&!l.includes(k)){if((S.res.kumas||0)<2){SND.play('bad');say(t('Needs 2 fine cloth','2 süslü kumaş ister'),1.6);return}pay({kumas:2});l.push(k);SND.play('card')}lk[tab]=k;think(f,'hat')}
     if(tab==='m')lk.m=v;if(tab==='c')f.coat=+v;if(tab==='s')f.sp=v;f.lk=lk;SND.play('pop');const y=veil.querySelector('.sws').scrollTop;look(f,back,tab);veil.querySelector('.sws').scrollTop=y}},{cls:'low side',close})}

// ---------------------------------------------------------------- horns carved with splinters: for those who go back
const HO={kalp:{n:['Heart ring','Kalp halkası'],d:['One more heart beyond the gate','Kapının ardında bir kalp fazla'],m:2,i:'i_kalp',c:4},guc:{n:['Split tip','Çatal uç'],d:['Hit 8% harder','%8 sert vur'],m:4,i:'w_kirmen',c:3},kart:{n:['Card notch','Kart çentiği'],d:['Start with a card','Bir kartla başla'],m:2,i:'i_kart',c:5}};
const horn=k=>X().horns[k]||0,hornMul=()=>1+horn('guc')*.08;
function hornSheet(back){const x=X();sheet(t('Your horns','Boynuzların')+` · ${S.res.kiymik||0} ${T(DB.res.kiymik).toLowerCase()}`,Object.entries(HO).map(([k,h])=>{const n=horn(k),c=h.c+n*2;return`<div class="it">${img(h.i)}<div><b>${T(h.n)} ${n}/${h.m}</b><small>${T(h.d)}</small><small>${n<h.m?costHTML({kiymik:c}):''}</small></div><button class="btn go" data-k="c" data-v="${k}" ${n<h.m&&(S.res.kiymik||0)>=c?'':'disabled'}>${t('Carve','Oy')}</button></div>`}).join(''),{c:k=>{pay({kiymik:HO[k].c+horn(k)*2});x.horns[k]=horn(k)+1;SND.play('mine');save();hornSheet(back)},b:back},`<button class="btn" data-k="b">${t('Back','Geri')}</button>`)}

// ---------------------------------------------------------------- more rites
Object.assign(DB.rites,{dugun:{n:['Tying of the ribbon','Kurdele bağlama'],d:['Two close friends are tied together','İki yakın dost birbirine bağlanır'],c:{bez:2,yemis:4},l:1,cd:2,ok:()=>!!pair()},yagmur:{n:['Asking for rain','Yağmur isteme'],d:['Every field drinks and jumps up','Bütün tarlalar içer, boy atar'],c:{kemik:4},l:0,cd:3,ok:()=>S.bld.some(b=>b.type==='tarla'&&b.crop)},gures:{n:['Wrestling','Güreş'],d:['One wins a level, one loses face','Biri seviye alır, biri mahcup olur'],c:{yemis:3},l:-1,cd:2,ok:()=>S.fol.filter(f=>!f.kid&&!f.old).length>1},dolunay:{n:['Full moon','Dolunay'],d:['Only at night. The next night out starts with two cards','Yalnız gece. Sıradaki akın iki kartla başlar'],c:{kemik:6},l:0,cd:3,ok:()=>S.tod>.6},acma:{n:['Unfolding','Katı açma'],d:['One of the gone opens their eyes','Gidenlerden biri gözünü açar'],c:{kemik:20,soz:1},l:3,cd:6,ok:()=>on('d3','a')&&X().buried.length&&S.fol.length<20}});
const pair=()=>{for(const f of S.fol){if(f.mate||f.kid)continue;const b=best(f);if(b&&b[1]>=60&&!b[0].mate&&!b[0].kid)return[f,b[0]]}return null};
function rite(k){const x=X();if(k==='toy'){all('feast');x.toyDay=S.day}
  if(k==='dugun'){const[a,b]=pair();a.mate=b.id;b.mate=a.id;think(a,'wed');think(b,'wed');Camp.faithAll(8);x.nextKid=Math.max(x.nextKid,S.day+2);say(t(`${nm(a)} and ${nm(b)} are tied.`,`${nm(a)} ile ${nm(b)} bağlandı.`),3)}
  if(k==='yagmur')for(const b of S.bld)if(b.type==='tarla'&&b.crop){b.wet=1;b.grow=Math.min(1,b.grow+.5)}
  if(k==='gures'){const l=shuffle(S.fol.filter(f=>!f.kid&&!f.old)),pw=f=>(f.lv||1)+Math.random()*5+(tr(f,'korkak')?-2:0),[a,b]=pw(l[0])>pw(l[1])?[l[0],l[1]]:[l[1],l[0]];think(a,'won');think(b,'lost');More.grow(a,8+(a.lv||1)*7);tie(a,b,Math.random()<.5?15:-12);say(t(`${nm(a)} threw ${nm(b)}.`,`${nm(a)}, ${nm(b)} adlısını yıktı.`),3)}
  if(k==='dolunay'){x.moon=1;Camp.faithAll(5)}
  if(k==='acma'){const b=x.buried.pop(),f=Camp.makeFollower();Object.assign(f,{n:b.n,sp:b.sp,coat:b.coat,lk:b.lk,rank:b.rank||0,tr:b.tr||f.tr,lv:b.lv||1,faith:100});Camp.join(f);f.x=0;f.z=1;all('back');say(t(`${nm(f)} opened their eyes.`,`${nm(f)} gözünü açtı.`),3)}}

// ---------------------------------------------------------------- around the run
function runStart(R){const x=X();R.charm=x.charm;if(x.charm==='kalp'){R.max++;R.hp++}if(x.charm==='kart')R.gifts=(R.gifts||0)+1;if(x.charm==='murekkep')R.ink=100;x.charm='';x.road=x.zealR===S.day?1:0}
function nightOver(R){if(!R||R.kind==='tut')return;for(const f of S.fol)if(f.pep)f.pep=0}
const charmMul=()=>X().road?1.12:1;

// ---------------------------------------------------------------- drawn over the camp
let riteT=0,riteC=[1,.8,.4];
const ceremony=k=>{riteT=4.5;riteC={yagmur:[.4,.7,1],dolunay:[.6,.7,1],korku:[1,.2,.2],geri:[1,.25,.2],bos:[.6,.4,.9],acma:[.6,1,.7],dugun:[1,.6,.6]}[k]||[1,.8,.4]};
function draw(T_,dt){const x=X();for(const b of x.bodies)G.lay('deadfold',b.x,b.z,{t:COAT[b.coat%COAT.length]});
  if(riteT>0){riteT-=dt;const s=Camp.SPOT.bell,k=1-riteT/4.5;for(let i=0;i<4;i++){const q=(k*2.2+i/4)%1;G.lay('ring',s.x,s.z+1.4,{sx:.6+q*7,sz:.45+q*5,r:q*2,t:riteC,a:(1-q)*.9,gl:1.3})}for(const d of[-1.4,0,1.4]){G.plate(s.x+d,0,s.z+.7,0,-.1,{ns:1,nf:1,full:1});G.part('shaft',mat(0,-.2,-d*.12,1.5,1.5),{add:1,t:riteC,a:.5*Math.min(1,riteT)*Math.sin(Math.min(1,k*4)*1.57),ns:1})}G.glow(s.x,2,s.z+.3,3.4,riteC,.7*Math.min(1,riteT));G.env.lights.push({x:s.x,z:s.z+1,r:7,c:riteC,i:Math.min(1,riteT)})}}
function findSpot(look_){for(const b of X().bodies)look_(b,.3,'body','grave',t('Lay to rest','Toprağa ver'))}
return{X,SPN,TH,think,all,moodOf,thoughts,speed,tire,hunger,fade,grown,crops,stones,beauty,tie,bond,bondLine,first,idle,ILL,sicken,cure,follow,ate,fxLine,bowls,safe,newDay,water,die,bury,bodySheet,tripSheet,orderSheet,gift,look,HN,RN,horn,hornMul,hornSheet,rite,ceremony,pair,runStart,nightOver,charmMul,draw,findSpot,TRIP}
})();
