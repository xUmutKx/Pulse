'use strict';
/* The Ember Crown: who one may be and what one may learn. Fifteen callings, each with three roads of four steps; knacks, folk, pasts, and more to wear.
   It fills the tables of rules.js, so the fight itself needs to know nothing of it. */
if(typeof module!=='undefined'&&typeof Rules==='undefined')global.Rules=require('./rules.js');
const Kit=(()=>{const{SK,PICK,HERO,IT,PS}=Rules;
  // ---------------------------------------------------------------- new deeds
  Object.assign(SK,{
    dance:{n:['Dance of death','Ölüm dansı'],to:'ring',a:1,hit:1,d:[4,6],back:[1,6],st:{bleed:3},cd:5,i:'fan'},
    phoenix:{n:['Phoenix breath','Anka soluğu'],to:'ring',a:2,ally:1,down:1,heal:[3,8],st:{rage:2},cd:6,i:'fire'},
    bear:{n:['Bear shape','Ayı biçimi'],to:'self',shift:'bear',q:1,cd:6,i:'paw'},
    stag:{n:['Stag shape','Geyik biçimi'],to:'self',shift:'stag',q:1,cd:6,i:'paw'},
    twinshot:{n:['Twin arrows','Çift ok'],to:'one',r:8,hit:1,d:[1,10],x:2,far:1,cd:3,i:'twin'},
    // the bard
    saz:{n:['Hard chord','Sert tel'],to:'one',r:6,hit:1,d:[1,8],k:'light',i:'note'},
    warsong:{n:['War song','Cenk havası'],to:'ring',a:3,ally:1,st:{bless:2},q:1,cd:3,i:'note'},
    satire:{n:['Satire','Taşlama'],to:'one',r:7,sv:'wis',d:[2,6],k:'light',st:{weak:2},cd:2,i:'horn'},
    anthem:{n:['Mountain anthem','Dağ destanı'],to:'ring',a:4,ally:1,tmp:[2,8],st:{guard:2},cd:4,i:'sun'},
    encore:{n:['Encore','Bir daha'],to:'ally',r:6,st:{haste:2},q:1,cd:4,i:'dash'},
    lull:{n:['Lullaby','Ninni'],to:'ball',r:7,a:1,sv:'wis',st:{stun:1},cd:4,i:'moon'},
    dirge:{n:['Dirge','Ağıt'],to:'ring',a:4,sv:'wis',st:{fear:2,weak:2},cd:4,i:'moon'},
    discord:{n:['Broken string','Kopan tel'],to:'cone',a:4,r:4,sv:'wis',d:[4,8],k:'light',st:{blind:1},cd:4,i:'note'},
    rapier:{n:['Couplet','Beyit'],to:'one',r:1,hit:1,d:[2,8],x:2,cd:3,i:'twin'},
    // the lightkeeper
    mace:{n:['Mace','Topuz'],to:'one',r:1,hit:1,d:[1,8],k:'light',i:'hammer'},
    lantern:{n:['Lantern light','Fener ışığı'],to:'ally',r:6,heal:[1,8],q:1,cd:2,i:'lamp'},
    glare:{n:['Glare','Kamaştır'],to:'cone',a:3,r:3,sv:'wis',d:[2,6],k:'light',st:{blind:1},cd:3,i:'sun'},
    glass:{n:['Lamp glass','Fener camı'],to:'ally',r:6,tmp:[3,8],q:1,cd:3,i:'shield'},
    smite:{n:['Hearth\'s wrath','Ocağın öfkesi'],to:'one',r:1,hit:1,d:[3,8],k:'light',st:{burn:2},cd:3,i:'hammer'},
    pillar:{n:['Pillar of light','Işık sütunu'],to:'ball',r:8,a:1,sv:'dex',d:[5,8],k:'light',cd:5,i:'sun'},
    cleanse:{n:['Clean hands','Arı eller'],to:'ring',a:3,ally:1,clean:1,heal:[1,8],cd:4,i:'drop'},
    // the gravespeaker
    gbolt:{n:['Grave breath','Mezar soluğu'],to:'one',r:7,hit:1,d:[1,10],k:'dark',i:'skull'},
    arise:{n:['Up, friend','Kalk dostum'],to:'cell',r:4,sum:'gskel',max:2,q:1,cd:3,i:'skull'},
    hex:{n:['Old curse','Eski lanet'],to:'one',r:7,sv:'wis',st:{weak:2,mark:2},cd:2,i:'eye'},
    oldguard:{n:['The old guard','Eski muhafız'],to:'cell',r:4,sum:'gknight',max:1,cd:6,i:'skull'},
    bonestorm:{n:['Bone storm','Kemik fırtınası'],to:'ball',r:7,a:2,sv:'dex',d:[4,6],st:{bleed:2},cd:4,i:'fan'},
    sip:{n:['Sip of life','Can yudumu'],to:'one',r:5,hit:1,d:[3,6],k:'dark',drain:1,cd:3,i:'drop'},
    trade:{n:['Trade places','Yer değiş'],to:'ally',r:7,swap:1,q:1,cd:2,i:'step'},
    harvest:{n:['Harvest','Hasat'],to:'ring',a:2,sv:'str',d:[4,8],k:'dark',drain:1,cd:5,i:'arc'},
    grasp:{n:['Hands below','Alttaki eller'],to:'ball',r:7,a:2,sv:'str',d:[2,6],k:'dark',st:{root:2},cd:4,i:'hand'},
    omen:{n:['Omen','Kötü haber'],to:'ring',a:4,sv:'wis',st:{fear:2},q:1,cd:4,i:'moon'},
    doom:{n:['Name of death','Ölümün adı'],to:'one',r:8,sv:'wis',d:[7,8],k:'dark',cd:6,i:'skull'},
    // the tinkerer
    pistol:{n:['Flintlock','Çakmaklı'],to:'one',r:7,hit:1,d:[1,10],far:1,i:'gun'},
    turret:{n:['Little gunner','Küçük topçu'],to:'cell',r:4,sum:'turret',max:1,cd:4,i:'gear'},
    oilcan:{n:['Oil can','Yağdanlık'],to:'ball',r:6,a:1,auto:1,surf:'oil',st:{slow:1},q:1,cd:3,i:'drop'},
    grenade:{n:['Grenade','El bombası'],to:'ball',r:7,a:1,sv:'dex',d:[3,6],k:'fire',surf:'fire',push:1,cd:3,i:'bomb'},
    cluster:{n:['Bag of bangs','Patlak torbası'],to:'ball',r:8,a:2,sv:'dex',d:[5,8],k:'fire',surf:'fire',push:1,cd:5,i:'bomb'},
    netgun:{n:['Net gun','Ağ tüfeği'],to:'ball',r:7,a:1,sv:'dex',st:{root:2},surf:'web',cd:3,i:'trap'},
    mender:{n:['Mending bird','Tamirci kuş'],to:'cell',r:4,sum:'mender',max:1,hpx:.7,cd:5,i:'gear'},
    repair:{n:['Patch up','Yamala'],to:'ally',r:3,down:1,heal:[2,8],tmp:[1,8],cd:3,i:'gear'},
    tesla:{n:['Caught storm','Yakalanmış fırtına'],to:'one',r:7,sv:'dex',d:[4,8],k:'bolt',chain:4,cd:4,i:'bolt'},
    magnet:{n:['Magnet','Mıknatıs'],to:'ring',a:4,sv:'str',d:[1,8],k:'bolt',pull:3,cd:4,i:'magnet'},
    // the windfist
    fist:{n:['Two fists','İki yumruk'],to:'one',r:1,hit:1,d:[1,6],x:2,i:'fist'},
    kick:{n:['Sweeping kick','Savuran tekme'],to:'one',r:1,sv:'str',d:[1,8],push:2,q:1,cd:2,i:'shove'},
    gale:{n:['Ride the wind','Yele bin'],to:'cell',r:5,leap:1,q:1,cd:2,i:'step'},
    flurry:{n:['Flurry','Yumruk yağmuru'],to:'one',r:1,hit:1,d:[1,8],x:4,cd:4,i:'fist'},
    cyclone:{n:['Cyclone','Hortum'],to:'ring',a:2,sv:'str',d:[3,6],push:2,cd:4,i:'cloud'},
    comet:{n:['Comet kick','Kuyruklu tekme'],to:'one',r:7,rush:1,hit:1,d:[3,8],st:{stun:1},cd:4,i:'dash'},
    palm:{n:['Quiet palm','Sessiz avuç'],to:'one',r:1,sv:'str',d:[2,6],st:{stun:1},q:1,cd:4,i:'hand'},
    breath:{n:['One breath','Bir soluk'],to:'self',heal:[3,8],me:{regen:2},q:1,cd:5,i:'heart'},
    stone:{n:['Stand like stone','Taş gibi dur'],to:'self',me:{guard:3,thorns:3},q:1,cd:4,i:'shield'},
    dragonfist:{n:['Fire of the belly','Karın ateşi'],to:'line',r:7,sv:'dex',d:[6,8],k:'fire',st:{burn:2},cd:5,i:'flame'},
    // the winter witch
    shard:{n:['Ice shard','Buz kıymığı'],to:'one',r:7,hit:1,d:[1,10],k:'ice',st:{slow:1},i:'snow'},
    veil:{n:['Snow veil','Kar perdesi'],to:'self',me:{hide:1,guard:2},q:1,cd:3,i:'cloud'},
    glacier:{n:['Glacier','Buzul'],to:'line',r:8,sv:'str',d:[4,8],k:'ice',st:{root:1},surf:'ice',cd:4,i:'line'},
    avalanche:{n:['Avalanche','Çığ'],to:'ball',r:8,a:2,sv:'str',d:[6,8],k:'ice',surf:'ice',push:2,cd:6,i:'snow'},
    mirror2:{n:['Mirror self','Ayna eşi'],to:'cell',r:4,sum:'gmirror',max:2,cd:4,i:'twin'},
    shatter:{n:['Shatter','Paramparça'],to:'ring',a:2,sv:'dex',d:[4,6],k:'ice',st:{bleed:2},cd:4,i:'fan'},
    freeze:{n:['Stop, heart','Dur yürek'],to:'one',r:7,sv:'str',d:[2,8],k:'ice',st:{stun:2},cd:5,i:'snow'},
    winterheart:{n:['Winter\'s heart','Kış yüreği'],to:'ally',r:6,tmp:[3,10],st:{thorns:3},q:1,cd:4,i:'heart'},
    // the brass warden
    anvil:{n:['Anvil fist','Örs yumruğu'],to:'one',r:1,hit:1,d:[1,12],i:'hammer'},
    plating:{n:['Close the plates','Plakaları kapa'],to:'self',tmp:[2,10],q:1,cd:3,i:'shield'},
    stomp:{n:['Stomp','Yeri döv'],to:'ring',a:2,sv:'str',d:[2,8],st:{slow:2},push:1,cd:3,i:'quake'},
    vent:{n:['Vent steam','Buhar sal'],to:'cone',a:4,r:4,sv:'dex',d:[3,6],k:'fire',st:{blind:1},cd:3,i:'cloud'},
    overheat:{n:['Overheat','Aşırı ısı'],to:'self',me:{rage:3,thorns:3,haste:2},q:1,cd:5,i:'fire'},
    meltdown:{n:['Meltdown','Eritme'],to:'ring',a:2,sv:'dex',d:[6,8],k:'fire',surf:'fire',cd:6,i:'fire'},
    // the brigand
    maul:{n:['Maul','Balyoz'],to:'one',r:1,hit:1,d:[1,12],i:'hammer'},
    chainhook:{n:['Chain hook','Zincirli kanca'],to:'one',r:5,hit:1,d:[1,8],pull:4,q:1,cd:2,i:'hook'},
    bark:{n:['Look at me!','Bana bak!'],to:'self',me:{guard:1},taunt:3,q:1,cd:3,i:'horn'},
    headbutt:{n:['Headbutt','Kafa'],to:'one',r:1,sv:'str',d:[2,8],st:{stun:1},q:1,cd:4,i:'skull'},
    wreck:{n:['Wreck','Yık geç'],to:'one',r:1,hit:1,d:[4,8],push:3,cd:4,i:'hammer'},
    thugs:{n:['Boys!','Çocuklar!'],to:'cell',r:4,sum:'gthug',max:2,many:2,cd:6,i:'horn'},
    orders:{n:['Orders','Emir'],to:'ring',a:4,ally:1,st:{rage:2,haste:1},cd:5,i:'horn'},
    // the wolf
    wbite:{n:['Bite','Isırık'],to:'one',r:1,hit:1,d:[1,8],back:[1,6],i:'fang'},
    pounce:{n:['Pounce','Atıl'],to:'one',r:5,rush:1,hit:1,d:[1,8],st:{bleed:2},q:1,cd:3,i:'paw'},
    whowl:{n:['Howl','Uluma'],to:'ring',a:4,ally:1,st:{rage:2},q:1,cd:4,i:'moon'},
    rend:{n:['Rend','Parçala'],to:'one',r:1,hit:1,d:[3,8],st:{bleed:3},cd:3,i:'fang'},
    throat:{n:['By the throat','Boğazına'],to:'one',r:1,hit:1,d:[4,8],st:{stun:1},cd:5,i:'fang'},
    pack:{n:['The pack runs','Sürü koşar'],to:'ring',a:4,ally:1,st:{haste:2},q:1,cd:5,i:'dash'},
    frostbite:{n:['Ghost bite','Hayalet ısırığı'],to:'one',r:4,rush:1,hit:1,d:[3,8],k:'ice',st:{slow:2,weak:2},cd:3,i:'snow'}});
  // ---------------------------------------------------------------- what is learned once and always there
  Object.assign(PS,{
    iron:{n:['Iron skin','Demir deri'],d:['+1 guard, +2 health a level','+1 zırh, seviye başına +2 can'],ac:1,f:{vit:2}},
    dawn:{n:['No pause','Durmak yok'],d:['A foe felled gives back your quick deed and 3 steps','Düşman düşünce çabuk hamlen ve 3 adımın geri gelir'],f:{kb:1}},
    radiant:{n:['Kindled','Tutuşmuş'],d:['+25% with fire, ice, light, dark, poison and lightning','Ateş, buz, ışık, karanlık, zehir ve yıldırım +%25'],f:{elem:25}},
    again:{n:['Second blow','İkinci vuruş'],d:['One more plain blow every turn','Her tur bir düz vuruş daha'],f:{again:1}},
    back:{n:['Soft spots','Yumuşak yerler'],d:['+2d6 when you have advantage','Avantajın varken +2d6'],f:{back:2}},
    exe:{n:['Finisher','Bitirici'],d:['+40% against those under half health','Canı yarının altındakilere +%40'],f:{exe:40}},
    shade:{n:['Born in shadow','Gölgede doğan'],d:['Start every fight hidden; half the time a blow does not give you away','Dövüşe gizli başla; vuruş yarı yarıya seni ele vermez'],start:{hide:2},f:{ghost:1}},
    dot:{n:['Slow poison','Yavaş zehir'],d:['Your poison, burns and bleeding last 2 turns longer','Zehrin, yanığın ve kanaman 2 tur uzun sürer'],f:{dot:2}},
    pyro:{n:['Friend of fire','Ateşin dostu'],d:['Your blows may burn; fire hardly hurts you','Vuruşların yakabilir; ateş sana az işler'],on:'burn',res:['fire']},
    cdr:{n:['Quick mind','Çabuk zihin'],d:['Long rests are one turn shorter','Uzun beklemeler bir tur kısa'],f:{cdr:1}},
    coat:{n:['Second skin','İkinci deri'],d:['Start every fight with a shield of 4 a level','Dövüşe seviye başına 4 kalkanla başla'],f:{tmpl:4}},
    healx:{n:['Warm hands','Sıcak eller'],d:['You heal 40% more','%40 fazla iyileştirirsin'],f:{healx:40}},
    summon:{n:['Good company','İyi arkadaş'],d:['Those you call have 50% more health and hit harder','Çağırdıkların %50 fazla canlı, daha sert vurur'],f:{summon:50}},
    low:{n:['Cornered','Köşeye sıkışmış'],d:['+40% while under half health','Canın yarının altındayken +%40'],f:{low:40}},
    leech:{n:['Red thirst','Kızıl susuzluk'],d:['Every blow gives back 3 health','Her vuruş 3 can geri verir'],leech:3},
    big:{n:['Built like a hill','Tepe gibi'],d:['+4 health a level','Seviye başına +4 can'],f:{vit:4}},
    far:{n:['Long sight','Uzun göz'],d:['+2 range, +1 to hit','+2 menzil, +1 isabet'],hit:1,f:{far:2}},
    crit:{n:['Between the ribs','Kaburga arası'],d:['Crits come 2 numbers sooner','Kritik 2 sayı erken gelir'],cr:2},
    aura:{n:['Stand by me','Yanımda dur'],d:['Friends within 2 squares take 12% less','2 kare içindeki dostlar %12 az hasar alır'],f:{aura:1}},
    ctr:{n:['Riposte','Karşılık'],d:['Whoever misses you is struck back, once a turn','Seni ıskalayan karşılık yer, turda bir'],f:{ctr:1}},
    regen:{n:['Slow embers','Yavaş kor'],d:['Mend a little every turn','Her tur biraz iyileş'],f:{regen:4}},
    soul:{n:['Tithe','Pay'],d:['Whoever falls by you gives you health','Düşürdüğün sana can verir'],f:{soul:8}},
    surf:{n:['Sure feet','Sağlam taban'],d:['Fire, ice, webs and spikes do nothing to you','Ateş, buz, ağ ve diken sana işlemez'],f:{surf:1}},
    noopp:{n:['Like water','Su gibi'],d:['No one strikes as you walk away; +1 step','Uzaklaşırken kimse vuramaz; +1 adım'],spd:1,f:{noopp:1}},
    dr:{n:['Dull pain','Körelmiş acı'],d:['Take 15% less from everything','Her şeyden %15 az hasar'],f:{dr:15}},
    pushx:{n:['Heavy hands','Ağır eller'],d:['Everything you push flies 1 square further','İttiğin her şey 1 kare fazla uçar'],f:{pushx:1}},
    frostguard:{n:['Rime','Kırağı'],d:['Start guarded and thorned; the cold does not hurt','Korunaklı ve dikenli başla; soğuk işlemez'],start:{guard:2,thorns:3},res:['ice']},
    full:{n:['First strike','İlk darbe'],d:['+40% against the unhurt','Yara almamışlara +%40'],f:{full:40}},
    prey:{n:['Smell of blood','Kan kokusu'],d:['+25% against the slowed, held, burning or bleeding','Yavaş, mıhlı, yanan ya da kanayanlara +%25'],f:{prey:25}},
    // knacks anyone may take at 4, 8 and 12
    tough:{feat:1,n:['Thick bones','Kalın kemik'],d:['+3 health a level','Seviye başına +3 can'],f:{vit:3}},
    alert:{feat:1,n:['Light sleeper','Uykusu hafif'],d:['+6 to who goes first, +1 step','Sıraya +6, +1 adım'],ini:6,spd:1},
    lucky:{feat:1,n:['Born on a Friday','Cuma doğumlu'],d:['Three missed blows a fight are rolled again','Dövüş başına üç ıska yeniden atılır'],f:{luck:3}},
    sentinel:{feat:1,n:['Nobody leaves','Kimse gidemez'],d:['Whoever steps away from you is struck and held','Yanından kaçana vurur, yere mıhlarsın'],f:{opp:1}},
    keen:{feat:1,n:['Keen edge','Bilenmiş göz'],d:['+1 to hit, crits one number sooner','+1 isabet, kritik bir sayı erken'],hit:1,cr:1},
    alch:{feat:1,n:['Alchemist','Şişe ustası'],d:['Flasks heal 40% more, thrown pots get 2 more dice','Şişeler %40 fazla iyileştirir, çömleklere 2 zar'],f:{alch:2}},
    hunterb:{feat:1,n:['Big game','Büyük av'],d:['+20% against the great ones','Büyük düşmanlara +%20'],f:{hard:20}},
    ember:{feat:1,n:['Ember in the blood','Kanında kor'],d:['+15% with every element, +1 to resist','Bütün elementler +%15, direnilmesi 1 zor'],f:{elem:15,dc:1}},
    shieldf:{feat:1,n:['Braced','Hazır duruş'],d:['Start with guard and a shield of 2 a level','Korunaklı ve seviye başına 2 kalkanla başla'],start:{guard:1},f:{tmpl:2}},
    vamp:{feat:1,n:['Hungry steel','Aç çelik'],d:['Every blow gives back 2 health','Her vuruş 2 can geri verir'],leech:2},
    prow:{feat:1,n:['Wolf\'s nose','Kurt burnu'],d:['+20% against the slowed, held, burning or bleeding','Yavaş, mıhlı, yanan ya da kanayanlara +%20'],f:{prey:20}},
    tongue:{feat:1,n:['Silver tongue','Tatlı dil'],d:['+3 when you talk your way through','Konuşarak çözülen her şeye +3'],ck:{cha:3}},
    fingers:{feat:1,n:['Clever fingers','Usta parmak'],d:['+3 on locks, pockets and quiet steps; +20% gold','Kilit, cep ve sessiz adıma +3; altın +%20'],ck:{dex:3},f:{gold:20}},
    scholar:{feat:1,n:['Read it somewhere','Bir yerde okumuştum'],d:['+3 on lore and on reading people','Bilgiye ve insan sarrafı olmaya +3'],ck:{int:3,wis:3}},
    // what a folk or a past gives
    k_ova:{n:['Plains luck','Ova şansı'],d:['One missed blow a fight is rolled again; +1 when talking','Dövüşte bir ıska yeniden atılır; konuşmaya +1'],f:{luck:1},ck:{cha:1}},
    k_dag:{n:['Hill-born','Dağ soyu'],d:['+1 guard, +1 health a level','+1 zırh, seviye başına +1 can'],ac:1,f:{vit:1}},
    k_orman:{n:['Antlered folk','Boynuz soyu'],d:['+1 step; mend a little every turn','+1 adım; her tur biraz iyileş'],spd:1,f:{regen:2}},
    k_kor:{n:['Emberkin','Kor soyu'],d:['Fire hardly hurts you; elements +10%','Ateş az işler; elementler +%10'],res:['fire'],f:{elem:10}},
    k_tuz:{n:['Saltfolk','Tuz soyu'],d:['Cold hardly hurts you; you heal 20% more','Soğuk az işler; %20 fazla iyileştirirsin'],res:['ice'],f:{healx:20}},
    k_kar:{n:['Snow giants\' kin','Kar soyu'],d:['+2 health a level; pushes fly further','Seviye başına +2 can; ittiğin fazla uçar'],f:{vit:2,pushx:1}},
    b_bekci:{n:['Hearth guard','Ocak bekçisi'],d:['+6 health, +2 on standing firm','+6 can, güç işlerine +2'],hp:6,ck:{str:2}},
    b_hirsiz:{n:['Thief','Hırsız'],d:['+3 on locks and quiet steps','Kilide ve sessiz adıma +3'],ck:{dex:3}},
    b_cirak:{n:['Apprentice','Çırak'],d:['+3 on lore','Bilgiye +3'],ck:{int:3}},
    b_tuccar:{n:['Pedlar\'s child','Çerçi çocuğu'],d:['+2 when talking, +25% gold','Konuşmaya +2, altın +%25'],ck:{cha:2},f:{gold:25}},
    b_asker:{n:['Deserter','Asker kaçağı'],d:['+1 to hit, goes earlier','+1 isabet, sıraya +2'],hit:1,ini:2},
    b_coban:{n:['Shepherd','Çoban'],d:['+3 on reading people and beasts','İnsanı ve hayvanı anlamaya +3'],ck:{wis:3}},
    // what a bond at its fullest gives
    bond:{n:['Bond','Gönül bağı'],d:['+1 to hit, +1 guard, +2 damage','+1 isabet, +1 zırh, +2 hasar'],hit:1,ac:1,dmg:2}});
  // ---------------------------------------------------------------- the callings
  const H=(hp,up,ac,spd,m,str,dex,con,int,wis,cha)=>({hp,up,ac,spd,m,s:{str,dex,con,int,wis,cha}});
  Object.assign(HERO,{ozan:H(10,6,13,6,'cha',0,2,1,1,1,3),isik:H(12,7,15,5,'wis',2,0,2,1,3,1),olu:H(9,6,12,5,'int',0,1,1,3,2,0),mucit:H(9,6,14,5,'int',0,3,1,3,0,0),yel:H(11,7,14,8,'dex',1,3,1,0,2,0),kis:H(9,6,13,5,'int',0,1,1,3,1,1),tunc:H(18,9,16,4,'str',3,0,3,1,0,0),haydut:H(15,8,14,5,'str',3,0,2,0,1,2),kurt:H(12,7,13,8,'dex',2,3,2,0,2,0)});
  Object.assign(PICK,{ozan:['saz','warsong','satire'],isik:['mace','lantern','glare'],olu:['gbolt','arise','hex'],mucit:['pistol','turret','oilcan'],yel:['fist','kick','gale'],kis:['shard','frost','veil'],tunc:['anvil','shove','plating'],haydut:['maul','chainhook','bark'],kurt:['wbite','pounce','whowl']});
  /** Three roads of four steps for each. */
  const R=(n,i,...k)=>({n,i,k});
  const CLS={
    defne:{n:['Guardian','Muhafız'],d:['Shield and sword; stands where others fall','Kalkan ve kılıç; başkasının düştüğü yerde durur'],w:'shield',r:[R(['Bulwark','Kale'],'wall','wall','iron','oath','unbow'),R(['Dawn','Şafak'],'sun','charge','dawn','judge','radiant'),R(['Breaker','Kırıcı'],'hammer','cleave','crush','spin','again')]},
    kuzgun:{n:['Shadow','Gölge'],d:['Two knives, from behind','İki bıçak, hep arkadan'],w:'hood',r:[R(['Knife','Bıçak'],'knife','back','mark','twin','exe'),R(['Smoke','Duman'],'cloud','smoke','step','shade','vanish'),R(['Venom','Zehir'],'drop','venom','dot','fan','dance')]},
    lale:{n:['Fire weaver','Ateş ustası'],d:['Burns whole corners of the board','Tahtanın bir köşesini topluca yakar'],w:'flame',r:[R(['Blaze','Yangın'],'fire','ball','pyro','radiant','meteor'),R(['Storm','Fırtına'],'bolt','chain','blink','cdr','storm'),R(['Phoenix','Anka'],'sun','ward','coat','smoke','phoenix')]},
    selvi:{n:['Root shaman','Kök şamanı'],d:['Heals, holds, and turns into a bear','İyileştirir, tutar, ayıya dönüşür'],w:'leaf',r:[R(['Spring','Bahar'],'flower','bless','healx','bloom','raise'),R(['Beast','Hayvan'],'paw','wolf','bear','summon','quake'),R(['Thorn','Diken'],'root','thorn','dot','swarm','prey')]},
    boran:{n:['Axebearer','Balta eri'],d:['The angrier, the better','Ne kadar kızgın, o kadar iyi'],w:'arc',r:[R(['Blood','Kan'],'drop','blood','leech','low','endless'),R(['Mountain','Dağ'],'quake','throw','roar','big','split'),R(['Whirl','Kasırga'],'arc','cleave','charge','spin','again')]},
    mirna:{n:['Ranger','İzci'],d:['One arrow, one answer','Bir ok, bir cevap'],w:'line',r:[R(['Marksman','Keskin nişan'],'eye','pierce','far','mark','icearrow'),R(['Hunter','Avcı'],'trap','pin','spring','prey','hunter'),R(['Hail','Dolu'],'fan','twinshot','knife','crit','rain')]},
    ozan:{n:['Bard','Âşık'],d:['Lifts friends, shames foes, plays through it all','Dostu coşturur, düşmanı utandırır, hiç susmaz'],w:'note',r:[R(['Epic','Destan'],'sun','anthem','encore','aura','vanish'),R(['Lament','Ağıt'],'moon','lull','cdr','dirge','discord'),R(['Duel','Atışma'],'twin','rapier','ctr','lucky2','again')]},
    isik:{n:['Lightkeeper','Işık bekçisi'],d:['A mace in one hand, a lantern in the other','Bir elinde topuz, bir elinde fener'],w:'lamp',r:[R(['Hearth','Ocak'],'heart','bloom','healx','cleanse','raise'),R(['Wrath','Öfke'],'hammer','smite','radiant','judge','pillar'),R(['Watch','Nöbet'],'shield','glass','iron','wall','regen')]},
    olu:{n:['Gravespeaker','Ölü dostu'],d:['Asks the dead politely','Ölülerden kibarca rica eder'],w:'skull',r:[R(['Company','Ahali'],'skull','summon','bonestorm','oldguard','aura'),R(['Tithe','Pay'],'drop','sip','soul','trade','harvest'),R(['Dread','Korku'],'moon','grasp','omen','exe','doom')]},
    mucit:{n:['Tinkerer','Mucit'],d:['Bombs, traps and a small gun that shoots by itself','Bomba, tuzak ve kendi ateş eden küçük bir top'],w:'gear',r:[R(['Powder','Barut'],'bomb','grenade','pyro','radiant','cluster'),R(['Machines','Makine'],'gear','repair','summon','mender','tesla'),R(['Traps','Tuzak'],'trap','snare','netgun','surf','magnet')]},
    yel:{n:['Windfist','Yel yumruğu'],d:['No weapon; never where you strike','Silahı yok; vurduğun yerde hiç değil'],w:'fist',r:[R(['Gale','Bora'],'cloud','cyclone','flurry','comet','again'),R(['Water','Su'],'drop','noopp','ctr','palm','breath'),R(['Mountain','Dağ'],'shield','stone','dr','pushx','dragonfist')]},
    kis:{n:['Winter witch','Kış cadısı'],d:['Slows, freezes, shatters','Yavaşlatır, dondurur, kırar'],w:'snow',r:[R(['Blizzard','Tipi'],'snow','glacier','radiant','storm','avalanche'),R(['Mirror','Ayna'],'twin','mirror2','blink','summon','shatter'),R(['Frost','Don'],'heart','winterheart','frostguard','prey','freeze')]},
    tunc:{n:['Brass warden','Tunç bekçi'],d:['A furnace that learned to stand up','Ayağa kalkmayı öğrenmiş bir ocak'],w:'hammer',r:[R(['Anvil','Örs'],'hammer','stomp','pushx','crush','split'),R(['Plate','Plaka'],'shield','guard','dr','wall','regen'),R(['Furnace','Ocak'],'fire','vent','pyro','overheat','meltdown')]},
    haydut:{n:['Brigand','Haydut başı'],d:['A chain, a maul and loud friends','Zincir, balyoz ve gürültülü arkadaşlar'],w:'hook',r:[R(['Bully','Kabadayı'],'skull','headbutt','pushx','throw','wreck'),R(['Boss','Reis'],'horn','aura','orders','summon','thugs'),R(['Old bear','Kocamış ayı'],'shield','guard','big','low','endless')]},
    kurt:{n:['Wolf','Kurt'],d:['Good dog','Aferin oğlum'],w:'paw',r:[R(['Hunt','Av'],'fang','rend','back','dawn','throat'),R(['Pack','Sürü'],'paw','pack','aura','big','roar'),R(['Ghost wolf','Hayalet kurt'],'moon','hide','shade','frostbite','exe')]}};
  PS.lucky2={n:['Quick ear','Kulağı delik'],d:['Two missed blows a fight are rolled again','Dövüşte iki ıska yeniden atılır'],f:{luck:2}};
  PS.lucky2.f.luck=2;
  /** Everyone who may walk with the party. cls: their calling; at: from which stop of the road (the first six come by themselves). */
  const CAST={
    sen:{cls:'defne'},defne:{cls:'defne',at:0,like:['kind','law'],hate:['cruel','steal']},kuzgun:{cls:'kuzgun',at:0,like:['sly','steal','joke'],hate:['law']},lale:{cls:'lale',at:1,like:['lore','bold','joke'],hate:['greed']},selvi:{cls:'selvi',at:3,like:['kind','lore'],hate:['cruel','greed']},boran:{cls:'boran',at:9,like:['bold','joke'],hate:['sly']},mirna:{cls:'mirna',at:11,like:['sly','law'],hate:['cruel']},
    tekin:{cls:'ozan',like:['joke','kind'],hate:['cruel','law']},nefise:{cls:'isik',like:['kind','law'],hate:['steal','greed']},mahir:{cls:'olu',like:['lore','law'],hate:['cruel','bold']},civata:{cls:'mucit',like:['joke','greed'],hate:['law']},seher:{cls:'yel',like:['bold','kind'],hate:['greed','sly']},duman:{cls:'kurt',like:['kind','bold'],hate:['cruel']},gorm:{cls:'haydut',like:['greed','bold'],hate:['law']},ors:{cls:'tunc',like:['kind','lore'],hate:['cruel']},yelda:{cls:'kis',like:['sly','lore'],hate:['joke']}};
  // ---------------------------------------------------------------- more to wear
  for(const k in IT)IT[k].id=k;
  Object.assign(IT,{
    // weapons
    club1:{s:'w',n:['Table leg','Masa bacağı'],v:1,dmg:1,f:{pushx:1}},hook1:{s:'w',n:['Fishhook','Olta iğnesi'],v:2,dmg:1,leech:1},
    lullab:{s:'w',n:['Hush','Sus'],v:3,dmg:1,hit:1,on:'slow'},redtooth:{s:'w',n:['Red tooth','Kızıl diş'],v:3,dmg:2,f:{prey:15}},
    twinf:{s:'w',n:['Two-faced','İki yüzlü'],v:4,dmg:2,f:{back:1}},graveiron:{s:'w',n:['Grave iron','Mezar demiri'],v:4,dmg:2,f:{soul:6}},
    comet1:{s:'w',n:['Comet tail','Kuyruklu yıldız'],v:5,dmg:3,on:'burn',f:{elem:15}},last:{s:'w',n:['The last word','Son söz'],v:5,dmg:3,f:{exe:25}},
    nightin:{s:'w',n:['Nightingale','Bülbül'],v:5,dmg:3,hit:1,f:{luck:1}},hearthb:{s:'w',n:['Hearthbrand','Ocak demiri'],v:6,dmg:5,hit:1,on:'burn',f:{again:1}},
    winterm:{s:'w',n:['Winter\'s memory','Kışın hatırası'],v:6,dmg:5,on:'slow',f:{elem:25}},kingsd:{s:'w',n:['Kingsdebt','Kral borcu'],v:6,dmg:4,hit:2,cr:1,f:{kb:1}},
    // body
    apron:{s:'b',n:['Smith\'s apron','Demirci önlüğü'],v:1,hp:8},cloak1:{s:'b',n:['Pedlar\'s coat','Çerçi paltosu'],v:2,ac:1,hp:4,spd:1},
    briar:{s:'b',n:['Briar coat','Böğürtlen ceket'],v:3,ac:1,hp:6,start:{thorns:4}},moth:{s:'b',n:['Moth silk','Güve ipeği'],v:3,ac:1,f:{noopp:1}},
    bellm:{s:'b',n:['Bell metal','Çan tuncu'],v:4,ac:3,spd:-1,f:{dr:5}},shroud:{s:'b',n:['Borrowed shroud','Ödünç kefen'],v:4,ac:1,hp:10,start:{hide:1}},
    dragonh:{s:'b',n:['Hatchling hide','Yavru ejder derisi'],v:5,ac:2,hp:14,res:['fire']},oathp:{s:'b',n:['Oath plate','Yemin zırhı'],v:6,ac:4,f:{dr:8}},embersilk:{s:'b',n:['Ember silk','Köz ipeği'],v:6,ac:2,hp:14,f:{elem:20}},
    // charms and rings
    thimble:{s:'c',n:['Thimble','Yüksük'],v:1,ac:1},coinh:{s:'c',n:['Holed coin','Delik para'],v:1,f:{gold:15}},
    clover:{s:'c',n:['Pressed clover','Kurutulmuş yonca'],v:3,f:{luck:2}},wasp:{s:'c',n:['Wasp in amber','Kehribarda arı'],v:3,dmg:1,f:{dot:1}},
    bird:{s:'c',n:['Brass bird','Pirinç kuş'],v:4,ini:4,f:{summon:25}},tear:{s:'c',n:['Dried tear','Kurumuş gözyaşı'],v:4,f:{healx:30}},
    hourg:{s:'c',n:['Cracked hourglass','Çatlak kum saati'],v:5,f:{cdr:1}},eyeq:{s:'c',n:['Weaver\'s eye','Dokuyucunun gözü'],v:5,hit:1,f:{far:1,prey:10}},embert:{s:'c',n:['Warm splinter','Ilık kıymık'],v:6,dmg:2,f:{again:1}},
    // heads
    cap1:{s:'h',n:['Wool cap','Yün başlık'],v:1,hp:5},hood1:{s:'h',n:['Rain hood','Yağmur kukuletası'],v:2,hp:4,ini:3},
    ironc:{s:'h',n:['Iron cap','Demir takke'],v:2,ac:1},hornh:{s:'h',n:['Horned helm','Boynuzlu miğfer'],v:3,ac:1,dmg:1},
    owlm:{s:'h',n:['Owl mask','Baykuş maskesi'],v:3,hit:1,ck:{wis:2}},barwig:{s:'h',n:['Borrowed wig','Ödünç peruk'],v:3,ck:{cha:3}},
    saintl:{s:'h',n:['Keeper\'s halo','Bekçi halesi'],v:4,ac:1,f:{healx:20}},frostc:{s:'h',n:['Frost circlet','Kırağı tacı'],v:4,res:['ice'],f:{elem:12}},
    skullh:{s:'h',n:['Knight\'s visor','Boş şövalye siperi'],v:5,ac:2,hp:8},stormh:{s:'h',n:['Storm crown','Fırtına tacı'],v:5,f:{cdr:1},hit:1},tinc:{s:'h',n:['Tin crown','Teneke taç'],v:6,ac:2,hp:12,f:{luck:2}}});
  for(const k in IT){IT[k].id=k;if(!Array.isArray(IT[k].res)&&IT[k].res)IT[k].res=[IT[k].res]}
  const FEATS=Object.keys(PS).filter(k=>PS[k].feat),SLOT='wbch';
  const isPs=k=>!!PS[k];
  // ---------------------------------------------------------------- growing
  const XP=[0,0,100,360,700,1360,1900,2860,4000,5320,6820,8700,11000],MAX=12;
  const lvOf=x=>{let l=1;while(l<MAX&&x>=XP[l+1])l++;return l};
  /** Steps still open to one who has learned [sk]: the next on each road that the level allows. */
  const NEED=[2,4,6,8];
  const have=(h,k)=>(h.sk||[]).includes(k)||(h.ps||[]).includes(k);
  const open=(h,cls,lv)=>CLS[cls].r.flatMap(r=>{const i=r.k.findIndex(k=>!have(h,k));return i>=0&&lv>=NEED[i]?[r.k[i]]:[]});
  const spent=h=>(h.sk||[]).length+(h.ps||[]).filter(k=>!PS[k].feat&&!/^[kb]_|^bond$/.test(k)).length+Object.values(h.rk||{}).reduce((a,b)=>a+b,0);
  const points=(h,lv)=>lv-1+(h.xp||0)-spent(h);
  const feats=(h,lv)=>(lv>=4)+(lv>=8)+(lv>=12)-(h.ps||[]).filter(k=>PS[k].feat).length-Math.round(Object.values(h.ab||{}).reduce((a,b)=>a+b,0)/2-(h.ab0||0)/2);
  const canRank=(h,cls,k,lv)=>{const q=(h.rk||{})[k]||0;return(PICK[cls].slice(0,3).includes(k)||(h.sk||[]).includes(k))&&SK[k]&&(q===0?lv>=5:q===1?lv>=8:false)};
  /** Learns by itself, road [p] first: for the modes, the tests and those who would rather not choose. */
  function auto(h,cls,lv,p=0){h.sk=h.sk||[];h.ps=h.ps||[];h.rk=h.rk||{};h.ab=h.ab||{};const r=CLS[cls].r,ord=[p%3,(p+1)%3,(p+2)%3];let g=0;while(points(h,lv)>0&&g++<40){let k=null;for(const i of ord){const o=open(h,cls,lv).find(q=>r[i].k.includes(q));if(o){k=o;break}}if(k)(isPs(k)?h.ps:h.sk).push(k);else{const c=[PICK[cls][0],...h.sk,...PICK[cls].slice(1,3)].find(q=>canRank(h,cls,q,lv));if(!c)break;h.rk[c]=(h.rk[c]||0)+1}}
    const m=HERO[cls].m,fs=['tough','keen','lucky','shieldf','hunterb','vamp','ember'];g=0;while(feats(h,lv)>0&&g++<5){if(!(h.ab[m]>0)){h.ab[m]=(h.ab[m]||0)+2}else{const f=fs.find(q=>!h.ps.includes(q));h.ps.push(f)}}return h}
  /** How much more the road asks of a party that has learned all this: [n] of them at stop [i], [over] levels above what is met there. */
  const ease=(i,n=4,over=0,ch=1)=>{const c=Math.pow(n/(i<1?3:4),.75),o=1+.06*Math.max(0,over);return[c*o*(1+Math.min(EH[ch],i*EH[ch]/9)),(.4+.6*c)*o*(1+Math.min(EG[ch],i*EG[ch]/9)),c*o]},EH=[.3,.65,.8],EG=[.08,.4,.5];
  return{ease,CLS,CAST,PS,FEATS,XP,MAX,lvOf,open,points,feats,canRank,auto,isPs,have,SLOT,NEED,KIN:['ova','dag','orman','kor','tuz','kar'],PAST:['bekci','hirsiz','cirak','tuccar','asker','coban']}})();
if(typeof module!=='undefined')module.exports=Kit;
