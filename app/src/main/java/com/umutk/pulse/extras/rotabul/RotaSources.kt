package com.umutk.pulse.extras.rotabul

import com.umutk.pulse.tr
import java.net.URLEncoder

/** parser: 0 = generic DOM price scan, 1 = Google Flights aria-label, -1 = only opens (no scraping) */
class Source(
    val id: String,
    private val nameTr: String,
    val mode: Mode,
    val parser: Int,
    val defOn: Boolean,
    private val noteTr: String = "",
    val url: (Query) -> String
) {
    val name: String get() = NAME_EN[id]?.let { tr(it, nameTr) } ?: nameTr
    val note: String get() = NOTE_EN[id]?.let { tr(it, noteTr) } ?: noteTr
}

private val NAME_EN = mapOf(
    "obiletf" to "Obilet Flights", "enuygunb" to "Enuygun Bus", "turnab" to "Turna Bus", "biletallb" to "Biletall Bus", "ucuzab" to "Ucuzabilet Bus",
    "kayakh" to "Kayak Hotels", "expediah" to "Expedia Hotels", "momondoh" to "Momondo Hotels", "triph" to "Trip.com Hotels", "enuygunh" to "Enuygun Hotels", "skyh" to "Skyscanner Hotels"
)
private val NOTE_EN = mapOf(
    "gf" to "All airlines, no commission", "enuygun" to "May add a service fee", "pgs" to "Student / promo with your account", "kiwi" to "Its own connection guarantee",
    "wizz" to "Wizz routes only", "ryan" to "Ryanair routes only", "thy" to "Student fare with your account", "obilet" to "Lists today's departures", "flix" to "Abroad", "tcdd" to "High-speed and main line trains",
    "hostelworld" to "Hostels, female dorms", "etstur" to "In Turkey", "jolly" to "In Turkey", "otelz" to "In Turkey", "tatilsepeti" to "In Turkey"
)

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
private fun lc(s: String) = s.lowercase()
private fun d(q: Query, p: String) = fmtDate(q.date, p)
private fun r(q: Query, p: String) = if (q.ret.isEmpty()) "" else fmtDate(q.ret, p)
private fun busSlug(q: Query) = "${q.from}-${q.to}"

val COUNTRY_EN = mapOf(
    "TR" to "Turkey", "CY" to "Cyprus", "NL" to "Netherlands", "GB" to "United Kingdom", "FR" to "France", "DE" to "Germany", "AT" to "Austria",
    "CH" to "Switzerland", "BE" to "Belgium", "IT" to "Italy", "ES" to "Spain", "PT" to "Portugal", "GR" to "Greece", "BG" to "Bulgaria",
    "RO" to "Romania", "HU" to "Hungary", "CZ" to "Czechia", "PL" to "Poland", "DK" to "Denmark", "SE" to "Sweden", "NO" to "Norway",
    "FI" to "Finland", "IE" to "Ireland", "RS" to "Serbia", "AL" to "Albania", "BA" to "Bosnia and Herzegovina", "LT" to "Lithuania",
    "LV" to "Latvia", "MT" to "Malta", "GE" to "Georgia", "AZ" to "Azerbaijan", "AM" to "Armenia", "RU" to "Russia", "AE" to "United Arab Emirates",
    "QA" to "Qatar", "BH" to "Bahrain", "KW" to "Kuwait", "SA" to "Saudi Arabia", "OM" to "Oman", "JO" to "Jordan", "EG" to "Egypt",
    "IL" to "Israel", "LB" to "Lebanon", "IR" to "Iran", "UZ" to "Uzbekistan", "KZ" to "Kazakhstan", "IN" to "India", "LK" to "Sri Lanka",
    "NP" to "Nepal", "BD" to "Bangladesh", "TH" to "Thailand", "MY" to "Malaysia", "SG" to "Singapore", "ID" to "Indonesia", "VN" to "Vietnam",
    "PH" to "Philippines", "HK" to "Hong Kong", "CN" to "China", "KR" to "South Korea", "JP" to "Japan", "TW" to "Taiwan", "ET" to "Ethiopia",
    "KE" to "Kenya", "ZA" to "South Africa", "MA" to "Morocco", "TN" to "Tunisia", "DZ" to "Algeria", "NG" to "Nigeria", "US" to "United States",
    "CA" to "Canada", "MX" to "Mexico", "BR" to "Brazil", "AR" to "Argentina", "CO" to "Colombia", "PE" to "Peru", "PA" to "Panama",
    "AU" to "Australia", "NZ" to "New Zealand"
)

/** Ülke kodu: Türkiye illeri, havalimanı şehirleri. */
fun countryOf(name: String): String? {
    val n = Places.norm(name.substringBefore(','))
    if (Places.busData.any { Places.norm(it.city) == n }) return "TR"
    return Places.all.firstOrNull { Places.norm(it.city) == n }?.country
}

/** Siteler yanlış ülke/il seçmesin: "Eskişehir" → "Eskişehir, Turkey". */
fun dest(q: Query): String {
    if (q.toName.contains(',')) return q.toName
    val c = countryOf(q.toName) ?: return q.toName
    return "${q.toName}, ${COUNTRY_EN[c] ?: c}"
}

fun ascii(s: String) = s.replace('ı', 'i').replace('İ', 'I').replace('ş', 's').replace('Ş', 'S').replace('ğ', 'g').replace('Ğ', 'G')
    .replace('ü', 'u').replace('Ü', 'U').replace('ö', 'o').replace('Ö', 'O').replace('ç', 'c').replace('Ç', 'C').replace('â', 'a')

/** Kayak/Momondo yol biçimi: Eskisehir,Turkey */
private fun pathDest(q: Query) = enc(ascii(dest(q)).replace(", ", ",")).replace("+", "%20").replace("%2C", ",")

object Sources {
    val all: List<Source> = listOf(
        // ---------------- FLIGHTS ----------------
        Source("gf", "Google Flights", Mode.FLIGHT, 1, true, "Tüm havayolları, komisyonsuz") { q ->
            val t = if (q.ret.isEmpty()) "one way" else "through ${q.ret}"
            "https://www.google.com/travel/flights?q=" + enc("Flights from ${q.from} to ${q.to} on ${q.date} $t ${q.adults} adults") + "&curr=TRY&hl=en&gl=TR"
        },
        Source("kayak", "Kayak", Mode.FLIGHT, 0, true) { q ->
            "https://www.kayak.com.tr/flights/${q.from}-${q.to}/${q.date}" + (if (q.ret.isNotEmpty()) "/${q.ret}" else "") + "/${q.adults}adults?sort=price_a"
        },
        Source("momondo", "Momondo", Mode.FLIGHT, 0, true) { q ->
            "https://www.momondo.com.tr/flight-search/${q.from}-${q.to}/${q.date}" + (if (q.ret.isNotEmpty()) "/${q.ret}" else "") + "/${q.adults}adults?sort=price_a"
        },
        Source("sky", "Skyscanner", Mode.FLIGHT, 0, true) { q ->
            "https://www.skyscanner.com.tr/transport/flights/${lc(q.from)}/${lc(q.to)}/${d(q, "yyMMdd")}/" +
                (if (q.ret.isNotEmpty()) "${r(q, "yyMMdd")}/" else "") + "?adultsv2=${q.adults}&cabinclass=economy&preferdirects=false"
        },
        Source("enuygun", "Enuygun", Mode.FLIGHT, 0, true, "Hizmet bedeli ekleyebilir") { q ->
            "https://www.enuygun.com/ucak-bileti/arama/${lc(q.from)}-${lc(q.to)}/?gidis=${d(q, "dd.MM.yyyy")}" +
                (if (q.ret.isNotEmpty()) "&donus=${r(q, "dd.MM.yyyy")}" else "") + "&yetiskin=${q.adults}&sinif=ekonomi&kalkis=${q.from}&varis=${q.to}"
        },
        Source("pgs", "Pegasus", Mode.FLIGHT, 0, true, "Hesabınla öğrenci/promo") { q ->
            "https://web.flypgs.com/booking?language=tr&adultCount=${q.adults}&departurePort=${q.from}&arrivalPort=${q.to}&currency=TRY&dateOption=1&departureDate=${q.date}" +
                (if (q.ret.isNotEmpty()) "&returnDate=${q.ret}" else "")
        },
        Source("kiwi", "Kiwi.com", Mode.FLIGHT, 0, false, "Kendi aktarma garantisi") { q ->
            "https://www.kiwi.com/tr/search/results/${lc(q.from)}/${lc(q.to)}/${q.date}/" + (if (q.ret.isEmpty()) "no-return" else q.ret) + "?adults=${q.adults}&sortBy=price"
        },
        Source("trip", "Trip.com", Mode.FLIGHT, 0, false) { q ->
            "https://tr.trip.com/flights/showfarefirst?dcity=${lc(q.from)}&acity=${lc(q.to)}&ddate=${q.date}" +
                (if (q.ret.isNotEmpty()) "&rdate=${q.ret}&triptype=rt" else "&triptype=ow") + "&class=y&quantity=${q.adults}&locale=tr-TR&curr=TRY"
        },
        Source("obiletf", "Obilet Uçak", Mode.FLIGHT, 0, false) { q -> "https://www.obilet.com/ucuslar/${lc(q.from)}-${lc(q.to)}/${q.date}" },
        Source("wizz", "Wizz Air", Mode.FLIGHT, 0, false, "Sadece Wizz rotaları") { q ->
            "https://wizzair.com/tr-tr/booking/select-flight/${q.from}/${q.to}/${q.date}/" + (if (q.ret.isEmpty()) "null" else q.ret) + "/${q.adults}/0/0/null"
        },
        Source("ryan", "Ryanair", Mode.FLIGHT, 0, false, "Sadece Ryanair rotaları") { q ->
            "https://www.ryanair.com/tr/tr/trip/flights/select?adults=${q.adults}&dateOut=${q.date}&originIata=${q.from}&destinationIata=${q.to}&isReturn=${q.ret.isNotEmpty()}" +
                (if (q.ret.isNotEmpty()) "&dateIn=${q.ret}" else "")
        },
        Source("avs", "Aviasales", Mode.FLIGHT, 0, false) { q ->
            "https://www.aviasales.com/search/${q.from}${d(q, "ddMM")}${q.to}" + (if (q.ret.isNotEmpty()) r(q, "ddMM") else "") + "${q.adults}"
        },
        Source("thy", "THY", Mode.FLIGHT, -1, true, "Hesabınla öğrenci fiyatı") { _ -> "https://www.turkishairlines.com/tr-tr/" },
        Source("ajet", "AJet", Mode.FLIGHT, -1, true) { _ -> "https://ajet.com/tr" },
        Source("sxs", "SunExpress", Mode.FLIGHT, -1, true) { _ -> "https://www.sunexpress.com/tr-tr/" },
        Source("ucuza", "Ucuzabilet", Mode.FLIGHT, -1, true) { _ -> "https://www.ucuzabilet.com/" },
        Source("turna", "Turna", Mode.FLIGHT, -1, true) { _ -> "https://www.turna.com/" },
        Source("biletall", "Biletall", Mode.FLIGHT, -1, true) { _ -> "https://www.biletall.com/" },
        Source("edreams", "eDreams", Mode.FLIGHT, -1, true) { q ->
            "https://www.edreams.com/travel/#results/type=" + (if (q.ret.isEmpty()) "O" else "R") + ";from=${q.from};to=${q.to};dep=${q.date}" + (if (q.ret.isNotEmpty()) ";ret=${q.ret}" else "") + ";buyPath=36;adults=${q.adults}"
        },
        Source("expedia", "Expedia", Mode.FLIGHT, -1, true) { q ->
            "https://www.expedia.com/Flights-Search?trip=" + (if (q.ret.isEmpty()) "oneway" else "roundtrip") +
                "&leg1=from:${q.from},to:${q.to},departure:${d(q, "MM/dd/yyyy")}TANYT" + (if (q.ret.isNotEmpty()) "&leg2=from:${q.to},to:${q.from},departure:${r(q, "MM/dd/yyyy")}TANYT" else "") + "&passengers=adults:${q.adults}"
        },

        // ---------------- BUS ----------------
        Source("obilet", "Obilet", Mode.BUS, 0, true, "Bugünün seferleri listelenir") { q -> "https://www.obilet.com/otobus-bileti/${busSlug(q)}" },
        Source("enuygunb", "Enuygun Otobüs", Mode.BUS, 0, true) { q -> "https://www.enuygun.com/otobus-bileti/${busSlug(q)}/" },
        Source("turnab", "Turna Otobüs", Mode.BUS, 0, true) { q -> "https://www.turna.com/otobus-bileti/${busSlug(q)}" },
        Source("biletallb", "Biletall Otobüs", Mode.BUS, 0, false) { q -> "https://www.biletall.com/otobus-bileti/${busSlug(q)}" },
        Source("ucuzab", "Ucuzabilet Otobüs", Mode.BUS, 0, false) { q -> "https://www.ucuzabilet.com/otobus-bileti/${busSlug(q)}" },
        Source("gbus", "Google", Mode.BUS, -1, true) { q -> "https://www.google.com/search?q=" + enc("${q.fromName} ${q.toName} otobüs bileti ${longDateTr(q.date)}") },
        Source("kamilkoc", "Kamil Koç", Mode.BUS, -1, true) { _ -> "https://www.kamilkoc.com.tr/" },
        Source("pamukkale", "Pamukkale", Mode.BUS, -1, true) { _ -> "https://www.pamukkale.com.tr/" },
        Source("metro", "Metro Turizm", Mode.BUS, -1, true) { _ -> "https://www.metroturizm.com.tr/" },
        Source("varan", "Varan", Mode.BUS, -1, true) { _ -> "https://www.varan.com.tr/" },
        Source("flix", "FlixBus", Mode.BUS, -1, true, "Yurt dışı") { _ -> "https://www.flixbus.com.tr/" },
        Source("tcdd", "TCDD", Mode.BUS, -1, true, "YHT ve ana hat trenleri") { q -> Rail.link(q) ?: Rail.HOME },

        // ---------------- HOTEL ----------------
        Source("booking", "Booking.com", Mode.HOTEL, 0, true) { q ->
            "https://www.booking.com/searchresults.tr.html?ss=${enc(dest(q))}&checkin=${q.date}&checkout=${q.ret}&group_adults=${q.adults}&no_rooms=1&group_children=0&order=price&selected_currency=TRY" +
                (if (q.hostel) "&nflt=ht_id%3D203" else "")
        },
        Source("ghotel", "Google Hotels", Mode.HOTEL, 0, true) { q ->
            "https://www.google.com/travel/search?q=" + enc((if (q.hostel) "hostels in " else "hotels in ") + "${dest(q)} ${q.date} to ${q.ret}") + "&hl=en&gl=TR&curr=TRY"
        },
        Source("hotelscom", "Hotels.com", Mode.HOTEL, 0, true) { q ->
            "https://tr.hotels.com/Hotel-Search?destination=${enc(dest(q))}&startDate=${q.date}&endDate=${q.ret}&adults=${q.adults}&rooms=1&sort=PRICE_LOW_TO_HIGH"
        },
        Source("kayakh", "Kayak Otel", Mode.HOTEL, 0, true) { q ->
            "https://www.kayak.com.tr/hotels/${pathDest(q)}/${q.date}/${q.ret}/${q.adults}adults?sort=price_a"
        },
        Source("hostelworld", "Hostelworld", Mode.HOTEL, 0, true, "Hostel, kadın yatakhanesi") { q ->
            "https://www.hostelworld.com/pwa/s?q=${enc(dest(q))}&from=${q.date}&to=${q.ret}&guests=${q.adults}&sort=price"
        },
        Source("agoda", "Agoda", Mode.HOTEL, 0, false) { q ->
            "https://www.agoda.com/tr-tr/search?textToSearch=${enc(dest(q))}&checkIn=${q.date}&checkOut=${q.ret}&adults=${q.adults}&rooms=1&sort=priceLowToHigh&currency=TRY"
        },
        Source("expediah", "Expedia Otel", Mode.HOTEL, 0, false) { q ->
            "https://www.expedia.com/Hotel-Search?destination=${enc(dest(q))}&startDate=${q.date}&endDate=${q.ret}&adults=${q.adults}&sort=PRICE_LOW_TO_HIGH"
        },
        Source("momondoh", "Momondo Otel", Mode.HOTEL, 0, false) { q ->
            "https://www.momondo.com.tr/hotel-search/${pathDest(q)}/${q.date}/${q.ret}/${q.adults}adults?sort=price_a"
        },
        Source("airbnb", "Airbnb", Mode.HOTEL, 0, false) { q ->
            "https://www.airbnb.com.tr/s/${enc(dest(q))}/homes?checkin=${q.date}&checkout=${q.ret}&adults=${q.adults}"
        },
        Source("triph", "Trip.com Otel", Mode.HOTEL, -1, true) { q -> "https://tr.trip.com/hotels/list?keyword=${enc(dest(q))}&checkin=${q.date}&checkout=${q.ret}&adult=${q.adults}" },
        Source("trivago", "Trivago", Mode.HOTEL, -1, true) { q -> "https://www.trivago.com.tr/tr/srl?search=" + enc(dest(q)) },
        Source("etstur", "Etstur", Mode.HOTEL, -1, true, "Yurt içi") { _ -> "https://www.etstur.com/" },
        Source("jolly", "Jolly", Mode.HOTEL, -1, true, "Yurt içi") { _ -> "https://www.jollytur.com/" },
        Source("otelz", "Otelz", Mode.HOTEL, -1, true, "Yurt içi") { _ -> "https://www.otelz.com/" },
        Source("tatilsepeti", "Tatilsepeti", Mode.HOTEL, -1, true, "Yurt içi") { _ -> "https://www.tatilsepeti.com/" },
        Source("enuygunh", "Enuygun Otel", Mode.HOTEL, -1, true) { _ -> "https://www.enuygun.com/otel/" },
        Source("skyh", "Skyscanner Otel", Mode.HOTEL, -1, true) { _ -> "https://www.skyscanner.com.tr/oteller" }
    )

    fun of(mode: Mode) = all.filter { it.mode == mode }

    private val ASIA = setOf("CN", "HK", "JP", "KR", "TH", "VN", "SG", "MY", "ID", "PH", "TW", "IN", "LK", "NP", "BD", "KZ", "UZ")
    private val EU = setOf("NL", "GB", "FR", "DE", "AT", "CH", "BE", "IT", "ES", "PT", "GR", "BG", "RO", "HU", "CZ", "PL", "DK", "SE", "NO", "FI", "IE", "RS", "AL", "BA", "LT", "LV", "MT", "CY", "GE")

    data class Pick(val ids: Set<String>, val notes: List<String>)

    /** Route-aware source choice: which sites are actually cheapest for this kind of trip. */
    fun smart(q: Query): Pick {
        val ids = LinkedHashSet<String>(); val notes = ArrayList<String>()
        when (q.mode) {
            Mode.FLIGHT -> {
                val o = Places.get(q.from); val d = Places.get(q.to)
                val oc = o?.country ?: ""; val dc = d?.country ?: ""
                val tr = setOf("TR", "CY")
                ids += "gf"
                if (oc in tr && dc in tr) {
                    ids += listOf("enuygun", "obiletf", "pgs")
                    notes += tr("Domestic: Enuygun, Obilet and Pegasus searched; AJet and THY are in Google Flights", "Yurt içi: Enuygun, Obilet ve Pegasus tarandı; AJet ve THY Google Flights içinde")
                } else {
                    ids += listOf("sky", "kayak")
                    if (oc in tr || dc in tr) { ids += listOf("pgs", "enuygun"); notes += tr("From / to Turkey: Pegasus and Enuygun added", "Türkiye çıkışlı: Pegasus ve Enuygun eklendi") }
                    if (oc in ASIA || dc in ASIA) { ids += listOf("trip", "kiwi"); notes += tr("Asia route: Trip.com is usually cheapest for Chinese / Asian airlines", "Asya rotası: Trip.com Çin/Asya havayollarında (China Southern, Air China…) genelde en ucuz") }
                    if ((oc in EU || oc in tr) && (dc in EU || dc in tr)) { ids += listOf("wizz", "ryan"); notes += tr("Europe: Wizz Air and Ryanair checked", "Avrupa: Wizz Air ve Ryanair kontrol edildi") }
                    if (o != null && d != null && Places.km(o, d) > 4000) { ids += "kiwi"; notes += tr("Long distance: Kiwi connects different airlines", "Uzun mesafe: Kiwi farklı firmalarla aktarma kurar") }
                }
            }
            Mode.BUS -> { ids += listOf("obilet", "enuygunb", "turnab"); notes += tr("All bus companies through Obilet / Enuygun / Turna", "Tüm otobüs firmaları Obilet/Enuygun/Turna üzerinden") }
            Mode.HOTEL -> {
                if (q.hostel || q.femaleDorm) { ids += listOf("hostelworld", "booking", "ghotel"); notes += tr("Hostel: Hostelworld + Booking's hostel filter", "Hostel: Hostelworld + Booking hostel filtresi") }
                else ids += listOf("booking", "ghotel", "hotelscom", "kayakh")
                val c = Places.all.firstOrNull { Places.norm(it.city) == Places.norm(q.toName) }
                if (c != null && c.country in ASIA) { ids += "agoda"; notes += tr("Asia: Agoda is usually cheapest", "Asya: Agoda genelde en ucuz") }
            }
        }
        return Pick(ids, notes)
    }

    fun active(q: Query): List<Source> {
        val pick = if (Store.settings.smartSrc) smart(q).ids else emptySet()
        return of(q.mode).filter { s -> s.parser >= 0 && (if (Store.settings.smartSrc) s.id in pick || Store.sourceOn[s.id] == true else Store.isOn(s)) }
    }
    fun byId(id: String) = all.firstOrNull { it.id == id }
}

val AIRLINES = listOf(
    "Pegasus", "Turkish Airlines", "Türk Hava Yolları", "THY", "AJet", "AnadoluJet", "SunExpress", "Corendon", "Freebird",
    "Wizz Air", "Ryanair", "easyJet", "Lufthansa", "KLM", "Air France", "British Airways", "Emirates", "Qatar Airways",
    "Etihad", "flydubai", "Air Arabia", "Saudia", "Air India", "IndiGo", "Aegean", "LOT", "Swiss", "Austrian",
    "Transavia", "Vueling", "Iberia", "ITA", "Eurowings", "SAS", "Finnair", "Norwegian", "Azerbaijan Airlines",
    "Georgian Airways", "Royal Jordanian", "EgyptAir", "Ethiopian", "Kenya Airways", "Royal Air Maroc", "Gulf Air",
    "Oman Air", "Kuwait Airways", "Uzbekistan", "Air Astana", "Singapore Airlines", "Thai", "Malaysia", "Cathay",
    "Korean Air", "Delta", "United", "American", "Air Canada", "Pobeda", "Aeroflot", "SkyUp", "Air Serbia", "Croatia",
    "Kamil Koç", "Pamukkale", "Metro Turizm", "Ali Osman Ulusoy", "Nilüfer", "Varan", "Süha", "Efe Tur", "Lüks Karadeniz",
    "Kontur", "Has Turizm", "Anadolu Ulaşım", "Öz Sivas", "Truva", "Uludağ", "Ankara Turizm", "Isparta Petrol", "FlixBus", "Best Van",
    "Lider Diyarbakır", "Star Ağrı", "Mersin Seyahat", "Özkaymak", "Kâmil Koç", "Aydın Turizm", "Hatay Can", "Astor", "Benli"
)
