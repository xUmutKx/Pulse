/* Potion House, the big one: what there is. Words are English|Turkish. */
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e;
// ---------------------------------------------------------------- effects: id | en | tr | colour | worth | glyph | who asks (en ~ tr ; en ~ tr)
const FXT=`heal|Healing|Şifa|a8443a|16|M12 5v14M5 12h14M12 2a10 10 0 1 0 .01 0|I fell off my own roof. The cat pushed me.~Kendi damımdan düştüm. Kedi itti.;My knee sings when I walk. Badly.~Dizim yürürken türkü söylüyor. Kötü söylüyor.
might|Strength|Güç|b0562c|17|M4 9v6M7 7v10M17 7v10M20 9v6M7 12h10|Tomorrow I carry a piano. Up a tower.~Yarın piyano taşıyacağım. Kuleye.;The jar will not open. It has been a week.~Kavanoz açılmıyor. Bir hafta oldu.
sleep|Sleep|Uyku|4a5a8c|16|M6 5h7l-7 8h7M14 13h5l-5 6h5|I count sheep. They know my name now.~Koyun sayıyorum. Artık adımı biliyorlar.;The baby drums. All night. On me.~Bebek davul çalıyor. Bütün gece. Üstümde.
light|Light|Işık|c89a34|16|M12 8a4 4 0 1 0 .01 0M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M5 19l2-2|My cellar has a stair I only find by falling.~Mahzende yalnız düşünce bulduğum bir basamak var.;Candles are dear, and I read big books.~Mum pahalı, kitaplarım kalın.
calm|Calm|Huzur|5f8c7a|17|M3 9c3-4 6 4 9 0s6-4 9 0M3 15c3-4 6 4 9 0s6-4 9 0|My sister is coming to stay. For the winter.~Kız kardeşim kalmaya geliyor. Bütün kış.;I shout at pigeons. They shout back.~Güvercinlere bağırıyorum. Onlar da bana.
swift|Swiftness|Çeviklik|7a9a3c|18|M4 7h9M2 12h11M4 17h9M13 5l7 7-7 7|I deliver letters. The dogs deliver me.~Mektup dağıtıyorum. Köpekler de beni.;The egg race is on Sunday.~Pazar günü yumurta yarışı var.
frost|Frost|Buz|6a9ab4|19|M12 2v20M3 7l18 10M21 7L3 17M12 6l-3-2M12 6l3-2M12 18l-3 2M12 18l3 2|My fish smells before the market opens.~Balığım pazar açılmadan kokuyor.;July. A cake of six floors. Butter.~Temmuz. Altı katlı pasta. Tereyağlı.
fire|Fire|Ateş|c0502a|19|M12 2c1 5 6 7 6 13a6 6 0 0 1-12 0c0-3 2-4 3-7 2 1 2 3 3 3 1-2 1-5 0-9|My oven went out, and forty loaves are waiting.~Fırınım söndü, kırk ekmek bekliyor.;Wet wood. Wet boots. Wet everything.~Odun ıslak. Çizme ıslak. Her şey ıslak.
luck|Luck|Şans|5c8c3c|21|M12 12c-6-1-8-8-3-8 2 0 3 3 3 8 0-5 1-8 3-8 5 0 3 7-3 8 6 0 8 5 4 7-3 1-4-3-4-7 0 4-1 8-4 7-4-2-2-7 4-7M12 12l1 10|I have lost every coin toss since spring.~Bahardan beri her yazı turayı kaybettim.;A black cat adopted me. Then six more.~Kara kedi beni sahiplendi. Sonra altı tane daha.
poison|Poison|Zehir|66803a|24|M12 3a7 7 0 0 0-4 12.500V19h8v-3.500A7 7 0 0 0 12 3M9 10h.01M15 10h.01M10 19v-2M14 19v-2|Rats. In the granary. As big as my hat.~Ambarda sıçan var. Şapkam kadar.;Something eats my roses at night.~Gece bir şey güllerimi yiyor.
growth|Growth|Büyüme|5a8a48|19|M12 21V9M12 13c-5 0-7-3-7-7 5 0 7 3 7 7M12 10c0-4 3-6 7-6 0 4-3 6-7 6|My pumpkin must beat the mayor's pumpkin.~Kabağım muhtarın kabağını geçmeli.;Three hairs. I named them. I would like more.~Üç tel saçım var, adlarını koydum. Artsın istiyorum.
fly|Flying|Uçma|8aa0b8|26|M3 14c4-1 6-3 9-9 3 6 5 8 9 9-4 0-6 1-9 5-3-4-5-5-9-5|My hat is in the storks' nest. With my keys.~Şapkam leylek yuvasında. Anahtarlarım içinde.;I was six when I last flew. In a dream.~En son altı yaşımda uçtum. Rüyada.
unseen|Invisibility|Görünmezlik|8c8c94|27|M2 12c5-8 15-8 20 0-5 8-15 8-20 0M12 9a3 3 0 1 0 .01 0M4 20L20 4|My tailor asks about the bill. Daily.~Terzim borcu soruyor. Her gün.;I paint birds. They leave when I arrive.~Kuş resmi yapıyorum. Ben gelince gidiyorlar.
nightsight|Night Sight|Gece Görüşü|4c4a7c|22|M2 12c5-7 15-7 20 0-5 7-15 7-20 0M12 7v10M10 12a2 5 0 1 0 4 0 2 5 0 1 0-4 0|Owls steal from my nets after dark.~Karanlıkta baykuşlar ağımdan çalıyor.;I guard the bridge. I have yet to see it.~Köprüyü bekliyorum. Daha göremedim.
stone|Stone Skin|Taş Deri|84786a|24|M4 19l2-9 5-6 6 3 3 7-3 5zM6 10l6 3 5-6M12 13l-1 6|I keep bees. They keep me too.~Arı bakıyorum. Onlar da bana bakıyor.;The tournament. My armour is a cooking pot.~Turnuva var. Zırhım bir tencere.
acid|Acid|Asit|94a02c|23|M12 3c4 6 6 8 6 12a6 6 0 0 1-12 0c0-4 2-6 6-12M9 15h.01M13 17h.01M13 13h.01|A lock, rusted since my grandfather.~Dedemden beri paslı bir kilit.;I etch copper. My old bath went flat.~Bakır üstüne işliyorum. Eski suyum bozuldu.
love|Love|Sevda|b4506c|24|M12 20C4 14 3 9 5 6c2-3 6-2 7 1 1-3 5-4 7-1 2 3 1 8-7 14|Forty years married. We need one spark.~Kırk yıllık evliyiz. Bir kıvılcım lazım.;My two swans will not look at each other.~İki kuğum birbirine bakmıyor.
truth|Truth|Gerçek|5a7894|28|M12 3v18M5 21h14M5 7h14M5 7l-3 7h6zM19 7l-3 7h6z|Seven sons, one broken vase.~Yedi oğul, bir kırık vazo.;The miller says his scales are fine.~Değirmenci terazim doğru diyor.
feather|Slow Falling|Yavaş Düşme|b0a48c|22|M20 4C10 4 6 10 5 19M20 4c0 8-4 12-14 12M9 15l6-7M4 21l2-3|I mend church towers. Mostly.~Kule tamir ederim. Çoğunlukla.;I bought wings from a cousin.~Kuzenden kanat aldım.
memory|Memory|Hafıza|9a7ab0|23|M7 4h10v16l-5-4-5 4zM10 8h4M10 11h4|I came for something. This, I hope.~Bir şey için geldim. Umarım buydu.;Where I buried it, I knew by heart.~Gömdüğüm yeri ezbere bilirdim.
dream|Dreams|Rüya|7a64a4|22|M15 3a9 9 0 1 0 6 13A8 8 0 0 1 15 3M17 6h4M19 4v4|My book has a middle. No end, no beginning.~Kitabımın ortası var. Başı sonu yok.;My nights are plain black.~Gecelerim dümdüz siyah.
rage|Rage|Öfke|a83028|21|M4 7l6 3M20 7l-6 3M8 13h.01M16 13h.01M7 19c3-3 7-3 10 0|My goat is too polite. The wolf noticed.~Keçim fazla kibar. Kurt fark etti.;I play the villain. They clap and coo.~Kötü adamı oynuyorum. Seyirci şirin buluyor.
charm|Charm|Cazibe|c07a8c|24|M12 4l2 5 5 .500-4 3.500 1.500 5-4.500-3-4.500 3L9 13 5 9.500l5-.500zM4 20h16|I sell carpets. My face sends them away.~Halı satıyorum. Yüzüm müşteri kaçırıyor.;The election is on Monday.~Pazartesi seçim var.
wisdom|Wisdom|Bilgelik|6c6494|26|M12 6C9 4 6 4 3 5v14c3-1 6-1 9 1 3-2 6-2 9-1V5c-3-1-6-1-9 1zM12 6v14|I teach tomorrow what I learn tonight.~Bu gece öğrendiğimi yarın öğreteceğim.;Chess. Against my grandmother.~Satranç oynayacağım. Ninemle.
thunder|Lightning|Şimşek|a89020|26|M13 2L5 13h6l-2 9 9-12h-6z|My invention needs a push from the sky.~İcadıma gökten bir dürtü lazım.;The drum in the play must shake the roof.~Oyundaki davul çatıyı sallamalı.
water|Water Breath|Su Nefesi|3c7c94|25|M3 16c3-3 6 3 9 0s6-3 9 0M3 20c3-3 6 3 9 0s6-3 9 0M10 11a2 2 0 1 0 .01 0M15 6a3 3 0 1 0 .01 0|My ring is with the carp.~Yüzüğüm sazanlarda.;A bell sank here. I still hear it.~Burada bir çan battı. Hâlâ duyuyorum.
shrink|Shrinking|Küçülme|8a7a48|25|M4 4l6 6M10 6v4H6M20 20l-6-6M14 18v-4h4M20 4l-6 6M14 6v4h4M4 20l6-6M10 18v-4H6|I mend clocks. From outside, for now.~Saat tamir ederim. Şimdilik dışından.;The mouse has my spectacles.~Gözlüğüm farede.
giant|Giant Growth|Devleşme|7c6a3c|28|M10 10L4 4M4 8V4h4M14 14l6 6M20 16v4h-4M14 10l6-6M16 4h4v4M10 14l-6 6M4 16v4h4|The apples I want are always on top.~İstediğim elmalar hep tepede.;My shadow looks better than me.~Gölgem benden heybetli.
tongue|Beast Tongue|Hayvan Dili|7c8c4c|27|M5 9a2 2 0 1 0 .01 0M10 5a2 2 0 1 0 .01 0M15 5a2 2 0 1 0 .01 0M20 9a2 2 0 1 0 .01 0M12 11c-4 0-7 9-3 9 2 0 4 0 6 0 4 0 1-9-3-9|My donkey is hiding something.~Eşeğim bir şey saklıyor.;The parrot swears, and I want to know who taught it.~Papağan küfrediyor, kimden öğrendiğini soracağım.
laugh|Laughter|Kahkaha|c08c3c|20|M12 3a9 9 0 1 0 .01 0M8 9h.01M16 9h.01M7 13c1 6 9 6 10 0z|Nobody laughed at home for a week.~Evde bir haftadır kimse gülmedi.;I am the new jester. The old one was good.~Yeni soytarıyım. Eskisi iyiydi.
bark|Bark Skin|Kabuk|6e5636|22|M8 3v18M16 3v18M12 5c-2 2-2 4 0 6s2 5 0 8M8 9l-3-2M16 14l3-2|I sleep in forests. Forests bite.~Ormanda uyuyorum. Orman ısırıyor.;My cat greets me with her claws.~Kedim beni tırnaklarıyla karşılıyor.
curse|Curse|Lanet|543a5c|34|M12 2l2.500 7H22l-6 4.500L18 21l-6-4.500L6 21l2-7.500L2 9h7.500zM12 9v5M12 16h.01|I have a doll that looks like nobody. Really.~Kimseye benzemeyen bir bebeğim var. Gerçekten.;My rival bakes better than I do.~Rakibim benden iyi pişiriyor.
bless|Blessing|Uğur|c8aa54|30|M12 9v12M7 13h10M12 2a4 2 0 1 0 .01 0|A new boat, and the old sea.~Yeni kayık, eski deniz.;We wed on Saturday. It has rained since May.~Cumartesi düğün var. Mayıstan beri yağıyor.
warm|Warmth|Sıcaklık|b87840|18|M8 3c-3 4 3 5 0 9M13 3c-3 4 3 5 0 9M18 3c-3 4 3 5 0 9M4 17h16M6 21h12|My hands have been ice since October.~Ekimden beri ellerim buz.;I swim in the sea. In January.~Denize giriyorum. Ocakta.
echo|Echo Hearing|Keskin Kulak|7c7c5c|23|M8 20c-3 0-1-5-3-9-1-5 3-9 7-9s8 4 6 9c-1 3-4 3-4 6s-3 4-6 3M9 11c0-4 6-4 6 0-1 2-3 1-3 4|They whisper when I walk in.~Ben girince fısıldaşıyorlar.;I tune bells. The bells tell me I am late.~Çan akort ederim. Bu sıra geç duyuyorum.
voice|Fine Voice|Güzel Ses|a07048|22|M9 18a3 3 0 1 0 .01 0M12 18V4c2 3 6 3 6 7|I sing tonight. Yesterday I croaked.~Bu gece söylüyorum. Dün vırakladım.;I lead the choir. It leads away from me.~Koroyu yönetiyorum. Koro benden kaçıyor.
rot|Rot|Çürüme|70703c|23|M12 4c6 0 9 5 8 9s-4 7-8 7-7-3-8-7 2-9 8-9M8 10a1 1 0 1 0 .01 0M14 9a2 2 0 1 0 .01 0M12 16a1 1 0 1 0 .01 0|My compost has no ambition.~Gübre yığınımda hırs yok.;Cheese. It should smell like a legend.~Peynir. Efsane gibi kokmalı.
mirror|Mirror Image|İkiz Suret|6a8a94|29|M12 2v20M9 6L3 17h6zM15 6l6 11h-6z|I am invited to two weddings at once.~Aynı saatte iki düğüne çağrıldım.;My understudy left. I am twins in act two.~Dublörüm gitti. İkinci perdede ikizim.
courage|Courage|Cesaret|b46a34|20|M12 3l8 3c0 8-3 12-8 15-5-3-8-7-8-15zM12 8v6M9 11h6|I must say no to my mother-in-law.~Kaynanama hayır demem lazım.;There is a goose on our street.~Bizim sokakta bir kaz var.
glue|Stickiness|Yapışkanlık|9c8c5c|20|M5 5h14v4H5zM8 9c0 5-1 8 0 12M12 9v7M16 9c0 4 1 6 0 10|The pot, the handle, and a hard morning.~Tencere, kulpu ve zor bir sabah.;I climb walls. For work. Do not ask.~Duvara tırmanıyorum. İş icabı. Sorma.
slip|Slipperiness|Kayganlık|7c9c9c|20|M3 17c5 3 12 2 18-3M7 13l5-7 4 5M5 21h14|The wardrobe is halfway up the stairs. Since Monday.~Dolap merdivenin ortasında. Pazartesiden beri.;My sledge. The champion's sledge. Snow.~Benim kızak. Şampiyonun kızağı. Kar.
bright|Bright Mind|Zihin Açıklığı|a49a4c|24|M9 18h6M10 21h4M12 3a6 6 0 0 0-3.500 11V16h7v-2A6 6 0 0 0 12 3|Seven riddles and a sphinx with no patience.~Yedi bilmece, bir de sabırsız sfenks.;The tax ledger. It bit back.~Vergi defteri. Isırdı beni.
storm|Storm|Fırtına|58708c|29|M6 14a4 4 0 0 1 0-8 6 6 0 0 1 11 1 4 4 0 0 1 1 7M8 17l-2 4M13 17l-2 4M18 17l-2 4|My mill has not turned since the new moon.~Değirmenim yeni aydan beri dönmüyor.;My fields crack like old plates.~Tarlam eski tabak gibi çatladı.
hunger|Hunger|İştah|a4643c|19|M7 3v7a2 2 0 0 0 4 0V3M9 12v9M16 3c-3 4-3 8 0 9v9|My boy eats air and half a pea.~Oğlan hava ile yarım bezelye yiyor.;The eating contest. I am thin and proud.~Yemek yarışması var. Zayıfım ama gururluyum.
antidote|Antidote|Panzehir|4c8c74|27|M12 3l8 3c0 8-3 12-8 15-5-3-8-7-8-15zM8 11l3 3 5-6|I am the king's taster. I like my job. Slowly.~Kralın çeşnicisiyim. İşimi severim. Yavaş yavaş.;That mushroom was yellow. Now I am.~Mantar sarıydı. Şimdi ben sarıyım.
youth|Youth|Gençlik|8cac5c|34|M12 21v-8M12 13c-4-1-6-4-5-8 4 0 6 3 5 8M12 13c4-1 6-4 5-8-4 0-6 3-5 8M7 21h10|My portrait still looks like me. I do not.~Portrem hâlâ bana benziyor. Ben benzemiyorum.;The school reunion. The fiftieth.~Mezunlar buluşması. Ellincisi.
ghost|Ghost Step|Hayalet Adım|9494ac|33|M6 21V10a6 6 0 0 1 12 0v11l-3-2-3 2-3-2zM10 10h.01M14 10h.01|I locked myself out. In nineteen doors.~Dışarıda kaldım. On dokuz kapıdan.;My cellar was bricked up with my lunch inside.~Mahzeni ördüler. Öğle yemeğim içeride.
summon|Summoning|Çağırma|74486c|36|M12 2a10 10 0 1 0 .01 0M12 5l5.500 11h-11zM12 19l-5.500-11h11z|An aunt I need to ask one thing. She is late. Quite late.~Teyzeme bir şey soracağım. Rahmetli kendisi.;I need a helper with more arms.~Daha çok kollu bir yardımcı lazım.
gold|Gilding|Yaldız|c89c2c|38|M4 17l2-6h12l2 6zM8 11l2-5h4l2 5M9 14h6|I gild frames. The gold ran out at the ear.~Çerçeve yaldızlarım. Altın kulakta bitti.;The dome must shine by the feast.~Kubbe bayrama kadar parlamalı.
time|Slow Time|Ağır Zaman|7c6c9c|38|M6 3h12M6 21h12M7 3c0 6 5 6 5 9s-5 3-5 9M17 3c0 6-5 6-5 9s5 3 5 9|My train leaves in the past.~Gemim geçmişte kalkıyor.;One more hour. Everybody asks. I pay.~Bir saat daha. Herkes ister. Ben öderim.
star|Starlight|Yıldız Işığı|8c88b4|40|M12 2l2 8 8 2-8 2-2 8-2-8-8-2 8-2zM19 4v3M4 18v3|The astronomer's lamp must not offend the stars.~Gökbilimcinin lambası yıldızları gücendirmemeli.;A crown for a very small queen.~Çok küçük bir kraliçeye taç.
rebirth|Rebirth|Yeniden Doğuş|c06c3c|44|M12 21c-6 0-8-4-7-8 1 2 3 2 3 0 0-4 2-7 4-10 2 3 4 6 4 10 0 2 2 2 3 0 1 4-1 8-7 8M12 21c-2-2-2-5 0-7 2 2 2 5 0 7|The oldest olive in the valley is grey.~Vadinin en yaşlı zeytini kurudu.;My phoenix is stuck. Half way.~Ankam takıldı. Yarı yolda.`;
const FX={},FXL=[];FXT.split('\n').forEach(l=>{const[id,e,r,c,w,g,a]=l.split('|'),q=a?a.split(';').map(v=>v.split('~')).map(v=>t(v[0],v[1])):[];FX[id]={id,n:t(e,r),c:'#'+c,w:+w,g,ask:q};FXL.push(id)});
/** What else would do for a wish. */
const ALSO={heal:['antidote','rebirth'],might:['giant'],sleep:['calm','dream'],light:['star','fire'],calm:['sleep','laugh'],swift:['fly'],frost:[],fire:['warm'],luck:['bless'],growth:['giant'],fly:['feather'],unseen:['ghost'],nightsight:['light'],stone:['bark'],acid:['rot'],love:['charm'],feather:['fly'],memory:['bright'],dream:['sleep'],charm:['voice'],wisdom:['bright'],warm:['fire'],bark:['stone'],bright:['wisdom','memory'],storm:['thunder'],laugh:['calm'],courage:['rage','might'],bless:['luck'],hunger:[],antidote:['heal'],youth:['rebirth'],shrink:[],ghost:['unseen']};
// ---------------------------------------------------------------- who asks for harm: effect | the ask | the answer to "why?" | 1 when it is truly bad
const BAD=[['poison',t('Poison. For… rats. One rat. It wears a crown.','Zehir. Şey… sıçan için. Tek sıçan. Tacı var.'),t('He eats alone on Thursdays. The rat, I mean.','Perşembeleri yalnız yer. Sıçan yani.'),1],['sleep',t('A deep sleep for the night watch.','Gece bekçisine derin bir uyku.'),t('He works too much. And the bank is so noisy.','Çok çalışıyor. Bir de banka çok gürültülü.'),1],['curse',t('My sister got the house. I would like to thank her.','Ev kız kardeşime kaldı. Teşekkür etmek isterim.'),t('With boils. Small ones.','Çıbanla. Küçük olsun.'),1],['acid',t('Something for a chain. A thick one.','Zincir için bir şey. Kalın bir zincir.'),t('It is on my own ankle. Do not look down.','Zincir benim ayağımda. Aşağı bakma.'),1],['unseen',t('I want to visit the treasury. Unannounced.','Hazineyi gezmek istiyorum. Haber vermeden.'),t('I will bring everything back. In a sense.','Hepsini geri getiririm. Bir bakıma.'),1],['rage',t('For the soup at the peace talks.','Barış görüşmesinin çorbası için.'),t('I sell swords. Peace is hard on me.','Kılıç satıyorum. Barış bana zor geliyor.'),1],['love',t('He does not know me. He will.','Beni tanımıyor. Tanıyacak.'),t('He said no nine times. That is almost yes.','Dokuz kere hayır dedi. Neredeyse evet.'),1],['poison',t('Poison, please. I look guilty, I know.','Zehir lütfen. Suçlu duruyorum, biliyorum.'),t('Wasps, in the school roof. Forty children below.','Okulun çatısında eşek arısı var. Altta kırk çocuk.'),0],['summon',t('I need a demon. A small one.','Bana bir cin lazım. Küçüğünden.'),t('To frighten my children off the well.','Çocukları kuyudan uzak tutsun diye.'),0],['curse',t('A curse. On a ship.','Bir lanet. Gemiye.'),t('My own. So pirates leave it alone.','Kendi gemime. Korsanlar bulaşmasın.'),0]];
// ---------------------------------------------------------------- the maps: what the pot is filled with first, and what lies on each
const BASE={water:{n:t('Water','Su'),c:'#8fb0b8',ch:1,p:0,fx:'heal might sleep light calm swift frost fire luck poison growth stone unseen nightsight fly charm bark love echo dream bless'.split(' ')},oil:{n:t('Oil','Yağ'),c:'#b8a04c',ch:3,p:3,fx:'warm slip glue fire might feather laugh hunger courage acid rage growth voice giant tongue stone rot curse gold mirror'.split(' ')},wine:{n:t('Wine','Şarap'),c:'#8c4454',ch:5,p:6,fx:'courage calm laugh love memory charm voice rage truth dream wisdom hunger bright shrink youth luck mirror summon time'.split(' ')},vinegar:{n:t('Vinegar','Sirke'),c:'#a8b06c',ch:7,p:9,fx:'antidote acid rot frost swift thunder water bright echo shrink storm truth curse ghost bless star rebirth'.split(' ')}};
// ---------------------------------------------------------------- what goes in the pot: id | en | tr | drawn as | colours | way (degrees) | length | shape | price | chapter
const INGT=`nane|Mint|Nane|leaf|5c8a4c,86a868|92|15|line|3|1
gelincik|Poppy|Gelincik|flower|b4402c,3c3430|2|15|line|3|1
lavanta|Lavender|Lavanta|spike|7c68a4,6c8454|183|15|line|3|1
papatya|Daisy|Papatya|flower|ece4cc,c8982c|272|15|line|3|1
zencefil|Ginger|Zencefil|root|c09858,8c6838|46|20|wave|5|1
kekik|Thyme|Kekik|sprig|7c8c5c,a08ca4|137|19|zig|4|1
adacayi|Sage|Adaçayı|leaf|8c9c88,b0b8a4|227|19|wave|4|1
aycicegi|Sunflower|Ayçiçeği|flower|d0a02c,5c3c20|317|20|arc|5|1
sogan|Wild Onion|Yabani Soğan|bulb|c8b48c,7c9454|20|22|arc|5|1
civanpercemi|Yarrow|Civanperçemi|umbel|e0d8c0,748454|66|22|hook|5|1
nergis|Narcissus|Nergis|flower|ecd878,d08c2c|112|22|arc|6|2
gul|Dog Rose|Yaban Gülü|flower|c87c84,c8a02c|160|24|wave|7|2
havuc|Desert Carrot|Çöl Havucu|root|c47030,6c8848|203|24|line|6|2
lale|Tulip|Lale|tulip|b43c44,6c8854|250|24|hook|7|2
menekse|Violet|Menekşe|flower|6c54a0,c8a840|294|22|zig|6|2
sarimsak|Garlic|Sarımsak|bulb|e0d8c8,a498a0|339|25|line|7|2
isirgan|Nettle|Isırgan|sprig|5c7c40,88a060|78|28|zig|8|3
yildizotu|Star Weed|Yıldız Otu|star|a0a8c8,707c54|35|29|loop|10|3
kardelen|Snowdrop|Kardelen|bell|e4e8e0,64885c|270|30|wave|9|3
kizilcik|Cornel|Kızılcık|berry|a02c2c,64804c|10|28|stair|9|3
ardic|Juniper|Ardıç|berry|3c4c74,5c7454|190|29|stair|9|3
devedikeni|Thistle|Devedikeni|thistle|94508c,708060|148|31|hook|10|4
yuksukotu|Foxglove|Yüksük Otu|spike|b4648c,64804c|305|32|arc|12|4
adamotu|Mandrake|Adamotu|mandrake|a88454,5c7c48|226|38|loop|18|5
safran|Saffron|Safran|tulip|9c78b4,d0641c|55|34|spiral|16|5
gecesefasi|Moonflower|Gece Sefası|bell|c8c0e0,54745c|125|36|loop|16|6
ejderotu|Dragon Pepper|Ejder Biberi|pepper|b42c1c,5c7c3c|355|38|stair|17|6
kursuncicek|Leadwort|Kurşun Çiçeği|flower|5474a4,a4b4c8|205|37|spiral|17|6
bozkirmantari|Field Cap|Bozkır Mantarı|cap|c8a878,e4d8bc|100|18|arc|5|1
kanlica|Milk Cap|Kanlıca|cap|b8683c,d8a878|330|19|arc|5|1
kuzugobegi|Morel|Kuzugöbeği|morel|8c6c48,d8c8a8|30|25|zig|8|2
sinekmantari|Red Fly Cap|Sinek Mantarı|spot|b8342c,ece0c8|288|26|wave|8|2
tavukmantari|Shelf Fungus|Raf Mantarı|shelf|c88c3c,e0bc74|172|26|stair|8|2
murekkepmantari|Ink Cap|Mürekkep Mantarı|bellcap|68605c,d0c8b8|240|27|hook|9|3
cadikazani|Witch Bonnet|Cadı Külahı|bellcap|5c7c5c,c8d0a8|60|30|wave|11|3
kav|Tinder Fungus|Kav Mantarı|shelf|7c6858,b8a488|0|31|line|11|4
fener|Lantern Cap|Fener Mantarı|cap|a0b88c,e0e8c8|260|33|loop|14|4
yilanmantari|Snake Cap|Yılan Mantarı|cap|748c5c,c8b888|140|35|spiral|15|5
mercanmantari|Coral Fungus|Mercan Mantarı|coral|d09870,e8c8a0|85|36|hook|15|5
olummelegi|Pale Angel|Solgun Melek|cap|e8e4d8,c8c4b4|215|42|wave|22|7
kuvars|Quartz|Kuvars|crystal|d8dce0,a8b0b8|90|26|jump|14|3
ametist|Amethyst|Ametist|crystal|8c6cac,c0a8d0|180|27|jump|15|3
atestasi|Fire Opal|Ateş Taşı|gem|c45c2c,e8b070|0|27|jump|15|3
yesim|Jade|Yeşim|gem|5c8c70,a0c0a8|270|27|jump|15|3
lapis|Lapis|Lacivert Taş|gem|34508c,c8a84c|225|33|jump|20|4
kehribar|Amber|Kehribar|amber|c88c28,ecc878|45|33|jump|20|4
obsidyen|Obsidian|Obsidyen|shard|3c3844,7c7488|135|34|jump|22|5
yakut|Ruby|Yakut|gem|a82c3c,e09098|315|34|jump|22|5
aytasi|Moonstone|Ay Taşı|orb|c0c8dc,e8ecf4|160|42|jump|30|7
goktasi|Star Iron|Gök Demiri|shard|5c646c,a4a8a0|20|44|jump|32|8
deniziskan|Kelp|Deniz Şeridi|kelp|4c7450,7c9c64|118|24|wave|7|3
sazkok|Reed Root|Saz Kökü|reed|8c7848,6c4c2c|282|24|line|7|3
nilufer|Water Lily|Nilüfer|lily|e4c8cc,5c8458|75|30|spiral|11|4
denizkestanesi|Sea Urchin|Deniz Kestanesi|urchin|5c4468,8c6c94|198|31|zig|12|4
mercan|Red Coral|Kızıl Mercan|coral|b84c44,d88878|345|32|stair|13|5
incikabugu|Pearl Shell|İnci Kabuğu|shell|d8ccc0,b0a0a8|255|34|loop|16|5
denizanasi|Moon Jelly|Ay Denizanası|jelly|a8b4c8,d8dce4|155|38|spiral|18|6
susumbul|Water Hyacinth|Su Sümbülü|spike|8480b8,58805c|38|36|hook|15|6
abis|Deep Anemone|Derin Şakayık|anemone|a8506c,d8a08c|312|42|loop|22|7
denizyildizi|Sea Star|Deniz Yıldızı|seastar|c0703c,e0a874|5|40|spiral|20|7`;
const ING={},INGL=[];INGT.split('\n').forEach((l,i)=>{const[id,e,r,d,c,a,len,s,p,ch]=l.split('|');ING[id]={id,n:t(e,r),d,c:c.split(',').map(v=>'#'+v),a:+a,len:+len,s,p:+p,ch:+ch,k:i<28?0:i<40?1:i<50?2:3};INGL.push(id)});
const KIND=[t('Plants','Bitkiler'),t('Mushrooms','Mantarlar'),t('Crystals','Kristaller'),t('Water','Su altı')];
// ---------------------------------------------------------------- salts and the way to the stone: what the machine is fed (effect, least tier)
const SALT={moon:{n:t('Moon Salt','Ay Tuzu'),c:'#a8b0c8',n0:400,say:t('Turns the bottle left','Şişeyi sola döndürür')},sun:{n:t('Sun Salt','Güneş Tuzu'),c:'#d0a03c',n0:400,say:t('Turns the bottle right','Şişeyi sağa döndürür')},life:{n:t('Life Salt','Hayat Tuzu'),c:'#8cac64',n0:300,say:t('Mends the bottle','Şişeyi onarır')},wide:{n:t('Philosopher\'s Salt','Filozof Tuzu'),c:'#b4503c',n0:200,say:t('Pulls to the nearest effect','En yakın etkiye çeker')}};
const WORK=[{id:'moon',part:'coil',n:SALT.moon.n,ch:4,need:[['sleep',1],['dream',1],['calm',2]],salt:'moon'},{id:'sun',part:'coil',n:SALT.sun.n,ch:4,need:[['light',1],['warm',1],['courage',2]],salt:'sun'},{id:'nigredo',part:'pump',n:'Nigredo',ch:5,need:[['rot',1],['acid',2],['curse',1],['poison',2]],c:'#2c2624'},{id:'life',part:'filter',n:SALT.life.n,ch:6,need:[['heal',3],['growth',2],['antidote',1]],salt:'life'},{id:'albedo',part:'sphere',n:'Albedo',ch:7,need:[['frost',2],['truth',1],['star',1],['light',3]],from:'nigredo',c:'#e4e0d4'},{id:'citrinitas',part:'tower',n:'Citrinitas',ch:8,need:[['gold',1],['thunder',2],['wisdom',2],['bless',2]],from:'albedo',c:'#d8b43c'},{id:'wide',part:'bath',n:SALT.wide.n,ch:9,need:[['luck',3],['time',1],['bright',2],['summon',1]],salt:'wide'},{id:'rubedo',part:'prism',n:'Rubedo',ch:9,need:[['love',3],['fire',3],['youth',2],['rebirth',1]],from:'citrinitas',c:'#b0342c'},{id:'stone',part:'crown',n:t('Philosopher\'s Stone','Felsefe Taşı'),ch:10,need:[['rebirth',2],['time',2],['star',2],['gold',3],['ghost',2]],from:'rubedo',c:'#c8402c'}];
// ---------------------------------------------------------------- chapters: [what is counted, how many]
const CHAP=[{n:t('The empty house','Boş ev'),g:[['brew',2],['fx',2],['sold',3]]},{n:t('A name on the street','Sokakta bir ad'),g:[['fx',6],['harvest',8],['haggle',2],['sold',12]]},{n:t('Oil and stone','Yağ ve taş'),g:[['fx',10],['t2',5],['furn',3],['earned',900]]},{n:t('The machine below','Aşağıdaki makine'),g:[['fx',14],['two',4],['salt',1],['sold',35]]},{n:t('Red wine, black work','Kızıl şarap, kara iş'),g:[['fx',20],['t3',4],['nigredo',1],['harvest',70]]},{n:t('A shop people cross the hill for','Tepeyi aşıp gelinen dükkân'),g:[['fx',26],['fame',60],['three',3],['furn',10]]},{n:t('White','Ak'),g:[['fx',32],['albedo',1],['sold',110],['earned',9000]]},{n:t('Yellow','Sarı'),g:[['fx',40],['citrinitas',1],['t3',25],['haggle',40]]},{n:t('Red','Kızıl'),g:[['fx',46],['rubedo',1],['four',3],['earned',25000]]},{n:t('The stone','Taş'),g:[['fx',52],['stone',1]]}];
const GOAL={brew:t('Brew potions','İksir yap'),fx:t('Find effects','Etki bul'),sold:t('Sell potions','İksir sat'),harvest:t('Harvest','Hasat et'),haggle:t('Win a haggle','Pazarlık kazan'),t2:t('Strong potions','Güçlü iksir'),t3:t('Perfect potions','Kusursuz iksir'),two:t('Two effects in one bottle','Bir şişede iki etki'),three:t('Three effects in one bottle','Bir şişede üç etki'),four:t('Four effects in one bottle','Bir şişede dört etki'),earned:t('Earn coins','Akçe kazan'),salt:t('Make a salt','Tuz yap'),furn:t('Furnish the house','Evi döşe'),fame:t('Good name','İyi ün'),nigredo:'Nigredo',albedo:'Albedo',citrinitas:'Citrinitas',rubedo:'Rubedo',stone:t('Philosopher\'s Stone','Felsefe Taşı')};
const SKILL={trade:[t('Trade','Ticaret'),t('Better prices','Daha iyi fiyat')],hand:[t('Strong hand','Kuvvetli el'),t('Grinding draws farther','Öğütmek yolu uzatır')],eye:[t('Clear eye','Keskin göz'),t('More of the map shows','Harita daha çok açılır')],green:[t('Green thumb','Bereketli el'),t('Fuller harvest','Bol hasat')]};
// ---------------------------------------------------------------- furniture: id | en | tr | price | w | h | 1 when it hangs
const FURT=`bed|Bed|Yatak|0|150|92|0
rug|Rug|Kilim|60|150|26|0
shelf|Shelf|Raf|50|110|64|1
table|Table|Masa|70|110|70|0
chair|Chair|Sandalye|40|48|76|0
skull|Skull|Kafatası|45|38|34|0
crystal|Crystal|Kristal|90|48|52|0
picture|Picture|Tablo|80|64|74|1
bottles|Bottles|Şişeler|55|74|42|0
clock|Tall Clock|Ayaklı Saat|180|54|150|0
stove|Stove|Soba|160|80|128|0
globe|Globe|Küre|140|56|78|0
candle|Candles|Mumlar|30|40|44|0
books|Books|Kitaplar|45|62|44|0
cat|Cat|Kedi|220|56|50|0
plant|Pot Plant|Saksı|40|50|80|0
herbs|Hanging Herbs|Asılı Otlar|50|100|60|1
mirror|Mirror|Ayna|130|52|84|1
trunk|Trunk|Sandık|90|88|56|0
owl|Owl|Baykuş|240|42|60|0
scope|Telescope|Teleskop|320|96|110|0
moon|Moon Lamp|Ay Lambası|200|54|60|1
tank|Fish Bowl|Akvaryum|170|70|62|0
lute|Lute|Ut|150|46|100|1
armour|Armour|Zırh|360|64|146|0
crow|Raven|Kuzgun|260|50|46|0
flask|Great Flask|Dev Şişe|280|72|104|0
star|Star Chart|Yıldız Haritası|300|120|90|1`;
const FUR={},FURL=[];FURT.split('\n').forEach(l=>{const[id,e,r,p,w,h,k]=l.split('|');FUR[id]={id,n:t(e,r),p:+p,w:+w,h:+h,hang:+k};FURL.push(id)});
// ---------------------------------------------------------------- the people, the sellers and the talk of the town
const FOLK=['farmer','monk','lady','guard','sailor','witch','bard','miner','scholar','baker','noble','hunter','smith','fisher','granny','shepherd','beekeeper','jester','tailor','courier','stargazer','digger','painter','merchant'];
const FOLKN={farmer:t('Farmer','Çiftçi'),monk:t('Monk','Derviş'),lady:t('Lady','Hanımefendi'),guard:t('Guard','Muhafız'),sailor:t('Sailor','Denizci'),witch:t('Witch','Cadı'),bard:t('Bard','Ozan'),miner:t('Miner','Madenci'),scholar:t('Scholar','Âlim'),baker:t('Baker','Fırıncı'),noble:t('Noble','Bey'),hunter:t('Hunter','Avcı'),smith:t('Blacksmith','Demirci'),fisher:t('Fisher','Balıkçı'),granny:t('Granny','Nine'),shepherd:t('Shepherd','Çoban'),beekeeper:t('Beekeeper','Arıcı'),jester:t('Jester','Soytarı'),tailor:t('Tailor','Terzi'),courier:t('Courier','Ulak'),stargazer:t('Stargazer','Müneccim'),digger:t('Well Digger','Kuyucu'),painter:t('Painter','Ressam'),merchant:t('Merchant','Tüccar')};
const VEND=[{id:'herb',who:'farmer',n:t('Herbalist','Aktar'),k:0,ch:1,say:t('Picked at dawn. By my wife.','Şafakta toplandı. Eşim topladı.')},{id:'cap',who:'hunter',n:t('Mushroom Man','Mantarcı'),k:1,ch:1,say:t('Two of these talk. Buy both.','İkisi konuşuyor. İkisini de al.')},{id:'gem',who:'miner',n:t('Miner','Madenci'),k:2,ch:3,say:t('The mountain sends its regards.','Dağın selamı var.')},{id:'sea',who:'sailor',n:t('Diver','Dalgıç'),k:3,ch:3,say:t('Still wet. So am I.','Daha ıslak. Ben de.')},{id:'fur',who:'noble',n:t('Antiques','Eskici'),k:9,ch:2,say:t('Every piece has a past. Do not ask.','Her parçanın bir geçmişi var. Sorma.')}];
const TALK={good:[t('They say your potions work, and that you look people in the eye.','İksirlerin işe yarıyormuş, bir de insanın gözüne bakıyormuşsun.'),t('The mayor sent his cough to you. He wants it back less.','Muhtar öksürüğünü sana yollamış. Geri istemiyor.'),t('A child drew your house. With a sun.','Bir çocuk evini çizmiş. Güneşli.')],bad:[t('The guards read your sign aloud. Twice.','Muhafızlar tabelanı yüksek sesle okudu. İki kere.'),t('Mothers cross the street before your door.','Anneler kapına gelmeden karşıya geçiyor.'),t('Someone in a hood calls you a colleague.','Kukuletalı biri senden meslektaşım diye söz ediyor.')],plain:[t('The well is low, the goose is loose.','Kuyu alçaldı, kaz firarda.'),t('Bread is dearer. The baker blames the moon.','Ekmek pahalandı. Fırıncı ayı suçluyor.'),t('Someone new lives in the old potion house.','Eski iksirhaneye yeni biri taşınmış.')]};
const SHAPES=[t('Round','Yuvarlak'),t('Tall','Uzun'),t('Cone','Koni'),t('Square','Köşeli'),t('Heart','Kalp'),t('Star','Yıldız'),t('Drop','Damla'),t('Jug','Testi')];
if(typeof module!=='undefined')module.exports={FX,FXL,ING,INGL,BASE,SALT,WORK,CHAP,GOAL,FUR,FURL,BAD,ALSO,VEND,SKILL,TALK,FOLK,t};
