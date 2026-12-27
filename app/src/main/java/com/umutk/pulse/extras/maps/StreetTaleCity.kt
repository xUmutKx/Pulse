package com.umutk.pulse.extras.maps

/**
 * The long story of İstanbul: a student comes to the city with one suitcase and an old photograph. The words are read by [StreetStory]:
 * "##" a chapter, ">" what is to be done (what | English | Turkish | how long), "Name:" somebody speaks, ".:" what one sees and thinks, "*Name:" a message on the telephone,
 * "?" an answer with what comes of it, "=" what is said to that, "[mert>2]" only for those who are close to somebody.
 */
internal object StreetTaleCity {
    val PARTS = listOf("""
## The suitcase|Bavul
> spot:40.9972,29.0190|Haydarpaşa station|Haydarpaşa Garı
.: One suitcase, one rucksack, and the sea right at the foot of the steps. You have only ever seen it on television.|Bir bavul, bir sırt çantası ve merdivenlerin dibinde deniz. Bunu şimdiye kadar yalnızca televizyonda görmüştün.
*Anne: Have you arrived? Have you eaten? Write as soon as you see this.|Vardın mı? Yemek yedin mi? Görür görmez yaz.
.: In the side pocket is the envelope grandfather gave you at the bus door. "Open it by the water," he said.|Yan cepte dedenin otobüsün kapısında verdiği zarf duruyor. "Denizin kenarında aç" demişti.
.: A photograph from 1968. Grandfather, thin as a reed, on these very steps. Beside him a young woman, laughing. On the back in blue ink: "Moda, Wednesday."|1968'den bir fotoğraf. Deden, incecik, tam bu merdivenlerde. Yanında gülen genç bir kadın. Arkasında mavi mürekkeple: "Moda, çarşamba."
.: It is not your grandmother.|Bu kadın babaannen değil.
? Ask grandfather who she is|Dedene kim olduğunu sor|dede+1
= *Dede: You are the one who studies now. Find out.|Okuyan sensin artık. Bul bakalım.
? Keep it to yourself for now|Şimdilik kendine sakla|sir+1
= .: You put it back carefully. Some questions want a better moment.|Dikkatle yerine koyuyorsun. Bazı soruların zamanı var.
> ask:3|Ask people the way to the house|Eve giden yolu sokaktakilere sor
~.: "Straight on, then ask again. Everybody here gives directions, nobody gives distances."|"Dümdüz git, sonra yine sor. Burada herkes yol tarif eder, kimse mesafe söylemez."
? Is it far?|Uzak mı?|akil+1
= .: "Far? Five minutes." He thinks. "Fifteen, with that suitcase."|"Uzak mı? Beş dakika." Düşünüyor. "O bavulla on beş."
? Thank you, neighbour|Sağ ol komşu|nermin+1
= .: "Look at that, already a neighbour! Which house? Ah. Mind the cat."|"Bak sen, komşu olmuş bile! Hangi ev? Ha. Kediye dikkat et."
~.: "Nermin's house? Take your shoes off before you ring."|"Nermin'in evi mi? Zile basmadan ayakkabını çıkar."
~.: "You are holding the address upside down, dear. There. Now you live on the other side of the street."|"Adresi ters tutuyorsun evladım. Hah. Bak, şimdi karşı kaldırımda oturuyorsun."
.: Simit, diesel, seaweed. Everybody walks as if they were late, and nobody is angry about it.|Simit, mazot, yosun. Herkes geç kalmış gibi yürüyor ama kimse buna kızmıyor.
.: Somebody bumps into your suitcase, says "sorry, neighbour" and is gone. Neighbour! You have been here eleven minutes.|Biri bavuluna çarpıp "kusura bakma komşu" diyor ve kayboluyor. Komşu! Geleli on bir dakika oldu.
> meet:Nermin:home|The landlady waits at the door|Ev sahibi kapıda bekliyor
Nermin: You are the student? You are thin. The last one was thin too, he left here a proper person.|Öğrenci sen misin? Zayıfsın. Öncekisi de zayıftı, buradan adam gibi çıktı.
Nermin: Rules. No shoes in the room, no smoke, and the cat upstairs belongs to nobody but eats with everybody.|Kurallar. Odada ayakkabı yok, sigara yok, üst kattaki kedi kimsenin değil ama herkesle yer.
? Thank you, aunt Nermin|Sağ ol Nermin teyze|nermin+1
= Nermin: Aunt already? Good. Aunts bring soup, landladies bring bills.|Hemen teyze oldum demek? İyi. Teyze çorba getirir, ev sahibi fatura.
? And how much is the heating?|Peki kalorifer ne kadar?|akil+1
= Nermin: Ha! This one can count. You will get on in this city.|Ha! Bu hesap biliyor. Sen bu şehirde yaşarsın.
> home|Up to the room|Odana çık|15
.: A bed, a desk, a window the size of a tray. If you lean out far enough there is a finger's width of sea.|Bir yatak, bir masa, tepsi kadar bir pencere. Yeterince sarkarsan parmak kadar deniz görünüyor.
Deniz: Hi! I'm Deniz. Your half is the one without socks on it. I'll move the socks.|Selam! Ben Deniz. Senin tarafın çorapsız olan. Çorapları kaldıracağım.
Deniz: Third year, architecture. So I know why this ceiling will fall on us, and roughly when.|Üçüncü sınıf, mimarlık. Yani bu tavanın üstümüze niye ve aşağı yukarı ne zaman çökeceğini biliyorum.
? Laugh|Gül|deniz+1
= Deniz: Good, you laugh. The one before you wrote a complaint.|Güzel, gülüyorsun. Senden önceki dilekçe yazmıştı.
? Look at the ceiling|Tavana bak|akil+1
= Deniz: Not today. Thursday at the earliest.|Bugün değil. En erken perşembe.
> buy|Something to eat for the first evening|İlk akşam için yiyecek bir şey al
.: You eat at the window. Ferries pass like lit houses. For the first time the city is quiet enough to hear yourself.|Pencerede yiyorsun. Vapurlar ışıklı evler gibi geçiyor. Şehir ilk kez kendini duyacağın kadar sessiz.
*Anne: Did you lock the door? And the window? Good night, my lamb.|Kapıyı kilitledin mi? Pencereyi? İyi geceler kuzum.
""", """
## The wrong bus|Yanlış otobüs
*Deniz: Enrolment closes at five. Beyazıt gate. Do NOT take the first bus you see.|Kayıt beşte kapanıyor. Beyazıt kapısı. Gördüğün ilk otobüse BİNME.
> with:Mert|Somebody else is lost here too: find the way together|Burada kaybolan biri daha var: yolu birlikte bulun|350
~Mert: Excuse me, do you know where Beyazıt is? No? Then you are walking in the right direction: mine.|Affedersin, Beyazıt nerede biliyor musun? Hayır mı? O zaman doğru yöndesin: benimkinde.
~Mert: The driver put me off and said "it's just there". He pointed at the sky.|Şoför beni indirip "şurası işte" dedi. Gökyüzünü gösterdi.
? What are you going to study?|Ne okuyacaksın?|mert+1
= Mert: Marine engineering. My father says the sea needs no diploma. I say I do.|Gemi makineleri. Babam denizin diploması olmaz diyor. Benim olsun diyorum.
? Shall we ask somebody?|Birine soralım mı?|akil+1
= Mert: We have asked eleven people. I now have eleven Beyazıts.|On bir kişiye sorduk. Elimde on bir tane Beyazıt var.
~Mert: Wait. That shop. We have passed that shop. The man waves by now.|Dur. Şu dükkân. O dükkânı geçtik. Adam artık el sallıyor.
~Mert: My aunt says: who gets lost with somebody has found somebody.|Halam der ki: biriyle kaybolan, birini bulmuştur.
.: You have come out at the wrong end of everything. Of course. But you did it with great confidence.|Her şeyin yanlış ucuna çıktınız. Tabii ki. Hem de büyük bir özgüvenle.
Mert: You also want Beyazıt? You too have the face of somebody who wants Beyazıt.|Sen de mi Beyazıt? Sende de Beyazıt'a gitmek isteyen birinin yüzü var.
Mert: Mert, from Rize. Two hours I have been going round. I have seen that stadium three times.|Mert ben, Rize'den. İki saattir dönüyorum. Şu stadı üç kere gördüm.
? Let's get lost together, then|O zaman beraber kaybolalım|mert+1
= Mert: That's the spirit! Hold this, it is my aunt's cheese.|İşte bu! Şunu tut, halamın peyniri.
? I know the way|Ben yolu biliyorum|akil+1
= Mert: You are holding the map upside down. But I like how you say it.|Haritayı ters tutuyorsun. Ama söyleyişini sevdim.
> spot:40.9925,29.0232|The pier at Kadıköy|Kadıköy iskelesi
Mert: By sea! Why did nobody say so? At home we settle everything by sea.|Denizden! Niye kimse söylemedi? Bizde her iş denizden görülür.
.: On the ferry he feeds a gull his simit, then looks sad because it was his simit.|Vapurda simidini martıya veriyor, sonra üzülüyor çünkü kendi simidiydi.
> spot:41.0104,28.9641|Beyazıt square, before five|Beşten önce Beyazıt Meydanı
.: The gate is much larger than on the prospectus. Pigeons, second-hand books, a queue that goes round the plane tree twice.|Kapı broşürdekinden çok daha büyük. Güvercinler, ikinci el kitaplar, çınarın çevresini iki kez dolanan bir kuyruk.
Mert: Four forty. We are Black Sea people, we live on the edge.|Beşe yirmi var. Biz Karadenizliyiz, sınırda yaşarız.
> school|Enrol|Kaydını yaptır|35
.: Form 1 needs form 2. Form 2 is given to those who have form 1.|Birinci form ikinciyi istiyor. İkinci form birincisi olana veriliyor.
? Explain politely|Kibarca anlat|akil+1
= .: The officer looks at you for a long time, sighs, and stamps both. "First day," he tells his tea.|Memur sana uzun uzun bakıyor, iç çekip ikisini de damgalıyor. Çayına dönüp "ilk günü" diyor.
? Offer the cheese|Peyniri ikram et|mert+1
= .: Both forms are stamped. The aunt's cheese opens doors in this country.|İki form da damgalandı. Halanın peyniri bu memlekette kapı açıyor.
Mert: Student! You! Me! We must drink tea about this.|Öğrenciyiz! Sen! Ben! Buna çay içilir.
> meet:Cemil:cafe|Tea with Mert|Mert'le çay
Cemil: Two teas for two freshmen. No, put the money away, the first one is on the house. The second one is not.|İki çaylağa iki çay. Yok, koy paranı cebine, ilki bizden. İkincisi değil.
.: Cemil Usta is seventy or so, with hands like a cabinetmaker. On the wall behind him hang a hundred photographs.|Cemil Usta yetmişlerinde, marangoz elli. Arkasındaki duvarda yüz tane fotoğraf asılı.
.: In the third row: the steps of Haydarpaşa.|Üçüncü sırada: Haydarpaşa'nın merdivenleri.
""", """
## First lecture|İlk ders
*Deniz: Room 12 is on the third floor. Do not ask. Nobody knows.|12 numaralı derslik üçüncü katta. Sorma. Kimse bilmiyor.
> school|The first lecture|İlk ders|50
Aylin: Good morning. I am Aylin Soylu, and this is history of the city. If you want dates, buy a calendar.|Günaydın. Ben Aylin Soylu, bu ders kent tarihi. Tarih ezberlemek isteyen takvim alsın.
Aylin: One assignment for the whole term. Choose somebody who lived here and whom nobody wrote about. Find their city.|Bütün dönem tek ödev var. Burada yaşamış ve hakkında kimsenin yazmadığı birini seçin. Onun şehrini bulun.
.: Your hand is already on the envelope.|Elin çoktan zarfın üstünde.
Aylin: You, in the back. You look as if you had somebody.|Sen, arkadaki. Birini bulmuş gibi bakıyorsun.
? My grandfather|Dedem|dede+1
= Aylin: Family. The hardest archive there is: everybody lies out of love.|Aile. En zor arşiv: herkes sevgiden yalan söyler.
? A woman in a photograph|Fotoğraftaki bir kadın|sir+1
= Aylin: Without a name? Good. Then you will have to walk.|Adı yok mu? Güzel. O zaman yürüyeceksin.
> meet:Elif:school|Somebody is photographing the gate|Biri kapının fotoğrafını çekiyor
Elif: Don't move. You are my scale. Without a person nobody understands how big it is.|Kıpırdama. Ölçeğim sensin. İnsan olmayınca büyüklüğünü kimse anlamıyor.
Elif: Elif. Photography club, which is me and a cupboard. Is that a real print in your hand? From film?|Elif. Fotoğraf kulübü, yani ben ve bir dolap. Elindeki gerçek baskı mı? Filmden mi?
? Show her|Göster|elif+1
= Elif: Look at the light, it is morning. And look here, a sleeve at the edge. There was a third person. Somebody took this.|Işığa bak, sabah. Bir de şuraya bak, kenarda bir kol. Üçüncü biri varmış. Bunu biri çekmiş.
? It's private|Özel|sir+1
= Elif: Fair. But if you ever want it read, I read photographs.|Haklısın. Ama bir gün okutmak istersen, ben fotoğraf okurum.
> photo|Take your own picture of the square|Meydanın kendi fotoğrafını çek
Elif: Crooked. But you waited until the pigeon was in it. That can't be taught.|Yamuk. Ama güvercinin girmesini beklemişsin. O öğretilmez.
> meet:Cemil:cafe|Back to the photographs on the wall|Duvardaki fotoğraflara dön
Cemil: That one? My elder brother's. He had a camera when nobody had a camera.|O mu? Ağabeyimin. Kimsede makine yokken onda vardı.
? Lay your photograph on the table|Fotoğrafını masaya koy|cemil+1
= .: He takes off his glasses, wipes them, puts them on again. He says nothing for one whole glass of tea.|Gözlüğünü çıkarıyor, siliyor, yeniden takıyor. Bir bardak çay boyunca susuyor.
? Ask who the woman is|Kadının kim olduğunu sor|sir+1
= .: "Ask me on a day when I have slept," he says.|"Uykumu aldığım bir gün sor" diyor.
Cemil: Suna. We called her Suna the Wednesday.|Suna. Biz ona çarşamba Suna derdik.
> home|Home, it was a long day|Eve, uzun bir gündü|15
.: Deniz has moved the socks. They are on the lamp now.|Deniz çorapları kaldırmış. Artık lambanın üstündeler.
""", """
## Money|Para
.: Your wallet holds a student card, a photograph of the cat and forty lira. The month holds nineteen more days.|Cüzdanında öğrenci kartı, kedinin fotoğrafı ve kırk lira var. Ayın bitmesine on dokuz gün.
> meet:Cemil:cafe|Ask Cemil Usta for work|Cemil Usta'dan iş iste
Cemil: Can you carry six glasses?|Altı bardak taşıyabilir misin?
? Yes|Evet|cemil+1
= Cemil: Nobody can on the first day. But you said it without blinking.|İlk gün kimse taşıyamaz. Ama gözünü kırpmadan söyledin.
? Four|Dört|akil+1
= Cemil: Honest. Four whole glasses are worth more than six broken ones.|Dürüst. Dört sağlam bardak altı kırıktan iyidir.
> cafe|The first shift|İlk vardiya|75
.: Two sugars, no sugar, "as always". The man at the window has played the same backgammon game since spring.|İki şekerli, şekersiz, "her zamankinden". Penceredeki adam bahardan beri aynı tavlayı oynuyor.
.: You break one glass. The whole tea house says "for luck" at the same moment.|Bir bardak kırıyorsun. Bütün kahve aynı anda "nazara gelsin" diyor.
Cemil: Here, your day's pay. And tea. The glass I took off the pay, the tea I did not.|Al, yevmiyen. Bir de çay. Bardağı düştüm, çayı düşmedim.|para+120
> shop|A tray to a shop down the road|Aşağıdaki dükkâna bir tepsi götür
.: The shopkeeper hands you the empty glasses of a week and the gossip of a month.|Esnaf sana bir haftanın boş bardaklarını ve bir ayın dedikodusunu veriyor.
.: "You work at Cemil's? Then you know Suna? No? Oh. Then I said nothing."|"Cemil'de mi çalışıyorsun? O zaman Suna'yı biliyorsundur? Yok mu? Ben bir şey demedim."
> office|A parcel to an office|Bir ofise paket bırak
.: The lift is broken. Naturally. The lady at the desk gives you a biscuit for each floor.|Asansör bozuk. Doğal olarak. Masadaki hanım kat başına bir bisküvi veriyor.|para+40
> meet:Cemil:cafe|Bring the tray back|Tepsiyi geri getir
? Who is Suna, really?|Suna aslında kim?|sir+1
= Cemil: She sang. Not on a stage. On the ferry. The Wednesday ferry was full because of her.|Şarkı söylerdi. Sahnede değil. Vapurda. Çarşamba vapuru onun yüzünden dolardı.
? You look tired, let me close up|Yorgunsun, ben kapatayım|cemil+2
= Cemil: Nobody has said that to me in this shop for ten years. She sang on the ferry, you know. On Wednesdays.|On yıldır bu dükkânda bana bunu diyen olmadı. Vapurda şarkı söylerdi, biliyor musun. Çarşambaları.
""", """
## The Wednesday ferry|Çarşamba vapuru
*Elif: Wednesday. I have two rolls of film and no plan. You?|Çarşamba. İki makara filmim var, planım yok. Ya sen?
> spot:41.0172,28.9713:Elif|Elif is at Eminönü|Elif Eminönü'nde
Elif: So she sang on the ferry. Which ferry? There are more ferries than people here.|Demek vapurda söylermiş. Hangi vapurda? Burada insandan çok vapur var.
? The back says Moda|Arkasında Moda yazıyor|elif+1
= Elif: Then we go where the photograph wants to go.|O zaman fotoğraf nereye gitmek istiyorsa oraya.
? Any. Let's just ride|Fark etmez, binelim|deniz+0
= Elif: You are learning to live here.|Burada yaşamayı öğreniyorsun.
> with:Elif|Along the quays with Elif, from pier to pier|Elif'le iskele iskele rıhtım boyunca|400
~Elif: We ask at every pier. Somebody must be old enough to remember a girl who sang.|Her iskelede soracağız. Şarkı söyleyen bir kızı hatırlayacak kadar yaşlı biri vardır.
~Elif: Tell me something true about your grandfather. Not something nice. Something true.|Bana dedenle ilgili gerçek bir şey söyle. Güzel olmasın. Gerçek olsun.
? He never sings|Hiç şarkı söylemez|elif+1
= Elif: Somebody who never sings has a reason. Write that down.|Hiç söylemeyenin bir sebebi vardır. Bunu yaz.
? He looks at the timetable when he is sad|Üzülünce vapur tarifesine bakar|dede+1
= Elif: There are no ferries in his village! ... Oh. Oh, that is good.|Köyünde vapur yok ki! ... Ha. Ah, bu çok iyi.
~Elif: That man sells tickets since before I was born. Look at him: he counts change without looking.|Şu adam ben doğmadan beri bilet satıyor. Baksana, bozuğu bakmadan sayıyor.
~Elif: He says: "The singing one? Wednesdays. We held the ferry for her two minutes, every week."|Diyor ki: "Şarkı söyleyen mi? Çarşambaları. Her hafta vapuru onun için iki dakika bekletirdik."
.: The palace, the mosques, the cranes, all in one slow turn, like a page somebody lets you read twice.|Saray, camiler, vinçler, tek bir ağır dönüşte. İki kere okumana izin verilen bir sayfa gibi.
Elif: An old captain told me: in the sixties students rode for free if they sang. So everybody sang. Badly.|Eski bir kaptan anlattı: altmışlarda şarkı söyleyen öğrenciden para almazlarmış. Herkes söylermiş. Kötü kötü.
Elif: And one of them did not sing badly.|Ama biri kötü söylemezmiş.
> spot:40.9790,29.0253|The shore at Moda|Moda sahili
.: Benches, dogs, thermos flasks. From here the old city looks like something cut from paper.|Banklar, köpekler, termoslar. Eski şehir buradan kâğıttan kesilmiş gibi.
> photo|Take the same view as in 1968|1968'deki manzarayı çek
Elif: Hold the old one up next to it. The hill is the same. The pier is the same. Only the people are missing.|Eskisini yanına tut. Tepe aynı. İskele aynı. Eksik olan insanlar.
? We are here|Biz varız|elif+2
= Elif: ... That was a good sentence. I'm going to steal it for the exhibition.|... Bu iyi cümleydi. Sergi için çalıyorum.
? Fifty years, and nobody repaired the railing|Elli yıl geçmiş, korkuluğu tamir etmemişler|akil+1
= Elif: You would be friends with Deniz even if you didn't share a room.|Aynı odada kalmasanız da Deniz'le arkadaş olurdun.
> cafe|Warm up somewhere|Bir yerde ısının|30
.: On the café's wall a poster, yellow with age: "Students' Evening, 1968. Song: Suna E."|Kafenin duvarında sararmış bir afiş: "Talebe Gecesi, 1968. Şarkı: Suna E."
Elif: E! We have a letter. A letter is nearly a name.|E! Bir harfimiz var. Harf dediğin yarım isimdir.
""", """
## Soup|Çorba
.: You wake with a throat like sandpaper. Deniz looks at you the way one looks at a cracked beam.|Boğazın zımpara gibi uyanıyorsun. Deniz sana çatlak kirişe bakar gibi bakıyor.
Deniz: You are ill. In this house that is a public event.|Hastasın. Bu apartmanda bu kamuya açık bir olaydır.
> pharmacy|Something for the throat|Boğaz için bir şey al|12
.: The pharmacist says: rest, water, and stop riding on the open deck in October. How does she know?|Eczacı: istirahat, su ve ekimde vapurun açığında oturmak yok. Nereden biliyor?
> home|Back to bed|Yatağa dön|25
Nermin: Soup. Don't talk. Eat. Then talk.|Çorba. Konuşma. Ye. Sonra konuş.
Nermin: And who is this on your desk? Give it here, my glasses are upstairs. Ah.|Masandaki kim? Ver bakayım, gözlüğüm yukarıda. Aa.
? Do you know her?|Onu tanıyor musun?|sir+1
= Nermin: Know her! I have her sewing machine.|Tanımak mı! Dikiş makinesi bende.
? The soup is wonderful|Çorba harika|nermin+2
= Nermin: It is Suna's recipe. The girl in your picture. She had your room.|Suna'nın tarifi. Resimdeki kız. Senin odanda otururdu.
.: Your room. Her window. The same finger's width of sea.|Senin odan. Onun penceresi. Aynı parmak kadar deniz.
> home|Search the room|Odayı ara|40
.: Behind the drawer that never closes: a tram ticket, a hairpin, and a page of notes for a song. It stops in the middle of a line.|Bir türlü kapanmayan çekmecenin arkasında: bir tramvay bileti, bir toka ve bir şarkının notaları. Bir satırın ortasında bitiyor.
*Mert: I hear you are dying. I am bringing hazelnuts.|Ölüyormuşsun. Fındık getiriyorum.
> meet:Mert:home|Mert is at the door with hazelnuts|Mert kapıda, elinde fındık
Mert: Two kilos. My mother says one kilo is for a cold. I said it is serious.|İki kilo. Annem nezleye bir kilo dedi. Ben ciddi dedim.
? Show him the notes|Notaları göster|mert+1
= Mert: I can play this. On the kemençe everything sounds like the end of the world, but I can play it.|Çalarım bunu. Kemençede her şey kıyamet gibi duyulur ama çalarım.
? Eat hazelnuts in silence|Sessizce fındık ye|mert+2
= Mert: This is what friendship is. Nobody talks, everybody chews.|Arkadaşlık budur. Kimse konuşmaz, herkes çiğner.
""")
}
