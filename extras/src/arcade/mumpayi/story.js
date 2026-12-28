'use strict';
/* The longer telling: what is said between the paths, and what each face says when it sits down. Lines are [who, english, turkish]:
   h the host, k hedgehog, s magpie, p tortoise, g white moth, '' what one sees. A line may start with '?name ' to be told only when that card has been found. */
const BETWEEN=[
 [ // the first night: wax
  [['','The cards are gathered. He pours tea without asking, two glasses, then looks at the second one for a while.','Kartlar toplanıyor. Sormadan çay koyuyor, iki bardak, sonra ikincisine bir süre bakıyor.'],
   ['h','The shepherd you just beat was a real man. He slept on that bench. He talked about his dog until I made him a card of it.','Az önce yendiğin çoban gerçek bir adamdı. Şu sedirde yattı. Köpeğini anlata anlata bitiremedi, ben de ona kartını yaptım.'],
   ['k','He says "made him a card". Listen to how he says it.','"Kartını yaptım" diyor. Nasıl dediğine dikkat et.'],
   ['h','The second path goes by the mill and the river. People eat well there. Mind the stones.','İkinci yol değirmenin ve ırmağın yanından geçer. Oralarda iyi yemek yenir. Taşlara dikkat et.'],
   ['?saksagan s','While you two talk, I count the spoons. He has set four places at this table for years. Two of us, him, and one that is always clean.','Siz konuşurken ben kaşıkları sayıyorum. Yıllardır bu sofraya dört kişilik yer kuruyor. Biri hep temiz kalıyor.']],
  [['','Wind in the chimney. The candle leans, and he cups it with both hands before he remembers you are there.','Bacada rüzgâr. Mum eğiliyor, o da orada olduğunu hatırlamadan iki eliyle alevi siper ediyor.'],
   ['h','It must not go out, you see. It is not a rule of the game. It is just a rule.','Sönmemeli, anlıyor musun. Bu oyunun kuralı değil. Yalnızca bir kural.'],
   ['k','I asked him once what happens if it goes out. He dealt the next hand.','Bir kere sönerse ne olur diye sordum. Yeni eli dağıttı.'],
   ['h','At the end of the third path sits the chandler. He made every candle in this house. He knows what they were for.','Üçüncü yolun sonunda mumcu oturur. Bu evdeki bütün mumları o döktü. Ne için olduklarını bilir.'],
   ['?kaplumbaga p','I remember when the chandler still came by the road. Slowly, like me. She used to run out to meet him.','Mumcunun hâlâ yoldan geldiği günleri hatırlarım. Ağır ağır, benim gibi. Kız koşup karşılardı onu.'],
   ['h','Who used to run? Nobody runs in this house. Play.','Kim koşardı? Bu evde kimse koşmaz. Oyna.']]],
 [ // the second night: the wires
  [['','The switchboard hums. On one of the small lamps somebody has scratched a letter with a pin: F.','Santral uğulduyor. Küçük lambalardan birine biri iğneyle bir harf kazımış: F.'],
   ['h','I learned to run it myself. The post office sent a man to teach me. He is the clerk you have just met.','Kullanmayı kendim öğrendim. Posta idaresi öğretsin diye bir adam gönderdi. Az önce tanıştığın memur işte.'],
   ['k','And did he go back to the post office?','Peki posta idaresine döndü mü?'],
   ['h','It was snowing.','Kar yağıyordu.'],
   ['','For the length of a breath the F lamp glows. No one touched the cords.','Bir nefeslik süre F lambası yanıyor. Kordonlara kimse dokunmadı.'],
   ['h','That one does it by itself. The wire is loose out by the pass. I have written about it.','O kendi kendine yapar bunu. Geçidin oralarda tel gevşek. Yazdım, bildirdim.']],
  [['','He puts the receiver to his ear and holds it there after there is nothing left to hear.','Ahizeyi kulağına dayıyor, duyulacak bir şey kalmadığı hâlde orada tutuyor.'],
   ['h','Every village on the line. I asked every one. "A girl, eleven years old, a red scarf." They were all very polite.','Hattaki bütün köyler. Hepsine sordum. "On bir yaşında bir kız, kırmızı atkılı." Hepsi pek nazikti.'],
   ['k','There. He has said it. In all these years he had never said it.','İşte. Söyledi. Bunca yıldır hiç söylememişti.'],
   ['?akguve g','It was not cold for long. Tell him that it was not cold for long.','Uzun süre üşümedim. Söyle ona, uzun süre üşümedim.'],
   ['h','What is that? I thought I heard... The wire. It is only the wire. The last one on this line answers before you ask. Go on, go and meet it.','O ne? Bir şey duydum sandım... Tel. Yalnızca tel. Bu hattın sonundaki, sen sormadan cevap verir. Hadi git tanış.']]],
 [ // the third night: the press
  [['','Under the stairs, sheets hang on strings like washing. The same face on each, a little different every time, as if drawn from a memory that is wearing out.','Merdiven altında ipe çamaşır gibi asılmış kâğıtlar. Hepsinde aynı yüz, her birinde biraz başka, eskiyen bir hatıradan çizilmiş gibi.'],
   ['h','Notices. Two hundred the first winter. The boy who set the type had good hands, so I asked him to stay for the second printing.','İlanlar. İlk kış iki yüz tane. Dizgici çocuğun eli düzgündü, ikinci baskıya da kalsın dedim.'],
   ['k','You see how it goes. Nobody here was ever locked in. The door was only always for tomorrow.','Görüyorsun nasıl oluyor. Burada kimse hapsedilmedi. Kapı hep yarınaydı, o kadar.'],
   ['?saksagan s','I did try the door. I am a thief, trying doors is manners. It is not locked with a key. It is locked with four small locks and an old man looking at you.','Ben kapıyı denedim. Hırsızım, kapı denemek görgüdendir. Anahtarla kilitli değil. Dört küçük kilitle, bir de sana bakan bir ihtiyarla kilitli.']],
  [['','The press has stopped. In the quiet you can hear snow sliding off the roof: a long breath, then a soft blow.','Makine durdu. Sessizlikte damdan kayan karın sesi duyuluyor: uzun bir nefes, sonra yumuşak bir düşüş.'],
   ['h','That is the thaw. It comes every year, I am told.','Çözülme bu. Her yıl olurmuş, öyle diyorlar.'],
   ['k','I had a map, Ziya. I would have shown it to anybody who looked for her.','Bir haritam vardı Ziya. Onu arayan herkese gösterirdim.'],
   ['h','I know. I have it. It is in the drawer under the cards. I look at it when you are all asleep.','Biliyorum. Bende. Kartların altındaki çekmecede. Hepiniz uyuyunca bakıyorum.'],
   ['?kaplumbaga p','Then you have forgiven the map. It is a beginning.','Demek haritayı bağışlamışsın. Bu da bir başlangıç.'],
   ['h','One path left. At the end of it I shall have no face to put on. Only this one. I hope you play well. I have not decided what I hope.','Bir yol kaldı. Sonunda takacak yüzüm kalmayacak. Yalnız bu. Umarım iyi oynarsın. Ne umduğuma daha karar vermedim.']]]];
/** What is said across the table before a host plays. */
const OPENING={
 coban:[['h','I whistle, they come. All but one. Always all but one, and you go back for that one.','Islık çalarım, gelirler. Biri hariç. Hep biri eksik olur, sen de onun için geri dönersin.'],['k','That is not the shepherd\'s line. That is his own.','Bu çobanın lafı değil. Kendi lafı.']],
 arici:[['h','Do not wave your hands. Bees can tell a person who is waiting for somebody.','Elini kolunu sallama. Arılar birini bekleyeni tanır.']],
 degirmenci:[['h','Everything goes round. You put wheat in, you get the same wheat back, only sorry.','Her şey döner. Buğday koyarsın, aynı buğday çıkar, yalnız biraz pişman.'],['k','Watch your lanes. What stands left of you will stand on you.','Yollarına bak. Solunda duran birazdan üstünde durur.']],
 kayikci:[['h','Two coins to cross, and one to be told how deep it is. It is deep.','Geçmek iki akçe, derinliğini öğrenmek bir akçe. Derin.']],
 mumcu:[['h','She ordered them by the dozen. "Long ones," she said, "for reading." I made them long.','Düzineyle ısmarlardı. "Uzun olsun," derdi, "okumaya." Uzun döktüm.'],['k','Whatever you melted tonight he has kept. He throws nothing away, the chandler.','Bu gece ne erittiysen saklamış. Hiçbir şey atmaz mumcu.'],['h','The dark goes from lane to lane. You will get used to it. One gets used to it.','Karanlık yoldan yola geçer. Alışırsın. İnsan alışıyor.']],
 nobetci:[['h','Exchange. The line you want is engaged. The line you want is always engaged.','Santral. İstediğiniz hat meşgul. İstediğiniz hat hep meşguldür.']],
 postaci:[['h','I deliver everything in the end. It is the end that takes the time.','Eninde sonunda hepsini teslim ederim. Zaman alan o eninde sonunda kısmı.'],['k','If he takes one of us, let him. We come back angry.','İçimizden birini alırsa bırak alsın. Sinirlenmiş dönüyoruz.']],
 bellek:[['h','Hello? ...Hello? ...Who is there? ...Who is there?','Alo? ...Alo? ...Kim o? ...Kim o?'],['k','Whatever good thing you do, it will do it after you. So do a middling thing first.','Ne güzellik yaparsan arkandan aynısını yapar. O yüzden önce orta karar bir şey yap.']],
 saatci:[['h','This clock has stopped at ten past four. I could mend it. He asked me not to.','Bu saat dördü on geçe durmuş. Tamir ederdim. İstemedi.'],['k','Count to four with him. On four, have a wall.','Onunla birlikte dörde kadar say. Dörtte önünde duvar olsun.']],
 dizge:[['h','You are speaking to the mountain. The mountain is speaking to a wedding. The wedding is speaking to you.','Siz dağla görüşüyorsunuz. Dağ bir düğünle görüşüyor. Düğün sizinle görüşüyor.'],['','All the lamps come on at once, except one.','Bütün lambalar birden yanıyor, biri dışında.'],['h','Strong is weak. Alive is... no. Leave that one. Play.','Güçlü zayıftır. Sağ olan... yok. Onu bırak. Oyna.']],
 mureettip:[['h','Hold still. I need one letter from you. You will not miss it. I took the F from everybody.','Kıpırdama. Senden bir harf lazım. Yokluğunu duymazsın. Ben herkesten F\'yi aldım.']],
 ciltci:[['h','Loose pages get lost. So I sew them. Pull one and you will see how fond of each other they are.','Dağınık sayfa kaybolur. Ben de dikerim. Birini çek, birbirlerini ne kadar sevdiklerini görürsün.']],
 sansur:[['h','This line, no. This one, no. "Frozen", certainly not. We do not print that word here.','Bu satır olmaz. Bu olmaz. "Donmuş", kesinlikle olmaz. O kelimeyi burada basmayız.'],['k','He never let that one through. Not once. Not even in a sentence about the well.','O kelimeyi hiç geçirmedi. Bir kez bile. Kuyudan söz eden cümlede bile.']],
 hattat:[['h','A name written beautifully enough will not fade. That is the theory.','Yeterince güzel yazılan ad solmaz. Kuramı bu.']],
 ziya:[['','He opens the box under his seat and looks at all the faces in it. He closes the box.','Minderinin altındaki kutuyu açıp içindeki bütün yüzlere bakıyor. Kutuyu kapatıyor.'],['h','No. Tonight as I am.','Yok. Bu gece olduğum gibi.'],['h','We play all three. Wax, for when she was here. The wires, for when I asked. The press, for when I could not stop asking.','Üçünü de oynarız. Balmumu, o buradayken. Teller, sorduğum zaman. Matbaa, sormayı bırakamadığım zaman.'],['k','We are all with you. Look in your hand: every one of us walked in through that door.','Hepimiz seninleyiz. Eline bak: her birimiz o kapıdan girdik.']],
 kolcu:[['h','Halt. Two are free, the third pays. I do not make the rule, I only enjoy it.','Dur. İkisi bedava, üçüncü öder. Kuralı ben koymadım, yalnızca keyfini çıkarıyorum.']],
 eskici:[['h','Old things, broken things! I give you this fine rag, you give me that... whatever it is.','Eskiler alırım! Sana şu güzelim paçavrayı vereyim, sen de bana şu... neyse onu ver.']],
 nisanci:[['h','I never miss. I sometimes choose badly.','Hiç ıskalamam. Bazen kötü seçerim.']],
 kahya:[['h','The master is not at home. I am dressed for him, as you see.','Bey evde yok. Gördüğün gibi onun yerine ben giyindim.']],
 falci:[['h','A journey. A light. A person with an F. Everybody gets the same cup in this house, dear.','Yol var. Işık var. Bir F harfi var. Bu evde herkese aynı fincan çıkar yavrum.']],
 ufurukcu:[['h','Pfff. Oh, I am sorry. Was that yours?','Püf. Ay, pardon. Senin miydi?']],
 ikizler:[['h','We will go first. No, we will. All right: we will.','Önce biz başlarız. Hayır, biz. Peki, biz.']],
 tahsildar:[['h','You are winning. That is taxable.','Kazanıyorsun. Bu vergiye tabi.']],
 kuyumcu:[['h','Go on, scratch them. It only shows you they are real.','Hadi çiz bakalım. Hakiki oldukları belli olur.']]};
/** Only the lines one may hear by now. */
const heard=(l,friends)=>l.filter(q=>q[0][0]!=='?'||friends.includes(q[0].slice(1).split(' ')[0])).map(q=>q[0][0]==='?'?[q[0].split(' ')[1],q[1],q[2]]:q);
