package com.umutk.pulse.extras.maps

/** The shorter stories, another one for each part of the world, in the words of [StreetTaleCity]. */
internal object StreetTaleWorld {
    /** Anatolia: grandfather's shop has been shut for a year, and the key comes by post. */
    val ANATOLIA = listOf("""
## The key|Anahtar
> spot:39.7650,30.5255|The old quarter of Odunpazarı|Odunpazarı, eski mahalle
.: Pink houses, blue houses, a street that bends as if it were looking back at you. You were six when you were last here.|Pembe evler, mavi evler, dönüp sana bakıyormuş gibi kıvrılan bir sokak. En son altı yaşındayken gelmiştin.
.: In your pocket is a key as long as your hand. No letter came with it. Only a label: "Water the geranium."|Cebinde el boyunda bir anahtar. Yanında mektup yoktu. Yalnızca bir etiket: "Sardunyayı sula."
> meet:Hatice:home|The neighbour has seen you first|Komşu seni önce görmüş
Hatice: You're Rıza Usta's. You walk like him, as if the pavement owed you something.|Sen Rıza Usta'nınsın. Onun gibi yürüyorsun, kaldırım sana borçluymuş gibi.
? I've come to sell the shop|Dükkânı satmaya geldim|sat+1
= Hatice: So they said. Eat first. Nobody should sell anything hungry.|Öyle dediler. Önce ye. Aç karnına bir şey satılmaz.
? I've come to water the geranium|Sardunyayı sulamaya geldim|usta+1
= Hatice: At last someone who can read a label.|Nihayet etiket okuyabilen biri.
> shop|Open the shop|Dükkânı aç|30
.: Dust, light, and forty pipes in a glass case, carved out of white stone. Meerschaum. It floats, he used to say, because it forgets that it is stone.|Toz, ışık ve cam dolapta beyaz taştan oyulmuş kırk pipo. Lületaşı. "Yüzer" derdi, "çünkü taş olduğunu unutur."
.: On the bench is a forty-first, half done: a face. It has no eyes yet.|Tezgâhta kırk birincisi, yarım: bir yüz. Gözleri daha yok.
> home|The room over the shop|Dükkânın üstündeki oda|15
.: The geranium is dead. You water it all the same.|Sardunya kurumuş. Yine de suluyorsun.
""", """
## The offer|Teklif
> meet:Orhan:cafe|The buyer has ordered for you already|Alıcı senin yerine sipariş vermiş bile
Orhan: I am a man of few words. A hotel. Eleven rooms. Your walls, my money. Friday.|Az konuşan bir adamım. Otel. On bir oda. Senin duvarların, benim param. Cuma.
? How much?|Ne kadar?|sat+1
= .: He writes a figure on a sugar wrapper. You could study for three years on that sugar wrapper.|Şeker kâğıdına bir rakam yazıyor. O şeker kâğıdıyla üç yıl okursun.
? And the pipes?|Peki pipolar?|usta+1
= Orhan: Decoration. In the lobby. ... What? I like them!|Dekor. Lobiye. ... Ne var? Seviyorum onları!
> market|Bread, tea, soap|Ekmek, çay, sabun al|8
.: The grocer will not take money. "Your grandfather's account is still open," he says. "In his favour."|Bakkal para almıyor. "Dedenin hesabı hâlâ açık" diyor. "Alacaklı olan o."
> shop|Sweep, at least|Hiç değilse süpür|40
.: Under the bench is a box of names. Each pipe that was sold, with to whom and why. "To the postman, because of his daughter's wedding. Not paid. Paid enough."|Tezgâhın altında bir kutu isim. Satılan her pipo, kime ve neden. "Postacıya, kızının düğünü için. Ödemedi. Yeterince ödedi."
> meet:Naz:shop|A girl stands in the doorway|Kapıda bir kız duruyor
Naz: Are you open? I'm Naz. I used to do the polishing. He said I had the right thumbs.|Açık mısınız? Ben Naz. Cilayı ben yapardım. Başparmakların tam bu işe göre derdi.
? We're closed|Kapalıyız|sat+1
= Naz: He used to say that too. Then he'd put the kettle on.|O da öyle derdi. Sonra çaydanlığı koyardı.
? Show me|Göster bana|usta+2
= Naz: First you do nothing. For an hour. You hold the stone until it's as warm as you are.|Önce hiçbir şey yapmıyorsun. Bir saat. Taşı, senin kadar ısınana kadar tutuyorsun.
""", """
## White dust|Beyaz toz
> shop|First lesson|İlk ders|60
.: You ruin one, two, three. The fourth looks like a potato. Naz puts it into the window.|Bir, iki, üç tane bozuyorsun. Dördüncüsü patatese benziyor. Naz onu vitrine koyuyor.
Naz: So that people see we are working again.|Yeniden çalıştığımızı görsünler diye.
> with:Naz|To the stone men, on foot, as he used to go|Taşçılara, onun gittiği gibi yürüyerek|400
~Naz: He always walked it. He said on the way there you are a buyer, on the way back a carver.|Hep yürürdü. Giderken alıcısındır, dönerken ustasındır derdi.
~Naz: Look for white dust on the doorsteps. Where it is, somebody still works.|Eşiklerde beyaz toz ara. Nerede varsa orada hâlâ çalışan vardır.
? How did you end up with him?|Sen onun yanına nasıl geldin?|usta+1
= Naz: I came in out of the rain. He gave me a cloth and a pipe instead of a towel. It took me four years to notice.|Yağmurdan kaçıp girdim. Bana havlu yerine bir bez, bir de pipo verdi. Fark etmem dört yıl sürdü.
? Is there any money in it?|Bu işte para var mı?|sat+1
= Naz: No. But nobody has ever fallen asleep over it either.|Yok. Ama başında uyuyakalan da olmadı.
~Naz: Everybody greets you. It's the walk. You put your feet down like him.|Herkes sana selam veriyor. Yürüyüşünden. Ayağını onun gibi basıyorsun.
~Naz: If you sell on Friday, sell me the bench. Not the shop. Just the bench.|Cuma satacaksan tezgâhı bana sat. Dükkânı değil. Yalnızca tezgâhı.
.: Doors, cats, one mulberry tree. Everybody on the way knew him. He never learnt to drive, he said it made one arrive too soon.|Kapılar, kediler, tek bir dut ağacı. Yol üstündeki herkes onu tanırmış. Araba kullanmayı hiç öğrenmemiş, insan fazla erken varıyor dermiş.
> meet:Bekir:any|The digger's son|Taşçının oğlu
Bekir: Seventy metres down it lies, soft as cheese. Up here it hardens. Like people from the village in the town.|Yetmiş metre aşağıda peynir gibi yumuşak durur. Yukarı çıkınca sertleşir. Şehre inen köylü gibi.
? Buy a sack|Bir çuval al|para-80
= Bekir: Pay when the first one is sold. That was the arrangement. Oh well, now you've paid. Then take two.|İlki satılınca ödersin, anlaşma öyleydi. Neyse, ödedin artık. O zaman iki tane al.
? Ask about grandfather's last visit|Dedenin son gelişini sor|usta+1
= Bekir: He took one stone only. He said: this one is for a face I can't get right.|Tek bir taş aldı. "Bu, bir türlü tutturamadığım bir yüz için" dedi.
> photo|The plain in the evening|Akşam ovası
*Hatice: Come before dark. The geranium has done something.|Hava kararmadan gel. Sardunya bir şeyler yapıyor.
> home|One green leaf|Tek yeşil yaprak|12
.: You sit in front of it like in front of a television.|Karşısında televizyon izler gibi oturuyorsun.
""", """
## The fair|Panayır
> meet:Naz:shop|Naz has rented a table|Naz bir masa kiralamış
Naz: Craft market by the river. We've got forty pipes, nobody smokes any more, and one potato. What do we sell?|Nehir kenarında el işi pazarı. Kırk pipomuz var, artık kimse içmiyor, bir de patatesimiz. Ne satacağız?
? Stories. We've got the box|Hikâye. Kutumuz var ya|usta+2
= Naz: To each one its card! "This one has waited since 1983 for somebody who can whistle."|Her birine kartını koyarız! "Bu, 1983'ten beri ıslık çalabilen birini bekliyor."
? Lower the prices|Fiyatı kırarız|sat+1
= Naz: Then they'll be cheap pipes that nobody smokes.|O zaman kimsenin içmediği ucuz pipolar olur.
> with:Naz|Carry it all to the river with Naz|Naz'la hepsini nehre taşıyın|350
~Naz: Forty pipes weigh nothing. It's the names that are heavy.|Kırk piponun ağırlığı yok. Ağır olan isimler.
~Naz: Practise on me. I'm a tourist, I don't smoke, I'm in a hurry.|Üstümde alıştırma yap. Turistim, sigara içmem, acelem var.
? This one floats|Bu, suda yüzer|usta+1
= Naz: It ... what? See, I've stopped. You have eight seconds now. That's all one ever gets.|Suda... ne? Bak, durdum. Şimdi sekiz saniyen var. İnsana hep o kadar verilir.
? It's very cheap today|Bugün çok ucuz|sat+1
= Naz: And I've walked on. Did you see? I didn't even turn my head.|Yürüdüm gittim. Gördün mü? Başımı bile çevirmedim.
~Naz: The potato goes in front. Everybody will ask about the potato.|Patates öne. Herkes patatesi soracak.
.: Gondolas on the river, students on the grass. It is a town that has decided to be cheerful and sticks to it.|Nehirde gondollar, çimende öğrenciler. Neşeli olmaya karar vermiş ve sözünde duran bir şehir.
> any|A day behind the table|Masanın arkasında bir gün|60
.: You sell nine. One to a man who can whistle. He is not allowed to go until he has done it twice.|Dokuz tane satıyorsun. Birini ıslık çalabilen bir adama. İki kere çalmadan bırakmıyorsunuz.|para+450
Orhan: I bought the potato. Don't ask. It looks like my uncle.|Patatesi aldım. Sorma. Amcama benziyor.
> meet:Hatice:home|Hatice wants to see the half face|Hatice yarım yüzü görmek istiyor
Hatice: Those are my cheekbones. When I was twenty. That old donkey.|Bunlar benim elmacık kemiklerim. Yirmi yaşımdayken. İhtiyar eşek.
Hatice: He asked me once a year how I wanted my eyes. I always said: laughing. He said, then I must wait till I see it.|Yılda bir kere gözlerin nasıl olsun diye sorardı. Hep "gülsün" derdim. "O zaman görene kadar bekleyeceğim" derdi.
? Make her laugh|Onu güldür|usta+2
= .: You tell her about the potato. And there they are, the eyes. Naz is already holding the pencil.|Ona patatesi anlatıyorsun. İşte orada o gözler. Naz kalemi çoktan eline almış.
? Leave it unfinished|Yarım kalsın|sir+1
= Hatice: Perhaps you're right. A face that waits is a face too.|Belki haklısın. Bekleyen yüz de yüzdür.
""", """
## Friday|Cuma
> shop|One more night at the bench|Tezgâhta bir gece daha|60
.: Towards morning the stone is as warm as you are, and you no longer know which of you is which.|Sabaha karşı taş senin kadar ılık, hangisi sen hangisi taş artık bilmiyorsun.
> meet:Orhan:cafe|Orhan has brought the contract|Orhan sözleşmeyi getirmiş
? Sell it|Sat|sat+4
= Orhan: Good. ... Why do I not feel good? Listen. The ground floor stays a workshop. Write it in. I'll never get that potato out of my head.|Güzel. ... Niye içime sinmiyor? Bak. Alt kat atölye kalsın. Yaz oraya. O patates aklımdan çıkmayacak yoksa.|para+3000
? Don't sell|Satma|usta+4
= Orhan: I knew it. I've already bought the house next door. Hotels need neighbours who make something. Send me guests, I'll send you mine.|Biliyordum. Yandaki evi aldım bile. Otele, bir şey üreten komşu lazım. Sen bana müşteri gönder, ben sana.
> spot:39.7650,30.5255:Naz|Naz is painting the sign|Naz tabelayı boyuyor
[usta>6]Naz: "Rıza Usta and Grandchild." I have left room beneath. For the thumbs.|"Rıza Usta ve Torunu." Altında yer bıraktım. Başparmaklar için.
[usta<7]Naz: "Rıza Usta's." I'll look after it. You come when you can. The key is as long as your hand, you can't lose it.|"Rıza Usta'nın Yeri." Ben bakarım. Sen geldikçe gelirsin. Anahtar el kadar, kaybedemezsin.
> photo|The street that looks back|Dönüp bakan sokak
.: In the upper window the geranium has a flower. Red, a little too loud. Just like him.|Üst pencerede sardunya bir çiçek açmış. Kırmızı, biraz fazla gürültülü. Tıpkı onun gibi.
""")

    /** Japan: an umbrella taken by mistake wants to go back to its owner. */
    val JAPAN = listOf("""
## The wrong umbrella|Yanlış şemsiye
> spot:35.6595,139.7005|The great crossing at Shibuya|Shibuya'daki büyük kavşak
.: The lights change, a thousand people walk towards you, and not one of them touches you. It rains.|Işık değişiyor, bin kişi üstüne yürüyor ve hiçbiri sana değmiyor. Yağmur yağıyor.
.: Your first evening in Tokyo. On the plane you learnt eleven sentences. Nine of them are apologies.|Tokyo'da ilk akşamın. Uçakta on bir cümle öğrendin. Dokuzu özür dilemek için.
> cafe|Get out of the rain|Yağmurdan kaç|25
.: Coffee, a wet window, twenty clear umbrellas in the stand. You take yours. In the street you see that it isn't.|Kahve, ıslak bir cam, şemsiyelikte yirmi saydam şemsiye. Seninkini alıyorsun. Sokakta görüyorsun ki seninki değil.
.: Round the handle is a strip of paper: "To whoever took this: it is all right. It leaks on the left. Please bring it to Sora, when it stops raining."|Sapına bir kâğıt sarılı: "Bunu alan kişiye: Önemli değil. Sol tarafı akıtır. Yağmur durunca lütfen Sora'ya getirin."
? Who writes such a thing?|Kim böyle bir şey yazar?|merak+1
= .: Somebody whose umbrella has been taken before. Many times.|Şemsiyesi daha önce de alınmış biri. Hem de çok kez.
? Go back at once|Hemen geri dön|nazik+1
= .: The waitress bows. "Ah. The umbrella. It's your turn, then."|Garson eğiliyor. "Ah. Şemsiye. Demek sıra sizde."
> meet:Yuki:shop|Ask the lady next door|Yandaki hanıma sor
Yuki: That one! I had it in March. Before me a taxi driver had it. Sora? No, I didn't find Sora either. But I found a job on the way.|O şemsiye! Martta bendeydi. Benden önce bir taksicideydi. Sora mı? Yok, ben de bulamadım. Ama ararken iş buldum.
> hotel|A room as big as a drawer|Çekmece kadar bir oda|15
.: There's even a tiny window. In it, tiny, a train passes, all lit up. The umbrella drips politely into the bath.|Minicik bir penceresi bile var. İçinden minicik, ışıl ışıl bir tren geçiyor. Şemsiye kibarca banyoya damlıyor.
""", """
## Those who had it|Ona sahip olanlar
> meet:Kenji:any|The taxi driver from February|Şubattaki taksici
Kenji: I drove about with it for a month and asked every guest: are you Sora? Three said yes, so as not to disappoint me.|Bir ay onunla dolaştım, her müşteriye "siz Sora mısınız" diye sordum. Üçü beni üzmemek için evet dedi.
? Did you ever open it?|Hiç açtınız mı?|merak+1
= Kenji: Of course. Look inside, on the cloth. That's why I couldn't leave it anywhere.|Tabii. İçine, kumaşına bakın. O yüzden hiçbir yere bırakamadım.
? Thank you for passing it on|Elden ele geçirdiğiniz için teşekkürler|nazik+1
= Kenji: Open it. No, inside, on the cloth. One must see it before one thanks anybody.|Açın onu. Yok, içini, kumaşını. İnsan teşekkür etmeden önce görmeli.
.: On the inside small names are written in ink, thirty or more, each in a different hand. It is a guest book.|İçinde mürekkeple küçük isimler yazılı, otuzdan fazla, her biri ayrı el yazısı. Bir ziyaretçi defteri bu.
> ask:4|Ask whether anybody knows the umbrella|Şemsiyeyi tanıyan var mı, sor
~.: She bows, you bow, she bows. Neither of you gets round to the umbrella.|O eğiliyor, sen eğiliyorsun, o eğiliyor. Şemsiyeye sıra gelmiyor.
~.: "I had it for one night," says a man with a trumpet case. "I got home dry. It was the only thing that went right that week."|"Bir gece bendeydi" diyor trompet kutulu bir adam. "Eve ıslanmadan vardım. O hafta düzgün giden tek şey oydu."
? Did you write your name in it?|İçine adınızı yazdınız mı?|merak+1
= .: "Small. By the third rib. Is it still there?" It is. He looks at it for a long time.|"Küçücük. Üçüncü telin yanına. Duruyor mu?" Duruyor. Uzun uzun bakıyor.
? What went wrong that week?|O hafta ne ters gitti?|nazik+1
= .: "Everything. That's when one notices umbrellas." He asks how YOU are. You had not expected that.|"Her şey. İnsan şemsiyeyi öyle zamanda fark ediyor." Sonra SENİN nasıl olduğunu soruyor. Bunu beklemiyordun.
~.: A schoolboy reads the label aloud twice, very seriously, and salutes the umbrella.|Bir öğrenci etiketi iki kere, büyük bir ciddiyetle okuyup şemsiyeye selam veriyor.
~.: "The cook at the counter. Ask the cook. He looks at everybody's umbrella."|"Tezgâhtaki aşçı. Aşçıya sorun. Herkesin şemsiyesine bakar."
.: Nobody speaks. A schoolboy is asleep on the shoulder of a stranger, who has been missing his stop for some time now rather than move.|Kimse konuşmuyor. Bir öğrenci bir yabancının omzunda uyuyor, adam kıpırdamamak için epeydir ineceği durağı kaçırıyor.
> restaurant|Noodles at the counter|Tezgâhta erişte|30
.: The cook reads the names by the light of the stove. "This one," he says, "that's my handwriting. I was nineteen."|Aşçı isimleri ocağın ışığında okuyor. "Bu" diyor, "benim yazım. On dokuzumdaydım."
? How old IS this umbrella?|Bu şemsiye kaç yaşında?|merak+1
= .: "The cloth is from last year. The handle was my father's. The ribs are Yuki's. It's always the same umbrella."|"Kumaşı geçen yıldan. Sapı babamındı. Telleri Yuki'nin. Hep aynı şemsiye."
? Eat up, bow, pay|Bitir, eğil, öde|para-25
= .: "The cloth is new each year," he calls after you. "But it's always the same umbrella!"|"Kumaşı her yıl yenilenir" diye sesleniyor arkandan. "Ama hep aynı şemsiye!"
> photo|The names against the light|Işığa karşı isimler
.: There is one gap, right at the edge. It's about as long as your name.|Tam kenarda tek bir boşluk var. Aşağı yukarı senin adın uzunluğunda.
""", """
## When it stops raining|Yağmur durunca
.: It doesn't stop for five days. You begin to like it.|Beş gün durmuyor. Hoşuna gitmeye başlıyor.
> school|A language lesson|Bir dil dersi|40
.: "Sora," writes the teacher on the board. "It is a name. But above all it's a word. Sky."|Öğretmen tahtaya "Sora" yazıyor. "Bir isimdir. Ama her şeyden önce bir sözcüktür. Gökyüzü."
? So it isn't a person?|Yani bir insan değil mi?|merak+2
= .: "Bring it to the sky, when it stops raining," she reads. She takes off her glasses. "I have been teaching for thirty years. May I hold it a moment?"|"Yağmur durunca gökyüzüne getirin" diye okuyor. Gözlüğünü çıkarıyor. "Otuz yıldır öğretmenim. Bir dakika tutabilir miyim?"
? Perhaps it's both|Belki ikisi birden|nazik+1
= .: "That", says the teacher, "is the most Japanese thing you've said so far."|"Bu" diyor öğretmen, "şimdiye kadar söylediğin en Japonca şey."
> meet:Yuki:shop|Tell Yuki|Yuki'ye anlat
Yuki: The sky! And I asked at the town hall! ... You have to go somewhere high. With everybody who had it.|Gökyüzü! Ben de belediyeye sordum! ... Yüksek bir yere çıkman lazım. Ona sahip olan herkesle.
> shop|A new strip of cloth for the left side|Sol tarafa yeni bir kumaş parçası|10
.: You choose blue. If you look closely, the umbrella is by now made of about nine umbrellas.|Mavi seçiyorsun. Yakından bakınca şemsiye artık aşağı yukarı dokuz şemsiyeden oluşuyor.
> home|Mend it|Onu tamir et|35
.: You prick yourself twice. For the first time in this city you've forgotten to be a stranger.|İki kere parmağına batırıyorsun. Bu şehirde ilk kez yabancı olduğunu unuttun.
""", """
## Sky|Gökyüzü
*Yuki: Weather report: clear from eleven. The cook has closed his shop. HE HAS NEVER CLOSED HIS SHOP.|Hava durumu: on birden sonra açık. Aşçı dükkânını kapattı. DÜKKÂNINI HİÇ KAPATMAZDI.
> with:Yuki|To the meeting point with Yuki and the others|Yuki ve ötekilerle buluşma yerine|350
~Yuki: The cook has put on a tie. I didn't know he had a neck.|Aşçı kravat takmış. Boynu olduğunu bilmiyordum.
~Yuki: We have all walked past each other for years. It took an umbrella.|Hepimiz yıllarca birbirimizin yanından geçmişiz. Bir şemsiye gerekti.
? Who had it first?|İlk kimdeydi?|merak+1
= Yuki: Everybody says: the one before me. If you follow that long enough you come out at the weather.|Herkes "benden önceki" diyor. Yeterince geri gidersen sonunda havaya çıkıyorsun.
? Will you miss it?|Özleyecek misiniz?|nazik+1
= Yuki: You can't miss a thing that is always with somebody.|Hep birinin elinde olan şey özlenmez.
~Yuki: Slower, please. The taxi driver isn't used to walking.|Yavaş lütfen. Taksici yürümeye alışık değil.
.: Taxi driver, cook, Yuki, the teacher, a man with a violin case whom nobody knows, but whose name is on the cloth.|Taksici, aşçı, Yuki, öğretmen ve kimsenin tanımadığı ama adı kumaşta yazan keman kutulu bir adam.
> spot:35.6595,139.7005:Kenji|The crossing, just before eleven|Kavşak, on bire az kala
.: The last drops. All over the crossing the umbrellas go down, one after another, like flowers closing. Only one stays open.|Son damlalar. Bütün kavşakta şemsiyeler çiçek kapanır gibi birer birer iniyor. Bir tanesi açık kalıyor.
? Hold it up|Onu yukarı kaldır|merak+1
= .: Light falls through the names. For a moment they lie on your sleeve, on the ground, on the face of the taxi driver. Then the crossing turns green.|Işık isimlerin içinden düşüyor. Bir an kolunda, yerde, taksicinin yüzünde duruyorlar. Sonra kavşağa yeşil yanıyor.
? Give it to the oldest to hold|En yaşlıya ver, o tutsun|nazik+2
= .: The cook holds it, both hands, like something hot. Light falls through the names on to his white jacket.|Aşçı onu sıcak bir şey gibi iki eliyle tutuyor. Işık, isimlerin içinden beyaz ceketine düşüyor.
> photo|Everyone under one umbrella|Herkes tek şemsiye altında
Kenji: And now you. There's the pen. There is always just one gap.|Şimdi sen. Kalem burada. Hep tek bir boşluk kalır.
> cafe|Where it began|Başladığı yerde|25
.: You write your name. Then a new strip for the handle: "It is all right. It no longer leaks. Please bring it to Sora."|Adını yazıyorsun. Sonra sap için yeni bir kâğıt: "Önemli değil. Artık akıtmıyor. Lütfen Sora'ya getirin."
[merak>3]Yuki: They're asking whether you'd like to stay. The language school needs someone who asks such odd questions. Think about it.|Kalmak ister misin diye soruyorlar. Dil okuluna böyle tuhaf sorular soran biri lazımmış. Bir düşün.
[merak<4]Yuki: Next March the cloth will be worn again. I expect you'll be passing. People do.|Gelecek mart kumaş yine eskir. Herhalde yolun düşer. İnsanların düşüyor.
.: You put it in the stand, among the others. Outside it begins to rain, very lightly.|Onu ötekilerin arasına, şemsiyeliğe koyuyorsun. Dışarıda çok hafif yağmur başlıyor.
""")

    /** Europe: a recipe book goes from hand to hand across the continent. */
    val EUROPE = listOf("""
## Page one|Birinci sayfa
> spot:48.8566,2.2968|Paris, at the foot of the tower|Paris, kulenin ayağı
.: Your aunt had a restaurant with eight tables. She has left you no money, no restaurant, but her recipe book with a hole in it: page seven is torn out.|Halanın sekiz masalı bir lokantası vardı. Sana ne para bıraktı ne lokanta, yalnızca içinde delik olan tarif defterini: Yedinci sayfa yırtılmış.
.: On page six it says: "And now the most important thing." On page eight: "Serve at once."|Altıncı sayfada "Şimdi en önemli şey" yazıyor. Sekizincide "Hemen servis edin."
> meet:Lucien:restaurant|Lucien learnt from her|Lucien ondan öğrenmiş
Lucien: Marguerite's soup! I've tried for twenty years. It's good. It's correct. It isn't it.|Marguerite'in çorbası! Yirmi yıldır deniyorum. Güzel. Doğru. Ama o değil.
? What is missing?|Ne eksik?|tat+1
= Lucien: If I knew, I'd be unbearable. Taste.|Bilsem çekilmez biri olurdum. Tat bakalım.
? Who has the page?|Sayfa kimde?|iz+1
= Lucien: She tore it out herself. In front of me. Laughing. She said: this one goes by post.|Kendi yırttı. Gözümün önünde. Gülerek. "Bu postayla gider" dedi.
> restaurant|An evening in his kitchen|Mutfağında bir akşam|55
.: You cut onions until you no longer know why you're crying. It's a great relief.|Neden ağladığını artık bilmeyene kadar soğan doğruyorsun. İnsanı çok rahatlatıyor.
Lucien: Here is your pay, and an address. Rome. She had a friend there who never answered letters. That's why she trusted him.|Al paran, bir de adres. Roma. Orada mektuplara hiç cevap vermeyen bir arkadaşı vardı. Ona bu yüzden güvenirdi.|para+180
> photo|The city at night|Gece şehir
.: You write under it: "Page one."|Altına "Birinci sayfa" yazıyorsun.
""", """
## The one who never answers|Hiç cevap vermeyen
> spot:41.8990,12.4731|Rome, Piazza Navona|Roma, Navona Meydanı
.: Water, stone, a child being chased round the fountain by an ice cream in its own hand.|Su, taş ve kendi elindeki dondurma tarafından çeşmenin çevresinde kovalanan bir çocuk.
> meet:Ettore:cafe|Ettore, who does not answer|Cevap vermeyen Ettore
Ettore: I read all her letters. Answering is a habit of people who are afraid the other might stop.|Bütün mektuplarını okudum. Cevap vermek, karşıdaki yazmayı bırakır diye korkanların âdetidir.
? She has died, Ettore|O öldü Ettore|kalp+1
= Ettore: I know. Two years ago the letters stopped. I've been sitting here since, so that the postman finds me.|Biliyorum. İki yıl önce mektuplar kesildi. O günden beri burada oturuyorum, postacı beni bulsun diye.
? Have you got page seven?|Yedinci sayfa sizde mi?|iz+1
= Ettore: Half of it. She wasn't stupid.|Yarısı. Aptal değildi o.
.: The half page says: "Take less than you think, and wait longer than you like."|Yarım sayfada şöyle yazıyor: "Düşündüğünden az al, hoşuna gidenden uzun bekle."
> market|Tomatoes. He insists on coming along|Domates. O da gelmekte ısrar ediyor|10
.: He speaks to the tomatoes, not to the seller. He buys two out of sixty.|Satıcıyla değil domatesle konuşuyor. Altmış taneden ikisini alıyor.
> home|Cook with half a page|Yarım sayfayla pişir|45
Ettore: Closer. In Lucien's one tastes the work. In yours one tastes the hurry. Go to Amsterdam. Her daughter-in-heart lives there.|Yaklaştın. Lucien'inkinde emek var. Seninkinde acele. Amsterdam'a git. Kalbinin kızı orada yaşıyor.
? Come with me|Benimle gel|kalp+2
= Ettore: And the postman? ... Give me until tomorrow. I'll leave him a note. My first letter in forty years.|Ya postacı? ... Yarına kadar izin ver. Ona not bırakayım. Kırk yılda ilk mektubum olur.
? I'll write to you|Sana yazarım|iz+1
= Ettore: Do. I shan't answer. You can rely on that.|Yaz. Cevap vermem. Buna güvenebilirsin.
""", """
## Water|Su
> spot:52.3731,4.8926|Amsterdam, the Dam|Amsterdam, Dam Meydanı
.: The houses lean forward as if they wanted to hear better. A hundred bicycles pass, on one of them a wardrobe.|Evler daha iyi duymak ister gibi öne eğilmiş. Yüz bisiklet geçiyor, birinin üstünde gardırop var.
> meet:Femke:shop|Femke mends boats and sells rope|Femke tekne onarıp halat satıyor
Femke: I was a rude girl of twelve who stole bread from her kitchen. She said: if you must steal, then at least steal the good one.|On iki yaşında, mutfağından ekmek çalan kaba bir kızdım. "Madem çalacaksın, hiç değilse iyisini çal" dedi.
? Were you in the recipe too?|Sen de tarifte var mıydın?|kalp+1
= Femke: I was the reason she cooked for nine at eight tables. Here's the other half. I never understood it.|Sekiz masada dokuz kişilik pişirmesinin sebebi bendim. İşte öbür yarısı. Hiç anlamadım.
? May I see the other half?|Öbür yarısını görebilir miyim?|iz+1
= Femke: You're direct. She'd have liked you. Here. I never understood it.|Doğrudan konuya giriyorsun. Seni severdi. Al. Ben hiç anlamadım.
.: "...and set one place too many."|"...ve sofraya bir fazla tabak koy."
> with:Femke|Along the canals with Femke|Femke'yle kanallar boyunca|400
~Femke: Walk on the house side. The bicycles are not going to stop. They have never stopped.|Ev tarafından yürü. Bisikletler durmaz. Hiç durmadılar.
~Femke: She taught me to cook without a recipe. "Read the people," she said, "the pot can't tell you anything."|Bana tarifsiz pişirmeyi öğretti. "İnsanları oku" derdi, "tencere sana bir şey söyleyemez."
? Read me, then|O zaman beni oku|kalp+1
= Femke: You've eaten standing up for a week, and you talk to a notebook. Salt.|Bir haftadır ayakta yiyorsun ve bir defterle konuşuyorsun. Tuz.
? What was her best dish?|En iyi yemeği neydi?|tat+1
= Femke: Leftovers. She cooked too much on purpose, I only understood that later.|Artanlar. Bile bile fazla pişirirdi, sonradan anladım.
~Femke: That was her window. New people now. They've kept the hook where she hung the bread. They don't know what it's for.|Şu onun penceresiydi. Şimdi yeni birileri var. Ekmeği astığı kancayı söktürmemişler. Neye yaradığını bilmiyorlar.
~Femke: One place too many. I've been laying it for twenty years, just in case. Never knew why.|Bir fazla tabak. Ne olur ne olmaz diye yirmi yıldır koyarım. Sebebini hiç bilmedim.
.: Everybody asks what the secret ingredient is. Nobody ever asked who it is.|Herkes gizli malzemenin ne olduğunu soruyor. Kim olduğunu hiç kimse sormamış.
> cafe|Work it out on paper|Kâğıt üstünde çöz|25
? It's a person|Bu bir insan|kalp+2
= .: Less than you think: so that somebody else may bring something. Longer than you like: so that they get there.|Düşündüğünden az: başka biri de bir şey getirsin diye. Hoşuna gidenden uzun: yetişebilsinler diye.
? It's simply a tip for kitchens|Bu yalnızca bir mutfak öğüdü|tat+2
= .: And a good one. A soup that waits gets better. That others arrive meanwhile is chemistry too.|Hem de iyisi. Bekleyen çorba güzelleşir. O arada birilerinin gelmesi de kimya sayılır.
""", """
## Eight tables|Sekiz masa
> spot:48.8566,2.2968:Lucien|Lucien has done something foolish|Lucien bir aptallık yapmış
Lucien: The old place was to let. I signed. For a month. I'm sixty and have signed!|Eski dükkân kiralıkmış. İmzaladım. Bir aylığına. Altmış yaşındayım ve imzaladım!
> market|Take less than you think|Düşündüğünden az al|12
.: Everything in you wants a third bag. You leave it.|İçindeki her şey üçüncü torbayı istiyor. Bırakıyorsun.
> restaurant|Wait longer than you like|Hoşuna gidenden uzun bekle|70
.: Six o'clock. Seven. Eight tables laid for nine. The soup sighs. Lucien walks in circles. Nobody comes.|Saat altı. Yedi. Sekiz masa, dokuz kişilik sofra. Çorba iç çekiyor. Lucien dolanıp duruyor. Kimse gelmiyor.
.: Then Femke, with bread. "Not stolen. Nearly." Behind her neighbours, one with cheese, one with a chair because there might not be enough.|Sonra Femke, elinde ekmekle. "Çalıntı değil. Az kalsın." Arkasında komşular; biri peynirle, biri belki yetmez diye sandalyeyle.
[kalp>3]Ettore: I have written to the postman that I've moved. For an evening. He answered! Such a nice man. Forty years!|Postacıya taşındığımı yazdım. Bir akşamlığına. Cevap verdi! Ne iyi adammış. Kırk yıl!
[kalp<4]*Ettore: I'm not answering your letter. This is about the tomatoes. Two. Out of sixty.|Mektubuna cevap değil bu. Domates için yazıyorum. İki tane. Altmıştan.
> any|Serve at once|Hemen servis et|40
.: The ninth plate stands by the door. At ten a young man comes in out of the rain and asks whether he may use the telephone. All the others stand up to make room.|Dokuzuncu tabak kapının yanında. Saat onda yağmurdan genç bir adam girip telefonu kullanabilir miyim diye soruyor. Ötekilerin hepsi yer açmak için ayağa kalkıyor.
Lucien: That's it. THAT is it. What did you put in?|İşte bu. BU işte. Ne koydun içine?
? Him|Onu|kalp+1
= .: You point to the young man, who has soup on his chin and has forgotten the telephone.|Çenesinde çorba olan ve telefonu unutmuş genç adamı gösteriyorsun.
? Nothing. I left something out|Hiçbir şey. Bir şeyi eksik bıraktım|tat+1
= Lucien: Twenty years! Twenty years I have put things IN!|Yirmi yıl! Yirmi yıldır hep bir şey KOYDUM!
> photo|Nine plates|Dokuz tabak
.: You sew the two halves of page seven together with kitchen thread. Then you tear out page eight, and look for a stamp.|Yedinci sayfanın iki yarısını mutfak ipiyle dikiyorsun. Sonra sekizinci sayfayı yırtıp bir pul arıyorsun.
""")

    /** America: a night radio on which hardly anybody rings up. */
    val AMERICA = listOf("""
## Night shift|Gece vardiyası
> spot:40.7580,-73.9855|Times Square, one in the morning|Times Meydanı, gece bir
.: Everything shines and nothing is meant for you. In your pocket: a one-week contract with a radio station that you had to look for on the map twice.|Her şey parlıyor ve hiçbiri senin için değil. Cebinde haritada iki kere aradığın bir radyo istasyonuyla bir haftalık sözleşme.
> meet:Dolores:office|Dolores runs the night|Geceyi Dolores yönetiyor
Dolores: From two to five. Nobody listens. Be nice to them.|İkiden beşe. Kimse dinlemiyor. Onlara iyi davran.
? What do I talk about?|Ne hakkında konuşacağım?|ses+1
= Dolores: If you know that beforehand, it's the daytime programme.|Önceden biliyorsan o gündüz programıdır.
? And if really nobody listens?|Ya gerçekten kimse dinlemiyorsa?|kulak+1
= Dolores: Then you're the only one who hears it. Make sure it's worth it.|O zaman bir tek sen duyuyorsun. Değsin bari.
> office|The first night|İlk gece|55
.: You talk about the weather, a sandwich, your mother. At ten to five the red light flickers. A caller breathes, then says: "Go on about the sandwich."|Havadan, bir sandviçten, annenden söz ediyorsun. Beşe on kala kırmızı ışık yanıp sönüyor. Arayan nefes alıyor, sonra "sandviçi anlatmaya devam et" diyor.
> cafe|Breakfast at the wrong end of the day|Günün yanlış ucunda kahvaltı|25
.: The waitress refills without asking. "You're the sandwich," she says.|Garson sormadan dolduruyor. "Sandviç sensin" diyor.
""", """
## The caller|Arayan
> office|The second night|İkinci gece|55
*Dinleyen: It's me again. I drive the last train to the end of the line. There's nobody in it. I turn you up in all the carriages.|Yine ben. Hattın sonuna giden son treni sürüyorum. İçinde kimse yok. Seni bütün vagonlarda açıyorum.
? What do you see from up there?|Oradan ne görüyorsun?|kulak+2
= *Dinleyen: Windows. Eleven are always lit. I've given them names. Do you want to hear them?|Pencereler. On bir tanesi hep yanık. Onlara isim verdim. Duymak ister misin?
? Tell him a joke|Ona bir fıkra anlat|ses+1
= *Dinleyen: That was terrible. I told it to the whole train.|Berbattı. Bütün trene anlattım.
> with:Dolores|Look for the eleven windows with Dolores|Dolores'le on bir pencereyi arayın|400
~Dolores: I haven't been out in daylight since March. Is it always this loud?|Marttan beri gün ışığına çıkmadım. Hep bu kadar gürültülü mü?
~Dolores: Third floor, green lamp. There. In the daytime it's just a lamp. Poor thing.|Üçüncü kat, yeşil lamba. İşte. Gündüz yalnızca lamba. Zavallı.
? Shall we ring?|Zili çalalım mı?|kulak+1
= Dolores: Never. They let us in at night because we can't see them.|Asla. Bizi gece içeri alıyorlar, çünkü onları göremiyoruz.
? Wave|El salla|ses+1
= Dolores: Somebody waved back! Or cleaned the window. I'm taking it as a wave.|Biri el salladı! Ya da cam sildi. Ben el salladı sayıyorum.
~Dolores: I began because I couldn't sleep. Then I couldn't sleep because I'd begun.|Uyuyamadığım için başlamıştım. Sonra başladığım için uyuyamadım.
~Dolores: You've a good voice for four o'clock. It doesn't want anything from anybody.|Saat dört için iyi bir sesin var. Kimseden bir şey istemiyor.
.: You count windows. In one an old man is waving a duster, or waving. You wave back, to be on the safe side.|Pencereleri sayıyorsun. Birinde yaşlı bir adam toz bezi sallıyor ya da el sallıyor. Ne olur ne olmaz, sen de sallıyorsun.
> walk|Alone to the end of the street|Tek başına sokağın sonuna|250
~.: You try out sentences for tonight, half aloud. A dog turns its head.|Bu geceki cümleleri yarı sesli deniyorsun. Bir köpek başını çeviriyor.
~.: "Good morning to whoever can't sleep." No. "Good morning." Yes.|"Uyuyamayan herkese günaydın." Yok. "Günaydın." Evet.
.: Sea. Nobody had told you that the city stops somewhere, and so quietly.|Deniz. Şehrin bir yerde, hem de bu kadar sessizce bittiğini kimse söylememişti.
> photo|Where the city stops|Şehrin bittiği yer
*Dolores: Eleven listeners last night. I had the counter repaired because I thought it was broken.|Dün gece on bir dinleyici. Sayacı bozuk sanıp tamir ettirdim.
""", """
## Eleven windows|On bir pencere
> office|Say their names on the air|İsimlerini yayında söyle|55
.: "This is for the third floor with the green lamp. For the one who irons at four. For the piano that never gets further than the first page."|"Bu, yeşil lambalı üçüncü kat için. Saat dörtte ütü yapan için. İlk sayfadan öteye geçemeyen piyano için."
.: One after another the lines begin to blink. The one who irons is a nurse. The one with the green lamp can't sleep since her husband doesn't snore any more.|Hatlar birer birer yanıp sönmeye başlıyor. Ütü yapan bir hemşire. Yeşil lambalı olan, kocası artık horlamadığından beri uyuyamıyor.
> meet:Dolores:cafe|Dolores has a letter|Dolores'in elinde bir mektup var
Dolores: They're selling the frequency. On Friday. They want music from a machine. It never has a cold.|Frekansı satıyorlar. Cuma günü. Makineden müzik istiyorlarmış. Hiç nezle olmuyormuş.
? Then we have three nights|O zaman üç gecemiz var|ses+1
= Dolores: That's what I said in 1991 as well. It lasted for thirty years.|1991'de ben de öyle demiştim. Otuz yıl sürdü.
? Do the listeners know?|Dinleyenler biliyor mu?|kulak+1
= Dolores: All eleven? You tell them. I can't do it, I always start to whisper.|On biri mi? Sen söyle. Ben yapamam, hep fısıldamaya başlıyorum.
> hotel|Sleep in the daytime|Gündüz uyu|15
.: You dream of windows.|Rüyanda pencereler görüyorsun.
> shop|Buy eleven candles|On bir mum al|8
.: "Birthday?" - "Sort of." - "Whose?" You don't know what to say. "A light's," you say.|"Doğum günü mü?" - "Sayılır." - "Kimin?" Ne diyeceğini bilemiyorsun. "Bir ışığın" diyorsun.
""", """
## The last programme|Son program
> meet:Dolores:office|Friday, a quarter to two|Cuma, ikiye çeyrek var
Dolores: At five they turn the switch. Till then it belongs to us. What have you prepared?|Beşte şalteri indirecekler. O zamana kadar bizim. Ne hazırladın?
? Nothing. They'll ring|Hiçbir şey. Onlar arar|kulak+2
= Dolores: Now you've understood it. Shame about the timing.|Şimdi anladın işte. Zamanlama kötü oldu.
? A speech|Bir konuşma|ses+2
= Dolores: Then speak it as though to one person only. It always IS only one.|O zaman tek kişiye konuşur gibi konuş. Zaten hep tek kişidir.
> office|From two to five|İkiden beşe|75
.: They ring. The nurse, the green lamp, a baker, a man who has been lost since midnight and is talked home by a taxi driver, live.|Arıyorlar. Hemşire, yeşil lamba, bir fırıncı, gece yarısından beri kayıp olan ve bir taksicinin canlı yayında evine kadar tarif ettiği bir adam.
.: At ten to five the piano plays the second page. Slowly. Nobody breathes. Then all the lines blink at once.|Beşe on kala piyano ikinci sayfayı çalıyor. Ağır ağır. Kimse nefes almıyor. Sonra bütün hatlar aynı anda yanıyor.
.: Five o'clock. The red light goes out. It's very quiet, and you're still holding the microphone like a hand.|Saat beş. Kırmızı ışık sönüyor. Ortalık çok sessiz, mikrofonu hâlâ el tutar gibi tutuyorsun.
> spot:40.7033,-74.0170|The tip of the island at sunrise|Gün doğarken adanın ucu
.: They are standing there. You don't know a single face, and know every one of them as soon as they say good morning.|Orada duruyorlar. Tek bir yüzü tanımıyorsun, günaydın dedikleri anda hepsini tanıyorsun.
*Dinleyen: Look at the bridge. I've been given the early shift. I'm flashing my lights. That's me.|Köprüye bak. Bana sabah vardiyası verdiler. Işıkları yakıp söndürüyorum. O benim.
[kulak>4]Dolores: The baker has a cellar. The nurse has a cousin with an aerial. You listen so well that people want to go on being heard. Monday at two?|Fırıncının bodrumu var. Hemşirenin anteni olan bir kuzeni. Öyle güzel dinliyorsun ki insanlar duyulmaya devam etmek istiyor. Pazartesi ikide mi?
[kulak<5]Dolores: The machine began at one past five. With an advertisement. Three people rang up to complain to it. Come to breakfast, voice.|Makine beşi bir geçe başladı. Reklamla. Üç kişi arayıp ona şikâyet etti. Hadi kahvaltıya, ses.
> photo|Eleven people and a sunrise|On bir kişi ve bir gün doğumu
.: Over there on the water she holds up her lamp. A night worker as well, you think.|Ötede, suyun üstünde o kadın lambasını kaldırmış. O da gece çalışıyor, diye düşünüyorsun.
""")

    /** Any town on earth: a postcard that was written to nobody. */
    val WORLD = listOf("""
## New in town|Şehirde yeni
> ask:2|Say hello to somebody|Birine selam ver
~.: "New? You'll want to know which bakery." He tells you. It takes nine minutes.|"Yeni misin? Hangi fırın iyi, bilmek istersin." Anlatıyor. Dokuz dakika sürüyor.
? And which one do YOU go to?|Peki siz hangisine gidiyorsunuz?|yol+1
= .: He looks round, bends down to you and whispers the other one.|Sağına soluna bakıp eğiliyor ve fısıltıyla ötekini söylüyor.
? Thanks, I'll find it|Sağ olun, bulurum|ev+1
= .: "You will. Follow whoever is smiling."|"Bulursun. Gülümseyenin peşinden git."
~.: "Number nine? Lovely house. There's always somebody in number nine."|"Dokuz numara mı? Güzel ev. Dokuz numarada hep biri vardır."
.: A new town. You don't yet know which corner is the windy one and which dog is only pretending.|Yeni bir şehir. Hangi köşe rüzgârlı, hangi köpek yalnızca numara yapıyor, daha bilmiyorsun.
> home|Your room|Odan|12
.: Behind the mirror somebody has left a postcard. The picture shows this very street. On the back: "To the next one. Begin with the bread."|Aynanın arkasında biri bir kartpostal bırakmış. Resimde tam da bu sokak var. Arkasında: "Senden sonrakine. Ekmekle başla."
? Follow it|Peşinden git|yol+1
= .: What else would you do today?|Bugün yapacak daha iyi neyin var ki?
? Put it back|Yerine koy|ev+1
= .: You do. Then you get hungry. Then you think of bread.|Koyuyorsun. Sonra acıkıyorsun. Sonra aklına ekmek geliyor.
> market|Bread|Ekmek|10
.: "You're from number nine," says the woman at the till. "Those from number nine always come on the first day. Here: a card has been waiting for you."|Kasadaki kadın "sen dokuz numaradansın" diyor. "Dokuz numaradakiler hep ilk gün gelir. Al, sana bir kart bekliyor."
.: "Good. Now carry something for somebody."|"Güzel. Şimdi birinin bir şeyini taşı."
> meet:Ada:any|Somebody with too many bags|Fazla torbası olan biri
Ada: No, no, I can manage. No, I can't. Second floor, thank you. I'm Ada.|Yok yok, taşırım. Yok, taşıyamam. İkinci kat, sağ ol. Ben Ada.
? Are you in on it?|Sen de bu işin içinde misin?|yol+1
= Ada: In on what? I've just got too many potatoes.|Hangi işin? Benim yalnızca fazla patatesim var.
? Carry the lot|Hepsini taşı|ev+1
= Ada: On Thursday I'm making soup out of them. If you're about.|Perşembe bunlardan çorba yapıyorum. Buralardaysan.
""", """
## The second card|İkinci kart
> cafe|Sit where you can see the door|Kapıyı gören yere otur|25
.: Under the sugar bowl, as though by chance: "Find out who has been here longest. Ask them what is missing."|Şekerliğin altında, sanki tesadüfen: "Burada en eski kim, bul. Neyin eksik olduğunu sor."
> meet:Viktor:shop|The watchmaker, sixty-one years|Saatçi, altmış bir yıldır
Viktor: What's missing? A bench. In front of the pharmacy there was one. All of us got to know each other on it, because we had to wait.|Ne mi eksik? Bir bank. Eczanenin önünde bir tane vardı. Hepimiz orada tanıştık, çünkü beklemek zorundaydık.
? Who took it away?|Kim kaldırdı?|yol+1
= Viktor: Nobody. It broke, and each thought that another would mend it.|Hiç kimse. Kırıldı, herkes de başkası tamir eder sandı.
? What do you do now while waiting?|Şimdi beklerken ne yapıyorsunuz?|ev+1
= Viktor: We look at the time. I'm a watchmaker, I shouldn't complain.|Saate bakıyoruz. Saatçiyim, şikâyet etmemem lazım.
> pharmacy|Look at the place|Yerine bir bak|8
.: Four holes in the pavement, neatly spaced. You stand between them for a while and feel oddly as if you were sitting.|Kaldırımda düzgün aralıklı dört delik. Bir süre aralarında duruyorsun ve tuhaf bir şekilde oturuyormuş gibi hissediyorsun.
> photo|Four holes|Dört delik
*Ada: Is that the bench? I had my first kiss on that. And my first argument. Same evening.|O bankın yeri mi? İlk öpücüğüm orada. İlk kavgam da. Aynı akşam.
""", """
## Wood|Tahta
> office|Ask for permission|İzin iste|30
.: "A bench? There's no form for that." - "Is it forbidden?" - The man leafs for a long time. "There's no form for that either."|"Bank mı? Onun formu yok." - "Yasak mı?" - Adam uzun uzun karıştırıyor. "Onun da formu yok."
> shop|Boards, screws, varnish|Tahta, vida, cila|12
? Buy the good wood|İyi tahtayı al|para-90
= .: "For how many people?" asks the seller. You hadn't thought about that. "For more than know each other," you say.|Satıcı "kaç kişilik?" diye soruyor. Hiç düşünmemiştin. "Tanışanlardan fazlası için" diyorsun.
? Ask for leftovers|Artıkları iste|ev+1
= .: You get seven boards of seven different trees. "It'll look like a family," says the seller.|Yedi ayrı ağaçtan yedi tahta veriyorlar. Satıcı "aile gibi görünecek" diyor.
> meet:Ada:home|Ada has got a saw|Ada'da testere var
Ada: From my father. He measured everything three times and then cut it wrong. I'm hereditarily gifted.|Babamdan. Her şeyi üç kere ölçüp yanlış keserdi. Bu yetenek bana miras.
> home|An evening of sawing|Testereyle bir akşam|50
.: It wobbles. You push a folded postcard under the leg. Now it doesn't wobble any more.|Sallanıyor. Ayağının altına katlanmış bir kartpostal koyuyorsun. Artık sallanmıyor.
Ada: One of the cards? Are you allowed to?|Kartlardan biri mi? Yapabilir misin bunu?
? I think that's what they're for|Bence zaten bunun için varlar|yol+1
= Ada: You've been here for a week and you're already strange. Welcome.|Bir haftadır buradasın ve şimdiden tuhafsın. Hoş geldin.
? There'll be others|Başkaları da gelir|ev+1
= Ada: Who writes them, do you think? ... Don't look at me. My writing is dreadful.|Sence bunları kim yazıyor? ... Bana bakma. Benim yazım berbat.
""", """
## The bench|Bank
> with:Ada|Carry it through the town with Ada|Ada'yla onu şehrin içinden taşıyın|350
~Ada: Lift with the knees. I read that. I don't know what it means.|Dizlerinle kaldır. Öyle okumuştum. Ne demek bilmiyorum.
~Ada: Break! Let's sit on it. It's a bench, it can't mind.|Mola! Üstüne oturalım. Bank bu, alınmaz.
? Who's going to sit here?|Buraya kim oturacak?|yol+1
= Ada: The one who's tired, the one who's early, and the two who aren't talking to each other.|Yorulan, erken gelen, bir de birbiriyle konuşmayan iki kişi.
? It wobbles|Sallanıyor|ev+1
= Ada: So do I. Nobody screws me tight either.|Ben de sallanıyorum. Beni de sıkan yok.
~Ada: People are holding doors open for us. Doors we don't even want to go through.|İnsanlar bize kapı tutuyor. Girmek bile istemediğimiz kapıları.
.: At each crossing somebody else takes a corner. By the time you get there it is being carried by six people, and you're only walking beside it.|Her kavşakta başka biri bir ucundan tutuyor. Vardığınızda onu altı kişi taşıyor, sen yalnızca yanında yürüyorsun.
> meet:Viktor:pharmacy|Viktor tries it first|İlk Viktor deniyor
Viktor: Too high. Too hard. Exactly like the old one.|Fazla yüksek. Fazla sert. Tıpkı eskisi gibi.
.: After ten minutes four people are sitting on it who only wanted to buy cough drops.|On dakika sonra üstünde yalnızca öksürük şekeri almaya gelmiş dört kişi oturuyor.
> photo|Full to the edge|Ucuna kadar dolu
Ada: Thursday. Soup. All of them are coming now, it's your fault. Bring chairs. Bring the bench!|Perşembe. Çorba. Senin yüzünden herkes geliyor artık. Sandalye getir. Bankı getir!
> any|Ada's soup|Ada'nın çorbası|45
Viktor: I must confess something. The writing on the cards is mine. The first one was for me too. From the one before.|Bir itirafım var. Kartlardaki yazı benim. İlki bana da gelmişti. Benden öncekinden.
? Sixty-one years ago?|Altmış bir yıl önce mi?|yol+1
= Viktor: "Begin with the bread." I was so angry! I was hungry and I went. And I'm still here.|"Ekmekle başla." Ne kızmıştım! Açtım, gittim. Hâlâ buradayım.
? You could simply have said hello|Selam verseydiniz yeterdi|ev+1
= Viktor: At my age people say hello back and go on. A card one reads twice.|Benim yaşımda selamını alıp geçerler. Kartı insan iki kere okur.
""", """
## The next one|Sıradaki
> meet:Viktor:shop|Viktor is putting on his coat|Viktor paltosunu giyiyor
Viktor: I'm going to live with my daughter, by the sea. The shop is to have a new tenant, and the cards a new hand. My own is shaking.|Kızımın yanına, denize gidiyorum. Dükkâna yeni bir kiracı, kartlara yeni bir el lazım. Benimki titriyor.
[yol>4]Viktor: You asked about it at every corner. That is the most important thing: somebody who still finds it strange.|Her köşede sorup durdun. En önemlisi bu: hâlâ tuhaf bulan biri.
[yol<5]Viktor: You weren't so much interested in the cards. You simply did it. That is even better.|Kartlar seni pek ilgilendirmedi. Doğrudan yaptın. Bu daha da iyi.
> cafe|What does one write to a stranger?|Tanımadığın birine ne yazılır?|30
? "Begin with the bread"|"Ekmekle başla"|ev+1
= .: One doesn't change a thing like that. One only writes it a bit more legibly.|Böyle bir şey değiştirilmez. Yalnızca biraz daha okunaklı yazılır.
? "Sit down first. I made it"|"Önce otur. Bankı ben yaptım"|yol+1
= .: It's a little boastful. You leave it in.|Biraz övünme var. Öyle bırakıyorsun.
> with:Viktor|See Viktor off|Viktor'u uğurla|350
~Viktor: Leave the suitcase to me. It's nearly empty. I've given it all away except the pen.|Bavul bende kalsın. Neredeyse boş. Kalem dışında her şeyi dağıttım.
~Viktor: That tree was as tall as I am. Neither of us noticed when that changed.|Şu ağaç benim boyumdaydı. Ne zaman değişti, ikimiz de fark etmedik.
? What should I know about the street?|Bu sokak hakkında ne bilmeliyim?|yol+1
= Viktor: That it has never once been finished. That's the good thing about it.|Hiçbir zaman bitmediğini. İyi tarafı da bu.
? Will you write to us?|Bize yazar mısınız?|ev+1
= Viktor: To number nine. And you, to whoever comes after.|Dokuz numaraya. Sen de senden sonrakine.
~Viktor: Not so sad. You can't be the first one and the last one at the same time. I've tried it.|Üzülme öyle. İnsan aynı anda hem ilk hem son olamıyor. Denedim.
.: He sits down on the bench once more, looks at his watch, and does something you've never seen him do: he stops it.|Bir kez daha banka oturuyor, saatine bakıyor ve hiç görmediğin bir şey yapıyor: Onu durduruyor.
Viktor: So. Now I'm in no hurry.|Tamam. Şimdi acelem yok.
> home|Behind the mirror|Aynanın arkası|12
.: You put the card in its place. Across the street somebody new gets out of a taxi with one suitcase, looks up at the houses, and doesn't yet know which corner is the windy one.|Kartı yerine koyuyorsun. Karşı kaldırımda yeni biri tek bavulla taksiden iniyor, başını kaldırıp evlere bakıyor ve hangi köşenin rüzgârlı olduğunu daha bilmiyor.
Ada: Well? Are you coming? The bench is getting cold.|Ee? Geliyor musun? Bank soğuyor.
""")
}
