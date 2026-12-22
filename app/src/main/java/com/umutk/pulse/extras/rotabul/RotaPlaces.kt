package com.umutk.pulse.extras.rotabul

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** An airport or a bus city. */
data class Place(val code: String, val city: String, val name: String, val country: String, val lat: Double, val lon: Double, val metro: String = code)

object Places {
    private const val RAW = """
IST|İstanbul|İstanbul Havalimanı|TR|41.275|28.752|IST
SAW|İstanbul|Sabiha Gökçen|TR|40.898|29.309|IST
ESB|Ankara|Esenboğa|TR|40.128|32.995
ADB|İzmir|Adnan Menderes|TR|38.292|27.157
AYT|Antalya|Antalya|TR|36.898|30.800
DLM|Dalaman|Dalaman|TR|36.713|28.793
BJV|Bodrum|Milas-Bodrum|TR|37.250|27.664
COV|Adana|Çukurova|TR|36.980|35.070
TZX|Trabzon|Trabzon|TR|40.995|39.790
GZT|Gaziantep|Gaziantep|TR|36.947|37.479
ASR|Kayseri|Erkilet|TR|38.770|35.495
DIY|Diyarbakır|Diyarbakır|TR|37.894|40.201
ERZ|Erzurum|Erzurum|TR|39.957|41.170
VAN|Van|Ferit Melen|TR|38.468|43.332
SZF|Samsun|Çarşamba|TR|41.254|36.567
KYA|Konya|Konya|TR|37.979|32.562
HTY|Hatay|Hatay|TR|36.362|36.282
MLX|Malatya|Malatya|TR|38.435|38.091
GZP|Alanya|Gazipaşa|TR|36.299|32.300
NAV|Kapadokya|Nevşehir|TR|38.772|34.534
DNZ|Denizli|Çardak|TR|37.785|29.701
EDO|Balıkesir|Koca Seyit|TR|39.550|27.010
ECN|Lefkoşa|Ercan|CY|35.155|33.496
AMS|Amsterdam|Schiphol|NL|52.310|4.768
EIN|Eindhoven|Eindhoven|NL|51.450|5.375|AMS
LHR|Londra|Heathrow|GB|51.470|-0.454|LON
LGW|Londra|Gatwick|GB|51.148|-0.190|LON
STN|Londra|Stansted|GB|51.885|0.235|LON
CDG|Paris|Charles de Gaulle|FR|49.010|2.548|PAR
ORY|Paris|Orly|FR|48.723|2.379|PAR
FRA|Frankfurt|Frankfurt|DE|50.037|8.562
MUC|Münih|Münih|DE|48.354|11.786
BER|Berlin|Brandenburg|DE|52.366|13.503
DUS|Düsseldorf|Düsseldorf|DE|51.289|6.767
CGN|Köln|Köln/Bonn|DE|50.866|7.143
HAM|Hamburg|Hamburg|DE|53.630|9.988
STR|Stuttgart|Stuttgart|DE|48.690|9.222
VIE|Viyana|Viyana|AT|48.110|16.570
ZRH|Zürih|Zürih|CH|47.458|8.548
GVA|Cenevre|Cenevre|CH|46.238|6.109
BRU|Brüksel|Zaventem|BE|50.901|4.484|BRU
CRL|Brüksel|Charleroi|BE|50.459|4.453|BRU
FCO|Roma|Fiumicino|IT|41.800|12.239|ROM
CIA|Roma|Ciampino|IT|41.799|12.594|ROM
MXP|Milano|Malpensa|IT|45.630|8.723|MIL
BGY|Milano|Bergamo|IT|45.674|9.704|MIL
VCE|Venedik|Marco Polo|IT|45.505|12.352
NAP|Napoli|Napoli|IT|40.886|14.291
BCN|Barselona|El Prat|ES|41.297|2.078
MAD|Madrid|Barajas|ES|40.472|-3.561
LIS|Lizbon|Lizbon|PT|38.774|-9.134
OPO|Porto|Porto|PT|41.248|-8.681
ATH|Atina|Atina|GR|37.936|23.947
SKG|Selanik|Makedonia|GR|40.520|22.971
SOF|Sofya|Sofya|BG|42.695|23.406
OTP|Bükreş|Otopeni|RO|44.571|26.085
BUD|Budapeşte|Liszt Ferenc|HU|47.437|19.256
PRG|Prag|Václav Havel|CZ|50.101|14.260
WAW|Varşova|Chopin|PL|52.166|20.967|WAW
WMI|Varşova|Modlin|PL|52.451|20.652|WAW
KRK|Krakov|Krakov|PL|50.078|19.785
KTW|Katowice|Katowice|PL|50.474|19.080
CPH|Kopenhag|Kastrup|DK|55.618|12.656
ARN|Stockholm|Arlanda|SE|59.652|17.919
OSL|Oslo|Gardermoen|NO|60.194|11.100
HEL|Helsinki|Vantaa|FI|60.317|24.963
DUB|Dublin|Dublin|IE|53.421|-6.270
BEG|Belgrad|Nikola Tesla|RS|44.818|20.309
TIA|Tiran|Tiran|AL|41.415|19.721
SJJ|Saraybosna|Saraybosna|BA|43.825|18.331
VNO|Vilnius|Vilnius|LT|54.634|25.286
RIX|Riga|Riga|LV|56.924|23.971
MLA|Malta|Malta|MT|35.857|14.477
LCA|Larnaka|Larnaka|CY|34.875|33.625
TBS|Tiflis|Tiflis|GE|41.669|44.954
GYD|Bakü|Haydar Aliyev|AZ|40.467|50.047
EVN|Erivan|Zvartnots|AM|40.147|44.396
SVO|Moskova|Şeremetyevo|RU|55.973|37.415|MOW
VKO|Moskova|Vnukovo|RU|55.597|37.270|MOW
LED|St. Petersburg|Pulkovo|RU|59.800|30.262
DXB|Dubai|Dubai|AE|25.253|55.366|DXB
SHJ|Şarja|Şarja|AE|25.329|55.517|DXB
AUH|Abu Dabi|Zayed|AE|24.433|54.651
DOH|Doha|Hamad|QA|25.273|51.608
BAH|Bahreyn|Bahreyn|BH|26.271|50.634
KWI|Kuveyt|Kuveyt|KW|29.227|47.969
RUH|Riyad|Kral Halid|SA|24.958|46.699
JED|Cidde|Kral Abdulaziz|SA|21.680|39.157
MCT|Maskat|Maskat|OM|23.593|58.284
AMM|Amman|Kraliçe Alia|JO|31.723|35.993
CAI|Kahire|Kahire|EG|30.122|31.406
TLV|Tel Aviv|Ben Gurion|IL|32.011|34.887
BEY|Beyrut|Refik Hariri|LB|33.821|35.488
IKA|Tahran|İmam Humeyni|IR|35.416|51.152
TAS|Taşkent|Taşkent|UZ|41.258|69.281
ALA|Almatı|Almatı|KZ|43.352|77.040
DEL|Delhi|Indira Gandhi|IN|28.556|77.100
BOM|Mumbai|Chhatrapati Shivaji|IN|19.089|72.868
BLR|Bengaluru|Kempegowda|IN|13.198|77.706
MAA|Chennai|Chennai|IN|12.990|80.169
HYD|Haydarabad|Rajiv Gandhi|IN|17.240|78.429
CMB|Kolombo|Bandaranaike|LK|7.180|79.884
KTM|Katmandu|Tribhuvan|NP|27.696|85.359
DAC|Dakka|Dakka|BD|23.843|90.398
BKK|Bangkok|Suvarnabhumi|TH|13.690|100.750|BKK
DMK|Bangkok|Don Mueang|TH|13.913|100.607|BKK
KUL|Kuala Lumpur|KLIA|MY|2.745|101.710
SIN|Singapur|Changi|SG|1.364|103.991
CGK|Cakarta|Soekarno-Hatta|ID|-6.126|106.656
DPS|Bali|Ngurah Rai|ID|-8.748|115.167
HAN|Hanoi|Noi Bai|VN|21.221|105.807
SGN|Ho Chi Minh|Tan Son Nhat|VN|10.819|106.652
MNL|Manila|Ninoy Aquino|PH|14.509|121.020
HKG|Hong Kong|Hong Kong|HK|22.308|113.918
PVG|Şanghay|Pudong|CN|31.144|121.808
PEK|Pekin|Capital|CN|40.080|116.585|BJS
PKX|Pekin|Daxing|CN|39.509|116.410|BJS
CAN|Guangzhou|Baiyun|CN|23.392|113.299
ICN|Seul|Incheon|KR|37.460|126.441
NRT|Tokyo|Narita|JP|35.765|140.386|TYO
HND|Tokyo|Haneda|JP|35.549|139.780|TYO
KIX|Osaka|Kansai|JP|34.427|135.244
TPE|Taipei|Taoyuan|TW|25.077|121.233
ADD|Addis Ababa|Bole|ET|8.978|38.799
NBO|Nairobi|Jomo Kenyatta|KE|-1.319|36.927
JNB|Johannesburg|O.R. Tambo|ZA|-26.134|28.242
CPT|Cape Town|Cape Town|ZA|-33.965|18.602
CMN|Kazablanka|Muhammed V|MA|33.367|-7.590
RAK|Marakeş|Menara|MA|31.607|-8.036
TUN|Tunus|Kartaca|TN|36.851|10.227
ALG|Cezayir|Houari Boumediene|DZ|36.691|3.215
LOS|Lagos|Murtala Muhammed|NG|6.577|3.321
JFK|New York|JFK|US|40.641|-73.778|NYC
EWR|New York|Newark|US|40.690|-74.174|NYC
BOS|Boston|Logan|US|42.365|-71.010
ORD|Chicago|O'Hare|US|41.974|-87.907
IAD|Washington|Dulles|US|38.953|-77.456
ATL|Atlanta|Hartsfield|US|33.640|-84.428
MIA|Miami|Miami|US|25.796|-80.287
LAX|Los Angeles|LAX|US|33.942|-118.408
SFO|San Francisco|SFO|US|37.621|-122.379
SEA|Seattle|Tacoma|US|47.450|-122.309
YYZ|Toronto|Pearson|CA|43.678|-79.625
YUL|Montreal|Trudeau|CA|45.470|-73.741
MEX|Meksiko|Benito Juárez|MX|19.436|-99.072
CUN|Cancún|Cancún|MX|21.036|-86.877
GRU|São Paulo|Guarulhos|BR|-23.435|-46.473
EZE|Buenos Aires|Ezeiza|AR|-34.822|-58.536
BOG|Bogota|El Dorado|CO|4.701|-74.146
LIM|Lima|Jorge Chávez|PE|-12.022|-77.114
PTY|Panama|Tocumen|PA|9.071|-79.383
SYD|Sidney|Kingsford Smith|AU|-33.940|151.175
MEL|Melbourne|Tullamarine|AU|-37.669|144.841
AKL|Auckland|Auckland|NZ|-37.008|174.792
"""
    val all: List<Place> by lazy {
        RAW.trim().lines().mapNotNull { l ->
            val p = l.trim().split('|')
            if (p.size < 6) null else Place(p[0], p[1], p[2], p[3], p[4].toDouble(), p[5].toDouble(), p.getOrNull(6) ?: p[0])
        }
    }
    private val byCode by lazy { all.associateBy { it.code } }
    fun get(code: String): Place? = byCode[code.uppercase()]

    fun search(q: String): List<Place> {
        val s = norm(q)
        if (s.isEmpty()) return all.take(40)
        return all.filter { norm(it.code).startsWith(s) || norm(it.city).contains(s) || norm(it.name).contains(s) }
            .sortedBy { if (norm(it.code) == s) 0 else if (norm(it.city).startsWith(s)) 1 else 2 }
    }

    fun km(a: Place, b: Place): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.lat - a.lat); val dLon = Math.toRadians(b.lon - a.lon)
        val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(h))
    }

    private const val BUS = "İstanbul|41.01|28.98,Ankara|39.93|32.86,İzmir|38.42|27.14,Bursa|40.19|29.06,Antalya|36.90|30.70,Adana|37.00|35.32,Konya|37.87|32.48,Gaziantep|37.07|37.38,Kayseri|38.73|35.49,Eskişehir|39.78|30.52,Samsun|41.29|36.33,Trabzon|41.00|39.72,Mersin|36.80|34.63,Diyarbakır|37.91|40.24,Erzurum|39.90|41.27,Denizli|37.78|29.09,Muğla|37.22|28.36,Bodrum|37.03|27.43,Fethiye|36.62|29.12,Marmaris|36.85|28.27,Alanya|36.54|32.00,Kuşadası|37.86|27.26,Çanakkale|40.15|26.41,Edirne|41.68|26.56,Tekirdağ|40.98|27.51,Balıkesir|39.65|27.88,Sakarya|40.78|30.40,Kocaeli|40.77|29.92,Bolu|40.74|31.61,Düzce|40.84|31.16,Zonguldak|41.45|31.79,Bartın|41.64|32.34,Karabük|41.20|32.62,Kastamonu|41.38|33.78,Sinop|42.03|35.15,Ordu|40.98|37.88,Giresun|40.91|38.39,Rize|41.02|40.52,Artvin|41.18|41.82,Sivas|39.75|37.02,Tokat|40.31|36.55,Amasya|40.65|35.83,Çorum|40.55|34.95,Yozgat|39.82|34.81,Kırıkkale|39.85|33.51,Aksaray|38.37|34.03,Nevşehir|38.62|34.71,Niğde|37.97|34.68,Karaman|37.18|33.22,Malatya|38.35|38.31,Elazığ|38.67|39.22,Van|38.50|43.38,Ağrı|39.72|43.05,Kars|40.60|43.10,Batman|37.88|41.13,Mardin|37.31|40.74,Şanlıurfa|37.16|38.79,Hatay|36.20|36.16,Kahramanmaraş|37.58|36.94,Osmaniye|37.07|36.25,Aydın|37.85|27.84,Manisa|38.61|27.43,Uşak|38.68|29.41,Kütahya|39.42|29.98,Afyonkarahisar|38.76|30.54,Isparta|37.76|30.55,Burdur|37.72|30.29,Bilecik|40.14|29.98,Yalova|40.65|29.27,Erzincan|39.75|39.49,Muş|38.75|41.49,Bitlis|38.40|42.11,Siirt|37.93|41.94,Adıyaman|37.76|38.28"
    val busData: List<Place> by lazy {
        BUS.split(',').map { e -> val p = e.split('|'); Place(slug(p[0]), p[0], p[0], "TR", p[1].toDouble(), p[2].toDouble()) }
    }
    val busCities: List<Pair<String, String>> by lazy { busData.map { it.city to it.code } }
    fun busPlace(slug: String) = busData.firstOrNull { it.code == slug }

    /** nearby alternatives (yan şehirler / yakın havalimanları) */
    fun nearby(code: String, mode: Mode, maxKm: Double): List<Pair<Place, Int>> {
        val pool = if (mode == Mode.FLIGHT) all else busData
        val c = (if (mode == Mode.FLIGHT) get(code) else busPlace(code)) ?: return emptyList()
        return pool.filter { it.code != c.code && (mode != Mode.FLIGHT || it.metro != c.metro || true) }
            .map { it to km(c, it).toInt() }.filter { it.second in 1..maxKm.toInt() }.sortedBy { it.second }.take(6)
    }

    fun norm(s: String): String = s.lowercase()
        .replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u').replace('ö', 'o').replace('ç', 'c')
        .replace('İ', 'i').replace("i̇", "i").trim()

    fun slug(s: String): String = norm(s).replace(Regex("[^a-z0-9]+"), "-").trim('-')
}
