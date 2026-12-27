package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr

/** One trade: what its board shows, how its rooms look, what stands where and what is sold. A piece of furniture is written "kind:goods,goods". */
internal class STrade(val id: String, val en: String, val tr: String, val icon: String, val kind: String, look: String, val till: String, val back: List<String>, val side: List<String>, val mid: List<String>, val win: List<String>) {
    val floor = look.split(' ')[0]
    val wall = look.split(' ')[1]
    val lamp = look.split(' ')[2]
    var n = 0
}

/** The hundred and more kinds of shop of the street and of the shopping centres: a table, nothing else. */
internal object StreetTrades {
    // id | English | Turkish | sign | sort | floor wall lamps | till | along the back | along the sides | in the middle | in the window
    private const val TABLE = """
super|Supermarket|Süpermarket|cart|market|tile white strip|cash|frid:milk,juice,feta+frid:soda,water,beer|shel:cereal,pasta,flour+shel:oil,jar,tin+frid:milk,juice|gond:chips,snack,choc,cookie+gond:wash,shampoo,soap,wash+gond:pasta,jar,tea,coffeej+gond:cereal,candy,flour,can|crat:apple,orange,tomato
grocer|Grocer|Bakkal|cart|market|tile cream strip|till|shel:can,tin,oil,jar+frid:soda,water,milk|shel:chips,cereal,tea+shel:soap,wash,shampoo|gond:chips,snack,choc,candy+gond:pasta,cookie,can,tea|crat:tomato,orange
greens|Greengrocer|Manav|apple|market|conc green spot|till|crat:apple,pome,lemon,grape+crat:greens,avocado,banana|crat:tomato,lime,melon+crat:kiwi,banana,orange|tier:orange,apple,lemon,grape+tier:melon,greens,tomato|crat:grape,apple
butcher|Butcher|Kasap|food|market|tile white strip|case:meat,chicken,sausage,meat|hung:sausage,ham|frid:ham,feta+tilew:|chop:|case:meat,ham
fish|Fishmonger|Balıkçı|food|market|tile blue strip|ice:fish,prawn,fish|tilew:+shel:tin,lemon|tank:+ice:fish,fish|ice:fish,prawn|ice:fish
bakery|Bakery|Fırın|bread|cafe|tile cream pend|case:croiss,simit,borek,cake|oven:+tilt:loaf,bagu,loaf|tilt:loaf,simit,bun+shel:jar,flour|tabl:loaf,bun,simit|tilt:loaf,bagu
pastry|Pastry shop|Pastane|cake|cafe|chek pink pend|case:slice,cake,cookie,slice|shel:bigcake,cake+shel:choc,candy|glas:cake,slice+shel:cookie,choc|tabl:cookie,cake|tier:bigcake,cake
baklava|Baklava|Baklavacı|cake|cafe|ston gold pend|case:baklava,borek,baklava|shel:choc,lokum,baklava|dine4:marble+glas:baklava|dine:marble|tier:baklava
choco|Chocolate|Çikolatacı|gift|cafe|dark dark spot|case:choc,slice,choc|shel:choc,candy,gifts|shel:candy,choc+glas:choc,candy|tier:choc,gifts,candy|tier:choc,bigcake
nuts|Dried fruit & nuts|Kuruyemiş|leaf|market|wood warm pend|case:nuts,lokum,nuts|jars:candy,coffeej|bins:nuts,beansb,olives+shel:candy,choc|bins:nuts,lokum,beansb|bins:nuts,spice
spice|Herbs & spices|Aktar|leaf|market|wood brick pend|till|jars:spicej,honey,pickle|draw:spicej,honey+bins:spice,herbs|bins:spice,herbs,tealeaf,beansb|bins:spice,herbs
deli|Delicatessen|Şarküteri|food|market|chek cream pend|case:cheese,feta,ham,olivetub|hung:sausage,ham+shel:pickle,jar|shel:olive,honey,pickle+frid:milk,feta|tabl:cheese,olive,jar|tier:cheese,wine
coffeer|Coffee roaster|Kuru kahveci|coffee|cafe|wood brick pend|case:beansb,cookie,cup|shel:beanbag,coffeej|sack:beansb+shel:beanbag,cup,kettle|tabl:beanbag,cup+roast:|sack:beansb
teas|Tea shop|Çaycı|coffee|cafe|wood green pend|till|jars:coffeej,spicej|draw:tea,teaset+shel:tea,teaset,kettle|tabl:teaset,tea,kettle|tier:teaset,kettle
offlic|Wine & spirits|Tekel|wine|market|tile dark strip|till|shel:wine,raki,bottle+frid:beer,soda|frid:beer,water+shel:wine,raki|gond:chips,nuts,wine,candy|tier:wine,beer
wine|Wine cellar|Şarap evi|wine|market|ston brick pend|case:cheese,wine|wrak:wine|wrak:wine+shel:glass,wine|tabl:wine,glass,cheese|tier:wine
icecr|Ice cream|Dondurmacı|cake|cafe|chek pink ring|case:icecream,icecream,icecream|shel:cup,syrup,candy|post:|dine:round|post:
waterd|Water & gas|Su bayii|drop|market|conc blue strip|till|pile:water,water|pile:water+shel:water,soda|pile:water,soda|pile:water
honey|Honey & olive oil|Bal ve zeytinyağı|leaf|market|wood cream pend|till|shel:honey,olive,jar|shel:olive,soap,honey+shel:pickle,jar|tier:honey,olive,jar+tabl:soap,honey|tier:honey,olive
organic|Organic market|Organik market|leaf|market|wood green spot|till|shel:jar,flour,honey+frid:milk,juice|crat:greens,apple+shel:tea,oil,shampoo|tier:apple,greens,tomato+bins:beansb,nuts|crat:greens
frozen|Frozen food|Donuk gıda|cart|market|tile white strip|cash|frid:juice,feta,milk|frid:feta,milk+frid:juice,egg|free:parcel,feta,chicken+free:prawn,fish,chicken|free:chicken
eggs|Egg & village goods|Köy ürünleri|leaf|market|wood warm pend|till|shel:egg,pickle,honey|shel:olive,flour,pickle+shel:egg,jar|tabl:egg,cheese,loaf+bins:beansb,olives|tier:egg,honey
sweets|Sweets & candy|Şekerleme|cake|cafe|chek pink ring|case:lokum,candy,choc|jars:candy,candy|jars:candy+shel:choc,lokum|bins:lokum,candy,cookie|tier:candy,lokum
kebab|Kebab house|Kebapçı|food|restaurant|ston warm pend|grill:|hood:+tilew:|dine4:wood+shel:plate,jar,glass,pickle|dine:wood|plan:
doner|Döner|Dönerci|food|restaurant|tile red strip|spit:|hood:|dine4:steel|dine:steel|post:
pide|Pide & lahmacun|Pideci|pizza|restaurant|tile brick pend|case:pide,borek|oven:+hood:|dine4:wood|dine:wood|plan:
kofte|Meatballs|Köfteci|food|restaurant|chek white pend|grill:|hood:+shel:pickle,plate|dine4:marble|dine:marble|plan:
soup|Soup kitchen|Çorbacı|bowl|restaurant|tile cream strip|bain:|hood:|dine4:steel|dine:steel|post:
lokanta|Home cooking|Ev yemekleri|food|restaurant|tile yell strip|bain:|hood:+shel:plate,glass|dine4:cloth|dine:cloth|plan:
fishr|Fish restaurant|Balık lokantası|food|restaurant|wood blue pend|ice:fish,prawn,lemon|shel:wine,raki,plate|dine4:cloth+tank:|dine:cloth|tank:
steak|Steakhouse|Et lokantası|food|restaurant|dark brick spot|bar:wine,glass|wrak:wine|booth:+hung:ham|dine:dark|hung:ham
burger|Burgers|Hamburgerci|food|restaurant|chek red neon|kiosk:|menu:|booth:|dine:steel|post:
pizza|Pizzeria|Pizzacı|pizza|restaurant|chek brick pend|case:pide,slice|oven:+shel:wine,tin|dine4:check|dine:check|plan:
noodle|Noodle bar|Uzak doğu mutfağı|bowl|restaurant|dark wood lant|bar:cup,plate|shel:plate,cup,bottle|booth:|dine:dark|plan:
sushi|Sushi|Suşi|bowl|restaurant|wood dark lant|bar:plate,cup|shel:bottle,plate|booth:+tank:|dine:wood|plan:
cigk|Çiğ köfte|Çiğ köfteci|food|restaurant|tile green strip|case:greens,lemon,spice|menu:|dine4:steel|dine:round|post:
break|Breakfast house|Kahvaltı salonu|coffee|restaurant|wood blue pend|case:cheese,olivetub,honey,egg|shel:jar,honey,teaset|dine4:cloth|dine:wood|plan:
tavern|Tavern|Meyhane|wine|restaurant|wood blue pend|bar:raki,glass,plate|shel:raki,wine|dine4:cloth+plates:|dine:cloth|plan:
chicken|Chicken & chips|Piliç dünyası|food|restaurant|tile yell strip|spitc:|hood:+menu:|booth:|dine:steel|post:
kokorec|Street snacks|Kokoreç & midye|food|restaurant|tile red strip|grill:|menu:|dine4:steel|dine:round|post:
vegan|Salad & bowls|Salata & kase|leaf|restaurant|wood green spot|case:greens,tomato,herbs|menu:+shel:juice,jar|booth:|dine:wood|plan:
cafe|Café|Kafe|coffee|cafe|wood warm pend|espr:slice,cookie,bun|shel:cup,beanbag,syrup+menu:|sofa:+dine4:wood|dine:round|plan:
teahouse|Tea house|Kıraathane|coffee|cafe|tile wood strip|sam:|shel:teaset,cup+tvw:|dine4:felt|dine:felt|plan:
patis|Coffee & cake|Kahve & tatlı|cake|cafe|herr pink pend|espr:cake,slice,cookie|shel:cup,candy|booth:|dine:marble|tier:cake
waffle|Waffles|Waffleci|cake|cafe|chek yell neon|case:cookie,icecream,slice|menu:|post:|dine:round|post:
juice|Juice bar|Meyve suyu|drop|cafe|tile green ring|fruit:orange,apple,lemon|menu:+shel:glass,juice|crat:orange,banana|dine:round|crat:orange
pub|Pub|Birahane|wine|cafe|dark wood pend|bar:beer,glass,wine|shel:wine,beer,raki|booth:+tvw:|dine:dark|plan:
games|Board game café|Kutu oyun kafe|game|cafe|wood blue pend|espr:cookie,croiss|shel:puzzle,toybox|shel:puzzle,game,toybox+sofa:|dine:wood|tier:puzzle,figure
netcafe|Internet café|İnternet kafe|game|cafe|conc dark neon|till|pcs:|pcs:|pcs2:|post:
hookah|Tea garden & hookah|Nargile kafe|coffee|cafe|carp red lant|sam:|shel:teaset,bigvase|divan:|divan2:|plan:
bookcafe|Book café|Kitap kafe|book|cafe|wood green pend|espr:cookie,slice|book:book,oldbook|book:book,bookf+sofa:|dine:round|tier:book,bookf
women|Women's wear|Kadın giyim|hanger|shop|oak white spot|till|wrac:dress,shirt|wrac:shirt,dress+shel:fold,handbag|rack:shirt,dress+rack:coat,shirt+tabl:fold|doll:dress
men|Menswear|Erkek giyim|hanger|shop|dark grey spot|till|wrac:suit,shirt|shel:fold,shoe+wrac:shirt,suit|rack:suit,shirt+tabl:fold,belt|doll:suit
kids|Children's wear|Çocuk giyim|teddy|shop|wood blue ring|till|wrac:kid,kid|wrac:kid+shel:bear,fold|rack:kid,kid+tabl:fold,bear|doll:kid
jeans|Jeans|Kot dünyası|hanger|shop|conc brick spot|till|shel:foldb,foldb|shel:foldb,belt+wrac:jean|tabl:foldb+rack:jean,shirt|doll:jean
bridal|Wedding dresses|Gelinlik|diamond|shop|carp pink chan|till|wrac:dress,bagged|wrac:bagged+mirr:|gown:|gown:
tailor|Tailor|Terzi|cut|shop|wood warm pend|sew:|shel:fabric,button,yarn|wrac:suit,bagged+shel:bolt,button|sew:|doll:suit
linger|Socks & underwear|İç giyim|hanger|shop|tile pink spot|till|hook:sock,scarf|shel:sock,fold+hook:sock|gond:sock,sock,fold|doll:shirt
hats|Hats & scarves|Şapka & şal|hanger|shop|oak cream pend|till|shel:hat,fold|shel:hat,fold+wrac:scarf|tabl:hat,fold+rack:scarf|tier:hat
shoes|Shoes|Ayakkabı|bag|shop|carp white spot|till|shel:shoe,sneak,heel|shel:shoe,boot,shoebox+shel:heel,purse|tabl:shoe,sneak+bench:|tier:heel,shoe
sneaker|Sneakers|Spor ayakkabı|bag|shop|conc dark neon|till|shelg:sneak|shelg:sneak+wrac:shirt|tabl:sneak+bench:|tier:sneak
bags|Bags & leather|Çanta & deri|bag|shop|dark warm spot|till|shel:handbag,purse|shel:handbag,belt+hook:handbag,belt|tabl:handbag,purse|tier:handbag
luggage|Luggage|Bavul|bag|shop|tile grey spot|till|shel:case,handbag|pile:case+shel:case,umbrella|pile:case|pile:case
sport|Sports|Spor|ball|shop|conc grey strip|till|shelg:sneak+hook:racket,ball|wrac:shirt,work+shel:ball,dumb|rack:shirt+bikes:+tabl:ball,sneak|doll:shirt
outdoor|Camping & outdoor|Kamp & outdoor|leaf|shop|wood green spot|till|hook:pack,rod,flask|shel:flask,pack,boot+wrac:coat|tent:+gond:flask,lamp,boot|tent:
hunt|Fishing & hunting|Av & balık|leaf|shop|wood wood strip|till|stand:rod|hook:flask,wire+stand:rod|gond:screw,battery,flask|stand:rod
fabric|Fabrics|Kumaşçı|cut|shop|wood cream strip|cuts:|stand:fabric|shel:bolt,bolt+stand:fabric|tabl:bolt+stand2:fabric|stand:fabric
haber|Haberdashery|Tuhafiye|cut|shop|tile yell strip|till|draw:button,yarn|jars:button,yarn+shel:yarn,button|gond:yarn,button,screw|tier:yarn
second|Second hand|İkinci el|tag|shop|wood brick pend|till|shel:radio,vase,oldbook|wrac:coat,dress+shel:shoe,clock|rack:coat,shirt+tabl:vase,camera,radio|doll:coat
workw|Workwear|İş elbiseleri|wrench|shop|conc grey strip|till|wrac:work,coat|shel:boot,helmet,fold+wrac:work|rack:work,coat+tabl:helmet,boot|doll:work
sofa|Furniture|Mobilya|couch|shop|oak grey pend|till|setb:|wallp:|setl:+setd:|setl:
beds|Beds|Yatak & baza|bed|shop|carp blue pend|till|wallp:|shel:pillow,blanket|setb:|setb:
carpet|Carpets|Halıcı|couch|shop|wood warm chan|till|hangr:rug|stand:carpet+hangr:rug|pile:carpet|stand:carpet
curtain|Curtains|Perdeci|home|shop|oak white spot|cuts:|hangr:curtain|stand:fabric+hangr:curtain|tabl:bolt,pillow|hangr:curtain
bedding|Home textiles|Ev tekstili|home|shop|oak cream spot|till|shel:towel,blanket,fold|shel:pillow,towel+hangr:quilt|tabl:towel,pillow+setb:|tier:pillow,towel
light|Lighting|Aydınlatma|light|shop|dark dark many|till|shel:lamp,turk|shel:lamp,bulb+post:|tabl:lamp,lamp|tier:lamp,turk
kitchen|Kitchenware|Mutfak eşyası|food|shop|tile white spot|till|shel:pot,pan,plate|hook:pan,cutlery+shel:kettle,glass,cup|tabl:plate,cup+gond:pot,glass,cutlery|tier:pot,kettle
china|Glass & china|Züccaciye|star|shop|ston cream chan|till|shelg:vase,china,plate|shelg:glass,teaset,china|tabl:plate,vase,teaset|tier:vase,bigvase
white|White goods|Beyaz eşya|laptop|shop|tile white strip|till|floor:washer,fridge|floor:fridge,stove+tvw:|floor2:washer,stove|floor:washer
electro|Electronics|Elektronik|laptop|shop|tile dark strip|till|tvw:|shel:speaker,console,headset+tvw:|tabl:laptop,tablet+tabl:phone,camera|tier:tv
computer|Computers|Bilgisayar|laptop|shop|conc blue strip|till|shel:tower,monitor,keyboard|hook:cable,headset+shel:game,drill|tabl:laptop+tabl:monitor|tier:tower,monitor
phones|Mobile phones|Telefoncu|phone|shop|tile white ring|till|hook:phone,cable,headset|shelg:phone,medb+tabl:tablet|tabl:phone+tabl:phone,tablet|tier:phone
phonefix|Phone repair|Telefon tamiri|phone|shop|tile blue strip|fix:|hook:cable,phone,screw|hook:phone,cable+shel:medb,cable|tabl:phone|tier:phone
antique|Antiques|Antikacı|gift|shop|herr red chan|till|shel:clock,china,statue|shel:copper,radio,vase+pics:|tabl:gramo,clock,copper+chest:|tier:gramo,bigvase
art|Pictures & frames|Çerçeveci|sparkle|shop|oak white spot|cuts:|pics:|pics:|easel:|easel:
hardware|Hardware|Nalbur|wrench|shop|conc yell strip|till|hook:hammer,saw,spanner|hook:wire,brush,lock+shel:paint,screw,toolbox|gond:screw,spray,drill,tap|tier:drill,toolbox
paint|Paint shop|Boya|wrench|shop|conc white strip|till|shel:paint,paint|shel:paint,spray+hook:brush,wire|tier:paint+gond:paint,spray,brush|tier:paint
electr|Electrician|Elektrikçi|light|shop|tile grey strip|till|hook:wire,cable,switch|draw:screw,switch+hook:wire,bulb|gond:bulb,switch,cable,drill|tier:fan,lamp
plumb|Plumbing|Sıhhi tesisat|drop|shop|tile white strip|till|stand:pipe+hook:tap,wire|floor:basin+hook:tap,spanner|gond:tap,screw,paint+floor2:basin|floor:basin
keys|Locksmith|Anahtarcı|key|shop|tile warm strip|fix:|keysw:|keysw:+hook:lock,keyb|gond:lock,screw,lock|tier:lock
flower|Florist|Çiçekçi|leaf|shop|conc green pend|cuts:|tierw:bouquet,rose|tierw:rose,bouquet+shel:plant,vase|tierw2:bouquet,rose+pots:plant|tierw:bouquet
garden|Garden centre|Fidanlık & bahçe|leaf|shop|conc green strip|till|pots:bigplant|shel:potclay,cactus,seed+hook:hose,hammer|pots:plant,bigplant+pile:soil|pots:plant
pet|Pet shop|Petshop|paw|shop|tile green strip|till|shel:petfood,tin|cages:+shel:petball,collar,petbed|gond:petfood,tin,petball|cages:
aqua|Aquariums|Akvaryum|drop|shop|dark dark spot|till|tank:|tank:|tank2:+gond:tin,spray,petfood|tank:
vet|Vet|Veteriner|paw|shop|tile white strip|desk:|shel:med,petfood|seat:+cages:|exam:|plan:
books|Bookshop|Kitapçı|book|shop|wood warm pend|till|book:book,book|book:book,bookf|tabl:bookf,book+gond:book,book,book|tier:bookf
station|Stationery|Kırtasiye|book|shop|tile yell strip|till|shel:file,note,paperp|hook:pen,pen,card+shel:note,file|gond:note,pen,card,file+tabl:schoolbag|tier:globe,schoolbag
oldbooks|Second-hand books|Sahaf|book|shop|wood brick pend|till|book:oldbook,oldbook|book:oldbook|tabl:oldbook,map+gond:oldbook,oldbook,oldbook|tier:oldbook
news|Newsagent|Gazete bayii|book|shop|tile red strip|till|mags:mag|mags:mag+shel:cigar,choc|gond:choc,chips,card|mags:mag
toys|Toys|Oyuncakçı|teddy|shop|wood yell ring|till|shel:toybox,bear,robot|shel:toybox,doll,puzzle+shel:car,train,block|tabl:train,block,car+gond:bear,toybox,figure|tier:bear,robot
vgames|Video games|Oyun & konsol|game|shop|conc dark neon|till|shel:game,console|shel:game,figure+tvw:|gond:game,game,headset+arc:|post:
music|Musical instruments|Müzik aletleri|music|shop|wood red spot|till|hang:guitar,saz|hang:guitar,violin+shel:drum,amp|floor2:piano,drum+tabl:trumpet,flute|floor:drum
record|Records|Plakçı|music|shop|wood brick pend|till|mags:record|mags:record+pics:|binr:record|tier:gramo,record
photo|Photo studio|Fotoğrafçı|camera|shop|tile white spot|till|pics:|shelg:camera,lens+pics:|studio:|tier:camera
gift|Gifts|Hediyelik eşya|gift|shop|oak cream ring|till|shel:gift,snow,candle|shel:frame,bear,gifts+shel:snow,cup|tabl:candle,gifts,snow+gond:card,gifts,cup|tier:gift
souven|Souvenirs|Turistik eşya|gift|shop|wood red lant|till|shel:turk,copper,china|hook:evil,magnet+shel:shell,turk|tabl:copper,turk,evil+gond:magnet,evil,shell|tier:turk,china
party|Party goods|Parti & kutlama|gift|shop|chek pink ring|till|shel:gift,candle,hat|hook:card,flag+shel:gifts,cup|floor2:balloon+gond:candle,gifts,card|floor:balloon
print|Copy & print|Fotokopi|print|shop|tile grey strip|till|shel:paperp,file|copy:+shel:paperp,card|copy:|post:
cups|Trophies & flags|Kupa & bayrak|star|shop|tile red spot|till|shelg:trophy|shelg:trophy+hook:flag|tabl:trophy,frame|tier:trophy
barber|Barber|Berber|cut|shop|chek white strip|none|pod:|pod:+seat:|seatm:|pole:
hair|Hairdresser|Kuaför|cut|shop|tile pink ring|till|pod:|pod:+shel:shampoo,cream|dryer:|post:
beauty|Beauty salon|Güzellik merkezi|sparkle|shop|oak pink ring|desk:|shel:cream,shampoo,powder|treat:|treat2:|plan:
nails|Nail studio|Nail art|sparkle|shop|tile pink ring|nailt:|shelg:polish|nailt:+shel:polish,cream|nailt2:|post:
tattoo|Tattoo studio|Dövme|star|shop|dark brick neon|desk:|pics:|pics:+treat:|treat2:|pics:
wigs|Wigs & hair|Peruk|cut|shop|tile pink spot|till|shelg:wig|shelg:wig+mirr:|tabl:wig,comb|tier:wig
perfume|Perfumery|Parfümeri|sparkle|shop|chek white ring|till|shelg:perfume,perfumeb|shelg:cream,lipstick+shelg:perfume|tabl:perfume,powder,perfumeb|tier:perfume
cosmet|Cosmetics|Kozmetik|sparkle|shop|tile white strip|till|shelg:shampoo,cream|shelg:lipstick,polish+shel:shampoo,soap|gond:shampoo,cream,polish,powder|tier:perfumeb,cream
optic|Optician|Optik|glasses|shop|tile white ring|desk:|shelg:glasses,shade|shelg:glasses+shelg:shade|tabl:glasses,shade|tier:shade
jewel|Jeweller|Kuyumcu|diamond|shop|ston gold chan|casej:ring,neck,watch|glas:neck,ring|glas:ring,neck|casej:ring,neck|glas:neck
watch|Watches|Saatçi|diamond|shop|dark warm spot|casej:watch,ring|clocks:|glas:watch+clocks:|casej:watch|glas:watch
silver|Silver|Gümüşçü|diamond|shop|ston blue spot|casej:ring,neck|glas:neck,ring|hook:collar,evil+glas:ring|casej:neck,ring|glas:ring
pharm|Pharmacy|Eczane|pill|pharmacy|tile white strip|cash|draw:med,medb+shel:med,medb|shel:cream,shampoo,med+shel:medb,soap|gond:med,cream,shampoo,medb|post:
medical|Medical supplies|Medikal|health|shop|tile white strip|till|shel:mask,medb,med|stand:crutch+shel:mask,gown2|floor2:chair4,walker|floor:chair4
hear|Hearing aids|İşitme cihazı|health|shop|oak blue ring|desk:|shelg:medb,med|seat:+pics:|desks:|post:
laundry|Launderette|Çamaşırhane|drop|shop|tile blue strip|none|wash:|wash:+seat:|tabl:towel,basket|post:
dryclean|Dry cleaning|Kuru temizleme|drop|shop|tile white strip|till|rail:bagged|rail:bagged+shel:fold|iron:|rail:bagged
cobbler|Shoe repair|Ayakkabı tamiri|bag|shop|wood brick pend|fix:|shel:shoe,boot,heel|shel:boot,shoe+hook:belt,brush|sew:|tier:boot
travel|Travel agency|Seyahat acentesi|plane|shop|carp blue ring|none|pics:+post:|mags:mag+seat:|desks:|post:
estate|Estate agent|Emlak|home|shop|oak grey ring|none|pics:|pics:+seat:|desks:|pics:
bank|Bank|Banka|bank|shop|ston grey strip|wick:|wallp:|atm:+seat:|seatm:|post:
exchange|Currency exchange|Döviz bürosu|bank|shop|ston gold spot|wick:|rates:|rates:+seat:|seatm:|rates:
post|Post & parcels|Kargo|mail|shop|conc yell strip|wick:|shel:parcel,parcel|shel:parcel,shoebox+pile:parcel|pile:parcel|post:
lottery|Lottery & betting|Şans oyunları|star|shop|tile blue neon|till|tvw:+rates:|tvw:+cards:|cards:|post:
insur|Insurance|Sigorta|work|shop|carp grey ring|none|shel:file,trophy|seat:+pics:|desks:|post:
driving|Driving school|Sürücü kursu|car|shop|tile blue strip|desk:|pics:+tvw:|shel:file,helmet+pics:|class:|post:
gym|Gym|Spor salonu|gym|shop|rubb dark neon|desk:|mirr:|stand:yoga+shel:dumb,flask|tread:+bench2:|post:
dance|Dance & yoga studio|Dans & yoga|music|shop|oak pink ring|none|mirr:|barre:|mats:|post:
bike|Bicycles|Bisikletçi|bike|shop|conc white spot|till|hook:helmet,tyre,chain|bikew:+hook:chain,wire|bikes:|bikes:
moto|Motorcycles|Motosiklet|bike|shop|conc dark neon|desk:|shel:helmet,boot|shel:helmet,oil+wrac:coat|motos:|motos:
cars|Car dealer|Oto galeri|car|shop|ston white strip|desk:|post:|post:|cars:|post:
parts|Car parts|Oto yedek parça|car|shop|conc grey strip|till|shel:motor,battery,drill|hook:wiper,chain,wire+shel:motor,rim|gond:motor,spray,bulb,battery|tier:battery,motor
tyres|Tyres|Lastikçi|car|shop|conc yell strip|till|tyrew:|tyrew:|pile:tyre+pile:rim|pile:tyre
smoke|Tobacconist|Tütüncü|leaf|shop|wood green pend|till|draw:cigar,tealeaf|shel:cigar,flask+shel:cigar|glas:cigar,watch|tier:cigar
cinema|Cinema|Sinema|film|shop|carp wine neon|popc:|doors:|post:|ropes:|post:
arcade|Arcade|Oyun salonu|game|shop|carp dark neon|till|arc:|arc:|arc2:|arc:
club|Night club|Gece kulübü|music|cafe|carp dark neon|bar:beer,glass,wine|shel:wine,beer,raki|booth:|dine:dark|plan:
lounge|Cocktail bar|Kokteyl bar|wine|cafe|dark wine pend|bar:glass,wine|shel:wine,raki|booth:|dine:dark|plan:
bowl|Pool hall|Bilardo salonu|ball|shop|carp green pend|bar:soda,glass|stand:bat|tvw:+seat:|pool:|post:
museum|Town museum|Kent müzesi|bank|shop|ston cream chan|desk:|shelg:statue,vase,copper|pics:+shelg:china,clock,oldbook|glas:ring,neck+glas:statue,copper|tier:statue,bigvase
gallery|Art gallery|Sanat galerisi|sparkle|shop|oak white spot|desk:|pics:|pics:|easel:|easel:
seamus|Maritime museum|Denizcilik müzesi|bank|shop|wood blue lant|desk:|pics:+shelg:shell,map,flask|stand:rod+shelg:clock,copper,shell|glas:watch,map+tank2:|tier:globe,shell
toymus|Toy museum|Oyuncak müzesi|teddy|shop|wood cream pend|desk:|shelg:bear,doll,robot|shelg:train,car,block+shelg:robot,figure|glas:train,car+chest:|tier:bear,train
recstud|Recording studio|Kayıt stüdyosu|music|shop|carp dark neon|desk:|hang:guitar,saz|shel:amp,speaker,headset+tvw:|floor2:drum,piano|floor:piano
pottery|Pottery studio|Seramik atölyesi|sparkle|shop|conc cream pend|till|shel:potclay,vase,cup|shel:bigvase,vase,plate+shel:potclay,china|tabl:potclay,vase+tabl:cup,plate|tier:vase,bigvase
glassw|Glass workshop|Cam atölyesi|star|shop|conc brick lant|till|shelg:vase,glass,turk|shelg:turk,glass+oven:|tabl:vase,glass,turk|tier:turk,vase
joiner|Joiner's workshop|Marangoz|wrench|shop|wood wood strip|cuts:|hook:hammer,saw,brush|shel:drill,screw,frame+pile:frame|tabl:hammer,saw+sew:|tier:frame,clock
luthier|Instrument maker|Saz yapım atölyesi|music|shop|wood warm pend|fix:|hang:saz,violin|hang:saz,guitar+hook:wire,saw|tabl:violin,flute|floor:saz
chess|Chess club|Satranç kulübü|game|cafe|wood green pend|sam:|shelg:trophy,clock|shel:puzzle,book+pics:|dine:wood|plan:
karaoke|Karaoke|Karaoke|music|cafe|carp wine neon|bar:soda,glass|shel:speaker,headset|booth:+tvw:|sofa:|plan:
boxing|Boxing club|Boks kulübü|gym|shop|rubb brick neon|desk:|mirr:|shel:dumb,flask,towel+bench:|mats:+bench2:|post:
escape|Escape room|Kaçış oyunu|key|shop|dark brick lant|desk:|keysw:|clocks:+shel:lock,oldbook|chest:+glas:lock,map|chest:
vrhall|Virtual reality hall|Sanal gerçeklik|game|shop|carp dark neon|desk:|tvw:|shelg:headset,console+pcs:|pcs2:|post:
catcafe|Cat café|Kedi kafe|paw|cafe|wood pink pend|espr:cookie,slice|shel:petbed,petball,cup|cages:+sofa:|dine:round|plan:
plantcafe|Greenhouse café|Sera kafe|leaf|cafe|wood green spot|espr:slice,cookie|shel:plant,cactus,potclay|pots:bigplant+sofa:|dine:round|pots:plant
cookery|Cookery school|Yemek atölyesi|food|shop|tile white strip|desk:|floor:stove,fridge|hood:+shel:pot,pan,spicej|tabl:pot,plate+tabl:greens,tomato|post:
cowork|Shared office|Ortak ofis|laptop|shop|oak grey ring|desk:|shel:cup,beanbag,file|pcs:+sofa:|desks:|plan:
language|Language school|Dil kursu|book|shop|tile blue strip|desk:|pics:+tvw:|book:book,bookf|class:|post:
dentist|Dentist|Diş kliniği|health|shop|tile white ring|desk:|shel:med,medb,mask|seat:+pics:|exam:|plan:
physio|Physiotherapy|Fizik tedavi|health|shop|oak cream ring|desk:|stand:crutch|seat:+shel:towel,cream|treat2:+mats:|plan:
notary|Notary|Noter|work|shop|carp wood strip|wick:|shel:file,file|seat:+shel:file,oldbook|desks:|post:
lawyer|Law office|Avukatlık bürosu|work|shop|carp wood chan|none|book:oldbook,book|pics:+book:oldbook|desks:|plan:
archit|Architects|Mimarlık ofisi|home|shop|conc white spot|none|pics:|shel:file,block,paperp+easel:|desks:|tier:block,lamp
hatart|Calligraphy & marbling|Hat ve ebru|sparkle|shop|wood cream pend|till|pics:|pics:+shel:paperp,pen,brush|easel:+tabl:paperp,pen|easel:
sherbet|Sherbet & boza|Şerbetçi ve bozacı|drop|cafe|ston warm lant|fruit:lemon,pome,orange|jars:juice,honey|shel:copper,glass,juice|dine:marble|tier:copper,glass
pickles|Pickle shop|Turşucu|leaf|market|tile green strip|till|shel:pickle,pickle|shel:pickle,jar+shel:olive,pickle|bins:olives,nuts+tabl:pickle,jar|tier:pickle
kumpir|Baked potatoes|Kumpirci|food|restaurant|tile yell neon|case:greens,feta,sausage,olivetub|oven:+menu:|dine4:steel|dine:round|post:
kunefe|Künefe house|Künefeci|cake|cafe|ston warm pend|case:baklava,feta,icecream|oven:+hood:|dine4:marble|dine:marble|plan:
hammam|Bath goods|Hamam eşyaları|drop|shop|ston cream chan|till|shel:towel,soap,copper|hangr:towel+shel:soap,basket|tabl:towel,copper,soap|tier:copper,soap
comics|Comic shop|Çizgi roman|book|shop|conc yell neon|till|mags:mag|mags:mag+shel:figure,robot|gond:mag,figure,puzzle|tier:figure,robot
railmod|Model trains|Maket ve tren|game|shop|wood blue spot|till|shelg:train,car|shelg:car,train,block+shel:puzzle,toybox|tabl:train,block|tier:train
binder|Bookbinder|Mücellit|book|shop|wood brick pend|cuts:|book:oldbook,book|shel:paperp,fabric,note+stand:fabric|tabl:oldbook,note|tier:oldbook,note
umbrella|Umbrellas & canes|Şemsiyeci|bag|shop|oak dark pend|till|stand:umbrella|shel:umbrella,hat+hook:belt,scarf|tabl:umbrella,scarf|tier:umbrella,hat
skate|Skate shop|Kaykaycı|ball|shop|conc brick neon|till|shelg:sneak|hook:helmet,pack+wrac:shirt|tabl:sneak,helmet+rack:shirt,coat|doll:shirt
sailing|Boat supplies|Denizci malzemeleri|leaf|shop|wood blue strip|till|stand:rod|hook:wire,lock,flask+shel:lamp,paint|gond:screw,spray,wire+pile:tyre|tier:lamp,shell
stamps|Stamps & coins|Pul ve para|mail|shop|wood green pend|casej:ring,watch|draw:card,note|shel:oldbook,note+glas:card,ring|tabl:card,map|tier:map,clock
candles|Candles & soap|Mum ve sabun|gift|shop|wood pink pend|till|shel:candle,soap,candle|shel:candle,gifts+shel:soap,snow|tabl:candle,soap,gifts|tier:candle
seeds|Seeds & grain|Zahireci|leaf|market|conc warm strip|till|draw:seed,beansb|sack:beansb+bins:beansb,nuts|sack:beansb+bins:spice,beansb|sack:beansb
"""
    val all: List<STrade> by lazy { TABLE.trim().lines().map { l -> val p = l.split('|'); fun s(i: Int) = p[i].split('+').filter { it.isNotBlank() };
    STrade(p[0], p[1], p[2], p[3], p[4], p[5], p[6], s(7), s(8), s(9), s(10)) }.also { it.forEachIndexed { i, t -> t.n = i } } }
    private val byId by lazy { all.associateBy { it.id } }
    fun of(id: String): STrade? = byId[id]
    fun name(t: STrade) = tr(t.en, t.tr)

    /** What the map's own words say is sold there; blank when they say nothing. */
    fun of(t: Map<String, String>): String {
        val s = t["shop"] ?: ""; val a = t["amenity"] ?: ""; val c = (t["cuisine"] ?: "").lowercase(); val craft = t["craft"] ?: ""; val o = t["office"] ?: ""; val l = t["leisure"] ?: ""
        fun any(vararg w: String) = w.any { it in c }
        return when {
            // what it calls itself says more than a kitchen's sort ("The Han Balkava", mapped as a Turkish restaurant, served meat and buns)
            a in EATS && sweet(t["name"]).isNotEmpty() -> sweet(t["name"])
            s.isNotBlank() -> SHOP[s] ?: ""
            t["tourism"] == "museum" -> of(t["name"] ?: "", "museum", 1).id.takeIf { it in setOf("seamus", "toymus") } ?: "museum"; t["tourism"] == "gallery" -> "gallery"; a == "dentist" -> "dentist"; a == "studio" -> "recstud"; a == "language_school" -> "language"; o == "lawyer" -> "lawyer"; o == "notary" -> "notary"; o == "architect" -> "archit"; o == "coworking" -> "cowork"; l == "escape_game" -> "escape"
            a == "restaurant" || a == "fast_food" || a == "food_court" -> when { any("baklava") -> "baklava"; any("dessert") -> "kunefe"; any("ice_cream") -> "icecr"; any("pizza") -> "pizza"; any("burger") -> "burger"; any("doner", "döner", "shawarma") -> "doner"; any("pide", "lahmacun") -> "pide"; any("cig_kofte", "çiğ") -> "cigk"; any("kofte", "köfte", "meatball") -> "kofte"; any("kebab", "kebap") -> "kebab"; any("fish", "seafood") -> "fishr"; any("sushi", "japanese") -> "sushi"; any("chinese", "asian", "noodle", "thai", "ramen", "korean", "vietnamese") -> "noodle"; any("steak", "barbecue", "grill") -> "steak"; any("soup") -> "soup"; any("breakfast") -> "break"; any("chicken") -> "chicken"; any("vegan", "vegetarian", "salad") -> "vegan"; any("sandwich", "kokoreç", "mussel") -> "kokorec"; any("regional", "turkish", "local", "home") -> "lokanta"; else -> "" }
            a == "cafe" -> when { any("waffle") -> "waffle"; any("baklava") -> "baklava"; any("cake", "dessert") -> "patis"; any("tea") -> "teahouse"; any("juice") -> "juice"; else -> "cafe" }
            a == "nightclub" || a == "stripclub" -> "club"; a == "bar" -> "lounge"; a == "pub" || a == "biergarten" -> "pub"
            a == "ice_cream" -> "icecr"; a == "pharmacy" -> "pharm"; a == "bank" -> "bank"; a == "bureau_de_change" -> "exchange"; a == "post_office" -> "post"; a == "veterinary" -> "vet"; a == "cinema" -> "cinema"; a == "internet_cafe" -> "netcafe"; a == "driving_school" -> "driving"; a == "hookah_lounge" -> "hookah"; a == "car_rental" -> "cars"
            l == "fitness_centre" -> "gym"; l == "dance" -> "dance"; l == "adult_gaming_centre" || l == "amusement_arcade" -> "arcade"
            o == "travel_agent" -> "travel"; o == "estate_agent" -> "estate"; o == "insurance" -> "insur"
            craft.isNotBlank() -> mapOf("tailor" to "tailor", "dressmaker" to "tailor", "shoemaker" to "cobbler", "locksmith" to "keys", "key_cutter" to "keys", "electrician" to "electr", "plumber" to "plumb", "photographer" to "photo", "watchmaker" to "watch", "upholsterer" to "sofa", "carpenter" to "sofa", "bakery" to "bakery", "confectionery" to "pastry", "jeweller" to "jewel", "painter" to "paint", "optician" to "optic")[craft] ?: ""
            else -> ""
        }
    }
    private val EATS = setOf("restaurant", "fast_food", "food_court", "cafe")
    private val SWEET = listOf("baklava" to "baklava", "balkava" to "baklava", "baklawa" to "baklava", "künefe" to "kunefe", "kunefe" to "kunefe", "dondurma" to "icecr", "waffle" to "waffle", "çiğ köfte" to "cigk", "çiğköfte" to "cigk", "kumpir" to "kumpir", "kokoreç" to "kokorec", "midye" to "kokorec")
    private fun sweet(name: String?): String { val n = (name ?: return "").lowercase(lower); return SWEET.firstOrNull { it.first in n }?.second ?: "" }
    private val SHOP by lazy { ("supermarket super;convenience grocer;grocery grocer;general grocer;kiosk news;greengrocer greens;farm eggs;butcher butcher;seafood fish;fishmonger fish;bakery bakery;pastry pastry;confectionery sweets;chocolate choco;nuts nuts;spices spice;herbalist spice;deli deli;cheese deli;dairy eggs;coffee coffeer;tea teas;alcohol offlic;beverages offlic;wine wine;water waterd;gas waterd;health_food organic;organic organic;frozen_food frozen;ice_cream icecr;" +
        "clothes women;boutique women;fashion women;fashion_accessories hats;wedding bridal;tailor tailor;sewing haber;haberdashery haber;wool haber;fabric fabric;shoes shoes;bag bags;leather bags;luggage luggage;sports sport;outdoor outdoor;hunting hunt;fishing hunt;second_hand second;charity second;pawnbroker second;furniture sofa;bed beds;carpet carpet;flooring carpet;curtain curtain;household_linen bedding;houseware kitchen;kitchen kitchen;" +
        "interior_decoration china;lighting light;appliance white;electronics electro;hifi electro;computer computer;mobile_phone phones;telecommunication phones;antiques antique;art art;frame art;hardware hardware;doityourself hardware;trade hardware;tools hardware;paint paint;electrical electr;bathroom_furnishing plumb;locksmith keys;florist flower;garden_centre garden;agrarian garden;pet pet;pet_grooming pet;aquatics aqua;books books;stationery station;newsagent news;toys toys;baby_goods kids;" +
        "video_games vgames;games games;video vgames;musical_instrument music;music record;photo photo;camera photo;gift gift;souvenir souven;party party;copyshop print;printer_ink print;trophy cups;hairdresser hair;hairdresser_supply cosmet;beauty beauty;cosmetics cosmet;massage beauty;tattoo tattoo;wigs wigs;perfumery perfume;optician optic;jewelry jewel;watches watch;chemist cosmet;medical_supply medical;hearing_aids hear;laundry laundry;dry_cleaning dryclean;shoe_repair cobbler;" +
        "travel_agency travel;estate_agent estate;bookmaker lottery;lottery lottery;insurance insur;bicycle bike;motorcycle moto;car cars;car_parts parts;car_repair parts;tyres tyres;tobacco smoke;e-cigarette smoke;money_lender exchange;variety_store gift;department_store women;mall women;outpost post;religion gift;nutrition_supplements organic;collector antique").split(';').associate { it.substringBefore(' ') to it.substringAfter(' ') } }

    private val WORDS by lazy { ("oyuncak müze>toymus;deniz müze,naval>seamus;müze,museum>museum;sanat galeri,art galler,resim galeri>gallery;kayıt stüd,prova stüd>recstud;seramik,çömlek>pottery;cam atöl>glassw;marangoz>joiner;saz ev,saz yap,luthier>luthier;satranç>chess;karaoke>karaoke;boks,kickboks>boxing;kaçış>escape;sanal gerçek>vrhall;kedi kafe,kedi cafe>catcafe;ortak ofis,cowork>cowork;dil kurs,language>language;diş hek,diş klin,ağız ve diş,dental>dentist;fizik ted,fizyo>physio;noter>notary;avukat,hukuk>lawyer;mimarlık>archit;ebru, hat >hatart;boza,şerbet,vefa >sherbet;turşu>pickles;kumpir>kumpir;künefe>kunefe;hamam>hammam;çizgi roman,comic>comics;maket>railmod;cilt ev,mücellit>binder;şemsiye,baston>umbrella;kaykay,skate>skate;yelken,marin >sailing; pul >stamps;zahire,tohum>seeds;berber,barber>barber;kuaför,hair,coiffeur>hair;güzellik,estetik,epilasyon>beauty;nail,tırnak>nails;dövme,tattoo>tattoo;sahaf>oldbooks;kitap kafe>bookcafe;kitabevi,kitap,book>books;kırtasiye,ofis malz>station;fotokopi,matbaa,copy,baskı>print;simit,fırın,ekmek,unlu,börek,bakery,poğaça>bakery;baklava,balkava,baklawa,güllüoğlu>baklava;pizza>pizza;burger>burger;döner>doner;çiğ köfte>cigk;köfte>kofte;pide,lahmacun>pide;kebap,kebab,ocakbaşı,ciğer>kebab;çorba>soup;" +
        "balık evi,balık lokanta,balık rest>fishr;balık>fish;ev yemek,lokanta,mantı>lokanta;tavuk,piliç,chicken>chicken;kokoreç,midye,tost,sandviç>kokorec;sushi,suşi>sushi;noodle,wok, çin >noodle;steak,et mangal>steak;meyhane,ocak >tavern;kahvaltı>break;dondurma>icecr;waffle>waffle;tatlı,pasta,patisserie>pastry;çikolata,chocolate>choco;kuruyemiş>nuts;aktar,baharat>spice;şarküteri,peynir>deli;tekel>offlic;nargile>hookah;oyun kafe>games;internet,net cafe>netcafe;" +
        "kıraathane,çay evi,çay oca,kahvehane>teahouse;kuru kahve>coffeer;vitamin,meyve su>juice;disco,disko,nightclub,night club,gece kul>club;lounge,kokteyl,cocktail,rooftop, bar >lounge;bira,pub>pub;kahve,coffee,cafe,kafe>cafe;kasap,et ürün>butcher;manav>greens;köy ürün,yöresel,çiftlik>eggs;organik>organic; bal ,zeytin>honey;su bayi,tüp>waterd;market,bakkal,gıda>grocer;gelinlik,abiye>bridal;terzi>tailor;çocuk,bebe,baby>kids;erkek giyim,takım elbise>men; kot ,jean>jeans;iç giyim,çorap>linger;ayakkabı,shoe>shoes;çanta,deri>bags;kumaş>fabric;tuhafiye,düğme>haber;" +
        "spor salon,fitness,gym>gym; spor, sport>sport;kamp,outdoor>outdoor; av >hunt;yatak>beds;halı>carpet;perde>curtain;ev tekstil,nevresim>bedding;mobilya,koltuk>sofa;aydınlatma,avize>light;züccaciye,porselen>china;mutfak>kitchen;beyaz eşya>white;bilgisayar,computer>computer;telefon tamir,gsm tamir>phonefix;telefon,gsm,iletişim,telekom,turkcell,vodafone>phones;elektronik>electro;elektrik>electr;antika>antique;çerçeve,galeri,sanat>art;nalbur,hırdavat,yapı>hardware;boya>paint;" +
        "tesisat,su tes>plumb;anahtar,çilingir>keys;çiçek,flower>flower;fidan,bahçe>garden;pet , pet,evcil>pet;akvaryum>aqua;veteriner>vet;oyuncak,toy>toys;müzik, saz >music;plak>record;foto>photo;hediye,gift>gift;parti,balon>party;kupa,bayrak>cups;parfüm>perfume;kozmetik>cosmet;optik,optic>optic;gümüş>silver;kuyumcu,altın,mücevher,jewel>jewel; saat>watch;eczane,pharmacy>pharm;medikal>medical;işitme>hear;çamaşır>laundry;kuru temizleme,temizleme>dryclean;ayakkabı tamir>cobbler;" +
        "turizm,seyahat,travel>travel;emlak,gayrimenkul>estate; bank,bankası>bank;döviz>exchange;ptt,kargo>post;iddaa,ganyan,şans>lottery;sigorta>insur;sürücü>driving;dans,yoga,pilates>dance;bisiklet>bike;motosiklet, motor>moto;lastik>tyres;oto galeri,otomotiv>cars; oto >parts;tütün,tobacco>smoke;sinema,cinema>cinema;bilardo>bowl;moda,giyim,butik,tekstil,oxxo,koton,defacto,waikiki,mango,zara,h&m,bershka,stradivarius,ipekyol,twist,adil ışık,vakko,beymen,boyner,pull&bear,c&a,primark,uniqlo,benetton,monoprix,lafayette>women;penti,calzedonia,suwen>linger;colin,levi,ltb,mavi jeans>jeans;kiğılı,damat,sarar,ramsey,altınyıldız,jack &>men;flo ,deichmann,kemal tanca,hotiç,derimod>shoes;nike,adidas,puma,skechers,foot locker>sneaker;decathlon,intersport>sport;gratis,rossmann,watsons,sephora,flormar,golden rose,mac >cosmet;teknosa,media markt,vatan bilg,apple,samsung,fnac,darty>electro;migros,şok ,a101,bim ,carrefour,macro,franprix,lidl,aldi>super;d&r,remzi,gibert>books;mado>icecr;starbucks,kahve dünyası,espresso,caribou>cafe;simit sarayı>bakery;ikea>sofa;karaca,paşabahçe,madame coco,english home>china;turk telekom,türk telekom>phones;akbank,garanti,ziraat,yapı kredi,halkbank,vakıfbank,denizbank,qnb,ing ,hsbc>bank").split(';').map { it.substringBefore('>').split(',') to it.substringAfter('>') } }
    private val lower = java.util.Locale("tr")
    /** The words of its name, else one of its sort, the same every time. */
    fun of(name: String, kind: String, seed: Int): STrade {
        val n = " " + name.lowercase(lower) + " "
        if (name.isNotBlank()) for ((w, id) in WORDS) if (w.any { it in n } && of(id) != null) return of(id)!!
        if (name.isNotBlank()) when (kind) { "cafe" -> return of("cafe")!!; "market" -> return of("super")!! }
        if (kind == "pharmacy") return of("pharm")!!
        val l = sorts[kind] ?: sorts.getValue("shop"); return l[StreetShapes.mix(seed, 41) % l.size]
    }
    private val sorts by lazy { all.filter { it.id != "cinema" && it.id != "cars" }.groupBy { it.kind } }
    fun door(d: SDoor): STrade = StreetMoods.dress(of(d.trade) ?: of(d.name, d.kind, d.seed), d.seed)

    /** The trades a shopping centre has, in an order of its own; food and film are put where they belong by the centre itself. */
    fun mall(seed: Int): List<STrade> { val no = setOf("grocer", "greens", "butcher", "fish", "waterd", "tyres", "parts", "hardware", "plumb", "electr", "hunt", "garden", "frozen", "eggs", "kebab", "doner", "pide", "kofte", "soup", "lokanta", "fishr", "steak", "burger", "pizza", "noodle", "sushi", "cigk", "break", "tavern", "chicken", "kokorec", "vegan", "teahouse", "hookah", "netcafe", "pub", "club", "lounge", "games", "cinema", "laundry", "cobbler", "bank", "cars", "moto", "vet", "tattoo", "lottery", "bowl", "driving", "fabric", "haber", "workw", "cups", "exchange", "post", "news", "offlic", "museum", "seamus", "boxing", "notary", "lawyer", "dentist", "physio", "joiner", "seeds", "pickles", "kumpir", "sherbet", "kunefe", "chess", "karaoke", "sailing", "cowork", "language", "archit"); return all.filter { it.id !in no }.sortedBy { StreetShapes.mix(seed, it.n * 13) } }
    val FOOD = listOf("burger", "pizza", "doner", "noodle", "chicken", "vegan", "kofte", "pide", "sushi", "cigk")

    // names nobody owns: a word and the trade, the way half of any high street is called
    private val WTR = listOf("Güneş", "Yıldız", "Çınar", "Lale", "Mavi", "Kardeşler", "Ada", "Defne", "Papatya", "Liman", "Zeytin", "Anadolu", "Altın", "Yakamoz", "Kırlangıç", "Fener", "Pınar", "Doğa", "Şafak", "Nehir", "Selvi", "Bahar", "Martı", "Nar", "Mercan", "Kervan", "Ihlamur", "Köşe", "Çarşı", "Poyraz", "Sedef", "Akasya", "Kumru", "Gonca", "Meltem", "Usta", "Eski Dost", "Mahalle", "Uğur", "Bereket")
    private val WEN = listOf("Sunrise", "Star", "Plane Tree", "Tulip", "Blue", "Brothers", "Island", "Laurel", "Daisy", "Harbour", "Olive", "Corner", "Golden", "Moonlight", "Swallow", "Lantern", "Spring", "Nature", "Dawn", "River", "Cypress", "April", "Seagull", "Pomegranate", "Coral", "Caravan", "Linden", "Main Street", "Market", "North Wind", "Pearl", "Acacia", "Dove", "Rosebud", "Breeze", "Craft", "Old Friend", "Town", "Lucky", "Plenty")
    fun invent(t: STrade, seed: Int, turkish: Boolean): String { val h = StreetShapes.mix(seed, 71); val w = (if (turkish) WTR else WEN)[h % WTR.size]; val n = if (turkish) t.tr else t.en; return if (h / 64 % 5 == 0) n else "$w $n" }
}
