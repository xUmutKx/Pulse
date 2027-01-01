/* Goods, charms, pests and waves. Weapons: c cells, f family, w weight, d damage, cd seconds, r reach, $ price. Grades multiply. */
const GR={d:[1,1.55,2.4,3.8],cd:[1,.93,.86,.78],m:[1,1.5,2.100,3],$:[1,2.100,4.300,8.500],col:['#8d7a66','#4f8a55','#3f6bb0','#d09a2c'],name:[t('Plain','Sade'),t('Fine','İyi'),t('Master','Usta işi'),t('Heirloom','Yadigâr')]};
const FAM={point:{n:t('Point','Sivri'),col:'#b9c4cf'},blunt:{n:t('Blunt','Ağır'),col:'#c98a4c'},powder:{n:t('Powder','Barut'),col:'#e2663a'},odd:{n:t('Odd','Tuhaf'),col:'#4aa3b8'},charm:{n:t('Charm','Uğur'),col:'#e8ad3c'}};
const I=[[0,0]],V2=[[0,0],[0,1]],V3=[[0,0],[0,1],[0,2]],SQ=[[0,0],[1,0],[0,1],[1,1]];
const WARE={
  sling:{n:t('Slingshot','Sapan'),c:V2,f:'blunt',w:1,d:7,cd:.78,r:270,$:12,a:'shot',sp:430,say:t('Pelts the nearest pest.','En yakındaki haşereye taş atar.')},
  pin:{n:t('Rolling pin','Oklava'),c:V3,f:'blunt',w:3,d:13,cd:1.15,r:82,$:15,a:'arc',kb:210,say:t('A wide swing that sends them flying.','Geniş bir savuruş, önündekini uçurur.')},
  needles:{n:t('Knitting needles','Örgü şişi'),c:V3,f:'point',w:1,d:8,cd:1.05,r:320,$:17,a:'shot',sp:560,n2:2,spread:.13,pierce:3,say:t('Two needles that go through a whole row.','Bir sırayı delip geçen iki şiş.')},
  shears:{n:t('Shears','Makas'),c:SQ,f:'point',w:3,d:30,cd:1.25,r:125,$:21,a:'lunge',say:t('Darts out, snips hard, comes back.','Fırlar, sertçe keser, geri döner.')},
  spindle:{n:t('Spindle','Kirman'),c:V2,f:'point',w:1,d:5,cd:.34,r:74,$:16,a:'orbit',say:t('Spins round you all the time.','Durmadan çevrende döner.')},
  pan:{n:t('Copper pan','Bakır tava'),c:SQ,f:'blunt',w:4,d:15,cd:1.55,r:235,$:20,a:'boom',sp:330,say:t('Flies out and comes back, hitting twice.','Gider, döner, iki kez vurur.')},
  mill:{n:t('Pepper mill','Karabiber değirmeni'),c:V2,f:'powder',w:1,d:3.2,cd:.72,r:112,$:15,a:'cone',say:t('A short hot cloud. What it touches keeps burning.','Kısa, acı bir bulut. Değdiği yanmaya devam eder.')},
  cracker:{n:t('Firecracker','Çatapat'),c:I,f:'powder',w:1,d:16,cd:1.9,r:250,$:14,a:'lob',R:62,say:t('Lobbed into the thick of them.','En kalabalık yere atılır.')},
  blunder:{n:t('Blunderbuss','Karabina'),c:[[0,0],[0,1],[0,2],[1,2]],f:'powder',w:4,d:7,cd:1.5,r:190,$:23,a:'shot',sp:520,n2:6,spread:.16,pierce:1,life:.4,say:t('Six pellets at close range.','Yakından altı saçma.')},
  bell:{n:t('Goat bell','Keçi çanı'),c:I,f:'odd',w:1,d:5,cd:1.7,r:96,$:12,a:'ring',kb:150,say:t('A ring of sound pushes everything back.','Ses halkası her şeyi geri iter.')},
  bead:{n:t('Blue bead','Mavi boncuk'),c:I,f:'odd',w:1,d:21,cd:1.8,r:330,$:18,a:'beam',say:t('Stares at the toughest one, in a straight line.','En dayanıklısına dik dik bakar, dümdüz.')},
  brolly:{n:t('Umbrella','Şemsiye'),c:[[0,0],[1,0],[2,0],[1,1]],f:'odd',w:2,d:6,cd:2.3,r:260,$:21,a:'drill',sp:95,say:t('Twirls slowly through the crowd.','Kalabalığın içinden döne döne geçer.')},
  // charms do nothing alone: they help what touches them
  whet:{n:t('Whetstone','Bileği taşı'),c:V2,f:'charm',w:1,$:11,ch:1,v:25,say:t('Touching weapons: +{v}% damage.','Değdiği silahlar: +%{v} hasar.')},
  oil:{n:t('Oil bottle','Yağ şişesi'),c:I,f:'charm',w:1,$:11,ch:1,v:18,say:t('Touching weapons: {v}% quicker.','Değdiği silahlar: %{v} daha hızlı.')},
  shoe:{n:t('Horseshoe','Nal'),c:I,f:'charm',w:1,$:10,ch:1,v:15,say:t('Touching weapons: +{v}% chance to hit double.','Değdiği silahlar: +%{v} çift vurma şansı.')},
  spool:{n:t('Spool','Makara'),c:I,f:'charm',w:1,$:11,ch:1,v:22,say:t('Touching weapons: +{v}% reach, shots go through one more.','Değdiği silahlar: +%{v} menzil, atışlar birini daha deler.')},
  plume:{n:t('Feather','Tüy'),c:I,f:'charm',w:0,$:8,ch:1,v:0,say:t('Touching goods weigh nothing.','Değdiği eşyanın ağırlığı kalmaz.')},
  tea:{n:t('Glass of tea','Bir bardak çay'),c:I,f:'charm',w:1,$:13,ch:1,v:1,say:t('Heals {v} every 4 seconds. Needs no neighbour.','4 saniyede bir {v} can verir. Komşu istemez.')}};
for(const k in WARE)WARE[k].id=k;
const ARMS=Object.keys(WARE).filter(k=>!WARE[k].ch),CHARMS=Object.keys(WARE).filter(k=>WARE[k].ch);
const PEST={moth:{n:t('Moth','Güve'),hp:9,sp:64,r:13,dm:3,b:1},larva:{n:t('Larva','Kurtçuk'),hp:26,sp:34,r:15,dm:5,b:2},fish:{n:t('Silverfish','Gümüşçün'),hp:8,sp:128,r:11,dm:2,b:1},beetle:{n:t('Carpet beetle','Halı böceği'),hp:24,sp:44,r:15,dm:5,b:2},weevil:{n:t('Weevil','Hortumlu böcek'),hp:19,sp:52,r:14,dm:3,b:2},queen:{n:t('The Mother Moth','Ana Güve'),hp:1900,sp:58,r:46,dm:8,b:40}};
// [seconds, seconds between comings, how many at once, who (weights)]
const WAVES=[[22,1.5,2,{moth:1}],[26,1.5,3,{moth:5,larva:2}],[28,1.45,3,{moth:4,larva:2,fish:3}],[32,1.4,4,{moth:4,fish:2,larva:2,beetle:2}],[34,1.35,4,{moth:3,larva:2,beetle:2,weevil:2}],[38,1.25,5,{moth:4,fish:4,beetle:2,weevil:2}],[42,1.2,6,{moth:3,larva:3,fish:3,beetle:3,weevil:2}],[0,2.2,3,{moth:4,larva:1,fish:2}]];
const HARD=[{hp:.78,dm:.7},{hp:1,dm:1},{hp:1.32,dm:1.35}];
