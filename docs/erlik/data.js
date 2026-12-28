'use strict';
// Erlik's Gate: weapons, gods and their gifts, foes, upgrades
const L=p=>p?(TR?p[1]:p[0]):'';
const HERO=['Alaz','Alaz'];
const REGN=[['The Red Forges','Kızıl Ocaklar'],['The Weeping Mire','Ağlayan Sazlık'],['The Golden Steppe','Altın Bozkır'],['The Night Court','Gece Divanı'],['Home','Ev'],['Daybreak','Tan Yeri']];

// ---------------- weapons. hit kinds: arc (sector), lane (thrust), shot, cone, ring, slam, rush
const WEAPONS={
 sabre:{n:['Crescent Sabre','Hilal Pala'],d:['Three quick cuts. The third is heavy. Special spins.','Üç hızlı kesiş, üçüncüsü ağır. Özel vuruş döner.'],cost:0,dmg:21,mesh:'sabre',icon:'sabre',style:0,
  combo:[{clip:'slashR',dur:.34,kind:'arc',r:2.1,a:2.4,m:1,step:.5},{clip:'slashL',dur:.34,kind:'arc',r:2.1,a:2.4,m:1.05,step:.5},{clip:'over',dur:.5,kind:'arc',r:2.4,a:1.5,m:1.9,step:.8,kb:4}],
  spec:{clip:'spin',dur:.62,kind:'ring',r:2.6,m:2.3,cd:2.6,at:[.3,.62]}},
 bow:{n:['Dawn Bow','Tan Yayı'],d:['Arrows from afar. Hold to draw harder. Special looses a fan.','Uzaktan ok. Basılı tutunca gerilir. Özel vuruş yelpaze atar.'],cost:1,dmg:19,mesh:'bow',icon:'bow',style:0,charge:1,
  combo:[{clip:'bow',dur:.42,kind:'shot',m:1,speed:19,life:.8}],
  spec:{clip:'bow',dur:.5,kind:'shot',m:.85,n:7,spread:1.1,speed:17,life:.55,cd:3}},
 spear:{n:['Red Tassel Spear','Al Püsküllü Kargı'],d:['Long thrusts. Special throws the spear; it comes back.','Uzun dürtüşler. Özel vuruş kargıyı fırlatır, geri döner.'],cost:1,dmg:23,mesh:'spear',icon:'spear',style:0,
  combo:[{clip:'thrust',dur:.34,kind:'lane',r:3.1,w:.55,m:1,step:.4},{clip:'thrust',dur:.34,kind:'lane',r:3.1,w:.55,m:1,step:.4},{clip:'sweep',dur:.56,kind:'arc',r:2.9,a:3,m:1.7,step:.3,kb:5}],
  spec:{clip:'thrust',dur:.4,kind:'boom',r:7,m:1.7,cd:2.2,speed:17}},
 drum:{n:['Shaman Drum','Kam Davulu'],d:['Each beat is a wave. Special shakes all around you.','Her vuruş bir dalga. Özel vuruş çevreni sarsar.'],cost:2,dmg:18,mesh:'drum',icon:'drum',style:0,
  combo:[{clip:'drum',dur:.44,kind:'cone',r:3.7,a:1.35,m:1,kb:3}],
  spec:{clip:'raise',dur:.7,kind:'ring',r:3.9,m:2.1,cd:4,kb:7,at:[.55]}},
 mace:{n:['Iron Mace','Demir Gürz'],d:['Slow and crushing. Special leaps and slams.','Yavaş ve ezici. Özel vuruş sıçrayıp yeri döver.'],cost:2,dmg:38,mesh:'mace',icon:'mace',style:0,
  combo:[{clip:'over',dur:.62,kind:'arc',r:2.5,a:1.9,m:1.15,kb:6,step:.6},{clip:'sweep',dur:.7,kind:'arc',r:2.6,a:3.6,m:1.35,kb:7,step:.3}],
  spec:{clip:'leap',dur:.78,kind:'slam',r:2.8,m:2.4,cd:3.5,leap:4,at:[.82]}},
 claws:{n:['Twin Talons','Çifte Pençe'],d:['Very fast. Special tears through a line of foes.','Çok hızlı. Özel vuruş düşmanların arasından yararak geçer.'],cost:3,dmg:13,mesh:'claws',icon:'claws',style:1,
  combo:[{clip:'punchR',dur:.22,kind:'arc',r:1.75,a:1.9,m:1,step:.6},{clip:'punchL',dur:.22,kind:'arc',r:1.75,a:1.9,m:1,step:.6}],
  spec:{clip:'dash',dur:.34,kind:'rush',r:4.6,w:.9,m:3,cd:2.4}}
};
const WKEYS=Object.keys(WEAPONS);

// ---------------- gods
const GODS={
 ulgen:{n:['Ülgen','Ülgen'],t:['Lord of the sky','Göğün hanı'],c:hex('#7ad8ff'),verb:['lightning','yıldırım']},
 umay:{n:['Umay','Umay'],t:['Keeper of cradles','Beşiklerin koruyucusu'],c:hex('#ffe08a'),verb:['shelter','koruma']},
 kayra:{n:['Kayra','Kayra'],t:['The first maker','İlk yaratan'],c:hex('#c8a0ff'),verb:['weight','ağırlık']},
 ayzit:{n:['Ayzıt','Ayzıt'],t:['Lady of beauty','Güzelliğin hanımı'],c:hex('#ff7ac0'),verb:['longing','sevda']},
 od:{n:['Od Ana','Od Ana'],t:['Mother of the hearth','Ocağın anası'],c:hex('#ff7a2a'),verb:['fire','ateş']},
 yel:{n:['Yel Ata','Yel Ata'],t:['Father of winds','Yellerin atası'],c:hex('#8affc8'),verb:['wind','yel']}
};
const GKEYS=Object.keys(GODS);
const SLOTN={atk:['Attack','Vuruş'],spec:['Special','Özel'],cast:['Soul stone','Can taşı'],dash:['Dash','Atılış'],nara:['War cry','Nara'],p:['Gift','Armağan'],leg:['Great gift','Ulu armağan'],duo:['Joined gift','Birleşik armağan']};

// ---------------- gifts. [id, god, slot, name_en, name_tr, desc_en, desc_tr, key, value]  {v} is the number shown
const BOONS=[];
const gift=(g,s,en,tr,den,dtr,k,v)=>BOONS.push({id:g+'_'+(BOONS.length),g,s,n:[en,tr],d:[den,dtr],k,v});
// Ülgen
gift('ulgen','atk','Sky Edge','Gök Ağzı','Attacks arc {v} lightning to nearby foes.','Vuruşlar yakındaki düşmanlara {v} yıldırım atlatır.','s',9);
gift('ulgen','spec','Thunder Fall','Yıldırım Düşümü','Special calls a bolt for {v} on each foe hit.','Özel vuruş, değdiği her düşmana {v} hasarlık yıldırım indirir.','s',24);
gift('ulgen','cast','Storm Stone','Fırtına Taşı','Soul stone bursts into lightning for {v}.','Can taşı {v} hasarlık yıldırımla patlar.','s',34);
gift('ulgen','dash','Sky Step','Gök Adımı','Dashing ends in a shock of {v}.','Atılışın sonunda {v} hasarlık çarpma olur.','s',20);
gift('ulgen','nara','White Heaven','Ak Gök','War cry rains bolts for {v}.','Nara {v} hasarlık yıldırım yağdırır.','s',70);
gift('ulgen','p','Forked Sky','Çatallı Gök','Lightning jumps to {v} more foes.','Yıldırım {v} düşmana daha sıçrar.','shockChain',1);
gift('ulgen','p','Heavy Thunder','Ağır Gürleme','Lightning hits {v}% harder.','Yıldırım %{v} daha sert vurur.','shockDmg',25);
gift('ulgen','p','Restless Cloud','Huzursuz Bulut','Every {v} seconds a bolt finds a foe.','Her {v} saniyede bir yıldırım bir düşman bulur.','cloud',6);
gift('ulgen','p','High Seat','Yüce Taht','{v}% more damage while your life is high.','Canın yüksekken %{v} fazla hasar.','highHp',22);
gift('ulgen','p','Clear Sight','Duru Bakış','{v}% chance of a critical blow.','%{v} kritik vuruş şansı.','crit',8);
gift('ulgen','p','Judgement','Hüküm','Critical blows hit {v}% harder.','Kritik vuruşlar %{v} daha sert.','critDmg',40);
gift('ulgen','p','Far Hand','Uzak El','Your blows reach {v}% further.','Vuruşların %{v} daha uzağa erişir.','reach',14);
gift('ulgen','p','Stone Rain','Taş Yağmuru','Carry {v} more soul stone.','{v} can taşı fazla taşırsın.','castN',1);
gift('ulgen','p','Quick Heaven','Tez Gök','Soul stones return {v}% sooner.','Can taşları %{v} erken döner.','castCd',25);
gift('ulgen','p','Seven Layers','Yedi Kat','{v}% more damage to lords of a realm.','Bölge beylerine %{v} fazla hasar.','bossDmg',16);
gift('ulgen','p','Loud Voice','Gür Ses','War cry fills {v}% faster.','Nara %{v} daha hızlı dolar.','naraGain',30);
gift('ulgen','p','Wrath Above','Gök Öfkesi','Fallen foes burst with {v} lightning.','Düşen düşmanlar {v} yıldırımla patlar.','killBlast',18);
gift('ulgen','leg','Seven Sons','Yedi Oğul','Every lightning strikes twice, {v}% as strong.','Her yıldırım bir daha, %{v} güçle çakar.','twice',70);
// Umay
gift('umay','atk','Gentle Hand','Yumuşak El','Attacks may return {v} life.','Vuruşlar {v} can geri verebilir.','s',2);
gift('umay','spec','White Wing','Ak Kanat','Special raises a shield of {v}.','Özel vuruş {v} kalkan verir.','s',9);
gift('umay','cast','Cradle Stone','Beşik Taşı','Soul stone leaves a ring that heals {v} a second.','Can taşı saniyede {v} iyileştiren halka bırakır.','s',3);
gift('umay','dash','Feather Step','Tüy Adım','Dashing shields you for {v}.','Atılmak {v} kalkan verir.','s',5);
gift('umay','nara','Mother\u2019s Call','Ana Çağrısı','War cry heals {v} life.','Nara {v} can iyileştirir.','s',28);
gift('umay','p','Strong Root','Sağlam Kök','{v} more life.','{v} fazla can.','maxHp',25);
gift('umay','p','Warm Milk','Ilık Süt','All healing is {v}% stronger.','Her iyileşme %{v} daha güçlü.','healUp',30);
gift('umay','p','Threshold','Eşik','Heal {v} on entering each hall.','Her odaya girişte {v} can.','regenRoom',5);
gift('umay','p','Blue Bead','Mavi Boncuk','Take {v}% less harm.','%{v} daha az zarar gör.','armor',9);
gift('umay','p','Unseen','Görünmez','{v}% chance to slip a blow.','%{v} ihtimalle darbeden sıyrıl.','dodge',7);
gift('umay','p','Kept Safe','Emanet','Start each hall with a shield of {v}.','Her odaya {v} kalkanla başla.','shieldRoom',14);
gift('umay','p','Last Cradle','Son Beşik','Rise once more with {v}% life.','Bir kez daha %{v} canla kalk.','revive',35);
gift('umay','p','Thorn Swaddle','Dikenli Kundak','Those who strike you take {v}.','Sana vuran {v} hasar alır.','thorns',24);
gift('umay','p','Thankful Dead','Şükreden Ölü','Fallen foes may return {v} life.','Düşen düşmanlar {v} can verebilir.','killHeal',3);
gift('umay','p','Drinking Light','Işık İçen','{v}% of your damage returns as life.','Verdiğin hasarın %{v}\u2019i can olur.','lifesteal',1.5);
gift('umay','p','Calm Heart','Sakin Yürek','{v}% more damage while your life is high.','Canın yüksekken %{v} fazla hasar.','highHp',20);
gift('umay','p','Soft Shawl','Yumuşak Şal','{v}% more damage to lords of a realm.','Bölge beylerine %{v} fazla hasar.','bossDmg',14);
gift('umay','leg','Golden Cradle','Altın Beşik','Shields last and may reach {v}.','Kalkan sönmez ve {v} olabilir.','bigShield',80);
// Kayra
gift('kayra','atk','First Weight','İlk Ağırlık','Attacks hit {v}% harder and stagger.','Vuruşlar %{v} daha sert ve sendeletir.','s',20);
gift('kayra','spec','Falling World','Düşen Dünya','Special hits {v}% harder and stuns.','Özel vuruş %{v} daha sert ve sersemletir.','s',32);
gift('kayra','cast','Seed Stone','Tohum Taşı','Soul stone swells and hits {v}% harder.','Can taşı büyür, %{v} daha sert vurur.','s',60);
gift('kayra','dash','Earth Step','Yer Adımı','Dashing sends a shockwave of {v}.','Atılmak {v} hasarlık sarsıntı yapar.','s',18);
gift('kayra','nara','Before Time','Zamandan Önce','War cry stuns all and deals {v}.','Nara herkesi sersemletir, {v} hasar verir.','s',60);
gift('kayra','p','Long Silence','Uzun Sessizlik','Stuns last {v}% longer.','Sersemlik %{v} uzun sürer.','stunLong',40);
gift('kayra','p','Old Strength','Eski Güç','Attacks hit {v}% harder.','Vuruşlar %{v} daha sert.','dmgAtk',14);
gift('kayra','p','Deep Art','Derin Sanat','Special hits {v}% harder.','Özel vuruş %{v} daha sert.','dmgSpec',18);
gift('kayra','p','Made Stone','Yoğrulmuş Taş','Soul stones hit {v}% harder.','Can taşları %{v} daha sert.','dmgCast',25);
gift('kayra','p','Mountain Skin','Dağ Derisi','Take {v}% less harm.','%{v} daha az zarar gör.','armor',10);
gift('kayra','p','End of Things','Sonun Sözü','Finish foes below {v}% life.','Canı %{v} altındaki düşmanı bitirir.','execute',10);
gift('kayra','p','Giant Breaker','Dev Kıran','{v}% more damage to champions.','Seçkin düşmanlara %{v} fazla hasar.','eliteDmg',30);
gift('kayra','p','First Strike','İlk Darbe','{v}% more damage to unhurt foes.','Yarasız düşmana %{v} fazla hasar.','firstHit',45);
gift('kayra','p','Broad Shape','Geniş Biçim','Area blows grow {v}%.','Alan vuruşları %{v} büyür.','aoe',16);
gift('kayra','p','Back Against','Sırt Duvara','{v}% more damage while badly hurt.','Canın azken %{v} fazla hasar.','lowHp',35);
gift('kayra','p','Unmoved','Yerinden Oynamaz','{v} more life.','{v} fazla can.','maxHp',30);
gift('kayra','p','Patient Weight','Sabırlı Ağırlık','War cry hits {v}% harder.','Nara %{v} daha sert.','naraDmg',30);
gift('kayra','leg','Unmaking','Yok Ediş','Stunned foes take {v}% more.','Sersem düşman %{v} fazla hasar alır.','stunDmg',60);
// Ayzıt
gift('ayzit','atk','Longing Cut','Sevdalı Kesik','Attacks mark foes; they take {v}% more.','Vuruşlar damgalar; damgalı %{v} fazla hasar alır.','s',16);
gift('ayzit','spec','Fair Face','Güzel Yüz','Special may charm for {v} seconds.','Özel vuruş {v} saniye büyüleyebilir.','s',3);
gift('ayzit','cast','Rose Stone','Gül Taşı','Soul stone charms for {v} seconds.','Can taşı {v} saniye büyüler.','s',4);
gift('ayzit','dash','Perfume Step','Kokulu Adım','Dashing leaves foes feeble for {v} seconds.','Atılmak düşmanı {v} saniye güçsüz bırakır.','s',3);
gift('ayzit','nara','All Eyes','Bütün Gözler','War cry charms all for {v} seconds.','Nara herkesi {v} saniye büyüler.','s',4);
gift('ayzit','p','Deep Mark','Derin Damga','Marked foes take {v}% more still.','Damgalı düşman %{v} daha fazla alır.','markDmg',10);
gift('ayzit','p','Lasting Look','Kalıcı Bakış','Marks and charms last {v}% longer.','Damga ve büyü %{v} uzun sürer.','markLong',50);
gift('ayzit','p','Soft Claws','Yumuşak Pençe','Feeble foes strike {v}% weaker still.','Güçsüz düşman %{v} daha az vurur.','weakAmt',12);
gift('ayzit','p','Sweet Coin','Tatlı Akçe','{v}% more coin.','%{v} fazla akçe.','coinUp',35);
gift('ayzit','p','Lucky Star','Uğur Yıldızı','Rarer gifts appear {v}% more often.','Nadir armağanlar %{v} daha sık çıkar.','luck',20);
gift('ayzit','p','Quick Grace','Çevik Zarafet','Attack {v}% faster.','%{v} daha hızlı vur.','atkSpd',10);
gift('ayzit','p','Light Foot','Hafif Ayak','Move {v}% faster.','%{v} daha hızlı yürü.','move',10);
gift('ayzit','p','Keen Charm','Keskin Cazibe','{v}% chance of a critical blow.','%{v} kritik vuruş şansı.','crit',9);
gift('ayzit','p','Heartbreak','Kalp Kırığı','Critical blows hit {v}% harder.','Kritik vuruşlar %{v} daha sert.','critDmg',45);
gift('ayzit','p','Admired','Hayran','War cry hits {v}% harder.','Nara %{v} daha sert.','naraDmg',35);
gift('ayzit','p','Parting Sigh','Veda İç Çekişi','Fallen foes feed your war cry by {v}.','Düşen düşman narayı {v} doldurur.','killNara',4);
gift('ayzit','p','Rose Water','Gül Suyu','All healing is {v}% stronger.','Her iyileşme %{v} daha güçlü.','healUp',25);
gift('ayzit','leg','Only You','Yalnız Sen','Charmed foes strike {v} times harder.','Büyülenen düşman {v} kat sert vurur.','charmPow',3);
// Od
gift('od','atk','Hearth Brand','Ocak Damgası','Attacks burn for {v} a second.','Vuruşlar saniyede {v} yakar.','s',7);
gift('od','spec','Forge Breath','Körük Soluğu','Special burns for {v} a second.','Özel vuruş saniyede {v} yakar.','s',14);
gift('od','cast','Ember Stone','Kor Taşı','Soul stone leaves fire for {v} a second.','Can taşı saniyede {v} yakan ateş bırakır.','s',16);
gift('od','dash','Cinder Step','Köz Adım','Dashing leaves a burning trail of {v}.','Atılış {v} yakan bir iz bırakır.','s',11);
gift('od','nara','Great Hearth','Ulu Ocak','War cry sets all ablaze for {v} a second.','Nara herkesi saniyede {v} yakar.','s',24);
gift('od','p','Hot Coals','Kızgın Köz','Burns are {v}% fiercer.','Yanık %{v} daha şiddetli.','burnDmg',30);
gift('od','p','Long Night Fire','Uzun Gece Ateşi','Burns last {v}% longer.','Yanık %{v} uzun sürer.','burnLong',50);
gift('od','p','Leaping Spark','Sıçrayan Kıvılcım','Dying fires jump to {v} nearby foes.','Ölenin ateşi {v} düşmana sıçrar.','burnSpread',1);
gift('od','p','Ash Feast','Kül Sofrası','Fallen foes burst for {v}.','Düşen düşmanlar {v} hasarla patlar.','killBlast',22);
gift('od','p','Red Temper','Al Huy','Attacks hit {v}% harder.','Vuruşlar %{v} daha sert.','dmgAtk',13);
gift('od','p','Smith\u2019s Arm','Demirci Kolu','Special hits {v}% harder.','Özel vuruş %{v} daha sert.','dmgSpec',17);
gift('od','p','Restless Flame','Yerinde Duramaz','Special returns {v}% sooner.','Özel vuruş %{v} erken dolar.','specCd',20);
gift('od','p','Fever','Ateşlenme','{v}% more damage while badly hurt.','Canın azken %{v} fazla hasar.','lowHp',30);
gift('od','p','Wild Fire','Azgın Ateş','Attack {v}% faster.','%{v} daha hızlı vur.','atkSpd',9);
gift('od','p','Blazing Step','Alevli Adım','Dash blows hit {v}% harder.','Atılış hasarı %{v} artar.','dmgDash',45);
gift('od','p','Kitchen Warmth','Ocak Sıcağı','Heal {v} on entering each hall.','Her odaya girişte {v} can.','regenRoom',4);
gift('od','p','Red Heat','Al Hararet','Soul stones hit {v}% harder.','Can taşları %{v} daha sert.','dmgCast',22);
gift('od','leg','Undying Ember','Sönmeyen Kor','Burns stack up to {v} times.','Yanık {v} kata kadar birikir.','burnStack',4);
// Yel Ata
gift('yel','atk','Gale Edge','Bora Ağzı','Attacks add {v} damage and shove foes back.','Vuruşlar {v} ek hasar verir ve savurur.','s',7);
gift('yel','spec','Whirlwind','Kasırga','Special adds {v} damage and hurls foes.','Özel vuruş {v} ek hasarla fırlatır.','s',18);
gift('yel','cast','Gust Stone','Rüzgâr Taşı','Soul stone pierces and shoves for {v}.','Can taşı delip geçer, {v} ek hasarla savurur.','s',20);
gift('yel','dash','Riding Wind','Yele Binmek','Dashing through foes cuts for {v}.','Atılırken içinden geçtiklerin {v} hasar alır.','s',24);
gift('yel','nara','Black Storm','Kara Yel','War cry flings all away for {v}.','Nara herkesi {v} hasarla savurur.','s',65);
gift('yel','p','Second Breath','İkinci Soluk','{v} more dash.','{v} atılış fazla.','dashN',1);
gift('yel','p','Short Rest','Kısa Mola','Dashes return {v}% sooner.','Atılışlar %{v} erken dolar.','dashCd',25);
gift('yel','p','Tail Wind','Arka Rüzgârı','Move {v}% faster.','%{v} daha hızlı yürü.','move',12);
gift('yel','p','Flurry','Tipi','Attack {v}% faster.','%{v} daha hızlı vur.','atkSpd',12);
gift('yel','p','Hard Shove','Sert İtiş','Foes are flung {v}% further.','Düşman %{v} daha uzağa savrulur.','kb',50);
gift('yel','p','Split Gust','Yarık Rüzgâr','Shots loose {v} more arrow or stone.','Atışlara {v} ok ya da taş eklenir.','projN',1);
gift('yel','p','Through All','İçinden Geçen','Shots pass through {v} more foes.','Atışlar {v} düşman daha deler.','pierce',2);
gift('yel','p','Never There','Orada Değil','{v}% chance to slip a blow.','%{v} ihtimalle darbeden sıyrıl.','dodge',8);
gift('yel','p','Wide Sweep','Geniş Süpürüş','Area blows grow {v}%.','Alan vuruşları %{v} büyür.','aoe',18);
gift('yel','p','Running Blow','Koşu Darbesi','Dash blows hit {v}% harder.','Atılış hasarı %{v} artar.','dmgDash',40);
gift('yel','p','Whistle','Islık','Special returns {v}% sooner.','Özel vuruş %{v} erken dolar.','specCd',22);
gift('yel','p','Full Sails','Dolu Yelken','War cry fills {v}% faster.','Nara %{v} daha hızlı dolar.','naraGain',25);
gift('yel','leg','Eight Winds','Sekiz Yel','Each dash looses {v} wind blades.','Her atılış {v} rüzgâr bıçağı salar.','blades',8);
// joined gifts
const DUOS=[
 ['od','ulgen','duo_fireBolt','Burning Sky','Yanan Gök','Lightning also sets foes alight.','Yıldırım düşmanı tutuşturur da.'],
 ['od','yel','duo_wildfire','Steppe Fire','Bozkır Yangını','Shoving a burning foe spreads its fire.','Yanan düşmanı savurmak ateşini yayar.'],
 ['od','umay','duo_hearth','Home Hearth','Baba Ocağı','Foes that die burning return life.','Yanarak ölen düşman can verir.'],
 ['od','kayra','duo_forge','First Forge','İlk Ocak','Stunned foes burn three times as fast.','Sersem düşman üç kat hızlı yanar.'],
 ['od','ayzit','duo_passion','Heart Ablaze','Yanık Sevda','Marked foes burn twice as hard.','Damgalı düşman iki kat yanar.'],
 ['ulgen','yel','duo_tempest','Tempest','Boran','Every dash calls a bolt.','Her atılış bir yıldırım çağırır.'],
 ['ulgen','umay','duo_guard','Watching Sky','Gözeten Gök','Whoever harms you is struck for 60.','Sana zarar verene 60 hasarlık yıldırım iner.'],
 ['ulgen','kayra','duo_anvil','Sky Anvil','Gök Örsü','Stunned foes are struck again and again.','Sersem düşmana yıldırım üst üste iner.'],
 ['ulgen','ayzit','duo_spark','Meeting Eyes','Göz Göze','Charmed foes crackle with lightning.','Büyülenen düşman yıldırım saçar.'],
 ['umay','yel','duo_nest','High Nest','Yüce Yuva','Entering a hall shields you for 30.','Her odaya 30 kalkanla girersin.'],
 ['umay','kayra','duo_wall','Mother Mountain','Ana Dağ','Take 18% less harm.','%18 daha az zarar görürsün.'],
 ['umay','ayzit','duo_motes','Kind Hearts','İyi Yürekler','Fallen foes drop healing lights.','Düşen düşmanlar şifa ışığı bırakır.'],
 ['kayra','yel','duo_slam','World Wall','Dünya Duvarı','Flinging a foe into a wall crushes it.','Duvara savrulan düşman ezilir.'],
 ['kayra','ayzit','duo_thrall','Heavy Heart','Ağır Yürek','Marked foes are slowed.','Damgalı düşman ağırlaşır.'],
 ['yel','ayzit','duo_petal','Petal Storm','Gül Fırtınası','25% more critical chance on marked foes.','Damgalılara %25 fazla kritik şansı.']];
for(const[a,b,k,en,tr,den,dtr]of DUOS)BOONS.push({id:k,g:a,g2:b,s:'duo',n:[en,tr],d:[den,dtr],k,v:1});
const BOON={};for(const b of BOONS)BOON[b.id]=b;
const RARN=[['',''],['Fine','Seçme'],['Rare','Nadir'],['Sacred','Kutlu']];
const RARM=[1,1.35,1.75,2.3];
// numbers that must not grow with rarity and level
const FLAT={shockChain:1,castN:1,dashN:1,projN:1,burnSpread:1,pierce:1,cloud:1,twice:1,revive:1,burnStack:1,blades:1,charmPow:1};

// ---------------- foes. ai: melee, slam, leap, shoot, fan, ringer, charge, swoop, lob, grab, bomb, snake
const FOES={
 kormos:{n:['Körmös','Körmös'],hp:46,spd:3.1,r:.45,dmg:8,ai:'melee',wp:'sickle',range:1.6,wind:.55,clip:'slashR'},
 thrall:{n:['Forge Brute','Ocak Azmanı'],hp:165,spd:2.0,r:.75,dmg:17,ai:'slam',wp:'hammer',range:2.3,wind:.95,clip:'over',area:2.3},
 archer:{n:['Soot Archer','İs Okçusu'],hp:38,spd:2.6,r:.42,dmg:9,ai:'shoot',wp:'fbow',range:8,wind:.8,clip:'bow'},
 albiz:{n:['Albız','Albız'],hp:52,spd:2.2,r:.45,dmg:9,ai:'fan',range:7,wind:.75,clip:'cast',float:1},
 beetle:{n:['Cinder Beetle','Kor Böceği'],hp:20,spd:4.2,r:.34,dmg:14,ai:'bomb',range:1.3,wind:.6,area:1.7},
 frog:{n:['Mire Toad','Sazlık Kurbağası'],hp:78,spd:2.2,r:.55,dmg:13,ai:'leap',range:5.5,wind:.6,clip:'leap',area:1.7},
 drowned:{n:['Drowned One','Boğulmuş'],hp:112,spd:2.1,r:.55,dmg:13,ai:'melee',wp:'shield',range:1.8,wind:.7,clip:'thrust'},
 leech:{n:['Leech Worm','Sülük Yılan'],hp:30,spd:3.4,r:.35,dmg:8,ai:'snake',range:1.1,wind:.35},
 flower:{n:['Maw Lily','Ağızlı Nilüfer'],hp:75,spd:0,r:.6,dmg:11,ai:'lob',range:9,wind:1.1,area:1.35},
 balbal:{n:['Balbal','Balbal'],hp:230,spd:1.6,r:.75,dmg:19,ai:'slam',range:2.4,wind:1.05,clip:'over',area:2.6,armor:.25},
 wolf:{n:['Gold Wolf','Altın Börü'],hp:85,spd:3.6,r:.6,dmg:15,ai:'charge',range:6,wind:.65},
 cen:{n:['Steppe Rider','Bozkır Atlısı'],hp:130,spd:3.0,r:.7,dmg:14,ai:'charge',range:7,wind:.75,arm:1},
 ox:{n:['Black Ox','Kara Öküz'],hp:250,spd:2.3,r:.9,dmg:22,ai:'charge',range:7,wind:.95},
 reaper:{n:['Night Mower','Gece Orakçısı'],hp:115,spd:2.6,r:.55,dmg:16,ai:'melee',wp:'scythe',range:2.3,wind:.75,clip:'sweep',arc:3.4},
 hawk:{n:['Storm Hawk','Boran Kuşu'],hp:48,spd:3.6,r:.45,dmg:12,ai:'swoop',range:6,wind:.6,float:1},
 guard:{n:['Gate Warden','Kapı Bekçisi'],hp:175,spd:2.3,r:.65,dmg:18,ai:'melee',wp:'halberd',range:2.6,wind:.8,clip:'thrust',arc:1.0,armor:.15},
 nailer:{n:['Nail Binder','Kazık Bağlayan'],hp:90,spd:1.9,r:.5,dmg:11,ai:'ringer',wp:'staff',range:7,wind:.9,clip:'raise'},
 hand:{n:['Root Hand','Kök Eli'],hp:100,spd:0,r:.6,dmg:15,ai:'grab',range:9,wind:1.0,area:1.4},
 mirror:{n:['Her Reflection','Aynadaki'],hp:260,spd:3.8,r:.45,dmg:14,ai:'melee',wp:'sabre',range:2.0,wind:.45,clip:'slashL',blink:1}
};
const REGFOES=[['kormos','kormos','archer','beetle','albiz','thrall'],['frog','drowned','leech','leech','flower','frog'],['wolf','reaper','hawk','balbal','cen','ox'],['guard','nailer','hand','mirror','reaper','albiz']];
const BOSSES=[
 {k:'alk',n:['Al, the Red Mother','Al Karısı'],hp:1100,r:.8},
 {k:'serp',n:['Abra and Yutpa','Abra ile Yutpa'],hp:1600,r:.7},
 {k:'yelb',n:['Yelbegen','Yelbegen'],hp:2500,r:1.3},
 {k:'gate',n:['Erlik\u2019s Gate','Erlik\u2019in Kapısı'],hp:3000,r:2.2}];

// ---------------- the mirror (night shards)
const MIRROR=[
 {k:'hp',n:['Old blood','Eski kan'],d:['+12 life','+12 can'],max:6,cost:[2,3,4,6,8,10]},
 {k:'dmg',n:['Iron will','Demir irade'],d:['+5% damage','+%5 hasar'],max:6,cost:[3,4,6,8,10,13]},
 {k:'dash',n:['Second shadow','İkinci gölge'],d:['+1 dash','+1 atılış'],max:1,cost:[14]},
 {k:'revive',n:['Ninth soul','Dokuzuncu can'],d:['Rise again with half life','Yarım canla yeniden kalk'],max:2,cost:[12,22]},
 {k:'armor',n:['Night hide','Gece postu'],d:['-4% harm','%4 az zarar'],max:4,cost:[4,6,9,12]},
 {k:'cast',n:['Deep pockets','Derin cep'],d:['+1 soul stone','+1 can taşı'],max:2,cost:[5,10]},
 {k:'coin',n:['Allowance','Harçlık'],d:['+40 coin at the start','Başlangıçta +40 akçe'],max:3,cost:[2,4,6]},
 {k:'heal',n:['Short rest','Soluklanma'],d:['Heal 15% after each realm lord','Her bölge beyinden sonra %15 iyileş'],max:3,cost:[4,7,10]},
 {k:'luck',n:['Seer\u2019s eye','Kâhin gözü'],d:['Rarer gifts more often','Nadir armağan daha sık'],max:4,cost:[3,5,8,11]},
 {k:'nara',n:['Deep breath','Derin nefes'],d:['War cry fills 12% faster','Nara %12 hızlı dolar'],max:3,cost:[3,5,8]},
 {k:'reroll',n:['Turned page','Çevrilen sayfa'],d:['+1 new choice of gifts each climb','Her tırmanışta +1 armağan yenileme'],max:3,cost:[3,6,9]}];
const DECOR=[
 {k:'banner',n:['Red banners','Al sancaklar'],cost:1},{k:'lamp',n:['Hanging lamps','Asma kandiller'],cost:1},{k:'kilim',n:['A wool kilim','Yün kilim'],cost:2},{k:'cat',n:['A night cat','Bir gece kedisi'],cost:2},
 {k:'kopuz',n:['A kopuz on the wall','Duvarda bir kopuz'],cost:2},{k:'tree',n:['A silver sapling','Gümüş bir fidan'],cost:3},{k:'bed',n:['A proper bed','Doğru düzgün bir yatak'],cost:3},{k:'sun',n:['A little brass sun','Küçük pirinç güneş'],cost:4}];
const KEEPS={
 erlik:{n:['Father\u2019s coin','Babanın akçesi'],d:['+120 coin at the start','Başlangıçta +120 akçe']},
 sekiz:{n:['Sekiz\u2019s arm band','Sekiz\u2019in pazubandı'],d:['+12% damage','+%12 hasar']},
 suna:{n:['Suna\u2019s bookmark','Suna\u2019nın ayracı'],d:['+2 new choices of gifts','+2 armağan yenileme']},
 tepe:{n:['Tepe\u2019s spoon','Tepe\u2019nin kaşığı'],d:['+35 life','+35 can']},
 magpie:{n:['Magpie feather','Saksağan tüyü'],d:['+14% speed, cheaper wares','+%14 hız, ucuz mal']},
 nine:{n:['Red thread','Kırmızı ip'],d:['Rise again once','Bir kez yeniden kalk']}};
