/* Redoubt: weapons, machines, pilots, foes. Every text is [English, Turkish]. */
const DATA=(()=>{
/* cls: B fist, G gun, S sling, R rigger, P works by itself. cost: springs to wind it. a, b: improvements. v: price in the shop */
const W={
 /* 1 Gatekeepers */
 ramfist:{n:['Ram Fist','Koçbaşı Yumruk'],cls:'B',k:'melee',cost:0,p:{d:2,push:1,fx:'fist'},d:['Hits a neighbour and pushes it.','Yanındakine vurur ve iter.'],a:{c:2,n:['Run-up','Koşarak'],p:{dash:1}},b:{c:3,n:['+2 damage','+2 hasar'],p:{d:4}}},
 knocker:{n:['Door Knocker','Kapı Tokmağı'],cls:'G',k:'shot',cost:0,p:{d:1,push:1,fx:'ball'},d:['An iron ball that pushes what it hits.','Çarptığını iten demir gülle.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}},b:{c:3,n:['Grapeshot: also the sides','Saçma: yanlara da'],p:{spread:1}}},
 bellmortar:{n:['Bell Mortar','Çan Havanı'],cls:'S',k:'lob',cost:0,p:{d:1,around:1,fx:'bell'},d:['Damages one square, pushes everything around it away.','Bir kareye hasar verir, çevresindekileri dışarı iter.'],a:{c:1,n:['Spares villages','Köyleri esirger'],p:{safe:1}},b:{c:3,n:['+2 damage','+2 hasar'],p:{d:3}}},
 /* 2 Smokehouse */
 censer:{n:['Swinging Censer','Sallanan Buhurdan'],cls:'B',k:'leap',cost:0,p:{r:2,min:2,over:{d:1,smoke:1}},d:['Flies over a neighbour: damage and smoke.','Komşusunun üstünden uçar: hasar ve duman.'],a:{c:1,n:['+1 range','+1 menzil'],p:{r:3}},b:{c:2,n:['+1 damage','+1 hasar'],p:{over:{d:2,smoke:1}}}},
 bellows:{n:['Great Bellows','Büyük Körük'],cls:'S',k:'lob',cost:0,p:{d:0,smoke:1,wings:1,fx:'puff'},d:['Smoke on one square, pushes its two sides apart.','Bir kareye duman, iki yanını iter.'],a:{c:1,n:['Pushes all four sides','Dört yanı da iter'],p:{around:1,wings:0}},b:{c:2,n:['+1 damage','+1 hasar'],p:{d:1}}},
 flue:{n:['Flue Gun','Baca Topu'],cls:'G',k:'shot',cost:0,p:{d:1,push:1,wake:1,fx:'ball'},d:['Shoots and pushes, blows smoke behind itself.','Vurup iter, arkasına duman üfler.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}},b:{c:3,n:['+1 damage','+1 hasar'],p:{d:3}}},
 sting:{n:['Bitter Smoke','Acı Duman'],cls:'P',k:'pas',cost:0,p:{pas:{sting:1}},d:['Foes in smoke lose 1 health each turn.','Dumandaki düşman her tur 1 can yitirir.'],a:{c:2,n:['2 instead of 1','1 yerine 2'],p:{pas:{sting:2}}}},
 /* 3 Ferrymen */
 winch:{n:['Ferry Winch','Sandal Vinci'],cls:'R',k:'shot',cost:0,p:{d:0,hook:1,fx:'hook'},d:['Drags the first thing in line to itself, or itself to a wall.','Hizadaki ilk şeyi kendine çeker; duvarsa kendisi gider.'],a:{c:1,n:['Shields a friend','Dosta kalkan'],p:{guard:1}},b:{c:2,n:['2 damage to foes','Düşmana 2 hasar'],p:{d:2}}},
 oar:{n:['Broad Oar','Geniş Kürek'],cls:'B',k:'melee',cost:0,p:{d:1,sweep:1,push:1,fx:'sweep'},d:['Strikes and pushes three squares side by side.','Yan yana üç kareye vurur ve iter.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}},b:{c:3,n:['+1 damage','+1 hasar'],p:{d:3}}},
 undertow:{n:['Undertow','Dip Akıntısı'],cls:'S',k:'lob',cost:0,p:{d:1,around:-1,fx:'wave'},d:['Damages one square and pulls everything around it in.','Bir kareye hasar verir, çevresindekileri içeri çeker.'],a:{c:1,n:['Spares villages','Köyleri esirger'],p:{safe:1}},b:{c:3,n:['+2 damage','+2 hasar'],p:{d:3}}},
 /* 4 Stokers */
 torch:{n:['Long Torch','Uzun Meşale'],cls:'B',k:'melee',cost:0,p:{d:0,vfire:2,fire:1,push:1,fx:'flame'},d:['Sets a neighbour on fire and pushes it. 2 damage if it already burns.','Komşuyu tutuşturup iter. Zaten yanıyorsa 2 hasar.'],a:{c:1,n:['Reach 2','2 kare uzanır'],p:{r:2}},b:{c:3,n:['+2 damage','+2 hasar'],p:{d:2}}},
 coals:{n:['Hot Coals','Kor Mancınığı'],cls:'S',k:'lob',cost:0,p:{d:0,fire:1,around:1,fx:'coal'},d:['Sets one square on fire and pushes around it.','Bir kareyi tutuşturur, çevresini iter.'],a:{c:2,n:['Fire on all five','Beşi de yanar'],p:{ring:{fire:1}}},b:{c:3,n:['+2 damage','+2 hasar'],p:{d:2}}},
 poker:{n:['Oven Poker','Fırın Demiri'],cls:'R',k:'shot',cost:0,p:{d:1,pull:1,fx:'hook'},d:['1 damage and pulls the target one square closer.','1 hasar; hedefi bir kare yakına çeker.'],a:{c:1,n:['Sets on fire','Tutuşturur'],p:{fire:1}},b:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}}},
 furnace:{n:['Furnace Heart','Ocak Yüreği'],cls:'P',k:'pas',cost:0,p:{pas:{furnace:1}},d:['Our machines do not catch fire.','Makinelerimiz tutuşmaz.'],a:{c:1,n:['+1 move','+1 adım'],p:{pas:{furnace:2,spring:1}}}},
 /* 5 Frostwrights */
 icelance:{n:['Ice Kiln','Buz Kazanı'],cls:'S',k:'lob',cost:0,p:{d:0,ice:1,selfice:1,fx:'ice'},d:['Freezes the target and the one who throws.','Hedefi de atanı da dondurur.'],a:{c:2,n:['Thrower stays warm','Atan donmaz'],p:{selfice:0}},b:{c:2,n:['Pushes around the target','Hedefin çevresini iter'],p:{around:1}}},
 icepick:{n:['Ice Pick','Buz Kazması'],cls:'B',k:'melee',cost:0,p:{d:1,vice:4,push:1,fx:'fist'},d:['1 damage and a push. 5 damage to something frozen.','1 hasar ve itme. Donmuşa 5 hasar.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}},b:{c:3,n:['Run-up','Koşarak'],p:{dash:1}}},
 plough:{n:['Snow Plough','Kar Küreği'],cls:'G',k:'charge',cost:0,p:{d:2,push:1},d:['Drives until it hits something, damages and pushes it.','Bir şeye çarpana dek sürer, hasar verir ve iter.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:3}},b:{c:3,n:['+2 damage','+2 hasar'],p:{d:5}}},
 /* 6 Spark Guild */
 arcwhip:{n:['Arc Whip','Kıvılcım Kamçısı'],cls:'B',k:'arc',cost:0,p:{d:2},d:['Jumps from the target to everything that stands next to it, on and on.','Hedeften yanındakine, ondan ötekine atlar.'],a:{c:2,n:['Runs through houses, spares us','Evlerden geçer, bizi esirger'],p:{wire:1}},b:{c:3,n:['+1 damage','+1 hasar'],p:{d:3}}},
 kite:{n:['Storm Kite','Fırtına Uçurtması'],cls:'S',k:'any',cost:0,p:{d:1,uses:2,fx:'bolt'},d:['Lightning on any square. Twice a battle.','İstediğin kareye yıldırım. Savaşta iki kez.'],a:{c:1,n:['Once more','Bir kez daha'],p:{uses:3}},b:{c:3,n:['+2 damage','+2 hasar'],p:{d:3}}},
 vane:{n:['Weathercock','Rüzgâr Horozu'],cls:'R',k:'wind',cost:0,p:{},d:['Pushes everything on its line one square on.','Hizasındaki her şeyi bir kare ileri iter.'],a:{c:2,n:['1 damage each','Her birine 1 hasar'],p:{d:1}}},
 coil:{n:['Static Coil','Durgun Bobin'],cls:'G',k:'shot',cost:0,p:{d:1,push:1,both:1,fx:'spark'},d:['Fires forward and backward at once.','Aynı anda öne ve arkaya ateş eder.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}},b:{c:3,n:['+1 damage','+1 hasar'],p:{d:3}}},
 /* 7 Wrestlers */
 overarm:{n:['Overarm','Omuzdan Aşırma'],cls:'B',k:'toss',cost:0,p:{d:1,fx:'grab'},d:['Throws a neighbour over itself to the other side.','Komşusunu üstünden aşırıp arkasına atar.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}},b:{c:3,n:['Then pushes it','Sonra iter'],p:{push:1}}},
 whirl:{n:['Hip Swing','Kalça Dönüşü'],cls:'R',k:'self',cost:0,p:{turnabout:1,d:0,fx:'spin'},d:['Turns all neighbours a quarter round, clockwise.','Bütün komşularını saat yönünde çeyrek tur döndürür.'],a:{c:1,n:['1 damage to foes','Düşmana 1 hasar'],p:{d:1}},b:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}}},
 stonethrow:{n:['Threshing Stone','Harman Taşı'],cls:'S',k:'lob',cost:0,p:{put:0,d:2,fx:'rock',wings:1},d:['2 damage and pushes both sides apart.','2 hasar; iki yanını iter.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:3}},b:{c:2,n:['Pushes all four sides','Dört yanı da iter'],p:{around:1,wings:0}}},
 /* 8 Glaziers */
 lens:{n:['Burning Glass','Yakan Mercek'],cls:'G',k:'beam',cost:0,p:{d:3,minD:1,fx:'beam'},d:['A ray through everything: 3, 2, 1, 1 damage.','Her şeyden geçen ışın: 3, 2, 1, 1 hasar.'],a:{c:1,n:['Spares us and the villages','Bizi ve köyleri esirger'],p:{safe:1}},b:{c:3,n:['+1 damage','+1 hasar'],p:{d:4}}},
 dome:{n:['Glass Dome','Cam Kubbe'],cls:'S',k:'lob',cost:0,p:{shield:1,around:1,uses:2,min:1,fx:'dome'},d:['Shields the square, pushes around it. Twice a battle.','Kareyi kalkanlar, çevresini iter. Savaşta iki kez.'],a:{c:1,n:['Once more','Bir kez daha'],p:{uses:3}},b:{c:2,n:['No limit','Sınırsız'],p:{uses:0}}},
 mirror:{n:['Mirror Fists','Ayna Yumruk'],cls:'B',k:'melee',cost:0,p:{d:2,push:1,back:1,fx:'fist'},d:['2 damage and a push; steps back itself.','2 hasar ve itme; kendisi de geri tepilir.'],a:{c:1,n:['+1 damage','+1 hasar'],p:{d:3}},b:{c:3,n:['Run-up','Koşarak'],p:{dash:1}}},
 /* 9 Tanners */
 vitriol:{n:['Vitriol Gun','Kezzap Topu'],cls:'G',k:'shot',cost:0,p:{d:0,acid:1,push:1,fx:'acid'},d:['Covers the target in acid and pushes it. Acid doubles damage.','Hedefi aside bular ve iter. Asit hasarı ikiye katlar.'],a:{c:1,n:['Also the sides','Yanlara da'],p:{spread:1}},b:{c:2,n:['+1 damage','+1 hasar'],p:{d:1}}},
 flenser:{n:['Hide Scraper','Deri Kazıyıcı'],cls:'B',k:'melee',cost:0,p:{d:2,sweep:1,fx:'sweep'},d:['2 damage to three squares side by side.','Yan yana üç kareye 2 hasar.'],a:{c:1,n:['Pushes','İter'],p:{push:1}},b:{c:3,n:['+1 damage','+1 hasar'],p:{d:3}}},
 vat:{n:['Tipping Vat','Devrilen Kazan'],cls:'S',k:'lob',cost:0,p:{d:1,back:1,push:1,fx:'acid'},d:['1 damage, pushes the target on and itself back.','1 hasar; hedefi ileri, kendini geri iter.'],a:{c:1,n:['Acid','Asit'],p:{acid:1}},b:{c:3,n:['+2 damage','+2 hasar'],p:{d:3}}},
 hides:{n:['Oiled Hides','Yağlı Deriler'],cls:'P',k:'pas',cost:0,p:{pas:{lined:1}},d:['No fire, acid, smoke or roots for our machines.','Ateş, asit, duman ve kökler makinelerimize işlemez.'],a:{c:2,n:['Armour','Zırh'],p:{pas:{lined:1,hide:1}}}},
 /* 10 Nomads */
 trader:{n:['Fair Exchange','Hakkaniyetli Takas'],cls:'R',k:'swap',cost:0,p:{r:2},d:['Changes places with something in reach.','Menzildeki bir şeyle yer değiştirir.'],a:{c:1,n:['+2 range','+2 menzil'],p:{r:4}},b:{c:2,n:['Pushes where it lands','Vardığı yerde iter'],p:{push:1}}},
 signpost:{n:['Turned Signpost','Ters Tabela'],cls:'S',k:'lob',cost:0,p:{turn:1,fx:'sign'},d:['The target strikes the opposite way.','Hedef, tam ters yöne vurur.'],a:{c:1,n:['+1 damage','+1 hasar'],p:{d:1}},b:{c:2,n:['And pulls it closer','Bir de yakına çeker'],p:{pull:1}}},
 porter:{n:['Porter’s Leap','Hamal Sıçrayışı'],cls:'B',k:'leap',cost:0,p:{r:7,min:2,push:1},d:['Leaps along a line and pushes all neighbours where it lands.','Hizada sıçrar, indiği yerde komşularını iter.'],a:{c:2,n:['1 damage','1 hasar'],p:{slam:{d:1}}},b:{c:3,n:['+1 damage','+1 hasar'],p:{slam:{d:2}}}},
 /* the shop and the crates */
 quarry:{n:['Quarry Hammer','Ocak Balyozu'],cls:'B',v:2,k:'melee',cost:2,p:{d:4,self:1,push:1,fx:'fist'},d:['4 damage and a push; costs 1 health.','4 hasar ve itme; 1 cana mal olur.'],a:{c:1,n:['Costs no health','Can götürmez'],p:{self:0}},b:{c:3,n:['+2 damage','+2 hasar'],p:{d:6}}},
 pike:{n:['Gate Pike','Kapı Mızrağı'],cls:'B',v:2,k:'beam',cost:1,p:{d:2,minD:2,push:1,fx:'pike',safe:0},d:['2 damage to everything on the line, and a push.','Hizadaki her şeye 2 hasar ve itme.'],a:{c:2,n:['Spares us and the villages','Bizi ve köyleri esirger'],p:{safe:1}}},
 buffer:{n:['Buffer Horn','Tampon Boynuz'],cls:'B',v:2,k:'charge',cost:1,p:{d:3,push:1,self:1},d:['Charges for 3 damage and a push; costs 1 health.','Koşup 3 hasar verir ve iter; 1 cana mal olur.'],a:{c:1,n:['Costs no health','Can götürmez'],p:{self:0}},b:{c:3,n:['+1 damage','+1 hasar'],p:{d:4}}},
 canister:{n:['Nail Canister','Çivi Kovanı'],cls:'G',v:2,k:'shot',cost:1,p:{d:2,push:1,spread:1,out:1,fx:'ball'},d:['2 damage to three squares, pushed apart.','Üç kareye 2 hasar, birbirinden ayırır.'],a:{c:3,n:['+1 damage','+1 hasar'],p:{d:3}}},
 longgun:{n:['Long Barrel','Uzun Namlu'],cls:'G',v:2,k:'shot',cost:1,p:{d:3,back:1,fx:'ball'},d:['3 damage; the kick pushes the gunner back.','3 hasar; tepmesi atanı geri iter.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:4}},b:{c:2,n:['Pushes','İter'],p:{push:1}}},
 needles:{n:['Needle Rain','İğne Yağmuru'],cls:'S',v:2,k:'lob',cost:1,p:{d:2,line:2,fx:'needle'},d:['2 damage to three squares in a row.','Arka arkaya üç kareye 2 hasar.'],a:{c:1,n:['Spares villages','Köyleri esirger'],p:{safe:1}},b:{c:3,n:['+1 damage','+1 hasar'],p:{d:3}}},
 boulders:{n:['Boulder Sling','Kaya Sapanı'],cls:'S',v:1,k:'lob',cost:0,p:{put:'boulder',d:2,fx:'rock',wings:1},d:['Sets a boulder on a free square and pushes both sides.','Boş kareye kaya koyar, iki yanını iter.'],a:{c:1,n:['Tougher boulder','Daha sağlam kaya'],p:{puthp:4}}},
 mines:{n:['Clay Mines','Toprak Mayın'],cls:'R',v:1,k:'lob',cost:0,p:{lay:1,min:1,uses:3,put:0,fx:'rock'},d:['Lays a mine: 3 damage to whoever steps on it. Three a battle.','Mayın döşer: basana 3 hasar. Savaşta üç tane.'],a:{c:1,n:['Two more','İki tane daha'],p:{uses:5}}},
 frostring:{n:['Frost Ring','Ayaz Halkası'],cls:'R',v:3,k:'self',cost:1,p:{ice:1,uses:1,fx:'ice'},d:['Freezes all four neighbours. Once a battle.','Dört komşuyu da dondurur. Savaşta bir kez.'],a:{c:1,n:['Once more','Bir kez daha'],p:{uses:2}},b:{c:2,n:['Once more','Bir kez daha'],p:{uses:3}}},
 mender:{n:['Travelling Smith','Gezgin Demirci'],cls:'R',v:2,k:'any',cost:0,p:{ally:1,heal:2,uses:2,fx:'heal'},d:['Mends any machine by 2, even a broken one. Twice a battle.','Herhangi bir makineyi 2 onarır, bozulmuşu da. Savaşta iki kez.'],a:{c:1,n:['+2 health','+2 can'],p:{heal:4}},b:{c:1,n:['Once more','Bir kez daha'],p:{uses:3}}},
 avalanche:{n:['Avalanche Bell','Çığ Çanı'],cls:'S',v:3,k:'any',cost:1,p:{foes:1,d:1,uses:1,fx:'bell'},d:['1 damage to every foe. Once a battle.','Her düşmana 1 hasar. Savaşta bir kez.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}},b:{c:2,n:['Once more','Bir kez daha'],p:{uses:2}}},
 smokepot:{n:['Smoke Pots','Duman Testileri'],cls:'R',v:1,k:'self',cost:0,p:{smoke:1,uses:2,fx:'puff'},d:['Smoke on all four neighbours. Twice a battle.','Dört komşuya da duman. Savaşta iki kez.'],a:{c:1,n:['And pushes','Bir de iter'],p:{push:1}}},
 galehorn:{n:['Gale Horn','Bora Borusu'],cls:'R',v:3,k:'wind',cost:1,p:{all:1,uses:1},d:['Pushes everything on the board one way. Once a battle.','Tahtadaki her şeyi bir yöne iter. Savaşta bir kez.'],a:{c:1,n:['Foes only','Yalnız düşmanı'],p:{foes:1}},b:{c:2,n:['Once more','Bir kez daha'],p:{uses:2}}},
 tidebell:{n:['Millrace','Değirmen Arkı'],cls:'B',v:2,k:'self',cost:1,p:{d:1,push:1,fx:'wave'},d:['1 damage to all four neighbours and pushes them away.','Dört komşuya 1 hasar verir ve iter.'],a:{c:2,n:['+1 damage','+1 hasar'],p:{d:2}},b:{c:1,n:['Mends itself by 1','Kendini 1 onarır'],p:{selfheal:1}}},
 springs:{n:['Spring Legs','Yaylı Bacaklar'],cls:'P',v:2,k:'pas',cost:1,p:{pas:{spring:1}},d:['+1 move for every machine.','Bütün makinelere +1 adım.'],a:{c:2,n:['+1 move','+1 adım'],p:{pas:{spring:2}}}},
 anvil:{n:['Hard Landing','Sert Çarpma'],cls:'P',v:2,k:'pas',cost:1,p:{pas:{amp:1}},d:['Foes lose 1 more health when they collide.','Çarpışan düşman 1 can daha yitirir.']},
 parts:{n:['Spare Parts','Yedek Parça'],cls:'P',v:1,k:'pas',cost:1,p:{pas:{parts:1}},d:['Mending gives 1 more health.','Onarım 1 can daha verir.']},
 lids:{n:['Iron Boots','Demir Pabuç'],cls:'P',v:1,k:'pas',cost:0,p:{pas:{lid:1}},d:['Standing on a crack costs no health.','Çatlağın üstünde durmak can götürmez.']}
};
const w=(n,k,p,d,a,cost)=>({n,k,p,d,a,foe:1});
Object.assign(W,{
 f_punch:w(['Clay Fist','Kil Yumruk'],'melee',{d:1,fx:'claw'},['Strikes a neighbour.','Komşusuna vurur.'],{p:{d:3}}),
 f_root:w(['Grasp','Kavrama'],'melee',{d:1,web:1,fx:'claw'},['Holds a neighbour fast, then strikes.','Komşusunu tutar, sonra vurur.'],{p:{d:3}}),
 f_beak:w(['Bone Beak','Kemik Gaga'],'melee',{d:1,fx:'claw'},['Strikes a neighbour.','Komşusuna vurur.'],{p:{d:2}}),
 f_spit:w(['Mud Shot','Çamur Atışı'],'shot',{d:1,fx:'mud'},['Spits in a straight line.','Dümdüz tükürür.'],{p:{d:3}}),
 f_tusk:w(['Tusks','Dişler'],'charge',{d:1,push:1},['Charges, strikes and pushes.','Koşar, vurur, iter.'],{p:{d:3}}),
 f_lob:w(['Thrown Stone','Atılan Taş'],'lob',{d:1,fx:'rock'},['Throws over everything.','Her şeyin üstünden atar.'],{p:{d:3}}),
 f_rake:w(['Long Rake','Uzun Tırmık'],'lob',{d:1,line:1,fx:'rock'},['Strikes two squares in a row.','Arka arkaya iki kareye vurur.'],{p:{d:3}}),
 f_rust:w(['Rust Spit','Pas Tükürüğü'],'shot',{d:1,acid:1,fx:'acid'},['A shot that leaves acid.','Asit bırakan atış.'],{p:{d:2,spread:1}}),
 f_dig:w(['Earth Claws','Toprak Pençesi'],'melee',{d:1,sweep:1,fx:'claw'},['Strikes three squares side by side.','Yan yana üç kareye vurur.'],{p:{d:2}}),
 f_seed:w(['Seed Throw','Tohum Atışı'],'lob',{put:'egg',r:4,fx:'seed'},['Throws a seed that hatches after a turn.','Bir tur sonra çatlayan tohum atar.'],{p:{put:'egg2'}}),
 f_pod:w(['Gas Pod','Gaz Kesesi'],'lob',{put:'gaspod',fx:'seed'},['Throws a pod that bursts after a turn.','Bir tur sonra patlayan kese atar.'],{p:{put:'gaspod2'}}),
 f_burst:w(['Burst','Patlama'],'self',{d:0,burst:1,fx:'boom'},['Bursts: 1 damage to all four neighbours.','Patlar: dört komşuya 1 hasar.']),
 f_wheel:w(['Thorn Wheel','Diken Çarkı'],'self',{d:1,diag:1,fx:'spin'},['Strikes the four corners.','Dört çaprazına vurur.'],{p:{d:2}}),
 f_wall:w(['Rock Ring','Kaya Halkası'],'self',{d:1,raise:1,fx:'spin'},['Strikes all four neighbours and raises boulders.','Dört komşuya vurur, kaya diker.'],{p:{d:2}}),
 f_butt:w(['Head Butt','Kafa Atışı'],'melee',{d:1,push:1,back:1,fx:'claw'},['Strikes, pushes, and falls back.','Vurur, iter, kendisi geri düşer.'],{p:{d:3}}),
 f_dust:w(['Wing Dust','Kanat Tozu'],'lob',{d:1,back:1,fx:'mud'},['Throws from the air and drifts back.','Havadan atar, geriye savrulur.'],{p:{d:3}}),
 f_cinder:w(['Cinder Spit','Köz Tükürüğü'],'shot',{d:1,fire:1,fx:'coal'},['A shot that sets things on fire.','Tutuşturan atış.'],{p:{d:2}}),
 f_hook:w(['Long Tongue','Uzun Dil'],'shot',{d:1,pull:2,fx:'hook'},['Strikes in line and pulls the target two squares.','Hizadakine vurur ve iki kare çeker.'],{p:{d:3}}),
 f_nip:w(['Nip','Isırık'],'melee',{d:1,fx:'claw'},['Strikes a neighbour.','Komşusuna vurur.']),
 l_father:w(['Avalanche Fists','Çığ Yumruklar'],'melee',{d:2,sweep:1,push:1,fx:'claw'},['2 damage to three squares and a push.','Üç kareye 2 hasar ve itme.']),
 l_mother:w(['Root Prison','Kök Zindanı'],'self',{d:2,fx:'spin'},['2 damage to all four neighbours.','Dört komşuya 2 hasar.']),
 l_kite:w(['Bone Lance','Kemik Mızrak'],'melee',{d:3,r:2,fx:'claw'},['3 damage, up to two squares away.','İki kareye kadar 3 hasar.']),
 l_slag:w(['Falling Weight','Çöken Ağırlık'],'melee',{d:3,fx:'claw'},['3 damage to a neighbour.','Komşusuna 3 hasar.']),
 l_brood:w(['Seed Storm','Tohum Fırtınası'],'lob',{put:'egg2',fx:'seed'},['Throws a thorn seed.','Dikenli tohum atar.']),
 l_tusk:w(['Broken Mountain','Kırık Dağ'],'charge',{d:3,push:1},['Charges for 3 damage.','Koşup 3 hasar verir.']),
 l_toad:w(['Quarry Rain','Ocak Yağmuru'],'lob',{d:2,d2:1,fx:'rock'},['2 damage, and 1 around it.','2 hasar, çevresine 1.']),
 l_smith:w(['Ember Breath','Köz Soluğu'],'beam',{d:2,minD:1,fire:1,fx:'flame'},['Fire through a whole line.','Bütün hizayı yakar.']),
 g_cannon:{n:['Old Cannon','Eski Top'],k:'shot',cls:'G',cost:0,p:{d:1,push:1,fx:'ball'},d:['1 damage and a push.','1 hasar ve itme.'],guest:1}
});
/* foes: hp, steps, weapon; el: what an elder has more; lv: from which island on */
const F={
 clod:{n:['Clodfist','Topakçı'],hp:3,mv:3,w:'f_punch',el:{},lv:0,base:1,x:{}},
 root:{n:['Rootbinder','Kökbağı'],hp:3,mv:3,w:'f_root',el:{},lv:0,base:1},
 wisp:{n:['Bone Kite','Kemik Çaylak'],hp:2,mv:5,fl:1,w:'f_beak',el:{},lv:0,base:1},
 spit:{n:['Mudspitter','Çamurtüküren'],hp:3,mv:2,w:'f_spit',el:{},lv:0,base:1},
 lob:{n:['Stonelobber','Taşatan'],hp:2,mv:3,w:'f_lob',el:{},lv:0,base:1},
 ram:{n:['Tuskback','Dişlisırt'],hp:4,mv:2,w:'f_tusk',el:{hp:1},lv:0},
 dig:{n:['Delver','Kazgan'],hp:3,mv:4,w:'f_dig',el:{},lv:1,x:{jump:1}},
 brood:{n:['Broodpot','Tohumluk'],hp:2,mv:2,w:'f_seed',el:{},lv:1},
 wheel:{n:['Thornwheel','Dikençark'],hp:2,mv:3,w:'f_wheel',el:{},lv:0},
 wall:{n:['Stonewright','Kayadiken'],hp:2,mv:3,w:'f_wall',el:{},lv:1},
 butt:{n:['Headknocker','Kafaatan'],hp:3,mv:3,w:'f_butt',el:{},lv:0},
 rake:{n:['Rakejaw','Tırmıkçene'],hp:3,mv:3,w:'f_rake',el:{},lv:1},
 rust:{n:['Rustworm','Paskurdu'],hp:3,mv:2,w:'f_rust',el:{},lv:1},
 moth:{n:['Dust Moth','Toz Pervanesi'],hp:3,mv:3,fl:1,w:'f_dust',el:{},lv:1},
 pod:{n:['Podthrower','Keseci'],hp:2,mv:3,w:'f_pod',el:{},lv:2},
 cinder:{n:['Cinderling','Közcük'],hp:3,mv:3,w:'f_cinder',el:{},lv:1,x:{nofire:1}},
 hook:{n:['Slinkjaw','Sinsiçene'],hp:3,mv:3,w:'f_hook',el:{},lv:2},
 sprout:{n:['Sprout','Filiz'],hp:1,mv:3,w:'f_nip',lv:9},
 thornling:{n:['Thornling','Dikencik'],hp:2,mv:3,w:'f_beak',lv:9},
 slaglet:{n:['Slaglet','Cürufçuk'],hp:3,mv:3,w:'f_punch',lv:9},
 c_marrow:{n:['Marrow Caller','İlik Çağıran'],hp:2,mv:2,fl:1,au:'marrow',lv:0,d:['All other foes have 1 more health.','Öteki düşmanların canı 1 fazladır.']},
 c_moss:{n:['Moss Caller','Yosun Çağıran'],hp:2,mv:2,fl:1,au:'moss',lv:0,d:['All other foes gain 1 health each turn.','Öteki düşmanlar her tur 1 can kazanır.']},
 c_shell:{n:['Shell Caller','Kabuk Çağıran'],hp:2,mv:2,fl:1,au:'shell',lv:0,d:['All other foes take 1 less from weapons.','Öteki düşmanlar silahtan 1 eksik hasar alır.']},
 c_gas:{n:['Gas Caller','Gaz Çağıran'],hp:2,mv:2,fl:1,au:'gas',lv:1,d:['Foes burst when they die: 1 damage around.','Düşmanlar ölürken patlar: çevresine 1 hasar.']},
 c_whip:{n:['Whip Caller','Kamçı Çağıran'],hp:2,mv:2,fl:1,au:'whip',lv:2,d:['Every machine loses 1 health each turn.','Her makine her tur 1 can yitirir.']},
 c_drum:{n:['Drum Caller','Davul Çağıran'],hp:2,mv:2,fl:1,au:'drum',lv:1,d:['All other foes move 1 square farther.','Öteki düşmanlar 1 kare fazla yürür.']},
 father:{n:['Grandfather Clod','Koca Topak'],hp:6,mv:3,w:'l_father',ld:1,lv:0,x:{ms:1}},
 mother:{n:['Root Mother','Kök Ana'],hp:6,mv:2,w:'l_mother',ld:1,lv:0,x:{ms:1}},
 kiteq:{n:['Kite Queen','Çaylak Kraliçe'],hp:5,mv:4,fl:1,w:'l_kite',ld:1,lv:0,x:{ms:1}},
 slag:{n:['Slag Belly','Cüruf Göbek'],hp:5,mv:3,w:'l_slag',ld:1,lv:1,x:{ms:1}},
 seedm:{n:['Seed Mistress','Tohum Hanım'],hp:6,mv:3,w:'l_brood',ld:1,lv:1,x:{ms:1}},
 tuskk:{n:['Tusk King','Diş Kral'],hp:6,mv:3,w:'l_tusk',ld:1,lv:1,x:{ms:1}},
 toad:{n:['Quarry Toad','Ocak Kurbağası'],hp:5,mv:2,w:'l_toad',ld:1,lv:2,x:{ms:1}},
 smith:{n:['The Deep Smith','Dip Demircisi'],hp:6,mv:3,w:'l_smith',ld:1,lv:2,x:{ms:1,nofire:1}}
};
/* things that stand on the board */
const O={
 egg:{n:['Seed','Tohum'],hp:1,s:1,st:0,x:{egg:1,minor:1},d:['Hatches after our turn.','Bizim turumuzdan sonra çatlar.']},
 egg2:{n:['Thorn Seed','Dikenli Tohum'],hp:1,s:1,x:{egg:2,minor:1},d:['Hatches after our turn.','Bizim turumuzdan sonra çatlar.']},
 gaspod:{n:['Gas Pod','Gaz Kesesi'],hp:1,s:1,w:'f_burst',x:{pop:1,minor:1},d:['Bursts at the end of our turn, or when struck.','Turumuz bitince ya da vurulunca patlar.']},
 gaspod2:{n:['Fat Gas Pod','Şişkin Gaz Kesesi'],hp:3,s:1,w:'f_burst',x:{pop:1,minor:1},d:['Bursts at the end of our turn, or when it breaks.','Turumuz bitince ya da kırılınca patlar.']},
 boulder:{n:['Boulder','Kaya'],hp:1,s:2,x:{},d:['Can be pushed and broken.','İtilebilir, kırılabilir.']},
 dam:{n:['Old Dam','Eski Bent'],hp:2,s:2,st:1,ms:1,x:{},d:['When it breaks, the water comes down its whole line.','Kırılınca su bütün hizasını basar.']},
 barrel:{n:['Rust Barrel','Pas Fıçısı'],hp:2,s:2,x:{},d:['Leaves acid where it breaks.','Kırıldığı yerde asit bırakır.']},
 wagon:{n:['Supply Wagon','Erzak Vagonu'],hp:2,s:2,ar:0,x:{keep:1,d:2},d:['Rolls two squares after every turn. Keep the track free.','Her turdan sonra iki kare gider. Yolu açık tut.']},
 bomb:{n:['The Great Bell','Büyük Çan'],hp:4,s:2,st:1,ms:1,x:{keep:1},d:['Must ring. If it breaks, all is lost.','Çalması gerek. Kırılırsa her şey biter.']},
 sleeper:{n:['Sleeping Machine','Uyuyan Makine'],hp:1,s:2,ms:1,x:{keep:1,ic:1},d:['An old one of ours, frozen stiff. Keep it whole.','Eski bir makinemiz, buz tutmuş. Zarar görmesin.']},
 cannon:{n:['Village Cannon','Köy Topu'],hp:2,mv:2,s:0,w:'g_cannon',x:{keep:1,guest:1},d:['Obeys you in this battle.','Bu savaşta sana uyar.']}
};
/* machines: three to a squad. col: iron, trim */
const M={
 gate1:{n:['Lintel','Söve'],cls:'B',hp:4,mv:3,w:['ramfist']},gate2:{n:['Bolt','Sürgü'],cls:'G',hp:3,mv:3,w:['knocker']},gate3:{n:['Belfry','Çanlık'],cls:'S',hp:3,mv:3,w:['bellmortar']},
 smoke1:{n:['Censer','Buhurdan'],cls:'B',hp:2,mv:4,fl:1,w:['censer','sting']},smoke2:{n:['Bellows','Körük'],cls:'S',hp:2,mv:3,w:['bellows']},smoke3:{n:['Chimney','Baca'],cls:'G',hp:3,mv:3,w:['flue']},
 ferry1:{n:['Oarsman','Kürekçi'],cls:'B',hp:3,mv:3,w:['oar']},ferry2:{n:['Windlass','Bocurgat'],cls:'R',hp:2,mv:4,w:['winch']},ferry3:{n:['Eddy','Girdap'],cls:'S',hp:2,mv:3,w:['undertow']},
 fire1:{n:['Torchman','Meşaleci'],cls:'B',hp:3,mv:4,w:['torch','furnace']},fire2:{n:['Coal Cart','Kömür Arabası'],cls:'S',hp:3,mv:3,w:['coals']},fire3:{n:['Tongs','Maşa'],cls:'R',hp:2,mv:4,w:['poker']},
 ice1:{n:['Pickman','Kazmacı'],cls:'B',hp:3,mv:3,w:['icepick']},ice2:{n:['Kiln','Kazan'],cls:'S',hp:3,mv:3,w:['icelance']},ice3:{n:['Plough','Pulluk'],cls:'G',hp:4,mv:3,w:['plough']},
 arc1:{n:['Whipper','Kamçıcı'],cls:'B',hp:3,mv:3,w:['arcwhip']},arc2:{n:['Coil','Bobin'],cls:'G',hp:3,mv:3,w:['coil']},arc3:{n:['Weathercock','Rüzgârgülü'],cls:'R',hp:2,mv:4,fl:1,w:['vane','kite']},
 wres1:{n:['Shoulder','Omuz'],cls:'B',hp:3,mv:4,ar:1,w:['overarm']},wres2:{n:['Spinner','Topaç'],cls:'R',hp:3,mv:4,w:['whirl']},wres3:{n:['Thresher','Harmancı'],cls:'S',hp:2,mv:3,w:['stonethrow']},
 glas1:{n:['Lens','Mercek'],cls:'G',hp:2,mv:3,w:['lens']},glas2:{n:['Mirrorman','Aynacı'],cls:'B',hp:3,mv:3,w:['mirror']},glas3:{n:['Cupola','Kubbe'],cls:'S',hp:2,mv:3,w:['dome']},
 tan1:{n:['Scraper','Kazıyıcı'],cls:'B',hp:3,mv:3,w:['flenser','hides']},tan2:{n:['Vitriol','Kezzap'],cls:'G',hp:3,mv:3,w:['vitriol']},tan3:{n:['Vat','Tekne'],cls:'S',hp:2,mv:3,w:['vat']},
 nom1:{n:['Porter','Hamal'],cls:'B',hp:3,mv:3,w:['porter']},nom2:{n:['Trader','Tüccar'],cls:'R',hp:2,mv:4,w:['trader']},nom3:{n:['Signpost','Tabela'],cls:'S',hp:2,mv:3,w:['signpost']}
};
const SQ=[
 {id:'gate',n:['Gatekeepers','Kapı Bekçileri'],m:['gate1','gate2','gate3'],price:0,c:['#5f7f8f','#d9a441'],d:['Push, shove, hold the gate.','İt, dürt, kapıyı tut.']},
 {id:'smoke',n:['Smokehouse','Tütsühane'],m:['smoke1','smoke2','smoke3'],price:2,c:['#7a6a86','#d8c9a0'],d:['What cannot see cannot strike.','Göremeyen vuramaz.']},
 {id:'ferry',n:['Ferrymen','Sandalcılar'],m:['ferry1','ferry2','ferry3'],price:2,c:['#3f8a8c','#e8d6a8'],d:['Pull them in, let the water do it.','Çek getir, gerisini suya bırak.']},
 {id:'fire',n:['Stokers','Ateşçiler'],m:['fire1','fire2','fire3'],price:3,c:['#a8452f','#f0b445'],d:['Set it alight and step aside.','Tutuştur ve kenara çekil.']},
 {id:'ice',n:['Frostwrights','Ayaz Ustaları'],m:['ice1','ice2','ice3'],price:3,c:['#8fb4cf','#4b6b9a'],d:['First still, then broken.','Önce dondur, sonra kır.']},
 {id:'arc',n:['Spark Guild','Kıvılcım Loncası'],m:['arc1','arc2','arc3'],price:3,c:['#4a559c','#ffe05a'],d:['Crowds are a gift.','Kalabalık bir armağandır.']},
 {id:'wres',n:['Wrestlers','Pehlivanlar'],m:['wres1','wres2','wres3'],price:4,c:['#9a7a4e','#c8563a'],d:['Everything has a handle.','Her şeyin tutulacak yeri vardır.']},
 {id:'glas',n:['Glaziers','Camcılar'],m:['glas1','glas2','glas3'],price:4,c:['#5a9a7c','#e8f4f0'],d:['Light cuts, glass guards.','Işık keser, cam korur.']},
 {id:'tan',n:['Tanners','Sepiciler'],m:['tan1','tan2','tan3'],price:4,c:['#7a8a3c','#5a3c28'],d:['Soften it first.','Önce yumuşat.']},
 {id:'nom',n:['Nomads','Göçerler'],m:['nom1','nom2','nom3'],price:5,c:['#b06a86','#f0dca0'],d:['Let them strike each other.','Bırak birbirlerini vursunlar.']}
];
/* pilots; t: what they can do, x: what it means on the board */
const P={
 mira:{n:'Mira Kestane',t:['+1 move','+1 adım'],x:{mv:1},look:[0,'#8a4b2c','#d9a07a','#5f7f8f']},
 osk:{n:'Osk Tarhan',t:['+2 health','+2 can'],x:{hp:2},look:[1,'#2c2a30','#b98058','#8a3c2c']},
 lale:{n:'Lale Verdin',t:['Walks 2 more squares in the first turn','İlk turda 2 kare fazla yürür'],x:{sprint:1},look:[2,'#c8803a','#eec39a','#7a5a9a']},
 bram:{n:'Bram Çelik',t:['Mending also pushes the neighbours','Onarırken komşularını iter'],x:{shove:1},look:[3,'#9a9a9a','#d8a888','#4a6a4a']},
 suna:{n:'Suna Pare',t:['Starts every battle with a shield','Savaşa kalkanla başlar'],x:{sh:1},look:[4,'#1f1a22','#a86c46','#c8a03c']},
 iven:{n:'Iven Dolay',t:['Moves 1 square after acting','İşinden sonra 1 kare yürür'],x:{after:1},look:[5,'#d8c060','#f0cda8','#3f8a8c']},
 zeyno:{n:'Zeyno Kır',t:['Smoke and roots do not hold her','Duman ve kökler onu tutmaz'],x:{clear:1,slip:1},look:[6,'#5a3020','#c8906a','#a8452f']},
 tobi:{n:'Tobi Saat',t:['One more core','Bir çekirdek fazla'],x:{core:1},look:[7,'#3a2a1c','#e0b088','#5a6a9a']},
 hale:{n:'Hale Mavruk',t:['Mending also mends the neighbours','Onarırken komşularını da onarır'],x:{mender:1},look:[8,'#7a7a86','#c89878','#7a8a3c']},
 durs:{n:'Durs Kaya',t:['Armour','Zırh'],x:{ar:1},look:[9,'#1c1c20','#8a5a3c','#6a6a70']},
 neva:{n:'Neva Yel',t:['The machine flies','Makinesi uçar'],x:{fl:1},look:[10,'#e8e0d0','#f0d0b0','#8fb4cf']},
 kerem:{n:'Kerem Ohm',t:['Acts twice if it has not moved','Yürümediyse iki kez iş yapar'],x:{twice:1},look:[11,'#4a2a18','#d0a078','#4a559c']},
 alma:{n:'Alma Toros',t:['One star more on every island','Her adada bir yıldız fazla'],x:{star:1},look:[12,'#a03c2c','#eebf98','#d9a441']},
 yusa:{n:'Yusa Berk',t:['Learns twice as fast','İki kat hızlı öğrenir'],x:{fast:1},look:[13,'#28201c','#9c6a48','#5a9a7c']},
 rena:{n:'Rena Loş',t:['Walks through foes','Düşmanların arasından geçer'],x:{ghost:1},look:[14,'#4a3a5a','#e0b898','#b06a86']},
 emin:{n:'Emin Usta',t:['+1 spring on arriving at an island','Adaya varınca +1 zemberek'],x:{wind:1},look:[15,'#c8c8c8','#d0a080','#7a6a4a']}
};
const PERK={hp:{n:['+2 health','+2 can'],x:{hp:2}},mv:{n:['+1 move','+1 adım'],x:{mv:1}},core:{n:['+1 core','+1 çekirdek'],x:{core:1}},wind:{n:['+1 spring on each island','Her adada +1 zemberek'],x:{wind:1}}};
const FIRST=['Ada','Bora','Cenk','Dora','Eren','Fide','Gani','Hera','Ilgın','Juno','Koray','Lina','Mert','Nil','Oya','Pera','Rauf','Sera','Tan','Umay','Vera','Yaman'],LAST=['Demirel','Orak','Pulat','Serin','Tuğla','Kavuk','Tel','Harman','Kandil','Makas','Eğe','Örs'];
const ISL=[
 {id:'mead',n:['Meadowcrown','Çayırbaşı'],d:['Green pastures, mills and an old river.','Yeşil otlaklar, değirmenler, eski bir ırmak.'],chief:['Warden Osa','Bekçi Osa'],env:['none','tide','none','rock'],kinds:['mill','wagon','dam','cannon','crates','hunt']},
 {id:'dune',n:['Cinderdune','Közkum'],d:['Sand, dry wind and lightning.','Kum, kuru rüzgâr, yıldırım.'],chief:['Mistress Behra','Behra Hanım'],env:['bolt','none','wind','vent'],kinds:['wells','wagon','cannon','mill','crates','hunt']},
 {id:'frost',n:['Whitecomb','Akpetek'],d:['Ice over deep water, and a fog that freezes.','Derin su üstünde buz ve donduran bir sis.'],chief:['Old Halvar','Koca Halvar'],env:['frost','none','rock','tide'],kinds:['mill','spare','wagon','wells','crates','hunt']},
 {id:'slag',n:['Slagmoor','Cürufova'],d:['Belts, acid and burst boilers.','Bantlar, asit, patlak kazanlar.'],chief:['Foreman Tuvi','Ustabaşı Tuvi'],env:['belt','none','vent','sink'],kinds:['barrels','mill','cannon','spare','wagon','hunt']},
 {id:'mouth',n:['The Mouth','Ağız'],d:['The hole they all came out of.','Hepsinin çıktığı delik.'],chief:['Master Karun','Karun Usta'],env:['vent','rock'],kinds:[]}
];
return{W,F,O,M,SQ,P,PERK,FIRST,LAST,ISL}})();
if(typeof module!=='undefined')module.exports=DATA;
