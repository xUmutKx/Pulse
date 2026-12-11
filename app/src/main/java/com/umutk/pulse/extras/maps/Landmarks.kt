package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject

/** A famous building with a secret: tap it on the map and it glows, the camera circles it and it says a line. */
class Landmark(val id: String, val en: String, val trName: String, val lat: Double, val lon: Double, val lineEn: String, val lineTr: String, val colour: String)

object Landmarks {
    val all = listOf(
        Landmark("anitkabir", "Anıtkabir", "Anıtkabir", 39.9250, 32.8369, "Peace at home, peace in the world.", "Yurtta sulh, cihanda sulh.", "#E8C66A"),
        Landmark("galata", "Galata Tower", "Galata Kulesi", 41.0256, 28.9742, "Hezarfen took off from here, they say. Mind the wind.", "Hezârfen buradan uçmuş derler. Rüzgâra dikkat.", "#7FD1FF"),
        Landmark("hagia", "Hagia Sophia", "Ayasofya", 41.0086, 28.9802, "1,500 years and still the dome holds.", "1500 yıldır o kubbe hâlâ ayakta.", "#F2A65A"),
        Landmark("atakule", "Atakule", "Atakule", 39.8856, 32.8556, "The top floor turns. Slowly. Like Ankara traffic.", "En üst kat dönüyor. Yavaş yavaş, Ankara trafiği gibi.", "#B48CFF"),
        Landmark("maiden", "Maiden's Tower", "Kız Kulesi", 41.0211, 29.0041, "No snakes left in the fruit basket, promise.", "Meyve sepetinde yılan kalmadı, söz.", "#FF7AB6"),
        Landmark("eiffel", "Eiffel Tower", "Eyfel Kulesi", 48.8584, 2.2945, "It grows 15 cm every summer. Metal gets excited.", "Her yaz 15 cm uzar. Metal heyecanlanıyor.", "#FFD34D"),
        Landmark("empire", "Empire State", "Empire State", 40.7484, -73.9857, "King Kong left the building.", "King Kong binadan ayrıldı.", "#9BE37B"),
        Landmark("burj", "Burj Khalifa", "Burç Halife", 25.1972, 55.2744, "You can watch the sunset twice: once at the bottom, once at the top.", "Gün batımını iki kez izlersin: bir aşağıdan, bir yukarıdan.", "#66E0FF"),
        Landmark("pisa", "Leaning Tower", "Pisa Kulesi", 43.7230, 10.3966, "Still leaning. Still not falling. Respect.", "Hâlâ eğik. Hâlâ düşmüyor. Saygı.", "#FFB86B"),
    )

    fun name(l: Landmark) = tr(l.en, l.trName)
    fun line(l: Landmark) = tr(l.lineEn, l.lineTr)

    fun geoJson(): String {
        val f = JSONArray()
        all.forEach { f.put(MapNav.pointJson(it.lat, it.lon, JSONObject().put("id", it.id).put("c", it.colour))) }
        return JSONObject().put("type", "FeatureCollection").put("features", f).toString()
    }
}
