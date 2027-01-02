package com.umutk.pulse.extras.gamehub

import com.umutk.pulse.tr

/** What each web game is, in a line or two, for its page and the store: folder | English | Turkish. */
internal object GameTexts {
    private const val LINES = """
ismarlama|A tailor who can wear anyone's clothes, one waterside house, five ways to finish the order|Herkesin kıyafetini giyebilen bir terzi, bir yalı, siparişi bitirmenin beş yolu
kose|Eighteen little contests for up to eight, each with one control.|Sekiz kişiye kadar, herkese tek kumandayla on sekiz küçük yarış.
tuzbiber|A salt shaker and a pepper shaker run the galley of a ferry.|Bir tuzluk ile bir biberlik vapurun mutfağını çekip çevirir.
hane|Lift the roof off a house and look after the life inside.|Evin çatısını kaldır, içindeki hayata göz kulak ol.
kirinti|Start on a scrap of land, gather, make, and raise new islands from the sea.|Bir avuç toprakta başla, topla, yap, denizden yeni adalar kaldır.
adres|Three winter days on the street, a brush, and a card with an empty line.|Sokakta üç kış günü, bir fırça ve adres satırı boş bir kimlik.
pijama|Empty pyjamas blown across the rooftops. Hold on, climb, swing.|Rüzgârın çatılara savurduğu içi boş bir pijama. Tutun, tırman, sallan.
pelte|A slime farm you walk: pull jellies in, feed them, sell their beads.|İçinde gezdiğin slime çiftliği: pelteleri topla, besle, boncuklarını sat.
parsel|Draw the plan, colour the plots, and a city stands up out of the paper.|Planı çiz, parselleri boya; şehir kâğıttan ayağa kalksın.
maya|A pinch of dough swallows whatever is smaller, keeps warm and outgrows the kitchen.|Bir tutam hamur kendinden küçüğü yutar, ısınır, mutfağa sığmaz olur.
bardak|Pour tea, hold the perfect red, and let a table with one glass grow into ferries, hills and lighthouses.|Çay doldur, tavşan kanını tuttur; tek bardaklık masa vapurlara, yamaçlara, fenerlere büyüsün.
leke|One drop of living ink. Stain every land before they blot it dry.|Bir damla canlı mürekkep. Kurutulmadan her yeri lekele.
tenekeay|A wind-up toy builds a yard on a moon of tin, deck by deck.|Kurmalı bir oyuncak, teneke bir ayda güverte güverte büyüyen bir avlu kurar.
sahte|The exhibits walk at night, and one of them is a fake.|Eserler gece yürür; içlerinden biri sahte.
acikisik|Night work orders: switch off the lights somebody left on, and mind what lives on them.|Gece iş emirleri: birinin açık bıraktığı ışıkları söndür, ışıkla beslenene dikkat et.
nar|Cross the same roofs in two nights, three hundred years apart.|Aynı çatıları üç yüz yıl arayla iki gecede aş.
kilim|A walker goes round a loop of road by themselves. You weave the world beside it, and a village between walks.|Yolcu halka yolda kendi yürür, kendi dövüşür. Sen yolun çevresini ve aradaki köyü dokursun.
sonada|Parachute in, fill your bag and be the last one standing. Flags and team fights too, on foot or in tanks, flat or 3D.|Paraşütle in, çantanı doldur, sona kal. Bayrak ve takım savaşı da var; yaya ya da tankla, 2D ya da 3D.
zemheri|Keep a town warm round one great samovar, then walk its streets.|Dev bir semaverin çevresinde şehri sıcak tut, sonra sokaklarında yürü.
kirkgece|Post your crews, take any of them by hand, and hold the gate for forty nights.|Erlerini yerleştir, istediğini kendin yönet, kapıyı kırk gece tut.
hatta|Take the emergency calls of a real city and send help in time. First stage.|Gerçek bir şehrin acil çağrılarını aç, yardımı vaktinde gönder. İlk aşama.
damdan|Everyone puts one thing on the rooftops. Then everyone has to run across them.|Herkes dama bir şey koyar, sonra herkes oradan koşarak geçer.
brinewell|Read the rock, steer the drill, bring the oil home by ship.|Kayayı oku, matkabı yönet, petrolü gemiyle eve getir.
tuzbulteni|A radio with no plug says what comes tonight. You have twelve hours.|Fişi çekili radyo bu akşam ne geleceğini söylüyor. On iki saatin var.
moloz|Everything breaks. Find what carries the building and take it away.|Her şey kırılır. Binayı taşıyanı bul, onu çek al.
kibrit|Matchbox labels duel over three dark streets, and the wind moves the light ones.|Kibrit kutusu etiketleri üç karanlık sokakta düello eder, hafifleri rüzgâr taşır.
ilmek|A village of embroidered cards: lay one on another and see what they make.|Nakışlı kartlardan bir köy: birini ötekinin üstüne koy, ne çıkacağını gör.
gecegunduz|Build a tower floor by floor, and let it so that somebody is always awake.|Kat kat bir kule kur, odaları öyle kirala ki her saat biri uyanık olsun.
dizgi|Push the words on a printer's sheet and the rules change with them.|Matbaa sayfasındaki kelimeleri it, kurallar da onlarla değişsin.
kirkyama|Two armies of wobbly rag dolls fight on a quilt until the stuffing flies.|Sallanan bez bebeklerden iki ordu, yorganın üstünde pamukları uçuşana dek savaşır.
avuc|Make a world in your palm, let twenty-four peoples build realms and go to war, then walk it as any one of them|Avucunda bir dünya kur, yirmi dört halk ülke kursun, savaşsın; sonra içinden birinin arkasına geçip yürü
aksamcani|Ride out, build, and ring the bell before the Hush comes. Nine lands, from a campfire to a city of light.|Sür, kur ve suskunlar gelmeden çanı çal. Ocakbaşından ışık şehrine dokuz ülke.
sayim|A prison break planned between two counts.|İki sayım arasına sığan bir hapisten kaçış.
nightrush|3D night street racing: nine cars, five tracks, a grand prix, a garage, nitro and a cockpit view.|3B gece sokak yarışı: dokuz araba, beş pist, şampiyona, garaj, nitro ve kokpit görünüşü.
kutualay|Lead wind-up tin soldiers under the bed: pick one of two cards, close ranks, blow Grandfather Dust away.|Kurmalı teneke askerleri yatağın altından geçir: iki karttan birini seç, safları sıklaştır, Toz Dede'yi dağıt.
komurkemik|Dig below while your men hold the camp above. 64 elements, 13 lands, 50 nights.|Sen aşağıda kaz, adamların yukarıda kampı tutsun. 64 element, 13 bölge, 50 gece.
kabukada|Wash up on an island and teach the crabs to run it with you.|Bir adaya vur, yengeçlere iş öğret, adayı birlikte kur.
heybe|A felt pedlar, waves of moths, and a bag where the layout is the weapon.|Keçeden bir çerçi, dalga dalga güve ve yerleşimi silah olan bir heybe.
dikentepe|Hedgehogs, jam and a copter against the runaway balloons of the fair.|Kaçan panayır balonlarına karşı kirpiler, reçel ve bir kopter.
buyurun|Build a hospital wing by wing: draw the rooms, run the wards, fly out for patients. Eight places, each with its own rules.|Hastaneyi blok blok kur: odaları çiz, servisleri yönet, hastaya helikopterle uç. Sekiz yer, her birinin kendi kuralı.
aktarma|Streets for the cars, lines for the metro, one town on paper.|Arabalara sokak, metroya hat, kâğıt üstünde tek şehir.
ridgerun|Race one rival down a grass ridge between sea cliffs.|Deniz yarlarının arasındaki çimenli sırttan bir rakiple aşağı yarış.
dustwake|First-person freeride down a desert mesa: three lines, tricks, replays.|Çöl dağından aşağı, kendi gözünden serbest iniş: üç yol, hareketler, tekrar.
cotacero|First-person city downhill through the stairs, roofs and alleys of Valparaíso.|Valparaíso’nun merdivenlerinden, çatılarından, dar sokaklarından şehir inişi.
batak|The Turkish card game of tricks round a 3D table. Bid for the round, name the trump and take what you promised.|3B masada klasik batak: ihaleye gir, kozu söyle, dediğin kadar el al.
bughunt|A 3D shooter in an old greenhouse farm. The grow lamps made more than the crops big.|Eski bir sera çiftliğinde 3B nişancı oyunu. Lambalar yalnız ekini büyütmemiş.
dama|Turkish draughts on a carved 3D board, with a diagonal game too.|Oyma 3B tahtada Türk daması; çapraz kurallı oyun da var.
deeplantern|A dive in a small submarine. Air, hull and light are all you have.|Küçük bir denizaltıyla dalış. Elinde yalnız hava, gövde ve ışık var.
dosyalar|Ten murder files: read the papers, compare what people said and name the one who did it.|On cinayet dosyası: belgeleri oku, ifadeleri karşılaştır, suçluyu bul.
dusk|A flock of starlings at dusk, and you are the wind that leads it.|Alacakaranlıkta bir sığırcık sürüsü; sen onu yönlendiren rüzgârsın.
dustrally|3D rally racing with long slides, from the red desert to the snow.|Kızıl çölden kara uzanan, bol kaymalı 3B ralli.
emberpass|A 3D tower defence on three mountain roads, with towers that grow.|Üç dağ yolunda 3B kule savunması; kuleler geliştikçe güçlenir.
erlik|Fight your way up out of the underworld with six weapons and the gifts of the old gods.|Altı silah ve eski tanrıların armağanlarıyla yeraltından yukarı savaşarak çık.
fisek|A duel of nerves over a pump gun loaded with paint and blanks. Count, bluff, keep your lamps lit.|Boya ve boş fişekle dolu tüfekte sinir savaşı. Say, blöf yap, lambalarını söndürme.
gecit|31 winter days in a border booth. Compare papers, faces and seals, then stamp or refuse.|Sınır kulübesinde 31 kış günü. Belgeyi, yüzü, mührü karşılaştır; damgala ya da geri çevir.
gridkeeper|Wire an island together and keep supply and demand level.|Bir adanın elektriğini kur, üretimle tüketimi dengede tut.
hileli|Backgammon with crooked dice, run after run.|Hileli zarlarla, her seferinde baştan kurulan tavla.
hokey|A fast puck on a cushion of air, against the house or a friend on the same screen.|Hava masasında hızlı bir disk; bilgisayara ya da aynı ekranda arkadaşına karşı.
hollowkeep|A dungeon seen from above, with new halls on every floor.|Yukarıdan görünen bir zindan; her katta yeni salonlar.
hookline|Swing a courier over a city at dusk on a single rope.|Tek bir halatla akşam vakti şehrin üstünde sallanan kurye.
iksir|Run a potion house in a small town: grind herbs, stir the cauldron and find what each customer needs.|Küçük bir kasabada iksirhane işlet: ot öğüt, kazanı karıştır, müşterinin aradığını bul.
yuzyil|A co-op riddle game: the same rooms in 2027 and 2127, two players and a radio.|İki kişilik bulmaca oyunu: aynı odalar 2027’de ve 2127’de, iki oyuncu ve bir telsiz.
incehava|A precise climb of a high mountain in detailed pixel art.|Ayrıntılı piksel çizimle, yüksek bir dağa titiz bir tırmanış.
kandil|Climb a tower of Anatolian tales with a lamp and a deck that grows.|Elinde kandil ve büyüyen bir desteyle Anadolu masallarının kulesine tırman.
karakoc|Run a camp of paper animals by day, take the bell back from old spirits by night.|Gündüz kâğıt hayvanların kampını yönet, gece çanı eski ruhlardan geri al.
katmer|A card game of points and folds: make a hand, watch it counted, and fill the table with lucky charms that bend the rules.|Puan ve kat üzerine bir kart oyunu: elini kur, sayılışını izle, kuralları büken uğurlarla masayı doldur.
koliler|A calm game about moving house: unpack ten homes over thirty-five years, thing by thing.|Taşınma üzerine sakin bir oyun: otuz beş yılda on ev, eşya eşya yerleştirilir.
kovanalti|A hand-drawn world of 170 rooms under an old honeycomb, and one little bee.|Eski bir peteğin altında elle çizilmiş 170 oda ve küçük bir arı.
koztac|A role-playing adventure with painted miniatures and a twenty-sided die.|Boyalı minyatürler ve yirmi yüzlü zarla bir rol yapma macerası.
kurbaga|Frogs leap onto the leaves of a tree that rocks on a pond. Do not shake it.|Gölette sallanan ağacın yapraklarına zıplayan kurbağalar. Ağacı sallama.
langirt|Table football with eight rods, against the house or a friend on the same screen.|Sekiz çubuklu langırt; bilgisayara ya da aynı ekranda arkadaşına karşı.
lastspoon|A quick colour and number card game. The first empty hand wins.|Renk ve sayı üzerine hızlı bir kart oyunu. Eli ilk biten kazanır.
lufer|Dive by day, run a fish house by night.|Gündüz dal, gece balık lokantasını işlet.
mumpayi|Cards by candlelight in a snowed-in village room. Move the light, see what is hidden.|Karla kapanmış bir köy odasında mum ışığında kartlar. Işığı oynat, saklananı gör.
oba|Gather, build and go through four ages with your villagers.|Köylülerinle topla, kur ve dört çağdan geç.
ocak|Every fire has gone out but one. Carry its ember through the night.|Biri dışında bütün ateşler sönmüş. O közü gecenin içinden taşı.
bilardo|Pool on a full table: eight-ball and nine-ball, spin, a bot with three levels, two on one phone, online.|Gerçek masada bilardo: 8 top ve 9 top, falso, üç seviyeli bot, tek telefonda iki kişi, çevrim içi.
pasyans|Klondike with deals that can be won, FreeCell and Spider, with undo and hints.|Kazanılabilen dağıtımlarla Klondike, FreeCell ve Örümcek; geri alma ve ipucu var.
minigolf|Nine holes between the books on the floor, nine more in neon; up to four players.|Yerde kitapların arasında dokuz çukur, neonda dokuz çukur daha; dört kişiye kadar.
okey|Plain Okey: fourteen tiles, seven pairs or sets, counted down from 20, alone or in pairs.|Düz Okey: on dört taş, per ya da yedi çift, 20’den geriye, tek ya da eşli.
okey101|101 Okey round a 3D table with full rules.|3B masada, tam kurallarıyla 101 Okey.
pisti|The coffee house card game round a 3D table. Take the pile with its own rank.|3B masada kahvehane klasiği. Yeri kendi eşiyle topla.
reddome|A colony on Mars: power, water, air and food in balance.|Mars'ta bir koloni: elektrik, su, hava ve yiyeceği dengede tut.
salon|A warm room to walk about in, with every game on its shelves and a neon library behind the door.|İçinde gezilen sıcak bir oda: bütün oyunlar raflarda, kapının ardında neon bir kütüphane.
satranc|Chess on a 3D board, seven carved styles in thirteen materials.|3B tahtada satranç: yedi oyma takım, on üç malzeme.
sisalti|A small trawler, five island waters, 110 fish and a fog to be home before.|Küçük bir tekne, beş ada suyu, 110 balık ve bastırmadan eve dönülecek bir sis.
skymarble|Roll a glass marble along gardens that hang in the evening sky.|Akşam göğünde asılı bahçelerde cam bir bilye yuvarla.
sogutlu|A pixel farm: fields, animals, a village, a mine and a mill gone quiet.|Piksel çiftlik: tarla, hayvanlar, köy, maden ve susmuş bir değirmen.
sonperde|A shadow play that starts again every night, with a patchwork puppet that fights.|Her gece yeniden başlayan bir gölge oyunu ve dövüşen yamalı bir kukla.
tabya|Every foe shows where it will strike. Three clockwork machines on an eight by eight board.|Her düşman nereye vuracağını gösterir. Sekize sekiz tahtada üç kurmalı makine.
tapu|Buy the quarters of a real city, build, bid and trade, and outlast your neighbours.|Gerçek bir şehrin semtlerini al, kur, açık artırmaya gir, takas yap, rakiplerini geç.
tavla|Backgammon on an inlaid 3D board, with the classic game and others.|Kakma 3B tahtada tavla; klasik oyun ve başka çeşitleri.
tepsi|Sugar, tea and teapots go on a tray that rocks. The rim pays most.|Sallanan tepsiye şeker, çay ve demlik koy. En çok kenar kazandırır.
tidelands|A turn-based war on islands where the sea opens and closes the roads.|Denizin yolları açıp kapattığı adalarda sıra tabanlı savaş.
tombala|Ninety little barrels in a bag, up to three cards each, two to twelve players.|Torbada doksan taş, kişi başı üç karta kadar, iki ile on iki oyuncu.
understone|Real-time strategy with ants. You never command one: you lay scents.|Karıncalarla gerçek zamanlı strateji. Emir vermezsin, koku bırakırsın.
yasak|Tell your team the word without the five that are locked.|Kilitli beş kelimeyi söylemeden takımına kelimeyi anlat.
yedikat|Dig, build and fight through seven layers of the earth. New lands every time.|Yerin yedi katında kaz, kur ve savaş. Her seferinde yeni bir dünya.
yirmibir|The card game of 21 at a 3D table, for points only.|3B masada 21; yalnız puanına.
yumurcak|120 creatures of our own to find, catch, raise and lead into battle.|Bul, yakala, büyüt ve savaştır: 120 özgün yaratık.
alleyknights|A raccoon with a bin lid runs the pests out of the alley, night after night.|Çöp kapağını kalkan yapan bir rakun her gece sokağını haşerelerden temizler.
anteater|Drag a sticky tongue along the ant trails. Every ant in one lick counts for more.|Yapışkan dilini karınca yollarında gezdir. Tek yalayışta ne çok karınca, o çok puan.
patika|Ride a mountain bike down seven mountains: 56 trails, five bikes, bells and night rides.|Dağ bisikletiyle yedi dağdan aşağı: 56 patika, beş bisiklet, çanlar ve gece sürüşü.
appalachianeagle|Fly as an eagle over wide mountains, riding the morning thermals.|Sabahın sıcak havasına binip geniş dağların üstünde kartal gibi uç.
aquarium|Look after axolotls in a 3D tank and watch them from every side.|3B bir akvaryumda aksolotllara bak, onları her yandan izle.
ashgrove|A first-person horror campaign of seven nights in a vampire's graveyard.|Bir vampirin mezarlığında yedi gecelik birinci şahıs korku oyunu.
backyardopen|Mini golf in one back yard: eighteen holes, alone or two on one screen.|Tek bahçede mini golf: on sekiz delik, tek başına ya da aynı ekranda iki kişi.
barncount|A counting game for little kids: slide the right number of animals into the barn.|Küçükler için sayı sayma: doğru sayıda hayvanı ahıra sürükle.
beatfeet|A neon rhythm game: glowing notes fall down four columns.|Neon ritim oyunu: ışıklı notalar dört sütundan düşer.
blackout|A squirrel agent, a quiet street and a well-guarded bird feeder.|Ajan bir sincap, sessiz bir sokak ve iyi korunan bir kuş yemliği.
blindfire|Artillery in the dark: fire at a rival you cannot see and upgrade.|Karanlıkta top atışı: göremediğin rakibe ateş et, silahını geliştir.
blockvale|A block-building world of hills, deserts, caves and floating islands.|Tepeler, çöller, mağaralar ve uçan adalarla bloklardan kurulu bir dünya.
brambleandbrew|Run a candlelit apothecary: read the request, mix, brew and bottle.|Mum ışığında bir aktar: isteği oku, karıştır, kaynat, şişele.
bramblebear|Roam a forest valley as a bear: fish, nap and steal picnic baskets.|Orman vadisinde ayı ol: balık tut, kestir, piknik sepeti çal.
broadside|Galleon against galleon on the open sea. Every hit changes the fight.|Açık denizde kalyona karşı kalyon. Her isabet savaşı değiştirir.
buccaneer|Put to sea, take ships and bring the loot home to share.|Denize açıl, gemi ele geçir, ganimeti eve getirip paylaş.
carnival|Balloon darts, milk bottles, ring toss and more. Win tickets for prizes.|Balon patlatma, şişe devirme, halka atma ve daha fazlası. Bilet kazan, ödül al.
cartastrophe|Rocket shopping carts in a car park. Shove the others into things.|Otoparkta roketli alışveriş arabaları. Ötekileri bir yerlere çarptır.
castledefense|Send archers and swordsmen down four roads and hold the castle.|Dört yola okçu ve kılıççı sür, kaleyi ayakta tut.
chimeracounter|Read each customer's riddle and build the beast from parts.|Müşterinin bilmecesini çöz, yaratığı parçalardan kur.
critterpuzzles|100 animal jigsaw puzzles for kids, easy to hard.|Çocuklar için kolaydan zora 100 hayvan yapbozu.
dailybrain|Three new brain puzzles every day: estimate, logic grid, number pattern.|Her gün üç yeni zekâ sorusu: tahmin, mantık karesi, sayı örüntüsü.
deckvolution|A card battler where how a creature wins decides what it becomes.|Yaratığın nasıl kazandığı, neye dönüşeceğini belirler: kartlı savaş.
deeprail|A runaway mine cart in the dark. It drives, you aim and light the way.|Karanlıkta kontrolden çıkmış maden arabası. O gider, sen nişan alıp yolu aydınlatırsın.
dicebag|A dice roller for tabletop games: every die, bonuses, saved rolls.|Masa oyunları için zar atıcı: her tür zar, eklemeler, kayıtlı atışlar.
doorbusters|Sale morning: push your cart through the crowd and reach the checkout in time.|İndirim sabahı: arabanla kalabalığı yar, süre bitmeden kasaya yetiş.
dustdevil|Attack helicopter missions across a deep desert.|Uçsuz bucaksız çölde saldırı helikopteri görevleri.
emberwatch|Hold the watchtower through the night. Light burns the shadows.|Gözetleme kulesini gece boyu koru. Işık gölgeleri yakar.
empirerush|Raise a clan from cave dwellers through three ages and beat your rival.|Bir kabileyi mağaradan üç çağ boyunca büyüt, rakibini yen.
firstlight|A painted morning hunt: pick a place and wait for the woods to wake.|Resim gibi bir sabah avı: yerini seç, ormanın uyanmasını bekle.
flockfortress|Build a fort, hide your bell and launch exploding sheep by turns.|Kaleni kur, çanını sakla, sırayla patlayan koyun fırlat.
floodwaterrun|Steer a dugout canoe down a river in flood, between the rocks, and hunt and fish on the way.|Taşmış nehirde kütük kanoyla kayaların arasından geç, yolda avlan ve balık tut.
floppybird|A flat, tired bird with weak wings, and pipes that explode.|Yamyassı, yorgun bir kuş, güçsüz kanatlar ve patlayan borular.
gamenight|Chess, checkers, four in a row, reversi, tic-tac-toe and mancala.|Satranç, dama, dörtlü sıra, reversi, XOX ve mangala.
gecko|Tap a bug to lick it up. Be quick, and never lick a wasp.|Böceğe dokun, dilini uzat. Hızlı ol, yaban arısını yalama.
ghostshift|A hotel lift, a tape recorder and echoes of yourself to solve rooms with.|Bir otel asansörü, bir kayıt cihazı ve odaları birlikte çözdüğün kendi yankıların.
glowtrace|Kids trace shapes, letters and numbers with glowing pens.|Çocuklar ışıklı kalemlerle şekil, harf ve sayı çizer.
goodhelp|A golden retriever helps in the garden. All the time.|Bir golden, bahçe işine yardım eder. Hiç durmadan.
guildmaster|Run a guild and send heroes out on quests.|Bir lonca yönet, kahramanları göreve yolla.
handscroll|Walk through an ink painting that draws itself as you go.|Yürüdükçe kendini çizen bir mürekkep resminde ilerle.
heron|Be a heron: stand still, wait for the fish and strike.|Bir balıkçıl ol: kıpırdamadan bekle, balık gelince vur.
hooked|Shoreline fishing in eight waters with 24 kinds of fish.|Sekiz suda, 24 balık türüyle kıyıdan olta.
kindredcrossing|Drop stone, ice, seeds and logs, and guide the little lights home.|Taş, buz, tohum ve kütük bırak; küçük ışıkları eve ulaştır.
lanternsea|Lead merchant ships through a night of war with one searchlight. What you light can shoot back.|Tek bir projektörle ticaret gemilerini savaş gecesinden geçir. Aydınlattığın şey ateş de edebilir.
lawnchairaces|Lawn chairs under balloons, air rifles and a cold lake below.|Balonla uçan şezlonglar, havalı tüfekler ve altta buz gibi bir göl.
leaffetch|You are a small white dog. The toy went into the autumn woods: find it.|Küçük beyaz bir köpeksin. Oyuncak sonbahar ormanına düştü: bul getir.
mathtricks|Quick mental arithmetic, starting from what you already know.|Bildiğinden başlayarak hızlı zihinden hesap yolları.
merlin|Defend the wizard's tower with water, fire and lightning.|Büyücünün kulesini su, ateş ve yıldırımla savun.
minipainters|Kids paint little knights, dragons and robots.|Çocuklar küçük şövalyeleri, ejderhaları ve robotları boyar.
mittenmountain|Sled down a giant scarf and pick up pals on the way.|Dev bir atkıdan kızakla kay, yolda arkadaşlarını topla.
mytharium|A terrarium of mythical creatures to look after.|Bakıp büyüttüğün efsane yaratıklarla dolu bir teraryum.
nailit|Hammer nails into boards, or build whatever you like.|Tahtaya çivi çak ya da istediğini inşa et.
nuts|A squirrel dashes across five lanes and catches nuts in the order asked.|Beş şeritte koşan sincap, fındıkları istenen sırayla yakalar.
paintgarage|Kids paint cars, a plane, a boat and a rocket, then ride them.|Çocuklar araba, uçak, tekne ve roket boyar, sonra biner.
peregrine|The fastest animal alive would like its sandwich back.|Dünyanın en hızlı hayvanı sandviçini geri istiyor.
permitpending|A beaver builds dams; the town's engineers would rather it did not.|Kunduz baraj kurar, belediyenin mühendisleri buna karşı.
pigeon|One pigeon, one city and plenty of targets.|Bir güvercin, bir şehir ve bolca hedef.
pinball|Five pinball tables with real flipper physics.|Gerçekçi fizikli beş tilt masası.
pizzashop|Kids roll the dough, add the toppings and send the pizza out.|Çocuklar hamuru açar, malzemeyi koyar, pizzayı servis eder.
popquiz|Pop the bubble with the right answer: arithmetic for kids.|Doğru cevabın balonunu patlat: çocuklar için hesap.
pourpuzzle|Measure exact amounts with odd-sized jugs.|Farklı boy sürahilerle tam ölçüyü tuttur.
prismswarm|One laser pistol, one hive, and upgrades until light fills the screen.|Bir lazer tabanca, bir kovan ve ekranı ışık kaplayana dek yükseltme.
quilthill|A hedgehog curls up and rolls down a patchwork hill.|Bir kirpi top olup kırkyama tepeden yuvarlanır.
redline|A neon night race written in 1024 bytes.|1024 baytlık neon gece yarışı.
ridiculouswars|A war that does not take itself seriously. The phone is held sideways.|Kendini ciddiye almayan bir savaş. Telefon yan tutulur.
saltaquarium|A coral reef tank to keep clean, fed and alive.|Temiz, tok ve canlı tutulacak bir mercan akvaryumu.
salvagerun|Gun for a salvage tug across four areas of space and upgrade it.|Uzayda dört bölgede bir hurda gemisini koru ve geliştir.
shadowcabinet|Place pegs on a board so their shadows match the picture.|Parçaları öyle diz ki gölgeleri resme uysun.
shatter|Point and fire at shapes made of thousands of sparks, wave after wave.|Binlerce kıvılcımdan oluşan şekillere nişan al ve ateş et; dalga dalga gelirler.
sheargenius|Cut, curl and colour hair until it matches the photo.|Fotoğraftakine benzeyene dek saçı kes, kıvır, boya.
sleighrun|Fly the sleigh over five towns and drop a present down every chimney.|Kızakla beş kasabanın üstünden uç, her bacaya bir hediye bırak.
slingshot|Draw, aim and shoot targets across a painted meadow.|Boyanmış bir çayırda lastiği ger, nişan al, hedefi vur.
spareme|You are the bowling ball, and the pins have legs.|Bowling topu sensin, lobutların da bacakları var.
spearfish|Dive between a kelp forest and a reef, stalk the fish and lead your shot.|Yosun ormanıyla resif arasına dal, balığı izle, önüne nişan al.
splat|Giant insects invade a meadow drawn in soft brushstrokes.|Yumuşak fırça darbeleriyle çizilmiş çayırı dev böcekler basar.
splatcraft|A land of soft brushstrokes that you can dig, shape and build in.|Kazıp biçim verip inşa edebildiğin, yumuşak darbelerden bir arazi.
stafftraining|A cat teaches its people how things are done.|Bir kedi, ev halkına işlerin nasıl yürüdüğünü öğretir.
stitchandscript|A small embroidery shop: stitch letters and patterns.|Küçük bir nakış dükkânı: harf ve desen işle.
sunwake|A jet ski race: chain gold rings, dodge the buoys and do tricks in the air.|Su motoru yarışı: altın halkaları sırayla geç, dubalardan kaç, havada numara yap.
tranqsafari|Keep dinosaurs off the jeep with sleeping darts.|Uyutucu iğnelerle dinozorları cipten uzak tut.
tricktype|Skate by typing: each trick is a word.|Yazarak kay: her numara bir kelime.
turkeyescape|A turkey, a farmer and a long week of running.|Bir hindi, bir çiftçi ve koşarak geçen uzun bir hafta.
unicornmeadow|Raise unicorns on a magic farm: feed, brush and style them.|Büyülü çiftlikte tek boynuzlu at büyüt: besle, tara, süsle.
woolrampage|Angry sheep want your hay. Paint them, soak them, send them downhill.|Kızgın koyunlar samanını istiyor. Boya, ıslat, tepeden aşağı yolla."""

    private val map: Map<String, Pair<String, String>> by lazy { LINES.trim().lines().mapNotNull { l -> l.split('|').takeIf { it.size == 3 }?.let { it[0] to (it[1] to it[2]) } }.toMap() }

    /** The words for the web game with this id ("arc<folder>"), or null for one that is not ours to describe. */
    fun of(id: String): String? = map[id.removePrefix("arc")]?.let { tr(it.first, it.second) }
}
