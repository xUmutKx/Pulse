package com.umutk.pulse.extras.maps

/** The end of the story of [StreetTaleCity]: over the ocean and back, the spring, and a Wednesday. */
internal object StreetTaleCity3 {
    val PARTS = listOf("""
## The lady with the torch|Meşaleli kadın
> spot:40.7033,-74.0170|Battery Park, at the tip of the island|Battery Park, adanın ucu
.: You have crossed an ocean to deliver letters that were meant to travel four stops by ferry.|Vapurla dört durak gidecek mektupları teslim etmek için okyanus geçtin.
Elif: I can see her. There, in the haze. She is greener than on the magnets.|Görüyorum onu. Orada, pusun içinde. Mıknatıslardakinden daha yeşil.
? She looks tired|Yorgun görünüyor|elif+1
= Elif: You would be too, with your arm up for a hundred and forty years, and everybody only wants a photograph.|Yüz kırk yıl kolunu havada tut, sen de yorulurdun. Üstelik herkes yalnızca fotoğraf istiyor.
? She looks as if she were hailing a taxi|Taksi çeviriyor gibi|mert+1
= Elif: I shall never be able to unsee that. Thank you very much.|Artık başka türlü göremeyeceğim. Çok teşekkürler.
> spot:40.6900,-74.0450|Liberty Island, at her feet|Özgürlük Adası, heykelin ayakları dibi
.: A school class sings on the lawn, out of tune and proud. You think of the captain who let singers ride for nothing.|Çimende bir sınıf, falsolu ve gururlu, şarkı söylüyor. Şarkı söyleyenden para almayan kaptan aklına geliyor.
.: Suna stood here in 1974. She sent this very view to Paris and wrote about sailors, because it is easier to be funny on a card.|Suna 1974'te burada durdu. Bu manzarayı Paris'e gönderip denizcileri yazdı, çünkü kartta komik olmak daha kolaydır.
> photo|The statue, for grandfather|Dedene heykelin fotoğrafı
*Dede: Big. But she isn't singing.|Büyük. Ama şarkı söylemiyor.
> hotel|A bed at last|Nihayet bir yatak|20
.: The heating knocks all night like a neighbour who disagrees. You sleep like stones.|Kalorifer bütün gece aynı fikirde olmayan bir komşu gibi vuruyor. Taş gibi uyuyorsunuz.
> spot:40.7580,-73.9855|Times Square, for the sailors' club|Times Meydanı, denizciler kulübünü ara
.: It is brighter at night than at home at noon. The club is now a shop that sells nothing but sweets, sorted by colour.|Gecesi bizim öğlenden aydınlık. Kulüp şimdi yalnızca renk renk şeker satan bir dükkân.
.: But the doorman has a grandmother, and the grandmother has a memory: "The Turkish girl? She left the club to teach. In a church cellar, over in Brooklyn. Children."|Ama kapıcının bir ninesi, ninenin de bir hafızası var: "Türk kız mı? Kulübü bıraktı, öğretmen oldu. Brooklyn'de bir kilisenin bodrumunda. Çocuklara."
? A teacher!|Öğretmen!|sir+1
= Elif: Mert said it. "Like somebody's teacher." Wait. No. That would be mad.|Mert söylemişti. "Birinin öğretmeni gibi." Dur. Yok. Bu delilik olur.
? One more bridge, then|Bir köprü daha o zaman|akil+1
= Elif: With her there is always one more bridge.|Onda hep bir köprü daha var.
""", """
## The other bank|Karşı kıyı
> ask:4|Ask for Miss Suna, who sang|Şarkı söyleyen Suna Hanım'ı sor
~.: "Sorry, I'm not from here." Nobody is from here. It's a good sign.|"Kusura bakma, buralı değilim." Kimse buralı değil. İyiye işaret.
~.: "A singer? Friend, everybody you stopped today is a singer."|"Şarkıcı mı? Dostum, bugün durdurduğun herkes şarkıcı."
? She sang about a ferry|Bir vapuru söylerdi|sir+1
= .: "The ferry lady! My mother took me. I was so bored. I still know every word."|"Vapurlu kadın! Annem götürürdü. Ne sıkılırdım. Hâlâ her kelimesini bilirim."
? Then sing something|O zaman bir şey söyle|mert+1
= .: They do. They are, in fact, a singer. It costs you ten minutes and it is worth it.|Söylüyor. Gerçekten şarkıcıymış. On dakikana mal oluyor, değiyor da.
~.: "Try across the river, by the bridge. People who miss a sea go and stand there."|"Nehrin karşısına, köprünün oraya bak. Deniz özleyenler gidip orada durur."
~.: "There's a children's choir down there. The teacher tells them odd things. Go and listen."|"Orada bir çocuk korosu var. Hocası onlara tuhaf şeyler anlatır. Git dinle."
.: Opposite you sits a man with a cake on his knees, in a crowded carriage. All the strangers round him have silently become its guards.|Karşında, kalabalık vagonda dizinde pastayla bir adam oturuyor. Çevresindeki bütün yabancılar sessizce pastanın muhafızı olmuş.
> spot:40.7030,-73.9950|The bank under the great bridge|Büyük köprünün altındaki kıyı
.: Ropes, stone, wind, and a small ferry crossing. You both stop talking at the same moment. It is not the Bosphorus. But one could make do with it for thirty years.|Halatlar, taş, rüzgâr ve karşıya geçen küçük bir vapur. İkiniz aynı anda susuyorsunuz. Boğaz değil. Ama insan otuz yıl idare edebilir.
? She came here on Wednesdays|Buraya çarşambaları gelmiştir|sir+1
= Elif: I would bet my camera on it. The spare one.|Makineme bahse girerim. Yedek olana.
? I'm homesick|Evimi özledim|deniz+1
= Elif: Me too. For tea in a proper glass. And for people who are angry with me personally.|Ben de. İnce belli bardakta çayı. Bir de bana şahsen kızan insanları.
> meet:Grace:any|A choir teacher locks up|Koro öğretmeni kapıyı kilitliyor
Grace: Miss Suna taught me when I was seven. She said: don't sing at people, sing to the far shore. I still have no idea what it means, and I do it every day.|Suna Hanım bana yedi yaşımdayken öğretti. "İnsanlara değil, karşı kıyıya söyle" derdi. Ne demek hâlâ bilmem ama her gün yaparım.
? Where is she now?|Şimdi nerede?|sir+1
= Grace: Oh, honey. She went home. Nine years ago.|Ah canım. Evine döndü. Dokuz yıl oldu.
? Tell her about the ferry|Ona vapuru anlat|akil+1
= Grace: A ferry! So THAT is the far shore. Oh, my. Forty years. ... You've missed her, honey. She went home nine years ago.|Vapur! Karşı kıyı BUYMUŞ demek. Aman Tanrım. Kırk yıl sonra. ... Onu kaçırdınız canım. Dokuz yıl önce evine döndü.
Elif: Home. Home home? Istanbul?|Evine. Yani bizim eve mi? İstanbul'a mı?
Grace: To the quarter with the coloured houses. She said the hills would kill her and that that was the idea.|Renkli evlerin olduğu mahalleye. Yokuşlar beni öldürür, zaten niyetim o, demişti.
> cafe|Laugh until you cry|Ağlayana kadar gülün|30
Elif: Nine years. We could have taken the 99 bus.|Dokuz yıl. Bir otobüse binsek yetermiş.
? We would never have gone anywhere|Yoksa hiçbir yere gitmezdik|elif+2
= Elif: True. And I'd never have stood beside you under that bridge. Don't answer. Drink your coffee.|Doğru. Seninle o köprünün altında da durmazdım. Cevap verme. Kahveni iç.
? Aylin is going to love this|Aylin Hoca buna bayılacak|akil+1
= Elif: "Travel in search of the unrecorded. Result: she is in Balat."|"Kayda geçmemiş olanın izinde seyahat. Sonuç: Balat'ta."
> spot:40.7741,-73.9708|One last hour: the lake in the park|Son bir saat: parktaki göl
.: Somebody rows, badly and in love. A saxophone is practising the same four bars. You write a card to Odette: "Found. She is at home. Thank you for the hems."|Biri kötü kürek çekiyor, âşık belli. Bir saksofon aynı dört ölçüyü çalışıyor. Odette'e kart yazıyorsun: "Bulduk. Evindeymiş. Etekler için teşekkürler."
> photo|This time ask somebody to take you both|Bu kez ikinizi birine çektir
.: A stranger takes it. Your heads are cut off a little. Elif looks at it for a long time. "There I am," she says.|Bir yabancı çekiyor. Kafalarınız azıcık kesilmiş. Elif uzun uzun bakıyor. "İşte ben" diyor.
""", """
## Back|Dönüş
> spot:41.0172,28.9713|Eminönü. Home smells of fish and diesel|Eminönü. Ev balık ve mazot kokuyor
.: The gulls are louder here, and ruder. You could kiss every one of them.|Martılar burada daha gürültülü, daha terbiyesiz. Hepsini tek tek öpebilirsin.
*Mert: Did you bring bread?|Ekmek getirdin mi?
> meet:Mert:cafe|Hand over the bread|Ekmeği teslim et
Mert: It is like a stick. One could row with this.|Sopa gibi bu. Bununla kürek çekilir.
? She lives here, Mert. In Balat|Burada yaşıyormuş Mert. Balat'ta|mert+1
= Mert: The red scarf! I TOLD you! "It goes up, my boy"! I held the door of her taxi!|Kırmızı atkı! DEMİŞTİM! "Yukarı çıkar evladım"! Taksisinin kapısını ben tuttum!
? Which taxi was it?|Hangi taksiydi?|akil+1
= Mert: A yellow one. Don't look at me like that. ... Wait, the red scarf? That was HER?|Sarı olandan. Bakma öyle. ... Dur, kırmızı atkı mı? O MUYDU?
> meet:Nermin:home|Report to Nermin|Nermin'e rapor ver
Nermin: Nine years in this city, and hasn't come to see me. Good. Then I needn't feel bad that I sold her chair.|Dokuz yıldır bu şehirde, bir kere uğramamış. İyi. Sandalyesini sattım diye üzülmeme gerek kalmadı.
.: Then she goes into the kitchen and one hears nothing for a while, not even a spoon.|Sonra mutfağa gidiyor ve bir süre hiçbir şey duyulmuyor, kaşık sesi bile.
> school|You have missed three weeks|Üç haftayı kaçırdın|45
Aylin: You went round half the world to learn the name of a quarter you can see from this window.|Bu pencereden görünen bir mahallenin adını öğrenmek için dünyanın yarısını dolaştın.
Aylin: Good. That is the method. Everything else is reading.|Güzel. Yöntem budur. Gerisi okumak.
> cafe|And the rent is due|Bir de kira günü geldi|60
Cemil: Is she ... did she say anything? About the post?|O... bir şey dedi mi? Mektuplar için?
? We haven't found her yet. She is here|Daha bulmadık. Ama burada|cemil+1
= .: He sits down on the customers' side. He has not done that in fifty years.|Müşteri tarafına oturuyor. Elli yıldır yapmadığı şey.|para+120
? You will tell her yourself|Ona sen kendin anlatacaksın|af+1
= Cemil: Yes. Yes. My knees say no, but they are only knees.|Evet. Evet. Dizlerim hayır diyor ama onlar altı üstü diz.|para+120
> home|Sleep in your own bed|Kendi yatağında uyu|15
Deniz: Welcome home. I've built the house from the napkin. In cardboard. The cat lives in it. She has been sad in it twice, so it works.|Hoş geldin. Peçetedeki evi yaptım. Kartondan. İçinde kedi yaşıyor. İki kere üzüldü, demek ki işe yarıyor.
""", """
## The cat that belongs to nobody|Kimsenin olmayan kedi
.: There is a full plate on the stairs. In this house that has never happened before.|Merdivende dolu bir tabak duruyor. Bu apartmanda böyle bir şey hiç olmamıştı.
> meet:Deniz:home|Deniz is standing in the street in slippers|Deniz terlikle sokakta duruyor
Deniz: Two days. She hasn't sat on anything of mine for two days.|İki gün oldu. İki gündür hiçbir eşyamın üstüne oturmadı.
? She'll come back, cats do|Döner, kediler döner|akil+1
= Deniz: That's what one says of everybody.|Bunu herkes için söylerler.
? Come, we'll look for her|Gel, arayalım|deniz+2
= Deniz: Thank you for not saying "it's only a cat".|"Alt tarafı kedi" demediğin için sağ ol.
> with:Deniz|Through the back streets with Deniz, calling|Deniz'le arka sokaklarda seslenerek|400
~Deniz: Pspsps! ... That was a bag. I've just spoken lovingly to a bag.|Pisi pisi! ... Poşetmiş. Az önce bir poşetle sevgiyle konuştum.
~Deniz: If I were a cat, I'd be somewhere warm, high, and annoying to somebody.|Kedi olsaydım sıcak, yüksek ve birini sinir edecek bir yerde olurdum.
? What did you call her?|Sen ona ne derdin?|deniz+1
= Deniz: "Load-bearing." Because she slept on whatever was holding everything else up.|"Taşıyıcı." Çünkü hep her şeyi ayakta tutan şeyin üstünde uyurdu.
? Under the cars?|Arabaların altı?|akil+1
= Deniz: You look left, I look right. If anybody asks, we're from the council.|Sen sola bak, ben sağa. Soran olursa belediyedeniz.
~Deniz: I never told you: my first week here, she was the only one who came into my room.|Sana hiç söylemedim: İlk haftamda odama gelen tek kişi oydu.
~Deniz: And then you. In that order, sorry.|Sonra da sen. Bu sırayla, kusura bakma.
.: What does one call, when nobody has ever given her a name? On each floor she had a different one. You try all five. Four strange cats come.|Kimse ad vermemişse nasıl çağırılır? Her katta başka bir adı vardı. Beşini de deniyorsun. Dört yabancı kedi geliyor.
> market|Ask where the fish is|Balığın olduğu yere sor|8
.: "Grey, one white foot? Pays with her eyes? She was here on Monday. She went towards the school with a sardine and a plan."|"Gri, tek ayağı beyaz mı? Gözleriyle ödeyen mi? Pazartesi buradaydı. Bir sardalya ve bir planla okula doğru gitti."
> school|The porter knows something|Kapıcı bir şey biliyor|12
.: In the boiler room, in the porter's cap: the cat that belongs to nobody, and four very small ones who belong to her.|Kazan dairesinde, kapıcının kasketinin içinde: kimsenin olmayan kedi ve ona ait dört küçücük yavru.
Deniz: Four! And I drew just one window.|Dört! Ben de tek pencere çizmiştim.
> photo|The family|Aile fotoğrafı
*Nermin: One for me. I'm not saying please, I'm saying one.|Biri benim. Lütfen demiyorum, biri diyorum.
> meet:Mert:any|Mert takes one to his aunt|Mert birini halasına götürüyor
Mert: She'll live among cheese. There are kings who had it worse.|Peynirlerin arasında yaşayacak. Daha kötü yaşayan krallar oldu.
? Name it Wednesday|Adını Çarşamba koy|mert+1
= Mert: Wednesday the cat, of Rize. She will go far.|Rizeli kedi Çarşamba. Bunun önü açık.
? Name it Goat|Adını Keçi koy|mert+2
= Mert: GOAT! Brother, how do you come up with these things!|KEÇİ! Kardeşim, nereden buluyorsun bunları!
""", """
## Judas trees|Erguvanlar
.: One morning the hills along the water are pink. Nobody had said anything.|Bir sabah suyun iki yanındaki tepeler pembe. Kimse haber vermemişti.
*Deniz: Everybody out! Fortress, ten o'clock. Whoever studies today will be reported.|Herkes dışarı! Hisar, saat on. Bugün ders çalışan ihbar edilir.
> market|Something for the picnic|Piknik için bir şeyler al|10
.: You buy olives. Everybody will have bought olives. There will be five kinds of olives and no bread.|Zeytin alıyorsun. Herkes zeytin almış olacak. Beş çeşit zeytin olacak, ekmek olmayacak.
> with:Mert|Along the water with Mert and the olives|Mert ve zeytinlerle su boyunca|400
~Mert: Carry the bag. No, I'll carry it. No, you. It's the olives, they have a personality.|Torbayı sen taşı. Yok, ben taşırım. Yok, sen. Zeytinler yüzünden, bunların kişiliği var.
~Mert: See that yalı? Eleven rooms and nobody opens the shutters. Give it to my aunt for one summer.|Şu yalıyı görüyor musun? On bir oda, kepengi açan yok. Bir yazlığına halama ver.
? What would she do with it?|Ne yapardı onunla?|mert+1
= Mert: Cheese in the bath, cousins in the salon, and a queue at the gate by August.|Küvete peynir, salona kuzenler, ağustosta da kapıda kuyruk.
? Do you want to go back home after?|Bitince memlekete dönecek misin?|akil+1
= Mert: Every evening yes, every morning no. What's that called?|Her akşam evet, her sabah hayır. Bunun adı ne?
~Mert: Angler! Any luck, uncle? ... He says the fish are at the picnic already.|Balıkçı! Rastgele amca! ... Balıklar çoktan piknikteymiş.
~Mert: You were in that wrong street with me on the first day. I tell everybody it was a bus. It sounds better.|İlk gün o yanlış sokakta yanımda sen vardın. Herkese otobüstü diyorum. Daha iyi duruyor.
.: Wooden houses, fishermen, a boy asleep on his father's toolbox. At each stop someone brings the spring in on their coat.|Ahşap yalılar, balıkçılar, babasının alet çantasında uyuyan bir çocuk. Her durakta biri paltosunda baharı içeri getiriyor.
> spot:41.0847,29.0560:Deniz|The fortress of Rumeli|Rumeli Hisarı
Deniz: Built in four months. FOUR. Our staircase has been under repair for two years.|Dört ayda yapılmış. DÖRT. Bizim merdiven iki yıldır tamirde.
Mert: Olives, anybody?|Zeytin isteyen?
.: Five kinds. No bread. Mert pulls the French stick out of his bag. It has got no harder; it couldn't.|Beş çeşit. Ekmek yok. Mert çantadan Fransız ekmeğini çıkarıyor. Daha da sertleşmemiş, zaten sertleşemezdi.
? Make a toast with tea|Çayla kadeh kaldır|mert+1
= Mert: To everybody who took the wrong bus!|Yanlış otobüse binen herkese!
? Lie down in the grass and look up|Çimene uzan, yukarı bak|deniz+1
= Deniz: The sky is the only roof I trust.|Güvendiğim tek çatı gökyüzü.
> photo|All of them against the pink hill|Pembe tepenin önünde hepsi
[elif>5]Elif: Give me the camera. No, stay in it. I can do it with the timer. I practised for this, all right?|Makineyi ver. Yok, sen kadrajda kal. Zamanlayıcıyla yapacağım. Bunun için çalıştım, tamam mı?
[elif<6]Elif: Nice. You are always the one who isn't in it. Now you know how it is.|Güzel. Karede olmayan hep sensin. Şimdi anladın nasıl bir şey olduğunu.
> with:Elif|Along the water with Elif|Elif'le su boyunca|450
~Elif: The others are pretending to look at boats. They are not looking at boats.|Ötekiler teknelere bakıyormuş gibi yapıyor. Teknelere bakmıyorlar.
~Elif: These trees flower for two weeks. The rest of the year nobody knows which ones they are.|Bu ağaçlar iki hafta çiçek açıyor. Yılın geri kalanında hangileri olduğunu kimse bilmiyor.
? I'd know|Ben bilirdim|elif+1
= Elif: You didn't know the bus.|Sen otobüsü bilememiştin.
? Take a picture, then|O zaman fotoğrafını çek|akil+1
= Elif: Some things I only look at. It's a short list. It's getting longer.|Bazı şeylere yalnızca bakıyorum. Liste kısa. Uzuyor.
~Elif: I've been asked what I'm doing in summer. By two people today. You weren't one of them.|Yazın ne yapacağımı sordular. Bugün iki kişi. Sen onlardan biri değildin.
? Talk with Elif about the summer|Elif'le yazı konuş|elif+2
= Elif: I could stay. There is a job at the darkroom. Or I could go. It depends a bit on whether anybody would mind.|Kalabilirim. Karanlık odada iş var. Gidebilirim de. Biraz da birinin umurunda olup olmamasına bağlı.
? Talk with Deniz about the project|Deniz'le projeyi konuş|deniz+2
= Deniz: The jury is on Tuesday. If they laugh, I shall say it is about the cat.|Jüri salı günü. Gülerlerse kediyle ilgili derim.
? Race Mert to the pier|Mert'le iskeleye kadar yarış|mert+2
= Mert: I let you win. I had eleven olives and a stick in my stomach!|Bilerek yenildim. Midemde on bir zeytinle bir sopa var!
""", """
## Four storeys of cardboard|Dört kat karton
*Deniz: EMERGENCY. The cat sat on the roof. The jury is in two hours. I am lying on the floor and am quite calm.|ACİL. Kedi çatıya oturdu. Jüriye iki saat var. Yerde yatıyorum ve gayet sakinim.
> shop|Glue and cardboard, quickly|Yapıştırıcı ve karton, çabuk|8
.: "For a school project?" - "For a roof." - "Then take the good one."|"Okul ödevi mi?" - "Çatı." - "O zaman iyisinden al."
> home|Rebuild the roof|Çatıyı yeniden yap|40
? Do it exactly as it was|Aynen eskisi gibi yap|akil+1
= Deniz: Eleven point three! You cut it eleven point three. I like it. It stays.|On bir nokta üç! On bir nokta üç kesmişsin. Sevdim. Böyle kalsın.
? Leave the dent the cat made|Kedinin yaptığı çukuru bırak|deniz+2
= Deniz: ... A roof terrace. For one. My God. It was what was missing.|... Çatı terası. Tek kişilik. Aman Tanrım. Eksik olan buymuş.
> with:Deniz|Carry it there with Deniz, in one piece|Deniz'le birlikte, tek parça hâlinde taşıyın|350
~Deniz: Left foot together. LEFT. The other left.|Sol ayak birlikte. SOL. Öbür sol.
~Deniz: Wind. Turn your back to it. You are now a wall. Think like a wall.|Rüzgâr. Sırtını dön. Artık bir duvarsın. Duvar gibi düşün.
? What does a wall think?|Duvar ne düşünür?|deniz+1
= Deniz: "I hope they knew what they were doing."|"İnşallah ne yaptıklarını biliyorlardı."
? Rest a moment|Biraz dinlenelim|akil+1
= Deniz: If I stop I shall see everything that is wrong with it. Walk!|Durursam bütün kusurlarını görürüm. Yürü!
~Deniz: A child just asked whether it's for sale. I said four million. He is going to ask his mother.|Bir çocuk satılık mı diye sordu. Dört milyon dedim. Annesine soracakmış.
~Deniz: If they hate it, we carry it back the same way. If they like it too. I hadn't thought of that.|Beğenmezlerse aynı yoldan geri taşıyacağız. Beğenirlerse de. Bunu düşünmemiştim.
.: A whole pavement of strangers makes room for a cardboard house. Somebody's grandmother holds the chimney at the crossing.|Bir kaldırım dolusu yabancı, karton bir eve yol açıyor. Karşıya geçerken birinin ninesi bacayı tutuyor.
> school|The jury|Jüri|45
.: Five people in black look at it and are silent. One of them bends down and looks through the window the size of a tray.|Siyah giyinmiş beş kişi bakıp susuyor. Biri eğilip tepsi kadar pencereden içeri bakıyor.
.: "Who would live here?" he asks. Deniz looks round to you.|"Burada kim yaşar?" diye soruyor. Deniz dönüp sana bakıyor.
? "Somebody who has just arrived"|"Şehre yeni gelmiş biri"|deniz+2
= .: The man nods slowly. "I lived in such a room," he says. "Nobody ever drew it for me."|Adam ağır ağır başını sallıyor. "Ben böyle bir odada yaşadım" diyor. "Kimse onu bana çizmemişti."
? Leave the answer to Deniz|Cevabı Deniz'e bırak|akil+1
= Deniz: Anybody who owns only one coat. And, for the time being, a cat.|Tek paltosu olan herkes. Bir de, şimdilik, bir kedi.
> restaurant|Deniz has passed. Eat!|Deniz geçti. Yemek zamanı!|40
[deniz>6]Deniz: I'm putting your name on the plan. Small, in the corner where the engineer goes. Because it stands up.|Adını plana yazıyorum. Küçük, mühendisin yazıldığı köşeye. Çünkü bina ayakta duruyor.
Deniz: And now find your Suna. I've drawn a house where one may be sad. I should like to know whether she'd take it.|Şimdi git Suna'nı bul. İçinde üzülebilinen bir ev çizdim. Tutar mıydı, bilmek isterim.
""", """
## Fourth floor, no lift|Dördüncü kat, asansör yok
.: At four in the morning somebody knocks with a slipper on the heating pipe. Three times, a pause, three times.|Sabahın dördünde biri terlikle kalorifer borusuna vuruyor. Üç kere, ara, üç kere.
> meet:Nermin:home|Nermin sits on the stairs|Nermin merdivende oturuyor
Nermin: It's nothing. It's only sitting on my chest and won't get up.|Bir şey yok. Yalnızca göğsümde bir şey oturuyor, kalkmıyor.
? Call for help at once, keep her talking|Hemen yardım çağır, onu konuştur|nermin+2
= Nermin: The key is under the pot. The rent book is ... why are you holding my hand? Go on holding it.|Anahtar saksının altında. Kira defteri de... Elimi niye tutuyorsun? Tutmaya devam et.
? Wake up Deniz, carry her together|Deniz'i uyandır, birlikte taşıyın|deniz+1
= Deniz: Chair. Under the arms. The staircase is one metre ten wide, I have measured it, we'll get through.|Sandalye. Koltuk altından. Merdiven bir metre on santim, ölçtüm, geçeriz.
> hospital|The long corridor|Uzun koridor|60
.: A clock, a vending machine, a row of chairs on which the entire house gradually takes its place. The man from the fifth floor, who never needs anything, has brought coffee for all.|Bir saat, bir otomat ve bütün apartmanın yavaş yavaş dizildiği bir sıra sandalye. Hiçbir şey istemeyen beşinci kattaki adam herkese kahve getirmiş.
.: The doctor: "She came in good time. An hour later I wouldn't be smiling. Who is the family?" Seven people get up.|Doktor: "Tam vaktinde geldi. Bir saat sonra böyle gülümsemezdim. Ailesi kim?" Yedi kişi ayağa kalkıyor.
> pharmacy|Fetch what is on the list|Listedekileri al|10
.: You pay before you've counted. Then you count. It's all right. It is what money is for.|Saymadan ödüyorsun. Sonra sayıyorsun. Olsun. Para bunun için var.|para-60
> meet:Nermin:hospital|She is allowed one visitor|Tek ziyaretçiye izin var
Nermin: I dreamt I had to hand the house over and nobody had aired the rooms.|Rüyamda evi teslim ediyordum, kimse odaları havalandırmamış.
Nermin: If you find Suna, tell her the chair was sold but I kept the cushion.|Suna'yı bulursan söyle, sandalyeyi sattım ama minderini sakladım.
? You'll tell her yourself|Kendin söylersin|nermin+1
= Nermin: Good. One needs an appointment, otherwise one gets old.|İyi. İnsanın bir randevusu olmalı, yoksa yaşlanıyor.
? I'll tell her|Söylerim|suna+1
= Nermin: And don't cry on the blanket, it belongs to the state.|Battaniyeye de ağlama, devlet malı.
> home|Hold the fort|Eve göz kulak ol|35
.: You water her plants, collect the milk money, settle a quarrel about shoes. By the evening you understand that a house is a job.|Çiçeklerini suluyor, süt parasını topluyor, ayakkabı kavgası çözüyorsun. Akşama doğru anlıyorsun: apartman dediğin bir iştir.
> meet:Nermin:home|She's back, with a stick|Bastonla geri döndü
Nermin: Who moved my flowerpot? ... Leave it. It's better there. Come, there is soup. This time you made it? Heaven help us.|Saksımı kim oynattı? ... Kalsın. Orada daha iyi. Gel, çorba var. Bu sefer sen mi yaptın? Allah yardımcımız olsun.
""", """
## The coloured houses|Renkli evler
> spot:41.0297,28.9487|Balat|Balat
.: Houses like a row of books that somebody has leant against each other. Washing over the street, children under the washing, a ball everywhere.|Birbirine yaslanmış kitaplar gibi evler. Sokağın üstünde çamaşır, çamaşırın altında çocuklar, her yerde bir top.
.: You ask at the first corner for Suna Elmas. "Which Suna?" Four of them live here. One is a cat.|İlk köşede Suna Elmas'ı soruyorsun. "Hangi Suna?" Burada dört tane var. Biri kedi.
> market|Ask the grocer|Bakkala sor|10
.: "Red scarf? Buys lemons and honey, always on a Tuesday, for the voices. No, not her voice. The voices."|"Kırmızı atkılı mı? Limonla bal alır, hep salı günü, sesler için. Yok, kendi sesi değil. Sesler."
> any|Ask at the next door|Yandaki kapıya sor
.: A man with flour to his elbows: "Up the slope, till you hear it. If it is out of tune you're wrong. No: if it is out of tune you're right."|Dirseklerine kadar unlu bir adam: "Yokuştan yukarı, sesi duyana kadar. Falsoysa yanlış yerdesin. Yok yok: Falsoysa doğru yerdesin."
? Buy a warm bagel from him|Ondan sıcak bir simit al|para-10
= .: "For the teacher take one too. She says she doesn't want any. Then she eats half."|"Hocaya da bir tane götür. İstemem der. Sonra yarısını yer."
? Run up the slope|Yokuşu koşarak çık|akil+1
= .: At the top you understand what she meant about these hills.|Tepede, bu yokuşlar için ne demek istediğini anlıyorsun.
> ask:3|Ask where the singing comes from|Şarkının nereden geldiğini sor
~.: "What singing? Ah, THAT singing. After thirty years I hear it only when it stops."|"Ne şarkısı? Ha, O şarkı. Otuz yıldır yalnızca susunca duyuyorum."
~.: "My daughter is in it. Front row." He is very proud. You remember that it's those who can't sing who sit in front.|"Benim kız orada. En önde." Çok gururlu. Söyleyemeyenlerin öne oturduğunu sonra öğreneceksin.
? Is the teacher strict?|Hoca sert mi?|suna+1
= .: "She once stopped a whole choir because one boy was sad. Is that strict?"|"Bir keresinde bir çocuk üzgün diye bütün koroyu durdurdu. Sertlik mi bu?"
? What's her name?|Adı ne?|sir+1
= .: "Hoca. What else would a teacher be called?"|"Hoca. Hocanın adı başka ne olur?"
~.: "Blue door, no, the other blue door. Go up until you run out of breath, then one more house."|"Mavi kapı, yok, öbür mavi kapı. Nefesin bitene kadar çık, sonra bir ev daha."
.: First you think it's a radio. Then it stops, somebody laughs, and it begins again at the same place. Radios do not do that.|Önce radyo sanıyorsun. Sonra duruyor, biri gülüyor ve aynı yerden yeniden başlıyor. Radyo öyle yapmaz.
> photo|The door behind which they sing|Arkasında şarkı söylenen kapı
.: A piece of paper on it: "Children's choir. Tuesday and Wednesday. Those who can't sing sit in front."|Üstünde bir kâğıt: "Çocuk korosu. Salı ve çarşamba. Söyleyemeyenler öne otursun."
? Knock|Çal|suna+1
= .: The singing goes on. You knock again, in time. Now it stops.|Şarkı sürüyor. Yine çalıyorsun, bu kez ritme uygun. Şimdi duruyor.
? Wait until they have finished|Bitirmelerini bekle|suna+2
= .: You sit on the step for a whole lesson. You have waited since October; the letters longer.|Bütün bir ders basamakta oturuyorsun. Sen ekimden beri bekliyorsun, mektuplar daha uzun zamandır.
> meet:Suna:any|She stands in the door|Kapıda duruyor
Suna: You are from Wednesday. I mean, today is Wednesday. I mean ... you have his forehead.|Sen çarşambadansın. Yani bugün çarşamba. Yani... Onun alnı sende.
.: Small. A red scarf. The same laugh, folded a little at the edges from much use.|Ufak tefek. Kırmızı atkı. Aynı gülüş, çok kullanılmaktan kenarları azıcık kıvrılmış.
""", """
## Suna|Suna
> cafe|She wants tea. In a glass|Çay istiyor. Bardakta|30
Suna: Don't say anything yet. Let me guess. He died, and you have come with a watch.|Daha bir şey söyleme. Tahmin edeyim. Öldü, sen de bir saatle geldin.
? No! He sends messages. With one dot|Hayır! Mesaj atıyor. Tek noktalı|dede+1
= Suna: One dot. That is him. He never knew when a thing was finished.|Tek nokta. Odur. Bir şeyin ne zaman bittiğini hiç bilemezdi.
? I have come with letters|Mektuplarla geldim|sir+1
= Suna: Letters. He never wrote. ... Say that again, slowly, I am a deaf old teacher.|Mektup mu? O hiç yazmadı. ... Bir daha söyle, yavaşça, sağır bir hocayım ben.
.: You lay the fourteen envelopes on the table. She does not touch them. She moves her glass, so that it doesn't leave a ring on them.|On dört zarfı masaya koyuyorsun. Dokunmuyor. İz bırakmasın diye bardağını çekiyor.
Suna: So I went across the world because I was angry with a drawer.|Demek ben dünyanın öbür ucuna bir çekmeceye kızdığım için gitmişim.
? Tell her about Cemil|Ona Cemil'i anlat|af+1
= Suna: Little Cemil with the ears? He used to bring me tea and turn red. Oh, that poor boy. All that time.|Kulaklı küçük Cemil mi? Bana çay getirir, kıpkırmızı olurdu. Ah zavallı çocuk. Bunca zaman.
? Tell her: you had a life too|De ki: sizin de bir hayatınız oldu|suna+1
= Suna: I did! And how! Don't you dare be sorry for me. I sang under a bathtub, I hear.|Oldu ya! Hem de ne hayat! Sakın bana acıma. Küvet altında şarkı söylemişim, öyle duydum.
? Give her the bobbin|Ona masurayı ver|nermin+1
= .: She laughs. Really laughs, bent over, holding on to the table. It is she. Nermin was right.|Gülüyor. Gerçekten gülüyor, iki büklüm, masaya tutunarak. Odur. Nermin haklıymış.
> meet:Nermin:home|Take her to her old room|Onu eski odasına götür
Nermin: You're late.|Geciktin.
Suna: The ferry.|Vapur.
.: That is all they say about fifty years. Then they both talk at once until it gets dark.|Elli yıl hakkında dedikleri bu kadar. Sonra karanlık basana kadar ikisi birden konuşuyor.
> home|She stands at the window|Pencerede duruyor|20
Suna: A finger of sea. They have left it. How decent of them.|Parmak kadar deniz. Bırakmışlar. Ne kadar kibarlar.
Suna: I'll read them here. One a day. I'm not going to gobble them, I have waited too well for that.|Burada okuyacağım. Günde bir tane. Yutar gibi okumam, o kadar güzel bekledim ki.
[deniz>4]Deniz: If you ever want a house, madam, I have one. In cardboard. The cat would have to agree.|Bir gün ev isterseniz hanımefendi, bende bir tane var. Kartondan. Kedinin de razı olması lazım.
> meet:Cemil:cafe|And now the hardest door|Şimdi en zor kapı
.: She stands before the counter. He holds on to a tray that has nothing on it.|Kadın tezgâhın önünde duruyor. Adam boş bir tepsiye tutunuyor.
Cemil: Suna abla. I ...|Suna abla. Ben...
Suna: One tea, Cemil. No sugar. And sit down, for heaven's sake, you've been standing since 1969.|Bir çay Cemil. Şekersiz. Otur da Allah aşkına, 1969'dan beri ayaktasın.
[af>2]Cemil: The child told me I could put it down one day. I did not believe it. Look, my hands.|Bu çocuk bana bir gün bu yükü bırakabileceğimi söylemişti. İnanmamıştım. Bak, ellerime bak.
[af<3]Cemil: The child was angry with me and was right. Somebody had to be, before anybody could stop.|Bu çocuk bana kızdı, haklıydı. Birinin kızması lazımdı ki sonra biri kızmayı bırakabilsin.
> with:Suna|See her to the pier|Onu iskeleye kadar geçir|400
~Suna: Not so fast. I have walked these streets in my head for thirty years and I was slower.|Yavaş. Bu sokakları otuz yıl kafamın içinde yürüdüm, orada daha yavaştım.
~Suna: Here was a sweet shop. The owner paid me in Turkish delight to sing in front of the shop next door.|Burada bir şekerci vardı. Yandaki dükkânın önünde söyleyeyim diye bana lokumla para verirdi.
? What did you sing?|Ne söylerdiniz?|suna+1
= Suna: Whatever was slow. People don't buy when it's quick, they dance.|Ağır ne varsa. Hızlı olunca almazlar, oynarlar.
? Were you never angry with him?|Ona hiç kızmadınız mı?|dede+1
= Suna: For eleven years, daily. It keeps one warm. Then I forgot to one morning, and that was much worse.|On bir yıl, her gün. İnsanı sıcak tutuyor. Sonra bir sabah kızmayı unuttum, asıl kötüsü oydu.
~Suna: How is his knee? He had a bad knee. He'll have told you it's the weather.|Dizi nasıl? Kötü bir dizi vardı. Havadan demiştir sana.
~Suna: You listen like somebody who writes things down afterwards. Leave the knee out.|Sonradan yazacak biri gibi dinliyorsun. Dizi yazma.
? Will you see him?|Onu görecek misiniz?|dede+1
= Suna: At my age one doesn't "see" people. One has tea with them and tells them what they did wrong. Yes.|Benim yaşımda insan "görüşmez". Çay içer, neyi yanlış yaptığını yüzüne söyler. Evet.
? Not until you want to|Siz isteyene kadar olmaz|suna+2
= Suna: That is the first time in my life somebody has said that. Then I want to.|Hayatımda ilk kez biri bana bunu söylüyor. O zaman istiyorum.
""", """
## An empty frame|Boş çerçeve
*Aylin: Your paper is due. And there is a hall. I may have told some people. I may have told all of them.|Ödevinin günü geldi. Bir de salon var. Birkaç kişiye söylemiş olabilirim. Hepsine söylemiş olabilirim.
> meet:Suna:any|Ask her about the photograph|Ona fotoğrafı sor
Suna: Two metres high? I should have washed my hair.|İki metre mi? Saçımı yıkasaydım keşke.
? May we hang it?|Asabilir miyiz?|elif+1
= Suna: Hang it. But the third one must be in it. The boy who took it. Without him we're only two people on some steps.|Asın. Ama üçüncü kişi de içinde olacak. Çeken çocuk. O olmazsa merdivende iki kişiyiz yalnızca.
? You may say no|Hayır diyebilirsiniz|suna+1
= Suna: I know, child. That is exactly why I'm saying yes. But the third one must be in it. The boy who took it.|Biliyorum çocuğum. Tam da bu yüzden evet diyorum. Ama üçüncü kişi de olacak. Çeken çocuk.
> shop|Yakup has one thing left|Yakup'ta bir şey daha varmış
Yakup: He photographed everybody, and nobody photographed him. Once I did. By accident. I was testing the shutter.|Herkesi çekti, kimse onu çekmedi. Bir kez ben çektim. Kazara. Perdeyi deniyordum.
.: Kadir, twenty, blurred, turning away. He is smiling at somebody outside the picture.|Kadir, yirmisinde, bulanık, yüzünü çeviriyor. Karenin dışındaki birine gülümsüyor.
> home|Write it. All of it|Yaz. Hepsini|50
.: You begin six times. The seventh time you write: "On the photograph there are three people, although one sees only two."|Altı kere başlıyorsun. Yedincide şöyle yazıyorsun: "Fotoğrafta üç kişi var, gerçi yalnızca ikisi görünüyor."
? Say what Cemil did|Cemil'in yaptığını yaz|sir+1
= Deniz: He read it. He said: leave it in. And that you've put a comma wrong.|Okudu. "Kalsın" dedi. Bir de virgülü yanlış koymuşsun.
? Write only "the post was late"|Yalnızca "posta gecikti" yaz|cemil+2
= Deniz: Those who know will know. The rest will blame the post. The post can bear it.|Bilen bilir. Gerisi postayı suçlar. Posta kaldırır.
> school|The hall is full|Salon dolu|55
Aylin: I said two hours. I meant twenty minutes. Speak to the far shore, somebody told me.|İki saat dedim. Yirmi dakika demek istedim. Karşı kıyıya konuş, öyle dediler bana.
.: You speak. In the third row a red scarf, beside it Nermin, beside her Cemil Usta in a suit from another century. Mert is already crying at the title.|Konuşuyorsun. Üçüncü sırada kırmızı bir atkı, yanında Nermin, onun yanında başka yüzyıldan kalma takım elbisesiyle Cemil Usta. Mert daha başlıkta ağlıyor.
> photo|On the wall: two pictures and a frame|Duvarda: iki resim ve bir çerçeve
Elif: Two metres of them on the left. Kadir, small, on the right. In the middle the empty one, with a pencil on a string.|Solda iki metre onlar. Sağda küçücük Kadir. Ortada boş olan, ipe bağlı bir kalemle.
.: By evening it is full of names. People who waited, people who were late, people whom nobody wrote about. Somebody has drawn a goat.|Akşama kadar isimlerle doluyor. Bekleyenler, geç kalanlar, hakkında kimsenin yazmadıkları. Biri de keçi çizmiş.
Aylin: You pass. I had to invent a grade, it will cause trouble. Go home now, historian.|Geçtin. Not uydurmak zorunda kaldım, başım derde girecek. Hadi evine git, tarihçi.|akil+2
""", """
## Tuesday|Salı
*Dede: I have bought a ticket. Tell nobody that I'm nervous. I arrive on Wednesday.|Bilet aldım. Heyecanlandığımı kimseye söyleme. Çarşamba geliyorum.
> meet:Nermin:home|The house is upside down|Ev ayağa kalkmış
Nermin: He can sleep in Deniz's bed, Deniz with the cat, the cat with me. It is all worked out.|Deniz'in yatağında yatar, Deniz kediyle, kedi benimle. Hepsini ayarladım.
? Help her with the dolma|Sarmaya yardım et|nermin+2
= Nermin: Thinner! That's not a dolma, that is a suitcase. ... Good. That one we can show to people.|Daha ince! Sarma değil o, bavul. ... Hah. Bu insan içine çıkar.
? Fix the light on the stairs|Merdiven ışığını tamir et|akil+1
= Nermin: Two years! In two years nobody! I'll make you the caretaker.|İki yıl! İki yılda kimse yapmadı! Seni kapıcı yapacağım.
> cafe|The last shift before summer|Yazdan önceki son vardiya|60
Cemil: Six glasses. You are carrying six glasses. Since when?|Altı bardak. Altı bardak taşıyorsun. Ne zamandır?|para+120
.: You have no idea. It must have happened on some ordinary day.|Hiç fikrin yok. Sıradan bir gün olmuş olmalı.
Cemil: I'm hanging my brother in the first row. Yakup's picture. Next to the clock, so that he isn't late.|Ağabeyimi ilk sıraya asıyorum. Yakup'un çektiğini. Saatin yanına, geç kalmasın diye.
> shop|Something for grandfather to wear|Dedene giyecek bir şey bul|12
.: "Wedding, court or dance?" asks the seller. You think about it for a long time. "Ferry," you say.|Satıcı "düğün mü, mahkeme mi, oyun mu?" diyor. Uzun uzun düşünüyorsun. "Vapur" diyorsun.
> meet:Mert:any|Mert has practised the ending|Mert sonunu çalışmış
Mert: Your grandfather whistled it to me on the telephone. Up, not down! Now I can't play the old one any more. It sounds like a door left open.|Deden telefonda ıslıkla söyledi. Yukarı, aşağı değil! Artık eskisini çalamıyorum. Açık kalmış kapı gibi geliyor.
[mert>7]Mert: After the summer I'm coming back a week early. In case somebody new takes the wrong bus. Somebody ought to be on it.|Yazdan sonra bir hafta erken döneceğim. Belki yeni biri yanlış otobüse biner. İçinde biri olmalı.
> spot:41.0360,29.0305:Elif|Elif at the shore of Kuzguncuk|Elif Kuzguncuk sahilinde
Elif: I've been offered the darkroom. Yakup says I have the patience. He's never seen me wait for a bus.|Karanlık odayı bana teklif etti. Yakup bende sabır var diyor. Beni otobüs beklerken görmemiş.
? Stay|Kal|elif+3
= Elif: One word. All year long you talk and talk, and then one word. ... I'd already said yes, you know. I only wanted to hear it.|Tek kelime. Bütün yıl konuş konuş, sonra tek kelime. ... Çoktan kabul etmiştim, biliyor musun. Yalnızca duymak istedim.
? Whatever you choose, send the photos|Neyi seçersen seç, fotoğrafları gönder|elif+1
= Elif: You're a good friend. An annoyingly good one. I'll stay for a year, and then we'll see what the light does.|İyi bir arkadaşsın. Sinir bozacak kadar iyi. Bir yıl kalırım, sonra ışığa bakarız.
> home|Try to sleep|Uyumaya çalış|15
.: The finger of sea is silver tonight. Somewhere a train sets off with an old man in it who has put on his good shoes far too early.|Parmak kadar deniz bu gece gümüş rengi. Bir yerlerde bir tren kalkıyor, içinde iyi ayakkabılarını fazla erken giymiş yaşlı bir adam var.
""", """
## Wednesday|Çarşamba
*Dede: The trains don't go to the old station any more. I got off one before and am walking. Don't come to meet me. Wait on the steps.|Trenler artık eski gara gitmiyormuş. Bir önceki durakta indim, yürüyorum. Karşılamaya gelme. Merdivende bekle.
> with:Mert|To the station by the shore, Mert comes along|Sahilden gara, Mert de geliyor|350
~Mert: I'm only coming as far as the corner. I said that three corners ago.|Köşeye kadar geliyorum. Üç köşe önce de öyle demiştim.
~Mert: What if they don't like each other? Fifty years! I don't even like my own photographs from last year.|Ya birbirlerini sevmezlerse? Elli yıl! Ben geçen seneki fotoğraflarımı bile sevmiyorum.
? Then they'll have tea|O zaman çay içerler|mert+1
= Mert: True. There is nothing in this country that ends without tea.|Doğru. Bu memlekette çaysız biten bir şey yok.
? I'm nervous too|Ben de heyecanlıyım|deniz+1
= Mert: Give me your hand. There. Black Sea handshake. It breaks two fingers and one fear.|Ver elini. Hah. Karadeniz usulü. İki parmak, bir korku kırar.
~Mert: Here I stop. This bit is yours. Go. GO.|Ben burada duruyorum. Burası senin. Yürü. YÜRÜ hadi.
.: Simit, diesel, seaweed. A student with a suitcase bumps into you. "Sorry," they say. "No harm done, neighbour," you say, and walk on, and only then notice it.|Simit, mazot, yosun. Bavullu bir öğrenci sana çarpıyor. "Pardon" diyor. "Zararı yok komşu" deyip yürüyorsun ve ancak o zaman farkına varıyorsun.
> spot:40.9972,29.0190:Dede|The steps of Haydarpaşa|Haydarpaşa'nın merdivenleri
Dede: You have got thinner. No. Taller. No. What is it?|Zayıflamışsın. Yok. Uzamışsın. Yok. Neyin değişti?
? I live here now|Artık burada yaşıyorum|dede+1
= Dede: Yes. That's it. It took me three months in those days, and then I had to go.|Evet. İşte o. Bende üç ay sürmüştü, sonra gitmem gerekti.
? You are wearing your good shoes|İyi ayakkabılarını giymişsin|akil+1
= Dede: Since yesterday noon. I slept in them. Don't tell your mother.|Dün öğleden beri. Onlarla uyudum. Annene söyleme.
.: Somebody comes round the corner of the building. Small. A red scarf. She stops at the lowest step.|Binanın köşesinden biri çıkıyor. Ufak tefek. Kırmızı atkı. En alt basamakta duruyor.
Suna: You're late, Halil.|Geç kaldın Halil.
Dede: The post.|Posta.
.: Then nobody says anything, and it is not the bad kind of silence.|Sonra kimse bir şey demiyor, ama kötü sessizliklerden değil bu.
> photo|The same steps, the same two|Aynı merdiven, aynı iki kişi
Elif: Don't move. No, move. Be as you are.|Kıpırdamayın. Yok, kıpırdayın. Nasılsanız öyle durun.
.: And at the edge, because he doesn't know where to put himself, the sleeve of Cemil Usta. "Leave it in," say both of them together.|Kenarda da, kendini nereye koyacağını bilemediği için, Cemil Usta'nın kolu. İkisi bir ağızdan "kalsın" diyor.
> with:Dede+Suna|To the ferry with the two of them|İkisiyle birlikte vapura|400
~Dede: Everything has got bigger except the gulls. The gulls are the same gulls.|Martılar dışında her şey büyümüş. Martılar aynı martı.
~Suna: He walks on the outside, look. He always walked on the outside, so that the cars get him first.|Bak, dış taraftan yürüyor. Hep dıştan yürürdü, araba önce ona çarpsın diye.
? Ask him what he did with his half|Kendi yarısını ne yaptığını sor|dede+1
= Dede: I sang it to the goats. They are a difficult audience. They left at the good part.|Keçilere söyledim. Zor seyirci. En güzel yerinde giderlerdi.
? Fall a few steps behind|Birkaç adım geride kal|suna+1
= .: From behind they are nineteen and twenty-one. It is only their coats that are old.|Arkadan bakınca on dokuz ve yirmi bir yaşındalar. Yaşlı olan yalnızca paltoları.
~Dede: She used to hold up two fingers when she wanted me to come in with the second voice.|İkinci sesle gireyim diye iki parmağını kaldırırdı.
~.: Suna says nothing. She is holding up two fingers.|Suna bir şey demiyor. İki parmağını kaldırmış.
.: Suna begins, not loudly. At the place where it always stopped, she stops. Everybody aboard waits without knowing what for.|Suna başlıyor, yüksek sesle değil. Hep durduğu yerde duruyor. Vapurdaki herkes neyi beklediğini bilmeden bekliyor.
.: And grandfather, who has only ever sung to goats, sings the end. It goes up.|Ve yalnızca keçilere şarkı söylemiş olan deden, sonunu söylüyor. Yukarı çıkıyor.
.: The captain has not taken any money from anybody.|Kaptan kimseden para almamış.
> spot:40.9790,29.0253|Moda. Wednesday|Moda. Çarşamba
Dede: I married a good woman, and I loved her for forty-four years. I'd like you to know that.|İyi bir kadınla evlendim, kırk dört yıl sevdim onu. Bunu bilmeni isterim.
Suna: And I sang in three countries. I'd like you to know that. Now sit down. What did you mean in the eighth letter by "the thing with the goat"?|Ben de üç ülkede şarkı söyledim. Sen de bunu bil. Şimdi otur. Sekizinci mektuptaki "keçi meselesi" ne demekti?
.: They sit on the bench and argue about 1969. They look like two people who have a lot of time.|Bankta oturup 1969'u tartışıyorlar. Çok vakti olan iki insan gibi görünüyorlar.
[dede>7]Dede: I gave you an envelope at the bus door because I did not dare open it myself. You did, for me too. Thank you, my child.|Otobüsün kapısında sana bir zarf verdim, çünkü kendim açmaya cesaret edemedim. Benim yerime de sen açtın. Sağ ol evladım.
[dede<8]Dede: You did not tell me much on the way. I noticed. It runs in the family. Shall we two stop with it now?|Yolda bana pek bir şey anlatmadın. Fark ettim. Aileden geliyor. İkimiz artık bıraksak mı şunu?
> any|All of them round one table|Hepsi tek masada|45
[af>2]Cemil: Tea for everybody. On the house. The first one, and also the second.|Herkese çay. Bizden. İlki de, ikincisi de.
[af<3]Cemil: Tea for everybody. And one for you, who was angry with me and came to work all the same.|Herkese çay. Bir tane de bana kızıp yine de işe gelen sana.
[elif>9]Elif: I've developed the one from the park. You and me, heads cut off. It hangs in the darkroom, in the first row. I thought you should know.|Parktakini bastım. Sen ve ben, kafalar kesik. Karanlık odada ilk sırada asılı. Bil istedim.
[elif<10]Elif: Next year I need an assistant with no plan and bad shoes. You come to mind.|Seneye plansız ve kötü ayakkabılı bir asistana ihtiyacım var. Aklıma sen geliyorsun.
[deniz>8]Deniz: They're going to build it! One. As a hostel for new students. With a tray window in every room. I cried on the engineer.|Yapıyorlar! Bir tane. Yeni gelen öğrencilere yurt olarak. Her odada tepsi pencere. Mühendisin üstüne ağladım.
[deniz<9]Deniz: The ceiling came down this morning. On a Wednesday! I'd said Thursday. I am so ashamed.|Tavan bu sabah çöktü. Çarşamba günü! Perşembe demiştim. Çok utanıyorum.
[mert>9]Mert: Cousin! My aunt has kept a corner for you. The next one along. She says you may owe her for it.|Kuzen! Halam sana bir köşe ayırdı. Kendi köşesinin yanı. Borcunu sonra ödersin diyor.
[mert<10]Mert: I passed everything! Even the one with the goat. Especially the one with the goat!|Hepsinden geçtim! Keçili olandan bile. Hele keçili olandan!
> walk|Alone for a moment, along the water|Bir an tek başına, su boyunca|250
.: One suitcase, one rucksack, and the sea at the foot of the steps. It is not even a year ago.|Bir bavul, bir sırt çantası ve merdivenlerin dibinde deniz. Üstünden bir yıl bile geçmedi.
? Write to your mother: I've eaten|Annene yaz: yemek yedim|dede+1
= *Anne: And the door? And the window? ... I'm proud of you. Now put something on, it's windy there.|Kapıyı? Pencereyi? ... Seninle gurur duyuyorum. Şimdi üstüne bir şey al, orası rüzgârlıdır.
? Write nothing. Just listen|Hiçbir şey yazma. Dinle|sir+1
= .: A ferry hoots. Somebody on it is singing, badly. It is Wednesday.|Bir vapur düdük çalıyor. İçinde biri kötü kötü şarkı söylüyor. Günlerden çarşamba.
""")
}
