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
  wc:{n:t('Toilets','Tuvalet'),i:t('Nobody needs a worker for this.','Bunun için çalışan gerekmez.'),c:900,rows:['#V.','...','#..'],dr:1,self:1,dur:5,col:0x6f9fb0,put:[['loo',0,0,0],['sink',0,2,1]]},
  shop:{n:t('Get Well Shop','Geçmiş Olsun Dükkânı'),i:t('The cured buy something on the way out.','İyileşen çıkarken bir şey alır.'),c:1500,star:1,rows:['S#V','...','#.#'],dr:1,role:'help',dur:3,pay:70,col:0xc77f9a,put:[['till',1,0,0],['toys',0,2,0],['shelf',2,2,0]]},
  study:{n:t('Study','Ders Odası'),i:t('Workers with nothing to do get better here.','Boş kalan çalışan burada beceri kazanır.'),c:1600,star:1,rows:['##.','...','#.#'],dr:1,learn:1,col:0x6d8f5a,put:[['board',.5,0,0],['globe',0,2,0],['stool',2,2,0]]},
  sock:{n:t('Sock Oven','Patik Fırını'),i:t('Thaws the feet, then knits round them.','Ayağı çözer, üstüne patik örer.'),c:2500,star:1,rows:['S#V','...','#..'],dr:1,role:'help',dur:8,pay:480,cures:'ice',col:0xc98a5a,put:[['oven',1,0,0],['yarn',0,2,0]]},
  hush:{n:t('Quiet Room','Sessizlik Odası'),i:t('Two cushions the size of sheep.','Koyun kadar iki yastık.'),c:2700,star:1,rows:['S#V','...','..#'],dr:0,role:'doc',dur:9,pay:540,cures:'ring',col:0x7f86a8,put:[['cushions',1,0,0],['plant',2,2,0]]},
  view:{n:t('Far View Room','Uzak Manzara'),i:t('A hill to look at until the eyes go round again.','Gözler yuvarlanana kadar bakılacak bir tepe.'),c:3000,star:2,rows:['S##V','....','#...'],dr:2,role:'help',dur:9,pay:600,cures:'tv',col:0x7fa86a,put:[['vista',1.5,0,0],['stool',0,2,0]]},
  nose:{n:t('Nose Workshop','Burun Tornası'),i:t('Takes noses down a size. Or four.','Burnu bir boy küçültür. Ya da dört.'),c:3200,star:2,rows:['S#V','...','#.#'],dr:1,role:'doc',dur:10,pay:640,cures:'nose',col:0xa88458,put:[['lathe',1,0,0],['jars',0,2,0],['plant',2,2,0]]},
  lid:{n:t('Lid Room','Kapak Odası'),i:t('Presses the top back on. Count to ten.','Tepeyi yerine oturtur. Ona kadar say.'),c:3200,star:2,rows:['S#V','...','#..'],dr:1,role:'help',dur:8,pay:640,cures:'top',col:0xb56a5c,put:[['press',1,0,0],['cloudjar',0,2,0]]},
  tick:{n:t('Tickle Room','Gıdık Odası'),i:t('Forty feathers on a wheel. No stone stands it.','Çarkta kırk tüy. Taş olsa dayanmaz.'),c:3800,star:3,rows:['S#V','...','..#'],dr:0,role:'help',dur:9,pay:780,cures:'stone',col:0xb99ac4,put:[['feathers',1,0,0],['stool',2,2,0]]},
  rinse:{n:t('Rinsing Room','Durulama Odası'),i:t('Cold water, a brush, and no hurry.','Soğuk su, bir fırça, acele yok.'),c:3800,star:3,rows:['S#V','...','#..'],dr:1,role:'doc',dur:10,pay:780,cures:'pickle',col:0x8fae4e,put:[['shower',1,0,0],['barrelet',0,2,0]]},
  // things that stand in the hall
  bench:{n:t('Bench','Bank'),i:t('Waiting hurts less sitting down.','Oturunca beklemek kolay.'),c:80,rows:['#'],thing:1,put:[['bench',0,0,0]]},
  plant:{n:t('Plant','Saksı'),i:t('Cheers up whoever waits near it.','Yanında bekleyeni neşelendirir.'),c:60,rows:['#'],thing:1,put:[['plant',0,0,0]]},
  kettle:{n:t('Tea Stand','Çay Tezgâhı'),i:t('Visitors buy tea and grow patient.','Ziyaretçi çay alır, sabrı artar.'),c:350,rows:['#'],thing:1,put:[['samovar',0,0,0]]},
  bin:{n:t('Bin','Çöp Kutusu'),i:t('Less litter around it.','Çevresi temiz kalır.'),c:40,rows:['#'],thing:1,put:[['bin',0,0,0]]}};
/* Decorations: [id, English, Turkish, price, calm (waiting near it hurts less), looks (beauty, and quality inside a room), where: 0 floor, 1 rug, 2 wall, star]. A few also do something of their own (DO). */
const DECO=[['armchair','Armchair','Koltuk',180,0,3,0],['palm','Palm','Palmiye',140,2,3,0],['cactus','Cactus','Kaktüs',50,.5,1.5,0],['roses','Rose Box','Gül Saksısı',110,1.5,3,0],['bonsai','Little Old Tree','Minik İhtiyar Ağaç',260,2,5,0,1],
  ['lamp','Floor Lamp','Ayaklı Lamba',120,1,2.5,0],['tank','Fish Tank','Akvaryum',420,4,6,0],['fount','Fountain','Fıskiye',900,5,10,0,1],['clock','Tall Clock','Boy Saati',380,-.5,6,0],['gram','Gramophone','Gramofon',460,4,5,0,1],['piano','Piano That Plays Itself','Kendi Çalan Piyano',1400,7,10,0,2],
  ['books','Magazine Table','Dergi Sehpası',130,2.5,1.5,0],['horse','Rocking Horse','Sallanan At',240,3,4,0],['statue','Wooden Founder','Tahta Kurucu',800,0,12,0,1],['cage','Bird Cage','Kuş Kafesi',300,3,4,0],['globe','Globe','Küre',220,1,4,0],['stove','Stove','Soba',340,3,3,0],
  ['tavla','Backgammon Table','Tavla Masası',280,4,3,0],['scope','Telescope','Teleskop',520,2,6,0,2],['screen','Folding Screen','Paravan',160,.5,3,0],['coats','Coat Stand','Askılık',70,.5,1.5,0],['gum','Gumball Machine','Sakız Makinesi',260,1.5,3,0,1],['rocket','Model Rocket','Maket Roket',650,2,8,0,2],['bear','Giant Bear','Kocaman Ayı',700,5,7,0,3],['ship2','Ship on a Stand','Kaideli Gemi',600,1,9,0,2],
  ['rug','Red Rug','Kırmızı Halı',60,.3,1.5,1],['kilim','Kilim','Kilim',120,.5,3,1],['round','Round Rug','Yuvarlak Halı',80,.3,2,1],['moss','Moss Mat','Yosun Hasır',90,.6,2,1],['stars','Star Rug','Yıldızlı Halı',150,.5,3.500,1,1],
  ['paint','Sea Painting','Deniz Tablosu',150,1,4,2],['poster','Eye Chart','Göz Tablosu',40,0,1.500,2],['wclock','Wall Clock','Duvar Saati',90,-.3,2,2],['mirror','Mirror','Ayna',160,.5,3,2],['sconce','Wall Lamp','Aplik',100,.8,2.500,2],['flags','Bunting','Flama',60,.5,2.500,2],['wreath','Wreath','Çelenk',90,.5,3,2],['heads','Paper Deer','Kâğıt Geyik',320,.5,7,2,1],['fern','Hanging Fern','Asma Eğreltiotu',120,1.500,3,2],['medal','Framed Diploma','Çerçeveli Diploma',200,0,4.500,2]];
const DO={gum:t('Sells gum for a few coins.','Birkaç kuruşa sakız satar.'),clock:t('Lovely, but it reminds people how long they wait.','Güzel, ama ne kadar beklendiğini hatırlatır.'),wclock:t('Handy, and a little cruel.','İşe yarar, biraz da acımasız.'),stove:t('Everybody gathers round it.','Herkes etrafına toplanır.')};
for(const[k,e,u,c,calm,look,where,star]of DECO)ROOMS[k]={n:t(e,u),c,calm,look,rows:[where?'.':'#'],thing:1,deco:1,flat:where===1,wall:where===2,star,put:[[k,0,0,0]],i:DO[k]||(calm>=2?t('Calms whoever waits near it.','Yanında bekleyeni sakinleştirir.'):t('Makes the place lovelier.','Ortalığı güzelleştirir.'))};
ROOMS.armchair.seat=ROOMS.bench.seat=1;ROOMS.plant.calm=1.5;ROOMS.plant.look=2;ROOMS.plant.deco=1;ROOMS.kettle.calm=2;ROOMS.kettle.look=1;ROOMS.bench.look=.3;
/* Parts a floor can have beside its middle: [x, z, wide, deep]. */
const LAND={l:[0,8,6,12],r:[24,8,6,12],b:[6,0,18,8],bl:[0,0,6,8],br:[24,0,6,8]};
/* The hospitals, each in a country of its own: what people there come with (more with every star), the shape of the floor, and what is different about the place. [need] stars open it. */
const REGS={
  town:{n:t('Old Town','Eski Mahalle'),d:t('A quiet street and a small floor. A good place to learn.','Sakin bir sokak, küçük bir kat. Öğrenmek için birebir.'),need:0,money:14000,land:[],ills:[['fly','knot','cloud'],['fire'],['ring']],mat:[0x1f6654,0x3c8a74,0x63ab92],prop:'trees',
    stars:[[['cured',10],['rep',50]],[['cured',35],['kinds',7],['look',20]],[['cured',80],['rep',75],['look',35]]]},
  port:{n:t('Harbour','Liman'),d:t('The ferry brings everybody at once. Then nobody, then everybody.','Vapur herkesi birden getirir. Sonra kimse, sonra yine herkes.'),need:1,money:16000,land:['r'],ills:[['cloud','knot','ice'],['ring'],['pickle']],wave:1,mat:[0x1d5a7c,0x3f86a8,0x7fbdd6],prop:'light',
    stars:[[['cured',15],['rep',50]],[['cured',50],['kinds',8],['look',25]],[['cured',110],['money',30000],['rep',75]]]},
  snow:{n:t('Snow Plateau','Karlı Yayla'),d:t('Cold floor. People wait badly away from a stove.','Yer buz gibi. Sobadan uzakta bekleyen çabuk sıkılır.'),need:3,money:18000,land:['b'],ills:[['ice','fly','stone'],['cloud'],['top']],cold:1,mat:[0xa9bcc6,0xc6d6dd,0xeaf3f6],prop:'pines',
    stars:[[['cured',18],['rep',55]],[['cured',60],['kinds',9],['look',30]],[['cured',130],['rep',80],['look',50]]]},
  film:{n:t('Film Lot','Film Platosu'),d:t('Everybody is somebody. They pay for beauty and storm out without it.','Herkes ünlü. Güzelliğe para verir, çirkinse çeker gider.'),need:5,money:20000,land:['l','r'],ills:[['tv','nose','top'],['knot'],['ring','fire']],vain:1,mat:[0x4a3350,0x6d4f74,0xa884ae],prop:'set',
    stars:[[['cured',20],['look',35]],[['cured',70],['kinds',10],['rep',65]],[['cured',150],['look',65],['money',45000]]]},
  sand:{n:t('Desert Fair','Çöl Panayırı'),d:t('Hot. Workers tire twice as fast, and water calms everybody.','Çok sıcak. Çalışan iki kat çabuk yorulur, su herkesi yatıştırır.'),need:8,money:22000,land:['l','b','bl'],ills:[['pickle','stone','fire'],['nose'],['tv','top']],hot:1,mat:[0xb98a4a,0xd0a566,0xecd09a],prop:'tents',
    stars:[[['cured',25],['rep',55]],[['cured',80],['kinds',11],['look',40]],[['cured',180],['rep',85],['look',60]]]}};
const WARM={stove:3,samovar:1,kettle:2,sock:0},WET={tank:2,fount:3};
for(const k in ROOMS){const r=ROOMS[k];r.k=k;r.w=r.rows[0].length;r.d=r.rows.length}
/* Sayings, taken at their word. */
const ILLS={
  fly:{n:t('Butterflies in the Stomach','Karnında Kelebekler'),d:t('Nine of them. They are getting ideas.','Dokuz tane. Giderek cesaretleniyorlar.'),c:'#d9912a'},
  knot:{n:t('Tongue-Tied','Dili Düğümlü'),d:t('A neat bow. Nobody knows who tied it.','Düzgün bir fiyonk. Kim bağladı, bilen yok.'),c:'#c0453a'},
  cloud:{n:t('Head in the Clouds','Başı Bulutlarda'),d:t('Light rain is expected around the ears.','Kulak çevresinde hafif yağış bekleniyor.'),c:'#4f86b5'},
  ice:{n:t('Cold Feet','Ayağı Buz Kesmiş'),d:t('Frozen solid a minute before a big decision.','Büyük karardan bir dakika önce donmuş.'),c:'#3f9ec4',star:1},
  ring:{n:t('Ringing Ears','Kulakları Çınlıyor'),d:t('Somebody is talking about them. Loudly.','Biri arkasından konuşuyor. Hem de bağırarak.'),c:'#b8862b',star:1},
  tv:{n:t('Square Eyes','Gözü Ekran Olmuş'),d:t('Just one more episode, for nine days.','Son bir bölüm daha. Dokuz gündür.'),c:'#5a6a86',star:2},
  nose:{n:t('Nose in the Air','Burnu Büyümüş'),d:t('Cannot see who they are talking to.','Kiminle konuştuğunu göremiyor.'),c:'#c9795a',star:2},
  top:{n:t('Blew Their Top','Tepesi Atmış'),d:t('The lid is somewhere in the car park.','Kapağı otoparkta bir yerde.'),c:'#b8402f',star:2},
  stone:{n:t('Petrified','Taş Kesilmiş'),d:t('Saw the bill of another hospital.','Başka hastanenin faturasını görmüş.'),c:'#7d7a74',star:3},
  pickle:{n:t('In a Pickle','Turşusu Çıkmış'),d:t('Three weeks of overtime in brine.','Üç hafta mesai, salamura.'),c:'#7c9a2e',star:3},
  fire:{n:t('Trousers on Fire','Etekleri Tutuşmuş'),d:t('Started during a small lie, spread during the big one.','Telaşla başladı, koştukça büyüdü.'),c:'#e0662a',star:1}};
const cureOf=i=>Object.keys(ROOMS).find(k=>ROOMS[k].cures===i);
const ROLES={doc:{n:t('Doctor','Doktor'),d:t('Look-at-You, Listening and Weather rooms','Bakalım, Dinleme ve Hava odaları'),pay:210,col:0xf4f0e6,hat:'band'},
  help:{n:t('Helper','Yardımcı'),d:t('The desk and the hands-on cures','Karşılama ve el işi tedaviler'),pay:130,col:0x3f9a8e,hat:'cap'},
  care:{n:t('Caretaker','Hademe'),d:t('Sweeps, and looks after the plants','Süpürür, saksılara bakar'),pay:90,col:0x54698f,hat:'flat'}};
ROLES.insp={n:t('Inspector','Müfettiş'),pay:0,col:0x4f4a58,hat:'bowler',odd:1};
const TRAITS=[['fast',t('Quick hands','Eli çabuk')],['slow',t('Takes their time','Ağırkanlı')],['kind',t('Good company','Güler yüzlü')],['tire',t('Lives on tea','Çaysız duramaz')],['tough',t('Never tires','Yorulmak bilmez')],['neat',t('Hums while working','Mırıldanarak çalışır')]];
const NAMES=TR?['Nuriye','Cemal','Feride','Tahsin','Şükran','Rıfat','Müjgan','Sabri','Neriman','Kâzım','Belgin','Orhan','Hacer','Yavuz','Perihan','Nazmi','Türkan','İlhami','Sevim','Bedri','Aysel','Fikret','Gülten','Hulusi']
  :['Winnie','Albert','Mabel','Otis','Dora','Hugo','Petra','Cecil','Olive','Barney','Ines','Walter','Greta','Felix','Agnes','Rufus','Nora','Edgar','Pearl','Stanley','Hilda','Morris','Ivy','Gus'];
const LAST=TR?['Çivi','Tahta','Makas','Tutkal','Kibrit','Cetvel','Mukavva','Talaş','Zımba','Kurdele','Düğme','Makara']:['Dowel','Plank','Glue','Matchwood','Ruler','Cardwell','Shaving','Staple','Ribbon','Button','Bobbin','Notch'];
const AIMS_X={};/* goals that life.js brings */
const PRIZE=[2500,6000,12000];
const AIMN={cured:t('people cured','kişi iyileşti'),rep:t('good name','itibar'),kinds:t('kinds of room','çeşit oda'),money:t('in the till','kasada'),look:t('beauty','güzellik')};
/* The five kinds of house. Only the first can be played so far. */
const HOUSES=[['hosp',t('Hospital','Hastane'),1],['camp',t('Campus','Kampüs')],['muse',t('Museum','Müze')],['ship',t('Ship','Gemi')],['hotel',t('Hotel','Otel')]];
