package com.umutk.pulse.extras.maps

/** The story of [StreetTaleCity] goes on: the darkroom, the exam, the snow, the letters, and as far as Paris. */
internal object StreetTaleCity2 {
    val PARTS = listOf("""
## The darkroom|Karanlık oda
*Elif: I have found a man who still develops film with his own hands. Galata, at the foot of the tower. Bring the photograph.|Hâlâ kendi eliyle film yıkayan bir adam buldum. Galata, kulenin dibi. Fotoğrafı getir.
> spot:41.02505,28.97405:Elif|Elif waits by Galata Tower|Elif Galata Kulesi'nin yanında
.: The tower stands there like somebody who has heard every excuse there is.|Kule, bütün bahaneleri duymuş biri gibi dikiliyor orada.
Elif: Everybody photographs it from below. Nobody ever photographs what it sees.|Herkes onu aşağıdan çeker. Onun ne gördüğünü kimse çekmez.
? What does it see?|Ne görüyor?|elif+1
= Elif: Laundry, mostly. And people who are sure nobody looks up.|Çoğunlukla çamaşır. Bir de kimsenin yukarı bakmadığından emin insanlar.
? We are late, come on|Geç kaldık, yürü|akil+1
= Elif: He develops film, his whole life is waiting. But fine, let's go.|Adam film yıkıyor, bütün hayatı beklemek. Neyse, gidelim.
> photo|One picture of the tower, for practice|Alıştırma için kulenin bir fotoğrafı
Elif: Better. You left it room to breathe. Now the workshop, before he goes to lunch until Tuesday.|Daha iyi. Nefes alacak yer bırakmışsın. Hadi atölyeye, adam salıya kadar yemeğe çıkmadan.
> meet:Yakup:shop|The old man of the darkroom|Karanlık odanın ihtiyarı
Yakup: Show me. No, not the front. The front is for relatives. The back.|Göster. Yok, önünü değil. Önü akrabalar içindir. Arkasını.
Yakup: This paper came in one box from Germany, and one boy in this city could afford it, because he washed my father's bottles for it. Kadir.|Bu kâğıttan şehre tek kutu gelmişti Almanya'dan. Onu alabilen tek çocuk vardı, çünkü karşılığında babamın şişelerini yıkardı. Kadir.
? Kadir, Cemil Usta's brother?|Cemil Usta'nın ağabeyi Kadir mi?|sir+1
= Yakup: So Cemil still makes tea. Good. Then somebody from that summer still does something useful.|Demek Cemil hâlâ çay demliyor. Güzel. O yazdan kalan biri hâlâ işe yarıyor.
? You knew him?|Tanır mıydınız?|akil+1
= Yakup: I taught him to be patient. He learnt everything else, that one not.|Ona sabretmeyi öğrettim. Başka her şeyi öğrendi, onu öğrenemedi.
Yakup: He loved that girl, you know. Everyone knew but the two in the picture. The one behind the camera is never seen.|O kızı severdi, biliyor musun. Resimdeki ikisinden başka herkes bilirdi. Makinenin arkasındaki görünmez.
> shop|An hour under the red light|Kırmızı ışıkta bir saat|45
.: Paper floats in the bath. Nothing. Nothing. Then an eye, a railing, a gull. As if the picture were remembering.|Kâğıt banyoda yüzüyor. Hiçbir şey yok. Hiçbir şey. Sonra bir göz, bir korkuluk, bir martı. Sanki resim hatırlıyor.
Yakup: He left a roll here in sixty-nine and never fetched it. I am not a post office. But I am not a rubbish bin either.|Altmış dokuzda burada bir makara bıraktı, almaya gelmedi. Postane değilim ben. Ama çöp kutusu da değilim.
.: Twelve pictures. On eleven of them Suna. On the twelfth a boy of fifteen with a tea tray, holding a bundle of envelopes behind his back.|On iki kare. On birinde Suna var. On ikincisinde çay tepsili, on beşinde bir oğlan. Arkasında bir deste zarf saklıyor.
Elif: Look at his ears. That is Cemil Usta.|Kulaklara bak. Bu Cemil Usta.
> spot:41.0225,28.9752|Down to the water at Karaköy|Aşağı, Karaköy'de suya in
Elif: Are you going to ask him?|Ona soracak mısın?
? Not today|Bugün değil|cemil+1
= Elif: All right. Then today we eat fish and say nothing clever.|Tamam. O zaman bugün balık yer, akıllı laf etmeyiz.
? Of course I will|Tabii soracağım|sir+1
= Elif: Then ask as if you already forgave him. People answer that.|O zaman çoktan affetmiş gibi sor. İnsanlar ona cevap verir.
""", """
## The exam|Sınav
*Deniz: Aylin's midterm is on Friday. Last year eleven people passed. I was the eleventh.|Aylin Hoca'nın vizesi cuma günü. Geçen yıl on bir kişi geçti. On birinci bendim.
> school|The last lecture before it|Vizeden önceki son ders|50
Aylin: I shall ask one question. It will not be in the book. The book is where I looked for things not to ask.|Bir soru soracağım. Kitapta olmayacak. Kitaba, neyi sormayacağıma bakmak için baktım.
Aylin: A city is what remains when everybody who planned it is dead. Think about that. Or sleep, that also helps.|Şehir, onu planlayan herkes öldükten sonra kalandır. Bunu düşünün. Ya da uyuyun, o da işe yarar.
> meet:Mert:cafe|Mert has notes. Allegedly|Mert'te not varmış. Güya
Mert: I wrote everything down. Look.|Her şeyi yazdım. Bak.
.: The page says "city" and beneath it is a very good drawing of a goat.|Sayfada "şehir" yazıyor, altında da çok güzel bir keçi resmi var.
? Teach him what you know|Bildiklerini ona anlat|mert+2
= Mert: Wait, wait. So the walls are older than the mosque, and the water is older than the walls? Why does nobody say it like this?|Dur dur. Yani surlar camiden eski, su da surlardan eski, öyle mi? Niye kimse böyle anlatmıyor?
? Study alone tonight|Bu gece yalnız çalış|akil+2
= Mert: Go, go. The goat and I will manage.|Git git. Keçiyle ben bir şekilde hallederiz.
> spot:41.0162,28.9639|Learn it on the spot: the hill of Süleymaniye|Yerinde öğren: Süleymaniye tepesi
.: You sit on the wall with your notes. The Golden Horn, the roofs, the smoke. The architect lies in a small grave at the corner, as if he were only guarding the plans.|Notlarınla duvara oturuyorsun. Haliç, damlar, duman. Mimar köşede küçücük bir mezarda, sanki yalnızca planlara göz kulak oluyor.
.: A boy sells you tea from a flask. "Exam?" he asks. "You all have that face."|Bir çocuk termostan çay satıyor. "Sınav mı?" diyor. "Hepinizde o surat var."
> home|One night, two lamps|Bir gece, iki lamba|40
Deniz: Question. Why do the old houses lean over the street?|Soru. Eski evler neden sokağa doğru eğilir?
? For more room upstairs|Üst kat genişlesin diye|akil+1
= Deniz: Correct, and boring. Three points.|Doğru, ve sıkıcı. Üç puan.
? To hear the neighbours better|Komşuyu daha iyi duymak için|deniz+1
= Deniz: Wrong, and I shall say it in my own exam.|Yanlış, ama kendi sınavımda bunu yazacağım.
.: At three in the morning the cat that belongs to nobody lies down on chapter four. It was the chapter you did not know.|Gece üçte kimsenin olmayan kedi dördüncü bölümün üstüne yatıyor. Bilmediğin bölüm oydu.
> school|Friday, nine o'clock|Cuma, saat dokuz|55
Aylin: The question: what does this city owe to somebody whose name is on no wall? Two hours. Do not write what you think I think.|Soru: Bu şehir, adı hiçbir duvarda yazmayan birine ne borçludur? İki saat. Benim ne düşündüğümü sandığınızı yazmayın.
? Write about Suna's Wednesday ferry|Suna'nın çarşamba vapurunu yaz|sir+1
= .: You write until your hand hurts. For the first time nobody has to tell you to say more.|Elin ağrıyana kadar yazıyorsun. İlk kez kimsenin "daha fazla yaz" demesine gerek yok.
? Write about the man in the small grave|Küçük mezardaki adamı yaz|akil+1
= .: You write that he drew the domes but not one line about himself. Then you underline nothing, on purpose.|Kubbeleri çizdiğini ama kendisi hakkında tek çizgi çekmediğini yazıyorsun. Hiçbir şeyin altını bilerek çizmiyorsun.
> meet:Mert:school|Outside, breathing|Dışarıda, nefes alarak
Mert: I wrote about my aunt. She sells cheese at one corner for forty years. I think the city owes her a corner.|Ben halamı yazdım. Kırk yıldır aynı köşede peynir satıyor. Bence şehir ona o köşeyi borçlu.
[mert>4]Mert: And I explained the walls the way you did. If I pass, half of it is yours. The goat gets the other half.|Surları da senin gibi anlattım. Geçersem yarısı senin. Öbür yarısı keçinin.
*Aylin: The results hang on my door. You may stop walking past it.|Sonuçlar kapımda asılı. Önünden geçip durmayı bırakabilirsin.
.: You passed. Beside your number, in pencil: "Go on with her."|Geçtin. Numaranın yanında kurşun kalemle: "Onunla devam et."
""", """
## Snow|Kar
*Nermin: Snow. Do not go out without a hat. I can see the street from my window.|Kar yağıyor. Şapkasız çıkma. Penceremden sokağı görüyorum.
> walk|Out into it|Kara çık|300
.: The city that never lowers its voice is whispering. Buses stand in the slope like cows. A man in a suit is sliding down on a tray.|Sesini hiç alçaltmayan şehir fısıldıyor. Otobüsler yokuşta inek gibi duruyor. Takım elbiseli bir adam tepsiyle aşağı kayıyor.
*Mert: This is not snow. In Rize this is called "a little cold". But come and throw some at me.|Bu kar değil. Rize'de buna "azıcık serin" derler. Ama gel, bana biraz at.
> market|Bread and milk for the whole building|Bütün apartmana ekmek ve süt al|10
.: The grocer writes names on a paper bag instead of taking money. "It's snow," he says. "Nobody counts in snow."|Bakkal para almak yerine kese kâğıdına isim yazıyor. "Kar bu" diyor. "Karda hesap yapılmaz."
> meet:Nermin:home|Carry it upstairs, floor by floor|Kat kat yukarı taşı
Nermin: The second floor has a baby, two milks. The fourth is alone, stay five minutes. The fifth says he needs nothing, so he needs most.|İkinci katta bebek var, iki süt. Dördüncü yalnız, beş dakika otur. Beşinci bir şey istemem der, demek en çok ona lazım.
? Stay with the lady on the fourth|Dördüncü kattaki hanımla otur|nermin+1
= .: She shows you how to fold a letter so that it needs no envelope. Someone taught her that in this house. A girl who sang.|Sana mektubu zarfsız katlamayı gösteriyor. Ona bu evde biri öğretmiş. Şarkı söyleyen bir kız.
? Shovel the steps first|Önce merdivenleri küre|akil+1
= Nermin: The last one with a shovel in his hand was a photographer's boy. He wanted to be seen from the window too.|Eline en son kürek alan bir fotoğrafçı çocuktu. O da pencereden görülmek isterdi.
> spot:41.0215,29.0085|Salacak, opposite the Maiden's Tower|Salacak, Kız Kulesi'nin karşısı
.: The tower on its rock has a white hat. Snow falls into the sea and the sea takes it without a word.|Kayanın üstündeki kule beyaz bir şapka giymiş. Kar denize yağıyor, deniz ses etmeden alıyor.
Mert: They say a king locked his daughter in there to protect her. My mother does the same with telephone calls.|Bir kral kızını korumak için oraya kapatmış derler. Annem aynısını telefonla yapıyor.
? Call home, both of you|İkiniz de evi arayın|dede+1
= *Dede: Is there snow? In sixty-eight there was snow. The ferries stopped and we walked and walked. Never mind.|Kar var mı? Altmış sekizde de vardı. Vapurlar durmuştu, yürümüştük de yürümüştük. Neyse.
? Throw a snowball at him|Ona kartopu at|mert+1
= Mert: Treason! In front of a historical monument!|İhanet! Hem de tarihî eserin önünde!
> photo|The tower in the snow|Karda kule
.: You send it to grandfather. For an hour nothing comes. Then: one single dot. He pressed something by mistake, or he did not.|Dedene gönderiyorsun. Bir saat ses yok. Sonra tek bir nokta geliyor. Ya yanlışlıkla bastı ya da değil.
> home|Everybody in one warm room|Herkes tek sıcak odada|30
.: The heating has failed, so the whole house sits at Nermin's. Seven people, one stove, chestnuts. Nobody has had such a good evening in weeks.|Kalorifer bozulmuş, bütün apartman Nermin'de oturuyor. Yedi kişi, bir soba, kestane. Haftalardır kimse böyle güzel bir akşam geçirmemiş.
Nermin: Suna used to say: snow is the city's day off. You two would have got on.|Suna derdi ki: Kar, şehrin izin günüdür. Siz ikiniz iyi anlaşırdınız.
""", """
## A guide for one day|Bir günlük rehber
*Cemil: Forty tourists, and their guide has lost her voice. I said: my waiter studies history. Now run.|Kırk turist var, rehberlerinin sesi kısılmış. "Garsonum tarih okuyor" dedim. Koş şimdi.
> spot:41.0062,28.9760|Sultanahmet, forty people in sun hats|Sultanahmet, güneş şapkalı kırk kişi
.: They look at you as if you had built all of this. You have a borrowed umbrella to hold up and eight weeks of lectures.|Sana bütün bunları sen yapmışsın gibi bakıyorlar. Elinde havaya kaldıracağın ödünç bir şemsiye, kafanda sekiz haftalık ders var.
? Begin with the horses|Atlarla başla|akil+1
= .: "Here they raced, and bet, and lost." At once you have them. Everybody has lost something at some time.|"Burada yarıştılar, bahse girdiler, kaybettiler." Bir anda hepsini kazanıyorsun. Herkes bir ara bir şey kaybetmiştir.
? Admit that it is your first day|İlk günün olduğunu itiraf et|cemil+1
= .: Applause. A lady from the second row gives you a peppermint for your nerves.|Alkış. İkinci sıradan bir hanım sinirlerine iyi gelsin diye naneli şeker veriyor.
> spot:41.0075,28.9785|Hagia Sophia|Ayasofya
.: Fifteen hundred years, and the doorstep is worn down in the middle like a spoon. You say only that: look at the doorstep. It gets quiet.|Bin beş yüz yıl ve eşik ortasından kaşık gibi aşınmış. Yalnızca bunu söylüyorsun: Eşiğe bakın. Ortalık sessizleşiyor.
.: A little girl asks who swept here in all that time. You don't know. Nobody in the lecture asked. You write it on your hand.|Küçük bir kız, bunca zaman burayı kim süpürdü diye soruyor. Bilmiyorsun. Derste kimse sormamıştı. Eline not ediyorsun.
> photo|All forty in one picture|Kırkı da tek karede
.: Thirty-nine. Count again. Thirty-nine.|Otuz dokuz. Bir daha say. Otuz dokuz.
> ask:3|Ask whether anybody has seen the fortieth|Kırkıncıyı gören var mı, sor
~.: "Sun hat? Child, I have seen nothing but sun hats since April."|"Güneş şapkalı mı? Evladım, nisandan beri güneş şapkasından başka bir şey görmedim."
~.: "Tall, laughs a lot, no word of the language? He bought a simit and paid with a joke."|"Uzun boylu, çok gülen, dil bilmeyen biri mi? Simit aldı, parasını şakayla ödedi."
? Which way did he go?|Ne tarafa gitti?|akil+1
= .: "Towards the noise. People like that always go towards the noise."|"Sesin geldiği yere. Öyleleri hep sesin geldiği yere gider."
? Was it a good joke?|Şaka iyi miydi?|cemil+1
= .: "I did not understand it. I am still laughing."|"Anlamadım. Hâlâ gülüyorum."
~.: "Behind the wall, with the old men. And tell them the tea is getting cold."|"Duvarın arkasında, ihtiyarların yanında. Söyle onlara, çay soğuyor."
.: He sits on a wall with three old men, plays backgammon, speaks no word of their language, and is winning.|Üç ihtiyarla bir duvarda oturmuş, tavla oynuyor, dillerinden tek kelime bilmiyor ve kazanıyor.
? Let him finish the game|Oyunu bitirsin|cemil+1
= .: He says it was the best hour of the whole journey. You were not even guiding.|Bütün gezinin en güzel saatiydi diyor. O sırada rehberlik bile yapmıyordun.
? The coach is waiting!|Otobüs bekliyor!|akil+1
= .: The three old men look at you with contempt. "And you study history?" says one.|Üç ihtiyar sana küçümseyerek bakıyor. "Bir de tarih okuyorsun" diyor biri.
> restaurant|Lunch with forty|Kırk kişiyle öğle yemeği|35
.: They pay you, they toast you, and somebody asks what a person ought to see here who has only one day. "The ferry," you hear yourself say. "On a Wednesday."|Ücretini veriyorlar, şerefine kaldırıyorlar, biri de tek günü olan insan burada ne görmeli diye soruyor. "Vapuru" derken buluyorsun kendini. "Çarşamba günü."|para+250
> meet:Cemil:cafe|Tell Cemil Usta|Cemil Usta'ya anlat
Cemil: Forty went and forty came back? Then you are better than the old one. He lost two in 1988. One of them has a restaurant here now.|Kırk gitti kırk mı döndü? O zaman eskisinden iyisin. O 1988'de iki kişi kaybetti. Birinin şimdi burada lokantası var.
""", """
## A night for dancing|Dans gecesi
*Mert: Saturday. Black Sea evening of the students. You are on the list. Under "dancers".|Cumartesi. Öğrencilerin Karadeniz gecesi. Listedesin. "Oynayanlar" kısmında.
> meet:Mert:school|Mert explains the horon|Mert horonu anlatıyor
Mert: Small steps, quick, shoulders like fish. If you think, you fall. So don't think. For you I am worried.|Küçük adım, çabuk, omuz balık gibi. Düşünürsen düşersin. O yüzden düşünme. Senin için endişeliyim.
? I can't dance|Ben oynayamam|akil+1
= Mert: Nobody can. We hold hands so that nobody notices.|Kimse oynayamaz zaten. Belli olmasın diye el ele tutuşuyoruz.
? Shoulders like fish. Got it|Omuz balık gibi. Tamamdır|mert+1
= Mert: A living fish! Yours has been in the shop since Monday.|Canlı balık! Seninki pazartesiden beri tezgâhta.
> dance|Practise somewhere indoors|Kapalı bir yerde çalış|25
.: The floor creaks, a neighbour knocks with a broom. In time, though.|Döşeme gıcırdıyor, komşu süpürgeyle vuruyor. Ama ritme uygun.
> shop|A shirt that has seen no soup|Çorba görmemiş bir gömlek bul
.: The seller measures you with one look. "Wedding, court or dance?" - "Dance." - "Then one size larger."|Satıcı seni bir bakışta ölçüyor. "Düğün mü, mahkeme mi, oyun mu?" - "Oyun." - "O zaman bir beden büyük."
> meet:Elif:cafe|Fetch Elif, who says she is not coming|Gelmem diyen Elif'i al
Elif: I take pictures of people who dance. That is my way of dancing.|Ben oynayanların fotoğrafını çekerim. Benim oynayışım bu.
? One song, then you may hide again|Bir şarkı, sonra yine saklan|elif+1
= Elif: One. And if there is a photo of it, I own the negative.|Bir. Fotoğrafı çekilirse negatifi benim.
? Then photograph my shame|O zaman rezilliğimi çek|mert+1
= Elif: Gladly. In a series.|Seve seve. Seri hâlinde.
> dance|The evening itself|Asıl gece|50
.: Forty people, one line, one very small kemençe that is louder than all of them. At the third turn you stop thinking. There it is.|Kırk kişi, tek sıra, hepsinden gürültülü minicik bir kemençe. Üçüncü dönüşte düşünmeyi bırakıyorsun. İşte bu.
[elif>3]Elif: Don't look at your feet. Look at me and walk backwards through your whole life.|Ayaklarına bakma. Bana bak ve bütün hayatının içinden geri geri yürü.
Deniz: I calculated the load on this floor. I decided not to tell anybody until the end of the song.|Bu döşemenin yükünü hesapladım. Şarkı bitene kadar kimseye söylememeye karar verdim.
> with:Mert|Home through the sleeping streets with Mert|Mert'le uyuyan sokaklardan eve|350
~Mert: My ears are still dancing. The rest of me died at midnight.|Kulaklarım hâlâ oynuyor. Geri kalanım gece yarısı öldü.
~Mert: Did you see? Even Elif. Two songs! I counted.|Gördün mü? Elif bile. İki şarkı! Saydım.
? She said one|Bir demişti|elif+1
= Mert: That is what I mean. Something is happening there, cousin.|Ben de onu diyorum. Orada bir şeyler oluyor kuzen.
? You count everybody's songs?|Herkesin şarkısını mı sayıyorsun?|mert+1
= Mert: Somebody has to. At a dance nobody looks after the arithmetic.|Biri saymalı. Oyunda hesabı tutan olmuyor.
~Mert: At home you can hear the sea at this hour. Here you hear fridges. One gets used to it.|Bizim orada bu saatte denizi duyarsın. Burada buzdolabını. İnsan alışıyor.
~Mert: Slower. I have to tell you something, and it isn't one of my jokes.|Yavaş. Sana bir şey diyeceğim, şakalarımdan biri değil.
Mert: Tonight I played your song. The half one, from the drawer. Nobody noticed that it stops. They clapped into the silence.|Bu gece senin şarkıyı çaldım. Çekmecedeki yarım olanı. Durduğunu kimse anlamadı. Sessizliği alkışladılar.
Mert: An old woman by the door did notice. She said: "It goes up there, my boy, not down." Then her taxi came.|Kapıdaki yaşlı bir kadın anladı. "Orada yukarı çıkar evladım, aşağı değil" dedi. Sonra taksisi geldi.
? What did she look like?|Nasıl biriydi?|sir+1
= Mert: Like somebody's teacher. Small. A red scarf. Why are you holding my arm?|Birinin öğretmeni gibi. Ufak tefek. Kırmızı atkılı. Kolumu niye tutuyorsun?
? Lots of people know old songs|Eski şarkıları bilen çok|akil+1
= Mert: This one is not a song, brother. It is half a song in your drawer.|Bu şarkı değil ki kardeşim. Senin çekmecendeki yarım şarkı.
""", """
## The letters|Mektuplar
.: You have carried the twelfth picture in your pocket for nine days. It has got heavier.|On ikinci kareyi dokuz gündür cebinde taşıyorsun. Gittikçe ağırlaştı.
> cafe|Work your shift first|Önce vardiyanı bitir|60
Cemil: You put four sugars into the judge's tea. He has been diabetic since before you were born.|Hâkim Bey'in çayına dört şeker attın. Adam sen doğmadan önce şeker hastasıydı.
Cemil: Something is sitting on your tongue. Close the door.|Dilinin ucunda bir şey oturuyor. Kapıyı kapat.|para+120
> meet:Cemil:cafe|When the last guest has gone|Son müşteri gidince
.: You lay down the picture. The boy, the tray, the bundle behind his back.|Kareyi masaya koyuyorsun. Oğlan, tepsi, arkasındaki deste.
Cemil: I was fifteen. My brother was my whole sky.|On beş yaşındaydım. Ağabeyim benim bütün göğümdü.
Cemil: Your grandfather's father fell ill, he had to go back to the village in one night. He wrote to Suna care of this tea house, so that her landlord should not see. Kadir said: do not give them to her yet. Yet!|Dedenin babası hastalandı, bir gecede köye dönmek zorunda kaldı. Ev sahibi görmesin diye Suna'ya mektupları bu kahveye yazdı. Kadir dedi ki: Şimdilik verme. Şimdilik!
Cemil: Yet became a month. Then she stopped asking. Then she went abroad, and then my brother died with it, and then I was an old man with a drawer.|Şimdilik bir ay oldu. Sonra kız sormayı bıraktı. Sonra yurt dışına gitti, sonra ağabeyim bununla öldü, sonra ben çekmecesi olan bir ihtiyar oldum.
.: Fourteen envelopes. All addressed in grandfather's hand, all still shut.|On dört zarf. Hepsi dedenin el yazısı, hepsi hâlâ kapalı.
? You were a child|Çocuktun|af+2
= Cemil: At fifteen. Not at twenty. Not at sixty. But thank you for the child.|On beşimde, evet. Yirmimde değil. Altmışımda değil. Ama o çocuk adına sağ ol.
? Fifty years, Cemil Usta!|Elli yıl, Cemil Usta!|af-1
= Cemil: Yes. Say it again tomorrow. It is good that somebody says it aloud.|Evet. Yarın yine söyle. Birinin bunu yüksek sesle söylemesi iyi.
? Say nothing, take the letters|Hiçbir şey söyleme, mektupları al|sir+1
= .: He holds on to the bundle for a moment longer than he means to.|Desteyi niyet ettiğinden bir an daha uzun tutuyor elinde.
> spot:41.0131,28.9810|Somewhere quiet: Gülhane park|Sessiz bir yer: Gülhane Parkı
.: Fourteen letters that are not yours, on a bench under planes that saw the sultans' gardeners.|Senin olmayan on dört mektup, padişahın bahçıvanlarını görmüş çınarların altında bir bankta.
? Open none of them|Hiçbirini açma|dede+2
= .: Shut they stay. They have waited for one person only, and it isn't you.|Kapalı kalıyorlar. Tek bir kişiyi beklediler, o da sen değilsin.
? Read the postmark dates|Damga tarihlerine bak|sir+2
= .: One a week, then one a month. The last: the spring of 1970. On its back, tiny: "If you are singing, I do not mind."|Haftada bir, sonra ayda bir. Sonuncusu 1970 baharı. Arkasında minicik: "Şarkı söylüyorsan, canın sağ olsun."
> home|Tell somebody|Birine anlat|20
Deniz: So everybody loved everybody and nobody said a word. That is not a tragedy, that is bad planning.|Yani herkes herkesi sevmiş ve kimse tek laf etmemiş. Bu trajedi değil, kötü planlama.
Deniz: You can still deliver them, you know. The post is only late.|Hâlâ teslim edebilirsin, biliyorsun değil mi. Posta yalnızca gecikmiş.
""", """
## Hard words|Ağır sözler
*Elif: The exhibition has a room for us! And a title. I need your grandfather's picture, very large.|Sergide bize bir oda verdiler! Bir de başlık buldum. Dedenin resmi lazım, kocaman.
> meet:Elif:school|Hear what she plans|Ne planladığını dinle
Elif: On the poster. Two metres. "The letter that never came." I have already told the club.|Afişte. İki metre. "Gelmeyen mektup." Kulübe söyledim bile.
? You told them? Without me?|Bana sormadan mı söyledin?|elif-1
= Elif: I thought you would be glad. It is a good story!|Sevinirsin sandım. İyi hikâye ama!
? It is not ours to hang up|Asmak bize düşmez|akil+1
= Elif: Then whose? Everybody in it has been silent for fifty years. Is that better?|Kime düşer o zaman? İçindeki herkes elli yıldır susuyor. Bu daha mı iyi?
Elif: You know what? Do it alone.|Biliyor musun? Tek başına yap.
> walk|Walk it off|Yürü de geçsin|400
~.: "I should have said..." No. That's worse.|"Şöyle demeliydim..." Yok. O daha kötü.
~.: A couple is quarrelling over a map. They are holding the same end of it.|Bir çift harita yüzünden kavga ediyor. İkisi de aynı ucundan tutuyor.
~.: You have taken out the telephone. You put it away again.|Telefonu çıkardın. Yeniden cebine koydun.
? Write to her: are you all right?|Ona yaz: iyi misin?|elif+1
= *Elif: No. But thank you for asking first.|Hayır. Ama ilk soran sen olduğun için sağ ol.
? Not yet|Daha değil|sir+1
= .: It weighs more in the pocket than in the hand.|Cepte, elde olduğundan daha ağır.
.: Everything you should have said comes to you now, in good order, at the wrong corner.|Söylemen gereken her şey şimdi, düzgün sırayla, yanlış köşede aklına geliyor.
> spot:41.0473,29.0270|Ortaköy, the mosque by the water|Ortaköy, su kıyısındaki cami
.: The little mosque stands with its feet almost in the waves, and the bridge goes over it like a sentence that doesn't care.|Küçük cami ayakları neredeyse dalgada duruyor, köprü de üstünden hiç umursamayan bir cümle gibi geçiyor.
*Dede: Your voice was odd yesterday. When I was young I went away without explaining. It is quick. I do not recommend it.|Dün sesin bir tuhaftı. Gençken açıklamadan gittim ben. Çabuk iş. Tavsiye etmem.
? Ask him: do you mean Suna?|Sor: Suna'dan mı söz ediyorsun?|dede+1
= *Dede: So you have found her name. Good. Then I have not brought up a fool. Now make peace with whoever it is.|Demek adını buldun. İyi. Ahmak büyütmemişim. Şimdi kiminle küstüysen git barış.
? Write: it's nothing|Yaz: bir şey yok|sir+1
= *Dede: That is just what I wrote too.|Ben de aynen öyle yazmıştım.
> restaurant|Eat something before you talk|Konuşmadan önce bir şey ye|25
.: The waiter puts down a second plate, then sees your face and takes it away without a word. You leave a good tip.|Garson ikinci bir tabak koyuyor, yüzünü görünce ses etmeden kaldırıyor. İyi bir bahşiş bırakıyorsun.
> meet:Elif:cafe|Find Elif|Elif'i bul
? I'm sorry. I got frightened|Özür dilerim. Korktum|elif+2
= Elif: I was greedy. A picture that good makes one deaf. I'm sorry too.|Ben de açgözlülük ettim. O kadar iyi bir resim insanı sağır ediyor. Ben de özür dilerim.
? We ask them first, then hang it|Önce onlara sorarız, sonra asarız|elif+1
= Elif: And if they say no, we hang an empty frame. I can live with that. It may even be better.|Hayır derlerse boş çerçeve asarız. Buna razıyım. Belki daha iyi bile olur.
Elif: So. How do we find a woman who left in 1970 with half a name?|Peki. 1970'te gitmiş, adının yarısı belli bir kadını nasıl buluruz?
> photo|A picture of the two of you being friends again|Barışmanızın bir fotoğrafı
Elif: Out of focus. Exactly as it was.|Net değil. Tam da olduğu gibi.
""", """
## The sewing machine|Dikiş makinesi
> meet:Nermin:home|Nermin is oiling something|Nermin bir şey yağlıyor
Nermin: It still runs. Seventy years, and it runs. My hip is younger and does not.|Hâlâ çalışıyor. Yetmiş yıllık ve çalışıyor. Benim kalçam daha genç, o çalışmıyor.
Nermin: By day she sewed for a master at the Grand Bazaar, by night she sang. Under the lid there is a label. My eyes!|Gündüz Kapalıçarşı'da bir ustaya dikerdi, gece söylerdi. Kapağın altında bir etiket var. Ah gözlerim!
.: "Agop, coats and theatre dress. Inner Bazaar 41."|"Agop, manto ve sahne kıyafeti. İç Bedesten 41."
? Help her thread the needle|İğneye iplik geçirmesine yardım et|nermin+1
= Nermin: One try! Suna needed three. Don't tell her I said so.|Tek seferde! Suna üç kerede geçirirdi. Dediğimi ona söyleme.
? Photograph the label|Etiketin fotoğrafını çek|akil+1
= Nermin: In my day one learnt by heart. Go on, take it, take it.|Bizim zamanımızda ezberlerdik. Çek hadi, çek.
> spot:41.0107,28.9681|The Grand Bazaar|Kapalıçarşı
.: Four thousand shops and one roof. You ask at number 38 for 41. "Turn right," they say, all of them, in different directions.|Dört bin dükkân, tek çatı. 38 numarada 41'i soruyorsun. "Sağa dön" diyorlar. Hepsi, başka başka yönlere.
> meet:Arda:shop|The tailor's grandson|Terzinin torunu
Arda: Agop was my grandfather. I sell covers for telephones. He would forgive me the covers, but not the stitching on them.|Agop dedemdi. Ben telefon kılıfı satıyorum. Kılıfı affederdi de üstündeki dikişi affetmezdi.
Arda: But he threw nothing away. Here, the book of measures. S, S... Suna Elmas! Waist sixty-one, "sings while sewing, do not disturb".|Ama hiçbir şeyi atmazdı. İşte ölçü defteri. S, S... Suna Elmas! Bel altmış bir, "dikerken söyler, rahatsız etmeyin".
.: Elmas. The letter has become a name.|Elmas. Harf bir isme dönüştü.
? Buy a cover you don't need|Lazım olmayan bir kılıf al|para-30
= Arda: You are a good person. Here, one page more: in 1970 he sent her trunk after her.|Sen iyi bir insansın. Al, bir sayfa daha: 1970'te sandığını arkasından göndermiş.
? Is there an address?|Bir adres var mı?|sir+1
= Arda: Of the trunk! One moment. In 1970 he sent it after her.|Sandığın adresi! Bir dakika. 1970'te arkasından göndermiş.
Arda: "Mademoiselle Elmas, care of the Sewing Room, Montmartre, Paris."|"Matmazel Elmas, Dikiş Odası eliyle, Montmartre, Paris."
> spot:41.0149,28.9775|Sirkeci, where the trains for Europe left|Sirkeci, Avrupa trenlerinin kalktığı yer
.: Coloured glass, a clock, benches polished by a hundred years of waiting. She sat on one of these with a small trunk receipt and a big voice.|Renkli camlar, bir saat, yüz yıllık bekleyişle parlamış banklar. Elinde küçük bir sandık makbuzu, içinde kocaman bir sesle bunlardan birinde oturdu.
Elif: Paris. I have four hundred lira and a student card. You?|Paris. Dört yüz liram ve öğrenci kartım var. Sen?
? Nineteen more days in the month|Ayın bitmesine on dokuz gün|elif+1
= Elif: It is always nineteen days. We shall need work.|Hep on dokuz gün oluyor zaten. Bize iş lazım.
? There are grants, I'll ask|Burs vardır, sorarım|akil+1
= Elif: Look at you. In autumn you couldn't find a bus.|Şuna bak. Sonbaharda otobüs bulamıyordun.
> with:Elif|Walk Elif home and make a plan|Elif'i evine bırak, yolda plan yapın|400
~Elif: List. One: tickets. Two: somewhere to sleep. Three: what one says to a woman of seventy-five whose letters one has read.|Liste. Bir: bilet. İki: yatacak yer. Üç: mektuplarını okuduğun yetmiş beş yaşında bir kadına ne denir.
? We didn't read them|Biz okumadık ki|akil+1
= Elif: You read the first line. I saw your lips move.|İlk satırı okudun. Dudakların oynuyordu.
? One says: sorry we are late|Geciktik, kusura bakmayın, denir|sir+1
= Elif: That is good. That is really good. Four: write that on your hand.|Bu iyi. Gerçekten iyi. Dört: bunu eline yaz.
~Elif: What if she is happy? What if we turn up and break it?|Ya mutluysa? Ya gidip bozarsak?
~Elif: My mother left without a letter. I'd have liked one. Even fifty years late.|Annem mektup bırakmadan gitti. Ben bir tane isterdim. Elli yıl geç bile olsa.
? Say nothing, walk beside her|Bir şey deme, yanında yürü|elif+2
= Elif: ... Thanks. Most people start to repair me at that point.|... Sağ ol. Çoğu insan tam burada beni tamire başlar.
? I didn't know that|Bilmiyordum|elif+1
= Elif: I hadn't told anybody. Now you're holding two secrets. Mind you don't mix them up.|Kimseye söylemedim ki. Artık elinde iki sır var. Karıştırma sakın.
.: You draw the route on the fogged window: Istanbul, Paris. It looks quite short, on glass.|Buğulu cama yolu çiziyorsun: İstanbul, Paris. Camda epey kısa görünüyor.
""", """
## Two palaces|İki saray
*Deniz: I measure door handles for a professor. Dolmabahçe today. He needs a second person who can hold a tape. It pays.|Bir hocaya kapı kolu ölçüyorum. Bugün Dolmabahçe. Şerit tutacak ikinci biri lazım. Para veriyorlar.
> spot:41.0394,28.9990:Deniz|Deniz at Dolmabahçe|Deniz Dolmabahçe'de
Deniz: Two hundred and eighty-five rooms and not one place to put your coat. That is what happens when nobody asks the architect's roommate.|İki yüz seksen beş oda, paltonu koyacak bir yer yok. Mimarın ev arkadaşına sorulmazsa böyle olur.
.: The gate alone is richer than your whole street. Behind it the sea shines as though it were part of the furniture.|Yalnızca kapısı senin sokağının tamamından zengin. Arkasında deniz, sanki mobilyanın bir parçasıymış gibi parlıyor.
? What would you build here?|Sen buraya ne yapardın?|deniz+2
= Deniz: Benches. Nobody ever carved a sultan a bench where one can simply sit and eat a sandwich.|Bank. Hiç kimse padişaha oturup sandviç yenecek bir bank oymamış.
? Hold the tape|Şeridi tut|para+90
= Deniz: Eleven point four. Eleven point four. Eleven point three! Somebody was tired that day. I like him.|On bir nokta dört. On bir nokta dört. On bir nokta üç! Biri o gün yorgunmuş. Sevdim onu.
> photo|The gate, for the professor|Hoca için kapının fotoğrafı
Deniz: The guard asks if we are "the ones with the handles". We have a reputation now.|Bekçi "kol ölçenler siz misiniz" diye soruyor. Artık namımız var.
> with:Deniz|With Deniz, looking at every house|Deniz'le, her eve baka baka|400
~Deniz: Rule: nobody may walk past a house without saying what's wrong with it. You begin.|Kural: kusurunu söylemeden evin önünden geçmek yok. Sen başla.
? That balcony is afraid|Şu balkon korkuyor|deniz+1
= Deniz: YES. It is holding on to the wall! You've got the eye.|EVET. Duvara tutunuyor! Sende göz var.
? They all look all right to me|Bana hepsi iyi görünüyor|akil+1
= Deniz: That's how it starts. First everything's all right, then you live in a hospital corridor.|Böyle başlar. Önce her şey iyidir, sonra bir hastane koridorunda yaşarsın.
~Deniz: See the bricked-up window? Somebody once wanted less light. Imagine that conversation.|Örülmüş pencereyi görüyor musun? Biri bir gün daha az ışık istemiş. O konuşmayı düşünsene.
~Deniz: The old builders walked round a place for a year before they drew a line. We get a week and a computer.|Eski ustalar çizgi çekmeden önce bir yerin çevresinde bir yıl dolaşırmış. Bize bir hafta, bir de bilgisayar veriyorlar.
~Deniz: I am talking a lot today. That's because there's something I'm not saying.|Bugün çok konuşuyorum. Söylemediğim bir şey olduğu için.
.: Then for a while neither of you says anything, and your steps fall in with each other.|Sonra bir süre ikiniz de susuyorsunuz ve adımlarınız birbirine uyuyor.
> spot:41.0430,29.0405|The palace at Beylerbeyi|Beylerbeyi Sarayı
.: Smaller, gentler, a palace for summer guests. The bridge roars above it; the magnolias do not listen.|Daha küçük, daha yumuşak; yaz konukları için bir saray. Üstünde köprü uğulduyor, manolyalar dinlemiyor.
Deniz: May I tell you something? I may not finish this year. My project is bad. I draw houses nobody could be sad in, and he says they look like dentists'.|Bir şey söyleyebilir miyim? Bu yıl bitiremeyebilirim. Projem kötü. İçinde kimsenin üzülemeyeceği evler çiziyorum, hoca dişçiye benziyor diyor.
? Then draw one where one may be sad|O zaman üzülebilen bir ev çiz|deniz+2
= Deniz: ... A window the size of a tray. With a finger of sea. Give me the pencil. Give me the PENCIL.|... Tepsi kadar bir pencere. Parmak kadar deniz. Kalemi ver. KALEMİ ver.
? Dentists earn well|Dişçiler iyi kazanır|akil+1
= Deniz: I walked into that. All right, all right. Tomorrow I start again.|Kendim kaşındım. Tamam, tamam. Yarın baştan başlıyorum.
> cafe|Draw on napkins|Peçetelere çiz|35
.: Nine napkins. On the ninth is a house with a leaning front, a bench, and a hook for every coat.|Dokuz peçete. Dokuzuncuda önü öne eğilen, bankı olan, her paltoya bir askısı bulunan bir ev var.
""", """
## The price of a ticket|Bir biletin fiyatı
*Aylin: There is a small research grant. "For travel in search of the unrecorded." Nobody ever applies, because nobody believes it exists.|Küçük bir araştırma bursu var. "Kayda geçmemiş olanın izinde seyahat için." Var olduğuna inanmadıkları için kimse başvurmuyor.
> meet:Aylin:school|See Aylin Soylu|Aylin Soylu'yla görüş
Aylin: Convince me in three sentences. I have a meeting, and I should like to miss it for a good reason.|Üç cümlede ikna et beni. Toplantım var ve iyi bir sebeple kaçırmak istiyorum.
? She sang, she left, her post is still here|Şarkı söylerdi, gitti, mektupları hâlâ burada|sir+1
= Aylin: That was one sentence. I'll take it as three.|Bu tek cümleydi. Üç sayıyorum.
? I promised my grandfather|Dedeme söz verdim|dede+1
= Aylin: That is not research. It is better. Don't write it on the form.|Bu araştırma değil. Daha iyi bir şey. Ama forma yazma.
> office|Hand the form in|Formu teslim et|25
.: Stamp, signature, stamp. "Purpose of journey?" You write: "To deliver letters." The clerk looks up. "At last a proper reason," he says.|Damga, imza, damga. "Seyahatin amacı?" "Mektup teslimi" yazıyorsun. Memur başını kaldırıyor. "Nihayet doğru düzgün bir sebep" diyor.
> cafe|Double shift|Çift vardiya|80
Cemil: You are saving. For her? For Suna?|Para biriktiriyorsun. Onun için mi? Suna için mi?
[af>0]Cemil: Then take this too. It is from the drawer the letters were in. I put a coin in each time I was ashamed. It is quite a lot.|O zaman bunu da al. Mektupların durduğu çekmeceden. Her utandığımda bir para attım. Epey birikmiş.|para+600
[af<1]Cemil: I have no right to say anything. The pay is on the counter. I counted it twice. In your favour.|Bir şey demeye hakkım yok. Yevmiyen tezgâhta. İki kere saydım. Senin lehine.|para+300
> meet:Mert:market|Unload cheese with Mert|Mert'le peynir indir
Mert: Forty wheels. My aunt says whoever carries ten may marry into the family. Don't carry ten.|Kırk teker. Halam on tane taşıyan aileye girebilir diyor. On tane taşıma.
? Carry nine|Dokuz tane taşı|para+160
= Mert: Wise. Very wise. She is watching from the van.|Akıllıca. Çok akıllıca. Kamyonetten bakıyor.
? Carry eleven|On bir tane taşı|mert+2
= Mert: Now you're my cousin. It cannot be undone. Here is a scarf.|Artık kuzenimsin. Geri dönüşü yok. Al bu atkıyı.
> spot:41.0370,28.9850|Taksim, the travel agencies|Taksim, bilet bürosu
.: The red tram rings its way through the crowd as if it had an appointment in 1920.|Kırmızı tramvay, 1920'de randevusu varmış gibi kalabalığı çınlayarak yarıyor.
Elif: Two seats, at an hour when no human being flies. That's why we can pay for them.|İki koltuk. Hiçbir insanın uçmadığı bir saatte. Zaten o yüzden paramız yetiyor.
.: The grant has come. It covers the journey and exactly one coffee.|Burs çıkmış. Yolu ve tam olarak bir kahveyi karşılıyor.
> home|Pack the suitcase again|Bavulu yeniden topla|25
Nermin: Take her this. The bobbin of the machine. If she laughs, it is she.|Ona bunu götür. Makinenin masurası. Gülerse, odur.
*Anne: PARIS? Is it cold there? Have you got a vest? Your father is looking for it on the map.|PARİS Mİ? Orası soğuk mu? Fanilan var mı? Baban haritada arıyor.
""", """
## Paris, with one address|Paris, tek adresle
> spot:48.8566,2.2968|The Eiffel Tower|Eyfel Kulesi
.: You had made up your mind not to be impressed. It lasts for about four seconds.|Etkilenmemeye karar vermiştin. Kararın aşağı yukarı dört saniye sürüyor.
Elif: It's lace. They all say iron. It is lace made of iron.|Dantel bu. Herkes demir der. Demirden dantel.
? Imagine her here in 1970|Onu 1970'te burada düşün|sir+1
= Elif: One trunk, no French. She must have stood here and thought: well, now I have to be somebody.|Bir sandık, sıfır Fransızca. Burada durup düşünmüştür: Eh, artık biri olmam gerek.
? Nine more bolts and it would be perfect|Dokuz cıvata daha olsa kusursuz olurdu|deniz+1
= Elif: I'll tell Deniz you said that. It will be the happiest day of the year.|Bunu Deniz'e söyleyeceğim. Yılın en mutlu günü olacak.
> photo|The tower, for everybody at home|Evdekiler için kule
*Mert: Smaller than I thought. But nice. Bring bread.|Sandığımdan küçükmüş. Ama güzel. Ekmek getir.
> hotel|The cheapest room in the city|Şehrin en ucuz odası|20
.: The room is so narrow that you have to go out to change your mind. But if you lean out far enough...|Oda o kadar dar ki fikir değiştirmek için dışarı çıkman gerekiyor. Ama yeterince sarkarsan...
Elif: ...a finger's width of river. I don't believe it. She'd have taken this one too.|...parmak kadar nehir. İnanmıyorum. O da burayı tutardı.
> with:Elif|Through the city with Elif, on foot|Elif'le şehrin içinden, yürüyerek|400
~Elif: No underground today. She had no money for it either, and I want to see what she saw.|Bugün metro yok. Onun da parası yoktu, ne gördüyse onu görmek istiyorum.
~Elif: Every shop window she passed, she'd have looked at the seams first.|Önünden geçtiği her vitrinde önce dikişlere bakmıştır.
? Ask me in French where we are|Bana Fransızca nerede olduğumuzu sor|mert+1
= Elif: Où sommes-nous? - You see, now we are lost in two languages.|Où sommes-nous? - Bak, şimdi iki dilde kaybolduk.
? Were you ever this far from home?|Hiç bu kadar uzağa gittin mi?|elif+1
= Elif: Once, on a school trip, forty kilometres. I cried on the coach. Tell nobody.|Bir kere, okul gezisiyle, kırk kilometre. Otobüste ağladım. Kimseye söyleme.
~Elif: Stop. Smell that. Bread, rain, metal. If I could photograph one smell it would be this.|Dur. Kokla. Ekmek, yağmur, demir. Bir kokunun fotoğrafını çekebilsem bu olurdu.
~Elif: If we don't find anything, I shall still have had this street. I want that noted.|Hiçbir şey bulamasak da bu sokak bana kaldı. Tutanağa geçsin.
.: A man plays the accordion for two stops and collects for one. Everybody looks out of the window with great interest.|Bir adam iki durak akordeon çalıp bir durak para topluyor. Herkes büyük bir ilgiyle camdan dışarı bakıyor.
> spot:48.8867,2.3431|The hill of the painters|Ressamların tepesi
.: White domes, steps, and below them the whole city like a grey sea. She went from one hill to another. People choose what they know.|Beyaz kubbeler, merdivenler, altta gri bir deniz gibi bütün şehir. Bir tepeden bir tepeye gitmiş. İnsan bildiğini seçiyor.
> meet:Odette:shop|There is still a sewing room|Dikiş odası hâlâ duruyor
Odette: Elmas? Mademoiselle Wednesday! My mother talked of nobody else. She sang while she sewed and all the hems came out in waltz time.|Elmas mı? Matmazel Çarşamba! Annem başkasından söz etmezdi. Dikerken söylermiş, bütün etek uçları vals ritminde çıkarmış.
? Is she alive?|Yaşıyor mu?|sir+1
= Odette: She writes to me every New Year. That is to say, she did, as long as I could still find my glasses to answer.|Her yılbaşı yazar. Yani yazardı, ben cevap yazacak gözlüğü bulabildiğim sürece.
? Show the bobbin|Masurayı göster|nermin+1
= Odette: From a machine like that? She cried for it, you know. Not for a man. For the machine, she said. We were polite and believed her.|O makineden mi? Onun için ağlardı, biliyor musunuz. Erkek için değil, makine için derdi. Kibarlık edip inandık.
Odette: Come tomorrow. I have to go up to the attic, and at my age that is an expedition.|Yarın gelin. Tavan arasına çıkmam lazım, benim yaşımda bu bir keşif seferidir.
""", """
## The blue room|Mavi oda
> cafe|Breakfast, very slowly|Kahvaltı, çok ağır ağır|30
Elif: One coffee and two spoons. The grant was exact.|Bir kahve, iki kaşık. Burs kuruşu kuruşunaymış.
? What if she doesn't want the letters?|Ya mektupları istemezse?|sir+1
= Elif: Then we carried them, that's all. A postman does not ask whether you like your post.|O zaman taşımış oluruz, hepsi bu. Postacı mektubunu sevip sevmediğini sormaz.
? What do YOU want, after all this?|Sen ne istiyorsun, bütün bunlardan sonra?|elif+2
= Elif: Nobody ever asks the photographer. To be in one picture that I didn't take, I think.|Fotoğrafçıya kimse sormaz. Galiba kendi çekmediğim bir fotoğrafta olmak.
> meet:Odette:shop|Back to the sewing room|Dikiş odasına dön
Odette: Here. A box of hers. Programmes, buttons, one glove. And this: "The Blue Room. Tonight: Suna, songs of the Bosphorus."|İşte. Onun bir kutusu. Programlar, düğmeler, tek eldiven. Bir de bu: "Mavi Oda. Bu akşam: Suna, Boğaz şarkıları."
.: On the photograph on the programme she is not laughing. She is singing, eyes shut, and has one hand on an invisible railing.|Programdaki fotoğrafta gülmüyor. Gözleri kapalı şarkı söylüyor, bir eli görünmez bir korkulukta.
> spot:48.8570,2.3413|The cellar by the old bridge|Eski köprünün yanındaki bodrum
.: The Blue Room is a shop for bathroom tiles now. But they have kept the stage. The bathtub stands on it.|Mavi Oda artık fayans dükkânı. Ama sahneyi bırakmışlar. Üstünde küvet duruyor.
.: An old porter comes out to smoke and doesn't. "The Turkish lady? She sang one that has no ending. We always waited. One evening somebody asked her why. She said: the other half is with a friend."|Yaşlı bir kapıcı sigara içmeye çıkıyor ama içmiyor. "Türk hanım mı? Sonu olmayan bir şarkısı vardı. Hep beklerdik. Bir akşam biri sebebini sordu. Öbür yarısı bir arkadaşta, dedi."
? The other half: grandfather|Öbür yarısı: dedem|dede+1
= Elif: Then he has known the end of it for fifty years and never sang it. Your family is impossible.|O zaman adam elli yıldır şarkının sonunu biliyor ve hiç söylememiş. Aileniz çekilmez.
? Write it down exactly|Kelimesi kelimesine yaz|akil+1
= Elif: Underline "a friend". Not "a man". A friend.|"Arkadaş"ın altını çiz. "Bir adam" dememiş. Arkadaş.
> with:Elif|Along the river with Elif, talking|Elif'le nehir boyunca, konuşarak|450
~Elif: So the song has two halves, and each of them thinks the other has thrown theirs away.|Demek şarkının iki yarısı var ve ikisi de öbürünün kendi yarısını attığını sanıyor.
~Elif: Would you have waited? Honestly?|Sen olsan bekler miydin? Dürüstçe?
? A week. Then I'd have written|Bir hafta. Sonra yazardım|akil+1
= Elif: He did write. Eleven times. It was somebody else who didn't post them.|O da yazmış. On bir kere. Göndermeyen başkasıymış.
? As long as it took|Ne kadar sürerse|elif+2
= Elif: ... You say such things while looking at the ducks. It's quite clever.|... Böyle şeyleri ördeklere bakarak söylüyorsun. Epey kurnazca.
~Elif: Ask him. Now. Write: is it true about the song?|Sor ona. Şimdi. Yaz: Şarkı meselesi doğru mu?
~Elif: He's typing. He's stopped. He's typing. He's exactly like you.|Yazıyor. Durdu. Yazıyor. Tıpkı senin gibi.
*Dede: Is it true about the song? Yes. It goes up at the end. I taught it to the goats.|Şarkı doğru mu? Doğru. Sonunda yukarı çıkar. Keçilere öğretmiştim.
[dede>4]*Dede: I was going to tell her the end on the Wednesday. Then the telegram came on the Tuesday.|Sonunu ona çarşamba günü söyleyecektim. Telgraf salı geldi.
> spot:48.8534,2.3488:Odette|Odette has remembered something|Odette bir şey hatırlamış
Odette: The last card, look, a statue with a torch. "They want me to sing for sailors. I said I know about sailors." New York, 1974.|Son kart, bakın, meşaleli bir heykel. "Denizcilere söylememi istiyorlar. Denizciden anlarım dedim." New York, 1974.
Odette: And this is from me. I sold her waltz hems for forty years. It is her share, with interest. For two tickets.|Bu da benden. Onun vals eteklerini kırk yıl sattım. Bu onun payı, faiziyle. İki bilet eder.|para+900
? We can't take that|Bunu alamayız|akil+1
= Odette: It isn't yours to refuse. You are the post.|Reddetmek size düşmez. Siz postasınız.
? Hug her|Ona sarıl|elif+1
= Odette: Mind the pins! I am mostly pins.|İğnelere dikkat! Benim çoğum iğne.
""")
}
