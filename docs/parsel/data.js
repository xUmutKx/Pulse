/* Block & Parcel: what there is to build, and its words. */
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e;
/* Zones. cap: who lives or works there at each level; pw: power (water is the same); v: how many pictures. */
const ZONE={
  r:{n:t('Homes','Konut'),col:'#e3b23c',ink:'#8a5e14',cost:10,cap:[0,6,34,260],pw:[0,1,4,22],v:[0,15,12,3],lv:[t('Empty plot','Boş parsel'),t('House','Ev'),t('Apartments','Apartman'),t('Tower block','Kule blok')]},
  c:{n:t('Shops','Ticaret'),col:'#d8604f',ink:'#8c2420',cost:12,cap:[0,6,28,190],pw:[0,1,5,26],v:[0,10,8,3],lv:[t('Empty plot','Boş parsel'),t('Shop','Dükkân'),t('Offices','İş hanı'),t('Business tower','Plaza')]},
  i:{n:t('Works','Sanayi'),col:'#9675bd',ink:'#54397c',cost:12,cap:[0,10,90],pw:[0,3,16],v:[0,4,3],lv:[t('Empty plot','Boş parsel'),t('Workshop','Atölye'),t('Factory','Fabrika')]}};
/* What the town hall builds. pw and wt: what it gives; nice: how much it lifts the land around it, r how far; dirt: what it does to the air. at: people needed first. */
const THING={
  wind:{n:t('Wind turbine','Rüzgâr türbini'),s:1,cost:1100,keep:10,pw:24,pic:'wind0',g:'pw',d:t('Power for about 20 houses. Clean.','Yaklaşık 20 eve elektrik. Temiz.')},
  solar:{n:t('Solar field','Güneş tarlası'),s:1,cost:1500,keep:3,pw:16,pic:'solar',g:'pw',at:80,d:t('Little power, almost no upkeep.','Az elektrik, gideri yok denecek kadar az.')},
  coal:{n:t('Coal plant','Termik santral'),s:2,cost:8500,keep:110,pw:280,pic:'coal',g:'pw',at:250,dirt:30,r:9,d:t('A lot of power, and smoke for blocks around.','Bol elektrik, çevresine duman.')},
  pump:{n:t('Water pump','Su pompası'),s:1,cost:800,keep:8,wt:50,shore:1,pic:'pump',g:'wt',d:t('Must stand beside water.','Su kenarında durmalı.')},
  tank:{n:t('Water tower','Su kulesi'),s:1,cost:900,keep:12,wt:22,pic:'tank',g:'wt',d:t('Less water, but stands anywhere.','Daha az su verir, her yere kurulur.')},
  sewage:{n:t('Sewage works','Arıtma tesisi'),s:2,cost:2600,keep:26,sw:140,dirt:10,r:5,pic:'sewage',g:'sw',at:60,d:t('Takes what the drains carry. Apartments and works need it.','Kanalizasyonun getirdiğini arıtır. Apartman ve sanayi ister.')},
  gasw:{n:t('Gas works','Doğalgaz istasyonu'),s:2,cost:4200,keep:34,gs:160,dirt:6,r:4,pic:'gasw',g:'gs',at:250,d:t('Gas for heating. Tower blocks and factories need it.','Isınma için gaz. Kule blok ve fabrika ister.')},
  fire:{n:t('Fire station','İtfaiye'),s:2,cost:2400,keep:28,care:'fire',r:11,pic:'fire',g:'sv',at:100,d:t('Puts out fires within its reach. Without it, fires spread.','Menzilindeki yangını söndürür. Yoksa yangın çıkar.')},
  police:{n:t('Police post','Karakol'),s:1,cost:1500,keep:20,care:'police',r:9,pic:'police',g:'sv',at:150,d:t('Within its reach shops do better and people feel safe.','Menzilinde dükkânlar iyi iş yapar, halk güvende hisseder.')},
  clinic:{n:t('Clinic','Sağlık ocağı'),s:2,cost:3000,keep:30,care:'health',r:10,pic:'clinic',g:'sv',at:200,d:t('Tower blocks want one nearby. People are happier.','Kule bloklar yakınında ister. Halk daha mutlu.')},
  school:{n:t('School','Okul'),s:2,cost:2800,keep:26,care:'edu',r:10,nice:6,pic:'school',g:'sv',at:180,d:t('Lifts land value; tower blocks and offices want one nearby.','Arsa değerini artırır; kule blok ve plaza yakınında ister.')},
  plaza:{n:t('Town square','Meydan'),s:2,cost:900,keep:6,nice:18,r:6,pic:'plaza',g:'pk',at:60,d:t('Paving, a fountain, benches. Shops around it do well.','Taş döşeme, çeşme, bank. Çevresindeki dükkânlar iyi iş yapar.')},
  pier:{n:t('Pier','İskele'),s:1,cost:300,keep:2,nice:9,r:4,wet:1,pic:'pier',g:'pk',d:t('Boats tie up here. Goes on water, beside the shore.','Kayıklar buraya bağlanır. Suya, kıyının yanına kurulur.')},
  park0:{n:t('Fountain garden','Havuzlu bahçe'),s:1,cost:220,keep:3,nice:13,r:4,pic:'park0',g:'pk',d:t('Lifts the value of the land around it.','Çevresindeki arsanın değerini artırır.')},
  park1:{n:t('Playground','Çocuk parkı'),s:1,cost:180,keep:2,nice:10,r:4,pic:'park1',g:'pk',d:t('Lifts the value of the land around it.','Çevresindeki arsanın değerini artırır.')},
  park2:{n:t('Grove','Koruluk'),s:1,cost:120,keep:1,nice:8,r:3,pic:'park2',g:'pk',d:t('Trees and a bench. Cleans the air a little.','Ağaç ve bir bank. Havayı biraz temizler.')},
  bigpark:{n:t('City park','Kent parkı'),s:2,cost:1400,keep:10,nice:26,r:7,pic:'bigpark',g:'pk',at:150,d:t('A lake, a bandstand, and dear land all around.','Gölet, çardak ve çevresinde değerli arsa.')},
  hall:{n:t('Town hall','Belediye'),s:2,cost:3000,keep:25,nice:16,r:7,one:1,pic:'hall',g:'pk',at:400,d:t('One to a city. Its people are prouder: homes fill faster.','Şehirde bir tane. Konutlar daha hızlı dolar.')}};
/* How big a place is called. */
const RANK=[[0,t('Empty sheet','Boş pafta')],[1,t('Hamlet','Mezra')],[80,t('Village','Köy')],[250,t('Small town','Kasaba')],[600,t('Town','İlçe')],[1500,t('City','Şehir')],[4000,t('Big city','Büyükşehir')]];
const NAMES=TR?['Çınaraltı','Yenipafta','Kavakdere','Taşköprü Yakası','Elmabahçe','Kuzeyova','Ilıcapınar','Güneşli Yaka']:['Planewood','Newsheet','Poplar Creek','Stonebridge Bank','Appleyard','Northmeadow','Warmspring','Sunny Bank'];
/* The words of the plugins on the shelf, in Turkish. */
const PTR={'wishing_well.kt101':['Dilek kuyusu','Çok eski bir kuyu. Belki hâlâ dilek tutuyordur.'],'village.kt101':['Köy kulübeleri','Küçük kulübeler. Yalnız süs.'],'castle_ruins.kt101':['Kale kalıntısı','Çok eskiden yapılmış taş bir kule.'],'pond.kt101':['Gölcük','Küçük, sığ bir gölcük.'],'picnicsml.kt101':['Piknik çardağı','Halkın öğle yemeğini yiyeceği güzel bir yer.'],'dam.kt101':['Hidroelektrik baraj','Suyun gücüyle elektrik üretir. Suya kurulur.'],'flower.kt101':['Çiçekler','Yeşile biraz renk kat.']};
