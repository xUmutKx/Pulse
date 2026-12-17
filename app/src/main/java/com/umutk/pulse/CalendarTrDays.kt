package com.umutk.pulse

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Turkey's special days that are not public holidays: kandils, the eves (arefe), the Hijri new year, Mother's and Father's Day,
 * Çanakkale, 10 November, Teachers' Day and the rest of the days people mark. Worked out on the phone, so they show offline.
 * The Islamic days follow the Umm al-Qura calendar (Android 7+); the Diyanet's own table can differ by a day in some years.
 */
object TrSpecialDays {
    val COLOR = 0xFF00897B.toInt()

    private fun n(en: String, tr: String) = if (CalPrefs.lang == "tr") tr else en

    /** The fixed days of the year: month, day, English, Turkish. */
    private val FIXED = listOf(
        Triple(2 to 14, "Valentine's Day", "Sevgililer Günü"),
        Triple(3 to 8, "International Women's Day", "Dünya Kadınlar Günü"),
        Triple(3 to 12, "Adoption of the National Anthem", "İstiklal Marşı'nın Kabulü"),
        Triple(3 to 14, "Medicine Day", "Tıp Bayramı"),
        Triple(3 to 18, "Çanakkale Victory and Martyrs' Day", "Çanakkale Zaferi ve Şehitleri Anma Günü"),
        Triple(3 to 21, "Nowruz", "Nevruz"),
        Triple(5 to 6, "Hıdırellez", "Hıdırellez"),
        Triple(5 to 29, "Conquest of Istanbul", "İstanbul'un Fethi"),
        Triple(7 to 1, "Maritime and Cabotage Day", "Denizcilik ve Kabotaj Bayramı"),
        Triple(10 to 4, "Animal Protection Day", "Hayvanları Koruma Günü"),
        Triple(11 to 10, "Atatürk Memorial Day", "Atatürk'ü Anma Günü"),
        Triple(11 to 24, "Teachers' Day", "Öğretmenler Günü"),
        Triple(12 to 3, "Day of Persons with Disabilities", "Dünya Engelliler Günü"),
        Triple(12 to 31, "New Year's Eve", "Yılbaşı gecesi"),
    )

    fun events(from: Long, to: Long): List<CalEv> {
        val out = ArrayList<CalEv>()
        val y0 = msToLdt(from).year; val y1 = msToLdt(to - 1).year
        var k = 0
        fun add(d: LocalDate, name: String) {
            val s = d.startMs()
            if (s + 86400000L > from && s < to) out.add(CalEv(-(s / 86400000L) * 100 - 60 - (k++ % 39), CalHolidays.CAL_ID, name, "", "", s, d.plusDays(1).startMs(), true, COLOR, null))
        }
        for (y in y0..y1) {
            FIXED.forEach { (md, en, tr) -> add(LocalDate.of(y, md.first, md.second), n(en, tr)) }
            add(LocalDate.of(y, 5, 1).with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.SUNDAY)), n("Mother's Day", "Anneler Günü"))
            add(LocalDate.of(y, 6, 1).with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.SUNDAY)), n("Father's Day", "Babalar Günü"))
        }
        runCatching { islamic(y0, y1).forEach { (d, name) -> add(d, name) } }
        return out
    }

    /** The kandils and the other Hijri days of the Gregorian years [y0]..[y1]. A kandil is the evening before its Hijri day, so its date is the day before. */
    private fun islamic(y0: Int, y1: Int): List<Pair<LocalDate, String>> {
        if (android.os.Build.VERSION.SDK_INT < 24) return emptyList()
        val out = ArrayList<Pair<LocalDate, String>>()
        val cal = android.icu.util.IslamicCalendar(android.icu.util.TimeZone.getTimeZone("Europe/Istanbul"))
        cal.calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        fun greg(hy: Int, hm: Int, hd: Int): LocalDate {
            cal.clear(); cal.set(android.icu.util.Calendar.EXTENDED_YEAR, hy); cal.set(android.icu.util.Calendar.MONTH, hm); cal.set(android.icu.util.Calendar.DAY_OF_MONTH, hd)
            cal.set(android.icu.util.Calendar.HOUR_OF_DAY, 12)
            val g = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Istanbul")).apply { timeInMillis = cal.timeInMillis }
            return LocalDate.of(g.get(java.util.Calendar.YEAR), g.get(java.util.Calendar.MONTH) + 1, g.get(java.util.Calendar.DAY_OF_MONTH))
        }
        // the Hijri years that touch the Gregorian ones: about 1.03 Hijri years to a Gregorian year
        val hFrom = ((y0 - 622) * 33 / 32) + 0
        for (hy in hFrom..hFrom + (y1 - y0) + 2) {
            // months: 0 Muharrem, 2 Rebiülevvel, 6 Recep, 7 Şaban, 8 Ramazan, 9 Şevval, 11 Zilhicce
            out += greg(hy, 0, 1) to n("Islamic New Year", "Hicri Yılbaşı")
            out += greg(hy, 0, 10) to n("Day of Ashura", "Aşure Günü")
            out += greg(hy, 2, 12).minusDays(1) to n("Mawlid Kandil", "Mevlid Kandili")
            // Regaip: the Thursday evening before the first Friday of Recep
            val recep1 = greg(hy, 6, 1)
            out += recep1.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)).minusDays(1) to n("Raghaib Kandil", "Regaip Kandili")
            out += greg(hy, 6, 27).minusDays(1) to n("Miraj Kandil", "Miraç Kandili")
            out += greg(hy, 7, 15).minusDays(1) to n("Barat Kandil", "Berat Kandili")
            out += greg(hy, 8, 1) to n("First day of Ramadan", "Ramazan başlangıcı")
            out += greg(hy, 8, 27).minusDays(1) to n("Laylat al-Qadr", "Kadir Gecesi")
            out += greg(hy, 9, 1).minusDays(1) to n("Eve of Ramadan Feast", "Ramazan Bayramı Arefesi")
            out += greg(hy, 11, 9) to n("Eve of Sacrifice Feast", "Kurban Bayramı Arefesi")
        }
        return out.filter { it.first.year in y0..y1 }
    }
}
