/* Coal & Bone: everything that is a list. Elements, lands, what is made of what, who comes at night, what is said. */
'use strict';
let WW=257,MID=128;const WH=724,TS=16;
/* ---- lands: key, name, rows from..to, side (0 both, -1 left, 1 right), hardness, danger, colours of its rock, line about it ---- */
const BIO=[
  {k:'loam',n:'Loam|Kara Toprak',a:0,z:40,s:0,t:1,hz:'',c:'#7a5234',l:'#ffd9a0',d:'Roots, clay and the first flint.|Kökler, kil ve ilk çakmaktaşı.'},
  {k:'coal',n:'Coal Seams|Kömür Damarları',a:40,z:104,s:0,t:1,hz:'',c:'#4a4650',l:'#ffc890',d:'The old shift worked here. Mind the gas.|Eski vardiya burada çalıştı. Gaza dikkat.'},
  {k:'fungus',n:'The Mould Garden|Küf Bahçesi',a:104,z:194,s:-1,t:2,hz:'gas',c:'#4c5a3a',l:'#9dffb0',d:'It grows towards your lamp.|Lambana doğru büyüyor.'},
  {k:'ice',n:'The Cold Store|Buzhane',a:104,z:194,s:1,t:2,hz:'cold',c:'#7fb2cf',l:'#a8e4ff',d:'Older than the hill above it.|Üstündeki tepeden yaşlı.'},
  {k:'candy',n:'Sugar Hollow|Şeker Oyuğu',a:194,z:294,s:-1,t:3,hz:'sticky',c:'#d67fa6',l:'#ffc0e4',d:'Somebody down here had a sweet tooth.|Aşağıda birinin canı tatlı çekmiş.'},
  {k:'bone',n:'The Long Bed|Kemik Yatağı',a:194,z:294,s:1,t:3,hz:'',c:'#a8977a',l:'#ffe9c0',d:'One animal. You have been walking in it.|Tek bir hayvan. İçinde yürüyordun.'},
  {k:'sunken',n:'The Drowned Town|Batık Kasaba',a:294,z:394,s:-1,t:4,hz:'water',c:'#3d7a78',l:'#90fff0',d:'Streets, doors, a bell under water.|Sokaklar, kapılar, suyun altında bir çan.'},
  {k:'crystal',n:'The Singing Hall|Çınlayan Salon',a:294,z:394,s:1,t:4,hz:'sharp',c:'#6a5aa8',l:'#d8b0ff',d:'Every blow of the pick comes back twice.|Her kazma vuruşu iki kez geri gelir.'},
  {k:'lava',n:'The Furnace Floor|Ocak Tabanı',a:394,z:474,s:0,t:5,hz:'heat',c:'#54302c',l:'#ffa050',d:'The rock remembers being liquid.|Kaya, sıvı olduğunu unutmamış.'},
  {k:'clock',n:'The Engine Beneath|Alttaki Çark',a:474,z:574,s:-1,t:6,hz:'steam',c:'#8a6a3e',l:'#ffd070',d:'No one built it. It is still running.|Kimse kurmadı. Hâlâ çalışıyor.'},
  {k:'storm',n:'The Buried Storm|Gömülü Fırtına',a:474,z:574,s:1,t:6,hz:'shock',c:'#33466e',l:'#9cc8ff',d:'Lightning with nowhere to go.|Gidecek yeri olmayan şimşek.'},
  {k:'star',n:'Where the Star Fell|Yıldızın Düştüğü Yer',a:574,z:654,s:0,t:7,hz:'glare',c:'#3a2c5c',l:'#c8c0ff',d:'It came down a very long time ago and is still warm.|Çok eskiden düştü, hâlâ ılık.'},
  {k:'heart',n:'The Black Heart|Kara Yürek',a:654,z:724,s:0,t:8,hz:'dread',c:'#3c1626',l:'#ff5a6a',d:'You can hear it now without putting your ear to the wall.|Kulağını duvara dayamadan da duyuyorsun artık.'}];
const BI={};BIO.forEach((b,i)=>BI[b.k]=i);
/** A danger hurts slowly until the thing that stops it is made. */
const HAZ={gas:['Spores|Spor','mask',1.1],cold:['Cold|Soğuk','coat',1.1],sticky:['Syrup|Şurup','soles',.0],water:['No air|Hava yok','helm',1.5],sharp:['Splinters|Kıymıklar','gloves',1.2],heat:['Heat|Sıcak','apron',2],steam:['Steam|Buhar','apron',1.6],shock:['Charge|Elektrik','rubber',2],glare:['Glare|Parlama','cloak',2.4],dread:['Dread|Ürperti','cloak',3]};

/* ---- the sixty-four: sign, name, colour, light colour, lands (first is home), hardness, how often, shape, what knowing it gives ---- */
const EL_=`
Cl|Clay|Kil|#b8704a|#e8a878|loam|1|14|seam|bag|4
Fl|Flint|Çakmaktaşı|#5a6470|#a8b4c0|loam,coal|1|12|shard|dig|3
C|Coal|Kömür|#25232c|#5c5a6a|coal,loam,lava|1|16|seam|fire|3
Cu|Copper|Bakır|#c8683a|#ffb07a|loam,coal,fungus|1|12|nug|cut|3
Sn|Tin|Kalay|#a8b0b4|#e4ecee|loam,coal,ice|1|9|nug|menhp|3
Am|Amber|Kehribar|#e09020|#ffe07a|loam,fungus,candy|1|6|orb|xp|4
Fe|Iron|Demir|#8a5a4a|#d8a890|coal,fungus,ice,bone|1|14|nug|wall|4
S|Sulphur|Kükürt|#c8b820|#fff27a|coal,lava,fungus|1|8|crys|blast|3
Kn|Saltpetre|Güherçile|#c8c0a8|#fffae0|coal,bone|1|8|crys|blast|3
Pb|Lead|Kurşun|#4c5468|#8c98b0|coal,sunken,clock|1|8|nug|pierce|3
Na|Salt|Tuz|#d8d0d4|#ffffff|coal,sunken,ice|1|8|cube|holy|4
Gr|Graphite|Grafit|#3c4048|#8a94a0|coal,ice,crystal|1|7|seam|crit|2
Gc|Glowcap|Işık Mantarı|#3fbf7a|#c0ffd0|fungus|2|12|cap|light|5
Sp|Sporestone|Spor Taşı|#7a8a3a|#d0e07a|fungus|2|10|orb|toxin|4
Ni|Nickel|Nikel|#8a8a78|#dcdcc4|fungus,bone,star|2|12|nug|pierce|3
Vn|Venomite|Ağıtaşı|#6aa82a|#c8ff5a|fungus|2|6|crys|toxin|4
P|Phosphor|Fosfor|#b8d84a|#f4ffb0|fungus,bone|2|8|seam|fire|4
Fg|Frostglass|Buzcam|#6ac0e8|#e0f8ff|ice|2|13|shard|frost|4
Ag|Silver|Gümüş|#b0bcd0|#ffffff|ice,coal,sunken|2|9|nug|holy|4
Co|Cobalt|Kobalt|#2a5ac8|#7ab0ff|ice,candy|2|11|nug|cut|3
Iv|Mammoth Ivory|Mamut Dişi|#d8c8a0|#fff6dc|ice|2|6|tusk|menhp|4
Aq|Aquamarine|Akuamarin|#3ab0b0|#a8fff4|ice,sunken|3|4|gem|frost|5
Ns|Rock Sugar|Nöbet Şekeri|#f0a8c8|#ffffff|candy|3|13|crys|regen|4
Ka|Caramel|Karamel|#c87a28|#ffc86a|candy|3|11|seam|slow|4
Mn|Mintstone|Nane Taşı|#5ad0a0|#e0fff0|candy|3|9|cube|speed|3
Ck|Cocoa Stone|Kakao Taşı|#5a3020|#a8683c|candy|3|10|cube|regen|4
Sk|Gumstone|Sakız Taşı|#e85a9a|#ffb0d4|candy|3|8|orb|move|4
Fz|Fizzstone|Gazoz Taşı|#58c8e8|#f0ffff|candy,sunken|3|7|orb|blast|4
Ik|Marrowstone|İlik Taşı|#c89a7a|#ffe0c8|bone|3|13|tusk|menhp|4
Au|Gold|Altın|#e0a818|#fff07a|bone,candy,sunken,clock|3|8|nug|coin|6
Fs|Fossil|Fosil|#8a7a5c|#d8c8a0|bone,coal|3|9|coil|xp|4
Zf|Pitch|Zift|#1c1820|#5a4a6a|bone,lava|3|10|seam|fire|4
Kt|Bloodstone|Kan Taşı|#a01c2c|#ff6a6a|bone,heart|3|6|gem|leech|3
Pr|Pearl|İnci|#d8c8d8|#ffffff|sunken|4|6|orb|xp|5
Or|Orichalcum|Orikalkum|#c89058|#ffdca8|sunken|4|12|nug|armor|3
Mc|Coral|Mercan|#e8644a|#ffb09a|sunken|4|11|cap|regen|5
Zn|Zinc|Çinko|#7a98a0|#c8e4ea|sunken,clock|4|11|nug|tower|4
Jd|Jade|Yeşim|#2a9a5c|#90f0b8|sunken,bone|4|6|gem|toxin|5
Qz|Quartz|Kuvars|#c8b8d8|#ffffff|crystal,coal|4|13|crys|pierce|4
At|Amethyst|Ametist|#8a3ac8|#dc9aff|crystal|4|8|crys|crit|3
Pt|Platinum|Platin|#a0b0b8|#f4ffff|crystal,star|4|9|nug|dig|5
Tz|Topaz|Topaz|#e8a020|#fff0a0|crystal,storm|4|8|gem|shock|5
Ec|Echo Crystal|Yankı Kristali|#4ab8c8|#d0ffff|crystal|4|6|crys|radar|8
Ob|Obsidian|Obsidyen|#241c30|#7a5ca0|lava|5|14|shard|cut|5
Rb|Ruby|Yakut|#c81838|#ff7a8a|lava,heart|5|6|gem|fire|5
W|Tungsten|Volfram|#4c5a50|#a0b4a0|lava,clock|5|12|nug|blunt|5
Mg|Magma Core|Magma Özü|#e84a10|#ffe05a|lava|5|8|orb|blast|5
Cr|Chromium|Krom|#8a98b0|#f0f8ff|lava,clock|5|10|cube|armor|4
Br|Gearstone|Çark Taşı|#b88a30|#ffe08a|clock|6|13|gear|tower|5
Ti|Titanium|Titanyum|#68788a|#c8dcf0|clock,star|6|12|nug|wall|6
Hg|Quicksilver|Cıva|#98a4b4|#ffffff|clock|6|8|drop|speed|4
Lo|Lodestone|Mıknatıs Taşı|#5c2a34|#e06a6a|clock,storm|6|10|cube|pull|10
Fc|Stormglass|Fırtına Camı|#4a7ae0|#d0e8ff|storm|6|13|shard|shock|5
Li|Lithium|Lityum|#b85a7a|#ffc0d8|storm|6|10|seam|shock|5
Op|Thunder Opal|Gök Opali|#7ac8c0|#ffd0f0|storm|6|5|orb|crit|4
U|Uranium|Uranyum|#4a9a2a|#b0ff4a|storm,star|6|7|nug|toxin|6
Yd|Star Iron|Yıldız Demiri|#5a5ab0|#c8d0ff|star|7|13|nug|dmg|4
D|Diamond|Elmas|#a0d8f0|#ffffff|star,heart|7|5|gem|luck|5
Ay|Moonstone|Ay Taşı|#8a94c8|#f0f4ff|star|7|10|orb|holy|7
Kb|Comet Ice|Kuyruklu Buz|#4ad0d8|#e0ffff|star|7|8|shard|frost|7
Gt|Nightstone|Gece Taşı|#18142c|#5a4a9a|heart|8|13|shard|dmg|5
Yk|Heart Splinter|Yürek Kıymığı|#d01030|#ffa0a0|heart|8|6|crys|leech|5
Ad|Adamant|Adamant|#2a7a6a|#90ffe0|heart,star|8|10|cube|armor|6
Ss|Silence|Sessizlik|#888898|#e0e0f0|heart|8|5|drop|all|3`.trim().split('\n');
const EL=EL_.map((l,i)=>{const[s,e,r,c,l2,b,t_,f,sh,p,v]=l.split('|');return{i,s,n:e+'|'+r,c,l:l2,b:b.split(',').map(k=>BI[k]),t:+t_,f:+f,sh,p,v:+v}}),EI={};EL.forEach(e=>EI[e.s]=e.i);
/** 'Fe12 C8' -> [[6,12],[2,8]] */
const cost=s=>s?s.trim().split(/\s+/).map(q=>{const m=/^([A-Za-z]+)(\d+)$/.exec(q);if(!m||EI[m[1]]===undefined)throw Error('cost '+q);return[EI[m[1]],+m[2]]}):[];
/** What knowing an element gives, per step (three steps each). */
const PERK={bag:'bag room +#|çanta yeri +#',dig:'digging +#%|kazı hızı +#%',fire:'fire harm +#%|ateş hasarı +#%',cut:'blade harm +#%|kesici hasar +#%',menhp:'health of the men +#%|adamların canı +#%',xp:'learning +#%|tecrübe +#%',wall:'walls +#%|duvarlar +#%',blast:'blast harm +#%|patlama hasarı +#%',pierce:'piercing harm +#%|delici hasar +#%',holy:'salt and silver harm +#%|tuz ve gümüş hasarı +#%',crit:'hard hits +#%|ağır vuruş +#%',light:'lamp +#%|lamba +#%',toxin:'poison harm +#%|zehir hasarı +#%',frost:'frost harm +#%|ayaz hasarı +#%',regen:'the men heal +#%|adamlar iyileşir +#%',slow:'slowed ones are slower, +#%|yavaşlatma +#%',speed:'the men strike faster +#%|adamlar daha hızlı vurur +#%',move:'you walk faster +#%|yürüyüşün hızlanır +#%',coin:'coins +#%|akçe +#%',leech:'harm heals the men +#%|hasar adamları iyileştirir +#%',armor:'armour +#%|zırh +#%',tower:'towers +#%|kuleler +#%',shock:'shock harm +#%|şok hasarı +#%',radar:'you hear ore from further off +#%|cevheri daha uzaktan duyarsın +#%',blunt:'blunt harm +#%|ezici hasar +#%',pull:'ore flies to you from further off +#%|cevher daha uzaktan gelir +#%',dmg:'all harm +#%|bütün hasar +#%',luck:'double finds +#%|çift buluntu +#%',all:'everything +#%|her şey +#%'};
const MASTER=[1,3.2,8];
const masterAt=(e,i)=>Math.round((26+e.f*3.4)*MASTER[i]);

/* ---- what coins alone can do, once the camp stands: ten steps each ---- */
const FUND={road:{n:'Lamp road|Lamba yolu',d:'Lamps along the way in. The men see what they strike.|Gelen yola lambalar. Adamlar neye vurduğunu görür.',p:'dmg',v:4,a:'harm of the men +#%|adamların hasarı +#%'},
  drill:{n:'Drill ground|Talim yeri',d:'Straw men to strike by day.|Gündüz vurulacak saman adamlar.',p:'menhp',v:5,a:'health of the men +#%|adamların canı +#%'},
  shift:{n:'Second shift|İkinci vardiya',d:'Carts by the shaft and hands to fill them.|Kuyu başında arabalar ve onları dolduran eller.',p:'dig',v:6,a:'digging +#%|kazı hızı +#%'}};
const FUNDMAX=10;
/* ---- kinds of harm ---- */
const HARM={cut:'Blade|Kesici',blunt:'Blunt|Ezici',pierce:'Piercing|Delici',blast:'Blast|Patlama',fire:'Fire|Ateş',frost:'Frost|Ayaz',shock:'Shock|Şok',toxin:'Poison|Zehir',holy:'Salt|Tuz'};
/* ---- what a man becomes with a thing in his hand: harm, seconds between blows, reach, hits, width of a blast, health ---- */
const CLS={
  fist:{n:'Hand|Acemi',d:4,r:.9,g:13,hp:1},
  blade:{n:'Blade|Kılıçlı',d:10,r:.72,g:15,hp:1.15},
  spear:{n:'Spear|Mızraklı',d:12,r:1,g:27,pc:2,hp:1.05},
  hammer:{n:'Hammer|Gürzlü',d:20,r:1.45,g:16,w:16,kb:9,hp:1.35},
  shield:{n:'Shield|Kalkanlı',d:6,r:.9,g:13,hp:2.3,kb:5,taunt:1},
  bow:{n:'Bow|Okçu',d:10,r:1,g:135,sh:'arrow',hp:.8},
  xbow:{n:'Crossbow|Arbaletçi',d:19,r:1.8,g:150,sh:'bolt',pc:3,hp:.85},
  gun:{n:'Gunner|Tüfekçi',d:13,r:.9,g:145,sh:'shot',hp:.85},
  shot:{n:'Scatter|Saçmacı',d:6.5,r:1.5,g:70,sh:'pel',pl:5,hp:1},
  sniper:{n:'Marksman|Nişancı',d:46,r:2.7,g:250,sh:'rail',pc:2,hp:.75,far:1},
  throw:{n:'Thrower|Bombacı',d:17,r:2.1,g:120,sh:'lob',w:22,hp:.9},
  spray:{n:'Sprayer|Püskürtücü',d:2.6,r:.16,g:52,sh:'spray',hp:1.05},
  arc:{n:'Spark|Çakımcı',d:12,r:1.15,g:95,sh:'arc',ch:4,hp:.85},
  bell:{n:'Bell|Çancı',d:7,r:2.4,g:72,sh:'ring',w:72,st:.7,hp:.95},
  medic:{n:'Medic|Sağlıkçı',d:3,r:.9,g:90,heal:9,hp:.9},
  wrench:{n:'Mender|Tamirci',d:5,r:.9,g:13,fix:9,hp:1},
  flag:{n:'Banner|Sancaktar',d:5,r:1,g:14,aura:.16,hp:1.2}};
/* weapons: key|name|class|harm|step|cost|extra */
const WEP_=`
flintknife|Flint Knife|Çakmak Bıçağı|blade|cut|1|Fl6 Cl4|
sling|Clay Sling|Kil Sapanı|bow|blunt|1|Cl8 Fl3|
torch|Amber Torch|Kehribar Meşale|blade|fire|1|Am3 C8|burn
coppersword|Copper Sword|Bakır Kılıç|blade|cut|2|Cu14 Fl4|
bronzespear|Bronze Spear|Tunç Mızrak|spear|pierce|2|Cu10 Sn6|
huntbow|Hunter's Bow|Avcı Yayı|bow|pierce|2|Sn6 Am4 Cu4|
tinshield|Tin Shield|Kalay Kalkan|shield|blunt|2|Sn12 Cu6|
saltbag|Salt Pouches|Tuz Keseleri|throw|holy|2|Na10 Cl8|
satchel|Healer's Satchel|Şifacı Çantası|medic|holy|2|Na8 Am5|
ironsword|Iron Sword|Demir Kılıç|blade|cut|3|Fe16 C10|
ironhammer|Iron Maul|Demir Gürz|hammer|blunt|3|Fe20 Pb8|
musket|Musket|Tüfek|gun|pierce|3|Fe12 S6 Kn6 Pb8|
powder|Powder Keg|Barut Fıçısı|throw|blast|3|S8 Kn8 C10|
wrench|Camp Wrench|Usta Anahtarı|wrench|blunt|3|Fe12 Gr6|
redflag|Shift Banner|Vardiya Sancağı|flag|blunt|3|Cu10 Am6 Gr6|
venombow|Venom Crossbow|Ağulu Arbalet|xbow|toxin|4|Ni12 Vn8|poison
nickelspear|Nickel Pike|Nikel Kargı|spear|pierce|4|Ni16 Gr6|
sporegun|Spore Blower|Spor Körüğü|spray|toxin|4|Sp12 Vn8 Ni8|poison
phosgun|Phosphor Torch|Fosfor Alevi|spray|fire|4|P14 Fe12 S8|burn
silversword|Silver Sword|Gümüş Kılıç|blade|holy|4|Ag16 Iv4|
frostbow|Frost Bow|Ayaz Yayı|bow|frost|4|Fg12 Co6 Iv4|slow
icemaul|Ice Maul|Buz Gürzü|hammer|frost|4|Fg16 Co8|slow
glowflag|Glowcap Lantern|Işıklı Sancak|flag|holy|4|Gc14 Ag6 Aq2|
mintrapier|Mint Rapier|Nane Meçi|blade|frost|5|Mn14 Ka6 Co8|fast
sugarshot|Sugar Scattergun|Şeker Saçması|shot|pierce|5|Ns16 Fz10 Ck8|
gumgun|Gum Launcher|Sakız Atar|throw|blunt|5|Sk14 Fz10 Ka8|stick
cleaver|Marrow Cleaver|İlik Satırı|blade|cut|5|Ik14 Au6 Fs6|
tarfire|Pitch Thrower|Zift Püskürtücü|spray|fire|5|Zf16 P10 Au6|burn
bloodspear|Blood Lance|Kan Kargısı|spear|cut|5|Kt10 Ik10 Au4|leech
goldbell|Golden Bell|Altın Çan|bell|holy|5|Au18 Ag10|
pearlstaff|Pearl Staff|İnci Asa|medic|holy|6|Pr8 Jd8 Kt6|
harpoon|Harpoon Gun|Zıpkın|xbow|pierce|6|Or14 Zn12 Mc6|pull
coralshield|Coral Wall|Mercan Kalkan|shield|blunt|6|Mc14 Or10|thorn
quartzrifle|Quartz Rifle|Kuvars Nişan Tüfeği|sniper|pierce|6|Qz18 Pt6 Zn8|
echobell|Echo Bell|Yankı Çanı|bell|blunt|6|At10 Ec10 Pt4|
sparker|Topaz Sparker|Topaz Çakımı|arc|shock|6|Tz12 Zn14 Qz8|
jadewrench|Jade Toolbox|Yeşim Takım|wrench|toxin|6|Jd6 Zn14 Or10|
obsidianblade|Obsidian Greatsword|Obsidyen Pala|blade|cut|7|Ob18 Rb4|
rubyflame|Ruby Flamer|Yakut Alevi|spray|fire|7|Rb8 Mg10 Cr8|burn
tungmaul|Tungsten Maul|Volfram Gürz|hammer|blunt|7|W20 Ob8|stun
chromeshot|Chrome Scattergun|Krom Saçma|shot|blast|7|Cr14 W10 Mg6|
titanshield|Titan Shield|Titan Kalkan|shield|blunt|8|Ti20 Cr10|
repeater|Gear Repeater|Çarklı Tüfek|gun|pierce|8|Br16 Ti12 Hg6|fast
railgun|Lodestone Rifle|Mıknatıs Tüfeği|sniper|shock|8|Lo16 Ti12 Li6|
quickvial|Quicksilver Flasks|Cıva Şişeleri|throw|toxin|8|Hg14 Br8 Pb12|poison
stormlance|Storm Lance|Fırtına Kargısı|arc|shock|8|Fc16 Op5 Lo8|
uranbomb|Green Sun|Yeşil Güneş|throw|blast|8|U12 Pb20 Ti10|poison
starsword|Star Sword|Yıldız Kılıcı|blade|holy|9|Yd18 Ay8|
moonbow|Moon Bow|Ay Yayı|bow|holy|9|Ay14 Yd8 Pr6|multi
comet|Comet Mortar|Kuyruklu Havan|throw|frost|9|Kb14 Yd10 W8|slow
diamondpike|Diamond Pike|Elmas Kargı|spear|pierce|9|D8 Ti16 Yd8|
nightscythe|Night Scythe|Gece Tırpanı|hammer|cut|10|Gt16 Yk4 D4|leech
heartgun|Heart Cannon|Yürek Topu|gun|fire|10|Yk8 Ad12 Mg8|burn
adamaul|Adamant Maul|Adamant Gürz|hammer|blunt|10|Ad20 Gt8|stun
silencebell|Bell of Silence|Sessizlik Çanı|bell|blunt|10|Ss10 Ad6|
livingflag|Living Banner|Yaşayan Sancak|flag|fire|10|Yk6 Ss4 Au24|`.trim().split('\n');
/* armour: key|name|step|health|share of a blow it takes off|guards against|cost */
const ARM_=`
leather|Miner's Apron|Madenci Önlüğü|1|10|.05||Cl10 Am2
coppermail|Copper Mail|Bakır Zırh|2|22|.1||Cu16 Sn4
ironplate|Iron Plate|Demir Levha|3|38|.16||Fe20 C8
lead|Lead Coat|Kurşun Kaban|3|30|.14|toxin|Pb18 Cl10
mouldwrap|Mould Wrap|Küf Sargısı|4|50|.18|toxin|Sp12 Gc8 Ni8
ivorycoat|Ivory Coat|Fildişi Kaban|4|58|.18|frost|Iv8 Ag8 Co6
sugarcrust|Sugar Crust|Şeker Kabuğu|5|84|.2|regen|Ns16 Ka10 Mn6
bonemail|Bone Mail|Kemik Zırh|5|96|.23|cut|Ik16 Fs8 Ni8
diverplate|Diver's Plate|Dalgıç Zırhı|6|130|.27|frost|Or16 Mc8 Zn8
prismplate|Prism Plate|Prizma Zırhı|6|120|.27|mirror|Qz16 At8 Pt6
obsidianplate|Obsidian Plate|Obsidyen Zırh|7|180|.31|fire|Ob16 Cr10 Rb3
gearplate|Gear Plate|Çarklı Zırh|8|250|.35|blunt|Br14 Ti14 W8
stormsuit|Storm Suit|Fırtına Giysisi|8|240|.34|shock|Fc12 Li10 Sk8
starmail|Star Mail|Yıldız Zırhı|9|340|.39|holy|Yd18 Ay8 D2
adamplate|Adamant Plate|Adamant Zırh|10|470|.44|all|Ad18 Gt10 Ss3`.trim().split('\n');
/* charms: key|name|step|what|how much|cost */
const CHA_=`
amberbead|Amber Bead|Kehribar Boncuk|1|hp|.12|Am6 Cl4|health +12%|can +%12
whetstone|Graphite Stone|Grafit Bileği|2|dmg|.1|Gr8 Fl6|harm +10%|hasar +%10
saltcharm|Salt Knot|Tuz Düğümü|2|holy|.25|Na10 Sn4|salt harm with every blow|her vuruşa tuz hasarı
icetear|Aquamarine Tear|Akuamarin Damla|4|slow|.35|Aq4 Ag6|blows slow them down|vuruşlar yavaşlatır
glowpin|Glowcap Pin|Mantar Broş|4|regen|1.2|Gc10 Sp6|heals by itself|kendiliğinden iyileşir
mintleaf|Mint Leaf|Nane Yaprağı|5|speed|.16|Mn10 Sk6|strikes 16% faster|%16 daha hızlı vurur
chocobar|Cocoa Bar|Kakao Kalıbı|5|hp|.25|Ck14 Ns8|health +25%|can +%25
bloodring|Blood Ring|Kan Yüzüğü|5|leech|.1|Kt8 Au6|a tenth of the harm heals|hasarın onda biri iyileştirir
pearlpin|Pearl Pin|İnci Broş|6|xp|.5|Pr6 Ag8|learns half again as fast|yarı yarıya hızlı öğrenir
jadefang|Jade Fang|Yeşim Diş|6|toxin|.4|Jd6 Vn8|blows poison|vuruşlar zehirler
amethysteye|Amethyst Eye|Ametist Göz|6|crit|.16|At10 Ec4|hard hits +16%|ağır vuruş +%16
topazpin|Topaz Pin|Topaz İğne|6|shock|.35|Tz8 Qz8|blows spark|vuruşlar çarpar
rubyseal|Ruby Seal|Yakut Mühür|7|fire|.4|Rb6 Mg6|blows burn|vuruşlar yakar
opalstud|Opal Stud|Opal Düğme|8|speed|.28|Op6 Hg6|strikes 28% faster|%28 daha hızlı vurur
greenpebble|Green Pebble|Yeşil Çakıl|8|dmg|.34|U8 Pb14|harm +34%|hasar +%34
moonlocket|Moon Locket|Ay Madalyonu|9|dodge|.22|Ay8 Kb5|one blow in five misses|beş vuruştan biri ıskalar
diamondtip|Diamond Tip|Elmas Uç|9|pen|.6|D6 Yd6|ignores most armour|zırhın çoğunu yok sayar
quietstone|Quiet Stone|Sessiz Taş|10|hp|.6|Ss6 Ad6|health +60%|can +%60
heartcharm|Spare Heart|Yedek Yürek|10|revive|1|Yk6 Kt10|stands up once a night|her gece bir kez ayağa kalkar`.trim().split('\n');
/* the digger's own things: kind|key|name|step|value|cost|line */
const KIT_=`
pick|pick1|Rusty Pick|Paslı Kazma|1|1||
pick|pick1b|Flint Pick|Çakmak Kazma|1|1.35|Fl10 Cl6|
pick|pick2|Bronze Pick|Tunç Kazma|2|1.5|Cu16 Sn8 Fl4|
pick|pick2b|Iron Pick|Demir Kazma|2|2|Fe18 C12 Gr4|
pick|pick3|Steel Pick|Çelik Kazma|3|2.3|Fe20 Ni14 C16|
pick|pick3b|Frost Pick|Ayaz Kazma|3|2.9|Fg14 Co14 Iv5|
pick|pick4|Gilded Pick|Yaldızlı Kazma|4|3.4|Au10 Ik14 Mn8|
pick|pick5|Platinum Drill|Platin Matkap|5|4.2|Pt12 Qz16 Or12|
pick|pick6|Tungsten Drill|Volfram Matkap|6|5.3|W22 Cr12 Ob8|
pick|pick7|Titan Drill|Titan Matkap|7|6.6|Ti22 Br14 Lo8|
pick|pick8|Star Drill|Yıldız Matkap|8|8.2|Yd20 D5 Fc10|
pick|pick9|Adamant Drill|Adamant Matkap|9|12|Ad18 Yk4 Gt12|
lamp|lamp1|Oil Lamp|Yağ Lambası|1|6||
lamp|lamp2|Amber Lamp|Kehribar Lamba|2|7.5|Am8 Cu8|
lamp|lamp3|Glowcap Jar|Mantar Kavanozu|3|9|Gc12 P6|
lamp|lamp4|Echo Lamp|Yankı Lambası|5|10.5|Ec8 Zn10|
lamp|lamp5|Star Lamp|Yıldız Lambası|8|12.5|Ay8 Li8|
lamp|lamp6|Noon|Öğle Vakti|10|15|Yk4 D5 Yd10|
bag|bag1|Sack|Çuval|1|40||
bag|bag2|Clay Tub|Kil Tekne|1|60|Cl18 Cu6|
bag|bag3|Iron Barrow|Demir El Arabası|3|95|Fe20 Sn8|
bag|bag4|Ivory Crate|Fildişi Sandık|4|140|Iv8 Ni16 Gr8|
bag|bag5|Gum Balloon|Sakız Balon|5|200|Sk16 Fz8 Ik8|
bag|bag6|Zinc Wagon|Çinko Vagon|6|280|Zn20 Or12|
bag|bag7|Lodestone Chest|Mıknatıslı Sandık|8|400|Lo14 Ti14 Br10|
bag|bag8|Pocket of Night|Gece Cebi|10|700|Gt16 Ss5 Kb6|
boot|boot1|Old Boots|Eski Çizmeler|1|1||
boot|boot2|Copper Spikes|Bakır Kramponlar|2|1.2|Cu12 Fe8|
boot|boot3|Gum Soles|Sakız Tabanlar|5|1.4|Sk10 Ka8|
boot|boot4|Chrome Skates|Krom Patenler|7|1.65|Cr12 Hg4|
boot|boot5|Comet Boots|Kuyruklu Çizmeler|9|2|Kb10 Yd8|
suit|mask|Gas Mask|Gaz Maskesi|2|0|C14 Cu8 Am4|Spores cannot harm you.|Sporlar işlemez.
suit|coat|Wool and Coal Coat|Kömürlü Kaban|2|0|C16 Sn8 Cl10|The cold cannot harm you.|Soğuk işlemez.
suit|soles|Salted Soles|Tuzlu Taban|3|0|Na12 Ni8|Syrup does not hold you.|Şurup tutmaz.
suit|helm|Diving Helmet|Dalgıç Başlığı|4|0|Cu20 Ag10 Aq3|You breathe under water.|Su altında nefes alırsın.
suit|gloves|Marrow Gloves|İlik Eldiven|4|0|Ik12 Ck8|Splinters cannot harm you.|Kıymıklar işlemez.
suit|apron|Frostglass Suit|Buzcam Giysi|5|0|Fg20 Qz10 Mc6|Heat and steam cannot harm you.|Sıcak ve buhar işlemez.
suit|rubber|Pitch Suit|Zift Giysi|6|0|Zf20 Sk10 Cr6|Lightning passes you by.|Şimşek sana dokunmaz.
suit|cloak|Mirror Cloak|Ayna Pelerin|7|0|Hg10 Ti10 Op4|Glare and dread stay outside.|Parlama ve ürperti dışarıda kalır.
suit|magnet|Ore Magnet|Cevher Mıknatısı|4|0|Fe24 Co10 Gr8|Ore comes from twice as far.|Cevher iki kat uzaktan gelir.
suit|ear|Listening Horn|Dinleme Borusu|4|0|Ec6 Sn10 Pt4|Shows the ore you look for in the rock.|Aradığın cevheri kayada gösterir.`.trim().split('\n');
/* things used up: kind|key|name|step|how many at once|cost|line */
const USE_=`
bomb|cracker|Firecracker|Çatapat|1|3|Cl4 C4|Opens the eight blocks around it.|Çevresindeki sekiz bloğu açar.
bomb|dynamite|Dynamite|Dinamit|3|3|S5 Kn5 C5|Opens a room.|Bir oda açar.
bomb|iceflask|Ice Flask|Buz Matarası|4|3|Fg8 Ag2|Turns lava to stone and freezes what moves.|Lavı taşa çevirir, kımıldayanı dondurur.
bomb|fizzbomb|Fizz Rocket|Gazoz Roketi|5|3|Fz8 Ns6|Bores a long way sideways.|Yana doğru uzun bir yol açar.
bomb|borer|Magma Borer|Magma Burgusu|7|3|Mg5 W5|Bores straight down.|Dosdoğru aşağı deler.
bomb|flare|Echo Flare|Yankı Fişeği|4|3|At4 Tz3|Lights up every ore nearby.|Yakındaki bütün cevherleri gösterir.
bomb|hopper|Ore Hopper|Cevher Hunisi|3|1|Fe12 Sn6 Pb6|Put it down: empty your bag into it from there on.|Bir yere koy, çantanı artık oraya boşalt.
bomb|jelly|Glow Jelly|Mantar Jölesi|2|3|Gc4 Am2|Gives back your health.|Canını geri verir.
shell|stoneshell|Stone Shot|Taş Gülle|1|4|Cl6 Fl4|blunt|18|18|
shell|saltshell|Salt Shot|Tuz Gülle|2|4|Na8 Cl4|holy|24|22|
shell|fireshell|Fire Pot|Ateş Küpü|3|4|Zf4 C8|fire|30|24|burn
shell|powdershell|Powder Shot|Barut Gülle|3|4|S6 Kn6|blast|46|24|
shell|frostshell|Frost Shot|Ayaz Gülle|4|4|Fg8 Aq1|frost|44|28|slow
shell|sporeshell|Spore Shot|Spor Gülle|4|4|Sp8 Vn3|toxin|44|28|poison
shell|caramelshell|Caramel Shot|Karamel Gülle|5|4|Ka8 Ck4|blunt|50|34|stick
shell|thundershell|Thunder Shot|Gök Gülle|6|4|Tz5 Li4|shock|115|32|stun
shell|magmashell|Magma Shot|Magma Gülle|7|4|Mg6 Ob4|fire|170|34|burn
shell|starshell|Falling Star|Kayan Yıldız|9|4|Yd6 Kb4|holy|330|44|
meal|soup|Glowcap Soup|Mantar Çorbası|2|1|Gc6 Na4|regen|1|The men heal through the night.|Adamlar gece boyunca iyileşir.
meal|minttea|Mint Tea|Nane Çayı|4|1|Mn8 Ns4|speed|.18|The men strike faster.|Adamlar daha hızlı vurur.
meal|cocoa|Hot Cocoa|Sıcak Kakao|4|1|Ck10 Ns6|hp|.25|The men are tougher.|Adamlar daha dayanıklı.
meal|toffee|Burnt Toffee|Yanık Karamel|4|1|Ka10 Na4|dmg|.18|The men hit harder.|Adamlar daha sert vurur.
meal|broth|Marrow Broth|İlik Suyu|4|1|Ik8 Na6|hp|.4|The men are much tougher.|Adamlar çok daha dayanıklı.
meal|reefstew|Reef Stew|Resif Yahnisi|6|1|Mc8 Na6|crit|.15|More hard hits.|Daha çok ağır vuruş.
meal|starbroth|Comet Sherbet|Kuyruklu Şerbet|9|1|Kb5 Ns10|all|.25|Everything is better tonight.|Bu gece her şey daha iyi.`.trim().split('\n');
/** Every thing that can be made, by key. */
/** The deeper it comes from, the more of it a thing wants. */
const grow=(c,s)=>c.map(([i,n])=>[i,Math.round(n*(1+(s-1)*.2))]);
const MK={},MKL=[];const addMk=o=>{o.cs=cost(o.cost);if(!o.many)o.cs=grow(o.cs,o.s);if(MK[o.k])throw Error('twice '+o.k);MK[o.k]=o;MKL.push(o)};
for(const l of KIT_){const[g,k,e,r,s,v,c,d,d2]=l.split('|');addMk({g,k,n:e+'|'+r,s:+s,v:+v,cost:c,d:d?d+'|'+d2:''})}
for(const l of WEP_){const[k,e,r,c,h,s,cs,x]=l.split('|');addMk({g:'wep',k,n:e+'|'+r,cls:c,h,s:+s,cost:cs,x})}
for(const l of ARM_){const[k,e,r,s,hp,df,gd,c]=l.split('|');addMk({g:'arm',k,n:e+'|'+r,s:+s,hp:+hp,df:+df,gd,cost:c})}
for(const l of CHA_){const[k,e,r,s,w,v,c,d,d2]=l.split('|');addMk({g:'cha',k,n:e+'|'+r,s:+s,w,v:+v,cost:c,d:d+'|'+d2})}
for(const l of USE_){const q=l.split('|'),[g,k,e,r,s,n,c]=q,o={g,k,n:e+'|'+r,s:+s,many:+n,cost:c};if(g==='bomb')o.d=q[7]+'|'+q[8];else if(g==='shell'){o.h=q[7];o.dmg=+q[8];o.w=+q[9];o.x=q[10]||''}else{o.w=q[7];o.v=+q[8];o.d=q[9]+'|'+q[10]}addMk(o)}
const wepDmg=w=>CLS[w.cls].d*Math.pow(1.43,w.s-1);
/* ---- towers: harm, seconds, reach ---- */
const TOW={
  arrow:{n:'Arrow Tower|Ok Kulesi',h:'pierce',d:9,r:1,g:150,sh:'arrow',s:1,cost:'Fl10 Cu10'},
  ballista:{n:'Ballista|Balista',h:'pierce',d:34,r:2.2,g:210,sh:'bolt',pc:4,s:3,cost:'Fe24 Gr8 Sn8'},
  cannon:{n:'Cannon|Top',h:'blast',d:36,r:2.8,g:170,sh:'lob',w:24,s:3,cost:'Fe22 S10 Kn10'},
  frost:{n:'Frost Lantern|Ayaz Feneri',h:'frost',d:7,r:.9,g:90,sh:'ring',w:80,x:'slow',s:4,cost:'Fg16 Aq3 Ag8'},
  flame:{n:'Flame Spout|Alev Oluğu',h:'fire',d:5.5,r:.16,g:58,sh:'spray',x:'burn',s:5,cost:'P14 Zf14 Ni10'},
  gong:{n:'Great Gong|Büyük Gong',h:'holy',d:44,r:3.4,g:115,sh:'ring',w:115,st:.9,s:6,cost:'Au20 Or14 Ec6'},
  coil:{n:'Spark Coil|Çakım Bobini',h:'shock',d:46,r:1.3,g:130,sh:'arc',ch:5,s:7,cost:'Zn18 Tz10 Lo6'},
  gear:{n:'Gear Gun|Çarklı Top',h:'pierce',d:38,r:.42,g:170,sh:'shot',s:8,cost:'Br18 W14 Hg6'},
  beam:{n:'Star Beam|Yıldız Işını',h:'holy',d:470,r:2.6,g:260,sh:'rail',pc:9,s:9,cost:'Yd18 Ay10 D4'}};
for(const k in TOW){TOW[k].k=k;TOW[k].cs=grow(cost(TOW[k].cost),TOW[k].s)}
/* ---- the camp ---- */
const CAMP={
  head:{n:'Headframe|Kuyu Kulesi',d:'The mouth of the mine. If it falls, the night is lost.|Madenin ağzı. Düşerse gece kaybedilir.',
    c:['Cl14 Fl8','Cu16 C20','Fe24 Pb10','Ni20 Ag12','Ik18 Au10 Co12','Or18 Qz16','Ob20 W14','Ti22 Cr14','Yd20 Br16'],v:[260,380,560,820,1200,1750,2500,3600,5200,7600]},
  wall:{n:'Walls|Duvarlar',d:'One on the left, one on the right. They are mended by day.|Biri solda, biri sağda. Gündüz onarılırlar.',
    c:['Cl16 Fl6','Cl20 Fe14','Fe24 Na8','Ni18 Iv6 Gr10','Ik20 Co14','Or18 Zn14','Ob22 W12','Ti22 Br12','Yd18 Ob16'],v:[110,180,290,460,720,1100,1700,2600,4000,6200]},
  forge:{n:'Forge|Demirhane',d:'Its level says how hard a thing can be made here.|Seviyesi, burada ne kadar sert şey yapılacağını belirler.',
    c:['Cl12 C14 Cu6','Fe18 C18 Sn6','Fe16 Ni14 P8','Co14 Ka12 Ik12','Au12 Qz14 Or12','W12 Mg8 Cr10','Br16 Ti14 Li8','Yd16 Fc12 Ay6','Ad12 Gt12 D4'],v:[1,2,3,4,5,6,7,8,9,10]},
  hut:{n:'Bunkhouse|Koğuş',d:'Beds for the men who fight.|Savaşan adamlar için yatak.',
    c:['Cl12 Cu8','Fe14 Sn10','Ni14 Gc8','Ck16 Ns12','Mc12 Zn12','Cr12 Zf14','Ti16 Lo8','Yd14 Hg8'],v:[3,4,6,8,9,10,12,14,16]},
  lift:{n:'Lift|Asansör',d:'How deep the cage goes. Touch the shaft and your bag is emptied.|Kafesin indiği derinlik. Kuyuya değdiğinde çantan boşalır.',
    c:['Cu10 C10','Fe14 Sn8','Fe22 Gr10 C20','Ni18 Co14','Ik14 Mn8 Co12','Au10 Ka14 Fs8','Or16 Qz14','Pt10 Ob14','W16 Cr12 Mg6','Br16 Lo10 Ti12','Yd16 Fc14'],v:[26,60,104,150,200,250,310,370,440,520,600,720]},
  clinic:{n:'Infirmary|Revir',d:'The fallen come back sooner, and the men heal by day.|Düşenler daha çabuk döner, adamlar gündüz iyileşir.',
    c:['Am8 Na10','Gc12 Ag8','Ns12 Mc8','Pr6 Jd8','Ay8 Ss3'],v:[3,2,1.4,1,.6,.3]},
  cabin:{n:"Diggers' Cabin|Kazıcı Kulübesi",d:'Hired diggers bring up one element each, day and night.|Tuttuğun kazıcılar gece gündüz birer element çıkarır.',
    c:['Cl14 Cu10','Fe16 C16','Ni16 Fg12','Fs10 Zn14','Cr12 Br12','Ti18 U8'],v:[0,1,2,3,4,5,6]},
  yard:{n:'Tower Yard|Kule Avlusu',d:'Room for more towers.|Daha çok kuleye yer.',
    c:['Cu14 Fl12','Fe24 Pb14','Or16 At8','W16 Ti12'],v:[0,2,3,4,6]},
  mortar:{n:'Mortar Pit|Havan Çukuru',d:'Tap the battle to fire. Higher: quicker and harder.|Savaşa dokun, ateş et. Yükseldikçe hızlı ve sert.',
    c:['Cu12 Pb8','Fe20 S8','Ni16 Iv6','Zn16 Pt8','W18 Li8','Yd14 Op5'],v:[0,1,2,3,4,5,6]},
  kitchen:{n:'Kitchen|Mutfak',d:'A hot meal lasts one night.|Sıcak yemek bir gece sürer.',
    c:['Cl12 Sn8 Na6','Ck12 Ka12 Ag6','Mc12 Jd6 Pt4'],v:[0,1,2,3]},
  lab:{n:'Assay Office|Ayar Evi',d:'You learn an element from fewer pieces, and sell surplus for more.|Bir elementi daha az parçayla öğrenir, fazlasını pahalıya satarsın.',
    c:['Gr10 Cu10','Ag10 Sp10','Fs12 Kt6','At10 Pr5','Op5 D3'],v:[0,1,2,3,4,5]}};
for(const k in CAMP){CAMP[k].k=k;CAMP[k].cs=CAMP[k].c.map((c,i)=>grow(cost(c),1+(i+1)*(CAMP[k].c.length>6?1:10/CAMP[k].c.length*.9)))}

/* ---- who comes at night: health, pace, harm, seconds, reach, price in the night's purse, coins, from which night ---- */
const FOE={
  walker:{n:'Old Shift|Eski Vardiya',hp:34,v:11,d:6,r:1.1,g:11,p:1,c:2,f:1},
  runner:{n:'Errand Boy|Haberci',hp:22,v:27,d:5,r:.8,g:11,p:1.3,c:2,f:3},
  crawler:{n:'Crawler|Sürünen',hp:28,v:15,d:7,r:.9,g:10,p:1.4,c:2,f:4,low:1},
  spitter:{n:'Lamp Spitter|Lamba Tüküren',hp:30,v:10,d:7,r:2,g:82,p:1.9,c:3,f:6,sh:'spit'},
  brute:{n:'Face Cutter|Ayna Ustası',hp:150,v:8,d:20,r:1.7,g:14,p:4,c:7,f:5,big:1},
  bomber:{n:'Shot Firer|Lağımcı',hp:40,v:14,d:34,r:9,g:11,p:2.4,c:4,f:8,boom:30},
  knight:{n:'Helmet|Baretli',hp:80,v:9,d:10,r:1.1,g:12,p:3,c:5,f:10,ar:.5},
  jumper:{n:'Rope Walker|Halatçı',hp:36,v:19,d:9,r:.9,g:11,p:2.4,c:4,f:12,leap:1},
  screamer:{n:'Whistle|Düdükçü',hp:50,v:10,d:4,r:1.5,g:12,p:3,c:5,f:14,aura:60},
  tunneler:{n:'Under-Man|Alttan Gelen',hp:60,v:16,d:12,r:1,g:11,p:3.2,c:5,f:16,dig:1},
  crow:{n:'Carrion Crow|Leş Kargası',hp:24,v:30,d:7,r:1.2,g:10,p:2,c:3,f:13,fly:1},
  ram:{n:'Runaway Cart|Başıboş Vagon',hp:260,v:10,d:46,r:2.4,g:16,p:7,c:12,f:18,big:1,ram:1},
  caller:{n:'Caller|Çağırıcı',hp:90,v:8,d:8,r:2.6,g:90,p:5,c:10,f:22,sh:'hex',raise:1},
  giant:{n:'Pit Giant|Kuyu Devi',hp:620,v:6,d:50,r:2.2,g:20,p:14,c:26,f:26,big:2,w:18}};
/* ---- what the lands below make of them: first night, colours (skin, rags, light), harms they shrug off / that hurt them ---- */
const TRAIT={
  '':{n:'',sk:'#7c9a6c',rg:'#5a4c44',gl:'',no:{},ow:{holy:1.25}},
  fungus:{n:'Mouldy|Küflü',f:8,sk:'#6a8a4a',rg:'#3c4a34',gl:'#8aff9a',no:{toxin:.2,blunt:.8},ow:{fire:1.7,cut:1.2},die:'spore'},
  ice:{n:'Frozen|Donmuş',f:11,sk:'#9cc8dc',rg:'#4a6a8c',gl:'#b0f0ff',no:{frost:.1,pierce:.7},ow:{blunt:1.6,fire:1.5},hp:1.15,v:.85,chill:1},
  candy:{n:'Candied|Şekerlenmiş',f:14,sk:'#f0a0c0',rg:'#8a3a6a',gl:'#ffd0f0',no:{blunt:.6},ow:{frost:1.5,cut:1.3},die:'split'},
  bone:{n:'Bare|Çıplak Kemik',f:17,sk:'#e0d4b4',rg:'#6a5a48',gl:'',no:{pierce:.4,toxin:.1},ow:{blunt:1.8,holy:1.4},die:'rise'},
  sunken:{n:'Drowned|Boğulmuş',f:20,sk:'#5a9a90',rg:'#24504c',gl:'#7affe0',no:{fire:.5,frost:.7},ow:{shock:1.9},hp:1.25,rg_:.01},
  crystal:{n:'Glazed|Camlaşmış',f:23,sk:'#a890e0',rg:'#4a3a80',gl:'#e0b0ff',no:{pierce:.5,shock:.6},ow:{blunt:1.5,blast:1.4},mirror:.3},
  lava:{n:'Molten|Erimiş',f:27,sk:'#4a2c28',rg:'#241414',gl:'#ff8a30',no:{fire:0,blast:.7},ow:{frost:2},hp:1.15,burn:1,die:'fire'},
  clock:{n:'Wound Up|Kurulmuş',f:31,sk:'#b08a4a',rg:'#5a4428',gl:'#ffd060',no:{toxin:0,cut:.55,holy:.7},ow:{shock:1.5,blast:1.4},hp:1.5,ar:.25},
  storm:{n:'Charged|Yüklü',f:35,sk:'#6a8ac0',rg:'#28365c',gl:'#a8d0ff',no:{shock:0},ow:{pierce:1.3,toxin:1.5},v:1.25,zap:1},
  star:{n:'Starlit|Yıldız Yanığı',f:40,sk:'#7a6ab8',rg:'#302454',gl:'#d8d0ff',no:{holy:.3,fire:.7},ow:{cut:1.3,toxin:1.4},hp:1.3,blink:1},
  heart:{n:'Of the Heart|Yürekten',f:45,sk:'#5a2234',rg:'#200c18',gl:'#ff4a5a',no:{fire:.6,toxin:.6,frost:.6},ow:{holy:1.8},hp:1.6,leech:1}};
const TRK=Object.keys(TRAIT).filter(k=>k);
/* ---- every fifth night ---- */
const BOSS=[
  {k:'digger',n:'The Gravedigger|Mezarcı',hp:620,v:7,d:22,r:1.9,w:18,tr:'',a:'graves',s:'He buries his own.|Kendi adamlarını gömer.'},
  {k:'mother',n:'Mother Mould|Küf Ana',hp:1900,v:5,d:26,r:2,w:20,tr:'fungus',a:'spores',s:'Burn her.|Onu yak.'},
  {k:'ringer',n:'The Cold Bellringer|Soğuk Çancı',hp:3300,v:6,d:44,r:2.4,w:22,tr:'ice',a:'bell',s:'When he rings, hands freeze.|Çaldığında eller donar.'},
  {k:'baron',n:'The Sugar Baron|Şeker Baronu',hp:5600,v:7,d:60,r:2,w:20,tr:'candy',a:'split',s:'Cut him and there are two.|Kesersen iki tane olur.'},
  {k:'ox',n:'The Bone Ox|Kemik Öküz',hp:9000,v:9,d:95,r:2.2,w:24,tr:'bone',a:'charge',s:'He does not stop for walls.|Duvar onu durdurmaz.'},
  {k:'admiral',n:'The Drowned Admiral|Boğulmuş Amiral',hp:14500,v:6,d:110,r:2,w:20,tr:'sunken',a:'cannon',s:'His ship is long gone. His guns are not.|Gemisi çoktan gitti. Topları gitmedi.'},
  {k:'widow',n:'The Prism Widow|Prizma Dul',hp:23000,v:8,d:140,r:1.6,w:20,tr:'crystal',a:'mirror',s:'Arrows come back to you.|Oklar sana geri döner.'},
  {k:'stoker',n:'The Stoker|Ateşçi',hp:37000,v:6,d:230,r:2.4,w:26,tr:'lava',a:'flood',s:'Cold steel, colder shot.|Soğuk çelik, daha soğuk gülle.'},
  {k:'colossus',n:'The Wound Colossus|Kurulu Dev',hp:60000,v:5,d:340,r:2.6,w:30,tr:'clock',a:'wind',s:'It stops when the spring runs out. Stay alive until then.|Yayı bitince durur. O zamana kadar dayan.'},
  {k:'foreman',n:'The First Foreman|İlk Ustabaşı',hp:105000,v:6,d:420,r:1.8,w:24,tr:'heart',a:'all',s:'He signed the book that closed the shaft.|Kuyuyu kapatan deftere imzayı o attı.'}];

/* ---- who crawls below: health, harm, pace, kind of moving ---- */
const CRIT={
  bat:{n:'Bat|Yarasa',hp:6,d:4,v:46,m:'fly',c:'#5a4a5c'},worm:{n:'Loam Worm|Toprak Kurdu',hp:10,d:5,v:22,m:'dig',c:'#c87a6a'},
  rat:{n:'Pit Rat|Kuyu Sıçanı',hp:8,d:4,v:44,m:'walk',c:'#6a5a50'},cap:{n:'Hopping Cap|Zıplayan Mantar',hp:16,d:7,v:30,m:'hop',c:'#6ac07a',g:'#8affa0'},
  shard:{n:'Cold Spark|Soğuk Kıvılcım',hp:16,d:8,v:38,m:'fly',c:'#a0e8ff',g:'#a0e8ff'},ant:{n:'Sugar Ant|Şeker Karıncası',hp:20,d:8,v:50,m:'walk',c:'#b03a5a'},
  skull:{n:'Loose Skull|Başıboş Kafatası',hp:26,d:11,v:40,m:'hop',c:'#e0d8c0'},eel:{n:'Lantern Eel|Fener Balığı',hp:34,d:13,v:52,m:'fly',c:'#2a8a8a',g:'#7affe0'},
  prism:{n:'Prism Fly|Prizma Sineği',hp:34,d:13,v:56,m:'shoot',c:'#b080ff',g:'#d0a0ff'},imp:{n:'Cinder Imp|Köz Cini',hp:54,d:19,v:50,m:'shoot',c:'#e05a20',g:'#ffb050'},
  spider:{n:'Clock Spider|Çark Örümceği',hp:80,d:24,v:60,m:'walk',c:'#b08a40',g:'#ffe080'},spark:{n:'Lost Lightning|Kayıp Şimşek',hp:70,d:26,v:80,m:'fly',c:'#a0c8ff',g:'#c0e0ff'},
  mote:{n:'Star Mote|Yıldız Tozu',hp:110,d:32,v:54,m:'shoot',c:'#c8b8ff',g:'#e0d8ff'},clot:{n:'Clot|Pıhtı',hp:170,d:42,v:56,m:'hop',c:'#a01830',g:'#ff5060'}};
const CRB={loam:['worm','rat'],coal:['bat','rat'],fungus:['cap','bat'],ice:['shard'],candy:['ant'],bone:['skull','bat'],sunken:['eel'],crystal:['prism'],lava:['imp'],clock:['spider'],storm:['spark'],star:['mote'],heart:['clot','mote']};

/* ---- relics lie in old rooms; each helps for good ---- */
const RELIC=`
lunchtin|Lunch Tin|Sefer Tası|hp|25|Your health +25.|Canın +25.|Still warm, sixty years on.|Altmış yıl sonra hâlâ ılık.
brasstag|Brass Tag 212|Pirinç Pul 212|menhp|8|Men's health +8%.|Adamların canı +%8.|Every miner hung one at the gate. This one was never collected.|Her madenci kapıya bir tane asardı. Bunu alan olmamış.
canary|Canary Cage|Kanarya Kafesi|dodge|10|One danger in ten passes you by.|On tehlikeden biri seni ıskalar.|The door is open. Good.|Kapısı açık. İyi.
paybook|Pay Book|Ücret Defteri|coin|15|Coins +15%.|Akçe +%15.|Last page: 'paid until the bell'.|Son sayfa: 'çana kadar ödendi'.
whistle|Foreman's Whistle|Ustabaşı Düdüğü|speed|5|The men strike 5% faster.|Adamlar %5 hızlı vurur.|Two short, one long: shift over.|İki kısa, bir uzun: vardiya bitti.
harmonica|Harmonica|Mızıka|regen|20|The men heal faster.|Adamlar hızlı iyileşir.|One reed is missing. The song still works.|Bir dili eksik. Şarkı yine oluyor.
photo|Wedding Picture|Düğün Resmi|xp|15|Learning +15%.|Tecrübe +%15.|On the back: 'Back by spring.'|Arkasında: 'Bahara dönerim.'
plumb|Plumb Line|Şakul|dig|8|Digging +8%.|Kazı +%8.|It does not hang straight down here.|Burada dümdüz sarkmıyor.
oilcan|Oil Can|Yağdanlık|tower|10|Towers +10%.|Kuleler +%10.|Somebody has been keeping it full.|Biri bunu dolu tutuyormuş.
boots|Child's Boots|Çocuk Çizmesi|move|8|You walk 8% faster.|%8 hızlı yürürsün.|Too small to have been down here.|Burada olamayacak kadar küçük.
ledger|Shaft Ledger|Kuyu Defteri|bag|40|Bag room +40.|Çanta yeri +40.|212 went down. 212 signed out. The dates do not match.|212 kişi indi. 212 kişi çıktı diye imzalı. Tarihler tutmuyor.
lens|Cracked Lens|Çatlak Mercek|light|10|Lamp +10%.|Lamba +%10.|Through it the walls look wet.|İçinden bakınca duvarlar ıslak görünüyor.
fuse|Long Fuse|Uzun Fitil|blast|15|Blast harm +15%.|Patlama hasarı +%15.|Cut to last exactly one prayer.|Tam bir dua sürecek kadar kesilmiş.
ring|Plain Ring|Sade Yüzük|leech|3|Harm heals the men a little.|Hasar adamları biraz iyileştirir.|Inside it: a date, and nothing else.|İçinde bir tarih var, başka bir şey yok.
chess|Chess Knight|Satranç Atı|crit|5|Hard hits +5%.|Ağır vuruş +%5.|Cut from coal. Someone was waiting for a move.|Kömürden oyulmuş. Biri hamle bekliyormuş.
bell|Bicycle Bell|Bisiklet Zili|holy|15|Salt and silver harm +15%.|Tuz ve gümüş hasarı +%15.|They turn their heads when it rings.|Çalınca başlarını çeviriyorlar.
snow|Jar of Snow|Kar Kavanozu|frost|15|Frost harm +15%.|Ayaz hasarı +%15.|It has not melted. It never will.|Erimemiş. Erimeyecek.
spoon|Silver Spoon|Gümüş Kaşık|toxin|15|Poison harm +15%.|Zehir hasarı +%15.|Black on one side.|Bir yüzü kararmış.
match|Last Match|Son Kibrit|fire|15|Fire harm +15%.|Ateş hasarı +%15.|Someone saved it and was right.|Biri saklamış, haklıymış.
battery|Heavy Battery|Ağır Akü|shock|15|Shock harm +15%.|Şok hasarı +%15.|The label is in no language.|Etiketi hiçbir dilde değil.
nail|Crooked Nail|Eğri Çivi|wall|12|Walls +12%.|Duvarlar +%12.|From the gate they nailed shut.|Çivileyip kapattıkları kapıdan.
compass|Compass|Pusula|radar|30|You hear ore from further off.|Cevheri daha uzaktan duyarsın.|It points down.|Aşağıyı gösteriyor.
button|Coat Button|Palto Düğmesi|armor|5|The men's armour +5%.|Adamların zırhı +%5.|Same coat as the men above.|Yukarıdaki adamların paltosundan.
watch|Stopped Watch|Durmuş Saat|all|4|Everything +4%.|Her şey +%4.|Ten past two. All of them stopped at ten past two.|İkiyi on geçiyor. Hepsi ikiyi on geçe durmuş.`.trim().split('\n').map(l=>{const q=l.split('|');return{k:q[0],n:q[1]+'|'+q[2],p:q[3],v:+q[4],d:q[5]+'|'+q[6],s:q[7]+'|'+q[8]}});

/* ---- the men ---- */
const NAMES='Ada Deniz Umay Toprak Ilgaz Yaren Kaya Bora Derya Ateş Tuna Rüzgâr Ekin Evren Güneş Umut Özgür Yağmur İlkay Devrim Çınar Nehir Poyraz Doğa Aral Barış Ege Sarp Alp Tan Defne Kuzey Mira Sena Yankı Duru Asil Eren Naz Tuğra'.split(' ');
const QUIRK={
  steady:['Steady|Sağlam','hp',.18,'health +18%|can +%18'],keen:['Keen|Keskin','crit',.1,'hard hits +10%|ağır vuruş +%10'],quick:['Quick|Çevik','speed',.12,'strikes 12% faster|%12 hızlı vurur'],strong:['Strong|Güçlü','dmg',.14,'harm +14%|hasar +%14'],
  scholar:['Curious|Meraklı','xp',.4,'learns faster|hızlı öğrenir'],lucky:['Lucky|Talihli','dodge',.12,'dodges one in eight|sekizde bir sıyrılır'],night:['Night Owl|Gece Kuşu','late',.3,'stronger in the second half of the night|gecenin ikinci yarısında güçlü'],thrifty:['Thrifty|Tutumlu','coin',1,'finds a coin on everyone|herkesten bir akçe bulur'],
  stubborn:['Stubborn|İnatçı','last',.5,'hits hardest when nearly down|düşmek üzereyken en sert vurur'],hunter:['Boss Hunter|Dev Avcısı','boss',.3,'harm to the great ones +30%|büyüklere hasar +%30'],salted:['Salted|Tuzlu','holy',.2,'salt harm with every blow|her vuruşa tuz hasarı'],singer:['Singer|Türkücü','aura',.05,'those nearby strike harder|yanındakiler daha sert vurur']};

/* ---- who speaks: the camp, and somebody else ---- */
const WHO={cemre:'Cemre, head of the shift|Cemre, vardiya şefi',sefer:'Sefer, at the forge|Sefer, demirhaneden',yaren:'Yaren, from the infirmary|Yaren, revirden',below:'Someone below|Aşağıdan biri'};
/** key: [who, words] said once. */
const SAY={
  start:['cemre','You dig, we hold the top. They come from the left and the right, and they only ever come at night.|Sen kaz, yukarısı bizde. Soldan da geliyorlar sağdan da, hep gece.'],
  night1:['cemre','There. Lamps out, boots on the wrong feet. That is the old shift, and it wants in.|İşte. Lambaları sönük, çizmeleri ters. Eski vardiya bu, içeri girmek istiyor.'],
  dawn1:['cemre','We held. Bring up copper and tin and Sefer will give the men something better to hold.|Tuttuk. Bakırla kalay çıkar da Sefer adamların eline düzgün bir şey versin.'],
  coal:['sefer','Coal. If you hear hissing, do not stand there. Gas waits for a lamp.|Kömür. Tıslama duyarsan orada durma. Gaz lamba bekler.'],
  night5:['yaren','A big one is coming, with a spade. Someone has to be stood in front of him with a shield.|Küreği olan iri biri geliyor. Önüne kalkanlı birini dikmek lazım.'],
  fungus:['yaren','Do not breathe without the mask. I mean it. I have nothing for that.|Maskesiz nefes alma. Ciddiyim. Onun ilacı bende yok.'],
  ice:['sefer','My grandfather said there was ice under the coal. We laughed at him.|Dedem kömürün altında buz var derdi. Ona gülerdik.'],
  candy:['cemre','Say that again. Sugar? ... Bring some up. For testing.|Bir daha söyle. Şeker mi? ... Biraz getir. Deney için.'],
  bone:['yaren','Those ribs are as long as our street. I would rather not know what it ate.|O kaburgalar bizim sokak kadar. Ne yediğini bilmesem daha iyi.'],
  tag:['cemre','Tag 212. Every man who went down hung one at the gate. I have the other 211 in a drawer.|Pul 212. İnen herkes kapıya bir tane asardı. Kalan 211 tanesi çekmecemde.'],
  sunken:['cemre','A whole town? There was never a town here. The maps say hill, hill, hill.|Koca bir kasaba mı? Burada hiç kasaba olmadı ki. Haritada tepe, tepe, tepe yazıyor.'],
  crystal:['sefer','Hit it once and listen. If it answers, go the other way.|Bir kere vur, dinle. Cevap verirse öbür yana git.'],
  night20:['below','You are standing on our door.|Kapımızın üstünde duruyorsunuz.'],
  lava:['sefer','That is the heat I feel through my floor every winter. I thought it was the forge.|Her kış tabandan gelen sıcak buymuş. Ben ocaktan sanırdım.'],
  night30:['yaren','They do not bite. Have you noticed? They only push. They are not coming for us.|Isırmıyorlar, fark ettin mi? Yalnız itiyorlar. Bizim için gelmiyorlar.'],
  clock:['sefer','Somebody winds it. Springs do not wind themselves.|Biri onu kuruyor. Yay kendi kendine kurulmaz.'],
  storm:['cemre','Every lamp up here flickers when you swing. Count to three between blows.|Sen vurdukça buradaki bütün lambalar titriyor. Vuruşların arasında üçe kadar say.'],
  night40:['below','We signed out. Nobody let us go. Ten past two, and the bell never rang.|Çıkış imzasını attık. Kimse bırakmadı. İkiyi on geçiyordu, zil hiç çalmadı.'],
  star:['yaren','It fell before there was a hill. The hill grew over it, like skin over a splinter.|Tepe yokken düşmüş. Tepe üstüne büyümüş, kıymığın üstüne büyüyen deri gibi.'],
  heart:['below','That is what keeps us walking. Four seals. Break them and it will look at you.|Bizi yürüten o. Dört mühür. Kırarsan sana bakar.'],
  seal:['below','One less.|Bir eksildi.'],
  seals:['cemre','All four? Then tonight is the last night, one way or the other. Come up when you have chosen.|Dördü de mi? O zaman öyle ya da böyle bu son gece. Seçimini yapınca yukarı gel.'],
  end1:['below','Thank you. It is warm. We can hear the bell.|Sağ olun. Burası ılık. Zili duyuyoruz.'],
  end2:['cemre','It is out. Listen. Nobody is walking.|Söndü. Dinle. Yürüyen yok.']};

/* ---- the way through: what to do next. Done when test(G) is true ---- */
const el=(s,n)=>['el',EI[s],n];
const GOALS=[
  ['Bring up 12 clay|12 kil çıkar',el('Cl',12),'Cl8',20],['Bring up 10 flint|10 çakmaktaşı çıkar',el('Fl',10),'Fl4',20],['Make a Flint Knife|Çakmak Bıçağı yap',['made','flintknife'],'Cl6',20],['Give it to one of the men|Adamlardan birine ver',['armed',1],'',30],
  ['Live through the first night|İlk geceyi atlat',['night',2],'Cu10',40],['Dig out 20 copper|20 bakır çıkar',el('Cu',20),'Sn4',30],['Raise the Forge to 2|Demirhaneyi 2 yap',['b','forge',2],'Sn6',40],['Make a Bronze Pick|Tunç Kazma yap',['made','pick2'],'Am4',50],
  ['Build a Diggers\' Cabin|Kazıcı Kulübesi kur',['b','cabin',1],'',50],['Send the lift to 60 m|Asansörü 60 metreye indir',['b','lift',2],'Fe8',50],['Four men with weapons|Silahlı dört adam',['armed',4],'Fe10',60],['Find 12 elements|12 element bul',['seen',12],'Fe12',80],
  ['Put up a tower|Bir kule dik',['tower',1],'S6 Kn6',80],['Beat the Gravedigger|Mezarcıyı yen',['boss',1],'Ag8',150],['Fire the mortar five times|Havanı beş kez ateşle',['stat','shells',5],'S10 Kn10',60],['Make an Iron Pick|Demir Kazma yap',['made','pick2b'],'Ni6',80],
  ['Reach the Mould Garden|Küf Bahçesine var',['bio','fungus'],'Gc6',80],['Reach the Cold Store|Buzhaneye var',['bio','ice'],'Fg8',80],['Make a Gas Mask and a Coat|Gaz Maskesi ve Kaban yap',['made','mask','coat'],'Ni10',100],['Free someone from a cage|Birini kafesten kurtar',['stat','freed',1],'',120],
  ['Find 20 elements|20 element bul',['seen',20],'Co10',140],['Beat Mother Mould|Küf Anayı yen',['boss',2],'Iv4 Aq2',250],['Make a Steel Pick|Çelik Kazma yap',['made','pick3'],'Ns8',150],['Reach Sugar Hollow|Şeker Oyuğuna var',['bio','candy'],'Ka8',150],['Reach the Long Bed|Kemik Yatağına var',['bio','bone'],'Ik8',150],
  ['Serve a hot meal|Sıcak yemek çıkar',['stat','meals',1],'Mn8',120],['Learn 8 elements|8 elementi öğren',['master',8],'Au8',200],['Beat the Bellringer|Çancıyı yen',['boss',3],'Kt6',350],['Eight men|Sekiz adam',['men',8],'Au10',200],['Find 5 relics|5 yadigâr bul',['relics',5],'Au10',250],
  ['Find 32 elements|32 element bul',['seen',32],'Pr4',300],['Beat the Sugar Baron|Şeker Baronunu yen',['boss',4],'Jd4',450],['Reach the Drowned Town|Batık Kasabaya var',['bio','sunken'],'Or10',250],['Reach the Singing Hall|Çınlayan Salona var',['bio','crystal'],'Qz10',250],['Send the lift to 310 m|Asansörü 310 metreye indir',['b','lift',7],'Pt6',300],
  ['Beat the Bone Ox|Kemik Öküzü yen',['boss',5],'At6 Tz6',600],['Make a Platinum Drill|Platin Matkap yap',['made','pick5'],'Ob10',350],['Reach the Furnace Floor|Ocak Tabanına var',['bio','lava'],'W8',350],['Four towers|Dört kule',['tower',4],'Cr8',350],['Beat the Admiral|Amirali yen',['boss',6],'Rb5',800],
  ['Find 45 elements|45 element bul',['seen',45],'Mg8',500],['Learn 25 elements|25 elementi öğren',['master',25],'Br10',600],['Beat the Prism Widow|Prizma Dulu yen',['boss',7],'Ti12',1000],['Reach the Engine Beneath|Alttaki Çarka var',['bio','clock'],'Hg6',500],['Reach the Buried Storm|Gömülü Fırtınaya var',['bio','storm'],'Fc10',500],
  ['Twelve men|On iki adam',['men',12],'Op3',600],['Find 12 relics|12 yadigâr bul',['relics',12],'Li10',700],['Beat the Stoker|Ateşçiyi yen',['boss',8],'U6',1400],['Make a Titan Drill|Titan Matkap yap',['made','pick7'],'Yd6',700],['Reach the fallen star|Düşen yıldıza var',['bio','star'],'Ay6',800],
  ['Beat the Colossus|Kurulu Devi yen',['boss',9],'D3',2000],['Make a Star Drill|Yıldız Matkap yap',['made','pick8'],'Kb6',1000],['Reach the Black Heart|Kara Yüreğe var',['bio','heart'],'Gt8',1200],['Break the four seals|Dört mührü kır',['seals',4],'Yk4',2000],['Choose how it ends|Nasıl biteceğini seç',['flag','end'],'',0],
  ['Find all 64 elements|64 elementin hepsini bul',['seen',64],'Ss6',3000],['Learn all 64|64 elementi de öğren',['master',64],'Ss10',5000],['Live through 75 nights|75 gece dayan',['night',76],'D10',5000]].map(g=>({n:g[0],q:g[1],r:cost(g[2]),c:g[3]}));
const DIFF=[{n:'Calm|Sakin',hp:.72,d:.65,p:.85,m:.6},{n:'Normal|Normal',hp:1,d:1,p:1,m:1},{n:'Hard|Zor',hp:1.3,d:1.3,p:1.15,m:1.35}];
const DAYLEN=92;
if(typeof module!=='undefined')module.exports=0;
