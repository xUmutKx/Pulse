'use strict';
/* The deeper half: a companion who grows, things the herd asks for, the pond, keepsakes, the notebook and the hard winter. */
const More=(()=>{
const X=()=>{const d={relics:[],worn:[],fish:{},kills:{},ach:{},wishes:0,catches:0,elites:0,shrines:0,chests:0,heat:0,comp:0,wishT:35,wins:0};S.x=S.x||{};for(const k in d)if(S.x[k]===undefined)S.x[k]=d[k];return S.x};
const TT=a=>a?t(a[0],a[1]):'';
const stars=(n,s)=>img('@star',`style="width:${s||18}px;height:${s||18}px;display:inline-block;vertical-align:middle"`).repeat(n);

// ---------------------------------------------------------------- a fish for the sheet, and what can be cooked from it
ART.common().push({n:'i_balik',w:56,h:56,ax:28,ay:50,s:1.56,f:x=>{ART.pc(x,'M6 30Q18 10 36 18L50 10L46 28L52 44L36 38Q18 48 6 30Z',C.li,{ow:3.4,box:[4,8,50,40],draw:x=>{ART.ln(x,'M22 20Q30 30 22 40',C.vi,3);ART.ln(x,'M30 20Q38 29 30 39',C.vi,3)}});ART.fi(x,ART.el(14,28,3.2),C.ink)}});
DB.res.balik=['Fish','Balık'];
DB.rec.tava={n:['Pan fish','Balık tava'],c:{balik:2},q:[62,7],k:3,s:.01,d:['Gone before it cools','Soğumadan biter']};
DB.rec.bugulama={n:['Steamed fish','Balık buğulama'],c:{balik:2,kok:2},q:[75,10],k:4,s:0,d:['The pot is scraped clean','Kazanın dibi sıyrılır']};

// ---------------------------------------------------------------- the companion: twelve kinds, twelve ways of helping
const SK={sheep:{n:['Lullaby wool','Ninni yünü'],d:['Mends a heart now and then','Ara sıra bir kalp iyileştirir'],cd:22,range:99},
 goat:{n:['Headbutt','Toslama'],d:['Charges the nearest','En yakına toslar'],cd:3.2,range:6,dmg:30},
 hare:{n:['Quick feet','Tez ayak'],d:['Kicks again and again','Art arda tekmeler'],cd:.9,range:2.6,dmg:9},
 fox:{n:['Light fingers','Uzun parmak'],d:['Bites, and pockets bones','Isırır, kemik aşırır'],cd:2.4,range:4,dmg:14},
 hog:{n:['Quills','Diken yumağı'],d:['Pricks all around','Çevresini diker'],cd:4,range:2.2,dmg:18},
 bear:{n:['Great paw','Koca pençe'],d:['Slams and stuns','Vurup sersemletir'],cd:5.5,range:2.8,dmg:34},
 cat:{n:['Claws','Tırmık'],d:['Sometimes strikes very hard','Kimi zaman çok sert vurur'],cd:2,range:3,dmg:15},
 owl:{n:['Ink feather','Mürekkep tüyü'],d:['Shoots from afar','Uzaktan atar'],cd:1.8,range:7,dmg:14},
 crow:{n:['Loud friends','Gürültücü dostlar'],d:['Throws two crows','İki karga salar'],cd:3.6,range:8,dmg:12},
 badger:{n:['Pitfall','Çukur'],d:['Digs a biting hole','Isıran bir çukur açar'],cd:4.5,range:5,dmg:16},
 deer:{n:['Antler guard','Boynuz siperi'],d:['Guards you from a blow','Bir darbeyi karşılar'],cd:18,range:99},
 mole:{n:['From below','Yerin altından'],d:['Holds one fast','Birini yere mıhlar'],cd:4,range:6,dmg:12}};
const PERKS={guc:{n:['Stout','Gürbüz'],d:['Skill hits a third harder','Becerisi üçte bir sert']},cevik:{n:['Nimble','Çevik'],d:['Skill comes back sooner','Becerisi erken dolar']},ugur:{n:['Lucky','Uğurlu'],d:['More bones on your nights','Akında daha çok kemik']},sifaci:{n:['Nurse','Şifacı'],d:['May mend you after a room','Oda sonunda iyileştirebilir']},gayret:{n:['Tireless','Gayretli'],d:['Works faster in camp','Obada daha hızlı çalışır']},tok:{n:['Small eater','Az yer'],d:['Gets hungry slowly','Geç acıkır']},yurekli:{n:['Stout heart','Yürekli'],d:['One more heart for you beside them','Yanındayken bir kalp fazla']},sadik:{n:['Loyal','Sadık'],d:['Faith never falls below half','İnancı yarının altına inmez']}};
const perk=(f,k)=>f&&f.perks&&f.perks.includes(k);
const need=lv=>8+lv*7;
function grow(f,n){if(!f)return;f.lv=f.lv||1;f.perks=f.perks||[];if(f.lv>=10)return;f.exp=(f.exp||0)+n;while(f.lv<10&&f.exp>=need(f.lv)){f.exp-=need(f.lv);f.lv++;say(t('{a} grew: level {n}','{a} gelişti: seviye {n}').replace('{a}',Camp.nameOf(f)).replace('{n}',f.lv),2.6);SND.play('win')}}
const picks=f=>Math.floor((f.lv||1)/2)-(f.perks||[]).length;
function perkSheet(f,back){const all=Object.keys(PERKS).filter(k=>!perk(f,k));let seed=f.id*31+(f.perks||[]).length*7;const a=all[seed%all.length],b=all[(seed+1+seed%(all.length-1))%all.length];
  sheet(Camp.nameOf(f)+' · '+t('a new knack','yeni hüner'),`<div class="pick">${[a,b===a?all[(all.indexOf(a)+1)%all.length]:b].map(k=>`<button class="tarot" data-k="p" data-v="${k}">${img('h_'+f.sp)}<b>${TT(PERKS[k].n)}</b><small>${TT(PERKS[k].d)}</small></button>`).join('')}</div>`,{p:v=>{(f.perks=f.perks||[]).push(v);SND.play('card');save();back()},b:back},`<button class="btn" data-k="b">${t('Later','Sonra')}</button>`)}
const speed=f=>(1+((f.lv||1)-1)*.05)*(perk(f,'gayret')?1.2:1);

// ---------------------------------------------------------------- what the herd asks for
const WK=['cook','give','run','build','fish','rite','clean','hat','deco','dice'];
function newWish(){const free=S.fol.filter(f=>!f.wish);if(!free.length||S.fol.filter(f=>f.wish).length>=Math.min(3,1+S.fol.length/5|0))return;const f=choice(free);
  const k=choice(WK);let w={k};
  if(k==='cook')w.r=choice(['komposto','kokcorba','kavurma','guvec','ekmek','corek','tava']);
  if(k==='give'){w.r=choice(['odun','tas','kemik','bez','yemis','mantar']);w.n=w.r==='bez'?3:6+irand(5)}
  if(k==='hat'){if((S.res.kumas||0)<2&&!Herd.X().hats.length)return;w.r=RIG.lookOf(f).h}if(k==='deco'){w.r=choice(['flag','candles','totem','topiary','flowerbed','sundial','hangbells','skull']);w.have=S.bld.filter(b=>b.type===w.r).length}if(k==='dice'&&!S.spirit.includes(0))return;
  if(k==='build'){const l=['dosek','tarla','fener','bayrak','kilim','hela','mezar'].filter(b=>!DB.bld[b].t||Camp.node(DB.bld[b].t));w.r=choice(l);w.have=S.bld.filter(b=>b.type===w.r).length;if(DB.bld[w.r].max&&w.have>=DB.bld[w.r].max)return}
  f.wish=w;say(t('{a} wants something.','{a} bir şey istiyor.').replace('{a}',Camp.nameOf(f)),2.4);SND.play('page')}
function wishText(w){const r=w.k==='cook'?TT(DB.rec[w.r].n):w.k==='give'?w.n+' '+TT(DB.res[w.r]):w.k==='build'||w.k==='deco'?TT(DB.bld[w.r].n):'';
  return{hat:t('“Everyone has a face. I would like a hat.”','“Yüz herkeste var. Ben şapka istiyorum.”'),deco:t(`“It is a good camp. It lacks one thing: ${r}.”`,`“Oba güzel de bir şeyi eksik: ${r}.”`),dice:t('“Win a game of Forty at the leaning table. For me.”','“Yamuk masada bir el Kırk kazan. Benim için.”'),cook:t(`“I keep thinking about ${r}. Cook it once.”`,`“Aklımdan ${r} çıkmıyor. Bir kere pişir.”`),give:t(`“Could I have ${r}? I will not say why.”`,`“${r} versen? Niye diye sorma.”`),run:t('“Take me beyond the gate. And bring me back, if possible.”','“Beni de kapının ardına götür. Mümkünse geri de getir.”'),build:t(`“This camp needs one more: ${r}.”`,`“Bu obaya bir ${r} daha lazım.”`),fish:t('“I want to see a fish up close.”','“Yakından bir balık görmek istiyorum.”'),rite:t('“Let us have a rite. Any rite.”','“Bir tören yapalım. Hangisi olursa.”'),clean:t('“I want one evening with nothing on the ground.”','“Yerde hiçbir şey olmayan tek bir akşam istiyorum.”')}[w.k]}
const ready=f=>{const w=f.wish;if(!w)return false;return w.k==='give'?(S.res[w.r]||0)>=w.n:w.k==='fish'?(S.res.balik||0)>0:w.k==='clean'?!S.mess.length:w.k==='hat'?RIG.lookOf(f).h&&RIG.lookOf(f).h!==w.r:w.k==='build'||w.k==='deco'?S.bld.filter(b=>b.type===w.r&&b.built>=1).length>w.have:!!w.done};
function grant(f){const w=f.wish;if(!ready(f))return;if(w.k==='give')pay({[w.r]:w.n});if(w.k==='fish')pay({balik:1});f.wish=null;const x=X();x.wishes++;Camp.addFaith(f,30);grow(f,14);gain('kemik',5);if(x.wishes%4===0)find();else if(x.wishes%2)gain('soz',1);else gain('kumas',1);SND.play('heart');S.pts+=x.wishes%5===0?1:0;save()}
const mark=(k,r)=>{for(const f of S.fol)if(f.wish&&f.wish.k===k&&(!r||f.wish.r===r))f.wish.done=1};

// ---------------------------------------------------------------- keepsakes
const RELIC={kasik:{n:['The bent spoon','Eğri kaşık'],d:['One more heart on every night','Her akında bir kalp fazla']},yumak:{n:['Knotted yarn','Düğümlü yumak'],d:['Nights start with half the ink','Akın yarım mürekkeple başlar']},toz:{n:['Horn dust','Boynuz tozu'],d:['Hit harder','Daha sert vur']},zil:{n:['Rusty jingle','Paslı zil'],d:['Curses cost less','Lanet ucuzlar']},dugme:{n:["The gatekeeper's button",'Kapıcının düğmesi'],d:['A new room may mend you','Yeni oda iyileştirebilir']},tuy:{n:['Magpie feather','Saksağan tüyü'],d:['More bones','Daha çok kemik']},hashas:{n:['Poppy head','Haşhaş başı'],d:['Everything beyond the gate is slower','Ötedekiler yavaşlar']},kese:{n:['Flour pouch','Un kesesi'],d:['The first curse in a room is free','Odadaki ilk lanet bedava']},islik:{n:["Shepherd's whistle",'Çoban ıslığı'],d:['Your companion hits far harder','Yoldaşın çok daha sert vurur']},goz:{n:['Wax eye','Balmumu göz'],d:['Dodge comes back sooner','Sıyrılma erken dolar']},yuzuk:{n:['Thorn ring','Diken yüzük'],d:['Whoever touches you is hurt','Sana değen yaralanır']},cep:{n:['Inside-out pocket','Ters cep'],d:['Falling costs you nothing','Devrilince bir şey kaybetmezsin']}};
const worn=k=>X().worn.includes(k);
const slots=()=>2+(S.spirit.length>=2?1:0);
function find(){const x=X(),left=Object.keys(RELIC).filter(k=>!x.relics.includes(k));if(!left.length){gain('kemik',12);return null}const k=choice(left);x.relics.push(k);if(x.worn.length<slots())x.worn.push(k);say(t('A keepsake: ','Yadigâr: ')+TT(RELIC[k].n),3);SND.play('card');return k}
function relicSheet(back){const x=X();sheet(t('Keepsakes','Yadigârlar')+` · ${x.worn.length}/${slots()}`,x.relics.length?x.relics.map(k=>`<div class="it">${img('@r_'+k)}<div><b>${TT(RELIC[k].n)}</b><small>${TT(RELIC[k].d)}</small></div><button class="btn ${x.worn.includes(k)?'on':'go'}" data-k="w" data-v="${k}">${x.worn.includes(k)?t('Worn','Üstünde'):t('Wear','Tak')}</button></div>`).join(''):`<p>${t('None yet. The strong ones beyond the gate carry them.','Henüz yok. Kapının ardındaki güçlüler taşır.')}</p>`,
  {w:v=>{const i=x.worn.indexOf(v);if(i>=0)x.worn.splice(i,1);else{if(x.worn.length>=slots())x.worn.shift();x.worn.push(v)}save();relicSheet(back)},b:back},`<button class="btn" data-k="b">${t('Back','Geri')}</button>`)}

// ---------------------------------------------------------------- the pond
const POND={x:7.9,z:3.7,r:1.7};Camp.SPOT.pond=POND;
const FISH=[['kefal','Silver mullet','Gümüş kefal',0,1],['sazan','Plum carp','Mürdüm sazanı',0,1],['kaya','Pebble goby','Çakıl kayası',0,1],['kagit','Paper perch','Kâğıt levreği',0,2],['gece','Night eel','Gece yılan balığı',1,2],['fener','Lantern fish','Fenerli balık',1,3],['boynuz','Horned carp','Boynuzlu sazan',0,3],['ay','Moon bream','Ay çipurası',1,4],['can','Bell pike','Çanlı turna',0,4],['koca','The Old One','Koca Dede',0,5],['cam','Glass sprat','Cam çaça',0,2,1],['dugum','Knot eel','Düğüm balığı',0,3,1],['taht','King flounder','Kral pisi',0,4,1],['yildiz','Star ray','Yıldız vatozu',1,5,1]];
let fishing=null,deep=false;
function cast(d){if(d===true||d===false)deep=d;const night=S.tod>.66,pool=FISH.filter(f=>(!f[3]||night)&&(!f[5]||deep)&&!(deep&&f[4]===1)),w=pool.map(f=>[0,40,22,11,5,1.6][f[4]]);let r=Math.random()*w.reduce((a,b)=>a+b,0),i=0;while((r-=w[i])>0)i++;const f=pool[i],star=f[4];
  let pos=0,dir=1,hits=0,miss=0,zone=rand(.2,.7),last=performance.now();const size=.3-star*.033,sp=.55+star*.17;
  panel(card(t('Something bites','Bir şey vurdu'),`<p>${stars(star)}</p><div style="position:relative;height:26px;background:#000a;border-radius:13px;overflow:hidden"><i id="fz" style="position:absolute;top:0;bottom:0;background:#c3202f"></i><i id="fm" style="position:absolute;top:0;bottom:0;width:5px;background:#f3e6ca"></i></div><p id="fh" class="dim"></p>`,`<button class="btn go" data-k="h" style="min-width:160px;min-height:64px">${t('Pull!','Çek!')}</button><button class="btn" data-k="x">${t('Let go','Bırak')}</button>`),{h:()=>{},x:()=>{fishing=null;shut()}},{close:()=>{fishing=null;shut()}});
  const show=()=>{$('fz').style.left=zone*100+'%';$('fz').style.width=size*100+'%';$('fh').innerHTML=[0,1,2].map(i=>img(i<hits?'@dot':'@ring','style="width:20px;height:20px;display:inline-block"')).join('')+img('@cross','style="width:20px;height:20px;display:inline-block;margin-left:6px"').repeat(miss)};show();
  const me=fishing={};veil.querySelector('[data-k="h"]').onpointerdown=e=>{e.preventDefault();if(fishing!==me)return;if(pos>=zone-.015&&pos<=zone+size+.015){hits++;SND.play('pick');zone=rand(.05,.95-size)}else{miss++;SND.play('bad')}show();
    if(hits>=3){fishing=null;const x=X(),first=!x.fish[f[0]];x.fish[f[0]]=(x.fish[f[0]]||0)+1;x.catches++;gain('balik',star);if(star>=5||first&&star>=4)find();mark('fish');save();SND.play('win');sheet(TT([f[1],f[2]]),`<p>${img('i_balik','style="width:64px;margin:auto"')}</p><p>+${star} ${TT(DB.res.balik)}${first?' · '+t('new in the notebook','deftere yeni'):''}</p>`,{a:cast},`<button class="btn" data-k="x">${t('Enough','Yeter')}</button><button class="btn go" data-k="a">${t('Cast again','Yine at')}</button>`)}
    else if(miss>=3){fishing=null;sheet(t('It got away','Kaçtı'),'',{a:cast},`<button class="btn" data-k="x">${t('Enough','Yeter')}</button><button class="btn go" data-k="a">${t('Cast again','Yine at')}</button>`)}};
  const tick=now=>{if(fishing!==me)return;const dt=Math.min(.05,(now-last)/1000);last=now;pos+=dir*sp*dt;if(pos>1){pos=1;dir=-1}if(pos<0){pos=0;dir=1}const m=$('fm');if(!m){fishing=null;return}m.style.left=`calc(${pos*100}% - 2px)`;requestAnimationFrame(tick)};requestAnimationFrame(tick)}
function drawPond(T_){const p=POND;G.lay('disc',p.x,p.z,{sx:p.r*1.12,sz:p.r*.82,t:[.1,.17,.2],a:1,gl:1});G.lay('disc',p.x,p.z,{sx:p.r,sz:p.r*.72,t:[.2,.45,.62],a:1,gl:1});
  for(let i=0;i<3;i++){const k=(T_*.22+i/3)%1;G.lay('ring',p.x+Math.sin(i*2.4)*.6,p.z+Math.cos(i*3.1)*.3,{sx:.15+k*.6,sz:.1+k*.4,t:[.8,.8,1],a:.5*(1-k),gl:1.2})}
  for(const[dx,dz]of[[-1.7,-.5],[1.6,.6],[1.2,-1],[-1.1,1]]){G.plate(p.x+dx,0,p.z+dz,0,-.16);for(let i=0;i<3;i++)G.part('grass',mat((i-1)*.2,0,Math.sin(T_*1.3+dx+i)*.08,.9),{t:[.42,.74,.5]})}}

// ---------------------------------------------------------------- the notebook
const BEASTS=[[['Seedhead','Tohumbaş'],['Scarecrow','Korkuluk'],['Burr wheel','Dikenli top'],['Spit flower','Tüküren çiçek']],[['Hopper','Zıpzıp'],['Night moth','Gece kelebeği'],['Drowsy snail','Uykulu sümüklü'],['Reed eyes','Kamış gözü']],[['Bone hound','Kemik tazı'],['Loose millstone','Kaçak değirmen taşı'],['Sack ghost','Çuval hayaleti'],['Flour keg','Un fıçısı']],[['Ash walker','Kül yürüyen'],['Ash wolf','Kül kurdu'],['Ash cloak','Kül cübbe'],['Ember bird','Kor kuşu']]];
const kills=()=>Object.values(X().kills).reduce((a,b)=>a+b,0);
const ACH=[['ilk','First friend','İlk dost',()=>S.fol.length>=1],['on','Ten bowls to fill','On kâse dolacak',()=>S.fol.length>=10],['yirmi','A real herd','Sahiden sürü',()=>S.fol.length>=20],['oba','Ten things built','On yapı',()=>S.bld.length>=10],['yuz','A hundred fewer','Yüz eksildi',()=>kills()>=100],['besyuz','Nothing left standing','Ayakta kalan yok',()=>kills()>=500],['seckin','Big ones first','Önce irileri',()=>X().elites>=10],['dilek','You listened','Kulak verdin',()=>X().wishes>=5],['dilek2','Nobody wants anything','Kimsenin isteği kalmadı',()=>X().wishes>=25],['olta','Wet wool','Islak yün',()=>X().catches>=10],['tur','Every fish','Bütün balıklar',()=>FISH.every(f=>X().fish[f[0]])],['yad','Six keepsakes','Altı yadigâr',()=>X().relics.length>=6],['usta','A master','Bir usta',()=>S.fol.some(f=>(f.lv||1)>=10)],['bir','First quarter','İlk çeyrek',()=>S.spirit.length>=1],['dort','Whole tongue','Tam dil',()=>S.spirit.length>=4],['tas','Stone of names','Adlar taşı',()=>S.gone.length>=10],['sandik','Chest opener','Sandık açan',()=>X().chests>=5],['adak','Deal maker','Pazarlıkçı',()=>X().shrines>=5],['kis','Through the hard winter','Kara kışı geçtin',()=>X().heat>=3&&X().wins>=1],['gun','Forty days','Kırk gün',()=>S.day>=40]];
function check(){const x=X();for(const[id,en,tr,ok]of ACH)if(!x.ach[id]&&ok()){x.ach[id]=1;gain('kemik',10);say(t(en,tr)+' · +10 '+TT(DB.res.kemik),3);SND.play('win');return}}
function book(tab,back){const x=X();tab=tab||'ach';let body='';
  if(tab==='ach')body=ACH.map(([id,en,tr])=>`<div class="it" style="opacity:${x.ach[id]?1:.6}">${img(x.ach[id]?'@medal':'@lock')}<div><b>${t(en,tr)}</b></div></div>`).join('');
  if(tab==='fish')body=FISH.map(f=>`<div class="it">${img('i_balik',x.fish[f[0]]?'':'style="filter:brightness(0);opacity:.5"')}<div><b>${x.fish[f[0]]?t(f[1],f[2]):'???'}</b><small>${stars(f[4],14)}${f[3]?' · '+t('at night','gece'):''}${x.fish[f[0]]?' · ×'+x.fish[f[0]]:''}</small></div></div>`).join('');
  if(tab==='beast')body=BEASTS.map((l,k)=>`<h2>${TT(DB.land[k].n)}</h2>`+[...l,...Tale.VAR[k].map(v=>v.n)].map((n,i)=>`<div class="it">${img(x.kills[k*8+i]?'@check':'@ring')}<div><b>${x.kills[k*8+i]?TT(n):'???'}</b></div><small>×${x.kills[k*8+i]||0}</small></div>`).join('')).join('');
  if(tab==='herd')body=S.fol.slice().sort((a,b)=>(b.lv||1)-(a.lv||1)).map(f=>`<div class="it">${img('h_'+f.sp)}<div><b>${Camp.nameOf(f)} · ${t('level','seviye')} ${f.lv||1}</b><small>${TT(SK[f.sp].n)}: ${TT(SK[f.sp].d)}</small><small>${(f.perks||[]).map(k=>TT(PERKS[k].n)).join(', ')}</small></div></div>`).join('')||'<p>—</p>';
  const tabs=[['ach',t('Feats','Başarımlar')],['herd',t('Herd','Sürü')],['fish',t('Fish','Balıklar')],['beast',t('Beasts','Yaratıklar')]];
  sheet(t('Notebook','Defter'),`<div class="row">${tabs.map(([k,n])=>`<button class="btn ${tab===k?'on':''}" style="min-width:0;padding:6px 9px" data-k="t" data-v="${k}">${n}</button>`).join('')}</div>${body}`,{t:v=>book(v,back),b:back||shut},`<button class="btn" data-k="b">${t('Back','Geri')}</button>`)}

// ---------------------------------------------------------------- in the camp
function campUpdate(dt){const x=X();if(S.fol.length>=2){x.wishT-=dt;if(x.wishT<=0){x.wishT=rand(35,60);newWish()}}
  x.achT=(x.achT||0)+dt;if(x.achT>3){x.achT=0;check()}
  for(const f of S.fol)if(perk(f,'sadik')&&f.faith<50)f.faith=50}
function talkPart(f,back){const w=f.wish,n=f.lv||1;
  return{html:`<p class="dim">${t('level','seviye')} <b>${n}</b>${n<10?` · ${f.exp|0}/${need(n)}`:''} · <b>${TT(SK[f.sp].n)}</b>: ${TT(SK[f.sp].d).toLowerCase()}${(f.perks||[]).length?'<br>'+f.perks.map(k=>TT(PERKS[k].n)).join(', '):''}</p>${w?`<p style="border-left:3px solid #c3202f;padding:4px 8px;text-align:left">${wishText(w)}</p>`:''}`,
    foot:`${w&&ready(f)?`<button class="btn go" data-k="g">${w.k==='give'||w.k==='fish'?t('Give','Ver'):t('Done it','Oldu işte')}</button>`:''}${picks(f)>0?`<button class="btn go" data-k="h">${t('New knack','Yeni hüner')}</button>`:''}`,
    on:{g:()=>{grant(f);back()},h:()=>perkSheet(f,back)}}}
function findSpot(look){look(POND,POND.r*.8,'pond','i_balik',t('Fish','Balık tut'))}
const bubble=f=>f.wish?(ready(f)?'up':'ask'):picks(f)>0?'note':null;

// ---------------------------------------------------------------- beyond the gate
let C_=null;
const heat=()=>X().heat;
/** Who comes along? Gives back a follower or null. */
function pickComp(){return new Promise(res=>{const l=S.fol.slice().sort((a,b)=>(b.lv||1)-(a.lv||1));if(!l.length){res(null);return}const x=X();
  const done=f=>{x.comp=f?f.id:0;shut();res(f||null)},last=l.find(f=>f.id===x.comp);if(last)l.splice(l.indexOf(last),1),l.unshift(last);
  panel(card(t('Who comes with you?','Yanında kim gelsin?'),l.map(f=>`<div class="it">${img('h_'+f.sp)}<div><b>${Camp.nameOf(f)} · ${t('lv','sv')} ${f.lv||1}</b><small>${TT(SK[f.sp].n)}: ${TT(SK[f.sp].d)}</small></div><button class="btn ${f===last?'go':''}" data-k="c" data-v="${f.id}">${t('Come','Gel')}</button></div>`).join(''),`<button class="btn" data-k="n">${t('Go alone','Yalnız git')}</button>`),{c:v=>done(S.fol.find(f=>f.id==v)),n:()=>done(null)},{close:null})})}
function runStart(R,comp){C_=comp?{f:comp,x:0,z:2,face:1,t:0,mv:0,cd:2,act:0}:null;R.up=0;R.freeRoom=-1;
  if(worn('kasik')){R.max++;R.hp++}if(worn('yumak'))R.ink=Math.max(R.ink,50);if(perk(comp,'yurekli')){R.max++;R.hp++}
  hudDirty=true}
const power=R=>(worn('toz')?1.15:1)*(1+(R.up||0)*.22);
const costMul=R=>worn('kese')&&R.freeRoom!==R.n?0:worn('zil')?.8:1;
function cursed(R){if(worn('kese'))R.freeRoom=R.n}
function roomEnter(R,api){if(C_){C_.x=api.ME.x-1;C_.z=api.ME.z+.2}if(R.n>0&&worn('dugme')&&Math.random()<.25&&R.hp<R.max)api.heal(1)}
function roomClear(R,api){if(C_&&perk(C_.f,'sifaci')&&Math.random()<.3&&R.hp<R.max)api.heal(1)}
function makeElite(e,R){const n=R.n,p=(n<1&&R.k===0?0:.11)+heat()*.07+(R.k*.02);const hm=1+heat()*.35;e.hp*=hm;e.max=e.hp;
  if(Math.random()>p)return;const m=choice(['hizli','iri','dikenli','bolunen','yanici']);e.elite=m;e.hp*=m==='iri'?3:1.8;e.max=e.hp;e.big=m==='iri'?1.45:1.2;e.r*=e.big;e.tint={hizli:[1,1.5,1.1],iri:[1.35,1.05,.8],dikenli:[1.5,.7,.9],bolunen:[1.05,.85,1.6],yanici:[1.7,.9,.45]}[m]}
function onKill(e,R,api){const x=X();if(e.boss){grow(C_&&C_.f,18);if(e.boss==='s')find();else if(Math.random()<.45+heat()*.15)find();return}
  const id=R.k*8+e.i;x.kills[id]=(x.kills[id]||0)+1;grow(C_&&C_.f,2);
  if(worn('tuy')&&Math.random()<.4||C_&&perk(C_.f,'ugur')&&Math.random()<.35)api.drop(e.x,e.z,'kemik',1);
  if(e.elite){x.elites++;grow(C_&&C_.f,5);for(let i=0;i<3;i++)api.drop(e.x,e.z,'kemik',1);api.drop(e.x,e.z,DB.land[R.k].m,2);if(Math.random()<.09)find();
    if(e.elite==='bolunen'&&!e.child)for(let i=0;i<2;i++){const c=api.addEnemy(e.i,e.x+(i?.6:-.6),e.z);c.child=1;c.hp*=.5;c.max=c.hp;c.elite=null;c.big=.8;c.tint=[1.05,.85,1.6];c.r*=.8;c.tm=.3}
    if(e.elite==='yanici')api.zone({x:e.x,z:e.z,r:1.4,d:.7,dmg:1,boom:1})}}
const slow=()=>worn('hashas')?.87:1+heat()*.08;
const dodgeMul=()=>(worn('goz')?.7:1)*(1-Doc.boon('tez')*.08);
function hurtBy(src,api){if(worn('yuzuk')&&src&&src.hp!==undefined)api.hurtFoe(src,14,0,0)}
const keepAll=()=>worn('cep');
function compUpdate(dt,R,api){if(!C_)return;const c=C_,me=api.ME,s=SK[c.f.sp],tx=me.x-me.face*1.15,tz=me.z+.45,dx=tx-c.x,dz=tz-c.z,d=Math.hypot(dx,dz);c.t+=dt;
  if(d>.15){const v=Math.min(d*4,6);c.x+=dx/d*v*dt;c.z+=dz/d*v*dt;if(Math.abs(dx)>.2)c.face=dx<0?-1:1;c.mv=1}else c.mv=0;
  c.cd-=dt;c.act=Math.max(0,c.act-dt);if(c.cd>0||me.dead)return;const lv=c.f.lv||1,sp=c.f.sp;
  const dmg=(s.dmg||0)*(1+(lv-1)*.11)*(perk(c.f,'guc')?1.33:1)*(worn('islik')?1.5:1)*(1+Doc.boon('yol')*.15),n=api.nearest(s.range+Math.hypot(c.x-me.x,c.z-me.z));
  const reset=()=>{c.cd=s.cd*(api.has('cingirak')?.6:1)*(perk(c.f,'cevik')?.75:1)*(1-(lv-1)*.025);c.act=.5};
  if(sp==='sheep'){if(R.hp<R.max){api.heal(1);reset()}return}
  if(sp==='deer'||sp==='turtle'){if(!R.wool&&api.foes().length){R.wool=1;SND.play('pop');reset();hudDirty=true}return}
  if(!n)return;const ex=n.x-c.x,ez=n.z-c.z,ed=Math.hypot(ex,ez),a=Math.atan2(ez,ex);
  if(sp==='goat'){c.x=n.x-Math.cos(a)*n.r;c.z=n.z-Math.sin(a)*n.r;api.hurtFoe(n,dmg,Math.cos(a)*7,Math.sin(a)*7);api.ring(n.x,n.z,1);SND.play('heavy')}
  else if(sp==='hare'||sp==='cat'||sp==='fox'){if(ed>s.range+n.r)return;c.x=n.x-Math.cos(a)*(n.r+.3);c.z=n.z-Math.sin(a)*(n.r+.3);const crit=sp==='cat'&&Math.random()<.25;api.hurtFoe(n,dmg*(crit?3:1),Math.cos(a)*2,Math.sin(a)*2,1);if(sp==='fox'&&Math.random()<.22)api.drop(n.x,n.z,'kemik',1);SND.play('swing')}
  else if(sp==='hog'||sp==='bear'){if(ed>s.range+n.r)return;api.ring(c.x,c.z,s.range);for(const e of api.foes().slice())if(Math.hypot(e.x-c.x,e.z-c.z)<s.range+e.r){api.hurtFoe(e,dmg,0,0);if(sp==='bear'&&!e.boss)e.frz=.9}SND.play(sp==='bear'?'boom':'snip')}
  else if(sp==='owl')api.shot(c.x,c.z,a,9,'bInk',{me:1,dmg,home:3})
  else if(sp==='crow'){for(const q of[-.5,.5])api.shot(c.x,c.z,a+q,7,'bCrow',{me:1,dmg,home:7})}
  else if(sp==='badger')api.zone({x:n.x,z:n.z,r:1.1,d:.3,me:1,dmg,burn:1.5})
  else if(sp==='wolf'){const w=api.foes().slice().sort((p,q)=>p.hp-q.hp)[0]||n,b=Math.atan2(w.z-c.z,w.x-c.x);c.x=w.x-Math.cos(b)*(w.r+.3);c.z=w.z-Math.sin(b)*(w.r+.3);api.hurtFoe(w,dmg,Math.cos(b)*3,Math.sin(b)*3,1);SND.play('swing')}
  else if(sp==='frog'){if(!n.boss){n.x=c.x+Math.cos(a)*1.1;n.z=c.z+Math.sin(a)*1.1;n.frz=1.2}api.hurtFoe(n,dmg,0,0,1);SND.play('pop')}
  else if(sp==='squirrel'){for(const q of[-.22,0,.22])api.shot(c.x,c.z,a+q,9,'bSeed',{me:1,dmg})}
  else if(sp==='boar'){for(const e of api.foes().slice()){const u=(e.x-c.x)*Math.cos(a)+(e.z-c.z)*Math.sin(a),v=Math.abs(-(e.x-c.x)*Math.sin(a)+(e.z-c.z)*Math.cos(a));if(u>-.5&&u<ed+1.5&&v<.9+e.r)api.hurtFoe(e,dmg,Math.cos(a)*8,Math.sin(a)*8,1)}c.x=n.x;c.z=n.z;api.ring(c.x,c.z,1.2);SND.play('heavy')}
  else if(sp==='duck'){if(ed>s.range+n.r)return;api.ring(c.x,c.z,s.range);for(const e of api.foes().slice())if(Math.hypot(e.x-c.x,e.z-c.z)<s.range+e.r){api.hurtFoe(e,dmg,0,0);e.frz=e.boss?.25:1.1}SND.play('say',5)}
  else if(sp==='mole'){n.frz=n.boss?.5:2;api.hurtFoe(n,dmg,0,0);api.ring(n.x,n.z,.9)}
  reset()}
function compDraw(R){if(!C_)return;const c=C_;G.lay('blob',c.x,c.z,{sx:.7,sz:.35,t:[.05,0,.08],a:.45,gl:1});RIG.fol(c.f,{x:c.x,z:c.z,t:c.t,mv:c.mv,pose:c.act>0?'cheer':'',yaw:c.face<0?.3:-.3,s:.92})}
function runEnd(R,won){if(!C_)return;const f=S.fol.find(o=>o.id===C_.f.id);if(f){grow(f,won?12:4);if(won&&f.wish&&f.wish.k==='run')f.wish.done=1;Camp.addFaith(f,won?8:-6)}if(won)X().wins++;C_=null}

// ---------------------------------------------------------------- rooms of another kind
const ROOMS=['shrine','forge','chest','bells'];
function setup(room,R,api){if(room.type==='shrine'||room.type==='forge'||room.type==='bells'){room.alt={x:0,z:-1.4};api.clear()}
  if(room.type==='chest'){room.alt={x:0,z:-1.6};room.waves=[];for(let w=0;w<3;w++){const l=[];for(let i=0;i<3+(w===2)+(R.k>1);i++)l.push(irand(4));room.waves.push(l)}api.wave()}}
function draw(room,T_){const a=room.alt;if(!a||room.used)return;const near=room.cleared;
  G.plate(a.x,0,a.z,0,-.16);if(room.type==='shrine'){G.part('pillar',mat(0,0,0,.55));for(let i=0;i<3;i++)G.part('flame',mat(-.3+i*.3,1.15,0,.55,.55+Math.sin(T_*11+i*2)*.14),{gl:1.4,ns:1})}
  else if(room.type==='forge'){G.part('urn',mat(0,0,0,1.5));G.part('w_tokmak',mat(.55,.9,-.7+Math.abs(Math.sin(T_*3))*.5,.8));G.part('flame',mat(0,.75,0,.6),{gl:1.4,ns:1})}
  else if(room.type==='bells'){for(let i=0;i<4;i++)G.part('pBell',mat(-.75+i*.5,1+(i%2)*.15,Math.sin(T_*3+i)*.18,1.5),{gl:1.2})}
  else G.part('sack',mat(0,0,near?Math.sin(T_*6)*.04:0,1.1));
  if(near)G.lay('ring',a.x,a.z+.1,{sx:1.1,sz:.7,r:T_,t:[1,.85,.5],a:.7,gl:1.2})}
async function visit(room,R,api){room.used=1;const ty=room.type,x=X();
  if(ty==='chest'){x.chests++;SND.play('win');for(let i=0;i<8;i++)api.drop(rand(-1,1),rand(-2,0),choice(['kemik','kemik',DB.land[R.k].m,'bez']),2);if(Math.random()<.35+heat()*.1)find();return}
  if(ty==='bells'){const ok=await Tale.puzzle();if(ok){x.bells=(x.bells||0)+1;SND.play('win');if(Math.random()<.5)find();else await api.cardPick();for(let i=0;i<5;i++)api.drop(rand(-1,1),rand(-2,0),'kemik',2)}return}
  if(ty==='forge'){const k=await ask(t('The cold anvil','Soğuk örs'),`<p>${t('Somebody left it warm after all.','Meğer biri sıcak bırakmış.')}</p>`,[{k:'up',n:t('Sharpen','Bile'),d:t('hits a fifth harder','beşte bir sert vurur'),go:1},{k:'edge',n:t('A new edge','Yeni ağız'),d:t('keen, cold, inked or hungry','keskin, soğuk, mürekkepli, aç')},{k:'swap',n:t('Another weapon','Başka silah'),d:t('from your own','kendi silahlarından')}]);
    if(k==='up')R.up++;if(k==='edge')R.edge=choice(['keskin','soguk','murekkep','ac'].filter(e=>e!==R.edge));if(k==='swap')R.weapon=choice(S.weps.filter(w=>w!==R.weapon))||R.weapon;SND.play('build');btnCache.fill('');return}
  const bones=(S.res.kemik||0)+(R.loot.kemik||0);
  const k=await ask(t('A small fire that asks','İsteyen küçük ateş'),`<p>${t('It does not burn wood. It waits to be offered something.','Odunla yanmıyor. Bir şey sunulsun diye bekliyor.')}</p>`,[{k:'heart',n:t('A heart','Bir kalp'),d:t('hit much harder tonight','bu gece çok sert vur'),off:R.max<=2},{k:'bone',n:t('20 bones','20 kemik'),d:t('a keepsake','bir yadigâr'),off:bones<20},{k:'ink',n:t('All your ink','Bütün mürekkebin'),d:t('two cards','iki kart'),off:R.ink<50},{k:'',n:t('Walk on','Geç git')}]);
  if(!k)return;x.shrines++;SND.play('curse');
  if(k==='heart'){R.max--;R.hp=Math.min(R.hp,R.max);R.up+=2}
  if(k==='bone'){const l=Math.min(20,R.loot.kemik||0);R.loot.kemik=(R.loot.kemik||0)-l;S.res.kemik-=20-l;find()}
  if(k==='ink'){R.ink=0;await api.cardPick();await api.cardPick()}
  hudDirty=true}

// ---------------------------------------------------------------- the hard winter
function winterRow(){const x=X();return S.ended?`<div class="it">${img('b_grr')}<div><b>${t('Hard winter','Kara kış')} ${x.heat}/3</b><small>${t('Tougher nights, richer spoils, more keepsakes','Sert akınlar, bol ganimet, çok yadigâr')}</small></div><button class="btn go" data-k="h">${x.heat<3?'+':'0'}</button></div>`:''}
const winter=()=>{const x=X();x.heat=(x.heat+1)%4;save()};
const lootMul=()=>1+heat()*.25+Doc.boon('heybe')*.1;
return{POND,X,grow,speed,perk,mark,grant,ready,campUpdate,talkPart,findSpot,cast,drawPond,bubble,book,relicSheet,find,worn,pickComp,runStart,power,costMul,cursed,roomEnter,roomClear,makeElite,onKill,slow,dodgeMul,hurtBy,keepAll,compUpdate,compDraw,runEnd,ROOMS,setup,draw,visit,winterRow,winter,lootMul,FISH,RELIC,SK,PERKS,newWish,get comp(){return C_}}
})();
