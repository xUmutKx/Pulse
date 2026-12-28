'use strict';
/* Items, crops, fish, recipes, craft. n:[en,tr] c:kind p:price e:energy i:[icon shape,colour,colour2] */
const IT={};
const add=(id,en,tr,c,p,e,i,o)=>{IT[id]=Object.assign({id,n:[en,tr],c,p,e,i},o||{})};
/* id,en,tr,seasons,days,regrow,seed,sell,energy,form,fruit colour,icon,leaf colour */
const CROPS={};
[['turp','Radish','Turp','0',4,0,20,38,20,'root','#d83a5a','root'],
['yesilsogan','Spring onion','Taze soğan','0',4,0,15,29,14,'blade','#e8f0d8','leek'],
['marul','Lettuce','Marul','0',5,0,22,44,18,'head','#8fd05a','leafy'],
['havuc','Carrot','Havuç','02',5,0,25,49,24,'root','#f0862e','root'],
['ispanak','Spinach','Ispanak','03',6,0,28,58,26,'head','#3f8f4a','leafy'],
['sarimsak','Garlic','Sarımsak','0',5,0,32,62,14,'blade','#f4ece0','bulb'],
['patates','Potato','Patates','0',6,0,45,82,28,'root','#c89a5a','potato'],
['lale','Tulip','Lale','0',6,0,25,56,0,'flower','#e8485a','flower'],
['bezelye','Pea','Bezelye','0',9,3,60,40,20,'trellis','#7cc84a','pod'],
['cilek','Strawberry','Çilek','0',8,4,100,96,36,'bushlow','#e8323e','straw'],
['enginar','Artichoke','Enginar','0',10,0,80,170,34,'stalkhead','#7a9a6a','artichoke'],
['bugday','Wheat','Buğday','012',4,0,12,27,0,'grain','#e8c050','grain'],
['domates','Tomato','Domates','1',10,3,55,52,22,'stake','#e23a2e','round'],
['biber','Green pepper','Sivri biber','1',6,3,45,36,16,'bush','#5ab040','pepper'],
['acibiber','Hot pepper','Acı biber','1',6,3,50,42,8,'bush','#e02a2a','pepper'],
['patlican','Aubergine','Patlıcan','12',7,4,48,56,26,'bush','#5a2f7a','aubergine'],
['kabak','Courgette','Kabak','1',6,3,42,38,24,'vine','#8ab84a','long'],
['salatalik','Cucumber','Salatalık','1',7,2,52,30,20,'trellis','#4f9a3f','long'],
['misir','Corn','Mısır','12',12,4,110,64,36,'corn','#f2c83a','corn'],
['karpuz','Watermelon','Karpuz','1',12,0,95,270,70,'vine','#3f8f3f','watermelon'],
['kavun','Melon','Kavun','1',11,0,80,215,60,'vine','#f0c860','melon'],
['fasulye','Bean','Fasulye','1',9,3,60,43,22,'trellis','#8ac850','pod'],
['aycicegi','Sunflower','Ayçiçeği','12',8,0,90,130,20,'sun','#f2b82a','sun'],
['bamya','Okra','Bamya','1',8,3,58,46,18,'bush','#7ab84a','okra'],
['pamuk','Cotton','Pamuk','12',9,4,85,66,0,'bush','#fbf8f0','cotton'],
['balkabagi','Pumpkin','Balkabağı','2',13,0,105,330,60,'vine','#e8832a','pumpkin'],
['uzum','Grape','Üzüm','2',10,3,70,85,36,'trellis','#7a3a8a','bunch'],
['lahana','Cabbage','Lahana','2',9,0,75,165,40,'head','#b0d88a','cabbage'],
['pirasa','Leek','Pırasa','23',7,0,38,82,26,'blade','#d8e8c0','leek'],
['karnabahar','Cauliflower','Karnabahar','2',11,0,80,195,42,'head','#f8f0dc','cauli'],
['pancar','Beetroot','Pancar','2',6,0,26,72,28,'root','#a02a5a','root'],
['kereviz','Celeriac','Kereviz','2',8,0,48,112,26,'root','#d8c89a','potato'],
['mercimek','Lentil','Mercimek','2',7,3,55,34,24,'bush','#e0743a','grainbag'],
['nohut','Chickpea','Nohut','2',8,3,58,40,26,'bush','#e8c884','grainbag'],
['safran','Saffron crocus','Safran','2',12,0,240,560,4,'flower','#9a5ad0','saffron'],
['kasimpati','Chrysanthemum','Kasımpatı','2',7,0,40,98,0,'flower','#e8a82a','daisy'],
['karalahana','Collard','Karalahana','3',7,0,36,86,28,'head','#2f6a4a','leafy'],
['kuzukulagi','Sorrel','Kuzukulağı','3',5,2,48,28,14,'head','#6ab04a','leaf'],
['bruksel','Sprouts','Brüksel lahanası','3',10,4,85,72,24,'stalkhead','#7ab85a','sprouts'],
['kardelen','Snowdrop','Kardelen','3',8,0,45,118,0,'flower','#f8fcff','drop']
].forEach(a=>{const[id,en,tr,s,d,rg,sp,p,e,form,col,ic]=a;CROPS[id]={id,s,d,rg,form,col};add(id,en,tr,form==='flower'||id==='aycicegi'?'cicek':['cilek','karpuz','kavun','uzum'].includes(id)?'meyve':'sebze',p,e,[ic,col]);add('t_'+id,en+' seeds',tr+' tohumu','tohum',sp>>1,0,['seeds',col],{buy:sp,crop:id})});
/* fruit trees */
const TREES={kiraz:['Cherry','Kiraz','0',90,38,900],zeytin:['Olive','Zeytin','23',70,14,1100],incir:['Fig','İncir','1',105,40,1000],elma:['Apple','Elma','2',95,38,900],nar:['Pomegranate','Nar','2',130,42,1200],ceviz:['Walnut','Ceviz','2',85,26,1000]};
for(const k in TREES){const q=TREES[k];add(k,q[0],q[1],'meyve',q[3],q[4],[k==='zeytin'?'olive':k==='ceviz'?'nut':k==='kiraz'?'cherry':'round',{kiraz:'#c8203c',zeytin:'#5a6a34',incir:'#6a3f72',elma:'#d8433a',nar:'#c03040',ceviz:'#a87848'}[k]]);add('f_'+k,q[0]+' sapling',q[1]+' fidanı','fidan',q[5]>>2,0,['sapling','#5a9a45'],{buy:q[5],tree:k})}
/* wild things: seasons and maps where they grow */
const FORAGE=[['isirgan','Nettle','Isırgan','012','of',22,14,'leaf','#4f9a4a'],['cigdem','Crocus','Çiğdem','0','of',34,0,'daisy','#b090e8'],['madimak','Wild greens','Madımak','0','fy',28,16,'leafy','#6ab04a'],['kuzugobegi','Morel','Kuzugöbeği','0','oy',95,20,'mush','#a87848'],
['kekik','Thyme','Kekik','1','fy',32,6,'herb','#8aa85a'],['papatya','Chamomile','Papatya','1','ofy',30,0,'daisy','#ffffff'],['bogurtlen','Blackberry','Böğürtlen','1','of',30,22,'berries','#4a2a5a'],['kapari','Caper','Kapari','1','ly',58,6,'berries','#6a8a3a'],['sumak','Sumac','Sumak','12','oy',44,6,'bunch','#a02a34'],
['kestane','Chestnut','Kestane','2','o',48,28,'nut','#7a3a24'],['findik','Hazelnut','Fındık','2','of',42,24,'nut','#b8783a'],['kanlica','Saffron milk cap','Kanlıca','2','oy',74,24,'mush','#e08a4a'],['kusburnu','Rosehip','Kuşburnu','2','fy',40,16,'berries','#e04a2a'],['alic','Hawthorn','Alıç','2','oy',38,16,'berries','#e89a2a'],
['ardic','Juniper berry','Ardıç','3','oy',50,6,'berries','#4a5a8a'],['salep','Orchid root','Salep kökü','3','oy',110,10,'potato','#e0cc9a'],['kismantari','Velvet foot','Kış mantarı','3','of',66,20,'mush','#d8a04a'],['ciris','Foxtail lily','Çiriş','3','fl',46,16,'leek','#8ab86a'],
['midye','Lake mussel','Göl midyesi','0123','l',36,12,'shell','#5a6a8a'],['yabanmersini','Bilberry','Yaban mersini','12','y',52,26,'berries','#4a5ab0'],['adacayi','Sage','Adaçayı','012','y',48,4,'herb','#a8b8a0']];
FORAGE.forEach(a=>add(a[0],a[1],a[2],'yaban',a[5],a[6],[a[7],a[8]]));
/* materials */
[['odun','Wood','Odun',3,['wood','#a87848']],['sertodun','Hardwood','Meşe kerestesi',22,['wood','#6a3a2a']],['tas','Stone','Taş',3,['stone','#8a8a94']],['lif','Fibre','Ot lifi',1,['fibre','#7aa84a']],['recine','Resin','Reçine',12,['drop1','#e89a2a']],['kil','Clay','Kil',14,['stone','#b8704a']],['saman','Hay','Saman',8,['hay','#d8b850'],{buy:20}],
['komur','Coal','Kömür',14,['ore','#2a2630']],['bakirc','Copper ore','Bakır cevheri',8,['ore','#d0804a']],['demirc','Iron ore','Demir cevheri',14,['ore','#a0a8bc']],['altinc','Gold ore','Altın cevheri',28,['ore','#f0bc3a']],
['bakir','Copper bar','Bakır külçe',62,['bar','#d0804a']],['demir','Iron bar','Demir külçe',120,['bar','#a8b0c0']],['altin','Gold bar','Altın külçe',250,['bar','#f0bc3a']],
['camur','Mud clump','Çamur topağı',8,['stone','#6a4a34']],['kabuk','Beetle shell','Böcek kabuğu',16,['shell','#4a6a6a']],['spor','Glow spore','Işıldayan spor',20,['drop1','#6ae0b0']],['kor','Ember heart','Kor yüreği',34,['drop1','#f06a2a']],['zar','Bat wing','Yarasa kanadı',14,['wing','#5a4a6a']]
].forEach(a=>add(a[0],a[1],a[2],'madde',a[3],0,a[4],a[5]));
[['ametist','Amethyst','Ametist',110,'#9a5ad8'],['firuze','Turquoise','Firuze',160,'#3fb8b0'],['yakut','Ruby','Yakut',260,'#e03a4e'],['kuvars','Quartz','Kuvars',48,'#e8e8f8'],['sutasi','Water stone','Su taşı',420,'#4a9ae0']].forEach(a=>add(a[0],a[1],a[2],'tas',a[3],0,['gem',a[4]]));
/* animals' */
[['yumurta','Egg','Yumurta',48,20,['egg','#f4e2c8']],['ordeky','Duck egg','Ördek yumurtası',92,28,['egg','#c8dcd0']],['tuy','Goose down','Kaz tüyü',150,0,['feather','#ffffff']],['sut','Milk','Süt',115,30,['milk','#ffffff']],['kecisut','Goat milk','Keçi sütü',185,34,['milk','#f4ead0']],['yun','Wool','Yün',290,0,['wool','#f8f0e0']]
].forEach(a=>add(a[0],a[1],a[2],'hayvan',a[3],a[4],a[5]));
/* made goods; "x:y" ids carry what they were made of */
[['tursu','Pickles','Turşu',90,24,['jar','#8ab04a']],['recel','Jam','Reçel',110,34,['jar','#c8324a']],['kuru','Dried','Kurusu',60,20,['dried','#c87a3a']]].forEach(a=>add(a[0],a[1],a[2],'imal',a[3],a[4],a[5]));
[['peynir','Cheese','Peynir',215,44,['cheese','#f8e8a8']],['kecipeynir','Goat cheese','Keçi peyniri',345,48,['cheese','#fbf6e4']],['tereyag','Butter','Tereyağı',205,30,['butter','#f8dc7a']],['yogurt','Yoghurt','Yoğurt',150,34,['bowlw','#ffffff'],{buy:190}],['kumas','Cloth','Kumaş',470,0,['cloth','#c8485a']],['bal','Honey','Bal',165,36,['jar','#f0a82a']],['pekmez','Grape syrup','Pekmez',260,46,['bottle','#5a2430']],['salca','Tomato paste','Salça',150,16,['jar','#c8281e']],['zeytinyag','Olive oil','Zeytinyağı',210,12,['bottle','#b8b03a']],['aycicekyag','Sunflower oil','Ayçiçek yağı',190,10,['bottle','#f0c83a'],{buy:120}],
['un','Flour','Un',45,0,['sack','#f8f0e0'],{buy:60}],['bulgur','Bulgur','Bulgur',40,0,['sack','#d8a85a'],{buy:55}],['pirinc','Rice','Pirinç',45,0,['sack','#ffffff'],{buy:70}],['seker','Sugar','Şeker',40,8,['sack','#f0f4fa'],{buy:60}],['cay','Tea leaves','Çay',45,0,['tin','#a83a34'],{buy:60}],['kahve','Coffee','Kahve',70,0,['tin','#6a3a24'],{buy:90}]
].forEach(a=>add(a[0],a[1],a[2],'imal',a[3],a[4],a[5],a[6]));
/* fish: place (l lake, s stream when it runs, y highland pond, m mine), seasons, hours, weather, strength 1-10, price, cm */
const FISH={};
[['sazan','Carp','Sazan','ly','012',6,26,'',2,32,[30,70],'#b08a4a'],['kefal','Chub','Tatlı su kefali','ls','0123',6,20,'',3,42,[20,50],'#8a9aa0'],['inci','Bleak','İnci balığı','ls','01',6,14,'',1,24,[8,18],'#b8ccd8'],['kizilkanat','Rudd','Kızılkanat','ly','12',8,20,'',3,52,[15,35],'#c8a050'],['havuz','Crucian','Havuz balığı','ly','012',6,26,'r',2,46,[12,30],'#d09a3a'],
['capak','Bream','Çapak balığı','l','01',16,26,'',4,64,[25,55],'#98886a'],['levrek','Perch','Tatlı su levreği','ls','23',6,20,'',4,72,[15,40],'#6a8a4a'],['kadife','Tench','Kadife balığı','ly','1',18,26,'',5,90,[20,50],'#5a7a3a'],['turna','Pike','Turna','l','023',6,18,'',7,150,[45,110],'#5f7a4f'],['sudak','Zander','Sudak','l','23',16,26,'',6,130,[40,90],'#8a8a6a'],
['yayin','Catfish','Yayın','ls','012',18,26,'r',8,220,[70,190],'#4a4a4f'],['yilan','Eel','Yılan balığı','ls','02',18,26,'r',7,160,[40,100],'#4a5a3a'],['kaya','Goby','Kaya balığı','ls','0123',6,26,'',2,30,[6,16],'#8a6a4a'],['kerevit','Crayfish','Kerevit','ls','12',18,26,'',4,110,[8,18],'#a8402a'],
['alabalik','Trout','Alabalık','sy','0123',6,20,'',5,115,[20,55],'#b89a6a'],['golge','Grayling','Gölge balığı','sy','03',6,16,'',6,145,[20,45],'#8a8aa8'],['kirmizibenek','Red-spot trout','Kırmızı benekli','sy','02',6,12,'',7,210,[25,60],'#c0a060'],['derebasi','Barbel','Bıyıklı','s','12',8,24,'',5,120,[25,70],'#a89050'],['buz','Ice smelt','Buz balığı','ly','3',6,26,'',4,85,[10,22],'#b8dcf0'],
['korbalik','Blind cave fish','Kör balık','m','0123',0,30,'',5,135,[8,20],'#f0c8c8'],['kristal','Crystal fish','Kristal balığı','m','0123',0,30,'',7,260,[12,30],'#8ae0e0'],['korat','Ember fish','Kor balığı','m','0123',0,30,'',9,420,[15,40],'#f0702a'],
['kocabiyik','Old Whiskers','Koca Bıyık','l','1',20,26,'r',10,2400,[210,240],'#3a3a44',1],['degirmenci','The Miller','Değirmenci','s','02',6,10,'',10,2800,[88,104],'#d8a83a',1]
].forEach(a=>{const[id,en,tr,w,s,h0,h1,wt,st,p,cm,col,leg]=a;FISH[id]={id,w,s,h0,h1,wt,st,cm,col,leg};add(id,en,tr,'balik',p,id==='kerevit'?14:18,['fish',col],{leg})});
[['cizme','Old boot','Eski çizme',['boot','#6a4a34']],['teneke','Rusty tin','Paslı teneke',['tin','#8a5a4a']],['gazete','Wet newspaper','Islak gazete',['paper','#d8d0bc']]].forEach(a=>add(a[0],a[1],a[2],'cop',1,0,a[3]));
/* dishes: [id,en,tr,{needs},icon,energy,price,buff,where]  @egg @milk @fish @veg @fruit any; buff:[kind,amount,hours] */
const DISH={};
[['menemen','Menemen','Menemen',{'@egg':2,domates:1,biber:1},['pan','#e8602e','#f8d85a'],90,190,0,'s'],
['cacik','Cacık','Cacık',{yogurt:1,salatalik:1,sarimsak:1},['soup','#f4f8ec','#7ab85a'],80,250,['hiz',1,5],'s'],
['mercimekc','Lentil soup','Mercimek çorbası',{mercimek:2,havuc:1},['soup','#e8923a','#f8e0a0'],95,150,0,'s'],
['coban','Shepherd’s salad','Çoban salatası',{domates:1,salatalik:1,yesilsogan:1},['salad','#e0402e','#6ab04a'],85,150,0,'s'],
['sahanda','Fried eggs','Sahanda yumurta',{'@egg':2},['pan','#fdf6e8','#f8b82a'],60,120,0,'s'],
['pide','Flat pide','Pide',{un:1,peynir:1},['pide','#e0a860','#f8e8a8'],120,330,0,'s'],
['tarhana','Tarhana','Tarhana çorbası',{un:1,yogurt:1,domates:1},['soup','#d8743a','#f0d0a0'],115,320,['madenci',1,6],'cemal'],
['gozleme','Gözleme','Gözleme',{un:1,ispanak:1,peynir:1},['wrap','#e8c890','#4f8f4a'],150,410,['ciftci',1,6],'zehra'],
['simit','Simit','Simit',{un:1,pekmez:1},['ring','#b8682e','#f8e8c0'],110,340,['hiz',1,4],'zehra'],
['borek','Börek','Börek',{un:1,'@egg':1,peynir:1},['pie','#e8b458','#f8e8a8'],160,410,0,'zehra'],
['katmer','Katmer','Katmer',{un:1,tereyag:1,ceviz:1},['wrap','#f0c870','#a87848'],150,430,['hiz',1,6],'zehra'],
['pogaca','Poğaça','Poğaça',{un:1,yogurt:1,peynir:1},['bun','#e8b058','#f8e0a0'],140,460,0,'zehra'],
['kuymak','Kuymak','Kuymak',{misir:1,peynir:1,tereyag:1},['pan','#f8d04a','#fff0a0'],190,600,['madenci',1,8],'bekir'],
['karalahanac','Collard soup','Karalahana çorbası',{karalahana:1,misir:1,fasulye:1},['soup','#4f8a4a','#e8d060'],130,270,['madenci',1,6],'bekir'],
['hamsik','Fried bleak','İnci tava',{inci:3,misir:1},['pan','#e0b060','#b8ccd8'],110,220,['balikci',1,6],'tuna'],
['balikekmek','Fish in bread','Balık ekmek',{'@fish':1,un:1,yesilsogan:1},['sand','#e0a860','#b8ccd8'],130,210,['balikci',1,6],'tuna'],
['bugulama','Steamed fish','Balık buğulama',{levrek:1,domates:1,patates:1},['pan','#e06a3a','#e8dcc0'],170,320,['balikci',2,8],'tuna'],
['kerevits','Crayfish stew','Kerevit güveç',{kerevit:2,biber:1,sarimsak:1},['pot','#c8482a','#f0a060'],180,420,['balikci',2,8],'tuna'],
['dolma','Stuffed peppers','Biber dolması',{biber:2,pirinc:1,yesilsogan:1},['dolma','#6ab04a','#f0e0b0'],150,240,0,'hacer'],
['sarma','Cabbage rolls','Lahana sarması',{lahana:1,pirinc:1,acibiber:1},['rolls','#a8c87a','#e8d0a0'],170,380,['madenci',1,8],'hacer'],
['imambayildi','İmambayıldı','İmambayıldı',{patlican:2,domates:1,sarimsak:1,zeytinyag:1},['boat','#5a2f7a','#e0602e'],210,520,['ciftci',2,8],'hacer'],
['karniyarik','Stuffed aubergine','Karnıyarık',{patlican:2,domates:1,biber:1},['boat','#5a2f7a','#a8502e'],180,300,0,'rifat'],
['turlu','Türlü','Türlü',{patlican:1,kabak:1,bamya:1,patates:1},['pot','#d06a34','#7ab04a'],200,340,['ciftci',1,8],'rifat'],
['mucver','Courgette fritters','Mücver',{kabak:2,'@egg':1,un:1},['fritter','#c89a48','#6a9a4a'],140,260,0,'rifat'],
['enginarz','Artichokes in oil','Zeytinyağlı enginar',{enginar:1,havuc:1,zeytinyag:1},['plate','#a8b878','#f0862e'],180,540,['sans',1,8],'lale'],
['pirasaz','Leeks in oil','Zeytinyağlı pırasa',{pirasa:2,havuc:1,zeytinyag:1},['plate','#b8d090','#f0862e'],170,500,0,'lale'],
['kisir','Kısır','Kısır',{bulgur:1,salca:1,yesilsogan:1,marul:1},['salad','#d06a3a','#7ab04a'],140,350,0,'nilufer'],
['mercimekk','Lentil balls','Mercimek köftesi',{mercimek:2,bulgur:1,yesilsogan:1},['balls','#d0703a','#8ac05a'],150,220,['hiz',1,6],'nilufer'],
['pancars','Beet salad','Pancar salatası',{pancar:2,yogurt:1,ceviz:1},['salad','#b02a6a','#f8f0f4'],140,460,0,'perihan'],
['kabaktatli','Pumpkin dessert','Kabak tatlısı',{balkabagi:1,seker:1,ceviz:1},['plate','#e8832a','#a87848'],200,590,['sans',1,8],'sidika'],
['asure','Aşure','Aşure',{bugday:1,nohut:1,incir:1,nar:1,seker:1},['soup','#e8d0a0','#c03040'],230,520,['sans',2,12],'sidika'],
['ihlamur','Winter tea','Kış çayı',{kusburnu:1,bal:1},['glass','#d86a2a','#f0a82a'],110,300,['hiz',1,6],'sidika'],
['sutlac','Rice pudding','Sütlaç',{'@milk':1,pirinc:1,seker:1},['bowl','#fbf0d8','#b8682e'],160,330,0,'sidika'],
['lokum','Rose delight','Lokum',{seker:2,kusburnu:1},['cubes','#f0a0b8','#ffffff'],90,240,0,'gezgin'],
['baklava','Baklava','Baklava',{un:2,ceviz:2,tereyag:1,bal:1},['baklava','#e0a040','#7ab04a'],280,980,['sans',2,10],'feast'],
['revani','Semolina cake','Revani',{un:1,'@egg':1,yogurt:1,seker:1},['cake','#f0c050','#fff0c0'],180,440,0,'cemal'],
['lokma','Honey drops','Lokma',{un:1,bal:1,aycicekyag:1},['balls','#e0a040','#f8d880'],150,480,['hiz',2,5],'feast'],
['cilekrecel','Strawberry tart','Çilekli turta',{cilek:2,un:1,seker:1},['pie','#e8323e','#f0c080'],170,430,0,'elif'],
['elmatart','Apple pie','Elmalı turta',{elma:2,un:1,seker:1},['pie','#e8b458','#d8433a'],170,420,0,'zehra'],
['patatesk','Roast potatoes','Fırın patates',{patates:2,kekik:1},['pan','#e0b050','#6a8a3a'],120,240,['ciftci',1,5],'veli'],
['mantar','Mushroom sauté','Mantar sote',{kanlica:1,kismantari:1,tereyag:1},['pan','#c88a4a','#f0d890'],150,430,['orman',2,8],'veli'],
['ezogelin','Bride’s soup','Ezogelin',{mercimek:1,bulgur:1,salca:1},['soup','#d85a2a','#f0c080'],150,290,['madenci',2,6],'haydar'],
['kebap','Smith’s skewer','Demirci şişi',{'@veg':3,acibiber:1},['skewer','#c8482a','#6ab04a'],160,240,['guc',2,8],'haydar'],
['ayran','Ayran','Ayran',{yogurt:1},['glass','#ffffff','#f0f4fa'],60,180,0,'s'],
['turkkahve','Turkish coffee','Türk kahvesi',{kahve:1},['cup','#5a3020','#f4ead6'],40,110,['hiz',2,4],'cemal'],
['demlicay','Tea','Demli çay',{cay:1},['glass','#c8482a','#e88a4a'],30,70,['hiz',1,4],'s'],
['serbet','Pomegranate sherbet','Nar şerbeti',{nar:1,seker:1},['glass','#d02a4a','#f08aa0'],120,280,['sans',1,6],'lale'],
['bulgurp','Bulgur pilaf','Bulgur pilavı',{bulgur:1,domates:1,biber:1},['rice','#d8a050','#e0402e'],140,210,0,'veli'],
['dugunp','Wedding rice','Düğün pilavı',{pirinc:2,tereyag:1,nohut:1},['rice','#fbf6e4','#e8c884'],210,450,['sans',1,10],'hacer'],
['degirmene','Mill bread','Değirmen ekmeği',{un:3,sut:1,tereyag:1},['bread','#c8843a','#f0c880'],320,760,['ciftci',3,14],'mill']
].forEach(a=>{const[id,en,tr,need,ic,e,p,b,w]=a;DISH[id]={id,need,b,w};add(id,en,tr,'yemek',p,e,ic,{b})});
const BUFF={hiz:['Speed','Hız'],madenci:['Mining','Maden'],ciftci:['Farming','Çiftçilik'],balikci:['Fishing','Balık'],orman:['Foraging','Orman'],sans:['Luck','Şans'],guc:['Strength','Güç']};
/* craft: needs, where learnt: s start, or [skill,level] or folk id. obj = what stands on the ground */
const CRAFT={};
[['c_sandik','Chest','Sandık',{odun:50},'chest','s'],['c_cit','Fence','Çit',{odun:2},'fence','s',2],['c_tascit','Stone wall','Taş duvar',{tas:3},'stonefence','s',2],['c_korkuluk','Scarecrow','Korkuluk',{odun:30,lif:20,komur:1},'scarecrow','s'],['c_mesale','Torch','Meşale',{odun:2,recine:1},'torch','s',2],
['c_yol','Stone path','Taş yol',{tas:2},'p_tas','s',2],['c_tahta','Wooden path','Tahta yol',{odun:2},'p_tahta','s',2],['c_gubre','Fertiliser','Gübre',{lif:6,camur:1},0,['ciftci',1],3],['c_iyigubre','Rich fertiliser','Has gübre',{komur:1,spor:1,lif:6},0,['ciftci',6],3],['c_hizgubre','Quick compost','Çabuk gübre',{kabuk:1,lif:10},0,['ciftci',4],3],
['c_fis1','Copper sprinkler','Bakır fıskiye',{bakir:1,demir:1},'sprinkler',['ciftci',2]],['c_fis2','Iron sprinkler','Demir fıskiye',{demir:2,kuvars:1,altin:1},'sprinkler',['ciftci',6]],['c_fis3','Gold sprinkler','Altın fıskiye',{altin:2,firuze:1,sutasi:1},'sprinkler',['ciftci',9]],
['c_ocak','Furnace','Eritme ocağı',{tas:25,bakirc:20},'ocak','haydar0'],['c_kup','Pickling jar','Turşu küpü',{kil:8,tas:20,odun:20},'kup',['ciftci',3]],['c_kazan','Jam cauldron','Reçel kazanı',{bakir:4,odun:20},'kazan',['ciftci',4]],['c_kurutma','Drying rack','Kurutma sergisi',{odun:40,lif:20},'kurutma',['orman',2]],
['c_peynir','Cheese press','Peynir teknesi',{odun:45,tas:30,demir:1},'peynir',['ciftci',5]],['c_yayik','Churn','Yayık',{sertodun:4,bakir:1},'yayik',['ciftci',5]],['c_tezgah','Loom','Dokuma tezgâhı',{odun:60,lif:40,recine:3},'tezgah','perihan'],['c_pres','Oil press','Yağ presi',{tas:50,demir:2,sertodun:4},'pres',['ciftci',7]],['c_tohum','Seed maker','Tohum ayıklayıcı',{odun:25,bakir:1,komur:5},'seedm',['ciftci',8]],
['c_kovan','Beehive','Arı kovanı',{odun:40,lif:30,recine:4},'hive','ozan'],['c_lamba','Garden lamp','Bahçe lambası',{demir:1,kuvars:1,recine:2},'lamp',['maden',3]],['c_bomba','Quarry charge','Ocak barutu',{komur:4,demirc:4},0,['maden',4],2],['c_merdiven','Rope ladder','İp merdiven',{odun:40,lif:30},0,['maden',2]],['c_yem','Bait','Yem',{lif:3,camur:1},0,['balikci',1],5],
['c_saksi','Flower pot','Saksı',{kil:2,lif:5},'pot','sidika'],['c_bank','Bench','Bank',{odun:25},'bench','yaren'],['c_kaya','Sun jar','Güneş kavanozu',{kuvars:2,sutasi:1,recine:5},'crystal',['maden',8]],['c_yuzuk','Willow ring','Söğüt yüzüğü',{altin:1,yakut:1,sertodun:5},0,'nizam'],['c_ilac','Herb salve','Ot merhemi',{isirgan:1,recine:1,kekik:1},0,'lale',2]
].forEach(a=>{const[id,en,tr,need,ob,w,k]=a;CRAFT[id]={id,need,w,k:k||1};add(id,en,tr,ob?'esya':id==='c_yuzuk'?'yuzuk':id==='c_ilac'?'ilac':id==='c_yem'?'yem':/gubre/.test(id)?'gubre':'alet',{c_yuzuk:900,c_ilac:60,c_yem:4,c_gubre:6,c_iyigubre:20,c_hizgubre:18,c_bomba:40}[id]||20,id==='c_ilac'?40:0,ob?['obj',ob,id==='c_fis2'?1:id==='c_fis3'?2:0]:{c_gubre:['sack','#8a6a44'],c_iyigubre:['sack','#5a8a4a'],c_hizgubre:['sack','#c88a3a'],c_bomba:['bomb','#3a3440'],c_merdiven:['rope','#c8a060'],c_yem:['worm','#d87a6a'],c_yuzuk:['ringi','#e8c050'],c_ilac:['jar','#8ac87a']}[id],{obj:ob,ov:id==='c_fis2'?1:id==='c_fis3'?2:0})});
/* machines: what goes in, what comes out, minutes */
const veg=i=>i.c==='sebze',fruit=i=>i.c==='meyve';
const MACH={ocak:{fuel:'komur',in:{bakirc:[5,'bakir',60],demirc:[5,'demir',120],altinc:[5,'altin',240],camur:[8,'kil',60]}},kup:{f:i=>veg(i)?['tursu:'+i.id,1,1500]:null},kazan:{f:i=>i.id==='domates'?['salca',3,300]:i.id==='uzum'?['pekmez',3,900]:fruit(i)||['bogurtlen','kusburnu','yabanmersini','alic'].includes(i.id)?['recel:'+i.id,1,1200]:null},kurutma:{f:i=>fruit(i)||i.c==='yaban'&&i.e>10||['biber','acibiber','patlican','bamya','domates'].includes(i.id)?['kuru:'+i.id,3,1300,2]:null},
 peynir:{in:{sut:[1,'peynir',200],kecisut:[1,'kecipeynir',200]}},yayik:{in:{sut:[1,'tereyag',120],kecisut:[1,'yogurt',90]}},tezgah:{in:{yun:[1,'kumas',240],pamuk:[4,'kumas',360],lif:[60,'kumas',600]}},pres:{in:{zeytin:[2,'zeytinyag',300],aycicegi:[1,'aycicekyag',240],misir:[2,'aycicekyag',300]}},seedm:{f:i=>CROPS[i.id]?['t_'+i.id,1,30,2]:null},mill:{in:{bugday:[2,'un',60],misir:[2,'un',60],mercimek:[2,'bulgur',60],pancar:[2,'seker',90]}}};
/* animals */
const ANIM={tavuk:{n:['Hen','Tavuk'],h:'kumes',p:400,out:'yumurta',ev:1},ordek:{n:['Duck','Ördek'],h:'kumes',p:750,out:'ordeky',ev:2},kaz:{n:['Goose','Kaz'],h:'kumes',p:1100,out:'tuy',ev:3},inek:{n:['Cow','İnek'],h:'ahir',p:1500,out:'sut',ev:1},keci:{n:['Goat','Keçi'],h:'ahir',p:2400,out:'kecisut',ev:2},koyun:{n:['Sheep','Koyun'],h:'ahir',p:3200,out:'yun',ev:3}};
const PETN=[['Karabaş','Karabaş'],['Pamuk','Pamuk'],['Zeytin','Zeytin'],['Tarçın','Tarçın'],['Boncuk','Boncuk'],['Minnoş','Minnoş'],['Fındık','Fındık'],['Paşa','Paşa'],['Gülsüm','Gülsüm'],['Limon','Limon'],['Bulut','Bulut'],['Kömür','Kömür'],['Nazlı','Nazlı'],['Sultan','Sultan'],['Leblebi','Leblebi'],['Çakıl','Çakıl']];
const SKILLS={ciftci:['Farming','Çiftçilik'],maden:['Mining','Madencilik'],orman:['Foraging','Orman'],balikci:['Fishing','Balıkçılık'],guc:['Defence','Savunma']};
const SEAS=[['Spring','İlkbahar'],['Summer','Yaz'],['Autumn','Sonbahar'],['Winter','Kış']],DAYN=TR?['Pzt','Sal','Çar','Per','Cum','Cmt','Paz']:['Mon','Tue','Wed','Thu','Fri','Sat','Sun'];
const TOOLN={capa:['Hoe','Çapa'],kova:['Watering can','Sulama kabı'],balta:['Axe','Balta'],kazma:['Pickaxe','Kazma'],olta:['Rod','Olta'],kilic:['Billhook','Tahra']},MATN=[['Old','Eski'],['Copper','Bakır'],['Iron','Demir'],['Gold','Altın']];
const UPG=[[2000,'bakir',5],[5000,'demir',5],[12000,'altin',5]];
// a star in the id: "domates~2" is a fine tomato. base() takes it off
const base=id=>{const i=id.indexOf('~');return i<0?id:id.slice(0,i)},qual=id=>{const i=id.indexOf('~');return i<0?0:+id.slice(i+1)},QMUL=[1,1.25,1.5,2],withQ=(id,q)=>q?base(id)+'~'+q:base(id);
// any item id, also "tursu:domates"
function item(id){if(IT[id])return IT[id];const q=qual(id);if(q){const B=item(base(id));return IT[id]=Object.assign({},B,{q,p:Math.round(B.p*QMUL[q]),e:Math.round(B.e*(1+q*.2))})}
 const[b,s]=id.split(':'),B=IT[b],S=IT[s];if(!B||!S)return IT.tas;const low=S.n[1].toLocaleLowerCase('tr');const o={id,c:'imal',e:Math.round(S.e*1.6+B.e),p:b==='kuru'?Math.round(S.p*2.4+30):b==='fume'?S.p*2+40:S.p*2+(b==='recel'?60:45),i:[B.i[0],S.i[1]],src:s,base:b,n:b==='tursu'?['Pickled '+S.n[0].toLowerCase(),S.n[1]+' turşusu']:b==='recel'?[S.n[0]+' jam',S.n[1]+' reçeli']:b==='fume'?['Smoked '+S.n[0].toLowerCase(),'Füme '+low]:['Dried '+S.n[0].toLowerCase(),'Kuru '+low]};return IT[id]=o}
const nm=id=>L(item(id).n)+['',' ★',' ★★',' ★★★'][qual(id)];
const matches=(need,id)=>{id=base(id);if(need[0]!=='@')return need===id;const i=item(id);return need==='@egg'?(id==='yumurta'||id==='ordeky'):need==='@milk'?(id==='sut'||id==='kecisut'||id==='mandasut'):need==='@fish'?i.c==='balik'&&!i.leg:need==='@fume'?/^fume:/.test(id):need==='@mineral'?i.c==='tas':need==='@bul'?i.c==='bul':need==='@veg'?i.c==='sebze':need==='@fruit'?i.c==='meyve':need==='@dish'?i.c==='yemek':need==='@flower'?i.c==='cicek':need==='@forage'?i.c==='yaban':need==='@jar'?/^(tursu|recel|kuru):/.test(id):false};
const ANYN={'@egg':['Any egg','Yumurta'],'@milk':['Any milk','Süt'],'@fish':['Any fish','Balık'],'@veg':['Any vegetable','Sebze'],'@fruit':['Any fruit','Meyve'],'@dish':['Any dish','Yemek'],'@flower':['Any flower','Çiçek'],'@forage':['Anything wild','Yabani ot'],'@jar':['Any preserve','Kışlık']},ANYI={'@egg':'yumurta','@milk':'sut','@fish':'sazan','@veg':'domates','@fruit':'elma','@dish':'mercimekc','@flower':'lale','@forage':'isirgan','@jar':'recel'};
const needN=n=>n[0]==='@'?L(ANYN[n]):nm(n),needI=n=>n[0]==='@'?ANYI[n]:n;
