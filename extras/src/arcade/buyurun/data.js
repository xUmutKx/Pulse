'use strict';
/* Do Come In / Buyurun. What the game is made of: rooms, things, complaints, people, aims. A room's plan is drawn in letters, back wall first:
   S where the worker stands, V where the visitor stands, # furniture, . floor. Its door is in the last row, at column [dr]. */
const ROOMS={
  desk:{n:t('Welcome Desk','Karşılama'),i:t('Everybody starts here.','Herkes buradan başlar.'),c:600,rows:['.S.','###','.V.'],open:1,role:'help',dur:3,col:0xc9b48a,put:[['counter',1,1,0],['bell',1.9,1,0]]},
  gp:{n:t('Look-at-You Room','Bakalım Odası'),i:t('The doctor works out what it is.','Doktor derdin ne olduğunu bulur.'),c:1400,rows:['S#V','...','#.#'],dr:1,role:'doc',dur:5.5,pay:90,col:0x74aa9f,put:[['desk',1,0,1],['plant',0,2,0],['bed',2,2,1]]},
  horn:{n:t('Listening Room','Dinleme Odası'),i:t('A very big horn, for when the doctor is not sure.','Doktor emin değilse: kocaman bir huni.'),c:2200,rows:['S#V','...','#..'],dr:1,role:'doc',dur:7,pay:140,col:0xc5867a,put:[['horn',1,0,0],['shelf',0,2,1]]},
  net:{n:t('Net Room','File Odası'),i:t('Butterflies come out for the big flower.','Kelebekler koca çiçeğe dayanamaz.'),c:2600,rows:['S##V','....','#..#'],dr:1,role:'help',dur:9,pay:430,cures:'fly',col:0xcfa23f,put:[['flower',1.5,0,0],['jars',0,2,0],['plant',3,2,0]]},
  knot:{n:t('Untying Room','Düğüm Çözme'),i:t('One crank, many metres of tongue.','Bir kol, metrelerce dil.'),c:2000,rows:['S#V','...','..#'],dr:0,role:'help',dur:9,pay:380,cures:'knot',col:0x9188bd,put:[['winch',1,0,0],['stool',2,2,0]]},
  air:{n:t('Weather Room','Hava Odası'),i:t('Bellows. Clouds go in the jar.','Körük var. Bulut kavanoza girer.'),c:2400,rows:['S#V','...','#..'],dr:1,role:'doc',dur:9,pay:460,cures:'cloud',col:0x74a2c8,put:[['bellows',1,0,0],['cloudjar',0,2,0]]},
  tub:{n:t('Dunking Room','Daldırma Odası'),i:t('Put out trousers that are on fire.','Tutuşan etek paçayı söndürür.'),c:2800,star:1,rows:['S##V','....','#...'],dr:1,role:'help',dur:8,pay:520,cures:'fire',col:0x5fb0a6,put:[['barrel',1.5,0,0],['towels',0,2,1]]},
  tea:{n:t('Tea Room','Çay Ocağı'),i:t('Workers rest here. Without it they slow down.','Çalışanlar burada dinlenir; yoksa yavaşlarlar.'),c:900,rows:['##.','...','#.#'],dr:1,rest:1,col:0xb07c48,put:[['samovar',0,0,0],['shelf',1,0,0],['stool',0,2,0],['plant',2,2,0]]},
  // things that stand in the hall
  bench:{n:t('Bench','Bank'),i:t('Waiting hurts less sitting down.','Oturunca beklemek kolay.'),c:80,rows:['#'],thing:1,put:[['bench',0,0,0]]},
  plant:{n:t('Plant','Saksı'),i:t('Cheers up whoever waits near it.','Yanında bekleyeni neşelendirir.'),c:60,rows:['#'],thing:1,put:[['plant',0,0,0]]},
  kettle:{n:t('Tea Stand','Çay Tezgâhı'),i:t('Visitors buy tea and grow patient.','Ziyaretçi çay alır, sabrı artar.'),c:350,rows:['#'],thing:1,put:[['samovar',0,0,0]]},
  bin:{n:t('Bin','Çöp Kutusu'),i:t('Less litter around it.','Çevresi temiz kalır.'),c:40,rows:['#'],thing:1,put:[['bin',0,0,0]]}};
for(const k in ROOMS){const r=ROOMS[k];r.k=k;r.w=r.rows[0].length;r.d=r.rows.length}
/* Sayings, taken at their word. */
const ILLS={
  fly:{n:t('Butterflies in the Stomach','Karnında Kelebekler'),d:t('Nine of them. They are getting ideas.','Dokuz tane. Giderek cesaretleniyorlar.'),c:'#d9912a'},
  knot:{n:t('Tongue-Tied','Dili Düğümlü'),d:t('A neat bow. Nobody knows who tied it.','Düzgün bir fiyonk. Kim bağladı, bilen yok.'),c:'#c0453a'},
  cloud:{n:t('Head in the Clouds','Başı Bulutlarda'),d:t('Light rain is expected around the ears.','Kulak çevresinde hafif yağış bekleniyor.'),c:'#4f86b5'},
  fire:{n:t('Trousers on Fire','Etekleri Tutuşmuş'),d:t('Started during a small lie, spread during the big one.','Telaşla başladı, koştukça büyüdü.'),c:'#e0662a',star:1}};
const cureOf=i=>Object.keys(ROOMS).find(k=>ROOMS[k].cures===i);
const ROLES={doc:{n:t('Doctor','Doktor'),d:t('Look-at-You, Listening and Weather rooms','Bakalım, Dinleme ve Hava odaları'),pay:210,col:0xf4f0e6,hat:'band'},
  help:{n:t('Helper','Yardımcı'),d:t('The desk and the hands-on cures','Karşılama ve el işi tedaviler'),pay:130,col:0x3f9a8e,hat:'cap'},
  care:{n:t('Caretaker','Hademe'),d:t('Sweeps, and looks after the plants','Süpürür, saksılara bakar'),pay:90,col:0x54698f,hat:'flat'}};
const TRAITS=[['fast',t('Quick hands','Eli çabuk')],['slow',t('Takes their time','Ağırkanlı')],['kind',t('Good company','Güler yüzlü')],['tire',t('Lives on tea','Çaysız duramaz')],['tough',t('Never tires','Yorulmak bilmez')],['neat',t('Hums while working','Mırıldanarak çalışır')]];
const NAMES=TR?['Nuriye','Cemal','Feride','Tahsin','Şükran','Rıfat','Müjgan','Sabri','Neriman','Kâzım','Belgin','Orhan','Hacer','Yavuz','Perihan','Nazmi','Türkan','İlhami','Sevim','Bedri','Aysel','Fikret','Gülten','Hulusi']
  :['Winnie','Albert','Mabel','Otis','Dora','Hugo','Petra','Cecil','Olive','Barney','Ines','Walter','Greta','Felix','Agnes','Rufus','Nora','Edgar','Pearl','Stanley','Hilda','Morris','Ivy','Gus'];
const LAST=TR?['Çivi','Tahta','Makas','Tutkal','Kibrit','Cetvel','Mukavva','Talaş','Zımba','Kurdele','Düğme','Makara']:['Dowel','Plank','Glue','Matchwood','Ruler','Cardwell','Shaving','Staple','Ribbon','Button','Bobbin','Notch'];
const STARS=[{a:[['cured',10],['rep',50]],g:2500},{a:[['cured',35],['kinds',6],['rep',60]],g:5000},{a:[['cured',90],['money',30000],['rep',75]],g:10000}];
const AIMN={cured:t('people cured','kişi iyileşti'),rep:t('good name','itibar'),kinds:t('kinds of room','çeşit oda'),money:t('in the till','kasada')};
/* The five houses. Only the first can be played so far. */
const HOUSES=[['hosp',t('Hospital','Hastane'),1],['camp',t('Campus','Kampüs')],['muse',t('Museum','Müze')],['ship',t('Ship','Gemi')],['hotel',t('Hotel','Otel')]];
