'use strict';
// those above, their gifts, weapons, mirror, furniture
const GODS={
 ulgen:{n:['Ülgen','Ülgen'],w:['Lightning','Yıldırım'],c:'#ffe45a',c3:hex('#ffe45a')},
 umay:{n:['Umay','Umay'],w:['Feather','Tüy'],c:'#ffffff',c3:hex('#f4fbff')},
 kayra:{n:['Kayra','Kayra'],w:['Fate','Yazgı'],c:'#c07aff',c3:hex('#b066ff')},
 ayzit:{n:['Ayzıt','Ayzıt'],w:['Daze','Büyü'],c:'#ff6ac0',c3:hex('#ff5ab8')},
 od:{n:['Od Ana','Od Ana'],w:['Ember','Köz'],c:'#ff7a2a',c3:hex('#ff6a1e')},
 yel:{n:['Yel Ata','Yel Ata'],w:['Gale','Bora'],c:'#5af0d8',c3:hex('#48e8d0')}};
const GK=Object.keys(GODS),SLOT=['atk','spc','cst','dsh','nar'],SLN={atk:['Attack','Vuruş'],spc:['Special','Özel'],cst:['Cast','Büyü'],dsh:['Dash','Atılma'],nar:['Cry','Nara']};
const RAR=[{n:['Common','Sıradan'],m:1,c:'#e8e0d4'},{n:['Rare','Ender'],m:1.35,c:'#5ab4ff'},{n:['Epic','Destansı'],m:1.75,c:'#c77aff'},{n:['Mythic','Efsane'],m:1,c:'#ffb52a'},{n:['Bond','Bağ'],m:1,c:'#5affa8'}];
const BOONS=[];const BI={};
const bo=(id,god,slot,en,tr,den,dtr,k,o={})=>{const b={id,god,slot,n:[en,tr],d:[den,dtr],k,...o};BOONS.push(b);BI[id]=b};
// the five hand gifts of each: slot -> [bonus %, element power]
const EL={ulgen:[[25,6,'jumps to foes nearby','yakındakilere sıçrar'],['Sky Seam','Gök Dikişi'],['Nine Forks','Dokuz Çatal'],['Bolt in Stone','Taşta Şimşek'],['Struck Step','Çarpık Adım'],['Loud Sky','Gürleyen Gök']],
 umay:[[20,9,'looses a homing feather','peşinden tüy salar'],['White Wing','Ak Kanat'],['Nest Guard','Yuva Bekçisi'],['Fledgling Moon','Yavru Ay'],['Down Step','Tüy Adım'],['Mother’s Call','Ana Çağrısı']],
 kayra:[[15,26,'then fate falls once more','ardından yazgı iner'],['Second Word','İkinci Söz'],['Long Sentence','Uzun Hüküm'],['Marked Moon','Mühürlü Ay'],['Footnote','Dipnot'],['Last Page','Son Sayfa']],
 ayzit:[[30,30,'dazes: foes hit weaker','büyüler: vuruşu zayıflar'],['Sweet Edge','Tatlı Keskin'],['Turned Heads','Dönen Başlar'],['Love Letter','Aşk Mektubu'],['Late Exit','Geç Çıkış'],['Encore','Bir Daha']],
 od:[[15,3,'leaves ember that keeps burning','köz bırakır, yanar durur'],['Hearth Edge','Ocak Ağzı'],['Oven Door','Fırın Kapağı'],['Coal Moon','Kömür Ay'],['Singed Heel','Yanık Topuk'],['House Fire','Ocak Yangını']],
 yel:[[20,12,'throws foes, walls hurt','savurur, duvar acıtır'],['North Hand','Poyraz Eli'],['Barn Door','Ahır Kapısı'],['Kite Moon','Uçurtma Ay'],['Draught','Cereyan'],['Roof Taker','Çatı Uçuran']]};
for(const g of GK)SLOT.forEach((s,i)=>{const e=EL[g],v=e[0];bo(g+'_'+s,g,s,e[i+1][0],e[i+1][1],`${SLN[s][0]} +{0}%, ${v[2]}`,`${SLN[s][1]} +%{0}, ${v[3]}`,{['d_'+s]:s==='nar'?v[0]*1.6:s==='dsh'?v[0]*2:v[0],['e_'+s]:v[1]},{el:1})});
const P=(g,a)=>a.forEach((x,i)=>bo(g+'_p'+i,g,null,...x));
P('ulgen',[
 ['Third Fork','Üçüncü Çatal','Lightning jumps to {0} more','Yıldırım {0} kişiye daha sıçrar',{chainN:1},{need:1}],
 ['Thick Cloud','Kalın Bulut','Lightning +{0}%','Yıldırım +%{0}',{chainD:40},{need:1}],
 ['Static Coat','Elektrikli Kaftan','When hurt, a bolt answers for {0}','Vurulunca şimşek {0} ile cevap verir',{rvUlgen:30}],
 ['First to Speak','İlk Söz','Unhurt foes take +{0}%','Yarasız düşmana +%{0}',{first:35}],
 ['Clear Morning','Açık Sabah','+{0}% critical','+%{0} kritik',{crit:7}],
 ['Wide Awake','Zinde','Attack {0}% faster','Vuruş %{0} hızlı',{atkS:10}],
 ['Tall Tree','Uzun Ağaç','Cast +{0}%','Büyü +%{0}',{d_cst:35}],
 ['Storm Tithe','Fırtına Payı','Cry fills {0}% faster','Nara %{0} hızlı dolar',{naraG:25}],
 ['Rain Coat','Yağmurluk','Take {0}% less from shots','Atışlardan %{0} az hasar',{shotR:18}],
 ['Sky Debt','Gök Borcu','Bosses and elites take +{0}%','Beylere ve seçkinlere +%{0}',{boss:16}],
 ['Burst Sky','Yarık Gök','The slain burst with lightning for {0}','Ölen, {0} şimşekle patlar',{kxUlgen:22}],
 ['All Weather','Her Hava','Every tenth blow calls the sky for {0}','Her onuncu vuruş göğü indirir: {0}',{tenth:110},{leg:1,need:2}],
 ['Open Ceiling','Tavansız Oda','Lightning can be critical, +{0}% critical','Yıldırım kritik vurabilir, +%{0} kritik',{chainC:1,crit:10},{leg:1,need:2}]]);
P('umay',[
 ['Warm Milk','Ilık Süt','Health +{0}','Can +{0}',{hp:25}],
 ['Swaddle','Kundak','Heal {0} after each room','Her odadan sonra {0} iyileş',{reg:3}],
 ['Thick Down','Sık Tüy','Feathers +{0}%','Tüyler +%{0}',{featherD:45},{need:1}],
 ['Full Nest','Dolu Yuva','Feathers come in pairs {0}% of the time','Tüyler %{0} çift çıkar',{featherN:45},{need:1}],
 ['Soft Landing','Yumuşak İniş','Take {0}% less damage','%{0} az hasar al',{arm:8}],
 ['Eggshell','Yumurta Kabuğu','A shell of {0} at each door','Her kapıda {0} kabuk',{ward:12}],
 ['Lullaby','Ninni','Foes near you are {0}% slower','Yakınındakiler %{0} yavaş',{auraS:16}],
 ['Crumbs','Kırıntı','{0}% chance to heal 2 per kill','Ölümde %{0} şansla 2 can',{leech:22}],
 ['Watchful','Gözü Üstünde','When hurt, {0} feathers fly','Vurulunca {0} tüy uçar',{rvUmay:3}],
 ['Broad Back','Geniş Sırt','Cry also heals {0}','Nara ayrıca {0} iyileştirir',{naraH:8}],
 ['Second Helping','İkinci Tabak','Food and springs heal +{0}%','Yemek ve pınar +%{0}',{healM:40}],
 ['Not This One','Bu Olmaz','Once per escape, get up with {0} health','Kaçışta bir kez {0} canla kalk',{revive:50},{leg:1}],
 ['Whole Flock','Bütün Sürü','Feathers return and strike twice, +{0}%','Tüyler dönüp yeniden vurur, +%{0}',{featherB:1,featherD:30},{leg:1,need:2}]]);
P('kayra',[
 ['Heavy Hand','Ağır El','Fate +{0}%','Yazgı +%{0}',{doomD:40},{need:1}],
 ['Short Notice','Kısa Süre','Fate falls {0}% sooner','Yazgı %{0} erken iner',{doomT:28},{need:1}],
 ['Shared Fate','Ortak Yazgı','Fate splashes for {0}% around','Yazgı çevreye %{0} sıçrar',{doomS:45},{need:1}],
 ['Foregone','Belli Son','Foes under 30% health take +{0}%','%30 altı cana +%{0}',{exec:35}],
 ['Patience','Sabır','First hit after 3 calm seconds: +{0}%','3 sakin saniye sonrası ilk vuruş +%{0}',{calm:120}],
 ['Even Odds','Denk Şans','{0}% chance a blow counts twice','%{0} şansla vuruş iki sayılır',{twice:9}],
 ['Known Ending','Bilinen Son','Take {0}% less from bosses','Beylerden %{0} az hasar',{bossR:15}],
 ['Written Down','Yazıya Geçti','When hurt, the one who did it is fated for {0}','Vurana {0} yazgı',{rvKayra:55}],
 ['Slow Clock','Ağır Saat','After a dash foes slow {0}%','Atılınca düşman %{0} ağırlaşır',{dashSl:30}],
 ['Fine Print','İnce Yazı','Gold +{0}%','Akçe +%{0}',{coinM:30}],
 ['Steady Line','Düz Çizgi','Special +{0}%','Özel +%{0}',{d_spc:30}],
 ['Full Stop','Nokta','Fate ends anyone under {0}% health','Yazgı %{0} altı canı bitirir',{doomX:14},{leg:1,need:2}],
 ['Again','Yine','Fate falls twice, second for {0}%','Yazgı iki kez iner, ikincisi %{0}',{doom2:60},{leg:1,need:2}]]);
P('ayzit',[
 ['Long Look','Uzun Bakış','Daze lasts {0}% longer','Büyü %{0} uzun sürer',{dazeT:45},{need:1}],
 ['Weak Knees','Dizlerin Bağı','Dazed foes take +{0}%','Büyülülere +%{0}',{dazeD:14},{need:1}],
 ['Wrong Name','Yanlış İsim','{0}% chance the dazed strike each other','Büyülüler %{0} birbirine vurur',{dazeC:16},{need:1}],
 ['Good Mirror','İyi Ayna','+{0}% critical','+%{0} kritik',{crit:8}],
 ['Sharp Tongue','Sivri Dil','Critical +{0}% damage','Kritik hasarı +%{0}',{critD:35}],
 ['Behind You','Arkandan','From behind +{0}%','Arkadan +%{0}',{back:30}],
 ['Light Shoes','Hafif Pabuç','Run {0}% faster','%{0} hızlı koş',{spd:10}],
 ['Applause','Alkış','Each kill in a room adds +{0}% there','Odada her ölüm +%{0} ekler',{combo:3}],
 ['Close Dance','Yakın Dans','Up close +{0}%','Dip dibe +%{0}',{near:16}],
 ['Keepsake','Hatıra','Moons return {0}% faster','Aylar %{0} hızlı döner',{castR:45}],
 ['Loud Perfume','Ağır Koku','When hurt, daze all near for {0} s','Vurulunca yakını {0} sn büyüle',{rvAyzit:3}],
 ['Heartbreak','Kalp Kırığı','Critical hits burst around for {0}','Kritik çevreye {0} saçılır',{critB:26},{leg:1,need:1}],
 ['Nobody Leaves','Kimse Gitmez','The dazed cannot attack {0}% of the time','Büyülüler %{0} hiç vuramaz',{dazeX:35},{leg:1,need:2}]]);
P('od',[
 ['Dry Wood','Kuru Odun','Ember +{0}%','Köz +%{0}',{burnD:45},{need:1}],
 ['Banked Fire','Küllenmiş Ateş','Ember stacks {0} higher','Köz {0} kat fazla birikir',{burnN:4},{need:1}],
 ['Smoke in Eyes','Göze Duman','The burning are {0}% slower','Yananlar %{0} yavaş',{burnS:20},{need:1}],
 ['Hot Bread','Sıcak Ekmek','Health +{0}','Can +{0}',{hp:20}],
 ['Red Handle','Kızgın Sap','Attack +{0}%','Vuruş +%{0}',{d_atk:22}],
 ['Kitchen Temper','Mutfak Siniri','Below 40% health +{0}%','%40 altı canda +%{0}',{low:35}],
 ['Chimney','Baca','The slain burn others for {0}','Ölen, çevreyi {0} yakar',{kxOd:16}],
 ['Oven Mitt','Fırın Eldiveni','Fire, spikes and pools hurt {0}% less','Tuzaklar %{0} az acıtır',{trapR:60}],
 ['Third Kettle','Üçüncü Güğüm','+{0} moon to cast','+{0} ay',{castN:1}],
 ['Quick Boil','Çabuk Kaynar','Special {0}% faster','Özel %{0} hızlı',{spcS:14}],
 ['Hot Coat','Sıcak Kaftan','When hurt, set all near on fire for {0}','Vurulunca yakını {0} yak',{rvOd:8}],
 ['Kiln','Çömlek Fırını','Ember at its height bursts for {0}','Dolan köz {0} ile patlar',{burnX:90},{leg:1,need:2}],
 ['Never Out','Hiç Sönmez','Ember does not fade, +{0}%','Köz hiç sönmez, +%{0}',{burnF:1,burnD:25},{leg:1,need:2}]]);
P('yel',[
 ['Open Window','Açık Pencere','+{0} dash','+{0} atılma',{dashN:1}],
 ['Lean Into It','Rüzgâra Yaslan','Run {0}% faster','%{0} hızlı koş',{spd:12}],
 ['Hard Wall','Sert Duvar','Wall hits +{0}%','Duvar çarpması +%{0}',{wallD:70},{need:1}],
 ['Long Arm','Uzun Kol','Reach +{0}%','Erim +%{0}',{reach:14}],
 ['Running Start','Hız Alarak','After a dash, next hit +{0}%','Atılmadan sonraki vuruş +%{0}',{after:45}],
 ['Tailwind','Arkadan Rüzgâr','Attack {0}% faster','Vuruş %{0} hızlı',{atkS:11}],
 ['Far Voice','Uzak Ses','From far +{0}%','Uzaktan +%{0}',{far:22}],
 ['Gone Already','Çoktan Gitti','{0}% chance a blow misses you','%{0} vuruş seni ıskalar',{dodge:7}],
 ['Loose Roof','Gevşek Çatı','When hurt, throw all near for {0}','Vurulunca yakını {0} ile savur',{rvYel:18}],
 ['Second Breath','İkinci Soluk','Dash returns {0}% faster','Atılma %{0} hızlı döner',{dashR:28}],
 ['Whistle','Islık','Cry fills {0}% faster','Nara %{0} hızlı dolar',{naraG:28}],
 ['Eye of It','Fırtınanın Gözü','While dashing, all near take {0}','Atılırken yakındakiler {0} hasar alır',{dashA:34},{leg:1,need:1}],
 ['No Ceiling','Tavan Yok','+{0} dash, dashes never tire your arm','+{0} atılma, atılırken vuruş sürer',{dashN:2},{leg:1,need:1}]]);
// bonds: one of each pair
const DUO=(a,b,...x)=>bo('duo_'+a+'_'+b,a,null,...x,{duo:[a,b]});
DUO('ulgen','umay','Thunderbird','Gök Kuşu','Feathers carry lightning for {0}','Tüyler {0} şimşek taşır',{xFU:10});
DUO('ulgen','kayra','Signed Above','Yukarıdan İmzalı','Lightning on the fated: +{0}%','Yazgılıya yıldırım +%{0}',{xUK:80});
DUO('ulgen','ayzit','Love at First Bolt','İlk Çarpılış','Lightning dazes, +{0}% critical','Yıldırım büyüler, +%{0} kritik',{xUA:1,crit:8});
DUO('ulgen','od','Struck Oak','Çarpılmış Meşe','Lightning leaves {0} ember','Yıldırım {0} köz bırakır',{xUO:2});
DUO('ulgen','yel','Proper Weather','Hakiki Hava','Thrown foes are struck for {0}','Savrulana {0} şimşek',{xUY:24});
DUO('umay','kayra','Second Birth','İkinci Doğum','When fate falls, heal {0}','Yazgı inince {0} iyileş',{xMK:1});
DUO('umay','ayzit','Two Aunts','İki Teyze','The dazed deal {0}% less again','Büyülüler %{0} daha zayıf',{xMA:25});
DUO('umay','od','Warm Nest','Sıcak Yuva','Feathers leave {0} ember','Tüyler {0} köz bırakır',{xMO:2});
DUO('umay','yel','Molting Season','Tüy Dökümü','Each dash looses {0} feathers','Her atılışta {0} tüy',{xMY:2});
DUO('kayra','ayzit','Arranged','Görücü Usulü','Fate on the dazed +{0}%','Büyülüye yazgı +%{0}',{xKA:70});
DUO('kayra','od','Burnt Letter','Yanmış Mektup','Fate also sets {0} ember','Yazgı {0} köz de bırakır',{xKO:5});
DUO('kayra','yel','Return Post','İadeli Taahhütlü','Wall hits seal a fate of {0}','Duvara çarpana {0} yazgı',{xKY:40});
DUO('ayzit','od','Slow Dance','Ağır Roman','Ember on the dazed +{0}%','Büyülüde köz +%{0}',{xAO:90});
DUO('ayzit','yel','Swept Off','Ayakları Yerden','Thrown foes are dazed, +{0}% to them','Savrulan büyülenir, +%{0}',{xAY:1,dazeD:10});
DUO('od','yel','Bellows','Körük','Ember bites {0}% faster','Köz %{0} hızlı yakar',{xOY:60});
const INTK={dashN:1,castN:1,chainN:1,chainC:1,featherB:1,burnF:1,xUA:1,xAY:1,rvUmay:1,xMK:1,xMY:1,burnN:1,xUO:1,xMO:1};
const bval=(b,k,r,l)=>{const v=b.k[k];if(INTK[k])return v+(l>1&&v>1?l-1:0);return Math.round(v*RAR[r].m*(1+.35*(l-1))*10)/10};
const bdesc=(b,r,l)=>{const ks=Object.keys(b.k).filter(k=>!(INTK[k]&&b.k[k]===1&&Object.keys(b.k).length>1&&k!=='dashN'));return t(b.d[0],b.d[1]).replace('{0}',`<b>${bval(b,ks[0],r,l)}</b>`)};
const T2=a=>t(a[0],a[1]);

// weapons. steps: clip, time, hit moment, damage, reach, half arc, push, step forward
const WEAP={
 sabre:{n:['Moon Sabre','Ay Kılıcı'],m:'sabre',cost:0,d:['Three cuts, a turning special','Üç kesik, dönen özel'],steps:[{c:'slashR',T:.34,h:.42,d:20,r:2.1,a:1.25,k:3,f:2.4},{c:'slashL',T:.32,h:.42,d:22,r:2.1,a:1.25,k:3,f:2.4},{c:'over',T:.46,h:.5,d:38,r:2.5,a:.9,k:7,f:3.4}],spc:{c:'spin',T:.62,h:.3,d:22,hits:3,r:2.4,ring:1,cd:.9}},
 bow:{n:['Eagle Bow','Kartal Yay'],m:'bow',cost:1,d:['Arrows from far, a fan up close','Uzaktan ok, yakında yelpaze'],steps:[{c:'bow',T:.42,h:.52,d:27,shot:'arrow',sp:19,k:2,f:-1}],spc:{c:'bow',T:.5,h:.52,d:13,shot:'arrow',sp:15,n:7,sprd:1.0,k:3,cd:.8,f:-4}},
 spear:{n:['Horsetail Tug','At Kuyruğu Tuğ'],m:'spear',cost:2,d:['Long thrusts, thrown and called back','Uzun saplama, atılıp çağrılır'],steps:[{c:'thrust',T:.33,h:.45,d:22,r:3.1,a:.36,k:3,f:2.6},{c:'thrust',T:.3,h:.45,d:22,r:3.1,a:.36,k:3,f:2.6},{c:'sweep',T:.46,h:.55,d:34,r:2.9,a:1.7,k:6,f:1.5}],spc:{c:'cast',T:.4,h:.45,d:36,shot:'spear',sp:17,pierce:1,back:1,cd:1.0}},
 drum:{n:['Shaman Drum','Kam Davulu'],m:'drum',cost:3,d:['Beats push in rings, the drum itself flies','Halka halka vurur, davul da uçar'],steps:[{c:'drum',T:.36,h:.48,d:19,r:2.2,ring:1,k:5,f:1.2},{c:'drum',T:.36,h:.48,d:21,r:2.4,ring:1,k:5,f:1.2},{c:'nova',T:.5,h:.52,d:36,r:3.1,ring:1,k:9,f:0}],spc:{c:'cast',T:.42,h:.45,d:26,shot:'drum',sp:14,ric:4,cd:1.0}},
 mace:{n:['Star Mace','Yıldız Gürz'],m:'mace',cost:4,d:['Slow. Not a complaint','Ağır. Şikâyet değil'],steps:[{c:'sweep',T:.58,h:.55,d:46,r:2.6,a:1.6,k:8,f:3},{c:'over',T:.62,h:.54,d:70,r:2.4,a:1.0,k:10,f:3.4,slam:1}],spc:{c:'leap',T:.72,h:.8,d:64,r:3.0,ring:1,leap:5,k:9,slam:1,cd:1.3}},
 claws:{n:['Bear Paws','Ayı Pençesi'],m:'claws',cost:5,d:['Five fast ones, then a pounce','Beş seri vuruş, sonra atlayış'],steps:[{c:'punchR',T:.19,h:.45,d:12,r:1.8,a:.9,k:1.5,f:2.6},{c:'punchL',T:.19,h:.45,d:12,r:1.8,a:.9,k:1.5,f:2.6},{c:'punchR',T:.18,h:.45,d:13,r:1.8,a:.9,k:1.5,f:2.6},{c:'punchL',T:.18,h:.45,d:13,r:1.8,a:.9,k:1.5,f:2.6},{c:'slashR',T:.36,h:.48,d:30,r:2.2,a:1.3,k:7,f:3.4}],spc:{c:'leap',T:.46,h:.78,d:40,r:2.2,ring:1,leap:4.2,k:6,cd:.75}}};
const WK=Object.keys(WEAP);
// smith's nails: changes of a weapon within one escape
const NAILS=[
 ['sabre','sweepw',['Wider Moon','Geniş Ay'],['Cuts reach all round','Kesikler dört yanı alır'],{full:1}],['sabre','wave',['Edge Wind','Ağız Rüzgârı'],['The third cut flies on','Üçüncü kesik uçup gider'],{wave:1}],['sabre','more',['Long Turn','Uzun Dönüş'],['Special turns twice as long','Özel iki kat döner'],{spin2:1}],['sabre','heavy',['Folded Steel','Katlı Çelik'],['Attack +45%','Vuruş +%45'],{d_atk:45}],
 ['bow','twin',['Twin String','Çift Kiriş'],['Two arrows at once','Bir kirişte iki ok'],{multi:1}],['bow','pierce',['Thin Point','İnce Uç'],['Arrows pass through','Oklar delip geçer'],{pierce:1}],['bow','quick',['Dry Fingers','Kuru Parmak'],['Attack 30% faster','Vuruş %30 hızlı'],{atkS:30}],['bow','fan',['Peacock','Tavus'],['Special: 5 more arrows','Özel: 5 ok daha'],{fan:5}],
 ['spear','long',['Second Shaft','İkinci Sap'],['Reach +35%','Erim +%35'],{reach:35}],['spear','triple',['Woodpecker','Ağaçkakan'],['Thrusts strike twice','Saplama iki kez vurur'],{dbl:1}],['spear','boom',['Hard Landing','Sert İniş'],['Thrown tug bursts on return','Dönen tuğ patlar'],{spcBoom:45}],['spear','heavy',['Lead Tail','Kurşun Kuyruk'],['Special +70%','Özel +%70'],{d_spc:70}],
 ['drum','far',['Big Skin','Büyük Deri'],['Rings reach 40% farther','Halkalar %40 uzağa'],{reach:40}],['drum','ric',['Lost Drum','Kayıp Davul'],['Drum bounces 5 more times','Davul 5 kez daha seker'],{ric:5}],['drum','echo',['Echo','Yankı'],['Every beat sounds again','Her vuruş yankılanır'],{echo:1}],['drum','guard',['Held High','Yukarıda Tut'],['Beats turn shots away','Vuruş atışları siler'],{parry:1}],
 ['mace','quake',['Aftershock','Artçı'],['Slams send a second wave','Çakış ikinci dalga salar'],{quake:1}],['mace','quick',['Hollow Core','Oyuk Göbek'],['Attack 28% faster','Vuruş %28 hızlı'],{atkS:28}],['mace','stun',['Bell Ringer','Çancı'],['Slams stun longer','Çakış uzun sersemletir'],{stun:1}],['mace','leap',['Bigger Hole','Koca Çukur'],['Special +60%, wider','Özel +%60, geniş'],{d_spc:60,spcR:35}],
 ['claws','bleed',['Hooked Tips','Çengel Uç'],['Every fifth hit +150%','Beşinci vuruş +%150'],{fifth:150}],['claws','leech',['Warm Paws','Sıcak Pati'],['Heal 1 every 12 hits','12 vuruşta 1 can'],{pawH:1}],['claws','pounce',['Two Springs','Çifte Atlayış'],['Special at once again','Özel hemen yeniden'],{spcS:80}],['claws','roar',['Grown Bear','Yetişkin Ayı'],['Attack +35%, more push','Vuruş +%35, daha çok iter'],{d_atk:35,push:60}],
 ['*','moon',['Moon Socket','Ay Yuvası'],['+1 moon, cast +20%','+1 ay, büyü +%20'],{castN:1,d_cst:20}],['*','dash',['Spare Heel','Yedek Topuk'],['Dash strikes for 25','Atılma 25 vurur'],{dashA:25}],['*','temper',['Good Temper','İyi Su'],['+10% critical','+%10 kritik'],{crit:10}],['*','plate',['Nail Plate','Çivi Zırh'],['Take 10% less damage','%10 az hasar al'],{arm:10}]
].map(a=>({id:'n_'+a[0]+'_'+a[1],w:a[0],n:a[2],d:a[3],k:a[4]}));const NI={};NAILS.forEach(n=>NI[n.id]=n);
// the mirror: bought with night
const MIRROR=[
 ['hp',['Deeper Bowl','Derin Kâse'],['Health','Can'],8,5,[10,15,25,35,45,60,80,100]],
 ['back',['Old Grudge','Eski Hınç'],['From behind, %','Arkadan, %'],5,8,[15,25,40,60,90]],
 ['revm',['Stubborn','İnatçı'],['Get up again','Yeniden kalk'],3,1,[30,90,220]],
 ['dash',['Second Heel','İkinci Topuk'],['Dash','Atılma'],1,1,[60]],
 ['reg',['Doorstep Bread','Eşik Ekmeği'],['Heal per room','Oda başı can'],4,1,[20,40,80,140]],
 ['cst',['Extra Moon','Fazla Ay'],['Moon','Ay'],2,1,[50,160]],
 ['luck',['Known Upstairs','Yukarıda Tanınan'],['Rare gifts, %','Ender lütuf, %'],6,5,[20,30,45,65,95,140]],
 ['dmg',['Sekiz’s Lessons','Sekiz’in Dersleri'],['Damage, %','Hasar, %'],8,4,[15,25,35,50,70,95,125,160]],
 ['gold',['Full Pocket','Dolu Cep'],['Start with gold','Başta akçe'],4,30,[10,20,40,70]],
 ['roll',['Look Again','Bir Daha Bak'],['Redraw gifts','Lütfu yenile'],3,1,[40,110,240]],
 ['nar',['Big Voice','Gür Ses'],['Cry fills, %','Nara dolumu, %'],5,8,[15,25,40,60,90]],
 ['fnd',['Night Eyes','Gece Gözü'],['More night, %','Fazla gece, %'],5,8,[25,40,60,90,130]]].map(a=>({id:a[0],n:a[1],d:a[2],max:a[3],per:a[4],cost:a[5]}));
// room furnishing: bought with beads
const DECOR=[
 ['rug2',['Longer Rug','Uzun Halı'],4],['rug3',['Hearth Felt','Ocak Keçesi'],5],['lamp',['Paper Moons','Kâğıt Aylar'],6],['chand',['Horn Chandelier','Boynuz Avize'],12],['tree',['Potted Poplar','Saksıda Kavak'],8],['reeds',['Vase of Reeds','Kamış Vazosu'],3],['shelf',['Sister’s Trophies','Ablanın Ganimetleri'],9],['balbal',['Borrowed Balbal','Emanet Balbal'],10],['loom',['Loom','Dokuma Tezgâhı'],9],['tub',['Goldfish Trough','Balık Yalağı'],7],['drumw',['Drum Wall','Davul Duvarı'],8],['bed',['Proper Bed','Doğru Dürüst Yatak'],10],['cat',['Cat of Ash','Külden Kedi'],15],['oxbed',['Ox Pillow','Öküz Yastığı'],6],['curt',['Star Curtain','Yıldızlı Perde'],7],['window',['Painted Dawn','Boyama Şafak'],14],['chess',['Bone Draughts','Kemik Dama'],5],['mush',['Mushroom Corner','Mantar Köşesi'],4],['spice',['Spice String','Baharat Dizisi'],3],['bell',['Doorbell','Kapı Zili'],5],['stat',['Statue of Someone','Birinin Heykeli'],11],['cush',['Seven Cushions','Yedi Minder'],5],['kite',['Kite Indoors','İçeride Uçurtma'],6],['bowl',['The Extra Bowl','Fazladan Kâse'],16]].map(a=>({id:a[0],n:a[1],c:a[2]}));
// covenant after the first way out: harder, more pay
const OATH=[['oh',['Thicker Hides','Kalın Deri'],['Foes +20% health','Düşman canı +%20'],3],['od',['Heavier Hands','Ağır El'],['Foes +20% damage','Düşman hasarı +%20'],3],['os',['Early Risers','Erkenci'],['Foes 12% faster','Düşman %12 hızlı'],2],['oe',['Company','Kalabalık'],['More elites','Fazla seçkin'],2],['ob',['Short Temper','Dar Mizaç'],['Bosses fight harder','Beyler sert'],1],['oq',['Thin Bread','İnce Ekmek'],['Half healing','Yarı iyileşme'],1]].map(a=>({id:a[0],n:a[1],d:a[2],max:a[3]}));
const REGN=[['Red Galleries','Kızıl Dehliz'],['River of Tears','Gözyaşı Irmağı'],['Gold Under-Steppe','Altın Alt Bozkır'],['Roots of the Gate','Kapının Kökleri']];
const BOSSN={alk:['Al Karısı','Al Karısı'],serp:['Abra and Yutpa','Abra ile Yutpa'],yelb:['Yelbegen','Yelbegen'],gate:['The Threshold','Eşik']};
const BOSST={alk:['Blamed for everything','Her şeyden sorumlu tutulan'],serp:['Two mouths, one lunch','İki ağız, tek öğle yemeği'],yelb:['Who ate the moon, twice','Ayı yiyen, iki kez'],gate:['Door. Doorkeeper. Same person','Kapı. Kapıcı. Aynı kişi']};
if(typeof module!=='undefined')module.exports={BOONS,NAILS};
