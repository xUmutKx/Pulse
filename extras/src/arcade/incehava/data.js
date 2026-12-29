'use strict';
/* Thin Air: the chapters. For each of the four stretches of a chapter: what its rooms are made of (gen.js). The baked rooms are in rooms.js; the endless climb builds from the same lists while it is played. */
const CHAPF=()=>{
const base={hop:2,leap:1.5,dash1:3,wall:2,kick:1};
const c=(en,tr,beats,o)=>({n:[en,tr],beats,...o});
return[
{n:['The Skirts','Etekler'],alt:1700,mix:['crumbs','drum','wheels','sidedrum'],sec:[
  c('Black Stones','Kara Taşlar',{hop:3,leap:2,wall:2.4,dash1:1.6,drop:1},{shape:'ridge',lead:['dash1','wall']}),
  c('The Loose Wall','Oynak Duvar',{...base,crumbs:4,drop:1},{shape:'cave',lead:['crumbs']}),
  c('Drum Meadow','Davul Çayırı',{...base,drum:4,sidedrum:2.4},{shape:'half',lead:['drum']}),
  c('Thistle Hour','Diken Saati',{...base,wheels:3.4,crumbs:2,drum:1.6,kickdash:1},{shape:'cave',lead:['wheels']})]},
{n:['Bell Pasture','Çanlı Yayla'],alt:2300,mix:['bells','tolls','curl','crumbs'],sec:[
  c('First Bell','İlk Çan',{...base,bells:4.5},{shape:'ridge',lead:['bells'],surf:{rock:3,plank:1}}),
  c('A Handful of Air','Bir Avuç Hava',{...base,curl:4,bells:1.6},{shape:'half',lead:['curl'],surf:{rock:3,plank:1}}),
  c('The Clock Herd','Saat Sürüsü',{...base,tolls:4.5,kickdash:1},{shape:'ruin',lead:['tolls'],surf:{rock:3,plank:1}}),
  c('Evening Ring','Akşam Çanı',{hop:1,dash1:2,wall:1.4,bells:3,tolls:2.4,curl:2.6,drum:1},{shape:'ruin',lead:['bells','tolls'],surf:{rock:3,plank:1}})]},
{n:['Rope Gorge','İp Boğazı'],alt:2900,mix:['rope','basket','kickdash','curl'],sec:[
  c('Old Ropes','Eski İpler',{...base,rope:4.5},{shape:'cave',lead:['rope'],surf:{rock:2,plank:1}}),
  c('The Basket Road','Sepet Yolu',{...base,basket:4.5,rope:1},{shape:'ridge',lead:['basket'],hi:16,surf:{rock:2,plank:1}}),
  c('The Side Wind','Yan Yel',{hop:2,leap:2,dash1:2,wall:1.6,rope:3,drop:1},{shape:'half',wind:{v:34},lead:['rope','leap']}),
  c('Loose Ends','Sarkan Uçlar',{hop:1,dash1:2,wall:1,kickdash:2,rope:3,basket:2.6,curl:1.6,crumbs:1},{shape:'cave',lead:['basket','rope']})]},
{n:['Blue Ice','Mavi Buz'],alt:3600,mix:['floe','icicles','super','drum'],sec:[
  c('Glass Floor','Cam Zemin',{...base,super:2,drop:1},{shape:'cave',ice:.42,lead:['hop','super'],surf:{ice:3,rock:1}}),
  c('The Wandering Floes','Gezgin Buzlar',{...base,floe:4.5},{shape:'cave',ice:.4,lead:['floe'],surf:{ice:1.4,rock:1}}),
  c('The Hall of Teeth','Dişli Salon',{...base,icicles:4.5,floe:1,kickdash:1},{shape:'ruin',ice:.4,lead:['icicles'],surf:{ice:1,rock:1}}),
  c('The Slide','Çığ',{hop:2,leap:2,dash1:3,super:2,drum:2,drop:1.4,icicles:1.4,wall:.8},{shape:'half',ice:.35,lead:['leap','drop'],surf:{ice:1,rock:1.4},chase:{k:.62,wait:80}})]},
{n:['Breath of Fire','Ateşin Soluğu'],alt:4200,mix:['draught','geyser','rings','crumbs'],sec:[
  c('Warm Mouths','Ilık Ağızlar',{...base,draught:4.5},{shape:'cave',lead:['draught']}),
  c('The Old Kettles','Eski Kazanlar',{...base,geyser:4.5,draught:1},{shape:'cave',lead:['geyser']}),
  c('Rings of Smoke','Duman Halkaları',{...base,rings:4.5,curl:1.4},{shape:'half',lead:['rings'],hi:18}),
  c('The Mountain Coughs','Dağ Öksürüyor',{hop:1,dash1:2,wall:1.6,draught:3,geyser:1,rings:2,kick:1,crumbs:1.4},{shape:'cave',lead:['draught','rings'],up:1,chase:{k:.6,wait:90}})]},
{n:['The Ship in the Ice','Buzdaki Gemi'],alt:4600,mix:['dream','pulse','curl','rope'],sec:[
  c('The Keel','Omurga',{...base,dream:4},{shape:'ship',lead:['dream'],surf:{rock:2,plank:2}}),
  c('Sleeping Timbers','Uyuyan Kalaslar',{...base,dream:4,curl:2,rope:1.4},{shape:'ship',lead:['dream','curl'],surf:{rock:2,plank:2}}),
  c('The Breathing Hold','Soluk Alan Ambar',{...base,pulse:3.6,crumbs:1.6,dream:1.6,basket:1},{shape:'ship',lead:['pulse'],surf:{rock:2,plank:1}}),
  c('The Deep Dream','Derin Düş',{dash1:1.4,dream:5,curl:1.6,rings:1.6,cloud:1},{shape:'isle',lead:['dream'],surf:{rock:1,plank:1}})]},
{n:['White Storm','Ak Tipi'],alt:4900,mix:['cloud','tolls','rope','super'],sec:[
  c('Crosswind','Karşı Yel',{hop:2,leap:2,dash1:3,wall:2,kick:1,super:1.4,curl:1.4},{shape:'ridge',wind:{v:-38},lead:['leap','dash1'],surf:{rock:2,ice:1}}),
  c('The Gusts','Sağanak',{hop:1.6,leap:1.6,dash1:2.4,wall:2,rope:2.4,floe:2},{shape:'half',wind:{v:62,v2:-28,P:260,on:.5},lead:['rope','floe'],surf:{rock:2,ice:1}}),
  c('Walking on Cloud','Bulutta Yürümek',{...base,cloud:4.5,tolls:1.6},{shape:'isle',lead:['cloud'],hi:18,surf:{rock:1}}),
  c('Ayaz','Ayaz',{hop:1.4,leap:1.4,dash1:3,wall:1,super:1.4,cloud:1.4,curl:1.6,sidedrum:1,drum:1.4,kickdash:1},{shape:'half',lead:['dash1','cloud'],surf:{rock:2,ice:1},chase:{k:.66,wait:75}})]},
{n:['Thin Air','İnce Hava'],alt:5137,mix:['twice','dream','rings','cloud'],sec:[
  c('The Second Breath','İkinci Soluk',{hop:1,dash1:1.6,wall:1.4,twice:4,long:3},{shape:'ridge',dash:2,lead:['long','twice'],surf:{rock:2,ice:1}}),
  c('Above the Clouds','Bulutların Üstü',{twice:2,long:2,cloud:3,rings:3,curl:1.4,dash1:1},{shape:'isle',dash:2,lead:['rings','cloud'],hi:18}),
  c('All the Roads','Bütün Yollar',{dash1:1,twice:1.6,long:1.4,bells:2,floe:1.6,rope:1.4,dream:2.4,tolls:1.6,drum:1.4,draught:1.6,basket:1,wheels:1},{shape:'cave',dash:2,lead:['bells','dream'],surf:{rock:3,ice:1}}),
  c('The Last Cold','Son Soğuk',{dash1:1.4,twice:3,long:2.4,wall:1,kickdash:1,drum:1,cloud:1.4,rings:1.4,dream:1},{shape:'half',dash:2,lead:['long','twice'],surf:{rock:2,ice:1},up:1,chase:{k:.68,wait:75}})]}
]};
const CHAP=CHAPF();
/** What room number k (0..1 through the stretch) of a stretch is asked for. */
function specOf(c,s,u,o){const C=CHAP[c],S=C.sec[s],diff=Math.min(1,.1+c*.075+s*.05+u*.2);
  return{beats:S.beats,shape:S.shape,surf:S.surf,wind:S.wind,ice:S.ice,dash:S.dash||1,hi:S.hi,chase:S.chase,up:S.up,diff,spikes:.3+diff*.5,near:diff<.35?2.4:diff<.6?1.9:1.5,...o}}
/** The endless climb: a room for the height k. Themes change every eight rooms, and it grows harder without an end. */
function endlessSpec(seed,k){const rnd=(typeof GEN!=='undefined'?GEN:require('./gen.js')).rng(seed*31+Math.floor(k/8)*977),c=Math.floor(rnd()*8),s=Math.floor(rnd()*4),q=specOf(c,s,.5),r2=(typeof GEN!=='undefined'?GEN:require('./gen.js')).rng(seed*17+k*101);
  const beats={...q.beats};if(k>12){const m=CHAP[Math.floor(rnd()*8)].mix;for(const b of m)if(b!=='twice'||q.dash>1)beats[b]=(beats[b]||0)+1.4}
  const diff=Math.min(1,.15+k*.012),enter=k?'D':'L',exit='U',way=r2()<.45?'U':'Z';
  return{th:c,sec:s,spec:{...q,beats,diff,spikes:.3+diff*.5,near:diff<.35?2.4:diff<.6?1.9:1.5,enter,exit,way,wide:44+Math.floor(r2()*16),n:[4+Math.floor(diff*2),6+Math.floor(diff*4)],chase:q.chase&&k%8>4?{...q.chase,k:.6}:null,note:r2()<.35}}}
/** One attempt (the gt-th) at room k of an endless climb: a room with its own keys as proof, or null. */
function endlessOne(seed,k,gt,first){const q=endlessSpec(seed,k),sp={...q.spec};if(first)sp.enter='L';if(gt>120)sp.note=false;if(gt>300){sp.chase=null;sp.n=[4,6]}if(gt>700)sp.beats={hop:2,wall:2,dash1:2,drum:1,rope:1};const b=(typeof GEN!=='undefined'?GEN:require('./gen.js')).build(seed*131+k*4099+gt*7,sp);if(!b)return null;const r=b.room;r.th=q.th;r.s=q.sec;r.sq=b.fr.length;r.proof=b.fr;return r}
if(typeof module!=='undefined')module.exports={endlessOne,CHAP,specOf,endlessSpec};
