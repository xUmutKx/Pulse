"""Tekirdağ Namık Kemal University: the hospital, the faculty of medicine, the social centre, the library, the campus and the way down to Değirmenaltı.

What is real: where the houses stand and their outlines (© OpenStreetMap contributors), how many storeys they have and what they look like from the street, the hospital's departments floor by floor as
its own visitor plans and pages show them (hastane.nku.edu.tr), the faculty's three blocks as its architects describe them (pab.com.tr), what the social centre houses (sks.nku.edu.tr).
What is made up: the size of single rooms, everything that stands in them, the hospital's canteen, the storeys of the faculty beyond that description, and everybody one meets. Rooms that are not
for visitors are left out.
"""
import math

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
           [("store", 1), ("store", 1), ("meeting", 1.4, "Eğitim Salonu~Training room"), ("waiting", 1.6, "Yakınlar İçin Bekleme~Room for relatives"), ("morgue", 1, "Morg~Morgue"), ("office", 1)],
           [("prayer", 1.4, "Mescit~Prayer room"), ("wc", 1, "WC"), ("store", 1), ("office", 1), ("store", 1), ("office", 1), ("store", 1)])
    wing_c(f, [("dialysis", 2, "Diyaliz~Dialysis"), ("dialysis", 2, "Diyaliz~Dialysis"), ("nurse", 1)], [("office", 1, "Nefroloji~Nephrology"), ("exam", 1, "Nefroloji~Nephrology"), ("store", 1)], [("dialysis", 2, "Diyaliz~Dialysis"), ("exam", 1), ("office", 1), ("wc", 1, "WC")])
    wing_d(f, [("exam", 1, "Psikiyatri~Psychiatry"), ("office", 1, "Psikiyatri~Psychiatry"), ("office", 1), ("meeting", 1.6, "Grup Odası~Group room"), ("office", 1), ("wc", 1, "WC")], [("gym", 1.4, "Uğraş Atölyesi~Workshop"), ("meeting", 1.4), ("office", 1), ("store", 1)], [("exam", 1), ("office", 1), ("exam", 1), ("office", 1), ("store", 1), ("office", 1)])
    f.zone(45, 78, 90, 140, "Radyoloji ve Laboratuvar~Radiology and laboratories"); f.zone(48, 1, 80, 34, "Diyaliz~Dialysis"); f.zone(1, 40.5, 46, 72.5, "Psikiyatri~Psychiatry"); f.zone(90, 34, 152, 78, "Eczane ve Depolar~Pharmacy and stores")
    f.folk("labor", 2, 0, 80.8, 101, 270)
    floors.append(f)

    # ---- the ground floor
    f = Floor("Z", "Zemin kat", "Ground floor", "2F7FB8", base, wall="F2F5F5", tile="DDE2E2", high=3.6, open_=[58, 47, 78, 67])
    wing_a(f, [("exam", 1, "Çocuk ve Ergen Ruh Sağlığı~Child psychiatry"), ("office", 1, "Çocuk ve Ergen Ruh Sağlığı~Child psychiatry"), ("exam", 1, "Meme - Endokrin Cerrahisi~Breast and endocrine surgery"), ("scan", 1, "Meme - Endokrin Cerrahisi~Breast and endocrine surgery"), ("office", 1, "Hasta Hakları~Patient rights"), ("wc", .8, "Kadın WC~Women's WC"), ("wc", .8, "Erkek WC~Men's WC")],
           [("office", 1, "Sekreterlik~Secretaries"), ("office", 1, "Sekreterlik~Secretaries"), ("desk", 1.2, "Randevu~Appointments"), ("office", 1, "Sosyal Hizmet~Social services")],
           [("xray", 1.2, "Röntgen~X-ray"), ("xray", 1.2, "Röntgen~X-ray"), ("office", .8), ("exam", 1, "Aşı ve Pansuman~Vaccines and dressings"), ("wc", .8, "Kadın WC~Women's WC"), ("wc", .8, "Erkek WC~Men's WC")], 122)
    f.room("desk", 45, 127, 54, 139, "e", "Hasta Kayıt - Vezne~Registration and cash desk")
    f.room("blood", 81, 126, 90, 139, "w", "Kan Alma~Blood tests")
    f.glass(54, 140, 81, 140)
    f.prop("reception", 67.5, 127.6, 2, "Danışma~Information", 5)
    f.prop("guide", 59.4, 124.6, 2, "Zemin kat~Ground floor|Poliklinikler~Clinics|Röntgen~X-ray|Acil Servis~Emergency|Kantin~Canteen|WC", 0)
    for x, t in ((57.6, 3), (77.4, 1)):  # seats on both sides of the way in, a machine for the numbers by each
        f.prop("seats", x, 134.4, t, "", 6); f.prop("seats", x + (1.5 if t == 3 else -1.5), 134.4, t, "", 6)
        f.prop("ticket", x + (3.4 if t == 3 else -3.4), 131.6, 2)
    f.prop("island", 62.6, 134.6, 0, "", 1.1); f.prop("island", 72.4, 134.6, 0, "", 1.1); f.prop("screen", 60.6, 138.4, 2, "Sıra numaraları~Queue numbers"); f.prop("screen", 74.4, 138.4, 2, "Ziyaret saatleri~Visiting hours")
    f.prop("gifts", 56.4, 129.4, 3, "Çiçekçi~Flowers"); f.prop("coffee", 79.6, 130.2, 1); f.prop("cafe", 78.6, 127.8); f.prop("wcs", 55.8, 119.4, 2)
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
    f.line("C4161C", 151, 56, 136, 56); f.line("C4161C", 136, 56, 136, 68.6, 92, 68.6, 92, 57, 78, 57); f.line("E8B23A", 151, 69, 136, 69); pass; f.line("2F7FB8", 54.4, 124, 54.4, 80)
    wing_c(f, [("gym", 1.6, "Fizik Tedavi Salonu~Exercise hall"), ("exam", 1, "Fizik Tedavi~Physiotherapy"), ("exam", 1, "Elektroterapi~Electrotherapy"), ("office", .8)], [("gym", 1.6, "Robotik Yürüme~Walking training"), ("change", 1), ("nurse", 1)], [("scan", 1, "Kemik Ölçüm~Bone density"), ("exam", 1, "Fizik Tedavi~Physiotherapy"), ("gym", 1.4, "El Rehabilitasyonu~Hand therapy"), ("wc", .9, "WC")])
    wing_d(f, wards("Enfeksiyon Servisi~Infectious diseases ward", "", "", "", "Hemşire Bankosu~Nurses", "", ""), [("nurse", 1), ("store", 1), ("office", 1), ("meeting", 1.4)], [("exam", 1, "Enfeksiyon Polikliniği~Infectious diseases clinic"), ("exam", 1), ("office", 1), ("single", 1), ("single", 1), ("single", 1)])
    f.prop("mural", 67.5, 117.08, 2, "", 5); f.prop("mural", 141, 45.9, 0, "", 2.6); f.prop("mural", 145.07, 63, 3, "", 2.4); f.prop("wall", 145.07, 63, 3, "Acil Servis~Emergency", 1.6); f.prop("mural", 82, 70.42, 0, "", 2)
    f.zone(45, 98, 90, 140, "Poliklinik Girişi~Clinics entrance"); f.zone(46, 34, 90, 78, "Zemin Kat Holü~Ground floor hall"); f.zone(90, 34, 152, 78, "Acil Servis~Emergency department"); f.zone(48, 1, 80, 34, "Fizik Tedavi ve Rehabilitasyon~Physiotherapy"); f.zone(1, 40.5, 46, 72.5, "Enfeksiyon Hastalıkları~Infectious diseases"); f.zone(46, 68, 62, 78, "Servis Girişi~Wards entrance"); f.zone(77, 44.2, 89, 54, "Kantin~Canteen")
    f.folk("danisma", 2, 0, 66.2, 130.9, 0); f.folk("yakin", 9, 0, 70.4, 132.4, 200); f.folk("intern", 0, 0, 62, 70.4, 90); f.folk("hemsire", 2, 0, 135.4, 58, 90); f.folk("guvenlik", 9, 0, 49.4, 73.4, 250); f.folk("dede", 9, 0, 79.8, 55, 200); f.folk("stajyer", 0, 0, 82.8, 45.6, 0)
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
    f.row(124, 70.5, 150, 78, "s", [("theatre", 1.2, "Ameliyathane 1~Operating theatre 1"), ("theatre", 1.2, "Ameliyathane 2~Operating theatre 2")])
    f.row(124, 56, 146, 67, "n", [("theatre", 1, "Ameliyathane 3~Operating theatre 3"), ("scrub", .45, "Cerrahi El Yıkama~Scrub"), ("theatre", 1, "Ameliyathane 4~Operating theatre 4")]); f.row(124, 46, 146, 56, "s", [("bays", 1.6, "Uyanma~Recovery"), ("nurse", .9)])
    f.row(92, 34, 150, 41, "n", [("change", 1.2, "Personel Soyunma~Staff changing"), ("store", 1), ("theatre", 1.5, "Ameliyathane 5~Operating theatre 5"), ("scrub", .6), ("waiting", 1.5, "Ameliyat Bekleme~Theatre waiting"), ("office", 1)])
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
        dict(r=back(8, 17.4, 39.9, 17.5, 39.9, 15.6, 68.2, 16.6, 70.8, 7.5, 71.5, -3.5, 70.5, -17.2, 72, -18.6, 68.6, -29.3, 61, -24.4, 5.8, -26.4), h=11.4, fl=3, c=white, st=512, cell=3.1),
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
    yards = [[back(-40, 79, -40, 87, 12, 87, 14, 74, 8, 74.5, -9.9, 79, -28.8, 78.2, -36.4, 74.6), "B4A79A"], [[70, -30, 100, -30, 100, 20, 70, 20], "77797B", "road"], [[70, -26, 78, -26, 78, 16, 70, 16], "B9B2A6"], [back(-36, 11.5, -36, 20, -52, 20, -52, 11.8), "B4A79A"]]
    gates = [dict(u=-14.5, v=79.3, n=[0, 1], w=6, fl=1, x=67.5, y=140, tr="POLİKLİNİK GİRİŞİ", en="Clinics entrance"),
             dict(u=72, v=-17.5, n=[1, 0], w=3.4, fl=1, x=152, y=43.4, tr="ÇOCUK ACİL", en="Children's emergency", red=True), dict(u=72, v=-4.6, n=[1, 0], w=4, fl=1, x=152, y=56, tr="AMBULANS GİRİŞİ", en="Ambulance entrance", red=True), dict(u=72, v=7, n=[1, 0], w=3.4, fl=1, x=152, y=68.6, tr="ACİL SERVİS", en="Emergency department", red=True),
             dict(u=-36.4, v=14.7, n=[-1, 0], w=3.2, fl=1, x=46, y=75.7, tr="SERVİS GİRİŞİ", en="Wards entrance")]
    return dict(id="hastane", tr="NKÜ Hastanesi", en="NKU Hospital", kind="hospital", clinic=True, lat=40.9975425, lon=27.5870927, turn=15.5, levels=8, h=29.6, ring=back(*ring), off=OFF, w=155, d=141, base=1, yards=yards, parts=parts, bits=bits, gates=gates, lifts=lifts_all(), floors=[f.o for f in floors])


# ------------------------------------------------------------------ the faculty of medicine: the Morphology building
# After its architects' own pictures and section (pab.com.tr): a block of lecture theatres round a hall under a grid of beams and glass, blocks of laboratories and offices round smaller ones, glass between
# them where one comes in from the east; walls of birch, columns of bare concrete, steel stairs, yellow-green blinds. Which room is which is guessed from what they say each block holds.

def med_south(f, up, west, south, east, passage=0):
    """The blocks of laboratories and offices: rooms on three sides of the hall; so many of the western ones lie north of the passage to the health sciences."""
    f.o["open"].append([43, 10, 55, 24, up, 3 - up])
    if passage:
        f.row(22.5, 18.5, 35.5, 36, "e", west[:passage])
        f.row(22.5, 0, 35.5, 13.5, "e", west[passage:])
        f.way(-9, 16, 37, 16)
    else:
        f.row(22.5, 0, 35.5, 36, "e", west)
    f.row(38.5, 0, 47, 6.4, "n", south[:1])
    f.row(51.5, 0, 59.5, 6.4, "n", south[1:])
    f.row(62.5, 0, 75.5, 36, "w", east)
    f.room("", 53, 29, 59, 36, "w")
    f.way(37.2, 2, 37.2, 34); f.way(60.8, 2, 60.8, 34); f.way(37, 8, 61, 8); f.way(37, 27, 60, 27); f.way(47.5, 27, 47.5, 48)
    f.prop("wall", 52.9, 32.5, 1, "Asansörler~Lifts", .7); f.prop("fire", 38.9, 6.5, 2); f.prop("plant", 41.6, 26.4); f.prop("sofa", 42, 34.8, 2)


def med_north(f, up, north, south, great, side):
    """The students' block: lecture theatres and classrooms to the west, the great hall, a large room behind it."""
    f.o["open"].append([40, 53, 50, 66, up, 2 - up])
    f.row(0, 67, 35.5, 82, "s", north); f.row(0, 49, 35.5, 64, "n", south)
    f.room(great[0], 37, 69.5, 59.4, 82, "s", great[1]); f.row(54.5, 53.4, 59.4, 68, "w", side)
    f.way(2, 65.5, 34, 65.5); f.way(37.6, 65.5, 37.6, 51, 52, 51, 52, 67.8, 38, 67.8)
    f.prop("fire", 53.9, 69.4, 0)


def health(f, up, west, east, north, south, zone):
    """The faculty of health sciences, the twin to the west: rooms round a hall of its own, the glazed passage to the faculty of medicine on its eastern side."""
    f.o["area"] += [[-19.5, 0, 14.5, 34], [14.5, 13.5, 22.5, 18.5]]
    f.o["open"].append([-5, 11.5, 1, 22.5, up, 2 - up])
    f.row(-19.5, 0, -10.5, 34, "e", west)
    f.row(6, 18.5, 14.5, 34, "w", east[:1])
    f.row(6, 0, 14.5, 13.5, "w", east[1:])
    f.row(-7.4, 27.5, -.5, 34, "s", north)
    f.room("", -.5, 27.5, 3.6, 34, "s")
    f.row(-7.4, 0, 3.6, 6.5, "n", south)
    f.glass(14.5, 13.5, 22.5, 13.5); f.glass(14.5, 18.5, 22.5, 18.5)
    f.way(-9, 2, -9, 32); f.way(4.6, 2, 4.6, 32); f.way(-9, 25, 4.4, 25); f.way(-9, 8.6, 4.4, 8.6)
    f.prop("plant", -9.9, 33.2); f.prop("trough", 18.5, 18.1, 0, "", 5); f.prop("trough", 18.5, 13.9, 2, "", 5)
    f.zone(14.5, 13.5, 22.5, 18.5, "Cam Geçit~Glass passage"); f.zone(-19.5, 0, 14.5, 34, zone)


def shifted(o, dx):
    """The same storey, moved along x: every plan has to begin at nothing."""
    two = lambda l: [v + dx if i % 2 == 0 else v for i, v in enumerate(l)]
    r = lambda l: [round(v, 2) if isinstance(v, float) else v for v in l]
    o["area"] = [r([a[0] + dx, a[1], a[2] + dx, a[3]]) for a in o["area"]]
    o["open"] = [r([a[0] + dx, a[1], a[2] + dx, *a[3:]]) for a in o["open"]]
    o["rooms"] = [r([a[0], a[1] + dx, a[2], a[3] + dx, *a[4:]]) for a in o["rooms"]]
    o["props"] = [r([a[0], a[1] + dx, *a[2:]]) for a in o["props"]]
    o["ways"] = [r(two(a)) for a in o["ways"]]
    o["lines"] = [[c, r(two(a))] for c, a in o["lines"]]
    o["zones"] = [r([a[0] + dx, a[1], a[2] + dx, *a[3:]]) for a in o["zones"]]
    o["glass"] = [r([a[0] + dx, a[1], a[2] + dx, a[3]]) for a in o["glass"]]
    o["folk"] = [[r([v + dx if i % 3 == 0 else v for i, v in enumerate(a[0])]), *a[1:]] for a in o["folk"]]
    return o


# nobody of these names teaches there or anywhere: they are made up, a joke in most of them
def who(title, name, room):
    return "%s %s~%s %s" % (title, name, {"Prof. Dr.": "Prof.", "Doç. Dr.": "Assoc. Prof.", "Dr. Öğr. Üyesi": "Asst. Prof.", "Öğr. Gör.": "Lecturer", "Arş. Gör. Dr.": "Research asst."}[title], name) if name else room


def faculty():
    S, L, N = [22.5, 0, 75.5, 36], [42.5, 36, 52.5, 49], [0, 49, 59.4, 82]
    floors = []
    look = dict(line="6E7A1E", wall="B08C62", tile="6A5644")
    # ---- the lowest storey, at the foot of the halls, with a court open to the sky between the two blocks
    f = Floor("-1", "Avlu katı", "Courtyard floor", area=[S, L, N, [23, 36.5, 42.5, 48.5]], high=3.6, open_=[[23, 36.5, 42.5, 48.5, -1]], **look)
    med_south(f, 3, [("bones", 1, "Anatomi Laboratuvarı~Anatomy laboratory"), ("skills", 1, "Mesleki Beceri Laboratuvarı~Clinical skills laboratory")], [("change", 1, "Soyunma~Lockers"), ("store", 1)],
              [("slides", 1, "Histoloji Laboratuvarı~Histology laboratory"), ("slides", 1, "Patoloji Laboratuvarı~Pathology laboratory"), ("wc", .5, "WC")])
    med_north(f, 2, [("club", 1, "Tıp Öğrencileri Kulübü~Medical students' club"), ("amfi", 1.2, "Amfi 1~Lecture theatre 1")], [("music", 1, "Müzik Odası~Music room"), ("amfi", 1.2, "Amfi 2~Lecture theatre 2")], ("canteen", "Kantin~Canteen"), [("wc", 1, "WC"), ("prayer", 1, "Mescit~Prayer room"), ("shop", 1.2, "Kırtasiye~Stationery")])
    f.prop("chess", 52, 60, 1); f.prop("football", 37.4, 56, 1); f.prop("cafe", 44.6, 57.6); f.prop("cafe", 47.6, 55.4); f.prop("cafe", 47.4, 61.6); f.prop("study", 48.6, 17, 1, "", 4.8); f.prop("bones", 39, 12, 3); f.prop("bones", 39, 21, 3)
    f.prop("stand", 57, 16, 1, "Anatomi atölyesi~Anatomy workshop"); f.prop("bench", 51.9, 47.4, 1); f.prop("coffee", 51.9, 40, 1); f.prop("vending", 51.9, 44, 1)
    f.prop("wall", 35.62, 23.4, 3, "Mortui vivos docent~Mortui vivos docent", 2.6); f.prop("bust", 36.4, 28.2, 3)
    f.zone(37, 49, 59.4, 69.5, "Alt Galeri~Lower gallery"); f.zone(36, 0, 62, 36, "Laboratuvar Avlusu~Laboratory courtyard"); f.zone(42.5, 36, 53, 49, "Geçit~Passage"); f.zone(23, 36, 42.5, 49, "Çukur Avlu~Sunken court")
    f.folk("anatomi", 0, 0, 36.6, 20, 90); f.folk("kulup", 9, 0, 14, 65.6, 0); f.folk("kantinci", 6, 0, 45, 68.4, 180); f.folk("donem2", 0, 0, 52.6, 62, 250); f.folk("mola", 9, 0, 32, 41.4, 120)
    floors.append(f)
    # ---- the storey of the entrance
    f = Floor("Z", "Giriş katı", "Entrance floor", area=[S, L, N], high=3.6, open_=[], **look)
    med_south(f, 2, [("lab", 1, "Fizyoloji Laboratuvarı~Physiology laboratory"), ("office", .6, "Laboratuvar Sorumlusu~Laboratory office"), ("lab", 1, "Biyokimya Laboratuvarı~Biochemistry laboratory")], [("office", 1, "Sınav Birimi~Examinations"), ("office", 1, "Staj Koordinatörlüğü~Clerkship office")],
              [("desk", .8, "Öğrenci İşleri~Student affairs"), ("lab", 1, "Mikrobiyoloji~Microbiology"), ("skills", 1, "Simülasyon Odası~Simulation room"), ("wc", .5, "WC")], 2)
    med_north(f, 1, [("amfi", 1, "Amfi 3~Lecture theatre 3"), ("", 1.2)], [("amfi", 1, "Amfi 4~Lecture theatre 4"), ("", 1.2)], ("library", "Okuma Salonu~Reading room"), [("office", 1, "Güvenlik~Security"), ("meeting", 1.4, "PDÖ Odası~Problem-based learning"), ("office", 1, who("Öğr. Gör.", "Nabız Akarsu", ""))])
    f.glass(52.5, 36, 52.5, 49); f.glass(42.5, 36, 42.5, 49)
    f.prop("info", 46, 45, 3, "Danışma~Information", 1.5); f.prop("screen", 43.4, 38.6, 1, "Bugün~Today"); f.prop("guide", 50.4, 37.6, 2, "Amfi 1, 2 ve kantin  -1~Lecture theatres 1, 2, canteen  -1|Sağlık Bilimleri  batı geçidi~Health sciences  passage in the west|Dekanlık  2~Dean  2", 0); f.prop("bust", 51.6, 47.6)
    f.prop("stand", 41, 31, 1, "Kan bağışı~Blood donation"); f.prop("trough", 43, 45.4, 1, "", 4); f.prop("plant", 51.8, 37); f.prop("sofa", 58.4, 26.9, 3); f.prop("banner", 47.5, 48.4, 0, "Tıp Fakültesi~Medicine", 1)
    f.zone(42, 36, 53, 49, "Giriş Holü~Entrance hall"); f.zone(36, 49, 59.4, 69.5, "Amfiler Galerisi~Lecture theatres gallery"); f.zone(36, 0, 62, 36, "Laboratuvarlar~Laboratories")
    health(f, 2, [("skills", 1.2, "Hemşirelik Uygulama Salonu~Nursing practice hall"), ("class", 1.1, "SBF Derslik 1~Health sciences classroom 1"), ("desk", .8, "Öğrenci İşleri~Student affairs")], [("lab", 1, "Besin Analizi Laboratuvarı~Food analysis laboratory"), ("skills", 1, "Afet ve İlk Yardım Uygulaması~Disaster and first aid practice")],
           [("wc", 1, "WC")], [("meeting", 1, "Öğrenci Kulüpleri~Student clubs")], "Sağlık Bilimleri Fakültesi~Faculty of Health Sciences")
    f.prop("info", 2.6, 24.6, 0, "Danışma~Information", 1.3); f.prop("banner", -9, 5, 0, "Sağlık Bilimleri~Health Sciences", 1); f.prop("sofa", 4.9, 7.4, 1)
    f.folk("gorevli", 5, 0, 48.4, 44, 270); f.folk("donem1", 0, 0, 43.6, 51.2, 70); f.folk("donem1b", 9, 0, 44.6, 51.6, 250); f.folk("bagis", 2, 0, 39.7, 31, 90); f.folk("hemsire", 2, 0, -8.2, 24.2, 160)
    floors.append(f)
    # ---- first
    f = Floor("1", "1. kat", "1st floor", area=[S, L, N], high=3.6, open_=[], **look)
    med_south(f, 1, [("lab", 1, "Tıbbi Biyoloji~Medical biology"), ("office", .6, who("Prof. Dr.", "Sina Kromozomlu", "")), ("lab", 1, "Genetik~Genetics")], [("office", 1, who("Doç. Dr.", "Defne Enzimci", "")), ("office", 1, who("Dr. Öğr. Üyesi", "Tuna Hücresever", ""))], [("lab", 1, "Farmakoloji~Pharmacology"), ("slides", 1, "Mikroskopi~Microscopy"), ("meeting", .9, "Toplantı~Meeting"), ("wc", .5, "WC")], 2)
    med_north(f, 0, [("", 1), ("class", .6, "Dönem 1 Dersliği~First-year classroom"), ("class", .6, "Dönem 2 Dersliği~Second-year classroom")], [("", 1), ("computers", .7, "Sınav Salonu~Examination room"), ("skills", .5, "Muayene Becerileri~Examination skills")], ("library", "Fakülte Kütüphanesi~Faculty library"), [("meeting", 1.2, "Grup Çalışması~Group work"), ("office", 1, who("Öğr. Gör.", "Elif Satırarası", "")), ("wc", 1, "WC")])
    f.glass(52.5, 36, 52.5, 49); f.glass(42.5, 36, 42.5, 49); f.prop("study", 45, 42.5, 1, "", 5.6); f.prop("sofa", 51.6, 39, 1); f.prop("sofa", 51.6, 46, 1); f.prop("plant", 43.2, 37)
    f.zone(42, 36, 53, 49, "Cam Köprü~Glass bridge"); f.zone(36, 49, 59.4, 69.5, "Derslikler Galerisi~Classrooms gallery"); f.zone(36, 0, 62, 36, "Temel Tıp Bilimleri~Basic sciences")
    health(f, 1, [("library", 1.3, "Okuma Salonu~Reading hall"), ("class", 1, "SBF Derslik 2~Health sciences classroom 2"), ("office", .55, who("Prof. Dr.", "Şifa Yastıkçı", ""))], [("class", 1, "Hemşirelik Dersliği~Nursing classroom"), ("class", 1, "Beslenme Dersliği~Nutrition classroom")],
           [("wc", 1, "WC")], [("office", 1, who("Dr. Öğr. Üyesi", "Mercan Lifli", "")), ("office", 1, who("Arş. Gör. Dr.", "Kaan Sargıbezi", ""))], "Sağlık Bilimleri Fakültesi~Faculty of Health Sciences")
    f.prop("study", 4.7, 9.4, 1, "", 2.4)
    f.folk("uykusuz", 0, 0, 38, 68.4, 180)
    floors.append(f)
    # ---- second: the lecture theatres' block ends below it
    f = Floor("2", "2. kat", "2nd floor", area=[S, L], high=3.6, open_=[], **look)
    med_south(f, 0, [("office", 1, "Dekan Yardımcısı~Vice dean"), ("office", 1.4, "Dekanlık~Dean's office"), ("office", 1, "Sekreterlik~Secretary"), ("meeting", 1.5, "Fakülte Kurulu~Faculty board"), ("office", .9, who("Prof. Dr.", "Atlas Kemikoğlu", ""))], [("office", 1, "Tıp Eğitimi~Medical education"), ("office", 1, who("Doç. Dr.", "İris Mercekçi", ""))],
              [("office", 1, who("Prof. Dr.", "Umut Nöronlu", "")), ("office", 1, who("Prof. Dr.", "Bahar Kapakçık", "")), ("office", 1, who("Doç. Dr.", "Deniz Refleks", "")), ("office", 1, who("Doç. Dr.", "Poyraz Alveol", "")), ("office", 1, who("Dr. Öğr. Üyesi", "Nar Alyuvar", "")), ("office", 1, who("Arş. Gör. Dr.", "Uyku Sızmaz", "")), ("wc", .8, "WC")], 3)
    f.glass(52.5, 36, 52.5, 49); f.glass(42.5, 36, 42.5, 49); f.glass(42.5, 49, 52.5, 49); f.prop("sofa", 45, 47.8, 0); f.prop("sofa", 50, 47.8, 0); f.prop("cafe", 47.5, 43); f.prop("books", 43.3, 38, 3, "", 4); f.prop("plant", 51.8, 37)
    f.zone(42, 36, 53, 49, "Seyir Salonu~Lounge"); f.zone(36, 0, 62, 36, "Dekanlık ve Öğretim Üyeleri~Dean and lecturers")
    health(f, 0, [("office", 1, "Hemşirelik Bölümü~Department of Nursing"), ("office", 1, "Beslenme ve Diyetetik Bölümü~Department of Nutrition and Dietetics"), ("office", 1, "Acil Yardım ve Afet Yönetimi Bölümü~Department of Emergency Aid and Disaster Management"), ("office", 1.2, "SBF Dekanlığı~Health sciences dean")], [("class", 1, "SBF Derslik 3~Health sciences classroom 3"), ("computers", 1, "Bilgisayar Salonu~Computer room")],
           [("office", 1, who("Doç. Dr.", "Yulaf Tahıl", ""))], [("meeting", 1, "Kurul Odası~Board room")], "Sağlık Bilimleri Fakültesi~Faculty of Health Sciences")
    f.folk("hoca", 0, 0, 37, 21, 90)
    floors.append(f)
    # boards of birch on a dark foot, the twin in a deeper tone
    c, deep = "D2A974", "BC8C56"
    parts = [dict(r=[-18, -44, 35, -44, 35, -8, -18, -8], h=12.6, fl=3, c=c, st=1280, cell=3), dict(r=[2, -9, 12, -9, 12, 6, 2, 6], h=12.2, fl=3, c="4A5A60", st=-1, cell=3), dict(r=[-40.5, 5, 18.9, 5, 18.9, 38, -40.5, 38], h=8.6, fl=2, c=c, st=1280, cell=3),
             dict(r=[-60, -44, -26, -44, -26, -10, -60, -10], h=12.6, fl=3, c=deep, st=1280, cell=3), dict(r=[-26.2, -30.4, -17.8, -30.4, -17.8, -25.6, -26.2, -25.6], h=11.4, fl=3, c="4A5A60", st=-1, cell=3)]
    teal, frame = "2F5A62", "20282C"
    bits = [["glass", [12.02, -8, 12.02, 5, .15, 12.1, 1.7, .08], teal, frame], ["glass", [1.98, 5, 1.98, -8, .15, 12.1, 1.7, .08], teal, frame], ["glass", [-26, -30.5, -18, -30.5, .15, 11.4, 1.6, .08], teal, frame], ["glass", [-18, -25.5, -26, -25.5, .15, 11.4, 1.6, .08], teal, frame]]
    # the lanterns of glass over the halls
    for (x0, y0, x1, y1, z) in ((-.5, 9, 9.5, 22, 8.6), (2.5, -34, 14.5, -20, 12.6), (-45.5, -32.5, -39.5, -21.5, 12.6)):
        for q in ((x0, y0, x1, y0), (x1, y0, x1, y1), (x1, y1, x0, y1), (x0, y1, x0, y0)):
            bits.append(["glass", [*q, z, z + 2.8, 1.3, .05], "5E8A90", frame])
        bits.append(["box", [(x0 + x1) / 2, (y0 + y1) / 2, x1 - x0 + .8, y1 - y0 + .8, z + 2.8, z + 3.3, 0], "4A3A2C"])
        for i in range(int((y1 - y0) / 1.6)):
            bits.append(["box", [(x0 + x1) / 2, y0 + 1 + i * 1.6, x1 - x0 - .6, .9, z + 3.28, z + 3.34, 0], "6E949C", "", "glass"])
    # tall slits of dark glass in the panels
    for (u, v, n) in ((-6, -44, 0), (22, -44, 0), (35, -26, 1), (18.9, 30, 1), (-24, 38, 2), (-40.5, 30, 3), (-43, -44, 0), (-60, -20, 3), (-34, -10, 2)):
        h = 8.6 if v > 5 else 12.6
        du, dv = ((1.1, 0), (0, 1.1), (-1.1, 0), (0, -1.1))[n]
        bits.append(["glass", [u - du, v - dv, u + du, v + dv, .1, h + .2, 1.1, .1], teal, frame])
    bits += [["canopy", [12.1, -6.5, 12.1, 3.5, 6.4, 3.7, .45, 3.3], "3A322A", "2E3338"], ["letters", [18.6, -1.5, 1, 0, 4.4, 4.2], "3A322A", "F4E6CC", "TIP FAKÜLTESİ"], ["letters", [34.9, -26, 1, 0, 6.4, 12.75], c, "3A2A1C", "NAMIK KEMAL ÜNİVERSİTESİ"], ["letters", [18.8, 20, 1, 0, 5, 8.8], c, "3A2A1C", "MORFOLOJİ BİNASI"],
             ["canopy", [6, -44.1, 12, -44.1, 2.4, 3.3, .3, 0], "3A322A", "2E3338"], ["canopy", [-40.6, 24, -40.6, 19, 2.4, 3.3, .3, 0], "3A322A", "2E3338"], ["canopy", [-53, -44.1, -46, -44.1, 2.8, 3.4, .35, 3.4], "3A322A", "2E3338"], ["letters", [-49.5, -47, 0, -1, 5.6, 3.8], "3A322A", "F4E6CC", "SAĞLIK BİLİMLERİ FAKÜLTESİ"], ["letters", [-60.1, -30, -1, 0, 5.4, 12.75], deep, "2E1E12", "SAĞLIK BİLİMLERİ"]]
    # the edge of the sunken court between the blocks: a low wall of bare concrete, dark planting behind it
    bits += [["box", [-18.2, -1.5, .3, 12.6, 0, .95, 0], "8A8272", "", "raw"], ["box", [-18.2, -1.5, .36, 12.7, .95, 1.02, 0], "2E2C2A"], ["box", [1.4, -1.5, .3, 12.6, 0, .6, 0], "8A8272", "", "raw"]]
    yards = [[[12, -8, 40, -8, 40, 5, 12, 5], "A8977C"], [[18.9, 5, 40, 5, 40, 9, 18.9, 9], "A8977C"], [[2, -54, 16, -54, 16, -44, 2, -44], "A8977C"], [[-50, 16, -40.5, 16, -40.5, 27, -50, 27], "A8977C"], [[-54, -52, -45, -52, -45, -44, -54, -44], "A8977C"], [[-18, -7.8, 1.4, -7.8, 1.4, 4.8, -18, 4.8], "4E5A34"]]
    gates = [dict(u=12, v=-1.5, n=[1, 0], w=4.6, fl=1, tr="TIP FAKÜLTESİ", en="Faculty of Medicine"), dict(u=9, v=-44, n=[0, -1], w=2.6, fl=1, tr="KAMPÜS CADDESİ", en="Campus street"), dict(u=-40.5, v=21.5, n=[-1, 0], w=2.6, fl=1, tr="HASTANE YÖNÜ", en="Towards the hospital"), dict(u=-49.5, v=-44, n=[0, -1], w=2.4, fl=1, tr="SAĞLIK BİLİMLERİ", en="Health Sciences")]
    dx = 20
    lifts = [[52.95, 31, -1, 0], [52.95, 34, -1, 0], [42.2, 18.8, -1, 0, 1], [42.2, 10.8, -1, 0, 1], [39.3, 61.8, -1, 0, 1], [39.3, 53.8, -1, 0, 1], [.5, 27.45, 0, -1], [2.6, 27.45, 0, -1], [-5.8, 20.3, -1, 0, 1], [-5.8, 12.3, -1, 0, 1]]
    lifts = [[q[0] + dx, *q[1:]] for q in lifts]
    return dict(id="tip", tr="Tıp Fakültesi", en="Faculty of Medicine", kind="med", look="concrete", lat=40.99564, lon=27.587093, turn=-25.6, levels=3, h=12.6,
                ring=[-60, -44, -26, -44, -26, -30.5, -18, -30.5, -18, -44, 35, -44, 35, -8, 12, -8, 12, 5, 18.9, 5, 18.9, 38, -40.5, 38, -40.5, 5, 2, 5, 2, -8, -18, -8, -18, -25.5, -26, -25.5, -26, -10, -60, -10], off=[-40.5 - dx, -44], w=75.5 + dx, d=82, base=1,
                yards=yards, parts=parts, bits=bits, gates=gates, lifts=lifts, floors=[shifted(f.o, dx) for f in floors])


# ------------------------------------------------------------------ the social centre

def social():
    area = [[0, 14, 84, 74], [24, 0, 74, 14], [14, 74, 54, 80]]
    lifts = [[46, 53.95, 0, -1], [48.6, 53.95, 0, -1]]
    floors = []

    def core(f):
        f.room("", 44, 54, 51, 60, "s")
        f.prop("wall", 47.3, 53.9, 0, "Asansörler~Lifts", .7)
    # ---- below it: the festival hall, a tea house, a place to try things out
    f = Floor("-1", "Alt kat", "Lower floor", "9A3A5A", area, wall="D8C2A4", tile="7A6A5C", high=4.6)
    f.room("stage", 2, 16, 36, 50, "e", "Şenlik Salonu~Festival hall"); f.room("tea", 2, 54, 24, 72, "e", "Kıraathane~Tea house"); core(f)
    f.row(68, 14, 84, 74, "w", [("music", 1, "Prova Odası~Rehearsal room"), ("gym", 1.5, "Halk Oyunları Salonu~Folk dance studio"), ("club", 1, "Kostüm Odası~Costume room"), ("games", 1.4, "Oyun Salonu~Games room"), ("wc", .6, "WC")])
    f.room("canteen", 24, 0, 46, 12, "n", "Şenlik Büfesi~Festival bar"); f.room("change", 50, 0, 60, 12, "n", "Kulis~Backstage"); f.room("store", 62, 0, 74, 12, "n")
    f.prop("screen", 38.6, 45, 3, "Bu akşam~Tonight"); f.prop("banner", 52, 30, 0, "Her gün başka bir program~Another programme every day", 2.4); f.prop("inlay", 52, 34, 0, "", 5); f.prop("island", 52, 34, 0, "", 1.7); f.prop("sofa", 46, 24, 1); f.prop("sofa", 60, 24, 3); f.prop("chess", 58, 42); f.prop("chess", 62, 42); f.prop("football", 58, 47); f.prop("pingpong", 44, 66); f.prop("pingpong", 52, 66)
    f.prop("trough", 38, 18, 1, "", 3); f.prop("trough", 66.6, 30, 1, "", 3); f.prop("plant", 66, 72); f.prop("plant", 27, 73); f.prop("vending", 67.6, 54, 1); f.prop("stand", 42, 20, 0, "Gönüllü ol~Volunteers")
    f.way(39.5, 16, 39.5, 52); f.way(65, 16, 65, 72); f.way(39, 14.8, 66, 14.8); f.way(39, 52, 66, 52); f.way(26, 74, 62, 72)
    f.zone(36, 14, 68, 54, "Şenlik Meydanı~Festival square"); f.zone(14, 52, 68, 80, "Alt Hol~Lower hall")
    f.folk("gitarci", 9, 0, 42.6, 47, 200); f.folk("rehber", 9, 0, 43.4, 47.2, 230)
    floors.append(f)
    f = Floor("Z", "Zemin kat", "Ground floor", "D0702E", area, wall="F6F1E8", tile="D4CCBE", high=4.2)
    f.room("dining", 2, 16, 36, 40, "e", "Öğrenci Yemekhanesi~Students' dining hall"); f.room("games", 2, 44, 24, 72, "e", "Oyun Salonu~Games room")
    f.row(68, 14, 84, 74, "w", [("shop", 1.3, "Market~Shop"), ("shop", 1, "Kırtasiye~Stationery"), ("barber", 1, "Berber~Barber"), ("barber", 1, "Kuaför~Hairdresser"), ("shop", 1, "Terzi~Tailor"), ("desk", 1, "Banka~Bank"), ("shop", 1, "Bilgisayar~Computers")])
    f.room("canteen", 24, 0, 46, 12, "n", "Kantin~Canteen"); f.room("canteen", 56, 0, 74, 12, "n", "Kafeterya~Cafeteria"); core(f)
    f.glass(16, 80, 52, 80); f.glass(47, 0, 55, 0)
    f.prop("inlay", 52, 34, 0, "", 6); f.prop("island", 52, 34, 0, "", 2); f.prop("island", 44, 22, 0, "", 1.4); f.prop("island", 60, 22, 0, "", 1.4); f.prop("info", 34, 68, 0, "Danışma~Information", 1.7); f.prop("gifts", 57, 47, 1, "Çiçek ve kitap~Flowers and books")
    for i, t in enumerate(("Bahar Şenliği~Spring festival", "Kulüp Haftası~Clubs week", "Film Gecesi~Film night")):
        f.prop("banner", 40 + i * 12, 42, 0, t, 1.5)
    f.prop("screen", 40, 48, 0, "Bugün menüde~On the menu"); f.prop("screen", 28, 62, 1, "Duyurular~Notices"); f.prop("stand", 30, 52, 0, "Tiyatro Kulübü~Theatre club"); f.prop("stand", 35, 52, 0, "Dağcılık Kulübü~Mountaineering club"); f.prop("stand", 40, 64, 2, "Satranç Kulübü~Chess club")
    f.prop("atm", 67.6, 45.4, 1); f.prop("chess", 60, 40); f.prop("chess", 60, 44); f.prop("sofa", 56, 64, 0); f.prop("sofa", 60, 64, 0); f.prop("football", 56, 56); f.prop("plant", 26, 46); f.prop("plant", 66, 72)
    for x in (42, 48, 54, 60):
        f.prop("cafe", x, 16.4)
    f.way(38, 16, 38, 50); f.way(64, 16, 64, 72); f.way(40, 27, 64, 27); f.way(26, 74, 40, 70, 62, 70); f.way(51, 2, 51, 14); f.way(40, 45, 64, 50)
    f.zone(36, 14, 68, 54, "Çarşı~Shops"); f.zone(14, 60, 68, 80, "Giriş Holü~Entrance hall")
    f.folk("yemek", 9, 0, 38.4, 30, 270); f.folk("tiyatro", 9, 0, 31, 53.4, 0); f.folk("dagci", 9, 0, 36, 53.4, 0); f.folk("satranc", 9, 0, 41, 62.6, 180); f.folk("berber", 9, 0, 66.6, 36, 270)
    floors.append(f)
    f = Floor("1", "1. kat", "1st floor", "2F7A66", area, wall="EFF3EE", tile="C9CEC6", high=3.8, open_=[44, 26, 60, 42])
    f.room("dining", 2, 16, 30, 38, "e", "Personel Yemekhanesi~Staff dining hall"); f.room("amphi", 2, 42, 32, 72, "e", "Konferans Salonu~Conference hall"); core(f)
    f.row(68, 14, 84, 74, "w", [("office", 1, "Sağlık Kültür ve Spor~Health, culture and sport"), ("office", 1), ("desk", 1.2, "Burs ve Yemek Kartı~Grants and meal cards"), ("meeting", 1.4, "Toplantı~Meeting"), ("office", 1), ("office", 1, "Kariyer Merkezi~Career centre"), ("wc", 1, "WC")])
    f.room("canteen", 24, 0, 50, 12, "n", "Restoran~Restaurant"); f.room("art", 52, 0, 74, 12, "n", "Sergi Salonu~Exhibition room")
    f.prop("banner", 52, 24, 0, "Sosyal Yaşam Merkezi~Social centre", 1.8); f.prop("sofa", 40, 30, 1); f.prop("sofa", 64, 34, 3); f.prop("island", 40, 46, 0, "", 1.4); f.prop("plant", 34, 40); f.prop("cafe", 36, 18); f.prop("cafe", 40, 18); f.prop("study", 40, 66, 0, "", 5.6); f.prop("study", 56, 66, 0, "", 5.6); f.prop("tree", 47, 34); f.prop("tree", 57, 34)
    f.way(34, 16, 34, 72); f.way(65, 16, 65, 72); f.way(34, 15.6, 66, 15.6); f.way(34, 47.5, 66, 47.5)
    f.zone(30, 14, 68, 80, "Galeri~Gallery")
    f.folk("sergi", 9, 0, 62, 14.6, 180)
    floors.append(f)
    f = Floor("2", "2. kat", "2nd floor", "8A4A9A", area, wall="F3EFF5", tile="CDC8CF", high=3.8)
    f.row(2, 16, 18, 72, "e", [("music", 1.2, "Müzik Kulübü~Music club"), ("music", 1.2, "Koro ve Halk Müziği~Choir and folk music"), ("art", 1.2, "Resim Atölyesi~Painting studio"), ("gym", 1.4, "Dans ve Halk Oyunları~Dance and folk dance")])
    f.row(68, 14, 84, 74, "w", [("club", 1, "Tiyatro Kulübü~Theatre club"), ("club", 1, "Dağcılık Kulübü~Mountaineering club"), ("club", 1, "Fotoğraf Kulübü~Photography club"), ("club", 1, "Satranç Kulübü~Chess club"), ("club", 1, "Gezi Kulübü~Travel club"), ("club", 1, "Kitap Kulübü~Book club"), ("wc", .8, "WC")])
    f.room("library", 24, 0, 46, 13, "n", "Okuma Odası~Reading room"); f.room("computers", 50, 0, 74, 13, "n", "Oyun ve Bilgisayar~Computers"); core(f)
    f.row(24, 20, 40, 34, "e", [("meeting", 1, "Prova Sahnesi~Rehearsal stage")]); f.room("games", 24, 40, 40, 60, "e", "Masa Tenisi~Table tennis")
    f.prop("inlay", 54, 30, 0, "", 4); f.prop("island", 54, 30, 0, "", 1.7); f.prop("sofa", 46, 24, 1); f.prop("sofa", 62, 38, 3); f.prop("chess", 48, 40); f.prop("chess", 52, 40); f.prop("chess", 56, 40); f.prop("study", 30, 68, 0, "", 5.6); f.prop("study", 44, 68, 0, "", 5.6); f.prop("banner", 54, 18, 0, "Kulüpler~Clubs", 1.4)
    f.way(21, 17, 21, 72); f.way(65, 16, 65, 72); f.way(22, 16.6, 64, 16.6); f.way(43, 18, 43, 50); f.way(42, 47.5, 66, 47.5)
    f.zone(18, 14, 68, 80, "Kulüpler Katı~Clubs floor")
    f.folk("muzik", 9, 0, 20, 26, 180)
    floors.append(f)
    white, teal, brown = "E9E7E1", "4E9A94", "6E3A2C"
    parts = [dict(r=[-44, -30, 40, -30, 40, 30, -44, 30], h=13.6, fl=3, c=white, st=512, cell=3.3), dict(r=[-20, -44, 30, -44, 30, -29, -20, -29], h=13.6, fl=3, c=white, st=512, cell=3.3), dict(r=[-30, 29, 10, 29, 10, 36, -30, 36], h=9.2, fl=2, c=white, st=512, cell=3.3)]
    bits = []
    # seven tall strips of green glass in the white wall towards the north-west
    for i in range(7):
        v = 25 - i * 8.2
        bits.append(["glass", [-44.05, v + 3, -44.05, v - 3, 1.2, 13.2, 1, .1], teal, "35605C"])
    for u in (-39, -34, 15, 21, 27, 33):
        bits.append(["glass", [u + 2, 30.05, u - 2, 30.05, 1.2, 13.2, 1, .1], teal, "35605C"])
    bits += [["box", [-43.6, 0, .5, 26, 14.4, 14.9], "8E979D"], ["letters", [-44, 0, -1, 0, 7, 14.4], white, "5A6068", "SOSYAL YAŞAM MERKEZİ"], ["box", [-41, 15, 5, 7, 13.6, 17], white], ["glass", [8, 36.05, -28, 36.05, .2, 4, 2, .1], teal, "35605C"], ["canopy", [6, 36.1, -26, 36.1, 4, 4.1, .4, 6], "F2F1EC", "9AA2A8"], ["letters", [-10, 40.2, 0, 1, 4.6, 4.5], "F2F1EC", "D0702E", "YEMEKHANE - ÇARŞI"]]
    # terraces with brown edges and coloured columns towards the south
    for z in (4.4, 9):
        bits.append(["canopy", [-20, -44.1, 30, -44.1, 3, z, .5, 0], brown, "9AA2A8"])
    for i in range(9):
        bits.append(["box", [-19 + i * 6, -46.7, .7, .7, 0, 13.2], ["C0563A", "D8B24A", "7E8890"][i % 3]])
    bits += [["glass", [-19.5, -44.05, 29.5, -44.05, 9.8, 13.3, 1.6, .1], teal, "35605C"], ["box", [5, -45.6, 51, 3.4, 13.6, 14.2], brown]]
    yards = [[[-34, 36, 14, 36, 14, 50, -34, 50], "BDB6A8"], [[-20, -56, 30, -56, 30, -44, -20, -44], "BDB6A8"]]
    gates = [dict(u=-10, v=36, n=[0, 1], w=6, fl=1, tr="SOSYAL YAŞAM MERKEZİ", en="Social centre"), dict(u=7, v=-44, n=[0, -1], w=4.4, fl=1, tr="KÜTÜPHANE YÖNÜ", en="Towards the library")]
    return dict(id="sosyal", tr="Sosyal Yaşam Merkezi", en="Social centre", kind="uni", lat=40.992811, lon=27.586828, turn=-27, levels=3, h=13.6, ring=[-44, -30, -20, -30, -20, -44, 30, -44, 30, -30, 40, -30, 40, 30, 10, 30, 10, 36, -30, 36, -30, 30, -44, 30], off=[-44, -44], w=84, d=80, base=1,
                yards=yards, parts=parts, bits=bits, gates=gates, lifts=lifts, floors=[f.o for f in floors])


# ------------------------------------------------------------------ the library

def library():
    area = [[0, 0, 79, 71]]
    lifts = [[36, 44.05, 0, 1], [39.5, 44.05, 0, 1], [43, 44.05, 0, 1]]
    floors = []

    def core(f):
        f.room("", 33, 36, 46, 44, "n")
        f.prop("wall", 34.4, 44.1, 2, "Asansörler~Lifts", .7)
    names = [[("Tıp ve Sağlık~Medicine"), ("Fen Bilimleri~Sciences"), ("Edebiyat~Literature"), ("Tarih~History")], [("Hukuk~Law"), ("İktisat~Economics"), ("Ziraat~Agriculture"), ("Mühendislik~Engineering")], [("Sanat~Arts"), ("Felsefe~Philosophy"), ("Süreli Yayınlar~Periodicals"), ("Nadir Eserler~Rare books")]]
    looks = [("2F6A8A", "F1EFE8", "C9B89A"), ("5E7A3A", "F0F1E8", "C4B797"), ("8A5A2E", "F4EFE6", "C6B392")]
    for i in range(3):
        f = Floor("Z" if i == 0 else str(i), "Zemin kat" if i == 0 else "%d. kat" % i, "Ground floor" if i == 0 else ("1st floor", "2nd floor")[i - 1], looks[i][0], area, wall=looks[i][1], tile=looks[i][2], high=3.9, open_=[30, 8, 49, 28] if i == 2 else None)
        f.row(1, 1, 24, 70, "e", [("library", 1, names[i][0]), ("library", 1, names[i][1]), ("library", 1, names[i][2])])
        if i == 0:
            f.room("canteen", 56, 50, 78, 70, "w", "Kitap Kafe~Book café"); f.row(56, 1, 78, 48, "w", [("library", 1.2, names[i][3]), ("computers", 1, "Bilgisayar Salonu~Computer room"), ("desk", .7, "Ödünç Verme~Loans")])
        else:
            f.row(56, 1, 78, 70, "w", [("library", 1.3, names[i][3]), ("meeting", .7, "Grup Çalışma 1~Group room 1"), ("meeting", .7, "Grup Çalışma 2~Group room 2"), ("computers" if i == 1 else "meeting", 1, "Dijital Arşiv~Digital archive" if i == 1 else "Film Odası~Film room"), ("wc", .5, "WC")])
        core(f)
        for x in (32.5, 39.5, 46.5):
            for y in (4, 8.2, 12.4, 22, 26.2, 30.4):
                if x != 39.5 or i != 0 or y > 14 or y < 5:
                    f.prop("study", x, y, 0, "", 4.8)
        f.way(26, 3, 26, 68); f.way(53.6, 3, 53.6, 68); f.way(27, 17.2, 53, 17.2); f.way(28, 47, 52, 47)
        for x, y in ((28, 50), (51, 50), (28, 68), (51, 68)):
            f.prop("plant", x, y)
        if i == 0:
            f.prop("inlay", 39.5, 58, 0, "", 5); f.prop("info", 39.5, 58, 0, "Danışma~Information", 1.8); f.prop("bust", 39.5, 50.4); f.prop("screen", 30, 62, 1, "Yeni kitaplar~New books"); f.prop("stand", 49, 62, 3, "Kitap takası~Book swap"); f.glass(26, 71, 53, 71); f.prop("guide", 34, 52, 0, "Tıp  Zemin~Medicine  G|Hukuk  1~Law  1", 0)
            f.folk("kutup", 9, 0, 42.6, 61.4, 0); f.folk("takas", 9, 0, 50.2, 62, 90); f.folk("final", 9, 1, 39.5, 5.2, 180)
        else:
            f.prop("sofa", 32, 54, 0); f.prop("sofa", 47, 54, 0); f.prop("island", 39.5, 60, 0, "", 1.8); f.prop("chess", 32, 62); f.prop("books", 36, 67, 0, "", 7); f.glass(26, 71, 53, 71); f.glass(26, 0, 54, 0)
        f.zone(26, 0, 54, 34, "Okuma Salonu~Reading hall"); f.zone(24, 44, 56, 71, "Fuaye~Foyer")
        floors.append(f)
    white, glass = "F0EFEA", "2E5A5E"
    parts = [dict(r=[-39.5, -35.5, 39.5, -35.5, 39.5, 35.5, -39.5, 35.5], h=8.6, fl=2, c=white, st=3, cell=3.6), dict(r=[-33, -28, 33, -28, 33, 30, -33, 30], h=13, fl=3, c=white, st=3, cell=3.6)]
    bits = []
    for (a, b, c, d) in ((-39.5, -35.55, 39.5, -35.55), (39.55, -35.5, 39.55, 35.5), (39.5, 35.55, -39.5, 35.55), (-39.55, 35.5, -39.55, -35.5)):
        n = 7
        for i in range(n):
            q = lambda t: (round(a + (c - a) * t, 2), round(b + (d - b) * t, 2))
            u, v = q((i + .07) / n), q((i + .93) / n)
            if b > 0 and d > 0 and i == 3:
                continue
            bits.append(["glass", [*u, *v, .3, 7.4, 1.5, .06], glass, "D8DEDC"])
        bits.append(["canopy", [a, b, c, d, .9, 7.7, .35, 0], "8A5A40", "8A5A40"])
    # the terrace on the first roof under its slats of wood
    for i in range(12):
        bits.append(["box", [-33 + i * 6, -31.8, .3, 6.6, 12.4, 12.8], "A0673E"])
    bits += [["canopy", [7, 35.6, -7, 35.6, 4.4, 4, .45, 6.6], "F2F1EC", "9AA2A8"], ["letters", [0, 40.1, 0, 1, 5.6, 4.5], "F2F1EC", "2F6A8A", "MERKEZ KÜTÜPHANE"]]
    gates = [dict(u=0, v=35.5, n=[0, 1], w=5, fl=0, tr="MERKEZ KÜTÜPHANE", en="Central library")]
    return dict(id="kutuphane", tr="Merkez Kütüphane", en="Central library", kind="uni", lat=40.991977, lon=27.585347, turn=-28, levels=3, h=13, ring=[-39.5, -35.5, 39.5, -35.5, 39.5, 35.5, -39.5, 35.5], off=[-39.5, -35.5], w=79, d=71, base=0,
                yards=[[[-10, 35.5, 10, 35.5, 10, 46, -10, 46], "BDB6A8"]], parts=parts, bits=bits, gates=gates, lifts=lifts, floors=[f.o for f in floors])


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


# more of them: the faculty, the campus, the streets down to the sea
TALKS.update(
    anatomi=talk("Anatomi asistanı", "Anatomy assistant", ("Eldivenini tak, çantanı dışarıda bırak. İlk kural: burada herkese saygı.~Gloves on, bag outside. First rule: respect for everybody here.", "Kaç kemik var?~How many bones are there?", "Yetişkinde 206. Doğduğunda daha fazlaydı, büyürken kaynaştılar.~206 in a grown-up. You were born with more, they grew together.", "En küçüğü hangisi?~Which is the smallest?", "Üzengi, kulağının içinde. Üç milimetre ve bütün gün çalışıyor.~The stirrup, inside your ear. Three millimetres, and it works all day.")),
    kulup=talk("Kulüp başkanı", "Head of the club", ("Cumartesi köy okuluna gidiyoruz: diş fırçalama, el yıkama, bir de balon. Gelir misin?~On Saturday we visit a village school: brushing teeth, washing hands, and balloons. Will you come?", "Gelirim~I will", "Harika! Sabah sekiz, fakültenin önü. Balon sende.~Great! Eight in the morning, before the faculty. You bring the balloons.", "Bu hafta zor~Not this week", "Her ay yapıyoruz, kapı açık.~We do it every month, the door is open.")),
    gorevli=talk("Fakülte görevlisi", "Faculty porter", ("Amfiler solda, kantin sağda, laboratuvarlar bir kat aşağıda. İlk günün mü?~Lecture theatres left, canteen right, laboratories one floor down. Your first day?", "Belli oluyor mu?~Does it show?", "Haritaya bakarak yürüyen ya birinci sınıftır ya da profesör.~Whoever walks looking at a map is a first-year or a professor.", "Yok, alışığım~No, I know my way", "O zaman bana da bir çay getir kantinden.~Then bring me a tea from the canteen.")),
    donem1=talk("Dönem 1 öğrencisi", "First-year student", ("Beyaz önlük giyme töreni dün oldu. Hâlâ çıkarmadım.~The white coat ceremony was yesterday. I have not taken it off yet.", "Yakışmış~It suits you", "Annem kırk fotoğraf çekti. Kırkında da gözüm kapalı.~My mother took forty pictures. My eyes are shut in all forty.", "Dersler nasıl?~How are the lessons?", "Hücre, hücre, hücre. Rüyamda mitokondri gördüm.~Cells, cells, cells. I dreamt of mitochondria.")),
    donem1b=talk("Sınıf arkadaşı", "Classmate", ("Amfi 1'de ders on dakika sonra. Ön sıra dolmuş bile.~Lecture theatre 1 starts in ten minutes. The front row is full already.", "Arka sıra güzel~The back row is fine", "Arka sırada uyunur. Ben ortadan yanayım.~In the back row one sleeps. I am for the middle.", "Not tutar mısın?~Will you take notes?", "Tutarım, ama kahveyi sen alırsın.~I will, but the coffee is on you.")),
    bagis=talk("Kan bağışı hemşiresi", "Blood donation nurse", ("Bir ünite kan üç kişiye umut olur. On dakikanı alır.~One unit of blood can help three people. It takes ten minutes.", "Kimler verebilir?~Who can give?", "On sekiz yaşını doldurmuş, elli kilonun üstünde ve sağlıklı olanlar. Önce kısa bir muayene var.~Those over eighteen, over fifty kilos and in good health. There is a short check-up first.", "Sonra uğrarım~I will come by later", "Bekleriz. Meyve suyu bizden.~We will be here. The juice is on us.")),
    kantinci=talk("Kantinci", "Canteen keeper", ("Sınav haftası günde dört yüz çay. Normal hafta üç yüz elli.~Four hundred teas a day in exam week. Three hundred and fifty in a normal one.", "Bir tane de bana~One for me too", "Dört yüz bir. Şeker şurada.~Four hundred and one. Sugar is over there.", "Tost var mı?~Any toast?", "Kaşarlı, karışık, bir de 'komite tostu': iki kat kaşar, moral olsun diye.~Cheese, mixed, and the 'exam toast': twice the cheese, for morale.")),
    donem2=talk("Dönem 2 öğrencisi", "Second-year student", ("Komite sınavına üç gün var. Sinir sistemi beni sinir ediyor.~Three days to the exam. The nervous system gets on my nerves.", "Sor bakalım~Test me", "Beyinden kaç çift sinir çıkar? On iki. Sırasını da biliyorum... on birine kadar.~How many pairs of nerves leave the brain? Twelve. I know their order too... up to eleven.", "Mola ver~Take a break", "Lounge'da satranç var. Beş dakika, söz.~There is chess downstairs. Five minutes, I promise.")),
    uykusuz=talk("Uykusuz öğrenci", "Sleepless student", ("Sessiz çalışma salonunda uyuyakalmışım. Horlamışım. Sessiz salon olmaktan çıkmış.~I fell asleep in the silent study room. I snored. It stopped being silent.", "Olur öyle~It happens", "Biri üstüme montunu örtmüş. Bu fakülteyi seviyorum.~Somebody put a coat over me. I love this faculty.", "Eve git~Go home", "Yurt on dakika, ama yatağa yatarsam yarına kadar yokum.~The hall is ten minutes away, but once I lie down I am gone until tomorrow.")),
    hoca=talk("Öğretim üyesi", "Lecturer", ("Bir öğrenciye en önemli şeyi sordum, 'dinlemek' dedi. Yüz verdim.~I asked a student what matters most and heard 'listening'. Full marks.", "Doğru cevap mıydı?~Was that the right answer?", "Tanının çoğunu hastanın anlattığı koyar. Alet sonra gelir.~Most of a diagnosis comes from what the patient tells you. The instruments come later.", "Ofis saatiniz?~Your office hours?", "Kapım açıksa giriniz. Kapalıysa yine tıklatın.~If my door is open, come in. If it is shut, knock anyway.")),
    yemek=talk("Yemekhane kuyruğu", "Somebody in the queue", ("Kuyruk kapıya dayanmış ama hızlı yürür. Kartında para var mı?~The queue reaches the door, but it moves fast. Is there money on your card?", "Var~Yes", "O zaman tepsini kap. Çorbanın yanında ekmek iki dilim, üçüncüsü pazarlıkla.~Then grab a tray. Two slices of bread with the soup, the third is up for negotiation.", "Yok~No", "Birinci katta yüklüyorlar. Ben sıranı tutarım.~They top it up on the first floor. I will keep your place.")),
    tiyatro=talk("Tiyatro kulübü", "Theatre club", ("Bu dönem oyunumuz 'Hastalık Hastası'. Hastanenin dibinde ne oynanır ki başka?~Our play this term is 'The Imaginary Invalid'. What else would one play next to a hospital?", "Rol var mı?~Is there a part for me?", "Ağaç rolü boş. Küçümseme, en uzun sahnede duran o.~The tree is free. Do not look down on it, nobody is on stage longer.", "Seyretmeye gelirim~I will come and watch", "Konferans salonu, cuma yedi. Alkış serbest.~Conference hall, Friday at seven. Clapping is allowed.")),
    dagci=talk("Dağcılık kulübü", "Mountaineering club", ("Pazar Ganos Dağı! Yukarıdan bir yanın bağ, bir yanın Marmara.~Mount Ganos on Sunday! Vineyards on one side up there, the Marmara on the other.", "Zor mu?~Is it hard?", "Rahat yürüyüş. Zor olan sabah altıda kalkmak.~An easy walk. Getting up at six is the hard part.", "Ne getireyim?~What shall I bring?", "Su, şapka, bir de Tekirdağ peyniri. Peynir şart değil ama sevilirsin.~Water, a hat and some cheese. The cheese is not a must, but you will be loved.")),
    satranc=talk("Satranç kulübü", "Chess club", ("Bir el? Taşlar hazır, ben beyazım, sen cesursun.~A game? The pieces are set, I am white, you are brave.", "e5", "Klasik. Üçüncü hamlede pişman olursun, yedincide dost oluruz.~A classic. You will regret it on move three, and we will be friends by move seven.", "Kural bilmiyorum~I do not know the rules", "Atın L çizdiğini bil yeter. Gerisi hayat gibi.~Know that the knight moves in an L. The rest is like life.")),
    berber=talk("Berber", "Barber", ("Mezuniyet mi, mülakat mı, ayrılık mı? Saç ona göre kesilir.~Graduation, interview or break-up? The cut depends on it.", "Mezuniyet~Graduation", "Kepin altı kısa, yanlar temiz. Tebrikler şimdiden!~Short under the cap, clean at the sides. Congratulations in advance!", "Sadece uçları~Just the ends", "Herkes öyle der, sonra modele bakar.~Everybody says so, and then looks at the pictures.")),
    sergi=talk("Resim öğrencisi", "Art student", ("Bu tablonun adı 'Final Haftası'. Evet, tamamen siyah.~This painting is called 'Exam Week'. Yes, it is all black.", "Çok derin~Very deep", "Sol alt köşede küçük bir sarı nokta var. O da kantin.~There is a tiny yellow dot at the bottom left. That is the canteen.", "Satılık mı?~Is it for sale?", "Bir öğle yemeğine veririm.~For a lunch, it is yours.")),
    muzik=talk("Müzik kulübü", "Music club", ("Davulcumuz Ziraat'ten, solistimiz Tıp'tan. Provaya hastası olduğu için geç kalıyor, bahane sağlam.~Our drummer is from Agriculture, our singer from Medicine. Always late because of patients. A solid excuse.", "Ne çalıyorsunuz?~What do you play?", "Trakya havası, biraz rock. Dokuz sekizlik ritimde ikisi de olur.~Thracian tunes and some rock. In nine-eight time both work.", "Dinleyebilir miyim?~May I listen?", "Kapı açık, ayağını yere vurmamaya çalış. Çalışamazsın.~The door is open. Try not to tap your foot. You will fail.")),
    kutup=talk("Kütüphaneci", "Librarian", ("Fısıltıyla konuşuyorsun, teşekkür ederim. Çoğu bağırarak fısıldıyor.~You whisper, thank you. Most people whisper at the top of their voice.", "Tıp kitapları nerede?~Where are the medical books?", "Zemin kat, soldaki ilk salon. Anatomi atlası hep dışarıda, sıraya yazayım mı?~Ground floor, first hall on the left. The anatomy atlas is always out, shall I put you on the list?", "Kaçta kapanıyor?~When do you close?", "Sınav zamanı geç kapanırız. Çünkü siz geç çalışırsınız.~Late in exam time. Because you study late.")),
    takas=talk("Kitap takası", "Book swap", ("Bir kitap bırak, bir kitap al. Para yok, not bırakmak serbest.~Leave a book, take a book. No money, but you may leave a note in it.", "Ne önerirsin?~What do you suggest?", "Kenarına notlar alınmış bir roman. İki hikâye birden okursun.~A novel with notes in its margins. You get two stories in one.", "Yanımda yok~I have none with me", "Al götür, ötekini sonra getirirsin. Güveniyoruz.~Take it, bring yours later. We trust you.")),
    final=talk("Finale çalışan biri", "Studying for the finals", ("Şşt. Yarın final. Altı kahve, bir umut.~Shh. The final is tomorrow. Six coffees, one hope.", "Başarılar~Good luck", "Sağ ol. Sen de uyu, ben uyuyamıyorum bari sen uyu.~Thanks. Go and sleep. If I cannot, at least you should.")),
    # out of doors
    rehber=talk("Üst sınıftan biri", "An older student", ("Yeni misin? Kampüs yokuştur ama her yokuşun sonunda deniz görünür.~New here? The campus is all slopes, but there is a view of the sea at the end of each.", "Nereden başlayayım?~Where do I start?", "Sosyal Yaşam'da ye, kütüphanede ısın, akşam Değirmenaltı'na in. Bütün eğitim bu.~Eat at the social centre, warm up in the library, go down to Değirmenaltı at night. That is the whole curriculum.", "Hastane ne tarafta?~Which way is the hospital?", "Tıp Fakültesi'nin arkası, cam bina. Uzaktan görürsün.~Behind the Faculty of Medicine, the glass building. You can see it from afar.")),
    mola=talk("Ders arasındaki öğrenci", "Student between lessons", ("On dakika ara. Sekizi kahve kuyruğunda geçti.~A ten-minute break. Eight of them went in the coffee queue.", "Değdi mi?~Was it worth it?", "Kahve soğuk, güneş sıcak. Ortalaması iyi.~The coffee is cold, the sun is warm. On average it is fine.", "Sonraki ders ne?~What is next?", "Biyoistatistik. O yüzden güneşi depoluyorum.~Biostatistics. That is why I am storing sunlight.")),
    simitci=talk("Simitçi", "Simit seller", ("Taze simit! Sabah altıdan beri buradayım, ilk ders kaçan bana uğrar.~Fresh simit! Here since six. Whoever misses the first lesson comes to me.", "Bir simit~One simit", "Susamı bol olandan seçtim. Afiyet olsun!~I picked the one with the most sesame. Enjoy!", "İşler nasıl?~How is business?", "Vizede iyi, tatilde martılara çalışıyorum.~Good at exam time. In the holidays I work for the seagulls.")),
    durak=talk("Durakta bekleyen", "At the bus stop", ("Minibüs az önce geçti. Hep az önce geçer.~The minibus has just left. It always has.", "Yürüyelim mi?~Shall we walk?", "Değirmenaltı aşağı doğru, yirmi dakika. Dönüşü sorma.~Değirmenaltı is downhill, twenty minutes. Do not ask about the way back.", "Bekleyelim~Let us wait", "En iyisi. Zaten beklerken arkadaş oluyor insan.~Best thing to do. One makes friends while waiting.")),
    taksici=talk("Hastane taksicisi", "Hospital taxi driver", ("Yirmi yılda bu kapıdan iki çeşit yolcu aldım: üzgün giden, bebekle çıkan.~In twenty years I have picked up two kinds of passengers here: the sad, and those with a baby.", "Hangisi çok?~Which are more?", "Bebekler. Yavaş kullan derler, zaten yavaş kullanırım.~The babies. They tell me to drive slowly. I already do.")),
    ziyaretci=talk("Ziyaretçi", "Visitor", ("Elimde çiçek, kapıda bekliyorum. Ziyaret bir buçukta başlıyormuş.~I have flowers and I am waiting at the door. Visiting starts at half past one, they say.", "Az kaldı~Not long now", "Dedem çiçek değil köfte istemişti. Söylemeyin.~Grandfather asked for köfte, not flowers. Do not tell.", "Çiçek güzelmiş~Lovely flowers", "Bahçeden. Annem seçti.~From the garden. My mother chose them.")),
    ambulans=talk("Ambulans görevlisi", "Ambulance crew", ("Nöbetin en iyi anı bu: motor sıcak, siren susmuş, herkes iyi.~The best moment of the shift: engine warm, siren silent, everybody well.", "Yol açılıyor mu?~Do people make way?", "Çoğu açıyor. Fermuar gibi sağa ve sola çekilin, ortası bizim.~Most do. Move right and left like a zip, the middle is ours.", "Numara 112 mi?~Is it 112?", "112. Önce adresi söyleyin, sonra ne olduğunu.~112. Say the address first, then what happened.")),
    gitarci=talk("Çimlerde gitar çalan", "Guitar on the grass", ("Üç akor biliyorum, hepsi hüzünlü. Manzara yüzünden.~I know three chords, all of them sad. It is the view.", "Bir parça çal~Play something", "Bu yeni: 'Yurt Çamaşırhanesinde Kayıp Çorap'.~A new one: 'The Sock Lost in the Laundry'.", "Kulübe gelsene~Join the club", "Orada dördüncü akoru soruyorlar.~They ask for a fourth chord there.")),
    yurt=talk("Yurtta kalan biri", "Living in the hall", ("Dört kişilik oda, bir su ısıtıcı, sınırsız sohbet.~A room for four, one kettle, talk without end.", "Rahat mı?~Is it comfortable?", "Yatak sert, arkadaşlık yumuşak.~The bed is hard, the friendship is soft.", "Akşam ne var?~What is on tonight?", "Kantinde maç, bahçede çekirdek.~The match in the canteen, sunflower seeds in the garden.")),
    sporcu=talk("Koşan biri", "A runner", ("Pist, kampüs, orman: beş kilometre. Yokuşlar bedava.~Track, campus, wood: five kilometres. The slopes are free.", "Her gün mü?~Every day?", "Derslerden kaçtığım her gün. Yani her gün.~Every day I run from my lessons. So yes.", "Kolay gelsin~Keep it up", "Sağ ol! Durursam başlayamam, hadi görüşürüz!~Thanks! If I stop I will not start again. See you!")),
    midyeci=talk("Midyeci", "Mussel seller", ("Midye dolma, limonu bol! Beşten sonra saymayı bırakırsın.~Stuffed mussels, plenty of lemon! After five you stop counting.", "Beş tane~Five, please", "Beş tane diyene ben on koyarım, geri veren olmadı.~I give ten to whoever asks for five. Nobody has returned any.", "Kaça kadar açıksın?~How late are you open?", "Son öğrenci eve gidene kadar. Yani sabah.~Until the last student goes home. So, morning.")),
    cayci=talk("Çay bahçesi garsonu", "Tea garden waiter", ("Deniz kenarı doldu, ama arka masa da deniz görür, biraz eğilirsen.~The front row is full, but the back tables see the sea too, if you lean.", "Bir çay~A tea", "İnce belli mi, fincan mı? Doğru cevap ince belli.~A tulip glass or a cup? The right answer is the glass.", "Oralet var mı?~Any orange oralet?", "Var! Sekiz yaşında mısın, kırk mı? İkisi içer.~There is! Are you eight or forty? Only those two drink it.")),
    kurye=talk("Kurye", "Courier", ("Üç sipariş yurda, bir tane aciledir. Acil dediğim lahmacun.~Three orders for the hall, one emergency. By emergency I mean lahmacun.", "Dikkatli sür~Ride safely", "Kask kafada, sos kutuda. Eyvallah.~Helmet on the head, sauce in the box. Thanks.")),
    evark=talk("Ev arkadaşı arayan", "Looking for a flatmate", ("Sahile iki sokak, üç artı bir, kombi yeni. Tek şart: bulaşık günü kaçmak yok.~Two streets from the shore, three rooms, new boiler. One condition: no fleeing on dishwashing day.", "Kaç kişisiniz?~How many are you?", "İki kişi, bir kedi. Kira kediden de alınıyor, gölgeden ödüyor.~Two people and a cat. The cat pays its rent in shade.", "Düşüneyim~Let me think", "Balkonu görmeden karar verme.~Do not decide before you have seen the balcony.")),
    esnaf=talk("Dükkân sahibi", "Shopkeeper", ("Eylülde cadde dolar, haziranda sessizleşir. Biz mevsimi sizden anlarız.~The street fills in September and goes quiet in June. We tell the seasons by you students.", "Eskiden nasıldı?~What was it like before?", "Burası bağdı, yazlıktı. Sonra üniversite geldi, ışıklar sönmez oldu.~Vineyards and summer houses. Then came the university, and the lights stopped going out.", "Hayırlı işler~Good business to you", "Eksik olma. Çayın demli mi olsun?~Bless you. Strong tea?")),
    balikci=talk("Balıkçı", "Fisherman", ("Lodos varsa çay içerim, poyraz varsa ağ örerim, sakinse denizdeyim.~South wind, I drink tea. North-east wind, I mend nets. When it is calm, I am at sea.", "Bugün?~And today?", "Bugün üçü birden. Marmara kararsız.~All three. The Marmara cannot decide.", "Ne çıkıyor?~What is biting?", "Mevsimi neyse o. İstavrit küstürmez.~Whatever is in season. Horse mackerel never lets you down.")),
    sahil=talk("Sahilde oturan biri", "Somebody by the sea", ("Karşısı Marmara Adası. Hava açıksa seçersin.~That is Marmara Island over there. You can make it out on a clear day.", "Güzelmiş~Beautiful", "Sınavdan kaldığım gün de buradaydım, geçtiğim gün de. Deniz ikisinde de aynıydı.~I sat here the day I failed and the day I passed. The sea was the same.")),
    gececi=talk("Gece çıkan biri", "Out at night", ("Nöbetten çıktım, uykum kaçtı. Çorbacı açık mıdır?~I came off my shift and cannot sleep. Is the soup place open?", "Hep açık~Always", "Mercimek mi, işkembe mi? Gece üçte bu ciddi bir soru.~Lentil or tripe? At three in the morning that is a serious question.")),
    sofor=talk("Minibüs şoförü", "Minibus driver", ("Kampüs, hastane, Değirmenaltı! Ayakta kalan ilerlesin!~Campus, hospital, Değirmenaltı! Move along inside!", "Bir kişi~One, please", "Uzat bakalım. Üstünü arkadan gönderiyorum.~Pass it forward. Your change is on its way back.", "Ne zaman kalkar?~When do you leave?", "Dolunca. Yani şimdi, yani birazdan.~When it is full. That is now. That is soon.")))

K = 110540.0


def kx(lat):
    return 111320.0 * math.cos(math.radians(lat))


class Out:
    """What stands out of doors and who is there, told in metres of whatever is near by."""
    def __init__(self):
        self.things, self.people = [], []

    def thing(self, kind, lat, lon, head=0, text="", a=0, c=""):
        self.things.append([kind, round(lat, 6), round(lon, 6), round(head % 360), text, a, c])

    def man(self, lat, lon, head, talk="", job=0, pose=0, a=0, b=24):
        self.people.append([round(lat, 6), round(lon, 6), round(head % 360), pose, job, talk, a, b])

    def by(self, h, u, v, nx, ny):
        """A spot of a house's own plan and the way something looks there."""
        t = math.radians(h["turn"])
        x, y = math.cos(t) * u - math.sin(t) * v, math.sin(t) * u + math.cos(t) * v
        dx, dy = math.cos(t) * nx - math.sin(t) * ny, math.sin(t) * nx + math.cos(t) * ny
        return h["lat"] + y / K, h["lon"] + x / kx(h["lat"]), math.degrees(math.atan2(dx, dy))

    def at(self, h, kind, u, v, nx=0, ny=-1, text="", a=0, c=""):
        self.thing(kind, *self.by(h, u, v, nx, ny), text, a, c)

    def who(self, h, u, v, nx, ny, talk="", job=0, pose=0, a=0, b=24):
        la, lo, d = self.by(h, u, v, nx, ny)
        self.man(la, lo, d, talk, job, pose, a, b)

    def group(self, la, lo, n, talk="", jobs=(0,), a=8, b=19, r=.75, seed=1, pose=3):
        """Some who stand together and talk; the first of them can be spoken to."""
        for i in range(n):
            t = 2 * math.pi * i / n + seed
            self.man(la + math.cos(t) * r / K, lo + math.sin(t) * r / kx(la), math.degrees(t) + 180, talk if i == 0 else "", jobs[i % len(jobs)], pose if jobs[i % len(jobs)] % 100 not in (40, 14) else 0, a, b)


class Line:
    """A street as a line; spots along it at so many metres, so many to its right."""
    def __init__(self, *p):
        self.p = [(p[i], p[i + 1]) for i in range(0, len(p), 2)]
        self.l = [math.hypot((b[0] - a[0]) * K, (b[1] - a[1]) * kx(a[0])) for a, b in zip(self.p, self.p[1:])]

    def at(self, s, side):
        for (a, b), l in zip(zip(self.p, self.p[1:]), self.l):
            if s <= l or (a, b) == (self.p[-2], self.p[-1]):
                t = s / l
                dx, dy = (b[1] - a[1]) * kx(a[0]) / l, (b[0] - a[0]) * K / l
                x, y = dy * side, -dx * side
                return a[0] + (b[0] - a[0]) * t + y / K, a[1] + (b[1] - a[1]) * t + x / kx(a[0]), math.degrees(math.atan2(-dy * (1 if side > 0 else -1), dx * (1 if side > 0 else -1)))
            s -= l


def grounds(o, hos, tip, sos, kut):
    """The campus between the houses."""
    red, blue, green = "7A1E2A", "1F5FAE", "2F7A66"
    # ---- before the hospital
    o.at(hos, "totem", -40, 92, 0, 1, "NKÜ HASTANESİ|Poliklinikler|Acil Servis", 1.9, "1E4E9E"); o.at(hos, "shelter", 24, 98, 0, 1, "HASTANE"); o.at(hos, "kiosk", 20, 88, 0, 1, "ÇİÇEK", 0, red); o.at(hos, "cart", 9, 96, 0, 1)
    # in the bend of the bay for those who are driven up: a garden with a fountain, the three letters, flags
    o.at(hos, "fountain", -14.5, 96.4); o.at(hos, "name", -14.5, 93.9, 0, -1, "NKÜ", 3.2, "1E4E9E"); o.at(hos, "flags", -14.5, 99, 0, 1, "", 3)
    for u in (-24.5, -20, -9, -4.5):
        o.at(hos, "planter", u, 94.6, 0, 1, "", 2.6); o.at(hos, "tree", u + 1.4, 97.8, 0, 1, "", 18)
    for u in (-23, -6):
        o.at(hos, "bench", u, 96.4, 0, -1)
    for u in (-37, 8.5):
        o.at(hos, "planter", u, 84.6, 0, 1, "", 2.4)
    o.at(hos, "bollards", -34, 87.4, 0, 1, "", 4); o.at(hos, "bollards", 5, 87.4, 0, 1, "", 4)
    o.at(hos, "bench", -33, 83, 0, 1); o.at(hos, "bench", 4, 83, 0, 1); o.at(hos, "bicycles", 11, 80, 0, 1, "", 4)
    o.at(hos, "bin", -30, 84, 0, 1); o.at(hos, "lamp", -40, 92); o.at(hos, "lamp", 11, 92); o.at(hos, "terrace", 17, 80, 0, 1, "shade", 3, "3E8C7E")
    o.who(hos, 9.6, 97.4, 0, 1, "simitci", 21, 0, 6, 17); o.who(hos, -27, 85.4, 0, 1, "ziyaretci", 0, 0, 9, 20); o.who(hos, 24.6, 97.6, 0, 1, "durak", 8, 0, 6, 23); o.who(hos, 17, 99, -1, 0, "taksici", 0, 3, 0, 24); o.who(hos, -20, 85.6, 0, 1, "", 7, 3, 8, 22); o.who(hos, -8, 85.8, 0, 1, "", 2, 3, 7, 21)
    la, lo, _ = o.by(hos, 0, 84.8, 0, 1); o.group(la, lo, 3, "", (100, 100, 0), 8, 18)
    # the way in for cars from the avenue, and signs to the car parks
    o.at(hos, "gate", -30.8, 112, 0, 1, "NAMIK KEMAL ÜNİVERSİTESİ HASTANESİ", 5.4, "1E4E9E"); o.at(hos, "totem", -44, 105.4, 0, 1, "OTOPARK|Poliklinikler|Acil Servis", 1.8, "2F6EA5"); o.at(hos, "totem", 97, 84, -1, 0, "OTOPARK|Acil Servis", 1.6, "2F6EA5")
    # the emergency ward: a board, posts, the crew between two calls
    o.at(hos, "totem", 82, -26, 1, 0, "ACİL|Ambulans|Çocuk Acil", 1.7, "C4161C"); o.at(hos, "bollards", 80, 10, 1, 0, "", 5); o.at(hos, "bench", 74.5, 12, 1, 0); o.at(hos, "bench", 74.5, -22, 1, 0); o.at(hos, "bin", 74.5, 14.4, 1, 0)
    o.at(hos, "ambulance", 80, -7, 0, 1); o.at(hos, "ambulance", 85, 2, 0, 1); o.who(hos, 77.4, -4, 0, 1, "ambulans", 0, 3); o.who(hos, 77.6, -2.6, 0, -1, "", 0, 3); o.who(hos, 75, 9.4, 1, 0, "gececi", 100, 0, 0, 7)
    # the garden of the wards
    for u, v, k in ((-50, 24, "gazebo"), (-46, 34, "bench"), (-56, 34, "bench"), (-44, 26, "fountain"), (-60, 28, "tree")):
        o.at(hos, k, u, v, 0, -1, "", 13 if k == "tree" else 0)
    # ---- the faculty of medicine
    o.at(tip, "totem", 38, 8, 1, 0, "TIP FAKÜLTESİ|Morfoloji Binası|Hastane 300 m", 2, red); o.at(tip, "totem", -7, -53, 0, -1, "TIP FAKÜLTESİ|Ana giriş doğuda", 1.8, red); o.at(tip, "flags", 36, -11, 1, 0, "", 3); o.at(tip, "poster", 20, -50, 0, -1); o.at(tip, "bin", 16.5, -46.4, 0, -1); o.at(tip, "kiosk", -13, -51, 0, -1, "KAHVE", 0, "5A3A2A")
    for u in (-2, 20):
        o.at(tip, "planter", u, -47, 0, -1, "", 2.6); o.at(tip, "bench", u, -50.4, 0, -1)
    for i in range(9):
        o.at(tip, "tree", -36 + i * 9.6, -60, 0, -1, "", 18 if i % 3 else 14)
    for i in range(5):
        o.at(tip, "tree", -14 + i * 11 + (9 if i > 1 else 0), -48.5, 0, -1, "", 9)
    o.at(tip, "terrace", -13, -47.6, 0, -1, "shade", 3, "8A2A3A"); o.at(tip, "shelter", 40, -58, 0, -1, "TIP FAKÜLTESİ")
    # the square before the entrance
    for v in (-6.4, 7):
        o.at(tip, "bench", 22, v, 1, 0); o.at(tip, "planter", 27, v, 0, 1, "", 2.6); o.at(tip, "bench", 32, v, 1, 0); o.at(tip, "tree", 38, v, 0, 1, "", 14)
    o.at(tip, "bicycles", 24, 10.4, 0, 1); o.at(tip, "bin", 20.6, 4, 1, 0); o.at(tip, "terrace", 26, 8, 0, 1, "shade", 3, "A9B21C"); o.at(tip, "club", 33, 1, 1, 0, "TIP ÖĞRENCİLERİ", 0, "1F5FAE"); o.at(tip, "lamp", 20, -6.6); o.at(tip, "lamp", 36, 6)
    la, lo, _ = o.by(tip, 23, -2, 0, 1); o.group(la, lo, 5, "donem1", (100, 108, 100, 0, 106), 8, 19, .9); la, lo, _ = o.by(tip, 29, 4, 0, 1); o.group(la, lo, 3, "mola", (106, 100, 8), 9, 21); o.who(tip, 31.6, 1.4, -1, 0, "kulup", 100, 3, 9, 18)
    # the garden between the blocks, and birches with flowers under them in the sunken court
    for u, v, k, a in ((-31, -3, "tree", 16), (-22.5, -4, "tree", 16), (-28, 1, "picnic", 0), (-36, -5, "picnic", 0), (-42, 1, "tree", 17), (-50, -4, "tree", 17), (-46, 4, "bench", 0), (-15.5, -5, "tree", 16), (-10.5, 2.4, "tree", 16), (-6, -5.4, "tree", 16), (-1.6, 1.6, "tree", 16), (-13, -.6, "planter", 2.6), (-8, -2.4, "planter", 2.6), (-3.4, -1.6, "planter", 2.6), (-20, 3, "hedge", 4), (-20, -5, "hedge", 4)):
        o.at(tip, k, u, v, 0, 1, "", a)
    # flowers before the birch walls, the twin's own way in, the car park to the north
    for u, v in ((20.6, 14), (20.6, 26), (-28, 40), (-12, 40), (8, 40), (37, -20), (37, -32)):
        o.at(tip, "planter", u, v, *((1, 0) if u > 18.9 else (0, 1)), "", 2.8)
    for u in (-57, -42, -33):
        o.at(tip, "planter", u, -46, 0, -1, "", 2.6)
    for u in (-55.5, -43.5):
        o.at(tip, "bench", u, -47.6, 0, -1); o.at(tip, "tree", u - 1.5, -49.6, 0, -1, "", 16)
    o.at(tip, "totem", -56, -51.6, 0, -1, "SAĞLIK BİLİMLERİ FAKÜLTESİ|Hemşirelik|Beslenme ve Diyetetik|Acil Yardım ve Afet Yönetimi", 2.1, "2F6A5A"); o.at(tip, "totem", -30, 58.4, 0, 1, "OTOPARK|Tıp Fakültesi", 1.6, "2F6EA5")
    la, lo, _ = o.by(tip, -46, -51, 0, 1); o.group(la, lo, 4, "", (102, 107, 100, 8), 8, 18, .8)
    for (u, v, n, t, j, a, b) in ((3, -51, 3, "", (100, 108, 0), 8, 18), (-24, -5, 5, "rehber", (40, 40, 40, 14, 40), 10, 19), (-44, 34, 3, "", (100, 107, 100), 8, 18)):
        la, lo, _ = o.by(tip, u, v, 0, 1); o.group(la, lo, n, t, j, a, b, 1.2 if 40 in j else .75)
    o.who(tip, -12.6, -53, 0, 1, "", 6, 0, 8, 17); o.who(tip, 40.8, -58.6, 0, -1, "durak", 8, 0, 7, 22)
    # ---- between the social centre, the library and the rector's house
    o.at(sos, "fountain", -10, 60, 0, 1); o.at(sos, "flags", -38, 46, 0, 1, "", 4); o.at(sos, "totem", 18, 52, 0, 1, "SOSYAL YAŞAM MERKEZİ|Yemekhane|Şenlik Salonu  -1|Kulüpler", 2.1, "D0702E")
    for i, (t, c) in enumerate((("TİYATRO", "8A2A3A"), ("DAĞCILIK", "2F7A4A"), ("FOTOĞRAF", "3A3F45"), ("SATRANÇ", "5A4632"), ("MÜZİK", "6A3A8A"), ("TIP ÖĞRENCİLERİ", "1F5FAE"), ("HAYVAN DOSTLARI", "C06A2A"))):
        o.at(sos, "club", -36 + i * 7.4, 70, 0, -1, t, 0, c); o.who(sos, -35.4 + i * 7.4, 71, 0, -1, ("tiyatro", "dagci", "", "satranc", "muzik", "kulup", "")[i], 0, 3, 10, 18)
        la, lo, _ = o.by(sos, -36 + i * 7.4, 67.6, 0, 1); o.man(la, lo, o.by(sos, 0, 0, 0, 1)[2], "", (8, 0, 16, 1, 6, 108, 2)[i], 3, 10, 18)
    for u in (-30, -20, 0, 10):
        o.at(sos, "bench", u, 54, 0, 1); o.at(sos, "planter", u + 4, 52, 0, 1, "", 2.2)
    o.at(sos, "terrace", -26, 46, 0, 1, "shade", 3, "D0702E"); o.at(sos, "terrace", 8, 46, 0, 1, "shade", 3, "2F7A66"); o.at(sos, "cart", -4, 56, 0, 1); o.at(sos, "bin", 2, 52, 0, 1); o.at(sos, "poster", -34, 52, 0, 1); o.at(sos, "bicycles", 24, 42, 0, 1)
    la, lo, _ = o.by(sos, -14, 53, 0, 1); o.group(la, lo, 4, "rehber", (8, 6, 0, 2), 9, 21, .8, 2); la, lo, _ = o.by(sos, 4, 60, 0, 1); o.group(la, lo, 5, "gitarci", (14, 40, 40, 40, 40), 11, 22, 1.4, .4)
    o.who(sos, -3.4, 57.2, 0, 1, "simitci", 21, 0, 7, 18)
    for i in range(8):
        o.at(sos, "tree", -48 + i * 13, 76, 0, 1, "", (14, 9, 18, 14)[i % 4]); o.at(sos, "lamp", -42 + i * 13, 50 if i % 2 else 78)
    for i in range(6):
        o.at(kut, "tree", 44, -30 + i * 12, 1, 0, "", 9); o.at(sos, "tree", -26 + i * 11, -60, 0, -1, "", 9)
    for u in (-9, 9):
        o.at(kut, "bench", u, 43, 0, 1); o.at(kut, "planter", u * 1.6, 40, 0, 1, "", 2.4)
    o.at(kut, "totem", -16, 47, 0, 1, "MERKEZ KÜTÜPHANE|Kitap Kafe|Okuma Salonları", 1.9, "2F6A8A"); la, lo, _ = o.by(kut, 5, 47, 0, 1); o.group(la, lo, 3, "final", (15, 8, 6), 8, 24)
    # the rector's square and the letters over the road
    for d in range(3):
        o.thing("bench", 40.99395 + d * .00006, 27.58835 - d * .00012, 300)
    o.thing("flags", 40.99405, 27.58862, 330, "", 5); o.thing("name", 40.99448, 27.58882, 30, "NKÜ", 5, red); o.thing("shelter", 40.99368, 27.58792, 120, "REKTÖRLÜK"); o.man(40.99366, 27.58786, 120, "durak", 8, 0, 7, 22)
    # the green by the faculty of letters
    for la, lo, k, a in ((40.99475, 27.5861, "gazebo", 0), (40.99462, 27.58585, "picnic", 0), (40.9948, 27.5864, "picnic", 0), (40.9945, 27.5863, "bench", 0), (40.99485, 27.5858, "bench", 0), (40.9946, 27.5867, "tree", 14), (40.9949, 27.5862, "tree", 16), (40.9944, 27.5859, "tree", 16), (40.99435, 27.5865, "tree", 14)):
        o.thing(k, la, lo, 200, "", a)
    o.group(40.99468, 27.58628, 6, "gitarci", (14, 40, 40, 40, 40, 40), 10, 22, 1.6, .2); o.group(40.99455, 27.58605, 4, "mola", (40, 40, 40, 40), 10, 19, 1.1, 1); o.man(40.99492, 27.58565, 90, "sporcu", 0, 0, 7, 10); o.man(40.9948, 27.58605, 200, "", 41, 0, 11, 19)
    # the students' halls
    o.thing("shelter", 40.99572, 27.58165, 150, "KYK YURDU"); o.thing("kiosk", 40.99565, 27.5823, 180, "BÜFE", 0, green); o.thing("terrace", 40.99562, 27.5826, 180, "shade", 4, "2F6EA5"); o.group(40.99558, 27.58245, 4, "yurt", (0, 6, 7, 2), 12, 24); o.man(40.9957, 27.58158, 150, "durak", 8, 0, 6, 24)
    # the poet's square, the crossing of the faculties
    o.group(40.99265, 27.58245, 4, "rehber", (8, 0, 15, 6), 9, 20); o.thing("stall", 40.99278, 27.5829, 250, "", 0); o.thing("poster", 40.9928, 27.5826, 230); o.thing("cart", 40.99292, 27.58225, 200)
    for i in range(10):
        o.thing("tree", 40.9930 + i * .00022, 27.58195 - i * .000095, 0, "", 14 if i % 2 else 18)
    # the wood of the town south of the campus
    for i in range(4):
        o.thing("picnic", 40.9908 + i * .00012, 27.5862 + i * .0006, 40 * i); o.group(40.99072 + i * .00012, 27.5864 + i * .0006, 3, "", (40, 40, 40), 11, 19, 1)
    # the way in from the boulevard
    o.thing("shelter", 40.99082, 27.57868, 150, "NAMIK KEMAL ÜNİVERSİTESİ"); o.thing("shelter", 40.9906, 27.57892, 330, "NAMIK KEMAL ÜNİVERSİTESİ"); o.thing("cart", 40.99088, 27.57905, 150); o.group(40.99084, 27.5788, 4, "durak", (8, 7, 0, 2), 7, 23); o.man(40.99062, 27.579, 330, "sofor", 0, 3, 7, 23)
    o.thing("totem", 40.99045, 27.5782, 240, "DEĞİRMENALTI|Sahil 800 m|Çarşı 100 m", 1.9, "2A6A86")
    for i in range(7):
        o.thing("tree", 40.9910 + i * .0002, 27.5796 + i * .00027, 0, "", 18 if i % 2 else 9); o.thing("lamp", 40.9909 + i * .00021, 27.57975 + i * .00028)


def quarter(o):
    """Değirmenaltı: the main street down to the sea and the shore."""
    main = Line(40.98972, 27.57725, 40.9885, 27.57783, 40.98571, 27.57972, 40.98468, 27.58004)
    def T(kind, s, side, text="", a=0, c="", turn=0):
        la, lo, d = main.at(s, side); o.thing(kind, la, lo, d + 180 + turn, text, a, c)
    def P(s, side, talk="", job=0, pose=0, a=8, b=24, turn=0):
        la, lo, d = main.at(s, side); o.man(la, lo, d + 180 + turn, talk, job, pose, a, b)
    # the bazaar's end: mopeds, awnings, somebody always waiting for an order
    T("courier", 34, -8, "", 4); T("courier", 62, -8, "", 3); P(38, -9.4, "kurye", 9, 0, 11, 24); T("menu", 48, -8.6, "KEBAP|Dürüm|Lahmacun|Ayran"); T("terrace", 74, -9, "shade", 3, "B8302A"); T("shelter", 88, 7.6, "DEĞİRMENALTI"); P(90, 8.4, "durak", 8, 0, 6, 24)
    # the upper half: dark red plums, old lamps, green before the cafés
    for i in range(14):
        s = 150 + i * 13
        T("tree", s, 6.6 if i % 2 else -6.6, "", 18)
        if i % 3 == 0:
            T("lamp", s + 5, -6.4); T("bench", s + 8, 6.8)
        if i % 3 == 1:
            T("planter", s + 5, -8.4, "", 2.8); T("bollards", s + 6, 6, "", 4)
        if i % 4 == 2:
            T("terrace", s + 4, 9, "", 2, ("3A3F45", "7A5A3A", "2F4A3E")[i // 4 % 3]); T("menu", s + 8, 8, ("KAHVALTI|Serpme|Menemen|Çay", "KAHVE|Latte|Türk kahvesi", "DÜRÜM|Tavuk|Et|Ayran")[i // 4 % 3])
    T("courier", 196, 5.6, "", 4); T("courier", 262, 5.6, "", 3); P(206, 7.4, "esnaf", 18, 0, 9, 22); P(232, -8.6, "kurye", 9, 0, 11, 24); T("fridge", 246, -9); T("veranda", 286, -10.4, "OYUN KAFE", 7, "3A3F45")
    la, lo, _ = main.at(222, 7.8); o.group(la, lo, 3, "evark", (0, 15, 6), 10, 23)
    # the lower half: planes in rings of white stone, green chairs under them, rooms of glass on the pavement
    for i in range(7):
        s = 344 + i * 21
        T("plane", s, -7.6); T("bench", s + 8, -7)
        T("terrace", s + 10, -10.4, "", 3, ("2F7A4A", "3E8C5A", "8A5A2A")[i % 3])
        if i % 2 == 0:
            T("veranda", s + 6, 9.6, ("KAMPÜS KAFE", "NARGİLE & KAHVE", "ÇORBACI", "TATLICI")[i // 2], 7, ("C4262A", "2F5D8A", "A0522A", "7A3A6A")[i // 2])
        else:
            T("tree", s + 6, 6.8, "", 18); T("lamp", s + 9, 6.6)
    P(372, -9, "cayci", 17, 0, 9, 24); P(402, 7.4, "evark", 15, 0, 10, 23); P(420, -9, "gececi", 100, 0, 0, 5)
    for s, t, a, b in ((352, "mola", 12, 24), (394, "", 16, 24), (436, "", 18, 24)):
        la, lo, _ = main.at(s, -9.6); o.group(la, lo, 4, t, (0, 6, 7, 0), a, b, .8, s)
    # the last stretch belongs to those on foot: awnings, coolers, mussels, lamps on a line
    for i in range(6):
        s = 492 + i * 15
        T("terrace", s, 5.4, "shade", 2, ("C4262A", "E8D8B0", "C4262A")[i % 3]); T("terrace", s + 7, -5.4, "shade", 2, ("E0A030", "C4262A")[i % 2])
        T("bollards", s + 4, 3.4, "", 3)
        if i % 2 == 0:
            T("fridge", s + 5, 7.2); T("menu", s + 8, -4, ("BÜFE 7/24|Tost|Kumru|Ayran", "MİDYE|Dolma|Tava", "DONDURMA|2 top")[i // 2])
        else:
            T("lights", s, 0, "", 12, "", 90)
    T("stall", 520, -6); P(520.6, -7.2, "midyeci", 21, 0, 15, 24); P(520.6, -7.2, "midyeci", 21, 0, 0, 3); P(552, 4.2, "", 14, 0, 18, 24); P(554, 2.8, "", 39, 0, 18, 24); P(550, 2.6, "", 39, 0, 18, 24)
    la, lo, _ = main.at(560, -3.6); o.group(la, lo, 5, "sahil", (6, 0, 7, 2, 0), 17, 24, .9); la, lo, _ = main.at(505, 2); o.group(la, lo, 4, "", (0, 6, 0, 15), 19, 24, .8, 3)
    # where the street meets the sea: blue shades, tea, boats
    o.thing("terrace", 40.98470, 27.58022, 190, "shade", 4, "2F6EC0"); o.thing("terrace", 40.98466, 27.57985, 180, "shade", 4, "2F6EC0"); o.thing("lights", 40.98464, 27.57990, 180, "", 24); o.man(40.98472, 27.58000, 180, "cayci", 17, 0, 9, 24); o.man(40.98462, 27.58015, 180, "balikci", 29, 0, 5, 20)
    for i in range(5):
        o.thing("bench", 40.98476 + abs(i - 2) * .00001, 27.5790 - i * .00016, 180); o.thing("lamp", 40.98479, 27.57892 - i * .00016)
    # the garden restaurant on Villa street: white cloths, planes, lamps on lines
    for i in range(3):
        o.thing("terrace", 40.98480 - i * .000035, 27.57765 - i * .00003, 180, "white", 5, "E9E4D8"); o.thing("tree", 40.98482, 27.57795 - i * .00022, 0, "", 14)
    o.thing("lights", 40.98478, 27.57762, 180, "", 18); o.thing("lights", 40.98474, 27.57758, 180, "", 18); o.man(40.98477, 27.57785, 200, "cayci", 17, 0, 12, 24)
    # the public beach beside the mouth of the brook
    o.thing("totem", 40.98492, 27.57672, 160, "DEĞİRMENALTI|HALK PLAJI", 1.8, "2A7A9A"); o.thing("beach", 40.98462, 27.57640, 180, "", 6, "2F8AC0"); o.thing("beach", 40.98456, 27.57638, 180, "", 6, "E0A030"); o.thing("fridge", 40.98482, 27.57655, 180); o.thing("kiosk", 40.98486, 27.57630, 180, "PLAJ BÜFE", 0, "2F8AC0")
    o.group(40.98470, 27.57615, 5, "sahil", (40, 40, 40, 14, 40), 10, 23, 1.3); o.man(40.98466, 27.57670, 200, "", 41, 0, 11, 20)
    # the brook, the taxi rank, the square before the market
    o.thing("bench", 40.98650, 27.57545, 90); o.thing("tree", 40.98665, 27.57550, 0, "", 12); o.thing("tree", 40.98690, 27.57535, 0, "", 12); o.group(40.98658, 27.57590, 4, "", (41, 0, 0, 40), 11, 20); o.man(40.98905, 27.57712, 120, "taksici", 0, 3, 0, 24); o.group(40.98855, 27.57680, 3, "esnaf", (1, 0, 2), 9, 22)


def lesson(title, board, says):
    a, _, b = title.partition("~")
    return dict(tr=a, en=b, board=board, says=says)


LESSONS = [
    lesson("Kanın yolculuğu~The journey of the blood", ["Sağ kalp: akciğere~Right heart: to the lungs", "Sol kalp: bütün vücuda~Left heart: to the whole body", "Dakikada yaklaşık 5 litre~About 5 litres a minute"], ["Kalp aslında yan yana iki pompadır.~The heart is really two pumps side by side.", "Sağ taraf kanı akciğerlere yollar, orada oksijen alır.~The right side sends the blood to the lungs, where it takes up oxygen.", "Sol taraf onu bütün vücuda basar, o yüzden duvarı daha kalındır.~The left side drives it through the whole body, which is why its wall is thicker.", "Dinlenirken bu, dakikada yaklaşık beş litredir.~At rest that is about five litres a minute."]),
    lesson("Kemikler~The bones", ["Yetişkinde 206 kemik~206 bones in an adult", "En uzunu: uyluk~Longest: the thigh bone", "En küçüğü: üzengi~Smallest: the stirrup"], ["Kemik ölü bir taş değildir, sürekli yıkılır ve yeniden yapılır.~Bone is no dead stone. It is taken down and rebuilt all the time.", "Doğduğumuzda sayıları daha fazladır, büyürken bazıları kaynaşır.~We are born with more of them, some grow together as we grow.", "En uzunu uyluk kemiği, en küçüğü orta kulaktaki üzengidir.~The longest is the thigh bone, the smallest the stirrup in the middle ear."]),
    lesson("Temel yaşam desteği~Basic life support", ["1. Güvenlik, sonra 112~1. Safety, then 112", "2. 30 bası, 2 nefes~2. 30 compressions, 2 breaths", "3. Dakikada 100-120 bası~3. 100-120 a minute"], ["Önce ortam güvenli mi, ona bakılır. Sonra 112 aranır ya da aratılır.~First see that the place is safe. Then call 112, or have somebody call.", "Göğsün ortasına, dakikada yüz ile yüz yirmi arası bası yapılır.~Press on the middle of the chest, a hundred to a hundred and twenty times a minute.", "Eğitim almış olan her otuz basıda iki nefes verir.~Whoever is trained gives two breaths after every thirty compressions.", "Bunu maketlerde alt kattaki salonda deneyeceksiniz.~You will practise it on the dolls in the hall downstairs."]),
    lesson("Akciğerler~The lungs", ["Sağda 3, solda 2 lob~3 lobes right, 2 left", "Yüz milyonlarca alveol~Hundreds of millions of alveoli", "Oksijen girer, CO2 çıkar~Oxygen in, CO2 out"], ["Sol akciğer daha küçüktür, çünkü kalbe yer bırakır.~The left lung is smaller, for it leaves room for the heart.", "Hava, dalları gittikçe incelen bir ağaç gibi alveollere iner.~The air goes down to the alveoli as through a tree whose branches grow ever finer.", "Gaz değişimi o incecik duvarlarda olur.~The gases are exchanged through those very thin walls."]),
    lesson("Dinlemenin sırası~The order of listening", ["1. Hastayı dinle~1. Listen to the patient", "2. Muayene et~2. Examine", "3. Sonra tetkik iste~3. Then order tests"], ["İyi bir öykü, tanının yarısından fazlasıdır.~A good history is more than half the diagnosis.", "Açık uçlu sorularla başlayın: sizi buraya getiren nedir?~Begin with an open question: what brings you here?", "Sözünü kesmeyin. İnsanlar en önemlisini çoğu zaman en sonda söyler.~Do not interrupt. People often say the most important thing last."]),
    lesson("Eller~Hands", ["En az 20 saniye~At least 20 seconds", "Parmak araları, başparmak~Between the fingers, the thumbs", "Her hastadan önce ve sonra~Before and after each patient"], ["On dokuzuncu yüzyılda bir doğum kliniğinde el yıkamak ölümleri kat kat azalttı.~In the nineteenth century, washing hands cut deaths in a maternity clinic many times over.", "En ucuz ve en etkili önlem hâlâ budur.~It is still the cheapest and most effective measure.", "En çok unutulan yer başparmaktır.~The thumb is what gets forgotten most."]),
]


def place():
    hos, tip, sos, kut = hospital(), faculty(), social(), library()
    o = Out()
    grounds(o, hos, tip, sos, kut)
    quarter(o)
    uni = lambda name, floors, colour, **k: {"building": "university", "amenity": "university", "name": name, "building:levels": str(floors), "building:colour": colour, "roof:shape": "flat", **k}
    known = [[40.993668, 27.588568, uni("Rektörlük", 11, "#7FA9A6")], [40.993945, 27.583985, uni("Hukuk Fakültesi", 3, "#C9A06A")], [40.99360, 27.58292, uni("İktisadi ve İdari Bilimler Fakültesi", 4, "#D8C49A")], [40.99437, 27.58462, uni("Fen Edebiyat Fakültesi", 4, "#E4DCCB")],
             [40.99116, 27.58312, uni("Ziraat Fakültesi", 3, "#D98A6A")], [40.99155, 27.58182, uni("Ziraat Fakültesi", 3, "#ECEAE4")], [40.99258, 27.57967, uni("İlahiyat Fakültesi", 3, "#D9C8A4")], [40.99330, 27.57938, uni("Sosyal Bilimler MYO", 3, "#C9A878")], [40.99314, 27.57826, uni("Teknik Bilimler MYO", 3, "#D8CBB0")],
             [40.99222, 27.58625, uni("Güzel Sanatlar Atölyeleri", 1, "#C4C8CA")], [40.98885, 27.57640, {"building": "retail", "shop": "mall", "name": "Değirmenaltı Alışveriş Merkezi", "building:levels": "3", "building:colour": "#E6DCC8", "roof:shape": "flat"}]]
    # the shops along the main street: what kind stands where is so in the real street, the names say no more than that
    main, osm = Line(40.98972, 27.57725, 40.9885, 27.57783, 40.98571, 27.57972, 40.98468, 27.58004), []
    kinds = [("restaurant", "Dürümcü"), ("cafe", "Kahve Evi"), ("pharmacy", "Eczane"), ("shop:convenience", "Büfe"), ("restaurant", "Çiğ Köfte"), ("shop:bakery", "Fırın"), ("cafe", "Oyun Kafe"), ("shop:stationery", "Kırtasiye"), ("restaurant", "Kahvaltı Evi"), ("shop:hairdresser", "Kuaför"), ("restaurant", "Pideci"), ("shop:supermarket", "Market"), ("cafe", "Çay Evi"), ("shop:mobile_phone", "Telefoncu")]
    for i in range(44):
        la, lo, _ = main.at(12 + i // 2 * 25.5, 15.5 if i % 2 else -15.5)
        k, n = kinds[(i * 5 + i // 14) % 14]
        osm.append(dict(type="node", id=7800000100 + i, lat=round(la, 6), lon=round(lo, 6), tags={**({"shop": k[5:]} if ":" in k else {"amenity": k}), "name": n}))
    # the bay before the hospital's doors: off the road, under the roof, back to the road
    bay = [(-40, 100.6), (-35.5, 95.2), (-29.5, 91.4), (-22, 90), (-14.5, 89.8), (-7, 90), (.5, 91.4), (6.5, 95.4), (11, 102)]
    osm.append(dict(type="way", id=7800000500, tags={"highway": "service", "service": "driveway", "oneway": "yes", "width": "5.6", "surface": "asphalt"}, geometry=[dict(lat=round(a, 7), lon=round(b, 7)) for a, b, _ in (o.by(hos, u, v, 0, 1) for u, v in bay)]))
    # the car park north of the faculty of medicine
    lot = [(-29, 61.5), (50, 53.5), (50, 75), (-29, 75), (-29, 61.5)]
    osm.append(dict(type="way", id=7800000520, tags={"amenity": "parking", "surface": "asphalt"}, geometry=[dict(lat=round(a, 7), lon=round(b, 7)) for a, b, _ in (o.by(tip, u, v, 0, 1) for u, v in lot)]))
    paves = [[[40.98972, 27.57725, 40.9885, 27.57783, 40.98571, 27.57972, 40.98468, 27.58004], 25, "B4AEA2"], [[40.98475, 27.58035, 40.98477, 27.57900, 40.98482, 27.57760], 15, "C2B8A4"]]
    return dict(paves=paves, osm=osm, id="nku", tr="Namık Kemal Üniversitesi", en="Namık Kemal University", about_tr="Hastane, Tıp Fakültesi, kampüs ve Değirmenaltı", about_en="The hospital, the faculty of medicine, the campus and Değirmenaltı",
                lat=40.9912, lon=27.5832, reach=1300, houses=[hos, tip, sos, kut], known=known, things=o.things, people=o.people, talks=TALKS, lessons=LESSONS)
