"""Tekirdağ Namık Kemal University: the hospital, the faculty of medicine, the social centre, the library, the campus and the way down to Değirmenaltı.

What is real: where the houses stand and their outlines (© OpenStreetMap contributors), how many storeys they have and what they look like from the street, the hospital's departments floor by floor as
its own visitor plans and pages show them (hastane.nku.edu.tr), the faculty's three blocks as its architects describe them (pab.com.tr), what the social centre houses (sks.nku.edu.tr).
What is made up: the size of single rooms, everything that stands in them, the hospital's canteen, the storeys of the faculty beyond that description, and everybody one meets. Rooms that are not
for visitors are left out.
"""
from streetplaces import Floor, talk

# ------------------------------------------------------------------ the hospital: metres from the middle of its hall, u to the east-north-east, v to the north-north-west

OFF = (-82, -61)
A, H, B, C, D = [45, 78, 90, 140], [46, 34, 90, 78], [90, 34, 152, 78], [48, 1, 80, 34], [1, 40.5, 46, 72.5]


def wing_a(f, west, core, east, lobby):
    """The north wing: rooms on both long sides, a core between two corridors, a lobby behind the glass in the north."""
    f.row(45, 80, 52, lobby, "e", west)
    f.row(83, 80, 90, lobby, "w", east)
    f.room("", 60.5, 88, 74.5, 95, "s")  # lifts and stairs
    n = (lobby - 100) / 2 if lobby > 112 else lobby - 100
    f.row(56.5, 100, 67.5, lobby - 5, "w", core[: (len(core) + 1) // 2])
    f.row(67.5, 100, 78.5, lobby - 5, "e", core[(len(core) + 1) // 2:])
    f.way(54.2, 80, 54.2, 98, 54.2, lobby - 2)
    f.way(80.8, 80, 80.8, 98, 80.8, lobby - 2)
    f.way(56, 97.5, 79, 97.5)
    f.way(56, 82, 79, 82)
    f.prop("mural", 67.5, 99.92, 0, "", 5)
    f.prop("wall", 67.5, 87.9, 0, "Asansörler~Lifts", 1.1)
    f.prop("wall", 67.5, 95.1, 2, "Asansörler~Lifts", 1.1)


def lifts_all():
    return [[62.5, 87.95, 0, -1], [65, 87.95, 0, -1], [70, 87.95, 0, -1], [72.5, 87.95, 0, -1], [62.5, 95.05, 0, 1], [72.5, 95.05, 0, 1], [54.05, 36.2, 1, 0], [54.05, 38.8, 1, 0], [54.05, 41.4, 1, 0]]


def hall(f, ground=False):
    """Where the four wings meet: the winding stairs under the round roof, the lifts to the wards in the corner between C and D."""
    f.room("", 46, 34, 54, 43, "e")
    f.prop("spiral", 68, 57, 0, "", 2.8)
    f.prop("wall", 54.1, 42.4, 3, "Asansörler~Lifts", .8)
    f.way(50, 46, 86, 46)
    f.way(50, 68, 86, 68)
    f.way(52, 46, 52, 76)
    f.way(84, 46, 84, 76)
    for x, y in ((49, 46), (49, 66), (87.4, 62)):
        f.prop("plant", x, y)
    for x in (56.5, 79.5):
        for y in (45.5, 68.5):
            f.prop("column", x, y, 0, "", .4)


def wing_c(f, west, core, east):
    f.row(48, 2, 55, 32, "e", west)
    f.row(73, 2, 80, 32, "w", east)
    f.row(59.5, 5, 68.5, 28, "w", core)
    f.way(57.2, 2, 57.2, 34)
    f.way(70.8, 2, 70.8, 34)
    f.way(57, 3, 71, 3)
    f.prop("stretcher", 58.9, 30.5, 0)


def wing_d(f, north, core, south):
    f.row(3, 65.5, 45, 72.5, "s", north)
    f.row(3, 40.5, 45, 47.5, "n", south)
    f.row(6, 52, 41, 61, "n", core)
    f.way(2, 63.4, 46, 63.4)
    f.way(2, 49.7, 46, 49.7)
    f.way(3, 50, 3, 63)


def wing_b(f, north, core, south, end=150):
    f.row(92, 71, end, 78, "s", north)
    f.row(92, 34, end, 41, "n", south)
    k = (len(core) + 1) // 2
    f.row(94, 56, end - 4, 66, "n", core[:k])
    f.row(94, 46, end - 4, 56, "s", core[k:])
    f.way(90, 68.6, 150, 68.6)
    f.way(90, 43.4, 150, 43.4)
    f.way(92, 44, 92, 68)


CLINIC = "pol.:"


def clinics(*names):
    """Consulting rooms: each department has its waiting corner in the corridor and two or three rooms."""
    out = []
    kinds = ["exam", "bandage", "exam"]
    for i, n in enumerate(names):
        out.append((n[1] if isinstance(n, tuple) else kinds[i % 3], 1, n[0] if isinstance(n, tuple) else n))
    return out


def wards(*names):
    kinds = ["ward", "ward", "single", "ward", "nurse", "ward", "single"]
    return [(kinds[i % 7], 1.15 if kinds[i % 7] == "ward" else .85, n) for i, n in enumerate(names)]


def seats_a(f, lobby):
    for y in (102, 110, 118):
        if y < lobby - 6:
            f.prop("seats", 55.4, y, 3, "", 6)
            f.prop("seats", 79.6, y, 1, "", 6)


def hospital():
    floors = []
    base = [A, H, B, C, D]
    # ---- the basement
    f = Floor("-1", "Bodrum kat", "Basement", "7A6AB8", base, wall="ECEFF4", tile="C9D2D6")
    wing_a(f, [("tube", 1.2, "Manyetik Rezonans~MRI"), ("tube", 1.2, "Bilgisayarlı Tomografi~CT"), ("xray", 1, "Röntgen~X-ray"), ("scan", 1, "Ultrason~Ultrasound"), ("scan", 1, "Ultrason~Ultrasound"), ("xray", 1, "Mamografi~Mammography"), ("office", .8, "Radyoloji~Radiology")],
           [("lab", 1.2, "Biyokimya Laboratuvarı~Biochemistry"), ("lab", 1.2, "Mikrobiyoloji~Microbiology"), ("lab", 1, "Hormon Laboratuvarı~Hormones"), ("slides", 1.2, "Patoloji~Pathology"), ("lab", 1, "Genetik~Genetics"), ("desk", 1, "Sonuç Verme~Results")],
           [("lab", 1, "Hematoloji~Haematology"), ("blood", 1, "Kan Bankası~Blood bank"), ("lab", 1), ("store", .8), ("lab", 1), ("office", .8), ("lab", 1)], 128)
    seats_a(f, 128)
    f.row(47, 130, 88, 138, "s", [("waiting", 2, "Radyoloji Bekleme~Radiology waiting"), ("change", 1), ("waiting", 2, "Laboratuvar Bekleme~Laboratory waiting")])
    hall(f)
    wing_b(f, [("pharm", 2, "Hastane Eczanesi~Hospital pharmacy"), ("store", 1), ("store", 1), ("wc", 1, "WC"), ("change", 1.4, "Personel Soyunma~Staff changing"), ("change", 1.4), ("store", 1)],
           [("store", 1), ("store", 1), ("meeting", 1.4, "Eğitim Salonu~Training room"), ("store", 1), ("store", 1), ("office", 1)],
           [("prayer", 1.4, "Mescit~Prayer room"), ("wc", 1, "WC"), ("store", 1), ("office", 1), ("store", 1), ("office", 1), ("store", 1)])
    wing_c(f, [("dialysis", 2, "Diyaliz~Dialysis"), ("dialysis", 2, "Diyaliz~Dialysis"), ("nurse", 1)], [("office", 1, "Nefroloji~Nephrology"), ("exam", 1, "Nefroloji~Nephrology"), ("store", 1)], [("dialysis", 2, "Diyaliz~Dialysis"), ("exam", 1), ("office", 1), ("wc", 1, "WC")])
    wing_d(f, [("exam", 1, "Psikiyatri~Psychiatry"), ("office", 1, "Psikiyatri~Psychiatry"), ("office", 1), ("meeting", 1.6, "Grup Odası~Group room"), ("office", 1), ("wc", 1, "WC")], [("gym", 1.4, "Uğraş Atölyesi~Workshop"), ("meeting", 1.4), ("office", 1), ("store", 1)], [("exam", 1), ("office", 1), ("exam", 1), ("office", 1), ("store", 1), ("office", 1)])
    f.zone(45, 78, 90, 140, "Radyoloji ve Laboratuvar~Radiology and laboratories"); f.zone(48, 1, 80, 34, "Diyaliz~Dialysis"); f.zone(1, 40.5, 46, 72.5, "Psikiyatri~Psychiatry"); f.zone(90, 34, 152, 78, "Eczane ve Depolar~Pharmacy and stores")
    f.folk("labor", 2, 0, 80.8, 101, 270)
    floors.append(f)

    # ---- the ground floor
    f = Floor("Z", "Zemin kat", "Ground floor", "2F7FB8", base, wall="F2F5F5", tile="DDE2E2", high=3.6, open_=[58, 47, 78, 67])
    wing_a(f, [("exam", 1, "Çocuk ve Ergen Ruh Sağlığı~Child psychiatry"), ("office", 1, "Çocuk ve Ergen Ruh Sağlığı~Child psychiatry"), ("exam", 1, "Meme - Endokrin Cerrahisi~Breast and endocrine surgery"), ("scan", 1, "Meme - Endokrin Cerrahisi~Breast and endocrine surgery"), ("office", 1, "Hasta Hakları~Patient rights"), ("wc", 1, "WC")],
           [("office", 1, "Sekreterlik~Secretaries"), ("office", 1, "Sekreterlik~Secretaries"), ("desk", 1.2, "Randevu~Appointments"), ("office", 1, "Sosyal Hizmet~Social services")],
           [("xray", 1.2, "Röntgen~X-ray"), ("xray", 1.2, "Röntgen~X-ray"), ("office", .8), ("exam", 1, "Aşı ve Pansuman~Vaccines and dressings"), ("wc", 1, "WC"), ("exam", 1)], 122)
    f.room("desk", 45, 127, 54, 139, "e", "Hasta Kayıt - Vezne~Registration and cash desk")
    f.room("blood", 81, 126, 90, 139, "w", "Kan Alma~Blood tests")
    f.glass(54, 140, 81, 140)
    f.prop("info", 67.5, 131, 0, "Danışma~Information")
    f.prop("guide", 60.5, 126.5, 2, "Bu kat~This floor", 0)
    for x in (58.6, 76.4):
        f.prop("pair", x, 126.2, 0, "", 5)
        f.prop("ticket", x - 3.4 if x > 70 else x + 3.6, 122.6, 2)
    f.prop("hang", 54.2, 124, 0, "Poliklinikler~Clinics", 1.2)
    f.prop("hang", 80.8, 124, 0, "Röntgen~X-ray", 1.2)
    f.prop("atm", 56, 139.3, 0); f.prop("vending", 58, 139.3, 0); f.prop("plant", 60.6, 139); f.prop("plant", 74.4, 139)
    f.prop("wheels", 76.6, 138.6, 0); f.prop("wheels", 77.6, 138.6, 0); f.prop("wheels", 78.6, 138.6, 0)
    seats_a(f, 118)
    hall(f, True)
    f.prop("hang", 67.5, 77.4, 0, "Poliklinikler~Clinics", 1.4)
    f.prop("hang", 89.4, 56, 1, "Acil Servis~Emergency", 1.4)
    f.prop("hang", 64, 34.7, 0, "Fizik Tedavi~Physiotherapy", 1.4)
    f.prop("hang", 46.6, 57, 1, "Enfeksiyon Hastalıkları~Infectious diseases", 1.4)
    f.prop("info", 56, 72.5, 1, "Danışma~Information", 1.7)
    f.prop("guide", 60.5, 72, 0, "Servisler~Wards|A  Poliklinikler~A  Clinics", 0)
    f.prop("tree", 61, 63.5); f.prop("tree", 75, 63.5); f.prop("bust", 68, 73.5)
    for x, t in ((58, 1), (78, 3)):
        f.prop("sofa", x, 57, t)
    # the canteen looks into the hall (its place is ours: no plan shows one)
    f.room("canteen", 77, 35, 89.5, 44.2, "n", "Kantin~Canteen")
    for i, (x, y) in enumerate(((81, 48.6), (84.2, 48.8), (81, 51.8), (84.4, 52))):
        f.prop("cafe", x, y)
    f.room("", 82, 70.5, 89.5, 78, "w")
    f.prop("wall", 81.95, 74, 1, "Eczane  -1. kat~Pharmacy  floor -1", 1.4)
    wing_b(f, [("bays", 2, "Kırmızı Alan~Red area"), ("theatre", 1.2, "Resüsitasyon~Resuscitation"), ("bandage", 1, "Pansuman - Alçı~Dressings and plaster"), ("xray", 1, "Acil Röntgen~Emergency X-ray"), ("exam", 1, "Yeşil Alan~Green area"), ("exam", 1, "Yeşil Alan~Green area")],
           [("bays", 2.4, "Sarı Alan~Yellow area"), ("nurse", 1), ("bays", 2.4, "Müşahede~Observation"), ("nurse", 1)],
           [("bays", 1.6, "Çocuk Müşahede~Children's observation"), ("exam", 1, "Çocuk Acil~Children's emergency"), ("exam", 1, "Çocuk Acil~Children's emergency"), ("nurse", 1), ("scan", 1, "Ultrason~Ultrasound"), ("wc", .9, "WC")], 134)
    f.room("desk", 137, 60.5, 145, 66, "n", "Acil Hasta Kayıt~Emergency registration")
    f.room("exam", 137, 46, 142, 51.5, "s", "Triyaj~Triage")
    f.glass(152, 38, 152, 74)
    f.prop("pair", 144.5, 74, 0, "", 8); f.prop("pair", 144.5, 37.6, 0, "", 8); f.prop("stretcher", 148.6, 53, 0); f.prop("stretcher", 148.6, 60, 0); f.prop("wheels", 150.6, 74.6, 1); f.prop("wheels", 150.6, 75.8, 1)
    f.prop("vending", 137.5, 77.5, 0); f.prop("guide", 146.6, 48, 1, "Çocuk Acil~Children's emergency", 0); f.prop("plant", 151, 77); f.prop("plant", 151, 35)
    f.way(138, 56, 151, 56); f.way(149, 44, 149, 69)
    f.line("C4161C", 151, 56, 136, 56); f.line("C4161C", 136, 56, 136, 68.6, 92, 68.6, 92, 57, 78, 57); f.line("E8B23A", 151, 69, 136, 69); f.line("3FA05A", 67.5, 139, 67.5, 135); f.line("2F7FB8", 54.4, 124, 54.4, 80)
    wing_c(f, [("gym", 1.6, "Fizik Tedavi Salonu~Exercise hall"), ("exam", 1, "Fizik Tedavi~Physiotherapy"), ("exam", 1, "Elektroterapi~Electrotherapy"), ("office", .8)], [("gym", 1.6, "Robotik Yürüme~Walking training"), ("change", 1), ("nurse", 1)], [("scan", 1, "Kemik Ölçüm~Bone density"), ("exam", 1, "Fizik Tedavi~Physiotherapy"), ("gym", 1.4, "El Rehabilitasyonu~Hand therapy"), ("wc", .9, "WC")])
    wing_d(f, wards("Enfeksiyon Servisi~Infectious diseases ward", "", "", "", "Hemşire Bankosu~Nurses", "", ""), [("nurse", 1), ("store", 1), ("office", 1), ("meeting", 1.4)], [("exam", 1, "Enfeksiyon Polikliniği~Infectious diseases clinic"), ("exam", 1), ("office", 1), ("single", 1), ("single", 1), ("single", 1)])
    f.prop("mural", 67.5, 117.08, 2, "", 5); f.prop("mural", 141, 45.9, 0, "", 2.6); f.prop("mural", 145.07, 63, 3, "", 2.4); f.prop("wall", 145.07, 63, 3, "Acil Servis~Emergency", 1.6); f.prop("mural", 82, 70.42, 0, "", 2)
    f.zone(45, 98, 90, 140, "Poliklinik Girişi~Clinics entrance"); f.zone(46, 34, 90, 78, "Zemin Kat Holü~Ground floor hall"); f.zone(90, 34, 152, 78, "Acil Servis~Emergency department"); f.zone(48, 1, 80, 34, "Fizik Tedavi ve Rehabilitasyon~Physiotherapy"); f.zone(1, 40.5, 46, 72.5, "Enfeksiyon Hastalıkları~Infectious diseases"); f.zone(46, 68, 62, 78, "Servis Girişi~Wards entrance"); f.zone(77, 44.2, 89, 54, "Kantin~Canteen")
    f.folk("danisma", 2, 0, 65.4, 128.4, 180); f.folk("yakin", 9, 0, 71, 126.6, 200); f.folk("intern", 0, 0, 62, 70.4, 90); f.folk("hemsire", 2, 0, 135.4, 58, 90); f.folk("guvenlik", 9, 0, 49.4, 73.4, 250); f.folk("dede", 9, 0, 79.8, 55, 200); f.folk("stajyer", 0, 0, 82.8, 45.6, 0)
    floors.append(f)

    # ---- first
    f = Floor("1", "1. kat", "1st floor", "3E8C7E", base, wall="E8F2EE")
    wing_a(f, clinics("Göz Hastalıkları~Eye clinic", ("Göz Hastalıkları~Eye clinic", "eye"), ("Göz Hastalıkları~Eye clinic", "eye"), "Dermatoloji~Dermatology", "Dermatoloji~Dermatology", "Kardiyoloji~Cardiology", ("EKG - Eko~ECG and echo", "scan"), "Aile Hekimliği~Family medicine"),
           [("office", 1, "Sekreterlik~Secretaries"), ("desk", 1, "Poliklinik Kayıt~Clinic registration"), ("waiting", 1.6), ("office", 1, "Sekreterlik~Secretaries"), ("eye", 1, "Görme Alanı~Visual field"), ("waiting", 1.6)],
           clinics("Nöroloji~Neurology", ("EEG", "scan"), "Göğüs Hastalıkları~Chest diseases", ("Solunum Testi~Breathing test", "scan"), "İç Hastalıkları~Internal medicine", "İç Hastalıkları~Internal medicine", "Endokrinoloji~Endocrinology", "Gastroenteroloji~Gastroenterology"), 126)
    seats_a(f, 126); f.glass(47, 140, 88, 140)
    for x in (52, 60, 75, 83):
        f.prop("pair", x, 131.5, 0, "", 5)
    f.prop("vending", 46.2, 128, 3); f.prop("coffee", 46.2, 130, 3); f.prop("plant", 47, 139); f.prop("plant", 88, 139); f.way(47, 136, 88, 136)
    hall(f)
    wing_b(f, [("care", 1.3, "Dahiliye Yoğun Bakım~Medical ICU"), ("care", 1.3), ("care", 1.3), ("nurse", 1), ("care", 1.3, "Koroner Yoğun Bakım~Coronary ICU"), ("care", 1.3), ("wc", .8, "WC")],
           [("nurse", 1), ("care", 1.4, "Yoğun Bakım~Intensive care"), ("store", .8), ("waiting", 1.6, "Yakın Bekleme~Relatives' waiting"), ("office", 1), ("care", 1.4)],
           [("care", 1.3, "Cerrahi Yoğun Bakım~Surgical ICU"), ("care", 1.3), ("nurse", 1), ("care", 1.3, "Yenidoğan Yoğun Bakım~Newborn ICU"), ("babies", 1.4, "Yenidoğan~Newborns"), ("office", 1), ("change", 1)])
    wing_c(f, wards("Kadın Hastalıkları ve Doğum~Women's health", "", "", ""), [("nurse", 1), ("exam", 1, "Gebe Okulu~Antenatal class"), ("meeting", 1.3)], wards("Kadın Hastalıkları ve Doğum~Women's health", "", "", ""))
    wing_d(f, wards("İç Hastalıkları Servisi~Internal medicine ward", "", "", "", "Hemşire Bankosu~Nurses", "", ""), [("nurse", 1), ("office", 1), ("meeting", 1.3), ("store", .8)], wards("", "", "", "", "", ""))
    f.zone(45, 78, 90, 140, "Poliklinikler~Clinics"); f.zone(90, 34, 152, 78, "Yoğun Bakımlar~Intensive care"); f.zone(48, 1, 80, 34, "Kadın Doğum~Women's health"); f.zone(1, 40.5, 46, 72.5, "İç Hastalıkları~Internal medicine")
    f.folk("asistan", 0, 0, 81, 98, 180, 81, 120, 0, 81, 98, 180); f.folk("yenibaba", 9, 0, 66, 34.8, 0)
    floors.append(f)

    # ---- second: the dining hall
    f = Floor("2", "2. kat", "2nd floor", "D98A3C", base, wall="F5F0E6")
    wing_a(f, clinics("Sağlık Kurulu~Medical board", ("Sağlık Kurulu~Medical board", "office"), "Kulak Burun Boğaz~Ear, nose and throat", ("Odyoloji~Hearing tests", "scan"), "Üroloji~Urology", "Ortopedi~Orthopaedics", ("Alçı Odası~Plaster room", "bandage")),
           [("desk", 1.1, "Sağlık Kurulu Kayıt~Board registration"), ("waiting", 1.6), ("office", 1), ("office", 1, "Sekreterlik~Secretaries"), ("waiting", 1.6)],
           clinics("Çocuk Sağlığı~Children's clinic", "Çocuk Sağlığı~Children's clinic", ("Çocuk Nöroloji~Children's neurology", "scan"), ("Çocuk Kardiyoloji~Children's cardiology", "scan"), "Genel Cerrahi~General surgery", "Plastik Cerrahi~Plastic surgery", ("WC", "wc")), 126)
    seats_a(f, 126); f.glass(47, 140, 88, 140)
    for x in (52, 60, 75, 83):
        f.prop("pair", x, 131.5, 0, "", 5)
    f.prop("plant", 47, 139); f.prop("plant", 88, 139); f.way(47, 136, 88, 136); hall(f)
    f.room("dining", 92, 50, 120, 76, "w", "Yemekhane~Dining hall")
    f.row(124, 71, 150, 78, "s", [("theatre", 1.2, "Ameliyathane~Operating theatres"), ("theatre", 1.2), ("theatre", 1.2)])
    f.row(124, 56, 146, 67, "n", [("theatre", 1), ("scrub", .7), ("theatre", 1)]); f.row(124, 46, 146, 56, "s", [("bays", 1.6, "Uyanma~Recovery"), ("nurse", .9)])
    f.row(92, 34, 150, 41, "n", [("change", 1.2, "Personel Soyunma~Staff changing"), ("store", 1), ("theatre", 1.3), ("theatre", 1.3), ("scrub", .8), ("waiting", 1.5, "Ameliyat Bekleme~Theatre waiting"), ("office", 1)])
    f.way(90, 45, 150, 45); f.way(122, 45, 122, 77); f.way(148, 45, 148, 69); f.prop("hang", 90.6, 63, 1, "Yemekhane~Dining hall", 1.3)
    wing_c(f, [("theatre", 1.2, "Doğumhane~Delivery rooms"), ("single", 1, "Doğumhane~Delivery rooms"), ("single", 1), ("babies", 1.3, "Bebek Odası~Babies")], [("nurse", 1), ("waiting", 1.3), ("scrub", .8)], wards("Lohusa Servisi~Maternity ward", "", "", ""))
    wing_d(f, wards("Kalp ve Damar Cerrahisi~Heart surgery ward", "", "", "", "Hemşire Bankosu~Nurses", "", ""), [("nurse", 1), ("tube", 1.2, "Anjiyo~Angiography"), ("meeting", 1.2), ("store", .8)], wards("Kardiyoloji Servisi~Cardiology ward", "", "", "", "", ""))
    f.zone(45, 78, 90, 140, "Poliklinikler~Clinics"); f.zone(90, 34, 152, 78, "Ameliyathaneler~Operating theatres"); f.zone(48, 1, 80, 34, "Doğumhane~Delivery rooms"); f.zone(1, 40.5, 46, 72.5, "Kalp Damar ve Kardiyoloji~Heart wards")
    f.folk("asci", 0, 0, 90.9, 58, 90); f.folk("cerrah", 1, 0, 121.6, 60, 180, 121.6, 70, 0)
    floors.append(f)

    # ---- third to fifth: the east wing ends below them
    tall = [A, H, C, D]
    f = Floor("3", "3. kat", "3rd floor", "7A6AB8", tall, wall="EEEAF5")
    wing_a(f, [("scan", 1, "Endoskopi~Endoscopy"), ("scan", 1, "Endoskopi~Endoscopy"), ("bays", 1.3, "Uyanma~Recovery"), ("scan", 1, "Kolonoskopi~Colonoscopy"), ("nurse", 1), ("change", 1), ("wc", .8, "WC")], [("waiting", 1.6), ("desk", 1, "Endoskopi Kayıt~Endoscopy registration"), ("office", 1), ("office", 1), ("store", 1)], [("office", 1), ("meeting", 1.3), ("office", 1), ("office", 1), ("meeting", 1.3), ("office", 1)], 118)
    f.room("amphi", 50, 122, 85, 139.5, "s", "Konferans Salonu~Conference hall"); seats_a(f, 118); hall(f)
    wing_c(f, wards("Çocuk Cerrahisi~Children's surgery ward", "", "", ""), [("nurse", 1), ("gym", 1.4, "Oyun Odası~Playroom"), ("store", .8)], wards("Çocuk Servisi~Children's ward", "", "", ""))
    wing_d(f, wards("Kulak Burun Boğaz~Ear, nose and throat ward", "", "", "", "Hemşire Bankosu~Nurses", "", ""), [("nurse", 1), ("exam", 1), ("meeting", 1.3), ("store", .8)], wards("Göz Servisi~Eye ward", "", "", "", "", ""))
    f.zone(45, 78, 90, 140, "Endoskopi ve Konferans Salonu~Endoscopy and conference hall"); f.zone(48, 1, 80, 34, "Çocuk Servisleri~Children's wards"); f.zone(1, 40.5, 46, 72.5, "KBB ve Göz~ENT and eye wards")
    f.folk("cocuk", 2, 0, 64, 31, 0)
    floors.append(f)
    f = Floor("4", "4. kat", "4th floor", "5E9A48", tall, wall="EDF2E6")
    wing_a(f, [("office", 1, "Başhekimlik~Head physician"), ("office", 1), ("meeting", 1.4, "Toplantı Salonu~Meeting room"), ("office", 1, "Başhemşirelik~Head nurse"), ("office", 1), ("office", 1), ("wc", .8, "WC")], [("office", 1, "Kalite Birimi~Quality office"), ("office", 1), ("office", 1, "Evrak Kayıt~Records"), ("meeting", 1.3), ("office", 1), ("store", .8)], [("office", 1, "Personel İşleri~Staff office"), ("office", 1), ("office", 1), ("office", 1, "Satın Alma~Purchasing"), ("office", 1), ("computers", 1.6, "Bilgi İşlem~IT")], 126)
    f.glass(47, 140, 88, 140); f.prop("sofa", 56, 133, 0); f.prop("sofa", 79, 133, 0); f.prop("plant", 47, 139); f.prop("plant", 88, 139); f.way(47, 136, 88, 136); hall(f)
    wing_c(f, wards("Plastik Cerrahi~Plastic surgery ward", "", "", ""), [("nurse", 1), ("bandage", 1), ("meeting", 1.2)], wards("Genel Cerrahi~General surgery ward", "", "", ""))
    wing_d(f, wards("Ortopedi Servisi~Orthopaedic ward", "", "", "", "Hemşire Bankosu~Nurses", "", ""), [("nurse", 1), ("bandage", 1, "Alçı Odası~Plaster room"), ("gym", 1.3), ("store", .8)], wards("Ortopedi Servisi~Orthopaedic ward", "", "", "", "", ""))
    f.zone(45, 78, 90, 140, "Başhekimlik~Administration"); f.zone(48, 1, 80, 34, "Cerrahi Servisler~Surgical wards"); f.zone(1, 40.5, 46, 72.5, "Ortopedi~Orthopaedics")
    f.folk("alcili", 9, 0, 40, 64.5, 200)
    floors.append(f)
    f = Floor("5", "5. kat", "5th floor", "D87A94", tall, wall="F7ECEE")
    wing_a(f, [("office", 1, "Öğretim Üyeleri~Lecturers"), ("office", 1), ("office", 1), ("office", 1), ("office", 1), ("office", 1), ("wc", .8, "WC")], [("class", 1.7, "Seminer Odası~Seminar room"), ("office", 1), ("class", 1.7, "Seminer Odası~Seminar room"), ("office", 1)], [("office", 1), ("office", 1, "Asistan Odası~Residents' room"), ("office", 1), ("office", 1), ("office", 1), ("office", 1)], 126)
    f.glass(47, 140, 88, 140); f.prop("sofa", 56, 133, 0); f.prop("sofa", 79, 133, 0); f.prop("books", 62, 126.4, 2, "", 4); f.way(47, 136, 88, 136); hall(f)
    wing_c(f, wards("Üroloji Servisi~Urology ward", "", "", ""), [("nurse", 1), ("exam", 1), ("meeting", 1.2)], wards("Göğüs Hastalıkları~Chest ward", "", "", ""))
    wing_d(f, wards("Beyin ve Sinir Cerrahisi~Neurosurgery ward", "", "", "", "Hemşire Bankosu~Nurses", "", ""), [("nurse", 1), ("care", 1.3), ("meeting", 1.2), ("store", .8)], wards("Nöroloji Servisi~Neurology ward", "", "", "", "", ""))
    f.zone(45, 78, 90, 140, "Öğretim Üyeleri~Lecturers"); f.zone(48, 1, 80, 34, "Üroloji ve Göğüs~Urology and chest wards"); f.zone(1, 40.5, 46, 72.5, "Nöroloji ve Beyin Cerrahisi~Neurology and neurosurgery")
    floors.append(f)

    ring = [-36.4, 74.6, -28.8, 78.2, -19.2, 79.2, -9.9, 79, 8, 74.5, 8.9, 64, 6.9, 63.6, 9.5, 39.4, 8, 38.9, 8.1, 17.4, 39.9, 17.5, 39.9, 15.6, 68.2, 16.6, 70.8, 7.5, 71.5, -3.5, 70.5, -17.2, 72, -18.6, 68.6, -29.3, 61, -24.4, 5.8, -26.4, -3.3, -30.4, -2, -50.9, -.8, -56.8, -11, -60.1, -20.5, -60.3, -33.7, -57.5, -34, -46.7, -34.6, -23.6, -42.5, -20, -78.7, -20.7, -81.3, -14.9, -81.2, -.9, -79.2, 11.2, -34.7, 11.5, -37.1, 38.3, -33.8, 38.4]
    white, grey, dark = "ECEDEA", "C2C8CC", "6E777E"

    def back(*p):  # counter-clockwise
        q = [(p[i], p[i + 1]) for i in range(0, len(p), 2)][::-1]
        return [v for a in q for v in a]
    parts = [
        dict(r=back(-36.4, 74.6, -28.8, 78.2, -19.2, 79.2, -9.9, 79, 8, 74.5, 8.9, 64, 6.9, 63.6, 9.5, 39.4, 8, 38.9, 8.1, 14, -36, 14, -37.1, 38.3, -33.8, 38.4), h=29.6, fl=8, c=white, st=3, cell=3.4),
        dict(r=back(-36.5, 17, 8.2, 17, 8.2, -27, -34.6, -27), h=14.8, fl=4, c=white, st=3, cell=3.4),
        dict(r=back(8, 17.4, 39.9, 17.5, 39.9, 15.6, 68.2, 16.6, 70.8, 7.5, 71.5, -3.5, 70.5, -17.2, 72, -18.6, 68.6, -29.3, 61, -24.4, 5.8, -26.4), h=11.4, fl=3, c=grey, st=0, cell=2.7),
        dict(r=back(-34.6, -26, -2.6, -26, -2, -50.9, -.8, -56.8, -11, -60.1, -20.5, -60.3, -33.7, -57.5, -34, -46.7), h=27, fl=7, c=white, st=3, cell=3.4),
        dict(r=back(-34.7, 11.5, -34.7, -21, -42.5, -20, -78.7, -20.7, -81.3, -14.9, -81.2, -.9, -79.2, 11.2), h=27, fl=7, c=white, st=3, cell=3.4)]
    bits = [
        # the north end: a tall curved wall of glass between dark corners
        ["glass", [5.5, 75.5, -9.9, 79.2, 4.6, 29, 1.7, .12], "7FA6AE", "D8DEE0"], ["glass", [-9.9, 79.2, -19.2, 79.4, 4.6, 29, 1.7, .12], "7FA6AE", "D8DEE0"], ["glass", [-19.2, 79.4, -28.8, 78.4, 4.6, 29, 1.7, .12], "7FA6AE", "D8DEE0"],
        ["glass", [3, 76.2, -26, 79.5, .2, 4.2, 2.2, .1], "8FB4C0", "3A4248"],
        ["canopy", [6, 80, -34, 80, 6.4, 4.3, .75, 7.8], "F6F7F6", "C8CED2"], ["letters", [-14, 86.5, 0, 1, 5.2, 4.36], "F6F7F6", "1E4E9E", "POLİKLİNİKLER"], ["letters", [-14, 79.6, 0, 1, 7.5, 25], "7FA6AE", "FFFFFF", "NKÜ HASTANESİ"],
        # the slim stair towers behind their ribs
        ["box", [9.6, 52, 2.4, 6, 0, 31.4], "8E979D"], ["slats", [10.9, 49, 10.9, 55, .4, 31], "D8DDE0"], ["box", [-37.6, 47, 2.4, 6, 0, 31.4], "8E979D"], ["slats", [-38.9, 50, -38.9, 44, .4, 31], "D8DDE0"], ["box", [-1.4, -40, 2.2, 5, 0, 28.6], "8E979D"], ["box", [-60, 12.4, 5, 2.2, 0, 28.6], "8E979D"],
        # the round roof over the hall
        ["drum", [-14, -4, 10.5, 14.8, 18, 3.4], "8FB0BA", "E6E9EA"],
        # the east end: the emergency ward
        ["box", [71.2, -4, 1.4, 25, 4.9, 11.9], "F2F3F1"], ["glass", [71.9, -16, 71.9, 8, .1, 4.2, 2, .1], "8FB4C0", "3A4248"], ["canopy", [72.2, -21, 72.2, 13, 7, 4.3, .5, 0], "F4F5F4", "9AA2A8"],
        ["letters", [72, -4, 1, 0, 9.5, 9.3], "F2F3F1", "24304A", "T.C. NAMIK KEMAL ÜNİVERSİTESİ"], ["letters", [72, -4, 1, 0, 9.5, 7.2], "F2F3F1", "24304A", "ARAŞTIRMA VE UYGULAMA HASTANESİ"], ["letters", [79.3, -4, 1, 0, 5.4, 4.82], "F4F5F4", "D0141C", "ACİL"],
        # the way in to the wards, between the north and the west wing
        ["canopy", [-36.6, 17.6, -36.6, 11.9, 4, 3.6, .4, 5], "F4F5F4", "C8CED2"], ["letters", [-40.7, 14.7, -1, 0, 2.2, 3.62], "F4F5F4", "1E4E9E", "SERVİS GİRİŞİ"]]
    yards = [[back(-40, 79, -40, 100, 14, 100, 14, 74, 8, 74.5, -9.9, 79, -28.8, 78.2, -36.4, 74.6), "B4A79A"], [[70, -30, 100, -30, 100, 20, 70, 20], "77797B", "road"], [[70, -26, 78, -26, 78, 16, 70, 16], "B9B2A6"], [back(-36, 11.5, -36, 20, -52, 20, -52, 11.8), "B4A79A"]]
    gates = [dict(u=-14.5, v=79.3, n=[0, 1], w=6, fl=1, x=67.5, y=140, tr="POLİKLİNİK GİRİŞİ", en="Clinics entrance"),
             dict(u=72, v=-17.5, n=[1, 0], w=3.4, fl=1, x=152, y=43.4, tr="ÇOCUK ACİL", en="Children's emergency", red=True), dict(u=72, v=-4.6, n=[1, 0], w=4, fl=1, x=152, y=56, tr="AMBULANS GİRİŞİ", en="Ambulance entrance", red=True), dict(u=72, v=7, n=[1, 0], w=3.4, fl=1, x=152, y=68.6, tr="ACİL SERVİS", en="Emergency department", red=True),
             dict(u=-36.4, v=14.7, n=[-1, 0], w=3.2, fl=1, x=46, y=75.7, tr="SERVİS GİRİŞİ", en="Wards entrance")]
    return dict(id="hastane", tr="NKÜ Hastanesi", en="NKU Hospital", kind="hospital", clinic=True, lat=40.9975425, lon=27.5870927, turn=15.5, levels=8, h=29.6, ring=back(*ring), off=OFF, w=155, d=141, base=1, yards=yards, parts=parts, bits=bits, gates=gates, lifts=lifts_all(), floors=[f.o for f in floors])


# ------------------------------------------------------------------ who one can talk to

TALKS = dict(
    danisma=talk("Danışma görevlisi", "Information desk", ("Hoş geldiniz! Nereye bakmıştınız?~Welcome! Where would you like to go?", "Acil nerede?~Where is Emergency?", "Holü geçin, doğu kanadı boydan boya acil. Yerdeki kırmızı çizgiyi izleyin.~Through the hall, the whole east wing. Follow the red line on the floor.", "Yemekhane?~The dining hall?", "İkinci katta, doğu kanadında. Öğle on ikide kuyruk uzar.~Second floor, east wing. The queue grows at noon."), ("Başka?~Anything else?", "Ziyaret saatleri?~Visiting hours?", "Öğleden sonra 13.30 ile 14.30 arası, akşam da yedi ile sekiz arası.~From 1.30 to 2.30 in the afternoon, and from seven to eight in the evening.", "Hepsi bu~That is all", "Geçmiş olsun, iyi günler.~Get well soon, and good day.")),
    yakin=talk("Bekleyen biri", "Somebody waiting", ("Numaram 214, ekranda 198 yazıyor. Sizce çok mu sürer?~My number is 214 and the screen says 198. Will it take long?", "Bir çay sürer~One glass of tea", "Kantin hole bakıyor, orada içerim o zaman.~The canteen looks onto the hall, I will have it there.", "Az kaldı~Nearly there", "Annem de öyle diyor, sabahtan beri.~My mother says so too. Since this morning.")),
    intern=talk("İntörn doktor", "Intern", ("Yirmi yedi saattir ayaktayım. Bana bir şey sor, uyanık kalayım.~I have been up for twenty-seven hours. Ask me something so that I stay awake.", "Kalp kaç odacıklı?~How many chambers has a heart?", "Dört! İki kulakçık, iki karıncık. Demek daha uyumuyorum.~Four! Two atria, two ventricles. So I am not asleep yet.", "Kahve?~Coffee?", "Kahve soru değil, ama cevabı evet.~Coffee is not a question, but the answer is yes."), ("Sen de tıp mı düşünüyorsun?~Are you thinking of medicine too?", "Evet~Yes", "O zaman aşağıdaki fakülteye uğra. Anatomi salonunda iskeletler var, çok dost canlısılar.~Then drop in at the faculty down the road. The skeletons in the anatomy hall are very friendly.", "Yok~No", "Akıllıca. Ama kantinin tostu yine de güzel.~Wise. The canteen's toast is good all the same.")),
    hemsire=talk("Acil hemşiresi", "Emergency nurse", ("Acil mi, değil mi? Kırmızı, sarı, yeşil diye ayırıyoruz.~Urgent or not? We sort by red, yellow and green.", "Sadece bakıyorum~Just looking", "O zaman koridorun kenarından. Sedye hızlı gelir.~Then keep to the side. Stretchers come fast.", "Yeşil sanırım~Green, I think", "Yeşil alan karşıda. Sıran gelince seslenirler, geçmiş olsun.~The green area is over there. They will call you. Get well soon.")),
    guvenlik=talk("Güvenlik görevlisi", "Security guard", ("Servislere buradan çıkılıyor. Ziyarete mi geldiniz?~This is the way up to the wards. Are you visiting?", "Evet~Yes", "Bir hastaya iki kişi. Çiçek kapıda kalıyor, kolonya serbest.~Two for each patient. Flowers stay at the door, cologne is allowed.", "Dolaşıyorum~Looking around", "Dolaşın ama sessizce, üst katlar uyuyor.~Do, but quietly. The floors above are asleep.")),
    dede=talk("Bir dede", "An old man", ("Torunum burada doktor oldu, biliyor musun? Ben de her salı kontrole geliyorum.~My granddaughter became a doctor here, you know. I come for a check-up every Tuesday.", "Ne güzel~How lovely", "Tansiyonum iyi, ama yine geliyorum. Kantinin çayı için.~My blood pressure is fine, but I come all the same. For the canteen's tea.", "Size o mu bakıyor?~Does she treat you?", "Yok, o bana kızıyor. Tuz yüzünden.~No, she scolds me. Because of the salt.")),
    stajyer=talk("Stajyer doktor", "Medical student", ("Öğle arasında iki seçenek var: yemekhane mi, kantin mi?~Two choices at lunch: the dining hall or the canteen?", "Yemekhane~The dining hall", "Bugün Tekirdağ köftesi varmış. Koşalım!~They say it is Tekirdağ köfte today. Run!", "Kantin~The canteen", "Tost ve ayran, klasik. Viziteye beş dakika var zaten.~Toast and ayran, the classic. Ward round is in five minutes anyway.")),
    labor=talk("Laborant", "Laboratory technician", ("Tüpler geliyor, sonuçlar gidiyor. Bütün hastane buradan geçer, kimse bizi görmez.~Tubes come in, results go out. The whole hospital passes through here and nobody sees us.", "Ben gördüm~I see you", "Bugün güzel bir gün olacak demek.~Then it will be a good day.", "Ne kadar sürer?~How long does it take?", "Çoğu bir saat. Mikrobiyoloji sabır ister, bakteriler acele etmez.~An hour for most. Microbiology needs patience, bacteria do not hurry.")),
    asistan=talk("Asistan doktor", "Resident", ("Göz kliniğini mi arıyorsun? Şurada, en küçük harfi okuyabilirsen gelmene gerek yokmuş.~Looking for the eye clinic? Over there. If you can read the smallest letter you need not have come.", "Okuyorum~I can", "E, F, P... Ezberlemişsin!~E, F, P... You learnt it by heart!", "Okuyamıyorum~I cannot", "Doğru yerdesin. Sıra al, otur.~You are in the right place. Take a number and sit down.")),
    yenibaba=talk("Yeni bir baba", "A new father", ("Kız oldu! Az önce! Ellerim hâlâ titriyor.~It is a girl! Just now! My hands are still shaking.", "Tebrikler!~Congratulations!", "Sağ ol! Adını Derya koyduk, denizi gören odada doğdu.~Thank you! We named her Derya, she was born in a room that sees the sea.", "Çay ister misin?~Tea?", "İsterim ama bardağı tutamam.~I would, but I could not hold the glass.")),
    asci=talk("Yemekhane görevlisi", "Dining hall", ("Tepsini al, sola gir. Çorba mercimek, ana yemek köfte.~Take a tray and go left. Lentil soup, then köfte.", "Vejetaryen var mı?~Anything vegetarian?", "Zeytinyağlı fasulye. Bence günün en iyisi.~Beans in olive oil. The best of the day, if you ask me.", "Bol olsun~Plenty, please", "Bizde az yok zaten.~We do not know any other way.")),
    cerrah=talk("Cerrah", "Surgeon", ("Bundan sonrası steril alan. Kapıya kadar gelebilirsin.~Sterile area from here. You may come as far as the door.", "Nasıl geçti?~How did it go?", "Dört saat sürdü, iyi geçti. Yakınlarına haber vermeye gidiyorum, işin en güzel yanı.~Four hours, and it went well. I am on my way to tell the family. The best part of the work.", "Kolay gelsin~Good luck", "Sağ ol. Ekip işi bu, tek kişi yapmaz.~Thank you. It takes a team, nobody does this alone.")),
    cocuk=talk("Çocuk servisi hemşiresi", "Children's nurse", ("Oyun odasında bir dinozor eksik. Gördün mü?~One dinosaur is missing from the playroom. Have you seen it?", "Ne renk?~What colour?", "Yeşil. Şüpheli dört yaşında, kolunda serum var ve gülüyor.~Green. The suspect is four, has a drip in one arm and is giggling.", "Ben almadım~It was not me", "Hepsi öyle diyor.~That is what they all say.")),
    alcili=talk("Ayağı alçılı biri", "Somebody in plaster", ("Halı saha. Hiç sorma.~Five-a-side football. Do not ask.", "Gol oldu mu?~Did it go in?", "Oldu! Kendi kaleme.~It did! Into my own goal.", "Geçmiş olsun~Get well soon", "Sağ ol. İmzalar mısın? Alçıda yer kaldı.~Thank you. Will you sign it? There is room left.")),
)


def place():
    return dict(id="nku", tr="Namık Kemal Üniversitesi", en="Namık Kemal University", about_tr="Hastane, Tıp Fakültesi, kampüs ve Değirmenaltı", about_en="The hospital, the faculty of medicine, the campus and Değirmenaltı",
                lat=40.9945, lon=27.5835, reach=1300, houses=[hospital()], known=[], things=[], people=[], talks=TALKS, lessons=[])
