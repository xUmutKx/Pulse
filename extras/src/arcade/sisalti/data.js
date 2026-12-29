/* Under the Fog: gear, stores, people, weather. */
/* gear: kind, shape, price, what it does, what it costs to learn (cogs), name, note */
const GEAR={
 eng1:{k:'eng',s:SHP.b,p:60,v:7,n:['Kettle engine','Çaydanlık motor'],d:['It came with the boat. So did the noise.','Tekneyle geldi. Gürültüsü de.']},
 eng2:{k:'eng',s:SHP.f,p:400,v:10.5,n:['Twin-pot engine','İki silindirli motor'],d:['Pulls evenly and drinks little.','Düzgün çeker, az içer.']},
 eng3:{k:'eng',s:SHP.h,p:1120,v:14,c:5,n:['Harbour diesel','Liman dizeli'],d:['Out of a tug that has no more use for it.','Artık ona ihtiyacı olmayan bir römorkörden.']},
 eng4:{k:'eng',s:SHP.f,p:2120,v:15.5,c:9,n:['Compact turbine','Küçük türbin'],d:['Small, bad-tempered, quick.','Küçük, huysuz, hızlı.']},
 eng5:{k:'eng',s:SHP.n,p:3750,v:21,c:14,n:['Bellows engine','Körük motoru'],d:['Agop’s work. It breathes in when you let go.','Agop’un işi. Elini çekince içine nefes çeker.']},
 rod1:{k:'rod',s:SHP.b,p:40,h:{shore:1,open:.65},n:['Willow rod','Söğüt olta'],d:['Bends before it breaks.','Kırılmadan önce eğilir.']},
 rod2:{k:'rod',s:SHP.c,p:190,h:{open:1.15,shore:1.1},n:['Long line','Uzun olta'],d:['For what swims past and does not stop.','Durmadan geçip gidenler için.']},
 rod3:{k:'rod',s:SHP.d,p:420,h:{deep:1,open:.9},n:['Deep reel','Derin makara'],d:['Two hundred fathoms of patience.','İki yüz kulaç sabır.']},
 rod4:{k:'rod',s:SHP.c,p:240,h:{fen:1.1,shore:1.2},n:['Reed pole','Saz kamışı'],d:['Slips between stems.','Sapların arasından süzülür.']},
 rod5:{k:'rod',s:SHP.c,p:650,c:3,h:{vent:1.1,shore:1.2},n:['Ash line','Kül oltası'],d:['Wire and glass. It does not burn.','Tel ve cam. Yanmaz.']},
 rod6:{k:'rod',s:SHP.b,p:700,c:3,h:{ice:1.1},n:['Ice line','Buz oltası'],d:['Short, stiff, kept dry.','Kısa, sert, kuru tutulur.']},
 rod7:{k:'rod',s:SHP.h,p:1880,c:8,h:{abyss:1,deep:1.4},n:['Abyss winder','Uçurum çıkrığı'],d:['When it stops, there is still line.','Durduğunda hâlâ misina vardır.']},
 rod8:{k:'rod',s:SHP.f,p:1620,c:7,h:{shore:1.6,open:1.6,deep:1.3,fen:1.2},n:['Twin rig','Çift takım'],d:['Two hooks, one hope.','İki iğne, bir umut.']},
 lamp1:{k:'lamp',s:SHP.a,p:30,r:46,g:1,n:['Bow lamp','Baş lambası'],d:['Shows you the water. Shows the water you.','Sana suyu gösterir. Suya da seni.']},
 lamp2:{k:'lamp',s:SHP.b,p:260,r:64,g:1.7,n:['Mirror lamp','Aynalı lamba'],d:['Twice the reach, twice the company.','İki kat uzağa, iki kat ziyaretçi.']},
 lamp3:{k:'lamp',s:SHP.f,p:1250,c:7,r:90,g:2.6,n:['Lighthouse lens','Fener merceği'],d:['Nevzat’s spare. Heavy, and holy.','Nevzat’ın yedeği. Ağır ve kutsal.']},
 lamp4:{k:'lamp',s:SHP.b,p:1500,c:8,r:72,g:2,cold:1,n:['Cold lamp','Soğuk lamba'],d:['A blue light that the hunters do not care for.','Avcıların umursamadığı mavi bir ışık.']},
 net1:{k:'net',s:SHP.c,p:210,v:.55,h:['shore','open'],n:['Hand trawl','El trolü'],d:['Works while you steer.','Sen dümendeyken çalışır.']},
 net2:{k:'net',s:SHP.h,p:1100,c:5,v:1,h:['shore','open','deep','fen'],n:['Otter trawl','Kapılı trol'],d:['Takes everything, asks nothing.','Her şeyi alır, hiçbir şey sormaz.']},
 net3:{k:'net',s:SHP.f,p:2000,c:9,v:1,h:['shore','open','deep','fen','vent','ice'],n:['Salt-silk trawl','Tuz ipeği trol'],d:['Woven in Reedham by people who were asleep.','Sazköy’de uyuyan insanlarca dokundu.']},
 winch1:{k:'winch',s:SHP.a,p:50,v:1,n:['Hand winch','El vinci'],d:['Brings up what others have finished with.','Başkalarının işi bitenleri yukarı çeker.']},
 winch2:{k:'winch',s:SHP.b,p:800,c:5,v:1.6,n:['Geared winch','Dişli vinç'],d:['One more piece out of every wreck.','Her batıktan bir parça fazla.']},
 ice1:{k:'ice',s:SHP.b,p:380,c:2,n:['Ice chest','Buz sandığı'],d:['The catch keeps three times as long.','Av üç kat uzun dayanır.']},
 plate1:{k:'plate',s:SHP.b,p:520,c:3,v:.35,n:['Bow plate','Baş zırhı'],d:['One blow in three is only a sound.','Üç darbeden biri yalnız bir ses olur.']},
 heat1:{k:'heat',s:SHP.a,p:260,c:2,n:['Deck stove','Güverte sobası'],d:['Keeps ice off the ropes.','Halatları buzdan korur.']},
 cut1:{k:'cut',s:SHP.a,p:180,c:2,n:['Weed knife','Ot bıçağı'],d:['Sits before the screw and is never clean.','Pervanenin önünde durur, hiç temiz olmaz.']},
 ear1:{k:'ear',s:SHP.a,p:480,c:3,n:['Echo ear','Yankı kulağı'],d:['Hears shoals. Now and then it hears more.','Sürüleri duyar. Arada başka şeyler de.']},
 horn1:{k:'horn',s:SHP.a,p:580,c:5,n:['Fog horn','Sis düdüğü'],d:['One long note. Some things dislike it.','Uzun tek bir ses. Bazı şeyler hoşlanmaz.']}};
const SOLD={kandil:['eng2','eng3','rod2','rod3','rod8','lamp2','lamp3','net1','net2','winch2','ice1','plate1','horn1'],saz:['rod4','eng2','cut1','net1','net3','ear1','ice1','lamp2'],tas:['rod3','rod2','eng3','plate1','winch2','lamp2','ear1'],koruk:['rod5','eng4','eng5','plate1','winch2','lamp4','horn1'],akdip:['rod6','rod7','heat1','lamp4','eng4','ice1','net3']};
const LEARN=Object.keys(GEAR).filter(k=>GEAR[k].c);
/* everything else that takes room */
const ITEMS={
 plank:{k:'m',s:SHP.c,p:14,n:['Plank','Kalas'],d:['Oak, soaked, still good.','Meşe, ıslak, hâlâ sağlam.']},
 iron:{k:'m',s:SHP.b,p:20,n:['Iron','Demir'],d:['Ribs of something bigger than us.','Bizden büyük bir şeyin kaburgaları.']},
 cloth:{k:'m',s:SHP.f,p:26,n:['Sailcloth','Yelken bezi'],d:['Rolled wet. Smells of a different sea.','Islak sarılmış. Başka bir deniz kokuyor.']},
 brass:{k:'m',s:SHP.a,p:45,n:['Bell brass','Çan pirinci'],d:['Warm when it should not be.','Olmaması gerektiği kadar sıcak.']},
 patch:{k:'c',s:SHP.a,p:35,buy:1,n:['Tarred patch','Katranlı yama'],d:['Closes one hole at sea.','Denizde bir deliği kapatır.']},
 tonic:{k:'c',s:SHP.a,p:45,buy:1,n:['Sage tonic','Ada çayı şurubu'],d:['Steadies the hand and the eye.','Eli de gözü de sakinleştirir.']},
 chum:{k:'c',s:SHP.a,p:30,buy:1,n:['Bait bucket','Yem kovası'],d:['Wakes a tired fishing ground.','Yorgun bir av yerini uyandırır.']},
 pot1:{k:'c',s:SHP.f,p:55,buy:1,v:4,n:['Crab pot','Yengeç sepeti'],d:['Left for a day, asks for no company.','Bir gün bırakılır, yalnızlıktan yakınmaz.']},
 ring:{k:'t',s:SHP.a,p:48,n:['Wedding ring','Nikâh yüzüğü'],d:['A date inside. The year has not come yet.','İçinde bir tarih var. O yıl daha gelmedi.']},
 cup:{k:'t',s:SHP.a,p:30,n:['Coffee cup','Kahve fincanı'],d:['The grounds are still in it. Do not look.','Telvesi hâlâ içinde. Bakma.']},
 clock:{k:'t',s:SHP.b,p:70,n:['Ship’s clock','Gemi saati'],d:['Stopped at 03:12, like the others.','Ötekiler gibi 03.12’de durmuş.']},
 spoons:{k:'t',s:SHP.b,p:42,n:['Tied spoons','Bağlı kaşıklar'],d:['Eleven, wrapped in a child’s sock.','On bir tane, bir çocuk çorabına sarılı.']},
 mirror:{k:'t',s:SHP.f,p:110,n:['Dark mirror','Kararmış ayna'],d:['Slow. You are still coming into it.','Yavaş. Görüntün hâlâ geliyor.']},
 doll:{k:'t',s:SHP.b,p:36,n:['Cloth doll','Bez bebek'],d:['Sewn mouth. It was sewn afterwards.','Ağzı dikili. Sonradan dikilmiş.']},
 box:{k:'t',s:SHP.d,p:130,n:['Music box','Müzik kutusu'],d:['Three notes. The fourth is in your head already.','Üç nota. Dördüncüsü çoktan kafanda.']},
 idol:{k:'t',s:SHP.g,p:210,n:['Small gold saint','Küçük altın ermiş'],d:['He has fish hands.','Elleri balık eli.']},
 // things the story carries
 mailbag:{k:'q',s:SHP.b,p:0,n:['Drowned mailbag','Boğulmuş posta çuvalı'],d:['Dry inside.','İçi kuru.']},
 records:{k:'q',s:SHP.b,p:0,n:['Clinic records','Sağlık evi kayıtları'],d:['One page has been read more than the others.','Bir sayfası ötekilerden çok okunmuş.']},
 ledger:{k:'q',s:SHP.b,p:0,n:['The council’s ledger','Meclisin defteri'],d:['Two columns: tons, names.','İki sütun: ton, isim.']},
 mould:{k:'q',s:SHP.f,p:0,n:['Half of a bell mould','Çan kalıbının yarısı'],d:['Fingerprints in the clay, small ones.','Kilinde parmak izleri var, küçük.']},
 valve:{k:'q',s:SHP.a,p:0,n:['Radio valve','Radyo lambası'],d:['Glows when no wire touches it.','Tel değmeden ışıyor.']},
 noteh:{k:'q',s:SHP.a,p:0,n:['Hâle’s letter','Hâle’nin mektubu'],d:['Sealed twice.','İki kez mühürlenmiş.']},
 oil:{k:'q',s:SHP.a,p:0,n:['Can of lamp oil','Bir teneke fener yağı'],d:['For Nevzat.','Nevzat’a.']},
 toy:{k:'q',s:SHP.a,p:0,n:['Tin boat','Teneke tekne'],d:['Painted Swallow on its bow.','Burnunda Kırlangıç yazıyor.']},
 kit:{k:'q',s:SHP.b,p:0,n:['Doctor’s parcel','Doktorun paketi'],d:['Do not shake.','Sallama.']},
 stonec:{k:'q',s:SHP.f,p:0,n:['A carved stone','Oyulmuş taş'],d:['One name, no dates.','Bir isim, tarihsiz.']},
 tape:{k:'q',s:SHP.a,p:0,n:['A wire recording','Tel kaydı'],d:['Nineteen seconds.','On dokuz saniye.']},
 bellk:{k:'q',s:SHP.b,p:0,n:['Little bell','Küçük çan'],d:['Agop’s first. It rings flat.','Agop’un ilk çanı. Pes çalıyor.']},
 tea:{k:'q',s:SHP.a,p:0,n:['Tin of sage','Bir kutu ada çayı'],d:['Picked with the left hand.','Sol elle toplanmış.']},
 lens:{k:'q',s:SHP.b,p:0,n:['Cracked lens','Çatlak mercek'],d:['Everything in it is a day old.','İçindeki her şey bir gün eski.']},
 anchor:{k:'q',s:SHP.p,p:0,n:['Family anchor','Aile çapası'],d:['Rope cut from below.','Halatı alttan kesilmiş.']},
 book:{k:'q',s:SHP.b,p:0,n:['A diver’s logbook','Dalgıcın defteri'],d:['Kerem’s hand. The last page is wet.','Kerem’in yazısı. Son sayfası ıslak.']},
 tongue:{k:'q',s:SHP.b,p:0,n:['The Tongue','Dil'],d:['A bell’s clapper. It hums when you are not listening.','Bir çanın dili. Sen dinlemezken mırıldanır.']}};
const DEF=id=>FI[id]?{k:'f',s:FI[id].s,p:FI[id].p,n:FI[id].n,d:FI[id].d}:GEAR[id]?{...GEAR[id],gk:GEAR[id].k,k:'g'}:ITEMS[id];
/* the hold, seen from above: the bow is up */
const HULLS=[
 {n:['Swallow','Kırlangıç'],g:['..xx..','.xxxx.','xxxxxx','xxxxxx','xxxxxx','xxxxxx','.xxxx.'],hp:3},
 {n:['Swallow, lengthened','Uzatılmış Kırlangıç'],g:['..xxx..','.xxxxx.','xxxxxxx','xxxxxxx','xxxxxxx','xxxxxxx','xxxxxxx','.xxxxx.'],hp:4,p:450,m:{plank:4,iron:2}},
 {n:['Swallow, broad','Geniş Kırlangıç'],g:['...xx...','..xxxx..','xxxxxxxx','xxxxxxxx','xxxxxxxx','xxxxxxxx','xxxxxxxx','xxxxxxxx','.xxxxxx.'],hp:5,p:1600,m:{plank:6,iron:4,cloth:2}},
 {n:['Swallow of the deep','Derinin Kırlangıç’ı'],g:['...xxx...','..xxxxx..','xxxxxxxxx','xxxxxxxxx','xxxxxxxxx','xxxxxxxxx','xxxxxxxxx','xxxxxxxxx','xxxxxxxxx','.xxxxxxx.'],hp:6,p:3900,m:{iron:7,cloth:3,brass:3}}];
const COLORS=[['Rust red','Pas kırmızısı'],['Teal','Çamurcun'],['Moss','Yosun'],['Ink','Mürekkep'],['Ochre','Aşı sarısı'],['Plum','Erik']];
const POWERS=[
 {id:'gust',n:['Breath','Nefes'],d:['The boat runs three times as fast for eight seconds.','Tekne sekiz saniye üç kat hızlı koşar.'],c:['A fish in the hold rots.','Ambardaki bir balık çürür.'],cd:30},
 {id:'hush',n:['Hush','Sus'],d:['Nothing can find you for twenty seconds.','Yirmi saniye seni hiçbir şey bulamaz.'],c:['The lamp stays dead for a minute.','Lamba bir dakika yanmaz.'],cd:70},
 {id:'fold',n:['Fold','Katla'],d:['You are at the last pier.','Son iskeledesin.'],c:['Six hours are gone. So is some sleep.','Altı saat gider. Biraz da uyku.'],cd:90},
 {id:'swell',n:['Call','Çağrı'],d:['A shoal gathers under the boat, not all of it right.','Teknenin altına bir sürü toplanır, hepsi düzgün değil.'],c:['Dread rises.','Ürperti artar.'],cd:120},
 {id:'toll',n:['Toll','Tok'],d:['One stroke. Whatever is near is thrown back.','Tek vuruş. Yakındaki ne varsa savrulur.'],c:['A seam opens in the hull.','Gövdede bir dikiş açılır.'],cd:45}];
/* people: town, name, trade */
const NPC={
 saliha:{at:'kandil',n:'Saliha',r:['Postmistress','Posta müdiresi']},rifat:{at:'kandil',n:'Rıfat Reis',r:['Harbourmaster','Liman reisi']},meryem:{at:'kandil',n:'Meryem',r:['Shipwright','Tekne ustası']},yunus:{at:'kandil',n:'Yunus',r:['Finds bottles','Şişe toplar']},
 nevzat:{at:'fener',n:'Nevzat',r:['Keeper of the light','Fenerci']},
 cemile:{at:'saz',n:['Dr Cemile','Dr. Cemile'],r:['Physician','Hekim']},hatun:{at:'saz',n:'Hatun Ana',r:['Weaver','Dokumacı']},tahir:{at:'tahir',n:'Tahir',r:['Eel man','Yılan balıkçısı']},
 hale:{at:'tas',n:'Hâle',r:['Stonecutter','Taş ustası']},niko:{at:'tas',n:'Niko',r:['Inn at the stairs','Merdiven hanı']},bedir:{at:'bedir',n:'Bedir',r:['Her brother','Kardeşi']},
 agop:{at:'koruk',n:['Master Agop','Agop Usta'],r:['Bell founder','Çan dökümcüsü']},sureyya:{at:'kul',n:'Süreyya',r:['Keeper of ash','Kül bekçisi']},
 ilgin:{at:'akdip',n:'Ilgın',r:['Radio operator','Telsizci']},boran:{at:'boran',n:['Captain Boran','Boran Kaptan'],r:['Icebound','Buzda kalmış']},
 gulsum:{at:'',n:'Gülsüm',r:['Trades in the odd','Tuhaf alır satar']},kerem:{at:'',n:'Kerem',r:['Your brother','Kardeşin']},me:{at:'',n:['You','Sen'],r:['','']}};
/* what each town pays more for */
const TASTE={kandil:{shore:1.1,open:1.15,pot:1},saz:{fen:1.15,shore:1,vent:1.25,ice:1.3},tas:{deep:1.2,pot:1.2,fen:1.25},koruk:{vent:1.1,deep:1.15,ice:1.35,open:1.1},akdip:{ice:1.1,abyss:1.2,vent:1.35,fen:1.3}};
const WTH={clear:{n:['Clear','Açık'],amp:.8,cloud:.25,fog:.12,rain:0},over:{n:['Overcast','Kapalı'],amp:1.05,cloud:.8,fog:.28,rain:0},rain:{n:['Rain','Yağmur'],amp:1.35,cloud:.95,fog:.35,rain:.7},fog:{n:['Fog','Sis'],amp:.5,cloud:.6,fog:1,rain:0},storm:{n:['Storm','Fırtına'],amp:2.5,cloud:1,fog:.4,rain:1}};
/* small voices that come when dread is high */
const WHISP=[['There was a house here.','Burada bir ev vardı.'],['You left the lamp on in the kitchen.','Mutfakta lambayı açık bıraktın.'],['Do not count the rocks.','Kayaları sayma.'],['He is only asleep.','Yalnızca uyuyor.'],['Row softly over our beds.','Yataklarımızın üstünden yavaş geç.'],['It has your name right this time.','Bu kez adını doğru söyledi.'],['One fish was looking at you.','Balıklardan biri sana bakıyordu.'],['Three twelve.','Üçü on iki geçiyor.'],['Somebody is standing on the bow.','Pruvada biri duruyor.'],['We kept you a chair.','Sana bir sandalye ayırdık.']];
