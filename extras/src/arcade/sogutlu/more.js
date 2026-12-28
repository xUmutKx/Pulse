'use strict';
/* Söğütlü: the second layer of things: finds, stones, charms, furniture, more fish, dishes, trees and animals, with their pictures. */

/* ---------- pictures of small things ---------- */
Object.assign(ICON_,{
 coin2:(p,a)=>{p.ell(8,8,5.6,5.6,a[2]).ell(8,8,4,4,a[1]).ell(8,8,3.4,3.4,a[3]).vl(8,6,5,a[1]).hl(6,8,5,a[1]).set(5,4,a[4])},
 shard:(p,a,b)=>{p.poly([[3,5],[9,2],[14,7],[11,13],[5,12]],a[2]).line(4,6,10,3,a[4]).line(6,10,12,7,b[2]).line(6,8,11,5,b[3])},
 arrow:(p,a)=>{p.poly([[8,1],[13,9],[8,7],[3,9]],a[2]).rect(7,7,2,8,a[1]).line(8,2,5,7,a[4])},
 comb:(p,a)=>{p.rect(3,4,11,4,a[2]).hl(3,4,11,a[4]);for(let x=3;x<14;x+=2)p.vl(x,8,5,a[2])},
 key:(p,a)=>{p.ell(5,6,3.6,3.6,a[2]).ell(5,6,1.6,1.6,0).line(7,8,13,13,a[2],2).rect(12,10,2,2,a[1]).rect(10,12,2,2,a[1]).set(3,4,a[4])},
 toy:(p,a)=>{p.ell(8,9,5,2.6,a[2]).rect(4,10,2,4,a[1]).rect(10,10,2,4,a[1]).rect(11,4,3,5,a[2]).rect(12,3,3,3,a[3]).set(13,4,'#1c1226').line(3,8,1,11,a[1])},
 seal:(p,a)=>{p.rect(6,2,4,6,a[2]).vl(6,2,6,a[4]).ell(8,10,5,2.8,a[2]).rect(3,11,11,3,a[1]).hl(4,11,9,a[3])},
 fossil:(p,a)=>{p.ball(8,8,6.4,5.6,R('#5c5560','#807982','#a59f9f','#cbc6bd','#e8e4dc'),{n:.2,s:4});for(let i=0;i<16;i++){const q=i*.6,r=.4+i*.27;p.set(8+Math.cos(q)*r,8+Math.sin(q)*r*.9,a[1])}},
 fleaf:(p,a)=>{p.ball(8,8,6.4,5.6,R('#5c5560','#807982','#a59f9f','#cbc6bd','#e8e4dc'),{n:.2,s:6});p.line(4,12,12,4,a[1]).line(7,9,6,5,a[1]).line(7,9,11,10,a[1]).line(9,7,9,4,a[1]).line(9,7,12,8,a[1])},
 oil:(p,a)=>{p.ell(7,11,5.4,3,a[2]).rect(11,8,4,2,a[2]).ell(7,9,2,1.2,a[1]).set(4,10,a[4]).ell(14,6,1.2,2,'#ffb040')},
 beads:(p,a,b)=>{for(let i=0;i<10;i++){const q=i*.628;p.ell(8+Math.cos(q)*5,8+Math.sin(q)*4.6,1.5,1.5,(i&1?a:b)[2+(i%3?0:1)])}},
 hilt:(p,a)=>{p.line(3,13,8,8,'#6a3a2a',3).line(5,6,11,12,a[2],2).poly([[8,7],[14,1],[15,3],[10,9]],a[3]).set(13,3,a[4])},
 axe:(p,a)=>{p.line(4,14,10,4,'#a8703c',2).poly([[7,3],[13,1],[15,7],[10,8]],a[2]).line(8,3,13,2,a[4])},
 whistle:(p,a)=>{p.ell(6,9,4.6,4,a[2]).rect(8,6,7,4,a[2]).hl(8,6,7,a[4]).ell(6,9,1.6,1.6,a[0])},
 butn:(p,a)=>{p.ell(8,8,5.4,5.4,a[2]).ell(8,8,4,4,a[3]);for(const q of[[6,6],[9,6],[6,9],[9,9]])p.rect(q[0],q[1],2,2,a[0])},
 watch:(p,a)=>{p.ell(8,9,5.4,5.4,a[2]).ell(8,9,4,4,'#f7efd8').line(8,9,8,6,'#1c1226').line(8,9,10,10,'#1c1226').rect(7,1,3,3,a[1])},
 tablet:(p,a)=>{p.rect(3,2,10,12,a[2]).hl(3,2,10,a[4]).vl(12,2,12,a[1]);for(let y=4;y<13;y+=2)for(let x=5;x<11;x+=2)p.set(x+(y>>1&1),y,a[0])},
 bell:(p,a)=>{p.poly([[6,3],[10,3],[13,12],[3,12]],a[2]).ell(8,4,3,2,a[3]).rect(2,12,12,2,a[1]).ell(8,14,1.4,1.4,a[0]).vl(6,5,6,a[4])},
 earring:(p,a,b)=>{p.ell(8,4,2.6,2.6,a[2]).ell(8,4,1.2,1.2,0).poly([[8,6],[12,11],[8,15],[4,11]],b[2]).line(7,8,5,11,b[4])},
 gear:(p,a)=>{for(let i=0;i<8;i++){const q=i*.785;p.rect(7+Math.cos(q)*5.6,7+Math.sin(q)*5.6,3,3,a[1])}p.ell(8,8,5,5,a[2]).ell(8,8,1.8,1.8,0).set(5,5,a[4])},
 marb:(p,a,b)=>{p.ball(8,8,5,5,a,{});p.line(5,9,11,6,b[3],2);p.set(6,5,'#ffffff').set(7,5,'#ffffff')},
 letter:(p,a)=>{p.rect(2,4,12,9,a[3]).hl(2,4,12,a[4]).line(2,4,8,9,a[1]).line(13,4,8,9,a[1]).ell(8,9,1.6,1.6,'#c8483e')},
 geode:(p,a)=>{p.ball(8,9,6,5.4,R('#3a3040','#574a58','#776a74','#988a90','#b8acac'),{n:.3,s:7});p.line(6,6,10,12,a[2]).line(7,6,11,11,a[4])},
 charm:(p,a,b)=>{p.line(3,2,8,7,'#8a5a34').line(13,2,8,7,'#8a5a34').ell(8,10,4,4,a[2]).ell(8,10,2.4,2.4,b[3]).set(8,10,a[0]).set(6,8,a[4])},
 bagp:(p,a)=>{p.rect(3,5,10,9,a[2]).ell(8,5,5,3,a[2]).rect(4,9,8,4,a[3]).hl(4,9,8,a[1]).rect(7,8,2,3,'#e8c060').vl(3,6,7,a[4]).rect(6,1,4,2,a[1]).rect(12,6,1,8,a[1])},
 whist2:(p,a)=>{p.line(3,13,12,3,a[2],2);p.set(6,9,a[0]).set(8,7,a[0]).set(10,5,a[0])},
 bone:(p,a)=>{p.line(4,12,11,5,a[3],2);for(const q of[[3,11],[5,13],[11,3],[13,5]])p.ell(q[0],q[1],1.7,1.7,a[3])},
 frog:(p,a)=>{p.ball(8,10,5.4,4,a,{});p.ell(5,5,2,2,a[3]).ell(11,5,2,2,a[3]).set(5,5,'#1c1226').set(11,5,'#1c1226').hl(6,10,5,a[0])},
 ticket:(p,a)=>{p.rect(2,5,12,7,a[2]).hl(2,5,12,a[4]).vl(5,5,7,a[1]).ell(9.5,8.5,1.8,1.8,a[0])}
});
/* the small star of a good crop */
const STARC=[0,'#d8dfec','#f6c93e','#c07cf4'];

/* ---------- finds: what the ground gives back ---------- */
const FINDS=[
['testi','Broken jug','Kırık testi',30,['shard','#c07a4a','#7a3a2a'],['Somebody dropped it and said it was already like that.','Biri düşürmüş, zaten böyleydi demiş.']],
['bronz','Bronze coin','Bronz para',60,['coin2','#b8804a'],['The face is worn away. The nose stayed.','Yüzü silinmiş, burnu kalmış.']],
['okucu','Arrowhead','Ok ucu',50,['arrow','#8a8a94'],['Flew once, landed for two thousand years.','Bir kere uçmuş, iki bin yıl yatmış.']],
['cini','Tile fragment','Çini parçası',90,['shard','#e8f0f4','#2a7aa8'],['A blue nobody mixes any more.','Artık kimsenin karamadığı bir mavi.']],
['tarak','Bone comb','Kemik tarak',70,['comb','#efe4c8'],['One tooth missing. So is one from Bekir.','Bir dişi eksik. Bekir’in de öyle.']],
['anahtar','Old key','Eski anahtar',55,['key','#a8885a'],['For a door that is not there.','Yerinde olmayan bir kapının.']],
['bilezik','Copper bracelet','Bakır bilezik',95,['ring','#c8804a','#f2c090'],['Green on the inside, like a leaf.','İçi yaprak gibi yeşermiş.']],
['oyuncak','Clay horse','Kilden at',85,['toy','#c88a5a'],['A child gave it four legs and a smile.','Bir çocuk dört ayak, bir de gülüş yapmış.']],
['muhur','Mill seal','Değirmen mührü',140,['seal','#8a6a4a'],['The same mark is on İdris’s old sacks.','Aynı işaret İdris’in eski çuvallarında var.']],
['fosilyaprak','Fossil leaf','Fosil yaprak',110,['fleaf','#5a4a3a'],['A willow. Of course.','Söğüt. Tabii ki.']],
['fosilkabuk','Fossil shell','Fosil kabuk',110,['fossil','#5a4a3a'],['The hill was once under a sea.','Tepe bir zamanlar denizin altındaymış.']],
['kandil','Oil lamp','Yağ kandili',120,['oil','#b87048'],['Still smells of olive.','Hâlâ zeytin kokuyor.']],
['boncuk','Glass beads','Cam boncuk',75,['beads','#3a7ac8','#e8c050'],['Forty one of them. Perihan counted.','Kırk bir tane. Perihan saydı.']],
['kabza','Rusted hilt','Paslı kabza',130,['hilt','#8a7a74'],['The rest of the sword went for a walk.','Kılıcın gerisi gezmeye çıkmış.']],
['tasbalta','Stone axe','Taş balta',150,['axe','#7a8088'],['Haydar held it for a whole minute, silent.','Haydar bir dakika elinde tuttu, sustu.']],
['duduk','Clay whistle','Kilden düdük',80,['whistle','#a86a4a'],['It works. The dogs were not asked.','Çalışıyor. Köpeklere sorulmadı.']],
['dugme','Silver button','Gümüş düğme',65,['butn','#c8d0dc'],['From a very important coat.','Çok önemli bir paltodan.']],
['saatkapak','Pocket watch','Köstekli saat',160,['watch','#d8a848'],['Stopped at ten past four. Nizam says it is right twice.','Dördü on geçe durmuş. Nizam günde iki kere doğru diyor.']],
['tablet','Clay tablet','Kil tablet',220,['tablet','#b88a60'],['A shopping list: barley, onions, one sheep.','Alışveriş listesi: arpa, soğan, bir koyun.']],
['can','Goat bell','Keçi çanı',70,['bell','#c89a4a'],['Veli knew the goat.','Veli keçiyi tanıyormuş.']],
['kupe','Gold earring','Altın küpe',260,['earring','#f0c040','#c83a4a'],['Somewhere there is another one, also looking.','Bir yerlerde eşi de onu arıyor.']],
['disk','Sun disc','Güneş kursu',300,['gear','#d8a03a'],['Nobody knows what it did. Everybody has a guess.','Ne işe yaradığını bilen yok, tahmini olan çok.']],
['kemikkus','Bone bird','Kemik kuş',180,['bone','#efe4c8'],['A flute maker’s bird, no wings needed.','Kaval ustasının kuşu, kanada gerek duymamış.']],
['tashece','Carved stone','Yazılı taş',240,['tablet','#8a8a94'],['Three signs: water, hand, wheel.','Üç işaret: su, el, çark.']]];
FINDS.forEach(a=>add(a[0],a[1],a[2],'bul',a[3],0,a[4],{d:a[5]}));
/* stones that come out of sealed rocks */
const STONES=[['akik','Agate','Akik',70,'#c8704a'],['jasper','Jasper','Jasper',85,'#a83a34'],['obsidyen','Obsidian','Obsidyen',100,'#2a2436'],['kehribar','Amber','Kehribar',140,'#e89a2a'],['opal','Opal','Opal',190,'#c8e0e8'],['lacivert','Lapis','Lacivert taşı',210,'#2a4ab0'],['zumrut','Emerald','Zümrüt',320,'#2aa05a'],['yildiz','Star stone','Yıldız taşı',520,'#6a5ae0']];
STONES.forEach(a=>add(a[0],a[1],a[2],'tas',a[3],0,['gem',a[4]]));
const MUSEUM=[...FINDS.map(f=>f[0]),'ametist','firuze','yakut','kuvars','sutasi',...STONES.map(s=>s[0])];
[['geod','Sealed rock','Kapalı taş',25,['geode','#9a5ad8']],['geod2','Frosted sealed rock','Buzlu kapalı taş',50,['geode','#5ac0e0']],['geod3','Ember sealed rock','Korlu kapalı taş',90,['geode','#f07a3a']],['mermer','Marble chip','Mermer kırığı',30,['stone','#e8e8ee']]].forEach(a=>add(a[0],a[1],a[2],'madde',a[3],0,a[4]));
/* quest things: no price, they are handed over */
[['q_misket','Lost marble','Kayıp misket',['marb','#3a8ac8','#f2c84a']],['q_mektup','Letter','Mektup',['letter','#f4ead0']],['q_disli','Clock gear','Saat dişlisi',['gear','#c8a050']],['q_kurbaga','Frog','Kurbağa',['frog','#6ab04a']],['q_imza','Signature sheet','İmza kâğıdı',['paper','#f8f0e0']],['q_canta','Doctor’s bag','Doktor çantası',['bagp','#8a4a3a']],['q_harita','Torn map','Yırtık harita',['paper','#d8b878']],['q_fener','Miner’s lamp','Madenci lambası',['oil','#d8a83a']],['q_kaval','Shepherd’s pipe','Çoban kavalı',['whist2','#c89a5a']],['q_sayfa','Diary page','Defter sayfası',['paper','#e8d4a8']],['q_kurdele','Ribbon','Kurdele',['worm','#e05a78']]].forEach(a=>add(a[0],a[1],a[2],'gorev',0,0,a[3]));

/* ---------- charms: two can be worn ---------- */
const CHARM=[['x_nazar','Eye bead','Nazar boncuğu','sans',1,['charm','#2a6ac8','#ffffff'],{boncuk:1,kuvars:2}],['x_carik','Quick shoes','Çabuk çarık','hiz',1,['boot','#b87a4a'],{yun:1,recine:3,kabuk:4}],['x_kor','Ember charm','Kor tılsımı','guc',2,['charm','#f06a2a','#ffe890'],{kor:5,altin:1}],['x_tas','Stone heart','Taş yürek','savun',4,['charm','#8a8a94','#e8e8f4'],{demir:2,ametist:1,tas:30}],['x_isik','Glow pouch','Işık kesesi','isik',1,['charm','#4ac0a0','#d8fff0'],{spor:6,lif:20}],['x_kazma','Miner’s knot','Madenci düğümü','madenci',2,['rope','#a8602a'],{bakir:3,zar:5}],['x_olta','Fisher’s hook','Balıkçı iğnesi','balikci',2,['charm','#4a9ab0','#e8f4f8'],{demir:1,midye:5,firuze:1}],['x_basak','Wheat braid','Başak örgüsü','ciftci',2,['grain','#e8c050'],{bugday:15,yun:1}]];
CHARM.forEach(a=>{CRAFT[a[0]]={id:a[0],need:a[6],w:['guc',{x_nazar:1,x_carik:2,x_isik:1,x_kazma:3,x_olta:3,x_basak:4,x_tas:5,x_kor:6}[a[0]]],k:1};add(a[0],a[1],a[2],'tilsim',150,0,a[5],{ch:a[3],cv:a[4]})});
Object.assign(BUFF,{savun:['Protection','Koruma'],isik:['Light','Işık']});

/* ---------- more to make ---------- */
[['c_sepet','Fish trap','Balık sepeti',{odun:20,lif:15,kabuk:1},'sepet',['balikci',3]],['c_tutsu','Smoker','Tütsü dolabı',{tas:20,odun:30,kil:5},'tutsu',['balikci',5]],['c_fici','Aging barrel','Bekletme fıçısı',{sertodun:10,demir:1,recine:4},'fici',['ciftci',8]],['c_kahve','Coffee pot','Kahve cezvesi',{bakir:2,kil:4},'cezve',['orman',4]],['c_heykel','Stone goose','Taş kaz',{tas:60,mermer:3},'heykel',['maden',6]],['c_kavanoz','Firefly jar','Ateşböceği kavanozu',{kuvars:1,spor:3,lif:10},'kavanoz',['orman',6]]
].forEach(a=>{const[id,en,tr,need,ob,w]=a;CRAFT[id]={id,need,w,k:1};add(id,en,tr,'esya',30,0,['obj',ob,0],{obj:ob,ov:0})});
add('fume','Smoked','Füme','imal',80,26,['fish','#a8602a']);
MACH.tutsu={fuel:'odun',f:i=>i.c==='balik'&&!i.leg?['fume:'+i.id,1,300]:null};
MACH.fici={f:i=>(i.q||0)<3&&(['peynir','kecipeynir','pekmez','bal','tereyag'].includes(i.id)||/^(tursu|recel):/.test(i.id))?[i.id+'~'+((i.q||0)+1),1,4320]:null};
MACH.cezve={in:{kahve:[1,'turkkahve',20],cay:[1,'demlicay',20],papatya:[2,'papatyac',20],kusburnu:[2,'ihlamur',30]}};
/* ---------- furniture from Yaren: id,en,tr,price,object,variant,width,kind(f flat, w wall) ---------- */
const FURN=[['m_masa','Table','Masa',600,'table',0,2],['m_masa2','Blue table','Mavi örtülü masa',600,'table',1,2],['m_sandalye','Chair','Sandalye',250,'chair',0,1],['m_tabure','Stool','Tabure',120,'stool',0,1],['m_sedir','Red divan','Kırmızı sedir',1400,'sedir',0,3],['m_sedir2','Teal divan','Mavi sedir',1400,'sedir',1,3],['m_sedir3','Purple divan','Mor sedir',1400,'sedir',2,3],['m_kitap','Bookshelf','Kitaplık',900,'shelf',1,2],['m_raf','Jar shelf','Kavanoz rafı',800,'shelf',2,2],['m_bitki','House plant','Ev bitkisi',300,'plant',0,1],['m_hali','Red carpet','Kırmızı halı',1200,'carpet',0,3,'f'],['m_hali2','Blue carpet','Mavi halı',1200,'carpet',1,3,'f'],['m_hali3','Rose carpet','Gül halı',1200,'carpet',2,3,'f'],['m_hali4','Earth carpet','Toprak halı',1200,'carpet',3,3,'f'],['m_kilim','Hanging kilim','Duvar kilimi',700,'kilim',0,1,'w'],['m_kilim2','Green kilim','Yeşil kilim',700,'kilim',1,1,'w'],['m_tablo','Portrait','Portre',400,'picture',0,1,'w'],['m_tablo2','Landscape','Manzara',400,'picture',1,1,'w'],['m_saat','Wall clock','Duvar saati',850,'wallclock',0,1,'w'],['m_akvaryum','Fish tank','Akvaryum',2200,'akvaryum',0,2],['m_soba','Tiled stove','Çinili soba',3000,'cini',0,2]];
FURN.forEach(a=>add(a[0],a[1],a[2],'esya',a[3]>>2,0,['obj',a[4],a[5]],{obj:a[4],ov:a[5],w:a[6],fk:a[7]||'',buy:a[3],furn:1}));

/* ---------- fruit trees, animals ---------- */
Object.assign(FRT,{kayisi:['#f0a040','#b86a20'],seftali:['#f0907a','#b8503a'],ayva:['#e8d040','#a89020']});
for(const[k,q]of Object.entries({kayisi:['Apricot','Kayısı','1',90,36,950],seftali:['Peach','Şeftali','1',120,40,1150],ayva:['Quince','Ayva','2',105,30,1000]})){TREES[k]=q;OB['f_'+k]=fruitTree(k);add(k,q[0],q[1],'meyve',q[3],q[4],['round',FRT[k][0]]);add('f_'+k,q[0]+' sapling',q[1]+' fidanı','fidan',q[5]>>2,0,['sapling','#5a9a45'],{buy:q[5],tree:k})}
[['mandasut','Buffalo milk','Manda sütü',240,36,['milk','#fffbea']],['angora','Rabbit wool','Tavşan yünü',220,0,['wool','#e8dcd0']]].forEach(a=>add(a[0],a[1],a[2],'hayvan',a[3],a[4],a[5]));
[['kaymak','Clotted cream','Kaymak',420,48,['butter','#fff6d8']],['papatyac','Chamomile tea','Papatya çayı',90,45,['glass','#f0d860','#ffffff']]].forEach(a=>add(a[0],a[1],a[2],'imal',a[3],a[4],a[5]));
MACH.yayik.in.mandasut=[1,'kaymak',150];MACH.peynir.in.mandasut=[1,'peynir~1',220];MACH.tezgah.in.angora=[1,'kumas~1',240];
ANIM.tavsan={n:['Rabbit','Tavşan'],h:'kumes',p:1800,out:'angora',ev:4};ANIM.manda={n:['Buffalo','Manda'],h:'ahir',p:5200,out:'mandasut',ev:1};
const animArt0=animArt;animArt=function(k,f,sh){if(k!=='tavsan'&&k!=='manda'&&k!=='esek'&&k!=='kopek'&&k!=='kedi')return animArt0(k,f,sh);
 return made('a'+k+f+(sh||0),()=>{const leg=(p,x,y,h,c)=>p.rect(x,y,2,h,c);let p;
  if(k==='tavsan'){p=P(18,18);const c=ramp5('#d8c4ac');p.ball(7,12,5,3.8,c,{});p.ball(12,10,3,2.8,c,{});p.line(11,8,9,2+f,c[2],2).line(13,8,13,2,c[3],2);p.set(13,9,'#1c1226').ell(2.4,11,1.6,1.6,'#ffffff').rect(4+f,15,4,2,c[1]).rect(10-f,15,3,2,c[3])}
  else if(k==='manda'){p=P(32,25);const c=ramp5('#4a4048');for(const[x,s]of[[8,f],[11,-f],[20,-f],[23,f]])leg(p,x+s,17,6,x===11||x===20?c[0]:c[1]);p.ball(16,13,11,6.4,c,{});p.ball(27,10,4.6,4.4,c,{});p.rect(28,11,4,3,'#8a7a80').set(28,9,'#ffffff').line(24,6,20,3,'#c8bca8',2).line(28,5,31,2,'#c8bca8',2);p.line(5,12,3,18,c[1])}
  else if(k==='esek'){p=P(34,30);const c=ramp5('#8a8088');for(const[x,s]of[[8,f],[11,-f],[20,-f],[23,f]])leg(p,x+s,20,8,x===11||x===20?c[0]:c[1]),p.rect(x+s,27,2,1,'#2a1a24');p.ball(16,16,10.4,5.6,c,{});p.line(23,14,27,8,c[2],5);p.ball(28,8,3.6,3.4,c,{});p.rect(29,9,4,4,'#d8ccc4').set(29,7,'#1c1226');p.line(26,5,25,0,c[1],2).line(29,5,30,0,c[2],2);p.line(5,14,3,21,'#3a3040').line(22,10,26,4,'#3a3040',2);p.rect(11,10,9,4,'#c8483e').hl(11,10,9,'#f2c84a').hl(11,13,9,'#f2c84a')}
  else if(k==='kopek'){p=P(22,18);const c=ramp5('#d8b88a');for(const[x,s]of[[5,f],[7,-f],[12,-f],[14,f]])leg(p,x+s,12,5,x===7||x===12?c[1]:c[2]);p.ball(10,10,6.4,3.4,c,{});p.ball(16,7,3.6,3.2,c,{});p.rect(18,8,3,2,'#4a3830').set(17,6,'#1c1226');p.rect(13,4,2,4,'#4a3830');p.line(4,9,1,4+f*2,c[2],2)}
  else{p=P(20,18);const c=ramp5('#e89a4a');for(const[x,s]of[[5,f],[7,-f],[11,-f],[13,f]])leg(p,x+s,12,5,x===7||x===11?c[1]:c[2]);p.ball(9,11,5.6,3,c,{});p.ball(15,8,3.2,3,c,{});p.poly([[12,6],[13,2],[15,5]],c[2]).poly([[16,5],[18,2],[18,7]],c[3]);p.set(15,8,'#1c1226').set(17,8,'#1c1226');p.line(4,10,2,3+f,c[2],2);for(const x of[6,9,12])p.vl(x,9,3,c[1])}
  p.outline(.6);return p.cv()})};

/* ---------- more fish ---------- */
[['yosun','Moss carp','Yosun sazanı','o','012',6,24,'',3,70,[25,60],'#6a8a4a'],['fenerb','Lantern fish','Fener balığı','o','0123',19,26,'',6,190,[12,28],'#e8d060'],['aynali','Mirror carp','Aynalı sazan','oa','12',8,20,'',5,140,[30,75],'#c8b48a'],['gumus','Silverside','Gümüş balığı','a','0123',6,20,'',2,55,[8,16],'#d8e8f0'],['kuguy','Swan eel','Kuğu yılanı','a','03',18,26,'',7,230,[50,120],'#e8e4d8'],['altinsazan','Golden carp','Altın sazan','a','12',6,12,'',8,380,[35,70],'#f2b82a'],['aybalik','Moonfish','Ay balığı','aoly','0123',22,26,'',7,280,[20,45],'#c8d0f0'],['firtinab','Storm perch','Fırtına levreği','lsoa','0123',6,26,'r',6,175,[25,55],'#4a5a8a'],['yaprakb','Leaf fish','Yaprak balığı','o','2',6,20,'',4,120,[10,20],'#d8702a'],
 ['ormana','Forest Mother','Orman Ana','o','2',18,26,'',10,2600,[120,150],'#3a6a3a',1],['adabek','The Island Keeper','Ada Bekçisi','a','3',6,18,'',10,3200,[130,170],'#b8d0e8',1]
].forEach(a=>{const[id,en,tr,w,s,h0,h1,wt,st,p,cm,col,leg]=a;FISH[id]={id,w,s,h0,h1,wt,st,cm,col,leg};add(id,en,tr,'balik',p,18,['fish',col],{leg})});

/* ---------- more dishes; "radyo" ones are read out on Sundays ---------- */
[['kaymakbal','Cream and honey','Bal kaymak',{kaymak:1,bal:1},['plate','#fff6d8','#e8a02a'],240,820,['hiz',2,8],'radyo'],
['fumecorba','Smoked fish soup','Füme balık çorbası',{'@fume':1,patates:1,pirasa:1},['soup','#e8d8b0','#a8602a'],190,430,['balikci',2,8],'tuna'],
['mantarc','Mushroom soup','Mantar çorbası',{kanlica:2,'@milk':1},['soup','#d8c0a0','#c88a4a'],150,340,['orman',2,6],'gulizar'],
['otlup','Wild greens pie','Otlu pide',{un:1,isirgan:1,peynir:1},['pide','#d8b060','#4f8f4a'],160,400,['orman',1,8],'gulizar'],
['ayvat','Baked quince','Ayva tatlısı',{ayva:2,seker:1,kaymak:1},['plate','#d8503a','#fff6d8'],220,860,['sans',2,8],'sidika'],
['seftalik','Peach cobbler','Şeftalili kek',{seftali:2,un:1,'@egg':1,seker:1},['cake','#f0a07a','#fff0c0'],190,560,0,'elif'],
['kayisid','Stuffed apricots','Kaymaklı kayısı',{kayisi:3,ceviz:1,seker:1},['balls','#f0a040','#fff6d8'],170,540,['hiz',1,8],'radyo'],
['midyet','Mussel fritters','Midye tava',{midye:3,un:1,sarimsak:1},['fritter','#d8a050','#5a6a8a'],160,300,['balikci',1,8],'radyo'],
['zeytins','Olive bread','Zeytinli ekmek',{un:2,zeytin:2,yesilsogan:1},['bread','#b88a4a','#5a6a34'],180,420,['ciftci',2,6],'radyo'],
['kestaneh','Chestnut sweet','Kestane şekeri',{kestane:3,seker:2},['balls','#8a4a2a','#e8c8a0'],150,430,['orman',2,6],'radyo'],
['misirk','Corn bread','Mısır ekmeği',{misir:2,tereyag:1,yogurt:1},['bread','#f0c040','#fff0a0'],190,520,['madenci',2,6],'bekir'],
['safranp','Saffron rice','Safranlı pilav',{pirinc:2,safran:1,tereyag:1},['rice','#f0c030','#e0502a'],260,1050,['sans',3,8],'radyo'],
['kapamat','Forest stew','Orman güveci',{kuzugobegi:1,patates:1,havuc:1,kekik:1},['pot','#a8703a','#7ab04a'],200,480,['orman',3,8],'gulizar']
].forEach(a=>{const[id,en,tr,need,ic,e,p,b,w]=a;DISH[id]={id,need,b,w};add(id,en,tr,'yemek',p,e,ic,{b})});
ANYN['@fume']=['Any smoked fish','Füme balık'];ANYI['@fume']='fume';ANYN['@mineral']=['Any gem','Değerli taş'];ANYI['@mineral']='ametist';ANYN['@bul']=['Any old find','Eski eser'];ANYI['@bul']='testi';

/* ---------- paths chosen at skill 5 and 10 ---------- */
const PROF={
ciftci:[[['Field hand','Tarlacı'],['Crops sell for 10% more','Ürünler %10 pahalı satılır']],[['Animal friend','Hayvan dostu'],['Eggs, milk and wool sell for 25% more','Yumurta, süt ve yün %25 pahalı satılır']],[['Maker','Zanaatkâr'],['Preserves, cheese and cloth sell for 40% more','Turşu, peynir ve kumaş %40 pahalı satılır']],[['Generous soil','Bereketli toprak'],['One in four harvests is double','Her dört hasattan biri iki kat gelir']]],
maden:[[['Vein finder','Damarcı'],['One more ore from every vein','Her damardan bir cevher fazla']],[['Stone reader','Taş okuyan'],['Gems come out twice as often in pairs','Değerli taşlar sık sık çift çıkar']],[['Bar dealer','Külçeci'],['Bars sell for 50% more','Külçeler %50 pahalı satılır']],[['Deep breath','Derin soluk'],['Mining costs half the energy','Kazmak yarı enerji harcar']]],
orman:[[['Gatherer','Toplayıcı'],['One in four wild finds is double','Dört yabani ottan biri çift gelir']],[['Woodcutter','Oduncu'],['Half as much wood again','Odun yarısı kadar fazla gelir']],[['Herbalist','Otacı'],['Wild things are always top quality','Yabaniler hep en iyi kalite']],[['Oak hand','Meşeci'],['Any tree can give hardwood','Her ağaçtan kereste çıkabilir']]],
balikci:[[['Angler','Oltacı'],['Fish sell for 25% more','Balık %25 pahalı satılır']],[['Trapper','Sepetçi'],['Traps need no bait','Sepet yem istemez']],[['Legend hunter','Efsane avcısı'],['Rare fish bite twice as often','Nadir balık iki kat sık vurur']],[['Treasure hand','Hazineci'],['Twice the treasure on the line','Oltaya iki kat hazine takılır']]],
guc:[[['Striker','Vurucu'],['15% stronger blows','Vuruşlar %15 güçlü']],[['Like a rock','Kaya gibi'],['25 more health','25 can fazla']],[['Sharp eye','Keskin göz'],['One blow in five counts double','Beş vuruştan biri iki kat']],[['Steady','Sarsılmaz'],['Creatures hurt a third less','Yaratıklar üçte bir az acıtır']]]};
const hasProf=(k,i)=>!!(S&&S.prof&&S.prof[k]&&S.prof[k][i]);

/* ---------- things that stand in the world ---------- */
const PC=(p,x,y,w,h,a)=>{const c=ramp5(a);p.rect(x,y,w,h,c[2]).hl(x,y,w,c[4]).vl(x,y,h,c[3]).vl(x+w-1,y,h,c[1]).hl(x,y+h-1,w,c[0])};
OB.radyo=simple(22,24,p=>{p.rect(4,17,14,4,WOOD[1]).hl(4,17,14,WOOD[3]);PC(p,3,5,16,12,'#a8602a');p.rect(5,8,7,6,'#e8d0a0');for(let y=8;y<14;y+=2)p.hl(5,y,7,'#a8834a');p.ell(15,9,2,2,'#f4ead0').ell(15,13,1.4,1.4,'#f2c84a').line(16,5,20,0,IRON[3])},{ins:1,r:{ay:20}});
OB.isbench=simple(40,34,p=>{p.rect(4,18,4,12,WOOD[1]).rect(32,18,4,12,WOOD[1]);box(p,2,11,36,11,7,WOOD);p.rect(6,3,2,9,WOOD[2]).rect(4,2,6,4,IRON[3]).hl(4,2,6,IRON[4]);p.rect(14,8,10,3,'#e8d0a0').hl(14,8,10,'#fbecca');p.poly([[26,11],[35,6],[36,8],[28,12]],IRON[3]);p.rect(33,5,4,4,WOOD[3]);p.rect(8,24,24,2,WOOD[1])},{ins:1,r:{ay:29},sh:[20,30,17,1.8]});
OB.ayna=(sea,v)=>{const p=P(16,26);p.ell(7.5,12,7,11,'#c89a4a').ell(7.5,12,5.4,9.2,'#a4cfd8').line(4,14,10,6,'#e2f6f2',2).ell(7.5,1.6,2,1.6,'#f2c84a');p.outline(.55);return{p,ax:8,ay:25,wall:1}};
OB.vitrin=simple(34,32,(p,s,v)=>{box(p,2,16,30,14,3,WOOD);p.rect(3,3,28,14,'#a4cfd8');for(let i=0;i<14;i++)p.set(5+i,4+((i*7)%11),'#e2f6f2');p.line(6,14,14,4,'#e2f6f2',2);p.rect(2,2,30,2,WOOD[3]).vl(2,3,14,WOOD[2]).vl(31,3,14,WOOD[1]).vl(16,3,14,WOOD[2]);p.rect(12,20,10,4,'#f4ead0')},{ins:1,r:{ay:28},sh:[17,29,15,1.8]});
OB.akvaryum=simple(34,34,p=>{box(p,3,20,28,12,3,WOOD);p.rect(3,4,28,17,'#4790b2');for(let y=4;y<21;y++)p.hl(3,y,28,mix('#77bcc9','#28557f',(y-4)/17));p.rect(3,18,28,3,'#e0c288');for(const q of[[8,9,'#f08a3a'],[18,12,'#f2d060'],[23,7,'#e05a78']])p.ell(q[0],q[1],2.6,1.6,q[2]).poly([[q[0]+2,q[1]],[q[0]+5,q[1]-2],[q[0]+5,q[1]+2]],q[2]).set(q[0]-1,q[1],'#1c1226');p.line(12,18,11,11,'#5a9a45').line(26,18,27,12,'#72ad48').hl(3,4,28,'#e2f6f2').vl(3,4,17,'#c8e8f0').vl(30,4,17,'#c8e8f0')},{ins:1,r:{ay:30},sh:[17,31,14,1.8]});
OB.cini=simple(30,46,p=>{p.rect(12,0,6,10,IRON[1]);PC(p,5,9,20,32,'#e8f0f4');for(let y=11;y<39;y+=6)for(let x=7;x<23;x+=6)p.rect(x+1,y+1,3,3,'#2a7aa8').set(x+2,y+2,'#f2c84a');p.rect(9,28,12,8,'#1c1226').ell(15,34,4,2,'#f0862e').ell(15,34,2,1.2,'#ffd860').rect(3,40,24,3,STONE[2]).rect(4,7,22,3,'#2a7aa8')},{ins:1,r:{ay:42,lit:[[10,30,10,5]]},sh:[15,43,12,1.8]});
OB.dikis=simple(34,30,p=>{p.rect(5,16,3,11,WOOD[1]).rect(26,16,3,11,WOOD[1]);box(p,2,12,30,7,4,WOOD);p.rect(9,8,4,5,IRON[1]).rect(9,5,14,4,IRON[1]).hl(9,5,14,IRON[3]).rect(21,8,3,5,IRON[1]).ell(9,7,2.4,2.4,'#f2c84a');p.rect(20,12,9,5,'#c84f6a')},{ins:1,r:{ay:26},sh:[17,27,14,1.6]});
OB.kose=simple(18,24,(p,s,v)=>{const c=['#c8483e','#4f7a9a','#6a8a4a'][v%3];p.ball(9,12,6,7,ramp5(c),{});p.rect(6,3,6,3,'#e8d0a0');p.hl(4,12,10,'#f4ead0')},{ins:1,r:{ay:19},sh:[9,20,6,1.5]});
OB.besik=simple(28,28,p=>{p.rect(3,20,22,2,WOOD[1]).line(3,22,6,24,WOOD[0]).line(24,22,21,24,WOOD[0]);box(p,4,9,20,12,3,WOOD);p.rect(6,8,16,6,'#fbf4e6').rect(9,11,13,5,'#e8c878');p.rect(4,3,3,8,WOOD[2]).rect(21,5,3,6,WOOD[2])},{ins:1,r:{ay:23},sh:[14,24,11,1.6]});
OB.kitaplik=OB.shelf;
OB.tezg=simple(36,28,(p,s,v)=>{box(p,2,5,32,20,8,WOOD);const k=v||0;if(k===0){p.ell(10,8,4,2,'#e0a860').ell(20,7,4,2,'#d8904a').ell(28,9,3,1.6,'#e8b458')}else if(k===1){p.rect(6,2,4,7,'#a83a34').rect(12,4,4,5,'#f2c84a').rect(20,3,8,6,IRON[2]).hl(20,3,8,IRON[4])}else if(k===2){p.rect(8,3,10,6,'#c8a878').rect(22,2,3,7,'#5a9ab5').rect(27,3,3,6,'#8ac850')}else{p.rect(7,6,20,3,IRON[3]).rect(10,4,4,3,'#d0804a').rect(18,4,4,3,'#a8b0c0')}},{ins:1,r:{ay:24},sh:[18,25,15,1.6]});
OB.sirabank=simple(28,22,p=>{p.rect(3,6,22,6,WOOD[3]).hl(3,6,22,WOOD[4]).hl(3,11,22,WOOD[1]).rect(5,12,2,7,WOOD[1]).rect(21,12,2,7,WOOD[1]);p.rect(9,5,6,3,'#fdf6ec').rect(17,4,2,3,'#c8483e')},{ins:1,r:{ay:18},sh:[14,19,11,1.4]});
OB.h_ahirk=house({roof:THATCH,w:4,r:30,h:28,wall:'gul',s:31,door:22,dw:20,dh:22,dc:'#6a4a34',ins:6,win:[]});
OB.h_gul=house({roof:THATCH,w:5,r:34,h:28,wall:'yesil',s:33,chim:10,door:32,dc:'#6a3f5a',vine:1,win:[[11,9,'#6a3f5a','#e8604a']]});
OB.silo=simple(38,66,(p,s)=>{for(let y=16;y<61;y++)for(let x=6;x<32;x++){const u=(x-19)/13;p.set(x,y,WOOD[y%9===0?1:u<-.5?3:u<.35?((x%4===0)?2:3):u<.75?2:1])}p.ell(19,60,13,3,WOOD[1]);for(const y of[22,38,54])p.hl(6,y,26,IRON[2]);p.poly([[19,2],[34,18],[4,18]],TILE[2]);for(let y=5;y<18;y++)for(let x=4;x<34;x++)if(p.get(x,y)===C(TILE[2]))p.set(x,y,TILE[(y%4===3)?0:(x+(y>>2)*3)%5===0?1:x<17?3:2]);p.rect(15,48,9,12,WOOD[0]).rect(16,49,7,10,'#d8b850')},{r:{ay:61,top:1},sh:[19,61,16,3]});
OB.dig=(sea,v)=>{const p=P(16,12);for(const q of[[4,8,6,4],[9,3,12,7],[7,5,10,9]])p.line(q[0],q[1],q[2],q[3],'#5a3a30');p.ell(8,7,5,2.6,'#93623c').line(4,6,8,8,'#53352a').line(8,8,12,5,'#53352a').line(8,8,9,11,'#53352a').set(6,4,'#cfa263').set(11,9,'#cfa263');return{p,ax:8,ay:9,flat:1}};
OB.vagon=simple(40,34,p=>{for(let x=2;x<38;x+=6)p.rect(x,28,3,4,WOOD[1]);p.hl(1,28,38,IRON[3]).hl(1,31,38,IRON[1]);p.poly([[5,9],[35,9],[31,24],[9,24]],IRON[2]);p.hl(5,9,30,IRON[4]).hl(6,12,28,IRON[1]).hl(9,23,22,IRON[0]);for(const x of[12,28])p.ell(x,26,3.4,3.4,IRON[1]).ell(x,26,1.4,1.4,IRON[4]);p.ball(15,8,5,3,ramp5('#8a8a94'),{n:.2}).ball(24,8,5,3,ramp5('#d0804a'),{n:.2})},{r:{ay:30},sh:[20,31,17,2]});
OB.heykel=simple(24,38,p=>{p.rect(4,28,16,7,STONE[2]).hl(4,28,16,STONE[4]).hl(4,34,16,STONE[0]);p.ball(11,21,6.6,5.4,STONE,{});p.line(15,19,17,8,STONE[3],3);p.ball(18,7,3,2.8,STONE,{});p.rect(20,7,3,2,STONE[1]).line(5,19,2,16,STONE[2],2)},{r:{ay:34},sh:[12,35,9,2]});
OB.salincak=simple(44,44,p=>{p.line(4,40,12,5,WOOD[1],3).line(20,40,12,5,WOOD[2],2).line(40,40,33,5,WOOD[1],3).line(26,40,33,5,WOOD[2],2).rect(10,3,26,3,WOOD[3]);p.vl(18,6,24,'#e8dcc0').vl(28,6,24,'#e8dcc0').rect(16,30,14,3,'#c8483e').hl(16,30,14,'#f0906a')},{r:{ay:40},sh:[22,40,20,2]});
OB.fener=simple(16,40,(p,s,v)=>{const c=['#e05a4a','#f2c84a','#5a9ab5','#e88aa8'][v%4];p.rect(7,16,2,21,WOOD[1]);p.ell(8,9,5.4,6,c).ell(7,8,3,4,lt(c,.4)).hl(5,3,7,WOOD[1]).hl(5,15,7,WOOD[1]).vl(8,15,4,'#f2c84a')},{r:v=>({ay:36,lit:[[4,5,9,9]]}),sh:[8,37,5,1.6]});
OB.hazine=simple(26,24,(p,s,v)=>{if(v){p.rect(3,3,20,6,WOOD[1]).hl(3,3,20,WOOD[3]).rect(4,8,18,4,'#1c1226');for(const q of[[7,9],[11,8],[15,9],[18,9]])p.ell(q[0],q[1],1.6,1.2,'#f2c84a')}else{p.ball(13,8,10,6,WOOD,{});p.rect(3,8,20,4,WOOD[2])}box(p,3,11,20,10,2,WOOD);p.vl(6,4,17,'#e8b83a').vl(19,4,17,'#e8b83a').rect(11,10,4,5,'#e8b83a').set(12,12,'#1c1226')},{r:{ay:20},sh:[13,21,10,2]});
OB.kardan=simple(26,40,p=>{const W=R('#b3c6e1','#d0def0','#e6eff9','#ffffff','#ffffff');p.ball(13,30,9,8,W,{});p.ball(13,18,6.6,6,W,{});p.ball(13,9,5,4.6,W,{});p.rect(8,3,10,3,'#2a2436').rect(10,0,6,4,'#2a2436').set(11,8,'#1c1226').set(15,8,'#1c1226').line(13,10,18,11,'#f0862e').rect(8,13,10,2,'#c8483e').rect(15,14,2,5,'#c8483e').line(6,18,1,13,WOOD[1]).line(20,18,25,13,WOOD[1])},{r:{ay:37},sh:[13,37,9,2]});
OB.sutun=simple(24,52,(p,s,v)=>{const h=v?22:44,y=50-h;p.rect(3,45,18,4,STONE[3]).hl(3,45,18,STONE[4]);for(let j=y;j<45;j++)for(let x=6;x<18;x++)p.set(x,j,STONE[x%4===1?1:x<10?4:x<15?3:2]);if(!v)p.rect(3,y-3,18,4,STONE[3]).hl(3,y-3,18,STONE[4]);else p.line(6,y,17,y+5,0,3);for(let i=0;i<14;i++)p.rect(6+h2(i,3)*11,y+4+h2(i,4)*h*.8,2,1,PAL[1].tree[2])},{r:{ay:47,top:1},sh:[12,48,10,2.4]});
OB.sepet=simple(24,22,(p,s,v)=>{p.ball(12,12,9,6,THATCH,{ln:.4});for(let x=4;x<21;x+=3)p.vl(x,7,10,WOOD[1]);p.ell(6,12,2.6,3.4,'#2a1a24').line(18,8,22,2,'#e8dcc0')},{r:{ay:18},sh:[12,18,9,1.8]});
OB.tutsu=simple(26,38,p=>{p.rect(9,1,8,6,WOOD[1]);box(p,4,6,18,28,3,WOOD);p.rect(7,13,12,13,'#1c1226');for(const x of[9,13,16])p.vl(x,14,3,'#e8dcc0').ell(x,19,1.4,3,'#c8803a');p.ell(13,30,4,1.8,'#f0862e').ell(13,30,2,1,'#ffd860')},{r:{ay:33},sh:[13,34,10,2]});
OB.fici=simple(24,28,p=>{for(let y=4;y<24;y++){const w=8+Math.sin((y-4)/20*3.14)*2;for(let x=-w;x<w;x++)p.set(12+x,y,WOOD[x<-5?3:x<3?2:1])}p.ell(12,5,8,2.6,WOOD[3]).ell(12,5,6,1.8,WOOD[4]);for(const y of[9,19])p.hl(3,y,18,IRON[2]);p.rect(10,20,4,3,'#c89a4a').rect(11,23,2,2,'#a8702a')},{r:{ay:23},sh:[12,24,9,2]});
OB.cezve=simple(18,20,p=>{p.rect(3,13,12,4,STONE[2]).hl(3,13,12,STONE[4]);p.ell(9,9,4,4,'#c87840').rect(6,5,6,3,'#a85a2a').line(12,6,17,3,WOOD[1],2).hl(6,5,6,'#5a3020').ell(9,14,2.4,1,'#f0862e')},{r:{ay:16},sh:[9,17,6,1.5]});
OB.kavanoz=simple(14,20,p=>{p.rect(4,6,7,10,'#4a7a6a').rect(5,4,5,2,'#c8a060').vl(4,6,10,'#a4cfd8');for(const q of[[6,9],[8,12],[9,8]])p.rect(q[0],q[1],2,2,'#e8ff7a')},{r:{ay:15,lit:[[4,7,7,8]]},sh:[7,16,4,1.3]});
OB.mama=simple(14,10,(p,s,v)=>{p.ell(7,5,5.4,2.8,'#c8483e').ell(7,4,4,1.8,v?'#4790b2':'#7a4a2a')},{r:{ay:7},sh:[7,8,5,1.2]});
OB.direk=simple(30,58,p=>{p.rect(5,4,2,50,WOOD[2]).vl(5,4,50,WOOD[4]).ell(6,3,2,2,'#f2c84a');for(let y=0;y<13;y++)for(let x=0;x<20;x++)p.set(7+x,7+y+Math.sin(x/4)*1.6,y<4?'#8ac850':y<9?'#5a9a45':'#8ac850');p.ell(17,14,2.6,3,'#f5ead2')},{r:{ay:54},sh:[6,54,5,1.6]});
OB.oltayer=simple(20,40,p=>{p.rect(8,8,3,28,WOOD[1]);p.rect(2,5,16,11,WOOD[3]).hl(2,5,16,WOOD[4]).hl(2,15,16,WOOD[1]);p.ell(9,10,4,2.4,'#7fb0c4').poly([[12,10],[16,7],[16,13]],'#5a8fa8')},{r:{ay:35},sh:[9,36,6,1.6]});
OB.sofra=simple(66,34,(p,s,v)=>{p.rect(6,18,4,13,WOOD[1]).rect(56,18,4,13,WOOD[1]);p.rect(2,8,62,13,'#f5ead2').hl(2,8,62,'#ffffff').hl(2,18,62,'#c8483e').hl(2,20,62,'#c9b48e');const cs=['#e8b458','#d8433a','#8ac850','#a8602a','#f2d060','#e88aa8'];for(let i=0;i<7;i++)p.ell(8+i*8.4,12+(i&1)*2,3.4,2,'#e8e0d0').ell(8+i*8.4,11+(i&1)*2,2.4,1.4,cs[(i+v)%6])},{r:{ay:30},sh:[33,31,28,2]});
OB.kumb=OB.wheel;
OB.sicaktas=simple(30,20,(p,s,v)=>{rockShape(p,9,12,7,5,STONE,v+3);rockShape(p,21,11,6,5.5,STONE,v+7)},{r:{ay:16},sh:[15,17,12,2]});
OB.karavan=simple(56,44,p=>{for(const x of[14,42])p.ell(x,36,6,6,WOOD[0]).ell(x,36,4,4,WOOD[2]).ell(x,36,1.6,1.6,IRON[3]);box(p,4,14,48,19,3,ramp5('#3f7a86'));p.ball(28,13,24,9,ramp5('#f0e0bd'),{});p.rect(4,13,48,4,'#c8483e').hl(4,13,48,'#f2c84a');win(p,12,19,{w:9,h:8});p.rect(33,17,11,16,WOOD[1]).rect(34,18,9,15,'#a8443a').set(41,26,'#f2c84a')},{r:{ay:40},sh:[28,41,24,2.6]});

/* ---------- three more creatures under the hill ---------- */
const monArt0=monArt;monArt=function(k,f){if(k<6)return monArt0(k,f);return made('m'+k+f,()=>{const p=P(24,24),eye=(x,y,c)=>p.rect(x,y,2,2,c||'#fff6cc').set(x+1,y+1,'#1c1226');
 if(k===6){const c=R('#3a1c1c','#6a3028','#a04a34','#c8744a','#e8a87a');for(const x of[5,9,13])p.line(x,16,x-3+f*2,21,c[0],1).line(x+1,16,x+f*2,21,c[0]);p.ball(10,14,6.6,4,c,{ln:.4});p.line(4,13,3,6,c[2],2).line(3,6,8,2+f,c[3],2).set(9,2+f,'#f2e070').set(10,3+f,'#f2e070');p.ell(18,13+f,3,2.4,c[3]).ell(18,17-f,3,2.4,c[2]).set(20,13+f,0).set(20,17-f,0);eye(14,12)}
 else if(k===7){const c=R('#4a6a8a','#6a90b0','#94bcd4','#c4e0ec','#f0fbff');p.ball(12,10-f,6.4,7,c,{});for(let i=0;i<6;i++)p.rect(6+i*2,14-f,2,5+((i+f)&1)*3,c[2+(i&1)]);p.rect(6,3-f,12,3,'#c8a03a').hl(5,6-f,14,'#8a6a20').rect(11,3-f,3,2,'#fff6cc');eye(8,9-f,'#1c2a4a');eye(13,9-f,'#1c2a4a')}
 else{const c=R('#3a2a6a','#5a4aa0','#8a7ad8','#b8b0f4','#f0ecff');for(const x of[4,8,15,19])p.line(x,16,x+(x<12?-2:2),21-f,c[0],2);p.ball(12,13,8,5.4,c,{ln:.7});for(const q of[[8,9],[12,7],[16,9]])p.poly([[q[0]-2,q[1]+3],[q[0],q[1]-4],[q[0]+2,q[1]+3]],c[3]);p.ell(3,11+f,3,3,c[3]).ell(21,11-f,3,3,c[2]);eye(9,13);eye(14,13)}
 p.outline(.65);return p.cv()})};
