'use strict';
// the deeper layer: weapon shapes, anvil carvings, companions, new foes, champions, bargains, prophecies, the bestiary

IC.hammer=['M4 9h11l3-3 3 3-3 3-3-3M4 9c0 3 2 4 5 4h3M10 13v4M6 21h9l-2-4H8z',''];
IC.paw=['M5 9a2 2.200 0 1 0 .01 0zM9.500 4a2 2.400 0 1 0 .01 0zM14.500 4a2 2.400 0 1 0 .01 0zM19 9a2 2.200 0 1 0 .01 0zM12 11.500c-3 0-6 4-6 6.800 0 2.400 2 2.700 3.500 2.200s1.500-.8 2.500-.8 1 .3 2.500.8 3.500.2 3.500-2.200c0-2.800-3-6.800-6-6.800z','M5 9a2 2.200 0 1 0 .01 0zM9.500 4a2 2.400 0 1 0 .01 0zM14.500 4a2 2.400 0 1 0 .01 0zM19 9a2 2.200 0 1 0 .01 0zM12 11.500c-3 0-6 4-6 6.800 0 2.400 2 2.700 3.500 2.200s1.500-.8 2.500-.8 1 .3 2.500.8 3.500.2 3.500-2.200c0-2.800-3-6.800-6-6.800z'];
IC.chaos=['M12 3c6 0 9 4 9 8s-3 7-7 7-6-2.500-6-5.500 2-4.500 4.500-4.500 3.500 2 3.500 3.500-1 2.500-2.500 2.500M12 3C7 3 3 7 3 12s3 9 9 9',''];
for(const n of['hammer','chaos','paw'])ICELL[n]=72+['hammer','chaos','paw'].indexOf(n);

// ---------------- three shapes for every weapon
const ASPECTS={
 sabre:[[['Plain edge','Düz ağız'],['As Sekiz gave it.','Sekiz’in verdiği gibi.']],[['Crescent','Ay Ağzı'],['The third cut throws a crescent across the hall.','Üçüncü kesiş salona bir hilal savurur.']],[['Serpent tongue','Yılan Dili'],['Cuts poison; 10% more critical chance.','Kesikler zehirler; %10 fazla kritik.']]],
 bow:[[['Plain string','Düz kiriş'],['One arrow, true.','Tek ok, dosdoğru.']],[['Three strings','Üç Kiriş'],['Each shot is three lighter arrows.','Her atış üç hafif ok.']],[['Sky bow','Gök Yayı'],['A fully drawn arrow bursts into lightning.','Tam gerilen ok yıldırımla patlar.']]],
 spear:[[['Plain shaft','Düz sap'],['Red tassel, black wood.','Al püskül, kara ağaç.']],[['Reaper’s reach','Orakçı Eli'],['The sweep drinks: 3 life for each foe cut.','Süpürüş içer: biçtiğin her düşmandan 3 can.']],[['Iron tongue','Demir Dil'],['The thrown spear calls a bolt on all it pierces.','Fırlatılan kargı deldiğine yıldırım çağırır.']]],
 drum:[[['Plain hide','Düz deri'],['A kam’s old drum.','Eski bir kam davulu.']],[['White drum','Ak Davul'],['Every fourth beat heals 4.','Her dördüncü vuruş 4 can verir.']],[['Black drum','Kara Davul'],['Waves drag foes to you and hit 20% harder.','Dalgalar düşmanı sana çeker, %20 sert vurur.']]],
 mace:[[['Plain iron','Düz demir'],['Heavy enough.','Yeterince ağır.']],[['Mountain fist','Dağ Yumruğu'],['The slam sends a second wave outward.','Sıçrayış vuruşu dışa ikinci dalga salar.']],[['Bone gürz','Kemik Gürz'],['Every blow stuns for a moment.','Her darbe bir an sersemletir.']]],
 claws:[[['Plain talons','Düz pençe'],['Two hooks of iron.','İki demir kanca.']],[['Wolf talons','Börü Pençesi'],['Every fifth hit howls, striking all around.','Her beşinci isabet ulur, çevreyi biçer.']],[['Raven talons','Kuzgun Pençesi'],['A kill gives back a dash and your special.','Öldürmek atılışı ve özel vuruşu geri verir.']]]};
const aspOf=w=>SV.asp&&SV.asp[w]||0;

// ---------------- carvings Sekiz's cousin hammers into the weapon, for one climb only
const CARVE={
 sabre:[['wide',['Broad moon','Geniş ay'],['Cuts sweep half again as wide and far.','Kesişler yarım kat geniş ve uzun.']],['fast',['Light hilt','Hafif kabza'],['Attack 22% faster.','%22 daha hızlı vur.']],['whirl',['Twin whirl','Çifte döngü'],['The spin strikes twice more.','Dönüş iki kez daha vurur.']],['third',['Third breath','Üçüncü nefes'],['The third cut hits 80% harder.','Üçüncü kesiş %80 sert.']]],
 bow:[['through',['Bodkin','Delici temren'],['Arrows pass through everything.','Oklar her şeyi delip geçer.']],['draw',['Supple horn','Esnek boynuz'],['Draw twice as fast.','İki kat hızlı ger.']],['split',['Splinter head','Kıymık temren'],['Arrows burst into three shards on a hit.','İsabet eden ok üçe saçılır.']],['volley',['Second flight','İkinci sürü'],['The fan is loosed twice.','Yelpaze iki kez atılır.']]],
 spear:[['broad',['Leaf blade','Yaprak temren'],['Thrusts are twice as broad.','Dürtüş iki kat geniş.']],['trident',['Three spears','Üç kargı'],['Throw three spears at once.','Tek seferde üç kargı fırlat.']],['ring',['Full circle','Tam halka'],['The sweep goes all the way round.','Süpürüş tam tur atar.']],['long',['Ash pole','Uzun gönder'],['Reach 35% further.','%35 daha uzağa eriş.']]],
 drum:[['round',['Open hide','Açık deri'],['Waves go out on every side.','Dalga her yana gider.']],['echo',['Echo','Yankı'],['Every beat sounds twice.','Her vuruş iki kez çınlar.']],['quake',['Deep frame','Derin kasnak'],['The great shake is wider and stuns.','Büyük sarsıntı geniş ve sersemletici.']],['ember',['Ember rim','Korlu kasnak'],['Beats set foes alight.','Vuruşlar tutuşturur.']]],
 mace:[['swift',['Hollow core','Oyuk göbek'],['Swing 25% faster.','%25 daha hızlı salla.']],['twice',['Twin peaks','Çifte doruk'],['The leap lands a second blow.','Sıçrayış ikinci kez vurur.']],['wave',['Ringing iron','Çınlayan demir'],['Every blow sends a small shockwave.','Her darbe küçük bir sarsıntı yayar.']],['brain',['Skull seeker','Baş arayan'],['20% more critical chance.','%20 fazla kritik.']]],
 claws:[['twin',['Shadow claws','Gölge pençe'],['Every hit strikes again at 40%.','Her isabet %40 güçle bir daha.']],['hunt',['Long rush','Uzun hamle'],['The rush goes further and returns on a kill.','Hamle uzar, öldürünce geri dolar.']],['bleed',['Barbs','Çengel'],['Hits open wounds that bleed.','İsabetler kanatan yara açar.']],['thirst',['Red thirst','Al susuzluk'],['2% of damage returns as life.','Hasarın %2’si can olur.']]]};
const carved=k=>!!(G.run&&G.run.hams&&G.run.hams.includes(k));
const carveLeft=()=>CARVE[SV.weapon].filter(c=>!carved(c[0]));

// ---------------- companions
const PETS={
 boru:{n:['Wolf cub','Börü eniği'],d:['Runs at the nearest foe and bites.','En yakın düşmana koşup ısırır.'],m:'wolf',sc:.55,dmg:14,cd:1.5,range:1},
 kus:{n:['Young magpie','Saksağan yavrusu'],d:['Pecks from above and fetches coin from afar.','Tepeden gagalar, uzaktaki akçeyi getirir.'],m:'hawk',sc:.62,dmg:9,cd:1.2,range:1.2,fly:1.9},
 alev:{n:['Tame albız','Uslu albız'],d:['Floats behind and throws fire.','Ardında süzülüp ateş atar.'],m:'albiz',sc:.62,dmg:11,cd:1.9,range:7,fly:.5}};
const petLv=k=>SV.pets&&SV.pets[k]||0;
function mkPet(){G.pet=null;const k=SV.pet;if(!k||!petLv(k))return;const d=PETS[k],p=G.p;G.pet={k,d,x:p.x-1,z:p.z-.5,y:d.fly||0,yaw:p.yaw,A:mkActor(d.m,null),cd:1,run:0,ph:0,bite:0,sc:d.sc*(1+(petLv(k)-1)*.12)}}
function updatePet(dt){const q=G.pet,p=G.p;if(!q)return;const d=q.d,lv=petLv(q.k),f=G.mode==='room'?nearest(p.x,p.z,8):null;q.cd-=dt;q.bite=max(0,q.bite-dt);
 if(q.k==='kus')for(const o of G.orbs)if(o.k==='akce'&&o.t>.6){o.x+=(p.x-o.x)*min(1,dt*3);o.z+=(p.z-o.z)*min(1,dt*3)}
 let tx=p.x-sin(p.yaw)*1.3+cos(p.yaw)*.8,tz=p.z-cos(p.yaw)*1.3-sin(p.yaw)*.8;
 if(f&&d.range<3){tx=f.x;tz=f.z}
 const dx=tx-q.x,dz=tz-q.z,dist=hyp(dx,dz),sp=dist>6?14:6.5,move=dist>(f&&d.range<3?f.r+.4:.4);
 if(move){q.x+=dx/dist*min(dist,sp*dt);q.z+=dz/dist*min(dist,sp*dt);q.yaw+=angd(q.yaw,Math.atan2(dx,dz))*min(1,dt*12)}else if(f)q.yaw+=angd(q.yaw,Math.atan2(f.x-q.x,f.z-q.z))*min(1,dt*12);
 if(f&&q.cd<=0){const fd=hyp(f.x-q.x,f.z-q.z)-f.r;if(fd<d.range){q.cd=d.cd*(1-(lv-1)*.15);q.bite=.3;const dm=d.dmg*(1+(lv-1)*.5)*(1+G.run.reg*.3);
   if(q.k==='alev'){Snd.play('fire');shoot({x:q.x,z:q.z,a:Math.atan2(f.x-q.x,f.z-q.z),speed:10,life:1,dmg:dm,slot:'proc',kind:'fire',r:.3,col:[1,.6,.2]})}
   else{hitFoe(f,dm,{slot:'proc',ang:q.yaw});burst(f.x,.8,f.z,5,[1,.9,.7],S.streak,5,.2,true)}}}
 q.run=lerp(q.run,move?1:0,min(1,dt*10));q.ph+=dt*13*q.run;const A=q.A.a,y=q.y;
 if(q.A.kind==='quad'){poseQuad(A,{t:G.time,run:q.run,phase:q.ph,gallop:dist>2,clip:q.bite>0?'bite':null,ct:1-q.bite/.3,seed:3},dt);A.solve(q.x,0,q.z,q.yaw,q.sc,A.lean||0,0)}
 else if(q.A.kind==='man'){poseHuman(A,{t:G.time,run:q.run,phase:q.ph,clip:q.bite>0?'cast':null,ct:1-q.bite/.3,seed:5,float:1},dt);A.solve(q.x,y+sin(G.time*3)*.1,q.z,q.yaw,q.sc)}
 else{A.a.fill(0);A.o.fill(0);const flap=sin(G.time*14)*.6;A.set(3,0,0,flap);A.set(4,0,0,flap*.8);A.set(5,0,0,-flap);A.set(6,0,0,-flap*.8);A.solve(q.x,q.bite>0?.9:y+sin(G.time*3)*.12,q.z,q.yaw,q.sc,q.bite>0?.4:0,0)}}

// ---------------- more foes, built on the bodies we have, each with its own craft
Object.assign(FOES,{
 shade:{n:['Ember Shade','Köz Gölgesi'],model:'kormos',tint:[.25,.05,.45,.55],hp:52,spd:3.6,r:.45,dmg:9,ai:'melee',wp:'sickle',range:1.6,wind:.45,clip:'slashR',blink:1},
 bellows:{n:['Bellows Keeper','Körükçü'],model:'nailer',tint:[1,.45,.1,.45],hp:95,spd:1.9,r:.5,dmg:0,ai:'ward',wp:'staff',range:9,wind:.8,clip:'raise'},
 brood:{n:['Brood Toad','Kuluçka Kurbağa'],model:'frog',tint:[.55,.2,.6,.4],size:1.35,hp:150,spd:1.3,r:.75,dmg:0,ai:'brood',range:9,wind:1,clip:'raise'},
 mender:{n:['Grass Mender','Ot Ebesi'],model:'archer',tint:[.6,1,.7,.5],hp:70,spd:2.4,r:.42,dmg:0,ai:'mend',wp:'fbow',range:9,wind:.9,clip:'bow'},
 wraith:{n:['Pale Mower','Solgun Orakçı'],model:'reaper',tint:[.4,1,1,.5],hp:80,spd:2.8,r:.5,dmg:15,ai:'warp',wp:'scythe',range:8,wind:.7,clip:'sweep'},
 chain:{n:['Chain Warden','Zincirci'],model:'guard',tint:[.8,.05,.15,.5],hp:150,spd:2,r:.65,dmg:10,ai:'pull',wp:'halberd',range:7,wind:.85,clip:'thrust',armor:.15}});
REGFOES[0].push('shade','bellows');REGFOES[1].push('brood','drowned');REGFOES[2].push('mender','wraith');REGFOES[3].push('chain','wraith','shade');
Object.assign(COST,{shade:1.4,bellows:1.6,brood:2.6,mender:1.6,wraith:1.7,chain:2.2});
function craft(f,target,w){const ai=f.d.ai,H0={from:f,wind:w};
 if(ai==='ward')addHaz({...H0,shape:'none',fire:()=>{if(!f.alive)return;Snd.play('cast');for(const o of liveFoes())if(o!==f&&!o.boss&&hyp(o.x-f.x,o.z-f.z)<5){o.ward=4;ringFx(o.x,o.z,1,[1,.6,.2],.4)}f.ward=1}});
 else if(ai==='brood')addHaz({...H0,shape:'none',fire:()=>{if(!f.alive||G.foes.filter(o=>o.alive&&o.k==='leech').length>=5)return;for(let i=0;i<2;i++){const q={x:f.x+rnd(-1.6,1.6),z:f.z+rnd(-1.6,1.6),r:.3};G.room.clampIn(q,.4);mkFoe('leech',q.x,q.z,{delay:.6})}}});
 else if(ai==='mend')addHaz({...H0,shape:'none',fire:()=>{if(!f.alive)return;let worst=null;for(const o of liveFoes())if(!o.boss&&o.hp<o.max&&(!worst||o.hp/o.max<worst.hp/worst.max))worst=o;if(!worst)return;worst.hp=min(worst.max,worst.hp+worst.max*.35);Snd.play('heal');part({line:true,a:[f.x,1.2,f.z],b:[worst.x,1,worst.z],w:.14,life:.35,col:[.5,1,.6],spr:S.streak,add:true});ringFx(worst.x,worst.z,1,[.4,1,.5],.4)}});
 else if(ai==='warp'){const p=G.p,x=p.x-sin(p.yaw)*1.5,z=p.z-cos(p.yaw)*1.5,q={x,z};G.room.clampIn(q,.6);addHaz({...H0,shape:'disc',x:q.x,z:q.z,r:1.9,dmg:f.d.dmg*(1+G.run.reg*.18),wind:w+.25,fire:h=>{if(!f.alive)return;burst(f.x,1,f.z,10,[.6,1,1],S.smoke,3,.4);f.x=h.x;f.z=h.z;f.clip='sweep';f.ct=.5;Snd.play('swing')}})}
 else if(ai==='pull')addHaz({...H0,shape:'lane',x:f.x,z:f.z,a:f.yaw,len:f.d.range,w:.8,dmg:f.d.dmg*(1+G.run.reg*.18),col:[.9,.1,.2],fire:h=>{if(!f.alive)return;part({line:true,a:[f.x,1,f.z],b:[f.x+sin(h.a)*h.len,1,f.z+cos(h.a)*h.len],w:.2,life:.25,col:[.8,.8,.9],spr:S.streak});const p=G.p;if(p.dashT<=0&&inHaz(h,p.x,p.z,.36)){p.x=f.x+sin(h.a)*1.4;p.z=f.z+cos(h.a)*1.4}}})}

// ---------------- what a champion carries
const AFFIX={swift:{n:['Swift','Çevik'],c:[.5,1,.8]},stone:{n:['Stone-skinned','Taş derili'],c:[.75,.75,.85]},split:{n:['Twin-souled','Çift canlı'],c:[.8,.5,1]},fire:{n:['Volatile','Patlayan'],c:[1,.45,.1]},drink:{n:['Blood-drinker','Kan içen'],c:[1,.1,.25]},call:{n:['Caller','Çağıran'],c:[.3,.6,1]}};
function crown(f,n){const keys=Object.keys(AFFIX);f.aff=[];while(f.aff.length<n){const k=pick(keys);if(!f.aff.includes(k))f.aff.push(k)}
 if(f.aff.includes('stone'))f.armor=.45;if(f.aff.includes('swift'))f.d={...f.d,spd:f.d.spd*1.45,wind:f.d.wind*.75};for(const it of f.A.it)it.rim=AFFIX[f.aff[0]].c}
const CHAMPS=[['Kazan, the Unquenched','Sönmeyen Kazan'],['Mother of Reeds','Sazlık Anası'],['Grey Mane','Boz Yele'],['First Chain','Zincirbaşı']];
function affixDeath(f){if(!f.aff)return;if(f.aff.includes('split'))for(let i=0;i<2;i++){const q={x:f.x+rnd(-1,1),z:f.z+rnd(-1,1)};G.room.clampIn(q,.5);mkFoe(pick(['kormos','beetle']),q.x,q.z,{delay:.5})}
 if(f.aff.includes('fire'))addHaz({shape:'disc',x:f.x,z:f.z,r:2.6,wind:.9,dmg:18,keep:true,col:[1,.45,.1],fire:h=>{shake(.3);Snd.play('slam');burst(h.x,.4,h.z,22,[1,.55,.1],S.flame,8,.35)}})}
function affixTick(f,dt){if(f.aff&&f.aff.includes('call')){f.callT=(f.callT||4)-dt;if(f.callT<=0){f.callT=7;if(G.foes.filter(o=>o.alive).length<6){const q=G.room.spot(.5,G.p,3);mkFoe(pick(['kormos','beetle']),q[0],q[1])}}}}

// ---------------- dark bargains: three halls of hardship, then a gift that stays
const CURSES={horde:['More foes come','Daha çok düşman gelir'],frail:['You take 30% more harm','%30 fazla zarar görürsün'],lame:['One dash fewer','Bir atılış eksik'],mute:['No war cry','Nara yok'],empty:['No soul stones','Can taşı yok'],haste:['Foes are 25% faster','Düşman %25 hızlı'],bitter:['Healing is halved','İyileşme yarıya iner'],dull:['Special is slow to return','Özel vuruş geç dolar']};
const BLESS={might:[['+30% attack damage','+%30 vuruş hasarı'],'dmgAtk',30],bulk:[['+60 life','+60 can'],'maxHp',60],wings:[['+1 dash','+1 atılış'],'dashN',1],eye:[['+15% critical chance','+%15 kritik'],'crit',15],art:[['+45% special damage','+%45 özel hasar'],'dmgSpec',45],voice:[['War cry fills 70% faster','Nara %70 hızlı dolar'],'naraGain',70],purse:[['+80% coin','+%80 akçe'],'coinUp',80],thirst:[['2.5% of damage heals','Hasarın %2,5’i can olur'],'lifesteal',2.5]};
const cursed=k=>!!(G.run&&G.run.curse&&G.run.curse.k===k&&G.run.curse.left>0);
function bargain(cur,done){const c=Object.keys(CURSES).sort(()=>Math.random()-.5),b=Object.keys(BLESS).sort(()=>Math.random()-.5),pairs=[0,1,2].map(i=>[c[i],b[i]]);
 UI.open(`<h2 style="color:#c8a0ff">${svg('chaos')} ${t('The nameless dark','Adsız karanlık')}</h2><p class="say">${t('Carry my weight for three halls and keep what I give.','Üç oda yükümü taşı, verdiğim sende kalsın.')}</p>${pairs.map((q,i)=>`<button class="boon" data-a="${i}" style="--g:#c8a0ff">${svg('chaos')}<span><em>${t('three halls','üç oda')}: ${L(CURSES[q[0]])}</em><b>${L(BLESS[q[1]][0])}</b></span></button>`).join('')}<div class="row"><button class="btn" data-a="x">${t('Walk away','Geçip git')}</button></div>`,a=>{UI.close();if(a!=='x'){const q=pairs[+a];G.run.curse={k:q[0],b:q[1],left:3};calcMods();Snd.play('roar');tally('bargain')}done()},{cls:'low'})}
function curseStep(){const c=G.run.curse;if(!c||c.left<=0)return;if(--c.left<=0){G.run.bless=G.run.bless||[];G.run.bless.push(c.b);G.run.curse=null;calcMods();Snd.play('gift');UI.toast(`${svg('chaos')} ${L(BLESS[c.b][0])}`)}else calcMods()}

// ---------------- everything above written into the sums
function extraMods(add){const w=SV.weapon,a=aspOf(w),r=G.run,qb=SV.qb||{};add('dmg',(qb.dmg||0)+(r&&r.evDmg||0));add('maxHp',qb.hp||0);add('regenRoom',qb.regen||0);
 if(a)M['asp_'+w+a]=1;if(w==='sabre'&&a===2)add('crit',10);
 if(!r)return;for(const k of r.hams||[])M['h_'+k]=1;
 if(M.h_fast)add('atkSpd',22);if(M.h_swift)add('atkSpd',25);if(M.h_brain)add('crit',20);if(M.h_long)add('reach',35);if(M.h_thirst)add('lifesteal',2);
 for(const b of r.bless||[])add(BLESS[b][1],BLESS[b][2]);
 if(cursed('lame'))add('dashN',-1);if(cursed('frail'))add('armor',-30);if(cursed('bitter'))add('healUp',-50);if(cursed('dull'))add('specCd',-80)}
// a blow as this weapon, shape and carvings make it
function shapeAtk(c,i){const o={...c};if(M.h_wide){o.r*=1.5;o.a*=1.3}if(M.h_third&&i===2)o.m*=1.8;if(M.h_broad&&o.kind==='lane')o.w*=2;if(M.h_ring&&o.clip==='sweep')o.a=TAU;if(M.h_round&&o.kind==='cone')o.a=TAU;if(M.asp_drum2){o.m*=1.2;o.kb=-4}return o}
let beat=0,talon=0,sweepN=0;
function afterAtk(p,c,a){const w=WEAPONS[p.w],base=w.dmg*c.m*(1+(SV.wlv[p.w]||0)*.1);
 if(M.asp_sabre1&&c.clip==='over')shoot({x:p.x,z:p.z,a:p.yaw,speed:12,life:.6,dmg:base*.7,slot:'atk',kind:'wave',pierce:9,r:.8,col:[.7,.9,1]});
 if(M.asp_drum1&&++beat%4===0)heal(4);
 if(M.h_echo&&c.kind==='cone')G.haz.push({shape:'none',t:0,wind:.16,fire:()=>{Snd.play('drum');sectorHit(p.x,p.z,p.yaw,c.r*(1+pct('reach'))*(1+pct('aoe')),c.a,base*.55,{slot:'atk'});ringFx(p.x,p.z,c.r*.8,[1,.8,.4],.25)}});
 if(M.h_wave&&c.kind==='arc'){const x=p.x+sin(p.yaw)*1.6,z=p.z+cos(p.yaw)*1.6;areaHit(x,z,1.5,base*.35,{slot:'proc'});ringFx(x,z,1.5,[1,.8,.5],.3)}}
function afterSpec(p,c,i){const w=WEAPONS[p.w],base=w.dmg*c.m*(1+(SV.wlv[p.w]||0)*.1),again=(delay,fn)=>G.haz.push({shape:'none',t:0,wind:delay,keep:true,fire:fn});
 if(p.w==='sabre'&&M.h_whirl&&i===c.at.length-1)for(const d of[.16,.32])again(d,()=>{areaHit(p.x,p.z,c.r,base*.5,{slot:'spec'});ringFx(p.x,p.z,c.r,[1,.9,.6],.2);Snd.play('swing')});
 if(p.w==='bow'&&M.h_volley)again(.18,()=>{Snd.play('bow');for(let j=0;j<c.n;j++)shoot({x:p.x,z:p.z,a:p.yaw+(j/(c.n-1)-.5)*c.spread+.07,speed:c.speed,life:c.life,dmg:base,slot:'spec',pierce:M.pierce||0,col:[1,.9,.6]})});
 if(p.w==='spear'&&M.h_trident)for(const d of[-.35,.35])shoot({x:p.x,z:p.z,a:p.yaw+d,speed:c.speed,life:c.r/c.speed,dmg:base*.7,slot:'spec',kind:'spear',pierce:99,r:.45,boom:true,col:[1,.8,.5]});
 if(p.w==='drum'&&M.h_quake){areaHit(p.x,p.z,c.r*1.45,base*.5,{slot:'spec'});for(const f of liveFoes())if(hyp(f.x-p.x,f.z-p.z)<c.r*1.45+f.r)stun(f,1);ringFx(p.x,p.z,c.r*1.45,[1,.7,.3],.5)}
 if(p.w==='mace'){if(M.asp_mace1)G.haz.push({shape:'none',t:0,wind:.25,keep:true,fire:()=>{areaHit(p.x,p.z,c.r*1.8,base*.45,{slot:'proc'});ringFx(p.x,p.z,c.r*1.8,[1,.75,.4],.45);Snd.play('slam')}});if(M.h_twice)again(.4,()=>{areaHit(p.x,p.z,c.r,base*.6,{slot:'spec'});ringFx(p.x,p.z,c.r,[1,.9,.6],.35);Snd.play('slam');shake(.3)})}}
function onHit(f,dmg,o){const p=G.p,slot=o.slot||'atk';if(slot==='proc'||o.dot)return;
 if(M.asp_sabre2&&slot==='atk')burn(f,6);if(M.h_ember&&p.w==='drum')burn(f,8);if(M.h_bleed&&p.w==='claws')burn(f,7);
 if(M.asp_mace2&&slot==='atk')stun(f,.35);
 if(M.asp_spear1&&slot==='atk'&&p.act&&p.act.c&&p.act.c.clip==='sweep')heal(3,true);
 if(M.asp_spear2&&slot==='spec')G.haz.push({shape:'none',t:0,wind:.05,fire:()=>zap(f,18)});
 if(M.h_twin&&slot==='atk')G.haz.push({shape:'none',t:0,wind:.07,fire:()=>hitFoe(f,dmg*.4,{slot:'proc'})});
 if(M.asp_claws1&&slot==='atk'&&++talon%5===0){ringFx(p.x,p.z,2.6,[.9,.9,1],.3);G.haz.push({shape:'none',t:0,wind:.04,fire:()=>areaHit(p.x,p.z,2.6,26,{slot:'proc'})})}}
function onKill(f){const p=G.p;
 if(M.asp_claws2){p.dashes=maxDash();p.specT=0}if(M.h_hunt&&p.act&&p.act.type==='spec')p.specT=0;
 affixDeath(f);
 SV.foe=SV.foe||{};SV.foe[f.k]=(SV.foe[f.k]||0)+1;if(f.champ){tally('champ');qProg('champ')}qProg('kill',f.k);check()}

// ---------------- prophecies: what Suna has ruled a box for
const PRO=[];
const pro=(id,en,tr,f,need,rw,n)=>PRO.push({id,n:[en,tr],f,need,rw,c:n});
const cnt=k=>()=>SV.tally&&SV.tally[k]||0,met=k=>()=>SV.seen['fell_'+k]||0;
pro('al','Fell the Red Mother','Al Karısı’nı devir',met('alk'),1,'night',5);pro('serp','Fell Abra and Yutpa','Abra ile Yutpa’yı devir',met('serp'),1,'night',8);pro('yelb','Fell Yelbegen','Yelbegen’i devir',met('yelb'),1,'key',1);pro('gate','Open the Gate','Kapı’yı aç',met('gate'),1,'bead',4);
pro('w1','See one morning','Bir sabah gör',()=>SV.wins,1,'key',1);pro('w3','See three mornings','Üç sabah gör',()=>SV.wins,3,'nail',3);pro('w10','Finish the tale','Masalı bitir',()=>SV.wins,10,'bead',12);
pro('k100','Fell 100 foes','100 düşman devir',()=>SV.kills,100,'night',6);pro('k500','Fell 500 foes','500 düşman devir',()=>SV.kills,500,'nail',3);pro('k2000','Fell 2000 foes','2000 düşman devir',()=>SV.kills,2000,'key',3);
for(const w of WKEYS)pro('wp_'+w,`Fell a lord with the ${WEAPONS[w].n[0]}`,`${WEAPONS[w].n[1]} ile bir bey devir`,cnt('lord_'+w),1,'nail',2);
pro('clean','Clear 5 halls unhurt','5 odayı yarasız geç',cnt('clean'),5,'night',8);pro('clean2','Clear 25 halls unhurt','25 odayı yarasız geç',cnt('clean'),25,'key',2);
pro('champ','Fell 3 champions','3 yiğit başı devir',cnt('champ'),3,'nail',2);pro('champ2','Fell 15 champions','15 yiğit başı devir',cnt('champ'),15,'bead',5);
pro('barg','Strike 3 dark bargains','3 karanlık pazarlık yap',cnt('bargain'),3,'night',6);pro('duo','Hold a joined gift','Birleşik armağan al',cnt('duo'),1,'bead',2);pro('leg','Hold a great gift','Ulu armağan al',cnt('leg'),1,'bead',2);
pro('many','Carry 12 gifts in one climb','Bir tırmanışta 12 armağan taşı',()=>G.run?Object.keys(G.run.boons).length:0,12,'key',2);
pro('carve','Have 3 carvings at once','Aynı anda 3 oyma taşı',()=>G.run&&G.run.hams?G.run.hams.length:0,3,'nail',3);
pro('pet','Raise a companion to the full','Bir yoldaşı tam büyüt',()=>Math.max(0,...Object.keys(PETS).map(petLv)),3,'night',10);
pro('asp','Own 6 weapon shapes','6 silah biçimi edin',()=>Object.values(SV.aspOwn||{}).reduce((a,o)=>a+Object.keys(o).length,0),6,'nail',4);
pro('home','Furnish your whole corner','Köşeni baştan başa döşe',()=>DECOR.filter(d=>SV.decor[d.k]).length,DECOR.length,'night',15);
pro('oath','Open the Gate under oath 3','Yemin 3 ile Kapı’yı aç',cnt('oath3'),1,'key',3);
function check(){SV.pro=SV.pro||{};for(const q of PRO){if(SV.pro[q.id]||q.f()<q.need)continue;SV.pro[q.id]=1;SV[q.rw]+=q.c;store();UI.toast(`${svg('book')} ${L(q.n)} · ${svg(q.rw)} +${q.c}`);Snd.play('gift')}}
function tally(k,n=1){SV.tally=SV.tally||{};SV.tally[k]=(SV.tally[k]||0)+n;store();check()}

// ---------------- the bestiary
const LORE={kormos:['Erlik’s errand boys. They bite what they cannot carry.','Erlik’in ayakçıları. Taşıyamadıklarını ısırırlar.'],thrall:['Stoked the forges so long he forgot how to stop hitting.','Ocak körükleye körükleye vurmayı bırakmayı unutmuş.'],archer:['Shoots from soot. Aim is the only clean thing about them.','İsten ok atar. Temiz olan tek yanı nişanı.'],albiz:['A small ill wind with opinions.','Fikirleri olan küçük bir kötü yel.'],beetle:['Carries one coal and one bad idea.','Bir köz, bir de kötü fikir taşır.'],frog:['Leaps first. Has never looked.','Önce sıçrar. Baktığı görülmemiştir.'],drowned:['Still holds the shield that did not float.','Suda yüzmeyen kalkanını hâlâ tutar.'],leech:['A mouth with a long afterthought.','Ardı uzun bir ağız.'],flower:['Smells lovely from very far away.','Çok uzaktan güzel kokar.'],balbal:['A stone set for a dead warrior, still on duty.','Ölü bir yiğide dikilen taş, hâlâ nöbette.'],wolf:['Golden, proud, and owes a magpie a tooth.','Altın tüylü, kibirli, saksağana bir diş borçlu.'],cen:['Rider and horse gave up arguing and merged.','Binici ile at kavgayı bırakıp birleşmiş.'],ox:['The world rests on a cousin of his.','Dünya onun bir akrabasının boynuzunda durur.'],reaper:['Mows at night so nobody can complain.','Kimse laf etmesin diye gece biçer.'],hawk:['Sees you long before you see its shadow.','Gölgesini görmeden çok önce seni görür.'],guard:['Has said no for nine hundred years.','Dokuz yüz yıldır “olmaz” der.'],nailer:['Binds things with iron so they stay put.','Kımıldamasın diye her şeyi demirle bağlar.'],hand:['The gate’s roots, looking for ankles.','Kapının kökleri, bilek arar.'],mirror:['Every move you know, and worse manners.','Bildiğin her hamle, daha kötü terbiye.'],shade:['A coal that remembers being a person.','İnsan olduğunu hatırlayan bir köz.'],bellows:['Breathes strength into others. Break them first.','Başkasına güç üfler. Önce onu kır.'],brood:['Never travels alone.','Hiç yalnız gezmez.'],mender:['Heals friends with last year’s grass.','Dostlarını geçen yılın otuyla sarar.'],wraith:['Already behind you.','Çoktan arkanda.'],chain:['Wants you closer. Do not oblige.','Seni yakın ister. Gitme.']};
function bestiary(){return Object.keys(FOES).map(k=>{const n=SV.foe&&SV.foe[k]||0;return`<p><b>${n?L(FOES[k].n):'???'}</b>${n?` <i>×${n} · ${L(LORE[k])}</i>`:''}</p>`}).join('')}

// ---------------- floor traps that cross a whole hall
function trapTick(dt){const R=G.room,cur=G.run.cur;if(G.cleared||cur.type!=='fight'&&cur.type!=='elite'||(cur.seed%3)||cur.first)return;G.trapT=(G.trapT||4)-dt;if(G.trapT>0)return;G.trapT=6.5;
 const col=[[1,.45,.1],[.3,.9,1],[1,.85,.3],[.55,.45,1]][cur.reg],along=Math.random()<.5,o=clamp((along?G.p.z:G.p.x)+rnd(-1,1),-4,4),x=along?-R.hx:o,z=along?o:-R.hz;
 addHaz({shape:'lane',x,z,a:along?PI/2:0,len:(along?R.hx:R.hz)*2,w:1.7,wind:1.5,dmg:11+cur.reg*3,col,keep:true,fire:h=>{Snd.play(cur.reg===0?'fire':cur.reg===3?'zap':'slam');for(let i=0;i<24;i++)part({x:h.x+sin(h.a)*h.len*i/24,y:.2,z:h.z+cos(h.a)*h.len*i/24,vy:rnd(2,5),g:9,life:.5,s:.3,spr:cur.reg===0?S.flame:cur.reg===1?S.drop:cur.reg===2?S.leaf:S.shard,col,add:cur.reg===0})}})}

// ---------------- menus of the new things
function petMenu(){SV.pets=SV.pets||{};const keys=Object.keys(PETS);
 UI.rows(t('Companions','Yoldaşlar'),'paw',`${svg('bead')} ${SV.bead}`,keys.map(k=>{const q=PETS[k],lv=petLv(k),full=lv>=3,c=[3,4,6][lv];return{i:'paw',n:L(q.n)+` <small>${'●'.repeat(lv)}${'○'.repeat(3-lv)}</small>`,d:L(q.d),on:SV.pet===k,q:full?SV.pet===k?svg('check'):'':`${svg('bead')}${c}`,no:!lv&&SV.bead<c}}),
  a=>{if(a[0]==='u'){const k=a.slice(1),c=[3,4,6][petLv(k)];SV.bead-=c;SV.pets[k]=petLv(k)+1;SV.pet=k;store();Snd.play('gift');check()}
   else{const k=keys[+a];if(!petLv(k)){SV.bead-=3;SV.pets[k]=1;SV.pet=k;Snd.play('gift')}else SV.pet=SV.pet===k?'':k;store()}
   mkPet();UI.keepScroll(()=>petMenu())},
  keys.filter(k=>petLv(k)&&petLv(k)<3).map(k=>`<div class="row"><button class="btn small" data-a="u${k}" ${SV.bead<[3,4,6][petLv(k)]?'disabled':''}>${svg('up')} ${L(PETS[k].n)} · ${svg('bead')}${[3,4,6][petLv(k)]}</button></div>`).join(''))}
function shapeRows(w){SV.aspOwn=SV.aspOwn||{};return`<h3>${t('Shape of the','Biçimi:')} ${L(WEAPONS[w].n)}</h3>${ASPECTS[w].map((a,i)=>{const own=!i||SV.aspOwn[w]&&SV.aspOwn[w][i],on=aspOf(w)===i;return`<button class="boon ${on?'on':''}" data-a="s${i}" ${!own&&(SV.key<1||SV.nail<2)?'disabled':''}>${svg(WEAPONS[w].icon)}<span><b>${L(a[0])}</b><i>${L(a[1])}</i></span><q>${own?on?svg('check'):'':`${svg('key')}1 ${svg('nail')}2`}</q></button>`}).join('')}`}
function takeShape(i){const w=SV.weapon;SV.asp=SV.asp||{};SV.aspOwn=SV.aspOwn||{};SV.aspOwn[w]=SV.aspOwn[w]||{};if(i&&!SV.aspOwn[w][i]){SV.key--;SV.nail-=2;SV.aspOwn[w][i]=1;Snd.play('slam')}SV.asp[w]=i;store();check()}
function carveMenu(done){const list=carveLeft().sort(()=>Math.random()-.5).slice(0,3),w=SV.weapon;
 UI.open(`<h2>${svg('hammer')} ${t('A carving in the iron','Demire bir oyma')}</h2>${list.map((c,i)=>`<button class="boon" data-a="${i}">${svg(WEAPONS[w].icon)}<span><b>${L(c[1])}</b><i>${L(c[2])}</i></span></button>`).join('')}`,a=>{UI.close();G.run.hams=G.run.hams||[];G.run.hams.push(list[+a][0]);calcMods();Snd.play('slam');check();done()},{cls:'low'})}
function ledgerExtra(){SV.pro=SV.pro||{};const n=Object.keys(SV.pro).length;
 return`${questLedger()}<details><summary>${svg('book')} ${t('Prophecies','Kehanetler')} ${n}/${PRO.length}</summary>${PRO.map(q=>`<p>${SV.pro[q.id]?svg('check'):'○'} <b>${L(q.n)}</b> <i>${SV.pro[q.id]?'':`${Math.min(q.need,q.f())}/${q.need} · ${svg(q.rw)}${q.c}`}</i></p>`).join('')}</details><details><summary>${svg('skull')} ${t('Bestiary','Yaratıklar')}</summary>${bestiary()}</details>`}
