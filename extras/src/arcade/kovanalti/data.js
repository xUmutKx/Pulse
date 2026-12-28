'use strict';
// Kovan Altı: names, words, charms, prices. All of it our own.
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(en,tr)=>TR?tr:en;
const NAME=t('Under the Hive','Kovan Altı');
// fog, rock, edge light, accent
const REGION={
 loam:{n:t('The Underloam','Alt Toprak'),s:t('where the roots stop asking','köklerin sormayı bıraktığı yer'),fog:[92,112,134],sky:['#1b2634','#46586c','#7f95a8'],rock:['#0c1118','#1a2430'],edge:'#8fa9bd',acc:'#ffc46b',price:30},
 comb:{n:t('The Vacant Comb','Boş Petek'),s:t('rooms to let, no one to ask','kiralık oda çok, soracak kimse yok'),fog:[128,116,104],sky:['#201c22','#5c5048','#a8916f'],rock:['#120e10','#2a211d'],edge:'#c9a877',acc:'#ffb347',price:45},
 mould:{n:t('The Mould Garden','Küf Bahçesi'),s:t('something is always ripe','hep olgun bir şey var'),fog:[84,122,116],sky:['#14242a','#39615c','#83aa94'],rock:['#0a1415','#16292a'],edge:'#8fc7ae',acc:'#c8f28a',price:55},
 resin:{n:t('The Resin Wells','Reçine Kuyuları'),s:t('slow, then forever','önce yavaş, sonra hep'),fog:[130,92,66],sky:['#22140f','#6b3f22','#c98842'],rock:['#130b09','#2c1a11'],edge:'#e0a060',acc:'#ff9a3c',price:70},
 cistern:{n:t('The Cistern','Sarnıç'),s:t('every rain ever, kept','bütün yağmurlar burada'),fog:[72,112,140],sky:['#0c1a2a','#2a5272','#7db4cc'],rock:['#070e18','#12263a'],edge:'#86c4e0',acc:'#8fe6ff',price:85},
 thorn:{n:t('The Bramble Deep','Diken Dibi'),s:t('it grew over the way out','çıkışın üstüne büyümüş'),fog:[112,82,100],sky:['#1c1220','#543a50','#a4788c'],rock:['#100910','#28171f'],edge:'#cf8f9f',acc:'#ff7f8e',price:100},
 winter:{n:t('The Winter Room','Kış Odası'),s:t('they huddled, and it worked too well','sokuldular, fazla iyi geldi'),fog:[150,170,190],sky:['#2a3848','#7890a6','#cfdce6'],rock:['#101822','#26364a'],edge:'#e4f2ff',acc:'#bfe8ff',price:115},
 archive:{n:t('The Wing Archive','Kanat Arşivi'),s:t('quiet please, they are listening','sessiz olun, dinliyorlar'),fog:[112,104,144],sky:['#17142a','#4a4470','#a59cc8'],rock:['#0d0b18','#211d38'],edge:'#bdb2ea',acc:'#d7b8ff',price:130},
 queen:{n:t('The Old Queen’s House','Eski Kraliçe’nin Evi'),s:t('the light was left on','ışık açık kalmış'),fog:[120,112,96],sky:['#0c0b10','#3c362e','#b59a62'],rock:['#08070a','#201b18'],edge:'#f0d594',acc:'#ffd97a',price:160}};
const ABIL={
 dash:{n:t('Cast Skin','Eski Gömlek'),s:t('One quick step out of where you were','Olduğun yerden tek hızlı adımla çıkarsın')},
 claw:{n:t('Borrowed Hooks','Ödünç Kancalar'),s:t('Walls hold you, if you ask them','Sorarsan duvarlar seni tutar')},
 auger:{n:t('Cricket Auger','Danaburnu Burgusu'),s:t('Soft floors are only a suggestion','Yumuşak zemin sadece bir öneri')},
 wing:{n:t('Loaned Wings','Emanet Kanat'),s:t('A second jump, from nothing','Hiçlikten ikinci bir zıplayış')},
 veil:{n:t('Moth Hour','Pervane Saati'),s:t('Dash through veils and through blows','Tüllerin ve darbelerin içinden atıl')}};
const SPELL={
 bolt:{n:t('Hum','Vızıltı'),s:t('What you kept, thrown forward','Biriktirdiğini ileri fırlat')},
 burst:{n:t('Swarm Song','Oğul Türküsü'),s:t('A ring of noise, looking up','Yukarı bakınca bir ses halkası')}};
// name, what it does, notches, price in the shop
const CHARM=[0,
 [t('Gatherer’s Itch','Toplayıcı Kaşıntısı'),t('Pollen comes to you','Polen sana gelir'),1],
 [t('Hurry Hairs','Acele Tüyleri'),t('Faster needle','İğne hızlanır'),3],
 [t('Felt Soles','Keçe Taban'),t('You walk faster and quieter','Daha hızlı, daha sessiz yürürsün'),1],
 [t('Second Stinger','İkinci İğne'),t('Needle hits a third harder','İğne üçte bir sert vurur'),3],
 [t('Spore Coat','Spor Ceketi'),t('Mending leaves a cloud that bites','İyileşirken ısıran bir bulut bırakır'),1],
 [t('Warm Resin','Ilık Reçine'),t('A shell takes one blow, then grows back','Kabuk bir darbeyi alır, sonra yine çıkar'),2],
 [t('Long Thread','Uzun İplik'),t('The needle reaches further','İğne daha uzağa yetişir'),2],
 [t('Deep Breath','Derin Nefes'),t('Mend faster','Daha çabuk iyileşirsin'),2],
 [t('Bubble Room','Kabarcık Oda'),t('Nothing touches you while you mend, once','İyileşirken ilk darbe işlemez'),2],
 [t('Thirsty Thimble','Susuz Yüksük'),t('Hits fill the jar faster','Vuruşlar kavanozu çabuk doldurur'),2],
 [t('Bramble Cloak','Diken Pelerin'),t('Whoever hurts you is hurt too','Canını yakanın canı yanar'),1],
 [t('Grudge','Kin'),t('One drop left: hit much harder','Tek damla kalınca çok sert vurursun'),2],
 [t('Ice Boots','Buz Çizmesi'),t('Dash again sooner','Daha sık atılırsın'),2],
 [t('Old Marrow','Eski İlik'),t('Two more drops of life','İki damla fazla can'),3],
 [t('Reading Glass','Okuma Camı'),t('Hum and song hurt half as much again','Vızıltı ve türkü yarı yarıya güçlenir'),3],
 [t('Queen’s Crumb','Kraliçe Kırıntısı'),t('The jar fills by itself, slowly','Kavanoz ağır ağır kendi dolar'),4],
 [t('Wax Needle','Mum Pusula'),t('Marks you on the map','Haritada yerini gösterir'),1,60],
 [t('Stubborn Shell','İnatçı Kabuk'),t('Longer rest after a blow','Darbeden sonra daha uzun korunma'),2,140],
 [t('Buried Purse','Gömülü Kese'),t('Lose only half your pollen','Poleninin sadece yarısını yitirirsin'),1,120],
 [t('Rooted Feet','Köklü Ayak'),t('Your own hits do not push you','Kendi vuruşun seni itmez'),1,80],
 [t('Spare Needle','Yedek İğne'),t('Unhurt, each swing throws a ghost needle','Canın tamken her savuruş hayalet iğne atar'),3,420],
 [t('Night Moth','Gece Pervanesi'),t('More light; cracked walls glimmer','Daha çok ışık; çatlak duvar parlar'),1,90],
 [t('Thrifty Hum','Tutumlu Vızıltı'),t('Hum and song cost less','Vızıltı ve türkü ucuzlar'),2,320],
 [t('Rude Buzz','Kaba Vızıltı'),t('Hits push creatures further','Vuruşların daha uzağa iter'),1,70],
 [t('Digger’s Thumb','Kazıcı Başparmağı'),t('Your dash hurts what it crosses','Atılırken içinden geçtiğini yaralarsın'),2],
 [t('Kept Drone','Beslenen Erkek Arı'),t('A small drone follows, and argues','Küçük bir erkek arı peşinden gelir, didişir'),2],
 [t('Heart of the Drip','Damlaç’ın Kalbi'),t('Mend two drops at once, slower','Bir kerede iki damla, ama yavaş'),3],
 [t('Eight Lashes','Sekiz Kirpik'),t('Being hurt fills the jar','Canın yanınca kavanoz dolar'),1],
 [t('Winter Huddle','Kış Sokulması'),t('Unhurt for a while, a drop comes back','Bir süre darbe yemezsen bir damla döner'),3],
 [t('Mantis Count','Peygamber Sayısı'),t('Every third hit lands twice','Her üçüncü vuruş iki sayılır'),3]];
const SHOPLIST=[['charm',17],['charm',20],['charm',24],['charm',22],['heart',0,150],['charm',19],['charm',18],['notch',0,260],['charm',23],['soul',0,280],['heart',1,360],['charm',21],['notch',1,600]];
const FOE={ // hp, touch harm, pollen, soul weight
 crawl:{n:t('Grey Trundler','Boz Yürür'),hp:12,p:3},hop:{n:t('Seedhopper','Tohum Çekirgesi'),hp:14,p:4},gnat:{n:t('Lint Gnat','Tiftik Sineği'),hp:8,p:2},shell:{n:t('Lid Beetle','Kapak Böceği'),hp:26,p:7},
 guardlet:{n:t('Gate Drone','Kapı Erkeği'),hp:30,p:9},spit:{n:t('Glandular Slug','Tükürük Salyangozu'),hp:22,p:7},mite:{n:t('Loose Mites','Başıboş Akarlar'),hp:6,p:2},puffer:{n:t('Puffcap','Puf Şapka'),hp:20,p:6},
 tar:{n:t('Tar Baby Beetle','Katran Yavrusu'),hp:34,p:8},charge:{n:t('Ram Weevil','Koç Biti'),hp:38,p:11},skim:{n:t('Skimmer','Su Sekmesi'),hp:20,p:7},drop:{n:t('Ceiling Tenant','Tavan Kiracısı'),hp:22,p:8},
 sting:{n:t('Needle Wasp','İğne Yabanı'),hp:28,p:11},frost:{n:t('Frost Bee','Ayaz Arısı'),hp:26,p:10},louse:{n:t('Page Louse','Sayfa Biti'),hp:18,p:6},moth:{n:t('Reading Moth','Okur Güve'),hp:30,p:12}};
const BOSSN={
 pill:[t('Tombul, Keeper of One Door','Tombul, Tek Kapının Bekçisi'),t('he forgot which','hangisi, unuttu'),190],
 mole:[t('Aunt Danaburnu','Danaburnu Teyze'),t('she was here before the floor','zeminden önce buradaydı'),260],
 drones:[t('The Two Watchmen','İki Nöbetçi'),t('the third is on leave','üçüncüsü izinli'),380],
 chandler:[t('The Chandler','Mumcu'),t('still pouring for nobody','hâlâ kimseye döküyor'),420],
 puff:[t('Mother Puff','Puf Ana'),t('every spore has a name','her sporun bir adı var'),440],
 drip:[t('Damlaç','Damlaç'),t('a well with a temper','huysuz bir kuyu'),520],
 amber:[t('The Prisoner in Amber','Kehribardaki Mahkûm'),t('sentence served, door missing','cezası bitti, kapısı yok'),620],
 spider:[t('Bahriye of the Bubble','Kabarcıklı Bahriye'),t('she keeps her air to herself','havasını kimseyle paylaşmaz'),680],
 dragon:[t('The Half-Grown Dragonfly','Yarım Kalmış Yusufçuk'),t('any day now','bugün yarın uçacak'),740],
 registrar:[t('The Registrar','Kütük Memuru'),t('you are not on the list','listede yoksun'),820],
 mantis:[t('Dame Thornhand','Dikenel Hanım'),t('she prays you will leave','git diye dua ediyor'),860],
 cluster:[t('The Winter Ball','Kış Topu'),t('nine hundred bees, one opinion','dokuz yüz arı, tek fikir'),900],
 guard:[t('Sedef, Last of the Guard','Sedef, Muhafızın Sonuncusu'),t('the shift never ended','vardiya hiç bitmedi'),940],
 queen:[t('The Old Queen','Eski Kraliçe'),t('she remembers all of you','hepinizi hatırlıyor'),1150],
 forget:[t('The Forgetting','Unutuş'),t('','') ,1200]};
const EPITHET={loam:t('She Who Dug First','İlk Kazan'),comb:t('Six Corners','Altı Köşe'),mould:t('Don’t Eat That','Yeme Onu'),resin:t('Slow Hands','Ağır El'),cistern:t('Who Counted the Rain','Yağmuru Sayan'),thorn:t('Mind Your Feet','Önüne Bak'),winter:t('Come In, Shut the Door','Gel, Kapıyı Kapa'),archive:t('See under M','Bkz. M harfi'),queen:t('Melisa','Melisa')};
const STONE={
 loam:[t('Dug by hand. Six hands, but still.','Elle kazıldı. Altı el, ama olsun.'),t('If you can hear the humming, you are not late. If you cannot, ask the wall.','Uğultuyu duyuyorsan geç kalmadın. Duymuyorsan duvara sor.')],
 comb:[t('Room 1 to 4,000: moved up. Forwarding address: up.','1’den 4.000’e kadar odalar: yukarı taşındı. Yeni adres: yukarı.'),t('Last one out, please take the queen.','Son çıkan kraliçeyi alsın lütfen.')],
 mould:[t('Day 40. The bread is winning.','40. gün. Ekmek kazanıyor.'),t('The gardener thanks you for not standing on the gardener.','Bahçıvan, bahçıvana basmadığınız için teşekkür eder.')],
 resin:[t('Do not lean here.  — signed, someone who is leaning here','Buraya yaslanmayın.  — imza: buraya yaslanan biri'),t('It fills one finger a year. We had time to argue about whose finger.','Yılda bir parmak dolar. Kimin parmağı diye tartışacak vaktimiz oldu.')],
 cistern:[t('Rain, year of the big wind: 412 buckets. Leaks: 413.','Yağmur, büyük rüzgâr yılı: 412 kova. Sızıntı: 413.'),t('She counted every drop. Nobody checked. She was right.','Her damlayı saydı. Kimse kontrol etmedi. Doğruymuş.')],
 thorn:[t('Planted to keep strangers out. We are the strangers now.','Yabancılar girmesin diye dikildi. Yabancı artık biziz.'),t('The rose is up there. We got the rest.','Gül yukarıda. Bize kalanı düştü.')],
 winter:[t('Rule one: outside ones move in, inside ones move out. Rule two: nobody says when to stop.','Birinci kural: dıştaki içe, içteki dışa. İkinci kural yok: ne zaman duracağız, yazılmamış.'),t('Spring was announced. We did not hear it over the shivering.','Bahar duyuruldu. Titremekten duyamadık.')],
 archive:[t('Borrowed wings must be returned dry.','Ödünç kanatlar kuru iade edilir.'),t('Entry struck out by vote, 11 to 10: the name of the Q—','Oylamayla silindi, 11’e 10: K— adı')],
 queen:[t('She kept a cup out for each of us. Forty thousand cups.','Her birimize bir bardak ayırdı. Kırk bin bardak.'),t('They did not hate her. They were busy.','Ona kızgın değillerdi. İşleri vardı.')]};
const SCENE={ // a still picture in the world, and what is felt looking at it
 loam:t('Six small shovels, one big one. The big one is worn thinnest.','Altı küçük kürek, bir büyük. En çok aşınan büyük olan.'),comb:t('A cradle row. Every cell swept, every lid open.','Beşik sırası. Her göz süpürülmüş, her kapak açık.'),mould:t('A picnic for forty, laid once.','Kırk kişilik sofra, bir kez kurulmuş.'),
 resin:t('Two workers caught mid-quarrel. Both were pointing at the same crack.','Kavga ederken kalmış iki işçi. İkisi de aynı çatlağı gösteriyor.'),cistern:t('A bucket under a leak, and a chair beside the bucket.','Sızıntının altında bir kova, kovanın yanında bir sandalye.'),thorn:t('Someone tried to cut a door here. The size of the door is large.','Biri buraya kapı açmaya çalışmış. Kapı epey büyük.'),
 winter:t('A gap in the huddle, her size. It never closed.','Sokulanların arasında onun boyunda bir boşluk. Hiç kapanmamış.'),archive:t('A shelf with one thing missing, and no dust in the gap.','Tek eksiği olan bir raf; boşlukta toz yok.'),queen:t('Forty thousand cups. One is still warm.','Kırk bin bardak. Biri hâlâ ılık.')};
const WHO={mapper:t('Span the Inchworm','Karış'),shop:t('Mrs. Tally','Veresiye Hanım'),smith:t('Thimble','Yüksük'),elder:t('Seventeen','On Yedi'),station:t('Rıza of the Many Feet','Çok Ayaklı Rıza')};
const TALK={
 mapper:{loam:t('I measure everything in myself. This place is four hundred and eleven of me.','Her şeyi kendimle ölçerim. Burası dört yüz on bir ben.'),comb:t('Six walls a room. My back is killing me.','Odası altı duvar. Belim koptu.'),mould:t('Something grew while I was drawing it. Twice.','Çizerken büyüdü. İki kere.'),resin:t('Do not stand still. I met a man who stood still.','Durma. Duran birini tanıdım.'),cistern:t('The map is dry. That is the only part I guarantee.','Harita kuru. Garanti ettiğim tek yanı o.'),
  thorn:t('I went in long and came out short.','Uzun girdim, kısa çıktım.'),winter:t('Everything shrinks in the cold. Add two of me to each hall.','Soğukta her şey çeker. Her koridora iki ben ekle.'),archive:t('They have maps here. They said mine were “charming”.','Burada harita var. Benimkilere “şirin” dediler.'),queen:t('She asked how my mother was. Nobody asks an inchworm that.','Annemi sordu. Bir tırtıla kimse bunu sormaz.')},
 shop:[t('No credit. It says so in my name, but that is my mother’s joke.','Veresiye yok. Adıma bakma, annemin şakası.'),t('Everything here fell from above. I only add the price.','Hepsi yukarıdan düştü. Ben sadece fiyat koydum.'),t('You died, I hear. Did you bring your purse?','Ölmüşsün diyorlar. Keseni getirdin mi?')],
 smith:[t('A needle does one thing. I make it do that thing sooner.','İğne tek iş yapar. Ben o işi erkene alırım.'),t('Bring wire. Not string. I have had it with string.','Tel getir. İp değil. İpten bıktım.')],
 elder:[t('I lay down for a nap when they were packing. Seventeen years. Did they leave a note?','Onlar toplanırken biraz uzanmıştım. On yedi yıl olmuş. Not bırakmışlar mı?'),
  t('When a hive gets crowded, half of it leaves with a queen. Ours left without one. They noticed at supper.','Kovan kalabalıklaşınca yarısı kraliçeyle gider. Bizimki kraliçesiz gitti. Akşam yemeğinde fark ettiler.'),
  t('That humming? It is her. She hums so the walls do not feel empty.','O uğultu mu? O. Duvarlar kendini boş sanmasın diye mırıldanıyor.'),
  t('Every quarter had its own name for her. Collect enough of them and she might turn round.','Her mahalle ona başka bir ad takmıştı. Yeterince toplarsan belki dönüp bakar.'),
  t('Nine names. One is the real one. You will know; it is the only one that is not a job.','Dokuz ad. Biri gerçek. Anlarsın; iş olmayan tek o.')],
 station:[t('Left first, then the other four hundred.','Önce sol, sonra öbür dört yüzü.'),t('Hold on to something that is not a leg.','Bacak olmayan bir yere tutun.'),t('I used to be a thousand. Nobody checks.','Eskiden bindim. Kimse saymıyor.')]};
const FIN={
 quiet:[t('Silence','Sessizlik'),[t('The humming stopped on a Tuesday.','Uğultu bir salı günü durdu.'),t('Up above, forty thousand bees paused, and could not say why.','Yukarıda kırk bin arı durdu, nedenini bilemedi.'),t('Then the work went on. It always does.','Sonra iş devam etti. Hep eder.')]],
 crown:[t('The Next Shift','Sıradaki Vardiya'),[t('The chair was still warm. It fitted, which was the worst part.','Sandalye hâlâ ılıktı. Tam oturdu; işin kötüsü buydu.'),t('Someone small began to hum.','Küçük biri mırıldanmaya başladı.'),t('It was out of tune. The walls did not mind.','Detoneydi. Duvarlar aldırmadı.')]],
 name:[t('Melisa','Melisa'),[t('Nine names, said out loud, in the right order.','Dokuz ad, yüksek sesle, doğru sırayla.'),t('In the hive above, somebody put down a bucket. “Did we leave someone?”','Yukarıdaki kovanda biri kovayı bıraktı. “Biz birini mi unuttuk?”'),t('They came down by the thousand. She had cups ready.','Binlercesi indi. Bardaklar hazırdı.')]]};
const TX={cont:t('Continue','Devam'),neu:t('New game','Yeni oyun'),sure:t('Start over? The old thread is cut.','Baştan mı? Eski iplik kesilir.'),yes:t('Yes','Evet'),no:t('No','Hayır'),sound:t('Sound','Ses'),music:t('Music','Müzik'),shake:t('Shake','Sarsıntı'),pad:t('Button size','Düğme boyu'),bench:t('Back to the last bench','Son banka dön'),quit:t('Leave to title','Başlığa dön'),resume:t('Resume','Sürdür'),
 charms:t('Charms','Tılsımlar'),notch:t('Notches','Yuva'),map:t('Map','Harita'),noMap:t('No map of this place yet','Buranın haritası henüz yok'),buy:t('Buy','Al'),sold:t('All gone. Even the counter was nearly sold.','Bitti. Az kalsın tezgâh da gidiyordu.'),poor:t('Not enough pollen','Polen yetmiyor'),wire:t('Wire','Tel'),forge:t('Sharpen','Bile'),best:t('It cannot get sharper. I tried on my thumb.','Bundan keskini olmaz. Başparmağımda denedim.'),
 heart:t('Drop of life','Can damlası'),heartS:t('Four halves of a half make one','Dördü bir damla eder'),soul:t('Jar shard','Kavanoz parçası'),soulS:t('Three make the jar bigger','Üçü kavanozu büyütür'),wireN:t('Good wire','Sağlam tel'),wireS:t('Thimble will want this','Yüksük bunu ister'),notchN:t('Charm notch','Tılsım yuvası'),notchS:t('Room for one more','Bir taneye daha yer'),nameN:t('A wax name','Mumdan bir ad'),
 leave:t('Leave','Çık'),sit:t('Sit','Otur'),say:t('Say her names','Adlarını söyle'),chose:t('The chair is empty','Sandalye boş'),done:t('rooms','oda'),over:t('needs a bench','bank ister'),full:t('No free notch','Boş yuva yok'),lost:t('Your shade kept your pollen','Gölgen polenini saklıyor'),ends:t('Endings','Sonlar'),where:t('Where to?','Nereye?'),none:t('No other stop known yet','Henüz bilinen başka durak yok'),charm:t('Charm','Tılsım'),spell:t('Song','Ezgi'),needle:t('Needle','İğne')};
if(typeof module!=='undefined')module.exports={REGION,CHARM};
