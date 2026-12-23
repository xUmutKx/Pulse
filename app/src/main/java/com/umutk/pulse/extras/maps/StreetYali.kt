package com.umutk.pulse.extras.maps

import com.umutk.pulse.extras.maps.MarkMaker.Companion.MARBLE
import com.umutk.pulse.extras.maps.MarkMaker.Companion.PALE
import com.umutk.pulse.extras.maps.MarkMaker.Companion.STONE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The houses on the water along the Bosphorus, each at its own place (the places are Wikidata's, CC0) with its face to the sea, and the kiosks and castles between them. */
internal object StreetYali {
    /** name | latitude | longitude | the way it faces | width | depth | floors | kind (0 timber, 1 masonry with a pediment, 2 with corner towers, 3 a legation's summer house) | colour */
    private const val TABLE = """
Hafız Ahmed Paşa Yalısı|41.038551|29.032396|326|20|14|3|2|E9CE84
Yusuf Ziya Paşa Yalısı|41.039467|29.034163|326|17|14|2|1|E4B6A6
Kamil Paşa Yalısı|41.040348|29.035875|326|17|15|2|0|F3F0E7
Halil Haşim Bey Yalısı|41.040455|29.036148|326|19|12|3|1|F1EFE9
Dr. Fazıl Bey Yalısı|41.044735|29.044325|330|16|14|3|1|F3F0E7
Başmabeyinci Arif Bey Yalısı|41.044807|29.045107|329|18|12|3|0|CFCCC2
Hasip Paşa Yalısı|41.046250|29.047694|330|34|16|2|1|F2EEE4
Kalkavan Yalısı|41.046467|29.048298|331|21|11|3|1|F1EFE9
Hamit Paşa Yalısı|41.046780|29.048910|334|21|13|3|1|F3F0E7
Hüseyin Kazım Bey Yalısı|41.046894|29.049154|334|16|12|3|0|EFE4C6
Raife Hanım Yalısı|41.047009|29.049414|335|22|11|3|0|CFCCC2
Şevket Bey Yalısı|41.047428|29.051212|323|23|12|3|1|F0EBDD
Mustafa Reşid Efendi Yalısı|41.047508|29.050917|325|13|12|3|1|7C5638
Temel Yalısı|41.047695|29.027908|131|17|12|2|0|DDBB8E
Dr. Ali Rakım Bey Yalısı|41.047863|29.028122|131|15|14|3|0|A9402F
Fehime Sultan Yalısı|41.048611|29.028694|140|30|18|3|1|E9DFC8
Şemsettin Bey Yalısı|41.048641|29.052381|296|21|11|3|0|A9402F
Hatice Sultan Yalısı|41.048996|29.029611|144|33|20|3|1|EFE8D8
Sadullah Paşa Yalısı|41.049057|29.052298|280|20|18|2|0|9E3A2C
Fatma Sultan Yalısı|41.049318|29.030602|156|21|11|3|1|A9402F
Naime Sultan Yalısı|41.049946|29.032630|152|15|15|3|0|DDBB8E
Bostancıbaşı Abdullah Ağa Yalısı|41.050053|29.052494|255|16|14|2|0|CFCCC2
Server Bey Yalısı|41.051247|29.051598|253|16|13|3|1|E4B6A6
Noyel Eram Yalısı|41.051437|29.051558|247|12|12|2|1|EFE4C6
Baha Bey Yalısı|41.051563|29.051542|248|12|14|2|0|F1EFE9
Muazzez Hanım Yalısı|41.051716|29.051609|249|16|15|2|1|B4C8D3
Mabeynci Arif Bey Yalısı|41.058315|29.036182|124|16|11|3|1|A9402F
Muhsinizade Yalısı|41.058889|29.036222|124|23|12|3|1|F3F0E7
Abdülgaffar Bey Yalısı|41.061630|29.052574|312|13|13|2|1|F1EFE9
Yusuf Paşa Yalısı|41.061756|29.052643|312|13|13|3|1|F0EBDD
İffet Hanım Yalısı|41.062157|29.052996|311|13|14|3|0|E9CE84
Mahmut Nedim Paşa Yalısı Harem Bölümü|41.062325|29.053308|311|13|13|3|1|CFCCC2
Mahmut Nedim Paşa Yalısı Selamlık Bölümü|41.062561|29.053782|311|19|13|3|0|DDBB8E
Hacı Feyzi Efendi Yalısı|41.062729|29.053919|310|20|11|3|0|8E3B2E
Necmettin Efendi Yalısı|41.063103|29.054253|309|22|13|3|0|CFCCC2
Makbule Atadan Yalısı|41.063118|29.040569|121|20|11|2|0|F0EBDD
Serasker Rıza Paşa Yalısı|41.063461|29.054552|305|22|15|3|2|EDE4D0
Halil Paşa Yalısı|41.063778|29.040459|121|13|11|2|2|B4C8D3
Suna Kıraç Yalısı|41.063829|29.054825|304|15|15|3|0|F3F0E7
Halet Çambel Yalısı|41.064723|29.040765|118|20|15|3|0|A8392D
Ahmet Nazif Paşa Yalısı Harem Bölümü|41.065262|29.056005|300|16|12|2|0|E4B6A6
Ahmet Nazif Paşa Yalısı Selamlık Bölümü|41.065433|29.056130|300|14|15|2|1|F0EBDD
Fahrettin Türkkan Paşa Yalısı|41.065609|29.056370|298|14|15|3|0|EFE4C6
Erzincanlı Ahmet Paşa Yalısı|41.065674|29.056538|298|12|13|2|1|EFE4C6
Kazasker Osman Bey Yalısı|41.065784|29.056622|294|12|13|3|0|F3F0E7
Vehbi Bey Yalısı|41.065952|29.057081|293|22|14|3|0|E4B6A6
Kassan Yalısı|41.066349|29.057020|292|16|11|3|0|A9402F
Evrenosoğlu Hamid Bey Yalısı|41.066582|29.057188|291|22|13|2|0|EFE4C6
Fazıl Bey Yalısı|41.066895|29.057047|289|16|14|3|2|DDBB8E
Kadın Efendi Yalısı|41.067089|29.057089|288|13|15|3|1|F0EBDD
Kaptanlar Yalısı|41.067226|29.043394|105|14|13|3|0|F3F0E7
Recaizade Ekrem Bey Yalısı|41.067322|29.057083|287|18|14|3|0|F0ECE0
Beyhan Sultan Yalısı|41.070545|29.045095|90|19|11|2|0|F3F0E7
Clifton Yalısı|41.072372|29.055693|288|14|11|3|0|F3F0E7
Nuri Çapa Yalısı|41.073893|29.044393|79|17|13|2|0|E4B6A6
Edib Efendi Yalısı|41.074226|29.055969|322|42|18|2|2|EAD9A6
Ali Paşa Yalısı|41.074410|29.044010|77|23|15|2|2|F3F0E7
Monheim Yalısı|41.074867|29.060138|326|20|12|3|0|CFCCC2
Hadi Semi Bey Yalısı|41.075272|29.060942|326|21|13|2|1|B9C8A6
Kont Ostrorog Yalısı|41.075444|29.061417|326|27|14|2|0|A33A2E
Abud Efendi Yalısı|41.075889|29.061944|336|24|20|2|1|EFE7D2
İsmail Paşa Yalısı|41.075928|29.062347|327|18|15|2|2|F0EBDD
Kıbrıslı Yalısı|41.076250|29.062910|327|60|17|2|1|F3F0E8
Yılanlı Yalı|41.080982|29.053350|117|44|18|3|0|E6D7B2
Anadoluhisarı Sahilhane 102|41.081585|29.066446|275|13|14|2|1|B9C8A6
Anadoluhisarı Sahilhane 101|41.081600|29.066269|276|13|12|3|2|F3F0E7
Anadoluhisarı Sahilhane 104|41.081661|29.066639|274|16|14|2|0|F0EBDD
F. Nazlı Özkay Yalısı|41.081680|29.066864|272|17|13|3|0|B9C8A6
Riyaziyeci İzzet Bey Yalısı|41.081810|29.066202|277|19|13|3|0|EFE4C6
Komodor Remzi Bey Yalısı|41.082249|29.066183|278|13|12|3|0|B4C8D3
Pembe Yalı|41.082516|29.066380|278|16|13|3|0|E6A9A0
Şeyh Talât Efendi Yalısı|41.082653|29.066450|278|14|11|3|0|F3F0E7
Manastırlı İsmail Hakkı Bey Yalısı|41.082829|29.066607|278|13|13|3|0|DDBB8E
Köseleciler Yalısı|41.083015|29.066681|278|16|14|3|0|E9CE84
Fuat Paşa Yalısı|41.083611|29.066767|278|10|15|2|0|E4B6A6
Tevfik Bey Yalısı|41.083721|29.066740|277|10|14|2|0|DDBB8E
Rıza Bey Yalısı|41.083843|29.066799|277|12|13|3|0|E4B6A6
Bahriyeli Sedat Bey Yalısı|41.084095|29.066839|276|14|11|3|0|EFE4C6
Reşat Yılmaz Yalısı|41.084457|29.067104|273|18|12|3|0|EFE4C6
Fazilet Hanım Yalısı|41.084999|29.066940|267|17|15|2|1|F3F0E7
Kadri Raşit Paşa Yalısı|41.085681|29.056871|95|19|12|3|0|F0EBDD
Ferruh Efendi Yalısı|41.085968|29.066744|263|20|12|2|0|B4C8D3
Zarif Mustafa Paşa Yalısı|41.086617|29.066479|259|26|15|2|0|E8C9B8
Oduncubaşı Yalısı|41.086700|29.056688|94|23|13|3|1|F3F0E7
Amcazâde Hüseyin Paşa Yalı Kompleksi Güney Yalısı|41.087212|29.066349|260|13|14|3|1|F0EBDD
Amcazâde Hüseyin Paşa Yalı Kompleksi Harem Binası|41.087463|29.066326|260|19|11|3|0|8E3B2E
Amcazâde Hüseyin Paşa Yalı Kompleksi Bendegân Binası|41.088490|29.066198|265|18|11|2|0|EFE4C6
Amcazâde Hüseyin Paşa Yalı Kompleksi Meşruta Binası|41.088901|29.066074|267|13|11|3|1|E9CE84
Amcazâde Hüseyin Paşa Yalı Kompleksi Kuzey Yalısı|41.089119|29.065988|269|15|11|3|1|F1EFE9
Nuri Paşa Yalısı|41.089317|29.065947|269|17|14|3|0|F0EBDD
Marki Necip Bey Yalısı|41.090233|29.066147|276|20|14|3|1|EFE3C4
Hekimbaşı Yalısı|41.090778|29.066250|276|24|14|2|0|A6382C
Tophane Müşiri Zeki Paşa Yalısı|41.090797|29.056896|78|24|18|5|1|D9CFBB
Sahilhane 132|41.091171|29.056755|77|11|14|3|1|E4B6A6
Başokçu Yalısı|41.091286|29.056728|76|11|13|3|0|CFCCC2
Firdevs-Nuri Baras Yalısı|41.091728|29.056250|53|14|15|3|0|F0EBDD
Nasip Hanım Yalısı|41.092026|29.055750|51|17|14|2|1|7C5638
Hurşit Efendi Yalısı|41.093754|29.066813|249|21|11|2|1|B4C8D3
Makarnacılar Yalısı|41.093876|29.067039|246|19|12|3|2|CFCCC2
Mehmet Emin Ağa Yalısı|41.094158|29.067194|242|15|13|3|0|DDBB8E
Kanlıca Körfezi Yalıları 2|41.094727|29.067320|229|13|11|3|2|7C5638
Kanlıca Körfezi Yalıları 1|41.094807|29.067183|228|13|13|3|1|CFCCC2
Prenses Rukiye Yalısı|41.095043|29.066261|233|19|12|2|0|8E3B2E
Avukat Emcet Bey Yalısı|41.095142|29.066015|234|19|14|2|0|DDBB8E
Yağlıkçı Hacı Raşid Bey Yalısı|41.095249|29.065758|234|22|11|3|2|8E3B2E
Kadri Paşa Yalısı|41.096104|29.064894|238|18|12|3|0|E9CE84
Ferruh Efendi Yalısı Selamlık Bölümü|41.096302|29.064917|247|17|14|3|1|F0EBDD
Ferruh Efendi Yalısı Harem Bölümü|41.096470|29.064877|253|17|14|2|0|EFE4C6
Nazım Paşa Yalısı|41.096722|29.064781|258|13|15|3|0|F0EBDD
Ethem Pertev Yalısı|41.096893|29.064701|258|16|14|3|0|7C5638
Ali Mazhar Bey Yalısı|41.097095|29.064629|262|16|13|3|0|F0EBDD
Hacı Ahmet Bey Yalısı|41.097412|29.064445|272|16|13|3|1|DDBB8E
Remzi Bey Yalısı|41.098351|29.064833|277|20|12|2|1|8E3B2E
Türker İnanoğlu Yalısı|41.098611|29.065111|281|17|13|2|0|F3F0E7
Saffet Paşa Yalısı|41.098972|29.065121|285|19|15|3|1|EFE4C6
Yağcı Şefik Bey Yalısı Selamlık Bölümü|41.100376|29.065710|284|23|11|3|0|F3F0E7
Aziz İzzet Paşa Yalısı|41.100582|29.054621|109|30|16|3|1|EFE9DA
Yağcı Şefik Bey Yalısı|41.100655|29.065853|284|20|15|3|0|E9CE84
Mehmet Arifî Bey Yalısı|41.100849|29.065926|284|20|14|3|1|8E3B2E
Necati Bey Yalısı|41.101090|29.066048|283|19|15|3|2|F3F0E7
Esra Umur Yalısı|41.101414|29.066052|281|20|15|3|0|DDBB8E
Elbiseci Ahmet Bey Yalısı|41.101807|29.065979|281|23|11|3|2|B9C8A6
Yedi-Sekiz Hasan Paşa Yalısı|41.102497|29.066170|281|14|15|3|0|F3F0E7
Rasim Paşa Yalısı|41.102889|29.066667|285|16|13|3|0|F3F0E7
Şerifler Yalısı|41.104198|29.056284|109|28|15|2|0|EFE6C8
Hüseyin Hüsnü Efendi Yalısı|41.106625|29.074219|300|20|11|2|0|F3F0E7
Halil Ethem Paşa Yalısı|41.107441|29.077913|310|19|12|2|0|CFCCC2
Müşir Fuat Paşa Yalısı|41.111472|29.058139|110|20|12|3|0|B9C8A6
Recâizâde Mahmut Ekrem Bey Yalısı|41.113399|29.061890|122|22|15|3|0|B4C8D3
Faik Bey Pakize Hanım Yalısı|41.114052|29.062408|122|18|16|4|2|F2EFE6
Afif Paşa Yalısı|41.114472|29.062667|121|26|18|4|2|EDE6D6
Mısırlı Ebu Bekir Ratip Yalısı|41.115143|29.063400|121|24|17|3|1|F0E7D3
Selahattin Adil Paşa Yalısı|41.115410|29.063564|120|22|15|3|0|A9402F
Tahsin Bey Yalısı|41.115765|29.063724|119|20|11|2|0|F0EBDD
Hacı Kaptan Yalısı|41.116299|29.093986|321|15|15|2|1|B9C8A6
Madenci Arif Bey Yalısı|41.116493|29.064190|117|19|15|2|0|E4B6A6
Andonaki Yalısı|41.117024|29.095289|312|15|13|2|0|E4B6A6
Zafer Hanım Yalısı|41.117546|29.096182|304|19|15|3|1|F0EBDD
Fehime Hanım Yalısı|41.117809|29.096277|303|13|14|2|2|7C5638
Tiryal Hanım Yalısı|41.117943|29.096293|294|13|14|2|0|F3F0E7
İstapan Yalısı|41.117985|29.066967|141|14|14|3|1|EFE4C6
Faruk Sezerar Yalısı|41.118065|29.067200|140|19|14|3|1|F1EFE9
Tevfik Paşa Yalısı|41.118137|29.096521|291|21|12|3|0|8E3B2E
Dr. Rasim Ferit Bey Yalısı|41.118385|29.067690|139|18|15|3|0|F3F0E7
Şehzade Burhaneddin Efendi Yalısı|41.118759|29.068354|136|44|18|3|1|F1ECDF
Ali Paşa Yalısı|41.118862|29.096764|290|15|11|2|0|B4C8D3
Saip Özden Yalısı|41.119225|29.068941|133|18|15|3|0|DDBB8E
Tebrike Hanım Yalısı|41.119434|29.096823|285|18|14|3|1|8E3B2E
Muzaffer Gazioğlu Yalısı|41.119511|29.069340|127|20|13|3|1|B9C8A6
Kara Todori Yalısı|41.119694|29.069443|125|18|14|3|1|F0EBDD
Ali Paşa Yalısı|41.120186|29.097231|286|15|13|3|1|8E3B2E
Sait Halim Paşa Yalısı|41.120389|29.070194|115|46|24|2|1|F1EDE0
Feridun Bey Yalısı|41.121113|29.070414|117|20|12|3|1|A9402F
Mısırlı Fuat Bey Yalısı|41.121353|29.070665|116|21|15|3|0|E9CE84
Boyvadaoğlu Yalısı|41.121578|29.070776|116|15|15|3|0|DDBB8E
İkiz Yalı|41.122074|29.070997|115|23|13|3|0|7C5638
Aleko Nikolaidis Yalısı|41.122299|29.071344|111|11|11|2|2|B4C8D3
Ali Rıza Paşa Yalısı|41.122410|29.071409|110|11|14|2|0|B4C8D3
Dr. Muvaffak Gönen Yalısı|41.122719|29.071522|104|11|12|3|1|B4C8D3
Dadyan Yalısı|41.122822|29.071600|103|11|12|3|2|B4C8D3
Kosti Rozi Yalısı|41.123001|29.071670|103|19|13|3|2|8E3B2E
Sandoz Yalısı|41.123211|29.071695|102|17|14|3|0|DDBB8E
Feridun Bey Yalısı|41.124184|29.098169|281|16|12|2|0|CFCCC2
Bilimer Yalısı|41.124424|29.071457|83|18|14|3|0|B9C8A6
Ziya Kalkavan Yalısı|41.125000|29.071318|79|15|12|3|1|CFCCC2
Said İbrahim Yalısı|41.125732|29.070581|59|21|13|2|0|EFE4C6
Mühendis Nebil Sarper Yalısı|41.127220|29.069342|74|16|15|2|0|DDBB8E
Hakim Şevket Bey Yalısı|41.132629|29.091608|275|21|13|3|1|B4C8D3
Niyazi Kaptan Yalısı|41.132832|29.091642|244|10|12|3|0|F1EFE9
Hamamcı Hafız Bey Yalısı|41.132923|29.091707|243|10|13|2|0|B9C8A6
Hamlacıbaşı Yalısı|41.133118|29.091747|242|20|13|3|0|E4B6A6
Mehmet Bey Yalısı|41.133533|29.091728|236|18|15|2|1|B4C8D3
Hacı Mustafa Bey Yalısı|41.133717|29.091700|235|18|15|2|1|8E3B2E
Gümrükçü Abdullah Efendi Yalısı|41.134781|29.090134|231|9|14|3|1|B9C8A6
Hüsnü Paşa Yalısı|41.134792|29.090014|230|9|12|2|1|B4C8D3
Miralay Muhittin Bey Yalısı|41.134941|29.089623|219|23|11|3|0|EFE4C6
Alman Büyükelçilik Yazlığı|41.135475|29.059656|52|38|18|3|3|E9DFC6
Sahilhane 10|41.136368|29.087229|208|10|11|3|0|DDBB8E
Sahilhane 9|41.136406|29.087103|202|10|13|3|0|B9C8A6
Sahilhane 7|41.136501|29.086901|201|17|13|3|0|E9CE84
Karanî Yalısı|41.136562|29.086685|201|17|12|3|2|E4B6A6
Ahmet Mithat Efendi Yalısı|41.136723|29.086145|201|15|13|3|0|F1EFE9
Niyazi Kaptan Yalısı|41.136868|29.085714|201|14|13|2|0|F1EFE9
Yüzüklü Yalı|41.136955|29.085228|200|16|11|3|0|DDBB8E
Sahilhane 1|41.137012|29.085033|200|16|13|3|1|F3F0E7
Kimon Palamidis Evyanidis Yalısı|41.137463|29.056089|81|15|11|3|0|B4C8D3
Zografos Yalısı|41.137554|29.055897|82|17|15|3|1|A9402F
İtalyan Büyükelçiliği Yazlığı|41.140720|29.056994|80|44|18|4|3|C9B48F
İpsilanti Yalısı|41.141453|29.056562|87|36|16|3|3|D8CDB4
İngiliz Elçiliği Yazlık Sarayı|41.143581|29.054981|67|36|16|3|3|E9E4D6
Memduh Paşa Yalısı|41.147968|29.048983|60|21|15|3|0|EFE4C6
Dikranyan Yalısı|41.153397|29.037901|95|13|14|3|1|DDBB8E
Perihan Ataman Yalısı|41.160053|29.043266|142|13|11|3|0|F3F0E7
Beyazcıyan Yalısı|41.160698|29.044544|145|21|12|2|0|B4C8D3
Fuat Paşa Yalısı|41.161072|29.045668|142|21|12|3|0|A9402F
İspanya Elçiliği Yazlığı|41.162003|29.046648|137|22|15|3|3|EAD6A0
Portakalyan Yalısı|41.162731|29.047787|137|19|12|2|0|F3F0E7
Azaryan Yalısı|41.163024|29.048050|141|18|17|4|0|8A5B3C
Sandalciyan Yalısı|41.163666|29.049309|143|14|13|3|0|F1EFE9
Rusya Büyükelçiliği Yazlığı|41.164383|29.050495|144|48|18|3|3|EBD9A4
Sait Paşa Yalısı|41.165402|29.053932|171|14|14|2|0|E4B6A6
Eser Eseyan Yalısı|41.165405|29.054935|156|16|12|3|0|F1EFE9
Kocataş Yalısı|41.165424|29.054539|158|13|12|3|0|E9CE84
Kayseriliyan Yalısı|41.165440|29.055149|155|16|11|2|0|E4B6A6
Kaptan Bey Yalısı|41.165478|29.055664|155|23|14|3|0|EFE4C6
Elmasyan Yalısı|41.166538|29.056770|140|21|14|3|1|F0EBDD
Hamamcıoğlu Yalısı|41.170319|29.059816|125|15|11|2|2|A9402F
Ercan Düzgit Yalısı|41.172325|29.065397|140|13|15|2|1|F3F0E7
Marko Paşa Yalısı|41.176777|29.087967|285|19|13|3|0|CFCCC2"""
    /** The few colours the table gives to many houses, and what the shore's old houses are really painted in: never like the last ones along the water. */
    private val COMMON = setOf("F3F0E7", "F0EBDD", "DDBB8E", "EFE4C6", "B4C8D3", "E4B6A6", "CFCCC2", "F1EFE9", "B9C8A6", "8E3B2E", "A9402F", "E9CE84", "7C5638")
    private val PAINT = intArrayOf(0xF1EDE2, 0x9C4636, 0xE3CFA6, 0xDDAE9E, 0xF3EFE8, 0xA9BECB, 0xC9A074, 0xEDE4CC, 0x8A6A4E, 0xB7C2A6, 0xE9E3D6, 0x7E3A30, 0xE2C98E, 0xCFC9BD, 0xD9C3B4, 0x8FA6B2, 0xEFE8DA, 0xC98E72, 0x9DAA94, 0xF0E7D0, 0xB05A48, 0xD8D2C6, 0x6E5444, 0xE8D2C4, 0xC7B08C)
    private fun paint(s: Int, last: List<Int>): Int {
        fun apart(a: Int, b: Int) = abs((a shr 16 and 255) - (b shr 16 and 255)) + abs((a shr 8 and 255) - (b shr 8 and 255)) + abs((a and 255) - (b and 255))
        fun near(c: Int) = last.minOfOrNull { apart(c, it) } ?: 999
        val from = abs(s / 11) % PAINT.size; for (i in 0 until PAINT.size) { val c = PAINT[(from + i * 7) % PAINT.size]; if (near(c) > 64) return c }; return PAINT.maxBy { near(it) } }
    val all: List<SFamed> by lazy { val last = ArrayDeque<Int>(); TABLE.trim().lines().map { l -> val q = l.split('|'); val w = q[4].toFloat(); val d = q[5].toFloat(); val s = q[0].hashCode()
        val c = if (q[8] in COMMON) paint(s, last) else q[8].toInt(16); last.addLast(c); if (last.size > 4) last.removeFirst()
        SFamed(q[0], q[1].toDouble(), q[2].toDouble(), q[3].toFloat(), max(w, d) + 6f, listOf(floatArrayOf(0f, 0f, w / 2 + 1.5f, d / 2 + 1.5f)), listOf(floatArrayOf(0f, 0f, w / 2, d / 2)), afloat = true, sight = 2400f) { yali(w, d, q[6].toInt(), q[7].toInt(), c, s) } } + kiosks }

    /** A tall window that opens in two leaves: a white frame, the glass, and shutters if it has them. */
    private fun MarkMaker.pane(x: Float, y: Float, nx: Float, ny: Float, w: Float, h: Float, z: Float, frame: Int, shut: Int = 0) { val tx = -ny; val ty = nx; fun leaf(o: Float, a: Float, b: Float, z0: Float, z1: Float, c: Int, k: Float) { val px = x + nx * o; val py = y + ny * o; m.quad(px + tx * a, py + ty * a, z0, px + tx * b, py + ty * b, z0, px + tx * b, py + ty * b, z1, px + tx * a, py + ty * a, z1, c, k, 0f, 0f, b - a, z1 - z0) }
        if (fine) { leaf(.04f, -w / 2 - .14f, w / 2 + .14f, z - .12f, z + h + .16f, frame, K.MARBLE); if (shut != 0) for (e in floatArrayOf(-1f, 1f)) { val c = e * w * .77f; leaf(.07f, c - w * .23f, c + w * .23f, z, z + h, shut, K.SIDING) } }
        leaf(.08f, -w / 2, w / 2, z, z + h, 0x39424E, K.LATTICE) }
    private fun MarkMaker.panes(x0: Float, y0: Float, x1: Float, y1: Float, n: Int, w: Float, h: Float, z: Float, frame: Int, shut: Int = 0) { val l = hypot(x1 - x0, y1 - y0); val nx = (y1 - y0) / l; val ny = -(x1 - x0) / l; for (i in 0 until n) { val t = (i + .5f) / n; pane(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, nx, ny, w, h, z, frame, shut) } }
    /** Walls with windows on every side. */
    private fun MarkMaker.storey(x: Float, y: Float, w: Float, d: Float, z: Float, h: Float, c: Int, k: Float, frame: Int, shut: Int, tall: Float) { block(x, y, w, d, z, z + h, c, k); val a = w / 2; val b = d / 2; val n = max(1, (w / 2.5f).toInt()); val q = max(1, (d / 2.7f).toInt()); val s = z + (h - tall) * .42f
        panes(x + a, y + b, x - a, y + b, n, 1.12f, tall, s, frame, shut); panes(x - a, y - b, x + a, y - b, n, 1.12f, tall, s, frame, shut); panes(x - a, y + b, x - a, y - b, q, 1.12f, tall, s, frame, shut); panes(x + a, y - b, x + a, y + b, q, 1.12f, tall, s, frame, shut)
        if (fine) for (e in floatArrayOf(-1f, 1f)) for (f in floatArrayOf(-1f, 1f)) block(x + e * (a - .1f), y + f * (b - .1f), .34f, .34f, z, z + h, frame, K.MARBLE) }
    private fun MarkMaker.quay(w: Float, d: Float) { block(0f, d / 2 - 1f, w + 5f, 9f, -4f, .75f, 0xB9B1A2, K.ASHLAR); block(0f, 0f, w + 1f, d + 1f, -5f, 1f, 0xB4AB9A, K.ASHLAR); if (fine) { val y = d / 2 + 3.2f; var x = -w / 2 - 2f; while (x <= w / 2 + 2f) { if (abs(x) > 1.6f) m.post(x, y, .05f, .75f, 1.65f, 0xE8E6DF, K.CABLE, 5); x += 1.5f }; for (e in floatArrayOf(-1f, 1f)) m.box(e * (w / 4 + 1.3f), y, w / 2 + .6f, .05f, 1.6f, 1.68f, 0xE8E6DF, K.CABLE); for (i in 0..3) block(0f, d / 2 + 3.6f + i * .3f, 3f, .3f, -1f, .6f - i * .2f, 0xC7C0B2, K.MARBLE) } }

    private fun MarkMaker.yali(w: Float, d: Float, floors: Int, kind: Int, c: Int, s: Int) { quay(w, d); val tile = intArrayOf(0x97604B, 0x8A5344, 0xA06C54, 0x7E584A)[abs(s / 13) % 4]; val h = if (floors > 3) 3.5f else if (floors == 2) 4.3f else 3.8f; val z = 1f; val top = z + floors * h; val dark = (c shr 16 and 255) < 0xB8; val frame = if (dark) 0xF2EFE6 else 0xFBFAF5; val timber = kind == 0 || kind == 2; val k = if (timber) K.SIDING else K.PLASTER; val shut = if (kind == 0 && s % 3 == 0) intArrayOf(0x4E6B52, 0x6A4A34, 0xE7E2D6)[abs(s / 7) % 3] else 0; val tall = min(2.5f, h * .62f); val b = d / 2
        for (f in 0 until floors) storey(0f, 0f, w, d, z + f * h, h, if (f == 0 && !timber) 0xDDD6C6 else c, if (f == 0 && !timber) K.ASHLAR else k, frame, shut, if (f == 0) tall * .92f else tall)
        if (fine) for (f in 1 until floors) block(0f, 0f, w + .24f, d + .24f, z + f * h - .16f, z + f * h + .06f, frame, K.MARBLE)
        // the middle room leans out over the water, on brackets
        val bay = min(w * .42f, 9f); val out = if (kind == 1) .5f else 1.5f; val y = b + out / 2; block(0f, y, bay, out, z + h - .1f, top, c, k); val n = max(1, (bay / 1.9f).toInt()); for (f in 1 until floors) { panes(bay / 2, b + out, -bay / 2, b + out, n, 1.15f, tall, z + f * h + (h - tall) * .42f, frame); if (out > 1f) { pane(bay / 2, y, 1f, 0f, .8f, tall, z + f * h + (h - tall) * .42f, frame); pane(-bay / 2, y, -1f, 0f, .8f, tall, z + f * h + (h - tall) * .42f, frame) } }
        if (fine && out > 1f) for (e in intArrayOf(-2, -1, 0, 1, 2)) m.limb(e * bay * .23f, b, z + h - 1.5f, e * bay * .23f, b + out - .1f, z + h - .1f, .1f, .12f, .1f, .12f, 4, frame, K.MARBLE)
        // the door to the quay; beside it the arch the boats went in by
        pane(0f, b, 0f, 1f, 1.7f, 2.7f, z + .02f, frame); if (w > 15f && s % 2 == 0) arch(w * .33f, b + .06f, 0f, 1f, 2.6f, 2.7f, .1f, 0x20262C, K.FLAT)
        when (kind) {
            1, 3 -> { block(0f, 0f, w + .9f, d + .9f, top - .1f, top + .35f, frame, K.MARBLE); hip(0f, 0f, w + .5f, d + .5f, top + .35f, min(3.2f, d * .17f), if (s % 2 == 0) 0x8D99A5 else tile, if (s % 2 == 0) K.LEAD else K.TILE)
                // four columns carry a balcony, a gable closes the middle over them
                val g = b + out; for (e in intArrayOf(-3, -1, 1, 3)) m.post(e * bay / 6.6f, g + 1.3f, .2f, .75f, z + h - .25f, MARBLE, K.MARBLE, if (fine) 10 else 5); block(0f, g + .8f, bay + .6f, 1.7f, z + h - .25f, z + h, frame, K.MARBLE); if (fine) { var x = -bay / 2; while (x <= bay / 2) { m.post(x, g + 1.5f, .07f, z + h, z + h + .85f, frame, K.MARBLE, 5); x += .42f } }; block(0f, g + 1.5f, bay + .5f, .2f, z + h + .85f, z + h + .98f, frame, K.MARBLE)
                val p = bay * .55f; val r = bay * .2f; val zt = top + .35f; m.v(-p, g + .1f, zt, 0f, 1f, 0f, c, -p, 0f, K.PLASTER); m.v(p, g + .1f, zt, 0f, 1f, 0f, c, p, 0f, K.PLASTER); m.v(0f, g + .1f, zt + r + .5f, 0f, 1f, 0f, c, 0f, r, K.PLASTER); for (e in floatArrayOf(-1f, 1f)) { m.limb(e * p, g + .1f, zt, 0f, g + .1f, zt + r + .55f, .25f, .14f, .25f, .14f, 4, frame, K.MARBLE, false); if (e > 0) m.quad(p, g, zt, p, b - 3f, zt, 0f, b - 3f, zt + r + .5f, 0f, g, zt + r + .5f, tile, K.TILE) else m.quad(0f, g, zt + r + .5f, 0f, b - 3f, zt + r + .5f, -p, b - 3f, zt, -p, g, zt, tile, K.TILE) }
                if (kind == 3) { block(0f, 0f, 5f, 5f, top + 1f, top + 5.5f, c, k); rows(0f, 0f, 5f, 5f, 2, 2, 1.1f, 2f, top + 2.7f); block(0f, 0f, 5.7f, 5.7f, top + 5.5f, top + 5.8f, frame, K.MARBLE); hip(0f, 0f, 5.5f, 5.5f, top + 5.8f, 2.6f, 0x8D99A5); m.post(0f, 0f, .06f, top + 8.2f, top + 12f, 0xD8D8D4, K.CABLE) } }
            else -> { // wide eaves with a painted underside
                block(0f, .3f, w + 2f, d + 2.6f, top, top + .22f, frame, K.MARBLE); hip(0f, .3f, w + 2.2f, d + 2.8f, top + .22f, min(3.4f, d * .19f), tile, K.TILE); if (fine) { var x = -w / 2; while (x <= w / 2) { m.limb(x, b, top - .55f, x, b + 1.1f, top, .06f, .08f, .06f, .08f, 4, frame, K.MARBLE, false); x += 1.25f } }
                for (e in floatArrayOf(-.28f, .24f)) { block(w * e, -d * .1f, .8f, .8f, top + 1f, top + 4.1f, 0xB08468, K.BRICK); block(w * e, -d * .1f, 1f, 1f, top + 4.1f, top + 4.3f, 0xC9BFAE, K.PLASTER) }
                if (kind == 2) for (e in floatArrayOf(-1f, 1f)) { val x = e * (w / 2 - .6f); val r = min(2.5f, w * .13f); tube(x, b - .3f, r, r, z + h - .2f, top + 3.4f, 8, c, K.SIDING, .39f, true); for (f in 1..floors) for (i in 0 until 5) { val a = (i + .5f) * PI.toFloat() / 4 - .39f + .39f; pane(x + cos(a) * r * .93f, b - .3f + sin(a) * r * .93f, cos(a), sin(a), .85f, tall, z + f * h + .8f, frame) }; tube(x, b - .3f, r * 1.16f, r * 1.16f, top + 3.4f, top + 3.65f, 8, frame, K.MARBLE, .39f, true); turned(x, b - .3f, 16, 0x5E6B72, K.LEAD, r * 1.12f, top + 3.65f, r * 1.22f, top + 4.5f, r * .72f, top + 6.2f, r * .22f, top + 8f, .05f, top + 10.4f) } } }
        // a pine or two behind it, and the motorboat at the steps
        if (fine && s % 3 != 1) { val x = w * .34f; val y = b + 6.4f; val hull = intArrayOf(0xF4F4F0, 0x7A3E22, 0x1F3550)[abs(s / 5) % 3]; m.limb(x - 3.2f, y, .25f, x + 2.2f, y, .25f, .7f, .55f, .95f, .6f, 8, hull, K.CABLE); m.limb(x + 2.2f, y, .25f, x + 4.4f, y, .5f, .95f, .6f, .06f, .2f, 8, hull, K.CABLE); m.box(x - .4f, y, 2.2f, 1.3f, .7f, 1.35f, 0xF2F0EA, K.CABLE); m.box(x + .75f, y, .08f, 1.35f, 1.35f, 1.8f, 0x9FB6C2, K.WINDOWS) } }

    private fun r(x: Float, y: Float, a: Float, b: Float) = floatArrayOf(x, y, a, b)
    /** What is no common house, made one by one. */
    private val kiosks: List<SFamed> by lazy { listOf(
        // a palace that burnt: its brick shell stands, a hall of glass and steel hangs in it
        SFamed("Esma Sultan Yalısı", 41.0476449, 29.0274191, 121f, 34f, listOf(r(0f, 0f, 26f, 11f)), listOf(r(0f, 0f, 24f, 8.5f)), true, sight = 3000f) { quay(48f, 17f); val c = 0xA8674A; for (e in floatArrayOf(-1f, 1f)) { arcade(-24f, e * 8.5f, 24f, e * 8.5f, 9, 4.6f, 6.6f, .8f, c, K.BRICK, false, z0 = 1f); arcade(-24f, e * 8.5f, 24f, e * 8.5f, 9, 10.2f, 12.2f, .8f, c, K.BRICK, false, z0 = 6.6f); arcade(-24f, e * 8.5f, 24f, e * 8.5f, 9, 15.6f, 17.6f, .8f, c, K.BRICK, false, z0 = 12.2f); block(e * 24f, 0f, .8f, 17f, 1f, 17.6f, c, K.BRICK) }; block(0f, 0f, 45f, 14.6f, 1f, 16.8f, 0x8FA9B4, K.LATTICE); block(0f, 0f, 45.4f, 15f, 16.8f, 17.1f, 0x5E666B, K.CABLE) },
        // the haunted house: nine floors of red brick on the slope, a tower with a pointed roof
        SFamed("Perili Köşk", 41.08907, 29.05657, 95f, 26f, listOf(r(0f, 0f, 13f, 12f)), listOf(r(0f, 0f, 11f, 10f)), true, sight = 4500f) { val c = 0xA6503A; block(0f, 0f, 22f, 20f, -8f, 5f, 0xCFC4AE, K.ASHLAR); block(0f, 0f, 22f, 20f, 5f, 31f, c, K.BRICK); for (f in 0 until 7) { rows(0f, 0f, 22f, 20f, 6, 5, 1.3f, 2.5f, 5.6f + f * 3.65f, point = f % 2 == 1); if (fine) block(0f, 0f, 22.4f, 20.4f, 5f + f * 3.65f, 5.25f + f * 3.65f, PALE, K.MARBLE) }; rows(0f, 0f, 22f, 20f, 4, 3, 1.8f, 3.2f, .8f)
            for (f in 1..5) { block(0f, 10.9f, 7f, 1.8f, 4.7f + f * 3.65f, 5f + f * 3.65f, PALE, K.MARBLE); if (fine) for (i in -4..4) m.post(i * .8f, 11.6f, .05f, 5f + f * 3.65f, 5.95f + f * 3.65f, 0x30363A, K.CABLE, 4) }; block(0f, 0f, 23.4f, 21.4f, 31f, 31.6f, PALE, K.MARBLE); hip(0f, 0f, 22.6f, 20.6f, 31.6f, 4.5f, 0x5E6B72)
            tube(8.6f, 7.6f, 3.6f, 3.6f, 2f, 38f, 12, c, K.BRICK, lid = true); for (f in 0 until 9) ring(8.6f, 7.6f, 3.5f, 6, 1f, 2.2f, 5.6f + f * 3.65f); tube(8.6f, 7.6f, 4.2f, 4.2f, 38f, 38.5f, 12, PALE, K.MARBLE, lid = true); tube(8.6f, 7.6f, 4.1f, .1f, 38.5f, 47f, 12, 0x5E6B72, K.LEAD); alem(8.6f, 7.6f, 46.8f, .5f) },
        // the oldest: one room on posts over the water, three rows of windows under wide eaves, all rust red
        SFamed("Amcazade Hüseyin Paşa Yalısı", 41.0884751, 29.065847, 266f, 22f, listOf(r(0f, 0f, 10f, 9f)), listOf(r(0f, 0f, 8f, 7f)), true, sight = 2400f) { val c = 0x9A3B2A; block(0f, -3f, 17f, 10f, -4f, 1.6f, 0xA79E8D, K.ASHLAR); storey(0f, -3f, 15f, 9f, 1.6f, 4f, c, K.SIDING, 0x7C3222, 0, 2.2f); storey(0f, 4.4f, 8f, 7f, 1.6f, 4f, c, K.SIDING, 0x7C3222, 0, 2.2f); for (x in -2..2) for (y in 0..1) m.limb(x * 1.8f, 3f + y * 4.4f, -3f, x * 1.8f, 3f + y * 4.4f, 1.6f, .16f, .16f, .16f, .16f, 6, 0x4A3A2E, K.WOOD); block(0f, -3f, 17.4f, 11.4f, 5.6f, 5.8f, 0x7C3222, K.WOOD); hip(0f, -3f, 17.6f, 11.6f, 5.8f, 2.2f, 0xA9583C, K.TILE); block(0f, 4.4f, 10.4f, 9.4f, 5.6f, 5.85f, 0x7C3222, K.WOOD); hip(0f, 4.4f, 10.6f, 9.6f, 5.85f, 2.4f, 0xA9583C, K.TILE); dome(0f, 4.4f, 7.6f, 1.9f) },
        // the sultan's hunting lodge at the sweet waters: white marble carved all over, a double stair to a basin
        SFamed("Küçüksu Kasrı", 41.07977, 29.06555, 276f, 34f, listOf(r(0f, 0f, 21f, 9f)), listOf(r(0f, 0f, 14f, 7.5f)), true, sight = 3000f) { quay(34f, 17f); wing(0f, 0f, 27f, 15f, 2, 5.6f, 0xF1EDE4, 0xFBF9F4, rise = 1.2f); for (e in floatArrayOf(-1f, 1f)) tube(e * 8.6f, 7.2f, 3.4f, 3.4f, 1f, 13f, 20, 0xF1EDE4, K.MARBLE, lid = true); for (e in floatArrayOf(-1f, 1f)) { ring(e * 8.6f, 7.2f, 3.4f, 5, 1.3f, 3.2f, 2.4f, .1f, 2.9f); ring(e * 8.6f, 7.2f, 3.4f, 5, 1.3f, 3.2f, 8f, .1f, 2.9f) }; for (e in intArrayOf(-3, -1, 1, 3)) { m.post(e * 1.1f, 9f, .26f, 1f, 6.4f, MARBLE, K.MARBLE, 10); m.post(e * 1.1f, 9f, .24f, 7f, 12f, MARBLE, K.MARBLE, 10) }; block(0f, 8.6f, 9f, 2.2f, 6.4f, 7f, MARBLE, K.MARBLE); block(0f, 8.6f, 9f, 2.2f, 12f, 12.8f, MARBLE, K.MARBLE); for (e in floatArrayOf(-1f, 1f)) for (i in 0..6) block(e * (2f + i * .7f), 11f + i * .12f, .7f, 2.4f, .7f, 1f + i * .14f, MARBLE, K.MARBLE); if (fine) { tube(0f, 13.4f, 2.2f, 2.2f, .7f, 1.15f, 20, MARBLE, K.MARBLE, lid = true); m.post(0f, 13.4f, .16f, 1.1f, 2.6f, MARBLE, K.MARBLE, 8) } },
        // the burnt palace that became a hotel: a long front on the quay, a gate of columns in its middle
        SFamed("Çırağan Sarayı", 41.0434671, 29.0153145, 157f, 76f, listOf(r(0f, 0f, 62f, 23f)), listOf(r(0f, 0f, 57f, 19f)), true, sight = 4500f) { quay(116f, 40f); val c = 0xEDE7DB; wing(0f, 0f, 58f, 36f, 3, 6.2f, c, MARBLE, rise = 2f); for (e in floatArrayOf(-1f, 1f)) wing(e * 42f, 2f, 28f, 32f, 3, 6f, c, MARBLE, rise = 2f); portico(0f, 18.6f, -1f, 0f, 22f, 13f, 8, MARBLE); for (i in 0 until 22) block(-55f + i * 5.24f, 24f, .4f, .4f, .7f, 2f, MARBLE, K.MARBLE); block(0f, 24f, 112f, .2f, 1.8f, 2f, MARBLE, K.MARBLE) },
        // the cadets' school: a long white front with a tower under a pointed cap at each end
        SFamed("Kuleli Askeri Lisesi", 41.0583, 29.05417, 278f, 92f, listOf(r(0f, 0f, 58f, 78f)), listOf(r(0f, 7f, 56f, 9f)), true, sight = 6500f) { val c = 0xF0EDE4; quay(112f, 24f); wing(0f, 6f, 108f, 18f, 3, 5f, c, 0xFBFAF5, 0xA9583C, 3.4f); for (e in floatArrayOf(-1f, 1f)) { wing(e * 47f, -40f, 16f, 74f, 3, 5f, c, 0xFBFAF5, 0xA9583C, 3f); val x = e * 53f; tube(x, 14f, 4.4f, 4.4f, 0f, 27f, 8, c, K.PLASTER, .39f, true); for (f in 0..4) ring(x, 14f, 4.1f, 8, 1.2f, 2.6f, 2.2f + f * 5f, -.39f); tube(x, 14f, 5f, 5f, 27f, 27.8f, 8, 0xFBFAF5, K.MARBLE, .39f, true); tube(x, 14f, 4.8f, .1f, 27.8f, 43f, 8, 0x5E6B72, K.LEAD, .39f); alem(x, 14f, 42.8f, .8f) }; wing(0f, -72f, 80f, 14f, 3, 5f, c, 0xFBFAF5, 0xA9583C, 3f); portico(0f, 15f, -1f, 0f, 18f, 12f, 6, MARBLE) },
        // the khedive's house in its grove: a yellow half ring, and the tower that looks over the strait
        SFamed("Hidiv Kasrı", 41.10507, 29.07387, 200f, 40f, listOf(r(0f, 0f, 29f, 22f)), listOf(r(0f, 0f, 24f, 13f)), sight = 5000f) { val c = 0xEBD9A8; block(0f, 0f, 50f, 27f, -6f, .6f, STONE); wing(0f, 0f, 48f, 24f, 2, 5.4f, c, 0xFBF6E8, 0xA9583C, 3f); tube(0f, 12f, 8.5f, 8.5f, 0f, 13f, 28, c, K.PLASTER, lid = true); ring(0f, 12f, 8.5f, 9, 1.6f, 3.4f, 2f, .2f, 2.75f); ring(0f, 12f, 8.5f, 9, 1.6f, 3.4f, 7.6f, .2f, 2.75f); tube(0f, 12f, 9.1f, 9.1f, 12.6f, 13.2f, 28, 0xFBF6E8, K.MARBLE, lid = true); for (i in 0 until 10) { val a = .15f + i * .315f; m.post(cos(a) * 11.6f, 12f + sin(a) * 11.6f, .3f, 0f, 5f, 0xFBF6E8, K.MARBLE, 10) }
            block(17f, -2f, 6.4f, 6.4f, 0f, 30f, c, K.PLASTER); rows(17f, -2f, 6.4f, 6.4f, 1, 1, 1.2f, 3f, 15f); rows(17f, -2f, 6.4f, 6.4f, 2, 2, 1.6f, 3.6f, 25f); block(17f, -2f, 8.4f, 8.4f, 30f, 30.7f, 0xFBF6E8, K.MARBLE); hip(17f, -2f, 8f, 8f, 30.7f, 3f, 0xA9583C, K.TILE); m.post(17f, -2f, .08f, 33.5f, 39f, 0xD8D8D4, K.CABLE) },
        // the older castle on the other shore: a square keep in a ring of walls, by the stream
        SFamed("Anadolu Hisarı", 41.082139, 29.067028, 270f, 62f, listOf(r(0f, 0f, 14f, 14f)), listOf(r(0f, 0f, 6.5f, 6.5f)), true, sight = 4500f) { val c = 0xA79C88; block(0f, 0f, 13f, 13f, -6f, 22f, c); for (e in floatArrayOf(-1f, 1f)) { rampart(-6.5f, e * 6.3f, 6.5f, e * 6.3f, 22.5f, 1f, c); rampart(e * 6.3f, -6.5f, e * 6.3f, 6.5f, 22.5f, 1f, c); arch(e * 2.6f, 6.5f, 0f, 1f, .8f, 1.8f, 12f, rim = 0) }
            val p = floatArrayOf(-16f, -14f, -18f, 10f, -8f, 19f, 9f, 18f, 17f, 7f, 15f, -13f); for (i in 0 until 6) { val j = (i + 1) % 6; val x0 = p[i * 2]; val y0 = p[i * 2 + 1]; if (i != 5) { base = 0f; rampart(x0, y0, p[j * 2], p[j * 2 + 1], 9f, 2f, c) }; if (i % 2 == 0) { tube(x0, y0, 3.6f, 3.5f, -6f, 12f, 14, c, K.ASHLAR, lid = true); battle(x0, y0, 3.3f, 12f, 8, c) } }; flag(0f, 0f, 22.5f, 8f, 4f) }) }
}
