/* Lüfer: what gives the days their variety. Harpoon heads and kit, sea happenings, friends with their own errands, the order board, special nights. */
/* ---------- heads and kit, made on Cevat's bench ---------- */
const TIPS={
 std:{n:t('Plain head','Düz uç'),i:'{head_std}',d:t('Always there.','Hep var.')},
 shock:{n:t('Shock head','Şok ucu'),i:'{head_shock}',d:t('A hooked fish cannot pull for a while.','Takılan balık bir süre çekemez.'),m:{brass:1},p:40,y:6},
 sleep:{n:t('Sleepy head','Uyku ucu'),i:'{head_sleep}',d:t('The line strains far less.','Misina çok daha az gerilir.'),m:{weed:1,brass:1},p:50,y:5},
 heavy:{n:t('Heavy head','Ağır uç'),i:'{head_heavy}',d:t('Twice the power.','İki kat güç.'),m:{brass:2},p:70,y:5},
 triple:{n:t('Three prongs','Üç çatal'),i:'{head_triple}',d:t('Three shots in a fan.','Yelpaze gibi üç atış.'),m:{rope:1},p:35,y:6}};
const ITEMS={
 bait:{n:t('Bait ball','Yem topu'),i:'{bait}',d:t('Fish come to it.','Balıklar başına toplanır.'),m:{weed:2},p:20,y:2},
 flare:{n:t('Flare','İşaret fişeği'),i:'{flare}',d:t('Light, and hunters keep off.','Işık saçar, avcılar uzak durur.'),m:{cloth:1,brass:1},p:45,y:2},
 bottle:{n:t('Spare bottle','Yedek tüp'),i:'{airbottle}',d:t('Half a tank of air more.','Yarım tüp hava daha.'),m:{brass:1,plank:1},p:60,y:1}};
/* ---------- friends: five errands each, a gift at the third and the fifth ---------- */
const FRIENDS={
 cevat:{ch:0,perk:[t('Gear 15% cheaper','Takım %15 ucuz'),t('Bench makes double','Tezgâh iki kat üretir')],q:[
  ['mat','brass',3,'I am building a doorbell that rings before the guest arrives. Brass, three pieces.','Misafir gelmeden çalan bir kapı zili yapıyorum. Üç parça pirinç.'],
  ['fish','kaya',3,'My cat left me for yours. Bring rock gobies. I intend to win him back.','Kedim beni sizinkine sattı. Kaya balığı getir. Geri kazanacağım.'],
  ['find',1,0,'I lost a wrench by the mussel rocks. It has a name. The name is Seven.','Midyeli Kayalar’da anahtarımı düşürdüm. Adı var. Adı Yedi.'],
  ['mat','plank',4,'The doorbell needs a house. The house needs planks.','Zile ev lazım. Eve kereste lazım.'],
  ['mat','pearl',2,'Two pearls. Do not ask. All right: eyes, for the doorbell.','İki inci. Sorma. Peki: zile göz olacak.'],
  ['fish','anahtar',2,'A key fish. Two. My toolbox has been locked since April.','Anahtar balığı. İki tane. Alet çantam nisandan beri kilitli.'],
  ['photo','saatv',1,'There is a ray that keeps time. Photograph it. I want to set my watch.','Saati doğru giden bir vatoz varmış. Fotoğrafını çek. Saatimi ayarlayacağım.']]},
 defne:{ch:1,perk:[t('Garden gives +1','Bahçe +1 verir'),t('Two more plots','İki tarh daha')],q:[
  ['photo','denizati',1,'Teacher says seahorse fathers carry the babies. She needs proof. So do I.','Öğretmen denizatında yavruyu baba taşır diyor. Ona kanıt lazım. Bana da.'],
  ['veg','nane',4,'My plants want a friend. Mint. Four. They voted.','Bitkilerim arkadaş istiyor. Dört nane. Oylama yaptılar.'],
  ['fish','istavrit',5,'I am feeding a heron. It only reads the small print of fish.','Bir balıkçıl besliyorum. Küçük balık dışında bir şey okumuyor.'],
  ['find',0,0,'My blue marble went through the pier. It is the most important marble.','Mavi bilyem iskeleden aşağı düştü. Bilyelerin en önemlisi.'],
  ['photo','minare',1,'There is a horse that lives in a tower under the sea. I dreamed it. Check.','Denizin altında kulede yaşayan bir at var. Rüyamda gördüm. Bak bakalım.'],
  ['photo','balon',1,'The fish that blows up like a balloon. Do not pop it. Picture only.','Balon gibi şişen balık. Patlatma. Sadece resmi.'],
  ['photo','caretta',1,'A turtle. A real one. I have made it a card already, deliver the face.','Kaplumbağa. Gerçeğinden. Kartını hazırladım, yüzünü getir.']]},
 feride:{ch:0,perk:[t('Photos pay double','Fotoğraflar iki kat eder'),t('Museum corner: charm +25','Müze köşesi: gözalıcılık +25')],q:[
  ['photo','midye',1,'For the new catalogue: one mussel, facing the camera. I realise the difficulty.','Yeni katalog için: kameraya bakan bir midye. Zorluğun farkındayım.'],
  ['find',2,0,'A ferry lamp went down with the boats. The museum would like it before it rusts.','Vapurlardan bir fener battı. Müze paslanmadan istiyor.'],
  ['photo','aytac',1,'The director believes jellyfish are a rumour. Disprove him.','Müdür denizanasını söylenti sanıyor. Yalanla.'],
  ['mat','pearl',1,'An ancient earring is missing its pearl. I will not say how long.','Eski bir küpenin incisi eksik. Ne zamandır, söylemem.'],
  ['find',5,0,'The council seal. Nine hundred years of minutes, and nothing is stamped.','Meclis mührü. Dokuz yüz yıllık tutanak var, hiçbiri damgalı değil.'],
  ['photo','nautil',1,'The nautilus. The museum has a shell and no tenant.','Notilus. Müzede kabuğu var, kiracısı yok.'],
  ['photo','manta',1,'A manta. The new wing is twelve metres wide and it is the only thing that fills it.','Manta. Yeni salon on iki metre, ancak o doldurur.']]},
 perihan:{ch:2,perk:[t('Guests wait longer','Misafir daha uzun bekler'),t('Two more guests a night','Her akşam iki misafir daha')],q:[
  ['serve','any',10,'My friends from the 07:40 will come if the place is busy. Serve ten plates.','07:40’tan arkadaşlar, yer kalabalıksa gelir. On tabak sun.'],
  ['fish','palamut',3,'My husband salted bonito every autumn. Bring three. I still have the barrel.','Kocam her güz palamut tuzlardı. Üç tane getir. Fıçı hâlâ duruyor.'],
  ['veg','limon',5,'Lemons for the ferry crew. They will pretend not to be touched.','Vapur mürettebatına limon. Duygulanmamış gibi yapacaklar.'],
  ['find',2,0,'He dropped his ring from the upper deck in 1987 and blamed the sea.','Yüzüğünü 1987’de üst güverteden düşürdü, suçu denize attı.'],
  ['serve','any',20,'Now the whole 07:40 is coming. The whole of it. Good luck.','Artık bütün 07:40 geliyor. Tamamı. Kolay gelsin.'],
  ['fish','kupes',8,'Bogue, the way my mother fried it. Eight. She never made fewer.','Kupes, annemin kızarttığı gibi. Sekiz tane. Azını yapmazdı.'],
  ['fish','ringa',6,'The 07:40 crew want herring. They are homesick for a northern port.','07:40 tayfası ringa istiyor. Kuzeyde bir limanı özlemişler.']]},
 tekin:{ch:1,perk:[t('Tips +20%','Bahşiş +%20'),t('Lends you his waiter','Garsonunu ödünç verir')],q:[
  ['fish','hamsi',8,'Do not tell anyone. Teach me what a fresh anchovy looks like. Bring eight.','Kimseye söyleme. Taze hamsi neye benzer, göster. Sekiz tane.'],
  ['mat','rope',3,'I bought a net. It is decorative. I would like it to be less decorative.','Bir ağ aldım. Süs. Biraz daha az süs olsun istiyorum.'],
  ['fish','barbun',4,'A customer asked for red mullet. I served him a tomato. Never again.','Müşteri barbun istedi. Domates götürdüm. Bir daha asla.'],
  ['serve','any',15,'Show me how a full house is run. I will stand in the corner and learn.','Dolu salon nasıl döner, göster. Köşede durup öğreneceğim.'],
  ['find',1,0,'My father’s hook box. He fished, once. That is the part I left out.','Babamın olta kutusu. O balık tutardı. Anlatmadığım kısım bu.'],
  ['fish','sargoz',4,'White bream. Four. I told a customer I know the difference. Teach me quickly.','Sargoz. Dört tane. Müşteriye farkını bildiğimi söyledim. Çabuk öğret.'],
  ['fish','baraku',3,'Barracuda on the menu. It looks brave. I would like to look brave.','Menüye iskarmoz. Cesur duruyor. Ben de cesur durmak istiyorum.']]},
 muzaffer:{ch:3,perk:[t('Fame +25%','Ün +%25'),t('One more dish on the menu','Menüde bir yemek daha')],q:[
  ['serve','any',12,'Footnote: a house is judged on its twelfth plate, not its first.','Dipnot: bir lokanta ilk tabağından değil, on ikincisinden anlaşılır.'],
  ['fish','kalkan',1,'Footnote: I have not had a proper turbot since a disagreement in 1994.','Dipnot: 1994’teki bir tartışmadan beri doğru dürüst kalkan yemedim.'],
  ['veg','gul',3,'Footnote: rose sherbet. My mother’s. You will get it wrong. Try.','Dipnot: gül şerbeti. Annemin usulü. Yanlış yapacaksınız. Deneyin.'],
  ['photo','orfoz',1,'Footnote: the grouper who must not be eaten. A portrait, then.','Dipnot: yenmemesi gereken orfoz. O hâlde portresi.'],
  ['fish','istakoz',2,'Last footnote: lobster. After this I write the whole page about you.','Son dipnot: ıstakoz. Bundan sonra bütün sayfayı size yazacağım.'],
  ['fish','ala',2,'Footnote: a Black Sea trout. I was born near its river. That is all you get.','Dipnot: Karadeniz alası. Onun deresinin yanında doğdum. Bu kadarı yeter.'],
  ['photo','yunus',1,'Footnote: a dolphin. For the frontispiece. It may smile; I will not.','Dipnot: bir yunus. Kitabın girişine. O gülebilir, ben gülmem.']]}};
const LOST=[t('Seven, the wrench','Anahtar Yedi'),t('blue marble','mavi bilye'),t('ferry lamp','vapur feneri'),t('ring','yüzük'),t('hook box','olta kutusu'),t('council seal','meclis mührü')];
/* ---------- letters in bottles ---------- */
const LETTERS=[['Whoever finds this: the soup was too salty. I did not say. I am saying now.','Bunu bulana: çorba tuzluydu. Söylemedim. Şimdi söylüyorum.'],['Day forty on the boat. The chairs are holding up better than we are.','Teknede kırkıncı gün. Sandalyeler bizden dayanıklı çıktı.'],['To the girl at the ticket window: I was going the other way. Every day.','Gişedeki kıza: ben aslında öbür yöne gidiyordum. Her gün.'],['Recipe, do not lose: fish, fire, a little patience. Lost the rest.','Tarif, kaybetmeyin: balık, ateş, biraz sabır. Gerisi kayıp.'],['I have thrown forty bottles. If this is the first one you find, I am very patient.','Kırk şişe attım. Bulduğun ilk buysa ben çok sabırlıyım.'],['The bell woke me again. I took it bread. Do not tell the council.','Çan beni yine uyandırdı. Ekmek götürdüm. Meclise söylemeyin.'],['Captain of the 07:40, whoever you are: you turned. Thank you.','07:40’ın kaptanı, kimsen: döndün. Sağ ol.'],['This bottle had lemonade in it. It was good. That is the whole message.','Bu şişede limonata vardı. Güzeldi. Mesaj bu kadar.'],['Grandfather says the sea gives everything back. I am testing it with his hat.','Dedem deniz her şeyi geri verir diyor. Onun şapkasıyla deniyorum.'],['If found, return to the third step. It will be wet.','Bulunursa üçüncü basamağa bırakın. Islak olacaktır.'],['We did not drown. Somebody write it down properly this time.','Boğulmadık. Bu sefer biri doğru yazsın.'],['Supper at seven. Bring a chair. Ours are still on the way.','Yemek yedide. Sandalye getirin. Bizimkiler hâlâ yolda.']].map(a=>t(a[0],a[1]));
/* ---------- nights that are not like the others ---------- */
const NIGHTS={
 critic:{n:t('A critic is coming','Eleştirmen geliyor'),d:t('Feed the man with the scarf well and fast.','Atkılı adamı iyi ve çabuk doyur.')},
 festival:{n:t('Festival night','Şenlik gecesi'),d:t('Far more guests, better tips, less patience.','Misafir çok, bahşiş iyi, sabır az.')},
 wedding:{n:t('A wedding party','Düğün alayı'),d:t('Full tables, double pay.','Masalar dolu, ödeme iki kat.')},
 fishers:{n:t('Fishermen’s night','Balıkçılar gecesi'),d:t('Big and oily fish pay half again.','İri ve yağlı balık bir buçuk kat eder.')},
 cold:{n:t('A cold snap','Ayaz bastı'),d:t('Everybody drinks, and pays double for it.','Herkes içiyor, iki katını ödüyor.')}};
const nightKind=day=>day<4||day%3?null:Object.keys(NIGHTS)[(day/3-1|0)%5];
/* ---------- friends and orders ---------- */
const fr=id=>S.friends[id]||(S.friends[id]={step:0,day:0,got:0});
const perk=(id,n)=>(S.friends&&S.friends[id]&&S.friends[id].step>=(n===1?3:5));
const friendOpen=()=>Object.keys(FRIENDS).filter(id=>FRIENDS[id].ch<=S.ch||S.done);
const reachable=id=>{const f=FI[id];return f&&(S.done||f.z<=S.ch+1)};
function errand(id){const d=FRIENDS[id],s=fr(id);if(s.step>=d.q.length||s.day>S.day)return null;const q=d.q[s.step];if(q[0]==='serve'&&s.base==null)s.base=S.stats.served;if((q[0]==='fish'||q[0]==='photo')&&!reachable(q[1]))return{locked:FI[q[1]].z,q};if(q[0]==='find'&&!S.done&&q[1]>S.ch)return{locked:q[1]+1,q};return{q}}
/* how far along: things in hand, or counted since the errand was taken */
function have(kind,what,base){if(kind==='fish')return S.stock[what]||0;if(kind==='mat')return S.mats[what]||0;if(kind==='veg')return S.veg[what]||0;if(kind==='photo')return S.photo[what]?1:0;if(kind==='find')return S.found[what+':'+base]?1:0;if(kind==='serve')return Math.max(0,S.stats.served-base);if(kind==='cls')return FISH.reduce((a,f)=>a+(f.cls===what?S.stock[f.id]||0:0),0);return 0}
const needOf=(kind,n)=>kind==='find'||kind==='photo'?1:n;
function spend(kind,what,n){if(kind==='fish'){S.stock[what]-=n;if(!S.stock[what])delete S.stock[what]}else if(kind==='mat')S.mats[what]-=n;else if(kind==='veg')S.veg[what]-=n;else if(kind==='cls'){for(const f of FISH){if(n<=0)break;if(f.cls===what&&S.stock[f.id]){const k=Math.min(n,S.stock[f.id]);S.stock[f.id]-=k;n-=k;if(!S.stock[f.id])delete S.stock[f.id]}}}}
const errandNeed=q=>q[0]==='find'||q[0]==='photo'?1:q[2];
const errandHave=(id,q)=>q[0]==='find'?(S.found[id+':'+fr(id).step]?1:0):have(q[0],q[1],fr(id).base||0);
const whenIcon=id=>FI[id]&&FI[id].when?(FI[id].when==='g'?' {sun}':' {moon}'):'';
function errandText(q){const[k,w,n]=q;if(k==='fish')return FI[w].n+whenIcon(w)+' ×'+n+t(' portions',' porsiyon');if(k==='mat')return MATS[w]+' ×'+n;if(k==='veg')return VEG[w].n+' ×'+n;if(k==='photo')return t('Photo: ','Fotoğraf: ')+FI[w].n+whenIcon(w)+' ('+SPOTS[FI[w].z-1].n+')';if(k==='serve')return t('Serve plates: ','Tabak sun: ')+n;if(k==='cls')return CLS[w]+' ×'+n;return t('Find it at ','Bul: ')+SPOTS[w].n}
/* every morning the board has three small orders */
function newOrders(){const zones=Math.min(7,S.done?7:S.ch+1),pool=FISH.filter(f=>f.z<=zones&&f.pr>0&&f.pr<200&&f.hp<=4+S.gear.gun);const names=['Hasan Amca','Ayla Teyze',t('The baker','Fırıncı'),t('The ferry crew','Vapur tayfası'),t('A school trip','Okul gezisi'),t('The night watchman','Gece bekçisi'),t('A newlywed','Yeni evli'),t('The postman','Postacı')];
  const list=[];for(let i=0;i<3;i++){const f=pick(pool),who=pick(names),r=Math.random();if(r<.55){const n=f.kg<.3?4+(Math.random()*4|0):2+(Math.random()*3|0);list.push({who,k:'fish',w:f.id,n,pay:Math.round(30+n*(12+f.pr*.45))})}else if(r<.75){const cls=pick(['S','W','R','O']);const n=5+(Math.random()*5|0);list.push({who,k:'cls',w:cls,n,pay:40+n*(14+zones*5)})}else if(r<.88){list.push({who,k:'serve',w:'any',n:6+(Math.random()*8|0),pay:90+zones*45,base:S.stats.served})}else{const all=FISH.filter(x=>x.z<=zones&&x.beh!=='still');const x=pick(all);list.push({who,k:'photo',w:x.id,n:1,pay:70+zones*30,base:0,fresh:!S.photo[x.id]})}
    const o=list[i];if(o.k==='photo')delete S.photo['again:'+o.w];if(Math.random()<.35)o.item=pick([...Object.keys(ITEMS),'shock','heavy','sleep','triple'])}
  S.orders=list;S.ordersDay=S.day}
const orderHave=o=>o.k==='photo'?(S.photo['again:'+o.w]?1:0):have(o.k,o.w,o.base||0);
const giveKit=(id,n=1)=>{const s=ITEMS[id]?S.items:S.ammo;s[id]=(s[id]||0)+n};
const kitName=id=>(ITEMS[id]||TIPS[id]).n;
/* ---------- staff learn on the job ---------- */
const crewLevel=id=>Math.min(5,Math.floor(Math.sqrt((S.xp[id]||0)/12)));
