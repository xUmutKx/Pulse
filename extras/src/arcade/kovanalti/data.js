'use strict';
// Kovan Altı: the words and the numbers. Text is [English, Turkish].
const TR=(typeof navigator!=='undefined'&&(navigator.language||'').toLowerCase().startsWith('tr')),t=(e,r)=>TR?r:e,L=a=>TR?a[1]:a[0];
// region look: sky top, sky bottom, far shapes, near shapes, rock, rock edge, accent
const RG={
 loam:{n:['Rootsoil','Kök Toprağı'],c:['#141a22','#2c333c','#3a4450','#222a34','#0d1015','#8a93a0','#e8b060'],deco:'roots',map:30},
 comb:{n:['The Old Comb','Eski Petek'],c:['#181a20','#353440','#48465a','#2a2a36','#100f14','#b8a480','#ffc050'],deco:'hex',map:20},
 mould:{n:['Mould Gardens','Küf Bahçeleri'],c:['#0e1c20','#23383c','#33504e','#1b2e30','#0a1112','#7fb0a0','#8ef0c0'],deco:'caps',map:50},
 resin:{n:['Resin Road','Reçine Yolu'],c:['#1c1614','#3a2a24','#54382a','#2e201a','#120c0a','#c08a60','#ff9a38'],deco:'drips',map:60},
 cistern:{n:['Rain Cistern','Yağmur Sarnıcı'],c:['#0a1420','#1c3148','#28445e','#162638','#080d14','#70a0c8','#60d8ff'],deco:'pipes',map:80},
 thorn:{n:['Thornwall','Dikenlik'],c:['#1a1220','#35243a','#4c3150','#271a2c','#100a12','#b07898','#ff6a88'],deco:'thorns',map:80},
 winter:{n:['Winter Cluster','Kış Salkımı'],c:['#1a2432','#4a5c74','#6c809a','#36465c','#111824','#d8ecff','#bfe8ff'],deco:'ice',map:90},
 archive:{n:['Leaf Archive','Yaprak Arşivi'],c:['#18160f','#343022','#4a4430','#28241a','#100e09','#c0b080','#f0e090'],deco:'pages',map:90},
 queen:{n:['The Mother Cell','Ana Oda'],c:['#100c1c','#2a2048','#3e2e62','#1e1634','#0a0712','#d0a8f0','#ffd060'],deco:'hex',map:120}};
// creatures: hp, pollen, half width, height
const FOE={crawl:{hp:10,pay:2,w:14,h:16},hop:{hp:14,pay:3,w:12,h:20},gnat:{hp:8,pay:2,w:10,h:16,fly:1},shell:{hp:22,pay:5,w:16,h:20,arm:1},
 guardlet:{hp:24,pay:6,w:12,h:30},spit:{hp:14,pay:4,w:13,h:22},mite:{hp:6,pay:1,w:10,h:11},puffer:{hp:16,pay:4,w:14,h:26,fly:1},
 tar:{hp:20,pay:4,w:17,h:18},charge:{hp:22,pay:6,w:17,h:22},skim:{hp:10,pay:3,w:13,h:12,fly:1},drop:{hp:12,pay:4,w:12,h:18},
 sting:{hp:16,pay:6,w:13,h:20,fly:1},frost:{hp:14,pay:5,w:13,h:20,fly:1},louse:{hp:14,pay:4,w:13,h:14},moth:{hp:10,pay:4,w:15,h:18,fly:1}};
const HARD={loam:1,comb:1,mould:1.3,resin:1.6,cistern:1.9,thorn:2.1,winter:2.4,archive:2.4,queen:2.8};
const BOSSD={
 pill:{n:['The Rolling Keeper','Yuvarlak Bekçi'],hp:150,pay:60,w:30,h:52},
 mole:{n:['Old Spade','Kürek Pençe'],hp:240,pay:100,w:34,h:56},
 drones:{n:['The Three Idlers','Üç Aylak'],hp:260,pay:110,w:22,h:34},
 chandler:{n:['The Wax Chandler','Mumcu Güve'],hp:320,pay:150,w:30,h:66},
 puff:{n:['Grandmother Puffball','Puf Nine'],hp:340,pay:160,w:40,h:66},
 drip:{n:['The Sap Glutton','Özsu Oburu'],hp:390,pay:170,w:42,h:56},
 amber:{n:['Amber Warden','Kehribar Bekçisi'],hp:510,pay:240,w:36,h:64},
 spider:{n:['The Loom Widow','Dokumacı Dul'],hp:510,pay:260,w:36,h:50},
 dragon:{n:['Glass Wing','Camkanat'],hp:580,pay:300,w:40,h:36},
 registrar:{n:['The Registrar','Kayıt Emini'],hp:610,pay:320,w:28,h:74},
 mantis:{n:['Scythe Abbot','Tırpan Başrahip'],hp:680,pay:340,w:30,h:80},
 cluster:{n:['The Unwaking Knot','Uyanmayan Düğüm'],hp:710,pay:360,w:44,h:84},
 guard:{n:['Throne Hornet','Taht Eşekarısı'],hp:730,pay:380,w:28,h:60},
 queen:{n:['The First Mother','İlk Ana'],hp:1020,pay:600,w:44,h:100},
 forget:{n:['The Forgetting','Unutuş'],hp:1190,pay:0,w:48,h:96}};
const GIFTS={dash:{n:['Gust Sash','Yel Kuşağı'],i:'dash'},claw:{n:['Burr Feet','Pıtrak Ayak'],i:'hand'},auger:{n:['Burrow Sting','Delgi İğnesi'],i:'spell1'},wing:{n:['Mended Wing','Onarılmış Kanat'],i:'jump'},veil:{n:['Smoke Cloak','Duman Örtüsü'],i:'memory'}};
// charms: name, slots, what it does, shop price (0: found in the world)
const CHARMS={
 c1:[['Long Sting','Uzun İğne'],1,['The needle reaches farther','İğne daha uzağa erişir'],0],
 c2:[['Pollen Lure','Polen Çağrısı'],1,['Pollen flies to you','Polen sana uçar'],0],
 c3:[['Light Step','Hafif Adım'],1,['Run faster','Daha hızlı koş'],0],
 c4:[['Spore Coat','Spor Kürkü'],2,['Longer safety after a hit','Darbe sonrası daha uzun korunma'],0],
 c5:[['Deep Pouch','Derin Kese'],2,['Each hit gathers more soul','Her vuruş daha çok öz toplar'],0],
 c6:[['Quick Sting','Çevik İğne'],3,['Strike faster','Daha sık vur'],0],
 c7:[['Stubborn Heel','İnatçı Topuk'],1,['No knockback when striking','Vururken geri itilmezsin'],0],
 c8:[['Wet Silk','Islak İpek'],2,['Dash sooner again','Atılma daha çabuk yenilenir'],0],
 c9:[['Long Gust','Uzun Yel'],1,['Dash farther','Atılma daha uzağa gider'],0],
 c10:[['Cutting Gust','Kesen Yel'],2,['Dashing hurts foes','Atılırken düşmana zarar verirsin'],0],
 c11:[['Briar Fur','Çalı Tüyü'],1,['Those who hit you are hit back','Sana vuran da yara alır'],0],
 c12:[['Last Wing','Son Kanat'],2,['At one health, hit much harder','Tek canla çok sert vurursun'],0],
 c13:[['Warm Cluster','Sıcak Salkım'],3,['Soul seeps back on its own','Öz kendiliğinden dolar'],0],
 c14:[['Quick Honey','Çabuk Bal'],3,['Heal faster','Daha çabuk iyileş'],0],
 c15:[['Old Ink','Eski Mürekkep'],3,['Spells hit harder','Büyüler daha sert vurur'],0],
 c16:[['Mother’s Hum','Ananın Ninnisi'],3,['Spells cost less','Büyü daha az öz ister'],0],
 c17:[['Scent Trail','Koku İzi'],1,['The map shows untaken finds','Harita alınmamışları gösterir'],60],
 c18:[['Fat Grain','Dolgun Polen'],2,['Foes drop more pollen','Düşmanlar daha çok polen bırakır'],150],
 c19:[['Heavy Sting','Ağır İğne'],1,['Throws foes farther','Düşmanı daha uzağa savurur'],90],
 c20:[['Springy Sting','Yaylı İğne'],1,['Bounce higher off foes','Düşmandan daha yükseğe sekersin'],90],
 c21:[['Wax Heart','Balmumu Yürek'],2,['Two extra shields at each bench','Her bankta iki ek kalkan'],220],
 c22:[['Faithful Pollen','Sadık Polen'],2,['Keep half your pollen when you fall','Düşünce polenin yarısı kalır'],180],
 c23:[['Smoke Ring','Duman Halkası'],2,['Nearby foes move slower','Yakındaki düşman yavaşlar'],240],
 c24:[['Soft Foot','Sessiz Ayak'],1,['Foes notice you late','Düşman seni geç fark eder'],120],
 c25:[['Drone Friends','Yoldaş Arılar'],3,['Two bees circle and sting','İki arı çevrende döner, sokar'],320],
 c26:[['Echo Sting','Yankı İğnesi'],3,['At full health, strikes send a wave','Canın tamken vuruşun dalga atar'],380],
 c27:[['Second Breath','İkinci Soluk'],3,['Once per bench, survive the last blow','Bank başına bir kez ölümden dön'],360],
 c28:[['Honey Drop','Bal Damlası'],4,['A health returns now and then','Ara sıra bir can geri gelir'],420],
 c29:[['Sweet Healing','Tatlı Şifa'],4,['Each heal gives two','Her şifa iki can verir'],450],
 c30:[['Gold Stripe','Altın Çizgi'],4,['The needle cuts deeper','İğne daha derin keser'],600]};
const SHOPEXTRA=[['heart',260],['notch',200],['notch',480],['soul',300],['wire',350]];
const ITEMS={name:['A Lost Name','Unutulmuş Bir Ad'],heart:['Honeycomb Piece','Petek Parçası'],notch:['Charm Loop','Uğur Halkası'],soul:['Soul Jar','Öz Kavanozu'],wire:['Hard Fibre','Sert Lif'],spell1:['Falling Sorrow','Çöken Keder'],spell2:['Rising Cry','Yükselen Çığlık']};
// the nine names of the first queen, one in each region
const NAMES=[['She-who-built-the-first-wall','İlk duvarı ören'],['Warmer-of-winters','Kışı ısıtan'],['Taster-of-the-first-flower','İlk çiçeği tadan'],['Mender-of-wings','Kanat onaran'],['Keeper-of-the-rain','Yağmuru saklayan'],['Singer-to-the-larvae','Yavrulara söyleyen'],['Who-gave-away-the-crown-twice','Tacını iki kez veren'],['The-one-who-waited','Bekleyen'],['Ece','Ece']];
const STONES={
 loam:[['Dig down and you will find who built up.','Aşağı kazan, yukarıyı kimin kurduğunu bulur.'],['The roots drank first. We drank after.','Önce kökler içti. Sonra biz.']],
 comb:[['Here a name was scraped off with great care.','Buradan bir ad özenle kazınmış.'],['Every cell had a song. Count the quiet ones.','Her gözün bir ninnisi vardı. Susanları say.']],
 mould:[['What is not remembered, softens.','Anılmayan şey yumuşar.'],['The gardeners left the lamps burning.','Bahçıvanlar kandilleri yanık bıraktı.']],
 resin:[['Seal the door, said the new queen. Seal it well.','Kapıyı mühürleyin, dedi yeni kraliçe. İyi mühürleyin.'],['The tree weeps for whoever asks.','Ağaç kim isterse ona ağlar.']],
 cistern:[['She carried rain in her mouth through a dry year.','Kurak yılda yağmuru ağzında taşıdı.'],['Still water keeps faces.','Durgun su yüzleri saklar.']],
 thorn:[['The guard asked who she was. She could not say.','Nöbetçi kim olduğunu sordu. Söyleyemedi.'],['A wall grows where no one visits.','Kimsenin uğramadığı yerde duvar biter.']],
 winter:[['At the centre of the knot it was always warm.','Düğümün ortası hep sıcaktı.'],['She stood at the cold edge longest.','Soğuk kenarda en uzun o durdu.']],
 archive:[['Page torn. Page torn. Page torn.','Sayfa yırtık. Sayfa yırtık. Sayfa yırtık.'],['By order: there was never a first.','Buyruk: ilk diye biri hiç olmadı.']],
 queen:[['You were hatched from her last egg.','Sen onun son yumurtasından çıktın.'],['Say all nine, or say nothing.','Dokuzunu birden söyle, ya da sus.']]};
const ELDER=[['You woke late, little one. The hive hums, but it has forgotten its own tune.','Geç uyandın ufaklık. Kovan vızıldıyor ama kendi ezgisini unutmuş.'],
 ['Below the combs someone waits. No one remembers who.','Peteklerin altında biri bekliyor. Kim olduğunu kimse anımsamıyor.'],
 ['Gather what was scraped away. Rest on the wax benches. Do not trust the quiet.','Kazınanı topla. Balmumu banklarda dinlen. Sessizliğe güvenme.']];
const ELDER2=[['Your needle has seen things. The nine names, do you have them?','İğnen çok şey görmüş. Dokuz ad, hepsi sende mi?'],['The throne road opens only to smoke.','Taht yolu yalnız dumana açılır.']];
const ENDS=[[['The Crown','Taç'],['You take the crown. The hive hums louder than ever. By spring no one remembers there was a door below, or who stood behind it. One day a little worker will wake late.','Tacı alırsın. Kovan hiç olmadığı kadar gür vızıldar. Bahara kalmaz, aşağıda bir kapı olduğunu, ardında kimin durduğunu kimse anımsamaz. Bir gün ufak bir işçi arı geç uyanacak.']],
 [['The Vigil','Nöbet'],['You lay the needle down and stay beside her in the dark. She cannot remember her name, but she remembers that someone came.','İğneni bırakır, karanlıkta yanında kalırsın. Adını anımsayamaz; ama birinin geldiğini anımsar.']],
 [['Ece','Ece'],['You speak all nine names. The hive stops to listen. In ten thousand cells the old tune begins again, and this time it is written where no one can scrape it off.','Dokuz adı birden söylersin. Kovan susup dinler. On bin gözde eski ezgi yeniden başlar; bu kez kimsenin kazıyamayacağı bir yere yazılır.']]];
if(typeof module!=='undefined')module.exports={RG,FOE,BOSSD,CHARMS,ITEMS,NAMES};
