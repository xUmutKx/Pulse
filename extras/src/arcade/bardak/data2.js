/* One More Glass, second tin: eight helpers further out, four more guests who know what colour they want, and the leaves that stay when a new tin is opened. */
HELP.push(
 {id:'lib',cost:11e9,rate:25e5,n:['Library of glasses','Bardak kütüphanesi'],m:['Libraries','Kütüphaneler'],d:['Lends glasses for two weeks. They come back full.','Bardağı iki haftalığına verir. Dolu geri gelir.'],
  up:[['Silence, please','Lütfen sessizlik'],['A late fee in sugar','Gecikene şeker cezası'],['The top shelf','En üst raf'],['A card for everybody','Herkese üye kartı']]},
 {id:'yest',cost:18e10,rate:215e5,n:["Yesterday's kettle",'Dünün çaydanlığı'],m:['Kettles','Çaydanlıklar'],d:['Still pours what was drunk yesterday.','Dün içilen çayı hâlâ dolduruyor.'],
  up:[['Also last Tuesday','Geçen salı da dahil'],['The clock put back','Geri alınan saat'],["Grandfather's calendar",'Dedenin takvimi'],['All the yesterdays','Bütün dünler']]},
 {id:'volc',cost:31e11,rate:19e7,n:['Volcano on low heat','Kısık ateşte yanardağ'],m:['Volcanoes','Yanardağlar'],d:['A flat stone on top, a kettle on the stone.','Ağzına düz bir taş, taşın üstüne çaydanlık.'],
  up:[['A trivet of basalt','Bazalt nihale'],['The simmer dial','Kısma düğmesi'],['Two burners','İki gözlü'],['Tea before the eruption','Patlamadan önce çay']]},
 {id:'whale',cost:54e12,rate:17e8,n:['Steaming whale','Buharlı balina'],m:['Whales','Balinalar'],d:['Breathes in the sea, breathes out the boil.','Denizi içine çeker, kaynamış verir.'],
  up:[['A saucer as wide as a bay','Koy kadar tabak'],['Songs at eighty degrees','Seksen derecede şarkı'],['A calf with a small cup','Küçük fincanlı yavru'],['Seven seas, strained','Süzülmüş yedi deniz']]},
 {id:'echo',cost:95e13,rate:155e8,n:['Valley of echoes','Yankı vadisi'],m:['Valleys','Vadiler'],d:['Ask for one glass. Listen. Here come nine.','Bir bardak iste. Dinle. Dokuz tane geliyor.'],
  up:[['A louder waiter','Gür sesli garson'],['Opposite cliffs','Karşılıklı kayalar'],['An echo with manners','Terbiyeli yankı'],['It answers first','Önce o cevap veriyor']]},
 {id:'moonk',cost:17e15,rate:143e9,n:['Kettle on the Moon','Ay’daki çaydanlık'],m:['Moon kettles','Ay çaydanlıkları'],d:['Tea falls slowly there. Nobody spills.','Orada çay yavaş düşer. Kimse dökmez.'],
  up:[['Dust off the lid','Kapağın tozunu al'],['Earth as a saucer','Tabak niyetine Dünya'],['The dark side, steeped','Demlenen karanlık yüz'],['A stool for Halim','Halim’e bir tabure']]},
 {id:'dream',cost:31e16,rate:13e11,n:['Sleeping town','Uyuyan kasaba'],m:['Towns','Kasabalar'],d:['They drink it in their dreams and wash the glass.','Rüyalarında içip bardağı yıkıyorlar.'],
  up:[['Feather pillows','Kuş tüyü yastık'],['The same dream for all','Herkese aynı rüya'],['A lullaby that whistles','Islık çalan ninni'],['Nobody wakes up thirsty','Kimse susuz uyanmıyor']]},
 {id:'sun',cost:58e17,rate:12e12,n:['The Sun, as a hob','Ocak niyetine Güneş'],m:['Suns','Güneşler'],d:['Keep the handle turned away from you.','Sapını kendine doğru çevirme.'],
  up:[['Oven gloves','Fırın eldiveni'],['Turned down for the night','Gece için kısık'],['A spare Sun','Yedek Güneş'],['One glass, all the light','Bütün ışık bir bardakta']]});
MORE.push(
 ['l5','link',6e11,['Borrowed rain','Ödünç yağmur'],['Each cloud wringer makes the libraries 3% better.','Her bulut sıkacağı kütüphaneleri %3 iyileştirir.'],s=>s.h[8]>=5&&s.h[6]>=10],
 ['l6','link',2e14,['Lava for the boiler','Kazana lav'],['Each volcano makes the whales 3% better.','Her yanardağ balinaları %3 iyileştirir.'],s=>s.h[11]>=5&&s.h[10]>=10],
 ['l7','link',7e16,['A word across the night','Geceden bir ses'],['Each valley makes the moon kettles 3% better.','Her vadi Ay çaydanlıklarını %3 iyileştirir.'],s=>s.h[13]>=5&&s.h[12]>=10],
 ['l8','link',3e19,['Noon at midnight','Gece yarısı öğle'],['Each Sun makes the sleeping towns 3% better.','Her Güneş uyuyan kasabaları %3 iyileştirir.'],s=>s.h[15]>=5&&s.h[14]>=10],
 ['t7','hand',5e12,['Both elbows','İki dirsek'],['Each pour brings 4% more of a second.','Her dolduruş, saniyenin %4’ünü daha getirir.'],s=>s.taps>=3000],
 ['b4','brew',4e13,['A cloth over the pot','Demliğe havlu'],['The glass cools more slowly still.','Bardak daha da yavaş soğur.'],s=>s.run>1e13],
 ['g4','guest',9e13,['A table by the window','Cam kenarında masa'],['A big order is twice as big.','Büyük sipariş iki katına çıkar.'],s=>s.g>=30]);
/* they stay a while, and their story ends */
GUEST.push(
 {id:'bride',n:['Ayla, who is late','Geç kalan Ayla'],say:[['"The wedding is at three. What time is it?"','"Düğün saat üçte. Saat kaç?"'],['"Half past three. They can begin without me."','"Üç buçuk. Bensiz başlasınlar."'],['"It was my sister’s wedding. She came here too."','"Ablamın düğünüymüş. O da buraya geldi."']]},
 {id:'diver',n:['Mercan, from below','Aşağıdan Mercan'],say:[['"Down there everything is tea, only cold and salty."','"Aşağıda her şey çay, yalnız soğuk ve tuzlu."'],['"I met a whale. It asked after you."','"Bir balinayla tanıştım. Seni sordu."'],['"It sends this spoon. It says you will know."','"Bu kaşığı yolladı. Sen anlarmışsın."']]},
 {id:'tailor',n:['Bedri, the tailor','Terzi Bedri'],say:[['"This tablecloth is four centimetres sad."','"Bu örtü dört santim üzgün."'],['"I took your shadow in a little. Better?"','"Gölgeni biraz daralttım. Nasıl?"'],['"I have sewn a pocket for the steam."','"Buhara bir cep diktim."']]},
 {id:'kid',n:['Defne, who is seven','Yedi yaşındaki Defne'],say:[['"Mine with more water. And a straw."','"Benimki açık olsun. Bir de pipet."'],['"I counted the sugar. It is less now."','"Şekerleri saydım. Şimdi daha az."'],['"When I grow up I will be a teapot."','"Büyüyünce demlik olacağım."']]});
/* the colour a guest asks for: [from, to] on the gauge */
const WANT={pale:{n:['pale','açık'],r:[12,45]},red:{n:['the perfect red','tavşan kanı'],r:null},dark:{n:['dark','koyu'],r:[84,101]}};
AIMS.find(a=>a[0]==='m3')[2]=['Serve every guest once','Her misafire bir kez çay ver'];
AIMS.push(
 ['p1',['A new tin','Yeni teneke'],['Open a new tin of tea','Yeni bir çay tenekesi aç'],s=>s.tins>=1],
 ['p2',['A shelf of tins','Teneke rafı'],['Open 5 tins','5 teneke aç'],s=>s.tins>=5],
 ['p3',['Evergreen','Her dem taze'],['Gather 100 leaves','100 yaprak topla'],s=>s.got>=100],
 ['p4',['The whole plant','Bütün fidan'],['Use 10 kinds of leaf','10 çeşit yaprak kullan'],s=>Object.keys(s.lf).length>=10],
 ['n6',['More than the sea','Denizden çok'],['1 quadrillion glasses in all','Toplam 1 katrilyon bardak'],s=>s.all>=1e15],
 ['n7',['More than the sand','Kumdan çok'],['1 quintillion glasses in all','Toplam 1 kentilyon bardak'],s=>s.all>=1e18],
 ['n8',['There are no more words','Söz bitti'],['1 sextillion glasses in all','Toplam 1 sekstilyon bardak'],s=>s.all>=1e21],
 ['r4',['The street cannot hear itself','Sokak kendini duymuyor'],['100 billion a second','Saniyede 100 milyar'],s=>s.cps>=1e11],
 ['i1',['Overdue','Günü geçmiş'],['25 libraries','25 kütüphane'],s=>s.h[8]>=25],
 ['i2',['Simmering','Kısık ateşte'],['10 volcanoes','10 yanardağ'],s=>s.h[10]>=10],
 ['i3',['A pod','Balina sürüsü'],['10 whales','10 balina'],s=>s.h[11]>=10],
 ['i4',['One small sip','Küçük bir yudum'],['A kettle on the Moon','Ay’da bir çaydanlık'],s=>s.h[13]>=1],
 ['i5',['Mind the handle','Sapına dikkat'],['Put the kettle on the Sun','Çaydanlığı Güneş’e koy'],s=>s.h[15]>=1],
 ['w1',['Just as they like it','Tam istediği gibi'],['Give 10 guests the colour they asked for','10 misafire istediği renkte çay ver'],s=>s.x.just>=10],
 ['x6',['All by itself','Kendi kendine'],['Reached a million in a tin without pouring once','Bir tenekede hiç doldurmadan milyona vardın'],s=>s.run>=1e6&&s.x.idle===1,1]);
NEWS.push(
 [s=>s.h[8]>0,['Library asks for quiet. The glasses ring anyway.','Kütüphane sessizlik istedi. Bardaklar yine şıngırdıyor.']],
 [s=>s.h[9]>0,["Yesterday's paper sold out today.",'Dünün gazetesi bugün tükendi.']],
 [s=>s.h[9]>=10,['Town clock asks which day you mean.','Kasaba saati hangi günü kastettiğinizi soruyor.']],
 [s=>s.h[10]>0,['Volcano turned down a little. Thanks the neighbours.','Yanardağ biraz kısıldı. Komşulara teşekkür etti.']],
 [s=>s.h[11]>0,['Whale surfaces, asks for two sugars, dives.','Balina su üstüne çıktı, iki şeker istedi, daldı.']],
 [s=>s.h[12]>0,['"One tea!" ... one tea ... one tea ... "Three teas."','"Bir çay!" ... bir çay ... bir çay ... "Üç çay."']],
 [s=>s.h[13]>0,['Footprints on the Moon lead to a kettle and back.','Ay’daki ayak izleri bir çaydanlığa gidip dönüyor.']],
 [s=>s.h[14]>0,['Town sleeps through its own festival. Glasses were empty by morning.','Kasaba kendi şenliğinde uyudu. Sabah bardaklar boştu.']],
 [s=>s.h[15]>0,['Sunrise four minutes late: the kettle was not ready.','Güneş dört dakika geç doğdu: çaydanlık hazır değildi.']],
 [s=>s.tins>0,['Old tin keeps buttons now. Everybody’s does.','Eski tenekede artık düğme duruyor. Herkesinki öyle.']],
 [s=>s.tins>2,['A street that remembers: "You again. The usual?"','Hatırlayan sokak: "Yine sen. Her zamankinden mi?"']],
 [s=>s.met.bride>2,['Two sisters seen leaving a wedding. Both wanted tea.','İki kız kardeş düğünden çıkarken görüldü. İkisi de çay istedi.']]);
/* the leaves: what they cost, what they change; they stay from tin to tin */
const LEAF=[
 ['f1',1,['The drawer was full','Çekmece doluydu'],['Every tin starts with 10 spoons and 5 teapots.','Her teneke 10 kaşık ve 5 demlikle başlar.']],
 ['f2',2,['Warm from last time','Önceki çayın sıcağı'],['The glass never goes quite cold.','Bardak hiç tam soğumaz.']],
 ['f3',3,['A second pourer','İkinci çaycı'],['A hand pours once a second by itself.','Bir el saniyede bir kendi kendine doldurur.']],
 ['f4',4,['Practised hands','Alışkın eller'],['The first upgrade of every helper is free.','Her yardımcının ilk yükseltmesi bedava.']],
 ['f5',4,['The guest book','Misafir defteri'],['Guests come twice as often.','Misafir iki kat sık gelir.']],
 ['f6',5,['Somebody likes it dark','Koyu seven de var'],['Dark tea is worth ×1.4 instead of ×1.','Koyu çay ×1 yerine ×1,4 eder.']],
 ['f7',6,['The sleepless kettle','Uyumayan çaydanlık'],['Without you: 48 hours at full speed, from the start.','Sen yokken 48 saat tam hız, en baştan.']],
 ['f8',8,['Both hands full','İki eli dolu'],['A guest brings two things.','Misafir iki şey getirir.']],
 ['f9',9,['Known by its colour','Renginden belli'],['The perfect red starts at ×2.5.','Tavşan kanı ×2,5’ten başlar.']],
 ['fa',10,['A cat that pays rent','Kira ödeyen kedi'],['Stroke the cat: everything ×2 for 30 seconds, every 5 minutes.','Kediyi okşa: 30 saniye her şey ×2, 5 dakikada bir.']],
 ['fb',12,['A fair price','Helal fiyat'],['Each next helper costs a little less.','Sonraki her yardımcı biraz daha ucuz.']],
 ['fc',14,['Good neighbours','İyi komşular'],['Each kind of helper you have makes all of them 5% better.','Elindeki her yardımcı türü hepsini %5 iyileştirir.']],
 ['fd',16,['Old agreements','Eski anlaşmalar'],['What links helpers stays from tin to tin.','Yardımcıları bağlayan yükseltmeler tenekeden tenekeye kalır.']],
 ['fe',20,['A hundred is a crowd','Yüz kişi kalabalıktır'],['Helpers double again at 100, 150 and 200.','Yardımcılar 100, 150 ve 200’de yine ikiye katlanır.']],
 ['ff',30,['Second flush','İkinci sürgün'],['Each leaf ever gathered gives 4% instead of 3%.','Toplanan her yaprak %3 yerine %4 verir.']],
 ['fg',45,['The tea remembers','Çay hatırlar'],['Every tin starts with 25 of the first eight helpers.','Her teneke ilk sekiz yardımcıdan 25’er taneyle başlar.']]];
