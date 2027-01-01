/* The labels, the streets, the rivals. c price in matches, p light, w carried by the wind. */
const t=K.t,CARD={
  match:{c:1,p:2,t:t('Safety match','Kibrit'),d:t('Plain and honest.','Sade ve dürüst.')},
  moth:{c:1,p:1,w:1,t:t('Moth','Pervane'),d:t('Drifts. +2 each time the wind carries it.','Sürüklenir. Rüzgâr her taşıdığında +2.')},
  boat:{c:1,p:3,w:1,t:t('Paper boat','Kâğıt gemi'),d:t('Drifts.','Sürüklenir.')},
  owl:{c:1,p:1,t:t('Owl','Baykuş'),d:t('When lit: one more match next round.','Yanınca: gelecek el bir kibrit fazla.')},
  cat:{c:2,p:2,t:t('Alley cat','Sokak kedisi'),d:t('When lit: +3 if the rival lit one here this round.','Yanınca: rakip bu el buraya kart koyduysa +3.')},
  candle:{c:2,p:6,t:t('Candle','Mum'),d:t('Burns down by 1 after every round.','Her elin sonunda 1 azalır.')},
  kite:{c:2,p:2,w:1,t:t('Kite','Uçurtma'),d:t('Drifts. Your others where it lands get +1.','Sürüklenir. Konduğu yerdeki kartların +1 alır.')},
  umbrella:{c:2,p:2,t:t('Umbrella','Şemsiye'),d:t('While lit: yours here do not drift and cannot be dimmed.','Yandıkça: buradaki kartların sürüklenmez, söndürülemez.')},
  vane:{c:2,p:3,t:t('Weathercock','Rüzgâr gülü'),d:t('When lit: turns this round\u2019s wind round.','Yanınca: bu elin rüzgârını ters çevirir.')},
  lantern:{c:3,p:2,t:t('Lantern','Fener'),d:t('While lit: your others here give +1.','Yandıkça: buradaki öbür kartların +1 verir.')},
  teapot:{c:3,p:3,t:t('Teapot','Çaydanlık'),d:t('When lit: your others here get +1.','Yanınca: buradaki öbür kartların +1 alır.')},
  bucket:{c:3,p:3,t:t('Fire bucket','Yangın kovası'),d:t('When lit: the rival\u2019s brightest here loses 3.','Yanınca: rakibin buradaki en parlağı 3 kaybeder.')},
  swallow:{c:3,p:6,w:1,t:t('Swallow','Kırlangıç'),d:t('Drifts.','Sürüklenir.')},
  anchor:{c:3,p:4,t:t('Anchor','Çapa'),d:t('While lit: nothing drifts away from here.','Yandıkça: buradan hiçbir şey sürüklenmez.')},
  rooster:{c:4,p:3,t:t('Rooster','Horoz'),d:t('When lit: +1 for every round so far.','Yanınca: oynanan her el için +1.')},
  lighthouse:{c:4,p:3,t:t('Lighthouse','Deniz feneri'),d:t('While lit: yours in the streets beside give +1.','Yandıkça: yan sokaklardaki kartların +1 verir.')},
  train:{c:4,p:7,t:t('Steam train','Kara tren'),d:t('Heavy and bright.','Ağır ve parlak.')},
  balloon:{c:4,p:7,w:1,t:t('Balloon','Balon'),d:t('Drifts.','Sürüklenir.')},
  accordion:{c:5,p:5,t:t('Accordion','Akordeon'),d:t('When lit: +2 for each time the wind carried one of yours.','Yanınca: rüzgârın taşıdığı her kartın için +2.')},
  whale:{c:5,p:9,t:t('Whale','Balina'),d:t('Nothing moves it.','Onu hiçbir şey oynatmaz.')},
  fireworks:{c:5,p:4,t:t('Fireworks','Havai fişek'),d:t('When lit: yours in the other streets get +1.','Yanınca: öbür sokaklardaki kartların +1 alır.')},
  elephant:{c:6,p:13,t:t('Elephant','Fil'),d:t('The largest label in the box.','Kutudaki en büyük etiket.')},
  comet:{c:6,p:7,t:t('Comet','Kuyruklu yıldız'),d:t('When lit: every rival card loses 1.','Yanınca: rakibin bütün kartları 1 kaybeder.')},
  spark:{c:0,p:2,t:t('Spark','Kıvılcım'),d:t('It jumped off the rails.','Raylardan sıçradı.')}};
const PLACE={
  square:{t:t('Old square','Eski meydan'),d:t('An ordinary street.','Sıradan bir sokak.')},bakery:{t:t('Bakery lane','Fırın sokağı'),d:t('Cards of 1 or 2 matches give +1.','1 ve 2 kibritlik kartlar +1 verir.')},bridge:{t:t('Windy bridge','Rüzgârlı köprü'),d:t('What drifts in gets +2.','Sürüklenip gelen +2 alır.')},
  arcade:{t:t('Arcade','Pasaj'),d:t('No wind in here.','İçeride rüzgâr yok.')},tannery:{t:t('Tannery','Tabakhane'),d:t('Every card gives 1 less.','Her kart 1 eksik verir.')},theatre:{t:t('Theatre','Tiyatro'),d:t('\u201cWhen lit\u201d happens twice.','\u201cYanınca\u201d iki kez olur.')},
  tower:{t:t('Clock tower','Saat kulesi'),d:t('Cards of 5 or 6 matches give +3.','5 ve 6 kibritlik kartlar +3 verir.')},market:{t:t('Fish market','Balık pazarı'),d:t('Room for three each.','Kişi başı üç kartlık yer.')},station:{t:t('Station','İstasyon'),d:t('After round 4 a spark joins both sides.','4. elden sonra iki yana birer kıvılcım.')},well:{t:t('Well street','Kuyu sokağı'),d:t('After a round the newest card here gets +1.','Her elden sonra buradaki en yeni kart +1 alır.')}};
const START=['match','boat','moth','cat','candle','kite','lantern','teapot','train','rooster','whale','elephant'];
const RIVAL=[
  {id:'lamp',t:t('The Lamplighter','Fenerci'),d:t('Lights the same streets every night, in the same order.','Her gece aynı sokakları aynı sırayla yakar.'),pic:'lantern',noise:.5,col:'#e0a029',deck:['match','boat','cat','candle','owl','lantern','teapot','swallow','train','rooster','whale','elephant'],place:['square','bakery','tower']},
  {id:'moths',t:t('The Moth Collector','Pervaneci'),d:t('Lets the wind do the work. Watch the arrows.','İşi rüzgâra bırakır. Oklara bak.'),pic:'moth',noise:.42,col:'#e58a78',deck:['moth','boat','owl','kite','vane','umbrella','swallow','lantern','balloon','lighthouse','accordion','comet'],place:['bridge','square','theatre']},
  {id:'watch',t:t('The Night Watchman','Gece Bekçisi'),d:t('Carries a bucket, and no patience for bright things.','Elinde kova var, parlak şeylere sabrı yok.'),pic:'bucket',noise:.3,col:'#7fb0a6',deck:['match','cat','candle','umbrella','vane','bucket','anchor','teapot','train','rooster','fireworks','comet'],place:null}];
const GAIN=['owl','umbrella','vane','bucket','swallow','anchor','lighthouse','balloon','accordion','fireworks','comet'];
