/* The Pass: countries, papers, the rules of each day, the travellers that are made up, and the one judge both the game and the tests ask.
   Nothing here draws. A fact is {k:kind,v:value,src:where,...}; two facts are laid side by side by compare(); judge() lays all of them side by side. */
const LANDS={
  zem:{n:'Zemhar',c:0,cities:['Sarnbaşı','Kırçova','Demirhan','Obrun','Yeltepe'],f:['Alden','Harun','Yaman','Toren','Kaan','Ruven','Bekir','Orhun','Selman','Davut','Edip','Tarhan'],w:['Nergis','Hatun','Selva','Yıldız','Esme','Orla','Feride','Mirna','Suna','Berna','Zerin','Ilgın'],s:['Vesk','Karlı','Orel','Demirol','Tashan','Kalın','Buzcu','Yelden','Sarnel','Oduncu','Kervan','Taşkır','Ayaz','Dorukan']},
  lis:{n:'Lissen',c:1,cities:['Merrow','Aldwick','Pellham'],f:['Tobin','Alwin','Corbel','Edric','Jorin','Lowen','Percel','Rufus','Hobb','Wendel'],w:['Tilda','Maren','Elspet','Jory','Odette','Winna','Clemence','Ansel','Rosal','Birdie'],s:['Marsh','Kell','Fenwick','Reed','Oxley','Harrow','Pell','Lockmere','Thrush','Wickham','Dunnet','Sallow']},
  kas:{n:'Kastry',c:2,cities:['Droma','Ustrin','Keshk'],f:['Ivo','Radko','Stanek','Velko','Borko','Danko','Mirek','Jaro','Goran','Pavle'],w:['Talia','Neva','Vesna','Ludka','Katya','Mirel','Zora','Olenka','Danika','Ruta'],s:['Sorn','Dragh','Kessel','Tolm','Rusk','Varga','Bronek','Stoyan','Hruda','Zelin','Markel','Petrak']},
  mor:{n:'Morenna',c:3,cities:['Port Vane','Illari','Salines'],f:['Lio','Enzo','Marcello','Sandro','Vito','Carlo','Nico','Tullio','Renzo','Fabian'],w:['Chiara','Bianca','Lucia','Paola','Nella','Silvia','Marisa','Gemma','Rosina','Alba'],s:['Vance','Corsi','Bellomo','Marino','Salvi','Trento','Fontana','Lupo','Ricco','Amato','Bassi','Serra']},
  tuz:{n:'Tuzgar',c:4,cities:['Ak Sorgun','Beyhan','Kumluk'],f:['Sarp','Temur','Arslan','Batur','Kaya','Tuğrul','Alp','Bora','Çınar','Oğuz'],w:['Perize','Aybike','Güler','Sevda','Tomris','Ayça','Umay','İpek','Dilara','Gonca'],s:['Tuzcu','Bozkır','Akbulut','Kumsal','Deveci','Yurtlu','Sorgun','Çöl','Kıraç','Yaylalı','Toprak','Göçer']},
  hal:{n:'Hald',c:5,cities:['Isen','Skerrvik','Norhaven'],f:['Ottar','Sven','Leif','Harald','Magnus','Torsten','Eskil','Arne','Rune','Halvar'],w:['Ingrid','Edda','Sigrun','Astrid','Freya','Hilda','Runa','Solveig','Tyra','Gerda'],s:['Halvorsen','Isberg','Strand','Nilsen','Skagen','Fjell','Tormund','Ulven','Bergson','Holm','Lunde','Storvik']},
  bru:{n:'Bruma',c:6,cities:['Grell','Oster','Fenmouth'],f:['Lorcan','Dorian','Quillan','Barnaby','Silas','Ambrose','Cedric','Rowan','Fergus','Niall'],w:['Nessa','Ada','Morwen','Ilse','Brigid','Una','Enid','Sorcha','Maeve','Isolde'],s:['Quill','Fitt','Lorn','Crale','Blackwood','Fogarty','Grey','Moss','Tarn','Hollis','Peverell','Ashby']}};
const LAND=Object.keys(LANDS),ABROAD=LAND.slice(1);
/* ---------- the calendar: the shift of day n is the n-th of December, year 61 ---------- */
const DAY0=Math.round(Date.UTC(1961,10,30)/864e5);
const dateOf=n=>DAY0+n;
const fmt=d=>{const q=new Date(d*864e5),z=x=>(x<10?'0':'')+x;return z(q.getUTCDate())+'.'+z(q.getUTCMonth()+1)+'.'+z(q.getUTCFullYear()%100)};
const PURP={transit:['Passing through','Transit geçiş'],visit:['Visit','Ziyaret'],work:['Work','Çalışma'],settle:['Settling','Yerleşme'],trade:['Trade','Ticaret'],asylum:['Refuge','Sığınma'],envoy:['Envoy','Elçilik']};
const DURS=[['2 days','2 gün'],['1 week','1 hafta'],['2 weeks','2 hafta'],['1 month','1 ay'],['3 months','3 ay'],['6 months','6 ay'],['1 year','1 yıl'],['for good','süresiz']];
const FIELDS=[['Mining','Madencilik'],['Building','İnşaat'],['Nursing','Hemşirelik'],['Farming','Çiftçilik'],['Teaching','Öğretmenlik'],['Smithing','Demircilik'],['Cooking','Aşçılık'],['Railways','Demiryolu'],['Weaving','Dokuma'],['Carpentry','Marangozluk']];
const GOODS={wool:['Wool','Yün'],honey:['Honey','Bal'],salt:['Salt','Tuz'],apples:['Apples','Elma'],tin:['Tin','Kalay'],candles:['Candles','Mum'],books:['Books','Kitap'],cheese:['Cheese','Peynir'],tea:['Tea','Çay'],rope:['Rope','Halat']};
const BEASTS={goat:['Goat','Keçi'],mule:['Mule','Katır'],dog:['Dog','Köpek'],hen:['Hen','Tavuk'],sheep:['Sheep','Koyun']};
const HIDDEN={radio:['a radio set','bir telsiz'],pistol:['a pistol','bir tabanca'],spirit:['bottles of spirit','kaçak içki'],coins:['a belt of coins','sikke dolu kemer'],leaflets:['banned leaflets','yasak bildiriler'],seals:['blank seals','boş mühürler'],cigs:['cartons of tobacco','kaçak tütün'],knife:['a long knife','uzun bir bıçak']};
const SHOTS=[['Lung fever','Ciğer humması'],['Marsh cough','Bataklık öksürüğü'],['Red spots','Kızıl benek'],['Mule pox','Katır çiçeği']];
const MARKS={glasses:['Glasses','Gözlük'],beard:['Beard','Sakal'],moustache:['Moustache','Bıyık'],scar:['Scar on cheek','Yanakta yara'],mole:['Mole on cheek','Yanakta ben'],bald:['No hair','Saçsız'],patch:['Eye patch','Göz bandı'],h_dark:['Dark hair','Koyu saç'],h_red:['Red hair','Kızıl saç'],h_fair:['Fair hair','Sarı saç'],h_grey:['Grey hair','Kır saç']};
const DOCS={passport:['Passport','Pasaport'],ticket:['Entry ticket','Giriş bileti'],permit:['Entry permit','Giriş izni'],idcard:['Identity card','Kimlik kartı'],work:['Work pass','Çalışma belgesi'],body:['Body card','Eşkâl kartı'],envoy:['Letter of envoy','Elçilik mektubu'],asylum:['Leaf of refuge','Sığınma belgesi'],vaccine:['Vaccine card','Aşı karnesi'],load:['Load sheet','Yük beyanı'],animal:['Animal card','Hayvan karnesi'],host:['Host letter','Davet mektubu'],record:['Print record','Parmak izi kaydı'],search:['Search slip','Arama fişi'],note:['Note','Not']};
/* a true seal of a paper is its own number; a forged one carries 10, 20 or 30 on top (another rim, a turned sign, a sign that is gone) */
const SEALED={permit:[1,2],work:[3],envoy:[4],asylum:[5],load:[6],animal:[7],host:[8,9]};

/* ---------- the rules ---------- */
const abroad=T=>T.land!=='zem';
const RULES=[
  {id:'zem',from:1,to:1,x:['Only citizens of Zemhar may enter.','Yalnız Zemhar vatandaşları girebilir.']},
  {id:'pass',from:1,need:'passport',on:()=>true,x:['Every traveller shows a passport.','Her yolcu pasaport gösterir.']},
  {id:'valid',from:2,x:['Papers must be true and in date.','Belgeler gerçek ve süresi geçmemiş olmalı.']},
  {id:'ticket',from:3,to:4,need:'ticket',on:T=>abroad(T),x:['Foreigners need an entry ticket for today.','Yabancılar bugünün giriş biletini taşır.']},
  {id:'idcard',from:4,need:'idcard',on:T=>!abroad(T),x:['Citizens need an identity card.','Vatandaşlar kimlik kartı gösterir.']},
  {id:'permit',from:5,need:'permit',on:T=>abroad(T)&&T.kind!=='envoy'&&T.kind!=='asylum',x:['Foreigners need an entry permit.','Yabancılar giriş izni taşır.']},
  {id:'work',from:6,need:'work',on:T=>abroad(T)&&T.kind==='work',x:['Whoever comes to work needs a work pass.','Çalışmaya gelen, çalışma belgesi taşır.']},
  {id:'contra',from:7,x:['Weapons, radios, spirit, tobacco, coins, seals and leaflets are not let in.','Silah, telsiz, içki, tütün, sikke, mühür ve bildiri sokulmaz.']},
  {id:'wanted',from:8,x:['Wanted persons are held.','Arananlar alıkonur.']},
  {id:'search',from:9,to:12,x:['Everyone from Kastry is searched.','Kastry’den gelen herkes aranır.']},
  {id:'envoy',from:10,need:'envoy',on:T=>T.kind==='envoy',x:['An envoy shows a letter that names Zemhar, and no other paper.','Elçi, Zemhar’ı anan mektup gösterir; başka belge istenmez.']},
  {id:'load',from:11,need:'load',on:T=>!!T.goods,x:['Goods need a load sheet.','Mal taşıyan yük beyanı gösterir.']},
  {id:'body',from:13,need:'body',on:T=>abroad(T)&&T.kind!=='envoy'&&T.kind!=='asylum',x:['Foreigners need a body card.','Yabancılar eşkâl kartı taşır.']},
  {id:'animal',from:15,need:'animal',on:T=>!!T.beast,x:['Animals need a card and an ear tag.','Hayvanın karnesi ve küpesi olmalı.']},
  {id:'banbru',from:16,to:19,ban:'bru',x:['Nobody from Bruma may enter: lung fever.','Bruma’dan kimse giremez: ciğer humması.']},
  {id:'asylum',from:17,need:'asylum',on:T=>T.kind==='asylum',x:['Refugees show a leaf of refuge in place of permit and body card.','Sığınan, izin ve eşkâl kartı yerine sığınma belgesi gösterir.']},
  {id:'vaccine',from:18,need:'vaccine',on:T=>abroad(T)&&T.kind!=='envoy',x:['Foreigners need the vaccine against lung fever.','Yabancılar ciğer humması aşısı olmalı.']},
  {id:'host',from:21,need:'host',on:T=>abroad(T)&&T.kind!=='envoy'&&T.kind!=='asylum'&&T.dur>=4,x:['Whoever stays 3 months or longer needs a host letter.','3 ay ve daha uzun kalan, davet mektubu gösterir.']},
  {id:'obrun',from:24,x:['Passports issued in Obrun are kept at the window.','Obrun’da verilmiş pasaportlara el konur.']},
  {id:'banmor',from:27,to:29,ban:'mor',x:['Nobody from Morenna may enter: the harbour strike.','Morenna’dan kimse giremez: liman grevi.']},
  {id:'bankas',from:30,ban:'kas',x:['Nobody from Kastry may enter, envoys excepted.','Elçiler dışında Kastry’den kimse giremez.']}];
const ruleOn=(r,d)=>d>=r.from&&d<=(r.to||999);
const rulesOf=d=>RULES.filter(r=>ruleOn(r,d));
const hasRule=(id,d)=>ruleOn(RULES.find(r=>r.id===id),d);
const banned=(c,d)=>RULES.some(r=>r.ban===c&&ruleOn(r,d));
/* what the clerk may do from which day on */
const CAN={search:7,hold:7,print:12};

/* ---------- facts ---------- */
const FACTS={
  passport:d=>[['name',d.name],['dob',d.dob],['city',d.city,{land:d.land}],['exp',d.exp],['no',d.no],['face',d.photo],['land',d.land]],
  ticket:d=>[['on',d.date]],
  permit:d=>[['name',d.name],['no',d.no],['purpose',d.purpose],['dur',d.dur],['exp',d.by],['seal',d.seal]],
  idcard:d=>[['name',d.name],['dob',d.dob],['height',d.height],['weight',d.weight],['face',d.photo]],
  work:d=>[['name',d.name],['field',d.field],['exp',d.until],['seal',d.seal]],
  body:d=>[['name',d.name],['height',d.height],['weight',d.weight],['mark',d.mark],['exp',d.exp]],
  envoy:d=>[['name',d.name],['no',d.no],['to',d.to],['seal',d.seal]],
  asylum:d=>[['name',d.name],['no',d.no],['land',d.land],['dob',d.dob],['height',d.height],['weight',d.weight],['exp',d.by],['face',d.photo],['seal',d.seal]],
  vaccine:d=>[['name',d.name],['no',d.no],...d.shots.map((s,i)=>['shot',s.n,{i}]),...d.shots.map((s,i)=>['exp',s.until,{i}])],
  load:d=>[['name',d.name],['goods',d.goods],['kg',d.kg],['seal',d.seal]],
  animal:d=>[['name',d.name],['beast',d.beast],['tag',d.tag],['exp',d.exp],['seal',d.seal]],
  host:d=>[['name',d.name],['city',d.city,{land:'zem'}],['dur',d.dur],['seal',d.seal]],
  record:d=>[['rname',d.name]],search:d=>d.items.map((n,i)=>['item',n,{i}])};
const docFacts=d=>(FACTS[d.t]?FACTS[d.t](d):[]).map(([k,v,x])=>({k,v,src:d.t,key:d.t+'.'+k+(x&&x.i!=null?x.i:''),...(x||{})}));
/* what is seen in the booth itself */
function boothFacts(T,day){const l=[{k:'today',v:dateOf(day),src:'booth',key:'booth.today'},{k:'face',v:T.face,src:'booth',key:'booth.face',live:1},{k:'height',v:T.height,src:'booth',key:'booth.height'}];
  if(day>=CAN.search)l.push({k:'weight',v:T.weight+(T.hidden?T.hidden.kg:0),src:'booth',key:'booth.weight'});
  if(T.goods&&hasRule('load',day))l.push({k:'goods',v:T.goods.what,src:'booth',key:'booth.goods'},{k:'kg',v:T.goods.kg,src:'booth',key:'booth.kg'});
  if(T.beast&&hasRule('animal',day))l.push({k:'beast',v:T.beast.what,src:'booth',key:'booth.beast'},{k:'tag',v:T.beast.tag,src:'booth',key:'booth.tag'});
  if(T.says)for(const s of T.says)l.push({k:s.k,v:s.v,src:'pad',key:'pad.'+s.k});return l}
/* what stands in the rule book and on the wanted sheet */
function bookFacts(day,wanted){const l=rulesOf(day).map(r=>({k:'rule',v:r.id,src:'book',key:'rule.'+r.id}));for(const c of LAND)l.push({k:'cities',v:LANDS[c].cities,land:c,src:'book',key:'cities.'+c});
  for(const s in SEALED)l.push({k:'seals',v:SEALED[s],of:s,src:'book',key:'seals.'+s});if(day>=8)(wanted||[]).forEach((f,i)=>l.push({k:'wanted',v:f,src:'sheet',key:'wanted.'+i}));return l}
const allFacts=(T,day,wanted)=>[...T.docs.flatMap(docFacts),...boothFacts(T,day),...bookFacts(day,wanted)];
/* the mark that is claimed is on this face */
const hasMark=(f,m)=>m.startsWith('h_')?!f.bald&&'h_'+f.hairc===m:!!f[m];
const EQ={name:(x,y)=>x===y,no:(x,y)=>x===y,dob:(x,y)=>x===y,land:(x,y)=>x===y,purpose:(x,y)=>x===y,dur:(x,y)=>x===y,height:(x,y)=>Math.abs(x-y)<3,weight:(x,y)=>Math.abs(x-y)<4,goods:(x,y)=>x===y,kg:(x,y)=>Math.abs(x-y)<3,beast:(x,y)=>x===y,tag:(x,y)=>x===y};
/** Lays two facts side by side. Gives {bad:code} for a contradiction, {same:1} when they agree, null when they have nothing to do with each other. */
function compare(a,b,T,day){if(a.key===b.key)return null;const o=(x,y)=>a.k===x&&b.k===y?[a,b]:a.k===y&&b.k===x?[b,a]:null;let p;const ok={same:1};
  if(p=o('exp','today'))return p[0].v<p[1].v?{bad:'exp:'+p[0].src}:ok;
  if(p=o('on','today'))return p[0].v!==p[1].v?{bad:'on'}:ok;
  if(p=o('city','cities'))return p[0].land!==p[1].land?null:p[1].v.includes(p[0].v)?ok:{bad:'city'};
  if(p=o('seal','seals'))return p[0].src!==p[1].of?null:p[1].v.includes(p[0].v)?ok:{bad:'seal'};
  if(p=o('mark','face'))return p[1].live?hasMark(p[1].v,p[0].v)?ok:{bad:'mark'}:null;
  if(p=o('wanted','face'))return p[0].v.id===p[1].v.id?{bad:'wanted'}:null;
  if(p=o('rname','name'))return p[0].v.includes(p[1].v)?ok:{bad:'identity'};
  if(p=o('item','rule'))return p[1].v==='contra'?{bad:'contra'}:null;
  if(p=o('to','rule'))return p[1].v==='envoy'?p[0].v.includes('zem')?ok:{bad:'access'}:null;
  if(p=o('shot','rule'))return p[1].v==='vaccine'?T.docs.some(d=>d.t==='vaccine'&&d.shots.some(s=>s.n===0))?ok:{bad:'shot'}:null;
  if(a.k==='rule'||b.k==='rule'){const[r,x]=a.k==='rule'?[a,b]:[b,a],R=RULES.find(q=>q.id===r.v);
    if(R.id==='zem')return x.k==='land'||x.live?abroad(T)?{bad:'zem'}:ok:null;
    if(R.ban)return x.k==='land'?T.land===R.ban&&T.kind!=='envoy'?{bad:'ban'}:ok:null;
    if(R.need&&(x.live||x.src==='passport'||x.src==='pad'||x.k==='goods'||x.k==='beast'))return R.on(T)?T.docs.some(d=>d.t===R.need)?ok:{bad:'miss:'+R.need}:null;return null}
  if(a.k==='face'&&b.k==='face')return a.v.id===b.v.id&&!a.v.old===!b.v.old?ok:{bad:'photo'};
  if(a.k===b.k&&EQ[a.k])return EQ[a.k](a.v,b.v)?ok:{bad:a.k};return null}
/** Every contradiction there is: code to one pair of facts that shows it. */
function judge(T,day,wanted){const F=allFacts(T,day,wanted),out={};for(let i=0;i<F.length;i++)for(let j=i+1;j<F.length;j++){const c=compare(F[i],F[j],T,day);if(c&&c.bad&&!out[c.bad])out[c.bad]=[F[i],F[j]]}return out}
/* these make somebody a lawbreaker, so holding is allowed */
const CRIME={seal:1,wanted:1,contra:1,identity:1};
const fromObrun=T=>T.docs.some(d=>d.t==='passport'&&d.city==='Obrun');
/** Was it right? st={searched,kept}. Gives null when right, else the reason that goes on the slip. */
function verdict(T,act,day,wanted,st={}){const codes=Object.keys(judge(T,day,wanted)).filter(c=>T.soft!==c&&c!=='identity');
  const crime=codes.some(c=>CRIME[c])||!!T.hidden||(codes.includes('photo')||codes.includes('name'))&&day>=CAN.print,must=hasRule('search',day)&&T.land==='kas'&&T.kind!=='envoy';
  if(T.hidden&&(st.searched||must))codes.push('contra');
  if(act==='hold')return crime?null:'nohold';
  if(codes.includes('wanted'))return'wanted';
  if(act==='yes'){if(codes.length)return codes[0];if(must&&!st.searched)return'search';if(hasRule('obrun',day)&&fromObrun(T)&&!st.kept)return'keep';if(st.kept&&!fromObrun(T))return'nokeep';return null}
  if(codes.length)return null;return T.soft?'soft':'nodeny'}

/* ---------- faces (only numbers; face.js draws them) ---------- */
function makeFace(R,o={}){const sex=o.sex||(R.ok(.5)?'f':'m'),age=o.age??R.int(20,72),f={id:o.id||'f'+R.int(1,2e9),sex,age,skin:R.int(0,4),w:R.int(0,4),jaw:R.int(0,4),eye:R.int(0,4),gap:R.int(0,2),brow:R.int(0,3),nose:R.int(0,5),mouth:R.int(0,3),ear:R.int(0,2),
    hair:R.int(0,6),hairc:age>58?'grey':R.weigh([['dark',5],['red',1.6],['fair',2.2],['grey',age>45?2:0]]),coat:R.int(0,6),coatc:R.int(0,8),eyec:R.int(0,3),cheek:R.int(0,2)};
  if(age>=16){if(sex==='m'){if(R.ok(.22))f.bald=1;if(R.ok(.3))f.beard=R.int(1,3);else if(R.ok(.25))f.moustache=R.int(1,2)}else if(R.ok(.18))f.scarf=R.int(1,5);
  if(R.ok(.2))f.glasses=R.int(1,2);if(R.ok(.12))f.scar=1;else if(R.ok(.14))f.mole=1;if(R.ok(.03)){f.patch=1;delete f.glasses}}
  // people of the queue wear what the winter asks for (the people of the story have their own look)
  if(!o.story&&!o.set&&age>=14&&R.ok(.46))f.hat=R.weigh([['cap',3],['knit',2.6],['fur',1.6],['brim',sex==='m'?1.6:.5],['beret',1.3],['kalpak',sex==='m'?1:.2],['hood',1.1]]);
  for(const k in o.set||{})if(o.set[k]===0&&['bald','beard','moustache','scarf','glasses','scar','mole','patch'].includes(k))delete f[k];else f[k]=o.set[k];return f}
/* somebody who clearly is not this one */
function otherFace(R,f){let g,n=0;do{g=makeFace(R,{sex:f.sex,age:f.age<16?f.age:clamp(f.age+R.int(-6,6),20,80)});if(f.hat)g.hat=f.hat;else delete g.hat;const cov=!!f.hat,d=(!cov&&(g.hair!==f.hair||!!g.bald!==!!f.bald))+(Math.abs(g.jaw-f.jaw)>1)+(g.nose!==f.nose)+(cov?1:2)*(g.hairc!==f.hairc)+(!!g.beard!==!!f.beard)*2+(!!g.glasses!==!!f.glasses)+(Math.abs(g.skin-f.skin)>1)+(!!g.scarf!==!!f.scarf)*2+(Math.abs(g.w-f.w)>1);if(d>=5)return g}while(++n<200);return g}
const markOf=(R,f)=>{const l=['glasses','beard','moustache','scar','mole','patch','bald'].filter(m=>f[m]&&!(m==='bald'&&f.hat));if(!f.bald&&!f.scarf&&!f.hat)l.push('h_'+f.hairc);return l.length?R.pick(l):f.bald?'bald':'h_'+f.hairc};
const wrongMark=(R,f)=>R.pick(['glasses','beard','moustache','scar','patch','bald','h_dark','h_red','h_fair','h_grey'].filter(m=>!hasMark(f,m)&&!(f.sex==='f'&&['beard','moustache','bald'].includes(m))&&!((m.startsWith('h_')||m==='bald')&&(f.bald||f.scarf||f.hat))));

/* ---------- papers that are true ---------- */
const AZ=[...'ABCDEFGHKLMNPRSTUVYZ'],NN=[...'123456789'],numOf=R=>R.pick(AZ)+R.pick(AZ)+R.int(1,9)+R.int(1,9)+'-'+R.int(1,9)+R.int(1,9)+R.int(1,9);
const nameOf=(R,land,sex)=>R.pick(sex==='f'?LANDS[land].w:LANDS[land].f)+' '+R.pick(LANDS[land].s);
const DURFOR={transit:[0,1],visit:[0,1,2,3],work:[3,4,5,6],settle:[7],trade:[0,1,2],asylum:[7],envoy:[0,1,2]};
/** Somebody with every paper this day asks for, all in order. o forces what a story needs. */
function person(R,day,o={}){const land=o.land||'zem',sex=o.sex||(o.face?o.face.sex:R.ok(.5)?'f':'m'),age=o.age??R.int(20,70),face=o.face||makeFace(R,{sex,age,set:o.look}),T={land,kind:o.kind||(land==='zem'?'citizen':'visit'),name:o.name||nameOf(R,land,sex),sex,age,face,seed:R.int(0,1e9)},now=dateOf(day);
  T.dob=now-Math.round(age*365.25)-R.int(5,350);T.height=o.height||(age<14?R.int(118,140):sex==='f'?R.int(152,178):R.int(162,194));T.weight=o.weight||(age<14?R.int(25,36):Math.round((T.height-100)*(.86+R()*.34)));T.no=numOf(R);T.dur=o.dur??R.pick(DURFOR[T.kind]||[7]);
  if(o.goods)T.goods={what:o.goods,kg:o.kg||R.int(12,60)};if(o.beast)T.beast={what:o.beast,tag:R.pick(AZ)+R.int(100,999)};
  const D=T.docs=[],need=id=>{const r=RULES.find(r=>r.id===id);return ruleOn(r,day)&&r.on(T)},far=(a,b)=>now+R.int(a,b);
  D.push({t:'passport',land,name:T.name,dob:T.dob,city:o.city||R.pick(land==='zem'&&hasRule('obrun',day)===false&&day>19?LANDS.zem.cities.filter(c=>c!=='Obrun'):LANDS[land].cities),exp:far(20,900),no:T.no,photo:copy(face)});
  if(need('idcard'))D.push({t:'idcard',name:T.name,dob:T.dob,district:D[0].city,height:T.height,weight:T.weight,photo:copy(face)});
  if(need('ticket'))D.push({t:'ticket',date:now});
  if(need('permit'))D.push({t:'permit',name:T.name,no:T.no,purpose:T.kind,dur:T.dur,by:far(1,40),seal:R.pick(SEALED.permit)});
  if(need('work'))D.push({t:'work',name:T.name,field:o.field??R.int(0,FIELDS.length-1),until:far(30,500),seal:3});
  if(need('envoy'))D.push({t:'envoy',name:T.name,no:T.no,to:R.shuffle(['zem',...R.shuffle(ABROAD.filter(c=>c!==land)).slice(0,R.int(1,2))]),seal:4});
  if(need('asylum'))D.push({t:'asylum',name:T.name,no:T.no,land,dob:T.dob,height:T.height,weight:T.weight,by:far(1,30),photo:copy(face),seal:5});
  if(need('body'))D.push({t:'body',name:T.name,height:T.height,weight:T.weight,mark:markOf(R,face),exp:far(20,400)});
  if(need('vaccine')){const s=[{n:0,until:far(10,360)}];if(R.ok(.6))s.push({n:R.int(1,3),until:far(10,360)});D.push({t:'vaccine',name:T.name,no:T.no,shots:R.shuffle(s)})}
  if(need('load'))D.push({t:'load',name:T.name,goods:T.goods.what,kg:T.goods.kg,seal:6});
  if(need('animal'))D.push({t:'animal',name:T.name,beast:T.beast.what,tag:T.beast.tag,exp:far(10,300),seal:7});
  if(need('host'))D.push({t:'host',name:T.name,city:R.pick(LANDS.zem.cities),dur:T.dur,seal:R.pick([8,9])});
  if(land!=='zem'&&day>=2){T.says=[{k:'purpose',v:T.kind}];if(day>=5&&T.kind!=='envoy'&&T.kind!=='asylum')T.says.push({k:'dur',v:T.dur})}
  return T}
const doc=(T,k)=>T.docs.find(d=>d.t===k);
const near=(R,s)=>{const i=R.pick([0,1,2,3,5,6,7]),c=s[i];return s.slice(0,i)+(/\d/.test(c)?R.other(NN,c):R.other(AZ,c))+s.slice(i+1)};
const withK=(T,k)=>T.docs.filter(d=>d[k]!=null&&d.t!=='passport');
/** What can be wrong: from which day, how often, can it be, do it; gives the codes the judge must find. */
const EXPK={passport:'exp',permit:'by',work:'until',body:'exp',asylum:'by',animal:'exp'};
const ERR={
  miss:{from:2,w:9,can:()=>1,do(T,R,day){const l=rulesOf(day).filter(r=>r.need&&r.need!=='passport'&&r.on(T)&&doc(T,r.need)),n=l.length&&R.ok(.82)?R.pick(l).need:'passport',d=doc(T,n);T.docs=T.docs.filter(x=>x!==d);if(n!=='passport'&&R.ok(.45))T.late=d;return['miss:'+n]}},
  exp:{from:2,w:8,can:()=>1,do(T,R,day){const d=R.pick(T.docs.filter(d=>EXPK[d.t]));d[EXPK[d.t]]=dateOf(day)-(R.ok(.35)?R.int(1,4):R.int(10,700));return['exp:'+d.t]}},
  city:{from:2,w:4,can:()=>1,do(T,R){const p=doc(T,'passport');p.city=R.ok(.5)?R.pick(['Aldmere','Dromska','Port Vayle','Ak Sorgu','Isenfall','Grelling','Sarnbel','Ustra','Kumla','Fenwater']):R.pick(LANDS[R.other(LAND,T.land)].cities.filter(c=>c!=='Obrun'));if(doc(T,'idcard'))doc(T,'idcard').district=p.city;return['city']}},
  photo:{from:2,w:6,can:()=>1,do(T,R){const g=otherFace(R,T.face);for(const d of T.docs)if(d.photo)d.photo=copy(g);if(doc(T,'body'))doc(T,'body').mark=markOf(R,T.face);return['photo']}},
  on:{from:3,w:9,can:T=>doc(T,'ticket'),do(T,R,day){doc(T,'ticket').date=dateOf(day)+R.pick([-2,-1,-1,1,1,2,-7]);return['on']}},
  name:{from:4,w:7,can:T=>withK(T,'name').length,do(T,R){const d=R.pick(withK(T,'name')),i=T.name.lastIndexOf(' '),a=T.name.slice(0,i),b=T.name.slice(i+1),l=LANDS[T.land];d.name=R.ok(.5)?a+' '+R.other(l.s,b):R.other(T.sex==='f'?l.w:l.f,a)+' '+b;return['name']}},
  dob:{from:4,w:5,can:T=>withK(T,'dob').length,do(T,R){R.pick(withK(T,'dob')).dob+=R.pick([-1,1])*R.pick([1,10,31,365,730]);return['dob']}},
  no:{from:5,w:8,can:T=>withK(T,'no').length,do(T,R){const d=R.pick(withK(T,'no'));d.no=near(R,d.no);return['no']}},
  purpose:{from:5,w:6,can:T=>doc(T,'permit'),do(T,R){doc(T,'permit').purpose=R.other(['transit','visit','work','settle'],T.kind);return['purpose']}},
  dur:{from:5,w:6,can:T=>doc(T,'permit'),do(T,R){const d=doc(T,'permit');d.dur=R.other([0,1,2,3,4,5,6],d.dur);return['dur']}},
  seal:{from:5,w:8,can:T=>withK(T,'seal').length,do(T,R){const d=R.pick(withK(T,'seal'));d.seal=(d.seal%10)+10*R.int(1,3);return['seal']}},
  height:{from:4,w:4,can:T=>withK(T,'height').length,do(T,R){R.pick(withK(T,'height')).height+=R.pick([-1,1])*R.int(8,18);return['height']}},
  hidden:{from:7,w:8,can:T=>withK(T,'weight').length,do(T,R){T.hidden={what:R.pick(Object.keys(HIDDEN)),kg:R.int(5,14)};return['weight']}},
  mark:{from:13,w:5,can:T=>doc(T,'body')&&wrongMark(RNG(1),T.face),do(T,R){doc(T,'body').mark=wrongMark(R,T.face);return['mark']}},
  goods:{from:11,w:14,can:T=>doc(T,'load'),do(T,R){doc(T,'load').goods=R.other(Object.keys(GOODS),T.goods.what);return['goods']}},
  kg:{from:11,w:14,can:T=>doc(T,'load'),do(T,R){const d=doc(T,'load');d.kg+=d.kg>18&&R.ok(.5)?-R.int(6,12):R.int(6,14);return['kg']}},
  tag:{from:15,w:14,can:T=>doc(T,'animal'),do(T,R){const d=doc(T,'animal');d.tag=d.tag[0]+R.other(NN,d.tag[1])+d.tag.slice(2);return['tag']}},
  beast:{from:15,w:7,can:T=>doc(T,'animal'),do(T,R){doc(T,'animal').beast=R.other(Object.keys(BEASTS),T.beast.what);return['beast']}},
  shot:{from:18,w:8,can:T=>doc(T,'vaccine'),do(T,R,day){doc(T,'vaccine').shots=R.shuffle([1,2,3]).slice(0,R.int(1,2)).map(n=>({n,until:dateOf(day)+R.int(10,300)}));return['shot']}},
  shotold:{from:18,w:6,can:T=>doc(T,'vaccine'),do(T,R,day){doc(T,'vaccine').shots.find(s=>s.n===0).until=dateOf(day)-R.int(2,300);return['exp:vaccine']}},
  access:{from:10,w:16,can:T=>doc(T,'envoy'),do(T,R){doc(T,'envoy').to=R.shuffle(ABROAD.filter(c=>c!==T.land)).slice(0,2);return['access']}},
  landx:{from:17,w:8,can:T=>doc(T,'asylum'),do(T,R){doc(T,'asylum').land=R.other(ABROAD,T.land);return['land']}},
  hostcity:{from:21,w:8,can:T=>doc(T,'host'),do(T,R){doc(T,'host').city=R.pick(LANDS[R.pick(ABROAD)].cities);return['city']}},
  hostdur:{from:21,w:6,can:T=>doc(T,'host'),do(T,R){const d=doc(T,'host');d.dur=R.other([4,5,6,7],d.dur);return['dur']}}};
/* it looks wrong and is not: another name that the print office knows, an old photograph of the same face */
const SOFT={
  alias:{can:T=>withK(T,'name').length,do(T,R){ERR.name.do(T,R);T.alias=withK(T,'name').find(d=>d.name!==T.name).name;T.soft='name';return['name']}},
  oldphoto:{can:T=>!T.face.scarf&&T.age>=16,do(T,R){const f=doc(T,'passport').photo;f.old=1;f.hair=(f.hair+3)%7;if(f.sex==='m'){if(f.beard)delete f.beard;else f.beard=2;delete f.moustache;delete f.bald}if(f.hairc==='grey')f.hairc='dark';delete f.glasses;T.soft='photo';return['photo']}}};
/** One traveller for this day. o.err forces one thing to be wrong, o.fine asks for nothing wrong. */
function makeTraveller(R,day,wanted,o={}){
  if(!o.err&&!o.fine&&day>=8&&wanted&&wanted.length&&R.ok(.055)){const i=R.int(0,wanted.length-1),f=wanted[i],T=person(R,day,{land:R.pick(LAND.filter(c=>!banned(c,day))),face:copy(f),age:f.age});T.wanted=i;T.exp=['wanted'];return T}
  const land=o.land||(day===1?(R.ok(.62)?'zem':R.pick(ABROAD)):R.ok(.32)?'zem':R.weigh(ABROAD.map(c=>[c,banned(c,day)?.55:1])));
  let kind='citizen';if(land!=='zem')kind=o.kind||R.weigh([['transit',2],['visit',3.4],['work',3],['settle',1.6],...(day>=11?[['trade',1.6]]:[]),...(day>=10?[['envoy',.8]]:[]),...(day>=17?[['asylum',1.6]]:[])]);
  const po={land,kind};if(kind==='trade'||kind==='citizen'&&day>=11&&R.ok(.16))po.goods=R.pick(Object.keys(GOODS));else if(day>=15&&kind!=='envoy'&&kind!=='asylum'&&R.ok(.13))po.beast=R.pick(Object.keys(BEASTS));
  const T=person(R,day,po);T.exp=[];const ban=banned(land,day)&&kind!=='envoy'||day===1&&land!=='zem';if(ban)T.exp.push(day===1?'zem':'ban');
  if(o.fine||ban&&!o.err)return T;
  if(!o.err&&day>=CAN.print&&R.ok(.07)){const s=R.pick(Object.values(SOFT));if(s.can(T)){T.exp=s.do(T,R,day);return T}}
  // while everyone from Kastry is searched, something can be hidden that no paper shows
  if(!o.err&&hasRule('search',day)&&land==='kas'&&kind!=='envoy'&&R.ok(.35)){T.hidden={what:R.pick(Object.keys(HIDDEN)),kg:R.int(5,14)};T.exp=['contra*'];return T}
  if(o.err||R.ok(day===1?0:Math.min(.56,.42+day*.006))){const l=Object.keys(ERR).filter(k=>ERR[k].from<=day&&ERR[k].can(T)),k=o.err?l.find(x=>x===o.err):R.weigh(l.map(k=>[k,ERR[k].w]));if(k){T.err=k;T.exp.push(...ERR[k].do(T,R,day))}}
  return T}
const wantedOf=(seed,day)=>{const R=RNG(hash('w'+seed+'.'+day)),l=[];for(let i=0;i<3;i++)l.push(makeFace(R,{id:'w'+day+'.'+i}));return l};
/* what the print office answers */
const printRecord=T=>{const R=RNG(T.seed);let n=[T.name];if(T.alias)n.push(T.alias);if(!T.soft&&T.exp&&(T.exp.includes('name')||T.exp.includes('photo'))){let q;do q=nameOf(R,T.land,T.sex);while(T.docs.some(d=>d.name===q));n=[q]}if(T.realName)n=[T.realName];return{t:'record',name:n,photo:copy(T.face)}};
