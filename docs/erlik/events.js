'use strict';
// Erlik's Gate: meetings on the stairs and errands for the household. All talk is our own.
// line: [who, en, tr]; who 'V' is whoever is met, 'A' is Alaz.
ICELL.dice=75;
const EV=[];
const L2=(a,b)=>[a,b];
const ch=(en,tr,o={})=>({t:[en,tr],...o});
const ev=(id,reg,m,c,en,tr,say,cs,x={})=>EV.push({id,reg,m,c,n:[en,tr],say,ch:cs,...x});
const ALL=[0,1,2,3];

ev('stone',[0,2],'balbal','#8a90a0','The thirsty stone','Susayan taş',
 [['V','Three hundred winters. Not one cup.','Üç yüz kış. Bir tas su veren olmadı.'],['A','You are a gravestone.','Sen mezar taşısın.'],['V','Gravestones get thirsty. Ask anyone buried.','Taş da susar. Git gömülülere sor.']],
 [ch('Pour it your broth','Çorbanı taşa dök',{cost:{hp:.15},e:{max:30},a:[['V','Warm. I had forgotten warm.','Sıcak. Sıcağı unutmuşum.'],['V','Stand like me. Stay standing.','Benim gibi dur. Ayakta kal.']]}),
  ch('Leave a coin in its cup','Kâsesine akçe bırak',{cost:{coin:40},e:{nail:2},a:[['V','Old custom. Good child. Take what rusted off me.','Eski töre. Aferin. Üstümden dökülen paslıları al.']]}),
  ch('Walk on','Yürü git',{a:[['V','I will still be here. That is the trouble.','Ben yine buradayım. Derdim de o.']]})]);

ev('name',ALL,'kormos','#7a6a9a','A soul with no name','Adsız bir can',
 [['V','Excuse me. Do I look like a Bora?','Affedersin. Bende bir Bora hali var mı?'],['A','You have lost your name.','Adını yitirmişsin.'],['V','Mislaid. It was here a century ago.','Koyduğum yeri unuttum. Yüz yıl önce buradaydı.']],
 [ch('Give it a name','Ona bir ad ver',{e:{night:5,flag:'named'},a:[['A','Umut.','Umut.'],['V','Umut. Yes. That fits under the arms.','Umut. Evet. Kol altlarından tam oturdu.'],['V','Keep these. I have no pockets.','Bunlar sende dursun. Cebim yok.']]}),
  ch('Send it down to the ledger','Deftere gönder',{e:{heal:.3},a:[['A','Ask for Suna. She spells well.','Suna’yı sor. İmlası iyidir.'],['V','A list! I love a list.','Liste ha! Listeye bayılırım.']]}),
  ch('Say you are busy','İşim var de',{a:[['V','Everyone is. It is very crowded, being busy.','Herkesin var. İşi olmak pek kalabalık bir yer.']]})]);

ev('name2',ALL,'kormos','#b8a0e0','Umut returns','Umut geri döndü',
 [['V','I kept the name. I have been using it all day.','Adı sakladım. Bütün gün kullandım.'],['A','It suits you.','Yakışmış.'],['V','So I brought you something a named person can bring.','Adı olan biri hediye getirir. Getirdim.']],
 [ch('Take the key','Anahtarı al',{e:{key:1,bead:1},a:[['V','I found it where I used to lose things.','Eskiden bir şeyler yitirdiğim yerde buldum.']]}),
  ch('Ask for a blessing instead','Onun yerine dua iste',{e:{boon:1,bonus:1},a:[['V','I do not know the words. I know who does.','Sözlerini bilmem. Bileni çağırırım.']]})],{need:'named',once:1,first:1});

ev('toad',[1],'frog','#5aa85a','The polite toad','Kibar kurbağa',
 [['V','Will you eat with me? I ask nicely.','Benimle yemek yer misin? Kibarca soruyorum.'],['A','I was warned about you.','Seni bana söylediler.'],['V','By a cook. Cooks are jealous.','Aşçı söylemiştir. Aşçılar kıskanç olur.']],
 [ch('Try the stew','Güvecin tadına bak',{cost:{coin:30},odds:[[.6,{max:20,heal:.3},[['A','That is... very good.','Bu... çok güzelmiş.'],['V','I never said otherwise.','Ben aksini söylemedim ki.']]],[.4,{hurt:.2,dmg:8},[['A','My tongue is numb. My arms are not.','Dilim uyuştu. Kollarım tersine.'],['V','That is the good kind of numb.','Uyuşmanın iyisi budur.']]]]}),
  ch('Share your bread instead','Onun yerine ekmeğini böl',{e:{heal:.25},a:[['V','Bread! Nobody brings me anything. Sit a while.','Ekmek! Bana kimse bir şey getirmez. Azıcık otur.']]}),
  ch('Decline politely','Kibarca geri çevir',{a:[['V','Politely. I shall remember that. Fondly.','Kibarca. Bunu unutmam. İyi hatırlarım.']]})]);

ev('ferry',[1],'drowned','#3a8a9a','The ferryman without a boat','Kayıksız kayıkçı',
 [['V','Boat sank. Trade did not.','Kayık battı. Alışveriş batmadı.'],['V','A god left a gift in my net. It has a price.','Ağıma bir tanrı armağanı takıldı. Bedeli var.']],
 [ch('Pay in coin','Akçeyle öde',{cost:{coin:60},e:{boon:1,bonus:1,flag:'ferry'},a:[['V','Sound money. Nearly dry.','Sağlam akçe. Kuru sayılır.']]}),
  ch('Pay in blood','Kanınla öde',{cost:{hp:.25},e:{boon:1,bonus:1},a:[['V','I did not want that one. I will take it.','Onu istemezdim. Ama alırım.']]}),
  ch('Keep both','İkisini de tut',{a:[['V','Wise. Or poor. I cannot tell from here.','Akıllısın. Ya da meteliksiz. Buradan seçemiyorum.']]})]);

ev('ferry2',[1,2],'drowned','#5ac8c8','The ferryman, afloat','Kayıkçı, artık yüzen',
 [['V','Look. A boat. Your coin bought the first plank.','Bak. Kayık. İlk tahtayı senin akçen aldı.'],['A','It is a door.','Bu bir kapı.'],['V','It is a door that floats. Do not be narrow.','Yüzen bir kapı. Dar düşünme.']],
 [ch('Ride it for a while','Biraz bin',{e:{heal:.5},a:[['A','I had not sat down since the hearth.','Ocaktan beri hiç oturmamıştım.']]}),
  ch('Ask for your share','Payını iste',{e:{coin:140},a:[['V','Partner. I knew you would say that.','Ortağım. Bunu diyeceğini biliyordum.']]})],{need:'ferry',once:1,first:1});

ev('hawk',[2],'hawk','#e0a02a','The caged hawk','Kafesteki atmaca',
 [['A','Someone tied a hawk to a post and left.','Biri atmacayı direğe bağlayıp gitmiş.'],['V','...','...'],['A','You look like you bite.','Isıracak gibi bakıyorsun.']],
 [ch('Cut it loose, mind your hand','Elini koru, ipi kes',{cost:{hp:.12},e:{night:3,flag:'hawk'},a:[['A','It bit me and flew east.','Elimi ısırdı, doğuya uçtu.'],['A','Fair.','Hakkı.']]}),
  ch('Take the brass cage','Pirinç kafesi al',{e:{coin:70},a:[['V','...','...'],['A','Do not look at me like that.','Öyle bakma bana.']]})],{once:1});

ev('hawk2',[2,3],'hawk','#ffd86a','The hawk remembers','Atmaca unutmamış',
 [['A','That is the hawk. It has something in its claw.','O atmaca. Pençesinde bir şey var.'],['A','A lamp wick. Still warm.','Bir kandil fitili. Hâlâ sıcak.']],
 [ch('Take the wick','Fitili al',{e:{rev:1},a:[['A','It smells like a morning.','Sabah gibi kokuyor.']]}),
  ch('Ask it to hunt with you','Senle avlanmasını iste',{e:{dmg:14},a:[['A','Where I look, it dives.','Ben nereye bakarsam oraya pike yapıyor.']]})],{need:'hawk',once:1,first:1});

ev('wolf',[2],'wolf','#a06a3a','The limping wolf','Topallayan börü',
 [['V','Do not. I am very dangerous.','Yaklaşma. Pek tehlikeliyimdir.'],['A','You have an arrow in your leg.','Bacağında ok var.'],['V','I am very dangerous and slightly shot.','Pek tehlikeliyim ve azıcık vurulmuşum.']],
 [ch('Pull the arrow, bind it','Oku çek, sar',{cost:{hp:.1},e:{max:15,flag:'wolf'},a:[['V','Ow. Ow. Thank you. Ow.','Ah. Ah. Sağ ol. Ah.'],['V','A wolf keeps count.','Börü hesap tutar.']]}),
  ch('Ask about Magpie’s tooth','Saksağan’ın dişini sor',{e:{bead:1},a:[['V','Tell that bird it was a fair bet.','O kuşa söyle, bahis dürüsttü.'],['V','Fine. Take it. It was loose anyway.','Peki. Al. Zaten sallanıyordu.']]})],{once:1});

ev('wolf2',[2,3],'wolf','#d89a5a','The wolf, on four good legs','Börü, dört ayağı sağlam',
 [['V','I brought the others. They are shy.','Ötekileri de getirdim. Utangaçlar.'],['V','Tell us who to howl at.','Kime uluyacağımızı söyle.']],
 [ch('Howl with me up the stairs','Merdivende benle uluyun',{e:{dmg:12,max:15},a:[['V','Now that is an errand.','İş dediğin budur.']]}),
  ch('Guard the house for him','Evi onun için bekleyin',{e:{night:8},a:[['V','The old horned one? He will pretend to hate it.','Boynuzlu ihtiyar mı? Sevmiyormuş gibi yapar.']]})],{need:'wolf',once:1,first:1});

ev('dice',[0,3],'albiz','#c83a5a','The imp with dice','Zarcı cin',
 [['V','Bones only. No tricks. Well. Few tricks.','Sırf kemik zar. Hile yok. Eh. Az hile.']],
 [ch('Stake coin','Akçe koy',{cost:{coin:50},odds:[[.45,{coin:150},[['V','Impossible. Those were my good dice.','Olmaz. Onlar iyi zarlarımdı.']]],[.55,{},[['V','Tragic. For you.','Yazık. Sana.']]]]}),
  ch('Stake some life','Can koy',{cost:{hp:.2},odds:[[.5,{boon:1,bonus:2},[['V','Take it and do not come back.','Al şunu, bir daha gelme.']]],[.5,{dmg:-6},[['V','I will keep a little of your arm. Figuratively.','Kolunun kuvvetinden azıcık bende kalsın.']]]]}),
  ch('Flip the board','Tahtayı devir',{e:{fight:1},a:[['V','BROTHERS!','KARDEŞLER!']]})]);

ev('deserter',[0],'thrall','#a8705a','The runaway smith','Kaçak demirci',
 [['V','I stopped forging chains. They noticed.','Zincir dövmeyi bıraktım. Fark ettiler.'],['V','If they find me, I never met you.','Beni bulurlarsa seni hiç görmedim.']],
 [ch('Hide him and stand in the way','Sakla, önünde dur',{e:{fight:1,nail:2},a:[['A','Get behind me.','Arkama geç.']]}),
  ch('Buy his last work','Son işini satın al',{cost:{coin:70},e:{up:1},a:[['V','Not a chain. An edge. First honest thing this year.','Zincir değil. Ağız. Bu yıl yaptığım ilk namuslu iş.']]}),
  ch('Point him to the house','Evin yolunu göster',{e:{night:4},a:[['A','Ask for Sekiz. Do not mention chains.','Sekiz’i sor. Zincir lafı etme.'],['V','Take these. I will travel light.','Şunlar sende kalsın. Yüküm hafiflesin.']]})]);

ev('rest',[0,3],'reaper','#6a5a8a','The reaper on break','Molada orakçı',
 [['V','I am not working. Look, the sickle is down.','Çalışmıyorum. Bak, orak yerde.'],['V','You have her walk. The morning woman.','Yürüyüşün onunki. Sabah hatununun.']],
 [ch('Ask what he saw','Ne gördüğünü sor',{e:{night:3,flag:'saw'},a:[['V','She went up singing, badly.','Şarkı söyleyerek çıktı. Kötü sesle.'],['V','Halfway she stopped and looked down a long time.','Yarı yolda durdu, uzun uzun aşağı baktı.'],['A','At what?','Neye?'],['V','At a door.','Bir kapıya.']]}),
  ch('Share water','Suyunu paylaş',{e:{heal:.35},a:[['V','Kind. I will be late for someone. Good.','İncesin. Birine geç kalacağım. İyi oldu.']]}),
  ch('Challenge him','Meydan oku',{e:{fight:1,night:6},a:[['V','On my break. Truly.','Molamda. Cidden.']]})]);

ev('mirror',[3],'mirror','#9ab0ff','The mirror left outside','Dışarı bırakılmış ayna',
 [['A','It shows me a little taller.','Beni biraz daha uzun gösteriyor.'],['V','I show what you are practising to be.','Olmaya çalıştığın hali gösteririm.']],
 [ch('Look longer','Daha uzun bak',{e:{up:1},a:[['A','So that is how the third cut goes.','Üçüncü kesiş demek böyle oluyormuş.']]}),
  ch('Break it','Kır',{cost:{hp:.1},e:{nail:2,key:1},a:[['V','Seven more of me. See you.','Benden yedi tane daha çıktı. Görüşürüz.']]}),
  ch('Turn it to the wall','Duvara çevir',{e:{heal:.3},a:[['V','Oh, thank you. It is exhausting, being looked at.','Ah, sağ ol. Bakılmak pek yorucu.']]})]);

ev('flower',[1],'flower','#d85a9a','The singing flower','Şarkı söyleyen çiçek',
 [['V','Hm hm hm. Stay. There are nine verses.','Hım hım hım. Kal. Dokuz kıta var.']],
 [ch('Listen to all nine','Dokuzunu da dinle',{cost:{coin:35},e:{heal:1},a:[['A','I woke up with lighter pockets.','Uyandığımda kesem hafiflemişti.'],['A','I feel wonderful and robbed.','Hem pek iyiyim hem soyulmuşum.']]}),
  ch('Cut one bloom','Bir tomurcuk kes',{e:{night:5,hurt:.08},a:[['V','FLAT. That note was flat.','FALSO. O nota falsoydu.']]}),
  ch('Cover your ears','Kulaklarını tıka',{a:[['V','Philistine.','Zevksiz.']]})]);

ev('ribbon',ALL,'nine','#d83a4a','The ribbon woman','Al bağcı kadın',
 [['V','Red at the wrist, and the dark loses its grip.','Bilekte al olunca karanlığın eli kayar.']],
 [ch('Buy a ribbon','Bir al bağ al',{cost:{coin:90},e:{rev:1},a:[['V','Tie it yourself. Twice. Now it is yours.','Kendin bağla. İki düğüm. Artık senin.']]}),
  ch('Tell her about your mother','Ona anneni anlat',{e:{max:12,heal:.2},a:[['V','She bought one too. Not for herself.','O da bir tane almıştı. Kendine değil.']]}),
  ch('Move on','Geç git',{a:[['V','Mind the cold.','Üşütme.']]})]);

ev('riddle',ALL,'mirror','#e8c86a','The riddle keeper','Bilmececi',
 [['V','Answer and pass richer. Miss and pass poorer.','Bilirsen zengin geçersin. Bilemezsen züğürt.'],['V','It goes up every night and arrives every morning. What is it?','Her gece yola çıkar, her sabah varır. Nedir?']],
 [ch('“The day”','“Gün”',{odds:[[1,{boon:1,bonus:1},[['V','The day. Somebody has to carry it, you know.','Gün. Biri taşımasa varamaz, bilirsin.']]]]}),
  ch('“The moon”','“Ay”',{odds:[[1,{coin:-30},[['V','The moon goes where it is thrown. No.','Ay atıldığı yere gider. Yanlış.']]]]}),
  ch('“Me”','“Ben”',{odds:[[1,{night:3,hurt:.1},[['V','Not yet. I like the confidence.','Henüz değil. Ama özgüveni sevdim.']]]]})],{once:1});

ev('riddle2',[2,3],'balbal','#b8a878','The second riddle','İkinci bilmece',
 [['V','The more you take from me, the bigger I get.','Benden aldıkça büyürüm.'],['V','Name me.','Adımı de.']],
 [ch('“A pit”','“Çukur”',{odds:[[1,{key:1,night:4},[['V','A pit. Mind it on your way.','Çukur. Yolda dikkat et.']]]]}),
  ch('“Appetite”','“İştah”',{odds:[[1,{heal:.15},[['V','Wrong, but I respect it. Eat something.','Yanlış, ama saygım sonsuz. Bir şey ye.']]]]}),
  ch('“A debt”','“Borç”',{odds:[[1,{coin:-40},[['V','That grows when you give less, child.','O vermedikçe büyür evladım.']]]]})],{once:1});

ev('guard',[3],'guard','#5a5a9a','The thirsty guard','Susamış nöbetçi',
 [['V','Nine hundred nights at this post. Nobody relieves me.','Dokuz yüz gecedir buradayım. Nöbeti devralan yok.'],['V','I am meant to stop you. My knees disagree.','Seni durdurmam gerek. Dizlerim aksini söylüyor.']],
 [ch('Take over for a moment','Bir süreliğine nöbeti devral',{cost:{hp:.1},e:{rr:2},a:[['A','Sit. Five breaths.','Otur. Beş soluk.'],['V','Listen: the gods repeat themselves if you wait.','Bak sana sır: beklersen tanrılar sözünü yeniler.']]}),
  ch('Tell him the war ended','Savaş bitti de',{odds:[[.5,{night:6},[['V','Truly? Then take my pay. I am going home.','Sahi mi? Al ulufemi. Ben eve gidiyorum.']]],[.5,{fight:1},[['V','Which war? There are SIX.','Hangi savaş? ALTI tane var.']]]]}),
  ch('Draw your blade','Kılıcını çek',{e:{fight:1,nail:2},a:[['V','Oh, good. Something to do.','Oh be. Sonunda iş çıktı.']]})]);

ev('cen',[2],'cen','#c87a3a','The boastful rider','Övüngen atlı',
 [['V','Nobody outruns me. Nobody. Ask the wind.','Beni kimse geçemez. Kimse. Yele sor.'],['A','The wind is one of mine.','Yel Ata benden yana.']],
 [ch('Race him','Yarış',{odds:[[.65,{coin:90,key:1},[['A','You talk very fast. That is the fast part.','Hızlı olan bir tek dilinmiş.']]],[.35,{hurt:.15},[['V','Ha! Ask the wind! ASK IT!','Ha! Sor yele! SOR!']]]]}),
  ch('Trade tales','Masal değiş tokuşu yap',{e:{bead:1},a:[['V','I never heard one with a kitchen giant before.','İçinde aşçı dev olanını hiç duymamıştım.']]})]);

ev('ox',[1,2],'ox','#8a5a3a','The bogged ox','Çamura batmış öküz',
 [['A','An ox, up to its chest, with a full pack.','Göğsüne kadar batmış bir öküz. Yükü de üstünde.']],
 [ch('Haul it out','Çekip çıkar',{cost:{hp:.18},e:{coin:100,max:10},a:[['A','It walked off without the pack.','Yükü bırakıp yürüdü gitti.'],['A','I will call that a gift.','Buna armağan diyelim.']]}),
  ch('Cut the pack free','Yükü kesip al',{e:{night:5},a:[['A','Sorry. It looks lighter already.','Kusura bakma. Hem hafifledin.']]})]);

ev('well',ALL,null,'#4a9ac8','The listening well','Dinleyen kuyu',
 [['A','A well. It is breathing.','Bir kuyu. Soluk alıyor.']],
 [ch('Drop in a coin','Akçe at',{cost:{coin:25},odds:[[.4,{boon:1},[['A','Something said thank you, very far down.','Çok derinden biri sağ ol dedi.']]],[.6,{heal:.2},[['A','A cool breath came up.','Aşağıdan serin bir soluk geldi.']]]]}),
  ch('Shout your name','Adını haykır',{odds:[[.5,{night:4},[['A','It shouted back a different one. Tan.','Başka bir ad geri bağırdı. Tan.']]],[.5,{max:8},[['A','It said my name back, gently.','Adımı geri söyledi. Yumuşacık.']]]]}),
  ch('Drink','İç',{odds:[[.6,{heal:.45},[['A','Cold and sweet.','Soğuk ve tatlı.']]],[.4,{hurt:.15,dmg:8},[['A','It burns. My arms feel enormous.','Yakıyor. Kollarım kocaman oldu sanki.']]]]})]);

ev('nailer',[0,3],'nailer','#8a8a9a','The nail seller','Çivici',
 [['V','Iron from the old gate. The first one. Do not ask.','Eski kapının demiri. İlk kapının. Sorma.']],
 [ch('Buy a bundle','Bir tutam al',{cost:{coin:60},e:{nail:2},a:[['V','Point them away from family.','Ucunu akrabaya tutma.']]}),
  ch('Trade blood for a key','Kana karşılık anahtar',{cost:{hp:.2},e:{key:1},a:[['V','Every lock was hungry once.','Her kilit bir zamanlar açtı.']]}),
  ch('Ask about the old gate','Eski kapıyı sor',{e:{night:2},a:[['V','It had no lock. It only needed someone who stayed.','Kilidi yoktu. Başında duran biri yeterdi.']]})]);

ev('hand',[1],'hand','#6a8a4a','The hand of roots','Kök el',
 [['A','A hand of roots, palm up. Waiting.','Kökten bir el. Avucu açık, bekliyor.']],
 [ch('Shake it','Tokalaş',{odds:[[.7,{max:22},[['A','It squeezed, once, like an old friend.','Eski dost gibi bir kere sıktı.']]],[.3,{hurt:.2,night:6},[['A','It did not want to let go.','Bırakmak istemedi.']]]]}),
  ch('Put coin in it','Avucuna akçe koy',{cost:{coin:45},e:{boon:1},a:[['A','The fingers closed. Something bloomed.','Parmaklar kapandı. Bir şey çiçek açtı.']]})]);

ev('archer',[0,2],'archer','#c85a3a','The archer with one arrow','Tek oklu okçu',
 [['V','One arrow left. I have been saving it.','Bir okum kaldı. Saklıyorum.'],['V','For something worth it. Are you?','Değer bir şeye. Sen değer misin?']],
 [ch('Say yes','Değerim de',{odds:[[.55,{dmg:10},[['V','Then I shoot beside you, not at you.','O zaman sana değil, senin yanında atarım.']]],[.45,{hurt:.18,night:5},[['V','Good. Then it was not wasted.','İyi. Ok boşa gitmedi.']]]]}),
  ch('Say keep saving it','Saklamaya devam et de',{e:{coin:50},a:[['V','Nobody ever said that. Here, for the advice.','Bunu diyen olmamıştı. Al, akıl parası.']]})]);

ev('saw2',ALL,'nine','#ffc8d8','Someone who was waiting','Yolda bekleyen biri',
 [['V','You asked the reaper about her.','Orakçıya onu sormuşsun.'],['A','Word travels.','Laf çabuk yayılıyor.'],['V','Down here it has nowhere else to go.','Burada gidecek başka yeri yok.']],
 [ch('Take what she left','Bıraktığını al',{e:{max:25,bead:1},a:[['V','A thread. She said you would pretend not to want it.','Bir ip. İstemiyormuş gibi yapacağını söyledi.']]}),
  ch('Ask why she stopped on the stairs','Merdivende neden durduğunu sor',{e:{boon:1,bonus:2},a:[['V','She was counting doors. To remember which was yours.','Kapıları sayıyordu. Seninkini unutmamak için.']]})],{need:'saw',once:1,first:1});

function pickEvent(reg){const r=G.run;SV.evf=SV.evf||{};SV.evn=SV.evn||{};r.evs=r.evs||[];
 let l=EV.filter(e=>e.reg.includes(reg)&&!r.evs.includes(e.id)&&(!e.need||SV.evf[e.need])&&!(e.once&&SV.evf['done_'+e.id]));
 if(!l.length)l=EV.filter(e=>!e.need&&!e.once);
 const f=l.filter(e=>e.first);if(f.length)return f[0].id;
 const least=Math.min(...l.map(e=>SV.evn[e.id]||0));return pick(l.filter(e=>(SV.evn[e.id]||0)===least)).id}
const evById=id=>EV.find(e=>e.id===id)||EV[0];
const evLine=(E,l)=>l[0]==='V'?{n:E.n,c:E.c,s:[l[1],l[2]],face:E.m?[E.m,E.c]:null}:l;

function evApply(e){const r=G.run,p=G.p,got=[];
 const add=(ic,v)=>got.push(`${svg(ic)} ${v>0?'+':''}${v}`);
 if(e.coin){const v=e.coin<0?-Math.min(r.coin,-e.coin):e.coin;r.coin+=v;add('coin',v);Snd.play('coin')}
 if(e.hurt){const v=Math.round(p.max*e.hurt);p.hp=max(1,p.hp-v);add('heart',-v)}
 if(e.max){r.extraHp+=e.max;calcMods();heal(e.max,true);add('bowl',e.max)}
 if(e.heal){const v=Math.round(p.max*e.heal);heal(v,true);add('heart',v)}
 for(const k of['night','nail','key','bead'])if(e[k]){SV[k]+=e[k];add(k,e[k])}
 if(e.dmg){r.evDmg=(r.evDmg||0)+e.dmg;calcMods();got.push(`${svg('sabre')} ${e.dmg>0?'+':'-'}%${Math.abs(e.dmg)}`)}
 if(e.rr){r.rerolls+=e.rr;add('dice',e.rr)}
 if(e.rev){r.revives+=e.rev;add('spring',e.rev)}
 if(e.flag){SV.evf=SV.evf||{};SV.evf[e.flag]=1}
 store();if(got.length)UI.toast(got.join(' '))}

const costText=c=>!c?'':c.coin?`${svg('coin')} ${c.coin}`:`${svg('heart')} %${Math.round(c.hp*100)}`;
function roadEvent(cur){if(cur.taken||G.busy)return;const E=evById(cur.ev);G.busy=true;In.atk=false;
 const finish=()=>{cur.taken=1;G.busy=false;G.spots.length=0;saveRun();UI.hud()};
 const fight=()=>{cur.taken=1;cur.done=false;cur.type='elite';cur.reward='skull';G.cleared=false;G.spots.length=0;G.npcs.length=0;G.hurtHall=false;Snd.heat=1;planWaves(cur);G.waveT=.9;G.busy=false;Snd.play('roar');saveRun();UI.hud()};
 const take=o=>{UI.close();const r=G.run;
  if(o.cost){if(o.cost.coin)r.coin-=o.cost.coin;if(o.cost.hp)G.p.hp=max(1,G.p.hp-G.p.max*o.cost.hp)}
  let e=o.e||{},a=o.a;if(o.odds){let x=Math.random(),i=0;while(i<o.odds.length-1&&(x-=o.odds[i][0])>0)i++;e=o.odds[i][1];a=o.odds[i][2]}
  SV.evn=SV.evn||{};SV.evf=SV.evf||{};r.evs=r.evs||[];SV.evn[E.id]=(SV.evn[E.id]||0)+1;if(E.once)SV.evf['done_'+E.id]=1;r.evs.push(E.id);cur.taken=1;tally('road');qProg('road');
  const then=()=>{evApply(e);UI.hud();if(e.fight)return fight();
   if(e.boon){offerGift(pick(GKEYS),finish,e.bonus||0);return}
   if(e.up){const l=upList();if(l.length){UI.upgrade(l,id=>{r.boons[id].lv++;calcMods();Snd.play('gift');finish()});return}SV.night+=3;store();UI.toast(`${svg('night')} +3`)}
   finish()};
  a&&a.length?UI.dialog(a.map(l=>evLine(E,l)),then):then()};
 const choose=()=>{const r=G.run,no=o=>o.cost&&(o.cost.coin&&r.coin<o.cost.coin||o.cost.hp&&G.p.hp<=G.p.max*o.cost.hp+1);
  UI.open(`<h2 style="color:${E.c}">${svg('dice')} ${L(E.n)}</h2><p class="say">${svg('coin')} ${r.coin} · ${svg('heart')} ${Math.ceil(G.p.hp)}/${G.p.max}</p>${E.ch.map((o,i)=>`<button class="boon" data-a="${i}" style="--g:${E.c}" ${no(o)?'disabled':''}>${svg('talk')}<span><b>${L(o.t)}</b></span><q>${costText(o.cost)}</q></button>`).join('')}`,i=>take(E.ch[+i]),{cls:'low'});
  if(E.ch.every(no)){UI.close();finish()}};
 UI.dialog(E.say.map(l=>evLine(E,l)),choose)}

// ---------------- errands: three for each of the household, one at a time
// k: lord(reg) | kill(foe) | find(reg) | clean | champ | road | gifts | spend | dawn
const q=(k,n,en,tr,ask,turn,rw,x={})=>({k,n,name:[en,tr],ask,turn,rw,...x});
const QUEST={
 E:[q('lord',1,'Fell the Red Mother again','Al Karısı’nı yine devir',[['E','The Red Mother has been singing under my floor.','Al Karısı döşememin altında ninni söylüyor.'],['A','You want me to do your errand?','İşini bana mı yaptıracaksın?'],['E','You are going that way with a blade. Quiet her.','Zaten elinde kılıçla o yöne gidiyorsun. Sustur.']],[['E','Silence. I had forgotten the sound.','Sessizlik. Sesini unutmuşum.'],['E','Your mother’s cradle ribbon. Keep it under your armour.','Annenin beşiğine bağladığı al. Zırhının altında taşı.']],{hp:12},{reg:0}),
    q('clean',4,'Clear 4 halls without a scratch','4 salonu çiziksiz geç',[['E','You bleed on my stairs. The servants complain.','Merdivenlerimde kan bırakıyorsun. Hizmetkârlar söyleniyor.'],['A','I will bleed neatly.','Düzgün kanarım.'],['E','Do not bleed. Four halls. Show me.','Kanama. Dört salon. Göster bana.']],[['E','Clean work.','Temiz iş.'],['E','That is the most I say. Write it down, Suna.','Bundan fazlasını demem. Yaz bunu Suna.']],{rr:1}),
    q('find',4,'Four seals from the Night Court','Gece Divanı’ndan dört mühür',[['E','My court seals things in my name without asking.','Divanım adıma sormadan mühür basıyor.'],['A','You want the seals back.','Mühürleri geri istiyorsun.'],['E','I want to know what I have been agreeing to.','Neye evet demişim, onu bilmek istiyorum.']],[['E','“The heir may be stopped at any stair.”','“Vâris her basamakta durdurulabilir.”'],['A','Did you agree to that?','Buna evet mi dedin?'],['E','I did not read it. I am unagreeing.','Okumamışım. Geri alıyorum.']],{dmg:6},{reg:3})],
 K:[q('kill',20,'Put down 20 restless dead','20 huzursuz ölü devir',[['K','The little dead. Twenty. Count aloud.','Ufak ölüler. Yirmi tane. Yüksek sesle say.'],['A','Why aloud?','Niye yüksek sesle?'],['K','So you learn to breathe while fighting.','Dövüşürken soluk almayı öğren diye.']],[['K','Twenty. You skipped seventeen.','Yirmi. On yediyi atladın.'],['K','Here. Nails. For the anvil.','Al. Kazık. Örs için.']],{nail:3},{foe:'kormos'}),
    q('champ',2,'Fell 2 champions','2 yiğit başı devir',[['K','Every region has one who thinks he is me.','Her diyarda kendini ben sanan biri var.'],['A','Are any of them?','Olan var mı?'],['K','Go and correct two of them.','Git ikisinin yanlışını düzelt.']],[['K','Good. Now they know.','İyi. Artık biliyorlar.'],['K','Shoulder down, like this. Keep it.','Omzunu indir, böyle. Unutma.']],{dmg:6}),
    q('lord',1,'Fell a lord with the spear','Kargıyla bir bey devir',[['K','Her spear is on the rack. You know whose.','Onun kargısı askıda. Kimin olduğunu biliyorsun.'],['A','Mother’s.','Annemin.'],['K','Take it up. Bring down something large with it.','Eline al. Onunla iri bir şey devir.']],[['K','You held it badly too.','Sen de fena tuttun.'],['K','...It was good to see it move.','...Onu yeniden savrulurken görmek iyi geldi.'],['K','Her wrist guard. Yours.','Onun bilekliği. Senin artık.']],{hp:12,dmg:3},{wp:'spear'})],
 S:[q('road',3,'Speak with 3 on the stairs','Merdivende 3 kişiyle konuş',[['S','My ledger is all names and no people.','Defterim isim dolu, insan yok.'],['A','Go and meet some.','Çık tanış.'],['S','Absolutely not. You go and tell me.','Asla. Sen git, bana anlat.']],[['S','A toad with manners. I have ruled a column.','Terbiyeli bir kurbağa. Sütun açtım.'],['S','Take my spare reed. It changes a word, once.','Yedek kamışımı al. Bir sözü değiştirir.']],{rr:1}),
    q('gifts',8,'Hold 8 gifts in one climb','Bir tırmanışta 8 armağan taşı',[['S','No one has tested how much the gods can pile on you.','Tanrılar üstüne ne kadar yığabilir, deneyen olmadı.'],['A','You mean to find out.','Sen de merak ediyorsun.'],['S','From this chair, yes.','Bu sandalyeden, evet.']],[['S','Eight. And you still walk straight.','Sekiz. Hâlâ dik yürüyorsun.'],['S','Two beads, from the back of the drawer.','Çekmecenin dibinden iki boncuk.']],{bead:2}),
    q('find',5,'Five torn pages','Beş kopuk sayfa',[['S','The eldest volume lost five leaves on the stairs.','En eski cildin beş yaprağı merdivende düştü.'],['A','What is on them?','Ne yazıyor?'],['S','The night the gate was made. I want it whole.','Kapının yapıldığı gece. Eksiksiz istiyorum.']],[['S','“He built it at dusk and wept at the hinge.”','“Akşam vakti yaptı, menteşede ağladı.”'],['A','Do not show him.','Ona gösterme.'],['S','I was going to bind it in red.','Al ciltle kaplayacaktım.'],['S','Your finder’s fee. It is mostly coin.','Bulma payın. Çoğu akçe.']],{coin:60},{reg:-1})],
 T:[q('find',3,'Three marsh onions','Üç bataklık soğanı',[['T','Onion. Marsh onion. My pot is sad.','Soğan. Bataklık soğanı. Tencerem kederli.'],['A','You have a whole cellar.','Koca bir kilerin var.'],['T','Cellar onions are cowards. Marsh ones fight back.','Kiler soğanı korkaktır. Bataklığınki direnir.']],[['T','Smell that. That is a soup with opinions.','Kokla. Bu çorbanın bir fikri var.'],['T','Eat. You are bigger now.','Ye. Bak büyüdün.']],{hp:15},{reg:1}),
    q('find',3,'Three lumps of steppe salt','Üç topak bozkır tuzu',[['T','Salt. The yellow kind. From the grass sea.','Tuz. Sarısından. Ot denizinden.'],['A','Because she taught you.','Annem öğretti diye.'],['T','...Three lumps. Go.','...Üç topak. Git.']],[['T','That is it. That is the taste.','Bu. İşte o tat.'],['T','I will put a flask in your belt. Sip between halls.','Kuşağına bir matara koyacağım. Salon aralarında yudumla.']],{regen:3},{reg:2}),
    q('find',2,'Two night peppers','İki gece biberi',[['T','For the longest night, I need the black pepper.','En uzun gece için kara biber lazım.'],['A','His soup.','Onun çorbası.'],['T','Grows only in his own court. Do not tell him why.','Yalnız onun divanında biter. Niye diye söyleme.']],[['T','He will cough, and pretend it is the smoke.','Öksürecek, dumandan sanacak.'],['T','First bowl is yours. Rules of the cook.','İlk tas senin. Aşçı töresi.']],{hp:15},{reg:3})],
 M:[q('spend',200,'Spend 200 coin at my stall','Tezgâhımda 200 akçe harca',[['M','Friendship is a ledger, and yours is thin.','Dostluk bir hesaptır, seninki cılız.'],['A','You want me to shop.','Alışveriş yap diyorsun.'],['M','Vigorously.','Gayretle.']],[['M','A valued customer. I feel almost warm.','Kıymetli müşteri. İçim ısındı sayılır.'],['M','Friend price. Do not tell the other friends.','Dost fiyatı. Öteki dostlara söyleme.']],{disc:10}),
    q('find',4,'Four shiny buttons','Dört parlak düğme',[['M','Buttons. Brass. Lords lose them when they fall down.','Düğme. Pirinç. Beyler yere düşünce saçılır.'],['A','Or when I knock them down.','Ya da ben düşürünce.'],['M','Same thing, better story.','Aynı şey, hikâyesi daha iyi.']],[['M','Look at them. Look how useless.','Şunlara bak. Ne kadar işe yaramaz.'],['M','A small purse for every climb. Interest free. Ish.','Her tırmanışa ufak bir kese. Faizsiz. Sayılır.']],{coin:40},{reg:-1}),
    q('kill',8,'Chase off 8 hawks','8 atmacayı kov',[['M','The hawks. They eat birds. I am a bird.','Atmacalar. Kuş yerler. Ben kuşum.'],['A','You noticed.','Fark etmişsin.'],['M','Eight fewer would be a fine start.','Sekiz eksik olsa güzel bir başlangıç olur.']],[['M','The sky is so roomy. I could cry.','Gök ne ferahmış. Ağlayacağım.'],['M','Take the good feather. Not the spare.','İyi tüyü al. Yedeği değil.']],{night:10,rr:1},{foe:'hawk'})],
 N:[q('find',3,'Three lengths of red thread','Üç kulaç al ip',[['N','The wool is running short. It catches on the stairs.','Yün tükeniyor. Merdivende takılıp kalıyor.'],['A','Her wool?','Onun yünü mü?'],['N','Who else drops red things down there?','Aşağıya al şeyleri başka kim düşürür?']],[['N','Good. Now there is colour for a week of mornings.','İyi. Bir haftalık sabaha renk çıktı.'],['N','Wrist. Hold still.','Bileğin. Kıpırdama.']],{hp:10},{reg:0}),
    q('find',3,'Three hollow reeds','Üç içi boş kamış',[['N','Her spindle cracked. A reed from the weeping water will do.','Kirmeni çatladı. Ağlayan sudan bir kamış iş görür.']],[['N','She will know who fetched it. She will notice the knots.','Kimin getirdiğini bilecek. Düğümlerden anlar.']],{dmg:5},{reg:1}),
    q('dawn',1,'Sit by one more morning','Bir sabah daha otur',[['N','She lifted it crooked yesterday. She was looking for you.','Dün sabahı yamuk kaldırdı. Gözü seni arıyordu.'],['A','Then I will not be late.','O zaman geç kalmam.']],[['N','Straight as a rule, today.','Bugün cetvel gibi dümdüzdü.'],['N','Have these. She has no use for them up there.','Bunlar senin. Yukarıda işine yaramaz.']],{bead:3,key:1})]};
const QGATE={E:[1,0],K:[1,0],S:[2,0],T:[1,0],M:[2,0],N:[0,2]};// climbs, escapes needed
const qOf=m=>{SV.q=SV.q||{};return SV.q[m]=SV.q[m]||{i:0,on:0,have:0}};
const qStep=m=>QUEST[m][qOf(m).i];
const qReady=m=>{const s=qOf(m),st=qStep(m);return!!(st&&s.on&&s.have>=st.n)};
const qOpen=m=>{const s=qOf(m),g=QGATE[m];return!s.on&&!!qStep(m)&&SV.runs>=g[0]&&SV.wins>=g[1]};
function qProg(k,x,n=1){for(const m in QUEST){const s=qOf(m),st=qStep(m);if(!s.on||!st||st.k!==k||s.have>=st.n)continue;
  if(k==='lord'&&(st.reg!=null&&st.reg!==x||st.wp&&st.wp!==G.p.w))continue;if(k==='kill'&&st.foe!==x)continue;
  s.have=Math.min(st.n,k==='gifts'?Math.max(s.have,x):s.have+n);store();
  if(k!=='spend'&&k!=='kill'||s.have>=st.n)UI.toast(`${svg(s.have>=st.n?'check':'book')} ${L(WHO[m].n)}: ${L(st.name)} ${s.have}/${st.n}`)}}
// after a hall: things that can be picked up there
function qFind(reg){for(const m in QUEST){const s=qOf(m),st=qStep(m);if(!s.on||!st||st.k!=='find'||s.have>=st.n)continue;if(st.reg>=0&&st.reg!==reg)continue;if(Math.random()<(st.reg<0?.4:.6)){s.have++;store();UI.toast(`${svg(s.have>=st.n?'check':'star')} ${L(st.name)} ${s.have}/${st.n}`)}}}
const RWTXT={hp:['+{v} life for good','Kalıcı +{v} can'],dmg:['+{v}% damage for good','Kalıcı +%{v} hasar'],rr:['+{v} gift reroll every climb','Her tırmanışta +{v} armağan yenileme'],coin:['+{v} coin at the start of a climb','Tırmanış başında +{v} akçe'],disc:['{v}% cheaper wares','Tezgâhta %{v} indirim'],regen:['heal {v} on entering a hall','Salona girince +{v} can'],nail:['+{v} iron nails','+{v} demir kazık'],bead:['+{v} beads','+{v} boncuk'],night:['+{v} night shards','+{v} gece taşı'],key:['+{v} gold key','+{v} altın anahtar']};
const rwText=rw=>Object.keys(rw).map(k=>L(RWTXT[k]).replace('{v}',rw[k])).join(' · ');
// returns true when the errand has something to say
function qTalk(m,when,end){const s=qOf(m),st=qStep(m);
 if(when==='turn'){if(!qReady(m))return false;UI.dialog(st.turn,()=>{s.i++;s.on=0;s.have=0;SV.qb=SV.qb||{};for(const k in st.rw){if(k==='nail'||k==='bead'||k==='night'||k==='key')SV[k]+=st.rw[k];else SV.qb[k]=(SV.qb[k]||0)+st.rw[k]}tally('errand');store();Snd.play('gift');UI.toast(`${svg('heart')} ${rwText(st.rw)}`);end()});return true}
 if(when==='offer'){if(!qOpen(m))return false;UI.dialog(st.ask,()=>{s.on=1;s.have=0;store();UI.toast(`${svg('book')} ${L(st.name)}`);end()});return true}
 if(when==='remind'){if(!s.on||!st)return false;UI.dialog([[m,`${st.name[0]}. ${s.have} of ${st.n}.`,`${st.name[1]}. ${st.n} üzerinden ${s.have}.`]],end);return true}
 return false}
function questLedger(){const all=Object.keys(QUEST),done=all.reduce((a,m)=>a+qOf(m).i,0),total=all.reduce((a,m)=>a+QUEST[m].length,0);
 return`<details><summary>${svg('talk')} ${t('Errands of the house','Ev halkının işleri')} ${done}/${total}</summary>${all.map(m=>{const s=qOf(m),st=qStep(m);return`<p><b>${L(WHO[m].n)}</b> <i>${!st?t('all done','hepsi tamam'):s.on?`${L(st.name)} · ${s.have}/${st.n} · ${rwText(st.rw)}`:t('nothing asked yet','henüz bir şey istemedi')}</i></p>`}).join('')}</details>`}
pro('road','Hear 15 travellers out','15 yolcuyu dinle',cnt('road'),15,'night',10);pro('errand','Run 9 errands for the house','Eve 9 iş gör',cnt('errand'),9,'bead',4);pro('errand2','Run every errand','Bütün işleri bitir',cnt('errand'),18,'key',3);
