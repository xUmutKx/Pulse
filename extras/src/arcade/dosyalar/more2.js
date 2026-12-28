/* The deeper layer of cases 6-10. */
(function(X){
'use strict';
X("wedding",{amb:"crowd",h:{bride:"The bride|Gelin",photographer:"Photographer|Fotoğrafçı"},
puz:[{k:"diff",t:"Seat three, before and after|Üç numara, önce ve sonra",scene:"hall",a:[["plate",120,190],["jacket",300,130],["mug",220,190],["card",60,205]],b:[["dessert",120,190],["jacket",300,148],["mug",220,190],["card",60,205],["flower",175,205]],out:["By seat three: a new dessert, a shifted jacket and one red petal on the cloth.|Üç numaranın yanında: yeni bir tatlı, yeri değişmiş bir ceket ve örtüde kırmızı bir yaprak.","petal"]}],
al:{t:"Where was everyone at 21:05?|21.05'te herkes neredeydi?",places:["At the head table|Ana masada","In the kitchen|Mutfakta","On the dance floor|Pistte","In the back room|Arka odada","On the bandstand|Sahnede"],who:{baris:0,leyla:1,emre:2,nurten:3,cihan:4},out:["Only one of them had any business being nowhere near the head table.|Ana masanın yakınında hiç işi olmaması gereken tek kişi oradaydı.","al6"]},
voices:[["22.06 20:56","baris","Uncle, where are you? Is that your jacket on the chair? Call me back.|Amca neredesin? Sandalyedeki ceket seninki mi? Beni ara.","crowd","whichjacket"]],
chat:{bride:[["22.06 19:00",0,"Uncle, you're at seat three, away from the dessert trolley. I checked.|Amca üç numaradasın, tatlı arabasından uzakta. Kontrol ettim."],["22.06 19:03",1,"My pen is in my jacket, don't fuss.|İğnem ceketimde, telaşlanma.","mypen"]],
photographer:[["22.06 23:00",0,"I have every minute of the head table if you want them.|Ana masanın her dakikası bende, isterseniz."]]},
ask:{leyla:[["Did anyone ask about the plates?|Tabakları soran oldu mu?","A young man with a carnation wanted to know which one was his, and when.|Karanfilli genç bir adam hangisinin kendisinin olduğunu ve ne zaman geleceğini sordu.","which"]],
emre:[["What do you know about Barış?|Barış hakkında ne biliyorsunuz?","He has borrowed from everyone here. He asked me on the church steps.|Buradaki herkesten borç aldı. Kapıda benden bile istedi.","borrow"]],
cihan:[["Did you see the head table?|Ana masayı gördünüz mü?","From up there I see all of it. A grey waistcoat stooped over a chair during the long set.|Yukarıdan her şey görünür. Uzun havada gri yelekli biri bir sandalyeye eğildi.","stoop"]],
baris:[["Did you know about his allergy?|Alerjisini biliyor muydunuz?","Who didn't? Since I was five.|Kim bilmez? Beş yaşımdan beri.","five"]]},
proof:[["whichjacket","borrow"],["petal","which","mypen"],["stoop","al6"]]});

X("ferry",{amb:"sea",h:{supplier:"Rope supplier|Halat tedarikçisi",mum:"Mum|Anne"},
puz:[{k:"dial",t:"Sinan's satchel, three wheels|Sinan'ın evrak çantası, üç çark",code:"417",hint:"The number that never got off.|Hiç inmeyen numara.",out:["In the satchel: invoices showing forty anchors sold twice, signed C. Sarp.|Çantada kırk çapanın iki kez satıldığını gösteren, C. Sarp imzalı faturalar.","anchors"]}],
al:{t:"Where was everyone at ten to eight?|Sekize on kala herkes neredeydi?",places:["At the stern|Kıçta","In the engine room|Makinede","In the saloon|Salonda","On the bridge|Köşkte","At home ashore|Karada evinde"],who:{cevdet:0,yigit:1,handan:2,nuri:3,aylin:4},out:["Once the Island was behind them, only one passenger can have been aft.|Ada geride kalınca kıçta tek bir yolcu olabilirdi.","al7"]},
voices:[["12.07 19:52","aylin","You hung up. Was that a splash? Sinan? Call me back.|Kapattın. O su sesi miydi? Sinan? Beni ara.","sea","splash"]],
chat:{supplier:[["10.07 10:00",0,"Funny, your partner has already collected payment for those anchors. Twice.|Tuhaf, ortağınız o çapaların parasını çoktan aldı. İki kez.","twice"],["10.07 10:30",1,"Send me both receipts.|İki makbuzu da gönder."]],
mum:[["12.07 18:40",0,"Wear your glasses on the boat and hold the rail.|Vapurda gözlüğünü tak, korkuluğu tut."],["12.07 18:45",1,"Always. Cevdet's here, he's in a mood.|Hep öyle. Cevdet de burada, keyfi yok.","mood"]]},
ask:{nuri:[["Could anyone leave between the Island and Kumluk?|Ada ile Kumluk arasında inen olabilir mi?","Only over the side, sir.|Ancak denize, beyim.","overside"]],
handan:[["Did the big one come back?|O iri adam geri döndü mü?","Twenty minutes later, alone, with his cuff wet to the elbow.|Yirmi dakika sonra, tek başına, kolu dirseğe kadar ıslak.","cuffwet"]],
cevdet:[["Were the accounts in order?|Hesaplar düzgün müydü?","To the last rivet.|Son perçinine kadar.","rivet",null,["ledger","anchors"],"Some stock got counted twice. I'd have put it back.|Bazı mallar iki kez sayıldı. Yerine koyacaktım.","counted"]],
yigit:[["Did you notice the partners?|Ortakları fark ettiniz mi?","Sharing chestnuts at seven, not speaking by the Island.|Yedide kestane bölüşüyorlardı, Ada'da konuşmuyorlardı.","silent"]]},
proof:[["anchors","twice","counted"],["cuffwet","overside"],["splash","al7"]]});

X("books",{amb:"clock",h:{wife:"His sister Nermin|Kız kardeşi Nermin",binder:"Paper dealer|Kâğıtçı"},
puz:[{k:"cipher",t:"Pencil scribble inside the cover|Kapağın içinde kurşun kalem karalaması",plain:"M SOLD MY ATLAS|ATLASIMI M SATMIŞ",shift:5,out:["İlyas's own note: M. had sold his atlas.|İlyas'ın kendi notu: atlasını M. satmış.","scrawl"]}],
al:{t:"Where was everyone at quarter past eight?|Sekizi çeyrek geçe herkes neredeydi?",places:["In the back room of the shop|Dükkânın arka odasında","At the corner café|Köşe kahvesinde","On a live stream|Canlı yayında","At evening class|Akşam kursunda","At dinner at home|Evde yemekte"],who:{mahir:0,sabri:1,aytac:2,duru:3,ferhan:4},out:["Every stool in town is taken but one, and its lamp was off.|Biri dışında herkesin yeri belli; onun da lambası sönüktü.","al8"]},
voices:[["03.11 19:50","ilyas","He's coming at eight. If the original is gone, I go to the police in the morning.|Sekizde geliyor. Aslı gitmişse sabah polise gideceğim.","clock","police"]],
feed:[["ferhan","03.11 20:10","Six at my table and a very old bottle. No telephones!|Soframda altı kişi, yıllanmış bir şişe. Telefon yok!","dinner8"]],
chat:{binder:[["20.08 14:00",0,"Onat bought my whole box of old blank sheets. What's he mending, a library?|Onat eski boş yaprak kutumu komple aldı. Kütüphane mi onarıyor?","wholebox"],["20.08 14:10",1,"Only one atlas of mine.|Bende bir tek atlası var."]],
wife:[["02.11 21:00",0,"You sound troubled.|Sesin sıkıntılı."],["02.11 21:05",1,"Eighteen years I trusted a pair of hands.|On sekiz yıl bir çift ele güvendim.","hands"]]},
ask:{aytac:[["Could a copy like this fool you?|Böyle bir kopya sizi kandırır mıydı?","Only if a master made it. Mahir once taught our museum to spot forgeries.|Ancak usta işiyse. Mahir bir zamanlar müzemize sahtecilik dersi verdi.","master"]],
duru:[["What did you learn from Mahir?|Mahir'den ne öğrendiniz?","He showed me how to make new paper look old. With tea and an oven.|Yeni kâğıdı eski göstermeyi öğretti. Çay ve fırınla.","oven"]],
ferhan:[["What did you pay for the atlas?|Atlasa ne ödediniz?","A fortune, in cash. “M.” wouldn't hear of a transfer.|Servet, nakit. “M.” havaleye yanaşmadı.","cash"]],
mahir:[["When did you last need money?|En son ne zaman paraya sıkıştınız?","A craftsman always does.|Zanaatkâr hep sıkışır.","craft"]]},
proof:[["scrawl","police","cash","hands"],["wholebox","oven","master"],["al8"]]});

X("set",{amb:"hum",h:{investor:"Investor|Yatırımcı",kid:"His daughter|Kızı"},
puz:[{k:"diff",t:"Two takes, thirty-five minutes apart|Otuz beş dakika arayla iki kare",scene:"set",a:[["brace",300,190],["slate",70,205],["phone",180,210],["box",120,200]],b:[null,["slate",70,205],["phone",215,215],["box",120,200],["snow",300,225]],out:["Between the takes: the brace gone, the phone moved, sawdust where the brace stood.|İki kare arasında: payanda gitmiş, telefon oynamış, payandanın yerinde talaş var.","dust"]}],
al:{t:"Where was everyone at five to seven?|Yediye beş kala herkes neredeydi?",places:["At the wall|Duvarın başında","In the make-up chair|Makyaj koltuğunda","At the catering truck|Yemek kamyonunda","Gone from the lot|Setten ayrılmış","In the monitor tent|Monitör çadırında"],who:{ruya:0,kerem:1,ceyda:2,tamer:3,nil:4},out:["The man seen at the wall was in a chair, so the kaftan was someone else.|Duvarda görülen adam koltuktaydı; kaftanın içinde başkası vardı.","al9"]},
voices:[["10.05 18:30","ruya","Last chance, Volkan. Say what really happened to Ali, today.|Son şans Volkan. Ali'ye gerçekte ne olduğunu bugün söyle.","hammer","lastchance"]],
chat:{investor:[["10.05 11:00",0,"Any old trouble we should know about? That rider?|Bilmemiz gereken eski bir dert var mı? O binici?"],["10.05 11:10",1,"Closed. Rider's own fault. His girlfriend will keep quiet if she likes working.|Kapandı. Suç binicide. Sevgilisi çalışmak istiyorsa susar.","keepquiet"]],
kid:[["10.05 17:00",0,"Will you be home for dinner?|Akşam yemeğine gelecek misin?"],["10.05 17:05",1,"One last scene.|Son bir sahne."]]},
ask:{kerem:[["How well does Rüya know you?|Rüya sizi ne kadar tanır?","She studies my walk for a living. From behind, she is me.|Yürüyüşümü çalışarak geçiniyor. Arkadan bakınca o benim.","walk"]],
nil:[["Anything odd through the tent flap?|Çadırdan tuhaf bir şey gördünüz mü?","A red sleeve at the brace. I assumed he was posing.|Payandanın orada kırmızı bir kol. Poz veriyor sandım.","sleeve"]],
tamer:[["Who knows how to pull that pin?|O pimi çekmeyi kim bilir?","My carpenters, who had left, and stunts. She rehearsed a fall off that wall.|Gitmiş olan marangozlarım ve dublörler. O duvardan düşüş provası yaptı.","rehearsed"]],
ceyda:[["Who was near your phone?|Telefonunuzun yanında kim vardı?","Half the set. Rüya asked me the time and it was lying right there.|Setin yarısı. Rüya saati sordu, telefon oradaydı.","time"]]},
proof:[["lastchance","keepquiet"],["dust","sleeve","walk","rehearsed"],["time","al9"]]});

X("cold",{amb:"sea",h:{mum:"Her mother|Annesi",lab:"Photo lab|Fotoğraf laboratuvarı"},
puz:[{k:"torn",t:"The watchman's letter, in four pieces|Bekçinin mektubu, dört parça",need:"bluelight",lines:["If something happens to me,|Başıma bir şey gelirse,","do not believe it was the stove.|soba olduğuna inanmayın.","The man who counts the boxes wears our uniform|Sandıkları sayan adam bizim üniformamızı giyiyor","and signs for car nineteen.|ve on dokuz numaralı arabayı imzalıyor."],out:["Adnan's own hand: the man with the boxes signed for car 19.|Adnan'ın kendi yazısı: sandıkların başındaki adam 19 numaralı arabayı imzalıyordu.","letter"]},
 {k:"rub",t:"Her notebook: the last page was torn out|Defteri: son sayfa koparılmış",text:"R. keeps asking where the negatives are. Why does he care so much?|R. negatiflerin yerini sorup duruyor. Neden bu kadar umursuyor?",out:["Nazlı had begun to doubt her helper, “R.”.|Nazlı yardımcısı “R.”den şüphelenmeye başlamıştı.","doubt"]}],
al:{t:"Where was everyone at quarter past nine, last week?|Geçen hafta dokuzu çeyrek geçe herkes neredeydi?",places:["At the cannery|Fabrikada","On a rally stage|Miting sahnesinde","At the bakery|Fırında","On a train|Trende","In a hospital bed|Hastanede","At choir practice|Koro provasında"],who:{rauf:0,mete:1,cemil:2,figen:3,durmus:4,sibel:5},out:["Five were seen elsewhere. The sixth went home with a stomach ache.|Beşi başka yerde görüldü. Altıncısı karın ağrısıyla eve gitmiş.","al10"]},
voices:[["10.09 20:58","nazli","I'm at the cannery. Someone's whistling the anglers' song. Odd.|Fabrikadayım. Biri balıkçı derneğinin marşını ıslıkla çalıyor. Tuhaf.","sea","whistle"]],
chat:{mum:[["10.09 18:00",0,"Are you eating? Is that policeman still helping you?|Yemek yiyor musun? O komiser hâlâ yardım ediyor mu?"],["10.09 18:04",1,"Too much. He wants to hold the negatives for me.|Fazlasıyla. Negatifleri benim için saklamak istiyor.","hold"]],
lab:[["08.09 16:00",0,"Printed. Your fisherman caught a clock and a car number.|Bastık. Balıkçınız bir saat ve bir araç numarası yakalamış."]]},
ask:{rauf:[["Why help a journalist?|Bir gazeteciye neden yardım ettiniz?","An old man's conscience.|Yaşlı bir adamın vicdanı.","conscience",null,["hold","doubt","told"],"I needed to know what she had.|Elinde ne olduğunu bilmem gerekiyordu.","needed"],["Do you belong to the anglers?|Balıkçı derneğine üye misiniz?","Founder member. I wrote the words to our song.|Kurucu üyeyim. Marşın sözlerini ben yazdım.","anthem"]],
figen:[["Did anyone else ask about her story?|Haberini soran başka biri oldu mu?","Inspector Er rang twice, asking when it would run.|Komiser Er iki kez arayıp ne zaman çıkacağını sordu.","rang"]],
cemil:[["What did the police tell you in 2006?|2006'da polis size ne dedi?","The inspector told me not to ask for an autopsy. For our mother's sake.|Komiser otopsi istemememi söyledi. Annemin hatırı için.","noautopsy"]],
mete:[["Did the police ever visit your father?|Polis babanıza gelir miydi?","One did. First of the month, left with an envelope.|Biri gelirdi. Ayın birinde, zarfla giderdi.","envelope"]]},
proof:[["letter","envelope","noautopsy"],["doubt","needed","rang"],["whistle","al10"]]});
})(Cold.X);
