/* Patika: the seven mountains, their fifty-six trails, the five bikes. Words are [English, Turkish]. */
'use strict';
/* look: sky top, sky low, sun colour, shade colour, fog colour and reach; ground: a low, b high, rock, dirt (trail), edge (worn rim); trees: kind and how many */
const MOUNTS=[
 {k:'thyme',n:['Thyme Slope','Kekik Yamacı'],d:['Warm meadows, pines and grazing goats. A good place to learn.','Ilık çayırlar, çamlar, otlayan keçiler. Öğrenmek için güzel yer.'],need:0,
  sky:[0x3f8fc4,0xcfe8e6],sun:0xfff0cc,shade:0x6f93b8,fog:0xbfdcdc,far:210,dir:[-.5,.74,.34],ground:[0x7fa243,0x9dbb58,0x9a9488,0xb98d5c,0x8f9a48],slope:.27,rough:6,terr:.35,step:6,trees:[['pine',.5],['beech',.22],['bush',.5]],rocks:.16,small:['tuft','flower'],liquid:'water',wet:.6,beast:'goat',air:'pollen',mix:{ramp:3,log:1,rocks:1,drop:1,rolls:3}},
 {k:'copper',n:['Copper Wood','Bakır Orman'],d:['Beeches in autumn. Leaves hide the roots.','Sonbaharda kayınlar. Yapraklar kökleri saklar.'],need:8,
  sky:[0x7c9fb6,0xf3dcb4],sun:0xffd898,shade:0x8a7f9c,fog:0xe6cda6,far:170,dir:[.62,.5,.3],ground:[0xa5793a,0xb98a44,0x857a72,0x8a6040,0x96683a],slope:.29,rough:7,terr:.4,step:6,trees:[['beechR',.55],['beechO',.55],['birch',.22],['bush',.2]],rocks:.14,small:['leaf','tuft','shroom'],liquid:'water',wet:.7,beast:'fox',air:'leaves',mix:{ramp:2,log:4,rocks:1,drop:1,rolls:2}},
 {k:'salt',n:['Salt Canyon','Tuz Kanyonu'],d:['Red steps of stone under a hard sun. Mind the edges.','Sert güneş altında kızıl taş basamaklar. Kenarlara dikkat.'],need:20,
  sky:[0x2f78b8,0xf2d2a8],sun:0xffeac0,shade:0x8d78a8,fog:0xecc79c,far:260,dir:[-.35,.8,-.3],ground:[0xcf8248,0xdb9a5c,0xb75f38,0xe3b57c,0xc4783e],slope:.3,rough:5,terr:.95,step:7.5,trees:[['juniper',.16],['cactus',.14],['dead',.06]],rocks:.34,small:['drytuft'],liquid:'dry',wet:.4,beast:'lizard',air:'dust',mix:{ramp:3,log:0,rocks:2,drop:4,rolls:1}},
 {k:'moss',n:['Moss Hollow','Yosun Çukuru'],d:['It has rained here for a week. Streams everywhere.','Burada bir haftadır yağmur var. Her yan dere.'],need:34,
  sky:[0x5f7f86,0xb4c8bc],sun:0xdfe8d2,shade:0x5f7d80,fog:0x9fb7ac,far:115,dir:[.3,.86,.3],ground:[0x4f7a3c,0x6a8f46,0x5f6b62,0x6b5138,0x55683a],slope:.3,rough:8,terr:.55,step:6.5,trees:[['mossy',.5],['pineD',.42],['fern',.9],['bush',.2]],rocks:.24,small:['fern','shroom','tuft'],liquid:'water',wet:1.7,beast:'deer',air:'rain',mix:{ramp:1,log:3,rocks:2,drop:2,rolls:1}},
 {k:'ember',n:['Black Chimney','Kara Baca'],d:['The mountain still breathes. Keep off the red.','Dağ hâlâ soluyor. Kırmızıya basma.'],need:50,
  sky:[0x2a2230,0xc2603a],sun:0xffb07a,shade:0x574a68,fog:0x8c4a3c,far:150,dir:[.55,.42,-.5],ground:[0x5a5058,0x6c5f64,0x403a44,0x94806f,0x4c444c],slope:.33,rough:6,terr:.75,step:7,trees:[['dead',.2],['basalt',.3]],rocks:.4,small:['ash','emberbush'],liquid:'lava',wet:1.1,beast:'crow',air:'embers',mix:{ramp:3,log:0,rocks:3,drop:3,rolls:1}},
 {k:'fairy',n:['Pale Towers','Solgun Kuleler'],d:['Stone hats at dawn, and balloons going up between them.','Şafakta taş şapkalar, aralarından yükselen balonlar.'],need:68,
  sky:[0x6a78b8,0xffc9a8],sun:0xffcfa0,shade:0x8f86b4,fog:0xf0bfa8,far:240,dir:[-.72,.34,.3],ground:[0xe2c7a2,0xeed9b6,0xcfae8c,0xf3e2c4,0xcdb283],slope:.28,rough:9,terr:.6,step:6,trees:[['tower',.16],['towerS',.16],['poplar',.1],['bush',.16]],rocks:.14,small:['drytuft','flower'],liquid:'dry',wet:.5,beast:'pigeon',air:'pollen',mix:{ramp:4,log:0,rocks:1,drop:3,rolls:3}},
 {k:'white',n:['White Crown','Ak Doruk'],d:['Snow, ice and green fire in the sky. The last mountain.','Kar, buz ve gökte yeşil ateş. Son dağ.'],need:88,
  sky:[0x17284e,0x7fa4c4],sun:0xdbe6ff,shade:0x5c76a8,fog:0x8fabc8,far:170,dir:[-.4,.6,-.45],ground:[0xe3ecf4,0xf6fafd,0x6f7c92,0x93aac4,0xb7c9da],slope:.315,rough:7,terr:.6,step:7,trees:[['pineS',.46],['deadS',.06],['ice',.07]],rocks:.24,small:['snowlump'],liquid:'ice',wet:1,beast:'hare',air:'snow',aurora:1,mix:{ramp:3,log:1,rocks:2,drop:4,rolls:2}}];
/* top m/s, push, grip, land: how hard a landing it takes, hit: how hard a knock, turn, hop, drag: how much soft ground slows it */
/* who rides: each changes the bike a little; `glide` is how gently one can float with the hop held */
const RIDERS=[{k:'deniz',n:['Deniz','Deniz'],d:['Good at everything','Her işte iyi'],push:1,top:1,hop:1,land:1,air:1,glide:3.6,shirt:0},
  {k:'ada',n:['Ada','Ada'],d:['Jumps high','Yükseğe sıçrar'],push:.97,top:1,hop:1.35,land:1.05,air:1,glide:3.2,shirt:1},
  {k:'kaya',n:['Kaya','Kaya'],d:['Fast and hard to shake off','Hızlı ve sağlam'],push:1.12,top:1.08,hop:.9,land:1.2,air:.85,glide:5,shirt:2},
  {k:'yel',n:['Yel','Yel'],d:['Floats far on the wind','Rüzgârda uzağa süzülür'],push:.95,top:.98,hop:1.1,land:.95,air:1.4,glide:1.8,shirt:3}];
const BIKES=[
 {k:'goat',n:['Goat','Keçi'],need:0,d:['A plain steel bike that forgives most things.','Çoğu şeyi affeden sade, çelik bir bisiklet.'],top:13.5,push:4.6,grip:1,land:9.6,hit:4,turn:1,hop:3.6,drag:1,c:[0xd8482f,0xf2e3c2],tyre:.05,sus:.3},
 {k:'hound',n:['Greyhound','Tazı'],need:14,d:['Light and quick. Hates hard landings.','Hafif ve hızlı. Sert inişi sevmez.'],top:16.5,push:6,grip:.94,land:7.9,hit:3.2,turn:1.06,hop:4,drag:1.15,c:[0x1f6f8f,0xf6c445],tyre:.038,sus:.15},
 {k:'bull',n:['Bull','Boğa'],need:36,d:['Long springs at both ends. Drops are its food.','İki ucunda uzun yaylar. Uçurum onun yemi.'],top:14.5,push:3.7,grip:1.06,land:14,hit:6,turn:.92,hop:3,drag:.95,c:[0x2d2d35,0xe2592b],tyre:.062,sus:1},
 {k:'swallow',n:['Swallow','Kırlangıç'],need:66,d:['Steers in the air and hops like a spring.','Havada döner, yay gibi sıçrar.'],top:14.5,push:4.8,grip:1,land:11,hit:4,turn:1.12,hop:5.2,drag:1,c:[0x7a3fa0,0x9fe0c8],tyre:.05,sus:.7,air:2.6},
 {k:'badger',n:['Badger','Porsuk'],need:104,d:['Fat tyres that hold on snow, sand and wet stone.','Karda, kumda ve ıslak taşta tutan kalın tekerler.'],top:13.5,push:4.8,grip:1.34,land:11,hit:5,turn:1,hop:3.5,drag:.55,c:[0x3f7d4a,0xf0e6d0],tyre:.11,sus:.45}];
/* each trail: its name and the page of the keeper's logbook that lies at its end */
const TRAILS=[
/* Thyme Slope */
 [['Goat Gate','Keçi Kapısı'],['First day as keeper. They gave me a broom, a bell and seven mountains.','Bekçiliğin ilk günü. Bir süpürge, bir çan ve yedi dağ verdiler.']],
 [['Shepherd’s Bend','Çoban Dönemeci'],['The shepherd hangs a bell on every goat so that fog cannot steal one. Clever man.','Çoban, sis çalmasın diye her keçiye bir çan asıyor. Akıllı adam.']],
 [['Bee Line','Arı Hattı'],['I hung my bell on a post where two paths part. Somebody rang it by evening.','Çanımı iki yolun ayrıldığı direğe astım. Akşama kalmadan biri çaldı.']],
 [['Warm Stones','Ilık Taşlar'],['A girl came down on a bike with no brakes. She said brakes were for people with time.','Freni olmayan bir bisikletle bir kız indi. Fren, vakti olanlar içinmiş.']],
 [['Three Pines','Üç Çam'],['Gave her my old brake blocks. Her name is Defne. She paid me in plums.','Ona eski fren pabuçlarımı verdim. Adı Defne. Erikle ödedi.']],
 [['Cloud Shade','Bulut Gölgesi'],['Three bells on every trail from now on, off the easy line. The easy line needs no bell.','Bundan sonra her patikaya üç çan, kolay yolun dışına. Kolay yola çan gerekmez.']],
 [['Old Terrace','Eski Seki'],['Found a wall nobody remembers building. I swept it anyway.','Kimsenin yaptığını hatırlamadığı bir duvar buldum. Yine de süpürdüm.']],
 [['Evening Milk','Akşam Sütü'],['Defne rides down before the milk goes warm. I open the gate and count to forty.','Defne süt ılımadan iniyor. Kapıyı açıp kırka kadar sayıyorum.']],
/* Copper Wood */
 [['Leaf Fall','Yaprak Dökümü'],['Swept the trail at dawn. By noon it was gone under leaves again. I think the wood is laughing.','Patikayı şafakta süpürdüm. Öğleye yine yaprak altında. Orman gülüyor sanırım.']],
 [['Root Stairs','Kök Merdiven'],['A fallen beech can be cut or can be jumped. I left the saw at home.','Devrilen kayın ya kesilir ya atlanır. Testereyi evde bıraktım.']],
 [['Fox Door','Tilki Kapısı'],['The fox uses my trail every night. She never leaves it dirty.','Tilki her gece patikamı kullanıyor. Hiç kirli bırakmıyor.']],
 [['Copper Turn','Bakır Viraj'],['Defne asked why the bells. I said: so that you can tell me which way you went.','Defne çanların sebebini sordu. Hangi yoldan gittiğini bileyim diye, dedim.']],
 [['Charcoal Row','Kömürcü Sırası'],['The charcoal burners are gone, their flat places remain. Good landings.','Kömürcüler gitti, düzlükleri kaldı. Güzel iniş yerleri.']],
 [['Two Birches','İki Huş'],['She broke a wheel here. We carried the bike home and the wheel rolled ahead of us.','Burada tekeri kırdı. Bisikleti taşıdık, teker önümüzden yuvarlandı.']],
 [['Mushroom Rain','Mantar Yağmuru'],['Rule of the wood: what is red, leave. What is late, leave sooner.','Ormanın kuralı: kırmızıysa bırak. Geç olduysa daha çabuk bırak.']],
 [['Last Warm Day','Son Ilık Gün'],['Sat on the step of the hut. Heard three bells, far apart. All three in order.','Kulübenin eşiğine oturdum. Üç çan duydum, aralıklı. Üçü de sırayla.']],
/* Salt Canyon */
 [['First Step','İlk Basamak'],['No trees to hide behind. The canyon sees every mistake and says it twice.','Arkasına saklanacak ağaç yok. Kanyon her hatayı görür ve iki kez söyler.']],
 [['Dry River','Kuru Dere'],['A river with no water still goes somewhere. I followed it and found a better line.','Suyu olmayan dere de bir yere gider. Peşinden gidip daha iyi bir yol buldum.']],
 [['Red Shelf','Kızıl Raf'],['Measured the big step with a rope. Then with a shorter rope, to sleep better.','Büyük basamağı iple ölçtüm. Sonra rahat uyumak için daha kısa bir iple.']],
 [['Lizard Street','Kertenkele Sokağı'],['Water: two bottles. One for me, one for whoever did not bring any.','Su: iki şişe. Biri bana, biri getirmeyene.']],
 [['Echo Wall','Yankı Duvarı'],['Hung a bell where the wall answers it. One ring, four bells. Cheap work.','Duvarın karşılık verdiği yere çan astım. Bir vuruş, dört çan. Ucuz iş.']],
 [['Salt Table','Tuz Sofrası'],['Defne brought others with her today. I counted five helmets and one cooking pot.','Defne bugün yanında başkalarını getirdi. Beş kask, bir tencere saydım.']],
 [['Long Edge','Uzun Kenar'],['The pot girl is the fastest. I have stopped judging hats.','Tencereli kız en hızlıları. Başlığa göre hüküm vermeyi bıraktım.']],
 [['Red Silence','Kızıl Sessizlik'],['At noon even the bells are too hot to ring. We waited in the shade and told lies.','Öğlen çanlar bile çalınmayacak kadar sıcak. Gölgede bekleyip yalan anlattık.']],
/* Moss Hollow */
 [['Wet Gate','Islak Kapı'],['Rain. Swept water from one side to the other.','Yağmur. Suyu bir yandan öbür yana süpürdüm.']],
 [['Nine Streams','Dokuz Dere'],['Built a bridge of three planks. The stream looked at it and moved over.','Üç tahtadan köprü yaptım. Dere ona baktı, yana kaydı.']],
 [['Deer Stair','Geyik Merdiveni'],['The deer knew this way long before me. I only took the branches off.','Geyik bu yolu benden çok önce biliyordu. Ben yalnız dalları aldım.']],
 [['Green Room','Yeşil Oda'],['You can lose the trail here in ten steps. So: bells lower, closer, louder.','Burada patika on adımda kaybolur. Onun için çanlar alçak, yakın, gür.']],
 [['Slow Water','Yavaş Su'],['A boy waited beside a bell for an hour and was found by dark. That is what they are for.','Bir çocuk çanın yanında bir saat bekledi, karanlıkta bulundu. Çanlar bunun için.']],
 [['Hanging Ferns','Asılı Eğreltiler'],['His father came up with bread. We did not talk much. It was good bread.','Babası ekmekle çıkageldi. Pek konuşmadık. Ekmek güzeldi.']],
 [['Drum Rain','Davul Yağmuru'],['My knees tell the weather now. They say: more.','Artık havayı dizlerim söylüyor. Diyorlar ki: daha var.']],
 [['Under the Falls','Çağlayan Altı'],['Defne swept the upper half without being asked. She sweeps better than I do.','Defne üst yarıyı sormadan süpürdü. Benden iyi süpürüyor.']],
/* Black Chimney */
 [['Warm Ground','Sıcak Toprak'],['The snow never stays here. Neither should you.','Burada kar tutmaz. Sen de durma.']],
 [['Glass Path','Cam Patika'],['Black glass on the turns. I carried four sacks away and left the fifth as a lesson.','Virajlarda kara cam. Dört çuval taşıdım, beşinciyi ders olsun diye bıraktım.']],
 [['Crow Court','Karga Mahkemesi'],['The crows have learned the sound of the bell. They ring it for fun.','Kargalar çanın sesini öğrendi. Keyif için çalıyorlar.']],
 [['Red Vein','Kızıl Damar'],['The red line moved a hand’s width since spring. I moved the trail two.','Kırmızı çizgi bahardan beri bir karış kaydı. Ben patikayı iki karış kaydırdım.']],
 [['Organ Pipes','Org Boruları'],['Wind in the stone pipes at night. First time I did not sleep and did not mind.','Gece taş borularda rüzgâr. İlk kez uyumadım ve aldırmadım.']],
 [['Ash Field','Kül Tarlası'],['They offered me a road for the trucks. I offered them tea. We are still at the tea.','Kamyonlar için yol önerdiler. Ben çay önerdim. Hâlâ çaydayız.']],
 [['Slow Fire','Ağır Ateş'],['Forty riders came and stood on the trail. No shouting. The trucks turned round.','Kırk sürücü gelip patikada durdu. Bağırmadan. Kamyonlar geri döndü.']],
 [['The Chimney','Baca'],['Defne asked who pays me. I had to think. Nobody has, for eleven years.','Defne parayı kimin verdiğini sordu. Düşünmem gerekti. On bir yıldır kimse.']],
/* Pale Towers */
 [['Stone Hats','Taş Şapkalar'],['Every tower here wears a hat. I took mine off, to be polite.','Buradaki her kulenin şapkası var. Nezaketen ben benimkini çıkardım.']],
 [['Dovecote','Güvercinlik'],['People cut windows for pigeons before they cut any for themselves.','İnsanlar kendilerinden önce güvercinlere pencere oymuş.']],
 [['First Balloon','İlk Balon'],['A balloon came down in my bean field. We had beans for forty.','Bir balon fasulye tarlama indi. Kırk kişilik fasulye pişti.']],
 [['Soft Ridge','Yumuşak Sırt'],['The stone here is softer than it looks. So is the blacksmith. He casts my bells for nothing.','Buranın taşı göründüğünden yumuşak. Demirci de öyle. Çanlarımı bedava döküyor.']],
 [['Morning Oven','Sabah Fırını'],['Counted the bells: one hundred and forty. Somebody has been adding some.','Çanları saydım: yüz kırk. Birileri ekliyormuş.']],
 [['Between Two Towers','İki Kule Arası'],['It is the pot girl. Her bells have little pots scratched on them.','Tencereli kızmış. Çanlarının üstünde çizilmiş küçük tencereler var.']],
 [['Dust and Honey','Toz ve Bal'],['My hands shake in the morning. The broom does not mind.','Sabahları ellerim titriyor. Süpürge aldırmıyor.']],
 [['The Long Morning','Uzun Sabah'],['Walked up, did not walk down. Defne took me on the back of the bike. I rang all three.','Yürüyerek çıktım, yürüyerek inmedim. Defne beni bisikletin arkasına aldı. Üçünü de ben çaldım.']],
/* White Crown */
 [['Snow Door','Kar Kapısı'],['The last mountain. I have swept snow for nobody, and it was worth it.','Son dağ. Hiç kimse için kar süpürdüm, değdi.']],
 [['Blue Ice','Mavi Buz'],['On ice you do not steer. You ask.','Buzda direksiyon kırılmaz. Rica edilir.']],
 [['Hare Track','Tavşan İzi'],['Followed a hare’s track. It ended in the middle of a white field. Clever, or eagle.','Bir tavşan izini sürdüm. Bembeyaz düzlüğün ortasında bitti. Ya akıllıydı ya kartal.']],
 [['Frozen Mill','Donmuş Değirmen'],['Left my key on the nail. Defne knows which nail.','Anahtarımı çiviye bıraktım. Defne hangi çivi olduğunu bilir.']],
 [['Green Fire','Yeşil Ateş'],['Green fire over the crown tonight. I rang a bell so that it would know we were here.','Bu gece dorukta yeşil ateş var. Burada olduğumuzu bilsin diye çan çaldım.']],
 [['White Steps','Ak Basamaklar'],['If you read this, you came by the hard way. There was no other. I looked.','Bunu okuyorsan zor yoldan geldin. Başkası yoktu. Ben baktım.']],
 [['Thin Ridge','İnce Sırt'],['New writing: Salih stopped on the step this winter. I am Defne. I have the broom.','Yeni bir el yazısı: Salih bu kış eşikte kaldı. Ben Defne. Süpürge bende.']],
 [['The Keeper’s Way','Bekçinin Yolu'],['One hundred and sixty-eight bells. I rang every one. If you heard them, sweep a little as you go.','Yüz altmış sekiz çan. Hepsini çaldım. Duyduysan, geçerken biraz süpür.']]];
const TOTAL=TRAILS.length;
const WHY={tree:['Tree','Ağaç'],rock:['Rock','Kaya'],log:['Log','Kütük'],land:['Landed too hard','Çok sert iniş'],water:['Into the water','Suya düştün'],lava:['Too hot','Çok sıcak'],lost:['Too far from the trail','Patikadan çok uzak'],fall:['A long way down','Aşağısı uzunmuş'],side:['Landed sideways','Yan indin']};
